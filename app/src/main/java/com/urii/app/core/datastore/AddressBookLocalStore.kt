package com.urii.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.addressBookDataStore by preferencesDataStore(name = "urii_address_book")

@Serializable
data class SavedAddress(
    val id: String,
    val receiverName: String,
    val phone: String,
    val detail: String,
    val ward: String,
    val province: String,
    val fullAddress: String,
    val isDefault: Boolean = false
)

/**
 * Local multi-address book scoped per `userId`, as Backend `User` schema only stores a single
 * `address` string. The default address should be synced to `PATCH /api/auth/me`.
 */
@Singleton
class AddressBookLocalStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val json: Json
) {
    private fun keyFor(userId: String) = stringPreferencesKey("addresses_${userId.trim()}")

    fun observeAddresses(userId: String): Flow<List<SavedAddress>> =
        context.addressBookDataStore.data.map { prefs ->
            val raw = prefs[keyFor(userId)] ?: return@map emptyList()
            runCatching { json.decodeFromString<List<SavedAddress>>(raw) }.getOrDefault(emptyList())
        }

    suspend fun saveAddresses(userId: String, addresses: List<SavedAddress>) {
        context.addressBookDataStore.edit { prefs ->
            prefs[keyFor(userId)] = json.encodeToString(addresses)
        }
    }

    suspend fun upsertAddress(userId: String, address: SavedAddress) {
        context.addressBookDataStore.edit { prefs ->
            val key = keyFor(userId)
            val current = prefs[key]
                ?.let { runCatching { json.decodeFromString<List<SavedAddress>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val normalized = if (address.isDefault || current.isEmpty()) {
                current.replaceAll { it.copy(isDefault = false) }
                address.copy(isDefault = true)
            } else {
                address
            }
            val index = current.indexOfFirst { it.id == normalized.id }
            if (index >= 0) current[index] = normalized else current.add(0, normalized)
            prefs[key] = json.encodeToString(current)
        }
    }

    suspend fun deleteAddress(userId: String, addressId: String) {
        context.addressBookDataStore.edit { prefs ->
            val key = keyFor(userId)
            val updated = prefs[key]
                ?.let { runCatching { json.decodeFromString<List<SavedAddress>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.id == addressId }
                .toMutableList()
            if (updated.isNotEmpty() && updated.none { it.isDefault }) {
                updated[0] = updated[0].copy(isDefault = true)
            }
            prefs[key] = json.encodeToString(updated)
        }
    }
}
