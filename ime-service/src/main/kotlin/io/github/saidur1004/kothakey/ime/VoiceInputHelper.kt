package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.speech.RecognizerIntent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager

/**
 * Dual-mode Zero-Permission Voice Input coordinator:
 * 1. Primary: Launches transparent [VoiceBridgeActivity] -> RecognizerIntent.ACTION_RECOGNIZE_SPEECH
 *    with locale bn-BD / bn-IN / en-US (requires <queries> in AndroidManifest.xml).
 * 2. Fallback: Switches to an enabled system Voice IME subtype (mode == "voice") via
 *    switchInputMethod (API 28+) / setInputMethod (API 26–27) with strict null-token safety.
 * 3. Safe failure: Never crashes if no speech engine exists; returns clear inline guidance.
 */
sealed interface VoiceLaunchResult {
    data class LaunchedBridge(val locale: String) : VoiceLaunchResult
    data object SwitchedToVoiceIme : VoiceLaunchResult
    data class Unavailable(val guidanceMessage: String) : VoiceLaunchResult
}

object VoiceInputHelper {

    fun isSpeechRecognizerAvailable(context: Context): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
    }

    fun findEnabledVoiceIme(imm: InputMethodManager): InputMethodInfo? {
        val enabledList = runCatching { imm.enabledInputMethodList }.getOrNull().orEmpty()
        return enabledList.firstOrNull { info ->
            val enabledSubtypes = runCatching {
                imm.getEnabledInputMethodSubtypeList(info, true)
            }.getOrNull().orEmpty()
            val hasEnabledVoiceSubtype = enabledSubtypes.any {
                it.mode.equals("voice", ignoreCase = true)
            }
            if (hasEnabledVoiceSubtype) {
                true
            } else {
                (0 until info.subtypeCount).any { idx ->
                    info.getSubtypeAt(idx).mode.equals("voice", ignoreCase = true)
                }
            }
        }
    }

    fun launchVoiceInput(
        service: InputMethodService,
        locale: String,
        editorInfo: EditorInfo?,
        continuousMode: Boolean = true,
        isDarkTheme: Boolean = true,
    ): VoiceLaunchResult {
        val safeLocale = locale.takeIf { it.isNotBlank() } ?: "bn-BD"

        // 1. Primary: Transparent VoiceBridgeActivity -> RecognizerIntent
        if (isSpeechRecognizerAvailable(service)) {
            val bridgeIntent = Intent(service, VoiceBridgeActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(VoiceBridgeActivity.EXTRA_LOCALE, safeLocale)
                putExtra(VoiceBridgeActivity.EXTRA_TARGET_PACKAGE, editorInfo?.packageName)
                putExtra(VoiceBridgeActivity.EXTRA_TARGET_FIELD_ID, editorInfo?.fieldId ?: 0)
                putExtra(VoiceBridgeActivity.EXTRA_TARGET_INPUT_TYPE, editorInfo?.inputType ?: 0)
                putExtra(VoiceBridgeActivity.EXTRA_CONTINUOUS_MODE, continuousMode)
                putExtra(VoiceBridgeActivity.EXTRA_DARK_THEME, isDarkTheme)
            }
            val started = runCatching { service.startActivity(bridgeIntent) }.isSuccess
            if (started) {
                return VoiceLaunchResult.LaunchedBridge(safeLocale)
            }
        }

        // 2. Fallback: Switch to enabled system Voice IME (mode == "voice")
        val imm = service.getSystemService(InputMethodManager::class.java)
        if (imm != null) {
            val voiceIme = findEnabledVoiceIme(imm)
            if (voiceIme != null) {
                val switched = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        service.switchInputMethod(voiceIme.id)
                        true
                    } else {
                        @Suppress("DEPRECATION")
                        val token = service.window?.window?.attributes?.token
                        if (token != null) {
                            @Suppress("DEPRECATION")
                            imm.setInputMethod(token, voiceIme.id)
                            true
                        } else {
                            false
                        }
                    }
                }.getOrDefault(false)
                if (switched) {
                    return VoiceLaunchResult.SwitchedToVoiceIme
                }
            }
        }

        // 3. Safe localized fallback guidance (zero crash)
        val guidance = if (safeLocale.startsWith("bn", ignoreCase = true)) {
            "ভয়েস সার্ভিস পাওয়া যায়নি — Settings-এ Google Speech চালু করুন"
        } else {
            "No system Voice Service found — enable Google Speech in Settings"
        }
        return VoiceLaunchResult.Unavailable(guidance)
    }
}
