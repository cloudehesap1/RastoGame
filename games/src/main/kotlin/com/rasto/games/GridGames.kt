package com.rasto.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rasto.core.designsystem.RastoColors
import com.rasto.engine.ChessAi
import com.rasto.engine.ChessMove
import com.rasto.engine.ChessState
import com.rasto.engine.DamaAi
import com.rasto.engine.DamaMove
import com.rasto.engine.DamaState
import com.rasto.engine.Outcome
import com.rasto.engine.Side
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 8x8 tahta; hücre içeriği [cell] ile çizilir. Satır 0 en üstte. */
@Composable
private fun Board8(
    light: Color,
    dark: Color,
    selected: Int?,
    targets: Set<Int>,
    lastMove: Set<Int>,
    marked: Set<Int> = emptySet(),
    onTap: (Int) -> Unit,
    cell: @Composable (Int) -> Unit,
) {
    Column(
        Modifier.padding(10.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
            .border(3.dp, Color(0xFF3B2A1A), RoundedCornerShape(16.dp)),
    ) {
        for (r in 0 until 8) Row(Modifier.weight(1f)) {
            for (c in 0 until 8) {
                val sq = r * 8 + c
                val base = if ((r + c) % 2 == 0) light else dark
                val bg = when {
                    sq == selected -> Color(0xFF7C5CFF)
                    sq in marked -> Color(0xFFEF4444).copy(alpha = 0.55f)
                    sq in lastMove -> Color(0xFFFBBF24).copy(alpha = 0.45f).compositeOverSimple(base)
                    else -> base
                }
                Box(
                    Modifier.weight(1f).fillMaxSize().background(bg).clickable { onTap(sq) },
                    contentAlignment = Alignment.Center,
                ) {
                    cell(sq)
                    if (sq in targets) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Color(0xCC22D3EE), size.minDimension * 0.17f)
                        }
                    }
                }
            }
        }
    }
}

