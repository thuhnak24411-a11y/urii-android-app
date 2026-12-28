package com.urii.app.data.remote.api

import com.urii.app.data.remote.dto.AuthUserDto
import com.urii.app.data.remote.dto.EmailOnlyRequest
import com.urii.app.data.remote.dto.GoogleLoginRequest
import com.urii.app.data.remote.dto.LoginRequest
import com.urii.app.data.remote.dto.LoginResponse
import com.urii.app.data.remote.dto.MessageResponse
import com.urii.app.data.remote.dto.MobileOAuthExchangeRequest
import com.urii.app.data.remote.dto.MobileOAuthExchangeResponse
import com.urii.app.data.remote.dto.RegisterRequest
import com.urii.app.data.remote.dto.RegisterResponse
import com.urii.app.data.remote.dto.ResetPasswordRequest
import com.urii.app.data.remote.dto.VerifyOtpRequest
import com.urii.app.data.remote.dto.VerifyOtpResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Verified directly against `my-server-mongodb/routes/authRoutes.js`
 * and `controllers/authController.js`.
 */
interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/google")
    suspend fun googleLogin(@Body request: GoogleLoginRequest): LoginResponse

    @POST("api/auth/oauth/mobile/exchange")
    suspend fun exchangeMobileOAuthTicket(
        @Body request: MobileOAuthExchangeRequest
    ): MobileOAuthExchangeResponse

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): RegisterResponse

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): VerifyOtpResponse

    @POST("api/auth/resend-otp")
    suspend fun resendOtp(@Body request: EmailOnlyRequest): MessageResponse

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: EmailOnlyRequest): MessageResponse

    @POST("api/auth/verify-reset-otp")
    suspend fun verifyResetOtp(@Body request: VerifyOtpRequest): MessageResponse

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): MessageResponse

    @GET("api/auth/me")
    suspend fun getMe(): AuthUserDto
}
