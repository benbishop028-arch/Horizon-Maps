package com.headunit.launcher.ui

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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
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

/** Who made the car screen's map, in words instead of the map library's round "i", which can't be tapped there (mronion212 #918). */
@Composable
internal fun CarMapCredit(engine: NavEngine, area: FloatArray, taken: () -> List<FloatArray>) {
    val sat = engine.prefs.b(com.headunit.launcher.PreferenceKeys.SATELLITE, false)
    FloatingCredit(carCredit(sat, engine.hasKey, hereCreditUp(engine)), true, area, null, taken, top = true)
}

/** The makers of what's on the map now: always the map's own, then the satellite photos' ([ownKey]: TomTom's) and the traffic's. */
internal fun carCredit(satellite: Boolean, ownKey: Boolean, here: Boolean): String =
    listOfNotNull("© OpenMapTiles © OpenStreetMap", if (!satellite) null else if (ownKey) "© TomTom" else "Sentinel-2 cloudless by EOX", if (here) HereTraffic.CREDIT else null).joinToString(" · ")

/** [text] small on the map, where [creditPlace] finds room. [tap]: null on the car's screen, where it is only words. */
@Composable
private fun FloatingCredit(text: String, beside: Boolean, area: FloatArray, tap: (() -> Unit)?, taken: () -> List<FloatArray>, top: Boolean = false) {
    val c = LocalVw.current
    val gap = with(LocalDensity.current) { 10.dp.toPx() }
    var room by remember { mutableStateOf(IntSize.Zero) }
    var own by remember { mutableStateOf(IntSize.Zero) }
    var at by remember { mutableStateOf<IntOffset?>(null) }
    val now by rememberUpdatedState(taken); val seen by rememberUpdatedState(area); val besideNow by rememberUpdatedState(beside)
    LaunchedEffect(room, own) {
        if (room == IntSize.Zero || own == IntSize.Zero) return@LaunchedEffect
        val w = room.width.toFloat(); val h = room.height.toFloat(); val cw = own.width.toFloat(); val ch = own.height.toFloat()
        var moved = 0L
        while (true) {
            val cards = now(); val t = android.os.SystemClock.uptimeMillis()
            // (on the car's screen it has the road name to keep clear of as well, which comes and goes: it stays put for a minute while nothing covers it)
            val stay = top && t - moved < 60_000L && at?.let { creditClear(it.x.toFloat(), it.y.toFloat(), cw, ch, w, h, gap, seen, cards) } == true
            if (!stay) {
                val p = creditPlace(w, h, cw, ch, gap, seen, cards, besideNow, top).let { IntOffset(it[0].toInt(), it[1].toInt()) }
                if (p != at) at = p
                moved = t
            }
            kotlinx.coroutines.delay(500L)
        }
    }
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }) {
        Text(text, color = if (c.dark) Color(0xFFE6EAF2) else Color(0xFF2A2F36), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            modifier = Modifier.offset { at ?: IntOffset.Zero }.alpha(if (at == null) 0f else 1f).onSizeChanged { own = it }.clip(RoundedCornerShape(6.dp))
                .then(if (tap == null) Modifier else Modifier.clickable(onClick = tap))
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

/** The lowest place on a [w] x [h] screen, within [area], where [cw] x [ch] is clear of everything in [taken]; the bottom left corner when
 * there is none. [top]: with no room along the bottom, along the top before the middle of the map. */
internal fun creditPlace(w: Float, h: Float, cw: Float, ch: Float, gap: Float, area: FloatArray, taken: List<FloatArray>, beside: Boolean, top: Boolean = false): FloatArray {
    val l = area[0] * w + gap; val r = area[2] * w - gap - cw; val t = area[1] * h + gap; val b = area[3] * h - gap - ch
    val cards = onScreen(taken, w, h)
    val xs = listOf(l) + (if (beside) cards.map { it[2] + gap }.filter { it in l..r }.sorted() else emptyList()) + listOf(r)
    var y = b
    while (y >= t) {
        for (x in xs) if (clearOf(cards, x, y, cw, ch, gap)) return floatArrayOf(x, y)
        if (top && y == b) for (x in xs) if (clearOf(cards, x, t, cw, ch, gap)) return floatArrayOf(x, t)
        y -= gap
    }
    return floatArrayOf(l, b)
}
