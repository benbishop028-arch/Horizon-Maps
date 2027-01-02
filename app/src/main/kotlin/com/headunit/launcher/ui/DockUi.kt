package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.TripShare
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.delay

/*
 * Settings › Screen › App theme › Horizon: the map screen's own layout, in floating rounded capsules. The parts are here;
 * ImmersiveNav's MapScreen places them (it already works out the sides, the sizes and what is in the way). Everything the other
 * themes show is reachable here too, only in a different place. Never on the Android Auto screen.
 */

internal val DockRed = Color(0xFFE5383B)
internal val DockOrange = Color(0xFFF28C28)

/** The floating capsule the dock and the speed sit in. */
@Composable
internal fun Modifier.dockCapsule(): Modifier = this.panel(10.dp, RoundedCornerShape(50), LocalVw.current.surface)

// ------------------------------------------------------------------ the dock

/** One round button of the dock. */
@Composable
internal fun DockButton(icon: ImageVector, desc: String, size: Dp, active: Boolean = false, tint: Color? = null, fill: Color? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    Box(Modifier.size(size).clip(CircleShape).background(fill ?: if (active) c.accent else c.tile).pressClick(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = tint ?: if (active || fill != null) Color.White else c.text, modifier = Modifier.size(size * 0.48f))
    }
}

/** The dock itself: its buttons one under another in one capsule. Report, when it's there, is always last. */
@Composable
internal fun DockBar(modifier: Modifier = Modifier, items: List<@Composable () -> Unit>) {
    Column(modifier.dockCapsule().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (i in items) i()
    }
}

/** The report button's picture: a warning triangle with well-rounded corners, its exclamation mark cut out so the button shows through. */
private val ReportTriangle: ImageVector by lazy {
    ImageVector.Builder("ReportTriangle", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = androidx.compose.ui.graphics.vector.addPathNodes(
            "M9.55 4.45 Q12 0.2 14.45 4.45 L21.95 17.45 Q24.4 21.7 19.5 21.7 L4.5 21.7 Q-0.4 21.7 2.05 17.45 Z " +
            "M12 7.4 Q10.6 7.4 10.7 8.8 L11.05 13.4 Q11.12 14.3 12 14.3 Q12.88 14.3 12.95 13.4 L13.3 8.8 Q13.4 7.4 12 7.4 Z " +
            "M12 15.7 A1.4 1.4 0 1 0 12 18.5 A1.4 1.4 0 1 0 12 15.7 Z"),
        pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd, fill = androidx.compose.ui.graphics.SolidColor(Color.White)).build()
}

/** The report button; [alone]: not in the dock but on its own over the map (the upright home screen). */
@Composable
internal fun DockReport(open: Boolean, size: Dp, alone: Boolean = false, onClick: () -> Unit) {
    val col = if (open) Color(0xFFD9770F) else DockOrange
    if (alone) Box(Modifier.size(size).panel(10.dp, CircleShape, col).pressClick(onClick), contentAlignment = Alignment.Center) {
        Icon(ReportTriangle, L.t("Report"), tint = Color.White, modifier = Modifier.padding(bottom = size * 0.05f).size(size * 0.56f))
    } else Box(Modifier.size(size).clip(CircleShape).background(col).pressClick(onClick), contentAlignment = Alignment.Center) {
        Icon(ReportTriangle, L.t("Report"), tint = Color.White, modifier = Modifier.padding(bottom = size * 0.05f).size(size * 0.58f))
    }
}

// ------------------------------------------------------------------ tiles

internal class DockTile(val icon: ImageVector, val label: String, val tint: Color?, val onClick: () -> Unit)

/** Tiles four to a row (five when there are more than eight, so they stay in two rows): a picture (in its own colour where it has one) over its name. */
@Composable
internal fun DockTiles(tiles: List<DockTile>, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    val per = if (tiles.size > 8) 5 else 4
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in tiles.chunked(per)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in row) Column(Modifier.weight(1f).height(68.dp).clip(RoundedCornerShape(18.dp)).background(c.tile).pressClick(t.onClick).padding(horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(t.icon, null, tint = t.tint ?: c.text, modifier = Modifier.size(26.dp))
                Text(t.label, color = c.text, fontSize = if (per == 5) 12.sp else 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 5.dp))
            }
            repeat(per - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** What More holds on a route: things to find on the way, the route's own tools, then the map's. [done] closes it. */
internal fun dockRouteTiles(engine: NavEngine, done: () -> Unit, onOptions: () -> Unit, onMapOnly: () -> Unit, onSettings: () -> Unit): List<DockTile> {
    fun find(kind: String): () -> Unit = { done(); engine.nearbySort = "detour"; engine.loadNearby(kind, false) }
    val share = TripShare.offered && engine.simMode == 0
    return listOfNotNull(
        if (engine.hideFuel) DockTile(Icons.Rounded.EvStation, L.t("Charging"), Color(0xFF34A853), find("charging"))
        else DockTile(Icons.Rounded.LocalGasStation, L.t("Fuel"), Color(0xFFEA4335), find("fuel")),
        DockTile(Icons.Rounded.Restaurant, L.t("Food"), Color(0xFFF29900), find("food")),
        DockTile(Icons.Rounded.LocalParking, L.t("Parking"), Color(0xFF4C8DFF), find("parking")),
        DockTile(Icons.Rounded.AltRoute, L.t(if (share) "Routes" else "Other routes"), null) { done(); engine.findAlternatives() },
        if (share) DockTile(Icons.Rounded.ShareLocation, L.t("Share trip"), Color(0xFF34C759)) { done(); engine.tripShareOpen = true } else null,
        DockTile(Icons.Rounded.Route, L.t("Overview"), null) { done(); engine.overview() },
        DockTile(Icons.Rounded.Layers, L.t(if (share) "Map" else "Map options"), null) { done(); onOptions() },
        DockTile(Icons.Rounded.Visibility, L.t("Map only"), null) { done(); onMapOnly() },
        DockTile(Icons.Rounded.Settings, L.t("Settings"), null) { done(); onSettings() },
    )
}

/** Zoom in and out, one capsule as wide as the dock; [h]: the height of each half. */
@Composable
internal fun DockZoom(w: Dp, h: Dp, onZoom: (Double) -> Unit) {
    val c = LocalVw.current
    Column(Modifier.width(w).panel(10.dp, RoundedCornerShape(50), c.surface), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(h).pressClick { onZoom(1.0) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, L.t("Zoom in"), tint = c.text, modifier = Modifier.size(28.dp)) }
        Box(Modifier.width(w * 0.5f).height(1.dp).background(c.line))
        Box(Modifier.fillMaxWidth().height(h).pressClick { onZoom(-1.0) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Remove, L.t("Zoom out"), tint = c.text, modifier = Modifier.size(28.dp)) }
    }
}

