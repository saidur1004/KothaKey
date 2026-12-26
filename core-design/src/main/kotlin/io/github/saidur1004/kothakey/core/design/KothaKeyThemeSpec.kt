package io.github.saidur1004.kothakey.core.design

/**
 * Locked KothaKey theme presets shared between the custom Canvas IME
 * and the Jetpack Compose companion app.
 *
 * Colors are stored as raw ARGB Long values so :core-design stays
 * lightweight and free of Jetpack Compose dependencies.
 */
enum class KothaKeyThemeId(val displayName: String, val subtitle: String, val isDark: Boolean) {
    LIGHT("Light", "Crisp daylight clarity", false),
    DARK("Dark", "Balanced graphite contrast", true),
    OLED_TRUE_BLACK("OLED True Black", "Pure #000 battery-saving canvas", true),
    SOFT_SLATE("Soft Slate", "Calm cool-toned dusk palette", true),
    HERITAGE_MINIMAL("Heritage Minimal", "Warm paper with subtle river-teal accent", false),
    MATERIAL_YOU("Material You", "Dynamic wallpaper palette (Android 12+)", true),
}

enum class KeyShapeStyle(val displayName: String, val cornerRadiusDp: Float) {
    ROUNDED("Rounded", 8f),
    PILL("Pill", 18f),
    CLASSIC("Classic", 4f),
    BORDERLESS("Borderless", 6f),
}

