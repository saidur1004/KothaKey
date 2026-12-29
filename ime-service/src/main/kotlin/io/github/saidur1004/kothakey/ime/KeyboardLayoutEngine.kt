package io.github.saidur1004.kothakey.ime

import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.phonetic.KothaKeyPhoneticEngine

/**
 * Keyboard layout models and pure geometry calculator (no Android View dependency).
 *
 * Hit-boxes span cell edges seamlessly (no dead gaps between keys), while
 * visual rectangles hold crisp rounded margins for premium tactile legibility.
 */
enum class KeyboardPage {
    ALPHA_QWERTY,
    SYMBOLS_PRIMARY,
    SYMBOLS_SECONDARY,
}

enum class KeyType {
    CHARACTER,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    SWITCH_SYMBOLS,
    SWITCH_SYMBOLS_MORE,
    SWITCH_ALPHA,
    LANGUAGE_SWITCH,
    EMOJI,
}

data class KeySpec(
    val id: String,
    val primaryLabel: String,
    val shiftLabel: String? = null,
    val hintLabel: String? = null,
    val shiftHintLabel: String? = null,
    val weight: Float = 1f,
    val type: KeyType = KeyType.CHARACTER,
) {
    fun effectiveLabel(uppercase: Boolean): String {
        if (!uppercase) return primaryLabel
        return shiftLabel ?: primaryLabel
    }

    fun effectiveHint(uppercase: Boolean): String? {
        if (uppercase && shiftHintLabel != null) return shiftHintLabel
        return hintLabel
    }

    val isSpecialAppearance: Boolean
        get() = type == KeyType.SHIFT ||
            type == KeyType.BACKSPACE ||
            type == KeyType.SWITCH_SYMBOLS ||
            type == KeyType.SWITCH_SYMBOLS_MORE ||
            type == KeyType.SWITCH_ALPHA ||
            type == KeyType.LANGUAGE_SWITCH ||
            type == KeyType.EMOJI

    val supportsPopupPreview: Boolean
        get() = type == KeyType.CHARACTER
}

data class ComputedKey(
    val spec: KeySpec,
    val rowIndex: Int,
    val hitLeft: Float,
    val hitTop: Float,
    val hitRight: Float,
    val hitBottom: Float,
    val visualLeft: Float,
    val visualTop: Float,
    val visualRight: Float,
    val visualBottom: Float,
) {
    fun containsHit(x: Float, y: Float): Boolean =
        x >= hitLeft && x <= hitRight && y >= hitTop && y <= hitBottom

    fun containsWithHysteresis(x: Float, y: Float, marginPx: Float): Boolean =
        x >= (hitLeft - marginPx) &&
            x <= (hitRight + marginPx) &&
            y >= (hitTop - marginPx) &&
            y <= (hitBottom + marginPx)

    val centerX: Float get() = (visualLeft + visualRight) * 0.5f
    val centerY: Float get() = (visualTop + visualBottom) * 0.5f
}

object KeyboardLayoutEngine {

    private val asciiNumberRow: List<KeySpec> = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        .map { KeySpec(id = "num_$it", primaryLabel = it) }

    private val bengaliNumberRow: List<KeySpec> = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
        .mapIndexed { idx, digit -> KeySpec(id = "num_bn_$idx", primaryLabel = digit) }

