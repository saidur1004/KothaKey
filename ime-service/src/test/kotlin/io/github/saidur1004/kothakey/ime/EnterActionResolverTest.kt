package io.github.saidur1004.kothakey.ime

import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class EnterActionResolverTest {

    @Test
    fun resolveFlags_mapsStandardImeActions() {
        assertEquals(EnterActionType.SEARCH, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_SEARCH))
        assertEquals(EnterActionType.SEND, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_SEND))
        assertEquals(EnterActionType.DONE, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_DONE))
        assertEquals(EnterActionType.NEXT, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_NEXT))
        assertEquals(EnterActionType.GO, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_GO))
        assertEquals(EnterActionType.PREVIOUS, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_PREVIOUS))
        assertEquals(EnterActionType.NEWLINE, EnterActionResolver.resolveFlags(EditorInfo.IME_ACTION_NONE))
    }

    @Test
    fun resolveFlags_honorsNoEnterActionFlag() {
        val multilineSearch = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        val multilineSend = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        assertEquals(EnterActionType.NEWLINE, EnterActionResolver.resolveFlags(multilineSearch))
        assertEquals(EnterActionType.NEWLINE, EnterActionResolver.resolveFlags(multilineSend))
    }
}
