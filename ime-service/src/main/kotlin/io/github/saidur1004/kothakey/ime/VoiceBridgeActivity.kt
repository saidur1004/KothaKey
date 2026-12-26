package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent

/**
 * Lightweight translucent bridge activity launching Android's system RecognizerIntent
 * with ZERO INTERNET and ZERO RECORD_AUDIO permissions in KothaKey.
 *
 * Hardening guarantees:
 * - Isolated task (`android:taskAffinity=""`, `excludeFromRecents="true"`, `noHistory="true"`)
 *   so launching from WhatsApp/Messenger NEVER pulls KothaKey Companion App to the foreground.
 * - Uses `launchMode="standard"` (never `singleTask`/`singleInstance` which break ActivityResult).
 * - Preserves `hasLaunchedSpeech` in `onSaveInstanceState` so rotation never double-launches speech.
 * - Explicitly catches `ActivityNotFoundException` & `SecurityException` without crashing.
 */
class VoiceBridgeActivity : Activity() {

    private var targetPackage: String? = null
    private var targetFieldId: Int = 0
    private var targetInputType: Int = 0
    private var hasLaunchedSpeech: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val locale = intent.getStringExtra(EXTRA_LOCALE) ?: "bn-BD"
        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        targetFieldId = intent.getIntExtra(EXTRA_TARGET_FIELD_ID, 0)
        targetInputType = intent.getIntExtra(EXTRA_TARGET_INPUT_TYPE, 0)
        hasLaunchedSpeech = savedInstanceState?.getBoolean(STATE_LAUNCHED, false) ?: false

        if (hasLaunchedSpeech) {
            return
        }

        val speechIntent = buildSpeechIntent(locale)
        hasLaunchedSpeech = true

        @Suppress("DEPRECATION")
        try {
            startActivityForResult(speechIntent, REQ_VOICE)
        } catch (_: ActivityNotFoundException) {
            finish()
        } catch (_: SecurityException) {
            finish()
        } catch (_: Throwable) {
            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_LAUNCHED, hasLaunchedSpeech)
    }

    @Deprecated("Required for lightweight Activity without AppCompat overhead")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK) {
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()?.trim()
            if (!transcript.isNullOrEmpty()) {
                PendingVoiceCommitStore.stage(
                    PendingVoiceCommit(
                        targetPackageName = targetPackage,
                        targetFieldId = targetFieldId,
                        targetInputType = targetInputType,
                        createdAtMs = SystemClock.uptimeMillis(),
                        text = transcript,
                    )
                )
            }
        }
        finish()
    }

    companion object {
        const val REQ_VOICE = 4011
        private const val STATE_LAUNCHED = "kothakey_voice_launched"
        const val EXTRA_LOCALE = "kothakey_voice_locale"
        const val EXTRA_TARGET_PACKAGE = "kothakey_target_pkg"
        const val EXTRA_TARGET_FIELD_ID = "kothakey_target_field_id"
        const val EXTRA_TARGET_INPUT_TYPE = "kothakey_target_input_type"

        fun buildSpeechIntent(locale: String): Intent {
            val prompt = when {
                locale.startsWith("bn", ignoreCase = true) -> "বাংলায় বলুন (KothaKey Voice)"
                else -> "Speak in English (KothaKey Voice)"
            }
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
        }
    }
}
