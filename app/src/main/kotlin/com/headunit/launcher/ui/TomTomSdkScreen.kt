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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.TomTomSdkEngine

/**
 * Whether the TomTom SDK test screen is open. Deliberately kept in memory only, never saved: if the SDK ever crashed the app, the
 * next start must open on the normal Mapbox map, not straight back into the crash.
 */
object TomTomSdkTest {
    var open by mutableStateOf(false)
}

/**
 * A full-screen test of TomTom's own map (Maps and Navigation SDK) beside the Mapbox one, GitHub edition. Just the map and the car's
 * position: no search, routes or guidance yet. If the SDK can't start, it goes straight back and says so.
 */
@Composable
fun TomTomSdkScreen(engine: NavEngine) {
    val ctx = LocalContext.current
    val c = LocalVw.current
    var ready by remember { mutableStateOf(false) }
    // (read once, when the screen opens: the position changes all the time, and the screen must not redraw with it)
    val start = remember { engine.fix?.pos }
    LaunchedEffect(Unit) {
        if (TomTomSdkEngine.start(ctx, engine.apiKey)) ready = true
        else { engine.toast(L.t("TomTom's map couldn't start")); TomTomSdkTest.open = false }
    }
    var mapReady by remember { mutableStateOf(false) }
    // A blank map with no error is the usual sign of a key that doesn't include TomTom's map: say so (the detail goes in the problem report)
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        val hint = L.t("TomTom's map is a separate product from its routes and search: check it's switched on for your key at developer.tomtom.com")
        kotlinx.coroutines.coroutineScope {
            launch { TomTomSdkEngine.failures().collect { TomTomSdkEngine.lastError = it; engine.toast(hint, 8000) } }
            launch { delay(15_000); if (!mapReady) { TomTomSdkEngine.lastError = "map did not draw"; engine.toast(hint, 8000) } }
        }
    }
    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (ready) TomTomSdkEngine.Map(Modifier.fillMaxSize(), start?.lat ?: 51.5074, start?.lon ?: -0.1278, onReady = { mapReady = true })
        else Text(L.t("Starting…"), color = c.sub, fontSize = 16.sp, modifier = Modifier.align(Alignment.Center))
        Box(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) { Text(L.t("TomTom SDK map (test)"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(c.accent)
                .clickable { TomTomSdkTest.open = false }.padding(horizontal = 24.dp, vertical = 15.dp),
        ) { Text(L.t("Switch back to Mapbox"), color = if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
