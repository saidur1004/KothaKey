package io.github.saidur1004.kothakey.ime

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Lightweight translucent bridge activity launching Android's system RecognizerIntent
 * with ZERO INTERNET and ZERO RECORD_AUDIO permissions in KothaKey.
 *
 * Upgraded for Long-Form Bangla & English Dictation:
 * - Passes generous silence tolerance (6s complete / 4.5s possible / 30s min listening)
 *   and requests 5 ranked results, selecting the longest/most complete non-blank match.
 * - Extended 3-minute per-segment timeout watchdog.
 * - When [EXTRA_CONTINUOUS_MODE] is true, shows a sleek pure-View bottom dictation dock
 *   after each spoken phrase so users can speak multi-paragraph Bangla + English text:
 *   switch locale mid-paragraph (`bn-BD` / `bn-IN` / `en-US`), `+ Speak More`, `Undo`,
 *   or `✓ Insert All` — never losing dictated text on a pause or hiccup!
 * - Single-shot mode (`EXTRA_CONTINUOUS_MODE = false`) stays 100% instant & backward compatible.
 */
class VoiceBridgeActivity : Activity() {

    private var activeLocale: String = "bn-BD"
    private var targetPackage: String? = null
    private var targetFieldId: Int = 0
    private var targetInputType: Int = 0
    private var continuousMode: Boolean = false
    private var isDarkTheme: Boolean = true
    private var hasLaunchedSpeech: Boolean = false
    private var waitingForSpeechResult: Boolean = false
    private var discardWarnedOnce: Boolean = false
    private var lastInlineNotice: String? = null
    private val accumulatedSegments = ArrayList<String>()

    private var dockCard: LinearLayout? = null
    private var transcriptTv: TextView? = null
    private var wordCountTv: TextView? = null
    private var noticeTv: TextView? = null
    private var localeButtons: List<Pair<String, TextView>> = emptyList()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable {
        if (waitingForSpeechResult && !isFinishing) {
            waitingForSpeechResult = false
            if (continuousMode && accumulatedSegments.isNotEmpty()) {
                lastInlineNotice = if (isBanglaLocale()) {
                    "টাইমআউট হয়েছে — আগের লেখা নিরাপদ আছে। আবার বলুন বা Insert করুন।"
                } else {
                    "Session timed out — earlier text is saved. Tap Speak More or Insert."
                }
                showContinuousDock()
            } else {
                stageFailureAndFinish(VoiceBridgeFailureReason.TIMEOUT)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activeLocale = savedInstanceState?.getString(STATE_LOCALE)
            ?: intent.getStringExtra(EXTRA_LOCALE)?.takeIf { it.isNotBlank() }
            ?: "bn-BD"
        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        targetFieldId = intent.getIntExtra(EXTRA_TARGET_FIELD_ID, 0)
        targetInputType = intent.getIntExtra(EXTRA_TARGET_INPUT_TYPE, 0)
        continuousMode = intent.getBooleanExtra(EXTRA_CONTINUOUS_MODE, false)
        isDarkTheme = intent.getBooleanExtra(EXTRA_DARK_THEME, true)
        hasLaunchedSpeech = savedInstanceState?.getBoolean(STATE_LAUNCHED, false) ?: false
        waitingForSpeechResult = savedInstanceState?.getBoolean(STATE_WAITING, false) ?: false
        savedInstanceState?.getStringArrayList(STATE_SEGMENTS)?.let {
            accumulatedSegments.clear()
            accumulatedSegments.addAll(it)
        }

        if (waitingForSpeechResult) {
            resetTimeoutWatchdog()
        }

        if (hasLaunchedSpeech) {
            if (continuousMode && !waitingForSpeechResult && accumulatedSegments.isNotEmpty()) {
                showContinuousDock()
            }
            return
        }

        hasLaunchedSpeech = true
        launchSpeechSegment()
    }

    private fun launchSpeechSegment() {
        discardWarnedOnce = false
        lastInlineNotice = null
        val speechIntent = buildSpeechIntent(activeLocale, packageName)
        waitingForSpeechResult = true
        resetTimeoutWatchdog()

        @Suppress("DEPRECATION")
        try {
            startActivityForResult(speechIntent, REQ_VOICE)
        } catch (_: ActivityNotFoundException) {
            handleLaunchFailure(VoiceBridgeFailureReason.UNAVAILABLE)
        } catch (_: SecurityException) {
            handleLaunchFailure(VoiceBridgeFailureReason.UNAVAILABLE)
        } catch (_: Throwable) {
            handleLaunchFailure(VoiceBridgeFailureReason.UNAVAILABLE)
        }
    }

    private fun handleLaunchFailure(reason: VoiceBridgeFailureReason) {
        waitingForSpeechResult = false
        mainHandler.removeCallbacks(timeoutRunnable)
        if (continuousMode && accumulatedSegments.isNotEmpty()) {
            lastInlineNotice = localizedFailureMessage(reason)
            showContinuousDock()
        } else {
            stageFailureAndFinish(reason)
        }
    }

    private fun resetTimeoutWatchdog() {
        mainHandler.removeCallbacks(timeoutRunnable)
        mainHandler.postDelayed(timeoutRunnable, SESSION_TIMEOUT_MS)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_LAUNCHED, hasLaunchedSpeech)
        outState.putBoolean(STATE_WAITING, waitingForSpeechResult)
        outState.putString(STATE_LOCALE, activeLocale)
        outState.putStringArrayList(STATE_SEGMENTS, accumulatedSegments)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(timeoutRunnable)
        super.onDestroy()
    }

    @Deprecated("Required for lightweight Activity without AppCompat overhead")
    override fun onBackPressed() {
        if (continuousMode && accumulatedSegments.isNotEmpty() && !discardWarnedOnce) {
            discardWarnedOnce = true
            lastInlineNotice = if (isBanglaLocale()) {
                "সংরক্ষণ করতে 'Insert All' চাপুন, অথবা বাদ দিতে আবার Back চাপুন।"
            } else {
                "Tap 'Insert All' to keep text, or press Back again to discard."
            }
            updateDockTexts()
            return
        }
        stageFailureAndFinish(VoiceBridgeFailureReason.CANCELLED)
    }

    @Deprecated("Required for lightweight Activity without AppCompat overhead")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_VOICE) return

