package com.rasto.engine

import kotlin.random.Random

/**
 * Satranç kuralları (tam): rok, geçerken alma, terfi, şah, mat, pat,
 * 50 hamle kuralı ve yetersiz materyal beraberliği.
 *
 * Kareler 0..63: a1 = 0, h1 = 7, a8 = 56. P1 = beyaz (aşağıda), P2 = siyah.
 * Taş kodları: 1 piyon, 2 at, 3 fil, 4 kale, 5 vezir, 6 şah; beyaz pozitif, siyah negatif.
 */
data class ChessMove(val from: Int, val to: Int, val promotion: Int = 0) {
    override fun toString(): String = "${sqName(from)}${sqName(to)}${if (promotion != 0) "=$promotion" else ""}"

    companion object {
        fun sqName(sq: Int) = "${'a' + sq % 8}${1 + sq / 8}"
    }
}

class ChessState private constructor(
    private val b: IntArray,
    val turn: Side,
    /** bit 0: beyaz kısa, 1: beyaz uzun, 2: siyah kısa, 3: siyah uzun */
    val castling: Int,
    val epSquare: Int,
    val halfmoveClock: Int,
    val lastMove: ChessMove?,
) {
    operator fun get(sq: Int): Int = b[sq]

    private val sign: Int get() = if (turn == Side.P1) 1 else -1

    private val legal: List<ChessMove> by lazy {
        pseudoMoves().filter { m ->
            val next = make(m)
            !next.isAttacked(next.kingSquare(sign), -sign)
        }
    }

    fun legalMoves(): List<ChessMove> = legal

    fun inCheck(): Boolean = isAttacked(kingSquare(sign), -sign)

    val outcome: Outcome
        get() = when {
            legal.isEmpty() -> if (inCheck()) Outcome.Win(turn.other) else Outcome.Draw
            halfmoveClock >= 100 -> Outcome.Draw
            insufficientMaterial() -> Outcome.Draw
            else -> Outcome.Ongoing
        }

    fun play(move: ChessMove): ChessState {
        require(move in legal) { "Geçersiz hamle: $move" }
        return make(move)
    }

    fun kingSquare(s: Int): Int = (0 until 64).first { b[it] == 6 * s }

    private fun make(m: ChessMove): ChessState {
        val nb = b.copyOf()
        val piece = nb[m.from]
        val abs = kotlin.math.abs(piece)
        val s = if (piece > 0) 1 else -1
        var captured = nb[m.to]
        nb[m.to] = piece
        nb[m.from] = 0
        // geçerken alma
        if (abs == 1 && m.to == epSquare) {
            val victim = m.to - 8 * s
            captured = nb[victim]
            nb[victim] = 0
        }
        // terfi
        if (abs == 1 && (m.to / 8 == 7 || m.to / 8 == 0)) nb[m.to] = s * (if (m.promotion == 0) 5 else m.promotion)
        // rok: kaleyi taşı
        if (abs == 6 && kotlin.math.abs(m.to - m.from) == 2) {
            if (m.to > m.from) { nb[m.from + 1] = nb[m.from + 3]; nb[m.from + 3] = 0 } else { nb[m.from - 1] = nb[m.from - 4]; nb[m.from - 4] = 0 }
        }
        var c = castling
        if (abs == 6) c = c and (if (s > 0) 0b1100 else 0b0011)
        fun clearRook(sq: Int) {
            when (sq) { 7 -> c = c and 0b1110; 0 -> c = c and 0b1101; 63 -> c = c and 0b1011; 56 -> c = c and 0b0111 }
        }
        clearRook(m.from)
        clearRook(m.to)
        val ep = if (abs == 1 && kotlin.math.abs(m.to - m.from) == 16) (m.from + m.to) / 2 else -1
        val clock = if (abs == 1 || captured != 0) 0 else halfmoveClock + 1
        return ChessState(nb, turn.other, c, ep, clock, m)
    }

    private fun pseudoMoves(): List<ChessMove> {
        val out = ArrayList<ChessMove>(48)
        val s = sign
        for (sq in 0 until 64) {
            val p = b[sq]
            if (p == 0 || (p > 0) != (s > 0)) continue
            val r = sq / 8
            val f = sq % 8
            when (kotlin.math.abs(p)) {
                1 -> {
                    val one = sq + 8 * s
                    val lastRank = if (s > 0) 7 else 0
                    fun addPawn(to: Int) {
                        if (to / 8 == lastRank) listOf(5, 4, 3, 2).forEach { out += ChessMove(sq, to, it) } else out += ChessMove(sq, to)
                    }
                    if (one in 0..63 && b[one] == 0) {
                        addPawn(one)
                        val startRank = if (s > 0) 1 else 6
                        val two = sq + 16 * s
                        if (r == startRank && b[two] == 0) out += ChessMove(sq, two)
                    }
                    for (df in intArrayOf(-1, 1)) {
                        val nf = f + df
                        if (nf !in 0..7) continue
                        val to = one + df
                        if (to !in 0..63) continue
                        if ((b[to] != 0 && (b[to] > 0) != (s > 0)) || to == epSquare) addPawn(to)
                    }
                }
                2 -> steps(sq, KNIGHT, false, out)
                3 -> steps(sq, BISHOP, true, out)
                4 -> steps(sq, ROOK, true, out)
                5 -> steps(sq, QUEEN, true, out)
                6 -> {
                    steps(sq, QUEEN, false, out)
                    val home = if (s > 0) 4 else 60
                    if (sq == home && !isAttacked(home, -s)) {
                        val kBit = if (s > 0) 1 else 4
                        val qBit = if (s > 0) 2 else 8
                        if (castling and kBit != 0 && b[home + 1] == 0 && b[home + 2] == 0 && b[home + 3] == 4 * s &&
                            !isAttacked(home + 1, -s) && !isAttacked(home + 2, -s)
                        ) out += ChessMove(home, home + 2)
                        if (castling and qBit != 0 && b[home - 1] == 0 && b[home - 2] == 0 && b[home - 3] == 0 && b[home - 4] == 4 * s &&
                            !isAttacked(home - 1, -s) && !isAttacked(home - 2, -s)
                        ) out += ChessMove(home, home - 2)
                    }
                }
            }
        }
        return out
    }

    private fun steps(sq: Int, dirs: Array<IntArray>, slide: Boolean, out: MutableList<ChessMove>) {
        val p = b[sq]
        for (d in dirs) {
            var r = sq / 8 + d[0]
            var f = sq % 8 + d[1]
            while (r in 0..7 && f in 0..7) {
                val to = r * 8 + f
                val t = b[to]
                if (t == 0) out += ChessMove(sq, to)
                else { if ((t > 0) != (p > 0)) out += ChessMove(sq, to); break }
                if (!slide) break
                r += d[0]; f += d[1]
            }
        }
    }

    /** [sq] karesi [bySign] tarafından tehdit ediliyor mu? */
    fun isAttacked(sq: Int, bySign: Int): Boolean {
        val r = sq / 8
        val f = sq % 8
        // piyon
        val pr = r - bySign
        if (pr in 0..7) for (df in intArrayOf(-1, 1)) {
            val pf = f + df
            if (pf in 0..7 && b[pr * 8 + pf] == bySign) return true
        }
        for (d in KNIGHT) {
            val rr = r + d[0]; val ff = f + d[1]
            if (rr in 0..7 && ff in 0..7 && b[rr * 8 + ff] == 2 * bySign) return true
        }
        for (d in QUEEN) {
            val rr = r + d[0]; val ff = f + d[1]
            if (rr in 0..7 && ff in 0..7 && b[rr * 8 + ff] == 6 * bySign) return true
        }
        for ((dirs, kinds) in listOf(ROOK to intArrayOf(4, 5), BISHOP to intArrayOf(3, 5))) {
            for (d in dirs) {
                var rr = r + d[0]
                var ff = f + d[1]
                while (rr in 0..7 && ff in 0..7) {
                    val t = b[rr * 8 + ff]
                    if (t != 0) {
                        if (t * bySign > 0 && kotlin.math.abs(t) in kinds) return true
                        break
                    }
                    rr += d[0]; ff += d[1]
                }
            }
        }
        return false
    }

    private fun insufficientMaterial(): Boolean {
        val pieces = b.filter { it != 0 && kotlin.math.abs(it) != 6 }
        if (pieces.isEmpty()) return true
        return pieces.size == 1 && kotlin.math.abs(pieces[0]) in intArrayOf(2, 3)
    }

    companion object {
        private val KNIGHT = arrayOf(intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(-1, 2), intArrayOf(-2, 1), intArrayOf(1, -2), intArrayOf(2, -1), intArrayOf(-1, -2), intArrayOf(-2, -1))
        private val BISHOP = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        private val ROOK = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        private val QUEEN = BISHOP + ROOK

        fun initial(): ChessState {
            val b = IntArray(64)
            val back = intArrayOf(4, 2, 3, 5, 6, 3, 2, 4)
            for (f in 0..7) {
                b[f] = back[f]; b[8 + f] = 1
                b[48 + f] = -1; b[56 + f] = -back[f]
            }
            return ChessState(b, Side.P1, 0b1111, -1, 0, null)
        }

        /** Test ve bulmacalar için: FEN'in ilk dört alanı. */
        fun fromFen(fen: String): ChessState {
            val parts = fen.trim().split(" ")
            val b = IntArray(64)
            var r = 7
            var f = 0
            for (ch in parts[0]) {
                when {
                    ch == '/' -> { r--; f = 0 }
                    ch.isDigit() -> f += ch.digitToInt()
                    else -> {
                        val v = when (ch.lowercaseChar()) { 'p' -> 1; 'n' -> 2; 'b' -> 3; 'r' -> 4; 'q' -> 5; else -> 6 }
                        b[r * 8 + f] = if (ch.isUpperCase()) v else -v
                        f++
                    }
                }
            }
            val turn = if (parts.getOrNull(1) == "b") Side.P2 else Side.P1
            val cs = parts.getOrNull(2) ?: "-"
            var c = 0
            if ('K' in cs) c = c or 1
            if ('Q' in cs) c = c or 2
            if ('k' in cs) c = c or 4
            if ('q' in cs) c = c or 8
            val epStr = parts.getOrNull(3) ?: "-"
            val ep = if (epStr == "-") -1 else (epStr[0] - 'a') + (epStr[1].digitToInt() - 1) * 8
            return ChessState(b, turn, c, ep, 0, null)
        }
    }
}

