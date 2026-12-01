package com.rasto.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

// StrictMath: sonuçlar her cihazda/JVM'de bit bit aynı olsun (sunucu doğrulaması için şart).
private fun cos(a: Double) = StrictMath.cos(a)
private fun sin(a: Double) = StrictMath.sin(a)
private fun hypot(x: Double, y: Double) = StrictMath.sqrt(x * x + y * y)
private fun sqrt(x: Double) = StrictMath.sqrt(x)

/**
 * Disc Pool (carrom benzeri). Deterministik fizik: aynı atış her cihazda aynı sonucu verir;
 * bu sayede ileride sunucu aynı atışı tekrar hesaplayıp doğrulayabilir.
 *
 * Tahta 100x100 birim, köşelerde 4 cep. P1 beyaz diskler + alttan atış, P2 siyah + üstten atış.
 * Kurallar:
 * - Kendi diskini cebe sokan tekrar atar.
 * - Rakibin diskini sokarsan o disk rakibe sayılır.
 * - Atıcı diski (striker) cebe düşerse faul: sıra geçer, cebe soktuğun disklerinden biri ortaya geri döner.
 * - Bütün diskleri cebe giren taraf kazanır.
 */
object DiscPoolPhysics {
    const val SIZE = 100.0
    const val POCKET_R = 4.6
    const val DISC_R = 2.9
    const val STRIKER_R = 3.8
    const val BASELINE_P1 = 84.0
    const val BASELINE_P2 = 16.0
    const val BASE_MIN_X = 20.0
    const val BASE_MAX_X = 80.0
    const val MAX_SPEED = 260.0
    const val DT = 1.0 / 240.0
    private const val FRICTION = 55.0 // birim/sn² sabit yavaşlama
    private const val WALL_RESTITUTION = 0.75
    private const val DISC_RESTITUTION = 0.92
    const val DISCS_PER_SIDE = 6

    val POCKETS = listOf(
        doubleArrayOf(POCKET_R * 0.9, POCKET_R * 0.9), doubleArrayOf(SIZE - POCKET_R * 0.9, POCKET_R * 0.9),
        doubleArrayOf(POCKET_R * 0.9, SIZE - POCKET_R * 0.9), doubleArrayOf(SIZE - POCKET_R * 0.9, SIZE - POCKET_R * 0.9),
    )

    /** 0 = atıcı, sonra diskler. */
    class Body(
        val id: Int,
        val owner: Side?, // null = atıcı disk
        var x: Double, var y: Double,
        var vx: Double = 0.0, var vy: Double = 0.0,
        val r: Double, val m: Double,
        var pocketed: Boolean = false,
    ) {
        fun copy() = Body(id, owner, x, y, vx, vy, r, m, pocketed)
        val moving get() = !pocketed && (vx != 0.0 || vy != 0.0)
    }

    /** Bir simülasyon adımı; dönen liste bu adımda cebe düşen gövdeler. */
    fun step(bodies: List<Body>): List<Body> {
        val dropped = mutableListOf<Body>()
        for (b in bodies) {
            if (b.pocketed) continue
            val speed = hypot(b.vx, b.vy)
            if (speed > 0) {
                val dec = FRICTION * DT
                if (speed <= dec) { b.vx = 0.0; b.vy = 0.0 } else {
                    val k = (speed - dec) / speed
                    b.vx *= k; b.vy *= k
                }
            }
            b.x += b.vx * DT
            b.y += b.vy * DT
            // cepler
            for (p in POCKETS) {
                if (hypot(b.x - p[0], b.y - p[1]) < POCKET_R) {
                    b.pocketed = true; b.vx = 0.0; b.vy = 0.0
                    dropped += b
                    break
                }
            }
            if (b.pocketed) continue
            // duvarlar
            if (b.x < b.r) { b.x = b.r; b.vx = abs(b.vx) * WALL_RESTITUTION }
            if (b.x > SIZE - b.r) { b.x = SIZE - b.r; b.vx = -abs(b.vx) * WALL_RESTITUTION }
            if (b.y < b.r) { b.y = b.r; b.vy = abs(b.vy) * WALL_RESTITUTION }
            if (b.y > SIZE - b.r) { b.y = SIZE - b.r; b.vy = -abs(b.vy) * WALL_RESTITUTION }
        }
        // çarpışmalar
        for (i in bodies.indices) {
            val a = bodies[i]
            if (a.pocketed) continue
            for (j in i + 1 until bodies.size) {
                val c = bodies[j]
                if (c.pocketed) continue
                val dx = c.x - a.x
                val dy = c.y - a.y
                val dist = hypot(dx, dy)
                val minD = a.r + c.r
                if (dist >= minD || dist == 0.0) continue
                val nx = dx / dist
                val ny = dy / dist
                // üst üste binmeyi kütleye göre ayır
                val overlap = minD - dist
                val total = a.m + c.m
                a.x -= nx * overlap * (c.m / total); a.y -= ny * overlap * (c.m / total)
                c.x += nx * overlap * (a.m / total); c.y += ny * overlap * (a.m / total)
                val rel = (a.vx - c.vx) * nx + (a.vy - c.vy) * ny
                if (rel <= 0) continue
                val impulse = (1 + DISC_RESTITUTION) * rel / (1 / a.m + 1 / c.m)
                a.vx -= impulse / a.m * nx; a.vy -= impulse / a.m * ny
                c.vx += impulse / c.m * nx; c.vy += impulse / c.m * ny
            }
        }
        return dropped
    }