/** The size of the dock's buttons before Settings' own size: on an upright screen, a short wide one (a phone on its side), any other. */
internal fun dockButton(upright: Boolean, short: Boolean): Float = if (upright) 57f else if (short) 47f else 55f

/** The compass, above the other buttons: its red half points at real north; blue while north stays up. Tap for the way you face, again for north up. */
@Composable
internal fun DockCompass(engine: NavEngine, size: Dp, onClick: () -> Unit = { engine.compassTap() }) {
    val c = LocalVw.current
    val on = engine.northUp
    val say = L.t("Compass")
    val tail = if (on) Color.White else c.sub
    Box(Modifier.size(size).panel(10.dp, CircleShape, if (on) c.accent else c.surface).pressClick(onClick).semantics { contentDescription = say }, contentAlignment = Alignment.Center) {
        // (its shape made once for the size; the bearing read only while drawing, so turning redraws just this)
        Box(Modifier.size(size * 0.56f).drawWithCache {
            val w = this.size.width; val h = this.size.height; val cx = w / 2f; val cy = h / 2f
            val north = Path().apply { moveTo(cx, 0f); lineTo(cx + w * 0.24f, cy); lineTo(cx - w * 0.24f, cy); close() }
            val south = Path().apply { moveTo(cx, h); lineTo(cx + w * 0.24f, cy); lineTo(cx - w * 0.24f, cy); close() }
            onDrawBehind { rotate(-engine.compassDeg.toFloat()) { drawPath(south, tail); drawPath(north, DockRed) } }
        })
    }
}

/** On an upright screen: the compass with zoom under it, and re-centre between them when [recentre] (the map moved or zoomed, with no route). As zoom fades away the compass comes down to the dock. */
@Composable
internal fun DockCompassZoom(engine: NavEngine, routing: Boolean, compass: Boolean, zoom: Boolean, recentre: Boolean, b: Dp, w: Dp, h: Dp, modifier: Modifier) {
    val touches = engine.mapTouches
    var up by remember { mutableStateOf(true) }
    LaunchedEffect(routing, touches) { up = true; if (routing) { delay(5_000L); up = false } }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (compass) DockCompass(engine, b)
        AnimatedVisibility(recentre, enter = fadeIn(tween(180)) + expandVertically(tween(220)), exit = fadeOut(tween(150)) + shrinkVertically(tween(200))) {
            Box(Modifier.padding(top = if (compass) 10.dp else 0.dp).size(b).panel(10.dp, CircleShape, LocalVw.current.accent).pressClick { engine.recenter(byUser = true) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MyLocation, L.t("Re-centre"), tint = Color.White, modifier = Modifier.size(b * 0.48f))
            }
        }
        AnimatedVisibility(zoom && up, enter = fadeIn(tween(180)) + expandVertically(tween(220)), exit = fadeOut(tween(600)) + shrinkVertically(tween(700))) {
            Box(Modifier.padding(top = if (compass || recentre) 10.dp else 0.dp)) { DockZoom(w, h) { engine.mapTouches++; engine.zoom(it) } }
        }
    }
}

/** [DockZoom] over the map. On a route it fades away after 5 seconds and comes back when you touch or move the map; otherwise it stays. */
@Composable
internal fun DockZoomAuto(engine: NavEngine, routing: Boolean, w: Dp, h: Dp, modifier: Modifier) {
    val touches = engine.mapTouches
    var up by remember { mutableStateOf(true) }
    LaunchedEffect(routing, touches) { up = true; if (routing) { delay(5_000L); up = false } }
    AnimatedVisibility(up, modifier = modifier, enter = fadeIn(tween(180)), exit = fadeOut(tween(700))) { DockZoom(w, h) { engine.mapTouches++; engine.zoom(it) } }
}

/** North up and re-centre, at the top of Map options (zoom is on the map itself). */
@Composable
internal fun DockZoomRow(engine: NavEngine) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LookAction(Icons.Rounded.Navigation, L.t("North up"), Modifier.weight(1f), tint = c.text, fill = if (engine.northUp) c.accent else null) { engine.toggleNorthUp() }
        LookAction(Icons.Rounded.MyLocation, L.t("Re-centre"), Modifier.weight(1f)) { engine.recenter(byUser = true) }
    }
}

// ------------------------------------------------------------------ the speed

/** How the speed capsule lies: 0 upright (landscape), 1 along the bottom left, 2 along the bottom right (an upright screen). */
internal val LocalDockSpeed = staticCompositionLocalOf { 0 }

