package com.urii.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UriiLightColorScheme = lightColorScheme(
    primary = Color(0xFFB20D16),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF5D5D0),
    onPrimaryContainer = Color(0xFF7D1018),
    secondary = Color(0xFFA8000A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF0C2),
    onSecondaryContainer = Color(0xFF54252A),
    background = Color(0xFFFFFAF0),
    onBackground = Color(0xFF54252A),
    surface = Color(0xFFFFFAF0),
    onSurface = Color(0xFF54252A),
    surfaceVariant = Color(0xFFFFF5E4),
    onSurfaceVariant = Color(0xFF7A5357),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFAF0),
    surfaceContainer = Color(0xFFFFF5E4),
    surfaceContainerHigh = Color(0xFFF5E6D3),
    outline = Color(0xFFD9C0BA),
    outlineVariant = Color(0xFFEAD7D1),
    error = Color(0xFFA8000A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE4E2),
    onErrorContainer = Color(0xFF6E0810)
)

private val UriiDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF6B70),
    onPrimary = Color(0xFF2B0507),
    primaryContainer = Color(0xFF4F1A1F),
    onPrimaryContainer = Color(0xFFFFDAD8),
    secondary = Color(0xFFFF8F8A),
    onSecondary = Color(0xFF2E0507),
    secondaryContainer = Color(0xFF3E2E22),
    onSecondaryContainer = Color(0xFFFFF0C2),
    background = Color(0xFF1B1314),
    onBackground = Color(0xFFF5E9E6),
    surface = Color(0xFF1B1314),
    onSurface = Color(0xFFF5E9E6),
    surfaceVariant = Color(0xFF322527),
    onSurfaceVariant = Color(0xFFCBB0AB),
    surfaceContainerLowest = Color(0xFF281D1F),
    surfaceContainerLow = Color(0xFF221819),
    surfaceContainer = Color(0xFF322527),
    surfaceContainerHigh = Color(0xFF3E2E30),
    outline = Color(0xFF6B504E),
    outlineVariant = Color(0xFF463234),
    error = Color(0xFFFF897D),
    onError = Color(0xFF4B0509),
    errorContainer = Color(0xFF5A161A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun UriiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Keep custom UriiColors reactive in sync with MaterialTheme
    UriiColors.isDark = darkTheme
    MaterialTheme(
        colorScheme = if (darkTheme) UriiDarkColorScheme else UriiLightColorScheme,
        typography = UriiTypography,
        shapes = UriiShapes,
        content = content
    )
}
