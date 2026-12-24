package io.github.saidur1004.kothakey.ime

import android.view.inputmethod.EditorInfo

/**
 * Dynamic Enter key action resolved from EditorInfo.imeOptions.
 * Strictly honors IME_FLAG_NO_ENTER_ACTION so multiline editors always show newline.
 */
enum class EnterActionType(
    val displayLabel: String,
    val imeActionId: Int,
) {
    NEWLINE("↵", EditorInfo.IME_ACTION_NONE),
    SEARCH("Search", EditorInfo.IME_ACTION_SEARCH),
    SEND("Send", EditorInfo.IME_ACTION_SEND),
    DONE("Done", EditorInfo.IME_ACTION_DONE),
    NEXT("Next", EditorInfo.IME_ACTION_NEXT),
    GO("Go", EditorInfo.IME_ACTION_GO),
    PREVIOUS("Prev", EditorInfo.IME_ACTION_PREVIOUS),
}

object EnterActionResolver {
    fun resolve(editorInfo: EditorInfo?): EnterActionType {
        if (editorInfo == null) return EnterActionType.NEWLINE
        return resolveFlags(editorInfo.imeOptions)
    }

    fun resolveFlags(imeOptions: Int): EnterActionType {
        if ((imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return EnterActionType.NEWLINE
        }
        return when (imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
            EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
            EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
            EditorInfo.IME_ACTION_GO -> EnterActionType.GO
            EditorInfo.IME_ACTION_PREVIOUS -> EnterActionType.PREVIOUS
            else -> EnterActionType.NEWLINE
        }
    }
}
