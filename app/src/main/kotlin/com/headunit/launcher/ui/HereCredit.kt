package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.HereTraffic
import com.headunit.launcher.NavEngine

/** HERE's traffic is on the screen now, so its credit must be too (HERE's terms). */
@Composable
internal fun hereCreditUp(engine: NavEngine): Boolean = HereTraffic.offered && HereTraffic.maps.intValue > 0 && HereTraffic.fresh && HereTraffic.on(engine.prefs)

/**
 * "Traffic © HERE", as low on the map as there is room clear of the cards: at the left, or [beside] a card, or at the right. A tap opens
 * HERE's End User Terms. [taken] gives what covers the map, as parts of the screen (left, top, right, bottom); it is looked at twice a second,
 * only while the credit is up.
 */
@Composable
internal fun HereCredit(engine: NavEngine, beside: Boolean, area: FloatArray = floatArrayOf(0f, 0f, 1f, 1f), taken: () -> List<FloatArray>) {
    if (!hereCreditUp(engine)) return
    val ctx = LocalContext.current
    FloatingCredit(HereTraffic.CREDIT, beside, area, { openLink(ctx, HereTraffic.TERMS) }, taken)
}

/** How long the car screen's credit shows: the five seconds OpenStreetMap asks for, after the moment it takes to fade in. */
private const val CREDIT_MS = 5_500L

/**
 * Who made the car screen's map, in words instead of the map library's round "i", which can't be tapped there (mronion212 #918). Along the
 * bottom for five seconds when the map comes up, and again when something by another maker is added (the traffic, the satellite photos); then it
 * fades, as OpenStreetMap's guidelines allow, and Settings > Data and credits has them all. Nothing is looked at once it has gone.
 */
