package com.urii.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val UriiLightColorScheme = lightColorScheme(
    primary = UriiColors.Primary,
    onPrimary = UriiColors.OnPrimary,
    primaryContainer = UriiColors.PrimaryContainer,
    onPrimaryContainer = UriiColors.OnPrimaryContainer,
    secondary = UriiColors.Secondary,
    onSecondary = UriiColors.OnSecondary,
    secondaryContainer = UriiColors.Cream,
    onSecondaryContainer = UriiColors.OnCream,
    background = UriiColors.Surface,
    onBackground = UriiColors.OnSurface,
    surface = UriiColors.Surface,
    onSurface = UriiColors.OnSurface,
    surfaceVariant = UriiColors.SurfaceContainer,
    onSurfaceVariant = UriiColors.OnSurfaceVariant,
    surfaceContainerLowest = UriiColors.SurfaceCard,
    surfaceContainerLow = UriiColors.Surface,
    surfaceContainer = UriiColors.SurfaceContainer,
    surfaceContainerHigh = UriiColors.SurfaceContainerHigh,
    outline = UriiColors.Outline,
    outlineVariant = UriiColors.OutlineVariant,
    error = UriiColors.Error,
    onError = UriiColors.OnError,
    errorContainer = UriiColors.ErrorContainer,
    onErrorContainer = UriiColors.OnErrorContainer
)

private val UriiDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF7A7E),
    onPrimary = Color(0xFF3E0306),
    primaryContainer = Color(0xFF5A161B),
    onPrimaryContainer = Color(0xFFFFDAD8),
    secondary = Color(0xFFFFB4AB),
    onSecondary = Color(0xFF4B090D),
    secondaryContainer = Color(0xFF4B3720),
    onSecondaryContainer = Color(0xFFFFF0C2),
    background = Color(0xFF1A1212),
    onBackground = Color(0xFFF6EBE8),
    surface = Color(0xFF1A1212),
    onSurface = Color(0xFFF6EBE8),
    surfaceVariant = Color(0xFF2B1E1F),
    onSurfaceVariant = Color(0xFFD5BCB7),
    surfaceContainerLowest = Color(0xFF140E0E),
    surfaceContainerLow = Color(0xFF221718),
    surfaceContainer = Color(0xFF2B1E1F),
    surfaceContainerHigh = Color(0xFF382728),
    outline = Color(0xFF6B504E),
    outlineVariant = Color(0xFF443030),
    error = Color(0xFFFF897D),
    onError = Color(0xFF510408),
    errorContainer = Color(0xFF6B1015),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun UriiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) UriiDarkColorScheme else UriiLightColorScheme,
        typography = UriiTypography,
        shapes = UriiShapes,
        content = content
    )
}
