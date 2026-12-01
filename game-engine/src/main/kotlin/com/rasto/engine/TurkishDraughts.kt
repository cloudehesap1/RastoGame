package com.rasto.engine

import kotlin.math.abs
import kotlin.random.Random

/**
 * Türk Daması kuralları:
 * - 8x8 tahta, her oyuncunun 16 taşı (P1: satır 5–6, P2: satır 1–2; satır 0 en üst).
 * - Taş (pul) ileri veya yana bir kare gider, geri gidemez.
 * - Dama (kral) yatay/dikey istediği kadar gider ("uçan dama").
 * - Taş almak zorunludur ve en çok taş alan hamle seçilmelidir.
 * - Alınan taş hemen tahtadan kalkar; dama bir alış sırasında 180° geri dönemez.
 * - Son sıraya ulaşan pul hamle bitince dama olur.
 * - Taşı kalmayan ya da hamlesi olmayan kaybeder. 50 hamle boyunca taş alınmaz ve pul ilerlemezse berabere.
 */
data class DamaPiece(val side: Side, val king: Boolean = false)

data class DamaMove(val path: List<Int>, val captured: List<Int>) {
    val from: Int get() = path.first()
    val to: Int get() = path.last()
}

data class DamaState(
    val board: List<DamaPiece?> = initialBoard(),
    val turn: Side = Side.P1,
    val quietPlies: Int = 0,
) {
    operator fun get(sq: Int): DamaPiece? = board[sq]

    private val cachedMoves: List<DamaMove> by lazy { generateMoves() }

    fun legalMoves(): List<DamaMove> = cachedMoves

    val outcome: Outcome
        get() = when {
            board.none { it?.side == turn } || cachedMoves.isEmpty() -> Outcome.Win(turn.other)
            board.none { it?.side == turn.other } -> Outcome.Win(turn)
            quietPlies >= 100 -> Outcome.Draw
            else -> Outcome.Ongoing
        }

    fun play(move: DamaMove): DamaState {
        require(move in cachedMoves) { "Geçersiz hamle" }
        val b = board.toMutableList()
        val piece = b[move.from]!!
        b[move.from] = null
        move.captured.forEach { b[it] = null }
        val promote = !piece.king && row(move.to) == promotionRow(piece.side)
        b[move.to] = if (promote) piece.copy(king = true) else piece
        val progress = move.captured.isNotEmpty() || !piece.king
        return DamaState(b, turn.other, if (progress) 0 else quietPlies + 1)
    }

    private fun generateMoves(): List<DamaMove> {
        val captures = mutableListOf<DamaMove>()
        val scratch = board.toMutableList() // arama sırasında değiştirilip geri yüklenir
        for (sq in 0 until 64) {
            val p = board[sq] ?: continue
            if (p.side != turn) continue
            collectCaptures(scratch, sq, p, listOf(sq), emptyList(), null, captures)
        }
        if (captures.isNotEmpty()) {
            val max = captures.maxOf { it.captured.size }
            return captures.filter { it.captured.size == max }.distinct()
        }
        val moves = mutableListOf<DamaMove>()
        for (sq in 0 until 64) {
            val p = board[sq] ?: continue
            if (p.side != turn) continue
            for ((dr, dc) in directions(p)) {
                var r = row(sq) + dr
                var c = col(sq) + dc
                while (r in 0..7 && c in 0..7 && board[idx(r, c)] == null) {
                    moves += DamaMove(listOf(sq, idx(r, c)), emptyList())
                    if (!p.king) break
                    r += dr; c += dc
                }
            }
        }
        return moves
    }

    private fun collectCaptures(
        b: MutableList<DamaPiece?>,
        sq: Int,
        piece: DamaPiece,
        path: List<Int>,
        taken: List<Int>,
        lastDir: Pair<Int, Int>?,
        out: MutableList<DamaMove>,
    ) {
        var extended = false
        for (dir in directions(piece)) {
            val (dr, dc) = dir
            if (lastDir != null && dr == -lastDir.first && dc == -lastDir.second) continue // 180° dönüş yasak
            var r = row(sq) + dr
            var c = col(sq) + dc
            if (piece.king) {
                while (r in 0..7 && c in 0..7 && b[idx(r, c)] == null) { r += dr; c += dc }
            }
            if (r !in 0..7 || c !in 0..7) continue
            val victim = b[idx(r, c)] ?: continue
            if (victim.side == piece.side) continue
            val victimSq = idx(r, c)
            var lr = r + dr
            var lc = c + dc
            while (lr in 0..7 && lc in 0..7 && b[idx(lr, lc)] == null) {
                val land = idx(lr, lc)
                b[victimSq] = null
                b[sq] = null
                b[land] = piece
                extended = true
                collectCaptures(b, land, piece, path + land, taken + victimSq, dir, out)
                b[land] = null
                b[sq] = piece
                b[victimSq] = victim
                if (!piece.king) break
                lr += dr; lc += dc
            }
        }
        if (!extended && taken.isNotEmpty()) out += DamaMove(path, taken)
    }

    private fun directions(p: DamaPiece): List<Pair<Int, Int>> {
        val fwd = if (p.side == Side.P1) -1 else 1
        return if (p.king) listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1) else listOf(fwd to 0, 0 to -1, 0 to 1)
    }

    companion object {
        fun row(sq: Int) = sq / 8
        fun col(sq: Int) = sq % 8
        fun idx(r: Int, c: Int) = r * 8 + c
        fun promotionRow(side: Side) = if (side == Side.P1) 0 else 7

        fun initialBoard(): List<DamaPiece?> = List(64) { sq ->
            when (row(sq)) {
                1, 2 -> DamaPiece(Side.P2)
                5, 6 -> DamaPiece(Side.P1)
                else -> null
            }
        }
    }
}

