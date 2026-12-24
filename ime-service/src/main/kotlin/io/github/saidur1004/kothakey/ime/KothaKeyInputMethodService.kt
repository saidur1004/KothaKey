package io.github.saidur1004.kothakey.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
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

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = KeyboardPreferencesRepository(applicationContext)

        if (DirectBootStorageHelper.isUserUnlocked(applicationContext)) {
            serviceScope.launch {
                preferencesRepository.configFlow.collect { config ->
                    applyConfig(config)
                }
            }
        }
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
        serviceScope.cancel()
        keyboardView = null
        super.onDestroy()
    }
}
