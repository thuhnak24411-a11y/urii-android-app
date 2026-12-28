package com.urii.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.urii.app.R

val NunitoRoundedFontFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)

val RedHatMonoFontFamily = FontFamily(
    Font(R.font.red_hat_mono_medium, FontWeight.Medium)
)

private val VietnameseLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

val UriiMonoStyle = TextStyle(
    fontFamily = RedHatMonoFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
    lineHeightStyle = VietnameseLineHeightStyle
)

val UriiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.15).sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.1).sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = NunitoRoundedFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = VietnameseLineHeightStyle
    )
)
