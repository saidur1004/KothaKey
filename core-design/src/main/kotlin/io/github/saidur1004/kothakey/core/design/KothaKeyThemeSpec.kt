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
    OCEAN_MIST("Ocean Mist", "Airy coastal sky & calm teal", false),
    MIDNIGHT_INDIGO("Midnight Indigo", "Deep serene twilight indigo", true),
    FOREST_SAGE("Forest Sage", "Soothing dark botanical green", true),
    WARM_SAND("Warm Sand", "Cream paper with terracotta warmth", false),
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
            val isDarkBg = ThemeContrastHelper.relativeLuminance(customBgArgb) < 0.35
            val keyBg = shiftBrightness(customBgArgb, if (isDarkBg) 24 else 20)
            out = out.copy(
                keyboardBackground = customBgArgb,
                appBackground = customBgArgb,
                surfaceElevated = shiftBrightness(customBgArgb, if (isDarkBg) 12 else -8),
                appSurface = shiftBrightness(customBgArgb, if (isDarkBg) 12 else 8),
                keyBackground = keyBg,
                keyPressedBackground = shiftBrightness(customBgArgb, if (isDarkBg) 40 else -20),
                specialKeyBackground = shiftBrightness(customBgArgb, if (isDarkBg) 15 else -15),
                keyBorder = shiftBrightness(customBgArgb, if (isDarkBg) 34 else -28),
                primaryText = ThemeContrastHelper.ensureReadableTextColor(
                    if (isDarkBg) 0xFFF1F5F9L else 0xFF101828L,
                    keyBg,
                ),
                secondaryText = ThemeContrastHelper.ensureReadableTextColor(
                    if (isDarkBg) 0xFF94A3B8L else 0xFF475467L,
                    keyBg,
                    3.5,
                ),
                resolvedIsDark = isDarkBg,
            )
        }
        if (customAccentArgb != 0L) {
            val onAccentColor = ThemeContrastHelper.ensureReadableTextColor(
                if (ThemeContrastHelper.relativeLuminance(customAccentArgb) > 0.35) 0xFF06201EL else 0xFFFFFFFFL,
                customAccentArgb,
            )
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
        keyboardBackground = 0xFFEAF0F6,
        surfaceElevated = 0xFFF4F7FB,
        keyBackground = 0xFFFCFDFF,
        keyPressedBackground = 0xFFD9E3F0,
        specialKeyBackground = 0xFFDCE4EF,
        keyBorder = 0xFFCFD8E6,
        primaryText = 0xFF101828,
        secondaryText = 0xFF475467,
        accent = 0xFF2563EB,
        onAccent = 0xFFFFFFFF,
        appBackground = 0xFFF7F9FC,
        appSurface = 0xFFFCFDFF,
        resolvedIsDark = false,
    )

    val Dark = KothaKeyColorPalette(
        id = KothaKeyThemeId.DARK,
        keyboardBackground = 0xFF111827,
        surfaceElevated = 0xFF182233,
        keyBackground = 0xFF243044,
        keyPressedBackground = 0xFF33435E,
        specialKeyBackground = 0xFF1B2638,
        keyBorder = 0xFF2E3D55,
        primaryText = 0xFFF1F5F9,
        secondaryText = 0xFF94A3B8,
        accent = 0xFF60A5FA,
        onAccent = 0xFF0A1628,
        appBackground = 0xFF0F1624,
        appSurface = 0xFF182233,
        resolvedIsDark = true,
    )

    val OledTrueBlack = KothaKeyColorPalette(
        id = KothaKeyThemeId.OLED_TRUE_BLACK,
        keyboardBackground = 0xFF000000,
        surfaceElevated = 0xFF0B0F17,
        keyBackground = 0xFF151B26,
        keyPressedBackground = 0xFF242E40,
        specialKeyBackground = 0xFF0F141D,
        keyBorder = 0xFF232C3D,
        primaryText = 0xFFF8FAFC,
        secondaryText = 0xFF94A3B8,
        accent = 0xFF38BDF8,
        onAccent = 0xFF061E2E,
        appBackground = 0xFF000000,
        appSurface = 0xFF0E131D,
        resolvedIsDark = true,
    )

    val SoftSlate = KothaKeyColorPalette(
        id = KothaKeyThemeId.SOFT_SLATE,
        keyboardBackground = 0xFF1B2537,
        surfaceElevated = 0xFF222F45,
        keyBackground = 0xFF2F3F59,
        keyPressedBackground = 0xFF415473,
        specialKeyBackground = 0xFF25334A,
        keyBorder = 0xFF3C4E6B,
        primaryText = 0xFFF1F5F9,
        secondaryText = 0xFFCBD5E1,
        accent = 0xFF60A5FA,
        onAccent = 0xFF0A1628,
        appBackground = 0xFF151E2E,
        appSurface = 0xFF1F2B40,
        resolvedIsDark = true,
    )

    val HeritageMinimal = KothaKeyColorPalette(
        id = KothaKeyThemeId.HERITAGE_MINIMAL,
        keyboardBackground = 0xFFF2EDE3,
        surfaceElevated = 0xFFF8F4EC,
        keyBackground = 0xFFFFFDF8,
        keyPressedBackground = 0xFFE3DAC7,
        specialKeyBackground = 0xFFE6DFD0,
        keyBorder = 0xFFD9CFBC,
        primaryText = 0xFF1F2421,
        secondaryText = 0xFF5A615B,
        accent = 0xFF0F766E,
        onAccent = 0xFFFFFFFF,
        appBackground = 0xFFF6F2E9,
        appSurface = 0xFFFFFDF8,
        resolvedIsDark = false,
    )

    val MaterialYouFallback = Dark.copy(
        id = KothaKeyThemeId.MATERIAL_YOU,
        accent = 0xFF60A5FA,
        onAccent = 0xFF0A1628,
    )

    val OceanMist = KothaKeyColorPalette(
        id = KothaKeyThemeId.OCEAN_MIST,
        keyboardBackground = 0xFFE1F0F5,
        surfaceElevated = 0xFFECF6F9,
        keyBackground = 0xFFFAFDFF,
        keyPressedBackground = 0xFFCBE4EC,
        specialKeyBackground = 0xFFD0E6EE,
        keyBorder = 0xFFBBD7E1,
        primaryText = 0xFF0C2430,
        secondaryText = 0xFF3E6170,
        accent = 0xFF0369A1,
        onAccent = 0xFFFFFFFF,
        appBackground = 0xFFF0F8FB,
        appSurface = 0xFFFAFDFF,
        resolvedIsDark = false,
    )

    val MidnightIndigo = KothaKeyColorPalette(
        id = KothaKeyThemeId.MIDNIGHT_INDIGO,
        keyboardBackground = 0xFF141529,
        surfaceElevated = 0xFF1C1E38,
        keyBackground = 0xFF282B4D,
        keyPressedBackground = 0xFF383C69,
        specialKeyBackground = 0xFF1F223F,
        keyBorder = 0xFF353963,
        primaryText = 0xFFEEF2FF,
        secondaryText = 0xFFA5B4FC,
        accent = 0xFF818CF8,
        onAccent = 0xFF11122B,
        appBackground = 0xFF101124,
        appSurface = 0xFF1B1D36,
        resolvedIsDark = true,
    )

    val ForestSage = KothaKeyColorPalette(
        id = KothaKeyThemeId.FOREST_SAGE,
        keyboardBackground = 0xFF111F1A,
        surfaceElevated = 0xFF182B24,
        keyBackground = 0xFF223B31,
        keyPressedBackground = 0xFF2F5244,
        specialKeyBackground = 0xFF1B3028,
        keyBorder = 0xFF2C4B3E,
        primaryText = 0xFFECFDF5,
        secondaryText = 0xFF86EFAC,
        accent = 0xFF34D399,
        onAccent = 0xFF052E20,
        appBackground = 0xFF0D1915,
        appSurface = 0xFF162822,
        resolvedIsDark = true,
    )

    val WarmSand = KothaKeyColorPalette(
        id = KothaKeyThemeId.WARM_SAND,
        keyboardBackground = 0xFFF3E9DC,
        surfaceElevated = 0xFFF9F2E8,
        keyBackground = 0xFFFFFBF5,
        keyPressedBackground = 0xFFE5D4BE,
        specialKeyBackground = 0xFFE8DAC8,
        keyBorder = 0xFFD9C5AC,
        primaryText = 0xFF2B2118,
        secondaryText = 0xFF6B533F,
        accent = 0xFFC2410C,
        onAccent = 0xFFFFFFFF,
        appBackground = 0xFFF8F2EA,
        appSurface = 0xFFFFFBF5,
        resolvedIsDark = false,
    )

    val all: List<KothaKeyColorPalette> = listOf(
        Light,
        Dark,
        OledTrueBlack,
        SoftSlate,
        HeritageMinimal,
        MaterialYouFallback,
        OceanMist,
        MidnightIndigo,
        ForestSage,
        WarmSand,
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
