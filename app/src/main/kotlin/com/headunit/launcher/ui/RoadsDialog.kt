package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs

/** A trip with no key and nothing downloaded: asks before a big download on mobile data, then shows how far it has got (RoadPieces). */
@Composable
fun RoadsDialog(engine: NavEngine) {
    val ask = engine.roadAsk
    val get = engine.roadGet
    if (ask != null) Dialog(onDismissRequest = { ask.answer.complete(false) }) { RoadsAskPanel(engine.prefs, ask) }
    else if (get != null && !get.hidden) Dialog(onDismissRequest = { get.hidden = true }) { RoadsGetPanel(get) }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(22.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
internal fun RoadsAskPanel(prefs: Prefs, ask: NavEngine.RoadAsk) = Panel {
    val c = LocalVw.current
    LookDialogTitle(L.t("Get the roads for this trip?"), Icons.Rounded.Download, tint = c.accent, sub = ask.name)
    Text(L.t("It's a one-off download. After that, routes around here work even with no signal."), color = c.text, fontSize = 15.sp)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).padding(horizontal = 14.dp)) {
        SToggle(prefs, L.t("Always download on mobile data"), PreferenceKeys.ROADS_MOBILE, false, L.t("Without asking first"))
    }
    LookDialogButtons(L.t("Download {0} MB", ask.mb), { ask.answer.complete(true) }, others = listOf(L.t("Not now") to { ask.answer.complete(false) }))
}

@Composable
internal fun RoadsGetPanel(get: NavEngine.RoadGet) = Panel {
    val c = LocalVw.current
    LookDialogTitle(L.t("Getting the roads"), Icons.Rounded.Download, tint = c.accent, sub = get.name)
    Progress(get)
    Text(L.t("Your route starts by itself when it's done."), color = c.sub, fontSize = 13.sp)
    LookDialogButtons(L.t("Hide"), { get.hidden = true }, others = listOf(L.t("Cancel") to { get.stop = true; get.hidden = true }))
}

/** (On its own, so only this is redrawn as the download goes on.) */
@Composable
private fun Progress(get: NavEngine.RoadGet) {
    val c = LocalVw.current
    val s = get.secs
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            Text(L.t("{0} of {1} MB", Math.round(get.done / 1e6), Math.round(get.total / 1e6)), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (s > 0) Text(if (s < 60) L.t("about {0} s", s) else L.t("about {0} min", (s + 30) / 60), color = c.sub, fontSize = 15.sp)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(c.tile)) {
            Box(Modifier.fillMaxWidth((get.done.toFloat() / get.total.coerceAtLeast(1L)).coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(c.accent))
        }
    }
}
