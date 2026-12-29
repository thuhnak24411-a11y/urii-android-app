package com.urii.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthUserDto(
    @SerialName("_id") val mongoId: String? = null,
    val id: String? = null,
    val name: String = "",
    val email: String = "",
    val role: String = "user",
    val avatar: String? = null,
    val cover: String? = null,
    val bio: String? = null,
    val phone: String? = null,
    val birth: String? = null,
    val address: String? = null,
    val interests: String? = null,
    val gender: String? = null,
    val joinDate: String? = null,
    val orders: Int = 0,
    val maps: Int = 0,
    val authProviders: List<String> = emptyList()
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class LoginResponse(
    val message: String = "",
    val token: String = "",
    val user: AuthUserDto
)

@Serializable
data class GoogleLoginRequest(
    val token: String,
    val target: String = "user"
)

@Serializable
data class MobileOAuthExchangeRequest(
    val ticket: String
)

@Serializable
data class MobileOAuthExchangeResponse(
    val ok: Boolean = false,
    val provider: String = "",
    val message: String = "",
    val token: String? = null,
    val user: AuthUserDto? = null
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

@Serializable
data class RegisterResponse(
    val requireOtp: Boolean = true,
    val email: String = "",
    val message: String = ""
)

@Serializable
data class VerifyOtpRequest(
    val email: String,
    val otp: String
)

@Serializable
data class VerifyOtpResponse(
    val message: String = "",
    val userId: String? = null
)

@Serializable
data class EmailOnlyRequest(
    val email: String
)

@Serializable
data class MessageResponse(
    val message: String = ""
)

@Serializable
data class ResetPasswordRequest(
    val email: String,
    val otp: String,
    val password: String
)
