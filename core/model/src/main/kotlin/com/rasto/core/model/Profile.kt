package com.rasto.core.model

enum class Gender(val wire: String) {
    MALE("male"),
    FEMALE("female");

    companion object {
        fun fromWire(value: String?): Gender? = entries.firstOrNull { it.wire == value }
    }
}

/** Kimlerin profil detaylarını görebileceği. Sunucuda da aynı değerler doğrulanır. */
enum class Visibility(val wire: String) {
    EVERYONE("everyone"),
    FRIENDS("friends"),
    NOBODY("nobody");

    companion object {
        fun fromWire(value: String?): Visibility = entries.firstOrNull { it.wire == value } ?: EVERYONE
    }
}

data class PrivacySettings(
    val showOnlineStatus: Boolean = true,
    val showCountry: Boolean = true,
    val showStats: Visibility = Visibility.EVERYONE,
    val allowFriendRequests: Boolean = true,
    val allowMessagesFrom: Visibility = Visibility.FRIENDS,
)

data class PlayerStats(
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val friendCount: Int = 0,
    val topGames: List<String> = emptyList(),
    val badges: List<String> = emptyList(),
) {
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else (wins * 100) / gamesPlayed
}

data class PlayerProfile(
    val userId: String,
    val playerNo: Long?,
    val username: String,
    val gender: Gender?,
    val country: String?,
    val avatarUrl: String?,
    /** Sunucuda saklanan küçük (≤256px) JPEG profil fotoğrafı. */
    val avatarData: ByteArray? = null,
    /** null: oyuncu çevrimiçi durumunu gizlemiş. */
    val online: Boolean?,
    val profileCompleted: Boolean,
    val stats: PlayerStats = PlayerStats(),
    /** Gizlilik ayarı nedeniyle istatistikler gizlendiyse false. */
    val statsVisible: Boolean = true,
    val privacy: PrivacySettings = PrivacySettings(),
    val isSelf: Boolean = false,
) {
    /** Coil'e verilecek görsel kaynağı: önce yüklenen fotoğraf, yoksa URL. */
    val avatarModel: Any? get() = avatarData ?: avatarUrl?.takeIf { it.isNotBlank() }
}

/** ISO ülke kodundan bayrak emojisi (TR -> 🇹🇷). */
fun countryFlag(code: String?): String {
    if (code == null || code.length != 2 || !code.all { it.isLetter() }) return "🌐"
    val base = 0x1F1E6 - 'A'.code
    return code.uppercase().map { String(Character.toChars(base + it.code)) }.joinToString("")
}
