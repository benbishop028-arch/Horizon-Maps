package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/**
 * Walk mode on the phone (the walk on from a car park, and back to your car): the next turn at the top, the minutes and distance
 * left with End at the bottom, and a card when you get there. Drawn over the map screen; the home cards step aside meanwhile.
 * (Only these small parts read the walk as it changes, never the whole screen.)
 */
@Composable
internal fun BoxScope.WalkLayer(engine: NavEngine) {
    if (engine.walk != null) {
        WalkTurnCard(engine, Modifier.align(Alignment.TopCenter))
        WalkBar(engine, Modifier.align(Alignment.BottomCenter))
    } else {
        val d = engine.walkDone
        if (d != null) WalkDoneCard(engine, d, Modifier.align(Alignment.BottomCenter))
        // (no walk and no arrival card: nothing for the Re-centre button to sit above)
        else androidx.compose.runtime.SideEffect { if (engine.walkBarPx != 0) engine.walkBarPx = 0 }
    }
}

/** The seconds left on a walk or ride: at your own pace once you have gone a little, otherwise an easy 4.7 km/h (15 km/h on a bike). */
private fun walkSecsLeft(engine: NavEngine, w: NavEngine.Walk): Double {
    val n = engine.walkNow
    return n?.secs?.takeIf { it > 0.0 } ?: ((n?.left ?: w.len) / engine.modeSpeed(w.bike))
}

/** The clock time you'll get there, [secs] from now. */
private fun walkArrive(secs: Double): String = com.headunit.launcher.Clock.hm(System.currentTimeMillis() + (secs * 1000.0).toLong())

/**
 * The picture-in-picture window on a walk or ride: the next turn along the top and the minutes left and arrival along the bottom,
 * as on a drive (it only opened for drives, so a walk was lost once you went to another app).
 */
@Composable
internal fun BoxScope.WalkPip(engine: NavEngine) {
    val w = engine.walk ?: return
    val n = engine.walkNow
    if (n != null) Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(GmGreen).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(walkArrow(n.turn), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(start = 6.dp)) {
            Text(Geo.fmtDist(n.toTurn, engine.imperial), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (n.text.isNotBlank()) Text(n.text, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    val secs = walkSecsLeft(engine, w)
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xE61F2328)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(Geo.fmtDur(secs), color = Color(0xFF4CD384), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        Text(walkArrive(secs), color = Color.White, fontSize = 12.sp, maxLines = 1)
    }
}

/** The arrow for a turn ("left", "slight right", "uturn", "arrive"...). */
private fun walkArrow(turn: String): String = when (turn) {
    "left", "sharp left" -> "↰"; "right", "sharp right" -> "↱"; "slight left" -> "↖"; "slight right" -> "↗"
    "uturn" -> "↶"; "arrive" -> "●"; else -> "↑"
}

@Composable
private fun WalkTurnCard(engine: NavEngine, modifier: Modifier) {
    val n = engine.walkNow ?: return
    val c = LocalVw.current
    // (green with white writing, like the driving turn card: a pale card was lost against the map)
    Row(modifier.statusBarsPadding().padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().panel(10.dp, RoundedCornerShape(20.dp), GmGreen)
        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(GmGreenDeep), contentAlignment = Alignment.Center) {
            Text(walkArrow(n.turn), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(Geo.fmtDist(n.toTurn, engine.imperial), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (n.text.isNotBlank()) Text(n.text, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // the turn after this one, when it comes soon after: "Then ↰ in 80 ft"
            if (n.thenTurn.isNotBlank()) Text(L.t("Then {0} in {1}", walkArrow(n.thenTurn), Geo.fmtDist(n.thenDist, engine.imperial)), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun WalkBar(engine: NavEngine, modifier: Modifier) {
    val w = engine.walk ?: return
    val n = engine.walkNow
    val c = LocalVw.current
    val left = n?.left ?: w.len
    val secs = walkSecsLeft(engine, w)
    val mins = Math.round(secs / 60.0).toInt().coerceAtLeast(1)
    // (the card's height, so the Re-centre button sits above it; the outer 12 dp above it is its margin)
    val topMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    Row(modifier.onSizeChanged { engine.walkBarPx = (it.height - topMarginPx).coerceAtLeast(0) }.navigationBarsPadding().padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().panel(10.dp, RoundedCornerShape(22.dp), c.surface)
        .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(if (w.bike) Icons.Rounded.DirectionsBike else Icons.Rounded.DirectionsWalk, null, tint = c.accent, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            Text(L.t(if (w.bike) "{0} min ride" else "{0} min walk", mins) + " · " + Geo.fmtDist(left, engine.imperial), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // (when you'll get there first, so a long place name is the part cut short)
            Text(L.t("Arrive {0}", walkArrive(secs)) + " · " + L.t(if (w.bike) "Cycling to {0}" else "Walking to {0}", if (w.car) L.t("Your car") else w.name), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ImmPill(L.t("End"), { engine.endWalk() }, danger = true)
    }
}

/** Where you parked, if it's known (the saved spot, for two days), for "Walk back" once you've got there. */
private fun carSpot(engine: NavEngine): LL? {
    val q = engine.prefs.s(PreferenceKeys.PARKED_SPOT, "").split(',')
    val la = q.getOrNull(0)?.toDoubleOrNull(); val lo = q.getOrNull(1)?.toDoubleOrNull(); val at = q.getOrNull(2)?.toLongOrNull()
    if (la != null && lo != null && at != null && System.currentTimeMillis() - at < 48 * 3600_000L) return LL(la, lo)
    return engine.walkOnPark
}

@Composable
private fun WalkDoneCard(engine: NavEngine, d: NavEngine.WalkDone, modifier: Modifier) {
    val c = LocalVw.current
    val back = if (d.car) null else carSpot(engine)
    val topMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    Column(modifier.onSizeChanged { engine.walkBarPx = (it.height - topMarginPx).coerceAtLeast(0) }.navigationBarsPadding().padding(12.dp).widthIn(max = 460.dp).fillMaxWidth().panel(10.dp, RoundedCornerShape(26.dp), c.surface).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (d.car) L.t("You've reached your car") else L.t("You've reached {0}", d.name), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (d.mins > 0) Text(L.t(if (d.bike) "{0} min ride" else "{0} min walk", d.mins), color = c.sub, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ImmPill(L.t("Done"), { engine.walkDone = null }, filled = true)
            if (back != null && !d.bike) ImmPill(L.t("Walk back"), { engine.walkDone = null; engine.walkTo(back, L.t("Your car"), car = true) })
        }
    }
}