@Composable
internal fun CarMapCredit(engine: NavEngine, area: FloatArray, taken: () -> List<FloatArray>) {
    val sat = engine.prefs.b(com.headunit.launcher.PreferenceKeys.SATELLITE, false)
    val makers = carCredit(sat, engine.hasKey, hereCreditUp(engine))
    val credited = remember { mutableSetOf<String>() }
    var up by remember { mutableStateOf(false) }
    var spot by remember { mutableStateOf<Pair<String, IntOffset>?>(null) }
    var room by remember { mutableStateOf(IntSize.Zero) }
    val style = androidx.compose.material3.LocalTextStyle.current.merge(TextStyle(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium))
    val measurer = rememberTextMeasurer(); val dens = LocalDensity.current
    val gap = with(dens) { 10.dp.toPx() }; val padW = with(dens) { 12.dp.toPx() }; val padH = with(dens) { 6.dp.toPx() }
    val now by rememberUpdatedState(taken); val seen by rememberUpdatedState(area)
    LaunchedEffect(makers, room) {
        if (room == IntSize.Zero || credited.containsAll(makers)) { up = false; return@LaunchedEffect }
        val w = room.width.toFloat(); val h = room.height.toFloat()
        // one line, or two where only that fits along the bottom
        val ways = listOf(makers.joinToString(" · "), makers.joinToString("\n")).distinct().map { t -> val m = measurer.measure(t, style).size; Triple(t, m.width + padW, m.height + padH) }
        var shown = 0L; var waited = 0L
        while (shown < CREDIT_MS) {
            val cards = now(); val cur = spot
            val still = up && cur != null && ways.any { it.first == cur.first && creditClear(cur.second.x.toFloat(), cur.second.y.toFloat(), it.second, it.third, w, h, gap, seen, cards) }
            if (!still) {
                val low = ways.firstNotNullOfOrNull { x -> creditBottom(w, h, x.second, x.third, gap, seen, cards)?.let { x.first to IntOffset(it[0].toInt(), it[1].toInt()) } }
                // (it waits for room along the bottom, but not for ever: it has to be seen)
                val at = low ?: if (waited < 20_000L) null else ways[0].let { x -> creditPlace(w, h, x.second, x.third, gap, seen, cards, true).let { x.first to IntOffset(it[0].toInt(), it[1].toInt()) } }
                if (at == null) { up = false; waited += 500L } else { spot = at; up = true }
            }
            kotlinx.coroutines.delay(500L)
            if (up) shown += 500L
        }
        credited += makers; up = false
    }
    val a by animateFloatAsState(if (up) 1f else 0f, tween(400), label = "credit")
    val c = LocalVw.current
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }) {
        val s = spot
        if (s != null && (up || a > 0.01f)) Text(s.first, style = style, color = if (c.dark) Color(0xFFE6EAF2) else Color(0xFF2A2F36), softWrap = false,
            modifier = Modifier.offset { s.second }.graphicsLayer { alpha = a }.clip(RoundedCornerShape(6.dp))
                .background(if (c.dark) Color(0xD112151C) else Color(0xE0FFFFFF)).padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

/** The makers of what's on the map now: always the map's own, then the satellite photos' ([ownKey]: TomTom's) and the traffic's. */
internal fun carCredit(satellite: Boolean, ownKey: Boolean, here: Boolean): List<String> =
    listOfNotNull("© OpenMapTiles © OpenStreetMap", if (!satellite) null else if (ownKey) "© TomTom" else "Sentinel-2 cloudless by EOX", if (here) HereTraffic.CREDIT else null)

/** [text] small on the map, where [creditPlace] finds room. */
@Composable
private fun FloatingCredit(text: String, beside: Boolean, area: FloatArray, tap: () -> Unit, taken: () -> List<FloatArray>) {
    val c = LocalVw.current
    val gap = with(LocalDensity.current) { 10.dp.toPx() }
    var room by remember { mutableStateOf(IntSize.Zero) }
    var own by remember { mutableStateOf(IntSize.Zero) }
    var at by remember { mutableStateOf<IntOffset?>(null) }
    val now by rememberUpdatedState(taken); val seen by rememberUpdatedState(area); val besideNow by rememberUpdatedState(beside)
    LaunchedEffect(room, own) {
        if (room == IntSize.Zero || own == IntSize.Zero) return@LaunchedEffect
        val w = room.width.toFloat(); val h = room.height.toFloat(); val cw = own.width.toFloat(); val ch = own.height.toFloat()
        while (true) {
            val p = creditPlace(w, h, cw, ch, gap, seen, now(), besideNow).let { IntOffset(it[0].toInt(), it[1].toInt()) }
            if (p != at) at = p
            kotlinx.coroutines.delay(500L)
        }
    }
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }) {
        Text(text, color = if (c.dark) Color(0xFFE6EAF2) else Color(0xFF2A2F36), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            modifier = Modifier.offset { at ?: IntOffset.Zero }.alpha(if (at == null) 0f else 1f).onSizeChanged { own = it }.clip(RoundedCornerShape(6.dp))
                .clickable(onClick = tap)
                .background(if (c.dark) Color(0xD112151C) else Color(0xE0FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

private fun onScreen(taken: List<FloatArray>, w: Float, h: Float) =
    taken.filter { it[2] - it[0] > 0.01f && it[3] - it[1] > 0.01f }.map { floatArrayOf(it[0] * w, it[1] * h, it[2] * w, it[3] * h) }

private fun clearOf(cards: List<FloatArray>, x: Float, y: Float, cw: Float, ch: Float, gap: Float) =
    cards.none { x < it[2] + gap / 2 && x + cw > it[0] - gap / 2 && y < it[3] + gap / 2 && y + ch > it[1] - gap / 2 }

/** Whether the credit at [x], [y] is inside [area] and clear of everything in [taken]. */
internal fun creditClear(x: Float, y: Float, cw: Float, ch: Float, w: Float, h: Float, gap: Float, area: FloatArray, taken: List<FloatArray>): Boolean =
    x >= area[0] * w && y >= area[1] * h && x + cw <= area[2] * w && y + ch <= area[3] * h && clearOf(onScreen(taken, w, h), x, y, cw, ch, gap)

/** A place along the bottom of [area] clear of everything in [taken], as far left as it goes; null when there is none. */
internal fun creditBottom(w: Float, h: Float, cw: Float, ch: Float, gap: Float, area: FloatArray, taken: List<FloatArray>): FloatArray? {
    val l = area[0] * w + gap; val r = area[2] * w - gap - cw; val b = area[3] * h - gap - ch; val cards = onScreen(taken, w, h)
    return (listOf(l) + cards.map { it[2] + gap }.filter { it in l..r }.sorted() + listOf(r)).firstOrNull { clearOf(cards, it, b, cw, ch, gap) }?.let { floatArrayOf(it, b) }
}

/** The lowest place on a [w] x [h] screen, within [area], where [cw] x [ch] is clear of everything in [taken]; the bottom left corner when
 * there is none. */
internal fun creditPlace(w: Float, h: Float, cw: Float, ch: Float, gap: Float, area: FloatArray, taken: List<FloatArray>, beside: Boolean): FloatArray {
    val l = area[0] * w + gap; val r = area[2] * w - gap - cw; val t = area[1] * h + gap; val b = area[3] * h - gap - ch
    val cards = onScreen(taken, w, h)
    val xs = listOf(l) + (if (beside) cards.map { it[2] + gap }.filter { it in l..r }.sorted() else emptyList()) + listOf(r)
    var y = b
    while (y >= t) {
        for (x in xs) if (clearOf(cards, x, y, cw, ch, gap)) return floatArrayOf(x, y)
        y -= gap
    }
    return floatArrayOf(l, b)
}
