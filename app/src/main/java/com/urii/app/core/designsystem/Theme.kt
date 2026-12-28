package com.urii.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

@Composable
fun UriiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UriiLightColorScheme,
        typography = UriiTypography,
        shapes = UriiShapes,
        content = content
    )
}
