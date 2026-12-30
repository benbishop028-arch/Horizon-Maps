package com.headunit.launcher.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalConvenienceStore
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.NavigationPolicy
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.TripDraft
import com.headunit.launcher.setApiKey
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the search in Your trip is for: nothing, one more stop, or another place for one of the stops ([DEST]: for the destination). */
private const val CLOSED = -3
private const val NEW = -2
private const val DEST = -1

/**
 * Your trip: where it starts, the stops in order and where it ends, in one list, in a panel down the side (or along the bottom) with the map
 * still showing. Stops are dragged into place, or moved with the dots beside them. The route stays as it is until Apply route: the new times
 * are shown first (mronion212, #855). A place along the route found from here joins the list too ([NavEngine.chainAddStop]).
 */
@Composable
fun StopsPanel(engine: NavEngine, modifier: Modifier, onClose: () -> Unit) {
    val c = LocalVw.current
    val trip = engine.trip ?: return
    val draft = engine.draft
    // (Add stop, with none yet: straight to the search)
    var adding by remember { mutableStateOf(if (trip.stops.isEmpty()) NEW else CLOSED) }
    // (the panel is put away while the places along the route are listed: back with a stop from there, it shows the list)
    Column(modifier.clip(Look.PanelShape).background(c.surface.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }
        .verticalScroll(rememberScrollState()).padding(Look.PAD), verticalArrangement = Arrangement.spacedBy(Look.GAP)) {
        if (adding == CLOSED) TripList(engine, trip, onClose) { adding = it }
        else StopSearch(engine, along = adding == NEW && engine.dest != null && engine.route != null,
            title = if (adding == NEW) L.t("Add a stop") else L.t("Change"), sub = if (adding == NEW) null else (trip.stops.getOrNull(adding) ?: trip.dest).name,
            onBack = if (adding == NEW && trip.stops.isEmpty() && draft == null) null else ({ adding = CLOSED }), onClose = onClose) { p ->
            engine.editTrip(if (adding == NEW) trip.with(p) else trip.changed(adding, p)); adding = CLOSED
        }
    }
}

