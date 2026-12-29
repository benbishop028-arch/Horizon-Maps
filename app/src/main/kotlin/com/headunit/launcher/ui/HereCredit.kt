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
 * HERE's End User Terms, except on the car's screen ([car]), where it is only words. [taken] gives what covers the map, as parts of the screen
 * (left, top, right, bottom); it is looked at twice a second, only while the credit is up.
 */
@Composable
internal fun HereCredit(engine: NavEngine, car: Boolean, beside: Boolean, area: FloatArray = floatArrayOf(0f, 0f, 1f, 1f), taken: () -> List<FloatArray>) {
    if (!hereCreditUp(engine)) return
    val c = LocalVw.current
    val ctx = LocalContext.current
    val gap = with(LocalDensity.current) { 10.dp.toPx() }
    var room by remember { mutableStateOf(IntSize.Zero) }
    var own by remember { mutableStateOf(IntSize.Zero) }
    var at by remember { mutableStateOf<IntOffset?>(null) }
    val now by rememberUpdatedState(taken); val seen by rememberUpdatedState(area); val besideNow by rememberUpdatedState(beside)
    LaunchedEffect(room, own) {
        if (room == IntSize.Zero || own == IntSize.Zero) return@LaunchedEffect
        while (true) {
            val p = creditPlace(room.width.toFloat(), room.height.toFloat(), own.width.toFloat(), own.height.toFloat(), gap, seen, now(), besideNow).let { IntOffset(it[0].toInt(), it[1].toInt()) }
            if (p != at) at = p
            kotlinx.coroutines.delay(500L)
        }
    }
    Box(Modifier.fillMaxSize().onSizeChanged { room = it }) {
        Text(HereTraffic.CREDIT, color = if (c.dark) Color(0xFFE6EAF2) else Color(0xFF2A2F36), fontSize = if (car) 13.sp else 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            modifier = Modifier.offset { at ?: IntOffset.Zero }.alpha(if (at == null) 0f else 1f).onSizeChanged { own = it }.clip(RoundedCornerShape(6.dp))
                .then(if (car) Modifier else Modifier.clickable { openLink(ctx, HereTraffic.TERMS) })
                .background(if (c.dark) Color(0xD112151C) else Color(0xE0FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

/** The lowest place on a [w] x [h] screen, within [area], where [cw] x [ch] is clear of everything in [taken]; the bottom left corner when there is none. */
internal fun creditPlace(w: Float, h: Float, cw: Float, ch: Float, gap: Float, area: FloatArray, taken: List<FloatArray>, beside: Boolean): FloatArray {
    val l = area[0] * w + gap; val r = area[2] * w - gap - cw; val t = area[1] * h + gap; val b = area[3] * h - gap - ch
    val cards = taken.filter { it[2] - it[0] > 0.01f && it[3] - it[1] > 0.01f }.map { floatArrayOf(it[0] * w, it[1] * h, it[2] * w, it[3] * h) }
    val xs = listOf(l) + (if (beside) cards.map { it[2] + gap }.filter { it in l..r }.sorted() else emptyList()) + listOf(r)
    var y = b
    while (y >= t) {
        for (x in xs) if (cards.none { x < it[2] + gap / 2 && x + cw > it[0] - gap / 2 && y < it[3] + gap / 2 && y + ch > it[1] - gap / 2 }) return floatArrayOf(x, y)
        y -= gap
    }
    return floatArrayOf(l, b)
}