private fun Color.compositeOverSimple(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

// ---------------------------------------------------------------- Türk Daması

@Composable
fun DamaGame(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(DamaState()) }
    var selected by remember(match) { mutableStateOf<Int?>(null) }
    var last by remember(match) { mutableStateOf<DamaMove?>(null) }
    var thinking by remember { mutableStateOf(false) }
    val outcome = state.outcome

    LaunchedEffect(state, setup.mode) {
        if (setup.mode == PlayMode.CPU && state.turn == Side.P2 && outcome == Outcome.Ongoing) {
            thinking = true
            delay(500)
            val m = withContext(Dispatchers.Default) { DamaAi.choose(state, setup.difficulty) }
            last = m
            state = state.play(m)
            thinking = false
        }
    }
    ReportResult(setup, match, outcome, onFinished)

    val moves = state.legalMoves()
    val mustCapture = moves.firstOrNull()?.captured?.isNotEmpty() == true
    val myTurn = outcome == Outcome.Ongoing && !thinking && (setup.mode == PlayMode.LOCAL || state.turn == Side.P1)
    val targets = if (myTurn) moves.filter { it.from == selected }.map { it.to }.toSet() else emptySet()
    val count = { s: Side -> (0 until 64).count { state[it]?.side == s } }
    val status = when {
        outcome != Outcome.Ongoing -> statusText(setup, outcome, state.turn, false)
        myTurn && mustCapture -> "Taş almak zorunlu! (en çok alan hamle)"
        else -> statusText(setup, outcome, state.turn, thinking)
    }

    GameRoom(setup, match, state.turn, "${16 - count(Side.P2)}", "${16 - count(Side.P1)}", status, outcome, onExit, { match++ }) {
        Board8(
            light = Color(0xFFF3D9A4), dark = Color(0xFFD7A86E),
            selected = selected, targets = targets,
            lastMove = last?.path?.toSet().orEmpty(),
            onTap = { sq ->
                if (!myTurn) return@Board8
                val p = state[sq]
                when {
                    p != null && p.side == state.turn && moves.any { it.from == sq } -> selected = sq
                    selected != null && sq in targets -> {
                        val m = moves.filter { it.from == selected && it.to == sq }.maxBy { it.captured.size }
                        last = m
                        state = state.play(m)
                        selected = null
                    }
                    else -> selected = null
                }
            },
        ) { sq ->
            val p = state[sq] ?: return@Board8
            val sc by animateFloatAsState(if (sq == selected) 1.08f else 1f, label = "p")
            Canvas(Modifier.fillMaxSize().padding(4.dp).scale(sc)) {
                val r = size.minDimension / 2
                val (hi, lo) = if (p.side == Side.P1) Color(0xFFFFFFFF) to Color(0xFFC9CCD6) else Color(0xFF4B4B57) to Color(0xFF15151C)
                drawCircle(Color.Black.copy(alpha = 0.3f), r * 0.95f, center + Offset(0f, r * 0.08f))
                drawCircle(Brush.radialGradient(listOf(hi, lo), center - Offset(r * 0.3f, r * 0.3f), r * 1.4f), r * 0.9f)
                drawCircle(lo, r * 0.62f, style = Stroke(r * 0.08f))
                if (p.king) {
                    drawCircle(Color(0xFFFBBF24), r * 0.34f)
                    drawCircle(Color(0xFFB45309), r * 0.34f, style = Stroke(r * 0.07f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Satranç

private fun glyph(p: Int): String {
    val g = when (kotlin.math.abs(p)) { 1 -> "♟"; 2 -> "♞"; 3 -> "♝"; 4 -> "♜"; 5 -> "♛"; else -> "♚" }
    return g + "︎" // emoji yerine metin glifi
}

@Composable
fun ChessGame(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(ChessState.initial()) }
    var selected by remember(match) { mutableStateOf<Int?>(null) }
    var thinking by remember { mutableStateOf(false) }
    var promotionChoices by remember(match) { mutableStateOf<List<ChessMove>>(emptyList()) }
    val outcome = state.outcome

    LaunchedEffect(state, setup.mode) {
        if (setup.mode == PlayMode.CPU && state.turn == Side.P2 && outcome == Outcome.Ongoing) {
            thinking = true
            delay(300)
            val m = withContext(Dispatchers.Default) { ChessAi.choose(state, setup.difficulty) }
            state = state.play(m)
            thinking = false
        }
    }
    ReportResult(setup, match, outcome, onFinished)

    // Tahta: beyaz altta. Görüntü satırı r -> rank 7-r
    fun toSq(display: Int) = (7 - display / 8) * 8 + display % 8
    fun toDisplay(sq: Int) = (7 - sq / 8) * 8 + sq % 8

    val moves = state.legalMoves()
    val myTurn = outcome == Outcome.Ongoing && !thinking && (setup.mode == PlayMode.LOCAL || state.turn == Side.P1)
    val targets = if (myTurn && selected != null) moves.filter { it.from == selected }.map { toDisplay(it.to) }.toSet() else emptySet()
    val checkSq = if (outcome == Outcome.Ongoing && state.inCheck()) setOf(toDisplay(state.kingSquare(if (state.turn == Side.P1) 1 else -1))) else emptySet()
    val status = when {
        outcome is Outcome.Win -> "Şah mat! " + statusText(setup, outcome, state.turn, false)
        outcome == Outcome.Draw -> if (moves.isEmpty()) "Pat — berabere" else "Berabere"
        checkSq.isNotEmpty() && !thinking -> "Şah! " + statusText(setup, outcome, state.turn, false)
        else -> statusText(setup, outcome, state.turn, thinking)
    }
    val material = { s: Int -> (0 until 64).sumOf { val p = state[it]; if (p * s > 0) intArrayOf(0, 1, 3, 3, 5, 9, 0)[kotlin.math.abs(p)] else 0 } }

    GameRoom(setup, match, state.turn, "${material(1)}", "${material(-1)}", status, outcome, onExit, { match++ }) {
        Board8(
            light = Color(0xFFEEEED2), dark = Color(0xFF769656),
            selected = selected?.let { toDisplay(it) }, targets = targets,
            lastMove = state.lastMove?.let { setOf(toDisplay(it.from), toDisplay(it.to)) }.orEmpty(),
            marked = checkSq,
            onTap = { d ->
                if (!myTurn) return@Board8
                val sq = toSq(d)
                val p = state[sq]
                val mine = if (state.turn == Side.P1) p > 0 else p < 0
                when {
                    mine -> selected = sq
                    selected != null && d in targets -> {
                        val ms = moves.filter { it.from == selected && it.to == sq }
                        if (ms.size > 1) promotionChoices = ms else state = state.play(ms.first())
                        selected = null
                    }
                    else -> selected = null
                }
            },
        ) { d ->
            val p = state[toSq(d)]
            if (p != 0) {
                Text(
                    glyph(p),
                    style = TextStyle(
                        fontSize = 30.sp,
                        color = if (p > 0) Color.White else Color(0xFF111111),
                        shadow = Shadow(if (p > 0) Color.Black else Color.White.copy(alpha = 0.6f), Offset(0f, 1.5f), 3f),
                    ),
                )
            }
        }
    }

    if (promotionChoices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { promotionChoices = emptyList() },
            title = { Text("Piyon terfisi") },
            text = {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    promotionChoices.sortedByDescending { it.promotion }.forEach { m ->
                        Text(
                            glyph(m.promotion), fontSize = 40.sp,
                            modifier = Modifier.clickable {
                                state = state.play(m)
                                promotionChoices = emptyList()
                            }.padding(6.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { promotionChoices = emptyList() }) { Text("Vazgeç") } },
        )
    }
}
