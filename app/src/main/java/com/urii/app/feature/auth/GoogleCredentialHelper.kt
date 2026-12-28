package com.urii.app.feature.auth

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.edit
import androidx.core.net.toUri
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.urii.app.core.network.NetworkConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MobileOAuthEvent(
    val provider: String,
    val ticket: String
)

object MobileOAuthBus {
    private val _pendingEvent = MutableStateFlow<MobileOAuthEvent?>(null)
    val pendingEvent: StateFlow<MobileOAuthEvent?> = _pendingEvent.asStateFlow()

    fun emit(provider: String, ticket: String) {
        if (ticket.isNotBlank()) {
            _pendingEvent.value = MobileOAuthEvent(provider = provider, ticket = ticket)
        }
    }

    fun consume() {
        _pendingEvent.value = null
    }
}

sealed interface GoogleSignInOutcome {
    data class Success(val accessToken: String) : GoogleSignInOutcome
    data class ResolutionRequired(val intentSenderRequest: IntentSenderRequest) : GoogleSignInOutcome
    data object FallbackToBrowser : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

/**
 * Requests a Google OAuth `access_token` (`openid`, `userinfo.email`, `userinfo.profile`) using
 * Google Play Services [Identity.getAuthorizationClient].
 *
 * This matches the existing backend endpoint `POST /api/auth/google` (which verifies an OAuth
 * `access_token` against `https://www.googleapis.com/oauth2/v3/userinfo`).
 *
 * Also handles clearing cached Google authorization & Facebook WebView cookies on logout so the
 * next login lets the user pick a different account instead of silently reusing the previous one.
 */
object GoogleCredentialHelper {
    private const val TAG = "GoogleSignIn"
    private const val PREFS_NAME = "urii_oauth_prefs"
    private const val KEY_LAST_GOOGLE_EMAIL = "last_google_email"
    private const val KEY_FORCE_GOOGLE_PICKER = "force_google_picker"
    private const val KEY_FORCE_FACEBOOK_PICKER = "force_facebook_picker"

    @Volatile
    private var lastAccessToken: String? = null

    private val requestedScopes = listOf(
        Scope("openid"),
        Scope("https://www.googleapis.com/auth/userinfo.email"),
        Scope("https://www.googleapis.com/auth/userinfo.profile"),
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun markGoogleAccountUsed(context: Context, email: String?) {
        if (!email.isNullOrBlank()) {
            prefs(context).edit {
                putString(KEY_LAST_GOOGLE_EMAIL, email.trim().lowercase())
                putBoolean(KEY_FORCE_GOOGLE_PICKER, false)
            }
        }
    }

    fun shouldForceFacebookAccountPicker(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FORCE_FACEBOOK_PICKER, true)

    fun clearForceFacebookAccountPicker(context: Context) {
        prefs(context).edit { putBoolean(KEY_FORCE_FACEBOOK_PICKER, false) }
    }

    /**
     * Clears cached Google OAuth consent and WebView cookies (Facebook) when logging out so the
     * user can choose a different account on the next login.
     */
    fun signOutForAccountSwitch(context: Context, currentUserEmail: String?) {
        val appContext = context.applicationContext
        val emailToRevoke = currentUserEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            ?: prefs(appContext).getString(KEY_LAST_GOOGLE_EMAIL, null)
        val tokenToClear = lastAccessToken
        lastAccessToken = null

        prefs(appContext).edit {
            putBoolean(KEY_FORCE_GOOGLE_PICKER, true)
            putBoolean(KEY_FORCE_FACEBOOK_PICKER, true)
            if (!emailToRevoke.isNullOrBlank()) {
                putString(KEY_LAST_GOOGLE_EMAIL, emailToRevoke)
            }
        }

        clearWebOAuthSession()

        val client = Identity.getAuthorizationClient(appContext)
        if (!tokenToClear.isNullOrBlank()) {
            runCatching {
                client.clearToken(
                    ClearTokenRequest.builder().setToken(tokenToClear).build()
                ).addOnFailureListener { e ->
                    Log.w(TAG, "clearToken failed on logout: ${e.message}")
                }
            }
        }
        if (!emailToRevoke.isNullOrBlank()) {
            runCatching {
                val revokeReq = RevokeAccessRequest.builder()
                    .setAccount(Account(emailToRevoke, "com.google"))
                    .setScopes(requestedScopes)
                    .build()
                client.revokeAccess(revokeReq)
                    .addOnSuccessListener {
                        Log.i(TAG, "revokeAccess succeeded for account switch")
                        prefs(appContext).edit { putBoolean(KEY_FORCE_GOOGLE_PICKER, false) }
                    }
                    .addOnFailureListener { e ->
                        Log.w(TAG, "revokeAccess failed on logout: ${e.message}")
                    }
            }
        }
    }

    fun clearWebOAuthSession(onDone: (() -> Unit)? = null) {
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies {
                cookieManager.flush()
                onDone?.invoke()
            }
            runCatching { WebStorage.getInstance().deleteAllData() }
        }.onFailure {
            Log.w(TAG, "Failed to clear WebView cookies: ${it.message}")
            onDone?.invoke()
        }
    }

