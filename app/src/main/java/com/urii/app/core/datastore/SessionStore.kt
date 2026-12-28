// Suppress deprecation from androidx.security:security-crypto 1.1.0-alpha07 until migrating to Tink/Keystore in a dedicated task.
@file:Suppress("DEPRECATION")

package com.urii.app.core.datastore

import android.content.Context
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SessionUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String = "user",
    val phone: String? = null,
    val avatar: String? = null
)

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val prefs = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _token = MutableStateFlow(prefs.getString(KEY_TOKEN, null))
    val token: StateFlow<String?> = _token.asStateFlow()

    private val _currentUser = MutableStateFlow(readUser())
    val currentUser: StateFlow<SessionUser?> = _currentUser.asStateFlow()

    private val _sessionRejectedCode = MutableStateFlow<String?>(null)
    val sessionRejectedCode: StateFlow<String?> = _sessionRejectedCode.asStateFlow()

    fun getToken(): String? = _token.value

    fun saveSession(token: String, user: SessionUser) {
        prefs.edit {
            putString(KEY_TOKEN, token)
            putString(KEY_USER, json.encodeToString(user))
        }
        _token.value = token
        _currentUser.value = user
        _sessionRejectedCode.value = null
    }

    fun updateUser(user: SessionUser) {
        prefs.edit { putString(KEY_USER, json.encodeToString(user)) }
        _currentUser.value = user
    }

    fun clearSession() {
        prefs.edit { remove(KEY_TOKEN).remove(KEY_USER) }
        _token.value = null
        _currentUser.value = null
    }

    fun clearRejectedSession(rejectedToken: String, code: String): Boolean {
        if (_token.value != rejectedToken) return false
        clearSession()
        _sessionRejectedCode.value = code
        return true
    }

    fun consumeSessionRejectedCode() {
        _sessionRejectedCode.value = null
    }

    private fun readUser(): SessionUser? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching { json.decodeFromString<SessionUser>(raw) }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "urii_secure_session"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER = "session_user"
    }
}
