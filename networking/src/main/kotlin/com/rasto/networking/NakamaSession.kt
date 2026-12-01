package com.rasto.networking

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Base64

/** Nakama oturum tokenı (JWT) ve yenileme tokenı. */
data class NakamaSession(
    val token: String,
    val refreshToken: String,
) {
    private val claims by lazy { decodeClaims(token) }

    val userId: String get() = claims["uid"] ?: ""
    val username: String get() = claims["usn"] ?: ""
    val expiresAtEpochSec: Long get() = claims["exp"]?.toLongOrNull() ?: 0L

    val refreshExpiresAtEpochSec: Long get() = decodeClaims(refreshToken)["exp"]?.toLongOrNull() ?: 0L

    fun isExpired(nowEpochSec: Long, marginSec: Long = 60): Boolean =
        expiresAtEpochSec - marginSec <= nowEpochSec

    fun canRefresh(nowEpochSec: Long): Boolean =
        refreshToken.isNotBlank() && refreshExpiresAtEpochSec > nowEpochSec

    companion object {
        internal fun decodeClaims(jwt: String): Map<String, String> = runCatching {
            val part = jwt.split('.').getOrNull(1) ?: return emptyMap()
            val json = String(Base64.getUrlDecoder().decode(part.padBase64()), Charsets.UTF_8)
            // "vrs" gibi nesne tipindeki claim'ler atlanır, sadece düz değerler okunur.
            Json.parseToJsonElement(json).jsonObject
                .filterValues { it is JsonPrimitive }
                .mapValues { (_, v) ->
                    val p = v.jsonPrimitive
                    p.longOrNull?.toString() ?: p.content
                }
        }.getOrDefault(emptyMap())

        private fun String.padBase64(): String = when (length % 4) {
            2 -> "$this=="
            3 -> "$this="
            else -> this
        }
    }
}
