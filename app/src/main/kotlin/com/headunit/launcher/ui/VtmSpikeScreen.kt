package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.VtmEngine

/** Whether the VTM test screen is open. In memory only, never saved (so a crash can't loop the app back into it). */
object VtmTest {
    var open by mutableStateOf(false)
}

/**
 * A full-screen test of VTM (a free OpenGL map library) drawing the OpenStreetMap map with 3D buildings and a few real 3D landmark
 * models, beside the Mapbox map (GitHub edition). Just the map: no search, routes or guidance. It opens at the London Eye, as the
 * test landmarks are in London, Paris, Rome and Toronto.
 */
@Composable
fun VtmSpikeScreen(engine: NavEngine) {
    val c = LocalVw.current
    var tileBase by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { tileBase = VtmEngine.tileBase(); if (tileBase == null) status = VtmEngine.lastStatus }
    Box(Modifier.fillMaxSize().background(c.bg)) {
        VtmEngine.Map(Modifier.fillMaxSize(), 51.5033, -0.1197, tileBase, c.bg.luminance() < 0.4f) { status = it }
        Box(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            androidx.compose.foundation.layout.Column {
                Text(L.t("VTM map (experimental)"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                // (what it's doing, for the problem report)
                Text(if (tileBase == null) "tiles: loading" else "tiles: ready", color = c.sub, fontSize = 11.sp)
                if (status.isNotBlank()) Text(status, color = c.sub, fontSize = 11.sp)
            }
        }
        Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(8.dp)).background(c.surface).padding(8.dp)) {
            Text(L.t("Landmark models by Codriver (CC BY 4.0). Map data © OpenStreetMap contributors"), color = c.sub, fontSize = 10.sp)
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(c.accent)
                .clickable { VtmTest.open = false }.padding(horizontal = 24.dp, vertical = 15.dp),
        ) { Text(L.t("Switch back to Mapbox"), color = if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