@Composable
internal fun DockSpeed(engine: NavEngine) {
    val c = LocalVw.current
    val show = engine.prefs.b(PreferenceKeys.MAPSPEED, true)
    val lim = shownLimit(engine)
    if (lim == null && !show) return
    val k = if (engine.imperial) 2.23694 else 3.6
    val num = "${Math.round((shownSpeed(engine) ?: 0.0) * k)}"
    val col = speedTint(engine) ?: c.text
    // (Settings › Speed display › Big speed limit sign: the sign bigger and your speed smaller)
    val swap = lim != null && show && engine.prefs.b(PreferenceKeys.SPEED_SWAP, false)
    // (Settings › Android Auto › Speed-limit sign size: the car screen's own size for the sign)
    val sk = if (shownCar(engine)) engine.prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).coerceIn(80, 170) / 100f else 1f
    // (no "mph" or "km/h" under it: the limit sign beside it is in the same unit, and the number can be bigger, fahadfadi #743)
    // (Settings › Speed display › Speedometer ring: your speed in a ring that fills towards the limit)
    val ring = engine.prefs.b(PreferenceKeys.SPEEDRING, true)
    // (Settings › Speedometer › No background: nothing behind them, an edge round your speed instead so it reads on any map, #938)
    val plain = engine.prefs.b(PreferenceKeys.SPEED_PLAIN, false)
    val behind = if (plain) Modifier else Modifier.dockCapsule()
    // (your speed turned off: the sign on its own, with nothing behind it)
    if (!show) { SpeedLimitSign(engine, 66.dp * sk); return }
    if (LocalDockSpeed.current != 0) Row(Modifier.heightIn(min = 72.dp).then(behind).padding(start = 7.dp, end = if (show && !ring) 20.dp else 7.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (lim != null) SpeedLimitSign(engine, (if (swap) 76.dp else 58.dp) * sk)
        // (as wide as three figures always, so the capsule doesn't change size as you speed up)
        if (show && ring) DockRing(engine, num, col, if (swap) 58.dp else 60.dp, plain)
        else if (show) Column(Modifier.widthIn(min = if (swap) 34.dp else 48.dp).padding(start = if (lim == null) 13.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SpeedFigures(num, col, if (swap) 27.sp else 40.sp, if (swap) 28.sp else 42.sp, plain)
        }
    } else Column(Modifier.width(maxOf(if (swap) 96.dp else 80.dp, (if (swap) 82.dp else 66.dp) * sk + 14.dp)).then(behind).padding(start = 7.dp, end = 7.dp, top = if (lim != null || ring) 7.dp else 16.dp, bottom = if (show && !ring) 16.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (lim != null) SpeedLimitSign(engine, (if (swap) 82.dp else 66.dp) * sk)
        if (show && ring) DockRing(engine, num, col, if (swap) 62.dp else 66.dp, plain)
        else if (show) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SpeedFigures(num, col, if (swap) 29.sp else if (num.length >= 3) 37.sp else 44.sp, if (swap) 30.sp else 46.sp, plain)
        }
    }
}

/** Your speed in figures; [edged]: with the card's colour round them, for straight on the map. */
@Composable
internal fun SpeedFigures(num: String, col: Color, size: androidx.compose.ui.unit.TextUnit, line: androidx.compose.ui.unit.TextUnit, edged: Boolean) {
    val edge = LocalVw.current.surface.copy(alpha = 1f)
    Box(contentAlignment = Alignment.Center) {
        if (edged) {
            val w = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
            val st = remember(w) { androidx.compose.ui.text.TextStyle(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(w, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
            Text(num, color = edge, fontSize = size, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, lineHeight = line, style = st, modifier = Modifier.clearAndSetSemantics { })
        }
        Text(num, color = col, fontSize = size, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, lineHeight = line)
    }
}

/** Your speed in a ring that fills towards the limit (full at 20% over it, or at 70 mph where there is none) and warms to amber, then red. */
@Composable
private fun DockRing(engine: NavEngine, num: String, col: Color, d: Dp, plain: Boolean) {
    val c = LocalVw.current
    val lim = shownLimit(engine)
    val full = if (lim != null && lim > 0) lim * 1.2 else 31.3
    val part = androidx.compose.animation.core.animateFloatAsState(((shownSpeed(engine) ?: 0.0) / full).toFloat().coerceIn(0f, 1f), tween(350), label = "ring")
    val tint = speedTint(engine)
    val arc = androidx.compose.animation.animateColorAsState(if (tint == null) c.accent else if (tint == Bad) Bad else Warn, tween(400), label = "ringCol")
    val back = c.text.copy(alpha = if (plain) 0.28f else 0.13f); val edge = c.surface.copy(alpha = 1f); val mark = c.text.copy(alpha = 0.75f)
    Box(Modifier.size(d), contentAlignment = Alignment.Center) {
        // (the speed is read only while drawing, so the ring moving redraws just this)
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = 6.dp.toPx(); val r = size.minDimension / 2f - w / 2f - 1.dp.toPx()
            val tl = androidx.compose.ui.geometry.Offset(center.x - r, center.y - r); val box = androidx.compose.ui.geometry.Size(r * 2f, r * 2f)
            val line = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            if (plain) drawArc(edge, 135f, 270f, false, tl, box, style = androidx.compose.ui.graphics.drawscope.Stroke(w + 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawArc(back, 135f, 270f, false, tl, box, style = line)
            if (part.value > 0.005f) drawArc(arc.value, 135f, 270f * part.value, false, tl, box, style = line)
            if (lim != null && lim > 0) rotate(135f + 270f / 1.2f) {
                drawLine(mark, androidx.compose.ui.geometry.Offset(center.x + r - w / 2f, center.y), androidx.compose.ui.geometry.Offset(center.x + r + w / 2f, center.y), 2.dp.toPx())
            }
        }
        // (no "mph" or "km/h" under it: the limit sign beside it is in the same unit, and the number can be bigger)
        SpeedFigures(num, col, if (num.length >= 3) 24.sp else 30.sp, 32.sp, plain)
    }
}

// ------------------------------------------------------------------ the trip card

/** What the trip card says with no connection: that Offline mode is on, when it is. */
internal fun noSignalWords() = if (com.headunit.launcher.Net.offline) L.t("Offline mode") else L.t("No signal")

/** The figures alone (Android Auto's trip card has them too, with its own buttons). */
@Composable
internal fun DockFigures(arrive: String, time: String, dist: String, delayMin: Int, noLive: Boolean = false, car: Boolean = false, noSignal: Boolean = false) {
    val c = LocalVw.current
    Column {
        // (the numbers big and their units small, "1 h 25 min", so a long trip fits too)
        val big = if (time.length > 7) 27.sp else 36.sp
        val left = remember(time) { androidx.compose.ui.text.buildAnnotatedString {
            for (m in Regex("\\d+|\\D+").findAll(time)) if (m.value[0].isDigit()) append(m.value)
                else { pushStyle(androidx.compose.ui.text.SpanStyle(fontSize = big * 0.56f, fontWeight = FontWeight.Bold)); append(m.value); pop() }
        } }
        Text(left, color = if (noLive) c.text else delayTint(delayMin, c.surface), fontSize = big, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, lineHeight = 38.sp)
        // (kept to a width, so a long wording never pushes the arrival time off)
        if (noSignal) Row(Modifier.widthIn(max = if (car) 132.dp else 121.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudOff, null, tint = c.sub, modifier = Modifier.size(14.dp))
            val words = noSignalWords()
            Text(words, color = c.sub, fontSize = if (words.length > 15) (if (car) 12.sp else 11.sp) else if (car) 14.sp else 13.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
        } else Text(if (delayMin >= 1) L.t("+{0} min traffic", delayMin) else L.t("time left"), color = if (delayMin >= 1) delayTint(delayMin, c.surface) else c.sub, fontSize = if (car) 16.sp else 14.sp,
            fontWeight = if (delayMin >= 1) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, softWrap = false)
    }
    Column {
        // (a 12-hour clock, "2:12 PM", is a little smaller so it fits; a car screen is read from further away than a phone, #758)
        Text(arrive, color = c.text, fontSize = if (arrive.length > 5) (if (car) 19.sp else 17.sp) else if (car) 23.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text(dist, color = c.sub, fontSize = if (arrive.length > 5) (if (car) 19.sp else 17.sp) else if (car) 23.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 2.dp))
    }
}

/** The time left big, when you arrive and the distance beside it, then Add stop and End. (Plain figures, so Settings' preview shows it too.) */
@Composable
internal fun DockTripFigures(arrive: String, time: String, dist: String, delayMin: Int, stops: Boolean, onAdd: () -> Unit, noLive: Boolean = false, noSignal: Boolean = false, onEnd: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        // (the figures take what room is left and are clipped if it isn't enough, so the buttons are never pushed off)
        Row(Modifier.weight(1f).clipToBounds(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { DockFigures(arrive, time, dist, delayMin, noLive, noSignal = noSignal) }
        val shape = RoundedCornerShape(19.dp)
        Box(Modifier.size(56.dp).clip(shape).background(c.tile).pressClick(onAdd), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AddLocationAlt, L.t(if (stops) "Stops" else "Add stop"), tint = c.accent, modifier = Modifier.size(28.dp))
        }
        val end = L.t("End")
        Box(Modifier.height(56.dp).widthIn(min = 56.dp).clip(shape).background(DockRed).pressClick(onEnd).semantics { contentDescription = L.t("End route") }.padding(horizontal = if (end.length > 7) 0.dp else 17.dp),
            contentAlignment = Alignment.Center) {
            // (a long word for it in some languages: the cross instead)
            if (end.length > 7) Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(26.dp))
            else Text(end, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/** How far the camera is, counting down: read here, so only these figures redraw as you drive. */
@Composable
private fun AlertDist(engine: NavEngine, ink: Color) {
    val d = (when (engine.alert?.kind) { "mycam" -> engine.myDist; "rail" -> engine.railDist; else -> engine.cameraDist }) ?: return
    Text(Geo.fmtNear(d.toDouble(), engine.imperial), color = ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
}

/** A warning (camera, limit, hazard...) as a coloured strip across the top of the trip card. Reads the alert itself, so only this redraws. */
@Composable
internal fun DockAlertStrip(engine: NavEngine, car: Boolean = false, hide: Boolean = false) {
    val now = engine.alert.takeUnless { hide }
    val last = remember { mutableStateOf(now) }
    if (now != null) last.value = now
    AnimatedVisibility(now != null, enter = fadeIn(tween(160)) + expandVertically(tween(200)), exit = fadeOut(tween(140)) + shrinkVertically(tween(180))) {
        val a = last.value ?: return@AnimatedVisibility
        val col = alertColor(a.kind)
        val ink = if (col.luminance() > 0.4f) Color(0xFF14161D) else Color.White
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().background(col).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // (Android Auto: the speed limit sign follows Speed-limit sign size, like the one beside your speed)
                AlertSign(a, 38.dp * (if (car && a.kind == "limit") engine.prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).coerceIn(80, 170) / 100f else 1f), onStrip = true)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(a.text, color = ink, fontSize = if (car) 19.sp else 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = if (car) 22.sp else 20.sp)
                    if (a.sub.isNotBlank()) Text(a.sub, color = ink.copy(alpha = 0.92f), fontSize = if (car) 16.sp else 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // (under the words on the car screen: the strip beside the search card can be narrow)
                    if ((a.kind == "camera" || a.kind == "mycam" || a.kind == "rail") && car) AlertDist(engine, ink)
                }
                if ((a.kind == "camera" || a.kind == "mycam" || a.kind == "rail") && !car) Box(Modifier.padding(start = 10.dp)) { AlertDist(engine, ink) }
            }
            if (a.voteId.isNotBlank()) Box(Modifier.fillMaxWidth().background(Color(0xFF121922))) { VoteButtons(a.voteId, car) { id, still -> engine.voteShared(id, still) } }
        }
    }
}

/** The same warning strip as a card of its own, for when there is no trip card to put it on (no route). */
@Composable
internal fun DockAlertCard(engine: NavEngine, modifier: Modifier = Modifier, car: Boolean = false) {
    Box(modifier.panel(12.dp, RoundedCornerShape(22.dp), alertColor(engine.alert?.kind ?: "camera"))) { DockAlertStrip(engine, car) }
}

/**
 * The trip card. [portrait]: along the bottom of an upright screen, with a handle; swiped up (or More tapped) it opens to [tiles].
 * [roomy]: the next stop, the fuel cost and so on show without opening it. Alerts, a faster route and arriving are strips across it.
 */
@Composable
internal fun DockTrip(engine: NavEngine, portrait: Boolean, roomy: Boolean, open: Boolean, setOpen: (Boolean) -> Unit, media: Boolean, tiles: () -> List<DockTile>) {
    val e = engine.eta ?: return
    val c = LocalVw.current
    val prefs = engine.prefs
    // (folds again by itself after a while, so the map isn't left covered while you drive)
    LaunchedEffect(open) { if (open) { delay(15_000L); setOpen(false) } }
    TextSides { Column(Modifier.fillMaxWidth().panel(12.dp, if (portrait) Look.SheetShape else Look.CardShape, c.surface)
        .then(if (portrait) Modifier.pointerInput(Unit) {
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = { if (dragged < -40f) setOpen(true) else if (dragged > 40f) setOpen(false) }) { ch, dy: Float -> ch.consume(); dragged += dy }
        } else Modifier)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        .animateContentSize()) {
        DockAlertStrip(engine)
        TripShareStrip(engine, yields = !portrait)
        FasterStrip(engine, Modifier.fillMaxWidth(), edge = 20.dp, readable = true)
        if (prefs.b(PreferenceKeys.HAZARDRADAR, false)) Box(Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp)) { DockInside { HazardRadar(engine) } }
        if (e.dist < 800.0) {
            val side = remember(engine.route) { engine.destSide() }
            Row(Modifier.fillMaxWidth().background(c.accent).padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flag, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Text(L.t("Arriving") + (if (side == "left") " · " + L.t("On the left") else if (side == "right") " · " + L.t("On the right") else ""), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Text(Geo.fmtDist(e.dist, engine.imperial), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
        if (portrait) Box(Modifier.fillMaxWidth().height(20.dp).clickable { setOpen(!open) }, contentAlignment = Alignment.Center) {
            Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.sub.copy(alpha = 0.5f)))
        }
        // (Settings › Full-size route bar: the one with its cameras, stops and services marked on it)
        if (engine.showRouteBar) {
            if (prefs.b(PreferenceKeys.SHEET_BAR_FULL, false)) RouteBar(engine, Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = if (portrait) 0.dp else 10.dp))
            else RouteBar(engine, Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = if (portrait) 0.dp else 9.dp), line = true)
        }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = if (engine.showRouteBar) 5.dp else if (portrait) 0.dp else 14.dp)) {
            DockTripFigures(e.arrive, Geo.fmtDur(e.secs), Geo.fmtDist(e.dist, engine.imperial), e.delayMin, engine.via.isNotEmpty(), { setOpen(false); engine.stopsEditor = true }, e.noLive, e.noSignal) { engine.endRoute() }
        }
        val more = roomy || open
        if (more || prefs.b(PreferenceKeys.SHEET_NEXT_STOP, false)) NextStopLine(engine, Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp))
        // electric: roughly what you'll arrive with; tap for the chargers ahead
        engine.evArrivalPct()?.let { pct ->
            val on = engine.evLevelKnown && prefs.b(PreferenceKeys.EV_PCT_CARD, true)
            Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp).clip(RoundedCornerShape(50)).background(c.tile).pressClick { engine.showChargers() }.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val col = if (pct < 10) Bad else if (pct < 20) Warn else Good
                Icon(Icons.Rounded.EvStation, null, tint = Good, modifier = Modifier.size(19.dp))
                if (on) Text("$pct%", color = col, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 7.dp))
                Text(if (on) L.t("battery at arrival") else L.t("Chargers ahead"), color = c.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            }
        }
        if (more || prefs.b(PreferenceKeys.SHEET_FUEL, false)) LiveFuelLine(engine, Modifier.padding(start = 20.dp, end = 14.dp, top = 8.dp))
        if (portrait && (more || prefs.b(PreferenceKeys.SHEET_CHIPS, false))) Box(Modifier.padding(top = 8.dp)) { SheetChips(engine) }
        // near the end: the closest car park (three of them with the card opened)
        engine.parkingNear.take(if (open) 3 else 1).forEach { n ->
            Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 11.dp).height(1.dp).background(c.line))
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2E6FD8)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.LocalParking, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(n.place.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(L.t("{0} min walk", maxOf(1, Math.round(n.dist / 80.0).toInt())) + (if (n.extra.isNotBlank()) " · " + n.extra else ""), color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DockGo { engine.parkAt(n) }
                Box(Modifier.padding(start = 4.dp).size(36.dp).clip(CircleShape).clickable { engine.parkingNear = emptyList() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, L.t("Close"), tint = c.sub, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (portrait) AnimatedVisibility(open, enter = fadeIn(tween(200)) + expandVertically(tween(240)), exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DockTiles(tiles())
                if (media) CompositionLocalProvider(LocalVw provides c.copy(surface = c.tile.copy(alpha = 0.985f), tile = c.surface)) { MediaBar() }
            }
        }
        Spacer(if (portrait) Modifier.footRoom(16.dp) else Modifier.height(16.dp))
    } }
}

/** The blue Go. */
@Composable
internal fun DockGo(onClick: () -> Unit) {
    Box(Modifier.padding(start = 8.dp).height(42.dp).clip(RoundedCornerShape(21.dp)).background(LocalVw.current.accent).pressClick(onClick).padding(horizontal = 17.dp), contentAlignment = Alignment.Center) {
        Text(L.t("Go"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ------------------------------------------------------------------ the home screen

@Composable
internal fun DockLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalVw.current.line))
}

/** The weather where you are, inside the search bar. */
@Composable
internal fun DockWeather(engine: NavEngine) {
    val c = LocalVw.current
    val w = engine.weather ?: return
    val t = if (isImperial(engine.prefs)) Math.round(w.tempC * 9 / 5 + 32) else Math.round(w.tempC)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(wxIcon(w.code), null, tint = wxTint(w.code), modifier = Modifier.size(21.dp))
        Text("$t°", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 5.dp, end = 9.dp))
        Box(Modifier.width(1.dp).height(24.dp).background(c.line))
    }
}