object ChessAi {
    private val VALUE = intArrayOf(0, 100, 320, 330, 500, 900, 0)

    fun choose(state: ChessState, difficulty: Difficulty, random: Random = Random.Default): ChessMove {
        val moves = state.legalMoves()
        if (difficulty == Difficulty.EASY && random.nextDouble() < 0.3) return moves.pick(random)
        val depth = when (difficulty) { Difficulty.EASY -> 1; Difficulty.MEDIUM -> 2; Difficulty.HARD -> 3 }
        var best = Int.MIN_VALUE
        val bests = mutableListOf<ChessMove>()
        for (m in ordered(state, moves)) {
            val v = -search(state.play(m), depth - 1, -10_000_000, 10_000_000)
            if (v > best) { best = v; bests.clear(); bests += m } else if (v == best) bests += m
        }
        return bests.pick(random)
    }

    private fun ordered(s: ChessState, moves: List<ChessMove>) =
        moves.sortedByDescending { kotlin.math.abs(s[it.to]) * 10 - kotlin.math.abs(s[it.from]) + if (it.promotion == 5) 50 else 0 }

    private fun search(s: ChessState, depth: Int, alphaIn: Int, beta: Int): Int {
        when (val o = s.outcome) {
            is Outcome.Win -> return -1_000_000 - depth // sırası gelen mat oldu
            Outcome.Draw -> return 0
            Outcome.Ongoing -> {}
        }
        if (depth <= 0) return quiesce(s, alphaIn, beta, 3)
        var alpha = alphaIn
        for (m in ordered(s, s.legalMoves())) {
            val v = -search(s.play(m), depth - 1, -beta, -alpha)
            if (v > alpha) alpha = v
            if (alpha >= beta) break
        }
        return alpha
    }

