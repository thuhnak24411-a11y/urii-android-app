package com.urii.app.core.datastore

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class UriiAppSettings(
    val themeMode: String = "light", // "light" | "dark" (default light)
    val language: String = "vi",     // "vi" | "en"
    val notifOrders: Boolean = true,
    val notifPromo: Boolean = true,
    val notifCommunity: Boolean = true,
    val gameSoundEnabled: Boolean = true
)

@Singleton
class UriiSettingsStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<UriiAppSettings> = _settings.asStateFlow()

    private fun readSettings(): UriiAppSettings {
        val rawTheme = prefs.getString(KEY_THEME, "light") ?: "light"
        return UriiAppSettings(
            themeMode = if (rawTheme == "dark") "dark" else "light",
            language = prefs.getString(KEY_LANG, "vi") ?: "vi",
            notifOrders = prefs.getBoolean(KEY_NOTIF_ORDERS, true),
            notifPromo = prefs.getBoolean(KEY_NOTIF_PROMO, true),
            notifCommunity = prefs.getBoolean(KEY_NOTIF_COMMUNITY, true),
            gameSoundEnabled = prefs.getBoolean(KEY_GAME_SOUND, true)
        )
    }

    fun setThemeMode(mode: String) {
        val clean = if (mode == "dark") "dark" else "light"
        prefs.edit(commit = true) { putString(KEY_THEME, clean) }
        _settings.value = _settings.value.copy(themeMode = clean)
    }

    fun setLanguage(lang: String) {
        prefs.edit { putString(KEY_LANG, lang) }
        _settings.value = _settings.value.copy(language = lang)
    }

    fun setNotifOrders(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIF_ORDERS, enabled) }
        _settings.value = _settings.value.copy(notifOrders = enabled)
    }

    fun setNotifPromo(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIF_PROMO, enabled) }
        _settings.value = _settings.value.copy(notifPromo = enabled)
    }

    fun setNotifCommunity(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIF_COMMUNITY, enabled) }
        _settings.value = _settings.value.copy(notifCommunity = enabled)
    }

    fun setGameSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GAME_SOUND, enabled) }
        _settings.value = _settings.value.copy(gameSoundEnabled = enabled)
    }

    fun coverUrlFor(userId: String?): String =
        if (userId.isNullOrBlank()) "" else prefs.getString("cover_$userId", "").orEmpty()

    fun setCoverUrlFor(userId: String?, url: String) {
        if (userId.isNullOrBlank()) return
        prefs.edit(commit = true) { putString("cover_$userId", url) }
    }

    fun bioFor(userId: String?): String =
        if (userId.isNullOrBlank()) "" else prefs.getString("bio_$userId", "").orEmpty()

    fun setBioFor(userId: String?, bio: String) {
        if (userId.isNullOrBlank()) return
        prefs.edit(commit = true) { putString("bio_$userId", bio.trim()) }
    }

    fun likedReviewIds(): Set<String> =
        prefs.getStringSet("liked_review_ids", emptySet())?.toSet().orEmpty()

    fun toggleLikedReview(reviewId: String): Set<String> {
        val next = likedReviewIds().toMutableSet()
        if (!next.add(reviewId)) next.remove(reviewId)
        prefs.edit { putStringSet("liked_review_ids", next) }
        return next
    }

    fun recentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, "").orEmpty()
        return raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }
    }

    fun addRecentSearch(query: String): List<String> {
        val clean = query.trim()
        if (clean.isEmpty()) return recentSearches()
        val updated = (listOf(clean) + recentSearches().filterNot { it.equals(clean, ignoreCase = true) }).take(8)
        prefs.edit(commit = true) { putString(KEY_RECENT_SEARCHES, updated.joinToString("\n")) }
        return updated
    }

    fun removeRecentSearch(query: String): List<String> {
        val updated = recentSearches().filterNot { it.equals(query.trim(), ignoreCase = true) }
        prefs.edit(commit = true) { putString(KEY_RECENT_SEARCHES, updated.joinToString("\n")) }
        return updated
    }

    fun clearRecentSearches(): List<String> {
        prefs.edit(commit = true) { remove(KEY_RECENT_SEARCHES) }
        return emptyList()
    }

    fun clearAppCache(): Long {
        var bytes = 0L
        runCatching {
            val cacheDir = context.cacheDir
            if (cacheDir != null && cacheDir.exists()) {
                cacheDir.walkTopDown().forEach { f ->
                    if (f.isFile) bytes += f.length()
                }
                cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
        }
        return bytes
    }

    companion object {
        private const val PREFS_NAME = "urii_app_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANG = "language"
        private const val KEY_NOTIF_ORDERS = "notif_orders"
        private const val KEY_NOTIF_PROMO = "notif_promo"
        private const val KEY_NOTIF_COMMUNITY = "notif_community"
        private const val KEY_GAME_SOUND = "game_sound_enabled"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
    }
}
