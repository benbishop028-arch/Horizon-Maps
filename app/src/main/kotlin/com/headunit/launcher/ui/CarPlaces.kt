package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Nearby

/**
 * The places card on the car screen (GitHub version only): fuel, chargers, food... with the distance, the time each adds and the
 * price, in the trip card's place, so the turn and the road ahead stay in view. It was Android Auto's own list, over the whole map.
 */
object CarPlaces {
    /** The card is showing. */
    var open by mutableStateOf(false)
    /** Scrolls the list (set while the card is showing): drags on the car screen come through Android Auto, not as touches. */
    internal var scroll: ((Float) -> Boolean)? = null

    /** Only these: your saved places and GPX tracks have folders, which stay on Android Auto's list. */
    fun takes(kind: String) = !kind.startsWith("places") && !kind.startsWith("tracks")

    /** The kinds along the top: the five usual ones, and the one asked for when it's another (toilets, groceries). */
    fun kinds(asked: String?, noFuel: Boolean): List<String> {
        val usual = listOf("fuel", "charging", "food", "coffee", "parking").filter { it != "fuel" || !noFuel }
        return if (asked == null || asked in usual) usual else usual + asked
    }

    /** A drag on the car screen while the card is open; true when the list had something to scroll (otherwise it moves the map). */
    fun scrollBy(dy: Float): Boolean = open && scroll?.invoke(dy) == true
}

private fun kindTint(kind: String) = Color(when (kind) { "fuel" -> 0xFFEA4335; "charging" -> 0xFF34A853; "food" -> 0xFFF29900; "coffee" -> 0xFFA56BFF; else -> 0xFF4C8DFF })

@Composable
internal fun CarPlacesPanel(engine: NavEngine, actions: CarActions, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    val listState = rememberLazyListState()
    DisposableEffect(Unit) {
        CarPlaces.scroll = { dy -> (listState.canScrollForward || listState.canScrollBackward).also { if (it) listState.dispatchRawDelta(dy) } }
        onDispose { CarPlaces.scroll = null }
    }
    val kind = engine.nearbyKind
    // (the one asked for first keeps its place along the top while you look at the others)
    val kinds = remember { CarPlaces.kinds(kind, engine.hideFuel) }
    val list = engine.nearby
    LaunchedEffect(kind, engine.nearbySort) { listState.scrollToItem(0) }
    val adding = engine.route != null && !engine.previewing
    fun pick(n: Nearby) { if (adding) engine.addStop(n.place) else engine.startRoute(n.place); actions.closeSearch() }
    Column(modifier.panel(12.dp, Look.CardShape, c.surface.copy(alpha = 1f)).padding(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in kinds) Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (k == kind) c.accent else c.tile)
                .carTap("pl-k-$k") { if (k != engine.nearbyKind || (list.isEmpty() && !engine.nearbyBusy)) engine.loadNearby(k, false) }, contentAlignment = Alignment.Center) {
                Icon(nearbyIcon(k), nearbyTitle(k), tint = if (k == kind) Color.White else kindTint(k), modifier = Modifier.size(26.dp))
            }
        }
        if (list.isEmpty()) Box(Modifier.fillMaxWidth().height(68.dp), contentAlignment = Alignment.Center) {
            if (engine.nearbyBusy) CircularProgressIndicator(Modifier.size(28.dp), color = c.accent, strokeWidth = 3.dp)
            else Text(L.t(if (adding) "Nothing found along the route ahead" else "Nothing found nearby"), color = c.sub, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else {
            // (only your fuel brands are listed: the others with one tap, #880)
            if (kind == "fuel" && engine.fuelAll.isNotEmpty()) Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).carTap("pl-all") { engine.showAllFuel() }, verticalAlignment = Alignment.CenterVertically) {
                Text(engine.fuelBrandText(), color = c.sub, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                Text(L.t("Show all"), color = c.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
            }
            val cheapest = list.mapNotNull { it.price }.minOrNull()
            LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth(), state = listState) {
                itemsIndexed(list) { i, n ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).carTap("pl-$i") { pick(n) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(start = 6.dp, end = 8.dp)) {
                            Text(n.place.name, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // (how far, what it adds, then a charger's speed or what kind of food)
                            val line = listOfNotNull(Geo.fmtDist(n.dist, engine.imperial), if (n.detourMin >= 0) L.t("+{0} min", n.detourMin) else null, n.extra.takeIf { it.isNotBlank() })
                            Text(line.joinToString("  ·  "), color = c.sub, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (n.price != null) Text(com.headunit.launcher.fmtFuelPrice(n.price, n.unit), color = if (n.price == cheapest && list.size > 1) Good else c.text,
                            fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
                        // (a charger: how many are free now, where that's known)
                        else if (n.free.isNotBlank() && !n.free.startsWith("No")) Text(com.headunit.launcher.LiveChargers.shown(n.free), color = if (n.free.startsWith("0 of")) Bad else Good,
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(c.accent), contentAlignment = Alignment.Center) {
                            Icon(if (adding) Icons.Rounded.Add else Icons.Rounded.Navigation, L.t(if (adding) "Add" else "Go"), tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val cheap = engine.nearbySort == "cheap"
            if (list.any { it.price != null }) Foot("pl-cheap", L.t("Cheapest"), cheap, Modifier.weight(1f)) { engine.changeNearbySort(if (cheap) "detour" else "cheap") }
            Foot("pl-x", L.t("Close"), false, Modifier.weight(1f)) { actions.closeSearch() }
        }
    }
}

@Composable
private fun Foot(id: String, text: String, on: Boolean, modifier: Modifier, act: () -> Unit) {
    val c = LocalVw.current
    Box(modifier.height(46.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.accent else c.tile).carTap(id, act).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (on) Color.White else c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