/** The palette for cards inside a card: they take the lighter tile colour and lose their shadow. */
@Composable
internal fun DockInside(content: @Composable () -> Unit) {
    val c = LocalVw.current
    val flat = remember(c) { c.copy(surface = c.tile.copy(alpha = minOf(c.tile.alpha, 0.985f)), tile = c.surface) }
    CompositionLocalProvider(LocalVw provides flat, content = content)
}

/** The trip planned for later and the one saved for Android Auto, just under the search bar; nothing, with no gap, when there's none. */
@Composable
private fun SavedTripSlot(engine: NavEngine, modifier: Modifier) {
    // (the last route you drove, first: it's the one most often wanted again, #867)
    DockInside { LastRouteCard(engine, modifier) }
    // (a trip planned for later too: it was only in the recent places, which start folded)
    if (!engine.cruising && engine.plannedTrips.isNotEmpty()) Box(modifier) { DockInside { PlannedCard(engine) } }
    if (engine.cruising || engine.prefs.s(PreferenceKeys.SAVED_TRIP, "").isBlank() || com.headunit.launcher.SavedTrip.get(engine.prefs) == null) return
    Box(modifier) { DockInside { SavedTripCard(engine) } }
}

/** A newer version is out: its card, there without opening the recent places ([folded]: they're not open, where it would be the first thing). */
@Composable
private fun DockUpdate(engine: NavEngine, folded: Boolean, modifier: Modifier) {
    AnimatedVisibility(folded && engine.appUpdate != null && !engine.cruising, enter = fadeIn(tween(200)) + expandVertically(tween(240)), exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
        Box(modifier) { DockInside { AppUpdateCard(engine) } }
    }
    // (your next appointment too: looked for here as well, as the recent places aren't there to do it)
    if (folded && engine.prefs.b(PreferenceKeys.CALENDAR_NEXT, false)) LaunchedEffect(engine.fix != null) { while (true) { engine.refreshPrediction(); kotlinx.coroutines.delay(60_000) } }
    val next = engine.prediction?.takeIf { it.begin > 0L }
    if (folded && next != null && !engine.cruising) Box(modifier) { EventCard(engine, next) }
}

