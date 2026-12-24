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
)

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
        accent = 0xFF0A6B5C, // subtle Bangladesh river-green / teal accent
        onAccent = 0xFFFFFDF9,
        appBackground = 0xFFF6F2E9,
        appSurface = 0xFFFFFDF9,
    )

    val all: List<KothaKeyColorPalette> = listOf(
        Light,
        Dark,
        OledTrueBlack,
        SoftSlate,
        HeritageMinimal,
    )

    fun byId(id: KothaKeyThemeId): KothaKeyColorPalette =
        all.firstOrNull { it.id == id } ?: Dark
}
