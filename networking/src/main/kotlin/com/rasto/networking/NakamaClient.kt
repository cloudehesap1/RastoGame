package com.rasto.networking

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Nakama'nın resmi HTTP (REST) API'si için ince istemci.
 * Gerçek zamanlı kısım (eşleştirme, maç verisi, sohbet) Aşama 2'de aynı
 * sunucunun WebSocket API'si ile eklenecek.
 */
class NakamaClient(
    private val config: NakamaConfig,
    private val http: OkHttpClient = defaultHttpClient(),
    private val baseUrlOverride: HttpUrl? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val baseUrl: HttpUrl
        get() = baseUrlOverride ?: config.httpBaseUrl.toHttpUrl()

    private val basicAuth: String
        get() = "Basic " + Base64.getEncoder()
            .encodeToString("${config.serverKey}:".toByteArray(Charsets.UTF_8))

    data class AuthResult(val session: NakamaSession, val created: Boolean)

    /**
     * Google ID token'ı Nakama'ya gönderir. Token'ın imzası ve geçerliliği
     * sunucu tarafında doğrulanır; istemci token'a güvenip karar vermez.
     */
    suspend fun authenticateGoogle(idToken: String): AuthResult {
        val url = baseUrl.newBuilder()
            .addPathSegments("v2/account/authenticate/google")
            .addQueryParameter("create", "true")
            .build()
        val body = json.encodeToString(GoogleAuthBody.serializer(), GoogleAuthBody(idToken))
        val dto = execute(url, "POST", body, basicAuth, SessionDto.serializer())
        return AuthResult(NakamaSession(dto.token, dto.refreshToken), dto.created)
    }

    /** Sunucuyu uyandırmak / ulaşılabilirliği kontrol etmek için kimlik gerektirmeyen istek. */
    suspend fun healthcheck(): Boolean = withContext(Dispatchers.IO) {
        val url = baseUrl.newBuilder().addPathSegment("healthcheck").build()
        try {
            http.newCall(Request.Builder().url(url).get().build()).execute().use { it.isSuccessful }
        } catch (e: IOException) {
            false
        }
    }

    suspend fun refresh(session: NakamaSession): NakamaSession {
        val url = baseUrl.newBuilder().addPathSegments("v2/account/session/refresh").build()
        val body = json.encodeToString(RefreshBody.serializer(), RefreshBody(session.refreshToken))
        val dto = execute(url, "POST", body, basicAuth, SessionDto.serializer())
        return NakamaSession(dto.token, dto.refreshToken.ifBlank { session.refreshToken })
    }

    suspend fun logout(session: NakamaSession) {
        val url = baseUrl.newBuilder().addPathSegments("v2/session/logout").build()
        val body = json.encodeToString(LogoutBody.serializer(), LogoutBody(session.token, session.refreshToken))
        executeRaw(url, "POST", body, bearer(session))
    }

    suspend fun getAccount(session: NakamaSession): AccountDto {
        val url = baseUrl.newBuilder().addPathSegments("v2/account").build()
        return execute(url, "GET", null, bearer(session), AccountDto.serializer())
    }

    /**
     * Sunucu RPC çağrısı. Nakama REST API'si RPC gövdesini JSON *string* olarak bekler,
     * bu yüzden payload bir kez daha string olarak kodlanır.
     */
    suspend fun rpc(session: NakamaSession, id: String, payloadJson: String = "{}"): String {
        val url = baseUrl.newBuilder().addPathSegments("v2/rpc").addPathSegment(id).build()
        val body = json.encodeToString(String.serializer(), payloadJson)
        return execute(url, "POST", body, bearer(session), RpcResponseDto.serializer()).payload
    }

    private fun bearer(session: NakamaSession) = "Bearer ${session.token}"

    private suspend fun <T> execute(
        url: HttpUrl,
        method: String,
        body: String?,
        auth: String,
        serializer: kotlinx.serialization.KSerializer<T>,
    ): T {
        val text = executeRaw(url, method, body, auth)
        return try {
            json.decodeFromString(serializer, text.ifBlank { "{}" })
        } catch (e: Exception) {
            throw NakamaException(NakamaException.Kind.BAD_RESPONSE, 0, "Sunucu yanıtı okunamadı", e)
        }
    }

    private suspend fun executeRaw(url: HttpUrl, method: String, body: String?, auth: String): String =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", auth)
                .header("Accept", "application/json")
                .method(method, body?.toRequestBody(jsonType))
                .build()
            try {
                http.newCall(request).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val err = runCatching { json.decodeFromString(ErrorDto.serializer(), text) }.getOrNull()
                        throw NakamaException.fromHttp(response.code, err?.code ?: 0, err?.message ?: err?.error)
                    }
                    text
                }
            } catch (e: IOException) {
                throw NakamaException(NakamaException.Kind.NETWORK, 0, "Sunucuya ulaşılamadı", e)
            }
        }

    companion object {
        /**
         * Ücretsiz sunucu (Render) 15 dk boşta kalınca uyur ve ilk istekte ~1 dk'da uyanır;
         * zaman aşımları bu bekleyişi kapsayacak kadar uzun tutulur.
         */
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
