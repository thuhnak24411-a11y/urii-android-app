package com.urii.app.feature.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.urii.app.core.network.NetworkConfig

sealed interface GoogleSignInOutcome {
    data class Success(val accessToken: String) : GoogleSignInOutcome
    data class ResolutionRequired(val intentSenderRequest: IntentSenderRequest) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

/**
 * Requests a Google OAuth `access_token` (`openid`, `email`, `profile`) using Google Play Services
 * [Identity.getAuthorizationClient].
 *
 * This matches the existing web backend endpoint `POST /api/auth/google` (which verifies an OAuth
 * `access_token` against `https://www.googleapis.com/oauth2/v3/userinfo`), without requiring any
 * changes to the web backend codebase.
 */
object GoogleCredentialHelper {
    private val requestedScopes = listOf(
        Scope("openid"),
        Scope("email"),
        Scope("profile")
    )

    fun startGoogleAccessTokenFlow(
        context: Context,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        val serverClientId = NetworkConfig.googleWebClientId.trim()
        if (serverClientId.isEmpty()) {
            onOutcome(
                GoogleSignInOutcome.Error(
                    "Chưa cấu hình URII_GOOGLE_WEB_CLIENT_ID trong local.properties."
                )
            )
            return
        }

        val activity = context.findActivity()
        if (activity == null) {
            onOutcome(GoogleSignInOutcome.Error("Không thể mở hộp thoại đăng nhập Google từ màn hình này."))
            return
        }

        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                val pendingIntent = result.pendingIntent
                val token = result.accessToken
                when {
                    result.hasResolution() && pendingIntent != null -> {
                        onOutcome(
                            GoogleSignInOutcome.ResolutionRequired(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        )
                    }
                    !token.isNullOrBlank() -> onOutcome(GoogleSignInOutcome.Success(token))
                    else -> onOutcome(
                        GoogleSignInOutcome.Error("Không nhận được access token từ Google.")
                    )
                }
            }
            .addOnFailureListener { error ->
                onOutcome(mapGoogleError(error))
            }
    }

    fun handleAuthorizationResult(
        context: Context,
        resultCode: Int,
        data: Intent?
    ): GoogleSignInOutcome {
        if (resultCode != Activity.RESULT_OK || data == null) {
            return GoogleSignInOutcome.Cancelled
        }
        val activity = context.findActivity() ?: return GoogleSignInOutcome.Error(
            "Không thể hoàn tất xác thực Google."
        )
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                GoogleSignInOutcome.Success(token)
            } else {
                GoogleSignInOutcome.Error("Không nhận được access token từ Google.")
            }
        } catch (e: Exception) {
            mapGoogleError(e)
        }
    }

    private fun mapGoogleError(error: Exception): GoogleSignInOutcome {
        if (error is ApiException) {
            return when (error.statusCode) {
                CommonStatusCodes.CANCELED -> GoogleSignInOutcome.Cancelled
                CommonStatusCodes.DEVELOPER_ERROR -> GoogleSignInOutcome.Error(
                    "Lỗi cấu hình Google OAuth (DEVELOPER_ERROR). Kiểm tra đã thêm OAuth Client ID loại Android với package com.urii.app và SHA-1 debug trong Google Cloud Console."
                )
                else -> GoogleSignInOutcome.Error(
                    "Không thể đăng nhập bằng Google (mã ${error.statusCode})."
                )
            }
        }
        return GoogleSignInOutcome.Error(
            error.message?.takeIf { it.isNotBlank() }
                ?: "Không thể đăng nhập bằng Google lúc này."
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
