package com.rasto.profile

import android.content.Context
import com.rasto.core.model.ProfileRules
import com.rasto.networking.NakamaException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.Base64

@Serializable
private data class LocalData(
    val username: String? = null,
    val gender: String? = null,
    @SerialName("birth_date") val birthDate: String? = null,
    val country: String? = null,
    @SerialName("avatar_data") val avatarData: String? = null,
    val privacy: PrivacyDto = PrivacyDto(),
    /** oyun adı -> [galibiyet, mağlubiyet, beraberlik] */
    val results: Map<String, List<Int>> = emptyMap(),
)

/**
 * Sunucu yokken kullanılan çevrimdışı profil. Sunucu RPC'lerinin aynısını cihazda uygular,
 * aynı JSON'u döner; böylece ekranlar online/çevrimdışı farkı gözetmeden çalışır.
 * Veriler yalnızca bu cihazda, uygulamanın özel alanında tutulur.
 */
class LocalProfileBackend(context: Context) : ProfileBackend {
    private val prefs = context.applicationContext.getSharedPreferences("rasto_offline_profile", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    private fun load(): LocalData = prefs.getString("data", null)
        ?.let { runCatching { profileJson.decodeFromString(LocalData.serializer(), it) }.getOrNull() } ?: LocalData()

    private fun save(d: LocalData) {
        prefs.edit().putString("data", profileJson.encodeToString(LocalData.serializer(), d)).apply()
    }

    private fun invalid(msg: String) = NakamaException(NakamaException.Kind.INVALID, 400, msg)

    private fun LocalData.toProfileJson(): String {
        val stats = StatsDto(
            gamesPlayed = results.values.sumOf { it.sum() },
            wins = results.values.sumOf { it[0] },
            losses = results.values.sumOf { it[1] },
            friendCount = 0,
            topGames = results.entries.sortedByDescending { it.value.sum() }.take(3).map { it.key },
            badges = badges(),
        )
        val dto = ProfileDto(
            userId = "cihaz",
            playerNo = null,
            username = username.orEmpty(),
            gender = gender,
            country = country,
            online = null,
            profileCompleted = username != null,
            avatarData = avatarData,
            stats = stats,
            privacy = privacy,
            isSelf = true,
        )
        return profileJson.encodeToString(ProfileDto.serializer(), dto)
    }

    private fun LocalData.badges(): List<String> = buildList {
        val wins = results.values.sumOf { it[0] }
        if (results.isNotEmpty()) add("İlk oyun")
        if (wins >= 1) add("İlk galibiyet")
        if (wins >= 10) add("10 galibiyet")
        if (results.size >= 5) add("Çok yönlü (5 oyun)")
    }

    override suspend fun rpc(id: String, payload: String): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val d = load()
            when (id) {
                "rasto_get_profile" -> d.toProfileJson()
                "rasto_complete_profile" -> {
                    val req = profileJson.decodeFromString(CompleteProfileRequest.serializer(), payload)
                    ProfileRules.validateUsername(req.username)?.let { throw invalid(it.text()) }
                    if (req.gender != "male" && req.gender != "female") throw invalid("Geçersiz cinsiyet")
                    val birth = runCatching { LocalDate.parse(req.birthDate) }.getOrNull() ?: throw invalid("Geçersiz doğum tarihi")
                    if (!ProfileRules.isOldEnough(birth, LocalDate.now())) throw invalid("Rasto'yu kullanmak için en az ${ProfileRules.MIN_AGE} yaşında olmalısın")
                    val n = d.copy(username = req.username.trim(), gender = req.gender, birthDate = req.birthDate, country = req.country)
                    save(n); n.toProfileJson()
                }
                "rasto_update_profile" -> {
                    val req = profileJson.decodeFromString(UpdateProfileRequest.serializer(), payload)
                    req.username?.let { u -> ProfileRules.validateUsername(u)?.let { throw invalid(it.text()) } }
                    val n = d.copy(username = req.username ?: d.username, country = req.country ?: d.country)
                    save(n); n.toProfileJson()
                }
                "rasto_set_avatar" -> {
                    val req = profileJson.decodeFromString(AvatarRequest.serializer(), payload)
                    val n = if (req.remove) d.copy(avatarData = null) else {
                        val bytes = runCatching { Base64.getDecoder().decode(req.data.orEmpty()) }.getOrNull() ?: throw invalid("Fotoğraf okunamadı")
                        if (bytes.size > ImageCompressor.MAX_BYTES) throw invalid("Fotoğraf çok büyük")
                        d.copy(avatarData = req.data)
                    }
                    save(n); n.toProfileJson()
                }
                "rasto_update_privacy" -> {
                    val n = d.copy(privacy = profileJson.decodeFromString(PrivacyDto.serializer(), payload))
                    save(n); n.toProfileJson()
                }
                "rasto_local_record_result" -> {
                    val req = profileJson.decodeFromString(LocalResultRequest.serializer(), payload)
                    val cur = d.results[req.game] ?: listOf(0, 0, 0)
                    val upd = when (req.result) {
                        "win" -> listOf(cur[0] + 1, cur[1], cur[2])
                        "loss" -> listOf(cur[0], cur[1] + 1, cur[2])
                        else -> listOf(cur[0], cur[1], cur[2] + 1)
                    }
                    val n = d.copy(results = d.results + (req.game to upd))
                    save(n); n.toProfileJson()
                }
                "rasto_delete_account" -> {
                    prefs.edit().clear().apply()
                    "{}"
                }
                else -> throw invalid("Bu işlem çevrimdışı modda yok")
            }
        }
    }
}
