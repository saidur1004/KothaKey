package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer

/**
 * 100% Pure Kotlin (KMP commonMain-clean) Inline Utilities & Guards:
 * 1. SmartTokenGuard: URL / Email / @mention auto-English detection.
 * 2. InlineCalculator: Deterministic recursive-descent arithmetic evaluator (=250*4+100 -> 1100 / ১১০০).
 * 3. OfflineDateChipFormatter: Zero-java.time date formatter using injected LocalDateSnapshot.
 * 4. SmartPunctuationPolicy: Double-space Dari/Period & redundant pre-punctuation space handling.
 */
data class LocalDateSnapshot(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int, // 1..31
)

object SmartTokenGuard {

    private val commonTlds = listOf(
        ".com", ".org", ".net", ".io", ".bd", ".gov", ".edu", ".co", ".dev", ".app", ".ai", ".xyz",
    )

    /**
     * Returns true when [rawToken] looks like a URL, domain, email address, or @handle
     * so Bangla phonetic transliteration should suspend cleanly for that token only.
     */
    fun shouldForceRawEnglish(rawToken: String): Boolean {
        if (rawToken.length < 2) return false
        val lower = rawToken.lowercase()

        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("www.") ||
            lower.startsWith("ftp://")
        ) {
            return true
        }

        // Email address or @mention handle
        if (lower.startsWith("@") && lower.length >= 2) return true
        val atIdx = lower.indexOf('@')
        if (atIdx > 0 && atIdx < lower.length - 1) return true

        // Domain suffix like example.com or google.com.bd
        val dotIdx = lower.lastIndexOf('.')
        if (dotIdx > 0 && dotIdx < lower.length - 1) {
            for (tld in commonTlds) {
                if (lower.endsWith(tld) && lower.length > tld.length) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * Returns true for punctuation marks that should auto-trim a preceding auto-inserted space.
     */
    fun shouldTrimSpaceBefore(punct: String): Boolean =
        punct == "," || punct == "." || punct == "।" || punct == "?" || punct == "!" || punct == ";"
}

object InlineCalculator {

    private const val BENGALI_ZERO_CODE = 0x09E6

    data class CalcResult(
        val asciiFormatted: String,
        val bengaliFormatted: String,
    )

    /**
     * Evaluates an inline expression starting with '=' (e.g. "=250*4+100", "=(120+80)/4").
     * Returns null if incomplete, trivial (no operator), or invalid (e.g., division by zero).
     */
    fun evaluateIfExpression(rawInput: String): CalcResult? {
        if (!rawInput.startsWith("=") || rawInput.length < 4) return null
        val expr = rawInput.substring(1).replace(" ", "")
        if (expr.isEmpty()) return null

        // Require at least one binary operator so "=123" doesn't spam suggestions
        var hasOperator = false
        for (i in 1 until expr.length) {
            val c = expr[i]
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '×' || c == '÷') {
                hasOperator = true
                break
            }
        }
        if (!hasOperator) return null

        val parser = Parser(expr)
        val value = parser.parseExpression() ?: return null
        if (!parser.isAtEnd() || value.isNaN() || value.isInfinite()) return null

        val formatted = formatNumber(value)
        return CalcResult(
            asciiFormatted = formatted,
            bengaliFormatted = toBengaliDigits(formatted),
        )
    }

    fun toBengaliDigits(ascii: String): String {
        val sb = StringBuilder(ascii.length)
        for (ch in ascii) {
            if (ch in '0'..'9') {
                sb.append((BENGALI_ZERO_CODE + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun formatNumber(value: Double): String {
        val roundedLong = value.toLong()
        if (kotlin.math.abs(value - roundedLong.toDouble()) < 1e-9 &&
            kotlin.math.abs(value) < 1e15
        ) {
            return roundedLong.toString()
        }
        // Round to max 4 decimal places without JVM String.format
        val scaled = kotlin.math.round(value * 10000.0) / 10000.0
        val raw = scaled.toString()
        return if (raw.contains('.')) {
            raw.trimEnd('0').trimEnd('.')
        } else {
            raw
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < s.length) {
                val op = s[pos]
                if (op == '+' || op == '-') {
                    pos++
                    val right = parseTerm() ?: return null
                    left = if (op == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (pos < s.length) {
                val op = s[pos]
                if (op == '*' || op == '×' || op == '/' || op == '÷' || op == '%') {
                    pos++
                    val right = parseFactor() ?: return null
                    left = when (op) {
                        '*', '×' -> left * right
                        '/', '÷' -> {
                            if (kotlin.math.abs(right) < 1e-12) return null
                            left / right
                        }
                        '%' -> {
                            if (kotlin.math.abs(right) < 1e-12) return null
                            left % right
                        }
                        else -> return null
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseFactor(): Double? {
            if (pos >= s.length) return null
            if (s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (s[pos] == '-') {
                pos++
                return parseFactor()?.let { -it }
            }
            if (s[pos] == '(') {
                pos++
                val inner = parseExpression() ?: return null
                if (pos >= s.length || s[pos] != ')') return null
                pos++
                return inner
            }
            return parseNumber()
        }

        private fun parseNumber(): Double? {
            val start = pos
            var dotSeen = false
            while (pos < s.length) {
                val c = s[pos]
                if (c in '0'..'9') {
                    pos++
                } else if (c == '.' && !dotSeen) {
                    dotSeen = true
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) return null
            return s.substring(start, pos).toDoubleOrNull()
        }
    }
}

object OfflineDateChipFormatter {
    private val englishMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val banglaMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
    )

    fun formatEnglish(date: LocalDateSnapshot): String {
        val m = englishMonths[(date.month - 1).coerceIn(0, 11)]
        return "${date.dayOfMonth} $m ${date.year}"
    }

    fun formatBangla(date: LocalDateSnapshot): String {
        val m = banglaMonths[(date.month - 1).coerceIn(0, 11)]
        val d = InlineCalculator.toBengaliDigits(date.dayOfMonth.toString())
        val y = InlineCalculator.toBengaliDigits(date.year.toString())
        return BanglaUnicodeNormalizer.normalize("$d $m $y")
    }
}
