package io.github.saidur1004.kothakey.engine.suggestions.ai

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer

/**
 * Pure Kotlin (KMP commonMain-clean, zero Android/JVM/network dependencies) contract
 * for KothaKey's future optional AI Assistant Add-on (Phase 6A–6C Android, Phase 7–8 Desktop).
 *
 * Core KothaKey ships ONLY with [NoOpAiAssistantProvider] — zero INTERNET permission,
 * zero AI SDK bloat, zero silent background text processing.
 */
enum class AiTaskType {
    GRAMMAR_AND_SPELL_FIX,
    BANGLISH_TO_SHUDDHO_BANGLA,
    TONE_REWRITE,
    TRANSLATE,
    SMART_REPLY,
    VOICE_TO_CLEAN_TEXT,
}

enum class AiTone {
    PROFESSIONAL,
    POLITE,
    CASUAL,
    SHORT_SUMMARY,
}

enum class AiTargetLanguage {
    BANGLA,
    ENGLISH,
    AUTO,
}

enum class AiSafetyBlockReason {
    PASSWORD_FIELD,
    INCOGNITO_FIELD,
    DIRECT_BOOT_LOCKED,
    MISSING_EXPLICIT_USER_TAP,
    EMPTY_INPUT,
    INPUT_TOO_LONG,
    SENSITIVE_PAYLOAD_DETECTED,
}

data class AiFieldSecurityContext(
    val isPasswordField: Boolean = false,
    val isIncognitoField: Boolean = false,
    val isDirectBootLocked: Boolean = false,
    val targetPackageName: String? = null,
    val targetFieldId: Int = 0,
    val originalTextHash: Int = 0,
)

data class AiRequest(
    val taskType: AiTaskType,
    val inputText: String,
    val securityContext: AiFieldSecurityContext,
    val explicitUserTap: Boolean,
    val tone: AiTone? = null,
    val targetLanguage: AiTargetLanguage = AiTargetLanguage.AUTO,
)

sealed interface AiSafetyDecision {
    data object Allowed : AiSafetyDecision
    data class Blocked(val reason: AiSafetyBlockReason) : AiSafetyDecision
}

sealed interface AiError {
    data object AddonNotInstalled : AiError
    data object SignatureMismatch : AiError
    data class BlockedBySafetyPolicy(val reason: AiSafetyBlockReason) : AiError
    data object Offline : AiError
    data object Timeout : AiError
    data object Cancelled : AiError
    data object RateLimited : AiError
    data class ProviderFailure(val message: String) : AiError
}

sealed interface AiResult {
    data class Success(
        val primaryOutput: String,
        val alternatives: List<String> = emptyList(),
        val isOnDevice: Boolean = true,
    ) : AiResult

    data class Failure(val error: AiError) : AiResult
}

/**
 * Pure Kotlin safety gate enforced across Android, Windows (TSF), and macOS (IMK)
 * BEFORE any text is ever passed to an optional AI backend.
 */
object AiSafetyPolicy {

    const val MAX_INPUT_CHARS: Int = 2_000

    private val otpDigitsRegex = Regex("(?<!\\d)\\d{4,8}(?!\\d)")
    private val cardNumberRegex = Regex("(?:\\d[ -]?){13,19}")
    private val jwtRegex = Regex("eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}")
    private val apiKeyPrefixRegex = Regex("\\b(?:sk-|AIza|ghp_|gho_|xoxb-|AKIA)[A-Za-z0-9_-]{8,}")

    fun evaluate(request: AiRequest): AiSafetyDecision {
        val ctx = request.securityContext
        if (ctx.isDirectBootLocked) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.DIRECT_BOOT_LOCKED)
        }
        if (ctx.isPasswordField) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.PASSWORD_FIELD)
        }
        if (ctx.isIncognitoField) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.INCOGNITO_FIELD)
        }
        if (!request.explicitUserTap) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.MISSING_EXPLICIT_USER_TAP)
        }
        val cleaned = request.inputText.replace("\u0000", "").trim()
        if (cleaned.isEmpty()) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.EMPTY_INPUT)
        }
        if (cleaned.length > MAX_INPUT_CHARS) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.INPUT_TOO_LONG)
        }
        if (containsSensitiveSecretPayload(cleaned)) {
            return AiSafetyDecision.Blocked(AiSafetyBlockReason.SENSITIVE_PAYLOAD_DETECTED)
        }
        return AiSafetyDecision.Allowed
    }

    /**
     * Detects standalone OTP/PIN codes, payment card numbers, JWTs, or secret API tokens
     * so sensitive credentials are never forwarded even from normal chat fields.
     */
    fun containsSensitiveSecretPayload(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        // Standalone 4-8 digit OTP/PIN
        if (trimmed.length <= 10 && trimmed.all { it in '0'..'9' || it == '-' || it == ' ' }) {
            val digitsOnly = trimmed.filter { it in '0'..'9' }
            if (digitsOnly.length in 4..8) return true
        }
        // Explicit OTP/PIN phrase + 4-8 digit code
        val lower = trimmed.lowercase()
        if ((lower.contains("otp") || lower.contains("pin") || lower.contains("verification code") || lower.contains("ভেরিফিকেশন")) &&
            otpDigitsRegex.containsMatchIn(trimmed)
        ) {
            return true
        }
        if (cardNumberRegex.containsMatchIn(trimmed)) {
            val digitRuns = trimmed.filter { it in '0'..'9' }
            if (digitRuns.length in 13..19) return true
        }
        if (jwtRegex.containsMatchIn(trimmed)) return true
        if (apiKeyPrefixRegex.containsMatchIn(trimmed)) return true
        return false
    }

    /**
     * Normalizes Bangla Unicode output (canonical NFC + nukta/two-part vowel + ZWJ preservation)
     * and strips control nulls before showing the Preview-Diff to the user.
     */
    fun sanitizeOutput(rawOutput: String): String =
        BanglaUnicodeNormalizer.normalize(rawOutput.replace("\u0000", "").trim())
}

/**
 * Platform-agnostic AI provider boundary.
 * Android core APK uses [NoOpAiAssistantProvider]; future Phase 6A optional signature-verified
 * Add-on APK binds an out-of-process implementation over AIDL.
 */
interface AiAssistantProvider {
    fun isAvailable(): Boolean
    fun execute(request: AiRequest): AiResult
}

object NoOpAiAssistantProvider : AiAssistantProvider {
    override fun isAvailable(): Boolean = false

    override fun execute(request: AiRequest): AiResult {
        return when (val decision = AiSafetyPolicy.evaluate(request)) {
            is AiSafetyDecision.Blocked -> AiResult.Failure(AiError.BlockedBySafetyPolicy(decision.reason))
            AiSafetyDecision.Allowed -> AiResult.Failure(AiError.AddonNotInstalled)
        }
    }
}
