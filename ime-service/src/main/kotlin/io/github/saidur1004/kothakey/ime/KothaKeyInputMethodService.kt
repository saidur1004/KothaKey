package io.github.saidur1004.kothakey.ime

import android.content.BroadcastReceiver
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.saidur1004.kothakey.core.data.ClipboardRepository
import io.github.saidur1004.kothakey.core.data.DirectBootStorageHelper
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.core.data.PerAppLanguageRepository
import io.github.saidur1004.kothakey.core.data.PersonalDictionaryRepository
import io.github.saidur1004.kothakey.core.data.RecentEmojiRepository
import io.github.saidur1004.kothakey.core.data.SnippetRepository
import io.github.saidur1004.kothakey.core.data.db.ClipboardClipEntity
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.phonetic.KothaKeyPhoneticEngine
import io.github.saidur1004.kothakey.engine.suggestions.KothaKeySuggestionEngine
import io.github.saidur1004.kothakey.engine.suggestions.LocalDateSnapshot
import io.github.saidur1004.kothakey.engine.suggestions.SmartTokenGuard
import io.github.saidur1004.kothakey.engine.suggestions.SuggestionItem
import io.github.saidur1004.kothakey.engine.suggestions.SuggestionKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/**
 * KothaKey core InputMethodService (Phase 4: Fixed-Height Utility Panels, OTP-Safe Clipboard,
 * Quick Snippets, Offline Emoji Picker, Visual Juktakkhor, Dual-Mode Zero-Permission Voice Bridge).
 */
