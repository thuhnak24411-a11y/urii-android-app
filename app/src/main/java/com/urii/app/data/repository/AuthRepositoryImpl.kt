package com.urii.app.data.repository

import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.datastore.SessionUser
import com.urii.app.core.network.HttpErrorParser
import com.urii.app.core.network.RealtimeSocketManager
import com.urii.app.data.remote.api.AuthApi
import com.urii.app.data.remote.dto.AuthUserDto
import com.urii.app.data.remote.dto.EmailOnlyRequest
import com.urii.app.data.remote.dto.GoogleLoginRequest
import com.urii.app.data.remote.dto.LoginRequest
import com.urii.app.data.remote.dto.MobileOAuthExchangeRequest
import com.urii.app.data.remote.dto.RegisterRequest
import com.urii.app.data.remote.dto.ResetPasswordRequest
import com.urii.app.data.remote.dto.VerifyOtpRequest
import com.urii.app.domain.model.UserRole
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.domain.repository.RegisterResult
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
    private val socketManager: RealtimeSocketManager,
    private val json: Json
) : AuthRepository {

    override val currentUser: StateFlow<SessionUser?> = sessionStore.currentUser
    override val token: StateFlow<String?> = sessionStore.token
    override val sessionRejectedCode: StateFlow<String?> = sessionStore.sessionRejectedCode

    override fun isLoggedIn(): Boolean = !sessionStore.getToken().isNullOrBlank()

    override fun consumeSessionRejectedCode() {
        sessionStore.consumeSessionRejectedCode()
    }

    override suspend fun login(email: String, password: String): ApiResult<SessionUser> =
        runApiCall {
            val response = authApi.login(
                LoginRequest(
                    email = email.trim().lowercase(),
                    password = password
                )
            )
            if (response.token.isBlank()) {
                throw IllegalStateException("Phản hồi đăng nhập thiếu token xác thực.")
            }
            val user = response.user.toSessionUser()
            sessionStore.saveSession(response.token, user)
            socketManager.connect(response.token, user.id)
            user
        }

    override suspend fun loginWithGoogle(googleToken: String): ApiResult<SessionUser> =
        runApiCall {
            val response = authApi.googleLogin(
                GoogleLoginRequest(
                    token = googleToken,
                    target = "user"
                )
            )
            if (response.token.isBlank()) {
                throw IllegalStateException("Phản hồi đăng nhập Google thiếu token xác thực.")
            }
            val user = response.user.toSessionUser()
            sessionStore.saveSession(response.token, user)
            socketManager.connect(response.token, user.id)
            user
        }

    override suspend fun exchangeMobileOAuthTicket(ticket: String): ApiResult<SessionUser> =
        runApiCall {
            val response = authApi.exchangeMobileOAuthTicket(
                MobileOAuthExchangeRequest(ticket = ticket.trim())
            )
            val jwt = response.token.orEmpty()
            val dto = response.user
            if (!response.ok || jwt.isBlank() || dto == null) {
                throw IllegalStateException(
                    response.message.ifBlank { "Đăng nhập OAuth không thành công." }
                )
            }
            val user = dto.toSessionUser()
            sessionStore.saveSession(jwt, user)
            socketManager.connect(jwt, user.id)
            user
        }

    override fun completeOAuthLogin(token: String, user: SessionUser) {
        sessionStore.saveSession(token, user)
        socketManager.connect(token, user.id)
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String
    ): ApiResult<RegisterResult> = runApiCall {
        val response = authApi.register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim().lowercase(),
                password = password
            )
        )
        RegisterResult(
            email = response.email.ifBlank { email.trim().lowercase() },
            message = response.message.ifBlank { "Mã OTP đã được gửi đến email của bạn." },
            requireOtp = response.requireOtp
        )
    }

    override suspend fun verifyOtp(email: String, otp: String): ApiResult<String> =
        runApiCall {
            val response = authApi.verifyOtp(
                VerifyOtpRequest(email = email.trim().lowercase(), otp = otp.trim())
            )
            response.message.ifBlank { "Đăng ký tài khoản thành công! Vui lòng đăng nhập." }
        }

    override suspend fun resendOtp(email: String): ApiResult<String> =
        runApiCall {
            val response = authApi.resendOtp(EmailOnlyRequest(email = email.trim().lowercase()))
            response.message.ifBlank { "Mã xác thực OTP mới đã được gửi." }
        }

    override suspend fun forgotPassword(email: String): ApiResult<String> =
        runApiCall {
            val response = authApi.forgotPassword(EmailOnlyRequest(email = email.trim().lowercase()))
            response.message.ifBlank { "Mã xác thực OTP đã được gửi đến email của bạn." }
        }

    override suspend fun verifyResetOtp(email: String, otp: String): ApiResult<String> =
        runApiCall {
            val response = authApi.verifyResetOtp(
                VerifyOtpRequest(email = email.trim().lowercase(), otp = otp.trim())
            )
            response.message.ifBlank { "Xác thực mã OTP thành công." }
        }

    override suspend fun resetPassword(
        email: String,
        otp: String,
        newPassword: String
    ): ApiResult<String> = runApiCall {
        val response = authApi.resetPassword(
            ResetPasswordRequest(
                email = email.trim().lowercase(),
                otp = otp.trim(),
                password = newPassword
            )
        )
        response.message.ifBlank { "Đặt lại mật khẩu thành công! Vui lòng đăng nhập." }
    }

    override suspend fun refreshProfile(): ApiResult<SessionUser> =
        runApiCall {
            val user = authApi.getMe().toSessionUser()
            sessionStore.updateUser(user)
            user
        }

    override fun logout() {
        sessionStore.clearSession()
        socketManager.disconnect()
    }

    private fun AuthUserDto.toSessionUser(): SessionUser = SessionUser(
        id = (id ?: mongoId).orEmpty(),
        name = name,
        email = email,
        role = UserRole.fromApi(role).apiValue,
        phone = phone?.takeIf { it.isNotBlank() },
        avatar = avatar?.takeIf { it.isNotBlank() }
    )

    private suspend inline fun <T> runApiCall(block: () -> T): ApiResult<T> = try {
        ApiResult.Success(block())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        HttpErrorParser.parse(e, json)
    }
}
