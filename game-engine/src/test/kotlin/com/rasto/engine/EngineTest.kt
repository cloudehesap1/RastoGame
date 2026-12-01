package com.rasto.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class XoxTest {
    @Test fun detectsWinAndDraw() {
        var s = XoxState()
        for (m in listOf(0, 3, 1, 4, 2)) s = s.play(m)
        assertEquals(Outcome.Win(Side.P1), s.outcome)
        assertEquals(listOf(0, 1, 2), s.winLine)
        assertTrue(s.legalMoves().isEmpty())
    }

    @Test fun hardAiNeverLoses() {
        val rnd = Random(1)
        repeat(30) {
            var s = XoxState()
            while (s.outcome == Outcome.Ongoing) {
                s = if (s.turn == Side.P1) s.play(s.legalMoves().pick(rnd)) else s.play(XoxAi.choose(s, Difficulty.HARD, rnd))
            }
            assertNotEquals(Outcome.Win(Side.P1), s.outcome)
        }
    }

    @Test fun aiTakesImmediateWin() {
        var s = XoxState()
        for (m in listOf(0, 3, 1, 4, 8)) s = s.play(m) // P2 sırada, 5 ile kazanır
        assertEquals(5, XoxAi.choose(s, Difficulty.HARD, Random(0)))
    }
}

class ConnectFourTest {
    @Test fun verticalWin() {
        var s = C4State()
        for (m in listOf(0, 1, 0, 1, 0, 1, 0)) s = s.play(m)
        assertEquals(Outcome.Win(Side.P1), s.outcome)
    }

    @Test fun diagonalWin() {
        var s = C4State()
        for (m in listOf(0, 1, 1, 2, 2, 3, 2, 3, 3, 6, 3)) s = s.play(m)
        assertEquals(Outcome.Win(Side.P1), s.outcome)
    }

    @Test fun aiBlocksThreat() {
        var s = C4State()
        for (m in listOf(0, 6, 1, 6, 2)) s = s.play(m) // P1 0,1,2 dizdi; P2 3'ü kapatmalı
        assertEquals(3, C4Ai.choose(s, Difficulty.MEDIUM, Random(0)))
    }

    @Test fun fullColumnRejected() {
        var s = C4State()
        repeat(6) { s = s.play(0) }
        assertFalse(0 in s.legalMoves())
    }
}

class RpsTest {
    @Test fun bestOfThree() {
        var s = RpsState()
        s = s.play(Hand.ROCK, Hand.SCISSORS)
        s = s.play(Hand.ROCK, Hand.ROCK)
        assertEquals(Outcome.Ongoing, s.outcome)
        s = s.play(Hand.PAPER, Hand.ROCK)
        assertEquals(Outcome.Win(Side.P1), s.outcome)
    }
}

class DamaTest {
    private fun board(vararg pieces: Pair<Int, DamaPiece>): List<DamaPiece?> =
        MutableList<DamaPiece?>(64) { null }.also { b -> pieces.forEach { (sq, p) -> b[sq] = p } }

    @Test fun openingHasOnlyForwardMoves() {
        val s = DamaState()
        // Başlangıçta sadece 5. satırdaki 8 pul ileri gidebilir (yanlar dolu)
        assertEquals(8, s.legalMoves().size)
        assertTrue(s.legalMoves().all { DamaState.row(it.to) == 4 })
    }

    @Test fun captureIsMandatoryAndMaximal() {
        // P1 pulu d4 (r4,c3). Önünde iki farklı alış: tek alış veya iki alış -> iki alış zorunlu
        val me = DamaState.idx(4, 3)
        val b = board(
            me to DamaPiece(Side.P1),
            DamaState.idx(3, 3) to DamaPiece(Side.P2), // ileride
            DamaState.idx(1, 3) to DamaPiece(Side.P2), // ikinci alış
            DamaState.idx(4, 4) to DamaPiece(Side.P2), // yanda tek alış
            DamaState.idx(7, 7) to DamaPiece(Side.P1),
        )
        val s = DamaState(b, Side.P1)
        val moves = s.legalMoves()
        assertTrue(moves.isNotEmpty())
        assertTrue(moves.all { it.captured.size == 2 })
        val after = s.play(moves.first())
        assertEquals(null, after[DamaState.idx(3, 3)])
        assertEquals(null, after[DamaState.idx(1, 3)])
    }

    @Test fun menCannotMoveBackward() {
        val me = DamaState.idx(4, 3)
        val s = DamaState(board(me to DamaPiece(Side.P1), 0 to DamaPiece(Side.P2)), Side.P1)
        assertTrue(s.legalMoves().none { DamaState.row(it.to) > 4 })
    }

