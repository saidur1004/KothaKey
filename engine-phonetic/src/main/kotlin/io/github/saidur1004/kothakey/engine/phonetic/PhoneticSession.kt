package io.github.saidur1004.kothakey.engine.phonetic

/**
 * Clean-room Avro-style phonetic composition contract.
 * Pure Kotlin/JVM module with zero Android dependencies for fast TDD testing.
 */
enum class InputMode {
    ENGLISH_QWERTY,
    BANGLA_PHONETIC,
    NUMERIC_SYMBOL,
}

data class PhoneticResult(
    val rawBuffer: String,
    val composedText: String,
    val isComposing: Boolean,
)

interface PhoneticSession {
    val rawBuffer: String
    fun append(asciiChar: Char): PhoneticResult
    fun backspace(): PhoneticResult
    fun commit(): PhoneticResult
    fun clear()
}

/**
 * Skeleton pass-through session used during project bootstrap.
 * Clean-room Avro-style rule engine will be built TDD-first in Phase 7.
 */
class PassthroughPhoneticSession : PhoneticSession {
    private val buffer = StringBuilder()

    override val rawBuffer: String
        get() = buffer.toString()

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
        buffer.setLength(0)
        return PhoneticResult(
            rawBuffer = raw,
            composedText = BanglaUnicodeNormalizer.normalize(raw),
            isComposing = false,
        )
    }

    override fun clear() {
        buffer.setLength(0)
    }
}
