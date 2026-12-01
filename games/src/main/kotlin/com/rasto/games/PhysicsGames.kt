package com.rasto.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoColors
import com.rasto.engine.AirHockeyAi
import com.rasto.engine.AirHockeyGame
import com.rasto.engine.DiscPoolAi
import com.rasto.engine.DiscPoolPhysics
import com.rasto.engine.DiscPoolState
import com.rasto.engine.DiscShot
import com.rasto.engine.DiscSnapshot
import com.rasto.engine.Outcome
import com.rasto.engine.Side
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

// ---------------------------------------------------------------- Air Hockey

@Composable
fun AirHockeyScreen(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    val game = remember(match) { AirHockeyGame(targetScore = 7) }
    val ai = remember(setup.difficulty) { AirHockeyAi(setup.difficulty) }
    var frame by remember { mutableLongStateOf(0L) }
    var outcome by remember(match) { mutableStateOf<Outcome>(Outcome.Ongoing) }
    // parmak hedefleri (masa koordinatında)
    val targets = remember(match) { mutableStateMapOf<Side, Offset>() }
    var scores by remember(match) { mutableStateOf(0 to 0) }
    var paused by remember(match) { mutableStateOf(false) }

    LaunchedEffect(match) {
        var last = 0L
        var acc = 0.0
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = min((now - last) / 1e9, 0.05)
                    targets[Side.P1]?.let { game.moveMallet(Side.P1, it.x.toDouble(), it.y.toDouble(), dt) }
                    if (setup.mode == PlayMode.CPU) {
                        val (x, y) = ai.target(game, dt)
                        game.moveMallet(Side.P2, x, y, dt)
                    } else {
                        targets[Side.P2]?.let { game.moveMallet(Side.P2, it.x.toDouble(), it.y.toDouble(), dt) }
                    }
                    acc += dt
                    while (acc >= AirHockeyGame.DT) { game.step(); acc -= AirHockeyGame.DT }
                    val sc = game.score.getValue(Side.P1) to game.score.getValue(Side.P2)
                    if (sc != scores) scores = sc
                    if ((game.pause > 0) != paused) paused = game.pause > 0
                    if (game.outcome != outcome) outcome = game.outcome
                }
                last = now
                frame = now
            }
            if (game.outcome != Outcome.Ongoing) break
        }
    }
    ReportResult(setup, match, outcome, onFinished)

    val status = when {
        outcome != Outcome.Ongoing -> statusText(setup, outcome, Side.P1, false)
        paused -> "GOL! ${setup.slot(game.lastGoal ?: Side.P1).name}"
        setup.mode == PlayMode.LOCAL -> "Alt yarı: Oyuncu 1 · Üst yarı: Oyuncu 2"
        else -> "Tokmağını sürükle — 7 golü atan kazanır"
    }

    GameRoom(
        setup, match, null, "${scores.first}", "${scores.second}", status, outcome, onExit, { match++ },
    ) {
        Box(
            Modifier.padding(10.dp).fillMaxSize().aspectRatio((AirHockeyGame.W / AirHockeyGame.H).toFloat(), matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(26.dp))
                .pointerInput(match) {
                    awaitPointerEventScope {
                        val owner = mutableMapOf<PointerId, Side>()
                        while (true) {
                            val ev = awaitPointerEvent()
                            for (c in ev.changes) {
                                val tx = c.position.x / size.width * AirHockeyGame.W
                                val ty = c.position.y / size.height * AirHockeyGame.H
                                if (ev.type == PointerEventType.Release || !c.pressed) {
                                    owner.remove(c.id)
                                    continue
                                }
                                val side = owner.getOrPut(c.id) { if (ty > AirHockeyGame.H / 2 || setup.mode == PlayMode.CPU) Side.P1 else Side.P2 }
                                targets[side] = Offset(tx.toFloat(), ty.toFloat())
                                c.consume()
                            }
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (frame == -1L) return@Canvas // her karede yeniden çizilsin diye kare sayacı okunur
                val sx = size.width / AirHockeyGame.W.toFloat()
                val sy = size.height / AirHockeyGame.H.toFloat()
                fun p(x: Double, y: Double) = Offset(x.toFloat() * sx, y.toFloat() * sy)
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1E3F), Color(0xFF0A1530), Color(0xFF0E1E3F))))
                // çizgiler
                drawLine(Color(0x55FFFFFF), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 3f)
                drawCircle(Color(0x55FFFFFF), size.width * 0.18f, Offset(size.width / 2, size.height / 2), style = Stroke(3f))
                val gw = (AirHockeyGame.GOAL_W * sx).toFloat()
                drawRoundRect(RastoColors.Hot, Offset(size.width / 2 - gw / 2, -6f), Size(gw, 14f), CornerRadius(7f))
                drawRoundRect(RastoColors.Accent, Offset(size.width / 2 - gw / 2, size.height - 8f), Size(gw, 14f), CornerRadius(7f))
                drawRoundRect(Color(0x66FFFFFF), Offset.Zero, size, CornerRadius(26.dp.toPx()), style = Stroke(4f))
                // pak
                val pk = p(game.puck.x, game.puck.y)
                val pr = (AirHockeyGame.PUCK_R * sx).toFloat()
                drawCircle(Color(0x66000000), pr, pk + Offset(0f, 4f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFB8C0D8)), pk, pr), pr, pk)
                // tokmaklar
                for ((side, col) in listOf(Side.P1 to RastoColors.Accent, Side.P2 to RastoColors.Hot)) {
                    val m = game.mallets.getValue(side)
                    val c = p(m.x, m.y)
                    val r = (AirHockeyGame.MALLET_R * sx).toFloat()
                    drawCircle(col.copy(alpha = 0.25f), r * 1.35f, c)
                    drawCircle(Brush.radialGradient(listOf(col, col.copy(alpha = 0.7f)), c, r), r, c)
                    drawCircle(Color.White.copy(alpha = 0.8f), r * 0.45f, c, style = Stroke(r * 0.12f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Disc Pool

@Composable
fun DiscPoolScreen(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    var match by remember { mutableIntStateOf(0) }
    var state by remember(match) { mutableStateOf(DiscPoolState()) }
    var animFrames by remember(match) { mutableStateOf<List<List<DiscSnapshot>>?>(null) }
    var frameIndex by remember(match) { mutableIntStateOf(0) }
    var strikerX by remember(match) { mutableStateOf(50.0) }
    var aim by remember(match) { mutableStateOf<Offset?>(null) } // sürükleme noktası (masa koordinatı)
    var message by remember(match) { mutableStateOf<String?>(null) }
    var thinking by remember { mutableStateOf(false) }
    val outcome = state.outcome
    val animating = animFrames != null

    fun shoot(shot: DiscShot) {
        val r = state.shoot(shot)
        animFrames = r.frames
        frameIndex = 0
        message = when {
            r.foul -> "Faul! Atıcı cebe düştü"
            r.pocketedThisShot.any { it == state.turn } -> "Güzel! Tekrar at"
            r.pocketedThisShot.any { it == state.turn.other } -> "Rakibin diskini soktun"
            else -> null
        }
        state = r.after
    }

    LaunchedEffect(animFrames) {
        val frames = animFrames ?: return@LaunchedEffect
        while (frameIndex < frames.size - 1) {
            withFrameNanos { }
            frameIndex = min(frameIndex + 1, frames.size - 1)
        }
        delay(250)
        animFrames = null
        strikerX = 50.0
    }
    LaunchedEffect(state, animating, setup.mode) {
        if (!animating && setup.mode == PlayMode.CPU && state.turn == Side.P2 && outcome == Outcome.Ongoing) {
            thinking = true
            delay(600)
            val shot = withContext(Dispatchers.Default) { DiscPoolAi.choose(state, setup.difficulty) }
            strikerX = shot.x
            delay(400)
            thinking = false
            shoot(shot)
        }
    }
    ReportResult(setup, match, if (animating) Outcome.Ongoing else outcome, onFinished)

    val myTurn = !animating && !thinking && outcome == Outcome.Ongoing && (setup.mode == PlayMode.LOCAL || state.turn == Side.P1)
    val baseY = state.baselineY(state.turn)
    val status = when {
        animating -> message ?: "…"
        outcome != Outcome.Ongoing -> statusText(setup, outcome, state.turn, false)
        thinking -> "Bilgisayar nişan alıyor…"
        myTurn -> (message?.let { "$it · " } ?: "") + "Atıcıyı kaydır, geri çekip bırak"
        else -> statusText(setup, outcome, state.turn, false)
    }

    GameRoom(
        setup, match, if (animating) null else state.turn, "${state.pocketedP1}/6", "${state.pocketedP2}/6",
        status, if (animating) Outcome.Ongoing else outcome, onExit, { match++ },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.padding(10.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                    .pointerInput(myTurn, strikerX, baseY) {
                        if (!myTurn) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.first()
                                val t = Offset(
                                    (c.position.x / size.width * DiscPoolPhysics.SIZE).toFloat(),
                                    (c.position.y / size.height * DiscPoolPhysics.SIZE).toFloat(),
                                )
                                when {
                                    ev.type == PointerEventType.Press -> aim = t
                                    ev.type == PointerEventType.Move && c.pressed -> aim = t
                                    ev.type == PointerEventType.Release -> {
                                        val a = aim
                                        aim = null
                                        if (a != null) {
                                            // sapan: parmağın tersine doğru at
                                            val dx = strikerX - a.x
                                            val dy = baseY - a.y
                                            val pull = hypot(dx, dy)
                                            if (pull > 3) shoot(DiscShot(strikerX, atan2(dy, dx), min(1.0, pull / 30.0)))
                                        }
                                    }
                                }
                                c.consume()
                            }
                        }
                    },
            ) {
                val discs = animFrames?.getOrNull(frameIndex) ?: (state.discs + DiscSnapshot(0, null, strikerX, baseY, false))
                Canvas(Modifier.fillMaxSize()) { drawDiscBoard(discs, if (myTurn) aim else null, strikerX, baseY, state.turn) }
            }
            if (myTurn) {
                Slider(
                    value = strikerX.toFloat(),
                    onValueChange = { strikerX = it.toDouble() },
                    valueRange = DiscPoolPhysics.BASE_MIN_X.toFloat()..DiscPoolPhysics.BASE_MAX_X.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = RastoColors.Accent, activeTrackColor = RastoColors.Accent),
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Text("Atıcının yeri", style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
            }
        }
    }
}

private fun DrawScope.drawDiscBoard(discs: List<DiscSnapshot>, aim: Offset?, strikerX: Double, baseY: Double, turn: Side) {
    val s = size.width / DiscPoolPhysics.SIZE.toFloat()
    fun p(x: Double, y: Double) = Offset(x.toFloat() * s, y.toFloat() * s)
    // ahşap çerçeve + zemin
    drawRect(Brush.linearGradient(listOf(Color(0xFF7A4A21), Color(0xFF4E2C10))))
    val inset = 2.2f * s
    drawRect(Brush.radialGradient(listOf(Color(0xFFF7E3BE), Color(0xFFE6C48F)), Offset(size.width / 2, size.height / 2), size.width * 0.7f),
        Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2))
    // süslemeler
    drawCircle(Color(0x667A4A21), 14f * s, Offset(size.width / 2, size.height / 2), style = Stroke(1.5f))
    drawCircle(Color(0x667A4A21), 4f * s, Offset(size.width / 2, size.height / 2), style = Stroke(1.5f))
    for (y in listOf(DiscPoolPhysics.BASELINE_P1, DiscPoolPhysics.BASELINE_P2)) {
        drawLine(Color(0x997A4A21), p(DiscPoolPhysics.BASE_MIN_X, y), p(DiscPoolPhysics.BASE_MAX_X, y), 0.6f * s)
    }
    // cepler
    for (pk in DiscPoolPhysics.POCKETS) {
        drawCircle(Color(0xFF1B1208), DiscPoolPhysics.POCKET_R.toFloat() * s, p(pk[0], pk[1]))
        drawCircle(Color(0xFF3B2A1A), DiscPoolPhysics.POCKET_R.toFloat() * s, p(pk[0], pk[1]), style = Stroke(0.6f * s))
    }
    // nişan çizgisi
    if (aim != null) {
        val sp = p(strikerX, baseY)
        val ap = Offset(aim.x * s, aim.y * s)
        val dir = sp - ap
        val len = dir.getDistance()
        if (len > 3 * s) {
            val unit = dir / len
            drawLine(Color(0x99FFFFFF), sp, sp + unit * (len * 2.2f), 0.7f * s, StrokeCap.Round,
                PathEffect.dashPathEffect(floatArrayOf(2f * s, 2f * s)))
            drawLine(RastoColors.Hot.copy(alpha = 0.7f), sp, ap, 0.9f * s, StrokeCap.Round)
        }
    }
    // diskler
    for (d in discs) {
        if (d.pocketed) continue
        val c = p(d.x, d.y)
        val r = (if (d.owner == null) DiscPoolPhysics.STRIKER_R else DiscPoolPhysics.DISC_R).toFloat() * s
        drawCircle(Color(0x55000000), r, c + Offset(0f, r * 0.18f))
        val (hi, lo) = when (d.owner) {
            Side.P1 -> Color(0xFFFFFFFF) to Color(0xFFD9D2C3)
            Side.P2 -> Color(0xFF4A4A4A) to Color(0xFF111111)
            null -> (if (turn == Side.P1) RastoColors.Accent else RastoColors.Hot).let { it to it.copy(alpha = 0.75f) }
        }
        drawCircle(Brush.radialGradient(listOf(hi, lo), c - Offset(r * 0.3f, r * 0.3f), r * 1.5f), r, c)
        drawCircle(lo.copy(alpha = 0.9f), r * 0.6f, c, style = Stroke(r * 0.12f))
    }
}