        waitingForSpeechResult = false
        mainHandler.removeCallbacks(timeoutRunnable)

        when (resultCode) {
            RESULT_OK -> {
                val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val transcript = pickBestTranscript(matches)
                if (!transcript.isNullOrEmpty()) {
                    if (continuousMode) {
                        accumulatedSegments.add(transcript)
                        lastInlineNotice = null
                        discardWarnedOnce = false
                        showContinuousDock()
                        return
                    }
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
                    if (continuousMode && accumulatedSegments.isNotEmpty()) {
                        lastInlineNotice = localizedFailureMessage(VoiceBridgeFailureReason.EMPTY_RESULT)
                        showContinuousDock()
                        return
                    }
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
                if (handleContinuousRecoverableError(VoiceBridgeFailureReason.NETWORK_OR_OFFLINE_ERROR)) return
            }

            RecognizerIntent.RESULT_NO_MATCH -> {
                if (handleContinuousRecoverableError(VoiceBridgeFailureReason.NO_MATCH)) return
            }

            RecognizerIntent.RESULT_AUDIO_ERROR -> {
                if (handleContinuousRecoverableError(VoiceBridgeFailureReason.AUDIO_ERROR)) return
            }

            RESULT_CANCELED -> {
                if (handleContinuousRecoverableError(VoiceBridgeFailureReason.CANCELLED)) return
            }

            else -> {
                if (handleContinuousRecoverableError(VoiceBridgeFailureReason.UNAVAILABLE)) return
            }
        }
        finish()
    }

