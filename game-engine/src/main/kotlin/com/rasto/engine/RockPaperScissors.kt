package com.rasto.engine

import kotlin.random.Random

enum class Hand(val label: String) {
    ROCK("Taş"), PAPER("Kağıt"), SCISSORS("Makas");

    fun beats(other: Hand): Boolean =
        (this == ROCK && other == SCISSORS) || (this == PAPER && other == ROCK) || (this == SCISSORS && other == PAPER)
}

data class RpsRound(val p1: Hand, val p2: Hand) {
    val winner: Side? get() = when {
        p1.beats(p2) -> Side.P1
        p2.beats(p1) -> Side.P2
        else -> null
    }
}

/** Taş-Kağıt-Makas: önce [target] tur kazanan oyunu alır (varsayılan 3 turda 2). */
data class RpsState(val rounds: List<RpsRound> = emptyList(), val target: Int = 2) {
    val p1Score: Int get() = rounds.count { it.winner == Side.P1 }
    val p2Score: Int get() = rounds.count { it.winner == Side.P2 }

    val outcome: Outcome
        get() = when {
            p1Score >= target -> Outcome.Win(Side.P1)
            p2Score >= target -> Outcome.Win(Side.P2)
            else -> Outcome.Ongoing
        }

    fun play(p1: Hand, p2: Hand): RpsState {
        check(outcome == Outcome.Ongoing) { "Oyun bitti" }
        return copy(rounds = rounds + RpsRound(p1, p2))
    }
}

object RpsAi {
    /** Bilgisayar rastgele seçer; geçmişe bakarak "hile" yapmaz. */
    fun choose(random: Random = Random.Default): Hand = Hand.entries.pick(random)
}