    fun buildRows(
        page: KeyboardPage,
        showNumberRow: Boolean,
        enterAction: EnterActionType,
        inputMode: InputMode = InputMode.ENGLISH_QWERTY,
        showBanglaKeyHints: Boolean = true,
        useBengaliDigits: Boolean = false,
        showEmojiKey: Boolean = false,
    ): List<List<KeySpec>> {
        val isBangla = inputMode == InputMode.BANGLA_PHONETIC
        val numberRow = if (isBangla && useBengaliDigits) bengaliNumberRow else asciiNumberRow
        val languageBadge = if (isBangla) "বাং" else "EN"
        val spaceLabel = if (isBangla) "বাংলা • ফোনেটিক" else "English"
        val bottomRightPunct = if (isBangla) "।" else "."

        val banglaHints = KothaKeyPhoneticEngine.qwertyBanglaHints
        val banglaShiftedHints = KothaKeyPhoneticEngine.qwertyBanglaShiftedHints

        fun alphaKey(ch: String, fallbackHint: String? = null): KeySpec {
            val hint = if (isBangla && showBanglaKeyHints) {
                banglaHints[ch] ?: fallbackHint
            } else {
                fallbackHint
            }
            val shiftHint = if (isBangla && showBanglaKeyHints) {
                banglaShiftedHints[ch]
            } else {
                null
            }
            return KeySpec(
                id = "alpha_$ch",
                primaryLabel = ch,
                shiftLabel = ch.uppercase(),
                hintLabel = hint,
                shiftHintLabel = shiftHint,
            )
        }

        val rows = mutableListOf<List<KeySpec>>()
        when (page) {
            KeyboardPage.ALPHA_QWERTY -> {
                if (showNumberRow) {
                    rows += numberRow
                }
                val topHints = if (showNumberRow) null else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                val row1Chars = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                rows += row1Chars.mapIndexed { idx, ch ->
                    alphaKey(ch, fallbackHint = topHints?.getOrNull(idx))
                }
                rows += listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { ch ->
                    alphaKey(ch)
                }
                rows.add(
                    buildList {
                        add(KeySpec(id = "key_shift", primaryLabel = "⇧", weight = 1.5f, type = KeyType.SHIFT))
                        listOf("z", "x", "c", "v", "b", "n", "m").forEach { ch ->
                            add(alphaKey(ch))
                        }
                        add(KeySpec(id = "key_backspace", primaryLabel = "⌫", weight = 1.5f, type = KeyType.BACKSPACE))
                    }
                )
                rows += if (showEmojiKey) {
                    listOf(
                        KeySpec(id = "key_sym", primaryLabel = "?123", weight = 1.28f, type = KeyType.SWITCH_SYMBOLS),
                        KeySpec(id = "char_comma", primaryLabel = ",", weight = 0.80f),
                        KeySpec(id = "key_lang", primaryLabel = languageBadge, weight = 0.94f, type = KeyType.LANGUAGE_SWITCH),
                        KeySpec(id = "key_space", primaryLabel = spaceLabel, weight = 3.58f, type = KeyType.SPACE),
                        KeySpec(id = "char_period", primaryLabel = bottomRightPunct, weight = 0.78f),
                        KeySpec(id = "key_emoji", primaryLabel = "☺", weight = 0.97f, type = KeyType.EMOJI),
                        KeySpec(id = "key_enter", primaryLabel = enterAction.displayLabel, weight = 1.65f, type = KeyType.ENTER),
                    )
                } else {
                    listOf(
                        KeySpec(id = "key_sym", primaryLabel = "?123", weight = 1.45f, type = KeyType.SWITCH_SYMBOLS),
                        KeySpec(id = "char_comma", primaryLabel = ",", weight = 0.9f),
                        KeySpec(id = "key_lang", primaryLabel = languageBadge, weight = 1.05f, type = KeyType.LANGUAGE_SWITCH),
                        KeySpec(id = "key_space", primaryLabel = spaceLabel, weight = 4.05f, type = KeyType.SPACE),
                        KeySpec(id = "char_period", primaryLabel = bottomRightPunct, weight = 0.9f),
                        KeySpec(id = "key_enter", primaryLabel = enterAction.displayLabel, weight = 1.65f, type = KeyType.ENTER),
                    )
                }
            }

            KeyboardPage.SYMBOLS_PRIMARY -> {
                rows += numberRow
                rows += listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/").mapIndexed { idx, ch ->
                    KeySpec(id = "sym1_r2_$idx", primaryLabel = ch)
                }
                rows.add(
                    buildList {
                        add(KeySpec(id = "key_sym_more", primaryLabel = "=\\<", weight = 1.5f, type = KeyType.SWITCH_SYMBOLS_MORE))
                        listOf("*", "\"", "'", ":", ";", "!", "?").forEachIndexed { idx, ch ->
                            add(KeySpec(id = "sym1_r3_$idx", primaryLabel = ch))
                        }
                        add(KeySpec(id = "key_backspace", primaryLabel = "⌫", weight = 1.5f, type = KeyType.BACKSPACE))
                    }
                )
                rows += listOf(
                    KeySpec(id = "key_alpha", primaryLabel = "ABC", weight = 1.45f, type = KeyType.SWITCH_ALPHA),
                    KeySpec(id = "sym1_comma", primaryLabel = ",", weight = 0.9f),
                    KeySpec(id = "sym1_dari", primaryLabel = "।", weight = 1.05f),
                    KeySpec(id = "key_space", primaryLabel = spaceLabel, weight = 4.05f, type = KeyType.SPACE),
                    KeySpec(id = "sym1_period", primaryLabel = ".", weight = 0.9f),
                    KeySpec(id = "key_enter", primaryLabel = enterAction.displayLabel, weight = 1.65f, type = KeyType.ENTER),
                )
            }

            KeyboardPage.SYMBOLS_SECONDARY -> {
                rows += listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ").mapIndexed { idx, ch ->
                    KeySpec(id = "sym2_r1_$idx", primaryLabel = ch)
                }
                rows += listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").mapIndexed { idx, ch ->
                    KeySpec(id = "sym2_r2_$idx", primaryLabel = ch)
                }
                rows.add(
                    buildList {
                        add(KeySpec(id = "key_sym_back", primaryLabel = "?123", weight = 1.5f, type = KeyType.SWITCH_SYMBOLS))
                        listOf("%", "©", "®", "™", "✓", "[", "]").forEachIndexed { idx, ch ->
                            add(KeySpec(id = "sym2_r3_$idx", primaryLabel = ch))
                        }
                        add(KeySpec(id = "key_backspace", primaryLabel = "⌫", weight = 1.5f, type = KeyType.BACKSPACE))
                    }
                )
                rows += listOf(
                    KeySpec(id = "key_alpha", primaryLabel = "ABC", weight = 1.45f, type = KeyType.SWITCH_ALPHA),
                    KeySpec(id = "sym2_lt", primaryLabel = "<", weight = 0.9f),
                    KeySpec(id = "sym2_gt", primaryLabel = ">", weight = 1.05f),
                    KeySpec(id = "key_space", primaryLabel = spaceLabel, weight = 4.05f, type = KeyType.SPACE),
                    KeySpec(id = "sym2_dari", primaryLabel = "।", weight = 0.9f),
                    KeySpec(id = "key_enter", primaryLabel = enterAction.displayLabel, weight = 1.65f, type = KeyType.ENTER),
                )
            }
        }
        return rows
    }

    fun computeTotalKeyboardHeightPx(
        density: Float,
        heightScale: Float,
        showNumberRow: Boolean,
        isLandscape: Boolean,
        page: KeyboardPage,
    ): Float {
        val clampedScale = heightScale.coerceIn(0.85f, 1.50f)
        val toolbarDp = if (isLandscape) 36f else 44f
        val baseRowDp = if (isLandscape) 42f else 57f
        val numRowDp = if (isLandscape) 33f else 42f
        val hasExtraNumberRow = page == KeyboardPage.ALPHA_QWERTY && showNumberRow
        val verticalPaddingDp = 12f

        val keyAreaDp = (4f * baseRowDp * clampedScale) +
            (if (hasExtraNumberRow) numRowDp * clampedScale else 0f) +
            verticalPaddingDp

        val totalDp = toolbarDp + keyAreaDp
        val cappedDp = if (isLandscape) totalDp.coerceAtMost(248f) else totalDp
        return cappedDp * density
    }

    fun computeKeyRects(
        rows: List<List<KeySpec>>,
        page: KeyboardPage,
        showNumberRow: Boolean,
        leftPx: Float,
        topPx: Float,
        widthPx: Float,
        heightPx: Float,
        keyGapHPx: Float,
        keyGapVPx: Float,
    ): List<ComputedKey> {
        if (rows.isEmpty() || widthPx <= 0f || heightPx <= 0f) return emptyList()

        val hasCompactNumberRow = page == KeyboardPage.ALPHA_QWERTY && showNumberRow && rows.size == 5
        val rowWeights = rows.indices.map { idx ->
            if (hasCompactNumberRow && idx == 0) 0.74f else 1f
        }
        val totalRowWeight = rowWeights.sum()

        val result = ArrayList<ComputedKey>(rows.sumOf { it.size })
        var currentTop = topPx

        rows.forEachIndexed { rowIndex, rowKeys ->
            val rowHeight = heightPx * (rowWeights[rowIndex] / totalRowWeight)
            val rowBottom = currentTop + rowHeight

            val totalWeight = rowKeys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val isHomeRowNine = page == KeyboardPage.ALPHA_QWERTY &&
                rowKeys.size == 9 &&
                rowKeys.all { it.type == KeyType.CHARACTER }
            val sideInsetPx = if (isHomeRowNine) widthPx * 0.05f else 0f
            val usableWidth = (widthPx - sideInsetPx * 2f).coerceAtLeast(1f)

            var currentLeft = leftPx + sideInsetPx
            rowKeys.forEachIndexed { colIndex, keySpec ->
                val cellWidth = usableWidth * (keySpec.weight / totalWeight)
                val cellRight = currentLeft + cellWidth

                val hitLeft = if (colIndex == 0) leftPx else currentLeft
                val hitRight = if (colIndex == rowKeys.lastIndex) leftPx + widthPx else cellRight

                val halfH = keyGapHPx * 0.5f
                val halfV = keyGapVPx * 0.5f
                val visLeft = (currentLeft + halfH).coerceAtLeast(leftPx + halfH)
                val visRight = (cellRight - halfH).coerceAtMost(leftPx + widthPx - halfH)
                val visTop = currentTop + halfV
                val visBottom = rowBottom - halfV

                result += ComputedKey(
                    spec = keySpec,
                    rowIndex = rowIndex,
                    hitLeft = hitLeft,
                    hitTop = currentTop,
                    hitRight = hitRight,
                    hitBottom = rowBottom,
                    visualLeft = visLeft,
                    visualTop = visTop,
                    visualRight = visRight.coerceAtLeast(visLeft + 1f),
                    visualBottom = visBottom.coerceAtLeast(visTop + 1f),
                )
                currentLeft = cellRight
            }
            currentTop = rowBottom
        }
        return result
    }

    fun findKeyAt(keys: List<ComputedKey>, x: Float, y: Float): ComputedKey? {
        for (i in keys.indices) {
            if (keys[i].containsHit(x, y)) return keys[i]
        }
        return null
    }
}
