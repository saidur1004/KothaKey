package io.github.saidur1004.kothakey.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * Balanced English + Bangla typography for the KothaKey Companion App.
 *
 * Uses Android's native [FontFamily.SansSerif] (Roboto + Noto Sans Bengali on API 26–36)
 * for 0 KB APK size overhead, paired with generous Bangla-safe line heights and
 * `includeFontPadding = true` so Bengali matra, kar, fola, and juktakkhor never clip
 * across system font scales (0.85x–1.50x).
 */
private val BanglaSafePlatformStyle = PlatformTextStyle(includeFontPadding = true)

private val BanglaSafeLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private val BaseFontFamily: FontFamily = FontFamily.SansSerif

val KothaKeyTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    titleLarge = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    titleMedium = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    titleSmall = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    bodyLarge = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    bodyMedium = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    bodySmall = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    labelLarge = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    labelMedium = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
    labelSmall = TextStyle(
        fontFamily = BaseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        platformStyle = BanglaSafePlatformStyle,
        lineHeightStyle = BanglaSafeLineHeightStyle,
    ),
)
