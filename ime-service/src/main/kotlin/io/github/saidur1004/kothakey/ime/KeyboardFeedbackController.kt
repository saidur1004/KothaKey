package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import io.github.saidur1004.kothakey.core.data.KeyboardConfig

/**
 * Zero-permission tactile & audio feedback controller.
 *
 * Uses View.performHapticFeedback and AudioManager.playSoundEffect so KothaKey
 * requires neither VIBRATE nor any other extra manifest permission.
 */
class KeyboardFeedbackController(context: Context) {

    private val audioManager: AudioManager? =
        context.getSystemService(AudioManager::class.java)

    fun onKeyPress(view: View, keyType: KeyType, config: KeyboardConfig) {
        if (config.hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (config.soundEnabled) {
            val effect = when (keyType) {
                KeyType.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
                KeyType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                KeyType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audioManager?.playSoundEffect(effect, -1f)
        }
    }

    fun onCursorScrubTick(view: View, config: KeyboardConfig) {
        if (config.hapticEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
        }
    }
}
