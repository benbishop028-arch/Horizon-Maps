package com.headunit.launcher.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.delay

/**
 * Lets the search bar have the focus only when you asked for it. Android gives the first text box on the screen the focus by itself
 * (when the app opens, and again as soon as it's taken away), and with the focus comes the keyboard: it slid up over Home and Work
 * moments after the app opened, and came back when it was closed (GitHub #717).
 */
internal class SearchGate {
    val focus = FocusRequester()
    var asked by mutableStateOf(false)

    /** Into the search bar, with the keyboard. */
    fun enter() { asked = true; try { focus.requestFocus() } catch (_: Exception) { } }
}

/** For the box round the search bar: a finger on it is asking for it. (Seen before the bar itself sees it.) */
internal fun Modifier.opensSearch(gate: SearchGate): Modifier = pointerInput(gate) {
    awaitPointerEventScope { while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) gate.asked = true }
}

/** For the text box itself. With a knob, keys or a screen reader, which move from thing to thing, it can always be reached. */
@Composable
internal fun Modifier.onlyWhenAsked(gate: SearchGate): Modifier {
    val input = LocalInputModeManager.current
    val view = LocalView.current
    val reader = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    return focusProperties { canFocus = gate.asked || SearchFocusPolicy.byKeys(input.inputMode == InputMode.Keyboard, view.isInTouchMode) || reader?.isTouchExplorationEnabled == true }
}

/** When the search bar may take the focus, and when what's under it comes back (GitHub #717). */
internal object SearchFocusPolicy {
    /** Really being worked with a knob or keys: some phones report keys when the app opens although it's in your hand, and then the keyboard opened by itself. */
    fun byKeys(keyboardMode: Boolean, touchMode: Boolean) = keyboardMode && !touchMode

    /**
     * Whether you're typing: Home and Work make room while the keyboard is up, and for [OPENING_MS] after a tap while it's on its way. With no
     * keyboard on the screen they stay, however it was closed. [canTell]: this Android says whether the keyboard is up.
     */
    fun typing(inSearch: Boolean, keyboardUp: Boolean, sinceMs: Long, canTell: Boolean) = inSearch && (!canTell || keyboardUp || sinceMs < OPENING_MS)
    const val OPENING_MS = 1500L
}

/**
 * True while you're typing in the search bar ([inSearch]: you went into it). The system itself is asked whether the keyboard is up, a few times a
 * second and only while you're in the search: on some phones the usual notice of it closing never came, and Home and Work stayed away. [onClosed]
 * runs when the keyboard has been closed.
 */
@Composable
internal fun typingNow(inSearch: Boolean, onClosed: () -> Unit): Boolean {
    val view = LocalView.current
    val closed by rememberUpdatedState(onClosed)
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(inSearch) {
        if (!inSearch) { typing = false; return@LaunchedEffect }
        typing = true
        val from = android.os.SystemClock.uptimeMillis()
        val canTell = android.os.Build.VERSION.SDK_INT >= 30
        var seen = false; var gone = 0
        while (canTell) {
            val up = try { ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true } catch (_: Exception) { false }
            typing = SearchFocusPolicy.typing(true, up, android.os.SystemClock.uptimeMillis() - from, true)
            // (twice in a row: swapping one keyboard for another takes it away for a moment)
            if (up) { seen = true; gone = 0 } else if (seen && ++gone >= 2) { closed(); break }
            delay(200)
        }
    }
    return inSearch && typing
}
