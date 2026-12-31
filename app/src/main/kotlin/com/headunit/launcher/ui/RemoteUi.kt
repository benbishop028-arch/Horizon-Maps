package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.RemoteKeys

/** Settings › Layout & buttons › Remote buttons: each button and what it does; Add waits for one to be pressed (#828). */
@Composable
internal fun RemoteButtonsGroup(prefs: Prefs) {
    val c = LocalVw.current
    val list = RemoteKeys.read(prefs.s(PreferenceKeys.REMOTE_KEYS, ""))
    var waiting by remember { mutableStateOf(false) }
    var got by remember { mutableIntStateOf(0) }
    DisposableEffect(waiting) {
        if (waiting) RemoteKeys.catching = { got = it; waiting = false }
        onDispose { RemoteKeys.catching = null }
    }
    // (nothing pressed: it stops waiting by itself)
    LaunchedEffect(waiting) { if (waiting) { kotlinx.coroutines.delay(20_000L); waiting = false } }
    SGroup(L.t("Remote buttons"), footer = L.t("For Bluetooth remotes, handlebar controllers and keyboards. They work while the app is on the screen, not on Android Auto")) {
        for ((k, a) in list) Row(Modifier.rowLine().fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(RemoteKeys.name(k), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 72.dp, max = 130.dp).clip(RoundedCornerShape(10.dp)).background(c.tile).padding(horizontal = 10.dp, vertical = 7.dp))
            Text(RemoteKeys.title(a), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 14.dp)
                .pressClick { got = k })
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).pressClick { prefs.put(PreferenceKeys.REMOTE_KEYS, RemoteKeys.write(list.filter { it.first != k })) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, L.t("Remove"), tint = c.sub, modifier = Modifier.size(22.dp))
            }
        }
        Row(Modifier.rowLine().fillMaxWidth().heightIn(min = 58.dp).pressClick { waiting = !waiting }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(if (waiting) Icons.Rounded.Keyboard else Icons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(26.dp))
            Text(L.t(if (waiting) "Press the button on your remote…" else "Add a button"), color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (waiting) Text(L.t("Cancel"), color = c.sub, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
    if (got != 0) androidx.compose.ui.window.Dialog(onDismissRequest = { got = 0 }) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LookDialogTitle(L.t("Button: {0}", RemoteKeys.name(got)), Icons.Rounded.Keyboard, sub = L.t("What should it do?"))
            for (a in RemoteKeys.ACTIONS) {
                val on = list.any { it.first == got && it.second == a }
                Text(RemoteKeys.title(a), color = if (on) onAccent() else c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) c.accent else c.tile)
                        .pressClick { prefs.put(PreferenceKeys.REMOTE_KEYS, RemoteKeys.write(RemoteKeys.with(list, got, a))); got = 0 }.padding(horizontal = 16.dp, vertical = 14.dp))
            }
            LookTextButton(L.t("Cancel")) { got = 0 }
        }
    }
}
