package io.github.saidur1004.kothakey.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Security policy derived from EditorInfo for every input session.
 *
 * Strictly separates:
 * 1. Real Password/PIN fields ([isPasswordField]): English ASCII locked, no composing,
 *    no suggestions, no clipboard/snippets/learning/voice.
 * 2. Regular Incognito text fields ([isIncognitoField] without [isPasswordField], e.g.
 *    Chrome Incognito / Secret Chat via IME_FLAG_NO_PERSONALIZED_LEARNING): Bangla Phonetic
 *    and বাং ↔ EN switching stay FULLY ENABLED with static offline suggestions, while
 *    personal spelling memory learning/boosts, clipboard history, snippets, recent emojis,
 *    and per-app language persistence remain strictly OFF.
 */
data class EditorPolicy(
    val isSensitiveField: Boolean,
    val disableLearning: Boolean,
    val disableClipboardHistory: Boolean,
    val forceEnglishAscii: Boolean,
    val disableComposing: Boolean,
    val isNumericOrUrlField: Boolean = false,
    val isPasswordField: Boolean = false,
    val isIncognitoField: Boolean = false,
    val disablePersonalSuggestions: Boolean = false,
)

object EditorSecurityGuard {

    fun evaluate(editorInfo: EditorInfo?): EditorPolicy {
        if (editorInfo == null) {
            return EditorPolicy(
                isSensitiveField = false,
                disableLearning = false,
                disableClipboardHistory = false,
                forceEnglishAscii = false,
                disableComposing = false,
                isNumericOrUrlField = false,
                isPasswordField = false,
                isIncognitoField = false,
                disablePersonalSuggestions = false,
            )
        }
        return evaluateFlags(editorInfo.inputType, editorInfo.imeOptions)
    }

    /**
     * Pure bit-flag evaluator (unit-testable on plain JVM without Robolectric).
     */
    fun evaluateFlags(inputType: Int, imeOptions: Int): EditorPolicy {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isPassword = when (inputClass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val isNoPersonalizedLearning =
            (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isAsciiPreferred = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            )

        val isNumericClass = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME

        val isIncognito = isPassword || isNoPersonalizedLearning

        return EditorPolicy(
            isSensitiveField = isIncognito,
            disableLearning = isIncognito || isAsciiPreferred,
            disableClipboardHistory = isIncognito,
            forceEnglishAscii = isPassword || isAsciiPreferred || isNumericClass,
            disableComposing = isPassword || isAsciiPreferred || isNumericClass,
            isNumericOrUrlField = isNumericClass || isAsciiPreferred,
            isPasswordField = isPassword,
            isIncognitoField = isIncognito,
            disablePersonalSuggestions = isIncognito,
        )
    }
}
