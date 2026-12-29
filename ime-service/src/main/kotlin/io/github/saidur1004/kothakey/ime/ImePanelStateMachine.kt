package io.github.saidur1004.kothakey.ime

/**
 * Fixed-height IME Panel State Machine (100% unit-testable on JVM).
 *
 * Switching panels NEVER changes total IME window height (zero host layout jump).
 * Pressing hardware/gesture Back closes any open sub-panel back to KEYBOARD before
 * ever allowing Android to dismiss the keyboard window.
 */
enum class ImePanel {
    KEYBOARD,
    JUKTAKKHOR,
    EMOJI,
    CLIPBOARD,
    SNIPPETS,
    TOOLS,
    HELP,
}

enum class QuickEditAction {
    SELECT_ALL,
    TOGGLE_SELECT,
    CUT,
    COPY,
    PASTE,
    UNDO,
    MOVE_LEFT,
    MOVE_RIGHT,
    MOVE_UP,
    MOVE_DOWN,
    MOVE_START,
    MOVE_END,
}

class ImePanelStateMachine {
    var activePanel: ImePanel = ImePanel.KEYBOARD
        private set

    fun togglePanel(target: ImePanel, isSensitiveField: Boolean): ImePanel {
        if (isSensitiveField && (target == ImePanel.CLIPBOARD || target == ImePanel.SNIPPETS)) {
            return activePanel
        }
        activePanel = if (activePanel == target) ImePanel.KEYBOARD else target
        return activePanel
    }

    fun openPanel(target: ImePanel, isSensitiveField: Boolean): ImePanel {
        if (isSensitiveField && (target == ImePanel.CLIPBOARD || target == ImePanel.SNIPPETS)) {
            return activePanel
        }
        activePanel = target
        return activePanel
    }

    /**
     * Returns true if Back was consumed to close a sub-panel back to KEYBOARD.
     */
    fun onBackPressed(): Boolean {
        if (activePanel != ImePanel.KEYBOARD) {
            activePanel = ImePanel.KEYBOARD
            return true
        }
        return false
    }

    fun resetToKeyboard() {
        activePanel = ImePanel.KEYBOARD
    }
}

data class JuktakkhorTile(
    val glyph: String,
    val phoneticHint: String,
    val category: String,
)

object JuktakkhorCatalog {
    const val CAT_POPULAR = "জনপ্রিয়"
    const val CAT_CONJUNCTS = "ক্ষ/জ্ঞ/র‍্য"
    const val CAT_PHOLA = "ফলা ও রেফ"
    const val CAT_MARKS = "চিহ্ন"

    val categories: List<String> = listOf(CAT_POPULAR, CAT_CONJUNCTS, CAT_PHOLA, CAT_MARKS)

    val allTiles: List<JuktakkhorTile> = listOf(
        // Popular
        JuktakkhorTile("ক্ষ", "kSh", CAT_POPULAR),
        JuktakkhorTile("জ্ঞ", "jNG", CAT_POPULAR),
        JuktakkhorTile("র‍্য", "rZ", CAT_POPULAR),
        JuktakkhorTile("হ্ম", "hm", CAT_POPULAR),
        JuktakkhorTile("ঞ্জ", "nj", CAT_POPULAR),
        JuktakkhorTile("ক্ত", "kt", CAT_POPULAR),
        JuktakkhorTile("ন্ত", "nt", CAT_POPULAR),
        JuktakkhorTile("দ্ধ", "ddh", CAT_POPULAR),
        JuktakkhorTile("ষ্ণ", "SN", CAT_POPULAR),
        JuktakkhorTile("শৃ", "shrri", CAT_POPULAR),
        JuktakkhorTile("ত্র", "tr", CAT_POPULAR),
        JuktakkhorTile("শ্র", "shr", CAT_POPULAR),
        JuktakkhorTile("ত্ত্ব", "ttw", CAT_POPULAR),
        JuktakkhorTile("স্ব", "sw", CAT_POPULAR),
        JuktakkhorTile("ন্দ", "nd", CAT_POPULAR),
        JuktakkhorTile("স্ত", "st", CAT_POPULAR),

        // Conjuncts
        JuktakkhorTile("ক্ষ্ম", "kShm", CAT_CONJUNCTS),
        JuktakkhorTile("ঞ্চ", "nch", CAT_CONJUNCTS),
        JuktakkhorTile("ঞ্ছ", "nchh", CAT_CONJUNCTS),
        JuktakkhorTile("ঙ্ক", "Ngk", CAT_CONJUNCTS),
        JuktakkhorTile("ঙ্খ", "Ngkh", CAT_CONJUNCTS),
        JuktakkhorTile("ঙ্গ", "Ngg", CAT_CONJUNCTS),
        JuktakkhorTile("ষ্ট", "ShT", CAT_CONJUNCTS),
        JuktakkhorTile("ষ্ঠ", "ShTh", CAT_CONJUNCTS),
        JuktakkhorTile("ণ্ড", "ND", CAT_CONJUNCTS),
        JuktakkhorTile("চ্ছ", "cch", CAT_CONJUNCTS),
        JuktakkhorTile("ত্ম", "tm", CAT_CONJUNCTS),
        JuktakkhorTile("দ্ম", "dm", CAT_CONJUNCTS),
        JuktakkhorTile("শ্ন", "shn", CAT_CONJUNCTS),
        JuktakkhorTile("স্ন", "sn", CAT_CONJUNCTS),
        JuktakkhorTile("স্প", "sp", CAT_CONJUNCTS),
        JuktakkhorTile("স্ক", "sk", CAT_CONJUNCTS),

        // Phola & Ref
        JuktakkhorTile("্র", "r", CAT_PHOLA),
        JuktakkhorTile("্য", "Z", CAT_PHOLA),
        JuktakkhorTile("র্", "rr", CAT_PHOLA),
        JuktakkhorTile("ৃ", "rri", CAT_PHOLA),
        JuktakkhorTile("্ব", "w", CAT_PHOLA),
        JuktakkhorTile("্ম", "m", CAT_PHOLA),
        JuktakkhorTile("্ন", "n", CAT_PHOLA),
        JuktakkhorTile("্ল", "l", CAT_PHOLA),
        JuktakkhorTile("র্য", "rz", CAT_PHOLA),
        JuktakkhorTile("র‍্য", "rZ", CAT_PHOLA),
        JuktakkhorTile("প্র", "pr", CAT_PHOLA),
        JuktakkhorTile("ক্র", "kr", CAT_PHOLA),

        // Marks & Bangla symbols
        JuktakkhorTile("ৎ", "t`", CAT_MARKS),
        JuktakkhorTile("ঃ", ":", CAT_MARKS),
        JuktakkhorTile("ঁ", "^", CAT_MARKS),
        JuktakkhorTile("ং", "ng", CAT_MARKS),
        JuktakkhorTile("্", ",,", CAT_MARKS),
        JuktakkhorTile("৳", "$", CAT_MARKS),
        JuktakkhorTile("।", ".", CAT_MARKS),
        JuktakkhorTile("॥", "।।", CAT_MARKS),
        JuktakkhorTile("ড়", "R", CAT_MARKS),
        JuktakkhorTile("ঢ়", "Rh", CAT_MARKS),
        JuktakkhorTile("য়", "Y", CAT_MARKS),
        JuktakkhorTile("—", "--", CAT_MARKS),
    )

    fun tilesFor(category: String): List<JuktakkhorTile> =
        allTiles.filter { it.category == category }
}
