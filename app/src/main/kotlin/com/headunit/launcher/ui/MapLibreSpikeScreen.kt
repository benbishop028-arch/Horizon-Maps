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
import androidx.lifecycle.repeatOnLifecycle
import com.headunit.launcher.L
import com.headunit.launcher.MapLibreEngine
import com.headunit.launcher.MapLight
import com.headunit.launcher.NavEngine
import com.headunit.launcher.mapSharpness
import com.headunit.launcher.OsmStyle
import com.headunit.launcher.mapWeather
import com.headunit.launcher.tomTomKey

/** Whether the MapLibre test screen is open. In memory only, never saved (so a crash can't loop the app back into it). */
object MapLibreTest {
    var open by mutableStateOf(false)
    /** The test map's light (Automatic, Day, Dawn, Dusk or Night), kept while the app runs, like the other test switches. */
    var light by mutableStateOf(MapLight.AUTO)
    /** The MapLibre map on the main screen in Mapbox's place (now the normal map; Mapbox's stays hidden underneath for the camera). */
    var drive by mutableStateOf(true)
    /** The MapLibre map on the Android Auto screen in Mapbox's place (now the normal map there too). */
    var car by mutableStateOf(true)
    /** The car screen is open and wants the MapLibre map: the phone then says the map is on the car screen (only one MapLibre map can run at a time). */
    var carWants by mutableStateOf(false)
    /** The car screen's MapLibre map is showing, until it has fully closed. */
    var carShowing by mutableStateOf(false)
    /** How many MapLibre maps the phone is showing, until each has fully closed. */
    var phoneMaps by mutableStateOf(0)
    /** The main screen's map is open (also while it rests under the settings), and the settings' preview wants the map: one waits for the other to close. */
    var mainMaps by mutableStateOf(0)
    var previews by mutableStateOf(0)
}

/** Marks a MapLibre map shown on the phone; put before the map, so it is let go only after the map has fully closed. */
@Composable
fun PhoneMapLibreMark() {
    androidx.compose.runtime.DisposableEffect(Unit) { MapLibreTest.phoneMaps++; onDispose { MapLibreTest.phoneMaps-- } }
}

/** Everything about the map that changes with day and night, kept together so it changes together. */
private class MapLook(val style: String, val dark: Boolean, val dusk: Boolean, val dawn: Boolean, val theme: com.headunit.launcher.MapLibreEngine.MapTheme?, val light: FloatArray?)

/**
 * The MapLibre map on the main screen, in Mapbox's place: it shows the camera, your arrow, the route, the destination and the lane
 * sign the app gives the Mapbox map (which keeps working out the camera underneath, without drawing). The light follows the app's own
 * day and night, with dawn and dusk from the real sun.
 * [here]: HERE's traffic may show on it (only where the screen also has its credit, [HereCredit]).
 */
