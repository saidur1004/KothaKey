package io.github.saidur1004.kothakey.ime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.saidur1004.kothakey.core.data.DirectBootStorageHelper
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.engine.phonetic.AvroPhoneticSession
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.phonetic.KothaKeyPhoneticEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * KothaKey core InputMethodService (Phase 2: Clean-Room Bangla Phonetic + English IME).
 *
 * Architectural safeguards:
 * - Zero-Internet offline operation.
 * - Direct Boot safe (UserManager.isUserUnlocked check + ACTION_USER_UNLOCKED hot attach).
 * - @Volatile config snapshot observed asynchronously so keystrokes never block on disk I/O.
 * - Android 16 mandatory Edge-to-Edge WindowInsetsCompat bottom gesture-bar safe padding.
 * - EditorSecurityGuard auto-incognito & forced English ASCII on password/OTP/email/URI fields.
 * - SafeInputConnection guarding Compose TextField & classic EditText editing.
 * - Live Avro-style Bangla phonetic composing + Smart Phonetic Backspace + safe cursor-jump commit.
 */
class KothaKeyInputMethodService : InputMethodService(), KothaKeyCanvasView.KeyboardActionListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesRepository: KeyboardPreferencesRepository
    private val safeInputConnection = SafeInputConnection { currentInputConnection }

    private var keyboardView: KothaKeyCanvasView? = null
    private var currentPolicy: EditorPolicy = EditorSecurityGuard.evaluate(null)
    private var preferredLanguageMode: InputMode = InputMode.BANGLA_PHONETIC
    private var activeInputMode: InputMode = InputMode.BANGLA_PHONETIC
    private var phoneticSession: AvroPhoneticSession = AvroPhoneticSession(convertDigits = false)

    private var isCollectingPreferences: Boolean = false
    private var userUnlockReceiver: BroadcastReceiver? = null
    private var expectingComposingSelectionCallback: Boolean = false

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = KeyboardPreferencesRepository(applicationContext)

        if (DirectBootStorageHelper.isUserUnlocked(applicationContext)) {
            startCollectingPreferences()
        } else {
            registerUserUnlockReceiver()
        }
    }

    private fun startCollectingPreferences() {
        if (isCollectingPreferences) return
        isCollectingPreferences = true
        serviceScope.launch {
            preferencesRepository.configFlow.collect { config ->
                applyConfig(config)
            }
        }
    }

    private fun registerUserUnlockReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_UNLOCKED) {
                    unregisterUserUnlockReceiver()
                    startCollectingPreferences()
                }
            }
        }
        userUnlockReceiver = receiver
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter(Intent.ACTION_USER_UNLOCKED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun unregisterUserUnlockReceiver() {
        userUnlockReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        userUnlockReceiver = null
    }

    override fun onCreateInputView(): View {
        val view = KothaKeyCanvasView(this, this)
        keyboardView = view
        applyConfig(preferencesRepository.currentSnapshot)

        // Android 16 mandatory edge-to-edge & OEM gesture bar safe bottom inset
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val navInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.setPadding(navInsets.left, 0, navInsets.right, navInsets.bottom)
            windowInsets
        }
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentPolicy = EditorSecurityGuard.evaluate(info)
        safeInputConnection.resetTracking()
        phoneticSession.clear()
        expectingComposingSelectionCallback = false

        val config = preferencesRepository.currentSnapshot
        phoneticSession = AvroPhoneticSession(convertDigits = config.bengaliDigitsByDefault)
        applyConfig(config)

        activeInputMode = if (currentPolicy.forceEnglishAscii || currentPolicy.disableComposing) {
            InputMode.ENGLISH_QWERTY
        } else {
            preferredLanguageMode
        }

        val enterAction = EnterActionResolver.resolve(info)
        val shouldAutoCap = activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii &&
            safeInputConnection.shouldAutoCapitalizeSentence()

        keyboardView?.onEditorStarted(
            mode = activeInputMode,
            enterActionType = enterAction,
            sensitiveField = currentPolicy.isSensitiveField,
            shouldAutoCap = shouldAutoCap,
        )
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        finishBanglaComposingIfActive()
        keyboardView?.cancelAllActiveInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        finishBanglaComposingIfActive()
        keyboardView?.cancelAllActiveInput()
        super.onWindowHidden()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd,
        )
        safeInputConnection.onSelectionUpdated(newSelStart, newSelEnd, candidatesStart, candidatesEnd)

        if (expectingComposingSelectionCallback) {
            expectingComposingSelectionCallback = false
        } else if (phoneticSession.isComposing) {
            // Detect external cursor jump or text selection change while composing
            val hasSelectionRange = newSelStart != newSelEnd
            val composingClearedExternally = candidatesStart == -1 && candidatesEnd == -1
            val cursorOutsideComposing = candidatesStart >= 0 &&
                candidatesEnd >= candidatesStart &&
                (newSelStart < candidatesStart || newSelStart > candidatesEnd)

            if (hasSelectionRange || composingClearedExternally || cursorOutsideComposing) {
                phoneticSession.clear()
                safeInputConnection.finishComposingText()
                keyboardView?.setComposingPreview(null, null)
            }
        }

        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onCommitText(text: String) {
        if (text.isEmpty()) return

        val banglaPhoneticActive = activeInputMode == InputMode.BANGLA_PHONETIC &&
            !currentPolicy.disableComposing &&
            !currentPolicy.forceEnglishAscii

        if (banglaPhoneticActive && text.length == 1 && KothaKeyPhoneticEngine.isPhoneticWordChar(text[0])) {
            // Special guard: ':' only participates in composing (e.g. du:kho -> দুঃখ) if already composing!
            if (text[0] == ':' && !phoneticSession.isComposing) {
                safeInputConnection.commitText(":", 1)
                return
            }
            val result = phoneticSession.append(text[0])
            expectingComposingSelectionCallback = true
            safeInputConnection.setComposingText(result.composedText, 1)
            keyboardView?.setComposingPreview(result.composedText, result.rawBuffer)
            return
        }

        // Any space, punctuation, digit, or non-phonetic symbol finishes composing cleanly first
        finishBanglaComposingIfActive()
        safeInputConnection.commitText(text, 1)

        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            (text == " " || text == "." || text == "!" || text == "?" || text == "\n") &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onBackspace() {
        if (phoneticSession.isComposing) {
            val result = phoneticSession.backspace()
            expectingComposingSelectionCallback = true
            if (result.isComposing) {
                safeInputConnection.setComposingText(result.composedText, 1)
                keyboardView?.setComposingPreview(result.composedText, result.rawBuffer)
            } else {
                // Raw buffer is now empty: clear composing span cleanly across Compose & EditText
                safeInputConnection.commitText("", 1)
                keyboardView?.setComposingPreview(null, null)
            }
            return
        }

        safeInputConnection.deleteBackward()
        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onEnter(actionType: EnterActionType) {
        finishBanglaComposingIfActive()
        safeInputConnection.performEnterAction(actionType)
    }

    override fun onMoveCursor(steps: Int) {
        finishBanglaComposingIfActive()
        safeInputConnection.moveCursorBy(steps)
    }

    override fun onLanguageToggleRequested() {
        if (currentPolicy.forceEnglishAscii || currentPolicy.disableComposing) {
            keyboardView?.setTemporaryStatusHint("English locked (Sensitive / Email / URI)")
            return
        }

        finishBanglaComposingIfActive()
        activeInputMode = if (activeInputMode == InputMode.BANGLA_PHONETIC) {
            InputMode.ENGLISH_QWERTY
        } else {
            InputMode.BANGLA_PHONETIC
        }
        preferredLanguageMode = activeInputMode
        keyboardView?.setInputMode(activeInputMode)

        if (activeInputMode == InputMode.ENGLISH_QWERTY && !currentPolicy.isSensitiveField) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    private fun finishBanglaComposingIfActive() {
        if (phoneticSession.isComposing) {
            phoneticSession.commit()
            safeInputConnection.finishComposingText()
            keyboardView?.setComposingPreview(null, null)
        }
    }

    private fun applyConfig(config: KeyboardConfig) {
        keyboardView?.applyConfig(config)
    }

    override fun onDestroy() {
        finishBanglaComposingIfActive()
        keyboardView?.cancelAllActiveInput()
        unregisterUserUnlockReceiver()
        serviceScope.cancel()
        keyboardView = null
        super.onDestroy()
    }
}
