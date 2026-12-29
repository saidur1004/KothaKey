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
 * Lazy-initialized Visual Juktakkhor & Kar-Fola Quick Drawer (pure Android View, zero Compose).
 * Displays common Bangla conjuncts grouped by category with phonetic hints (kSh, jNG, rZ...).
 */
class JuktakkhorPanelView(
    context: Context,
    private val onInsertText: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var selectedCategory: String = JuktakkhorCatalog.CAT_POPULAR
    private var hapticEnabled: Boolean = true

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val tabViews = mutableListOf<Pair<String, TextView>>()
    private val backButton = ImageView(context)
    private val gridLayout = GridLayout(context).apply {
        columnCount = 4
    }
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        addView(
            gridLayout,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    init {
        orientation = VERTICAL
        buildHeader()
        addView(
            headerBar,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)),
        )
        addView(
            scrollView,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        applyPalette(palette)
        renderGrid()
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
        headerBar.addView(backButton, LayoutParams(dp(46), ViewGroup.LayoutParams.MATCH_PARENT))

        JuktakkhorCatalog.categories.forEach { category ->
            val tab = TextView(context).apply {
                text = category
                gravity = Gravity.CENTER
                maxLines = 1
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12f))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(4), dp(4), dp(4), dp(4))
                setOnClickListener {
                    performTapFeedback()
                    selectedCategory = category
                    updateHeaderStyles()
                    renderGrid()
                }
            }
            tabViews += category to tab
            headerBar.addView(
                tab,
                LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(4)
                },
            )
        }
    }

    fun applyPalette(newPalette: KothaKeyColorPalette, haptic: Boolean = hapticEnabled) {
        palette = newPalette
        hapticEnabled = haptic
        setBackgroundColor(palette.keyboardBackground.toInt())
        headerBar.setBackgroundColor(palette.surfaceElevated.toInt())
        updateHeaderStyles()
        renderGrid()
    }

    private fun updateHeaderStyles() {
        val backTint = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.specialKeyBackground).toInt()
        val activeText = ThemeContrastHelper.ensureReadableTextColor(palette.onAccent, palette.accent).toInt()
        val idleText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()

        backButton.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.BACK_ARROW, backTint, dp(20)))
        backButton.background = roundedDrawable(
            fillColor = palette.specialKeyBackground.toInt(),
            strokeColor = palette.keyBorder.toInt(),
            radiusDp = 8f,
        )
        tabViews.forEach { (cat, view) ->
            val active = cat == selectedCategory
            view.setTextColor(if (active) activeText else idleText)
            view.background = roundedDrawable(
                fillColor = if (active) palette.accent.toInt() else palette.keyBackground.toInt(),
                strokeColor = if (active) palette.accent.toInt() else palette.keyBorder.toInt(),
                radiusDp = 8f,
            )
        }
    }

    private fun renderGrid() {
        gridLayout.removeAllViews()
        gridLayout.setPadding(dp(6), dp(6), dp(6), dp(8))
        val tiles = JuktakkhorCatalog.tilesFor(selectedCategory)
        val margin = dp(3)

        tiles.forEach { tile ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(3), dp(4), dp(4))
                background = roundedDrawable(
                    fillColor = palette.keyBackground.toInt(),
                    strokeColor = palette.keyBorder.toInt(),
                    radiusDp = 10f,
                )
                contentDescription = "${tile.glyph} (${tile.phoneticHint})"
                setOnClickListener {
                    performTapFeedback()
                    onInsertText(tile.glyph)
                }
            }

            val glyphTv = TextView(context).apply {
                text = tile.glyph
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(19f))
                setTextColor(palette.primaryText.toInt())
                typeface = Typeface.DEFAULT_BOLD
            }
            val hintTv = TextView(context).apply {
                text = tile.phoneticHint
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(9.5f))
                setTextColor(palette.accent.toInt())
                setPadding(0, dp(2), 0, 0)
            }
            card.addView(glyphTv)
            card.addView(hintTv)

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
