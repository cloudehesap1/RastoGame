package com.rasto.networking

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GoogleAuthBody(val token: String)

@Serializable
internal data class RefreshBody(val token: String)

@Serializable
internal data class LogoutBody(
    val token: String,
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
internal data class SessionDto(
    val token: String,
    @SerialName("refresh_token") val refreshToken: String = "",
    val created: Boolean = false,
)

@Serializable
data class UserDto(
    val id: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val location: String? = null,
    val metadata: String? = null,
    val online: Boolean = false,
)

@Serializable
data class AccountDto(
    val user: UserDto = UserDto(),
    val email: String? = null,
)

@Serializable
internal data class RpcResponseDto(
    val id: String = "",
    val payload: String = "",
)

@Serializable
internal data class ErrorDto(
    val error: String? = null,
    val message: String? = null,
    val code: Int = 0,
)
