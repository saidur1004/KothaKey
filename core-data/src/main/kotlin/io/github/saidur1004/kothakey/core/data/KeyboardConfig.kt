package io.github.saidur1004.kothakey.core.data

import io.github.saidur1004.kothakey.core.design.AppThemeMode
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KeySoundTone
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
    val keySoundTone: KeySoundTone = KeySoundTone.DEFAULT_SOFT,
    val showEmojiKey: Boolean = true,
    val continuousVoiceMode: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePunctuation: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardOtpHeuristicSkip: Boolean = true,
    val clipboardAutoExpireHours: Int = 24,
    val bengaliDigitsByDefault: Boolean = false,
    val defaultVoiceLocale: String = "bn-BD",
    // Phase 5 Theme Studio & Product Polish fields
    val customBgColorArgb: Long = 0L,
    val customAccentColorArgb: Long = 0L,
    val showKeyBorders: Boolean = true,
    val keyOpacity: Float = 1.0f,
    val keyGapDp: Float = 5.0f,
    val customCornerRadiusDp: Float = -1f, // -1f = follow KeyShapeStyle
    val banglaFontScaleBalance: Float = 1.0f,
    val perAppLanguageMemory: Boolean = true,
    val voiceTypingEnabled: Boolean = true,
    val personalLearningEnabled: Boolean = true,
    val appUiLanguage: String = "en",
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val onboardingCompleted: Boolean = false,
) {
    fun normalized(): KeyboardConfig = copy(
        heightScale = heightScale.coerceIn(0.85f, 1.50f),
        hapticDurationMs = hapticDurationMs.coerceIn(0, 60),
        clipboardAutoExpireHours = clipboardAutoExpireHours.coerceIn(1, 168),
        defaultVoiceLocale = if (defaultVoiceLocale in ALLOWED_VOICE_LOCALES) defaultVoiceLocale else "bn-BD",
        keyOpacity = keyOpacity.coerceIn(0.65f, 1.0f),
        keyGapDp = keyGapDp.coerceIn(2.5f, 8.0f),
        customCornerRadiusDp = if (customCornerRadiusDp < 0f) -1f else customCornerRadiusDp.coerceIn(0f, 22f),
        banglaFontScaleBalance = banglaFontScaleBalance.coerceIn(0.85f, 1.25f),
        appUiLanguage = if (appUiLanguage == "bn") "bn" else "en",
    )

    fun effectiveCornerRadiusDp(): Float =
        if (customCornerRadiusDp >= 0f) customCornerRadiusDp else keyShapeStyle.cornerRadiusDp

    companion object {
        val ALLOWED_VOICE_LOCALES: Set<String> = setOf("bn-BD", "bn-IN", "en-US")
    }
}
