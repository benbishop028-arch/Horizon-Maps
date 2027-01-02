package com.headunit.launcher.ui

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.headunit.launcher.L

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.LocalPostOffice
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.CarRepair
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Cabin
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddRoad
import androidx.compose.foundation.layout.widthIn
import com.headunit.launcher.LaneSec
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.MapBinding
import com.headunit.launcher.Place
import com.headunit.launcher.NavEngine
import com.headunit.launcher.ArrivalInfo
import kotlinx.coroutines.delay
import com.headunit.launcher.PreferenceKeys

/** The map screen: one modern overlay for both map colour schemes. */
@Composable
fun NavOverlays(engine: NavEngine, onSettings: () -> Unit) = ImmersiveNav(engine, onSettings)

internal fun viaOf(r: com.headunit.launcher.Route): String {
    var best = ""
    var bl = 0.0
    for (i in r.steps.indices) {
        val len = (r.steps.getOrNull(i + 1)?.off ?: r.len) - r.steps[i].off
        if (len > bl && r.steps[i].street.isNotBlank()) { bl = len; best = r.steps[i].street }
    }
    return best
}

private fun sameChoice(a: com.headunit.launcher.Route, b: com.headunit.launcher.Route) =
    Math.round(a.shownTime / 60.0) == Math.round(b.shownTime / 60.0) && Math.abs(a.len - b.len) <= a.len * 0.01 && viaOf(a) == viaOf(b)

/** Which of the routes to show: two the same (the same minutes, the same distance give or take 1%, the same way) are shown once. */
internal fun routesToShow(rs: List<com.headunit.launcher.Route>): List<Int> = rs.indices.filter { j -> (0 until j).none { i -> sameChoice(rs[i], rs[j]) } }

/** The eco route is [r], or so alike that it isn't shown by itself. */
internal fun isEcoChoice(rs: List<com.headunit.launcher.Route>, r: com.headunit.launcher.Route) = com.headunit.launcher.EcoPolicy.leaf(r) || rs.any { it.eco && sameChoice(r, it) }

/** The green leaf beside an eco route. [desc]: null where "Eco" is written beside it too. */
@Composable
internal fun EcoLeaf(size: androidx.compose.ui.unit.Dp, desc: String? = L.t("Eco")) =
    Icon(androidx.compose.ui.res.painterResource(com.headunit.launcher.R.drawable.ic_eco_leaf), desc, tint = Color.Unspecified, modifier = Modifier.padding(start = 4.dp).size(size))

/** What route [i] is called in the route choice, in the app and on the car screen. "Shortest" only when it really is shorter (by 200 m
 *  or 2%): the same distance as the fastest said nothing; the fastest that is also the shortest says both. [usePct]: the percent
 *  of an electric car's battery each takes, once it's known: the eco route says how much less than the fastest that is, when it is less. */
internal fun routeChoiceLabel(rs: List<com.headunit.launcher.Route>, i: Int, usePct: (com.headunit.launcher.Route) -> Int? = { null }): String {
    val fastest = rs.indices.minByOrNull { rs[it].shownTime } ?: 0
    val shortest = rs.indices.minByOrNull { rs[it].len } ?: 0
    val shorter = shortest != fastest && rs[fastest].len - rs[shortest].len > maxOf(200.0, rs[fastest].len * 0.02)
    val r = rs[i]
    // (as good as the same as the fastest: that one isn't shown by itself then, so this card says both)
    val both = i == fastest || r.eco && sameChoice(r, rs[fastest])
    if (r.eco && !both) {
        val own = usePct(r); val top = usePct(rs[fastest])
        return L.t("Eco") + if (own != null && top != null && own < top) " · " + com.headunit.launcher.EvText.diff(own - top) else ""
    }
    if (isEcoChoice(rs, r)) return (if (both) L.t("Fastest") else routeName(rs, i, fastest, shortest, shorter)) + " · " + L.t("Eco")
    return routeName(rs, i, fastest, shortest, shorter)
}

private fun routeName(rs: List<com.headunit.launcher.Route>, i: Int, fastest: Int, shortest: Int, shorter: Boolean): String {
    val r = rs[i]
    return if (r.mine.isNotBlank()) L.t("Your route") else if (i == fastest) (if (shortest == fastest && rs.size > 1) L.t("Fastest") + " · " + L.t("Shortest") else L.t("Fastest"))
        else if (r.noToll) L.t("No tolls") else if (r.mainRoads) L.t("Main roads") else if (r.simpler) L.t("Simplest") else if (i == shortest && shorter) L.t("Shortest") else L.t("Alternative")
}

/** Electric: what you'd arrive with on route [r], on its card (the app's and the car screen's), when the battery's level is known. */
@Composable
internal fun BatteryLine(engine: NavEngine, r: com.headunit.launcher.Route, size: androidx.compose.ui.unit.TextUnit) {
    val (text, low) = engine.evArriveLine(r) ?: return
    val c = LocalVw.current
    val col = if (low == 0) c.text else delayTint(if (low == 1) 1 else 10, c.surface)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Icon(Icons.Rounded.BatteryStd, null, tint = if (low == 0) c.sub else col, modifier = Modifier.size(14.dp))
        Text(text, color = col, fontSize = size, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Electric: a route's time and, beside it, its distance, battery and arrival ([rest]): under it where they don't fit, so none is cut off. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun EvTimeRow(time: String, timeSize: androidx.compose.ui.unit.TextUnit, rest: String, size: androidx.compose.ui.unit.TextUnit) {
    val c = LocalVw.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(time, color = c.text, fontSize = timeSize, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.CenterVertically))
        Text(rest, color = c.sub, fontSize = size, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.CenterVertically))
    }
}

/** The start or the destination on the route choice: a tap picks another. [onClear]: a cross in place of the arrow. */
@Composable
private fun EndRow(text: String, desc: String, strong: Boolean = false, onClear: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(c.tile).clickable(onClickLabel = desc) { onClick() }.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = c.text, fontSize = if (strong) 16.sp else 15.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Box((if (onClear != null) Modifier.clickable { onClear() } else Modifier).size(42.dp), contentAlignment = Alignment.Center) {
            Icon(if (onClear != null) Icons.Rounded.Close else Icons.Rounded.ExpandMore, if (onClear != null) L.t("Your location") else desc, tint = c.sub, modifier = Modifier.size(20.dp))
        }
    }
}

