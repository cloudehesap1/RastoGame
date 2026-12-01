package com.rasto.engine

import kotlin.random.Random

/** XOX (3x3). Hücre indeksleri 0..8, soldan sağa / yukarıdan aşağı. */
data class XoxState(
    val cells: List<Side?> = List(9) { null },
    val turn: Side = Side.P1,
) {
    val winLine: List<Int>? get() = LINES.firstOrNull { (a, b, c) -> cells[a] != null && cells[a] == cells[b] && cells[a] == cells[c] }

    val outcome: Outcome
        get() {
            winLine?.let { return Outcome.Win(cells[it[0]]!!) }
            return if (cells.all { it != null }) Outcome.Draw else Outcome.Ongoing
        }

    fun legalMoves(): List<Int> = if (outcome != Outcome.Ongoing) emptyList() else cells.indices.filter { cells[it] == null }

    fun play(index: Int): XoxState {
        require(index in legalMoves()) { "Geçersiz hamle: $index" }
        return copy(cells = cells.toMutableList().also { it[index] = turn }, turn = turn.other)
    }

    companion object {
        val LINES = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6),
        )
    }
}

object XoxAi {
    fun choose(state: XoxState, difficulty: Difficulty, random: Random = Random.Default): Int {
        val moves = state.legalMoves()
        val mistake = when (difficulty) { Difficulty.EASY -> 0.6; Difficulty.MEDIUM -> 0.2; Difficulty.HARD -> 0.0 }
        if (random.nextDouble() < mistake) return moves.pick(random)
        val me = state.turn
        val scored = moves.map { it to -negamax(state.play(it), me.other) }
        val best = scored.maxOf { it.second }
        return scored.filter { it.second == best }.map { it.first }.pick(random)
    }

    private fun negamax(s: XoxState, toMove: Side): Int = when (val o = s.outcome) {
        is Outcome.Win -> if (o.side == toMove) 10 - s.cells.count { it != null } else -(10 - s.cells.count { it != null })
        Outcome.Draw -> 0
        Outcome.Ongoing -> s.legalMoves().maxOf { -negamax(s.play(it), toMove.other) }
    }
}
