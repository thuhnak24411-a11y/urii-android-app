package com.urii.app.core.network

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists cookies such as `urii_reaction_guest` required by backend guest chat ownership
 * and Socket.IO handshake verification.
 */
@Singleton
class PersistentCookieJar @Inject constructor(
    @ApplicationContext context: Context
) : CookieJar {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cache = ConcurrentHashMap<String, List<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val host = url.host
        val merged = (cache[host].orEmpty() + cookies)
            .associateBy { "${it.name}:${it.path}" }
            .values
            .filter { it.expiresAt > System.currentTimeMillis() }
        cache[host] = merged
        val raw = merged.joinToString("\n") { "${it.name}=${it.value};path=${it.path};exp=${it.expiresAt}" }
        prefs.edit { putString(host, raw) }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host
        val cookies = cache[host] ?: loadHost(host).also { cache[host] = it }
        val now = System.currentTimeMillis()
        return cookies.filter { it.expiresAt > now && it.matches(url) }
    }

    fun cookieHeaderFor(baseUrl: String): String? {
        val host = runCatching { java.net.URI(baseUrl).host }.getOrNull() ?: return null
        val cookies = cache[host] ?: loadHost(host).also { cache[host] = it }
        val valid = cookies.filter { it.expiresAt > System.currentTimeMillis() }
        return if (valid.isEmpty()) null else valid.joinToString("; ") { "${it.name}=${it.value}" }
    }

    private fun loadHost(host: String): List<Cookie> {
        val raw = prefs.getString(host, null) ?: return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split(";")
            val pair = parts.firstOrNull()?.split("=", limit = 2) ?: return@mapNotNull null
            if (pair.size != 2) return@mapNotNull null
            val path = parts.find { it.startsWith("path=") }?.removePrefix("path=") ?: "/"
            val exp = parts.find { it.startsWith("exp=") }?.removePrefix("exp=")?.toLongOrNull()
                ?: (System.currentTimeMillis() + 86_400_000L)
            Cookie.Builder()
                .name(pair[0])
                .value(pair[1])
                .domain(host)
                .path(path)
                .expiresAt(exp)
                .build()
        }.toList()
    }

    companion object {
        private const val PREFS_NAME = "urii_cookie_store"
    }
}
