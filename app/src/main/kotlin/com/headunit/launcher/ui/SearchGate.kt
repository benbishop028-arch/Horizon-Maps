package com.headunit.launcher.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
    val reader = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    return focusProperties { canFocus = gate.asked || input.inputMode == InputMode.Keyboard || reader?.isTouchExplorationEnabled == true }
}
