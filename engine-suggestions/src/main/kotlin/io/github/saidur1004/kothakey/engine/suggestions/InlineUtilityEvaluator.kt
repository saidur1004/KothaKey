package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import kotlin.math.abs
import kotlin.math.round

/**
 * 100% Pure Kotlin (KMP commonMain-clean) Inline Utilities & Guards:
 * 1. SmartTokenGuard: URL / Email / IP / localhost / #hashtag / file.ext / 10:30 Auto-English detection
 *    + Double-Space smart punctuation policy.
 * 2. InlineCalculator: Deterministic recursive-descent arithmetic evaluator supporting
 *    parentheses, %, Bengali digit input (=২৫০*৪+১০০ -> ১১০০/1100), accurate decimal formatting
 *    (=0.1+0.2 -> 0.3), divide-by-zero/overflow/incomplete guards & length cap.
 * 3. OfflineDateChipFormatter: Zero-java.time calendar arithmetic (today/yesterday/tomorrow + leap years).
 */
data class LocalDateSnapshot(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int, // 1..31
    val timezoneOffsetMinutes: Int = 360, // default UTC+6 (Bangladesh Standard Time)
) {
    fun addDays(delta: Int): LocalDateSnapshot {
        var y = year
        var m = month.coerceIn(1, 12)
        var d = dayOfMonth + delta

        while (d > daysInMonth(y, m)) {
            d -= daysInMonth(y, m)
            m++
            if (m > 12) {
                m = 1
                y++
            }
        }
        while (d < 1) {
            m--
            if (m < 1) {
                m = 12
                y--
            }
            d += daysInMonth(y, m)
        }
        return copy(year = y, month = m, dayOfMonth = d)
    }

    companion object {
        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }
}

object SmartTokenGuard {

    private val commonTlds = listOf(
        ".com", ".org", ".net", ".io", ".bd", ".gov", ".edu", ".co", ".dev", ".app", ".ai", ".xyz",
    )

    private val commonFileExtensions = listOf(
        ".pdf", ".apk", ".aab", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg",
        ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".zip", ".rar", ".tar",
        ".json", ".xml", ".yaml", ".yml", ".kt", ".java", ".py", ".js", ".ts", ".md", ".txt", ".csv",
    )

    /**
     * Returns true when [rawToken] looks like a URL, domain/path, email, @mention, #hashtag,
     * localhost:port, IPv4 address, file.ext, or numeric clock time (10:30).
     */
    fun shouldForceRawEnglish(rawToken: String): Boolean {
        val cleaned = rawToken.trimEnd('।', '.', ',', '?', '!', ';', ')')
        if (cleaned.length < 2) return false
        val lower = cleaned.lowercase()

        // 1. Explicit URL prefixes
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("www.") ||
            lower.startsWith("ftp://") ||
            lower.startsWith("localhost:") ||
            lower == "localhost"
        ) {
            return true
        }

        // 2. @mention, #hashtag, or email address (a.b@c.com)
        if ((lower.startsWith("@") || lower.startsWith("#")) && lower.length >= 2) return true
        val atIdx = lower.indexOf('@')
        if (atIdx > 0 && atIdx < lower.length - 1) return true

        // 3. Numeric clock/ratio time like 10:30
        if (isClockTime(lower)) return true

        // 4. IPv4 or IPv4:port (e.g. 192.168.1.1 or 127.0.0.1:8080)
        if (isIpv4Like(lower)) return true

        // 5. Domain with optional path (e.g. example.com, example.com/path/to/page, kothakey.io)
        val slashIdx = lower.indexOf('/')
        val hostPart = if (slashIdx > 0) lower.substring(0, slashIdx) else lower
        val dotIdx = hostPart.lastIndexOf('.')
        if (dotIdx > 0 && dotIdx < hostPart.length - 1) {
            for (tld in commonTlds) {
                if (hostPart.endsWith(tld) && hostPart.length > tld.length) {
                    return true
                }
            }
        }

        // 6. Common file names (file.pdf, report.docx, build.gradle.kts)
        if (slashIdx < 0 && dotIdx > 0 && dotIdx < lower.length - 1) {
            for (ext in commonFileExtensions) {
                if (lower.endsWith(ext) && lower.length > ext.length) {
                    return true
                }
            }
        }

