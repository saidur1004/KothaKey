package io.github.saidur1004.kothakey.engine.phonetic

/**
 * Clean-room Avro-style phonetic composition contract (100% Pure Kotlin, KMP commonMain-clean).
 *
 * Exposes both raw Roman buffer and transliterated Bangla output so:
 * - Smart Phonetic Backspace unwinds raw Roman characters while composing.
 * - Phase 3 Instant Word Toggle can flip between raw English and Bangla in one tap.
 */
enum class InputMode {
    ENGLISH_QWERTY,
    BANGLA_PHONETIC,
    NUMERIC_SYMBOL,
}

data class WordTogglePair(
    val rawRoman: String,
    val banglaText: String,
)

data class PhoneticResult(
    val rawBuffer: String,
    val composedText: String,
    val isComposing: Boolean,
) {
    fun toWordTogglePair(): WordTogglePair = WordTogglePair(
        rawRoman = rawBuffer,
        banglaText = composedText,
    )
}

interface PhoneticSession {
    val rawBuffer: String
    val composedText: String
    val isComposing: Boolean
    val lastCommittedPair: WordTogglePair?

    fun append(asciiChar: Char): PhoneticResult
    fun backspace(): PhoneticResult
    fun commit(): PhoneticResult
    fun clear()
}

/**
 * Production clean-room Avro-compatible Bangla phonetic session.
 * Maintains raw Roman input buffer + live Bangla output for Smart Phonetic Backspace
 * and remembers the most recent committed raw<->Bangla pair for future Instant Word Toggle.
 */
class AvroPhoneticSession(
    private val convertDigits: Boolean = true,
) : PhoneticSession {
    private val buffer = StringBuilder()
    private var cachedBangla: String = ""

    override var lastCommittedPair: WordTogglePair? = null
        private set

    override val rawBuffer: String
        get() = buffer.toString()

    override val composedText: String
        get() = cachedBangla

    override val isComposing: Boolean
        get() = buffer.isNotEmpty()

    override fun append(asciiChar: Char): PhoneticResult {
        buffer.append(asciiChar)
        val raw = buffer.toString()
        cachedBangla = KothaKeyPhoneticEngine.transliterate(raw, convertDigits)
        return PhoneticResult(
            rawBuffer = raw,
            composedText = cachedBangla,
            isComposing = raw.isNotEmpty(),
        )
    }

    /**
     * Unwinds the last raw Roman character and re-transliterates cleanly.
     */
    override fun backspace(): PhoneticResult {
        if (buffer.isNotEmpty()) {
            buffer.deleteCharAt(buffer.lastIndex)
        }
        val raw = buffer.toString()
        cachedBangla = if (raw.isEmpty()) "" else KothaKeyPhoneticEngine.transliterate(raw, convertDigits)
        return PhoneticResult(
            rawBuffer = raw,
            composedText = cachedBangla,
            isComposing = raw.isNotEmpty(),
        )
    }

    override fun commit(): PhoneticResult {
        val raw = buffer.toString()
        val bangla = cachedBangla
        if (raw.isNotEmpty()) {
            lastCommittedPair = WordTogglePair(rawRoman = raw, banglaText = bangla)
        }
        buffer.setLength(0)
        cachedBangla = ""
        return PhoneticResult(
            rawBuffer = raw,
            composedText = bangla,
            isComposing = false,
        )
    }

    override fun clear() {
        buffer.setLength(0)
        cachedBangla = ""
    }
}

/**
 * Legacy pass-through session retained for baseline unit tests.
 */
class PassthroughPhoneticSession : PhoneticSession {
    private val buffer = StringBuilder()

    override var lastCommittedPair: WordTogglePair? = null
        private set

    override val rawBuffer: String
        get() = buffer.toString()

    override val composedText: String
        get() = BanglaUnicodeNormalizer.normalize(buffer.toString())

    override val isComposing: Boolean
        get() = buffer.isNotEmpty()

    override fun append(asciiChar: Char): PhoneticResult {
        buffer.append(asciiChar)
        val raw = buffer.toString()
        return PhoneticResult(
            rawBuffer = raw,
            composedText = BanglaUnicodeNormalizer.normalize(raw),
            isComposing = raw.isNotEmpty(),
        )
    }

    override fun backspace(): PhoneticResult {
        if (buffer.isNotEmpty()) {
            buffer.deleteCharAt(buffer.lastIndex)
        }
        val raw = buffer.toString()
        return PhoneticResult(
            rawBuffer = raw,
            composedText = BanglaUnicodeNormalizer.normalize(raw),
            isComposing = raw.isNotEmpty(),
        )
    }

    override fun commit(): PhoneticResult {
        val raw = buffer.toString()
        val norm = BanglaUnicodeNormalizer.normalize(raw)
        if (raw.isNotEmpty()) {
            lastCommittedPair = WordTogglePair(raw, norm)
        }
        buffer.setLength(0)
        return PhoneticResult(
            rawBuffer = raw,
            composedText = norm,
            isComposing = false,
        )
    }

    override fun clear() {
        buffer.setLength(0)
    }
}
