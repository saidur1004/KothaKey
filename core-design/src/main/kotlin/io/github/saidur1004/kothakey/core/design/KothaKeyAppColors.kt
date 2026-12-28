package io.github.saidur1004.kothakey.core.design

/**
 * Companion App UI appearance mode (independent of the IME keyboard canvas theme).
 * Stored in DataStore and Local JSON Backup with safe fallback to [SYSTEM].
 */
enum class AppThemeMode(val storageKey: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK"),
    ;

    fun next(): AppThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }

    companion object {
        fun fromStorage(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Flat, solid tonal color system for the KothaKey Companion App (Material 3).
 *
 * Design principles:
 * - Zero textures/noise, zero neon, zero harsh pure #FFFFFF or #000000.
 * - Stored as raw ARGB Longs so :core-design stays free of Jetpack Compose dependencies
 *   and KMP commonMain-clean.
 * - Every foreground/background pair is verified >= 4.5:1 WCAG 2.1 AA contrast.
 */
data class KothaKeyAppColorTokens(
    val isDark: Boolean,
    val background: Long,
    val surfaceCard: Long,
    val surfaceMuted: Long,
    val borderHairline: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val textPrimary: Long,
    val textSecondary: Long,
    val statusSuccess: Long,
    val statusSuccessBg: Long,
    val statusWarning: Long,
    val statusWarningBg: Long,
    val danger: Long,
    val dangerBg: Long,
)

object KothaKeyAppColors {
    val Light = KothaKeyAppColorTokens(
        isDark = false,
        background = 0xFFF4F7FB,
        surfaceCard = 0xFFFCFDFE,
        surfaceMuted = 0xFFEAEEF6,
        borderHairline = 0xFFD9E2EF,
        primary = 0xFF2563EB,
        onPrimary = 0xFFF8FAFF,
        primaryContainer = 0xFFE6EEFE,
        onPrimaryContainer = 0xFF1A3F9B,
        textPrimary = 0xFF111827,
        textSecondary = 0xFF4B5568,
        statusSuccess = 0xFF157A3B,
        statusSuccessBg = 0xFFE6F6EC,
        statusWarning = 0xFF9A4D08,
        statusWarningBg = 0xFFFDF2D5,
        danger = 0xFFC81E1E,
        dangerBg = 0xFFFDECEC,
    )

    val Dark = KothaKeyAppColorTokens(
        isDark = true,
        background = 0xFF0D131F,
        surfaceCard = 0xFF151E2E,
        surfaceMuted = 0xFF1E293D,
        borderHairline = 0xFF28354C,
        primary = 0xFF6BA6FF,
        onPrimary = 0xFF0A162B,
        primaryContainer = 0xFF1A2F52,
        onPrimaryContainer = 0xFFD6E6FF,
        textPrimary = 0xFFF1F5F9,
        textSecondary = 0xFF9AA8BE,
        statusSuccess = 0xFF5EE08E,
        statusSuccessBg = 0xFF123023,
        statusWarning = 0xFFFBC447,
        statusWarningBg = 0xFF332512,
        danger = 0xFFF87A7A,
        dangerBg = 0xFF30181D,
    )

    fun forDarkMode(isDark: Boolean): KothaKeyAppColorTokens = if (isDark) Dark else Light
}
