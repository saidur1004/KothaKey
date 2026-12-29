package io.github.saidur1004.kothakey.ime

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import io.github.saidur1004.kothakey.core.data.KeyboardConfig
import io.github.saidur1004.kothakey.core.data.db.ClipboardClipEntity
import io.github.saidur1004.kothakey.core.data.db.SnippetEntity
import io.github.saidur1004.kothakey.core.design.DynamicThemeResolver

/**
 * Fixed-height root container for KothaKey InputMethodService.
 *
 * Guarantees:
 * - Zero layout height jumps when switching between KEYBOARD, JUKTAKKHOR, EMOJI, CLIPBOARD, SNIPPETS
 *   because KothaKeyCanvasView remains measured (INVISIBLE while a sub-panel overlays the exact same bounds).
 * - Lazy instantiation of all 4 sub-panels (zero memory/view overhead at startup until first tapped).
 * - Releases unused/hidden sub-panel views and caches on onTrimMemory().
 */
class KothaKeyImeHostView(
    context: Context,
    keyboardListener: KothaKeyCanvasView.KeyboardActionListener,
    private val panelCallbacks: PanelCallbacks,
) : FrameLayout(context) {

    interface PanelCallbacks {
        fun onPanelInsertText(text: String)
        fun onPanelEmojiSelected(emoji: String)
        fun onPanelClipboardPinToggle(clip: ClipboardClipEntity)
        fun onPanelClipboardDelete(id: Long)
        fun onPanelClipboardClearAll()
        fun onPanelOpenSnippetManager()
        fun onPanelEditAction(action: QuickEditAction)
        fun onPanelOpenClipboard()
        fun onPanelOpenEmoji()
        fun onPanelOpenJuktakkhor()
        fun onPanelOpenSnippets()
        fun onPanelToggleDigits()
        fun onPanelLaunchVoice()
        fun onPanelOpenHelp()
        fun onPanelOpenTools()
        fun onPanelOpenSettings()
        fun onPanelSwitchIme()
        fun onPanelHideKeyboard()
        fun onPanelCloseRequested()
    }

    val canvasView: KothaKeyCanvasView = KothaKeyCanvasView(context, keyboardListener)
    private val subPanelSlot: FrameLayout = FrameLayout(context).apply {
        visibility = View.GONE
    }

    private var juktakkhorPanel: JuktakkhorPanelView? = null
    private var emojiPanel: EmojiPanelView? = null
    private var clipboardPanel: ClipboardPanelView? = null
    private var snippetsPanel: SnippetsPanelView? = null
    private var toolsPanel: ToolsPanelView? = null
    private var helpPanel: HelpPanelView? = null

    private var currentConfig: KeyboardConfig = KeyboardConfig()
    private var currentPanel: ImePanel = ImePanel.KEYBOARD
    private var currentSensitiveField: Boolean = false
    private var latestClips: List<ClipboardClipEntity> = emptyList()
    private var latestSnippets: List<SnippetEntity> = emptyList()
    private var latestRecentEmojis: List<String> = emptyList()

    init {
        addView(
            canvasView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT),
        )
        addView(
            subPanelSlot,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Strictly lock host & all sub-panels (including Emoji Search) to canvasView's exact height.
        measureChild(canvasView, widthMeasureSpec, heightMeasureSpec)
        val lockedWidth = canvasView.measuredWidth
        val lockedHeight = canvasView.measuredHeight
        val exactWidthSpec = MeasureSpec.makeMeasureSpec(lockedWidth, MeasureSpec.EXACTLY)
        val exactHeightSpec = MeasureSpec.makeMeasureSpec(lockedHeight, MeasureSpec.EXACTLY)
        subPanelSlot.measure(exactWidthSpec, exactHeightSpec)
        setMeasuredDimension(lockedWidth, lockedHeight)
    }

    fun applyConfig(config: KeyboardConfig) {
        currentConfig = config.normalized()
        val palette = resolveCurrentPalette()
        setBackgroundColor(palette.keyboardBackground.toInt())
        canvasView.applyConfig(currentConfig)
        juktakkhorPanel?.applyPalette(palette, currentConfig.hapticEnabled)
        emojiPanel?.applyPalette(palette, currentConfig.hapticEnabled)
        clipboardPanel?.applyPalette(palette, currentConfig.hapticEnabled)
        snippetsPanel?.applyPalette(palette, currentConfig.hapticEnabled)
        toolsPanel?.applyPalette(palette, currentConfig.hapticEnabled)
        toolsPanel?.updateDigitMode(currentConfig.bengaliDigitsByDefault)
        helpPanel?.applyPalette(palette, currentConfig.hapticEnabled)
    }

    private fun resolveCurrentPalette() = DynamicThemeResolver.resolve(
        context = context,
        themeId = currentConfig.themeId,
        customBgArgb = currentConfig.customBgColorArgb,
        customAccentArgb = currentConfig.customAccentColorArgb,
        keyOpacity = currentConfig.keyOpacity,
    )

    fun setInsetsPadding(left: Int, right: Int, bottom: Int) {
        canvasView.setPadding(left, 0, right, bottom)
        subPanelSlot.setPadding(left, 0, right, bottom)
    }

    fun updateClipboardData(clips: List<ClipboardClipEntity>) {
        latestClips = clips
        clipboardPanel?.updateState(clips, currentSensitiveField)
    }

    fun updateSnippetsData(snippets: List<SnippetEntity>) {
        latestSnippets = snippets
        snippetsPanel?.updateState(snippets, currentSensitiveField)
    }

    fun updateRecentEmojis(recent: List<String>) {
        latestRecentEmojis = recent
        emojiPanel?.updateRecentEmojis(recent)
    }

    fun setSensitiveField(sensitive: Boolean) {
        currentSensitiveField = sensitive
        clipboardPanel?.updateState(latestClips, sensitive)
        snippetsPanel?.updateState(latestSnippets, sensitive)
        toolsPanel?.updateSensitiveState(sensitive)
    }

    fun setSelectionModeActive(active: Boolean) {
        toolsPanel?.updateSelectionMode(active)
        helpPanel?.updateSelectionMode(active)
    }

    fun showPanel(panel: ImePanel) {
        currentPanel = panel
        if (panel == ImePanel.KEYBOARD) {
            subPanelSlot.visibility = View.GONE
            canvasView.visibility = View.VISIBLE
            return
        }

        canvasView.cancelAllActiveInput()
        val palette = resolveCurrentPalette()
        val panelView: View = when (panel) {
            ImePanel.JUKTAKKHOR -> {
                val p = juktakkhorPanel ?: JuktakkhorPanelView(
                    context = context,
                    onInsertText = panelCallbacks::onPanelInsertText,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    juktakkhorPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                }
                p
            }

            ImePanel.EMOJI -> {
                val p = emojiPanel ?: EmojiPanelView(
                    context = context,
                    onEmojiSelected = panelCallbacks::onPanelEmojiSelected,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    emojiPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                    it.updateRecentEmojis(latestRecentEmojis)
                }
                p
            }

            ImePanel.CLIPBOARD -> {
                val p = clipboardPanel ?: ClipboardPanelView(
                    context = context,
                    onPasteClip = panelCallbacks::onPanelInsertText,
                    onTogglePin = panelCallbacks::onPanelClipboardPinToggle,
                    onDeleteClip = panelCallbacks::onPanelClipboardDelete,
                    onClearAll = panelCallbacks::onPanelClipboardClearAll,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    clipboardPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                    it.updateState(latestClips, currentSensitiveField)
                }
                p
            }

            ImePanel.SNIPPETS -> {
                val p = snippetsPanel ?: SnippetsPanelView(
                    context = context,
                    onInsertSnippet = panelCallbacks::onPanelInsertText,
                    onOpenSnippetManager = panelCallbacks::onPanelOpenSnippetManager,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    snippetsPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                    it.updateState(latestSnippets, currentSensitiveField)
                }
                p
            }

            ImePanel.TOOLS -> {
                val p = toolsPanel ?: ToolsPanelView(
                    context = context,
                    onEditAction = panelCallbacks::onPanelEditAction,
                    onOpenClipboard = panelCallbacks::onPanelOpenClipboard,
                    onOpenEmoji = panelCallbacks::onPanelOpenEmoji,
                    onOpenJuktakkhor = panelCallbacks::onPanelOpenJuktakkhor,
                    onOpenSnippets = panelCallbacks::onPanelOpenSnippets,
                    onToggleDigits = panelCallbacks::onPanelToggleDigits,
                    onLaunchVoice = panelCallbacks::onPanelLaunchVoice,
                    onOpenHelp = panelCallbacks::onPanelOpenHelp,
                    onOpenSettings = panelCallbacks::onPanelOpenSettings,
                    onSwitchIme = panelCallbacks::onPanelSwitchIme,
                    onHideKeyboard = panelCallbacks::onPanelHideKeyboard,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    toolsPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                    it.updateSensitiveState(currentSensitiveField)
                    it.updateDigitMode(currentConfig.bengaliDigitsByDefault)
                }
                p
            }

            ImePanel.HELP -> {
                val p = helpPanel ?: HelpPanelView(
                    context = context,
                    onInsertSample = panelCallbacks::onPanelInsertText,
                    onEditAction = panelCallbacks::onPanelEditAction,
                    onOpenTools = panelCallbacks::onPanelOpenTools,
                    onClose = panelCallbacks::onPanelCloseRequested,
                ).also {
                    helpPanel = it
                    it.applyPalette(palette, currentConfig.hapticEnabled)
                }
                p
            }

            ImePanel.KEYBOARD -> return
        }

        if (subPanelSlot.childCount != 1 || subPanelSlot.getChildAt(0) !== panelView) {
            subPanelSlot.removeAllViews()
            subPanelSlot.addView(
                panelView,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
            )
        }
        canvasView.visibility = View.INVISIBLE
        subPanelSlot.visibility = View.VISIBLE
    }

    /**
     * Releases lazy panel caches/instances when the OS requests memory trim.
     */
    fun trimMemory() {
        emojiPanel?.clearCachesOnTrimMemory()
        if (currentPanel == ImePanel.KEYBOARD) {
            subPanelSlot.removeAllViews()
            juktakkhorPanel = null
            emojiPanel = null
            clipboardPanel = null
            snippetsPanel = null
            toolsPanel = null
            helpPanel = null
        }
    }
}
