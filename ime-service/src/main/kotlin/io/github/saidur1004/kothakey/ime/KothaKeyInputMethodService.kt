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
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * KothaKey core InputMethodService.
 *
 * Key architectural safeguards built into the skeleton:
 * - Zero-Internet offline operation.
 * - Direct Boot safe (checks UserManager.isUserUnlocked before touching DataStore/Room).
 * - @Volatile config snapshot observed asynchronously so keystrokes never block on disk I/O.
 * - Android 16 edge-to-edge WindowInsetsCompat bottom padding for gesture/3-button nav bars.
 * - EditorSecurityGuard auto-incognito policy for password/OTP/incognito fields.
 */
class KothaKeyInputMethodService : InputMethodService() {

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
        val view = KothaKeyCanvasView(this)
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
        applyConfig(preferencesRepository.currentSnapshot)

        val status = if (currentPolicy.isSensitiveField) {
            "KothaKey • Incognito (Sensitive Field)"
        } else {
            "KothaKey • Offline & Ready"
        }
        keyboardView?.setStatusLabel(status)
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
    }

    private fun applyConfig(config: KeyboardConfig) {
        keyboardView?.applyPalette(KothaKeyThemes.byId(config.themeId))
    }

    override fun onDestroy() {
        unregisterUserUnlockReceiver()
        serviceScope.cancel()
        keyboardView = null
        super.onDestroy()
    }
}
