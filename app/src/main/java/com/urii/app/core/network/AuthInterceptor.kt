package com.urii.app.core.network

import com.urii.app.core.datastore.SessionStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Attaches JWT Bearer token to backend API requests and handles session revocation codes
 * returned by `my-server-mongodb/middleware/auth.js` (`ACCOUNT_LOCKED`, `SESSION_REVOKED`).
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionStore: SessionStore,
    private val json: Json
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val apiHost = runCatching { java.net.URI(NetworkConfig.apiBaseUrl).host }.getOrNull()
        val isBackendRequest = apiHost != null && original.url.host.equals(apiHost, ignoreCase = true)

        if (!isBackendRequest) {
            return chain.proceed(original)
        }

        val currentToken = sessionStore.getToken()
        val hasAuthHeader = original.header("Authorization") != null
        val request = if (!hasAuthHeader && !currentToken.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $currentToken")
                .build()
        } else {
            original
        }

        val response = chain.proceed(request)
        if (!currentToken.isNullOrBlank() && (response.code == 401 || response.code == 403)) {
            val errorCode = runCatching {
                val peek = response.peekBody(4096).string()
                json.parseToJsonElement(peek).jsonObject["code"]?.jsonPrimitive?.content
            }.getOrNull()
            if (errorCode == "ACCOUNT_LOCKED" || errorCode == "SESSION_REVOKED") {
                sessionStore.clearRejectedSession(currentToken, errorCode)
            }
        }
        return response
    }
}