data class KothaKeyColorPalette(
    val id: KothaKeyThemeId,
    val keyboardBackground: Long,
    val surfaceElevated: Long,
    val keyBackground: Long,
    val keyPressedBackground: Long,
    val specialKeyBackground: Long,
    val keyBorder: Long,
    val primaryText: Long,
    val secondaryText: Long,
    val accent: Long,
    val onAccent: Long,
    val appBackground: Long,
    val appSurface: Long,
    val resolvedIsDark: Boolean = id.isDark,
) {
    /**
     * Applies optional Theme Studio custom background, accent, and key opacity overrides
     * while automatically guaranteeing WCAG-readable contrast for primaryText & onAccent.
     */
    fun applyStudioOverrides(
        customBgArgb: Long,
        customAccentArgb: Long,
        keyOpacity: Float,
    ): KothaKeyColorPalette {
        val alphaInt = (keyOpacity.coerceIn(0.65f, 1.0f) * 255f).toInt().coerceIn(165, 255)
        fun withOpacity(argb: Long): Long =
            ((alphaInt.toLong() and 0xFFL) shl 24) or (argb and 0x00FFFFFFL)

        var out = this
        if (customBgArgb != 0L) {
            val isDarkBg = relativeLuminance(customBgArgb) < 0.38
            out = out.copy(
                keyboardBackground = customBgArgb,
                appBackground = customBgArgb,
                surfaceElevated = shiftBrightness(customBgArgb, if (isDarkBg) 14 else -10),
                appSurface = shiftBrightness(customBgArgb, if (isDarkBg) 12 else 8),
                keyBackground = shiftBrightness(customBgArgb, if (isDarkBg) 26 else 22),
                keyPressedBackground = shiftBrightness(customBgArgb, if (isDarkBg) 42 else -22),
                specialKeyBackground = shiftBrightness(customBgArgb, if (isDarkBg) 16 else -16),
                keyBorder = shiftBrightness(customBgArgb, if (isDarkBg) 38 else -30),
                primaryText = if (isDarkBg) 0xFFF2F4F7 else 0xFF101828,
                secondaryText = if (isDarkBg) 0xFF98A2B3 else 0xFF475467,
                resolvedIsDark = isDarkBg,
            )
        }
        if (customAccentArgb != 0L) {
            val onAccentColor = if (relativeLuminance(customAccentArgb) > 0.42) 0xFF06201E else 0xFFFFFFFF
            out = out.copy(accent = customAccentArgb, onAccent = onAccentColor)
        }
        if (alphaInt < 255) {
            out = out.copy(
                keyBackground = withOpacity(out.keyBackground),
                specialKeyBackground = withOpacity(out.specialKeyBackground),
            )
        }
        return out
    }

    companion object {
        fun relativeLuminance(argb: Long): Double {
            val r = ((argb shr 16) and 0xFF) / 255.0
            val g = ((argb shr 8) and 0xFF) / 255.0
            val b = (argb and 0xFF) / 255.0
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }

        private fun shiftBrightness(argb: Long, delta: Int): Long {
            val a = (argb ushr 24) and 0xFF
            val r = (((argb shr 16) and 0xFF).toInt() + delta).coerceIn(0, 255).toLong()
            val g = (((argb shr 8) and 0xFF).toInt() + delta).coerceIn(0, 255).toLong()
            val b = ((argb and 0xFF).toInt() + delta).coerceIn(0, 255).toLong()
            return (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

object KothaKeyThemes {
    val Light = KothaKeyColorPalette(
        id = KothaKeyThemeId.LIGHT,
        keyboardBackground = 0xFFE9EDF2,
        surfaceElevated = 0xFFF5F7FA,
        keyBackground = 0xFFFFFFFF,
        keyPressedBackground = 0xFFDCE3EC,
        specialKeyBackground = 0xFFD4DCE6,
        keyBorder = 0xFFCFD8E3,
        primaryText = 0xFF101828,
        secondaryText = 0xFF475467,
        accent = 0xFF0F766E,
        onAccent = 0xFFFFFFFF,
        appBackground = 0xFFF7F9FB,
        appSurface = 0xFFFFFFFF,
        resolvedIsDark = false,
    )

    val Dark = KothaKeyColorPalette(
        id = KothaKeyThemeId.DARK,
        keyboardBackground = 0xFF14171D,
        surfaceElevated = 0xFF1C2029,
        keyBackground = 0xFF262B36,
        keyPressedBackground = 0xFF343B4A,
        specialKeyBackground = 0xFF1D222C,
        keyBorder = 0xFF303746,
        primaryText = 0xFFF2F4F7,
        secondaryText = 0xFF98A2B3,
        accent = 0xFF2DD4BF,
        onAccent = 0xFF062825,
        appBackground = 0xFF0F1116,
        appSurface = 0xFF181C24,
        resolvedIsDark = true,
    )

    val OledTrueBlack = KothaKeyColorPalette(
        id = KothaKeyThemeId.OLED_TRUE_BLACK,
        keyboardBackground = 0xFF000000,
        surfaceElevated = 0xFF0A0A0A,
        keyBackground = 0xFF141414,
        keyPressedBackground = 0xFF262626,
        specialKeyBackground = 0xFF0D0D0D,
        keyBorder = 0xFF222222,
        primaryText = 0xFFFAFAFA,
        secondaryText = 0xFFA1A1AA,
        accent = 0xFF22D3EE,
        onAccent = 0xFF04242B,
        appBackground = 0xFF000000,
        appSurface = 0xFF0E0E10,
        resolvedIsDark = true,
    )

    val SoftSlate = KothaKeyColorPalette(
        id = KothaKeyThemeId.SOFT_SLATE,
        keyboardBackground = 0xFF1E293B,
        surfaceElevated = 0xFF253349,
        keyBackground = 0xFF334155,
        keyPressedBackground = 0xFF475569,
        specialKeyBackground = 0xFF273449,
        keyBorder = 0xFF3E4E66,
        primaryText = 0xFFF1F5F9,
        secondaryText = 0xFFCBD5E1,
        accent = 0xFF38BDF8,
        onAccent = 0xFF082F49,
        appBackground = 0xFF172030,
        appSurface = 0xFF212D42,
        resolvedIsDark = true,
    )

    val HeritageMinimal = KothaKeyColorPalette(
        id = KothaKeyThemeId.HERITAGE_MINIMAL,
        keyboardBackground = 0xFFF1ECE1,
        surfaceElevated = 0xFFF7F3EA,
        keyBackground = 0xFFFFFDF9,
        keyPressedBackground = 0xFFE3DAC7,
        specialKeyBackground = 0xFFE5DEC9,
        keyBorder = 0xFFD9CFBA,
        primaryText = 0xFF1F2421,
        secondaryText = 0xFF5A615B,
        accent = 0xFF0A6B5C,
        onAccent = 0xFFFFFDF9,
        appBackground = 0xFFF6F2E9,
        appSurface = 0xFFFFFDF9,
        resolvedIsDark = false,
    )

    val MaterialYouFallback = Dark.copy(
        id = KothaKeyThemeId.MATERIAL_YOU,
        accent = 0xFF80CBC4,
        onAccent = 0xFF00201E,
    )

    val all: List<KothaKeyColorPalette> = listOf(
        Light,
        Dark,
        OledTrueBlack,
        SoftSlate,
        HeritageMinimal,
        MaterialYouFallback,
    )

    val studioBackgroundSwatches: List<Pair<String, Long>> = listOf(
        "Default" to 0L,
        "Obsidian" to 0xFF0B0E14,
        "Midnight" to 0xFF101B2D,
        "Forest" to 0xFF0D1E1A,
        "Espresso" to 0xFF1E1714,
        "Paper" to 0xFFF3EFE6,
        "Mist" to 0xFFE8EEF5,
    )

    val studioAccentSwatches: List<Pair<String, Long>> = listOf(
        "Default" to 0L,
        "River Teal" to 0xFF2DD4BF,
        "Emerald" to 0xFF10B981,
        "Sky" to 0xFF38BDF8,
        "Amber" to 0xFFF59E0B,
        "Coral" to 0xFFFB7185,
        "Indigo" to 0xFF818CF8,
    )

    fun byId(id: KothaKeyThemeId): KothaKeyColorPalette =
        all.firstOrNull { it.id == id } ?: Dark
}
