package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
 * - Handles ActivityNotFoundException, SecurityException, empty/whitespace results, speech errors
 *   (network/offline, no match, audio, server/client), and hung-session timeouts cleanly.
 */
class VoiceBridgeActivity : Activity() {

    private var activeLocale: String = "bn-BD"
    private var targetPackage: String? = null
    private var targetFieldId: Int = 0
    private var targetInputType: Int = 0
    private var hasLaunchedSpeech: Boolean = false
    private var resultDelivered: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable {
        if (!resultDelivered && !isFinishing) {
            PendingVoiceCommitStore.stageStatus(
                PendingVoiceStatus(
                    reason = VoiceBridgeFailureReason.TIMEOUT,
                    locale = activeLocale,
                    createdAtMs = SystemClock.uptimeMillis(),
                )
            )
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activeLocale = intent.getStringExtra(EXTRA_LOCALE)?.takeIf { it.isNotBlank() } ?: "bn-BD"
        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        targetFieldId = intent.getIntExtra(EXTRA_TARGET_FIELD_ID, 0)
        targetInputType = intent.getIntExtra(EXTRA_TARGET_INPUT_TYPE, 0)
        hasLaunchedSpeech = savedInstanceState?.getBoolean(STATE_LAUNCHED, false) ?: false

        mainHandler.postDelayed(timeoutRunnable, SESSION_TIMEOUT_MS)

        if (hasLaunchedSpeech) {
            return
        }

        val speechIntent = buildSpeechIntent(activeLocale, packageName)
        hasLaunchedSpeech = true

        @Suppress("DEPRECATION")
        try {
            startActivityForResult(speechIntent, REQ_VOICE)
        } catch (_: ActivityNotFoundException) {
            stageFailureAndFinish(VoiceBridgeFailureReason.UNAVAILABLE)
        } catch (_: SecurityException) {
            stageFailureAndFinish(VoiceBridgeFailureReason.UNAVAILABLE)
        } catch (_: Throwable) {
            stageFailureAndFinish(VoiceBridgeFailureReason.UNAVAILABLE)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_LAUNCHED, hasLaunchedSpeech)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(timeoutRunnable)
        super.onDestroy()
    }

    @Deprecated("Required for lightweight Activity without AppCompat overhead")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_VOICE) return

        resultDelivered = true
        mainHandler.removeCallbacks(timeoutRunnable)

        when (resultCode) {
            RESULT_OK -> {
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
                } else {
                    PendingVoiceCommitStore.stageStatus(
                        PendingVoiceStatus(
                            reason = VoiceBridgeFailureReason.EMPTY_RESULT,
                            locale = activeLocale,
                            createdAtMs = SystemClock.uptimeMillis(),
                        )
                    )
                }
            }

            RecognizerIntent.RESULT_NETWORK_ERROR -> {
                PendingVoiceCommitStore.stageStatus(
                    PendingVoiceStatus(
                        reason = VoiceBridgeFailureReason.NETWORK_OR_OFFLINE_ERROR,
                        locale = activeLocale,
                        createdAtMs = SystemClock.uptimeMillis(),
                    )
                )
            }

            RecognizerIntent.RESULT_NO_MATCH -> {
                PendingVoiceCommitStore.stageStatus(
                    PendingVoiceStatus(
                        reason = VoiceBridgeFailureReason.NO_MATCH,
                        locale = activeLocale,
                        createdAtMs = SystemClock.uptimeMillis(),
                    )
                )
            }

            RecognizerIntent.RESULT_AUDIO_ERROR -> {
                PendingVoiceCommitStore.stageStatus(
                    PendingVoiceStatus(
                        reason = VoiceBridgeFailureReason.AUDIO_ERROR,
                        locale = activeLocale,
                        createdAtMs = SystemClock.uptimeMillis(),
                    )
                )
            }

            RESULT_CANCELED -> {
                PendingVoiceCommitStore.stageStatus(
                    PendingVoiceStatus(
                        reason = VoiceBridgeFailureReason.CANCELLED,
                        locale = activeLocale,
                        createdAtMs = SystemClock.uptimeMillis(),
                    )
                )
            }

            else -> {
                PendingVoiceCommitStore.stageStatus(
                    PendingVoiceStatus(
                        reason = VoiceBridgeFailureReason.UNAVAILABLE,
                        locale = activeLocale,
                        createdAtMs = SystemClock.uptimeMillis(),
                    )
                )
            }
        }
        finish()
    }

    private fun stageFailureAndFinish(reason: VoiceBridgeFailureReason) {
        resultDelivered = true
        mainHandler.removeCallbacks(timeoutRunnable)
        PendingVoiceCommitStore.stageStatus(
            PendingVoiceStatus(
                reason = reason,
                locale = activeLocale,
                createdAtMs = SystemClock.uptimeMillis(),
            )
        )
        finish()
    }

    companion object {
        const val REQ_VOICE = 4011
        const val SESSION_TIMEOUT_MS: Long = 45_000L
        private const val STATE_LAUNCHED = "kothakey_voice_launched"
        const val EXTRA_LOCALE = "kothakey_voice_locale"
        const val EXTRA_TARGET_PACKAGE = "kothakey_target_pkg"
        const val EXTRA_TARGET_FIELD_ID = "kothakey_target_field_id"
        const val EXTRA_TARGET_INPUT_TYPE = "kothakey_target_input_type"

        fun buildSpeechIntent(locale: String, callingPackage: String? = null): Intent {
            val safeLocale = locale.takeIf { it.isNotBlank() } ?: "bn-BD"
            val prompt = when {
                safeLocale.startsWith("bn", ignoreCase = true) -> "বাংলায় বলুন (KothaKey Voice)"
                else -> "Speak in English (KothaKey Voice)"
            }
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, safeLocale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, safeLocale)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                if (!callingPackage.isNullOrBlank()) {
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, callingPackage)
                }
            }
        }
    }
}
