package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper

/**
 * Lazy-initialized Quick Tools & Editing Shortcuts panel (pure Android View, zero Compose).
 *
 * Reachable anytime via `⊞` (idle toolbar) or `>` (suggestion strip while typing).
 * Exposes 1-tap access to:
 * - Row 1: Select All, Cut, Copy, Paste, Undo
 * - Row 2: Clipboard, Emoji, Juktakkhor, Snippets, ১২৩/123
 * - Row 3: Voice Mic, Switch IME (🌐), Help (?), Settings (⚙), Hide (⌄)
 */
class ToolsPanelView(
    context: Context,
    private val onEditAction: (QuickEditAction) -> Unit,
    private val onOpenClipboard: () -> Unit,
    private val onOpenEmoji: () -> Unit,
    private val onOpenJuktakkhor: () -> Unit,
    private val onOpenSnippets: () -> Unit,
    private val onToggleDigits: () -> Unit,
    private val onLaunchVoice: () -> Unit,
    private val onOpenHelp: () -> Unit,
    private val onOpenSettings: () -> Unit,
    private val onSwitchIme: () -> Unit,
    private val onHideKeyboard: () -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private data class ToolTile(
        val icon: ImeVectorIcon?,
        val textIcon: String? = null,
        val label: String,
        val accent: Boolean = false,
        val sensitiveLocked: Boolean = false,
        val onClick: () -> Unit,
    )

    private val density = resources.displayMetrics.density
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var hapticEnabled: Boolean = true
    private var isSensitiveField: Boolean = false
    private var bengaliDigitsEnabled: Boolean = false
    private var selectionModeActive: Boolean = false

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val backButton = ImageView(context)
    private val titleView = TextView(context)
    private val hideHeaderButton = TextView(context)
    private val gridLayout = GridLayout(context).apply {
        columnCount = 5
    }
    private val tipView = TextView(context)
    private val contentColumn = LinearLayout(context).apply {
        orientation = VERTICAL
    }
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        addView(
            contentColumn,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    init {
        orientation = VERTICAL
        buildHeader()
        contentColumn.addView(
            gridLayout,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        tipView.apply {
            text = "Tip: Spacebar ধরে রাখুন অন্য কিবোর্ডে (Gboard) যেতে • স্লাইড করে কার্সর সরান"
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(4), dp(10), dp(8))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(10.5f))
        }
        contentColumn.addView(
            tipView,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )

        addView(
            headerBar,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)),
        )
        addView(
            scrollView,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        applyPalette(palette)
    }

    private fun buildHeader() {
        headerBar.setPadding(dp(6), dp(4), dp(6), dp(4))
        backButton.apply {
            contentDescription = "Back to keyboard"
            scaleType = ImageView.ScaleType.CENTER
            setOnClickListener {
                performTapFeedback()
                onClose()
            }
        }
        titleView.apply {
            text = "Quick Tools • এডিট ও শর্টকাট"
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13.5f))
            typeface = Typeface.DEFAULT_BOLD
        }
        hideHeaderButton.apply {
            text = "Hide"
            contentDescription = "Hide keyboard"
            gravity = Gravity.CENTER
            compoundDrawablePadding = dp(5)
            setPadding(dp(12), dp(4), dp(14), dp(4))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12.5f))
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener {
                performTapFeedback()
                onHideKeyboard()
            }
        }

        headerBar.addView(backButton, LayoutParams(dp(46), ViewGroup.LayoutParams.MATCH_PARENT))
        headerBar.addView(titleView, LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        headerBar.addView(hideHeaderButton, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    fun updateSensitiveState(sensitive: Boolean) {
        if (isSensitiveField == sensitive) return
        isSensitiveField = sensitive
        renderTiles()
    }

    fun updateDigitMode(bengaliDigits: Boolean) {
        if (bengaliDigitsEnabled == bengaliDigits) return
        bengaliDigitsEnabled = bengaliDigits
        renderTiles()
    }

    fun updateSelectionMode(active: Boolean) {
        if (selectionModeActive == active) return
        selectionModeActive = active
        renderTiles()
    }

    fun applyPalette(newPalette: KothaKeyColorPalette, haptic: Boolean = hapticEnabled) {
        palette = newPalette
        hapticEnabled = haptic
        setBackgroundColor(palette.keyboardBackground.toInt())
        headerBar.setBackgroundColor(palette.surfaceElevated.toInt())

        val headerText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.surfaceElevated).toInt()
        val backText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.specialKeyBackground).toInt()
        val hideText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
        val tipText = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.keyboardBackground, 3.5).toInt()

        titleView.setTextColor(headerText)
        tipView.setTextColor(tipText)
        backButton.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.BACK_ARROW, backText, dp(20)))
        backButton.background = roundedDrawable(
            fillColor = palette.specialKeyBackground.toInt(),
            strokeColor = palette.keyBorder.toInt(),
            radiusDp = 8f,
        )
        hideHeaderButton.setTextColor(hideText)
        hideHeaderButton.setCompoundDrawablesWithIntrinsicBounds(
            ImeVectorIconDrawable(ImeVectorIcon.HIDE_KEYBOARD, hideText, dp(16)),
            null,
            null,
            null,
        )
        hideHeaderButton.background = roundedDrawable(
            fillColor = palette.keyBackground.toInt(),
            strokeColor = palette.keyBorder.toInt(),
            radiusDp = 8f,
        )
        renderTiles()
    }

    private fun renderTiles() {
        gridLayout.removeAllViews()
        gridLayout.setPadding(dp(6), dp(6), dp(6), dp(4))

        val tiles = listOf(
            // Row 1: Primary 1-tap Editing (always visible at top!)
            ToolTile(ImeVectorIcon.SELECT_ALL, label = "Select All", onClick = { onEditAction(QuickEditAction.SELECT_ALL) }),
            ToolTile(
                ImeVectorIcon.SELECT_RANGE,
                label = if (selectionModeActive) "Selecting" else "Select",
                accent = selectionModeActive,
                onClick = { onEditAction(QuickEditAction.TOGGLE_SELECT) },
            ),
            ToolTile(ImeVectorIcon.CUT, label = "Cut", onClick = { onEditAction(QuickEditAction.CUT) }),
            ToolTile(ImeVectorIcon.COPY, label = "Copy", onClick = { onEditAction(QuickEditAction.COPY) }),
            ToolTile(ImeVectorIcon.PASTE, label = "Paste", onClick = { onEditAction(QuickEditAction.PASTE) }),
            // Row 2: Precision Arrow Navigation & Undo
            ToolTile(ImeVectorIcon.ARROW_LEFT, label = "Left", onClick = { onEditAction(QuickEditAction.MOVE_LEFT) }),
            ToolTile(ImeVectorIcon.ARROW_UP, label = "Up", onClick = { onEditAction(QuickEditAction.MOVE_UP) }),
            ToolTile(ImeVectorIcon.ARROW_DOWN, label = "Down", onClick = { onEditAction(QuickEditAction.MOVE_DOWN) }),
            ToolTile(ImeVectorIcon.ARROW_RIGHT, label = "Right", onClick = { onEditAction(QuickEditAction.MOVE_RIGHT) }),
            ToolTile(ImeVectorIcon.UNDO, label = "Undo", onClick = { onEditAction(QuickEditAction.UNDO) }),
            // Row 3: Line Start/End & Rich Utility Drawers
            ToolTile(ImeVectorIcon.MOVE_START, label = "Start", onClick = { onEditAction(QuickEditAction.MOVE_START) }),
            ToolTile(ImeVectorIcon.MOVE_END, label = "End", onClick = { onEditAction(QuickEditAction.MOVE_END) }),
            ToolTile(ImeVectorIcon.CLIPBOARD, label = "Clipboard", sensitiveLocked = isSensitiveField, onClick = onOpenClipboard),
            ToolTile(ImeVectorIcon.EMOJI, label = "Emoji", onClick = onOpenEmoji),
            ToolTile(null, textIcon = "যুক্ত", label = "Conjuncts", onClick = onOpenJuktakkhor),
            // Row 4: Snippets, Digits, Voice, Switch IME & Settings
            ToolTile(ImeVectorIcon.SNIPPETS, label = "Snippets", sensitiveLocked = isSensitiveField, onClick = onOpenSnippets),
            ToolTile(
                null,
                textIcon = if (bengaliDigitsEnabled) "১২৩" else "123",
                label = "Digits",
                accent = bengaliDigitsEnabled,
                onClick = onToggleDigits,
            ),
            ToolTile(ImeVectorIcon.MIC, label = "Voice", sensitiveLocked = isSensitiveField, onClick = onLaunchVoice),
            ToolTile(ImeVectorIcon.GLOBE, label = "Switch IME", accent = true, onClick = onSwitchIme),
            ToolTile(ImeVectorIcon.SETTINGS, label = "Settings", onClick = onOpenSettings),
        )

        val margin = dp(3)
        val accentTintBg = ThemeContrastHelper.blendOverOpaque(
            (palette.accent and 0x00FFFFFFL) or 0x28000000L,
            palette.keyboardBackground,
        )
        val accentFg = ThemeContrastHelper.ensureReadableTextColor(palette.accent, accentTintBg).toInt()
        val normalFg = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
        val mutedFg = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.specialKeyBackground, 3.0).toInt()

        tiles.forEach { tile ->
            val bgColor = when {
                tile.sensitiveLocked -> palette.specialKeyBackground.toInt()
                tile.accent -> accentTintBg.toInt()
                else -> palette.keyBackground.toInt()
            }
            val borderColor = if (tile.accent && !tile.sensitiveLocked) {
                ((palette.accent and 0x00FFFFFFL) or 0x80000000L).toInt()
            } else {
                palette.keyBorder.toInt()
            }
            val textColor = when {
                tile.sensitiveLocked -> mutedFg
                tile.accent -> accentFg
                else -> normalFg
            }

            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(5), dp(2), dp(5))
                background = roundedDrawable(bgColor, borderColor, 10f)
                contentDescription = tile.label
                alpha = if (tile.sensitiveLocked) 0.55f else 1f
                setOnClickListener {
                    performTapFeedback()
                    tile.onClick()
                }
            }

            if (tile.icon != null) {
                val iconIv = ImageView(context).apply {
                    setImageDrawable(ImeVectorIconDrawable(tile.icon, textColor, dp(20)))
                    scaleType = ImageView.ScaleType.CENTER
                }
                card.addView(iconIv, LayoutParams(dp(22), dp(22)))
            } else {
                val iconTv = TextView(context).apply {
                    text = tile.textIcon.orEmpty()
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13.5f))
                    setTextColor(textColor)
                    typeface = Typeface.DEFAULT_BOLD
                }
                card.addView(iconTv, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(22)))
            }
            val labelTv = TextView(context).apply {
                text = tile.label
                gravity = Gravity.CENTER
                maxLines = 1
                includeFontPadding = false
                setPadding(0, dp(3), 0, 0)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(10f))
                setTextColor(textColor)
                typeface = Typeface.DEFAULT_BOLD
            }
            card.addView(labelTv)

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(52)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(margin, margin, margin, margin)
            }
            gridLayout.addView(card, params)
        }
    }

    private fun performTapFeedback() {
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun roundedDrawable(fillColor: Int, strokeColor: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = radiusDp * density
            setStroke(dp(1).coerceAtLeast(1), strokeColor)
        }

    private fun dp(value: Int): Int = (value * density).toInt()

    private fun clampedSp(baseSp: Float): Float {
        val currentScale = resources.configuration.fontScale.coerceAtLeast(0.5f)
        val targetScale = currentScale.coerceIn(0.85f, 1.5f)
        return baseSp * (targetScale / currentScale)
    }
}
