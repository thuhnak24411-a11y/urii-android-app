package com.urii.app.core.designsystem

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Official Urii brand palette — Cute Handmade · Retro Checkerboard · Warm & Playful.
 * Derived directly from the official Urii logo and mascot.
 */
object UriiColors {
    // Core brand colors
    val Primary = Color(0xFFB20D16)            // Đỏ thương hiệu Urii
    val PrimaryDark = Color(0xFF7D1018)        // Đỏ rượu vang nhấn đậm
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFF5D5D0)   // Hồng phấn thương hiệu
    val OnPrimaryContainer = Color(0xFF7D1018)

    val Secondary = Color(0xFFA8000A)          // Đỏ đậm bổ trợ
    val OnSecondary = Color(0xFFFFFFFF)

    val Cream = Color(0xFFFFF0C2)              // Kem vàng thương hiệu
    val OnCream = Color(0xFF54252A)

    // Surfaces & text (warm ivory base, high-contrast burgundy-brown text)
    val Surface = Color(0xFFFFFAF0)            // Trắng ngà nền chính
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceContainer = Color(0xFFFFF5E4)   // Kem nhạt ấm
    val SurfaceContainerHigh = Color(0xFFF5E6D3)

    val OnSurface = Color(0xFF54252A)          // Nâu đỏ tương phản cao
    val OnSurfaceVariant = Color(0xFF7A5357)   // Nâu đỏ trầm cho mô tả phụ

    val Outline = Color(0xFFD9C0BA)
    val OutlineVariant = Color(0xFFEAD7D1)

    // Semantic feedback
    val Success = Color(0xFF1F6E35)
    val OnSuccess = Color(0xFFFFFFFF)
    val SuccessContainer = Color(0xFFE8F5E9)
    val OnSuccessContainer = Color(0xFF145024)

    val Warning = Color(0xFF9A5B00)
    val OnWarning = Color(0xFFFFFFFF)
    val WarningContainer = Color(0xFFFFF0C2)
    val OnWarningContainer = Color(0xFF663B00)

    val Error = Color(0xFFA8000A)
    val OnError = Color(0xFFFFFFFF)
    val ErrorContainer = Color(0xFFFCE4E2)
    val OnErrorContainer = Color(0xFF6E0810)

    // Shared soft handmade tokens (kept compatible across all feature screens)
    val HeroCream = Color(0xFFFFF8E8)
    val SoftCardBorder = Color(0xFFEEDBD5)
    val SoftDivider = Color(0xFFEAD2CC)
    val SoftInputBg = Color(0xFFFFF6EA)
    val SoftBlushTint = Color(0xFFFBEAE6)
    val SoftTaglineBorder = Color(0xFFEFC5BE)
    val SoftDotMuted = Color(0xFFE7B3AC)
    val SoftDotLight = Color(0xFFF5D5D0)
    val SoftProductsTile = Color(0xFFFBEAE6)
    val SoftMapsTile = Color(0xFFFFF3CC)
    val SoftOrderTile = Color(0xFFF9E2DC)
    val SoftLavenderTile = Color(0xFFF5E4DF)
    val SoftSkyTile = Color(0xFFFFF0C2)
}

/**
 * Controlled brand gradients — use sparingly on primary CTAs and featured hero/banner areas only.
 */
object UriiGradients {
    val BrandRed: Brush
        get() = Brush.linearGradient(
            colors = listOf(UriiColors.Primary, UriiColors.PrimaryDark)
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
