package com.urii.app.feature.auth

import android.annotation.SuppressLint
import android.os.Message
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.urii.app.core.datastore.SessionUser
import com.urii.app.core.network.NetworkConfig
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.data.remote.dto.AuthUserDto
import com.urii.app.domain.model.UserRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class OAuthCallbackPayload(
    val type: String = "",
    val provider: String = "",
    val ok: Boolean = false,
    val status: Int = 0,
    val message: String = "",
    val token: String? = null,
    val user: AuthUserDto? = null
)

private val oauthJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * Opens the existing backend Facebook Authorization Code flow (`GET /api/auth/oauth/facebook`)
 * in an embedded WebView dialog and reads the JSON payload written by `oauthCallback`
 * into `<script id="oauth-payload" type="application/json">`.
 *
 * When [forceAccountPicker] is true (e.g. after logout), WebView cookies & storage are cleared
 * first so Facebook asks which account to use instead of reusing the previous session cookie.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FacebookOAuthDialog(
    forceAccountPicker: Boolean,
    onSuccess: (token: String, user: SessionUser) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseUrl = remember { NetworkConfig.apiBaseUrl.trimEnd('/') }
    val expectedHost = remember(baseUrl) { baseUrl.toUri().host.orEmpty() }
    val startUrl = remember(baseUrl) { "$baseUrl/api/auth/oauth/facebook" }

    var isLoading by remember { mutableStateOf(true) }
    var handled by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            if (!handled) {
                handled = true
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = UriiColors.SurfaceCard,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UriiColors.SurfaceCard)
                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Đăng nhập Facebook",
                        style = MaterialTheme.typography.titleMedium,
                        color = UriiColors.OnSurface
                    )
                    IconButton(onClick = {
                        if (!handled) {
                            handled = true
                            onDismiss()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Đóng",
                            tint = UriiColors.OnSurfaceVariant
                        )
                    }
                }
                if (isLoading) {
                    LinearProgressIndicator(
                        color = UriiColors.Primary,
                        trackColor = UriiColors.PrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    HorizontalDivider(color = UriiColors.OutlineVariant)
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                                settings.setSupportMultipleWindows(false)
                                // Remove WebView default marker quirks while staying a standard mobile UA
                                settings.javaScriptCanOpenWindowsAutomatically = false

                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        isLoading = newProgress < 100
                                    }

                                    override fun onCloseWindow(window: WebView?) {
                                        if (!handled) {
                                            handled = true
                                            onDismiss()
                                        }
                                    }

                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?
                                    ): Boolean = false
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        val parsed = url?.toUri() ?: return
                                        val isCallback = parsed.scheme == "https" &&
                                            parsed.host.equals(expectedHost, ignoreCase = true) &&
                                            parsed.path?.contains("/api/auth/oauth/facebook/callback") == true

                                        if (!isCallback || handled || view == null) return

                                        view.evaluateJavascript(
                                            "(function(){var el=document.getElementById('oauth-payload');return el?el.textContent:'';})();"
                                        ) { rawJsResult ->
                                            if (handled) return@evaluateJavascript
                                            val jsonText = unescapeEvaluateJsString(rawJsResult)
                                            if (jsonText.isBlank()) {
                                                handled = true
                                                onError("Không đọc được phản hồi đăng nhập Facebook từ máy chủ.")
                                                return@evaluateJavascript
                                            }
                                            runCatching {
                                                oauthJson.decodeFromString<OAuthCallbackPayload>(jsonText)
                                            }.onSuccess { payload ->
                                                handled = true
                                                val token = payload.token.orEmpty()
                                                val dto = payload.user
                                                if (payload.ok && token.isNotBlank() && dto != null) {
                                                    GoogleCredentialHelper.clearForceFacebookAccountPicker(context)
                                                    onSuccess(
                                                        token,
                                                        SessionUser(
                                                            id = (dto.id ?: dto.mongoId).orEmpty(),
                                                            name = dto.name,
                                                            email = dto.email,
                                                            role = UserRole.fromApi(dto.role).apiValue,
                                                            phone = dto.phone?.takeIf { it.isNotBlank() },
                                                            avatar = dto.avatar?.takeIf { it.isNotBlank() }
                                                        )
                                                    )
                                                } else {
                                                    onError(
                                                        payload.message.ifBlank {
                                                            "Đăng nhập Facebook không thành công."
                                                        }
                                                    )
                                                }
                                            }.onFailure { err ->
                                                Log.w("FacebookOAuth", "Failed to parse payload: ${err.message}", err)
                                                handled = true
                                                onError("Không thể xử lý dữ liệu đăng nhập Facebook.")
                                            }
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true && !handled) {
                                            handled = true
                                            onError("Lỗi kết nối khi đăng nhập Facebook. Vui lòng thử lại.")
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        val isCallback = request?.url?.path?.contains("/api/auth/oauth/facebook/callback") == true
                                        val status = errorResponse?.statusCode ?: 0
                                        if (request?.isForMainFrame == true && !isCallback && status >= 400 && !handled) {
                                            Log.w("FacebookOAuth", "HTTP error $status on ${request.url}")
                                            handled = true
                                            onError("Không thể kết nối trang đăng nhập Facebook (HTTP $status).")
                                        }
                                    }
                                }

                                if (forceAccountPicker) {
                                    GoogleCredentialHelper.clearWebOAuthSession {
                                        post { loadUrl(startUrl) }
                                    }
                                } else {
                                    loadUrl(startUrl)
                                }
                            }
                        },
                        onRelease = { webView ->
                            runCatching {
                                webView.stopLoading()
                                webView.destroy()
                            }
                        }
                    )
                }
            }
        }
    }
}

private fun unescapeEvaluateJsString(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    return runCatching {
        oauthJson.decodeFromString<String>(raw)
    }.getOrElse {
        raw.trim().removeSurrounding("\"")
    }
}
