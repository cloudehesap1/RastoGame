package com.rasto.engine

import kotlin.random.Random

/** Oyunda iki taraf. P1 her zaman cihaz sahibidir (alt taraf). */
enum class Side {
    P1, P2;

    val other: Side get() = if (this == P1) P2 else P1
}

sealed interface Outcome {
    data object Ongoing : Outcome
    data class Win(val side: Side) : Outcome
    data object Draw : Outcome
}

/** Bilgisayar rakibin zorluk seviyesi. */
enum class Difficulty(val label: String) {
    EASY("Kolay"),
    MEDIUM("Orta"),
    HARD("Zor"),
}

internal fun <T> List<T>.pick(random: Random): T = this[random.nextInt(size)]