    fun startGoogleAccessTokenFlow(
        context: Context,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null || (activity.isFinishing || activity.isDestroyed)) {
            onOutcome(
                GoogleSignInOutcome.Error("Không thể mở hộp thoại đăng nhập Google từ màn hình này.")
            )
            return
        }

        val appPrefs = prefs(activity)
        val shouldReset = appPrefs.getBoolean(KEY_FORCE_GOOGLE_PICKER, false)
        val emailToRevoke = appPrefs.getString(KEY_LAST_GOOGLE_EMAIL, null)
        if (shouldReset && !emailToRevoke.isNullOrBlank()) {
            val revokeReq = RevokeAccessRequest.builder()
                .setAccount(Account(emailToRevoke, "com.google"))
                .setScopes(requestedScopes)
                .build()
            Identity.getAuthorizationClient(activity)
                .revokeAccess(revokeReq)
                .addOnCompleteListener {
                    appPrefs.edit { putBoolean(KEY_FORCE_GOOGLE_PICKER, false) }
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        authorizeInternal(activity, onOutcome)
                    }
                }
        } else {
            authorizeInternal(activity, onOutcome)
        }
    }

    private fun authorizeInternal(
        activity: Activity,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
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
                    !token.isNullOrBlank() -> {
                        lastAccessToken = token
                        onOutcome(GoogleSignInOutcome.Success(token))
                    }
                    else -> {
                        Log.w(TAG, "authorize() succeeded without resolution or accessToken")
                        onOutcome(
                            GoogleSignInOutcome.Error("Không nhận được access token từ Google.")
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "authorize() failed: ${error.javaClass.simpleName} ${error.message}", error)
                onOutcome(mapGoogleError(error))
            }
    }

    fun handleAuthorizationResult(
        context: Context,
        resultCode: Int,
        data: Intent?
    ): GoogleSignInOutcome {
        val activity = context.findActivity() ?: return GoogleSignInOutcome.Error(
            "Không thể hoàn tất xác thực Google."
        )

        // Only treat as pure cancellation when Play Services returned no payload at all.
        if (data == null) {
            Log.w(TAG, "handleAuthorizationResult: resultCode=$resultCode, data=null")
            return if (resultCode == Activity.RESULT_CANCELED) {
                GoogleSignInOutcome.Cancelled
            } else {
                GoogleSignInOutcome.Error(
                    "Đăng nhập Google không trả về dữ liệu (mã kết quả $resultCode). Hãy kiểm tra OAuth Client ID Android (package ${context.packageName}) và SHA-1."
                )
            }
        }

        // Always inspect `data` via AuthorizationClient so ApiException (e.g. DEVELOPER_ERROR 10)
        // returned with non-OK result codes is surfaced instead of swallowed as Cancelled.
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            when {
                !token.isNullOrBlank() -> {
                    lastAccessToken = token
                    GoogleSignInOutcome.Success(token)
                }
                resultCode == Activity.RESULT_CANCELED -> GoogleSignInOutcome.Cancelled
                else -> {
                    Log.w(TAG, "handleAuthorizationResult: empty token (resultCode=$resultCode)")
                    GoogleSignInOutcome.Error("Không nhận được access token từ Google.")
                }
            }
        } catch (e: Exception) {
            Log.w(
                TAG,
                "getAuthorizationResultFromIntent failed (resultCode=$resultCode): ${e.javaClass.simpleName} ${e.message}",
                e
            )
            mapGoogleError(e)
        }
    }

    /**
     * Launches the Railway Google or Facebook OAuth flow in Chrome Custom Tabs (or default browser).
     * Works reliably on real devices (avoiding blank/blocked embedded WebViews) and on any machine
     * without requiring per-machine SHA-1 or Key Hash setup.
     */
    fun launchGoogleBrowserOAuth(context: Context, selectAccount: Boolean = true): Boolean =
        launchBrowserOAuth(context, provider = "google", selectAccount = selectAccount)

    fun launchFacebookBrowserOAuth(context: Context): Boolean =
        launchBrowserOAuth(context, provider = "facebook", selectAccount = false)

    fun launchFacebookLinkBrowserOAuth(context: Context, jwtToken: String): Boolean {
        val baseUrl = NetworkConfig.apiBaseUrl.trimEnd('/')
        val encodedToken = android.net.Uri.encode(jwtToken)
        val oauthUri = "$baseUrl/api/auth/oauth/facebook?client=android&token=$encodedToken".toUri()
        return openCustomTab(context, "facebook-link", oauthUri)
    }

    private fun launchBrowserOAuth(
        context: Context,
        provider: String,
        selectAccount: Boolean
    ): Boolean {
        val baseUrl = NetworkConfig.apiBaseUrl.trimEnd('/')
        val query = if (selectAccount) "client=android&select=1" else "client=android"
        val oauthUri = "$baseUrl/api/auth/oauth/$provider?$query".toUri()
        return openCustomTab(context, provider, oauthUri)
    }

    private fun openCustomTab(
        context: Context,
        label: String,
        oauthUri: android.net.Uri
    ): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, oauthUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            putExtras(Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
            })
            if (context.findActivity() == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse { err ->
            Log.w(TAG, "Failed to launch browser $label OAuth: ${err.message}", err)
            false
        }
    }

    private fun mapGoogleError(error: Exception): GoogleSignInOutcome {
        if (error is ApiException) {
            val rawMsg = error.message.orEmpty()
            return when (error.statusCode) {
                CommonStatusCodes.CANCELED -> {
                    val isConfigError = rawMsg.contains("caller", ignoreCase = true) ||
                        rawMsg.contains("not verified", ignoreCase = true) ||
                        rawMsg.contains("developer", ignoreCase = true) ||
                        rawMsg.contains("reauth", ignoreCase = true)
                    if (isConfigError) {
                        Log.i(TAG, "Native Google OAuth config error (16) -> falling back to browser OAuth")
                        GoogleSignInOutcome.FallbackToBrowser
                    } else {
                        GoogleSignInOutcome.Cancelled
                    }
                }
                CommonStatusCodes.DEVELOPER_ERROR -> {
                    Log.i(TAG, "Native Google OAuth DEVELOPER_ERROR (10) -> falling back to browser OAuth")
                    GoogleSignInOutcome.FallbackToBrowser
                }
                CommonStatusCodes.NETWORK_ERROR -> GoogleSignInOutcome.Error(
                    "Lỗi kết nối mạng khi xác thực Google. Vui lòng kiểm tra Internet và thử lại."
                )
                CommonStatusCodes.SIGN_IN_REQUIRED -> {
                    Log.i(TAG, "No Google account on Play Services -> falling back to browser OAuth")
                    GoogleSignInOutcome.FallbackToBrowser
                }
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