/** Notices (the parked car, updates...) and the recent places, under the search bar. */
@Composable
internal fun DockRecents(engine: NavEngine, maxH: Dp, onOffline: (() -> Unit)? = null) {
    DockInside {
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // (a place sent from your phone has its own card at the top of the screen, and a trip to carry on with is just under the search bar)
            NoticeStack(Int.MAX_VALUE, { n -> L.t("{0} more", n) }, onMore = {}, notices = buildList<@Composable () -> Unit> {
                // (first in the list while it's open; with the list folded it's just under the search bar: see [DockUpdate])
                add { AppUpdateCard(engine) }
                add { ParkedCard(engine) }
                add { DepartureNudge(engine) }
                add { SheetGlance(engine) }
                if (onOffline != null) add { OfflineHealth(engine, onOffline) }
                add { if (engine.dataUpdates.isNotEmpty()) DataUpdateCard(engine) else PackAgeCard(engine) }
            })
            ImmQuick(engine, showSaved = true, listAlways = true, parked = false, resume = false)
        }
    }
}

/**
 * The search card at the top: the search line, the find buttons under it (a wide screen, always there), and the recent places folding
 * out below them. Search results take their place while you search.
 */
@Composable
internal fun DockSearchCard(engine: NavEngine, q: String, bar: @Composable () -> Unit, find: Boolean, open: Boolean, maxH: Dp, cap: Dp = Dp.Unspecified, onPicked: () -> Unit) {
    val c = LocalVw.current
    // ([cap]: no taller than this altogether, so opening the planned trips takes room from the recent places and not from the Home and Work bar below)
    Column(Modifier.fillMaxWidth().heightIn(max = cap).panel(12.dp, Look.CardShape, c.surface).padding(6.dp)) {
        bar()
        if (engine.results.isNotEmpty()) {
            DockLine(Modifier.padding(horizontal = 12.dp))
            ImmResults(engine, q, flat = true, onPicked = onPicked)
        } else if (q.isEmpty() && engine.nearbyKind == null) {
            if (find) Box(Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)) { FindRow(engine) }
            if (engine.resume != null) Box(Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)) { DockInside { ResumeCard(engine) } }
            // (always there, not folded away with the recent places: it's waiting to be driven)
            SavedTripSlot(engine, Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp))
            DockUpdate(engine, !open, Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 6.dp))
            AnimatedVisibility(open && !engine.cruising, Modifier.weight(1f, fill = false), enter = fadeIn(tween(200)) + expandVertically(tween(240)), exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
                Column {
                    DockLine(Modifier.padding(horizontal = 12.dp))
                    Box(Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 4.dp)) { DockRecents(engine, maxH) }
                }
            }
        }
    }
}

