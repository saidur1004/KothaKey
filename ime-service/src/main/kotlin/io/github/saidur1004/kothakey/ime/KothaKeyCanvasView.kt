package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.SparseArray
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper
import io.github.saidur1004.kothakey.engine.phonetic.InputMode
import io.github.saidur1004.kothakey.engine.suggestions.SuggestionItem
import io.github.saidur1004.kothakey.engine.suggestions.SuggestionKind

/**
 * Hardware-accelerated Custom Canvas Keyboard View for KothaKey (Phase 3: Smart Suggestion Bar).
 *
 * Engineering guarantees:
 * - Fixed-height suggestion strip (HeliBoard #2965 guard: zero layout jump when chips appear/change).
 * - Deterministic width-bounded text ellipsizing so long Bangla words never overflow chips.
 * - Multi-touch tracking strictly by pointerId + FlorisBoard #3361 release hysteresis.
 * - Safe Backspace hold-to-repeat cleanup + Spacebar swipe cursor + Android 16 Edge-to-Edge insets.
 */
enum class ToolbarAction {
    OPEN_TOOLS,
    OPEN_JUKTAKKHOR,
    OPEN_EMOJI,
    OPEN_CLIPBOARD,
    OPEN_SNIPPETS,
    TOGGLE_DIGIT_MODE,
    LAUNCH_VOICE,
    OPEN_HELP,
    OPEN_SETTINGS,
    HIDE_KEYBOARD,
}

