package com.rasto.profile

import com.rasto.core.model.Gender
import com.rasto.core.model.Visibility
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ProfileMappingTest {
    @Test fun mapsFullSelfProfile() {
        val img = byteArrayOf(1, 2, 3)
        val json = """
            {"user_id":"u1","player_no":100001,"username":"ali","gender":"male","country":"TR",
             "online":true,"profile_completed":true,"avatar_data":"${Base64.getEncoder().encodeToString(img)}",
             "stats":{"games_played":4,"wins":3,"losses":1,"friend_count":2,"top_games":["Disc Pool"],"badges":[]},
             "privacy":{"show_online_status":false,"show_country":true,"show_stats":"friends",
                        "allow_friend_requests":true,"allow_messages_from":"nobody"},
             "is_self":true,"unknown_field":1}
        """.trimIndent()
        val p = profileJson.decodeFromString(ProfileDto.serializer(), json).toModel()
        assertEquals(Gender.MALE, p.gender)
        assertEquals(100001L, p.playerNo)
        assertArrayEquals(img, p.avatarData)
        assertEquals(75, p.stats.winRatePercent)
        assertTrue(p.statsVisible)
        assertFalse(p.privacy.showOnlineStatus)
        assertEquals(Visibility.FRIENDS, p.privacy.showStats)
        assertEquals(Visibility.NOBODY, p.privacy.allowMessagesFrom)
    }

    @Test fun hiddenStatsWhenServerOmitsThem() {
        val p = profileJson.decodeFromString(ProfileDto.serializer(), """{"user_id":"u2","username":"x"}""").toModel()
        assertFalse(p.statsVisible)
        assertEquals(null, p.gender)
        assertEquals(null, p.online)
    }
}