/** Home or Work on the upright home card: its picture, name and the drive time in the traffic's colour. */
@Composable
private fun DockPlace(engine: NavEngine, id: String, modifier: Modifier) {
    val c = LocalVw.current
    val home = id == "home"
    val place = engine.places.slot(id)
    val mins = engine.slotMins[id]; val late = engine.slotDelay[id]
    val here = engine.fix?.pos
    val text = when {
        place == null -> L.t("Tap to set")
        mins == 0 -> L.t("You're here")
        mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0)
        else -> here?.let { Geo.fmtDist(Geo.dist(it, place.pos), engine.imperial) } ?: ""
    }
    val col = when { place == null || mins == null || mins <= 0 -> c.sub; late == null -> c.accent; else -> delayTint(late, c.surface) }
    // (not set yet: the same box as in Settings, with "Use where I am now" above the address search)
    var setting by remember { mutableStateOf(false) }
    if (setting) AddPlaceDialog(engine, null, slot = id) { setting = false }
    Row(modifier.height(58.dp).clip(RoundedCornerShape(20.dp)).background(c.tile).pressClick {
        if (place != null) engine.startRoute(place)
        else setting = true
    }.padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (home) Icons.Rounded.Home else Icons.Rounded.Work, null, tint = if (home) Color(0xFF4C8DFF) else Color(0xFFF29900), modifier = Modifier.size(26.dp))
        // (not set, in a language with a long "Tap to set": under the name, which it pushed off the tile)
        if (place == null && text.length > 11) Column(Modifier.padding(start = 9.dp).weight(1f)) {
            Text(L.t(if (home) "Home" else "Work"), color = c.text, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FitText(text, c.sub, 13f, center = false)
            return@Row
        }
        Text(L.t(if (home) "Home" else "Work"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 9.dp).weight(1f))
        Text(text, color = col, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/** One of your other places beside Home and Work on the upright home card. */
@Composable
private fun DockPlaceTile(icon: ImageVector, tint: Color, name: String, end: String, endCol: Color, modifier: Modifier, go: () -> Unit) {
    val c = LocalVw.current
    Row(modifier.height(58.dp).clip(RoundedCornerShape(20.dp)).background(c.tile).pressClick(go).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
        Text(name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp).weight(1f))
        if (end.isNotEmpty()) Text(end, color = endCol, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
    }
}

/** Home and Work on the upright home card, then your other places and saved routes: slide the row to the left for those (the next one peeks in). */
@Composable
private fun DockPlacesRow(engine: NavEngine, modifier: Modifier, home: Boolean, work: Boolean) {
    val c = LocalVw.current
    val extra = rowPlaces(engine)
    val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
    val routes = remember(rawRoutes) { engine.savedRoutes() }
    val slots = (if (home) 1 else 0) + (if (work) 1 else 0)
    val n = slots + extra.size + routes.size
    if (n == 0) return
    if (extra.isNotEmpty()) LaunchedEffect(extra) { val pts = extra.map { it.second.pos }; while (true) { engine.refreshPlaceTimes(pts); delay(if (engine.fix == null) 5_000 else 60_000) } }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = if (n == 1) maxWidth else if (n == 2) (maxWidth - 9.dp) / 2 else (maxWidth - 18.dp - 24.dp) / 2
        Row(Modifier.clip(RoundedCornerShape(20.dp)).horizontalScroll(rememberScrollState(), enabled = n > 2), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (home) DockPlace(engine, "home", Modifier.width(w))
            if (work) DockPlace(engine, "work", Modifier.width(w))
            for ((name, p) in extra) {
                val k = engine.placeTimeKey(p.pos); val mins = engine.placeMins[k]; val late = engine.placeDelay[k]
                val end = when { mins == 0 -> L.t("You're here"); mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0); else -> engine.fix?.pos?.let { Geo.fmtDist(Geo.dist(it, p.pos), engine.imperial) } ?: "" }
                DockPlaceTile(Icons.Rounded.Star, Color(0xFF12A4B4), name, end, if (mins == null || mins <= 0) c.sub else if (late == null) c.accent else delayTint(late, c.surface), Modifier.width(w)) { engine.startRoute(p) }
            }
            for (sr in routes) DockPlaceTile(Icons.Rounded.Route, c.accent, sr.name, "", c.sub, Modifier.width(w)) { engine.startSavedRoute(sr) }
        }
    }
}

