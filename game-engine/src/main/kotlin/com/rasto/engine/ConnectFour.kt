package com.rasto.engine

import kotlin.random.Random

/** Connect Four: 7 sütun x 6 satır. Satır 0 en üst. */
data class C4State(
    val cells: List<Side?> = List(COLS * ROWS) { null },
    val turn: Side = Side.P1,
    val lastMove: Int? = null,
) {
    operator fun get(row: Int, col: Int): Side? = cells[row * COLS + col]

    fun legalMoves(): List<Int> = if (outcome != Outcome.Ongoing) emptyList() else (0 until COLS).filter { this[0, it] == null }

    /** Taşın düşeceği satır (dolu sütunda -1). */
    fun dropRow(col: Int): Int = (ROWS - 1 downTo 0).firstOrNull { this[it, col] == null } ?: -1

    fun play(col: Int): C4State {
        require(col in 0 until COLS && this[0, col] == null) { "Geçersiz sütun: $col" }
        val row = dropRow(col)
        val idx = row * COLS + col
        return copy(cells = cells.toMutableList().also { it[idx] = turn }, turn = turn.other, lastMove = idx)
    }

    val winLine: List<Int>? get() = findLine()

    val outcome: Outcome
        get() {
            findLine()?.let { return Outcome.Win(cells[it[0]]!!) }
            return if (cells.all { it != null }) Outcome.Draw else Outcome.Ongoing
        }

    private fun findLine(): List<Int>? {
        for (line in ALL_LINES) {
            val s = cells[line[0]] ?: continue
            if (line.all { cells[it] == s }) return line
        }
        return null
    }

    companion object {
        const val COLS = 7
        const val ROWS = 6

        val ALL_LINES: List<List<Int>> = buildList {
            val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
            for (r in 0 until ROWS) for (c in 0 until COLS) for ((dr, dc) in dirs) {
                val pts = (0 until 4).map { (r + dr * it) to (c + dc * it) }
                if (pts.all { (rr, cc) -> rr in 0 until ROWS && cc in 0 until COLS }) add(pts.map { (rr, cc) -> rr * COLS + cc })
            }
        }
    }
}

object C4Ai {
    private val ORDER = listOf(3, 2, 4, 1, 5, 0, 6)

    fun choose(state: C4State, difficulty: Difficulty, random: Random = Random.Default): Int {
        val moves = state.legalMoves()
        val depth = when (difficulty) { Difficulty.EASY -> 1; Difficulty.MEDIUM -> 4; Difficulty.HARD -> 6 }
        if (difficulty == Difficulty.EASY && random.nextDouble() < 0.4) return moves.pick(random)
        var best = Int.MIN_VALUE
        val bestMoves = mutableListOf<Int>()
        for (m in ORDER.filter { it in moves }) {
            val v = -search(state.play(m), depth - 1, -1_000_000, 1_000_000)
            if (v > best) { best = v; bestMoves.clear(); bestMoves += m } else if (v == best) bestMoves += m
        }
        return bestMoves.pick(random)
    }

    /** Negamax, alfa-beta. Değer, hamle sırası gelen taraf açısındandır. */
    private fun search(s: C4State, depth: Int, alphaIn: Int, beta: Int): Int {
        when (val o = s.outcome) {
            is Outcome.Win -> return if (o.side == s.turn) 100_000 + depth else -100_000 - depth
            Outcome.Draw -> return 0
            Outcome.Ongoing -> {}
        }
        if (depth <= 0) return evaluate(s, s.turn)
        var alpha = alphaIn
        for (m in ORDER) {
            if (s[0, m] != null) continue
            val v = -search(s.play(m), depth - 1, -beta, -alpha)
            if (v > alpha) alpha = v
            if (alpha >= beta) break
        }
        return alpha
    }

    private fun evaluate(s: C4State, me: Side): Int {
        var score = 0
        for (r in 0 until C4State.ROWS) if (s[r, 3] == me) score += 3 else if (s[r, 3] == me.other) score -= 3
        for (line in C4State.ALL_LINES) {
            var mine = 0
            var theirs = 0
            for (i in line) when (s.cells[i]) { me -> mine++; me.other -> theirs++; else -> {} }
            if (theirs == 0) score += when (mine) { 3 -> 50; 2 -> 5; else -> 0 }
            if (mine == 0) score -= when (theirs) { 3 -> 60; 2 -> 5; else -> 0 }
        }
        return score
    }
}