/** Journey overview: route options plus a Start button that fills up and starts by itself after 5 s. */
@Composable
internal fun BoxScope.RoutePreview(engine: NavEngine) {
    val c = LocalVw.current
    val rs = engine.routes.take(3)
    if (rs.isEmpty()) return
    val fastest = rs.indices.minByOrNull { rs[it].shownTime } ?: 0
    val progress = remember { Animatable(0f) }
    // planning an arrive-by trip (or having the picker open) stops the countdown: you are not leaving now
    var arriveBy by remember { mutableStateOf(false) }
    // which of the panel's choices is open under its button ("leave", "stops" or "more" for ⋯), or none; the countdown waits
    // while one is open, so the drive doesn't start while you're choosing
    var openPart by remember { mutableStateOf("") }
    LaunchedEffect(engine.dest) { openPart = "" }
    // the page to pick another start from, opened by the From line
    var picking by remember { mutableStateOf(false) }
    if (picking) StartFromPage(engine) { picking = false }
    // the same page for the destination, opened by the line under it
    var pickingTo by remember { mutableStateOf(false) }
    if (pickingTo) StartFromPage(engine, to = true) { pickingTo = false }
    val browsing = openPart.isNotEmpty()
    // (also while a walking route is looked for after Walk was tapped, so the drive doesn't start meanwhile)
    // (and with Walk or Cycle chosen: those start only when Start is tapped)
    // (nor from another start than where you are: that is planning, not leaving)
    val hold = arriveBy || picking || pickingTo || engine.startFrom != null || engine.voiceHold || engine.flyingOver || engine.walkFinding || engine.tripMode != "drive" || engine.dest?.let { d -> engine.plannedTrips.any { Geo.dist(it.dest.pos, d.pos) < 50.0 } } == true
    val autoStart = engine.prefs.b(PreferenceKeys.AUTO_START_ROUTE, true)
    val countdownMs = engine.prefs.i(PreferenceKeys.AUTO_START_SECONDS, 10).coerceIn(3, 30) * 1000
    LaunchedEffect(engine.active, engine.routes, hold, autoStart, countdownMs, engine.tripMode, browsing, engine.busy) {
        progress.snapTo(0f)
        // (busy: another start or destination was just picked, and these are still the old routes)
        if (hold || !autoStart || browsing || engine.busy) return@LaunchedEffect
        progress.animateTo(1f, tween(countdownMs, easing = LinearEasing))
        if (!engine.stopMode && engine.tripMode == "drive") engine.beginNavigation()
    }
    if (arriveBy) WhenDialog(engine, arrive = true) { arriveBy = false }
    // planned from somewhere else: there's nothing to start here, so the button schedules or saves it
    val elsewhere = engine.startFrom != null
    var scheduling by remember { mutableStateOf(false) }
    if (scheduling) WhenDialog(engine, arrive = false) { scheduling = false }
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    // a phone held sideways: too short for the panel across the bottom (it covered nearly all the map, GitHub), so it becomes a
    // column down the left with the route fitted beside it. (Head units are wider than 1000, so they keep the usual layout.)
    // (Horizon: every wide screen, as a card at the top left with the map beside it)
    val sideways = if (c.dock) conf.screenWidthDp > conf.screenHeightDp && conf.screenWidthDp >= 600
        else conf.screenHeightDp < 480 && conf.screenWidthDp < 1000 && conf.screenWidthDp > conf.screenHeightDp
    val sideW = if (c.dock) minOf(430, (conf.screenWidthDp * 0.55f).toInt()) else minOf(400, conf.screenWidthDp / 2)
    LaunchedEffect(sideways, sideW, conf.screenWidthDp) {
        engine.map.previewRight = c.dock && engine.layoutMirrored
        val f = if (sideways) sideW.toDouble() / conf.screenWidthDp.coerceAtLeast(1) else 0.0
        if (f != engine.map.previewSide) { engine.map.previewSide = f; engine.refitPreview() }
    }
    // an upright phone: the start and destination in a card at the top and the routes side by side along the bottom, so more of the map shows
    // (as the mockup agreed on 31 December). Other screens keep the one panel
    val split = c.dock && !sideways && conf.screenWidthDp < 720 && conf.screenHeightDp >= 480 && remember { engine.onPhone() }
    val view = androidx.compose.ui.platform.LocalView.current
    // where the cards are ([i] 1: the one at the top), for HERE's credit and for fitting the routes between them
    fun placed(i: Int): Modifier = Modifier.onGloballyPositioned { q ->
        val all = q.parentLayoutCoordinates?.size
        if (all != null && all.width > 0 && all.height > 0) { val b = q.boundsInParent(); engine.choiceBoxes[i].let { it[0] = b.left / all.width; it[1] = b.top / all.height; it[2] = b.right / all.width; it[3] = b.bottom / all.height } }
        if (split && view.height > 0) {
            val r = q.boundsInRoot(); val m = engine.map
            val f = if (i == 1) r.bottom.toDouble() / view.height else 1.0 - r.top.toDouble() / view.height
            // (fitted again only when a card has really changed size)
            if (Math.abs(f - (if (i == 1) m.previewTop else m.previewBottom)) > 0.03) { if (i == 1) m.previewTop = f else m.previewBottom = f; engine.refitPreview() }
        }
    }
    androidx.compose.runtime.LaunchedEffect(split) { if (!split) { engine.map.previewTop = 0.0; engine.map.previewBottom = 0.0; engine.choiceBoxes[1].fill(0f) } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { engine.map.previewSide = 0.0; engine.map.previewTop = 0.0; engine.map.previewBottom = 0.0; engine.choiceBoxes.forEach { it.fill(0f) } } }
    // flying over the route: the panel steps aside so the flight can be seen, leaving one small pill to stop it
    if (engine.flyingOver) {
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).floating(28.dp).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(L.t("Flying…"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Pill(L.t("Stop"), true, { engine.stopFlyOver() })
        }
        return
    }
    val fmt = com.headunit.launcher.Clock.format()
    val baseMs = if (engine.departAtMs > 0) engine.departAtMs else System.currentTimeMillis()
    // Drive, Walk or Cycle (phone): with Walk or Cycle chosen, the rows that are only for driving are hidden
    val mode = engine.tripMode
    val driving = mode == "drive"
    // (a phone held sideways has no height to spare: there the start is a button beside Leave)
    // (nor has a small head unit with an electric car: the battery's row above pushed the Start button off the bottom)
    val battRow = sideways && driving && engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    val fromLine = c.dock && conf.screenHeightDp >= if (battRow) 540 else 480
    val destPart: @Composable (Modifier) -> Unit = { m ->
        if (fromLine) Row(m, verticalAlignment = Alignment.CenterVertically) {
            // from a ring down a dotted line to a red square
            val line = c.sub; val accent = c.accent
            androidx.compose.foundation.Canvas(Modifier.width(24.dp).height(90.dp)) {
                val x = 8.dp.toPx(); val y0 = 21.dp.toPx(); val y1 = size.height - 21.dp.toPx(); val s = 9.dp.toPx()
                drawCircle(accent, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, y0), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                drawLine(line, androidx.compose.ui.geometry.Offset(x, y0 + 9.dp.toPx()), androidx.compose.ui.geometry.Offset(x, y1 - 7.dp.toPx()), 2.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                drawRoundRect(Color(0xFFE53935), androidx.compose.ui.geometry.Offset(x - s / 2, y1 - s / 2), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val sf = engine.startFrom
                EndRow(sf?.let { listOf(it.name, it.sub).filter { t -> t.isNotBlank() }.distinct().joinToString(", ") } ?: L.t("Your location"), L.t("Start from"),
                    onClear = if (sf != null) ({ engine.planFrom(null) }) else null) { picking = true }
                EndRow(engine.dest?.name ?: "", L.t("Destination"), strong = true) { pickingTo = true }
            }
        } else Column(m.clip(RoundedCornerShape(12.dp)).clickable { pickingTo = true }.padding(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("Destination"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Icon(Icons.Rounded.ExpandMore, null, tint = c.sub, modifier = Modifier.size(20.dp))
            }
            Text(engine.dest?.name ?: "", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    // the ⋯ button's choices, each with its name (they were five pictures with no words, and Fly over route and Demo had a row of
    // their own): favourite, set as Home or Work, save the route, send it to the car, fly over it, demo drive
    val flyOn = driving && engine.prefs.b(PreferenceKeys.FLYOVER, true)
    val demoOn = driving && !elsewhere && engine.prefs.b(PreferenceKeys.DEMO, false)
    val morePart: @Composable () -> Unit = {
        val d = engine.dest
        if (d != null) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fav = engine.places.isFavourite(d)
            PanelChip(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, L.t("Favourite"), fav, tint = if (fav) Warn else null) {
                if (fav || engine.keepable(d)) engine.toast(if (engine.places.toggleFavourite(d)) L.t("Saved to favourites") else L.t("Removed from favourites"), 2000)
            }
            PanelChip(Icons.Rounded.Home, L.t("Set as home"), false) { if (engine.keepable(d)) { engine.places.setSlot("home", d); engine.toast(L.t("Home set to {0}", d.name), 2500) } }
            PanelChip(Icons.Rounded.Work, L.t("Set as work"), false) { if (engine.keepable(d)) { engine.places.setSlot("work", d); engine.toast(L.t("Work set to {0}", d.name), 2500) } }
            // Save route: the destination, the stops and the road picked, to plan again later (the star already saves the place)
            val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
            val routeSaved = remember(rawRoutes, engine.active, engine.routes, engine.via) { engine.routeIsSaved() }
            PanelChip(Icons.Rounded.AddRoad, L.t("Save route"), routeSaved) { engine.toggleSaveRoute() }
            // paired with your car (Settings > Places & trips): send it there instead of driving it from here
            if (engine.prefs.s(PreferenceKeys.LINK_ROLE, "") == "phone" && engine.prefs.s(PreferenceKeys.LINK_CODE, "").isNotBlank())
                PanelChip(Icons.Rounded.DirectionsCar, L.t("Send to car"), false) { engine.sendToCar(d) }
            if (flyOn) PanelChip(Icons.Rounded.PlayArrow, L.t("Fly over route"), false) { openPart = ""; engine.flyOver() }
            if (demoOn) PanelChip(Icons.Rounded.DirectionsCar, L.t("Demo"), engine.demoNext) { engine.toggleDemoNext() }
        }
    }
    Column(
        (if (sideways && c.dock) Modifier.align(if (engine.layoutMirrored) Alignment.TopEnd else Alignment.TopStart).padding(16.dp).width(sideW.dp).verticalScroll(rememberScrollState())
        else if (c.dock) Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 16.dp).fillMaxWidth().then(placed(0))
        else if (sideways) Modifier.align(Alignment.BottomStart).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp).width(sideW.dp)
            .verticalScroll(rememberScrollState(), reverseScrolling = true)
        else Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 4.dp).fillMaxWidth()).then(placed(0)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
    val selRoute = rs.getOrNull(engine.active)
    // fuel estimate from the economy and pump price set in Settings > Driving (blank = not shown)
    val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    val mpg = engine.prefs.s(if (ev) "evmpk" else "fuelmpg", "").toDoubleOrNull()?.takeIf { it > 0 }
    val ppl = pricePence(engine.prefs.s(if (ev) "evppk" else "fuelppl", ""), ev, engine.prefs)
    val costText = if (mpg != null && ppl != null && selRoute != null)
        (if (ev) L.t("Charging about ") else L.t("Fuel about ")) + formatMoney(engine.prefs, 
            if (ev) (engine.evUse[selRoute] ?: (selRoute.len / 1609.344 / mpg)) * ppl / 100.0 else selRoute.len / 1609.344 / mpg * 4.54609 * ppl / 100.0) else null
    if (driving) AvoidingRow(engine); ZonesRow(engine)
    if (driving && engine.routeWx.isNotEmpty()) {
        val fahr = isImperial(engine.prefs)
        Row(
            Modifier.floating(50.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(L.t("Weather on route"), color = c.sub, fontSize = 13.sp)
            engine.routeWx.forEach { w ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(wxIcon(w.code), null, tint = wxTint(w.code), modifier = Modifier.size(24.dp))
                    Column(Modifier.padding(start = 6.dp)) {
                        Text((if (fahr) Math.round(w.temp * 9 / 5 + 32) else Math.round(w.temp)).toString() + "°", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(L.t("in {0}", if (w.minutes >= 60) "${w.minutes / 60} h ${w.minutes % 60} min" else "${w.minutes} min") + (if (w.rain >= 40) " · ${w.rain}%" else ""), color = if (w.rain >= 60) Warn else c.sub, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    // Leave and Stops are two small buttons inside the panel (they were two bars floating over the map above it); each opens its
    // choices in a row under it. "more" is the ⋯ button: saving the place or the route, Fly over route and Demo
    // (a lorry park is looked for from here; everything else is in Your trip, which these buttons open)
    val lorryStops = engine.prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
    val stopsPart: @Composable () -> Unit = {
        Pill(L.t("+ Fuel"), engine.stopMode && engine.nearbyKind == "fuel", { engine.stopMode = true; engine.loadNearby("fuel", false) })
        Pill(L.t("+ Charger"), engine.stopMode && engine.nearbyKind == "charging", { engine.stopMode = true; engine.loadNearby("charging", false) })
        if (engine.prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry") Pill(L.t("+ Lorry park"), engine.stopMode && engine.nearbyKind == "lorrypark", { engine.stopMode = true; engine.loadNearby("lorrypark", false) })
        Pill(if (engine.via.isEmpty()) L.t("+ Stop") else L.t("Edit stops"), false, { engine.stopsEditor = true })
    }
    val leavePart: @Composable () -> Unit = {
        for ((label, m) in listOf(L.t("Now") to 0, L.t("+15 min") to 15, L.t("+30 min") to 30, "+1 h" to 60, "+2 h" to 120)) {
            Pill(label, engine.departMin == m, { if (engine.departMin != m) engine.setDeparture(m); openPart = "" })
        }
        Pill(L.t("Arrive by…"), hold, { arriveBy = true; openPart = "" })
    }
    // (on a phone: a head unit is in the car, so it keeps Start navigation alone)
    val onPhone = remember { engine.onPhone() }
    // (the time you'd leave, once it's later than now)
    val leaveNow = if (engine.departAtMs > 0) fmt.format(java.util.Date(engine.departAtMs)) else L.t("Now")
    val chipsPart: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // which of your saved vehicles the route is for, once there are two or more (#876)
            if (driving) com.headunit.launcher.Garage.all(engine.prefs).takeIf { it.size > 1 }?.let { l ->
                val now = com.headunit.launcher.Garage.inUse(engine.prefs)
                l.firstOrNull { it.id == now }?.let { v -> PanelChip(vehicleIcon(v.kind), v.name, openPart == "vehicle") { openPart = if (openPart == "vehicle") "" else "vehicle" } }
            }
            PanelChip(Icons.Rounded.Schedule, L.t("Leave") + " · " + leaveNow, openPart == "leave") {
                openPart = if (openPart == "leave") "" else "leave"
            }
            if (!fromLine) PanelChip(Icons.Rounded.MyLocation, L.t("Start from") + " · " + (engine.startFrom?.name ?: L.t("Your location")), engine.startFrom != null) { picking = true }
            if (elsewhere && driving) PanelChip(Icons.Rounded.PlayArrow, L.t("Demo route"), false) { engine.demoRoute() }
            // (not while the car screen is there already: the trip is started on it straight away)
            if (onPhone && driving && !com.headunit.launcher.RouteSync.carOn) PanelChip(Icons.Rounded.DirectionsCar, L.t("Save for Android Auto"), false) { engine.saveForCar() }
            // (Horizon: the button beside Start does this, so the chip is only there to name the stops you have)
            if (!c.dock || engine.via.isNotEmpty()) PanelChip(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("+ Stop") else engine.via.joinToString(" › ") { it.name }, openPart == "stops") {
                if (lorryStops) openPart = if (openPart == "stops") "" else "stops" else engine.stopsEditor = true
            }
            engine.destRain?.let { Text(it, color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        }
        if (openPart == "leave") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) { leavePart() }
        if (openPart == "vehicle") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) { VehiclePills(engine) { openPart = "" } }
        if (openPart == "stops") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) { stopsPart() }
    }
    // electric: the battery now, the least you want to arrive with, and the eco route; a charging stop is then suggested
    // below if the trip needs one
    if (ev && driving) Row(
        Modifier.floating(50.dp).horizontalScroll(rememberScrollState()).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val pct = engine.prefs.i(PreferenceKeys.EV_CHARGE_PCT, 80).coerceIn(5, 100)
        val minArr = engine.prefs.i(PreferenceKeys.EV_MIN_ARRIVE, 20)
        Text(L.t("Battery now"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 10.dp))
        // (1% a tap, and held down it runs on: it went in tens, so 32% or 35% couldn't be set, Dry-Secretary2456)
        val setPct = { d: Int -> engine.prefs.put(PreferenceKeys.EV_CHARGE_PCT, (engine.prefs.i(PreferenceKeys.EV_CHARGE_PCT, 80).coerceIn(5, 100) + d).coerceIn(5, 100)) }
        // (the car's own level over Android Auto when it gives one: nothing to set then)
        val carPct = com.headunit.launcher.CarData.soc
        if (carPct != null) Text("$carPct% · " + L.t("from car"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
        else {
            StepPill("−", { setPct(-1) }, { engine.refreshEvPlan() })
            Text("$pct%", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
            StepPill("+", { setPct(1) }, { engine.refreshEvPlan() })
        }
        Text(L.t("Arrive with at least"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 14.dp, end = 4.dp))
        for (m in listOf(10, 20, 30)) Pill("$m%", minArr == m, { engine.prefs.put(PreferenceKeys.EV_MIN_ARRIVE, m); engine.refreshEvPlan() })
        val eco = engine.ecoOn
        Pill(if (eco) L.t("Eco route ✓") else L.t("Eco route"), eco, { engine.prefs.put(PreferenceKeys.ROUTE_ECO, !eco); engine.rerouteForSettings() })
    }
    if (driving) FuelSuggestionRow(engine)
    // landscape: everything in one row. Portrait (narrow): destination on top, the route choices across, Start underneath.
    // (an upright head unit or tablet too: side by side, the names and routes were cut short there)
    val narrowP = conf.screenWidthDp < 720 || sideways || conf.screenHeightDp > conf.screenWidthDp && conf.screenWidthDp < 1000
    val moreBtn: @Composable () -> Unit = {
        RoundBtn(Icons.Rounded.MoreHoriz, { openPart = if (openPart == "more") "" else "more" }, size = 46.dp, active = openPart == "more")
    }
    val shown = remember(rs, engine.choiceTick) { routesToShow(rs) }
    fun routeLabel(i: Int): String = routeChoiceLabel(rs, i, engine::evUsePct)
    // one route's figures: the time, distance and arrival, the stops, the way or the traffic, tolls, fuel and lorry limits.
    // [compact]: a row in the upright panel, with the time and distance on one line
    val routeBody: @Composable (Int, Boolean) -> Unit = { i, compact ->
        val r = rs[i]
        val sel = i == engine.active
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(routeLabel(i).uppercase(), Modifier.weight(1f, fill = false), color = if (sel) c.accent else c.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = if (narrowP) 0.3.sp else 1.sp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            if (isEcoChoice(rs, r)) EcoLeaf(16.dp, null)
        }
        val dist = Geo.fmtDist(r.len, engine.imperial); val at = fmt.format(java.util.Date(baseMs + (r.shownTime * 1000).toLong()))
        val distLine = L.t("{0} · arrive {1}", dist, at)
        // electric: the battery it takes beside the distance, and the arrival time beside the way (narrow cards) or after it (rows)
        val use = engine.evUseText(r)
        if (compact && use != null) EvTimeRow(Geo.fmtDur(r.shownTime), 20.sp, "$dist · $use · $at", 13.sp)
        else if (compact) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Geo.fmtDur(r.shownTime), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(distLine, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
        } else {
            Text(Geo.fmtDur(r.shownTime), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(if (use != null) "$dist · $use" else distLine, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Show each intermediate stop's own distance and arrival time for this route option (#405).
        val stopEtas = remember(r, engine.via, baseMs) { engine.previewStopEtas(r, baseMs) }
        stopEtas.forEach { stop ->
            Text(L.t("Stop: {0}", stop.place.name), color = c.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(L.t("{0} · arrive {1}", Geo.fmtDist(stop.dist, engine.imperial), stop.arrive), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val via = viaOf(r)
        val delayMin = Math.round(r.shownDelay / 60.0).toInt()
        val mine = mineLine(rs, r)
        Text(
            (if (use != null && !compact) "$at · " else "") + (mine ?: if (delayMin >= 1) L.t("+{0} min traffic", delayMin) else if (via.isNotEmpty()) "via $via" else L.t("No delays")),
            color = if (mine != null) delayTint(0, c.surface) else if (delayMin >= 1) delayTint(delayMin, c.surface) else c.sub, fontSize = 13.sp, maxLines = if (use != null && !compact) 2 else 1, overflow = TextOverflow.Ellipsis,
        )
        // toll roads: which routes have them, and how much longer the toll-free one takes (Luís Pedro Antunes)
        if (r.noToll) {
            val extra = Math.round((r.shownTime - rs[fastest].shownTime) / 60.0).toInt()
            Text(if (extra >= 1) L.t("No tolls · +{0} min", extra) else L.t("No tolls"), color = delayTint(0, c.surface), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else tollLine(engine.prefs, rs, r)?.let { Text(it, color = delayTint(1, c.surface), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        BatteryLine(engine, r, 13.sp)
        // roughly what this route costs in fuel (or charging), from Settings › Fuel (pc4096)
        if (mpg != null && ppl != null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            Icon(if (ev) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation, null, tint = c.sub, modifier = Modifier.size(13.dp))
            // (≈ in place of "Fuel about": the pump or plug icon already says what it is, GitHub #272)
            Text("≈ " + formatMoney(engine.prefs,
                if (ev) (engine.evUse[r] ?: (r.len / 1609.344 / mpg)) * ppl / 100.0 else r.len / 1609.344 / mpg * 4.54609 * ppl / 100.0),
                color = c.text.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
        }
        LorryBadge(r)
        if (i == engine.active) LorryCheck(engine, r)
    }
    // upright: the routes as rows, one under another, the chosen one outlined
    val routeRows: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().heightIn(max = (conf.screenHeightDp * 0.34f - if (battRow && conf.screenHeightDp < 540) 32f else 0f).dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in shown) Column(Modifier.fillMaxWidth().inset(if (c.dock) 20.dp else 16.dp, if (i == engine.active) c.accent else null)
                .then(if (c.dock && i == engine.active) Modifier.border(2.dp, c.accent, RoundedCornerShape(20.dp)) else Modifier)
                .clickable { engine.selectRoute(i) }.padding(horizontal = 14.dp, vertical = 7.dp)) { routeBody(i, true) }
        }
    }
    // upright on a phone: two or three routes side by side, each small, with the chosen one's stops and lorry limits on lines under them
    val routeTiles: @Composable () -> Unit = {
        fun dist(i: Int) = Geo.fmtDist(rs[i].len, engine.imperial)
        fun arrive(i: Int) = fmt.format(java.util.Date(baseMs + (rs[i].shownTime * 1000).toLong()))
        // (a long distance or "7:43 pm": on two lines, for all of them alike)
        val long = shown.size > 2 && shown.any { dist(it).length + arrive(it).length > 11 }
        // electric: the battery it takes goes beside the distance and the arrival time beside the way, or, where that's too wide, the battery
        // on a line of its own, for all of them alike
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val room = with(androidx.compose.ui.platform.LocalDensity.current) { ((conf.screenWidthDp - 64 - 7 * (shown.size - 1)) / shown.size - 20).dp.toPx() }
        val wide = shown.any { i -> engine.evUseText(rs[i])?.let { measurer.measure(dist(i) + " · " + it, androidx.compose.ui.text.TextStyle(fontSize = 12.sp)).size.width > room } == true }
        Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (i in shown) {
                val r = rs[i]; val sel = i == engine.active
                Column(Modifier.weight(1f).fillMaxHeight().inset(16.dp, if (sel) c.accent else null).then(if (sel) Modifier.border(2.dp, c.accent, RoundedCornerShape(16.dp)) else Modifier)
                    .clickable { engine.selectRoute(i) }.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    @Composable fun small(t: String, col: Color, lines: Int = 1) = Text(t, color = col, fontSize = 12.sp, lineHeight = 15.sp, maxLines = lines, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(routeLabel(i).substringBefore(" · ").uppercase(), Modifier.weight(1f, fill = false), color = if (sel) c.accent else c.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        // (a leaf, as "Fastest · Eco" doesn't fit)
                        if (isEcoChoice(rs, r)) EcoLeaf(14.dp)
                    }
                    val time = Geo.fmtDur(r.shownTime)
                    Text(time, color = c.text, fontSize = if (shown.size > 2 && time.length > 7) 16.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    val use = engine.evUseText(r); val at = if (use != null) arrive(i) + " · " else ""
                    if (use != null) { if (wide) { small(dist(i), c.sub); small(use, c.sub) } else small(dist(i) + " · " + use, c.sub) }
                    else if (long) { small(dist(i), c.sub); small(arrive(i), c.sub) } else small(dist(i) + " · " + arrive(i), c.sub)
                    val delayMin = Math.round(r.shownDelay / 60.0).toInt(); val mine = mineLine(rs, r); val via = viaOf(r)
                    if (mine != null) small(at + mine, delayTint(0, c.surface), 2)
                    else if (delayMin >= 1) small(at + L.t("+{0} min traffic", delayMin), delayTint(delayMin, c.surface), 2)
                    else small(at + if (via.isNotEmpty()) "via $via" else L.t("No delays"), c.sub)
                    if (r.noToll) {
                        val extra = Math.round((r.shownTime - rs[fastest].shownTime) / 60.0).toInt()
                        if (extra >= 1) small(L.t("+{0} min", extra), delayTint(0, c.surface))
                    } else tollLine(engine.prefs, rs, r)?.let { small(it, delayTint(1, c.surface), 2) }
                    BatteryLine(engine, r, 12.sp)
                    if (mpg != null && ppl != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (ev) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation, null, tint = c.sub, modifier = Modifier.padding(end = 3.dp).size(12.dp))
                        small("≈ " + formatMoney(engine.prefs, if (ev) (engine.evUse[r] ?: (r.len / 1609.344 / mpg)) * ppl / 100.0 else r.len / 1609.344 / mpg * 4.54609 * ppl / 100.0), c.sub)
                    }
                }
            }
        }
        if (selRoute != null) {
            val stops = remember(selRoute, engine.via, baseMs) { engine.previewStopEtas(selRoute, baseMs) }
            if (stops.isNotEmpty() || selRoute.lorry.isNotEmpty()) Column(Modifier.fillMaxWidth().heightIn(max = 96.dp).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
                stops.forEach { s -> Text(L.t("Stop: {0}", s.place.name) + " · " + L.t("{0} · arrive {1}", Geo.fmtDist(s.dist, engine.imperial), s.arrive), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                LorryBadge(selRoute); LorryCheck(engine, selRoute)
            }
        }
    }
    val routeCards: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        for (i in shown) {
            val sel = i == engine.active
            Column(
                Modifier.weight(1f).inset(18.dp, if (sel) c.accent else null)
                    .clickable { engine.selectRoute(i) }.padding(horizontal = 14.dp, vertical = 9.dp),
            ) { routeBody(i, false) }
        }
    }
    // (taller with large writing: its two lines were cut off)
    val barH = (if (split) 52.dp else if (c.dock) 60.dp else 72.dp) * conf.fontScale.coerceIn(1f, 1.5f)
    val startBtn: @Composable (Modifier) -> Unit = { m ->
        Box(
            m.height(barH).clip(RoundedCornerShape(if (c.dock) 20.dp else 36.dp))
                // (by day the part still to fill is a darker blue: a pale one left the white writing unreadable)
                .background(if (c.dock && (hold || !autoStart || browsing)) c.accent else if (c.dock && !c.dark) androidx.compose.ui.graphics.lerp(c.accent, Color.Black, 0.38f) else c.accent.copy(alpha = 0.30f))
                .clickable { if (elsewhere) scheduling = true else engine.beginNavigation() },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(progress.value).background(c.accent))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // always on one line (in Dutch it wrapped and was cut off, smikkelvriend): a long wording is written a little smaller
                FitText(L.t(if (elsewhere) "Schedule route" else if (engine.demoNext) "Start demo drive" else "Start navigation"), Color.White, 17f, Modifier.padding(horizontal = 10.dp), weight = FontWeight.Bold)
                val waiting = !elsewhere && !engine.walkFinding && !(hold && !engine.voiceHold && engine.startFrom == null && !picking && !pickingTo) && !(autoStart && !hold && !browsing)
                // (the low button says so only while it counts down or waits for something)
                if (!split || !waiting) Text(if (elsewhere) L.t("Pick a time or save it") else if (engine.walkFinding) L.t("Finding a walking route…") else if (hold && !engine.voiceHold && engine.startFrom == null && !picking && !pickingTo) L.t("Planned for later") else if (autoStart && !hold && !browsing) L.t("Starting in {0} s", kotlin.math.ceil((1f - progress.value) * (countdownMs / 1000f)).toInt()) else L.t("Tap to start"), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
            }
        }
    }
    // "Save for later" beside it: the route, stops and all, among your saved ones and back to the map, nothing started (it was only
    // under ⋯, Inaccurate21 #867)
    val laterBtn: @Composable (Modifier) -> Unit = { m ->
        Box(m.height(barH).clip(RoundedCornerShape(if (c.dock) 20.dp else 36.dp)).background(c.tile).clickable { engine.saveForLater() }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(L.t("Save for later"), color = c.text, fontSize = 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    // Walk and Cycle (phone only, not on a head unit or Android Auto, nor for a trip with stops or while choosing one, and only when it isn't too far): worked out once
    // per destination and once a position is known, not with every position update
    val hasFix by remember { androidx.compose.runtime.derivedStateOf { engine.fix != null } }
    val dPos = engine.dest?.pos
    val modesOk = onPhone && !engine.isCar && !engine.stopMode && engine.via.isEmpty()
    val walkSecs = remember(dPos, hasFix) { dPos?.let { engine.walkEstimateSecs(it) } }
    val bikeSecs = remember(dPos, hasFix) { dPos?.let { engine.walkEstimateSecs(it, bike = true) } }
    val showWalk = modesOk && (walkSecs != null || mode == "walk")
    val showBike = modesOk && (bikeSecs != null || mode == "cycle")
    val rounds = showWalk || showBike || !driving
    // the walking or cycling route in place of the driving routes: one card with its time and distance
    val modeCard: @Composable RowScope.() -> Unit = {
        val bike = mode == "cycle"
        val r = engine.modeRoute
        Column(Modifier.weight(1f).inset(18.dp, c.accent).padding(horizontal = 14.dp, vertical = 9.dp)) {
            Text(L.t(if (bike) "Cycle" else "Walk").uppercase(), color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = if (narrowP) 0.3.sp else 1.sp,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            if (r == null) {
                Text("…", color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(L.t(if (bike) "Finding a cycling route…" else "Finding a walking route…"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                // (timed at the same easy pace the walk or ride screen starts with, so the time doesn't jump when it starts)
                val secs = r.len / engine.modeSpeed(bike)
                Text(Geo.fmtDur(secs), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(L.t("{0} · arrive {1}", Geo.fmtDist(r.len, engine.imperial), fmt.format(java.util.Date(System.currentTimeMillis() + (secs * 1000).toLong()))), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    // Start walking / Start cycling: no countdown, it starts when tapped (once the route is found)
    val modeStart: @Composable (Modifier) -> Unit = { m ->
        val bike = mode == "cycle"
        val r = engine.modeRoute
        Box(
            m.height(barH).clip(RoundedCornerShape(if (c.dock) 20.dp else 36.dp)).background(if (r != null) c.accent else c.accent.copy(alpha = 0.30f))
                .clickable(enabled = r != null) { engine.startMode() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(L.t(if (bike) "Start cycling" else "Start walking"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                Text(if (r == null) L.t(if (bike) "Finding a cycling route…" else "Finding a walking route…")
                    else Geo.fmtDur(r.len / engine.modeSpeed(bike)) + " · " + Geo.fmtDist(r.len, engine.imperial),
                    color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    // Drive, Walk and Cycle, always in that order: the one chosen is the start bar ([sel] sizes it), the others small round buttons
    val modeItems: @Composable RowScope.(Modifier) -> Unit = { sel ->
        if (driving) startBtn(sel) else ModeBtn(Icons.Rounded.DirectionsCar, L.t("Drive"), split) { engine.pickMode("drive") }
        if (showWalk) { if (mode == "walk") modeStart(sel) else ModeBtn(Icons.Rounded.DirectionsWalk, L.t("Walk"), split) { engine.pickMode("walk") } }
        if (showBike) { if (mode == "cycle") modeStart(sel) else ModeBtn(Icons.Rounded.DirectionsBike, L.t("Cycle"), split) { engine.pickMode("cycle") } }
    }
    // one solid panel (not see-through: the map's names showed through it), with nothing floating over the map above it
    val solid = Modifier.fillMaxWidth().panel(12.dp, Look.card(28.dp), c.surface.copy(alpha = 1f)).padding(if (c.dock) 16.dp else 12.dp)
    if (!narrowP) Column(solid, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            destPart(Modifier.width(150.dp))
            if (driving) routeCards() else modeCard()
            // (a little shorter with Walk and Cycle beside it, to leave the route cards their room)
            if (driving && !rounds && conf.screenWidthDp >= 900) laterBtn(Modifier.width(130.dp))
            modeItems(Modifier.width(if (rounds) 180.dp else 210.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundBtn(Icons.Rounded.Close, { engine.endRoute() }, size = 46.dp)
                moreBtn()
            }
        }
        if (openPart == "more") morePart()
        if (driving) chipsPart()
        // (no room for it beside Start)
        if (driving && (rounds || conf.screenWidthDp < 900)) laterBtn(Modifier.fillMaxWidth())
    } else Column(solid, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!split) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                destPart(Modifier.weight(1f))
                moreBtn()
                RoundBtn(Icons.Rounded.Close, { engine.endRoute() }, size = 46.dp)
            }
            if (openPart == "more") morePart()
        }
        // (one route, or very large writing: a full row each, as there was)
        if (driving) { if (split && shown.size > 1 && (shown.size == 2 || conf.fontScale <= 1.2f)) routeTiles() else routeRows() } else Row(Modifier.fillMaxWidth()) { modeCard() }
        if (driving) chipsPart()
        // Start, with Walk and Cycle as round buttons beside it (#199: never squeezed together)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.dock && driving) Box(Modifier.size(if (split) 52.dp else 60.dp).clip(RoundedCornerShape(20.dp)).background(if (openPart == "stops") c.accent.copy(alpha = 0.22f) else c.tile).clickable { if (lorryStops) openPart = if (openPart == "stops") "" else "stops" else engine.stopsEditor = true }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AddLocationAlt, L.t("Add stop"), tint = c.accent, modifier = Modifier.size(28.dp))
            }
            if (driving && !rounds) laterBtn(Modifier.weight(1f))
            modeItems(Modifier.weight(if (driving && !rounds) 1.35f else 1f))
        }
        // (with Walk and Cycle on that row too, a row of its own: three small buttons and two long ones don't fit)
        if (driving && rounds) laterBtn(Modifier.fillMaxWidth())
    }
    }
    // (not over the list of fuel stations or chargers for a stop, or the turn list, which open there)
    val topUp = split && engine.nearbyKind == null && !engine.itineraryOpen
    LaunchedEffect(topUp) { if (!topUp) engine.choiceBoxes[1].fill(0f) }
    if (topUp) Column(Modifier.align(Alignment.TopCenter).padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth().then(placed(1))
        .panel(12.dp, Look.card(26.dp), c.surface.copy(alpha = 1f)).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            destPart(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundBtn(Icons.Rounded.Close, { engine.endRoute() }, size = 42.dp)
                RoundBtn(Icons.Rounded.MoreHoriz, { openPart = if (openPart == "more") "" else "more" }, size = 42.dp, active = openPart == "more")
            }
        }
        if (openPart == "more") morePart()
    }
}

/**
 * One of your saved routes in the route choice (#321): "Home → Work (morning) · +2 min" against the quickest of the others
 * ("2 min faster", "same time"), or null for a normal route.
 */
internal fun mineLine(rs: List<com.headunit.launcher.Route>, r: com.headunit.launcher.Route): String? {
    if (r.mine.isBlank()) return null
    val best = rs.filter { it.mine.isBlank() }.minOfOrNull { it.shownTime } ?: return r.mine
    val d = Math.round((r.shownTime - best) / 60.0).toInt()
    return r.mine + " · " + when { d > 0 -> L.t("+{0} min", d); d < 0 -> L.t("{0} min faster", -d); else -> L.t("same time") }
}

/**
 * Planned for a lorry: a blue "Lorry · 4.2 m · 44 t" when every measurement was used (TomTom or offline), or an amber
 * "Height & weight only" when Mapbox planned it (it can't check length or hazardous goods). Nothing for a car.
 */
@Composable
internal fun LorryBadge(r: com.headunit.launcher.Route) {
    val kind = r.lorry
    if (kind.isEmpty()) return
    val full = kind == "full"
    val fg = if (full) Color(0xFFAECBFA) else Color(0xFFFBD38D)
    val bg = if (full) Color(0xFF1E3A5C) else Color(0xFF3A3020)
    val text = if (full) L.t("Lorry · ") + String.format(java.util.Locale.US, "%.1f m", com.headunit.launcher.Vehicle.heightCm / 100.0) + " · " +
        (com.headunit.launcher.Vehicle.weightT10 / 10.0).let { if (it % 1.0 == 0.0) "${it.toInt()} t" else String.format(java.util.Locale.US, "%.1f t", it) }
        else L.t("Height & weight only")
    Row(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.LocalShipping, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
    }
}

/** The lorry check for the chosen route: green with no limits under your lorry, red with the ones it found, grey while checking. */
@Composable
internal fun LorryCheck(engine: NavEngine, r: com.headunit.launcher.Route) {
    if (r.lorry.isEmpty()) return
    androidx.compose.runtime.LaunchedEffect(r) { engine.lorryRouteCheck(r) }
    val res = engine.lorryCheck?.takeIf { it.first === r }?.second ?: ""
    val text = res.ifBlank { L.t("Lorry check…") }
    val ok = res.contains("no limits"); val bad = res.contains(" on this route")
    val fg = if (ok) Color(0xFF9BE3B0) else if (bad) Color(0xFFF2C2BF) else Color(0xFFBDC1C6)
    val bg = if (ok) Color(0xFF1E3A28) else if (bad) Color(0xFF3A2224) else Color(0xFF2C313A)
    Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 7.dp, vertical = 3.dp))
}

/** "Fly over route": a 3D flight along the whole drive before you set off. */
@Composable
private fun FlyOverBtn(engine: NavEngine, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 72.dp, twoLines: Boolean = false) {
    val c = LocalVw.current
    Row(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).background(c.accent.copy(alpha = 0.14f))
            .clickable(enabled = !engine.flyingOver) { engine.flyOver() }.padding(horizontal = if (twoLines) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Text(if (engine.flyingOver) L.t("Flying…") else L.t("Fly over route"), color = c.accent, fontSize = if (twoLines) 14.sp else 15.sp, fontWeight = FontWeight.Bold,
            maxLines = if (twoLines) 2 else 1, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp, textAlign = if (twoLines) androidx.compose.ui.text.style.TextAlign.Center else null,
            modifier = Modifier.padding(start = 6.dp))
    }
}

/** A small button in the route panel: a picture and its word, lit when [on] (Leave, Stops, and the ⋯ choices). */
@Composable
private fun PanelChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, tint: Color? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(if (on) c.accent.copy(alpha = 0.18f) else c.tile)
        .then(if (on) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(21.dp)) else Modifier)
        .clickable { onClick() }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint ?: if (on) c.accent else c.text, modifier = Modifier.size(18.dp))
        Text(label, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp).widthIn(max = 240.dp))
    }
}

/** Drive, Walk or Cycle when it isn't the one chosen: a small round button with just its picture, beside the start bar. */
@Composable
private fun ModeBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, low: Boolean = false, onClick: () -> Unit) {
    val c = LocalVw.current
    Box(
        Modifier.width(if (low) 52.dp else if (c.dock) 60.dp else 64.dp).height(if (low) 52.dp else if (c.dock) 60.dp else 72.dp).clip(RoundedCornerShape(if (c.dock) 20.dp else 32.dp)).background(c.accent.copy(alpha = 0.14f)).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = c.accent, modifier = Modifier.size(28.dp)) }
}

@Composable
private fun ArrivalStat(value: String, label: String) {
    val c = LocalVw.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = c.sub, fontSize = 13.sp)
    }
}

/** Shown for a few seconds after arriving, with how the trip went and a button to save the place. */
@Composable
internal fun ArrivalCard(engine: NavEngine, a: ArrivalInfo, modifier: Modifier = Modifier, compact: Boolean = false) {
    val c = LocalVw.current
    val imp = engine.imperial
    val k = if (imp) 2.23694 else 3.6
    // on the car screen taps come through Android Auto (see CarTaps), not as touches on the card
    val car = engine.isCar
    // ([compact]: a short car screen. The tick sits beside "You've arrived" and the gaps are tighter, so the card is lower)
    Column(
        modifier.widthIn(min = 380.dp, max = 460.dp).floating(28.dp).padding(if (compact) 14.dp else 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        if (compact) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Good.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(20.dp))
            }
            Text(L.t("You've arrived"), color = c.sub, fontSize = 14.sp)
        } else {
            Box(Modifier.size(64.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Good.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(38.dp))
            }
            Text(L.t("You've arrived"), color = c.sub, fontSize = 14.sp)
        }
        Text(a.name, color = c.text, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (a.side.isNotEmpty()) Text(L.t(if (a.side == "left") "On the left" else "On the right"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 0.dp else 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            ArrivalStat(Geo.fmtDist(a.dist, imp), "distance")
            ArrivalStat(Geo.fmtDur(a.secs), "time")
            ArrivalStat("${Math.round(a.avgMs * k)} ${if (imp) "mph" else "km/h"}", "average")
            // what the drive really cost, from the distance driven (Settings › Places and trips › Live fuel cost, #316)
            a.fuelCost?.let { ArrivalStat(formatMoney(engine.prefs, it), L.t(if (engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") "charging" else "fuel")) }
        }
        engine.arrivalParking?.let { pk ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).clickable { engine.dismissArrival(); engine.parkAt(pk, startNow = false) }
                    .then(if (car) Modifier.carTap("arr-park") { engine.dismissArrival(); engine.parkAt(pk, startNow = false) } else Modifier)
                    .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocalParking, null, tint = Color(0xFF4C8DFF), modifier = Modifier.size(26.dp))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(L.t("Nearest parking"), color = c.sub, fontSize = 13.sp)
                    Text(pk.place.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(Geo.fmtDist(pk.dist, imp), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
                Text(L.t("Go"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        // a saved address known only by its street or postcode: the spot you stopped at can be kept as its exact place
        val spot = engine.exactSpot
        spot?.let { s ->
            val done = engine.exactSaved
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).clickable(enabled = !done) { engine.saveExactSpot() }
                    .then(if (car && !done) Modifier.carTap("arr-spot") { engine.saveExactSpot() } else Modifier)
                    .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (done) Icons.Rounded.Check else Icons.Rounded.MyLocation, null, tint = if (done) Good else c.accent, modifier = Modifier.size(26.dp))
                Column(Modifier.padding(horizontal = 12.dp).weight(1f)) {
                    Text(L.t(if (done) "Exact spot saved" else "Save this exact spot?"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (done) s.name else s.name + " · " + L.t("Approximate"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!done) Text(L.t("Save"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        // the way you drove, kept as one of your routes (#321): named on the phone; on the car screen (no typing) with the name it suggests
        // (on a short car screen one or the other, so the card still fits)
        if (!(compact && spot != null)) engine.finishedDrive?.let { d ->
            var naming by remember { mutableStateOf(false) }
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(c.accent).clickable { if (car) engine.saveMyRoute(d.suggested) else naming = true }
                    .then(if (car) Modifier.carTap("arr-mine") { engine.saveMyRoute(d.suggested) } else Modifier)
                    .padding(horizontal = 16.dp, vertical = if (compact) 7.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Route, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(L.t("Save as my route"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
            }
            if (naming) SaveMyRouteDialog(d.suggested, onSave = { n -> naming = false; engine.saveMyRoute(n) }, onClose = { naming = false })
        }
        // parked in a car park you chose on the way: the walk on to where you were really going, in a walking maps app (phone only)
        val walkDest = engine.walkOn
        val parkSpot = engine.walkOnPark
        if (!car && walkDest != null && parkSpot != null && a.place != null && Geo.dist(a.place.pos, parkSpot) < 200.0) {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(c.accent).clickable { engine.dismissArrival(); engine.walkTo(walkDest.pos, walkDest.name) }
                    .padding(horizontal = 16.dp, vertical = if (compact) 7.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.DirectionsWalk, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(L.t("Walk to {0}", walkDest.name), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            a.place?.let { p ->
                var fav by remember { mutableStateOf(engine.places.isFavourite(p)) }
                Pill(if (fav) L.t("Saved") else L.t("Save place"), fav, { if (fav || engine.keepable(p)) fav = engine.places.toggleFavourite(p) },
                    if (car) Modifier.carTap("arr-save") { if (fav || engine.keepable(p)) fav = engine.places.toggleFavourite(p) } else Modifier)
            }
            // the way back to where this trip started (home, if it started there)
            if (engine.tripFrom != null && engine.prefs.b(PreferenceKeys.ROUTEBACK, true)) Pill(L.t("Route back"), false, { engine.routeBack() },
                if (car) Modifier.carTap("arr-back") { engine.routeBack() } else Modifier)
            Pill(L.t("Done"), true, { engine.dismissArrival() }, if (car) Modifier.carTap("arr-done") { engine.dismissArrival() } else Modifier)
        }
    }
}

/** Names a route before it's saved to My routes (#321), with the name it suggests filled in. */
@Composable
internal fun SaveMyRouteDialog(suggested: String, onSave: (String) -> Unit, onClose: () -> Unit) {
    val c = LocalVw.current
    var name by remember { mutableStateOf(suggested) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel)
            .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Save this route"), Icons.Rounded.Route)
            SField(name, { name = it.take(60) }, placeholder = L.t("e.g. School run"), width = 436.dp, fill = true)
            Text(L.t("Offered next time you go from near here to the same place. Settings › Places & trips › My routes to rename or delete it."), color = c.sub, fontSize = 13.sp)
            LookDialogButtons(L.t("Save"), { onSave(name.ifBlank { suggested }) }, others = listOf(L.t("Cancel") to onClose))
        }
    }
}

internal fun nearbyIcon(kind: String?): androidx.compose.ui.graphics.vector.ImageVector = when (kind?.substringBefore(':')) {
    "fuel" -> Icons.Rounded.LocalGasStation
    "charging" -> Icons.Rounded.EvStation
    "food" -> Icons.Rounded.Restaurant
    "coffee", "services" -> Icons.Rounded.LocalCafe
    "groceries" -> Icons.Rounded.ShoppingCart
    "toilets" -> Icons.Rounded.Wc
    "lorrypark" -> Icons.Rounded.LocalShipping
    "places" -> Icons.Rounded.Bookmarks
    "tracks" -> Icons.Rounded.Route
    "parking" -> Icons.Rounded.LocalParking
    "gym" -> Icons.Rounded.FitnessCenter
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "hospital", "doctor", "dentist" -> Icons.Rounded.LocalHospital
    "atm" -> Icons.Rounded.LocalAtm
    "bank" -> Icons.Rounded.AccountBalance
    "hotel" -> Icons.Rounded.Hotel
    "pub" -> Icons.Rounded.LocalBar
    "bakery" -> Icons.Rounded.BakeryDining
    "post" -> Icons.Rounded.LocalPostOffice
    "carwash" -> Icons.Rounded.LocalCarWash
    "repair" -> Icons.Rounded.CarRepair
    "hair" -> Icons.Rounded.ContentCut
    "cinema" -> Icons.Rounded.LocalMovies
    "mall" -> Icons.Rounded.LocalMall
    "park" -> Icons.Rounded.Park
    "vet" -> Icons.Rounded.Pets
    "police" -> Icons.Rounded.LocalPolice
    "library" -> Icons.Rounded.LocalLibrary
    "camp" -> Icons.Rounded.Cabin
    else -> Icons.Rounded.Place
}

internal fun nearbyTitle(kind: String?): String = com.headunit.launcher.PlaceWords.title(kind) ?: if (kind != null && kind.contains(':')) kind.substringAfter(':') else when (kind) {
    "fuel" -> L.t("Fuel stations"); "charging" -> L.t("Charging points"); "food" -> L.t("Food"); "coffee" -> L.t("Coffee")
    "groceries" -> L.t("Groceries"); "toilets" -> L.t("Toilets"); "services" -> L.t("Services"); "lorrypark" -> L.t("Lorry parks")
    "places" -> L.t("Your places"); "tracks" -> L.t("Your tracks"); else -> L.t("Car parks")
}

/**
 * The places found by a round button (Fuel, Food...), numbered like their pins on the map. [sheet]: in the bottom panel of an
 * upright phone (in place of Home, Work and the buttons), which a swipe up or a tap on its handle makes taller.
 */
@Composable
internal fun NearbyCard(engine: NavEngine, sheet: Boolean = false, screenH: androidx.compose.ui.unit.Dp = 0.dp,
    /** The tallest the list itself may be (Horizon on a route: what fits between the turn card and the trip card). */
    listRoom: (() -> androidx.compose.ui.unit.Dp)? = null) {
    val c = LocalVw.current
    val adding = engine.stopMode || engine.route != null
    val along = engine.nearby.any { it.ahead }
    // (only your fuel brands are listed: "Fuel · Shell, Esso", with Show all, #880)
    val brands = if (engine.nearbyKind == "fuel" && engine.fuelAll.isNotEmpty()) L.t("Fuel") + " · " + engine.fuelBrandText() else null
    val title = (if (adding) L.t("Add a stop: ") else "") + if (brands != null) brands else if (along) L.t("{0} ahead", nearbyTitle(engine.nearbyKind)) else nearbyTitle(engine.nearbyKind)
    val hasPrices = engine.nearby.any { it.price != null }
    var tall by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // a pin tapped on the map: its row scrolls into view
    val sel = engine.nearbySel
    LaunchedEffect(sel) { if (sel >= 0) try { listState.animateScrollToItem(sel) } catch (_: Exception) { } }
    val box = if (sheet) Modifier.fillMaxWidth()
        .panel(12.dp, Look.SheetShape, c.surface)
        .pointerInput(Unit) {
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = {
                if (dragged < -40f) tall = true else if (dragged > 40f) tall = false
            }) { ch, dy: Float -> ch.consume(); dragged += dy }
        }
        .then(if (c.dock) Modifier.footRoom(14.dp) else Modifier.navigationBarsPadding().padding(bottom = 14.dp)).padding(start = Look.PAD, end = Look.PAD)
        else Modifier.floating(Look.PANEL).padding(Look.PAD)
    Column(box) {
        if (sheet) Box(Modifier.fillMaxWidth().height(22.dp).clickable { tall = !tall }, contentAlignment = Alignment.Center) {
            LookHandle()
        }
        // in one of your folders: ‹ goes back to the folders
        val nk = engine.nearbyKind
        LookHeader(title, null, { engine.clearNearby(back = true) }, lead = {
            if (nk != null && nk.contains(':')) LookRoundButton({ engine.loadNearby(nk.substringBefore(':'), false) }, L.t("Back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, L.t("Back"), tint = c.text, modifier = Modifier.size(22.dp))
            }
            IconBadge(if (nk != null && nk.contains(':')) Icons.Rounded.FolderOpen else nearbyIcon(nk),
                (if (c.dock) allShortcuts(engine).firstOrNull { it.kind == nk }?.color else null) ?: c.accent, Modifier, 36.dp)
        }) {
            if (engine.nearbyBusy) CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, strokeWidth = 2.dp)
        }
        if (brands != null) Row(Modifier.padding(top = 8.dp)) { Pill(L.t("Show all"), false, { engine.showAllFuel() }) }
        if (engine.nearbyKind == "charging") engine.chargerFilterText().takeIf { it.isNotEmpty() }?.let { ft ->
            Text(L.t("Filter: {0}", ft), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(c.accent.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 6.dp))
        }
        // services: all of them, or motorway services only (without rest and picnic areas, d3stiny999 #437)
        if (engine.nearbyKind == "services") Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(L.t("All"), !engine.servicesMotorwayOnly, { engine.setServicesFilter(false) })
            Pill(L.t("Motorway services"), engine.servicesMotorwayOnly, { engine.setServicesFilter(true) })
        }
        // on a route: Least detour too (the time each adds), as well as Soonest and Cheapest
        val hasDetours = along && engine.nearby.any { it.detourMin >= 0 }
        if (hasPrices || hasDetours) Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hasDetours) Pill(L.t("Least detour"), engine.nearbySort == "detour", { engine.changeNearbySort("detour") })
            Pill(if (along) L.t("Soonest") else L.t("Nearest"), engine.nearbySort == "near" || (engine.nearbySort == "detour" && !hasDetours) || (engine.nearbySort == "cheap" && !hasPrices), { engine.changeNearbySort("near") })
            if (hasPrices) Pill(L.t("Cheapest"), engine.nearbySort == "cheap", { engine.changeNearbySort("cheap") })
            if (hasPrices) Text(com.headunit.launcher.FuelFinder.fuelName(engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10")), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        }
        // (little room, on a short and wide screen: where the prices are from goes at the end of the list, as it was cut in half under it)
        val tight = listRoom != null && listRoom() < 230.dp
        val listMax = if (sheet && tall) (screenH * 0.5f).coerceAtLeast(230.dp) else listRoom?.invoke()?.coerceIn(96.dp, 230.dp) ?: 230.dp
        LazyColumn(Modifier.heightIn(max = listMax).padding(top = 6.dp), state = listState) {
            itemsIndexed(engine.nearby) { idx, n ->
                val pinNo = engine.nearbyPinNo(idx)
                val picked = idx == sel
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (picked) c.accent.copy(alpha = 0.14f) else Color.Transparent).clickable {
                    // (a GPX track is shown on the map with its card, rather than added as a stop or driven straight away; a folder opens)
                    if (n.place.web.startsWith("folder:")) engine.loadNearby((engine.nearbyKind ?: "places").substringBefore(':') + ":" + n.place.web.removePrefix("folder:"), false)
                    else if (n.place.web.startsWith("gpx:")) { engine.clearNearby(); engine.pickPlace(n.place) }
                    // (with the places on the map: the first tap shows which pin it is, the second goes; on a route, straight away)
                    else if (pinNo > 0 && engine.nearbyFitted && !picked) engine.selectNearby(idx)
                    else if (adding) engine.addStop(n.place) else engine.startRoute(n.place)
                }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (pinNo > 0 && picked) Color(com.headunit.launcher.ListPin.PICKED) else c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        // (numbered like its pin on the map)
                        if (pinNo > 0) Text(pinNo.toString(), color = if (picked) Color.White else c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        else Icon(if (n.place.web.startsWith("folder:")) Icons.Rounded.Folder else nearbyIcon(engine.nearbyKind), null, tint = c.accent, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(n.place.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = listOfNotNull(n.extra.takeIf { it.isNotBlank() }, n.place.sub.takeIf { it.isNotBlank() && (engine.nearbyKind == "fuel" || com.headunit.launcher.PlaceWords.title(engine.nearbyKind) != null) }).joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (n.price != null) Text(com.headunit.launcher.fmtFuelPrice(n.price, n.unit), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                    // a charger's live availability: green with some free, red with none, grey without live data
                    if (n.free.isNotBlank()) {
                        val none = n.free.startsWith("0 of"); val unknown = n.free.startsWith("No")
                        val fg = if (unknown) c.sub else if (none) Color(0xFFF2C2BF) else Color(0xFF9BE3B0)
                        val bg = if (unknown) c.tile else if (none) Color(0xFF3A2224) else Color(0xFF1E3A28)
                        Text(com.headunit.launcher.LiveChargers.shown(n.free), color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    if (n.place.web.startsWith("folder:")) Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.padding(start = 10.dp).size(22.dp))
                    else Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 10.dp)) {
                        Text(Geo.fmtDist(n.dist, engine.imperial), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(50)).background(c.accent.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp))
                        // (the time it adds: green when it's barely out of the way)
                        if (n.detourMin >= 0) Text(L.t("+{0} min", n.detourMin), color = if (n.detourMin <= 2) Color(0xFF34A853) else c.sub, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                    }
                    // on a route: Add, in one tap (tapping the row still shows which pin it is first)
                    if (adding && !n.place.web.startsWith("folder:") && !n.place.web.startsWith("gpx:")) Box(Modifier.padding(start = 10.dp).height(44.dp)
                        .clip(RoundedCornerShape(22.dp)).background(c.accent).pressClick { engine.addStop(n.place) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(L.t("Add"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
            if (hasPrices && tight) item { Text(L.t("Prices: Fuel Finder (gov.uk)"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) }
        }
        if (hasPrices && !tight) Text(L.t("Prices: Fuel Finder (gov.uk)"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    }
}


private fun laneAngle(d: String): Float = when (d) {
    "SLIGHT_LEFT" -> -45f; "LEFT" -> -90f; "SHARP_LEFT" -> -135f; "LEFT_U_TURN" -> -180f
    "SLIGHT_RIGHT" -> 45f; "RIGHT" -> 90f; "SHARP_RIGHT" -> 135f; "RIGHT_U_TURN" -> 180f
    else -> 0f
}

private fun laneMatches(dir: String, maneuver: String): Boolean {
    val m = maneuver.uppercase()
    return when {
        m.contains("U_TURN") -> dir.endsWith("U_TURN")
        m.contains("LEFT") -> dir.contains("LEFT")
        m.contains("RIGHT") -> dir.contains("RIGHT")
        else -> dir == "STRAIGHT"
    }
}

/** Lane guidance in the style of Google Maps: one arrow per lane, the lanes you should use in solid white and the rest dimmed, with thin dividers. */
@Composable
internal fun LaneRow(sec: LaneSec, maneuver: String, near: Boolean = false) {
    val anyFollow = sec.lanes.any { it.follow != null }
    // fades and settles in once when the strip appears; nothing pulses or bounces afterwards
    val appear by androidx.compose.animation.core.animateFloatAsState(1f, androidx.compose.animation.core.tween(320), label = "laneIn")
    val grow by androidx.compose.animation.core.animateFloatAsState(if (near) 1f else 0f, androidx.compose.animation.core.tween(350), label = "laneBig")
    val cellW = (42 + 6 * grow).dp
    val n = sec.lanes.size
    androidx.compose.foundation.Canvas(Modifier.width(cellW * n + 16.dp).height((58 + 8 * grow).dp)) {
        val pad = 8.dp.toPx()
        val gap = 5.dp.toPx()
        val cw = (size.width - 2 * pad) / n
        val stroke = 4.2.dp.toPx() + 0.8.dp.toPx() * grow
        val round = androidx.compose.ui.graphics.StrokeCap.Round
        fun o(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x, y)
        val a = appear.coerceIn(0f, 1f)
        val ink = Color(0xFF12303A)
        sec.lanes.forEachIndexed { idx, lane ->
            val x0 = pad + idx * cw
            val cx = x0 + cw / 2
            val active = if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) }
            // each lane is its own rounded chip: solid white for the lane you need, a faint wash for the others
            drawRoundRect(
                Color.White.copy(alpha = a * (if (active) 0.96f else 0.12f)), o(x0 + gap / 2, 3.dp.toPx()),
                androidx.compose.ui.geometry.Size(cw - gap, size.height - 6.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(13.dp.toPx()),
            )
            // the arrows that are not the one you need are drawn first, so the highlighted one sits on top
            val dirs = lane.dirs.sortedBy { d -> if (if (anyFollow) d == lane.follow else laneMatches(d, maneuver)) 1 else 0 }
            dirs.forEach { d ->
                val hit = if (anyFollow) d == lane.follow else laneMatches(d, maneuver)
                val col = if (active) ink.copy(alpha = a * (if (hit) 1f else 0.35f)) else Color.White.copy(alpha = a * 0.5f)
                val baseY = size.height - 13.dp.toPx()
                val midY = size.height * 0.52f
                val len = (14.dp.toPx() + 2.dp.toPx() * grow)
                val ar = com.headunit.launcher.LaneArrow.of(laneAngle(d), cx, baseY, midY, len, 6.5.dp.toPx())
                val path = androidx.compose.ui.graphics.Path()
                for (l in arrayOf(ar.shaft, ar.head)) for (i in l.indices step 2) if (i == 0) path.moveTo(l[0], l[1]) else path.lineTo(l[i], l[i + 1])
                drawPath(path, col, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
}


/** The lane picture of the "close-up" lane style is wanted now (Settings > Turn card & lanes): the turn card then leaves its own lanes out on a wide screen, so there aren't two lane pictures one after the other (GitHub #597). */
internal fun laneCloseupUp(engine: NavEngine): Boolean {
    return laneCloseupWanted(engine)
}

/** The close-up lane picture's own conditions: the style chosen, on a route, 5 to 400 m before a junction with two or more lanes. */
private fun laneCloseupWanted(engine: NavEngine): Boolean {
    if (!engine.prefs.b(PreferenceKeys.LANEMAP, true) || engine.prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit") != "closeup") return false
    if (engine.route == null || engine.previewing) return false
    val t = engine.turn ?: return false
    val sec = t.lanes ?: return false
    return !(t.dist > 400.0 || t.dist < 5.0 || sec.lanes.size < 2)
}

/**
 * The junction close-up picture (Settings > Turn card & lanes > Lanes on the map > Close-up picture): for the last 400 m before a
 * junction with lane data, a drawn picture of its lanes with the ones to use lit and the distance, under the turn card. Nothing is
 * drawn on the map itself in this style, so it can never sit in the wrong place.
 */
@Composable
internal fun JunctionCloseup(engine: NavEngine, modifier: Modifier = Modifier, maxH: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified) {
    // [maxH]: the room there is for it (on the car screen, the gap between the turn card and the trip card): the picture is made
    // smaller to fit, and left out when even a small one wouldn't (the turn card's own lane strip still shows the lanes)
    val limited = maxH != androidx.compose.ui.unit.Dp.Unspecified
    if (!laneCloseupWanted(engine)) return
    val t = engine.turn ?: return
    val sec = t.lanes ?: return
    // (the distance line and padding take about 56 dp; the road picture fits what's left, and is left out under 50)
    if (limited && maxH - 56.dp < 50.dp) return
    val shape = RoundedCornerShape(18.dp)
    val dockLook = LocalVw.current.dock
    val pair = turnCardPair(engine)
    Column(modifier.widthIn(max = 420.dp).fillMaxWidth().shadow(8.dp, shape).clip(shape).background(if (dockLook) pair.first else Color(0xFF0E2A30))) {
        Text(Geo.fmtDist(t.dist, engine.imperial), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp, top = 10.dp))
        if (dockLook) Box(Modifier.padding(top = 8.dp, bottom = 8.dp)) { LaneGlow(sec, t.maneuver, null, pair.first, pair.second, maxH = if (limited) maxH - 72.dp else androidx.compose.ui.unit.Dp.Unspecified) }
        else LaneRoad(sec, t.maneuver, null, maxH = if (limited) maxH - 56.dp else androidx.compose.ui.unit.Dp.Unspecified)
    }
}


/** One arrow painted on the road for [LaneRoad]: its centre line on the ground (x across, in lane widths; z along the road). */
private class RoadArrow(val xs: FloatArray, val zs: FloatArray, val hs: FloatArray, val th: Float, val headL: Float, val headW: Float, val alpha: Float) {
    private val tipX get() = xs.last() + headL * kotlin.math.sin(th)
    val minX: Float get() = minOf(0f, tipX, xs.minOrNull() ?: 0f) - headW * kotlin.math.abs(kotlin.math.cos(th))
    val maxX: Float get() = maxOf(0f, tipX, xs.maxOrNull() ?: 0f) + headW * kotlin.math.abs(kotlin.math.cos(th))

    /** The outline as x, z pairs: up the right of the stem, round the head, back down the left. */
    fun outline(half: Float = 0.07f): FloatArray {
        val out = ArrayList<Float>(xs.size * 4 + 6)
        fun add(x: Float, z: Float) { out += x; out += z }
        // (the right-hand side of the line, going the way it heads: 0 straight on, positive to the right)
        for (i in xs.indices) add(xs[i] + half * kotlin.math.cos(hs[i]), zs[i] - half * kotlin.math.sin(hs[i]))
        val ex = xs.last(); val ez = zs.last()
        val nx = kotlin.math.cos(th); val nz = -kotlin.math.sin(th)
        add(ex + headW * nx, ez + headW * nz)
        add(ex + headL * kotlin.math.sin(th), ez + headL * kotlin.math.cos(th))
        add(ex - headW * nx, ez - headW * nz)
        for (i in xs.indices.reversed()) add(xs[i] - half * kotlin.math.cos(hs[i]), zs[i] + half * kotlin.math.sin(hs[i]))
        return out.toFloatArray()
    }
}

/** A stem that bends smoothly into the lane's direction ([deg], 0 straight on, negative left), then a short straight before the head. */
private fun roadArrow(deg: Float, alpha: Float, bend: Float = 0.95f): RoadArrow {
    val th = Math.toRadians(deg.coerceIn(-150f, 150f).toDouble()).toFloat()
    val turned = kotlin.math.abs(th) > 0.05f
    val zBend = if (turned) bend else 1.6f
    val xs = arrayListOf(0f, 0f); val zs = arrayListOf(0.4f, zBend); val hs = arrayListOf(0f, 0f)
    if (turned) {
        val radius = 0.22f
        val steps = maxOf(3, (kotlin.math.abs(th) / 0.17f).toInt())
        val dphi = th / steps
        var px = 0f; var pz = zBend; var hd = 0f
        for (i in 0 until steps) {
            val mid = hd + dphi / 2f
            val ds = radius * kotlin.math.abs(dphi)
            px += ds * kotlin.math.sin(mid); pz += ds * kotlin.math.cos(mid); hd += dphi
            xs += px; zs += pz; hs += hd
        }
        px += 0.1f * kotlin.math.sin(th); pz += 0.1f * kotlin.math.cos(th)
        xs += px; zs += pz; hs += th
    }
    return RoadArrow(xs.toFloatArray(), zs.toFloatArray(), hs.toFloatArray(), th, if (turned) 0.3f else 0.38f, if (turned) 0.22f else 0.25f, alpha)
}

/**
 * Road picture lane view (Settings > Turn card & lanes > Lane guidance style > Road picture, karthikeyansr-lgtm #575): the road
 * ahead seen from behind in perspective, glowing edges and lane lines, the arrows painted on the road, the lane you need lit and
 * the others faint. Drawn from the same lane data as the other styles, so every junction gets its own lanes and arrows.
 */
@Composable
internal fun LaneRoad(sec: LaneSec, maneuver: String, advice: String?, k: Float = 1f,
    maxH: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified) {
    val anyFollow = sec.lanes.any { it.follow != null }
    val appear by androidx.compose.animation.core.animateFloatAsState(1f, androidx.compose.animation.core.tween(380), label = "roadIn")
    val n = sec.lanes.size
    val sky = Color(0xFF0B1722)
    Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(sky, Color(0xFF13283A)))).padding(top = 4.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        // Its height goes with the card's width (about a quarter of it, 60 to 92 dp), times Settings > Turn card height, so it's in
        // proportion on a phone, a wide head unit and a tablet alike, never the tall block the old lane picture was (#575)
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            var ch = (maxWidth * 0.24f).coerceIn(60.dp, 92.dp) * k
            if (maxH != androidx.compose.ui.unit.Dp.Unspecified) ch = ch.coerceAtMost(maxH)
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(ch)) { clipRect {
            val a = appear.coerceIn(0f, 1f)
            val w = size.width; val h = size.height
            // A real view along the road, from just ahead of you (zN) to a few lane widths on (zF), z in lane widths: everything
            // (lanes, dashes, arrows) shrinks with distance by the same rule, and the arrows fill most of the height, with only a
            // little road beyond them. The road is at most about a picture's height per lane wide, so two lanes on a wide card
            // don't stretch into a flat band.
            val c = 4f; val zN = 0.2f; val zF = 4f
            fun sOf(z: Float) = c / (z + c)
            val sN = sOf(zN); val sF = sOf(zF)
            val roadW = minOf(w, n * h * 1.15f)
            fun o(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x, y)
            fun yOf(z: Float): Float = h * (sOf(z) - sF) / (sN - sF)
            fun xOf(x: Float, z: Float): Float { val rw = roadW * sOf(z) / sN; return w / 2f - rw / 2f + x / n * rw }
            fun gp(x: Float, z: Float): androidx.compose.ui.geometry.Offset = o(xOf(x, z), yOf(z))
            val road = androidx.compose.ui.graphics.Path().apply { moveTo(xOf(0f, zF), 0f); lineTo(xOf(n.toFloat(), zF), 0f); lineTo(xOf(n.toFloat(), zN), h); lineTo(xOf(0f, zN), h); close() }
            drawPath(road, Color(0xFF0F1B27).copy(alpha = a))
            val glowCol = Color(0xFF5BD6FF)
            val actives = sec.lanes.map { lane -> if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) } }
            // the lane(s) you need: a soft teal wash, stronger near you
            // (one wash for each run of lit lanes side by side: one per lane left a thin seam between them)
            var runStart = -1
            for (idx in 0..n) {
                val on = idx < n && actives[idx]
                if (on && runStart < 0) runStart = idx
                if (!on && runStart >= 0) {
                    val f0 = runStart.toFloat(); val f1 = idx.toFloat()
                    val band = androidx.compose.ui.graphics.Path().apply { moveTo(xOf(f0, zF), 0f); lineTo(xOf(f1, zF), 0f); lineTo(xOf(f1, zN), h); lineTo(xOf(f0, zN), h); close() }
                    drawPath(band, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x0034F5D0), Color(0x3334F5D0))), alpha = a)
                    runStart = -1
                }
            }
            // dashed lane lines, thinner with distance
            for (idx in 1 until n) {
                var z = zN
                while (z < zF) {
                    val sc = sOf(z) / sN
                    drawLine(Color(0xFF9CC9E0).copy(alpha = 0.6f * a), gp(idx.toFloat(), z), gp(idx.toFloat(), minOf(zF, z + 0.45f)), (2.5.dp.toPx() * sc).coerceAtLeast(0.8.dp.toPx()))
                    z += 1.0f
                }
            }
            // glowing road edges
            for (edge in 0..1) {
                val x = if (edge == 0) 0f else n.toFloat()
                val from = gp(x, zN); val to = gp(x, zF)
                drawLine(glowCol.copy(alpha = 0.22f * a), from, to, 9.dp.toPx())
                drawLine(glowCol.copy(alpha = 0.95f * a), from, to, 2.5.dp.toPx())
            }
            // the far end fades into the dark, so the road seems to run on
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(sky, sky.copy(alpha = 0f)), startY = 0f, endY = h * 0.3f), size = androidx.compose.ui.geometry.Size(w, h * 0.3f))
            // The arrows, painted on the road. Each is one outline: a stem that bends smoothly into its direction, then the head, worked
            // out on the ground and then put into the picture, so it shrinks and flattens with the road. (Drawn as three separate
            // pieces they had notches at the bend and turn arrows looked broken.) Each turn arrow is set across its lane so the whole
            // of it stays inside the lane.
            sec.lanes.forEachIndexed { idx, lane ->
                val active = actives[idx]
                val dirs = lane.dirs.sortedBy { d -> if (if (anyFollow) d == lane.follow else laneMatches(d, maneuver)) 1 else 0 }
                val fills = LinkedHashMap<Float, androidx.compose.ui.graphics.Path>()
                val arrows = dirs.map { d ->
                    val hit = if (anyFollow) d == lane.follow else laneMatches(d, maneuver)
                    roadArrow(laneAngle(d), if (active && hit) 1f else if (active) 0.35f else 0.22f)
                }
                if (arrows.isEmpty()) return@forEachIndexed
                // (all of a lane's arrows are centred together, so they share one stem and branch off it like real road markings)
                val minX = arrows.minOf { it.minX }; val maxX = arrows.maxOf { it.maxX }
                val cx = idx + 0.5f - (minX + maxX) / 2f
                for (ar in arrows) {
                    val path = fills.getOrPut(ar.alpha) { androidx.compose.ui.graphics.Path() }
                    val pts = ar.outline()
                    var i = 0
                    while (i < pts.size) {
                        val q = gp(cx + pts[i], pts[i + 1])
                        if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
                        i += 2
                    }
                    path.close()
                }
                // (the faint ones first, the lit one on top; each colour filled once, so overlaps don't show brighter)
                for ((al, path) in fills.entries.sortedBy { it.key }) drawPath(path, Color.White.copy(alpha = al * a))
            }
        } }
        }
        if (advice != null) Text(advice, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp, start = 16.dp, end = 16.dp))
    }
}

/** The lanes' panel colour and the colour of the light on yours, from the turn card's colours. */
internal fun laneGround(deep: Color) = androidx.compose.ui.graphics.lerp(deep, Color.Black, 0.42f)
internal fun laneGlowOf(card: Color) = androidx.compose.ui.graphics.lerp(card, Color(0xFFB8FFF0), 0.62f)

/** The Horizon theme's lanes, worked out once and drawn into any canvas: the turn card's, and the driver's display's picture. */
internal class GlowLanes(sec: LaneSec, maneuver: String) {
    private val n = sec.lanes.size
    private val anyFollow = sec.lanes.any { it.follow != null }
    private val actives = sec.lanes.map { lane -> if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) } }
    private val arrows = sec.lanes.mapIndexed { i, lane ->
        val list = lane.dirs.map { d ->
            val hit = actives[i] && (if (anyFollow) d == lane.follow else laneMatches(d, maneuver))
            hit to roadArrow(laneAngle(d), 1f, 1.25f)
        }.sortedBy { it.first }
        val mid = if (list.isEmpty()) 0f else (list.minOf { it.second.minX } + list.maxOf { it.second.maxX }) / 2f
        list.map { (hit, ar) -> hit to ar.outline(0.095f).also { p -> var q = 0; while (q < p.size) { p[q] -= mid; q += 2 } } }
    }

    /** [glow]: the colour of the light on your lanes. [a]: how far they have faded in (0 to 1). */
    fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlow(glow: Color, a: Float) {
        val lit = Color.White; val faint = Color.White
        val w = size.width; val h = size.height
        val cell = minOf(w * 0.94f / n, 124.dp.toPx())
        val far = 0.8f
        fun x(lane: Float, y: Float) = w / 2f + (lane - n / 2f) * cell * (far + (1f - far) * (y / h))
        fun at(lane: Float, y: Float) = androidx.compose.ui.geometry.Offset(x(lane, y), y)
        fun fade(col: Color, al: Float) = androidx.compose.ui.graphics.Brush.verticalGradient(0f to col.copy(alpha = 0f), 0.45f to col.copy(alpha = al * 0.7f * a), 1f to col.copy(alpha = al * a))
        // the beams: one for each run of lit lanes side by side
        val edgeLit = BooleanArray(n + 1)
        var from = -1
        for (i in 0..n) {
            val on = i < n && actives[i]
            if (on && from < 0) from = i
            if (!on && from >= 0) {
                edgeLit[from] = true; edgeLit[i] = true
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(x(from.toFloat(), 0f), 0f); lineTo(x(i.toFloat(), 0f), 0f); lineTo(x(i.toFloat(), h), h); lineTo(x(from.toFloat(), h), h); close() }
                drawPath(p, fade(glow, 0.42f))
                from = -1
            }
        }
        for (i in 0..n) {
            val f = i.toFloat()
            if (edgeLit[i]) {
                drawLine(fade(glow, 0.16f), at(f, 0f), at(f, h), 12.dp.toPx())
                drawLine(fade(glow, 0.28f), at(f, 0f), at(f, h), 6.dp.toPx())
                drawLine(fade(glow, 1f), at(f, 0f), at(f, h), 2.2.dp.toPx())
            } else if (i == 0 || i == n) drawLine(fade(faint, 0.4f), at(f, 0f), at(f, h), 2.dp.toPx())
            else for (d in 0..3) {
                val y0 = h * (0.1f + d * 0.25f)
                drawLine(faint.copy(alpha = (0.12f + 0.09f * d) * a), at(f, y0), at(f, y0 + h * 0.13f), 2.dp.toPx())
            }
        }
        // the arrows, standing on the lanes
        val unit = minOf(h * 0.78f / 1.6f, cell * 0.9f)
        val base = h * 0.89f
        for (i in 0 until n) {
            val quiet = androidx.compose.ui.graphics.Path(); val hot = androidx.compose.ui.graphics.Path()
            for ((hit, pts) in arrows[i]) {
                val p = if (hit) hot else quiet
                var q = 0
                while (q < pts.size) {
                    val y = base - (pts[q + 1] - 0.4f) * unit
                    val px = x(i + 0.5f, y) + pts[q] * unit
                    if (q == 0) p.moveTo(px, y) else p.lineTo(px, y)
                    q += 2
                }
                p.close()
            }
            if (!quiet.isEmpty) drawPath(quiet, faint.copy(alpha = (if (actives[i]) 0.42f else 0.34f) * a))
            if (!hot.isEmpty) {
                for ((sw, al) in LANE_HALO) drawPath(hot, glow.copy(alpha = al * a), style = androidx.compose.ui.graphics.drawscope.Stroke(sw.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawPath(hot, lit.copy(alpha = a))
            }
        }
    }
}

/**
 * The Horizon theme's lanes: a panel inside the turn card, in a deep shade of the card's own colour, by day too. The lanes run gently away
 * from you; yours is a beam of light with glowing edges and a solid arrow, the others are faint. [card] and [deep]: the turn card's colours.
 */
@Composable
internal fun LaneGlow(sec: LaneSec, maneuver: String, advice: String?, card: Color, deep: Color, k: Float = 1f,
    maxH: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified) {
    val appear by androidx.compose.animation.core.animateFloatAsState(1f, androidx.compose.animation.core.tween(380), label = "lanesIn")
    val ground = laneGround(deep)
    val glow = laneGlowOf(card)
    // the arrows' outlines are only worked out when the lanes change, not each time the distance does
    val drawn = remember(sec, maneuver) { GlowLanes(sec, maneuver) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 4.dp).clip(RoundedCornerShape(20.dp)).background(ground), horizontalAlignment = Alignment.CenterHorizontally) {
        var ch = 88.dp * k
        if (maxH != androidx.compose.ui.unit.Dp.Unspecified) ch = ch.coerceAtMost(maxH)
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(ch)) {
            with(drawn) { drawGlow(glow, appear.coerceIn(0f, 1f)) }
        }
        if (advice != null) Text(advice, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 7.dp))
    }
}

/** The glow round your lane's arrow: line widths in dp and how strong each is. */
private val LANE_HALO = listOf(13f to 0.10f, 8f to 0.16f, 4f to 0.28f)

/**
 * "Demo" on the route choice (with Settings > Performance > Demo drive button on): lit, the countdown or Start begins this trip as
 * a demo drive, played along the route, instead of following the GPS.
 */
@Composable
internal fun DemoChoiceBtn(engine: NavEngine, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 72.dp) {
    val c = LocalVw.current
    val on = engine.demoNext
    // (styled like Fly over route beside it; filled once chosen)
    Row(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).background(if (on) c.accent else c.accent.copy(alpha = 0.14f))
            .clickable { engine.toggleDemoNext() }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.DirectionsCar, null, tint = if (on) Color.White else c.accent, modifier = Modifier.size(24.dp))
        Text(L.t("Demo"), color = if (on) Color.White else c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
    }
}

/**
 * The price set in Settings > Fuel, in cents or pence (per litre, or per kWh for electric), or null when blank. The box asks for
 * cents, but a price per litre typed in euros or pounds ("2.15" or "2,15") is understood too: no fuel costs under 10 cents a
 * litre, so anything under 10 is taken as euros or pounds (smikkelvriend: 2.15 gave 3 cents for a 30-minute drive). For
 * electricity, anything under 2 (no one pays 2 cents a kWh).
 */
/**
 * The fuel the trip has cost so far and how far you've driven ("£1.84 so far · 23.4 km driven"), under the trip card's figures
 * (Settings › Places and trips › Live fuel cost, ZarulOfficial #316). Nothing when it's off or no economy and price are set.
 */
@Composable
internal fun LiveFuelLine(engine: NavEngine, modifier: Modifier = Modifier, column: Boolean = false) {
    if (!engine.liveFuelOn()) return
    // (to the nearest 100 m: the line doesn't need redrawing for every metre)
    val driven = Math.round(engine.drivenThisRoute / 100.0) * 100.0
    val cost = engine.fuelCostOf(driven) ?: return
    val c = LocalVw.current
    val small = if (engine.isCar) 15.sp else 13.sp
    val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    val costText = L.t("{0} so far", formatMoney(engine.prefs, cost))
    val distanceText = L.t("{0} driven", Geo.fmtDist(driven, engine.imperial))
    if (column) {
        Column(modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.width(100.dp).height(1.dp).background(c.line))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ev) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation, null, tint = c.sub, modifier = Modifier.size(14.dp))
                Text(costText, color = c.sub, fontSize = small, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = c.sub, modifier = Modifier.size(14.dp))
                Text(distanceText, color = c.sub, fontSize = small, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
            }
        }
    } else Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (ev) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation, null, tint = c.sub, modifier = Modifier.size(14.dp))
        Text("$costText · $distanceText", color = c.sub, fontSize = small, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
    }
}

internal fun pricePence(raw: String, ev: Boolean, prefs: com.headunit.launcher.Prefs? = null): Double? {
    val v = raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: return null
    // (rupees, kroner, forints, yen...: the price is typed as normally written, in the main unit; bijindas: ₹107.40 came out as paise)
    if (prefs != null && !smallUnitPrices(moneyCurrency(prefs))) return v * 100.0
    return if (v < (if (ev) 2.0 else 10.0)) v * 100.0 else v
}

/**
 * The money fuel and charging costs are shown in: the currency of the country you're driving in (India: rupees), else the phone's.
 * (It used to be the phone's language alone, so an Indian driver with English (UK) set saw pounds.)
 */
internal fun moneyCurrency(prefs: com.headunit.launcher.Prefs): java.util.Currency {
    val cc = prefs.s(com.headunit.launcher.PreferenceKeys.COUNTRYDETECTED, "").trim().uppercase()
    if (cc.length == 2) try { return java.util.Currency.getInstance(java.util.Locale("", cc)) } catch (e: Exception) { }
    return try { java.util.Currency.getInstance(java.util.Locale.getDefault()) } catch (e: Exception) { java.util.Currency.getInstance("GBP") }
}

/**
 * What a route's card says about its tolls: about what they cost, in euros, where that's known (Italy), else just "Tolls" when a
 * toll-free route is offered next to it. Null: nothing to say. [costs] false leaves the money out.
 */
internal fun tollLine(prefs: com.headunit.launcher.Prefs, rs: List<com.headunit.launcher.Route>, r: com.headunit.launcher.Route, costs: Boolean = true): String? {
    val cost = r.tollCost
    if (costs && cost != null && cost.eur > 0.0) {
        val eur = formatMoney(prefs, cost.eur, java.util.Currency.getInstance("EUR"))
        return if (cost.part) L.t("Toll over {0}", eur) else L.t("Toll ≈ {0}", eur)
    }
    return if (r.toll && rs.any { it.noToll }) L.t("Tolls") else null
}

/** Currencies where a litre costs under 10 of the main unit, so the price box takes pence or cents (as it always has). */
internal fun smallUnitPrices(c: java.util.Currency): Boolean = c.currencyCode in setOf("GBP", "EUR", "USD", "CHF", "AUD", "CAD", "NZD", "GIP", "IMP", "JEP")

/** An amount of money in [cur] (by default [moneyCurrency]), written the phone's way ("£2.10", "₹225.40"). */
internal fun formatMoney(prefs: com.headunit.launcher.Prefs, amount: Double, cur: java.util.Currency = moneyCurrency(prefs)): String {
    val loc = if (cur.currencyCode == "GBP") java.util.Locale.UK else java.util.Locale.getDefault()
    // (the currency's own decimals: a phone set for yen would write euros without their cents)
    val decimals = cur.defaultFractionDigits
    return java.text.NumberFormat.getCurrencyInstance(loc).apply {
        currency = cur
        if (decimals >= 0) { minimumFractionDigits = decimals; maximumFractionDigits = decimals }
    }.format(amount)
}


/**
 * A round − or + button like [Pill]: a tap is one step, and held down it keeps stepping, faster the longer it's held. [done]
 * runs once, when it's let go (so the charging plan is worked out again once, not at every step).
 */
@Composable
private fun StepPill(text: String, step: () -> Unit, done: () -> Unit) {
    val c = LocalVw.current
    val scope = rememberCoroutineScope()
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(c.tile)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    step()
                    val job = scope.launch {
                        kotlinx.coroutines.delay(450)
                        var gap = 120L
                        while (true) { step(); kotlinx.coroutines.delay(gap); gap = (gap - 8).coerceAtLeast(45) }
                    }
                    tryAwaitRelease()
                    job.cancel()
                    done()
                })
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp) }
}
