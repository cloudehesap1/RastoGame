package com.rasto.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rasto.core.designsystem.RastoColors
import com.rasto.engine.C4Ai
import com.rasto.engine.C4State
import com.rasto.engine.Hand
import com.rasto.engine.Outcome
import com.rasto.engine.RpsAi
import com.rasto.engine.RpsState
import com.rasto.engine.Side
import com.rasto.engine.XoxAi
import com.rasto.engine.XoxState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val P1Color = RastoColors.Accent
private val P2Color = RastoColors.Hot

// ---------------------------------------------------------------- XOX

@Composable
fun XoxGame(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(XoxState(turn = if (match % 2 == 0) Side.P1 else Side.P2)) }
    var thinking by remember { mutableStateOf(false) }
    var wins by remember { mutableStateOf(0 to 0) }
    val outcome = state.outcome

    LaunchedEffect(state, setup.mode) {
        if (setup.mode == PlayMode.CPU && state.turn == Side.P2 && outcome == Outcome.Ongoing) {
            thinking = true
            delay(450)
            val m = withContext(Dispatchers.Default) { XoxAi.choose(state, setup.difficulty) }
            state = state.play(m)
            thinking = false
        }
    }
    LaunchedEffect(match, outcome) {
        if (outcome is Outcome.Win) wins = if (outcome.side == Side.P1) wins.first + 1 to wins.second else wins.first to wins.second + 1
    }
    ReportResult(setup, match, outcome, onFinished)

    GameRoom(
        setup, match, state.turn, "${wins.first}", "${wins.second}",
        statusText(setup, outcome, state.turn, thinking), outcome, onExit, { match++ },
    ) {
        val myTurn = outcome == Outcome.Ongoing && !thinking && (setup.mode == PlayMode.LOCAL || state.turn == Side.P1)
        Box(
            Modifier.padding(24.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp))
                .background(RastoColors.Surface).border(1.dp, RastoColors.Outline, RoundedCornerShape(28.dp)),
        ) {
            Column(Modifier.fillMaxSize().padding(10.dp)) {
                for (r in 0 until 3) Row(Modifier.weight(1f)) {
                    for (c in 0 until 3) {
                        val i = r * 3 + c
                        val win = state.winLine?.contains(i) == true
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(5.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (win) RastoColors.Success.copy(alpha = 0.18f) else RastoColors.SurfaceHigh)
                                .clickable(enabled = myTurn && state.cells[i] == null) { state = state.play(i) },
                            contentAlignment = Alignment.Center,
                        ) { XoxMark(state.cells[i]) }
                    }
                }
            }
        }
    }
}