class KothaKeyCanvasView(
    context: Context,
    private val listener: KeyboardActionListener,
) : View(context) {

    interface KeyboardActionListener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onEnter(actionType: EnterActionType)
        fun onMoveCursor(steps: Int)
        fun onLanguageToggleRequested()
        fun onSuggestionSelected(item: SuggestionItem)
        fun onToolbarAction(action: ToolbarAction)
        fun onVoiceLocaleSelected(locale: String)
        fun onShowInputMethodPickerRequested()
        fun onHideKeyboardRequested()
    }

    private val density: Float = resources.displayMetrics.density
    private val mainHandler = Handler(Looper.getMainLooper())
    private val feedbackController = KeyboardFeedbackController(context)
    private val popupController = KeyPopupPreviewController(context)
    private val shiftStateMachine = ShiftStateMachine()
    private val spacebarController = SpacebarCursorController(
        touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(16f * density),
        stepDistancePx = 14f * density,
    )

    private var config: KeyboardConfig = KeyboardConfig()
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var currentPage: KeyboardPage = KeyboardPage.ALPHA_QWERTY
    private var inputMode: InputMode = InputMode.BANGLA_PHONETIC
    private var enterAction: EnterActionType = EnterActionType.NEWLINE
    private var isPasswordField: Boolean = false
    private var isIncognitoField: Boolean = false
    private var statusOverride: String? = null
    private var composingBangla: String? = null
    private var composingRaw: String? = null
    private var suggestions: List<SuggestionItem> = emptyList()

    private data class ChipSlot(
        val item: SuggestionItem,
        val rect: RectF,
        val displayLabel: String,
    )

    private data class ToolbarButtonSlot(
        val action: ToolbarAction,
        val rect: RectF,
        val label: String,
        val icon: ImeVectorIcon? = null,
        val active: Boolean = false,
        val disabled: Boolean = false,
    )

    private data class VoiceLocaleSlot(
        val locale: String?, // null = dismiss
        val rect: RectF,
        val label: String,
        val selected: Boolean,
    )

    private var chipSlots: List<ChipSlot> = emptyList()
    private var toolbarSlots: List<ToolbarButtonSlot> = emptyList()
    private var voiceLocaleSlots: List<VoiceLocaleSlot> = emptyList()
    private var voiceLocalePickerOpen: Boolean = false
    private val stripToolsRect = RectF()
    private val stripHideRect = RectF()
    private var activeChipPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var pressedChipIndex: Int = -1
    private var activeStripToolsPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var activeStripHidePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var activeToolbarPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var pressedToolbarIndex: Int = -1
    private var voiceLongPressTriggered: Boolean = false
    private var spaceLongPressTriggered: Boolean = false
    private var activeLocalePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var pressedLocaleIndex: Int = -1

    private var computedKeys: List<ComputedKey> = emptyList()
    private var toolbarBottomPx: Float = 0f

    // Reusable drawing primitives (zero allocation in onDraw)
    private val iconPainter = ImeVectorIconPainter()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val toolbarPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPressedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val specialKeyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentKeyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chipPrimaryFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chipSecondaryFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chipBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val chipAccentBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val keyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }
    private val specialTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val accentLabelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val accentTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val hintTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        isSubpixelText = true
    }
    private val stripTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val stripSubTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        isSubpixelText = true
    }
    private val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val chipAccentTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
        typeface = Typeface.DEFAULT_BOLD
    }
    private val accentDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyRectF = RectF()
    private val shadowRectF = RectF()

    // Pre-computed vertical text baseline offsets (zero font-metric recomputation per key in onDraw)
    private var primaryBaselineOffset: Float = 0f
    private var specialBaselineOffset: Float = 0f
    private var accentLabelBaselineOffset: Float = 0f
    private var accentBaselineOffset: Float = 0f
    private var stripBaselineOffset: Float = 0f
    private var stripSubBaselineOffset: Float = 0f
    private var chipBaselineOffset: Float = 0f
    private var chipAccentBaselineOffset: Float = 0f

    // Multi-touch pointer tracking strictly keyed by pointerId
    private data class PointerSession(
        val pointerId: Int,
        var lockedKey: ComputedKey,
        var lockedLabel: String,
    )

    private val activePointers = SparseArray<PointerSession>()
    private var activeBackspacePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var activeSpacePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var activeShiftPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var backspaceRepeatCount: Int = 0
    private val keyHysteresisPx: Float = 8f * density

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (activeBackspacePointerId == MotionEvent.INVALID_POINTER_ID || !isAttachedToWindow) {
                return
            }
            backspaceRepeatCount++
            listener.onBackspace()
            feedbackController.onKeyPress(this@KothaKeyCanvasView, KeyType.BACKSPACE, config)
            val nextDelay = if (backspaceRepeatCount >= 8) 35L else 55L
            mainHandler.postDelayed(this, nextDelay)
        }
    }

    private val voiceLongPressRunnable = Runnable {
        if (activeToolbarPointerId != MotionEvent.INVALID_POINTER_ID && isAttachedToWindow) {
            voiceLongPressTriggered = true
            voiceLocalePickerOpen = true
            activeToolbarPointerId = MotionEvent.INVALID_POINTER_ID
            pressedToolbarIndex = -1
            feedbackController.onKeyPress(this@KothaKeyCanvasView, KeyType.SHIFT, config)
            rebuildVoiceLocaleSlots()
            invalidate()
        }
    }

    private val spaceLongPressRunnable = Runnable {
        if (activeSpacePointerId != MotionEvent.INVALID_POINTER_ID &&
            !spacebarController.isScrubbing &&
            isAttachedToWindow
        ) {
            spaceLongPressTriggered = true
            spacebarController.cancel()
            feedbackController.onKeyPress(this@KothaKeyCanvasView, KeyType.SHIFT, config)
            listener.onShowInputMethodPickerRequested()
            invalidate()
        }
    }

    init {
        isClickable = true
        isFocusable = false
        isHapticFeedbackEnabled = true
        applyTypographyMetrics()
        applyConfig(config)
    }

    private fun applyTypographyMetrics() {
        val clampedFontScale = resources.configuration.fontScale.coerceIn(0.85f, 1.5f)
        val scaledPx = density * clampedFontScale
        val bnBalance = config.banglaFontScaleBalance.coerceIn(0.85f, 1.25f)
        primaryTextPaint.textSize = 22.5f * scaledPx
        specialTextPaint.textSize = 15f * scaledPx
        accentLabelTextPaint.textSize = 15.5f * scaledPx * bnBalance
        accentTextPaint.textSize = 15f * scaledPx
        hintTextPaint.textSize = 10.5f * scaledPx * bnBalance
        stripTextPaint.textSize = 13.5f * scaledPx * bnBalance
        stripSubTextPaint.textSize = 11.5f * scaledPx
        chipTextPaint.textSize = 14.5f * scaledPx * bnBalance
        chipAccentTextPaint.textSize = 14f * scaledPx * bnBalance
        hairlinePaint.strokeWidth = density.coerceAtLeast(1f)
        keyBorderPaint.strokeWidth = (1f * density).coerceAtLeast(1f)
        chipBorderPaint.strokeWidth = (1f * density).coerceAtLeast(1f)
        chipAccentBorderPaint.strokeWidth = (1.2f * density).coerceAtLeast(1f)

        primaryBaselineOffset = (primaryTextPaint.descent() + primaryTextPaint.ascent()) * 0.5f
        specialBaselineOffset = (specialTextPaint.descent() + specialTextPaint.ascent()) * 0.5f
        accentLabelBaselineOffset = (accentLabelTextPaint.descent() + accentLabelTextPaint.ascent()) * 0.5f
        accentBaselineOffset = (accentTextPaint.descent() + accentTextPaint.ascent()) * 0.5f
        stripBaselineOffset = (stripTextPaint.descent() + stripTextPaint.ascent()) * 0.5f
        stripSubBaselineOffset = (stripSubTextPaint.descent() + stripSubTextPaint.ascent()) * 0.5f
        chipBaselineOffset = (chipTextPaint.descent() + chipTextPaint.ascent()) * 0.5f
        chipAccentBaselineOffset = (chipAccentTextPaint.descent() + chipAccentTextPaint.ascent()) * 0.5f
    }

    fun applyConfig(newConfig: KeyboardConfig) {
        val heightChanged = config.heightScale != newConfig.heightScale ||
            config.showNumberRow != newConfig.showNumberRow ||
            config.showEmojiKey != newConfig.showEmojiKey
        val typoChanged = config.banglaFontScaleBalance != newConfig.banglaFontScaleBalance
        config = newConfig.normalized()
        palette = DynamicThemeResolver.resolve(
            context = context,
            themeId = config.themeId,
            customBgArgb = config.customBgColorArgb,
            customAccentArgb = config.customAccentColorArgb,
            keyOpacity = config.keyOpacity,
        )

        bgPaint.color = palette.keyboardBackground.toInt()
        toolbarPaint.color = palette.surfaceElevated.toInt()
        hairlinePaint.color = palette.keyBorder.toInt()
        keyFillPaint.color = palette.keyBackground.toInt()
        keyPressedPaint.color = palette.keyPressedBackground.toInt()
        specialKeyPaint.color = palette.specialKeyBackground.toInt()
        accentKeyPaint.color = palette.accent.toInt()
        keyBorderPaint.color = palette.keyBorder.toInt()
        keyShadowPaint.color = if (palette.resolvedIsDark) 0x33000000 else 0x22000000

        if (typoChanged) {
            applyTypographyMetrics()
        }

        // Subtle tinted fill for #1 / toggle suggestion chips with WCAG 2.1 guaranteed text contrast
        val accentInt = palette.accent.toInt()
        val chipPrimaryFillArgb = ThemeContrastHelper.blendOverOpaque(
            (palette.accent and 0x00FFFFFFL) or 0x2B000000L,
            palette.surfaceElevated,
        )
        val chipSecondaryFillArgb = ThemeContrastHelper.blendOverOpaque(
            palette.keyBackground,
            palette.surfaceElevated,
        )
        val keyBgOpaque = ThemeContrastHelper.blendOverOpaque(palette.keyBackground, palette.keyboardBackground)
        val specialBgOpaque = ThemeContrastHelper.blendOverOpaque(palette.specialKeyBackground, palette.keyboardBackground)

        chipPrimaryFillPaint.color = chipPrimaryFillArgb.toInt()
        chipSecondaryFillPaint.color = chipSecondaryFillArgb.toInt()
        chipBorderPaint.color = palette.keyBorder.toInt()
        chipAccentBorderPaint.color = (accentInt and 0x00FFFFFF) or 0x99000000.toInt()

        primaryTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, keyBgOpaque).toInt()
        specialTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, specialBgOpaque).toInt()
        accentLabelTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.accent, specialBgOpaque).toInt()
        accentTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.onAccent, palette.accent).toInt()
        hintTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, keyBgOpaque, 3.2).toInt()
        stripTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.surfaceElevated).toInt()
        stripSubTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.surfaceElevated, 3.5).toInt()
        chipTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, chipSecondaryFillArgb, 5.0).toInt()
        chipAccentTextPaint.color = ThemeContrastHelper.ensureReadableTextColor(palette.accent, chipPrimaryFillArgb, 5.0).toInt()
        accentDotPaint.color = accentInt

        popupController.applyPalette(palette)

        if (heightChanged) {
            requestLayout()
        }
        rebuildKeyGeometry()
        rebuildSuggestionChips()
        rebuildToolbarSlots()
        rebuildVoiceLocaleSlots()
        invalidate()
    }

    fun onEditorStarted(
        mode: InputMode,
        enterActionType: EnterActionType,
        passwordField: Boolean,
        incognitoField: Boolean,
        shouldAutoCap: Boolean,
    ) {
        cancelAllActiveInput()
        inputMode = mode
        enterAction = enterActionType
        isPasswordField = passwordField
        isIncognitoField = incognitoField
        currentPage = KeyboardPage.ALPHA_QWERTY
        shiftStateMachine.reset()
        composingBangla = null
        composingRaw = null
        suggestions = emptyList()
        chipSlots = emptyList()
        voiceLocalePickerOpen = false
        if (mode == InputMode.ENGLISH_QWERTY && config.autoCapitalize && !passwordField && shouldAutoCap) {
            shiftStateMachine.applyAutoCapitalize(true)
        }
        statusOverride = null
        rebuildKeyGeometry()
        rebuildToolbarSlots()
        invalidate()
    }

    fun setInputMode(newMode: InputMode) {
        if (inputMode == newMode) return
        inputMode = newMode
        composingBangla = null
        composingRaw = null
        suggestions = emptyList()
        chipSlots = emptyList()
        statusOverride = null
        if (newMode == InputMode.BANGLA_PHONETIC) {
            shiftStateMachine.reset()
        }
        rebuildKeyGeometry()
        invalidate()
    }

    fun setComposingPreview(banglaText: String?, rawRoman: String?) {
        composingBangla = banglaText?.takeIf { it.isNotEmpty() }
        composingRaw = rawRoman?.takeIf { it.isNotEmpty() }
        invalidate()
    }

    fun setSuggestions(items: List<SuggestionItem>) {
        suggestions = items.take(4)
        pressedChipIndex = -1
        rebuildSuggestionChips()
        invalidate()
    }

    fun syncAutoCapitalization(shouldAutoCap: Boolean) {
        if (inputMode != InputMode.ENGLISH_QWERTY ||
            currentPage != KeyboardPage.ALPHA_QWERTY ||
            isPasswordField ||
            !config.autoCapitalize
        ) {
            return
        }
        if (shiftStateMachine.state == ShiftState.OFF || shiftStateMachine.state == ShiftState.ONE_SHOT) {
            val prev = shiftStateMachine.state
            shiftStateMachine.applyAutoCapitalize(shouldAutoCap)
            if (prev != shiftStateMachine.state) {
                invalidate()
            }
        }
    }

    fun setTemporaryStatusHint(message: String?) {
        statusOverride = message
        invalidate()
    }

    fun cancelAllActiveInput() {
        stopBackspaceRepeat()
        mainHandler.removeCallbacks(voiceLongPressRunnable)
        mainHandler.removeCallbacks(spaceLongPressRunnable)
        spacebarController.cancel()
        activeSpacePointerId = MotionEvent.INVALID_POINTER_ID
        activeShiftPointerId = MotionEvent.INVALID_POINTER_ID
        activeChipPointerId = MotionEvent.INVALID_POINTER_ID
        activeStripToolsPointerId = MotionEvent.INVALID_POINTER_ID
        activeStripHidePointerId = MotionEvent.INVALID_POINTER_ID
        activeToolbarPointerId = MotionEvent.INVALID_POINTER_ID
        activeLocalePointerId = MotionEvent.INVALID_POINTER_ID
        pressedChipIndex = -1
        pressedToolbarIndex = -1
        pressedLocaleIndex = -1
        voiceLongPressTriggered = false
        spaceLongPressTriggered = false
        voiceLocalePickerOpen = false
        activePointers.clear()
        popupController.dismiss()
        invalidate()
    }

    fun releaseAudio() {
        feedbackController.release()
    }

    override fun onDetachedFromWindow() {
        cancelAllActiveInput()
        feedbackController.release()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val contentHeightPx = KeyboardLayoutEngine.computeTotalKeyboardHeightPx(
            density = density,
            heightScale = config.heightScale,
            showNumberRow = config.showNumberRow,
            isLandscape = isLandscape,
            page = currentPage,
        ).toInt()
        setMeasuredDimension(width, contentHeightPx + paddingTop + paddingBottom)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyTypographyMetrics()
        rebuildKeyGeometry()
        rebuildSuggestionChips()
        rebuildToolbarSlots()
        rebuildVoiceLocaleSlots()
    }

    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        rebuildKeyGeometry()
        rebuildSuggestionChips()
        rebuildToolbarSlots()
        rebuildVoiceLocaleSlots()
    }

    private fun rebuildKeyGeometry() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        val usableHeight = (height - paddingTop - paddingBottom).toFloat()
        if (usableWidth <= 0f || usableHeight <= 0f) {
            computedKeys = emptyList()
            return
        }

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val toolbarHeightPx = (if (isLandscape) 36f else 44f) * density
        toolbarBottomPx = paddingTop + toolbarHeightPx

        val keyAreaTop = toolbarBottomPx + (5f * density)
        val keyAreaHeight = (usableHeight - toolbarHeightPx - (10f * density)).coerceAtLeast(1f)
        val rows = KeyboardLayoutEngine.buildRows(
            page = currentPage,
            showNumberRow = config.showNumberRow,
            enterAction = enterAction,
            inputMode = inputMode,
            showBanglaKeyHints = config.showBanglaKeyHints,
            useBengaliDigits = config.bengaliDigitsByDefault,
            showEmojiKey = config.showEmojiKey,
        )

        computedKeys = KeyboardLayoutEngine.computeKeyRects(
            rows = rows,
            page = currentPage,
            showNumberRow = config.showNumberRow,
            leftPx = paddingLeft.toFloat(),
            topPx = keyAreaTop,
            widthPx = usableWidth,
            heightPx = keyAreaHeight,
            keyGapHPx = config.keyGapDp * density,
            keyGapVPx = (config.keyGapDp + 2f) * density,
        )
    }

    private fun rebuildSuggestionChips() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        val verticalMargin = 4f * density
        val top = paddingTop + verticalMargin
        val bottom = (toolbarBottomPx - verticalMargin).coerceAtLeast(top + 10f)
        val horizontalPad = 5f * density
        val gap = 5f * density
        val toolsWidth = 46f * density

        if (usableWidth > 0f && toolbarBottomPx > paddingTop) {
            stripToolsRect.set(
                paddingLeft + horizontalPad,
                top,
                paddingLeft + horizontalPad + toolsWidth,
                bottom,
            )
            stripHideRect.set(
                width - paddingRight - horizontalPad - toolsWidth,
                top,
                width - paddingRight - horizontalPad,
                bottom,
            )
        } else {
            stripToolsRect.setEmpty()
            stripHideRect.setEmpty()
        }

        if (suggestions.isEmpty() || usableWidth <= 0f || toolbarBottomPx <= paddingTop) {
            chipSlots = emptyList()
            return
        }

        val count = suggestions.size
        val chipsLeftStart = stripToolsRect.right + gap
        val availableChipsWidth = (width - paddingRight - horizontalPad - chipsLeftStart).coerceAtLeast(60f * density)
        val totalGaps = gap * (count - 1)
        val slotWidth = ((availableChipsWidth - totalGaps) / count).coerceAtLeast(40f * density)

        val slots = ArrayList<ChipSlot>(count)
        var left = chipsLeftStart
        for (i in 0 until count) {
            val item = suggestions[i]
            val rect = RectF(left, top, left + slotWidth, bottom)
            val rawLabel = when {
                item.kind == SuggestionKind.UNDO -> "↩ Undo"
                item.kind == SuggestionKind.VOICE_PASTE -> "🎤 ${item.text}"
                item.badgeLabel != null -> "${item.badgeLabel} ${item.text}"
                else -> item.text
            }
            val paint = if (item.kind == SuggestionKind.LANGUAGE_TOGGLE ||
                item.kind == SuggestionKind.CALCULATOR ||
                item.kind == SuggestionKind.UNDO ||
                item.kind == SuggestionKind.VOICE_PASTE
            ) {
                chipAccentTextPaint
            } else {
                chipTextPaint
            }
            val maxTextWidth = (slotWidth - 10f * density).coerceAtLeast(16f * density)
            val ellipsized = ellipsizeToWidth(rawLabel, paint, maxTextWidth)
            slots += ChipSlot(item = item, rect = rect, displayLabel = ellipsized)
            left += slotWidth + gap
        }
        chipSlots = slots
    }

    private fun rebuildToolbarSlots() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        if (usableWidth <= 0f || toolbarBottomPx <= paddingTop) {
            toolbarSlots = emptyList()
            return
        }
        val items = listOf(
            ToolbarButtonSlot(ToolbarAction.OPEN_TOOLS, RectF(), "", ImeVectorIcon.TOOLS_GRID, false, false),
            ToolbarButtonSlot(ToolbarAction.OPEN_JUKTAKKHOR, RectF(), "যুক্ত", null, false, false),
            ToolbarButtonSlot(ToolbarAction.OPEN_EMOJI, RectF(), "", ImeVectorIcon.EMOJI, false, false),
            ToolbarButtonSlot(ToolbarAction.OPEN_CLIPBOARD, RectF(), "", ImeVectorIcon.CLIPBOARD, false, isIncognitoField),
            ToolbarButtonSlot(
                ToolbarAction.TOGGLE_DIGIT_MODE,
                RectF(),
                if (config.bengaliDigitsByDefault) "১২৩" else "123",
                null,
                config.bengaliDigitsByDefault,
                false,
            ),
            ToolbarButtonSlot(ToolbarAction.LAUNCH_VOICE, RectF(), "", ImeVectorIcon.MIC, false, isIncognitoField),
            ToolbarButtonSlot(ToolbarAction.OPEN_HELP, RectF(), "", ImeVectorIcon.HELP, false, false),
            ToolbarButtonSlot(ToolbarAction.OPEN_SETTINGS, RectF(), "", ImeVectorIcon.SETTINGS, false, false),
        )
        val horizontalPad = 5f * density
        val gap = 3.5f * density
        val verticalMargin = 4f * density
        val slotWidth = ((usableWidth - horizontalPad * 2f - gap * (items.size - 1)) / items.size)
            .coerceAtLeast(30f * density)
        val top = paddingTop + verticalMargin
        val bottom = (toolbarBottomPx - verticalMargin).coerceAtLeast(top + 10f)

        var left = paddingLeft + horizontalPad
        toolbarSlots = items.map { slot ->
            slot.rect.set(left, top, left + slotWidth, bottom)
            left += slotWidth + gap
            slot
        }
    }

    private fun rebuildVoiceLocaleSlots() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        if (usableWidth <= 0f || toolbarBottomPx <= paddingTop) {
            voiceLocaleSlots = emptyList()
            return
        }
        val options = listOf(
            "bn-BD" to "বাংলা (BD)",
            "bn-IN" to "বাংলা (IN)",
            "en-US" to "English",
            null to "✕",
        )
        val horizontalPad = 6f * density
        val gap = 5f * density
        val verticalMargin = 3.5f * density
        val closeWidth = 38f * density
        val localeWidth = ((usableWidth - horizontalPad * 2f - gap * 3f - closeWidth) / 3f)
            .coerceAtLeast(48f * density)
        val top = paddingTop + verticalMargin
        val bottom = (toolbarBottomPx - verticalMargin).coerceAtLeast(top + 10f)

        var left = paddingLeft + horizontalPad
        voiceLocaleSlots = options.map { (loc, label) ->
            val w = if (loc == null) closeWidth else localeWidth
            val rect = RectF(left, top, left + w, bottom)
            left += w + gap
            VoiceLocaleSlot(
                locale = loc,
                rect = rect,
                label = label,
                selected = loc != null && loc == config.defaultVoiceLocale,
            )
        }
    }

    private fun isToolbarInteractive(): Boolean =
        !voiceLocalePickerOpen &&
            !spacebarController.isScrubbing &&
            statusOverride == null &&
            composingBangla == null &&
            chipSlots.isEmpty() &&
            !isPasswordField

    private fun ellipsizeToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellipsisW = paint.measureText(ellipsis)
        val target = (maxWidth - ellipsisW).coerceAtLeast(4f)
        val count = paint.breakText(text, true, target, null)
        return if (count <= 0) ellipsis else text.substring(0, count) + ellipsis
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Base keyboard canvas & bottom gesture nav matching background
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Fixed-height Top Suggestion / Status Strip (zero layout jitter!)
        canvas.drawRect(0f, paddingTop.toFloat(), w, toolbarBottomPx, toolbarPaint)
        canvas.drawLine(0f, paddingTop + 0.5f, w, paddingTop + 0.5f, hairlinePaint)
        canvas.drawLine(0f, toolbarBottomPx, w, toolbarBottomPx, hairlinePaint)
        drawTopStrip(canvas)

        // 3. Keys
        val uppercase = currentPage == KeyboardPage.ALPHA_QWERTY && shiftStateMachine.isUppercase
        val cornerRadiusPx = config.effectiveCornerRadiusDp() * density
        val drawBorders = config.showKeyBorders && config.keyShapeStyle != KeyShapeStyle.BORDERLESS
        val drawShadow = drawBorders && palette.id != KothaKeyThemeId.OLED_TRUE_BLACK && config.keyOpacity >= 0.9f

        for (i in computedKeys.indices) {
            val key = computedKeys[i]
            val pressed = isKeyPressed(key.spec.id)
            val fillPaint = when {
                pressed -> keyPressedPaint
                key.spec.type == KeyType.ENTER -> accentKeyPaint
                key.spec.type == KeyType.SHIFT && shiftStateMachine.state == ShiftState.CAPS_LOCK -> accentKeyPaint
                key.spec.isSpecialAppearance -> specialKeyPaint
                else -> keyFillPaint
            }

            if (pressed) {
                val pressInset = 0.8f * density
                keyRectF.set(
                    key.visualLeft + pressInset,
                    key.visualTop + pressInset,
                    key.visualRight - pressInset,
                    key.visualBottom - pressInset,
                )
            } else {
                keyRectF.set(key.visualLeft, key.visualTop, key.visualRight, key.visualBottom)
            }
            val effectiveRadius = when {
                config.customCornerRadiusDp >= 0f -> cornerRadiusPx
                config.keyShapeStyle == KeyShapeStyle.PILL -> minOf(keyRectF.height(), keyRectF.width()) * 0.48f
                config.keyShapeStyle == KeyShapeStyle.CLASSIC -> 4f * density
                config.keyShapeStyle == KeyShapeStyle.ROUNDED -> 8.5f * density
                else -> 6f * density
            }

            if (drawShadow && !pressed) {
                val shadowOffset = 1.4f * density
                shadowRectF.set(
                    keyRectF.left,
                    keyRectF.top + shadowOffset,
                    keyRectF.right,
                    keyRectF.bottom + shadowOffset,
                )
                canvas.drawRoundRect(shadowRectF, effectiveRadius, effectiveRadius, keyShadowPaint)
            }

            if (drawBorders || pressed || key.spec.type == KeyType.ENTER || key.spec.type == KeyType.SPACE) {
                canvas.drawRoundRect(keyRectF, effectiveRadius, effectiveRadius, fillPaint)
                if (drawBorders && key.spec.type != KeyType.ENTER) {
                    canvas.drawRoundRect(keyRectF, effectiveRadius, effectiveRadius, keyBorderPaint)
                }
            }

            drawKeyLabel(canvas, key, uppercase)
        }
    }

    private fun drawTopStrip(canvas: Canvas) {
        // 1. Voice Locale Picker Strip (triggered by long-pressing Mic)
        if (voiceLocalePickerOpen && voiceLocaleSlots.isNotEmpty()) {
            val radius = 8f * density
            for (i in voiceLocaleSlots.indices) {
                val slot = voiceLocaleSlots[i]
                val fill = when {
                    i == pressedLocaleIndex -> keyPressedPaint
                    slot.selected -> chipPrimaryFillPaint
                    else -> chipSecondaryFillPaint
                }
                val border = if (slot.selected) chipAccentBorderPaint else chipBorderPaint
                val textPaint = if (slot.selected) chipAccentTextPaint else chipTextPaint
                val offset = if (slot.selected) chipAccentBaselineOffset else chipBaselineOffset
                canvas.drawRoundRect(slot.rect, radius, radius, fill)
                canvas.drawRoundRect(slot.rect, radius, radius, border)
                if (slot.locale == null) {
                    iconPainter.draw(
                        canvas = canvas,
                        icon = ImeVectorIcon.CLOSE_X,
                        cx = slot.rect.centerX(),
                        cy = slot.rect.centerY(),
                        sizePx = (slot.rect.height() * 0.56f).coerceIn(14f * density, 19f * density),
                        color = textPaint.color,
                    )
                } else {
                    canvas.drawText(slot.label, slot.rect.centerX(), slot.rect.centerY() - offset, textPaint)
                }
            }
            return
        }

        // 2. Suggestion / Utility / Voice Paste Chips + Always-Reachable Left > Tools Toggle
        if (!spacebarController.isScrubbing && chipSlots.isNotEmpty() && !isPasswordField) {
            val radius = 8f * density
            if (!stripToolsRect.isEmpty) {
                val toolsFill = if (activeStripToolsPointerId != MotionEvent.INVALID_POINTER_ID) {
                    keyPressedPaint
                } else {
                    chipSecondaryFillPaint
                }
                canvas.drawRoundRect(stripToolsRect, radius, radius, toolsFill)
                canvas.drawRoundRect(stripToolsRect, radius, radius, chipBorderPaint)
                iconPainter.draw(
                    canvas = canvas,
                    icon = ImeVectorIcon.TOOLS_CHEVRON,
                    cx = stripToolsRect.centerX(),
                    cy = stripToolsRect.centerY(),
                    sizePx = (stripToolsRect.height() * 0.58f).coerceIn(15f * density, 20f * density),
                    color = chipTextPaint.color,
                )
            }
            for (i in chipSlots.indices) {
                val slot = chipSlots[i]
                val isAccentKind = slot.item.kind == SuggestionKind.LANGUAGE_TOGGLE ||
                    slot.item.kind == SuggestionKind.CALCULATOR ||
                    slot.item.kind == SuggestionKind.DATE_CHIP ||
                    slot.item.kind == SuggestionKind.UNDO ||
                    slot.item.kind == SuggestionKind.VOICE_PASTE
                val fill = when {
                    i == pressedChipIndex -> keyPressedPaint
                    i == 0 && slot.item.kind == SuggestionKind.PRIMARY -> chipPrimaryFillPaint
                    isAccentKind -> chipPrimaryFillPaint
                    else -> chipSecondaryFillPaint
                }
                val border = if (i == 0 || isAccentKind) chipAccentBorderPaint else chipBorderPaint
                val textPaint = if (isAccentKind) chipAccentTextPaint else chipTextPaint
                val offset = if (isAccentKind) chipAccentBaselineOffset else chipBaselineOffset

                canvas.drawRoundRect(slot.rect, radius, radius, fill)
                canvas.drawRoundRect(slot.rect, radius, radius, border)
                canvas.drawText(slot.displayLabel, slot.rect.centerX(), slot.rect.centerY() - offset, textPaint)
            }
            return
        }

        // 3. Idle Quick Access Toolbar (crisp vector icons + যুক্ত / 123-১২৩)
        if (isToolbarInteractive() && toolbarSlots.isNotEmpty()) {
            val radius = 8f * density
            val iconSizePx = (toolbarSlots[0].rect.height() * 0.58f).coerceIn(16f * density, 21f * density)
            for (i in toolbarSlots.indices) {
                val slot = toolbarSlots[i]
                val fill = when {
                    i == pressedToolbarIndex -> keyPressedPaint
                    slot.active -> chipPrimaryFillPaint
                    else -> chipSecondaryFillPaint
                }
                val border = if (slot.active) chipAccentBorderPaint else chipBorderPaint
                val textPaint = if (slot.active) chipAccentTextPaint else chipTextPaint
                val offset = if (slot.active) chipAccentBaselineOffset else chipBaselineOffset
                val drawAlpha = if (slot.disabled) 105 else 255
                canvas.drawRoundRect(slot.rect, radius, radius, fill)
                canvas.drawRoundRect(slot.rect, radius, radius, border)
                val vector = slot.icon
                if (vector != null) {
                    iconPainter.draw(
                        canvas = canvas,
                        icon = vector,
                        cx = slot.rect.centerX(),
                        cy = slot.rect.centerY(),
                        sizePx = iconSizePx,
                        color = textPaint.color,
                        alpha = drawAlpha,
                    )
                } else {
                    val savedAlpha = textPaint.alpha
                    if (slot.disabled) textPaint.alpha = drawAlpha
                    canvas.drawText(slot.label, slot.rect.centerX(), slot.rect.centerY() - offset, textPaint)
                    if (slot.disabled) textPaint.alpha = savedAlpha
                }
            }
            return
        }

        // 4. Status / Spacebar Scrubbing / Password or Incognito Banner (with ⌄ Hide button)
        val stripCenterY = (paddingTop + toolbarBottomPx) * 0.5f
        val leftX = paddingLeft + (12f * density)
        val showRightHide = !stripHideRect.isEmpty && !spacebarController.isScrubbing
        val rightX = if (showRightHide) {
            stripHideRect.left - (8f * density)
        } else {
            width - paddingRight - (12f * density)
        }

        val dotRadius = 3.5f * density
        canvas.drawCircle(leftX + dotRadius, stripCenterY, dotRadius, accentDotPaint)

        val activeBangla = composingBangla
        val activeRaw = composingRaw

        val leftLabel = when {
            spacebarController.isScrubbing -> "◀  Moving Cursor  ▶"
            activeBangla != null -> activeBangla
            statusOverride != null -> statusOverride!!
            isPasswordField -> "Incognito • English Only"
            isIncognitoField -> "Incognito • Learning Off"
            currentPage == KeyboardPage.SYMBOLS_PRIMARY -> "Numbers & Symbols (?123)"
            currentPage == KeyboardPage.SYMBOLS_SECONDARY -> "More Symbols (=\\<)"
            inputMode == InputMode.BANGLA_PHONETIC -> "বাংলা • ফোনেটিক"
            shiftStateMachine.state == ShiftState.CAPS_LOCK -> "English • CAPS LOCK"
            else -> "English • QWERTY"
        }
        canvas.drawText(leftLabel, leftX + (14f * density), stripCenterY - stripBaselineOffset, stripTextPaint)

        val rightLabel = when {
            activeRaw != null -> activeRaw
            isPasswordField -> "Locked"
            isIncognitoField -> "No Learning"
            else -> "0% Internet"
        }
        if (rightX - (leftX + 180f * density) > 40f * density || activeRaw != null) {
            canvas.drawText(rightLabel, rightX, stripCenterY - stripSubBaselineOffset, stripSubTextPaint)
        }

        if (showRightHide) {
            val radius = 8f * density
            val hideFill = if (activeStripHidePointerId != MotionEvent.INVALID_POINTER_ID) {
                keyPressedPaint
            } else {
                chipSecondaryFillPaint
            }
            canvas.drawRoundRect(stripHideRect, radius, radius, hideFill)
            canvas.drawRoundRect(stripHideRect, radius, radius, chipBorderPaint)
            iconPainter.draw(
                canvas = canvas,
                icon = ImeVectorIcon.HIDE_KEYBOARD,
                cx = stripHideRect.centerX(),
                cy = stripHideRect.centerY(),
                sizePx = (stripHideRect.height() * 0.58f).coerceIn(15f * density, 20f * density),
                color = chipTextPaint.color,
            )
        }
    }

    private fun drawKeyLabel(canvas: Canvas, key: ComputedKey, uppercase: Boolean) {
        val keyH = (key.visualBottom - key.visualTop)
        val keyW = (key.visualRight - key.visualLeft)
        val iconSize = (minOf(keyH, keyW) * 0.52f).coerceIn(17f * density, 24f * density)

        when (key.spec.type) {
            KeyType.SHIFT -> {
                val shiftIcon = when (shiftStateMachine.state) {
                    ShiftState.CAPS_LOCK -> ImeVectorIcon.CAPS_LOCK
                    ShiftState.ONE_SHOT, ShiftState.HELD -> ImeVectorIcon.SHIFT_ON
                    ShiftState.OFF -> ImeVectorIcon.SHIFT_OFF
                }
                val color = if (shiftStateMachine.state == ShiftState.CAPS_LOCK) {
                    accentTextPaint.color
                } else if (shiftStateMachine.state != ShiftState.OFF) {
                    accentLabelTextPaint.color
                } else {
                    specialTextPaint.color
                }
                iconPainter.draw(canvas, shiftIcon, key.centerX, key.centerY, iconSize, color)
                if (shiftStateMachine.state == ShiftState.ONE_SHOT || shiftStateMachine.state == ShiftState.HELD) {
                    val dotY = key.visualBottom - (4.5f * density)
                    canvas.drawCircle(key.centerX, dotY, 2.2f * density, accentDotPaint)
                }
                return
            }

            KeyType.BACKSPACE -> {
                iconPainter.draw(canvas, ImeVectorIcon.BACKSPACE, key.centerX, key.centerY, iconSize * 1.06f, specialTextPaint.color)
                return
            }

            KeyType.ENTER -> {
                val enterIcon = when (enterAction) {
                    EnterActionType.SEARCH -> ImeVectorIcon.ENTER_SEARCH
                    EnterActionType.SEND -> ImeVectorIcon.ENTER_SEND
                    EnterActionType.DONE -> ImeVectorIcon.ENTER_DONE
                    EnterActionType.NEXT -> ImeVectorIcon.ENTER_NEXT
                    EnterActionType.PREVIOUS -> ImeVectorIcon.BACK_ARROW
                    EnterActionType.GO -> ImeVectorIcon.ENTER_GO
                    EnterActionType.NEWLINE -> ImeVectorIcon.ENTER_NEWLINE
                }
                iconPainter.draw(canvas, enterIcon, key.centerX, key.centerY, iconSize * 1.05f, accentTextPaint.color)
                return
            }

            KeyType.EMOJI -> {
                iconPainter.draw(canvas, ImeVectorIcon.EMOJI, key.centerX, key.centerY, iconSize * 0.98f, specialTextPaint.color)
                return
            }

            else -> Unit
        }

        if (key.spec.type == KeyType.SPACE && !spacebarController.isScrubbing) {
            val spaceDisplay = if (config.showEmojiKey && key.spec.primaryLabel.length > 10) {
                "বাংলা"
            } else {
                key.spec.primaryLabel
            }
            val textW = specialTextPaint.measureText(spaceDisplay)
            val globeSize = (iconSize * 0.68f).coerceIn(12f * density, 15.5f * density)
            val totalW = globeSize + (5f * density) + textW
            if (keyW > totalW + (10f * density)) {
                val startX = key.centerX - totalW * 0.5f
                iconPainter.draw(
                    canvas = canvas,
                    icon = ImeVectorIcon.GLOBE,
                    cx = startX + globeSize * 0.5f,
                    cy = key.centerY,
                    sizePx = globeSize,
                    color = specialTextPaint.color,
                    alpha = 180,
                )
                canvas.drawText(
                    spaceDisplay,
                    startX + globeSize + (5f * density) + textW * 0.5f,
                    key.centerY - specialBaselineOffset,
                    specialTextPaint,
                )
                return
            }
        }

        val label = when (key.spec.type) {
            KeyType.SPACE -> if (spacebarController.isScrubbing) "◀  •  ▶" else key.spec.primaryLabel
            else -> key.spec.effectiveLabel(uppercase)
        }

        val textPaint: Paint
        val baselineOffset: Float
        when {
            key.spec.type == KeyType.LANGUAGE_SWITCH && inputMode == InputMode.BANGLA_PHONETIC -> {
                textPaint = accentLabelTextPaint
                baselineOffset = accentLabelBaselineOffset
            }
            key.spec.isSpecialAppearance || key.spec.type == KeyType.SPACE -> {
                textPaint = specialTextPaint
                baselineOffset = specialBaselineOffset
            }
            else -> {
                textPaint = primaryTextPaint
                baselineOffset = primaryBaselineOffset
            }
        }

        canvas.drawText(label, key.centerX, key.centerY - baselineOffset, textPaint)

        val hint = key.spec.effectiveHint(uppercase)
        if (!hint.isNullOrEmpty()) {
            val hx = key.visualRight - (4.5f * density)
            val hy = key.visualTop + (11f * density)
            canvas.drawText(hint, hx, hy, hintTextPaint)
        }
    }

    private fun isKeyPressed(keyId: String): Boolean {
        for (i in 0 until activePointers.size()) {
            if (activePointers.valueAt(i).lockedKey.spec.id == keyId) return true
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionMasked = event.actionMasked
        val actionIndex = event.actionIndex

        when (actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                handlePointerDown(
                    pointerId = event.getPointerId(actionIndex),
                    x = event.getX(actionIndex),
                    y = event.getY(actionIndex),
                )
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    handlePointerMove(
                        pointerId = event.getPointerId(i),
                        x = event.getX(i),
                        y = event.getY(i),
                    )
                }
                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP -> {
                handlePointerUp(pointerId = event.getPointerId(actionIndex))
                if (actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelAllActiveInput()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handlePointerDown(pointerId: Int, x: Float, y: Float) {
        // 1. Voice Locale Picker Strip
        if (y >= paddingTop && y <= toolbarBottomPx && voiceLocalePickerOpen && voiceLocaleSlots.isNotEmpty()) {
            val idx = voiceLocaleSlots.indexOfFirst { it.rect.contains(x, y) }
            if (idx >= 0) {
                activeLocalePointerId = pointerId
                pressedLocaleIndex = idx
                feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
                invalidate()
                return
            }
        }

        // 2. Suggestion / Utility / Voice Paste Chips + Left ⊞ Tools Toggle
        if (y >= paddingTop && y <= toolbarBottomPx && chipSlots.isNotEmpty() && !isPasswordField) {
            if (!stripToolsRect.isEmpty && stripToolsRect.contains(x, y)) {
                activeStripToolsPointerId = pointerId
                feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
                invalidate()
                return
            }
            val chipIdx = chipSlots.indexOfFirst { it.rect.contains(x, y) }
            if (chipIdx >= 0) {
                activeChipPointerId = pointerId
                pressedChipIndex = chipIdx
                feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
                invalidate()
                return
            }
        }

        // 3. Idle Quick Access Toolbar
        if (y >= paddingTop && y <= toolbarBottomPx && isToolbarInteractive() && toolbarSlots.isNotEmpty()) {
            val tbIdx = toolbarSlots.indexOfFirst { it.rect.contains(x, y) }
            if (tbIdx >= 0) {
                activeToolbarPointerId = pointerId
                pressedToolbarIndex = tbIdx
                voiceLongPressTriggered = false
                feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
                if (toolbarSlots[tbIdx].action == ToolbarAction.LAUNCH_VOICE && !toolbarSlots[tbIdx].disabled) {
                    mainHandler.removeCallbacks(voiceLongPressRunnable)
                    mainHandler.postDelayed(voiceLongPressRunnable, 420L)
                }
                invalidate()
                return
            }
        }

        // 4. Status Banner Right ⌄ Hide Keyboard button
        if (y >= paddingTop && y <= toolbarBottomPx && !stripHideRect.isEmpty && stripHideRect.contains(x, y)) {
            activeStripHidePointerId = pointerId
            feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
            invalidate()
            return
        }

        // Dismiss voice locale picker if user starts typing on keys
        if (voiceLocalePickerOpen) {
            voiceLocalePickerOpen = false
        }

        val hitKey = KeyboardLayoutEngine.findKeyAt(computedKeys, x, y) ?: return
        statusOverride = null

        val uppercase = currentPage == KeyboardPage.ALPHA_QWERTY && shiftStateMachine.isUppercase
        val resolvedLabel = hitKey.spec.effectiveLabel(uppercase)
        activePointers.put(pointerId, PointerSession(pointerId, hitKey, resolvedLabel))

        feedbackController.onKeyPress(this, hitKey.spec.type, config)

        when (hitKey.spec.type) {
            KeyType.SHIFT -> {
                activeShiftPointerId = pointerId
                shiftStateMachine.onShiftPressDown(SystemClock.uptimeMillis())
            }
            KeyType.BACKSPACE -> {
                activeBackspacePointerId = pointerId
                backspaceRepeatCount = 0
                listener.onBackspace()
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                mainHandler.postDelayed(backspaceRepeatRunnable, 380L)
            }
            KeyType.SPACE -> {
                activeSpacePointerId = pointerId
                spaceLongPressTriggered = false
                spacebarController.onDown(x)
                mainHandler.removeCallbacks(spaceLongPressRunnable)
                mainHandler.postDelayed(spaceLongPressRunnable, 420L)
            }
            KeyType.CHARACTER -> {
                if (hitKey.spec.supportsPopupPreview) {
                    popupController.show(this, hitKey, resolvedLabel)
                }
            }
            else -> Unit
        }
        invalidate()
    }

    private fun handlePointerMove(pointerId: Int, x: Float, y: Float) {
        if (pointerId == activeChipPointerId ||
            pointerId == activeStripToolsPointerId ||
            pointerId == activeStripHidePointerId ||
            pointerId == activeToolbarPointerId ||
            pointerId == activeLocalePointerId
        ) {
            return
        }

        val session = activePointers.get(pointerId) ?: return

        if (pointerId == activeSpacePointerId) {
            if (spaceLongPressTriggered) return
            val steps = spacebarController.onMove(x)
            if (spacebarController.isScrubbing) {
                mainHandler.removeCallbacks(spaceLongPressRunnable)
            }
            if (steps != 0) {
                listener.onMoveCursor(steps)
                feedbackController.onCursorScrubTick(this, config)
            }
            if (spacebarController.isScrubbing) {
                invalidate()
            }
            return
        }

        if (session.lockedKey.spec.type != KeyType.CHARACTER) return

        if (session.lockedKey.containsWithHysteresis(x, y, keyHysteresisPx)) {
            return
        }

        val movedKey = KeyboardLayoutEngine.findKeyAt(computedKeys, x, y) ?: return
        if (movedKey.spec.type == KeyType.CHARACTER && movedKey.spec.id != session.lockedKey.spec.id) {
            val uppercase = currentPage == KeyboardPage.ALPHA_QWERTY && shiftStateMachine.isUppercase
            val newLabel = movedKey.spec.effectiveLabel(uppercase)
            session.lockedKey = movedKey
            session.lockedLabel = newLabel
            popupController.show(this, movedKey, newLabel)
            invalidate()
        }
    }

    private fun handlePointerUp(pointerId: Int) {
        if (pointerId == activeLocalePointerId) {
            val idx = pressedLocaleIndex
            activeLocalePointerId = MotionEvent.INVALID_POINTER_ID
            pressedLocaleIndex = -1
            voiceLocalePickerOpen = false
            if (idx in voiceLocaleSlots.indices) {
                val chosenLocale = voiceLocaleSlots[idx].locale
                if (chosenLocale != null) {
                    listener.onVoiceLocaleSelected(chosenLocale)
                }
            }
            invalidate()
            return
        }

        if (pointerId == activeStripToolsPointerId) {
            activeStripToolsPointerId = MotionEvent.INVALID_POINTER_ID
            listener.onToolbarAction(ToolbarAction.OPEN_TOOLS)
            invalidate()
            return
        }

        if (pointerId == activeStripHidePointerId) {
            activeStripHidePointerId = MotionEvent.INVALID_POINTER_ID
            listener.onHideKeyboardRequested()
            invalidate()
            return
        }

        if (pointerId == activeToolbarPointerId) {
            mainHandler.removeCallbacks(voiceLongPressRunnable)
            val idx = pressedToolbarIndex
            activeToolbarPointerId = MotionEvent.INVALID_POINTER_ID
            pressedToolbarIndex = -1
            if (!voiceLongPressTriggered && idx in toolbarSlots.indices) {
                val slot = toolbarSlots[idx]
                // Always forward to listener so locked actions in Incognito show a polite status explanation
                listener.onToolbarAction(slot.action)
            }
            voiceLongPressTriggered = false
            invalidate()
            return
        }

        if (pointerId == activeChipPointerId) {
            val idx = pressedChipIndex
            activeChipPointerId = MotionEvent.INVALID_POINTER_ID
            pressedChipIndex = -1
            if (idx in chipSlots.indices) {
                listener.onSuggestionSelected(chipSlots[idx].item)
            }
            invalidate()
            return
        }

        val session = activePointers.get(pointerId) ?: return
        activePointers.remove(pointerId)

        if (pointerId == activeBackspacePointerId) {
            stopBackspaceRepeat()
            invalidate()
            return
        }

        if (pointerId == activeShiftPointerId) {
            activeShiftPointerId = MotionEvent.INVALID_POINTER_ID
            shiftStateMachine.onShiftRelease(SystemClock.uptimeMillis())
            invalidate()
            return
        }

        if (pointerId == activeSpacePointerId) {
            mainHandler.removeCallbacks(spaceLongPressRunnable)
            activeSpacePointerId = MotionEvent.INVALID_POINTER_ID
            val wasLongPressed = spaceLongPressTriggered
            spaceLongPressTriggered = false
            val shouldCommitSpace = spacebarController.onUp()
            if (!wasLongPressed && shouldCommitSpace) {
                listener.onCommitText(" ")
            }
            invalidate()
            return
        }

        if (!hasActiveCharacterPointer()) {
            popupController.dismiss()
        }

        when (session.lockedKey.spec.type) {
            KeyType.CHARACTER -> {
                listener.onCommitText(session.lockedLabel)
                if (currentPage == KeyboardPage.ALPHA_QWERTY &&
                    session.lockedKey.spec.shiftLabel != null
                ) {
                    shiftStateMachine.onLetterTyped()
                }
            }
            KeyType.ENTER -> {
                listener.onEnter(enterAction)
            }
            KeyType.SWITCH_SYMBOLS -> {
                switchPage(KeyboardPage.SYMBOLS_PRIMARY)
            }
            KeyType.SWITCH_SYMBOLS_MORE -> {
                switchPage(KeyboardPage.SYMBOLS_SECONDARY)
            }
            KeyType.SWITCH_ALPHA -> {
                switchPage(KeyboardPage.ALPHA_QWERTY)
            }
            KeyType.LANGUAGE_SWITCH -> {
                listener.onLanguageToggleRequested()
            }
            KeyType.EMOJI -> {
                listener.onToolbarAction(ToolbarAction.OPEN_EMOJI)
            }
            KeyType.SHIFT, KeyType.BACKSPACE, KeyType.SPACE -> Unit
        }
        invalidate()
    }

    private fun switchPage(target: KeyboardPage) {
        if (currentPage == target) return
        val heightMayChange = (currentPage == KeyboardPage.ALPHA_QWERTY || target == KeyboardPage.ALPHA_QWERTY) &&
            config.showNumberRow
        currentPage = target
        popupController.dismiss()
        if (heightMayChange) {
            requestLayout()
        }
        rebuildKeyGeometry()
        invalidate()
    }

    private fun hasActiveCharacterPointer(): Boolean {
        for (i in 0 until activePointers.size()) {
            if (activePointers.valueAt(i).lockedKey.spec.type == KeyType.CHARACTER) return true
        }
        return false
    }

    private fun stopBackspaceRepeat() {
        activeBackspacePointerId = MotionEvent.INVALID_POINTER_ID
        backspaceRepeatCount = 0
        mainHandler.removeCallbacks(backspaceRepeatRunnable)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
