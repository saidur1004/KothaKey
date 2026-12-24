package io.github.saidur1004.kothakey.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes

val LocalKothaKeyPalette = staticCompositionLocalOf { KothaKeyThemes.Dark }

@Composable
fun KothaKeyAppTheme(
    palette: KothaKeyColorPalette = KothaKeyThemes.Dark,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (palette.id.isDark) {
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

    CompositionLocalProvider(LocalKothaKeyPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
