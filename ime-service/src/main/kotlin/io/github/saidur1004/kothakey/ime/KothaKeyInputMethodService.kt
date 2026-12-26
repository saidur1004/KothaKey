package io.github.saidur1004.kothakey.ime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.saidur1004.kothakey.core.data.DirectBootStorageHelper
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.KeyboardPreferencesRepository
import io.github.saidur1004.kothakey.core.data.PersonalDictionaryRepository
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
 * KothaKey core InputMethodService (Phase 3 Hardened Baseline).
 */
class KothaKeyInputMethodService : InputMethodService(), KothaKeyCanvasView.KeyboardActionListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesRepository: KeyboardPreferencesRepository
    private lateinit var personalDictionaryRepository: PersonalDictionaryRepository
    private val suggestionEngine = KothaKeySuggestionEngine()
    private val safeInputConnection = SafeInputConnection { currentInputConnection }

    private var keyboardView: KothaKeyCanvasView? = null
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
    private var expectingComposingSelectionCallback: Boolean = false

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = KeyboardPreferencesRepository(applicationContext)
        personalDictionaryRepository = PersonalDictionaryRepository(applicationContext)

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
        val view = KothaKeyCanvasView(this, this)
        keyboardView = view
        applyConfig(preferencesRepository.currentSnapshot)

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
        resetWordState()
        expectingComposingSelectionCallback = false

        val config = preferencesRepository.currentSnapshot
        applyConfig(config)

        activeInputMode = if (currentPolicy.forceEnglishAscii || currentPolicy.disableComposing) {
            InputMode.ENGLISH_QWERTY
        } else {
            preferredLanguageMode
        }

        val enterAction = EnterActionResolver.resolve(info)
        val shouldAutoCap = activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii &&
            safeInputConnection.shouldAutoCapitalizeSentence()

        keyboardView?.onEditorStarted(
            mode = activeInputMode,
            enterActionType = enterAction,
            sensitiveField = currentPolicy.isSensitiveField,
            shouldAutoCap = shouldAutoCap,
        )
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        keyboardView?.cancelAllActiveInput()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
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

        val nowMs = SystemClock.uptimeMillis()
        val cursorChanged = newSelStart != oldSelStart || newSelEnd != oldSelEnd
        if (undoTracker.onSelectionUpdated(nowMs, cursorMovedExternally = cursorChanged) && rawWordBuffer.isEmpty()) {
            showIdleStripWithUndoAndBigrams()
        }

        if (expectingComposingSelectionCallback) {
            expectingComposingSelectionCallback = false
        } else if (rawWordBuffer.isNotEmpty()) {
            val hasSelectionRange = newSelStart != newSelEnd
            val composingClearedExternally = candidatesStart == -1 && candidatesEnd == -1
            val cursorOutsideComposing = candidatesStart >= 0 &&
                candidatesEnd >= candidatesStart &&
                (newSelStart < candidatesStart || newSelStart > candidatesEnd)

            if (hasSelectionRange || composingClearedExternally || cursorOutsideComposing) {
                rawWordBuffer.setLength(0)
                lastDisplayedComposing = ""
                safeInputConnection.finishComposingText()
                keyboardView?.setComposingPreview(null, null)
                keyboardView?.setSuggestions(emptyList())
            }
        }

        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
            !currentPolicy.forceEnglishAscii
        ) {
            keyboardView?.syncAutoCapitalization(safeInputConnection.shouldAutoCapitalizeSentence())
        }
    }

    override fun onCommitText(text: String) {
        if (text.isEmpty()) return

        if (currentPolicy.isSensitiveField || currentPolicy.disableComposing) {
            safeInputConnection.commitText(text, 1)
            return
        }

        if (text != " ") {
            undoTracker.clear()
        }

        // 1. Check if character continues/starts an inline expression, URL/Email/@mention/#hashtag, or word
        if (text.length == 1 && shouldComposeChar(text[0])) {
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
                    isSensitiveOrNumericOrUrlField = currentPolicy.isSensitiveField || currentPolicy.isNumericOrUrlField,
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

            val committed = finishComposingIfActive(recordLearning = true)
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

        // 4. General punctuation / digits / symbols (e.g., । right after https://kothakey.io)
        finishComposingIfActive(recordLearning = false)
        safeInputConnection.commitText(text, 1)
        lastAutoInsertedSpace = false
        canDoubleSpaceConvert = false
        lastCommittedWord = text
        keyboardView?.setSuggestions(emptyList())
        syncEnglishAutoCapIfApplicable()
    }

    override fun onSuggestionSelected(item: SuggestionItem) {
        if (currentPolicy.isSensitiveField || currentPolicy.disableComposing) return

        val nowMs = SystemClock.uptimeMillis()

        if (item.kind == SuggestionKind.UNDO) {
            val undo = undoTracker.consumeIfValid(nowMs) ?: return
            if (safeInputConnection.deleteExactCharsBeforeCursor(undo.insertedLength)) {
                safeInputConnection.commitText(undo.restoreText, 1)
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

        if (!currentPolicy.disableLearning) {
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
            keyboardView?.setTemporaryStatusHint("English locked (Sensitive / Email / URI)")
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
        syncEnglishAutoCapIfApplicable()
    }

    private fun shouldComposeChar(ch: Char): Boolean {
        val currentRaw = rawWordBuffer.toString()

        // Inline calculator trigger & continuation: =250*4+100 or =২৫০*৪+১০০
        if (currentRaw.isEmpty() && ch == '=') return true
        if (currentRaw.startsWith("=")) {
            return ch in '0'..'9' || ch in '\u09E6'..'\u09EF' || ch == '.' ||
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '%' ||
                ch == '(' || ch == ')' || ch == '×' || ch == '÷'
        }

        // URL / Email / @mention / #hashtag / IP / localhost trigger & continuation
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
            // Allow '.' / '@' mid-word for domains (example.com), file.pdf, and emails (a.b@c.com)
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
        )
        keyboardView?.setSuggestions(items)
    }

    private fun finishComposingIfActive(recordLearning: Boolean): String {
        if (rawWordBuffer.isEmpty()) return ""
        val committed = lastDisplayedComposing
        val raw = rawWordBuffer.toString()
        rawWordBuffer.setLength(0)
        lastDisplayedComposing = ""
        safeInputConnection.finishComposingText()
        keyboardView?.setComposingPreview(null, null)

        val isRawEnglish = raw.startsWith("=") ||
            SmartTokenGuard.shouldForceRawEnglish(raw) ||
            activeInputMode == InputMode.ENGLISH_QWERTY
        lastCommittedWasEnglishOrUrl = isRawEnglish

        if (recordLearning &&
            committed.length >= 2 &&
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
        if (currentPolicy.isSensitiveField) {
            keyboardView?.setSuggestions(emptyList())
            return
        }
        val items = mutableListOf<SuggestionItem>()
        if (undoTracker.hasValidUndo(SystemClock.uptimeMillis())) {
            items += SuggestionItem(text = "Undo", score = 9999, kind = SuggestionKind.UNDO)
        }
        val bigramLimit = (3 - items.size).coerceAtLeast(0)
        if (bigramLimit > 0 && lastCommittedWord.isNotEmpty()) {
            items += suggestionEngine.suggestNextWord(lastCommittedWord, activeInputMode, limit = bigramLimit)
        }
        keyboardView?.setSuggestions(items)
    }

    private fun syncEnglishAutoCapIfApplicable() {
        if (activeInputMode == InputMode.ENGLISH_QWERTY &&
            !currentPolicy.isSensitiveField &&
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
        keyboardView?.applyConfig(config)
    }

    override fun onDestroy() {
        finishComposingIfActive(recordLearning = false)
        undoTracker.clear()
        keyboardView?.cancelAllActiveInput()
        unregisterUserUnlockReceiver()
        serviceScope.cancel()
        keyboardView = null
        super.onDestroy()
    }
}
