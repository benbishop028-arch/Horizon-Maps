package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import kotlinx.coroutines.delay

/**
 * "Start from" (#637), or with [to] the destination: any address or place, your saved ones or a recent one, to plan the route from in place of where you are. Fills the
 * screen on a phone; a panel in the middle of a wide one. [plan]: the destination of a new route, planned for later (#867).
 */
@Composable
internal fun StartFromPage(engine: NavEngine, to: Boolean = false, plan: Boolean = false, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) { StartFromContent(engine, to, plan, onClose) }
}

@Composable
internal fun StartFromContent(engine: NavEngine, to: Boolean = false, plan: Boolean = false, onClose: () -> Unit) {
    val c = LocalVw.current
    var q by remember { mutableStateOf("") }
    // (its own results: the main search's would open the main search card behind this)
    var found by remember { mutableStateOf<List<Place>?>(null) }
    LaunchedEffect(q) {
        found = null
        if (q.trim().length >= 3) { delay(450); found = try { engine.findPlaces(q.trim()) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() } }
    }
    fun pick(p: Place?) { onClose(); if (!to) engine.planFrom(p) else if (p != null) { if (plan) engine.planNew(p) else engine.planTo(p) } }
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    val wide = conf.screenWidthDp >= 600
    val home = remember { engine.places.slot("home") }; val work = remember { engine.places.slot("work") }
    val recent = remember { engine.places.recents().filter { r -> listOfNotNull(home, work, engine.dest, engine.startFrom).none { com.headunit.launcher.Geo.dist(it.pos, r.pos) < 60.0 } }.take(12) }
    Column((if (wide) Modifier.padding(12.dp).width(560.dp).heightIn(max = (conf.screenHeightDp - 24).dp).clip(Look.PanelShape) else Modifier.fillMaxSize())
        .background(c.surface.copy(alpha = 1f)).then(if (wide) Modifier else Modifier.systemBarsPadding()).imePadding().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.t(if (to) "Destination" else "Start from"), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            RoundBtn(Icons.Rounded.Close, onClose, size = 44.dp)
        }
        Spacer(Modifier.height(10.dp))
        SField(q, { q = it }, placeholder = L.t("Type an address or place"), width = 524.dp, fill = true, onlyTapped = true)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f, fill = !wide)) {
            val res = found
            if (q.isBlank()) {
                if (!to) item { FromRow(Icons.Rounded.MyLocation, c.accent, L.t("Your location"), "") { pick(null) } }
                if (home != null) item { FromRow(Icons.Rounded.Home, c.accent, L.t("Home"), home.sub.ifBlank { home.name }) { pick(home) } }
                if (work != null) item { FromRow(Icons.Rounded.Work, Color(0xFFF29900), L.t("Work"), work.sub.ifBlank { work.name }) { pick(work) } }
                itemsIndexed(recent) { _, p -> FromRow(Icons.Rounded.Schedule, c.sub, p.name, p.sub) { pick(p) } }
            } else if (res != null && res.isEmpty()) item { Text(L.t("Nothing matches \"{0}\"", q.trim()), color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(12.dp)) }
            else itemsIndexed(res.orEmpty().take(12)) { _, p -> FromRow(Icons.Rounded.Place, c.accent, p.name, p.sub) { pick(p) } }
        }
    }
}

@Composable
private fun FromRow(icon: ImageVector, tint: Color, name: String, sub: String, onClick: () -> Unit) {
    val c = LocalVw.current
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.08f)))
        Row(Modifier.fillMaxWidth().clickable { onClick() }.heightIn(min = 60.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PlaceBadge(icon, tint, 40.dp, 21.dp, 0.18f)
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
