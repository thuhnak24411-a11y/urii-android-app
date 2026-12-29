package com.urii.app.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lightweight reactive runtime i18n helper supporting instant Vietnamese / English switching
 * without recreating the Activity or losing navigation state.
 */
object UriiStrings {
    var language by mutableStateOf("vi")
    val isEnglish: Boolean get() = language == "en"

    fun t(vi: String, en: String): String = if (isEnglish) en else vi
}