    fun allStopped(bodies: List<Body>) = bodies.none { it.moving }
}

data class DiscSnapshot(val id: Int, val owner: Side?, val x: Double, val y: Double, val pocketed: Boolean)

data class DiscShot(val x: Double, val angle: Double, val power: Double) {
    init {
        require(power in 0.0..1.0) { "güç 0..1" }
    }
}

data class ShotResult(
    val frames: List<List<DiscSnapshot>>,
    val pocketedThisShot: List<Side?>,
    val after: DiscPoolState,
    val foul: Boolean,
)

data class DiscPoolState(
    val discs: List<DiscSnapshot> = initialDiscs(),
    val turn: Side = Side.P1,
    val pocketedP1: Int = 0,
    val pocketedP2: Int = 0,
    val shots: Int = 0,
) {
    val outcome: Outcome
        get() = when {
            pocketedP1 >= DiscPoolPhysics.DISCS_PER_SIDE -> Outcome.Win(Side.P1)
            pocketedP2 >= DiscPoolPhysics.DISCS_PER_SIDE -> Outcome.Win(Side.P2)
            else -> Outcome.Ongoing
        }

    fun baselineY(side: Side) = if (side == Side.P1) DiscPoolPhysics.BASELINE_P1 else DiscPoolPhysics.BASELINE_P2

    /** Atıcının konulabileceği x (başka diskin üstüne gelmesin diye kaydırılır). */
    fun clampStrikerX(x: Double): Double = x.coerceIn(DiscPoolPhysics.BASE_MIN_X, DiscPoolPhysics.BASE_MAX_X)

    /** Atışı simüle eder. [frameEvery] adımda bir kare kaydedilir (animasyon için). */
    fun shoot(shot: DiscShot, frameEvery: Int = 4, recordFrames: Boolean = true): ShotResult {
        check(outcome == Outcome.Ongoing) { "Oyun bitti" }
        val y = baselineY(turn)
        val speed = shot.power * DiscPoolPhysics.MAX_SPEED
        val striker = DiscPoolPhysics.Body(0, null, clampStrikerX(shot.x), y, cos(shot.angle) * speed, sin(shot.angle) * speed, DiscPoolPhysics.STRIKER_R, 1.6)
        val bodies = listOf(striker) + discs.filter { !it.pocketed }.map {
            DiscPoolPhysics.Body(it.id, it.owner, it.x, it.y, r = DiscPoolPhysics.DISC_R, m = 1.0)
        }
        val frames = mutableListOf<List<DiscSnapshot>>()
        val dropped = mutableListOf<DiscPoolPhysics.Body>()
        var stepCount = 0
        val maxSteps = 240 * 12
        while (stepCount < maxSteps) {
            dropped += DiscPoolPhysics.step(bodies)
            if (recordFrames && stepCount % frameEvery == 0) frames += bodies.map { DiscSnapshot(it.id, it.owner, it.x, it.y, it.pocketed) }
            stepCount++
            if (DiscPoolPhysics.allStopped(bodies)) break
        }
        if (recordFrames) frames += bodies.map { DiscSnapshot(it.id, it.owner, it.x, it.y, it.pocketed) }

        val foul = striker.pocketed
        var p1 = pocketedP1 + dropped.count { it.owner == Side.P1 }
        var p2 = pocketedP2 + dropped.count { it.owner == Side.P2 }
        val remaining = discs.filter { it.pocketed } + bodies.filter { it.owner != null }.map { DiscSnapshot(it.id, it.owner, it.x, it.y, it.pocketed) }
        var newDiscs = remaining.sortedBy { it.id }
        if (foul) {
            // Faul: atan oyuncunun cebe soktuğu disklerden biri ortaya döner.
            val mine = newDiscs.firstOrNull { it.owner == turn && it.pocketed }
            if (mine != null) {
                val spot = freeSpot(newDiscs)
                newDiscs = newDiscs.map { if (it.id == mine.id) it.copy(x = spot.first, y = spot.second, pocketed = false) else it }
                if (turn == Side.P1) p1-- else p2--
            }
        }
        val pottedOwn = dropped.any { it.owner == turn }
        val nextTurn = if (!foul && pottedOwn) turn else turn.other
        val after = DiscPoolState(newDiscs, nextTurn, p1, p2, shots + 1)
        return ShotResult(frames, dropped.map { it.owner }, after, foul)
    }

    private fun freeSpot(ds: List<DiscSnapshot>): Pair<Double, Double> {
        val c = DiscPoolPhysics.SIZE / 2
        for (ring in 0..6) for (k in 0 until maxOf(1, ring * 6)) {
            val a = if (ring == 0) 0.0 else 2 * PI * k / (ring * 6)
            val x = c + cos(a) * ring * DiscPoolPhysics.DISC_R * 2.1
            val y = c + sin(a) * ring * DiscPoolPhysics.DISC_R * 2.1
            if (ds.none { !it.pocketed && hypot(it.x - x, it.y - y) < DiscPoolPhysics.DISC_R * 2.05 }) return x to y
        }
        return c to c
    }

    companion object {
        fun initialDiscs(): List<DiscSnapshot> {
            val c = DiscPoolPhysics.SIZE / 2
            val d = DiscPoolPhysics.DISC_R * 2.05
            val out = mutableListOf<DiscSnapshot>()
            var id = 1
            // ortada 1 + iç halkada 6 + dış halkada 5 = 12 disk, renkler dönüşümlü
            val spots = mutableListOf(c to c)
            for (k in 0 until 6) spots += (c + cos(PI / 3 * k) * d) to (c + sin(PI / 3 * k) * d)
            for (k in 0 until 5) spots += (c + cos(PI / 3 * k + PI / 6) * d * sqrt(3.0)) to (c + sin(PI / 3 * k + PI / 6) * d * sqrt(3.0))
            spots.forEachIndexed { i, (x, y) -> out += DiscSnapshot(id++, if (i % 2 == 0) Side.P1 else Side.P2, x, y, false) }
            return out
        }
    }
}

