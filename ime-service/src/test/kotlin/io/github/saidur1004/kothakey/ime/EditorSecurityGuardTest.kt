package io.github.saidur1004.kothakey.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorSecurityGuardTest {

    @Test
    fun passwordField_activatesFullIncognitoPolicy() {
        val inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        val policy = EditorSecurityGuard.evaluateFlags(inputType, 0)
        assertTrue(policy.isSensitiveField)
        assertTrue(policy.disableLearning)
        assertTrue(policy.disableClipboardHistory)
        assertTrue(policy.forceEnglishAscii)
        assertTrue(policy.disableComposing)
    }

    @Test
    fun webPasswordAndNumberPassword_areSensitive() {
        val webPwd = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        val numPwd = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        assertTrue(EditorSecurityGuard.evaluateFlags(webPwd, 0).isSensitiveField)
        assertTrue(EditorSecurityGuard.evaluateFlags(numPwd, 0).isSensitiveField)
    }

    @Test
    fun incognitoFlag_disablesLearningAndClipboard() {
        val policy = EditorSecurityGuard.evaluateFlags(
            InputType.TYPE_CLASS_TEXT,
            EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
        )
        assertTrue(policy.isSensitiveField)
        assertTrue(policy.disableLearning)
        assertTrue(policy.disableClipboardHistory)
        assertFalse(policy.forceEnglishAscii)
    }

    @Test
    fun regularTextField_allowsBanglaCompositionAndLearning() {
        val policy = EditorSecurityGuard.evaluateFlags(InputType.TYPE_CLASS_TEXT, 0)
        assertFalse(policy.isSensitiveField)
        assertFalse(policy.disableLearning)
        assertFalse(policy.disableClipboardHistory)
        assertFalse(policy.forceEnglishAscii)
        assertFalse(policy.disableComposing)
    }
}