@Composable
fun MapLibreNavMap(engine: NavEngine, modifier: Modifier, pixelRatio: Float = 0f, resting: Boolean = false, here: Boolean = false) {
    // (read once: the position changes all the time and this must not redraw with it; it only places the sun and the first view)
    val start = remember { engine.fix?.pos }
    val lat = start?.lat ?: 51.5074; val lon = start?.lon ?: -0.1278
    // the light is the one the app gives the Mapbox map (Day, Dawn, Dusk or Night from Map options, or Automatic's own choice), from
    // where the sun (at night the moon) really is; with Automatic the sun's real height too. Worked out again once a minute as the sun moves
    val mode = when (engine.map.lightShown.value) { "day" -> MapLight.DAY; "dawn" -> MapLight.DAWN; "dusk" -> MapLight.DUSK; else -> MapLight.NIGHT }
    // (Settings › Light and Weather, read here so a change shows straight away)
    val prefs = engine.prefs
    val strong = com.headunit.launcher.DeviceClass.strong()
    val moon = prefs.b(com.headunit.launcher.PreferenceKeys.MOONLIT, strong)
    val moonK = prefs.i(com.headunit.launcher.PreferenceKeys.MOON_STR, 100).coerceIn(0, 200) / 100f
    val sunReal = prefs.b(com.headunit.launcher.PreferenceKeys.SUN_REAL, strong)
    val stars = prefs.b(com.headunit.launcher.PreferenceKeys.NIGHTSKY, true)
    val skyWx = prefs.b(com.headunit.launcher.PreferenceKeys.SKYWEATHER, true)
    val wxCode = if (prefs.b(com.headunit.launcher.PreferenceKeys.RAIN_EFFECTS, strong)) prefs.mapWeather(engine.weather?.code) else null
    // (the sky has clouds by the real weather, whether or not the map shows rain and dull light)
    val clouds = prefs.b(com.headunit.launcher.PreferenceKeys.SKY_CLOUDS, true)
    val skyCode = engine.weather?.code
    var light by remember { mutableStateOf<FloatArray?>(null) }
    androidx.compose.runtime.LaunchedEffect(mode, moon, moonK, sunReal, stars, skyWx, wxCode, clouds, skyCode) {
        while (true) {
            val auto = prefs.s(com.headunit.launcher.PreferenceKeys.THEME, "auto").let { it != "day" && it != "night" && it != "dusk" && it != "dawn" }
            // (Sun in its real place off: the light keeps its usual fixed direction and height)
            val base = MapLight.look(mode, moon)
            val lit = if (sunReal) MapLight.withRealLight(base, mode, auto, lat, lon, System.currentTimeMillis()) else base
            light = MapLight.withSettings(lit, mode, moon, moonK, stars, wxCode, skyWx, clouds, skyCode)
            kotlinx.coroutines.delay(60_000L)
        }
    }
    // shadows, 3D buildings, landmarks and trees (Settings › Light and 3D)
    val shadows = prefs.b(com.headunit.launcher.PreferenceKeys.SHADOWS, strong)
    val b3d = prefs.b(com.headunit.launcher.PreferenceKeys.BUILDINGS_3D, true)
    val trees = prefs.b(com.headunit.launcher.PreferenceKeys.TREES, strong)
    val marks = prefs.b(com.headunit.launcher.PreferenceKeys.LANDMARKS3D, strong)
    androidx.compose.runtime.LaunchedEffect(shadows, b3d, trees, marks) { MapLibreEngine.setShow(b3d, trees, marks); MapLibreEngine.setShadows(shadows) }
    val dark = MapLight.darkMap(mode)
    // (at dusk the map's own evening colours: a lighter, bluer ground and lighter roads, as Mapbox's dusk)
    val dusk = mode == MapLight.DUSK
    // (dawn has its own: a dusky rose, between night and day)
    val dawn = mode == MapLight.DAWN
    val online = remember(dark, dusk, dawn) { OsmStyle.json(dark, dusk, dawn) }
    // the colour theme (Settings › Map colours; Custom: its starting theme with your own colours, day or night)
    val colours = com.headunit.launcher.MapThemes.theme(prefs)
    val custom = colours == "custom"
    val themeId = if (custom) com.headunit.launcher.MapThemes.customBase(prefs) else colours
    val ownJson = if (!custom) "" else prefs.s(if (mode == MapLight.NIGHT || mode == MapLight.DUSK) com.headunit.launcher.PreferenceKeys.CUSTOM_NIGHT else com.headunit.launcher.PreferenceKeys.CUSTOM_DAY, "")
    val tint = prefs.s(com.headunit.launcher.PreferenceKeys.CAR_TINT, "#8A5AD0")
    val tintK = prefs.i(com.headunit.launcher.PreferenceKeys.CAR_TINT_STR, 40)
    val theme = remember(themeId, ownJson, tint, tintK, dark, dusk, dawn) {
        MapLibreEngine.themeFor(themeId, dark, dusk, com.headunit.launcher.CustomLook.parse(ownJson).colours, tint, tintK, dawn)
    }
    // with no signal (or in Offline mode, or with "Downloaded" chosen) the map comes from the downloaded area instead, where it covers
    // the map: checked every 10 seconds on a work thread, and the style only changes when the answer does
    val ctx = LocalContext.current
    val packMade by androidx.compose.runtime.produceState<Pair<String, String>?>(null, online) {
        var on: Boolean? = null
        try {
            while (true) {
                // (the map's middle is read here, on the main thread; the files are read on a work thread)
                val at = try { engine.map.center() } catch (e: Throwable) { null }
                val now = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try { engine.mapLibrePack(at) } catch (e: Throwable) { false }
                }
                if (now != on) {
                    on = now
                    // (MapLibre must be told it is connected before the downloaded map's style is set, or it waits for signal)
                    if (now) MapLibreEngine.packInUse(ctx, true)
                    value = if (now) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        try { com.headunit.launcher.OfflineServer.forMapLibre(ctx, online)?.let { online to it } } catch (e: Throwable) { null }
                    } else null
                    if (!now) { com.headunit.launcher.OfflineServer.mapLibreDone(); MapLibreEngine.packInUse(ctx, false) }
                }
                kotlinx.coroutines.delay(10_000L)
            }
        } finally { if (on == true) { com.headunit.launcher.OfflineServer.mapLibreDone(); MapLibreEngine.packInUse(ctx, false) } }
    }
    val packStyle = packMade?.second
    // (day turning to night, or back: until the downloaded map has its new colours the map waits, rather than half of it going first)
    val waiting = packMade != null && packMade?.first != online
    val now = MapLook(packStyle ?: online, dark, dusk, dawn, theme, light)
    val held = remember { arrayOf(now) }
    if (!waiting) held[0] = now
    val look = held[0]
    // (the user's own TomTom key, if there is one: for traffic colours and sharp satellite photos)
    val tomTomKey = engine.prefs.tomTomKey().takeIf { it.isNotEmpty() && !it.startsWith("YOUR_") }
    // (no traffic on the downloaded map: there's no signal for it, or Offline mode is on)
    // (or Horizon's own traffic, with Settings › Traffic from: asked for about once a minute while the map is on screen)
    val ownTraffic = com.headunit.launcher.HorizonTraffic.on(prefs)
    // (or HERE's, with Plus on Google Play. The layer is there whenever Plus is, so switching traffic on and off doesn't load the map again)
    val hereMap = here && com.headunit.launcher.HereTraffic.offered && com.headunit.launcher.Plus.active
    val trafficKey = (if (hereMap) com.headunit.launcher.HereTraffic.MARK else if (ownTraffic) com.headunit.launcher.HorizonTraffic.MARK else tomTomKey).takeIf { packStyle == null }
    if (ownTraffic) HorizonTrafficPoll(engine)
    val byFoot = engine.walk != null || (engine.previewing && engine.tripMode != "drive")
    if (hereMap && packStyle == null && !resting && !byFoot) HereTrafficPoll(engine)
    // satellite (Map options' Satellite, as for the Mapbox map): TomTom's photos with a TomTom key, otherwise the free Sentinel-2 ones.
    // Not on the downloaded map, which is shown when there's no signal for the photos
    val satellite = engine.prefs.b(com.headunit.launcher.PreferenceKeys.SATELLITE, false) && packStyle == null
    Box(modifier) {
        MapLibreEngine.Map(Modifier.fillMaxSize(), look.style, lat, lon, 16.0, null, look.dark, look.light, trafficKey, nav = engine.map, duskLook = look.dusk, dawnLook = look.dawn, pixelRatio = pixelRatio,
            satellite = satellite, satKey = tomTomKey,
            // (also off with Settings › Live traffic off, and while navigating with "Only show traffic on your route", where the route
            // line itself shows the slow and stopped stretches)
            hideTraffic = byFoot || !prefs.b(com.headunit.launcher.PreferenceKeys.TRAFFIC, true) ||
                (prefs.b(com.headunit.launcher.PreferenceKeys.ROUTETRAFFICONLY, false) && engine.route != null && !engine.previewing),
            buildingSee = engine.prefs.i(com.headunit.launcher.PreferenceKeys.BUILDING_SEE, 0), roofs = prefs.b(com.headunit.launcher.PreferenceKeys.ROOFS, true), theme = look.theme,
            streetNames = if (engine.map.onCar) prefs.s(com.headunit.launcher.PreferenceKeys.CAR_STREET_NAMES, "all") else "all",
            paths = prefs.b(com.headunit.launcher.PreferenceKeys.PATHS, true), trafficGreen = ownTraffic || prefs.b(com.headunit.launcher.PreferenceKeys.TRAFFIC_GREEN, false),   // (our own: no colour means not known, so moving roads are always green)
            hills = prefs.b(com.headunit.launcher.PreferenceKeys.HILLSHADE, false),
            trafficHeavy = !ownTraffic && prefs.b(com.headunit.launcher.PreferenceKeys.TRAFFIC_HEAVY, false),
            // (not on the car screen, which sets its own scale)
            sharp = if (pixelRatio > 0f) 100 else prefs.mapSharpness(), resting = resting) { }
        // the photos' credit, beside the MapLibre logo (names and the licence's own wording, so not translated)
        if (satellite) Text(
            if (tomTomKey != null) MapLibreEngine.TOMTOM_SAT_CREDIT else MapLibreEngine.FREE_SAT_CREDIT,
            color = Color.White, fontSize = 9.sp, maxLines = 2,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 118.dp, bottom = 6.dp, end = 8.dp)
                .clip(RoundedCornerShape(4.dp)).background(Color(0x99000000)).padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

/**
 * Keeps HERE's traffic fresh while the map is on the screen, and says that it is showing (for [HereCredit]). Nothing is asked for with the
 * app put away, the map covered, or traffic switched off.
 */
@Composable
private fun HereTrafficPoll(engine: NavEngine) {
    val ctx = LocalContext.current.applicationContext
    val here = com.headunit.launcher.HereTraffic
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(Unit) { here.maps.intValue++; onDispose { here.maps.intValue-- } }
    // (looked at every 15 seconds, and straight away for a new trip or when the app is back on the screen; it asks only when it is time to)
    val trip = engine.route?.pts?.lastOrNull()
    androidx.compose.runtime.LaunchedEffect(trip, owner) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            kotlinx.coroutines.delay(1500L)
            var opened = true
            while (true) {
                val f = engine.fix
                // (no position yet: looked at again in a moment, not a quarter of a minute later)
                if (f == null && engine.route == null) { kotlinx.coroutines.delay(1500L); continue }
                // (still busy with what it was asked before: again in a moment)
                if (!here.poll(ctx, engine.prefs, f?.pos, f?.heading ?: 0.0, f?.speed ?: 0.0, engine.route, opened)) { kotlinx.coroutines.delay(1500L); continue }
                opened = false
                kotlinx.coroutines.delay(15_000L)
            }
        }
    }
    // (dragged somewhere else: the traffic there, once the map has been still for a second. Not while choosing a route, in a demo drive, or with
    // only the route's own traffic showing)
    if (!engine.following && !engine.previewing && engine.simMode == 0 &&
        !(engine.route != null && engine.prefs.b(com.headunit.launcher.PreferenceKeys.ROUTETRAFFICONLY, false))) androidx.compose.runtime.LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            var last: DoubleArray? = null; var still = 0; var tries = 0
            while (true) {
                kotlinx.coroutines.delay(500L)
                val box = engine.map.visibleBox() ?: continue
                if (last?.contentEquals(box) != true) { last = box; still = 0; tries = 0; continue }
                if (++still < 2 || tries < 0) continue
                val mid = engine.map.middle() ?: continue
                // (busy: tried again for ten seconds, then left until the map moves)
                tries = if (here.look(ctx, engine.prefs, mid, engine.map.zoomNow(), box) || ++tries > 20) -1 else tries
            }
        }
    }
}

