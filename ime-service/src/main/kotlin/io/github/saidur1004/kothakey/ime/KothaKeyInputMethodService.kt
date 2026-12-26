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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * KothaKey core InputMethodService (Phase 1 Vertical Slice).
 *
 * Architectural safeguards:
 * - Zero-Internet offline operation.
 * - Direct Boot safe (UserManager.isUserUnlocked check + ACTION_USER_UNLOCKED hot attach).
 * - @Volatile config snapshot observed asynchronously so keystrokes never block on disk I/O.
 * - Android 16 mandatory Edge-to-Edge WindowInsetsCompat bottom gesture-bar safe padding.
 * - EditorSecurityGuard auto-incognito policy for password/OTP/sensitive fields.
 * - SafeInputConnection guarding Compose TextField & classic EditText editing.
 */
class KothaKeyInputMethodService : InputMethodService(), KothaKeyCanvasView.KeyboardActionListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesRepository: KeyboardPreferencesRepository
    private val safeInputConnection = SafeInputConnection { currentInputConnection }

    private var keyboardView: KothaKeyCanvasView? = null
    private var currentPolicy: EditorPolicy = EditorSecurityGuard.evaluate(null)
    private var isCollectingPreferences: Boolean = false
    private var userUnlockReceiver: BroadcastReceiver? = null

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
        applyConfig(preferencesRepository.currentSnapshot)

        val enterAction = EnterActionResolver.resolve(info)
        val shouldAutoCap = !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii &&
            safeInputConnection.shouldAutoCapitalizeSentence()

        keyboardView?.onEditorStarted(
            enterActionType = enterAction,
            sensitiveField = currentPolicy.isSensitiveField,
            shouldAutoCap = shouldAutoCap,
        )
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboardView?.cancelAllActiveInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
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

        if (!currentPolicy.isSensitiveField && !currentPolicy.forceEnglishAscii) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onCommitText(text: String) {
        safeInputConnection.commitText(text, 1)
        if (text == " " || text == "." || text == "!" || text == "?" || text == "\n") {
            if (!currentPolicy.isSensitiveField && !currentPolicy.forceEnglishAscii) {
                keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
            }
        }
    }

    override fun onBackspace() {
        safeInputConnection.deleteBackward()
        if (!currentPolicy.isSensitiveField && !currentPolicy.forceEnglishAscii) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onEnter(actionType: EnterActionType) {
        safeInputConnection.performEnterAction(actionType)
    }

    override fun onMoveCursor(steps: Int) {
        safeInputConnection.moveCursorBy(steps)
    }

    override fun onLanguageToggleRequested() {
        // Phase 2 will toggle Clean-Room Avro Bangla Phonetic here.
        keyboardView?.setTemporaryStatusHint("Bangla Phonetic Engine arrives in Phase 2")
    }

    private fun applyConfig(config: KeyboardConfig) {
        keyboardView?.applyConfig(config)
    }

    override fun onDestroy() {
        keyboardView?.cancelAllActiveInput()
        unregisterUserUnlockReceiver()
        serviceScope.cancel()
        keyboardView = null
        super.onDestroy()
    }
}
