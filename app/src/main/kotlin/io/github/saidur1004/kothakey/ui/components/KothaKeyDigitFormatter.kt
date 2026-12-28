package io.github.saidur1004.kothakey.ui.components

/**
 * Locale-aware digit formatter ensuring strict script consistency:
 * - Bangla UI (`isBangla = true`): Bengali digits `০–৯`
 * - English UI (`isBangla = false`): ASCII digits `0–9`
 */
object KothaKeyDigitFormatter {
    private val BANGLA_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun formatDigits(raw: String, isBangla: Boolean): String {
        if (raw.isEmpty()) return raw
        val out = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                isBangla && ch in '0'..'9' -> out.append(BANGLA_DIGITS[ch - '0'])
                !isBangla && ch in '০'..'৯' -> out.append(('0'.code + (ch - '০')).toChar())
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    fun formatCount(value: Int, isBangla: Boolean): String =
        formatDigits(value.toString(), isBangla)

    fun formatPercent(value: Int, isBangla: Boolean): String =
        formatDigits("$value%", isBangla)

    fun formatStepNumber(step: Int, isBangla: Boolean): String {
        val padded = if (step in 0..9) "0$step" else step.toString()
        return formatDigits(padded, isBangla)
    }
}