@Composable
private fun XoxMark(side: Side?) {
    if (side == null) return
    val anim = remember(side) { Animatable(0f) }
    LaunchedEffect(side) { anim.animateTo(1f, tween(260)) }
    Canvas(Modifier.fillMaxSize().padding(18.dp)) {
        val w = size.minDimension * 0.12f
        val p = anim.value
        if (side == Side.P1) {
            drawLine(P1Color, Offset(0f, 0f), Offset(size.width * p.coerceAtMost(1f), size.height * p), w, StrokeCap.Round)
            val q = ((p - 0.5f) * 2).coerceIn(0f, 1f)
            if (q > 0) drawLine(P1Color, Offset(size.width, 0f), Offset(size.width * (1 - q), size.height * q), w, StrokeCap.Round)
        } else {
            drawArc(P2Color, -90f, 360f * p, false, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

// ---------------------------------------------------------------- Connect Four

@Composable
fun ConnectFourGame(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(C4State(turn = if (match % 2 == 0) Side.P1 else Side.P2)) }
    var thinking by remember { mutableStateOf(false) }
    var wins by remember { mutableStateOf(0 to 0) }
    val outcome = state.outcome

    LaunchedEffect(state, setup.mode) {
        if (setup.mode == PlayMode.CPU && state.turn == Side.P2 && outcome == Outcome.Ongoing) {
            thinking = true
            delay(350)
            val m = withContext(Dispatchers.Default) { C4Ai.choose(state, setup.difficulty) }
            state = state.play(m)
            thinking = false
        }
    }
    LaunchedEffect(match, outcome) {
        if (outcome is Outcome.Win) wins = if (outcome.side == Side.P1) wins.first + 1 to wins.second else wins.first to wins.second + 1
    }
    ReportResult(setup, match, outcome, onFinished)

    GameRoom(
        setup, match, state.turn, "${wins.first}", "${wins.second}",
        statusText(setup, outcome, state.turn, thinking), outcome, onExit, { match++ },
    ) {
        val myTurn = outcome == Outcome.Ongoing && !thinking && (setup.mode == PlayMode.LOCAL || state.turn == Side.P1)
        val win = state.winLine.orEmpty().toSet()
        Box(
            Modifier.padding(16.dp).fillMaxWidth().aspectRatio(C4State.COLS / (C4State.ROWS + 0.4f))
                .clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2B3FD6), Color(0xFF1B2A9C))))
                .pointerInput(myTurn, state) {
                    detectTapGestures { pos ->
                        if (!myTurn) return@detectTapGestures
                        val col = (pos.x / size.width * C4State.COLS).toInt().coerceIn(0, C4State.COLS - 1)
                        if (col in state.legalMoves()) state = state.play(col)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val cw = size.width / C4State.COLS
                val ch = size.height / C4State.ROWS
                val r = minOf(cw, ch) * 0.4f
                for (row in 0 until C4State.ROWS) for (col in 0 until C4State.COLS) {
                    val idx = row * C4State.COLS + col
                    val c = Offset(cw * (col + 0.5f), ch * (row + 0.5f))
                    when (state.cells[idx]) {
                        Side.P1 -> drawCircle(Brush.radialGradient(listOf(Color(0xFFFF8A8A), Color(0xFFE11D48)), c, r), r, c)
                        Side.P2 -> drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFF59E0B)), c, r), r, c)
                        null -> drawCircle(Color(0xFF0B1437), r, c)
                    }
                    if (idx in win) drawCircle(Color.White, r * 1.05f, c, style = Stroke(r * 0.16f))
                    if (idx == state.lastMove && idx !in win) drawCircle(Color.White.copy(alpha = 0.55f), r * 0.25f, c)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Taş-Kağıt-Makas

private fun Hand.emoji() = when (this) { Hand.ROCK -> "✊"; Hand.PAPER -> "✋"; Hand.SCISSORS -> "✌️" }

@Composable
fun RpsGame(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(RpsState()) }
    var p1Pick by remember(match) { mutableStateOf<Hand?>(null) }
    var reveal by remember(match) { mutableStateOf(false) }
    var handOver by remember(match) { mutableStateOf(false) }
    val outcome = state.outcome
    val last = state.rounds.lastOrNull()
    ReportResult(setup, match, outcome, onFinished)

    fun resolve(p2: Hand) {
        val p1 = p1Pick ?: return
        state = state.play(p1, p2)
        p1Pick = null
        reveal = true
        handOver = false
    }

    val status = when {
        outcome != Outcome.Ongoing -> statusText(setup, outcome, Side.P1, false)
        setup.mode == PlayMode.LOCAL && p1Pick != null -> "Oyuncu 2 seçsin (Oyuncu 1 bakmasın)"
        setup.mode == PlayMode.LOCAL -> "Oyuncu 1 seçsin"
        else -> "Seçimini yap — 3 turda 2 kazanan alır"
    }

    GameRoom(setup, match, null, "${state.p1Score}", "${state.p2Score}", status, outcome, onExit, { match++ }) {
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (last != null && reveal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BigHand(last.p1, P1Color, last.winner == Side.P1)
                    Text("  vs  ", color = RastoColors.TextSecondary, style = MaterialTheme.typography.titleLarge)
                    BigHand(last.p2, P2Color, last.winner == Side.P2)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when (last.winner) { null -> "Berabere tur"; Side.P1 -> "${setup.p1.name} turu aldı"; Side.P2 -> "${setup.opponent.name} turu aldı" },
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(28.dp))
            } else {
                Text("Tur ${state.rounds.size + 1}", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(28.dp))
            }
            if (outcome == Outcome.Ongoing) {
                if (setup.mode == PlayMode.LOCAL && p1Pick != null && !handOver) {
                    Text("Telefonu rakibine ver", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    com.rasto.core.designsystem.RastoButton("Hazırım (Oyuncu 2)", onClick = { handOver = true; reveal = false })
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Hand.entries.forEach { h ->
                            Column(
                                Modifier.clip(RoundedCornerShape(22.dp)).background(RastoColors.Surface)
                                    .border(1.dp, RastoColors.Outline, RoundedCornerShape(22.dp))
                                    .clickable {
                                        when {
                                            setup.mode == PlayMode.CPU -> { p1Pick = h; resolve(RpsAi.choose()) }
                                            p1Pick == null -> { p1Pick = h; reveal = false }
                                            else -> resolve(h)
                                        }
                                    }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(h.emoji(), fontSize = 44.sp)
                                Text(h.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigHand(h: Hand, color: Color, winner: Boolean) {
    val s by animateFloatAsState(if (winner) 1.15f else 0.9f, spring(Spring.DampingRatioMediumBouncy), label = "h")
    Box(
        Modifier.size(110.dp * s).clip(RoundedCornerShape(30.dp)).background(color.copy(alpha = if (winner) 0.25f else 0.1f))
            .border(2.dp, if (winner) color else RastoColors.Outline, RoundedCornerShape(30.dp)),
        contentAlignment = Alignment.Center,
    ) { Text(h.emoji(), fontSize = 54.sp, fontWeight = FontWeight.Bold) }
}

