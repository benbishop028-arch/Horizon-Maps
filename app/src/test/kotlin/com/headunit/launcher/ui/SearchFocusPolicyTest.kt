package com.headunit.launcher.ui

import org.junit.Assert.*
import org.junit.Test

/** The keyboard over Home and Work (#717). */
class SearchFocusPolicyTest {
    @Test fun aPhoneInYourHandIsNotKeysEvenIfItSaysSo() {
        assertFalse(SearchFocusPolicy.byKeys(keyboardMode = true, touchMode = true))
        assertTrue(SearchFocusPolicy.byKeys(keyboardMode = true, touchMode = false))
        assertFalse(SearchFocusPolicy.byKeys(keyboardMode = false, touchMode = false))
    }

    @Test fun homeAndWorkComeBackWheneverTheKeyboardIsNotUp() {
        assertTrue(SearchFocusPolicy.typing(true, keyboardUp = true, sinceMs = 60_000, canTell = true))
        assertFalse(SearchFocusPolicy.typing(true, keyboardUp = false, sinceMs = 60_000, canTell = true))
        // (just tapped: the keyboard is on its way)
        assertTrue(SearchFocusPolicy.typing(true, keyboardUp = false, sinceMs = 300, canTell = true))
        // (older Androids can't say: as before)
        assertTrue(SearchFocusPolicy.typing(true, keyboardUp = false, sinceMs = 60_000, canTell = false))
        assertFalse(SearchFocusPolicy.typing(false, keyboardUp = true, sinceMs = 0, canTell = true))
    }
}
