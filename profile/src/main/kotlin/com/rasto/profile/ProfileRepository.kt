package com.rasto.profile

import com.rasto.core.model.Gender
import com.rasto.core.model.PlayerProfile
import com.rasto.core.model.PlayerStats
import com.rasto.core.model.PrivacySettings
import com.rasto.core.model.Visibility
import com.rasto.networking.NakamaClient
import com.rasto.networking.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Base64

@Serializable
internal data class StatsDto(
    @SerialName("games_played") val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    @SerialName("friend_count") val friendCount: Int = 0,
    @SerialName("top_games") val topGames: List<String> = emptyList(),
    val badges: List<String> = emptyList(),
)

@Serializable
internal data class PrivacyDto(
    @SerialName("show_online_status") val showOnlineStatus: Boolean = true,
    @SerialName("show_country") val showCountry: Boolean = true,
    @SerialName("show_stats") val showStats: String = "everyone",
    @SerialName("allow_friend_requests") val allowFriendRequests: Boolean = true,
    @SerialName("allow_messages_from") val allowMessagesFrom: String = "friends",
)

@Serializable
internal data class ProfileDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("player_no") val playerNo: Long? = null,
    val username: String = "",
    val gender: String? = null,
    val country: String? = null,
    val online: Boolean? = null,
    @SerialName("profile_completed") val profileCompleted: Boolean = false,
    @SerialName("avatar_data") val avatarData: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val stats: StatsDto? = null,
    val privacy: PrivacyDto? = null,
    @SerialName("is_self") val isSelf: Boolean = false,
)

@Serializable
internal data class CompleteProfileRequest(
    val username: String,
    val gender: String,
    @SerialName("birth_date") val birthDate: String,
    val country: String,
    @SerialName("terms_version") val termsVersion: String,
)

@Serializable
internal data class UpdateProfileRequest(val username: String? = null, val country: String? = null)

@Serializable
internal data class AvatarRequest(val data: String? = null, val remove: Boolean = false)

@Serializable
internal data class UserIdRequest(@SerialName("user_id") val userId: String? = null)

internal val profileJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

internal fun ProfileDto.toModel(): PlayerProfile = PlayerProfile(
    userId = userId,
    playerNo = playerNo,
    username = username,
    gender = Gender.fromWire(gender),
    country = country,
    avatarUrl = avatarUrl,
    avatarData = avatarData?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() },
    online = online,
    profileCompleted = profileCompleted,
    stats = stats?.let {
        PlayerStats(it.gamesPlayed, it.wins, it.losses, it.friendCount, it.topGames, it.badges)
    } ?: PlayerStats(),
    statsVisible = stats != null,
    privacy = privacy?.let {
        PrivacySettings(
            showOnlineStatus = it.showOnlineStatus,
            showCountry = it.showCountry,
            showStats = Visibility.fromWire(it.showStats),
            allowFriendRequests = it.allowFriendRequests,
            allowMessagesFrom = Visibility.fromWire(it.allowMessagesFrom),
        )
    } ?: PrivacySettings(),
    isSelf = isSelf,
)

internal fun PrivacySettings.toDto() = PrivacyDto(
    showOnlineStatus = showOnlineStatus,
    showCountry = showCountry,
    showStats = showStats.wire,
    allowFriendRequests = allowFriendRequests,
    allowMessagesFrom = allowMessagesFrom.wire,
)

/** Profil RPC'lerini çalıştıran taraf: gerçek sunucu (Nakama) veya cihazdaki çevrimdışı profil. */
fun interface ProfileBackend {
    suspend fun rpc(id: String, payload: String): String
}

class NakamaProfileBackend(
    private val client: NakamaClient,
    private val sessions: SessionManager,
) : ProfileBackend {
    override suspend fun rpc(id: String, payload: String): String = sessions.withSession { client.rpc(it, id, payload) }
}

/**
 * Profil işlemleri. Online'da tüm doğrulamalar (kullanıcı adı, yaş, fotoğraf boyutu)
 * sunucudaki Nakama modülünde tekrar yapılır; istemci kontrolleri sadece kolaylık içindir.
 */
class ProfileRepository(
    private val backend: ProfileBackend,
    /** true: cihazdaki çevrimdışı profil (sunucu yok). */
    val offline: Boolean = false,
) {
    companion object {
        const val TERMS_VERSION = "2026-12-01"
    }

    private val _me = MutableStateFlow<PlayerProfile?>(null)
    val me: StateFlow<PlayerProfile?> = _me.asStateFlow()

    private suspend fun call(id: String, body: String = "{}"): PlayerProfile {
        val payload = backend.rpc(id, body)
        return profileJson.decodeFromString(ProfileDto.serializer(), payload).toModel()
    }

    private fun PlayerProfile.cacheIfSelf(): PlayerProfile = also { if (it.isSelf) _me.value = it }

    suspend fun loadMe(): PlayerProfile = call("rasto_get_profile").cacheIfSelf()

    suspend fun load(userId: String): PlayerProfile =
        call("rasto_get_profile", profileJson.encodeToString(UserIdRequest.serializer(), UserIdRequest(userId))).cacheIfSelf()

    suspend fun completeProfile(username: String, gender: Gender, birthDate: LocalDate, country: String): PlayerProfile {
        val body = CompleteProfileRequest(username.trim(), gender.wire, birthDate.toString(), country, TERMS_VERSION)
        return call("rasto_complete_profile", profileJson.encodeToString(CompleteProfileRequest.serializer(), body)).cacheIfSelf()
    }

    suspend fun updateProfile(username: String?, country: String?): PlayerProfile {
        val body = UpdateProfileRequest(username?.trim(), country)
        return call("rasto_update_profile", profileJson.encodeToString(UpdateProfileRequest.serializer(), body)).cacheIfSelf()
    }

    suspend fun setAvatar(jpeg: ByteArray): PlayerProfile {
        val body = AvatarRequest(data = Base64.getEncoder().encodeToString(jpeg))
        return call("rasto_set_avatar", profileJson.encodeToString(AvatarRequest.serializer(), body)).cacheIfSelf()
    }

    suspend fun removeAvatar(): PlayerProfile =
        call("rasto_set_avatar", profileJson.encodeToString(AvatarRequest.serializer(), AvatarRequest(remove = true))).cacheIfSelf()

    suspend fun updatePrivacy(settings: PrivacySettings): PlayerProfile =
        call("rasto_update_privacy", profileJson.encodeToString(PrivacyDto.serializer(), settings.toDto())).cacheIfSelf()

    /**
     * Çevrimdışı (bilgisayara karşı) oyun sonucunu kaydeder. Online istatistikleri yalnızca
     * sunucu yazar (Aşama 3+), bu yüzden online profilde bu çağrı yok sayılır.
     */
    suspend fun recordOfflineResult(gameName: String, result: String) {
        if (!offline) return
        val body = profileJson.encodeToString(LocalResultRequest.serializer(), LocalResultRequest(gameName, result))
        call("rasto_local_record_result", body).cacheIfSelf()
    }

    suspend fun deleteAccount() {
        backend.rpc("rasto_delete_account", "{}")
        _me.value = null
    }

    fun clear() {
        _me.value = null
    }
}

@Serializable
internal data class LocalResultRequest(val game: String, val result: String)