    private fun handleContinuousRecoverableError(reason: VoiceBridgeFailureReason): Boolean {
        if (continuousMode && accumulatedSegments.isNotEmpty()) {
            lastInlineNotice = localizedFailureMessage(reason)
            showContinuousDock()
            return true
        }
        PendingVoiceCommitStore.stageStatus(
            PendingVoiceStatus(
                reason = reason,
                locale = activeLocale,
                createdAtMs = SystemClock.uptimeMillis(),
            )
        )
        return false
    }

    private fun commitAllAndFinish() {
        val fullText = joinSegments(accumulatedSegments)
        if (fullText.isNotEmpty()) {
            PendingVoiceCommitStore.stage(
                PendingVoiceCommit(
                    targetPackageName = targetPackage,
                    targetFieldId = targetFieldId,
                    targetInputType = targetInputType,
                    createdAtMs = SystemClock.uptimeMillis(),
                    text = fullText,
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
        finish()
    }

    private fun showContinuousDock() {
        if (dockCard == null) {
            buildContinuousDockUi()
        }
        updateDockTexts()
        updateLocaleButtonStyles()
    }

    private fun buildContinuousDockUi() {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val bgCard = if (isDarkTheme) 0xFF182233.toInt() else 0xFFFCFDFF.toInt()
        val bgWell = if (isDarkTheme) 0xFF111827.toInt() else 0xFFF1F5F9.toInt()
        val borderColor = if (isDarkTheme) 0xFF2E3D55.toInt() else 0xFFCFD8E6.toInt()
        val textPrimary = if (isDarkTheme) 0xFFF1F5F9.toInt() else 0xFF101828.toInt()
        val textSecondary = if (isDarkTheme) 0xFF94A3B8.toInt() else 0xFF475467.toInt()
        val accentBg = if (isDarkTheme) 0xFF60A5FA.toInt() else 0xFF2563EB.toInt()
        val accentFg = if (isDarkTheme) 0xFF0A1628.toInt() else 0xFFFFFFFF.toInt()
        val dangerBg = if (isDarkTheme) 0xFF3A1D24.toInt() else 0xFFFEE2E2.toInt()
        val dangerFg = if (isDarkTheme) 0xFFFCA5A5.toInt() else 0xFFB91C1C.toInt()

        val root = FrameLayout(this).apply {
            setBackgroundColor(0x66000000)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(16))
            background = GradientDrawable().apply {
                setColor(bgCard)
                cornerRadius = 20f * density
                setStroke(dp(1).coerceAtLeast(1), borderColor)
            }
        }
        dockCard = card

        // Header Row
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = if (isBanglaLocale()) "লম্বা ভয়েস টাইপিং" else "Long Voice Dictation"
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val wc = TextView(this).apply {
            setTextColor(accentBg)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = GradientDrawable().apply {
                setColor(bgWell)
                cornerRadius = 99f * density
            }
        }
        wordCountTv = wc
        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(dangerFg)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(dangerBg)
                cornerRadius = 10f * density
            }
            setOnClickListener { stageFailureAndFinish(VoiceBridgeFailureReason.CANCELLED) }
        }
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(wc, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(8)
        })
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(34), dp(34)))
        card.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(10)
        })

        // Locale Switch Row (allows mixed Bangla + English in a single long paragraph!)
        val localeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val locales = listOf("bn-BD" to "বাংলা (BD)", "bn-IN" to "বাংলা (IN)", "en-US" to "English")
        val builtButtons = ArrayList<Pair<String, TextView>>()
        locales.forEachIndexed { idx, (code, label) ->
            val btn = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(6), dp(7), dp(6), dp(7))
                setOnClickListener {
                    activeLocale = code
                    updateLocaleButtonStyles()
                }
            }
            builtButtons += code to btn
            localeRow.addView(
                btn,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) marginStart = dp(6)
                },
            )
        }
        localeButtons = builtButtons
        card.addView(localeRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(10)
        })

        // Scrollable Full Transcript Preview
        val scroll = ScrollView(this).apply {
            background = GradientDrawable().apply {
                setColor(bgWell)
                cornerRadius = 12f * density
                setStroke(dp(1).coerceAtLeast(1), borderColor)
            }
        }
        val tv = TextView(this).apply {
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setLineSpacing(4f, 1.15f)
        }
        transcriptTv = tv
        scroll.addView(tv, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(136)).apply {
            bottomMargin = dp(8)
        })

        // Optional inline notice
        val notice = TextView(this).apply {
            setTextColor(if (isDarkTheme) 0xFFFBBF24.toInt() else 0xFFB45309.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        noticeTv = notice
        card.addView(notice)

        // Action Row: Undo | + Speak More | ✓ Insert All
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val undoBtn = TextView(this).apply {
            text = if (isBanglaLocale()) "বাদ দিন" else "Undo"
            gravity = Gravity.CENTER
            setTextColor(textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(11), dp(8), dp(11))
            background = GradientDrawable().apply {
                setColor(bgWell)
                cornerRadius = 12f * density
                setStroke(dp(1).coerceAtLeast(1), borderColor)
            }
            setOnClickListener {
                if (accumulatedSegments.isNotEmpty()) {
                    accumulatedSegments.removeAt(accumulatedSegments.lastIndex)
                }
                if (accumulatedSegments.isEmpty()) {
                    stageFailureAndFinish(VoiceBridgeFailureReason.CANCELLED)
                } else {
                    lastInlineNotice = null
                    updateDockTexts()
                }
            }
        }
        val continueBtn = TextView(this).apply {
            text = if (isBanglaLocale()) "+ আরও বলুন" else "+ Speak More"
            gravity = Gravity.CENTER
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(11), dp(8), dp(11))
            background = GradientDrawable().apply {
                setColor(bgWell)
                cornerRadius = 12f * density
                setStroke(dp(1).coerceAtLeast(1), accentBg)
            }
            setOnClickListener { launchSpeechSegment() }
        }
        val insertBtn = TextView(this).apply {
            text = if (isBanglaLocale()) "✓ বসান" else "✓ Insert All"
            gravity = Gravity.CENTER
            setTextColor(accentFg)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(11), dp(10), dp(11))
            background = GradientDrawable().apply {
                setColor(accentBg)
                cornerRadius = 12f * density
            }
            setOnClickListener { commitAllAndFinish() }
        }

        actions.addView(undoBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f))
        actions.addView(continueBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f).apply {
            marginStart = dp(8)
        })
        actions.addView(insertBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f).apply {
            marginStart = dp(8)
        })
        card.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM,
        ).apply {
            setMargins(dp(12), dp(12), dp(12), dp(28))
        }
        root.addView(card, lp)
        setContentView(root)
    }

    private fun updateDockTexts() {
        val full = joinSegments(accumulatedSegments)
        transcriptTv?.text = full
        val words = if (full.isBlank()) 0 else full.split(Regex("\\s+")).size
        wordCountTv?.text = if (isBanglaLocale()) "$words শব্দ" else "$words words"
        val note = lastInlineNotice
        noticeTv?.apply {
            text = note.orEmpty()
            visibility = if (note.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private fun updateLocaleButtonStyles() {
        val density = resources.displayMetrics.density
        val bgWell = if (isDarkTheme) 0xFF111827.toInt() else 0xFFF1F5F9.toInt()
        val borderColor = if (isDarkTheme) 0xFF2E3D55.toInt() else 0xFFCFD8E6.toInt()
        val textPrimary = if (isDarkTheme) 0xFFF1F5F9.toInt() else 0xFF101828.toInt()
        val accentBg = if (isDarkTheme) 0xFF253C63.toInt() else 0xFFDBEAFE.toInt()
        val accentStroke = if (isDarkTheme) 0xFF60A5FA.toInt() else 0xFF2563EB.toInt()
        val accentText = if (isDarkTheme) 0xFF93C5FD.toInt() else 0xFF1D4ED8.toInt()

        localeButtons.forEach { (code, tv) ->
            val selected = code == activeLocale
            tv.setTextColor(if (selected) accentText else textPrimary)
            tv.background = GradientDrawable().apply {
                setColor(if (selected) accentBg else bgWell)
                cornerRadius = 10f * density
                setStroke((1f * density).toInt().coerceAtLeast(1), if (selected) accentStroke else borderColor)
            }
        }
    }

    private fun isBanglaLocale(): Boolean = activeLocale.startsWith("bn", ignoreCase = true)

    private fun localizedFailureMessage(reason: VoiceBridgeFailureReason): String = when (reason) {
        VoiceBridgeFailureReason.NO_MATCH,
        VoiceBridgeFailureReason.EMPTY_RESULT -> if (isBanglaLocale()) {
            "শেষ অংশ শোনা যায়নি — '+ আরও বলুন' চাপুন অথবা 'বসান'।"
        } else {
            "Last phrase wasn't caught — tap Speak More or Insert All."
        }
        VoiceBridgeFailureReason.NETWORK_OR_OFFLINE_ERROR -> if (isBanglaLocale()) {
            "অফলাইন স্পিচ প্যাক বা ইন্টারনেট প্রয়োজন — আগের লেখা সংরক্ষিত।"
        } else {
            "Speech pack or network needed — earlier text is saved."
        }
        VoiceBridgeFailureReason.AUDIO_ERROR -> if (isBanglaLocale()) {
            "মাইক্রোফোন ত্রুটি — আগের লেখা সংরক্ষিত আছে।"
        } else {
            "Audio error — earlier text is saved."
        }
        VoiceBridgeFailureReason.TIMEOUT -> if (isBanglaLocale()) {
            "টাইমআউট হয়েছে — আগের লেখা সংরক্ষিত আছে।"
        } else {
            "Timed out — earlier text is saved."
        }
        else -> if (isBanglaLocale()) {
            "আবার চেষ্টা করুন — আগের লেখা সংরক্ষিত আছে।"
        } else {
            "Try again — earlier text is saved."
        }
    }

    private fun stageFailureAndFinish(reason: VoiceBridgeFailureReason) {
        waitingForSpeechResult = false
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
        const val SESSION_TIMEOUT_MS: Long = 180_000L
        const val MIN_SPEECH_LENGTH_MS: Long = 30_000L
        const val COMPLETE_SILENCE_MS: Long = 6_000L
        const val POSSIBLE_SILENCE_MS: Long = 4_500L

        private const val STATE_LAUNCHED = "kothakey_voice_launched"
        private const val STATE_WAITING = "kothakey_voice_waiting"
        private const val STATE_LOCALE = "kothakey_voice_cur_locale"
        private const val STATE_SEGMENTS = "kothakey_voice_segments"

        const val EXTRA_LOCALE = "kothakey_voice_locale"
        const val EXTRA_TARGET_PACKAGE = "kothakey_target_pkg"
        const val EXTRA_TARGET_FIELD_ID = "kothakey_target_field_id"
        const val EXTRA_TARGET_INPUT_TYPE = "kothakey_target_input_type"
        const val EXTRA_CONTINUOUS_MODE = "kothakey_voice_continuous"
        const val EXTRA_DARK_THEME = "kothakey_voice_dark_theme"

        fun pickBestTranscript(matches: List<String>?): String? {
            if (matches.isNullOrEmpty()) return null
            val cleaned = matches.mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            if (cleaned.isEmpty()) return null
            // Prefer the most complete non-empty phrase without dropping accurate top hits
            return cleaned.maxByOrNull { it.length }
        }

        fun joinSegments(segments: List<String>): String =
            segments.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")

        fun buildSpeechIntent(locale: String, callingPackage: String? = null): Intent {
            val safeLocale = locale.takeIf { it.isNotBlank() } ?: "bn-BD"
            val prompt = when {
                safeLocale.startsWith("bn", ignoreCase = true) -> "বাংলায় বলুন — থেমে থেমে লম্বা কথা বলা যাবে"
                else -> "Speak in English — long pauses supported"
            }
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, safeLocale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, safeLocale)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, MIN_SPEECH_LENGTH_MS)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, COMPLETE_SILENCE_MS)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, POSSIBLE_SILENCE_MS)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                if (!callingPackage.isNullOrBlank()) {
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, callingPackage)
                }
            }
        }
    }
}
