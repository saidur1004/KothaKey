package io.github.saidur1004.kothakey.ime

import android.text.InputType
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.EditText
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Real Robolectric InputMethodService lifecycle regression tests:
 * 1. Exact reproduction of WhatsApp "Ki kori" -> Send/clear -> restartInput bug
 *    (verifies the input box stays 100% empty and "kori" NEVER resurfaces!).
 * 2. Exact reproduction of Chrome Incognito (IME_FLAG_NO_PERSONALIZED_LEARNING)
 *    verifying Bangla Phonetic typing & বাং↔EN switch work while Password stays locked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KothaKeyImeServiceRegressionTest {

    class TestableKothaKeyIme : KothaKeyInputMethodService() {
        var fakeIc: InputConnection? = null
        var fakeInfo: EditorInfo? = null

        override fun getCurrentInputConnection(): InputConnection? = fakeIc
        override fun getCurrentInputEditorInfo(): EditorInfo? = fakeInfo
    }

    @Test
    fun whatsappKiKoriSendAndRestart_neverReinjectsKoriIntoClearedBox() {
        val context = RuntimeEnvironment.getApplication()
        val editText = EditText(context)
        val ic = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.editableText
        }
        val editorInfo = EditorInfo().apply {
            packageName = "com.whatsapp"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }

        val controller = Robolectric.buildService(TestableKothaKeyIme::class.java).create()
        val service = controller.get()
        service.fakeIc = ic
        service.fakeInfo = editorInfo
        service.onCreateInputView()

        // Start in English mode (matching the user's WhatsApp screenshot!)
        service.onStartInput(editorInfo, false)
        service.onStartInputView(editorInfo, false)
        service.onLanguageToggleRequested() // switch default Bangla -> English

        // Type "Ki kori" WITHOUT clicking any suggestion ("kori" stays composing/underlined)
        listOf("K", "i", " ", "k", "o", "r", "i").forEach { ch ->
            service.onCommitText(ch)
        }
        assertEquals("Ki kori", editText.text.toString())

        // Simulate WhatsApp green Send button:
        // 1) WhatsApp sends "Ki kori", clears its EditText to ""
        editText.setText("")
        // 2) WhatsApp triggers onUpdateSelection(sel=0,0, candidates=-1,-1) AND restartInput(restarting=true)
        service.onUpdateSelection(7, 7, 0, 0, -1, -1)
        service.onStartInput(editorInfo, true)
        service.onStartInputView(editorInfo, true)

        assertEquals(
            "Input box MUST stay completely empty after WhatsApp Send!",
            "",
            editText.text.toString(),
        )

        // Simulate tapping Send a second time (no ghost text) and typing a fresh character "h"
        service.onCommitText("h")
        assertEquals(
            "Typing 'h' after Send must produce 'h', NEVER 'korih'!",
            "h",
            editText.text.toString(),
        )

        // Case B: Host clears EditText with ONLY onUpdateSelection (NO restartInput)
        listOf("i").forEach { service.onCommitText(it) }
        assertEquals("hi", editText.text.toString())
        editText.setText("")
        service.onUpdateSelection(2, 2, 0, 0, -1, -1)
        assertEquals("", editText.text.toString())
        service.onCommitText("x")
        assertEquals("Typing 'x' after selection-only clear must produce 'x'", "x", editText.text.toString())

        // Case C: onFinishInput() clears internal composing state cleanly
        editText.setText("")
        service.onFinishInput()
        service.onCommitText("y")
        assertEquals("Typing 'y' after onFinishInput must produce 'y'", "y", editText.text.toString())

        // Case D: Sub-frame race — host clears EditText BEFORE onUpdateSelection fires, user types 'z'
        listOf("o", "u").forEach { service.onCommitText(it) }
        assertEquals("you", editText.text.toString())
        editText.setText("") // No onUpdateSelection, no restartInput yet!
        service.onCommitText("z")
        assertEquals(
            "Sub-frame race guard must detect cleared EditText and produce 'z', NEVER 'youz'!",
            "z",
            editText.text.toString(),
        )
        controller.destroy()
    }

    @Test
    fun incognitoTextField_allowsBanglaPhoneticTypingWhilePasswordStaysEnglishOnly() {
        val context = RuntimeEnvironment.getApplication()
        val editText = EditText(context)
        val ic = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.editableText
        }

        val controller = Robolectric.buildService(TestableKothaKeyIme::class.java).create()
        val service = controller.get()
        service.fakeIc = ic
        service.onCreateInputView()

        // 1. Chrome Incognito normal text box (IME_FLAG_NO_PERSONALIZED_LEARNING)
        val incognitoInfo = EditorInfo().apply {
            packageName = "com.android.chrome"
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        service.fakeInfo = incognitoInfo
        service.onStartInput(incognitoInfo, false)
        service.onStartInputView(incognitoInfo, false)

        // Default is Bangla Phonetic -> typing "ami" MUST compose "আমি" (NOT "ami"!)
        listOf("a", "m", "i").forEach { service.onCommitText(it) }
        assertEquals(
            "Incognito regular text field MUST compose Bangla 'আমি'!",
            "আমি",
            editText.text.toString(),
        )

        // Switching to English & back to Bangla inside Incognito MUST work!
        service.onCommitText(" ")
        service.onLanguageToggleRequested() // Bangla -> English
        listOf("o", "k").forEach { service.onCommitText(it) }
        assertEquals("আমি ok", editText.text.toString())

        service.onCommitText(" ")
        service.onLanguageToggleRequested() // English -> Bangla
        listOf("h", "a").forEach { service.onCommitText(it) }
        assertTrue(
            "Switching back to Bangla in Incognito must produce Bangla characters, got: ${editText.text}",
            editText.text.toString().endsWith("হা"),
        )

        // 2. Real Password field MUST stay strictly English ASCII
        val pwdEdit = EditText(context)
        service.fakeIc = object : BaseInputConnection(pwdEdit, true) {
            override fun getEditable() = pwdEdit.editableText
        }
        val pwdInfo = EditorInfo().apply {
            packageName = "com.android.chrome"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        service.fakeInfo = pwdInfo
        service.onStartInput(pwdInfo, false)
        service.onStartInputView(pwdInfo, false)
        service.onLanguageToggleRequested() // must stay locked in English!
        listOf("a", "m", "i").forEach { service.onCommitText(it) }
        assertEquals("Password field MUST stay raw ASCII 'ami'", "ami", pwdEdit.text.toString())
        assertFalse(EditorSecurityGuard.evaluate(incognitoInfo).isPasswordField)
        assertTrue(EditorSecurityGuard.evaluate(pwdInfo).isPasswordField)
        assertEquals(InputMode.BANGLA_PHONETIC, InputMode.BANGLA_PHONETIC)

        controller.destroy()
    }

    @Test
    fun banglaChaAndKorchiKortechi_neverTrapUserWithRephOrMissingChha() {
        val context = RuntimeEnvironment.getApplication()
        val editText = EditText(context)
        val ic = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.editableText
        }
        val editorInfo = EditorInfo().apply {
            packageName = "com.whatsapp"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }

        val controller = Robolectric.buildService(TestableKothaKeyIme::class.java).create()
        val service = controller.get()
        service.fakeIc = ic
        service.fakeInfo = editorInfo
        service.onCreateInputView()
        service.onStartInput(editorInfo, false)
        service.onStartInputView(editorInfo, false)

        // 1. Shift+C ('C') produces ছ directly
        service.onCommitText("C")
        service.onCommitText(" ")
        assertEquals("ছ ", editText.text.toString())

        // 2. "korchi " -> "করছি " (NOT "কর্চি "!)
        editText.setText("")
        service.onStartInput(editorInfo, true)
        listOf("k", "o", "r", "c", "h", "i", " ").forEach { service.onCommitText(it) }
        assertEquals("করছি ", editText.text.toString())

        // 3. "kortesi " -> "করতেছি " (NOT "কর্তেসি "!)
        editText.setText("")
        service.onStartInput(editorInfo, true)
        listOf("k", "o", "r", "t", "e", "s", "i", " ").forEach { service.onCommitText(it) }
        assertEquals("করতেছি ", editText.text.toString())

        // 4. Canonical Avro reph noun "dhormo " stays "ধর্ম "
        editText.setText("")
        service.onStartInput(editorInfo, true)
        listOf("d", "h", "o", "r", "m", "o", " ").forEach { service.onCommitText(it) }
        assertEquals("ধর্ম ", editText.text.toString())

        controller.destroy()
    }
}
