package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** A favourite's new address (#867): searched for, where you are now, or a pin moved on the map. Its name stays. */
@Composable
internal fun ChangeAddressDialog(engine: NavEngine, f: Place, onClose: () -> Unit) {
    val c = LocalVw.current
    var q by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Place?>(null) }
    var found by remember { mutableStateOf<List<Place>>(emptyList()) }
    LaunchedEffect(q) {
        if (q.trim().length >= 3) { delay(450); found = try { engine.findPlaces(q.trim()) } catch (e: CancellationException) { throw e } catch (e: Exception) { emptyList() } }
        else found = emptyList()
    }
    // (where you are, looked up when it's chosen: its address is what the favourite then shows)
    val pk = picked
    LaunchedEffect(pk) {
        if (pk != null && pk.name.isEmpty() && pk.sub.isEmpty()) {
            val a = try { engine.addressAt(pk.pos) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
            if (a != null && picked === pk) picked = Place(a.first, a.second, pk.pos)
        }
    }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("New address for {0}", f.name), Icons.Rounded.Place, sub = if (f.sub.isBlank()) null else L.t("Now: {0}", f.sub))
            if (pk != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, tint = c.accent, modifier = Modifier.size(22.dp))
                Column(Modifier.padding(start = 10.dp).weight(1f)) {
                    Text(pk.name.ifEmpty { L.t("Your location") }, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (pk.sub.isNotBlank()) Text(pk.sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(L.t("Change"), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { picked = null; q = "" }.padding(8.dp))
            } else {
                // (only whether there is a position is read here, not each new one)
                val ready by remember { derivedStateOf { engine.fix != null } }
                WayRow(Icons.Rounded.MyLocation, L.t("Use where I am now"), if (ready) "" else L.t("Waiting for your location"), main = true) { engine.fix?.pos?.let { picked = Place("", "", it) } }
                // (the map is under the settings; with Android Auto showing it there is none here to move)
                if (engine.mapCovered) WayRow(Icons.Rounded.Place, L.t("Move the pin on the map"), "", main = false) { onClose(); engine.startPin(f) }
                Text(L.t("or"), color = c.sub, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                SField(q, { q = it }, placeholder = L.t("Search for the address or postcode"), width = 476.dp, fill = true)
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    itemsIndexed(found.take(6)) { _, p ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { picked = p }.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(p.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { LookTextButton(L.t("Cancel"), onClose) }
                Box(Modifier.weight(1f)) { LookPrimaryButton(L.t("Save"), enabled = pk != null) { picked?.let { if (engine.moveFavourite(f, it)) onClose() } } }
            }
        }
    }
}

@Composable
private fun WayRow(icon: ImageVector, text: String, sub: String, main: Boolean, go: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (main) c.accent.copy(alpha = 0.14f) else c.tile)
        .then(if (main) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(16.dp)) else Modifier).clickable(onClick = go).padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(icon, c.accent, 36.dp, 20.dp, 0.25f)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Over the map: a pin fixed in the middle, moved by moving the map under it, with the address there and Save here. Touches between the cards go to the map. */
@Composable
internal fun PinPicker(engine: NavEngine, modifier: Modifier) {
    val c = LocalVw.current
    BackHandler { engine.endPin() }
    // the address under the pin, and the spot it's for: looked up once the map has been still for a moment
    var at by remember { mutableStateOf<LL?>(null) }
    var address by remember { mutableStateOf<Pair<String, String>?>(null) }
    var looking by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        // (the map first moves to the favourite)
        delay(700)
        var last: LL? = null; var still = 0
        while (true) {
            val m = engine.map.center()
            val l = last
            if (m != null && l != null && Geo.dist(m, l) < 1.0) still++ else { still = 0; val a = at; if (m != null && a != null && Geo.dist(a, m) > 10.0) { looking = true; address = null } }
            last = m
            if (m != null && still >= 2 && at.let { it == null || Geo.dist(it, m) > 10.0 }) {
                looking = true
                address = try { engine.addressAt(m) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
                at = m; looking = false
            }
            delay(300)
        }
    }
    Box(modifier) {
        // (the pin's tip is on the very middle: its picture ends a twelfth of its height above the bottom)
        Box(Modifier.align(Alignment.Center).size(10.dp).background(Color.Black.copy(alpha = 0.3f), CircleShape))
        Icon(Icons.Rounded.Place, null, tint = Color(0xFFD93025), modifier = Modifier.align(Alignment.Center).offset(y = (-23).dp).size(56.dp))
        Box(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
            val card = Modifier.widthIn(max = 520.dp).fillMaxWidth()
            Text(L.t("Move the map until the pin is on the right spot"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = card.align(Alignment.TopCenter).panel(10.dp, Look.CardShape, c.surface.copy(alpha = 1f)).pointerInput(Unit) { }.padding(horizontal = 18.dp, vertical = 14.dp))
            Column(card.align(Alignment.BottomCenter).panel(10.dp, Look.CardShape, c.surface.copy(alpha = 1f)).pointerInput(Unit) { }.padding(16.dp)) {
                val a = address
                Text(a?.first ?: if (looking) "…" else L.t("This spot"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(a?.second.orEmpty(), color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { LookTextButton(L.t("Cancel")) { engine.endPin() } }
                    Box(Modifier.weight(1f)) { LookPrimaryButton(L.t("Save here")) {
                        val m = engine.map.center()
                        // (the address only when it's for this very spot)
                        val line = if (m != null && at?.let { Geo.dist(it, m) < 15.0 } == true) address?.let { listOf(it.first, it.second).filter { s -> s.isNotBlank() }.joinToString(", ") }.orEmpty() else ""
                        engine.endPin(m, line)
                    } }
                }
            }
        }
    }
}
