package com.rasto.networking

/**
 * Nakama bağlantı ayarları. Değerler derleme sırasında ortam değişkenlerinden /
 * gradle property'lerinden gelir; kaynak koda sabit yazılmaz.
 *
 * Not: Nakama "server key" gizli bir anahtar değildir; istemcinin sunucuya
 * kendini tanıtması içindir (Nakama belgelerindeki "client key" rolü).
 * Gerçek gizli anahtarlar (http_key, console şifresi, LiveKit secret) yalnızca sunucuda durur.
 */
data class NakamaConfig(
    val host: String,
    val port: Int,
    val useSsl: Boolean,
    val serverKey: String,
) {
    val isConfigured: Boolean get() = host.isNotBlank() && serverKey.isNotBlank()

    val httpBaseUrl: String
        get() = "${if (useSsl) "https" else "http"}://$host:$port"

    val wsBaseUrl: String
        get() = "${if (useSsl) "wss" else "ws"}://$host:$port"
}
