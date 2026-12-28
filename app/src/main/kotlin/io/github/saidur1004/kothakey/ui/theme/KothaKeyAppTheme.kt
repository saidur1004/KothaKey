package io.github.saidur1004.kothakey.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KothaKeyAppColorTokens
import io.github.saidur1004.kothakey.core.design.KothaKeyAppColors
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes

@Immutable
data class KothaKeyComposeColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val surfaceMuted: Color,
    val borderHairline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val statusSuccess: Color,
    val statusSuccessBg: Color,
    val statusWarning: Color,
    val statusWarningBg: Color,
    val danger: Color,
    val dangerBg: Color,
)

fun KothaKeyAppColorTokens.toComposeColors(): KothaKeyComposeColors = KothaKeyComposeColors(
    isDark = isDark,
    background = Color(background),
    surfaceCard = Color(surfaceCard),
    surfaceMuted = Color(surfaceMuted),
    borderHairline = Color(borderHairline),
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    textPrimary = Color(textPrimary),
    textSecondary = Color(textSecondary),
    statusSuccess = Color(statusSuccess),
    statusSuccessBg = Color(statusSuccessBg),
    statusWarning = Color(statusWarning),
    statusWarningBg = Color(statusWarningBg),
    danger = Color(danger),
    dangerBg = Color(dangerBg),
)

fun KothaKeyComposeColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        background = background,
        onBackground = textPrimary,
        surface = surfaceCard,
        onSurface = textPrimary,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = textSecondary,
        outline = borderHairline,
        outlineVariant = borderHairline,
        error = danger,
        onError = onPrimary,
        errorContainer = dangerBg,
        onErrorContainer = danger,
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        background = background,
        onBackground = textPrimary,
        surface = surfaceCard,
        onSurface = textPrimary,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = textSecondary,
        outline = borderHairline,
        outlineVariant = borderHairline,
        error = danger,
        onError = onPrimary,
        errorContainer = dangerBg,
        onErrorContainer = danger,
    )
}

fun resolveAppDarkMode(appThemeMode: AppThemeMode, isSystemDark: Boolean): Boolean = when (appThemeMode) {
    AppThemeMode.SYSTEM -> isSystemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

val LocalKothaKeyAppColors = staticCompositionLocalOf { KothaKeyAppColors.Light.toComposeColors() }
val LocalKothaKeyPalette = staticCompositionLocalOf { KothaKeyThemes.Dark }

/**
 * Pure Design System Foundation theme used by redesigned screens and shared components.
 */
@Composable
fun KothaKeyFoundationTheme(
    appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = resolveAppDarkMode(appThemeMode, isSystemInDarkTheme())
    val appColors = KothaKeyAppColors.forDarkMode(isDark).toComposeColors()

    CompositionLocalProvider(LocalKothaKeyAppColors provides appColors) {
        MaterialTheme(
            colorScheme = appColors.toMaterialColorScheme(),
            typography = KothaKeyTypography,
            content = content,
        )
    }
}

/**
 * Companion App root theme bridging the new Design System Foundation tokens
 * ([LocalKothaKeyAppColors], [KothaKeyTypography]) with the existing IME [palette]
 * so legacy screens stay visually consistent until migrated screen-by-screen.
 */
@Composable
fun KothaKeyAppTheme(
    appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    palette: KothaKeyColorPalette = KothaKeyThemes.Dark,
    useFoundationColorScheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isAppDark = resolveAppDarkMode(appThemeMode, isSystemInDarkTheme())
    val appColors = KothaKeyAppColors.forDarkMode(isAppDark).toComposeColors()

    val colorScheme = if (useFoundationColorScheme) {
        appColors.toMaterialColorScheme()
    } else if (palette.resolvedIsDark) {
        darkColorScheme(
            primary = Color(palette.accent),
            onPrimary = Color(palette.onAccent),
            background = Color(palette.appBackground),
            onBackground = Color(palette.primaryText),
            surface = Color(palette.appSurface),
            onSurface = Color(palette.primaryText),
            surfaceVariant = Color(palette.surfaceElevated),
            onSurfaceVariant = Color(palette.secondaryText),
            outline = Color(palette.keyBorder),
        )
    } else {
        lightColorScheme(
            primary = Color(palette.accent),
            onPrimary = Color(palette.onAccent),
            background = Color(palette.appBackground),
            onBackground = Color(palette.primaryText),
            surface = Color(palette.appSurface),
            onSurface = Color(palette.primaryText),
            surfaceVariant = Color(palette.surfaceElevated),
            onSurfaceVariant = Color(palette.secondaryText),
            outline = Color(palette.keyBorder),
        )
    }

    CompositionLocalProvider(
        LocalKothaKeyAppColors provides appColors,
        LocalKothaKeyPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KothaKeyTypography,
            content = content,
        )
    }
}
