package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.saidur1004.kothakey.core.design.KothaKeyColorPalette
import io.github.saidur1004.kothakey.core.design.KothaKeyThemes
import io.github.saidur1004.kothakey.core.design.ThemeContrastHelper

/**
 * Lazy-initialized In-Keyboard Quick Help & Bangla Phonetic Guide panel
 * (opened via the `?` button right next to `⚙` Settings or from `⊞` Tools).
 */
class HelpPanelView(
    context: Context,
    private val onInsertSample: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private var palette: KothaKeyColorPalette = KothaKeyThemes.Dark
    private var hapticEnabled: Boolean = true

    private val headerBar = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val backButton = TextView(context)
    private val titleView = TextView(context)
    private val bodyContainer = LinearLayout(context).apply {
        orientation = VERTICAL
    }
    private val scrollView = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        addView(
            bodyContainer,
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
    }

    private fun buildHeader() {
        headerBar.setPadding(dp(6), dp(4), dp(6), dp(4))
        backButton.apply {
            text = "←"
            contentDescription = "Back to keyboard"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(18f))
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener {
                performTapFeedback()
                onClose()
            }
        }
        titleView.apply {
            text = "KothaKey Guide • ফোনেটিক ও শর্টকাট"
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13.5f))
            typeface = Typeface.DEFAULT_BOLD
        }
        headerBar.addView(backButton, LayoutParams(dp(46), ViewGroup.LayoutParams.MATCH_PARENT))
        headerBar.addView(titleView, LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
    }

    fun applyPalette(newPalette: KothaKeyColorPalette, haptic: Boolean = hapticEnabled) {
        palette = newPalette
        hapticEnabled = haptic
        setBackgroundColor(palette.keyboardBackground.toInt())
        headerBar.setBackgroundColor(palette.surfaceElevated.toInt())

        val headerText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.surfaceElevated).toInt()
        val backText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.specialKeyBackground).toInt()

        titleView.setTextColor(headerText)
        backButton.setTextColor(backText)
        backButton.background = roundedDrawable(
            fillColor = palette.specialKeyBackground.toInt(),
            strokeColor = palette.keyBorder.toInt(),
            radiusDp = 8f,
        )
        renderContent()
    }

    private fun renderContent() {
        bodyContainer.removeAllViews()
        bodyContainer.setPadding(dp(8), dp(6), dp(8), dp(10))

        val sectionColor = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyboardBackground).toInt()
        val cardText = ThemeContrastHelper.ensureReadableTextColor(palette.primaryText, palette.keyBackground).toInt()
        val cardSubText = ThemeContrastHelper.ensureReadableTextColor(palette.secondaryText, palette.keyBackground, 3.5).toInt()
        val cardAccent = ThemeContrastHelper.ensureReadableTextColor(palette.accent, palette.keyBackground).toInt()

        addSectionHeader("বাংলা ফোনেটিক (ট্যাপ করলে ইনসার্ট হবে)", sectionColor)

        val phoneticPairs = listOf(
            "kSh" to "ক্ষ",
            "jNG" to "জ্ঞ",
            "rZ" to "র‍্য",
            "rz" to "র্য",
            "t`" to "ৎ",
            ":" to "ঃ",
            "^" to "ঁ",
            "ng" to "ং",
            "R / Rh / Y" to "ড় / ঢ় / য়",
            "amra / hothat" to "আমরা / হঠাৎ",
            "chad / dukkho" to "চাঁদ / দুঃখ",
            "valobashi" to "ভালোবাসি",
        )

        var rowLayout: LinearLayout? = null
        phoneticPairs.forEachIndexed { idx, (roman, bangla) ->
            if (idx % 2 == 0) {
                rowLayout = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                }
                bodyContainer.addView(
                    rowLayout,
                    LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(5)
                    },
                )
            }
            val chip = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(7), dp(8), dp(7))
                background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 9f)
                setOnClickListener {
                    performTapFeedback()
                    val sampleToInsert = bangla.substringBefore(" / ")
                    onInsertSample(sampleToInsert)
                }
            }
            val romanTv = TextView(context).apply {
                text = roman
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11.5f))
                setTextColor(cardAccent)
                typeface = Typeface.MONOSPACE
            }
            val arrowTv = TextView(context).apply {
                text = " → "
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11f))
                setTextColor(cardSubText)
            }
            val bnTv = TextView(context).apply {
                text = bangla
                setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(13f))
                setTextColor(cardText)
                typeface = Typeface.DEFAULT_BOLD
            }
            chip.addView(romanTv)
            chip.addView(arrowTv)
            chip.addView(bnTv)
            rowLayout?.addView(
                chip,
                LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx % 2 == 1) marginStart = dp(5)
                },
            )
        }

        addSectionHeader("কিবোর্ড শর্টকাট ও টিপস", sectionColor)

        val tips = listOf(
            "🌐 Spacebar ধরে রাখুন (Long-press)" to "অন্য কিবোর্ডে (Gboard) সুইচ করুন",
            "◀▶ Spacebar স্লাইড" to "বাম বা ডানে টেনে কার্সর সূক্ষ্মভাবে সরান",
            "⊞ Quick Tools" to "Select All, Cut, Copy, Paste, Undo, Snippets ও Hide (⌄)",
            "Double Space" to "বাংলায় '।' এবং ইংরেজিতে '.' অটো বসবে",
            "=250*4+100 / aj" to "অফলাইন ক্যালকুলেটর ও আজকের তারিখ চিপ",
            "🎤 ধরে রাখুন" to "বাংলা (BD/IN) বা English ভয়েস ভাষা বদলান",
        )

        tips.forEach { (title, desc) ->
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(10), dp(7), dp(10), dp(7))
                background = roundedDrawable(palette.keyBackground.toInt(), palette.keyBorder.toInt(), 9f)
            }
            card.addView(
                TextView(context).apply {
                    text = title
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12f))
                    setTextColor(cardAccent)
                    typeface = Typeface.DEFAULT_BOLD
                },
            )
            card.addView(
                TextView(context).apply {
                    text = desc
                    setPadding(0, dp(2), 0, 0)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(11.5f))
                    setTextColor(cardText)
                },
            )
            bodyContainer.addView(
                card,
                LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(5)
                },
            )
        }
    }

    private fun addSectionHeader(label: String, color: Int) {
        val tv = TextView(context).apply {
            text = label
            setPadding(dp(2), dp(6), dp(2), dp(5))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, clampedSp(12f))
            setTextColor(color)
            typeface = Typeface.DEFAULT_BOLD
        }
        bodyContainer.addView(tv)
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