/** Under a saved route's name: where it goes (when its name is another) and how many stops it has. */
private fun routeLine(r: NavEngine.SavedRoute): String {
    val n = r.stops.size
    return listOf(if (r.name.startsWith(r.dest.name)) "" else r.dest.name, if (n == 1) L.t("1 stop") else if (n > 1) L.t("{0} stops", n) else "").filter { it.isNotEmpty() }.joinToString(" · ")
}

/** Every place you've saved, as rows: starred places and favourites, saved routes, then Add a place. */
@Composable
private fun DockSaved(engine: NavEngine, maxH: Dp) {
    val c = LocalVw.current
    val rawCustom = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, ""); val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
    val routes = remember(rawRoutes) { engine.savedRoutes() }
    val places: List<Pair<String, Place>> = remember(rawCustom, rawFav) {
        val mine = engine.places.customs()
        mine.map { it.label to it.place } + engine.places.favourites().filter { f -> mine.none { Geo.dist(it.place.pos, f.pos) < 60 } }.map { it.name to it }
    }
    var adding by remember { mutableStateOf(false) }
    if (adding) AddPlaceDialog(engine, null) { adding = false }
    var planning by remember { mutableStateOf(false) }
    if (planning) StartFromPage(engine, to = true, plan = true) { planning = false }
    @Composable fun row(icon: ImageVector, tint: Color, name: String, end: String, endCol: Color = c.sub, onRemove: (() -> Unit)? = null, sub: String = "", go: () -> Unit) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = go).padding(start = 8.dp, end = if (onRemove != null) 0.dp else 8.dp, top = if (onRemove != null) 2.dp else 10.dp, bottom = if (onRemove != null) 2.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 13.dp).weight(1f)) {
                Text(name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotEmpty()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(end, color = endCol, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            if (onRemove != null) Box(Modifier.padding(start = 4.dp).size(44.dp).clip(CircleShape).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, L.t("Remove"), tint = c.sub, modifier = Modifier.size(20.dp))
            }
        }
    }
    val here = engine.fix?.pos
    Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState())) {
        // (a route for later: the route page with nothing started, saved from there with its stops, #867)
        row(Icons.Rounded.Add, c.accent, L.t("Plan a route"), "", sub = L.t("Choose the start, stops and destination")) { planning = true }
        for ((name, p) in places) {
            // (the drive time where it's known, in the traffic's colour, as on the tiles)
            val k = engine.placeTimeKey(p.pos); val mins = engine.placeMins[k] ?: -1; val late = engine.placeDelay[k]
            row(Icons.Rounded.Star, Color(0xFF12A4B4), name, if (mins > 0) Geo.fmtDur(mins * 60.0) else here?.let { Geo.fmtDist(Geo.dist(it, p.pos), engine.imperial) } ?: "",
                if (mins <= 0) c.sub else if (late == null) c.accent else delayTint(late, c.surface)) { engine.startRoute(p) }
        }
        for (sr in routes) row(Icons.Rounded.Route, c.accent, sr.name, L.t("Saved route"), sub = routeLine(sr), onRemove = { engine.deleteSavedRoute(sr); engine.toast(L.t("Removed from saved routes"), 2000) }) { engine.startSavedRoute(sr) }
        row(Icons.Rounded.Add, c.accent, L.t("Add a place"), "") { adding = true }
    }
}

/**
 * The upright home screen's one card along the bottom: the search bar (unless Settings puts it at the top), the recent places when
 * open, Home and Work, then Map, Saved, Settings and More. While you type only the bar and its results are there.
 */
