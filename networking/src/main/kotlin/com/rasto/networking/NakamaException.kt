package com.rasto.networking

class NakamaException(
    val kind: Kind,
    val httpCode: Int,
    override val message: String,
    cause: Throwable? = null,
    val grpcCode: Int = 0,
) : Exception(message, cause) {

    enum class Kind { NETWORK, UNAUTHORIZED, INVALID, CONFLICT, NOT_FOUND, FORBIDDEN, SERVER, BAD_RESPONSE }

    companion object {
        // Nakama hata kodları gRPC durum kodlarıdır.
        private const val GRPC_ALREADY_EXISTS = 6
        private const val GRPC_PERMISSION_DENIED = 7

        fun fromHttp(httpCode: Int, grpcCode: Int, serverMessage: String?): NakamaException {
            val kind = when {
                grpcCode == GRPC_ALREADY_EXISTS || httpCode == 409 -> Kind.CONFLICT
                grpcCode == GRPC_PERMISSION_DENIED || httpCode == 403 -> Kind.FORBIDDEN
                httpCode == 401 -> Kind.UNAUTHORIZED
                httpCode == 400 -> Kind.INVALID
                httpCode == 404 -> Kind.NOT_FOUND
                else -> Kind.SERVER
            }
            return NakamaException(kind, httpCode, serverMessage ?: "Sunucu hatası ($httpCode)", grpcCode = grpcCode)
        }
    }
}