        return false
    }

    private fun isClockTime(s: String): Boolean {
        val colon = s.indexOf(':')
        if (colon <= 0 || colon >= s.length - 1) return false
        val left = s.substring(0, colon)
        val right = s.substring(colon + 1)
        return left.length in 1..2 &&
            right.length in 1..2 &&
            left.all { it in '0'..'9' } &&
            right.all { it in '0'..'9' }
    }

    private fun isIpv4Like(s: String): Boolean {
        val host = s.substringBefore(':')
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            part.length in 1..3 && part.all { it in '0'..'9' } && (part.toIntOrNull() ?: 999) <= 255
        }
    }

    fun shouldTrimSpaceBefore(punct: String): Boolean =
        punct == "," || punct == "." || punct == "।" || punct == "?" || punct == "!" || punct == ";"

    /**
     * Resolves double-space smart punctuation strictly and safely:
     * - Returns null if disabled, in sensitive/URL/numeric fields, at line start, after newline,
     *   or right after existing punctuation.
     * - Returns ". " if the preceding token was English/URL/digit (even in Bangla mode via Instant Toggle).
     * - Returns "। " for normal Bangla words.
     */
    fun resolveDoubleSpacePunctuation(
        enabled: Boolean,
        isSensitiveOrNumericOrUrlField: Boolean,
        activeMode: InputMode,
        lastCommittedToken: String,
        lastTokenWasEnglishOrUrlOrDigit: Boolean,
    ): String? {
        if (!enabled || isSensitiveOrNumericOrUrlField) return null
        val trimmed = lastCommittedToken.trim()
        if (trimmed.isEmpty()) return null
        val lastChar = trimmed.last()
        if (lastChar == '\n' || lastChar == '.' || lastChar == '।' ||
            lastChar == ',' || lastChar == '?' || lastChar == '!' ||
            lastChar == ':' || lastChar == ';'
        ) {
            return null
        }
        if (lastTokenWasEnglishOrUrlOrDigit ||
            shouldForceRawEnglish(trimmed) ||
            trimmed.all { it in '0'..'9' || it == '.' || it == ',' } ||
            activeMode == InputMode.ENGLISH_QWERTY
        ) {
            return ". "
        }
        return "। "
    }
}

object InlineCalculator {

    private const val BENGALI_ZERO_CODE = 0x09E6
    private const val MAX_EXPRESSION_LENGTH = 64
    private const val MAX_MAGNITUDE = 1e14

    data class CalcResult(
        val asciiFormatted: String,
        val bengaliFormatted: String,
    )

    /**
     * Evaluates an inline expression starting with '=' (supports ASCII & Bengali digits,
     * parentheses, +, -, *, /, %, unary minus, and clean decimal rounding without 0.30000000000000004).
     */
    fun evaluateIfExpression(rawInput: String): CalcResult? {
        if (!rawInput.startsWith("=") || rawInput.length < 4 || rawInput.length > MAX_EXPRESSION_LENGTH) {
            return null
        }
        val normalized = normalizeDigitsToAscii(rawInput.substring(1)).replace(" ", "")
        if (normalized.isEmpty()) return null

        // Require at least one binary operator so "=123" doesn't spam suggestions
        var hasBinaryOperator = false
        for (i in 1 until normalized.length) {
            val c = normalized[i]
            val prev = normalized[i - 1]
            if ((c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '×' || c == '÷') &&
                (prev in '0'..'9' || prev == ')')
            ) {
                hasBinaryOperator = true
                break
            }
        }
        if (!hasBinaryOperator) return null

        // Reject adjacent binary operators like "2++2", "2**2", "2*/3"
        for (i in 1 until normalized.length) {
            val c = normalized[i]
            val prev = normalized[i - 1]
            val isOpC = c == '+' || c == '*' || c == '/' || c == '%' || c == '×' || c == '÷'
            val isOpPrev = prev == '+' || prev == '-' || prev == '*' || prev == '/' || prev == '%' || prev == '×' || prev == '÷'
            if (isOpC && isOpPrev) return null
            if (c == '-' && (prev == '+' || prev == '-')) return null
        }

        val parser = Parser(normalized)
        val value = parser.parseExpression() ?: return null
        if (!parser.isAtEnd() || value.isNaN() || value.isInfinite() || abs(value) > MAX_MAGNITUDE) {
            return null
        }

        val formatted = formatNumber(value)
        return CalcResult(
            asciiFormatted = formatted,
            bengaliFormatted = toBengaliDigits(formatted),
        )
    }

    fun normalizeDigitsToAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '\u09E6'..'\u09EF') {
                sb.append(('0'.code + (ch.code - BENGALI_ZERO_CODE)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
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

    /**
     * Pure-Kotlin deterministic decimal formatter eliminating IEEE-754 noise like 0.30000000000000004.
     */
    private fun formatNumber(rawValue: Double): String {
        val value = if (abs(rawValue) < 1e-12) 0.0 else rawValue
        val roundedLong = round(value).toLong()
        if (abs(value - roundedLong.toDouble()) < 1e-9 && abs(value) < 1e14) {
            return roundedLong.toString()
        }
        val sign = if (value < 0) "-" else ""
        val absVal = abs(value)
        val scale = 1_000_000L // 6 decimal precision eliminates 0.1+0.2 floating artifacts
        val scaled = round(absVal * scale).toLong()
        val intPart = scaled / scale
        val fracPart = scaled % scale
        if (fracPart == 0L) return "$sign$intPart"
        val fracStr = fracPart.toString().padStart(6, '0').trimEnd('0')
        return "$sign$intPart.$fracStr"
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
                            if (abs(right) < 1e-12) return null
                            left / right
                        }
                        '%' -> {
                            if (abs(right) < 1e-12) return null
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
            val token = s.substring(start, pos)
            if (token == ".") return null
            return token.toDoubleOrNull()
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
