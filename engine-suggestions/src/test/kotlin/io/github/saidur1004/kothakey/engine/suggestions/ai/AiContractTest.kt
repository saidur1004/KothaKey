package io.github.saidur1004.kothakey.engine.suggestions.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiContractTest {

    private fun normalRequest(
        text: String = "ami aj office e late hobe",
        task: AiTaskType = AiTaskType.BANGLISH_TO_SHUDDHO_BANGLA,
        explicitTap: Boolean = true,
        ctx: AiFieldSecurityContext = AiFieldSecurityContext(),
    ) = AiRequest(
        taskType = task,
        inputText = text,
        securityContext = ctx,
        explicitUserTap = explicitTap,
    )

    @Test
    fun safetyPolicy_blocksPasswordIncognitoDirectBootAndMissingConsent() {
        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.PASSWORD_FIELD),
            AiSafetyPolicy.evaluate(normalRequest(ctx = AiFieldSecurityContext(isPasswordField = true))),
        )
        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.INCOGNITO_FIELD),
            AiSafetyPolicy.evaluate(normalRequest(ctx = AiFieldSecurityContext(isIncognitoField = true))),
        )
        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.DIRECT_BOOT_LOCKED),
            AiSafetyPolicy.evaluate(normalRequest(ctx = AiFieldSecurityContext(isDirectBootLocked = true))),
        )
        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.MISSING_EXPLICIT_USER_TAP),
            AiSafetyPolicy.evaluate(normalRequest(explicitTap = false)),
        )
    }

    @Test
    fun safetyPolicy_blocksOtpCardsJwtsApiKeysAndOversizedPayloads() {
        listOf(
            "482910",
            "Your OTP is 753571",
            "4532 1234 5678 9012",
            "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.abc12345678",
            "sk-liveSecretKey987654321",
        ).forEach { secret ->
            assertEquals(
                "Expected sensitive payload block for '$secret'",
                AiSafetyDecision.Blocked(AiSafetyBlockReason.SENSITIVE_PAYLOAD_DETECTED),
                AiSafetyPolicy.evaluate(normalRequest(text = secret)),
            )
        }

        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.EMPTY_INPUT),
            AiSafetyPolicy.evaluate(normalRequest(text = "   ")),
        )
        assertEquals(
            AiSafetyDecision.Blocked(AiSafetyBlockReason.INPUT_TOO_LONG),
            AiSafetyPolicy.evaluate(normalRequest(text = "a".repeat(AiSafetyPolicy.MAX_INPUT_CHARS + 1))),
        )
    }

    @Test
    fun safetyPolicy_allowsExplicitNormalTextAndNormalizesBanglaOutput() {
        assertEquals(AiSafetyDecision.Allowed, AiSafetyPolicy.evaluate(normalRequest()))

        // Decomposed nukta (য+়) and split vowel (ে+া) normalized to canonical \u09DF / \u09CB; র‍্য (ZWJ) preserved
        val decomposed = "\u09B0\u200D\u09CD\u09AF\u09BE\u09AE \u09B9\u09AF\u09BC \u09AD\u09BE\u09B2\u09C7\u09BE"
        val sanitized = AiSafetyPolicy.sanitizeOutput(decomposed)
        assertEquals("র\u200D্যাম হ\u09DF ভাল\u09CB", sanitized)
    }

    @Test
    fun noOpProvider_staysOfflineAndEnforcesSafetyBeforeReturningAddonMissing() {
        assertFalse(NoOpAiAssistantProvider.isAvailable())
        assertEquals(
            AiResult.Failure(AiError.AddonNotInstalled),
            NoOpAiAssistantProvider.execute(normalRequest()),
        )
        val blocked = NoOpAiAssistantProvider.execute(
            normalRequest(ctx = AiFieldSecurityContext(isPasswordField = true))
        )
        assertTrue(blocked is AiResult.Failure && blocked.error == AiError.BlockedBySafetyPolicy(AiSafetyBlockReason.PASSWORD_FIELD))
    }
}
