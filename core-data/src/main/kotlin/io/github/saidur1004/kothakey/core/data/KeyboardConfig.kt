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
    val clipboardHistoryEnabled: Boolean = true,
    val bengaliDigitsByDefault: Boolean = false,
) {
    fun normalized(): KeyboardConfig = copy(
        heightScale = heightScale.coerceIn(0.8f, 1.3f),
        hapticDurationMs = hapticDurationMs.coerceIn(0, 60),
    )
}
