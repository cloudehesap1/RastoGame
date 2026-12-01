package com.rasto.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProfileRulesTest {
    @Test fun validUsernames() {
        assertNull(ProfileRules.validateUsername("ali_34"))
        assertNull(ProfileRules.validateUsername("Mert.K"))
        assertNull(ProfileRules.validateUsername("musiksever"))
    }

    @Test fun invalidUsernames() {
        assertEquals(UsernameError.TOO_SHORT, ProfileRules.validateUsername("ab"))
        assertEquals(UsernameError.TOO_LONG, ProfileRules.validateUsername("a".repeat(21)))
        assertEquals(UsernameError.INVALID_CHARS, ProfileRules.validateUsername("ali veli"))
        assertEquals(UsernameError.INVALID_CHARS, ProfileRules.validateUsername("ali..veli"))
        assertEquals(UsernameError.NOT_ALLOWED, ProfileRules.validateUsername("RastoAdmin"))
        assertEquals(UsernameError.NOT_ALLOWED, ProfileRules.validateUsername("ali_amk"))
    }

    @Test fun ageGate() {
        val today = LocalDate.of(2026, 12, 1)
        assertTrue(ProfileRules.isOldEnough(LocalDate.of(2008, 12, 1), today))
        assertFalse(ProfileRules.isOldEnough(LocalDate.of(2008, 12, 2), today))
        assertFalse(ProfileRules.isOldEnough(LocalDate.of(2030, 1, 1), today))
    }

    @Test fun winRate() {
        assertEquals(0, PlayerStats().winRatePercent)
        assertEquals(75, PlayerStats(gamesPlayed = 4, wins = 3, losses = 1).winRatePercent)
    }
}
