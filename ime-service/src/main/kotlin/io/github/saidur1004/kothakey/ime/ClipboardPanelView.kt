package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.saidur1004.kothakey.core.data.ClipboardPrivacyGuard
import io.github.saidur1004.kothakey.core.data.db.ClipboardClipEntity
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper

/**
 * Lazy-initialized OTP-Safe Ephemeral & Pinned Clipboard Manager panel.
 * Supports 1-tap paste, Pin/Unpin, Delete, Clear All (2-tap confirm), content type badges,
 * and 1-tap Bengali/English digit conversion (০–৯ ↔ 0–9).
 */
class ClipboardPanelView(
    context: Context,
    private val onPasteClip: (String) -> Unit,
    private val onTogglePin: (ClipboardClipEntity) -> Unit,
    private val onDeleteClip: (Long) -> Unit,
    private val onClearAll: () -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var hapticEnabled: Boolean = true
    private var isSensitiveField: Boolean = false
    private var clips: List<ClipboardClipEntity> = emptyList()
    private var armedClearAll: Boolean = false

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val backButton = ImageView(context)
    private val titleTv = TextView(context)
    private val clearAllBtn = TextView(context)

    private val listContainer = LinearLayout(context).apply {
        orientation = VERTICAL
    }
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        addView(
            listContainer,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    init {
        orientation = VERTICAL
        buildHeader()
        addView(headerBar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        addView(scrollView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        applyPalette(palette)
        renderList()
    }

    private fun buildHeader() {
        headerBar.setPadding(dp(6), dp(4), dp(8), dp(4))
        backButton.apply {
            contentDescription = "Back to keyboard"
            scaleType = ImageView.ScaleType.CENTER
            setOnClickListener {
                performTapFeedback()
                armedClearAll = false
                onClose()
            }
        }
        titleTv.apply {
            text = "Clipboard • OTP-Safe"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, dp(8), 0)
        }
        clearAllBtn.apply {
            text = "Clear"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11.5f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                performTapFeedback()
                if (!armedClearAll) {
                    armedClearAll = true
                    text = "Confirm?"
                } else {
                    armedClearAll = false
                    text = "Clear"
                    onClearAll()
                }
            }
        }
        headerBar.addView(backButton, LayoutParams(dp(46), ViewGroup.LayoutParams.MATCH_PARENT))
        headerBar.addView(titleTv, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerBar.addView(clearAllBtn, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)))
    }

    fun updateState(newClips: List<ClipboardClipEntity>, sensitiveField: Boolean) {
        clips = newClips
        isSensitiveField = sensitiveField
        armedClearAll = false
        clearAllBtn.text = "Clear"
        renderList()
    }

    fun applyPalette(newPalette: KothaKeyColorPalette, haptic: Boolean = hapticEnabled) {
        palette = newPalette
        hapticEnabled = haptic
        setBackgroundColor(palette.keyboardBackground.toInt())
        headerBar.setBackgroundColor(palette.surfaceElevated.toInt())
        val backTint = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.specialKeyBackground).toInt()
        val headerText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.surfaceElevated).toInt()
        val accentOnKey = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyBackground).toInt()
        backButton.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.BACK_ARROW, backTint, dp(20)))
        backButton.background = roundedDrawable(palette.specialKeyBackground.toInt(), palette.keyBorder.toInt(), 8f)
        titleTv.setTextColor(headerText)
        clearAllBtn.setTextColor(accentOnKey)
        clearAllBtn.background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 8f)
        renderList()
    }

    private fun renderList() {
        listContainer.removeAllViews()
        listContainer.setPadding(dp(8), dp(8), dp(8), dp(10))

        if (isSensitiveField) {
            listContainer.addView(emptyNotice("🔒 Auto-Incognito: Clipboard is locked in Password / OTP fields."))
            return
        }

        if (clips.isEmpty()) {
            listContainer.addView(
                emptyNotice("No saved clips yet.\nCopied text appears here automatically (OTPs & sensitive clips are skipped)."),
            )
            return
        }

        clips.forEach { clip ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 10f)
                setOnClickListener {
                    performTapFeedback()
                    onPasteClip(clip.text)
                }
            }

            val topRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val badgeText = buildString {
                if (clip.isPinned) append("📌 ")
                append(clip.contentType)
            }
            val badgeColor = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyBackground).toInt()
            val bodyColor = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
            val badgeTv = TextView(context).apply {
                text = badgeText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(10f))
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(badgeColor)
            }
            topRow.addView(badgeTv, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            if (ClipboardPrivacyGuard.hasAnyDigits(clip.text)) {
                val convertBtn = actionChip("০–৯↔0–9") {
                    performTapFeedback()
                    val converted = ClipboardPrivacyGuard.toggleDigitsBengaliAscii(clip.text)
                    onPasteClip(converted)
                }
                topRow.addView(convertBtn, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(6) })
            }

            val pinBtn = actionChip(if (clip.isPinned) "Unpin" else "Pin") {
                performTapFeedback()
                onTogglePin(clip)
            }
            topRow.addView(pinBtn, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)).apply { marginEnd = dp(6) })

            val delBtn = actionChip("✕") {
                performTapFeedback()
                onDeleteClip(clip.id)
            }
            topRow.addView(delBtn, LayoutParams(dp(28), dp(26)))

            val textTv = TextView(context).apply {
                text = clip.text
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13.5f))
                setTextColor(bodyColor)
                setPadding(0, dp(5), 0, 0)
            }

            card.addView(topRow)
            card.addView(textTv)

            listContainer.addView(
                card,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(7)
                },
            )
        }
    }

    private fun actionChip(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(10.5f))
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.surfaceElevated).toInt())
        setPadding(dp(8), dp(2), dp(8), dp(2))
        background = roundedDrawable(palette.surfaceElevated.toInt(), palette.keyBorder.toInt(), 7f)
        setOnClickListener { onClick() }
    }

    private fun emptyNotice(message: String): TextView = TextView(context).apply {
        text = message
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12.5f))
        setTextColor(ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.keyboardBackground, 3.5).toInt())
        setPadding(dp(16), dp(36), dp(16), dp(36))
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
