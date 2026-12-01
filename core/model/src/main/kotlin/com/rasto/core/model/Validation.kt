package com.rasto.core.model

import java.time.LocalDate
import java.time.Period

/**
 * İstemci tarafı ön kontroller. Asıl karar her zaman sunucudadır
 * (backend/nakama/modules/rasto.lua aynı kuralları uygular).
 */
object ProfileRules {
    /** Yabancılarla sesli/yazılı iletişim olduğu için varsayılan alt yaş sınırı. */
    const val MIN_AGE = 18
    const val USERNAME_MIN = 3
    const val USERNAME_MAX = 20

    private val usernamePattern = Regex("^[A-Za-z0-9_.]+$")

    // Sunucudaki liste daha kapsamlıdır; bu sadece hızlı geri bildirim içindir.
    private val blockedFragments = listOf(
        "admin", "moderator", "rasto", "support", "destek",
        "orospu", "yarrak", "fuck", "bitch",
    )
    // Kısa kelimeler yalnızca tam parça olarak engellenir ("musik" engellenmesin diye).
    private val blockedTokens = setOf("amk", "aq", "sik", "pic", "shit", "mod")

    fun validateUsername(raw: String): UsernameError? {
        val name = raw.trim()
        if (name.length < USERNAME_MIN) return UsernameError.TOO_SHORT
        if (name.length > USERNAME_MAX) return UsernameError.TOO_LONG
        if (!usernamePattern.matches(name)) return UsernameError.INVALID_CHARS
        if (name.startsWith(".") || name.endsWith(".") || name.contains("..")) return UsernameError.INVALID_CHARS
        val lower = name.lowercase()
        if (blockedFragments.any { lower.contains(it) }) return UsernameError.NOT_ALLOWED
        if (lower.split('_', '.').any { it in blockedTokens }) return UsernameError.NOT_ALLOWED
        return null
    }

    fun ageOn(birthDate: LocalDate, today: LocalDate): Int = Period.between(birthDate, today).years

    fun isOldEnough(birthDate: LocalDate, today: LocalDate): Boolean =
        !birthDate.isAfter(today) && ageOn(birthDate, today) >= MIN_AGE
}

enum class UsernameError { TOO_SHORT, TOO_LONG, INVALID_CHARS, NOT_ALLOWED, TAKEN }
