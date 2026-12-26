package io.github.saidur1004.kothakey.core.design

import android.content.Context
import android.content.res.Configuration
import android.os.Build

/**
 * Resolves KothaKeyColorPalette including Android 12+ (API 31+) Material You Dynamic Colors
 * without pulling Jetpack Compose into :core-design or :ime-service.
 */
object DynamicThemeResolver {

    fun resolve(
        context: Context,
        themeId: KothaKeyThemeId,
        customBgArgb: Long = 0L,
        customAccentArgb: Long = 0L,
        keyOpacity: Float = 1.0f,
    ): KothaKeyColorPalette {
        val base = if (themeId == KothaKeyThemeId.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            buildMaterialYouPalette(context)
        } else {
            KothaKeyThemes.byId(themeId)
        }
        return base.applyStudioOverrides(
            customBgArgb = customBgArgb,
            customAccentArgb = customAccentArgb,
            keyOpacity = keyOpacity,
        )
    }

    private fun buildMaterialYouPalette(context: Context): KothaKeyColorPalette {
        val nightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        fun sysColor(resId: Int): Long = (context.getColor(resId).toLong() and 0xFFFFFFFFL)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (nightMode) {
                KothaKeyColorPalette(
                    id = KothaKeyThemeId.MATERIAL_YOU,
                    keyboardBackground = sysColor(android.R.color.system_neutral1_900),
                    surfaceElevated = sysColor(android.R.color.system_neutral1_800),
                    keyBackground = sysColor(android.R.color.system_neutral2_800),
                    keyPressedBackground = sysColor(android.R.color.system_neutral2_700),
                    specialKeyBackground = sysColor(android.R.color.system_neutral1_800),
                    keyBorder = sysColor(android.R.color.system_neutral2_700),
                    primaryText = sysColor(android.R.color.system_neutral1_50),
                    secondaryText = sysColor(android.R.color.system_neutral2_300),
                    accent = sysColor(android.R.color.system_accent1_200),
                    onAccent = sysColor(android.R.color.system_accent1_900),
                    appBackground = sysColor(android.R.color.system_neutral1_900),
                    appSurface = sysColor(android.R.color.system_neutral1_800),
                    resolvedIsDark = true,
                )
            } else {
                KothaKeyColorPalette(
                    id = KothaKeyThemeId.MATERIAL_YOU,
                    keyboardBackground = sysColor(android.R.color.system_neutral1_100),
                    surfaceElevated = sysColor(android.R.color.system_neutral1_50),
                    keyBackground = sysColor(android.R.color.system_neutral1_0),
                    keyPressedBackground = sysColor(android.R.color.system_neutral2_200),
                    specialKeyBackground = sysColor(android.R.color.system_neutral2_100),
                    keyBorder = sysColor(android.R.color.system_neutral2_200),
                    primaryText = sysColor(android.R.color.system_neutral1_900),
                    secondaryText = sysColor(android.R.color.system_neutral2_600),
                    accent = sysColor(android.R.color.system_accent1_600),
                    onAccent = sysColor(android.R.color.system_neutral1_0),
                    appBackground = sysColor(android.R.color.system_neutral1_50),
                    appSurface = sysColor(android.R.color.system_neutral1_0),
                    resolvedIsDark = false,
                )
            }
        } else {
            KothaKeyThemes.MaterialYouFallback
        }
    }
}
