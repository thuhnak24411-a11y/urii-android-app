package com.urii.app.domain.repository

import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionUser
import kotlinx.coroutines.flow.StateFlow

data class RegisterResult(
    val email: String,
    val message: String,
    val requireOtp: Boolean
)

interface AuthRepository {
    val currentUser: StateFlow<SessionUser?>
    val token: StateFlow<String?>
    val sessionRejectedCode: StateFlow<String?>

    fun isLoggedIn(): Boolean
    fun consumeSessionRejectedCode()

    suspend fun login(email: String, password: String): ApiResult<SessionUser>
    suspend fun loginWithGoogle(googleToken: String): ApiResult<SessionUser>
    suspend fun exchangeMobileOAuthTicket(ticket: String): ApiResult<SessionUser>
    fun completeOAuthLogin(token: String, user: SessionUser)
    suspend fun register(name: String, email: String, password: String): ApiResult<RegisterResult>
    suspend fun verifyOtp(email: String, otp: String): ApiResult<String>
    suspend fun resendOtp(email: String): ApiResult<String>
    suspend fun forgotPassword(email: String): ApiResult<String>
    suspend fun verifyResetOtp(email: String, otp: String): ApiResult<String>
    suspend fun resetPassword(email: String, otp: String, newPassword: String): ApiResult<String>
    suspend fun refreshProfile(): ApiResult<SessionUser>
    fun logout()
}