/** Keeps Horizon's own traffic fresh while this is on screen. */
@Composable
internal fun HorizonTrafficPoll(engine: NavEngine) {
    val ctx = LocalContext.current.applicationContext
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
                com.headunit.launcher.HorizonTraffic.poll(ctx, engine.fix?.pos, engine.route?.pts)
            kotlinx.coroutines.delay(20_000L)
        }
    }
}

/**
 * A full-screen test of the free MapLibre engine drawing the app's own OpenStreetMap map, beside the Mapbox one (GitHub edition):
 * just the map, with rounded building corners, trees and a few real 3D landmark models. No search, routes or guidance.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MapLibreSpikeScreen(engine: NavEngine) {
    val ctx = LocalContext.current
    val c = LocalVw.current
    // (read once, when the screen opens: the position changes all the time, and the screen must not redraw with it)
    val start = remember { engine.fix?.pos }
    val (lat, lon) = remember { MapLibreEngine.startFor(ctx, start?.lat ?: 51.5074, start?.lon ?: -0.1278) }
    // the light: the one chosen, or for Automatic the app's own day and night with dawn and dusk from the real sun; either way it comes
    // from where the sun (or at night the moon) really is over the map. Worked out again once a minute, as the sun moves (the map itself
    // only switches between its day and night colours when dusk or night starts or ends)
    val appDark = c.bg.luminance() < 0.4f
    val choice = MapLibreTest.light
    val moon = remember { engine.prefs.b(com.headunit.launcher.PreferenceKeys.MOONLIT, com.headunit.launcher.DeviceClass.strong()) }
    fun lightFor(m: String, now: Long) = MapLight.withRealLight(MapLight.look(m, moon), m, choice == MapLight.AUTO, lat, lon, now)
    var mode by remember { mutableStateOf(MapLight.resolve(choice, appDark, lat, lon, System.currentTimeMillis())) }
    var light by remember { mutableStateOf(lightFor(mode, System.currentTimeMillis())) }
    androidx.compose.runtime.LaunchedEffect(choice, appDark) {
        while (true) {
            val now = System.currentTimeMillis()
            val m = MapLight.resolve(choice, appDark, lat, lon, now)
            mode = m; light = lightFor(m, now)
            kotlinx.coroutines.delay(60_000L)
        }
    }
    val dark = MapLight.darkMap(mode)
    // (at dusk the map's own evening colours: a lighter, bluer ground and lighter roads, as Mapbox's dusk)
    val dusk = mode == MapLight.DUSK
    val dawn = mode == MapLight.DAWN
    val style = remember(dark, dusk, dawn) { OsmStyle.json(dark, dusk, dawn) }
    // (live traffic colours need the user's own TomTom key; none entered: no traffic)
    val trafficKey = remember { engine.prefs.tomTomKey().takeIf { it.isNotEmpty() && !it.startsWith("YOUR_") } }
    var status by remember { mutableStateOf("") }
    // (the trees are drawn by the map's landmark layer, gathered round wherever the map is)
    Box(Modifier.fillMaxSize().background(c.bg)) {
        MapLibreEngine.Map(Modifier.fillMaxSize(), style, lat, lon, 17.0, null, dark, light, trafficKey, duskLook = dusk, dawnLook = dawn) { status = it }
        // (tap the box to fold the details away or bring them back; folded by default, as the details cover a lot of the map)
        var showDetails by remember { mutableStateOf(false) }
        Box(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
                .clickable { showDetails = !showDetails }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            androidx.compose.foundation.layout.Column {
                // (the title, and a button that copies everything the box says, so it can be pasted into a message without a screenshot)
                var copied by remember { mutableStateOf(false) }
                androidx.compose.runtime.LaunchedEffect(copied) { if (copied) { kotlinx.coroutines.delay(2000); copied = false } }
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L.t("MapLibre map (test)") + (if (showDetails) "  ▲" else "  ▼"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        Modifier.padding(start = 12.dp).clip(RoundedCornerShape(8.dp)).background(c.accent)
                            .clickable {
                                try {
                                    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("MapLibre test", status))
                                    copied = true
                                } catch (_: Throwable) { }
                            }.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text(if (copied) L.t("Copied") else L.t("Copy data"), color = if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }
                if (showDetails) {
                    // test switches: turn a part off to see whether the map gets smoother without it (the speed line shows the numbers)
                    var b by remember { mutableStateOf(MapLibreEngine.showBuildings) }
                    var t by remember { mutableStateOf(MapLibreEngine.showTrees) }
                    var l by remember { mutableStateOf(MapLibreEngine.showLandmarks) }
                    var sh by remember { mutableStateOf(MapLibreEngine.showShadows) }
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(vertical = 6.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                        for ((label, on, flip) in listOf(
                            Triple(L.t("3D buildings"), b) { b = !b },
                            Triple(L.t("Trees"), t) { t = !t },
                            Triple(L.t("3D landmarks"), l) { l = !l },
                            Triple(L.t("Shadows"), sh) { sh = !sh },
                        )) {
                            Box(
                                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else c.bg)
                                    .clickable { flip(); MapLibreEngine.setShow(b, t, l); MapLibreEngine.setShadows(sh) }.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) { Text((if (on) "✓ " else "") + label, color = if (on && c.accent.luminance() < 0.6f) Color.White else c.text, fontSize = 12.sp) }
                        }
                    }
                    // the light: Automatic, Day, Dawn, Dusk or Night
                    // (wrapping onto a second line on a narrow phone)
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(bottom = 6.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(L.t("Map light"), color = c.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
                        for (id in MapLight.choices) {
                            val on = choice == id
                            val label = when (id) {
                                MapLight.AUTO -> L.t("Automatic"); MapLight.DAY -> L.t("Day"); MapLight.DAWN -> L.t("Dawn")
                                MapLight.DUSK -> L.t("Dusk"); else -> L.t("Night")
                            }
                            Box(
                                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else c.bg)
                                    .clickable { MapLibreTest.light = id }.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) { Text((if (on) "✓ " else "") + label, color = if (on && c.accent.luminance() < 0.6f) Color.White else c.text, fontSize = 12.sp) }
                        }
                    }
                    // the season on the trees: today's, or another to look at (until the app is closed)
                    var season by remember { mutableStateOf(com.headunit.launcher.Season.preview) }
                    androidx.compose.foundation.layout.FlowRow(Modifier.padding(bottom = 6.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(L.t("Season"), color = c.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
                        for (id in intArrayOf(com.headunit.launcher.Season.NONE) + com.headunit.launcher.Season.ALL) {
                            val on = season == id
                            val label = when (id) {
                                com.headunit.launcher.Season.CHRISTMAS -> L.t("Christmas"); com.headunit.launcher.Season.VALENTINE -> L.t("Valentine's Day"); com.headunit.launcher.Season.BLOSSOM -> L.t("Spring blossom")
                                com.headunit.launcher.Season.EASTER -> L.t("Easter"); com.headunit.launcher.Season.AUTUMN -> L.t("Autumn"); com.headunit.launcher.Season.HALLOWEEN -> L.t("Halloween"); else -> L.t("Automatic")
                            }
                            Box(
                                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else c.bg)
                                    .clickable { season = id; com.headunit.launcher.Season.preview = id; MapLibreEngine.seasonChanged() }.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) { Text((if (on) "✓ " else "") + label, color = if (on && c.accent.luminance() < 0.6f) Color.White else c.text, fontSize = 12.sp) }
                        }
                    }
                    // (what it's doing, for the problem report: shapes are the trees and landmarks drawn)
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
        ) { Text(L.t("Close"), color = if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
