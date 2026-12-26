package io.github.saidur1004.kothakey.core.data

import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId

/**
 * Immutable keyboard configuration snapshot mirrored into @Volatile memory
 * inside InputMethodService so keystrokes never block on disk I/O.
 */
data class KeyboardConfig(
    val themeId: KothaKeyThemeId = KothaKeyThemeId.DARK,
    val keyShapeStyle: KeyShapeStyle = KeyShapeStyle.ROUNDED,
    val heightScale: Float = 1.0f,
    val showNumberRow: Boolean = true,
    val showBanglaKeyHints: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticDurationMs: Int = 18,
    val soundEnabled: Boolean = false,
    val autoCapitalize: Boolean = true,
    val doubleSpacePunctuation: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardOtpHeuristicSkip: Boolean = true,
    val clipboardAutoExpireHours: Int = 24,
    val bengaliDigitsByDefault: Boolean = false,
    val defaultVoiceLocale: String = "bn-BD",
) {
    fun normalized(): KeyboardConfig = copy(
        heightScale = heightScale.coerceIn(0.8f, 1.3f),
        hapticDurationMs = hapticDurationMs.coerceIn(0, 60),
        clipboardAutoExpireHours = clipboardAutoExpireHours.coerceIn(1, 168),
        defaultVoiceLocale = if (defaultVoiceLocale in ALLOWED_VOICE_LOCALES) defaultVoiceLocale else "bn-BD",
    )

    companion object {
        val ALLOWED_VOICE_LOCALES: Set<String> = setOf("bn-BD", "bn-IN", "en-US")
    }
}