    /** Sadece alışlar üzerinden kısa arama: "ufuk etkisi"ni azaltır. */
    private fun quiesce(s: ChessState, alphaIn: Int, beta: Int, depth: Int): Int {
        val stand = evaluate(s)
        if (depth == 0 || stand >= beta) return stand
        var alpha = maxOf(alphaIn, stand)
        val captures = s.legalMoves().filter { s[it.to] != 0 }
        for (m in ordered(s, captures)) {
            val v = -quiesce(s.play(m), -beta, -alpha, depth - 1)
            if (v > alpha) alpha = v
            if (alpha >= beta) break
        }
        return alpha
    }

    private fun evaluate(s: ChessState): Int {
        var score = 0
        val me = if (s.turn == Side.P1) 1 else -1
        for (sq in 0 until 64) {
            val p = s[sq]
            if (p == 0) continue
            val a = kotlin.math.abs(p)
            val r = sq / 8
            val f = sq % 8
            val rankFromOwn = if (p > 0) r else 7 - r
            val centre = 3 - minOf(kotlin.math.abs(3 - f), kotlin.math.abs(4 - f)) + 3 - minOf(kotlin.math.abs(3 - r), kotlin.math.abs(4 - r))
            var v = VALUE[a]
            v += when (a) {
                1 -> rankFromOwn * 8 + if (f in 3..4) rankFromOwn * 4 else 0
                2, 3 -> centre * 6
                5 -> centre * 2
                6 -> if (rankFromOwn == 0 && f in intArrayOf(1, 2, 6)) 20 else -centre * 3
                else -> 0
            }
            score += if (p * me > 0) v else -v
        }
        return score
    }
}
