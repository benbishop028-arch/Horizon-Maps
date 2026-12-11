package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.headunit.launcher.ExtrusionScenery
import com.headunit.launcher.L
import com.headunit.launcher.MapLibreEngine
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OsmScenery
import com.headunit.launcher.OsmStyle

/** Whether the MapLibre test screen is open. In memory only, never saved (so a crash can't loop the app back into it). */
object MapLibreTest {
    var open by mutableStateOf(false)
}

/**
 * A full-screen test of the free MapLibre engine drawing the app's own OpenStreetMap map, beside the Mapbox one (GitHub edition):
 * just the map, with rounded building corners, trees and a few real 3D landmark models. No search, routes or guidance.
 */
@Composable
fun MapLibreSpikeScreen(engine: NavEngine) {
    val ctx = LocalContext.current
    val c = LocalVw.current
    // (read once, when the screen opens: the position changes all the time, and the screen must not redraw with it)
    val start = remember { engine.fix?.pos }
    val (lat, lon) = remember { MapLibreEngine.startFor(ctx, start?.lat ?: 51.5074, start?.lon ?: -0.1278) }
    val dark = remember { c.bg.luminance() < 0.4f }
    val style = remember { OsmStyle.json(dark) }
    var scenery by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    // the trees and landmarks round the start (fetched in the background; looked for again every few seconds until they arrive)
    LaunchedEffect(Unit) {
        repeat(30) {
            val data = withContext(Dispatchers.Default) {
                val dLat = 0.01; val dLon = dLat / Math.cos(Math.toRadians(lat))
                val areas = OsmScenery.around(ctx, lat - dLat, lon - dLon, lat + dLat, lon + dLon) { }
                if (areas.isEmpty()) null else ExtrusionScenery.build(areas, lat, lon)
            }
            if (data != null) { scenery = data; return@LaunchedEffect }
            delay(2000)
        }
    }
    Box(Modifier.fillMaxSize().background(c.bg)) {
        MapLibreEngine.Map(Modifier.fillMaxSize(), style, lat, lon, 17.0, scenery, dark) { status = it }
        // (tap the box to fold the details away or bring them back; folded by default, as the details cover a lot of the map)
        var showDetails by remember { mutableStateOf(false) }
        Box(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
                .clickable { showDetails = !showDetails }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            androidx.compose.foundation.layout.Column {
                Text(L.t("MapLibre map (test)") + (if (showDetails) "  ▲" else "  ▼"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (showDetails) {
                    // (what it's doing, for the problem report: shapes are the trees and landmarks drawn)
                    Text(if (scenery == null) "scenery: loading" else "scenery: ready", color = c.sub, fontSize = 11.sp)
                    if (status.isNotBlank()) Text(status, color = c.sub, fontSize = 11.sp)
                }
            }
        }
        Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp).fillMaxWidth(0.5f).clip(RoundedCornerShape(8.dp)).background(c.surface).padding(8.dp)) {
            Column {
                Text(L.t("Landmark models by Codriver (CC BY 4.0). Map data © OpenStreetMap contributors"), color = c.sub, fontSize = 10.sp)
                // (names and a licence only, nothing to translate)
                Text("barrelman.dev · Alex Wohlbruck (CC0)", color = c.sub, fontSize = 10.sp)
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(c.accent)
                .clickable { MapLibreTest.open = false }.padding(horizontal = 24.dp, vertical = 15.dp),
        ) { Text(L.t("Switch back to Mapbox"), color = if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
