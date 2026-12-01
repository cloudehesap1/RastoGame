package com.rasto.engine

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Air Hockey fiziği. Masa 60 x 100 birim; P1 altta, P2 üstte savunur.
 * Gol: pak alt/üst kenardaki kale açıklığından çıkarsa. [targetScore] gole ulaşan kazanır.
 */
class AirHockeyGame(val targetScore: Int = 7) {
    companion object {
        const val W = 60.0
        const val H = 100.0
        const val GOAL_W = 22.0
        const val PUCK_R = 2.6
        const val MALLET_R = 4.6
        const val MAX_PUCK_SPEED = 140.0
        const val DT = 1.0 / 240.0
        private const val WALL_E = 0.88
        private const val FRICTION = 0.25 // saniyede hızın ~%22'si kaybolur
    }

    data class Vec(var x: Double, var y: Double)

    val puck = Vec(W / 2, H / 2)
    val puckV = Vec(0.0, 0.0)
    val mallets = mapOf(Side.P1 to Vec(W / 2, H * 0.85), Side.P2 to Vec(W / 2, H * 0.15))
    private val malletV = mapOf(Side.P1 to Vec(0.0, 0.0), Side.P2 to Vec(0.0, 0.0))
    val score = mutableMapOf(Side.P1 to 0, Side.P2 to 0)
    var lastGoal: Side? = null
        private set
    /** Gol sonrası kısa bekleme (saniye). */
    var pause = 0.0
        private set
    var hits = 0
        private set

    val outcome: Outcome
        get() = when {
            score.getValue(Side.P1) >= targetScore -> Outcome.Win(Side.P1)
            score.getValue(Side.P2) >= targetScore -> Outcome.Win(Side.P2)
            else -> Outcome.Ongoing
        }

    /** Oyuncunun parmağının hedeflediği konum; tokmak kendi yarı sahasıyla sınırlanır. */
    fun moveMallet(side: Side, tx: Double, ty: Double, dt: Double) {
        val m = mallets.getValue(side)
        val minY = if (side == Side.P1) H / 2 + MALLET_R else MALLET_R
        val maxY = if (side == Side.P1) H - MALLET_R else H / 2 - MALLET_R
        val nx = tx.coerceIn(MALLET_R, W - MALLET_R)
        val ny = ty.coerceIn(minY, maxY)
        val v = malletV.getValue(side)
        if (dt > 0) { v.x = (nx - m.x) / dt; v.y = (ny - m.y) / dt }
        m.x = nx; m.y = ny
    }

    fun step(dt: Double = DT) {
        if (outcome != Outcome.Ongoing) return
        if (pause > 0) {
            pause -= dt
            if (pause <= 0) serve()
            return
        }
        val decay = 1 - FRICTION * dt
        puckV.x *= decay; puckV.y *= decay
        puck.x += puckV.x * dt
        puck.y += puckV.y * dt

        if (puck.x < PUCK_R) { puck.x = PUCK_R; puckV.x = abs(puckV.x) * WALL_E }
        if (puck.x > W - PUCK_R) { puck.x = W - PUCK_R; puckV.x = -abs(puckV.x) * WALL_E }
        val inGoalMouth = abs(puck.x - W / 2) < GOAL_W / 2
        if (puck.y < PUCK_R) {
            if (inGoalMouth) { goal(Side.P1); return }
            puck.y = PUCK_R; puckV.y = abs(puckV.y) * WALL_E
        }
        if (puck.y > H - PUCK_R) {
            if (inGoalMouth) { goal(Side.P2); return }
            puck.y = H - PUCK_R; puckV.y = -abs(puckV.y) * WALL_E
        }
        for (side in Side.entries) collide(mallets.getValue(side), malletV.getValue(side))
        val sp = hypot(puckV.x, puckV.y)
        if (sp > MAX_PUCK_SPEED) { puckV.x *= MAX_PUCK_SPEED / sp; puckV.y *= MAX_PUCK_SPEED / sp }
    }

    private fun collide(m: Vec, mv: Vec) {
        val dx = puck.x - m.x
        val dy = puck.y - m.y
        val d = hypot(dx, dy)
        val minD = PUCK_R + MALLET_R
        if (d >= minD || d == 0.0) return
        val nx = dx / d
        val ny = dy / d
        puck.x = m.x + nx * minD
        puck.y = m.y + ny * minD
        // tokmak sonsuz kütleli kabul edilir: göreli hız normal yönde yansıtılır
        val rvx = puckV.x - mv.x
        val rvy = puckV.y - mv.y
        val vn = rvx * nx + rvy * ny
        if (vn < 0) {
            puckV.x -= 1.9 * vn * nx
            puckV.y -= 1.9 * vn * ny
            hits++
        }
    }

    private fun goal(scorer: Side) {
        score[scorer] = score.getValue(scorer) + 1
        lastGoal = scorer
        puckV.x = 0.0; puckV.y = 0.0
        puck.x = W / 2; puck.y = H / 2
        pause = 1.2
    }

    private fun serve() {
        // Golü yiyen tarafın sahasına doğru yavaşça bırak
        val toward = lastGoal?.other ?: Side.P1
        puck.x = W / 2
        puck.y = if (toward == Side.P1) H * 0.6 else H * 0.4
        puckV.x = 0.0; puckV.y = 0.0
    }
}

/** Bilgisayar tokmağı: pakı izler, kendi kalesini korur; zorluk hızı ve tepkiyi belirler. */
class AirHockeyAi(private val difficulty: Difficulty, private val side: Side = Side.P2) {
    fun target(game: AirHockeyGame, dt: Double): Pair<Double, Double> {
        val m = game.mallets.getValue(side)
        val maxSpeed = when (difficulty) { Difficulty.EASY -> 45.0; Difficulty.MEDIUM -> 75.0; Difficulty.HARD -> 110.0 }
        val p = game.puck
        val ownHalf = if (side == Side.P2) p.y < AirHockeyGame.H / 2 else p.y > AirHockeyGame.H / 2
        val goalY = if (side == Side.P2) AirHockeyGame.MALLET_R + 6 else AirHockeyGame.H - AirHockeyGame.MALLET_R - 6
        val (tx, ty) = if (ownHalf) {
            // pakın arkasına geçip kaleye değil rakip tarafa vur
            val behind = if (side == Side.P2) -3.0 else 3.0
            p.x to (p.y + behind)
        } else {
            // savunma: kale ile pak arasında bekle
            (AirHockeyGame.W / 2 + (p.x - AirHockeyGame.W / 2) * 0.5) to goalY
        }
        val dx = tx - m.x
        val dy = ty - m.y
        val dist = hypot(dx, dy)
        val step = min(dist, maxSpeed * dt)
        return if (dist == 0.0) m.x to m.y else (m.x + dx / dist * step) to (m.y + dy / dist * step)
    }

    @Suppress("unused")
    private fun clamp(v: Double, lo: Double, hi: Double) = max(lo, min(hi, v))
}
