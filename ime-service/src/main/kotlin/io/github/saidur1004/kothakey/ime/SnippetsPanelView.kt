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
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper

/**
 * Lazy-initialized Personal Quick Snippets Vault panel (pure Android View, zero Compose).
 * Auto-hidden in Password / Incognito fields.
 */
class SnippetsPanelView(
    context: Context,
    private val onInsertSnippet: (String) -> Unit,
    private val onOpenSnippetManager: () -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var hapticEnabled: Boolean = true
    private var isSensitiveField: Boolean = false
    private var snippets: List<SnippetEntity> = emptyList()

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val backButton = ImageView(context)
    private val titleTv = TextView(context)
    private val manageBtn = TextView(context)

    private val listContainer = LinearLayout(context).apply { orientation = VERTICAL }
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
                onClose()
            }
        }
        titleTv.apply {
            text = "Quick Snippets"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, dp(8), 0)
        }
        manageBtn.apply {
            text = "+ Manage"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11.5f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                performTapFeedback()
                onOpenSnippetManager()
            }
        }
        headerBar.addView(backButton, LayoutParams(dp(46), ViewGroup.LayoutParams.MATCH_PARENT))
        headerBar.addView(titleTv, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerBar.addView(manageBtn, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)))
    }

    fun updateState(newSnippets: List<SnippetEntity>, sensitiveField: Boolean) {
        snippets = newSnippets
        isSensitiveField = sensitiveField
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
        manageBtn.setTextColor(accentOnKey)
        manageBtn.background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 8f)
        renderList()
    }

    private fun renderList() {
        listContainer.removeAllViews()
        listContainer.setPadding(dp(8), dp(8), dp(8), dp(10))

        if (isSensitiveField) {
            listContainer.addView(emptyNotice("🔒 Auto-Incognito: Quick Snippets are hidden in Password / Sensitive fields."))
            return
        }

        if (snippets.isEmpty()) {
            listContainer.addView(
                emptyNotice("No Quick Snippets saved yet.\nTap '+ Manage' above to add reusable addresses, emails, or replies."),
            )
            return
        }

        snippets.forEach { snippet ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 10f)
                setOnClickListener {
                    performTapFeedback()
                    onInsertSnippet(snippet.content)
                }
            }

            val labelColor = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyBackground).toInt()
            val bodyColor = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
            val labelTv = TextView(context).apply {
                text = if (snippet.isPinned) "📌 ${snippet.label}" else snippet.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12f))
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(labelColor)
            }
            val contentTv = TextView(context).apply {
                text = snippet.content
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13.5f))
                setTextColor(bodyColor)
                setPadding(0, dp(3), 0, 0)
            }
            card.addView(labelTv)
            card.addView(contentTv)

            listContainer.addView(
                card,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(7)
                },
            )
        }
    }

    private fun emptyNotice(message: String): TextView = TextView(context).apply {
        text = message
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12.5f))
        setTextColor(palette.secondaryText.toInt())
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