open class KothaKeyInputMethodService :
    InputMethodService(),
    KothaKeyCanvasView.KeyboardActionListener,
    KothaKeyImeHostView.PanelCallbacks {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var preferencesRepository: KeyboardPreferencesRepository
    private lateinit var personalDictionaryRepository: PersonalDictionaryRepository
    private lateinit var clipboardRepository: ClipboardRepository
    private lateinit var snippetRepository: SnippetRepository
    private lateinit var recentEmojiRepository: RecentEmojiRepository
    private lateinit var perAppLanguageRepository: PerAppLanguageRepository

    private val suggestionEngine = KothaKeySuggestionEngine()
    private val safeInputConnection = SafeInputConnection { currentInputConnection }
    private val panelStateMachine = ImePanelStateMachine()

    private var hostView: KothaKeyImeHostView? = null
    private val keyboardView: KothaKeyCanvasView? get() = hostView?.canvasView

    private var currentPolicy: EditorPolicy = EditorSecurityGuard.evaluate(null)
    private var preferredLanguageMode: InputMode = InputMode.BANGLA_PHONETIC
    private var activeInputMode: InputMode = InputMode.BANGLA_PHONETIC

    private val rawWordBuffer = StringBuilder()
    private var lastDisplayedComposing: String = ""
    private var lastCommittedWord: String = ""
    private var lastCommittedWasEnglishOrUrl: Boolean = false
    private var lastAutoInsertedSpace: Boolean = false
    private var lastSpaceTapEpochMs: Long = 0L
    private var canDoubleSpaceConvert: Boolean = false
    private val undoTracker = UndoStateTracker(ttlMs = 9_000L)

    private var isCollectingStores: Boolean = false
    private var userUnlockReceiver: BroadcastReceiver? = null
    private var clipboardManager: ClipboardManager? = null
    private var clipboardListenerRegistered: Boolean = false
    private var expectingComposingSelectionCallback: Boolean = false
    private var backInvokedCallback: Any? = null
    private var backCallbackRegistered: Boolean = false
    private var selectionModeActive: Boolean = false

    private val clearStatusHintRunnable = Runnable {
        keyboardView?.setTemporaryStatusHint(null)
    }

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        handlePrimaryClipChanged()
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = KeyboardPreferencesRepository(applicationContext)
        personalDictionaryRepository = PersonalDictionaryRepository(applicationContext)
        clipboardRepository = ClipboardRepository(applicationContext)
        snippetRepository = SnippetRepository(applicationContext)
        recentEmojiRepository = RecentEmojiRepository(applicationContext)
        perAppLanguageRepository = PerAppLanguageRepository(applicationContext)

        // Optional binary lexicon drop-in loader (runs asynchronously, zero startup block)
        serviceScope.launch(Dispatchers.IO) {
            runCatching {
                assets.open(BINARY_LEXICON_ASSET_NAME).use { it.readBytes() }
            }.onSuccess { bytes ->
                suggestionEngine.loadBinaryLexicon(bytes)
            }
        }

        if (DirectBootStorageHelper.isUserUnlocked(applicationContext)) {
            startCollectingStores()
        } else {
            registerUserUnlockReceiver()
        }
    }

    private fun startCollectingStores() {
        if (isCollectingStores) return
        isCollectingStores = true

        serviceScope.launch {
            preferencesRepository.configFlow.collect { config ->
                applyConfig(config)
            }
        }
        serviceScope.launch(Dispatchers.IO) {
            personalDictionaryRepository.observeLearnedWords().collect {
                suggestionEngine.seedPersonalMemory(personalDictionaryRepository.currentBoostSnapshot)
            }
        }
        serviceScope.launch {
            clipboardRepository.observeClips().collect { clips ->
                hostView?.updateClipboardData(clips)
            }
        }
        serviceScope.launch {
            snippetRepository.observeSnippets().collect { snippets ->
                hostView?.updateSnippetsData(snippets)
            }
        }
        serviceScope.launch {
            recentEmojiRepository.observeRecent().collect { recent ->
                hostView?.updateRecentEmojis(recent)
            }
        }
        serviceScope.launch(Dispatchers.IO) {
            perAppLanguageRepository.observeMap().collect {}
        }

        registerClipboardListenerSafely()
    }

    private fun registerClipboardListenerSafely() {
        if (clipboardListenerRegistered) return
        if (!DirectBootStorageHelper.isUserUnlocked(applicationContext)) return
        runCatching {
            val cm = getSystemService(ClipboardManager::class.java) ?: return
            clipboardManager = cm
            cm.addPrimaryClipChangedListener(primaryClipListener)
            clipboardListenerRegistered = true
        }
    }

    private fun unregisterClipboardListenerSafely() {
        if (!clipboardListenerRegistered) return
        runCatching {
            clipboardManager?.removePrimaryClipChangedListener(primaryClipListener)
        }
        clipboardListenerRegistered = false
        clipboardManager = null
    }

    private fun handlePrimaryClipChanged() {
        val config = preferencesRepository.currentSnapshot
        if (!config.clipboardHistoryEnabled) return
        if (currentPolicy.isSensitiveField || currentPolicy.disableClipboardHistory) return
        if (!DirectBootStorageHelper.isUserUnlocked(applicationContext)) return

        val clip = runCatching { clipboardManager?.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return

        val description = clip.description
        val isMarkedSensitive = isClipDescriptionSensitive(description)
        if (isMarkedSensitive) return

        val text = runCatching { clip.getItemAt(0)?.coerceToText(applicationContext) }.getOrNull()
        if (text.isNullOrBlank()) return

        serviceScope.launch(Dispatchers.IO) {
            clipboardRepository.saveClip(
                rawText = text,
                isSystemMarkedSensitive = false,
                otpHeuristicEnabled = config.clipboardOtpHeuristicSkip,
                autoExpireHours = config.clipboardAutoExpireHours,
                nowEpochMs = System.currentTimeMillis(),
            )
        }
    }

    private fun isClipDescriptionSensitive(description: ClipDescription?): Boolean {
        val extras = description?.extras ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) return true
        }
        return extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
    }

    private fun registerUserUnlockReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_UNLOCKED) {
                    unregisterUserUnlockReceiver()
                    startCollectingStores()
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
        val host = KothaKeyImeHostView(this, this, this)
        hostView = host
        applyConfig(preferencesRepository.currentSnapshot)
        host.updateClipboardData(clipboardRepository.currentClipsSnapshot)
        host.updateSnippetsData(snippetRepository.currentSnippetsSnapshot)
        host.updateRecentEmojis(recentEmojiRepository.currentRecentSnapshot)

        ViewCompat.setOnApplyWindowInsetsListener(host) { v, windowInsets ->
            applyHostWindowInsets(host, windowInsets)
            windowInsets
        }
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                ViewCompat.getRootWindowInsets(v)?.let { applyHostWindowInsets(host, it) }
                ViewCompat.requestApplyInsets(v)
                v.post {
                    if (v.isAttachedToWindow) {
                        ViewCompat.getRootWindowInsets(v)?.let { applyHostWindowInsets(host, it) }
                    }
                }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        return host
    }

    private fun applyHostWindowInsets(host: KothaKeyImeHostView, windowInsets: WindowInsetsCompat) {
        val visible = windowInsets.getInsets(
            WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val ignoringVisNav = windowInsets.getInsetsIgnoringVisibility(
            WindowInsetsCompat.Type.navigationBars()
        )
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val density = resources.displayMetrics.density

        // Measure how much vertical space (if any) the OS already reserved below our IME window
        // so Samsung One UI / Android 13–14 devices NEVER get a doubled blank chin above the `v` bar.
        var reservedBelowPx = 0
        var windowMeasuredAtBottom = false
        if (host.height > 0 && host.isAttachedToWindow) {
            val screenHeight = computeScreenHeightPx()
            if (screenHeight > 0) {
                val loc = IntArray(2)
                host.getLocationOnScreen(loc)
                val hostBottom = loc[1] + host.height
                reservedBelowPx = (screenHeight - hostBottom).coerceAtLeast(0)
                // Edge-to-edge overlap is true if host reaches within 2px of screen bottom
                windowMeasuredAtBottom = reservedBelowPx <= (2f * density).toInt()
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Before first layout on API 35+, IME windows default to edge-to-edge
            windowMeasuredAtBottom = true
        }

        val bottomPadding = ImeInsetsCalculator.computeBottomPaddingPx(
            sdkInt = Build.VERSION.SDK_INT,
            isLandscape = isLandscape,
            density = density,
            visibleNavBottomPx = visible.bottom,
            ignoringVisNavBottomPx = ignoringVisNav.bottom,
            reservedBelowWindowPx = reservedBelowPx,
            isWindowMeasuredAtScreenBottom = windowMeasuredAtBottom,
        )
        host.setInsetsPadding(visible.left, visible.right, bottomPadding)
    }

    private fun computeScreenHeightPx(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                getSystemService(android.view.WindowManager::class.java)?.currentWindowMetrics?.bounds?.height() ?: 0
            }.getOrDefault(0)
        } else {
            @Suppress("DEPRECATION")
            resources.displayMetrics.heightPixels
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        // Critical Bug #1 Fix (WhatsApp Send): ALWAYS clear stale composing buffers whenever
        // the host restarts or starts input — NEVER re-inject old rawWordBuffer text!
        if (ComposingSyncGuard.shouldClearBufferOnInputRestart()) {
            resetWordState()
            expectingComposingSelectionCallback = false
            keyboardView?.setComposingPreview(null, null)
            keyboardView?.setSuggestions(emptyList())
        }
        currentPolicy = EditorSecurityGuard.evaluate(attribute)
        safeInputConnection.resetTracking()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentPolicy = EditorSecurityGuard.evaluate(info)
        safeInputConnection.resetTracking()
        panelStateMachine.resetToKeyboard()
        selectionModeActive = false
        hostView?.setSelectionModeActive(false)
        hostView?.setSensitiveField(currentPolicy.isIncognitoField)
        showPanelWithBackSync(ImePanel.KEYBOARD)
        resetWordState()
        expectingComposingSelectionCallback = false

        val config = preferencesRepository.currentSnapshot
        applyConfig(config)
        hostView?.let { h ->
            ViewCompat.getRootWindowInsets(h)?.let { applyHostWindowInsets(h, it) }
            ViewCompat.requestApplyInsets(h)
        }

        activeInputMode = if (currentPolicy.forceEnglishAscii || currentPolicy.disableComposing) {
            InputMode.ENGLISH_QWERTY
        } else if (config.perAppLanguageMemory && !currentPolicy.isIncognitoField) {
            when (perAppLanguageRepository.getRememberedLanguage(info?.packageName)) {
                PerAppLanguageRepository.LANG_EN -> InputMode.ENGLISH_QWERTY
                PerAppLanguageRepository.LANG_BN -> InputMode.BANGLA_PHONETIC
                else -> preferredLanguageMode
            }
        } else {
            preferredLanguageMode
        }

        val enterAction = EnterActionResolver.resolve(info)
        val shouldAutoCap = activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isPasswordField &&
            !currentPolicy.forceEnglishAscii &&
            safeInputConnection.shouldAutoCapitalizeSentence()

        keyboardView?.onEditorStarted(
            mode = activeInputMode,
            enterActionType = enterAction,
            passwordField = currentPolicy.isPasswordField,
            incognitoField = currentPolicy.isIncognitoField,
            shouldAutoCap = shouldAutoCap,
        )

        if (currentPolicy.isIncognitoField && !currentPolicy.isPasswordField) {
            showTemporaryStatusHint("Incognito • Learning Off")
        }

        // Sync any text copied while KothaKey was closed (strictly respecting OTP & Incognito guards)
        handlePrimaryClipChanged()

        // Resolve any staged VoiceBridge transcript safely (60s TTL + target field check + password block)
        resolvePendingVoiceCommit(info)
    }

    private fun resolvePendingVoiceCommit(info: EditorInfo?) {
        val nowMs = SystemClock.uptimeMillis()
        when (
            val resolution = PendingVoiceCommitStore.resolveForField(
                packageName = info?.packageName,
                fieldId = info?.fieldId ?: 0,
                inputType = info?.inputType ?: 0,
                isSensitiveField = currentPolicy.isSensitiveField,
                nowMs = nowMs,
            )
        ) {
            VoiceCommitResolution.None -> {
                val status = PendingVoiceCommitStore.consumeStatus(nowMs)
                if (status != null) {
                    val isBn = status.locale.startsWith("bn", ignoreCase = true) ||
                        activeInputMode == InputMode.BANGLA_PHONETIC
                    val hint = when (status.reason) {
                        VoiceBridgeFailureReason.NO_MATCH,
                        VoiceBridgeFailureReason.EMPTY_RESULT -> if (isBn) {
                            "ভয়েস ম্যাচ হয়নি — আবার চেষ্টা করুন"
                        } else {
                            "No speech recognized — try again"
                        }
                        VoiceBridgeFailureReason.NETWORK_OR_OFFLINE_ERROR -> if (isBn) {
                            "অফলাইন ভয়েস প্যাক বা নেটওয়ার্ক প্রয়োজন"
                        } else {
                            "Offline voice pack or network needed in System Speech"
                        }
                        VoiceBridgeFailureReason.AUDIO_ERROR -> if (isBn) {
                            "মাইক্রোফোন অডিও ত্রুটি — আবার চেষ্টা করুন"
                        } else {
                            "System speech audio error — try again"
                        }
                        VoiceBridgeFailureReason.TIMEOUT -> if (isBn) {
                            "ভয়েস সেশন টাইমআউট হয়েছে"
                        } else {
                            "Voice session timed out"
                        }
                        VoiceBridgeFailureReason.UNAVAILABLE -> if (isBn) {
                            "সিস্টেম ভয়েস সার্ভিস পাওয়া যায়নি"
                        } else {
                            "System speech service unavailable"
                        }
                        VoiceBridgeFailureReason.CANCELLED -> if (isBn) {
                            "ভয়েস ইনপুট বাতিল"
                        } else {
                            "Voice input cancelled"
                        }
                    }
                    showTemporaryStatusHint(hint)
                }
            }
            VoiceCommitResolution.BlockedSensitive -> {
                showTemporaryStatusHint("Voice paste blocked in Password/Sensitive field")
            }
            is VoiceCommitResolution.AutoInsert -> {
                val beforeChar = safeInputConnection.getTextBeforeCursor(1)
                val needsLeadingSpace = !beforeChar.isNullOrEmpty() && !beforeChar[0].isWhitespace()
                val payload = (if (needsLeadingSpace) " " else "") + "${resolution.text} "
                undoTracker.recordUndo(
                    insertedLength = payload.length,
                    restoreText = "",
                    nowMs = nowMs,
                    selfEditCallbacks = 1,
                )
                safeInputConnection.commitText(payload, 1)
                lastCommittedWord = resolution.text
                showIdleStripWithUndoAndBigrams()
                showTemporaryStatusHint("🎤 Voice text inserted")
            }
            is VoiceCommitResolution.ShowPasteChip -> {
                val preview = if (resolution.text.length > 26) {
                    resolution.text.take(25) + "…"
                } else {
                    resolution.text
                }
                keyboardView?.setSuggestions(
                    listOf(
                        SuggestionItem(
                            text = preview,
                            score = 10_000,
                            kind = SuggestionKind.VOICE_PASTE,
                        )
                    )
                )
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hostView?.let { h ->
            h.applyConfig(preferencesRepository.currentSnapshot)
            ViewCompat.getRootWindowInsets(h)?.let { applyHostWindowInsets(h, it) }
            ViewCompat.requestApplyInsets(h)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && panelStateMachine.activePanel != ImePanel.KEYBOARD) {
            event?.startTracking()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && panelStateMachine.onBackPressed()) {
            showPanelWithBackSync(ImePanel.KEYBOARD)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun showPanelWithBackSync(panel: ImePanel) {
        hostView?.showPanel(panel)
        syncPredictiveBackCallback(panel != ImePanel.KEYBOARD)
    }

    private fun syncPredictiveBackCallback(activeSubPanel: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val dispatcher = window?.window?.onBackInvokedDispatcher ?: return
        if (activeSubPanel) {
            if (!backCallbackRegistered) {
                val cb = OnBackInvokedCallback {
                    if (panelStateMachine.onBackPressed()) {
                        showPanelWithBackSync(ImePanel.KEYBOARD)
                    }
                }
                backInvokedCallback = cb
                runCatching {
                    dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
                    backCallbackRegistered = true
                }
            }
        } else if (backCallbackRegistered) {
            val cb = backInvokedCallback as? OnBackInvokedCallback
            if (cb != null) {
                runCatching { dispatcher.unregisterOnBackInvokedCallback(cb) }
            }
            backCallbackRegistered = false
            backInvokedCallback = null
        }
    }

    override fun onFinishInput() {
        // Clear internal composing buffers cleanly whenever host detaches or ends an input
        // session (e.g. RecyclerView chat switch, WebView blur, Compose recomposition)
        // WITHOUT re-writing or calling setComposingText on the detached editor.
        resetWordState()
        expectingComposingSelectionCallback = false
        keyboardView?.setComposingPreview(null, null)
        keyboardView?.setSuggestions(emptyList())
        safeInputConnection.resetTracking()
        super.onFinishInput()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        keyboardView?.cancelAllActiveInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        keyboardView?.cancelAllActiveInput()
        super.onWindowHidden()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        keyboardView?.releaseAudio()
        hostView?.trimMemory()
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

        val nowMs = SystemClock.uptimeMillis()
        val cursorChanged = newSelStart != oldSelStart || newSelEnd != oldSelEnd
        if (undoTracker.onSelectionUpdated(nowMs, cursorMovedExternally = cursorChanged) && rawWordBuffer.isEmpty()) {
            showIdleStripWithUndoAndBigrams()
        }

        val textBeforeSample = if (rawWordBuffer.isNotEmpty()) {
            safeInputConnection.getTextBeforeCursor(4)
        } else {
            null
        }
        val shouldResetComposing = ComposingSyncGuard.shouldInvalidateComposing(
            hasBufferedRaw = rawWordBuffer.isNotEmpty(),
            newSelStart = newSelStart,
            newSelEnd = newSelEnd,
            candidatesStart = candidatesStart,
            candidatesEnd = candidatesEnd,
            textBeforeCursorSample = textBeforeSample,
            expectingOwnUpdate = expectingComposingSelectionCallback,
        )
        expectingComposingSelectionCallback = false

        if (shouldResetComposing) {
            rawWordBuffer.setLength(0)
            lastDisplayedComposing = ""
            // Only finishComposingText if host still holds an active composing span;
            // NEVER touch an already-cleared host box (e.g. WhatsApp after Send)!
            if (candidatesStart != -1 || candidatesEnd != -1) {
                safeInputConnection.finishComposingText()
            }
            keyboardView?.setComposingPreview(null, null)
            keyboardView?.setSuggestions(emptyList())
        }

        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isPasswordField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    // --- Toolbar & Panel Actions ---

    override fun onToolbarAction(action: ToolbarAction) {
        when (action) {
            ToolbarAction.OPEN_TOOLS -> toggleUtilityPanel(ImePanel.TOOLS)
            ToolbarAction.OPEN_JUKTAKKHOR -> toggleUtilityPanel(ImePanel.JUKTAKKHOR)
            ToolbarAction.OPEN_EMOJI -> toggleUtilityPanel(ImePanel.EMOJI)
            ToolbarAction.OPEN_CLIPBOARD -> {
                if (currentPolicy.isIncognitoField || currentPolicy.disableClipboardHistory) {
                    showTemporaryStatusHint("Clipboard locked in Incognito / Password field")
                    return
                }
                handlePrimaryClipChanged()
                serviceScope.launch(Dispatchers.IO) { clipboardRepository.purgeExpired() }
                toggleUtilityPanel(ImePanel.CLIPBOARD)
            }
            ToolbarAction.OPEN_SNIPPETS -> {
                if (currentPolicy.isIncognitoField) {
                    showTemporaryStatusHint("Snippets hidden in Incognito / Password field")
                    return
                }
                toggleUtilityPanel(ImePanel.SNIPPETS)
            }
            ToolbarAction.TOGGLE_DIGIT_MODE -> {
                val nextBengali = !preferencesRepository.currentSnapshot.bengaliDigitsByDefault
                serviceScope.launch {
                    preferencesRepository.updateConfig { it.copy(bengaliDigitsByDefault = nextBengali) }
                }
                showTemporaryStatusHint(if (nextBengali) "Digits: বাংলা (০–৯)" else "Digits: English (0–9)")
            }
            ToolbarAction.LAUNCH_VOICE -> {
                launchVoice(preferencesRepository.currentSnapshot.defaultVoiceLocale)
            }
            ToolbarAction.OPEN_HELP -> toggleUtilityPanel(ImePanel.HELP)
            ToolbarAction.OPEN_SETTINGS -> openCompanionApp()
            ToolbarAction.HIDE_KEYBOARD -> onHideKeyboardRequested()
        }
    }

    override fun onShowInputMethodPickerRequested() {
        finishComposingIfActive(recordLearning = false)
        val view = hostView
        if (view != null) {
            view.post {
                runCatching {
                    getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                }
            }
        } else {
            runCatching {
                getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
            }
        }
    }

    override fun onHideKeyboardRequested() {
        finishComposingIfActive(recordLearning = false)
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        runCatching { requestHideSelf(0) }
    }

    override fun onVoiceLocaleSelected(locale: String) {
        serviceScope.launch {
            preferencesRepository.updateConfig { it.copy(defaultVoiceLocale = locale) }
        }
        launchVoice(locale)
    }

    private fun launchVoice(locale: String) {
        if (!preferencesRepository.currentSnapshot.voiceTypingEnabled) {
            showTemporaryStatusHint("Voice typing is off in Settings")
            return
        }
        if (currentPolicy.isSensitiveField) {
            showTemporaryStatusHint("Voice input disabled in Password/Sensitive field")
            return
        }
        finishComposingIfActive(recordLearning = false)
        val cfg = preferencesRepository.currentSnapshot
        val isDark = DynamicThemeResolver.resolve(
            context = this,
            themeId = cfg.themeId,
            customBgArgb = cfg.customBgColorArgb,
            customAccentArgb = cfg.customAccentColorArgb,
            keyOpacity = cfg.keyOpacity,
        ).resolvedIsDark
        when (
            val result = VoiceInputHelper.launchVoiceInput(
                service = this,
                locale = locale,
                editorInfo = currentInputEditorInfo,
                continuousMode = cfg.continuousVoiceMode,
                isDarkTheme = isDark,
            )
        ) {
            is VoiceLaunchResult.LaunchedBridge -> {
                showTemporaryStatusHint("Listening ($locale) via System Speech…")
            }
            VoiceLaunchResult.SwitchedToVoiceIme -> Unit
            is VoiceLaunchResult.Unavailable -> {
                showTemporaryStatusHint(result.guidanceMessage)
            }
        }
    }

    private fun toggleUtilityPanel(target: ImePanel) {
        finishComposingIfActive(recordLearning = false)
        val next = panelStateMachine.togglePanel(target, currentPolicy.isSensitiveField)
        showPanelWithBackSync(next)
    }

    private fun openCompanionApp() {
        runCatching {
            val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent != null) {
                startActivity(intent)
            }
        }
    }

    override fun onPanelInsertText(text: String) {
        if (text.isEmpty()) return
        finishComposingIfActive(recordLearning = false)
        safeInputConnection.commitText(text, 1)
    }

    override fun onPanelEmojiSelected(emoji: String) {
        if (emoji.isEmpty()) return
        finishComposingIfActive(recordLearning = false)
        safeInputConnection.commitText(emoji, 1)
        if (!currentPolicy.disableLearning && !currentPolicy.isSensitiveField) {
            serviceScope.launch(Dispatchers.IO) {
                recentEmojiRepository.recordEmoji(emoji, System.currentTimeMillis())
            }
        }
    }

    override fun onPanelClipboardPinToggle(clip: ClipboardClipEntity) {
        val expireHours = preferencesRepository.currentSnapshot.clipboardAutoExpireHours
        serviceScope.launch(Dispatchers.IO) {
            clipboardRepository.togglePin(clip, expireHours, System.currentTimeMillis())
        }
    }

    override fun onPanelClipboardDelete(id: Long) {
        serviceScope.launch(Dispatchers.IO) {
            clipboardRepository.deleteClip(id)
        }
    }

    override fun onPanelClipboardClearAll() {
        serviceScope.launch(Dispatchers.IO) {
            clipboardRepository.clearAll()
        }
    }

    override fun onPanelOpenSnippetManager() {
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        openCompanionApp()
    }

    override fun onPanelEditAction(action: QuickEditAction) {
        finishComposingIfActive(recordLearning = false)
        var closePanelAfterAction = false
        when (action) {
            QuickEditAction.SELECT_ALL -> {
                val ok = safeInputConnection.selectAll()
                showTemporaryStatusHint(if (ok) "Selected all text" else "Select All unavailable here")
                // Keep Tools / Help open so user can immediately tap Copy or Cut in 1 tap!
            }
            QuickEditAction.TOGGLE_SELECT -> {
                selectionModeActive = !selectionModeActive
                hostView?.setSelectionModeActive(selectionModeActive)
                showTemporaryStatusHint(
                    if (selectionModeActive) "Selection ON — tap arrows to highlight text" else "Selection OFF"
                )
            }
            QuickEditAction.CUT -> {
                val ok = safeInputConnection.cut()
                selectionModeActive = false
                hostView?.setSelectionModeActive(false)
                showTemporaryStatusHint(if (ok) "Cut selection" else "Select text first to Cut")
                closePanelAfterAction = ok
            }
            QuickEditAction.COPY -> {
                val ok = safeInputConnection.copy()
                selectionModeActive = false
                hostView?.setSelectionModeActive(false)
                showTemporaryStatusHint(if (ok) "Copied to clipboard" else "Select text first to Copy")
            }
            QuickEditAction.PASTE -> {
                val ok = safeInputConnection.paste()
                selectionModeActive = false
                hostView?.setSelectionModeActive(false)
                if (!ok) showTemporaryStatusHint("Nothing to paste")
                closePanelAfterAction = ok
            }
            QuickEditAction.UNDO -> {
                val nowMs = SystemClock.uptimeMillis()
                val undo = undoTracker.consumeIfValid(nowMs)
                if (undo != null && safeInputConnection.deleteExactCharsBeforeCursor(undo.insertedLength)) {
                    if (undo.restoreText.isNotEmpty()) {
                        safeInputConnection.commitText(undo.restoreText, 1)
                    }
                    showTemporaryStatusHint("Undone")
                } else {
                    showTemporaryStatusHint("Nothing recent to Undo")
                }
                closePanelAfterAction = true
            }
            QuickEditAction.MOVE_LEFT -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_DPAD_LEFT, selectionModeActive)
            QuickEditAction.MOVE_RIGHT -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_DPAD_RIGHT, selectionModeActive)
            QuickEditAction.MOVE_UP -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_DPAD_UP, selectionModeActive)
            QuickEditAction.MOVE_DOWN -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_DPAD_DOWN, selectionModeActive)
            QuickEditAction.MOVE_START -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_MOVE_HOME, selectionModeActive)
            QuickEditAction.MOVE_END -> safeInputConnection.navigateKey(KeyEvent.KEYCODE_MOVE_END, selectionModeActive)
        }
        if (closePanelAfterAction) {
            panelStateMachine.resetToKeyboard()
            showPanelWithBackSync(ImePanel.KEYBOARD)
        }
    }

    override fun onPanelOpenClipboard() {
        onToolbarAction(ToolbarAction.OPEN_CLIPBOARD)
    }

    override fun onPanelOpenEmoji() {
        onToolbarAction(ToolbarAction.OPEN_EMOJI)
    }

    override fun onPanelOpenJuktakkhor() {
        onToolbarAction(ToolbarAction.OPEN_JUKTAKKHOR)
    }

    override fun onPanelOpenSnippets() {
        onToolbarAction(ToolbarAction.OPEN_SNIPPETS)
    }

    override fun onPanelToggleDigits() {
        onToolbarAction(ToolbarAction.TOGGLE_DIGIT_MODE)
    }

    override fun onPanelLaunchVoice() {
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        onToolbarAction(ToolbarAction.LAUNCH_VOICE)
    }

    override fun onPanelOpenHelp() {
        panelStateMachine.openPanel(ImePanel.HELP, currentPolicy.isIncognitoField)
        showPanelWithBackSync(ImePanel.HELP)
    }

    override fun onPanelOpenTools() {
        panelStateMachine.openPanel(ImePanel.TOOLS, currentPolicy.isIncognitoField)
        showPanelWithBackSync(ImePanel.TOOLS)
    }

    override fun onPanelOpenSettings() {
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        openCompanionApp()
    }

    override fun onPanelSwitchIme() {
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
        onShowInputMethodPickerRequested()
    }

    override fun onPanelHideKeyboard() {
        onHideKeyboardRequested()
    }

    override fun onPanelCloseRequested() {
        panelStateMachine.resetToKeyboard()
        showPanelWithBackSync(ImePanel.KEYBOARD)
    }

    // --- Core Typing Actions ---

    override fun onCommitText(text: String) {
        if (text.isEmpty()) return

        if (currentPolicy.isPasswordField || currentPolicy.disableComposing) {
            safeInputConnection.commitText(text, 1)
            return
        }

        if (text != " ") {
            undoTracker.clear()
        }

        // 1. Check if character continues/starts an inline expression, URL/Email/@mention/#hashtag, or word
        if (text.length == 1 && shouldComposeChar(text[0])) {
            // Sub-frame race guard: if host (e.g. WhatsApp Send) cleared its EditText BEFORE
            // onUpdateSelection arrived, clear stale rawWordBuffer before appending the new char!
            if (rawWordBuffer.isNotEmpty() && lastDisplayedComposing.isNotEmpty()) {
                val beforeCursor = safeInputConnection.getTextBeforeCursor(1)
                if (beforeCursor != null && beforeCursor.isEmpty()) {
                    rawWordBuffer.setLength(0)
                    lastDisplayedComposing = ""
                }
            }
            lastAutoInsertedSpace = false
            canDoubleSpaceConvert = false
            rawWordBuffer.append(text[0])
            renderComposingAndSuggestions()
            return
        }

        // 2. Smart Space Handling (Double-Space -> । / . with toggle & language awareness)
        if (text == " ") {
            val nowMs = SystemClock.uptimeMillis()
            val config = preferencesRepository.currentSnapshot
            if (rawWordBuffer.isEmpty() &&
                canDoubleSpaceConvert &&
                (nowMs - lastSpaceTapEpochMs) in 40L..450L
            ) {
                val punct = SmartTokenGuard.resolveDoubleSpacePunctuation(
                    enabled = config.doubleSpacePunctuation,
                    isSensitiveOrNumericOrUrlField = currentPolicy.isPasswordField || currentPolicy.isNumericOrUrlField,
                    activeMode = activeInputMode,
                    lastCommittedToken = lastCommittedWord,
                    lastTokenWasEnglishOrUrlOrDigit = lastCommittedWasEnglishOrUrl,
                )
                if (punct != null && safeInputConnection.deleteExactCharsBeforeCursor(1)) {
                    undoTracker.recordUndo(
                        insertedLength = punct.length,
                        restoreText = "  ",
                        nowMs = nowMs,
                        selfEditCallbacks = 2,
                    )
                    safeInputConnection.commitText(punct, 1)
                    canDoubleSpaceConvert = false
                    lastAutoInsertedSpace = false
                    lastCommittedWord = punct.trim()
                    showIdleStripWithUndoAndBigrams()
                    syncEnglishAutoCapIfApplicable()
                    return
                }
            }

            val committed = finishComposingIfActive(recordLearning = true, trailingSpaceAfterCommit = true)
            safeInputConnection.commitText(" ", 1)
            lastSpaceTapEpochMs = nowMs
            canDoubleSpaceConvert = committed.isNotEmpty()
            lastAutoInsertedSpace = false
            if (committed.isNotEmpty()) {
                lastCommittedWord = committed
            }
            showIdleStripWithUndoAndBigrams()
            syncEnglishAutoCapIfApplicable()
            return
        }

        // 3. Smart Punctuation: auto-trim redundant space before , . । ? ! ;
        if (rawWordBuffer.isEmpty() && lastAutoInsertedSpace && SmartTokenGuard.shouldTrimSpaceBefore(text)) {
            if (safeInputConnection.deleteExactCharsBeforeCursor(1)) {
                undoTracker.recordUndo(
                    insertedLength = text.length + 1,
                    restoreText = " $text",
                    nowMs = SystemClock.uptimeMillis(),
                    selfEditCallbacks = 2,
                )
                safeInputConnection.commitText("$text ", 1)
                lastAutoInsertedSpace = true
                canDoubleSpaceConvert = false
                lastCommittedWord = text
                showIdleStripWithUndoAndBigrams()
                syncEnglishAutoCapIfApplicable()
                return
            }
        }

        // 4. General punctuation / digits / symbols
        finishComposingIfActive(recordLearning = false)
        safeInputConnection.commitText(text, 1)
        lastAutoInsertedSpace = false
        canDoubleSpaceConvert = false
        lastCommittedWord = text
        keyboardView?.setSuggestions(emptyList())
        syncEnglishAutoCapIfApplicable()
    }

    override fun onSuggestionSelected(item: SuggestionItem) {
        if (currentPolicy.isPasswordField || currentPolicy.disableComposing) return

        val nowMs = SystemClock.uptimeMillis()

        if (item.kind == SuggestionKind.VOICE_PASTE) {
            val fullText = PendingVoiceCommitStore.consumePasteChip(nowMs)
            if (!fullText.isNullOrEmpty()) {
                val payload = "$fullText "
                undoTracker.recordUndo(
                    insertedLength = payload.length,
                    restoreText = "",
                    nowMs = nowMs,
                    selfEditCallbacks = 1,
                )
                safeInputConnection.commitText(payload, 1)
                lastCommittedWord = fullText
                showIdleStripWithUndoAndBigrams()
            } else {
                keyboardView?.setSuggestions(emptyList())
            }
            return
        }

        if (item.kind == SuggestionKind.UNDO) {
            val undo = undoTracker.consumeIfValid(nowMs) ?: return
            if (safeInputConnection.deleteExactCharsBeforeCursor(undo.insertedLength)) {
                if (undo.restoreText.isNotEmpty()) {
                    safeInputConnection.commitText(undo.restoreText, 1)
                }
            }
            lastAutoInsertedSpace = false
            canDoubleSpaceConvert = false
            keyboardView?.setSuggestions(emptyList())
            return
        }

        if (item.kind == SuggestionKind.CALCULATOR || item.kind == SuggestionKind.DATE_CHIP) {
            val prevDisplay = lastDisplayedComposing
            rawWordBuffer.setLength(0)
            lastDisplayedComposing = ""
            expectingComposingSelectionCallback = true
            if (prevDisplay.isNotEmpty()) {
                undoTracker.recordUndo(
                    insertedLength = item.text.length,
                    restoreText = prevDisplay,
                    nowMs = nowMs,
                    selfEditCallbacks = 1,
                )
            }
            safeInputConnection.commitText(item.text, 1)
            keyboardView?.setComposingPreview(null, null)
            lastAutoInsertedSpace = false
            canDoubleSpaceConvert = false
            lastCommittedWord = item.text
            lastCommittedWasEnglishOrUrl = item.text.all { it.code < 128 }
            showIdleStripWithUndoAndBigrams()
            return
        }

        val previousDisplayed = lastDisplayedComposing
        rawWordBuffer.setLength(0)
        lastDisplayedComposing = ""

        val commitPayload = "${item.text} "
        expectingComposingSelectionCallback = true
        if (previousDisplayed.isNotEmpty() && previousDisplayed != item.text) {
            undoTracker.recordUndo(
                insertedLength = commitPayload.length,
                restoreText = previousDisplayed,
                nowMs = nowMs,
                selfEditCallbacks = 1,
            )
        } else {
            undoTracker.clear()
        }
        safeInputConnection.commitText(commitPayload, 1)
        keyboardView?.setComposingPreview(null, null)

        lastCommittedWord = item.text
        lastCommittedWasEnglishOrUrl = item.isEnglishToggle ||
            activeInputMode == InputMode.ENGLISH_QWERTY ||
            SmartTokenGuard.shouldForceRawEnglish(item.text)
        lastAutoInsertedSpace = true
        canDoubleSpaceConvert = true
        lastSpaceTapEpochMs = nowMs

        if (preferencesRepository.currentSnapshot.personalLearningEnabled && !currentPolicy.disableLearning) {
            val langTag = if (lastCommittedWasEnglishOrUrl) "en" else "bn"
            suggestionEngine.recordSelection(item.text, activeInputMode)
            serviceScope.launch(Dispatchers.IO) {
                personalDictionaryRepository.recordWordUsage(
                    word = item.text,
                    languageCode = langTag,
                    nowEpochMs = System.currentTimeMillis(),
                )
            }
        }

        showIdleStripWithUndoAndBigrams()
        syncEnglishAutoCapIfApplicable()
    }

    override fun onBackspace() {
        undoTracker.clear()
        canDoubleSpaceConvert = false
        lastAutoInsertedSpace = false

        if (rawWordBuffer.isNotEmpty()) {
            rawWordBuffer.deleteCharAt(rawWordBuffer.lastIndex)
            if (rawWordBuffer.isNotEmpty()) {
                renderComposingAndSuggestions()
            } else {
                lastDisplayedComposing = ""
                expectingComposingSelectionCallback = true
                safeInputConnection.commitText("", 1)
                keyboardView?.setComposingPreview(null, null)
                keyboardView?.setSuggestions(emptyList())
            }
            return
        }

        safeInputConnection.deleteBackward()
        keyboardView?.setSuggestions(emptyList())
        syncEnglishAutoCapIfApplicable()
    }

    override fun onEnter(actionType: EnterActionType) {
        finishComposingIfActive(recordLearning = true)
        undoTracker.clear()
        lastAutoInsertedSpace = false
        canDoubleSpaceConvert = false
        lastCommittedWord = "\n"
        keyboardView?.setSuggestions(emptyList())
        safeInputConnection.performEnterAction(actionType)
    }

    override fun onMoveCursor(steps: Int) {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        lastAutoInsertedSpace = false
        canDoubleSpaceConvert = false
        keyboardView?.setSuggestions(emptyList())
        safeInputConnection.moveCursorBy(steps)
    }

    override fun onLanguageToggleRequested() {
        if (currentPolicy.forceEnglishAscii || currentPolicy.disableComposing) {
            showTemporaryStatusHint("English locked (Sensitive / Email / URI)")
            return
        }

        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        lastCommittedWord = ""
        activeInputMode = if (activeInputMode == InputMode.BANGLA_PHONETIC) {
            InputMode.ENGLISH_QWERTY
        } else {
            InputMode.BANGLA_PHONETIC
        }
        preferredLanguageMode = activeInputMode
        keyboardView?.setInputMode(activeInputMode)
        if (preferencesRepository.currentSnapshot.perAppLanguageMemory && !currentPolicy.isSensitiveField) {
            val langCode = if (activeInputMode == InputMode.ENGLISH_QWERTY) {
                PerAppLanguageRepository.LANG_EN
            } else {
                PerAppLanguageRepository.LANG_BN
            }
            val pkgName = currentInputEditorInfo?.packageName
            serviceScope.launch(Dispatchers.IO) {
                perAppLanguageRepository.rememberLanguage(pkgName, langCode, currentPolicy.isSensitiveField)
            }
        }
        syncEnglishAutoCapIfApplicable()
    }

    private fun showTemporaryStatusHint(message: String) {
        mainHandler.removeCallbacks(clearStatusHintRunnable)
        keyboardView?.setTemporaryStatusHint(message)
        mainHandler.postDelayed(clearStatusHintRunnable, 3_200L)
    }

    private fun shouldComposeChar(ch: Char): Boolean {
        val currentRaw = rawWordBuffer.toString()

        if (currentRaw.isEmpty() && ch == '=') return true
        if (currentRaw.startsWith("=")) {
            return ch in '0'..'9' || ch in '\u09E6'..'\u09EF' || ch == '.' ||
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '%' ||
                ch == '(' || ch == ')' || ch == '×' || ch == '÷'
        }

        if (currentRaw.isEmpty() && (ch == '@' || ch == '#')) return true
        if (currentRaw.isNotEmpty() &&
            (SmartTokenGuard.shouldForceRawEnglish(currentRaw) ||
                currentRaw.equals("http", ignoreCase = true) ||
                currentRaw.equals("https", ignoreCase = true) ||
                currentRaw.equals("www", ignoreCase = true) ||
                currentRaw.equals("localhost", ignoreCase = true) ||
                currentRaw.contains('@') ||
                currentRaw.contains("://") ||
                currentRaw.startsWith("#") ||
                currentRaw.contains('.'))
        ) {
            return ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' ||
                ch == '.' || ch == ':' || ch == '/' || ch == '@' ||
                ch == '-' || ch == '_' || ch == '?' || ch == '=' || ch == '&'
        }
        if (currentRaw.isNotEmpty() && (ch == '@' || ch == '.' || ch == '/')) {
            if (ch == '@' || (ch == '.' && currentRaw.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' || it == '.' })) {
                return true
            }
        }

        return when (activeInputMode) {
            InputMode.BANGLA_PHONETIC -> {
                if (ch == ':' && currentRaw.isEmpty()) return false
                KothaKeyPhoneticEngine.isPhoneticWordChar(ch)
            }
            InputMode.ENGLISH_QWERTY -> ch in 'a'..'z' || ch in 'A'..'Z' || ch == '\''
            InputMode.NUMERIC_SYMBOL -> false
        }
    }

    private fun renderComposingAndSuggestions() {
        val raw = rawWordBuffer.toString()
        val isCalc = raw.startsWith("=")
        val isRawEnglishToken = isCalc || SmartTokenGuard.shouldForceRawEnglish(raw)

        val displayed = when {
            isRawEnglishToken -> raw
            activeInputMode == InputMode.BANGLA_PHONETIC ->
                KothaKeyPhoneticEngine.transliterate(raw, convertDigits = false)
            else -> raw
        }

        lastDisplayedComposing = displayed
        expectingComposingSelectionCallback = true
        safeInputConnection.setComposingText(displayed, 1)
        keyboardView?.setComposingPreview(displayed, raw)

        val items = suggestionEngine.suggest(
            rawQuery = raw,
            mode = activeInputMode,
            limit = 3,
            today = currentLocalDateSnapshot(),
            includePersonalMemory = preferencesRepository.currentSnapshot.personalLearningEnabled && !currentPolicy.disablePersonalSuggestions,
        )
        keyboardView?.setSuggestions(items)
    }

    private fun finishComposingIfActive(
        recordLearning: Boolean,
        trailingSpaceAfterCommit: Boolean = false,
    ): String {
        if (rawWordBuffer.isEmpty()) return ""
        val raw = rawWordBuffer.toString()
        val rawDisplayed = lastDisplayedComposing
        rawWordBuffer.setLength(0)
        lastDisplayedComposing = ""

        val autoResolved = if (recordLearning &&
            !currentPolicy.isPasswordField &&
            !currentPolicy.disableComposing &&
            !raw.startsWith("=") &&
            !SmartTokenGuard.shouldForceRawEnglish(raw)
        ) {
            suggestionEngine.resolveAutoCommit(raw, activeInputMode)
        } else {
            null
        }

        val committed = if (autoResolved != null && autoResolved != rawDisplayed) {
            expectingComposingSelectionCallback = true
            safeInputConnection.commitText(autoResolved, 1)
            val spaceLen = if (trailingSpaceAfterCommit) 1 else 0
            undoTracker.recordUndo(
                insertedLength = autoResolved.length + spaceLen,
                restoreText = rawDisplayed,
                nowMs = SystemClock.uptimeMillis(),
                selfEditCallbacks = if (trailingSpaceAfterCommit) 2 else 1,
            )
            autoResolved
        } else {
            safeInputConnection.finishComposingText()
            rawDisplayed
        }
        keyboardView?.setComposingPreview(null, null)

        val isRawEnglish = raw.startsWith("=") ||
            SmartTokenGuard.shouldForceRawEnglish(raw) ||
            activeInputMode == InputMode.ENGLISH_QWERTY
        lastCommittedWasEnglishOrUrl = isRawEnglish

        if (recordLearning &&
            committed.length >= 2 &&
            preferencesRepository.currentSnapshot.personalLearningEnabled &&
            !currentPolicy.disableLearning &&
            !raw.startsWith("=") &&
            !SmartTokenGuard.shouldForceRawEnglish(raw)
        ) {
            val langTag = if (isRawEnglish) "en" else "bn"
            suggestionEngine.recordSelection(committed, activeInputMode)
            serviceScope.launch(Dispatchers.IO) {
                personalDictionaryRepository.recordWordUsage(
                    word = committed,
                    languageCode = langTag,
                    nowEpochMs = System.currentTimeMillis(),
                )
            }
        }
        return committed
    }

    private fun showIdleStripWithUndoAndBigrams() {
        if (currentPolicy.isPasswordField) {
            keyboardView?.setSuggestions(emptyList())
            return
        }
        val items = mutableListOf<SuggestionItem>()
        if (undoTracker.hasValidUndo(SystemClock.uptimeMillis())) {
            items += SuggestionItem(text = "Undo", score = 9999, kind = SuggestionKind.UNDO)
        }
        val bigramLimit = (3 - items.size).coerceAtLeast(0)
        if (bigramLimit > 0 && lastCommittedWord.isNotEmpty()) {
            items += suggestionEngine.suggestNextWord(
                previousWord = lastCommittedWord,
                mode = activeInputMode,
                limit = bigramLimit,
                includePersonalMemory = preferencesRepository.currentSnapshot.personalLearningEnabled && !currentPolicy.disablePersonalSuggestions,
            )
        }
        keyboardView?.setSuggestions(items)
    }

    private fun syncEnglishAutoCapIfApplicable() {
        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isPasswordField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    private fun currentLocalDateSnapshot(): LocalDateSnapshot {
        val cal = Calendar.getInstance()
        val offsetMinutes = TimeZone.getDefault().getOffset(cal.timeInMillis) / 60_000
        return LocalDateSnapshot(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            timezoneOffsetMinutes = offsetMinutes,
        )
    }

    private fun resetWordState() {
        rawWordBuffer.setLength(0)
        lastDisplayedComposing = ""
        lastCommittedWord = ""
        lastCommittedWasEnglishOrUrl = false
        lastAutoInsertedSpace = false
        canDoubleSpaceConvert = false
        undoTracker.clear()
    }

    private fun applyConfig(config: KeyboardConfig) {
        val normalized = config.normalized()
        hostView?.applyConfig(normalized)
        syncImeWindowNavigationBar(normalized)
    }

    private fun syncImeWindowNavigationBar(config: KeyboardConfig) {
        val win = window?.window ?: return
        val palette = DynamicThemeResolver.resolve(
            context = this,
            themeId = config.themeId,
            customBgArgb = config.customBgColorArgb,
            customAccentArgb = config.customAccentColorArgb,
            keyOpacity = config.keyOpacity,
        )
        runCatching {
            @Suppress("DEPRECATION")
            win.navigationBarColor = palette.keyboardBackground.toInt()
            WindowInsetsControllerCompat(win, win.decorView).isAppearanceLightNavigationBars =
                !palette.resolvedIsDark
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(clearStatusHintRunnable)
        syncPredictiveBackCallback(false)
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        keyboardView?.cancelAllActiveInput()
        keyboardView?.releaseAudio()
        unregisterClipboardListenerSafely()
        unregisterUserUnlockReceiver()
        serviceScope.cancel()
        hostView = null
        super.onDestroy()
    }

    companion object {
        private const val BINARY_LEXICON_ASSET_NAME = "kothakey_lexicon.kklx"
    }
}