object DiscPoolAi {
    /** Aday atışları deterministik fizikte deneyip en iyisini seçer. */
    fun choose(state: DiscPoolState, difficulty: Difficulty, random: Random = Random.Default): DiscShot {
        val me = state.turn
        val tries = when (difficulty) { Difficulty.EASY -> 3; Difficulty.MEDIUM -> 8; Difficulty.HARD -> 16 }
        val y = state.baselineY(me)
        val targets = state.discs.filter { !it.pocketed && it.owner == me }.ifEmpty { state.discs.filter { !it.pocketed } }
        var best: DiscShot? = null
        var bestScore = Double.NEGATIVE_INFINITY
        repeat(tries) {
            val x = DiscPoolPhysics.BASE_MIN_X + random.nextDouble() * (DiscPoolPhysics.BASE_MAX_X - DiscPoolPhysics.BASE_MIN_X)
            val t = targets.pick(random)
            val base = StrictMath.atan2(t.y - y, t.x - x)
            val spread = when (difficulty) { Difficulty.EASY -> 0.5; Difficulty.MEDIUM -> 0.34; Difficulty.HARD -> 0.22 }
            val angle = base + (random.nextDouble() - 0.5) * spread
            val power = 0.45 + random.nextDouble() * 0.55
            val shot = DiscShot(x, angle, power)
            val r = state.shoot(shot, recordFrames = false)
            var score = 0.0
            score += r.pocketedThisShot.count { it == me } * 10.0
            score -= r.pocketedThisShot.count { it == me.other } * 7.0
            if (r.foul) score -= 14.0
            score += random.nextDouble() * if (difficulty == Difficulty.EASY) 12.0 else 0.5
            if (score > bestScore) { bestScore = score; best = shot }
        }
        return best!!
    }
}