    @Test fun promotionAndFlyingKing() {
        val me = DamaState.idx(1, 0)
        var s = DamaState(board(me to DamaPiece(Side.P1), DamaState.idx(7, 7) to DamaPiece(Side.P2)), Side.P1)
        s = s.play(s.legalMoves().first { it.to == DamaState.idx(0, 0) })
        assertTrue(s[DamaState.idx(0, 0)]!!.king)
        s = s.play(s.legalMoves().first())
        // Dama tüm sıra/sütun boyunca gidebilir
        assertTrue(s.legalMoves().any { it.to == DamaState.idx(6, 0) || it.to == DamaState.idx(0, 6) })
    }

    @Test fun aiGamesTerminate() {
        val rnd = Random(3)
        var s = DamaState()
        var plies = 0
        while (s.outcome == Outcome.Ongoing && plies < 400) {
            s = s.play(DamaAi.choose(s, Difficulty.EASY, rnd)); plies++
        }
        assertTrue(plies > 10)
    }
}

class ChessTest {
    private fun perft(s: ChessState, depth: Int): Long =
        if (depth == 0) 1 else s.legalMoves().sumOf { perft(s.play(it), depth - 1) }

    @Test fun perftStartPosition() {
        val s = ChessState.initial()
        assertEquals(20L, perft(s, 1))
        assertEquals(400L, perft(s, 2))
        assertEquals(8902L, perft(s, 3))
    }

    @Test fun perftKiwipete() {
        // Rok, geçerken alma ve terfiyi yoğun içeren standart test konumu
        val s = ChessState.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq -")
        assertEquals(48L, perft(s, 1))
        assertEquals(2039L, perft(s, 2))
    }

    @Test fun perftPosition3() {
        val s = ChessState.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - -")
        assertEquals(14L, perft(s, 1))
        assertEquals(191L, perft(s, 2))
        assertEquals(2812L, perft(s, 3))
    }

    @Test fun foolsMate() {
        var s = ChessState.initial()
        for ((f, t) in listOf(13 to 21, 52 to 36, 14 to 30, 59 to 31)) s = s.play(ChessMove(f, t))
        assertEquals(Outcome.Win(Side.P2), s.outcome)
    }

    @Test fun aiFindsMateInOne() {
        val s = ChessState.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - -")
        val m = ChessAi.choose(s, Difficulty.MEDIUM, Random(0))
        assertEquals(ChessMove(0, 56), m)
    }
}

class DiscPoolTest {
    @Test fun initialSetup() {
        val s = DiscPoolState()
        assertEquals(6, s.discs.count { it.owner == Side.P1 })
        assertEquals(6, s.discs.count { it.owner == Side.P2 })
    }

    @Test fun shotIsDeterministicAndStops() {
        val s = DiscPoolState()
        val shot = DiscShot(50.0, -Math.PI / 2, 0.9)
        val a = s.shoot(shot)
        val b = s.shoot(shot)
        assertEquals(a.after, b.after)
        assertTrue(a.frames.size > 10)
        assertTrue(a.frames.size < 240 * 12)
    }

    @Test fun turnPassesWhenNothingPotted() {
        val s = DiscPoolState()
        val r = s.shoot(DiscShot(20.0, 0.0, 0.05)) // neredeyse hiç güç yok
        assertEquals(Side.P2, r.after.turn)
        assertFalse(r.foul)
    }

    @Test fun aiReturnsValidShot() {
        val shot = DiscPoolAi.choose(DiscPoolState(), Difficulty.MEDIUM, Random(1))
        assertTrue(shot.power in 0.0..1.0)
    }

    @Test fun randomGamesEventuallyEnd() {
        val rnd = Random(9)
        var s = DiscPoolState()
        var shots = 0
        while (s.outcome == Outcome.Ongoing && shots < 300) {
            s = s.shoot(DiscPoolAi.choose(s, Difficulty.HARD, rnd), recordFrames = false).after; shots++
        }
        assertTrue("oyun 300 atışta bitmeli (atış: $shots)", s.outcome != Outcome.Ongoing)
    }
}

class AirHockeyTest {
    @Test fun puckScoresIntoTopGoal() {
        val g = AirHockeyGame()
        g.moveMallet(Side.P2, 6.0, 10.0, 0.0) // kaleyi boş bırak
        g.puckV.y = -120.0
        repeat(240 * 3) { g.step() }
        assertEquals(1, g.score[Side.P1])
    }

    @Test fun aiStaysInOwnHalf() {
        val g = AirHockeyGame()
        val ai = AirHockeyAi(Difficulty.HARD)
        g.puck.y = 80.0
        repeat(600) {
            val (x, y) = ai.target(g, AirHockeyGame.DT)
            g.moveMallet(Side.P2, x, y, AirHockeyGame.DT)
            g.step()
        }
        assertTrue(g.mallets.getValue(Side.P2).y <= AirHockeyGame.H / 2)
    }
}
