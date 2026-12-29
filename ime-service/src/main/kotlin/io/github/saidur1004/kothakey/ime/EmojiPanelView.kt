package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper
import io.github.saidur1004.kothakey.engine.suggestions.EmojiCategory
import io.github.saidur1004.kothakey.engine.suggestions.OfflineEmojiCatalog

/**
 * Lazy-initialized Lightweight Offline Emoji Picker with:
 * - Bilingual Bangla + English keyword search (in-panel mini search + quick tags — never steals host focus!)
 * - Paint.hasGlyph() support filtering to prevent missing-glyph tofu boxes on Android 8–11
 * - Recent Emojis tab (disabled in Password/Incognito fields)
 */
class EmojiPanelView(
    context: Context,
    private val onEmojiSelected: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val glyphPaint = Paint()
    private val glyphSupportCache = HashMap<String, Boolean>()

    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var hapticEnabled: Boolean = true
    private var selectedCategory: EmojiCategory = EmojiCategory.SMILEYS
    private var recentGlyphs: List<String> = emptyList()
    private var searchMode: Boolean = false
    private val searchQuery = StringBuilder()

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val backButton = ImageView(context)
    private val searchToggleBtn = ImageView(context)
    private val categoryTabViews = mutableListOf<Pair<EmojiCategory, TextView>>()

    private val searchContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        visibility = View.GONE
    }
    private val searchQueryTv = TextView(context)
    private val searchClearBtn = ImageView(context)
    private val quickTagRow = LinearLayout(context).apply { orientation = HORIZONTAL }
    private val miniKeysContainer = LinearLayout(context).apply { orientation = VERTICAL }

    private val emojiGrid = GridLayout(context).apply { columnCount = 7 }
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        addView(
            emojiGrid,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
    }

    init {
        orientation = VERTICAL
        buildHeader()
        buildSearchPanel()

        addView(headerBar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        addView(scrollView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        addView(searchContainer, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        applyPalette(palette)
        renderEmojis()
    }

    private fun buildHeader() {
        headerBar.setPadding(dp(6), dp(4), dp(6), dp(4))
        backButton.apply {
            contentDescription = "Back to keyboard"
            scaleType = ImageView.ScaleType.CENTER
            setOnClickListener {
                performTapFeedback()
                if (searchMode) {
                    toggleSearchMode(false)
                } else {
                    onClose()
                }
            }
        }
        headerBar.addView(backButton, LayoutParams(dp(44), ViewGroup.LayoutParams.MATCH_PARENT))

        searchToggleBtn.apply {
            contentDescription = "Search emojis"
            scaleType = ImageView.ScaleType.CENTER
            setOnClickListener {
                performTapFeedback()
                toggleSearchMode(!searchMode)
            }
        }
        headerBar.addView(
            searchToggleBtn,
            LayoutParams(dp(40), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginStart = dp(4) },
        )

        val tabRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tabScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabRow, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        EmojiCategory.entries.forEach { category ->
            val tab = TextView(context).apply {
                text = category.icon
                contentDescription = category.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(16f))
                setOnClickListener {
                    performTapFeedback()
                    searchMode = false
                    searchQuery.setLength(0)
                    searchContainer.visibility = View.GONE
                    selectedCategory = category
                    updateStyles()
                    renderEmojis()
                }
            }
            categoryTabViews += category to tab
            tabRow.addView(
                tab,
                LayoutParams(dp(36), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginStart = dp(2) },
            )
        }
        headerBar.addView(
            tabScroll,
            LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = dp(4) },
        )
    }

    private fun buildSearchPanel() {
        searchContainer.setPadding(dp(6), dp(4), dp(6), dp(6))

        val queryRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        searchQueryTv.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12.5f))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), dp(5), dp(10), dp(5))
        }
        searchClearBtn.apply {
            contentDescription = "Backspace search query"
            scaleType = ImageView.ScaleType.CENTER
            setOnClickListener {
                performTapFeedback()
                if (searchQuery.isNotEmpty()) {
                    searchQuery.deleteCharAt(searchQuery.lastIndex)
                    updateSearchQueryDisplay()
                    renderEmojis()
                }
            }
            setOnLongClickListener {
                performTapFeedback()
                searchQuery.setLength(0)
                updateSearchQueryDisplay()
                renderEmojis()
                true
            }
        }
        queryRow.addView(searchQueryTv, LayoutParams(0, dp(32), 1f))
        queryRow.addView(searchClearBtn, LayoutParams(dp(44), dp(32)).apply { marginStart = dp(6) })
        searchContainer.addView(queryRow)

        val quickTags = listOf("হাসি", "ভালোবাসা", "দেশ", "দোয়া", "চা", "ঈদ", "ধন্যবাদ", "ঠিক", "দুঃখ", "love", "fire")
        val tagScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(quickTagRow)
        }
        quickTags.forEach { tag ->
            val chip = TextView(context).apply {
                text = tag
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11.5f))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    performTapFeedback()
                    searchQuery.setLength(0)
                    searchQuery.append(tag)
                    updateSearchQueryDisplay()
                    renderEmojis()
                }
            }
            quickTagRow.addView(
                chip,
                LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(6)
                },
            )
        }
        searchContainer.addView(
            tagScroll,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
                bottomMargin = dp(4)
            },
        )

        val miniRows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        miniRows.forEach { letters ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
            }
            letters.forEach { ch ->
                val key = TextView(context).apply {
                    text = ch.toString()
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13f))
                    typeface = Typeface.DEFAULT_BOLD
                    setOnClickListener {
                        performTapFeedback()
                        if (searchQuery.length < 24) {
                            searchQuery.append(ch)
                            updateSearchQueryDisplay()
                            renderEmojis()
                        }
                    }
                }
                row.addView(
                    key,
                    LayoutParams(0, dp(30), 1f).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    },
                )
            }
            miniKeysContainer.addView(row)
        }
        searchContainer.addView(miniKeysContainer)
        updateSearchQueryDisplay()
    }

    private fun toggleSearchMode(enabled: Boolean) {
        searchMode = enabled
        searchContainer.visibility = if (enabled) View.VISIBLE else View.GONE
        if (!enabled) {
            searchQuery.setLength(0)
        }
        updateSearchQueryDisplay()
        updateStyles()
        renderEmojis()
    }

    private fun updateSearchQueryDisplay() {
        searchQueryTv.text = if (searchQuery.isEmpty()) {
            "Search: hashi / ভালোবাসা / দেশ / love..."
        } else {
            "🔍 $searchQuery"
        }
    }

    fun updateRecentEmojis(recent: List<String>) {
        recentGlyphs = recent
        if (selectedCategory == EmojiCategory.RECENT && !searchMode) {
            renderEmojis()
        }
    }

    fun applyPalette(newPalette: KothaKeyColorPalette, haptic: Boolean = hapticEnabled) {
        palette = newPalette
        hapticEnabled = haptic
        setBackgroundColor(palette.keyboardBackground.toInt())
        headerBar.setBackgroundColor(palette.surfaceElevated.toInt())
        searchContainer.setBackgroundColor(palette.surfaceElevated.toInt())
        updateStyles()
        renderEmojis()
    }

    fun clearCachesOnTrimMemory() {
        glyphSupportCache.clear()
        searchQuery.setLength(0)
        searchMode = false
        searchContainer.visibility = View.GONE
    }

    private fun updateStyles() {
        val backTint = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.specialKeyBackground).toInt()
        val searchTint = if (searchMode) {
            ThemeContrastHelper.ensureReadableTextColor(palette.onAccent, palette.accent).toInt()
        } else {
            ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
        }
        val keyPrimaryText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
        val keySecondaryText = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.keyBackground, 3.5).toInt()
        val keyAccentText = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyBackground).toInt()

        backButton.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.BACK_ARROW, backTint, dp(20)))
        backButton.background = roundedDrawable(palette.specialKeyBackground.toInt(), palette.keyBorder.toInt(), 8f)

        searchToggleBtn.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.ENTER_SEARCH, searchTint, dp(18)))
        searchToggleBtn.background = roundedDrawable(
            fillColor = if (searchMode) palette.accent.toInt() else palette.keyBackground.toInt(),
            strokeColor = if (searchMode) palette.accent.toInt() else palette.keyBorder.toInt(),
            radiusDp = 8f,
        )

        categoryTabViews.forEach { (cat, view) ->
            val active = !searchMode && cat == selectedCategory
            view.background = roundedDrawable(
                fillColor = if (active) palette.accent.toInt() else android.graphics.Color.TRANSPARENT,
                strokeColor = if (active) palette.accent.toInt() else android.graphics.Color.TRANSPARENT,
                radiusDp = 8f,
            )
        }

        searchQueryTv.setTextColor(if (searchQuery.isEmpty()) keySecondaryText else keyPrimaryText)
        searchQueryTv.background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 8f)
        searchClearBtn.setImageDrawable(ImeVectorIconDrawable(ImeVectorIcon.BACKSPACE, backTint, dp(18)))
        searchClearBtn.background = roundedDrawable(palette.specialKeyBackground.toInt(), palette.keyBorder.toInt(), 8f)

        for (i in 0 until quickTagRow.childCount) {
            val chip = quickTagRow.getChildAt(i) as? TextView ?: continue
            chip.setTextColor(keyAccentText)
            chip.background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 12f)
        }

        for (r in 0 until miniKeysContainer.childCount) {
            val row = miniKeysContainer.getChildAt(r) as? LinearLayout ?: continue
            for (c in 0 until row.childCount) {
                val key = row.getChildAt(c) as? TextView ?: continue
                key.setTextColor(keyPrimaryText)
                key.background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 6f)
            }
        }
    }

    private fun isGlyphSupported(glyph: String): Boolean {
        return glyphSupportCache.getOrPut(glyph) {
            runCatching { glyphPaint.hasGlyph(glyph) }.getOrDefault(true)
        }
    }

    private fun renderEmojis() {
        emojiGrid.removeAllViews()
        emojiGrid.setPadding(dp(6), dp(6), dp(6), dp(8))

        val glyphs = if (searchMode && searchQuery.isNotEmpty()) {
            OfflineEmojiCatalog.search(
                query = searchQuery.toString(),
                limit = 28,
                isGlyphSupported = ::isGlyphSupported,
            )
        } else {
            OfflineEmojiCatalog.byCategory(
                category = selectedCategory,
                recentGlyphs = recentGlyphs,
                isGlyphSupported = ::isGlyphSupported,
            )
        }

        if (glyphs.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = when {
                    searchMode -> "No matching offline emojis for \"$searchQuery\""
                    selectedCategory == EmojiCategory.RECENT -> "No recent emojis yet (disabled in Password fields)"
                    else -> "No supported emojis in this category"
                }
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12.5f))
                setTextColor(palette.secondaryText.toInt())
                setPadding(dp(12), dp(24), dp(12), dp(24))
            }
            val params = GridLayout.LayoutParams().apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                columnSpec = GridLayout.spec(0, emojiGrid.columnCount, 1f)
            }
            emojiGrid.addView(emptyTv, params)
            return
        }

        val cellHeight = if (searchMode) dp(42) else dp(46)
        glyphs.forEach { glyph ->
            val cell = TextView(context).apply {
                text = glyph
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(22f))
                setOnClickListener {
                    performTapFeedback()
                    onEmojiSelected(glyph)
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = cellHeight
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            }
            emojiGrid.addView(cell, params)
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
            if (strokeColor != android.graphics.Color.TRANSPARENT) {
                setStroke(dp(1).coerceAtLeast(1), strokeColor)
            }
        }

    private fun dp(value: Int): Int = (value * density).toInt()

    private fun clampedSp(baseSp: Float): Float {
        val currentScale = resources.configuration.fontScale.coerceAtLeast(0.5f)
        val targetScale = currentScale.coerceIn(0.85f, 1.5f)
        return baseSp * (targetScale / currentScale)
    }
}
