package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognizerIntent

/**
 * Lightweight transparent bridge activity launching Android's system RecognizerIntent
 * with ZERO INTERNET and ZERO RECORD_AUDIO permissions in KothaKey.
 *
 * The system speech provider processes audio directly and returns text here, which is
 * staged safely in PendingVoiceCommitStore (20s TTL + target package/field verification).
 */
class VoiceBridgeActivity : Activity() {

    private var targetPackage: String? = null
    private var targetFieldId: Int = 0
    private var targetInputType: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val locale = intent.getStringExtra(EXTRA_LOCALE) ?: "bn-BD"
        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        targetFieldId = intent.getIntExtra(EXTRA_TARGET_FIELD_ID, 0)
        targetInputType = intent.getIntExtra(EXTRA_TARGET_INPUT_TYPE, 0)

        val prompt = when {
            locale.startsWith("bn", ignoreCase = true) -> "বাংলায় বলুন (KothaKey Voice)"
            else -> "Speak in English (KothaKey Voice)"
        }

        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }

        @Suppress("DEPRECATION")
        runCatching {
            startActivityForResult(speechIntent, REQ_VOICE)
        }.onFailure {
            finish()
        }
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
        private const val REQ_VOICE = 4011
        const val EXTRA_LOCALE = "kothakey_voice_locale"
        const val EXTRA_TARGET_PACKAGE = "kothakey_target_pkg"
        const val EXTRA_TARGET_FIELD_ID = "kothakey_target_field_id"
        const val EXTRA_TARGET_INPUT_TYPE = "kothakey_target_input_type"
    }
}