object DamaAi {
    fun choose(state: DamaState, difficulty: Difficulty, random: Random = Random.Default): DamaMove {
        val moves = state.legalMoves()
        if (moves.size == 1) return moves[0]
        val depth = when (difficulty) { Difficulty.EASY -> 1; Difficulty.MEDIUM -> 3; Difficulty.HARD -> 4 }
        if (difficulty == Difficulty.EASY && random.nextDouble() < 0.35) return moves.pick(random)
        var best = Int.MIN_VALUE
        val bests = mutableListOf<DamaMove>()
        for (m in moves) {
            val v = -search(state.play(m), depth - 1, -1_000_000, 1_000_000)
            if (v > best) { best = v; bests.clear(); bests += m } else if (v == best) bests += m
        }
        return bests.pick(random)
    }

    private fun search(s: DamaState, depth: Int, alphaIn: Int, beta: Int): Int {
        when (val o = s.outcome) {
            is Outcome.Win -> return if (o.side == s.turn) 100_000 + depth else -100_000 - depth
            Outcome.Draw -> return 0
            Outcome.Ongoing -> {}
        }
        if (depth <= 0) return evaluate(s)
        var alpha = alphaIn
        val moves = s.legalMoves().sortedByDescending { it.captured.size }
        for (m in moves) {
            val v = -search(s.play(m), depth - 1, -beta, -alpha)
            if (v > alpha) alpha = v
            if (alpha >= beta) break
        }
        return alpha
    }

    private fun evaluate(s: DamaState): Int {
        var score = 0
        for (sq in 0 until 64) {
            val p = s[sq] ?: continue
            val advance = if (p.side == Side.P1) 7 - DamaState.row(sq) else DamaState.row(sq)
            val centre = 3 - minOf(abs(3 - DamaState.col(sq)), abs(4 - DamaState.col(sq)))
            val v = if (p.king) 450 else 100 + advance * 6 + centre * 2
            score += if (p.side == s.turn) v else -v
        }
        return score
    }
}
