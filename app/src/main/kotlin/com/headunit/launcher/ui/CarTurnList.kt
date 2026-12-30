package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import kotlinx.coroutines.delay

/**
 * While Android Auto has the map, the phone lists every turn still to come (#858): read only, the next one marked. The cross
 * puts it away until another destination is chosen.
 */
@Composable
internal fun CarTurnList(engine: NavEngine) {
    if (engine.route == null || engine.previewing) return
    var closed by remember(engine.dest) { mutableStateOf(false) }
    if (closed) return
    // (worked out again about every 100 m, not at every step of the distance: a long route has hundreds of turns)
    val key by remember { derivedStateOf { engine.turn?.let { "${it.maneuver}|${it.street}|${(it.dist / 100).toInt()}" }.orEmpty() } }
    val rows = remember(key, engine.route) { engine.itinerary() }
    if (rows.isEmpty()) return
    val list = rememberLazyListState()
    // scrolled away to look further on: back to the next turn after 20 s without a touch
    LaunchedEffect(list.isScrollInProgress) { if (!list.isScrollInProgress && list.firstVisibleItemIndex > 0) { delay(20_000); list.animateScrollToItem(0) } }
    androidx.activity.compose.BackHandler { closed = true }
    Column(Modifier.fillMaxSize().background(GmGreen).pointerInput(Unit) { detectTapGestures { } }) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t("Navigating on Android Auto"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                val e = engine.eta
                if (e != null) Text(Geo.fmtDist(e.dist, engine.imperial) + L.t(" · arrive ") + e.arrive, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(50)).background(GmGreenDeep).clickable { closed = true }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, L.t("Close"), tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).background(GmGreenDeep), state = list) {
            items(rows, key = { it.index }) { row ->
                Row(Modifier.fillMaxWidth().background(if (row.index == rows.first().index) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ManeuverArrow(row.maneuver, Geo.maneuverAngle(row.maneuver), Modifier.size(34.dp), roundaboutExit = row.exit, roundaboutClockwise = engine.roundaboutClockwise,
                        exitAngle = row.exitAngle, exitNumber = row.exit, sides = row.sides)
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text(Geo.fmtDist(row.dist, engine.imperial), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(listOf(row.text, row.tag).filter { it.isNotBlank() }.joinToString(" · "), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(row.arrive, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}