@Composable
private fun TripList(engine: NavEngine, trip: TripDraft, onClose: () -> Unit, search: (Int) -> Unit) {
    val c = LocalVw.current
    val blue = ChainBlue
    val draft = engine.draft; val sketch = engine.sketch; val busy = engine.sketching
    val before = engine.previewing      // (turning the whole trip round is for before you set off)
    val now by rememberUpdatedState(trip)
    LookHeader(L.t("Your trip"), null, onClose, trailing = {
        if (before && (engine.startFrom != null || engine.fix != null)) LookRoundButton({
            engine.editTrip(now.reversed(engine.fix?.let { Place(L.t("Your location"), "", it.pos) }))
        }, L.t("Reverse trip")) { Icon(Icons.Rounded.SwapVert, L.t("Reverse trip"), tint = c.text, modifier = Modifier.size(24.dp)) }
    })
    // which stop is being dragged, and how far
    var held by remember { mutableStateOf(-1) }
    var dy by remember { mutableStateOf(0f) }
    var rowPx by remember { mutableStateOf(1) }
    fun target(): Int = if (held < 0) -1 else (held + Math.round(dy / rowPx)).coerceIn(0, now.stops.size - 1)
    val times = if (draft == null) engine.stopEtas else sketch?.stops.orEmpty()
    fun line(secs: Double, arrive: String, dist: Double) = arrive + " · " + Geo.fmtDur(secs) + " · " + Geo.fmtDist(dist, engine.imperial)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.tile.copy(alpha = 0.5f)).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
        TripRow({ TripDot(c.tile) { Icon(Icons.Rounded.MyLocation, null, tint = blue, modifier = Modifier.size(20.dp)) } }, trip.start?.name ?: L.t("Your location"),
            if (trip.start == null && before && engine.departAtMs <= 0L) L.t("Leave now") else "") { }
        trip.stops.forEachIndexed { i, p ->
            var menu by remember { mutableStateOf(false) }
            Box(Modifier.zIndex(if (held == i) 1f else 0f).onSizeChanged { if (it.height > 0) rowPx = it.height }
                // (only drawn somewhere else while it's dragged: the list itself changes once, when it's let go)
                .graphicsLayer {
                    val to = target()
                    translationY = if (held < 0) 0f else if (i == held) dy else if (i in (held + 1)..to) -rowPx.toFloat() else if (i in to until held) rowPx.toFloat() else 0f
                }.then(if (held == i) Modifier.clip(RoundedCornerShape(16.dp)).background(c.surface) else Modifier)) {
                val t = times.firstOrNull { it.place === p }
                TripRow({ TripDot(blue) { Text("${i + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) } }, p.name,
                    if (t != null) line(t.secs, t.arrive, t.dist) else p.sub) {
                    if (trip.stops.size > 1) Box(Modifier.size(44.dp).pointerInput(i, trip.stops.size) {
                        detectDragGestures(onDragStart = { held = i; dy = 0f }, onDragCancel = { held = -1; dy = 0f }, onDragEnd = {
                            val to = target(); val from = held
                            held = -1; dy = 0f
                            if (from >= 0 && to != from) engine.editTrip(now.move(from, to))
                        }) { ch, d -> ch.consume(); dy += d.y }
                    }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.DragIndicator, null, tint = c.sub, modifier = Modifier.size(24.dp)) }
                    TripDots(menu, { menu = it }) {
                        if (i > 0) TripChoice(Icons.Rounded.KeyboardArrowUp, L.t("Move up")) { menu = false; engine.editTrip(now.move(i, i - 1)) }
                        if (i < trip.stops.size - 1) TripChoice(Icons.Rounded.KeyboardArrowDown, L.t("Move down")) { menu = false; engine.editTrip(now.move(i, i + 1)) }
                        TripChoice(Icons.Rounded.Edit, L.t("Change")) { menu = false; search(i) }
                        TripChoice(Icons.Rounded.Flag, L.t("Make this the destination")) { menu = false; engine.editTrip(now.endAt(i)) }
                        TripChoice(Icons.Rounded.Close, L.t("Remove"), Bad) { menu = false; engine.editTrip(now.without(i)) }
                    }
                }
            }
        }
        TripRow({ TripDot(Color(0xFFEA4335)) { Icon(Icons.Rounded.Flag, null, tint = Color.White, modifier = Modifier.size(20.dp)) } }, trip.dest.name, if (draft == null) null else sketch?.let { line(it.secs, it.arrive, it.len) } ?: "",
            now = { if (draft == null) TripEnd(engine) }) {
            var menu by remember { mutableStateOf(false) }
            TripDots(menu, { menu = it }) { TripChoice(Icons.Rounded.Edit, L.t("Change")) { menu = false; search(DEST) } }
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (trip.stops.size < TripDraft.MOST) TripChip(Icons.Rounded.Add, L.t("Add stop"), blue) { search(NEW) }
        if (trip.stops.size > 1) TripChip(Icons.Rounded.Route, L.t("Best order"), c.text) { engine.bestOrder() }
    }
    if (busy > 0) Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp), color = blue, strokeWidth = 2.dp)
        Text(L.t("Working out the new times…"), color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
    }
    if (engine.draftNote.isNotBlank()) Text(engine.draftNote, color = c.sub, fontSize = 14.sp)
    if (draft == null) return
    if (sketch != null) {
        val saved = sketch.saved?.let { Math.round(it / 60.0).toInt() } ?: 0
        val tint = if (saved > 0) Good else if (saved < 0) Warn else c.text
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tint.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Geo.fmtDur(sketch.secs), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(" · " + L.t("{0} · arrive {1}", Geo.fmtDist(sketch.len, engine.imperial), sketch.arrive), color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (saved != 0) Text(L.t(if (saved > 0) "{0} min faster" else "{0} min slower", Math.abs(saved)), color = tint, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(18.dp)).background(c.tile).clickable { engine.undoTrip() }.padding(horizontal = 10.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(L.t("Undo"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(18.dp)).background(blue).clickable { engine.applyTrip() }.padding(horizontal = 10.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(L.t("Apply route"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** When you arrive on the route as it is. (Read here, so only this line redraws as it changes.) */
@Composable
private fun TripEnd(engine: NavEngine) {
    val c = LocalVw.current
    val e = engine.eta
    val r = engine.route
    val s = if (e != null && !engine.previewing) e.arrive + " · " + Geo.fmtDur(e.secs) + " · " + Geo.fmtDist(e.dist, engine.imperial)
        else if (r != null) Geo.fmtDur(r.shownTime) + " · " + Geo.fmtDist(r.len, engine.imperial) else return
    Text(s, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun TripRow(lead: @Composable () -> Unit, title: String, sub: String?, now: @Composable () -> Unit = {}, trailing: @Composable RowScope.() -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        lead()
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!sub.isNullOrBlank()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            now()
        }
        trailing()
    }
}

@Composable
private fun TripDot(fill: Color, content: @Composable () -> Unit) = Box(Modifier.size(36.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) { content() }

@Composable
private fun TripDots(open: Boolean, set: (Boolean) -> Unit, choices: @Composable () -> Unit) {
    val c = LocalVw.current
    Box(Modifier.size(44.dp).clip(CircleShape).clickable { set(true) }, contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MoreVert, L.t("Change"), tint = c.sub, modifier = Modifier.size(24.dp))
        DropdownMenu(open, { set(false) }, containerColor = c.surface2, shape = RoundedCornerShape(18.dp)) { choices() }
    }
}

@Composable
private fun TripChoice(icon: ImageVector, name: String, tint: Color = LocalVw.current.text, act: () -> Unit) =
    DropdownMenuItem(text = { Text(name, color = LocalVw.current.text, fontSize = 16.sp) }, onClick = act, leadingIcon = { Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp)) })

@Composable
private fun TripChip(icon: ImageVector, name: String, tint: Color, act: () -> Unit) {
    Row(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(LocalVw.current.tile).clickable(onClick = act).padding(start = 12.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Text(name, color = tint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Finding a place for the list: by name, one of your own, or ([along]) a kind of place along the route, listed with the time each adds. */
@Composable
private fun StopSearch(engine: NavEngine, along: Boolean, title: String, sub: String?, onBack: (() -> Unit)?, onClose: () -> Unit, pick: (Place) -> Unit) {
    val c = LocalVw.current
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        if (q.trim().length < 3) { results = emptyList(); return@LaunchedEffect }
        delay(500)
        busy = true
        results = try { engine.findPlaces(q) } catch (e: Exception) { emptyList() }
        busy = false
    }
    val blue = ChainBlue
    if (onBack != null) androidx.activity.compose.BackHandler { onBack() }
        LookHeader(title, sub, onClose, lead = if (onBack == null) null else ({
            LookRoundButton(onBack, L.t("Back")) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, L.t("Back"), tint = c.text) }
        }))
        // search first: it's what the keyboard comes up for, so it stays in view above it
        TextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            placeholder = { Text(L.t("Search for a stop to add")) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = c.sub) },
            trailingIcon = { if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = blue, strokeWidth = 2.dp) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            // the keyboard's search key: everything matching along the route, on the map
            keyboardActions = KeyboardActions(onSearch = { if (along && q.trim().length >= 2) engine.openStopSearch(q.trim()) }),
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = c.tile, unfocusedContainerColor = c.tile, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = blue,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        // see where they all are on the route, with the time each adds
        if (along && q.trim().length >= 3) Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(blue.copy(alpha = 0.12f)).border(2.dp, blue, RoundedCornerShape(20.dp))
                .clickable { engine.openStopSearch(q.trim()) }.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Map, null, tint = blue, modifier = Modifier.size(22.dp))
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Text(L.t("See them along your route"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(L.t("On the map, with the time each adds"), color = c.sub, fontSize = 13.sp)
            }
        }
        if (results.isNotEmpty()) Column(Modifier.clip(RoundedCornerShape(16.dp)).background(c.tile)) {
            results.forEach { p ->
                Row(Modifier.fillMaxWidth().clickable { pick(p) }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, null, tint = blue, modifier = Modifier.size(22.dp))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(p.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // a kind of place: the ones along the route ahead, listed in this same spot with the map zoomed out to show them. Tiles in
        // the same block as the list's Least detour / Soonest / Nearest
        if (along) {
            Text(L.t("Find along the route"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
            // (searched for along the route by these words: the search services know them in any country)
            // the same round icons as under the search bar (each named for TalkBack)
            class Kind(val term: String, val name: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val tint: Color)
            val kinds = listOfNotNull(if (ev) null else Kind("petrol station", L.t("Fuel"), Icons.Rounded.LocalGasStation, Color(0xFFEA4335)),
                Kind("EV charging station", L.t("Charger"), Icons.Rounded.EvStation, Color(0xFF34A853)), Kind("coffee", L.t("Coffee"), Icons.Rounded.LocalCafe, Color(0xFFA56BFF)),
                Kind("restaurant", L.t("Food"), Icons.Rounded.Restaurant, Color(0xFFF29900)), Kind("rest area", L.t("Services"), Icons.Rounded.LocalConvenienceStore, Color(0xFF00A3A3)),
                Kind("public toilet", L.t("Toilets"), Icons.Rounded.Wc, Color(0xFF4C8DFF)))
            // (each gets an equal share of the width, up to 56 dp, so six still fit on a small phone)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in kinds) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().widthIn(max = 56.dp).aspectRatio(1f).clip(CircleShape).background(c.tile)
                        .clickable { engine.openStopSearch(k.term, title = k.name, category = true) }, contentAlignment = Alignment.Center) {
                        Icon(k.icon, k.name, tint = k.tint, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        // your own places
        val mine = remember { listOfNotNull(engine.places.slot("home")?.let { L.t("Home") to it }, engine.places.slot("work")?.let { L.t("Work") to it }) +
            engine.places.favourites().take(4).map { "★ " + it.name to it } }
        if (mine.isNotEmpty()) {
            Text(L.t("Your places"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((name, p) in mine) Box(Modifier.clip(RoundedCornerShape(12.dp)).background(c.tile).clickable { pick(p) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)) { Text(name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            }
        }
}
