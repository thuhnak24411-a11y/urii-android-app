package com.urii.app.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Official Urii brand palette — Cute Handmade · Retro Checkerboard · Warm & Playful.
 * All surface/card/text tokens react live to `isDark` so toggling Dark Mode switches
 * the entire app seamlessly into a warm burgundy-espresso theme (no harsh B/W).
 */
object UriiColors {
    var isDark by mutableStateOf(false)

    // Core brand colors (always warm & recognizable)
    val Primary: Color get() = if (isDark) Color(0xFFFF6B70) else Color(0xFFB20D16)
    val PrimaryDark: Color get() = if (isDark) Color(0xFFFFD8D5) else Color(0xFF7D1018)
    val OnPrimary: Color get() = if (isDark) Color(0xFF2B0507) else Color(0xFFFFFFFF)
    val PrimaryContainer: Color get() = if (isDark) Color(0xFF4F1A1F) else Color(0xFFF5D5D0)
    val OnPrimaryContainer: Color get() = if (isDark) Color(0xFFFFDAD8) else Color(0xFF7D1018)

    val Secondary: Color get() = if (isDark) Color(0xFFFF8F8A) else Color(0xFFA8000A)
    val OnSecondary: Color get() = if (isDark) Color(0xFF2E0507) else Color(0xFFFFFFFF)

    val Cream: Color get() = if (isDark) Color(0xFF3E2E22) else Color(0xFFFFF0C2)
    val OnCream: Color get() = if (isDark) Color(0xFFFFF0C2) else Color(0xFF54252A)

    // Surfaces & text
    val Surface: Color get() = if (isDark) Color(0xFF1B1314) else Color(0xFFFFFAF0)
    val SurfaceCard: Color get() = if (isDark) Color(0xFF281D1F) else Color(0xFFFFFFFF)
    val SurfaceContainer: Color get() = if (isDark) Color(0xFF322527) else Color(0xFFFFF5E4)
    val SurfaceContainerHigh: Color get() = if (isDark) Color(0xFF3E2E30) else Color(0xFFF5E6D3)

    val OnSurface: Color get() = if (isDark) Color(0xFFF5E9E6) else Color(0xFF54252A)
    val OnSurfaceVariant: Color get() = if (isDark) Color(0xFFCBB0AB) else Color(0xFF7A5357)

    val Outline: Color get() = if (isDark) Color(0xFF6B504E) else Color(0xFFD9C0BA)
    val OutlineVariant: Color get() = if (isDark) Color(0xFF463234) else Color(0xFFEAD7D1)

    // Semantic feedback
    val Success: Color get() = if (isDark) Color(0xFF7CE095) else Color(0xFF1F6E35)
    val OnSuccess: Color get() = if (isDark) Color(0xFF0A2E14) else Color(0xFFFFFFFF)
    val SuccessContainer: Color get() = if (isDark) Color(0xFF1B3A23) else Color(0xFFE8F5E9)
    val OnSuccessContainer: Color get() = if (isDark) Color(0xFF9AF0AE) else Color(0xFF145024)

    val Warning: Color get() = if (isDark) Color(0xFFFFC966) else Color(0xFF9A5B00)
    val OnWarning: Color get() = if (isDark) Color(0xFF332000) else Color(0xFFFFFFFF)
    val WarningContainer: Color get() = if (isDark) Color(0xFF463315) else Color(0xFFFFF0C2)
    val OnWarningContainer: Color get() = if (isDark) Color(0xFFFFE09E) else Color(0xFF663B00)

    val Error: Color get() = if (isDark) Color(0xFFFF897D) else Color(0xFFA8000A)
    val OnError: Color get() = if (isDark) Color(0xFF4B0509) else Color(0xFFFFFFFF)
    val ErrorContainer: Color get() = if (isDark) Color(0xFF5A161A) else Color(0xFFFCE4E2)
    val OnErrorContainer: Color get() = if (isDark) Color(0xFFFFDAD6) else Color(0xFF6E0810)

    // Shared soft handmade tokens
    val HeroCream: Color get() = if (isDark) Color(0xFF2F2324) else Color(0xFFFFF8E8)
    val SoftCardBorder: Color get() = if (isDark) Color(0xFF4A3638) else Color(0xFFEEDBD5)
    val SoftDivider: Color get() = if (isDark) Color(0xFF433032) else Color(0xFFEAD2CC)
    val SoftInputBg: Color get() = if (isDark) Color(0xFF2E2223) else Color(0xFFFFF6EA)
    val SoftBlushTint: Color get() = if (isDark) Color(0xFF3C2527) else Color(0xFFFBEAE6)
    val SoftTaglineBorder: Color get() = if (isDark) Color(0xFF643B3E) else Color(0xFFEFC5BE)
    val SoftDotMuted: Color get() = if (isDark) Color(0xFF7D5053) else Color(0xFFE7B3AC)
    val SoftDotLight: Color get() = if (isDark) Color(0xFF4F2B2E) else Color(0xFFF5D5D0)
    val SoftProductsTile: Color get() = if (isDark) Color(0xFF3F2629) else Color(0xFFFBEAE6)
    val SoftMapsTile: Color get() = if (isDark) Color(0xFF3D3120) else Color(0xFFFFF3CC)
    val SoftOrderTile: Color get() = if (isDark) Color(0xFF422726) else Color(0xFFF9E2DC)
    val SoftLavenderTile: Color get() = if (isDark) Color(0xFF3A292B) else Color(0xFFF5E4DF)
    val SoftSkyTile: Color get() = if (isDark) Color(0xFF3A2E20) else Color(0xFFFFF0C2)
}

/**
 * Controlled brand gradients — react to Light/Dark automatically.
 */
object UriiGradients {
    val BrandRed: Brush
        get() = Brush.linearGradient(
            colors = if (UriiColors.isDark) listOf(Color(0xFFD63B42), Color(0xFF8C1B22))
            else listOf(Color(0xFFB20D16), Color(0xFF7D1018))
        )

    val WarmCream: Brush
        get() = Brush.linearGradient(
            colors = listOf(UriiColors.Cream, UriiColors.Surface)
        )

    val HeroWarmBackdrop: Brush
        get() = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to UriiColors.Cream.copy(alpha = 0.55f),
                0.42f to UriiColors.Surface,
                1.0f to UriiColors.Surface
            )
        )
}
