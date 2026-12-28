package com.urii.app.domain.model

/**
 * Matches `my-server-mongodb/models/User.js` (`enum: ['user', 'admin']`).
 */
enum class UserRole(val apiValue: String) {
    USER("user"),
    ADMIN("admin");

    companion object {
        fun fromApi(raw: String?): UserRole =
            entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) } ?: USER
    }
}
