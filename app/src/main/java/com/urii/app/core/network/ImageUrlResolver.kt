package com.urii.app.core.network

/**
 * Normalizes inconsistent image paths returned by `my-server-mongodb`
 * (`images/...`, `/images/...`, `/api/images/...`, or absolute URLs).
 */
object ImageUrlResolver {
    fun resolve(raw: String?, baseUrl: String = NetworkConfig.apiBaseUrl): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        if (
            value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true) ||
            value.startsWith("data:image/", ignoreCase = true)
        ) {
            return value
        }

        val normalizedBase = baseUrl.trimEnd('/')
        return when {
            value.startsWith("/api/images/") -> "$normalizedBase$value"
            value.startsWith("api/images/") -> "$normalizedBase/$value"
            value.startsWith("/images/") -> "$normalizedBase/api$value"
            value.startsWith("images/") -> "$normalizedBase/api/$value"
            value.startsWith("/assets/") -> "$normalizedBase/api/images/${value.removePrefix("/assets/")}"
            value.startsWith("assets/") -> "$normalizedBase/api/images/${value.removePrefix("assets/")}"
            value.startsWith("/") -> "$normalizedBase$value"
            else -> "$normalizedBase/$value"
        }
    }
}
