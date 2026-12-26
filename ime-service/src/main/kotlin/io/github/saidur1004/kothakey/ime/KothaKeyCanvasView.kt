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
import io.github.saidur1004.kothakey.core.design.KeyShapeStyle
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemeId
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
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
    }

    private val density: Float = resources.displayMetrics.density
    private val mainHandler = Handler(Looper.getMainLooper())
    private val feedbackController = KeyboardFeedbackController(context)
    private val popupController = KeyPopupPreviewController(context)
    private val shiftStateMachine = ShiftStateMachine()
    private val spacebarController = SpacebarCursorController(
        touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(10f * density),
        stepDistancePx = 14f * density,
    )

    private var config: KeyboardConfig = KeyboardConfig()
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var currentPage: KeyboardPage = KeyboardPage.ALPHA_QWERTY
    private var inputMode: InputMode = InputMode.BANGLA_PHONETIC
    private var enterAction: EnterActionType = EnterActionType.NEWLINE
    private var isSensitiveField: Boolean = false
    private var statusOverride: String? = null
    private var composingBangla: String? = null
    private var composingRaw: String? = null
    private var suggestions: List<SuggestionItem> = emptyList()

    private data class ChipSlot(
        val item: SuggestionItem,
        val rect: RectF,
        val displayLabel: String,
    )

    private var chipSlots: List<ChipSlot> = emptyList()
    private var activeChipPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var pressedChipIndex: Int = -1

    private var computedKeys: List<ComputedKey> = emptyList()
    private var toolbarBottomPx: Float = 0f

    // Reusable drawing primitives (zero allocation in onDraw)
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

    init {
        isClickable = true
        isFocusable = false
        isHapticFeedbackEnabled = true
        applyTypographyMetrics()
        applyConfig(config)
    }

    private fun applyTypographyMetrics() {
        val dm = resources.displayMetrics
        primaryTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 20f, dm)
        specialTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, dm)
        accentLabelTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, dm)
        accentTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, dm)
        hintTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 9.5f, dm)
        stripTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12.5f, dm)
        stripSubTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, dm)
        chipTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 13f, dm)
        chipAccentTextPaint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12.5f, dm)
        hairlinePaint.strokeWidth = density.coerceAtLeast(1f)
        keyBorderPaint.strokeWidth = (1f * density).coerceAtLeast(1f)
        chipBorderPaint.strokeWidth = (1f * density).coerceAtLeast(1f)
        chipAccentBorderPaint.strokeWidth = (1.1f * density).coerceAtLeast(1f)
    }

    fun applyConfig(newConfig: KeyboardConfig) {
        val heightChanged = config.heightScale != newConfig.heightScale ||
            config.showNumberRow != newConfig.showNumberRow
        config = newConfig.normalized()
        palette = KothaKeyThemes.byId(config.themeId)

        bgPaint.color = palette.keyboardBackground.toInt()
        toolbarPaint.color = palette.surfaceElevated.toInt()
        hairlinePaint.color = palette.keyBorder.toInt()
        keyFillPaint.color = palette.keyBackground.toInt()
        keyPressedPaint.color = palette.keyPressedBackground.toInt()
        specialKeyPaint.color = palette.specialKeyBackground.toInt()
        accentKeyPaint.color = palette.accent.toInt()
        keyBorderPaint.color = palette.keyBorder.toInt()
        keyShadowPaint.color = if (palette.id.isDark) 0x33000000 else 0x22000000

        // Subtle tinted fill for #1 suggestion chip
        val accentInt = palette.accent.toInt()
        chipPrimaryFillPaint.color = (accentInt and 0x00FFFFFF) or 0x26000000
        chipSecondaryFillPaint.color = palette.keyBackground.toInt()
        chipBorderPaint.color = palette.keyBorder.toInt()
        chipAccentBorderPaint.color = (accentInt and 0x00FFFFFF) or 0x80000000.toInt()

        primaryTextPaint.color = palette.primaryText.toInt()
        specialTextPaint.color = palette.primaryText.toInt()
        accentLabelTextPaint.color = accentInt
        accentTextPaint.color = palette.onAccent.toInt()
        hintTextPaint.color = palette.secondaryText.toInt()
        stripTextPaint.color = palette.primaryText.toInt()
        stripSubTextPaint.color = palette.secondaryText.toInt()
        chipTextPaint.color = palette.primaryText.toInt()
        chipAccentTextPaint.color = accentInt
        accentDotPaint.color = accentInt

        popupController.applyPalette(palette)

        if (heightChanged) {
            requestLayout()
        }
        rebuildKeyGeometry()
        rebuildSuggestionChips()
        invalidate()
    }

    fun onEditorStarted(
        mode: InputMode,
        enterActionType: EnterActionType,
        sensitiveField: Boolean,
        shouldAutoCap: Boolean,
    ) {
        cancelAllActiveInput()
        inputMode = mode
        enterAction = enterActionType
        isSensitiveField = sensitiveField
        currentPage = KeyboardPage.ALPHA_QWERTY
        shiftStateMachine.reset()
        composingBangla = null
        composingRaw = null
        suggestions = emptyList()
        chipSlots = emptyList()
        if (mode == InputMode.ENGLISH_QWERTY && config.autoCapitalize && !sensitiveField && shouldAutoCap) {
            shiftStateMachine.applyAutoCapitalize(true)
        }
        statusOverride = null
        rebuildKeyGeometry()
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
            isSensitiveField ||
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
        spacebarController.cancel()
        activeSpacePointerId = MotionEvent.INVALID_POINTER_ID
        activeShiftPointerId = MotionEvent.INVALID_POINTER_ID
        activeChipPointerId = MotionEvent.INVALID_POINTER_ID
        pressedChipIndex = -1
        activePointers.clear()
        popupController.dismiss()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        cancelAllActiveInput()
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
        rebuildKeyGeometry()
        rebuildSuggestionChips()
    }

    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(left, top, right, bottom)
        rebuildKeyGeometry()
        rebuildSuggestionChips()
    }

    private fun rebuildKeyGeometry() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        val usableHeight = (height - paddingTop - paddingBottom).toFloat()
        if (usableWidth <= 0f || usableHeight <= 0f) {
            computedKeys = emptyList()
            return
        }

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val toolbarHeightPx = (if (isLandscape) 30f else 36f) * density
        toolbarBottomPx = paddingTop + toolbarHeightPx

        val keyAreaTop = toolbarBottomPx + (4f * density)
        val keyAreaHeight = (usableHeight - toolbarHeightPx - (8f * density)).coerceAtLeast(1f)
        val rows = KeyboardLayoutEngine.buildRows(
            page = currentPage,
            showNumberRow = config.showNumberRow,
            enterAction = enterAction,
            inputMode = inputMode,
            showBanglaKeyHints = config.showBanglaKeyHints,
            useBengaliDigits = config.bengaliDigitsByDefault,
        )

        computedKeys = KeyboardLayoutEngine.computeKeyRects(
            rows = rows,
            page = currentPage,
            showNumberRow = config.showNumberRow,
            leftPx = paddingLeft.toFloat(),
            topPx = keyAreaTop,
            widthPx = usableWidth,
            heightPx = keyAreaHeight,
            keyGapHPx = 5f * density,
            keyGapVPx = 7f * density,
        )
    }

    private fun rebuildSuggestionChips() {
        val usableWidth = (width - paddingLeft - paddingRight).toFloat()
        if (suggestions.isEmpty() || usableWidth <= 0f || toolbarBottomPx <= paddingTop) {
            chipSlots = emptyList()
            return
        }

        val horizontalPad = 8f * density
        val gap = 6f * density
        val verticalMargin = 4f * density
        val count = suggestions.size
        val totalGaps = gap * (count - 1)
        val slotWidth = ((usableWidth - horizontalPad * 2f - totalGaps) / count).coerceAtLeast(40f * density)
        val top = paddingTop + verticalMargin
        val bottom = (toolbarBottomPx - verticalMargin).coerceAtLeast(top + 10f)

        val slots = ArrayList<ChipSlot>(count)
        var left = paddingLeft + horizontalPad
        for (i in 0 until count) {
            val item = suggestions[i]
            val rect = RectF(left, top, left + slotWidth, bottom)
            val rawLabel = when {
                item.kind == SuggestionKind.UNDO -> "↩ Undo"
                item.badgeLabel != null -> "${item.badgeLabel} ${item.text}"
                else -> item.text
            }
            val paint = if (item.kind == SuggestionKind.LANGUAGE_TOGGLE ||
                item.kind == SuggestionKind.CALCULATOR ||
                item.kind == SuggestionKind.UNDO
            ) {
                chipAccentTextPaint
            } else {
                chipTextPaint
            }
            val maxTextWidth = (slotWidth - 12f * density).coerceAtLeast(16f * density)
            val ellipsized = ellipsizeToWidth(rawLabel, paint, maxTextWidth)
            slots += ChipSlot(item = item, rect = rect, displayLabel = ellipsized)
            left += slotWidth + gap
        }
        chipSlots = slots
    }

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
        val cornerRadiusPx = config.keyShapeStyle.cornerRadiusDp * density
        val drawBorders = config.keyShapeStyle != KeyShapeStyle.BORDERLESS
        val drawShadow = drawBorders && palette.id != KothaKeyThemeId.OLED_TRUE_BLACK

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

            keyRectF.set(key.visualLeft, key.visualTop, key.visualRight, key.visualBottom)
            val effectiveRadius = if (config.keyShapeStyle == KeyShapeStyle.PILL) {
                (keyRectF.height() * 0.45f).coerceAtMost(cornerRadiusPx)
            } else {
                cornerRadiusPx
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
        if (!spacebarController.isScrubbing && chipSlots.isNotEmpty() && !isSensitiveField) {
            val radius = 8f * density
            for (i in chipSlots.indices) {
                val slot = chipSlots[i]
                val isAccentKind = slot.item.kind == SuggestionKind.LANGUAGE_TOGGLE ||
                    slot.item.kind == SuggestionKind.CALCULATOR ||
                    slot.item.kind == SuggestionKind.DATE_CHIP ||
                    slot.item.kind == SuggestionKind.UNDO
                val fill = when {
                    i == pressedChipIndex -> keyPressedPaint
                    i == 0 && slot.item.kind == SuggestionKind.PRIMARY -> chipPrimaryFillPaint
                    isAccentKind -> chipPrimaryFillPaint
                    else -> chipSecondaryFillPaint
                }
                val border = if (i == 0 || isAccentKind) chipAccentBorderPaint else chipBorderPaint
                val textPaint = if (isAccentKind) chipAccentTextPaint else chipTextPaint

                canvas.drawRoundRect(slot.rect, radius, radius, fill)
                canvas.drawRoundRect(slot.rect, radius, radius, border)
                val baseline = slot.rect.centerY() - ((textPaint.descent() + textPaint.ascent()) * 0.5f)
                canvas.drawText(slot.displayLabel, slot.rect.centerX(), baseline, textPaint)
            }
            return
        }

        val stripCenterY = (paddingTop + toolbarBottomPx) * 0.5f
        val leftX = paddingLeft + (14f * density)
        val rightX = width - paddingRight - (14f * density)

        val dotRadius = 3.5f * density
        canvas.drawCircle(leftX + dotRadius, stripCenterY, dotRadius, accentDotPaint)

        val activeBangla = composingBangla
        val activeRaw = composingRaw

        val leftLabel = when {
            spacebarController.isScrubbing -> "◀  Moving Cursor  ▶"
            activeBangla != null -> activeBangla
            statusOverride != null -> statusOverride!!
            isSensitiveField -> "Incognito • English Only"
            currentPage == KeyboardPage.SYMBOLS_PRIMARY -> "Numbers & Symbols (?123)"
            currentPage == KeyboardPage.SYMBOLS_SECONDARY -> "More Symbols (=\\<)"
            inputMode == InputMode.BANGLA_PHONETIC -> "বাংলা • ফোনেটিক"
            shiftStateMachine.state == ShiftState.CAPS_LOCK -> "English • CAPS LOCK"
            else -> "English • QWERTY"
        }
        val baseline = stripCenterY - ((stripTextPaint.descent() + stripTextPaint.ascent()) * 0.5f)
        canvas.drawText(leftLabel, leftX + (14f * density), baseline, stripTextPaint)

        val rightLabel = when {
            activeRaw != null -> activeRaw
            isSensitiveField -> "No Learning"
            else -> "0% Internet"
        }
        val rightBaseline = stripCenterY - ((stripSubTextPaint.descent() + stripSubTextPaint.ascent()) * 0.5f)
        canvas.drawText(rightLabel, rightX, rightBaseline, stripSubTextPaint)
    }

    private fun drawKeyLabel(canvas: Canvas, key: ComputedKey, uppercase: Boolean) {
        val label = when (key.spec.type) {
            KeyType.SHIFT -> when (shiftStateMachine.state) {
                ShiftState.CAPS_LOCK -> "⇪"
                ShiftState.ONE_SHOT, ShiftState.HELD -> "⬆"
                ShiftState.OFF -> "⇧"
            }
            KeyType.SPACE -> if (spacebarController.isScrubbing) "◀  •  ▶" else key.spec.primaryLabel
            else -> key.spec.effectiveLabel(uppercase)
        }

        val textPaint = when {
            key.spec.type == KeyType.ENTER -> accentTextPaint
            key.spec.type == KeyType.SHIFT && shiftStateMachine.state == ShiftState.CAPS_LOCK -> accentTextPaint
            key.spec.type == KeyType.LANGUAGE_SWITCH && inputMode == InputMode.BANGLA_PHONETIC -> accentLabelTextPaint
            key.spec.isSpecialAppearance || key.spec.type == KeyType.SPACE -> specialTextPaint
            else -> primaryTextPaint
        }

        val baseline = key.centerY - ((textPaint.descent() + textPaint.ascent()) * 0.5f)
        canvas.drawText(label, key.centerX, baseline, textPaint)

        val hint = key.spec.effectiveHint(uppercase)
        if (!hint.isNullOrEmpty()) {
            val hx = key.visualRight - (4.5f * density)
            val hy = key.visualTop + (11f * density)
            canvas.drawText(hint, hx, hy, hintTextPaint)
        }

        if (key.spec.type == KeyType.SHIFT &&
            (shiftStateMachine.state == ShiftState.ONE_SHOT || shiftStateMachine.state == ShiftState.HELD)
        ) {
            val dotY = key.visualBottom - (5f * density)
            canvas.drawCircle(key.centerX, dotY, 2.2f * density, accentDotPaint)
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
        // Check Suggestion Strip chips first
        if (y >= paddingTop && y <= toolbarBottomPx && chipSlots.isNotEmpty() && !isSensitiveField) {
            val chipIdx = chipSlots.indexOfFirst { it.rect.contains(x, y) }
            if (chipIdx >= 0) {
                activeChipPointerId = pointerId
                pressedChipIndex = chipIdx
                feedbackController.onKeyPress(this, KeyType.CHARACTER, config)
                invalidate()
                return
            }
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
                spacebarController.onDown(x)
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
        if (pointerId == activeChipPointerId) return

        val session = activePointers.get(pointerId) ?: return

        if (pointerId == activeSpacePointerId) {
            val steps = spacebarController.onMove(x)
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
            activeSpacePointerId = MotionEvent.INVALID_POINTER_ID
            val shouldCommitSpace = spacebarController.onUp()
            if (shouldCommitSpace) {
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