@Composable
internal fun DockHome(engine: NavEngine, q: String, bar: (@Composable () -> Unit)?, below: Boolean, media: Boolean, screenH: Dp, resultsMax: Dp,
                      onPicked: () -> Unit, onOffline: () -> Unit, focusSearch: () -> Unit, onMap: () -> Unit, onSettings: () -> Unit,
                      /** Out of the search, back to Home and Work (the handle and a swipe down, while you type). */
                      onLeave: () -> Unit = {}) {
    // (typing in the search bar at the top: nothing to show down here)
    if (bar == null && !below) return
    val c = LocalVw.current
    var open by engine::homeSheetOpen
    val cruising = engine.cruising
    val leave by androidx.compose.runtime.rememberUpdatedState(onLeave)
    // "saved" or "more": what's folded out over the button row
    var part by remember { mutableStateOf("") }
    // (driving off, or moving the map, folds it)
    LaunchedEffect(cruising, engine.homeTucked) { if (cruising || engine.homeTucked) { part = ""; open = false } }
    // pulling the list of recent places down when it's already at its top folds the card, like a swipe down anywhere else on it
    val pull = with(LocalDensity.current) { 36.dp.toPx() }
    val folds = remember(pull) { object : NestedScrollConnection {
        var pulled = 0f
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            pulled = if (consumed.y != 0f || available.y < 0f) 0f else pulled + available.y
            if (pulled > pull) { pulled = 0f; engine.homeSheetOpen = false }
            return Offset.Zero
        }
        override suspend fun onPreFling(available: Velocity): Velocity { pulled = 0f; return Velocity.Zero }
    } }
    LaunchedEffect(Unit) { while (true) { engine.refreshSlotTimes(); delay(if (engine.fix == null) 5_000 else 60_000) } }
    val dens = LocalDensity.current; val ime = WindowInsets.ime
    val imeUp by remember(ime, dens) { derivedStateOf { ime.getBottom(dens) > 0 } }
    Column(Modifier.fillMaxWidth().panel(12.dp, Look.SheetShape, c.surface)
        .pointerInput(cruising, below) {
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = {
                if (!below) { if (dragged > 40f) leave() } else if (dragged < -40f && !cruising) { engine.homeTucked = false; open = true } else if (dragged > 40f) { open = false; part = "" }
            }) { ch, dy: Float -> ch.consume(); dragged += dy }
        }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        ) {
        // (a warning with no route: across the top of this card, as it is on the trip card)
        DockAlertStrip(engine)
        // (no animateContentSize: the list slides open by itself, and with both the button row was cut off along the bottom meanwhile)
        Column(Modifier.fillMaxWidth().then(if (imeUp) Modifier.padding(bottom = 12.dp) else Modifier.footRoom(12.dp))
            .padding(start = 16.dp, end = 16.dp, top = if (bar != null) 0.dp else 12.dp)) {
        if (bar != null) {
            Box(Modifier.fillMaxWidth().height(20.dp).clickable { if (!below) leave() else if (part.isNotEmpty()) part = "" else if (!cruising) { engine.homeTucked = false; open = !open } }, contentAlignment = Alignment.Center) {
                Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.sub.copy(alpha = 0.5f)))
            }
            if (engine.results.isNotEmpty()) Box(Modifier.heightIn(max = resultsMax).padding(bottom = 8.dp)) { ImmResults(engine, q, flat = true, onPicked = onPicked) }
            // (nothing typed yet: where you've been lately, em-pi-three #942)
            else if (!below && q.isBlank()) SearchRecents(engine, Modifier.heightIn(max = resultsMax).padding(bottom = 8.dp))
            bar()
        }
        if (!below) return@Column
        // (a trip to carry on with: always there, just under the search bar, whether the recent places are open or not)
        if (bar != null && engine.resume != null) Box(Modifier.padding(top = 9.dp)) { DockInside { ResumeCard(engine) } }
        if (bar != null) SavedTripSlot(engine, Modifier.padding(top = 9.dp))
        if (bar != null) DockUpdate(engine, !open || part.isNotEmpty(), Modifier.padding(top = 9.dp))
        val gap = Modifier.padding(top = if (bar != null) 9.dp else 0.dp)
        if (engine.cruisePillWanted) Box(gap.fillMaxWidth(), contentAlignment = Alignment.Center) { CruisePill(engine) }
        if (media) Box(gap) { DockInside { MediaBar() } }
        // (with the search bar at the top, the recent places drop down from it instead)
        if (bar != null) AnimatedVisibility(open && !cruising && part.isEmpty(), enter = fadeIn(tween(200)) + expandVertically(tween(240)), exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
            Box(Modifier.padding(top = 6.dp).nestedScroll(folds)) { DockRecents(engine, screenH * 0.36f, onOffline) }
        }
        val home = engine.prefs.b(PreferenceKeys.HOME_BTN, true); val work = engine.prefs.b(PreferenceKeys.WORK_BTN, true)
        DockPlacesRow(engine, gap, home, work)
        AnimatedVisibility(part.isNotEmpty(), enter = fadeIn(tween(200)) + expandVertically(tween(240)), exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
            Box(Modifier.padding(top = 9.dp)) {
                if (part == "saved") DockSaved(engine, screenH * 0.36f)
                else DockTiles(allShortcuts(engine).map { s -> DockTile(s.icon, L.t(s.name), s.color) { part = ""; engine.loadNearby(s.kind, false) } })
            }
        }
        DockLine(Modifier.padding(start = 6.dp, end = 6.dp, top = 9.dp, bottom = 4.dp))
        Row(Modifier.fillMaxWidth()) {
            @Composable fun item(icon: ImageVector, label: String, on: Boolean, go: () -> Unit) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).pressClick(go).padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = if (on) c.accent else c.text, modifier = Modifier.size(27.dp))
                    Text(label, color = if (on) c.accent else c.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
            item(Icons.Rounded.Layers, L.t("Map"), false, onMap)
            item(Icons.Rounded.Star, L.t("Saved"), part == "saved") { part = if (part == "saved") "" else "saved" }
            item(Icons.Rounded.Settings, L.t("Settings"), false, onSettings)
            item(Icons.Rounded.MoreHoriz, L.t("More"), part == "more") { part = if (part == "more") "" else "more" }
        }
    } }
}
