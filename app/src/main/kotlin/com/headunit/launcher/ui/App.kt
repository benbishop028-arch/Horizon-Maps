package com.headunit.launcher.ui

import androidx.compose.ui.input.pointer.pointerInput
import com.headunit.launcher.L

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import com.headunit.launcher.MapBinding
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.arrowPercent
import com.headunit.launcher.arrowScaleOf
import com.headunit.launcher.plusModelScale
import com.headunit.launcher.usualArrowPercent
import com.headunit.launcher.mapSource
import com.headunit.launcher.mapWeather
import com.headunit.launcher.locatorSpec
import com.headunit.launcher.mapDetail
import com.headunit.launcher.setApiKey
import kotlinx.coroutines.delay

internal fun findActivity(c: android.content.Context): android.app.Activity? {
    var x: android.content.Context = c
    while (x is android.content.ContextWrapper) {
        if (x is android.app.Activity) return x
        x = x.baseContext
    }
    return null
}

/**
 * The automatic UI size, as the user-facing percent (the app's established 85% physical scale sits underneath it, so 100% here
 * is the size that suits an ordinary phone, #416). It only ever steps down, never up (a big screen doesn't need bigger buttons):
 * - a narrow screen (short side under about 390 dp: small phones, a portrait head unit) gets a little smaller, so the cards across
 *   it leave room for the map;
 * - a cramped long side (under about 820 dp: a small landscape head unit, a squarish screen) likewise, as the cards sit side by
 *   side along it.
 * In 5% steps, down to 85% at most. It used to be a fixed 100% whatever the screen, though Settings said it went by the screen.
 */
internal fun recommendedMainUiScale(widthDp: Int, heightDp: Int): Int = com.headunit.launcher.ScreenFit.phoneScalePercent(widthDp, heightDp)

/** The whole app: the map full screen with its overlays, and the settings screen on top when it is open. */
@Composable
fun App(prefs: Prefs, engine: NavEngine, map: MapBinding) { SafeArea(prefs) { TextSides {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var whatsNewVisible by remember { mutableStateOf(false) }
    var whatsNewNotes by remember { mutableStateOf("") }
    // (opened from Settings: every version, not just what came with the last update)
    var whatsNewAll by remember { mutableStateOf<List<com.headunit.launcher.ReleaseNotes.Version>>(emptyList()) }
    val installedVersion = com.headunit.launcher.BuildConfig.VERSION_NAME
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(installedVersion) {
        if (prefs.s(PreferenceKeys.WHATS_NEW_SEEN_VERSION, "") != installedVersion) {
            val notes = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.headunit.launcher.ReleaseNotes.afterUpdate(appCtx, prefs) } }
                catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { "" }
            // (nothing to say: it counts as seen, so it isn't looked up again on every start)
            if (notes.isNotBlank()) { whatsNewAll = emptyList(); whatsNewNotes = notes; whatsNewVisible = true }
            else prefs.put(PreferenceKeys.WHATS_NEW_SEEN_VERSION, installedVersion)
        }
    }
    // Settings › Horizon Nav › Version › What's new: every version's changes, this one's opened (GitHub #149)
    LaunchedEffect(WhatsNewCard.reopen) {
        if (!WhatsNewCard.reopen) return@LaunchedEffect
        WhatsNewCard.reopen = false
        whatsNewAll = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.headunit.launcher.ReleaseNotes.bundled(appCtx) }
        whatsNewNotes = ""
        whatsNewVisible = true
    }
    LaunchedEffect(Unit) { while (true) { delay(60_000); nowMs = System.currentTimeMillis() } }
    // the donate card: once, the first time the app is open a day or more after it was installed. Never while you're moving (it
    // waits until you've stopped), and not over the What's new card. (The car screen never shows it.)
    var donateVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // (never in the Google Play edition: Play doesn't allow donations through PayPal)
        if (prefs.b(PreferenceKeys.DONATE_SHOWN, false) || com.headunit.launcher.BuildConfig.STORE == "play") return@LaunchedEffect
        val installed = try { appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).firstInstallTime } catch (e: Exception) { 0L }
        if (installed <= 0L || System.currentTimeMillis() - installed < 24L * 3600_000L) return@LaunchedEffect
        delay(20_000)   // let the map settle first
        while (true) {
            if (!whatsNewVisible && (engine.fix?.speed ?: 0.0) < 2.0) { donateVisible = true; break }
            delay(15_000)
        }
    }
    // the invitation to Horizon Maps on Google Play (GitHub edition only, once anyone can join): a while after the app opens, only when you're
    // stopped with no route, never over the What's new or donate cards. "Not now" brings it back in 3 days
    var playInviteVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (com.headunit.launcher.BuildConfig.STORE == "play") return@LaunchedEffect
        val st = prefs.s(PreferenceKeys.PLAY_INVITE, "")
        if (st == "never" || (st.toLongOrNull() ?: 0L) > System.currentTimeMillis()) return@LaunchedEffect
        delay(40_000)   // let the map settle first
        if (!kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { playTestOpen() }) return@LaunchedEffect
        while (true) {
            if (!whatsNewVisible && !donateVisible && engine.route == null && !engine.previewing && (engine.fix?.speed ?: 0.0) < 2.0) { playInviteVisible = true; break }
            delay(15_000)
        }
    }
    // the head unit has switched to its night mode at least once (so it links night mode to the headlights): noted for "Headlights"
    val sysDarkRaw = rememberSystemNight(useLamps = prefs.s(PreferenceKeys.THEME, "auto") == "lights")
    // On a phone, Auto goes by sunrise and sunset ("Phone's dark mode" follows the phone's own light / dark setting). Head units
    // still follow their own night mode once it's been seen switching, with sunrise and sunset until then.
    val phoneLike = remember {
        try { appCtx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_TELEPHONY) && appCtx.resources.configuration.smallestScreenWidthDp < 600 } catch (e: Exception) { false }
    }
    val sysDark = sysDarkRaw
    LaunchedEffect(sysDark) { if (sysDark && !prefs.b(PreferenceKeys.SYSDARKSEEN, false)) prefs.put(PreferenceKeys.SYSDARKSEEN, true) }
    // (lukaszsakul, #181: with the phone's dark mode on all the time, Auto kept the map dark all day. On a phone, Auto now goes by
    // sunrise and sunset; "Phone's dark mode" is the choice for matching the phone's own light / dark setting)
    val themeNow = prefs.s(PreferenceKeys.THEME, "auto")
    val dark = if (themeNow == "phone") sysDark
    else resolveDark(if (phoneLike && themeNow == "auto") "sun" else themeNow, prefs.s(PreferenceKeys.LASTLAT, "").toDoubleOrNull(), prefs.s(PreferenceKeys.LASTLON, "").toDoubleOrNull(), nowMs,
        prefs.b(PreferenceKeys.SYSDARKSEEN, false), sysDark,
        prefs.s(PreferenceKeys.NIGHT_FROM, "19:00"), prefs.s(PreferenceKeys.DAY_FROM, "07:00"))
    val hostCtx = androidx.compose.ui.platform.LocalContext.current

    // screen brightness (per window, no permission needed) incl. dimming at night, and keeping the screen on
    val bright = prefs.i(PreferenceKeys.BRIGHT, 100)
    val dimNight = prefs.b(PreferenceKeys.DIMNIGHT, false)
    // On a phone the screen stays on only while a route is being followed, as in other navigation apps; browsing the map it
    // goes off as usual (it was kept on whenever the app was open, a big battery drain on a phone left with the app open).
    // A head unit keeps it on all the time
    val onPhone = remember { engine.onPhone() }
    // (and while flying over the route, which plays in the preview: the phone's screen timeout switched it off part way, #560)
    // (kept on while walking or cycling too; read as a yes or no, so a new walking route doesn't redraw the whole app)
    val walking by remember { androidx.compose.runtime.derivedStateOf { engine.walk != null } }
    // (Android Auto has the map, and the phone only says so: its screen goes off as usual. It stayed lit for the whole drive, one of the
    // biggest drains there is, with nothing on it to look at, #752. Opening the map on the phone keeps it on, as without a car)
    var phoneMap by remember { mutableStateOf(false) }
    val carHasTrip = com.headunit.launcher.RouteSync.carOn && !phoneMap
    val following = engine.route != null && !engine.previewing
    val keepOn = prefs.b(PreferenceKeys.KEEPON, true) && (!onPhone || (following && !carHasTrip) || engine.flyingOver || walking || prefs.b(PreferenceKeys.KEEPON_NOROUTE, false))
    // On a phone following a route the screen is asked to refresh 60 times a second, the most the map ever moves: at 120 the phone
    // did twice the work, all drive long, for the same picture (#752)
    val calmScreen = onPhone && following
    LaunchedEffect(calmScreen) {
        val win = findActivity(hostCtx)?.window ?: return@LaunchedEffect
        val lp = win.attributes; val want = if (calmScreen) 60f else 0f
        if (lp.preferredRefreshRate != want) { lp.preferredRefreshRate = want; win.attributes = lp }
    }
    // (dimmed in a tunnel too, day or night, when Settings › Screen says so: it changes twice a tunnel, not all the time)
    val dimTunnel = prefs.b(PreferenceKeys.DIMTUNNEL, false) && engine.inTunnel
    LaunchedEffect(bright, dimNight, dark, keepOn, dimTunnel) {
        val win = findActivity(hostCtx)?.window ?: return@LaunchedEffect
        val dim = (dimNight && dark) || dimTunnel
        // the slider is read like Android's own (how bright it looks), and dimmed at night is half as bright as it looks; with
        // Brightness at 100% it's half the system's level, never brighter, and left to auto-brightness when that's on (#417)
        val cr = hostCtx.contentResolver
        val sys = try { (android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) / 255f).coerceIn(0f, 1f) } catch (e: Exception) { 0.5f }
        val auto = try { android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC } catch (e: Exception) { false }
        val v = com.headunit.launcher.BrightnessPolicy.windowBrightness(bright, dim, sys, auto)
        val lp = win.attributes
        lp.screenBrightness = v
        win.attributes = lp
        if (keepOn) win.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // map look and behaviour follow the settings as soon as they change
    val style = prefs.mapSource()
    val traffic = prefs.b(PreferenceKeys.TRAFFIC, true)
    val key = prefs.s(PreferenceKeys.API_KEY, "")
    // the Classic look was retired: everyone gets the Modern map
    LaunchedEffect(Unit) { if (prefs.s(PreferenceKeys.MAP_THEME, "immersive") != "immersive") prefs.put(PreferenceKeys.MAP_THEME, "immersive") }
    LaunchedEffect(Unit) { map.setTheme("immersive") }
    // your locator: 3D arrow, 3D car or the flat arrow, in the colour you picked
    val (locStyle, locColor) = prefs.locatorSpec()
    LaunchedEffect(locStyle, locColor) { map.setLocator(locStyle, locColor) }
    val routeArrows = prefs.b(PreferenceKeys.ROUTECHEVRONS, true)
    LaunchedEffect(routeArrows) { map.setRouteArrows(routeArrows) }
    val mapFps = prefs.s(PreferenceKeys.MAP_FPS, "30").toIntOrNull() ?: 30
    LaunchedEffect(mapFps) { map.setMaxFps(mapFps) }
    // Settings > Map: how much detail, which colours, and where Mapbox's logo goes
    val mapDetail = prefs.mapDetail()
    LaunchedEffect(mapDetail) { map.setMapDetail(mapDetail) }
    val mapColours = com.headunit.launcher.MapThemes.theme(prefs)
    // (anyone who'd picked the short-lived Custom colours keeps the theme it started from)
    // Custom: the theme it starts from, with its own colours on top
    val customOn = mapColours == "custom"
    val baseColours = if (customOn) com.headunit.launcher.MapThemes.customBase(prefs) else mapColours
    LaunchedEffect(baseColours) { map.setColours(baseColours) }
    val mapFont = prefs.s(PreferenceKeys.MAP_FONT, "")
    LaunchedEffect(mapFont) { map.setFont(mapFont) }
    val customDay = prefs.s(PreferenceKeys.CUSTOM_DAY, "")
    val customNight = prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")
    val customW = prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100)
    LaunchedEffect(customOn, customDay, customNight, customW) { map.setCustom(customOn, customDay, customNight, customW) }
    val camSize = prefs.i(PreferenceKeys.CAM_SIZE, 100)
    LaunchedEffect(camSize) { map.setCameraSize(camSize) }
    val hazSize = prefs.i(PreferenceKeys.HAZ_SIZE, 100)
    LaunchedEffect(hazSize) { map.setHazardSize(hazSize) }
    val routeLimSize = prefs.i(PreferenceKeys.ROUTE_LIMIT_SIZE, 100)
    LaunchedEffect(routeLimSize) { map.setRouteLimitSize(routeLimSize) }
    val lightSize = prefs.i(PreferenceKeys.LIGHT_SIZE, 100)
    LaunchedEffect(lightSize) { map.setLightSize(lightSize) }
    val flags3d = prefs.b(PreferenceKeys.FLAGS_3D, true)
    val hills = prefs.b(PreferenceKeys.HILLSHADE, false)
    LaunchedEffect(flags3d, hills) { map.setFlags(flags3d); map.setHillShading(hills) }
    val beacons3d = prefs.b(PreferenceKeys.BEACONS_3D, true)
    LaunchedEffect(beacons3d) { map.setBeacons3d(beacons3d) }
    // Light and weather, and the "Match my car" colour
    val lightOpts = com.headunit.launcher.lightOptsFrom(prefs)
    LaunchedEffect(lightOpts.nightBright, lightOpts.dayBright, lightOpts.moon, lightOpts.moonStr, lightOpts.shadows, lightOpts.sunReal, lightOpts.overcast, lightOpts.weatherLight) {
        map.setLightOpts(lightOpts)
    }
    val wxCode = engine.weather?.code
    LaunchedEffect(wxCode) { map.setWeatherCode(wxCode) }
    val carTint = prefs.s(PreferenceKeys.CAR_TINT, "#8A5AD0")
    val carTintStr = prefs.i(PreferenceKeys.CAR_TINT_STR, 40)
    LaunchedEffect(carTint, carTintStr) { map.setCarTint(carTint, carTintStr) }
    val logoCorner = prefs.s(PreferenceKeys.MAP_LOGO, "tr")
    LaunchedEffect(logoCorner) { map.setLogoCorner(logoCorner) }
    // (off unless chosen: with it on, traffic on the roads round you vanished as soon as a route started, which looked like a bug)
    val hideTraffic = prefs.b(PreferenceKeys.ROUTETRAFFICONLY, false)
    LaunchedEffect(hideTraffic) { map.setHideOtherTraffic(hideTraffic) }
    val altColour = prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, "#C4D9E6")
    LaunchedEffect(altColour) { map.setAltColour(altColour) }
    val routeColour = prefs.s(PreferenceKeys.ROUTE_COLOUR, "")
    val routeNight = prefs.s(PreferenceKeys.ROUTE_NIGHT, "bright")
    LaunchedEffect(routeColour, routeNight) { map.setRouteColour() }
    // the old second slider (Screen & sizes > Navigation arrow size) multiplied Arrow size: it's folded into it once (also after
    // restoring an older backup), so the arrow stays the same size, and the car screen's arrow is evened back out. A size from before
    // 100% meant the bigger arrow is carried over the same way
    val oldMainArrow = prefs.i(PreferenceKeys.MAIN_ARROW_SIZE, 100).coerceIn(60, 180)
    val oldArrow = prefs.s(PreferenceKeys.ARROW_PERCENT, "")
    val arrowPct = prefs.arrowPercent() * oldMainArrow / 100
    LaunchedEffect(oldMainArrow, oldArrow) {
        if (oldMainArrow != 100) {
            prefs.put(PreferenceKeys.CAR_ARROW_SIZE, (prefs.i(PreferenceKeys.CAR_ARROW_SIZE, 100) * 100 / oldMainArrow).coerceIn(30, 180))
            // (with no size of its own chosen, it was a share of the usual size then, 180 of today's 250)
            val base = if (oldArrow.isNotBlank() || prefs.s(PreferenceKeys.ARROW_SIZE, "").isNotBlank()) prefs.usualArrowPercent() else 72
            prefs.put(PreferenceKeys.ARROW_SIZE, (base * oldMainArrow / 100).coerceIn(25, 200))
        } else if (oldArrow.isNotBlank()) prefs.put(PreferenceKeys.ARROW_SIZE, prefs.usualArrowPercent())
        if (oldArrow.isNotBlank()) prefs.put(PreferenceKeys.ARROW_PERCENT, "")
        if (oldMainArrow != 100) prefs.put(PreferenceKeys.MAIN_ARROW_SIZE, 100)
    }
    val locatorScale = arrowScaleOf(arrowPct, prefs.plusModelScale(onCar = false))
    LaunchedEffect(locatorScale) { map.setArrowScale(locatorScale) }
    val carModel = com.headunit.launcher.MapThemes.car(prefs)
    LaunchedEffect(carModel) { map.setCarModel(carModel) }
    val trafficGreen = prefs.b(PreferenceKeys.TRAFFIC_GREEN, false)
    LaunchedEffect(trafficGreen) { map.setTrafficGreen(trafficGreen) }
    val blendTraffic = prefs.b(PreferenceKeys.BLEND_TRAFFIC, true)
    LaunchedEffect(blendTraffic) { map.setBlendTraffic(blendTraffic) }
    val richLook = com.headunit.launcher.AppLook.rich
    LaunchedEffect(richLook) { map.setRichRoute(richLook) }
    val roadNamePct = prefs.i(PreferenceKeys.ROAD_NAME_SIZE, roadNameDefault(androidx.compose.ui.platform.LocalContext.current)).coerceIn(70, 200)
    LaunchedEffect(roadNamePct) { map.setRoadNameScale(roadNamePct / 100f) }
    RoadNameLook(engine)
    // petrol stations, chargers and car parks as their own icons (Settings › On the map › Places on the map, #577)
    val poiFuel = prefs.b(PreferenceKeys.POI_FUEL, true); val poiEv = prefs.b(PreferenceKeys.POI_EV, true); val poiPark = prefs.b(PreferenceKeys.POI_PARK, false)
    LaunchedEffect(poiFuel, poiEv, poiPark) { map.setPoiKinds(poiFuel, poiEv, poiPark) }
    val poiSize = prefs.s(PreferenceKeys.POI_SIZE, "normal")
    androidx.compose.runtime.LaunchedEffect(poiSize) { com.headunit.launcher.MapLibreEngine.setPoiSize(poiSize) }
    val fuelNames = prefs.s(PreferenceKeys.FUEL_BRANDS, ""); val fuelOnly = prefs.s(PreferenceKeys.FUEL_BRANDS_MODE, "first") == "only"
    androidx.compose.runtime.LaunchedEffect(fuelNames, fuelOnly, prefs.s(PreferenceKeys.FUEL_TYPE, "E10"), engine.detectedCountry) { com.headunit.launcher.MapLibreEngine.setFuelOnly(engine.fuelOnMap(fuelNames, fuelOnly)) }
    val poiShops = prefs.b(PreferenceKeys.POI_SHOPS, true); val litWindows = prefs.b(PreferenceKeys.LIT_WINDOWS, true)
    androidx.compose.runtime.LaunchedEffect(poiShops, litWindows) { com.headunit.launcher.MapLibreEngine.setExtras(poiShops, litWindows) }
    // (Horizon Plus: Plus starting or ending, loads the right map)
    val plusOn = com.headunit.launcher.Plus.active
    // (the day / night choice itself too: changing it to Day or Night while the app was already in that look left the map as it was)
    // (with "Night looks like dusk" switched, the map's light changes straight away)
    val nightDusk = prefs.b(PreferenceKeys.NIGHT_AS_DUSK, false)
    LaunchedEffect(dark, themeNow, style, traffic, key, plusOn, nightDusk) { engine.applyStyle(dark) }
    val sat = prefs.b(PreferenceKeys.SATELLITE, false)
    val b3d = prefs.b(PreferenceKeys.BUILDINGS_3D, true)
    LaunchedEffect(sat, b3d) { map.setView(sat, b3d) }
    val lampGap = prefs.s(PreferenceKeys.LAMPGAP, "40").toDoubleOrNull() ?: 40.0
    val lampsOn = prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())
    LaunchedEffect(lampsOn) { map.lampsEnabled(lampsOn) }
    LaunchedEffect(lampGap) { delay(1200); map.applyLampGap(lampGap) }
    val treesOn = prefs.b(PreferenceKeys.TREES, com.headunit.launcher.DeviceClass.strong())
    LaunchedEffect(treesOn) { map.treesEnabled(treesOn) }
    val seasonal = prefs.b(PreferenceKeys.SEASONAL, true)
    LaunchedEffect(seasonal) { com.headunit.launcher.Season.on = seasonal; com.headunit.launcher.MapLibreEngine.seasonChanged() }
    val softBuildings = prefs.b(PreferenceKeys.SOFT_BUILDINGS, com.headunit.launcher.DeviceClass.strong())
    LaunchedEffect(softBuildings) { map.softBuildingsEnabled(softBuildings) }
    // where you parked, on the map (for 2 days)
    val parkedRaw = prefs.s(PreferenceKeys.PARKED_SPOT, "")
    LaunchedEffect(parkedRaw) {
        val ps = parkedRaw.split(',')
        val la = ps.getOrNull(0)?.toDoubleOrNull(); val lo = ps.getOrNull(1)?.toDoubleOrNull(); val at = ps.getOrNull(2)?.toLongOrNull() ?: 0L
        map.setParked(if (la != null && lo != null && System.currentTimeMillis() - at < 48 * 3600_000L) com.headunit.launcher.LL(la, lo) else null)
    }
    SavedPlacesOnMap(engine, taps = true)
    // the extra 3D features (Settings > On the map)
    val xFacades = prefs.b(PreferenceKeys.FACADES, com.headunit.launcher.DeviceClass.strong()); val xLand = prefs.b(PreferenceKeys.LANDMARKS3D, com.headunit.launcher.DeviceClass.strong()); val xPaths = prefs.b(PreferenceKeys.PATHS, true)
    val xTerrain = prefs.b(PreferenceKeys.TERRAIN, false); val xFurn = prefs.b(PreferenceKeys.FURNITURE3D, com.headunit.launcher.DeviceClass.strong()); val xClear = prefs.b(PreferenceKeys.CLEARVIEW, true)
    LaunchedEffect(xFacades, xLand, xPaths, xTerrain, xFurn, xClear) { map.setExtras(xFacades, xLand, xPaths, xTerrain, true, xFurn, xClear) }
    // Mapbox's HD roads (on by itself in the UK only: elsewhere they could leave the streets missing)
    val xHd = com.headunit.launcher.hdRoadsWanted(prefs, engine.detectedCountry)
    LaunchedEffect(xHd) { map.setHdRoads(xHd) }
    // real rain and snow on the map when it's raining or snowing where you are (Weather effects)
    val wxOn = prefs.b(PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong())
    // (with the kinds switched off in Settings > Weather shown as overcast)
    val wxNow = prefs.mapWeather(engine.weather?.code)
    LaunchedEffect(wxOn, wxNow) { map.setWeather(if (wxOn) wxNow else null) }
    // the haze towards the horizon follows the weather, and the route's ribbon look
    val skyOn = prefs.b(PreferenceKeys.SKYWEATHER, true)
    LaunchedEffect(skyOn, wxNow) { map.setSky(if (skyOn) wxNow else null) }
    val ribbon = prefs.b(PreferenceKeys.RIBBON, com.headunit.launcher.DeviceClass.strong())
    LaunchedEffect(ribbon) { map.setRibbon(ribbon) }
    val signalsOn = prefs.b(PreferenceKeys.SIGNALS, true)
    LaunchedEffect(signalsOn) { map.signalsEnabled(signalsOn) }
    // light flowing along the route line while guiding (off while the route is only being previewed)
    val flowOn = prefs.b(PreferenceKeys.ROUTEFLOW, true) && engine.route != null && !engine.previewing
    LaunchedEffect(flowOn) { map.setFlow(flowOn) }
    // live rain radar layer (map options)
    val radarOn = com.headunit.launcher.Weather.radar && prefs.b(PreferenceKeys.RAIN_RADAR, false)
    LaunchedEffect(radarOn) { engine.setRadarOn(radarOn) }

    // Migrate saved manual values from the old absolute-percent scale to the new 85%-based
    // baseline once. For example, an old 85% setting becomes the new 100% setting.
    remember {
        if (!prefs.b(PreferenceKeys.UI_SCALE_BASELINE_V2, false)) {
            val oldValue = prefs.s(PreferenceKeys.UI_SCALE, "").toIntOrNull()
            if (oldValue != null) prefs.put(PreferenceKeys.UI_SCALE, ((oldValue * 100f / 85f).toInt()).coerceIn(60, 140))
            prefs.put(PreferenceKeys.UI_SCALE_BASELINE_V2, true)
        }
    }
    val configuration = LocalConfiguration.current
    val hasManualScale = prefs.s(PreferenceKeys.UI_SCALE, "").isNotBlank()
    val autoScaleEnabled = prefs.b(PreferenceKeys.UI_AUTO_SCALE, !hasManualScale)
    val autoScalePercent = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        recommendedMainUiScale(configuration.screenWidthDp, configuration.screenHeightDp)
    }
    val selectedScale = if (autoScaleEnabled) autoScalePercent else prefs.i(PreferenceKeys.UI_SCALE, autoScalePercent)
    val scale = 0.85f * selectedScale.coerceIn(60, 140) / 100f
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    // the signs on the map grow with the screen as the buttons and text do
    val uiPx = baseDensity.density * scale
    LaunchedEffect(uiPx) { map.setUiPx(uiPx) }
    val mainTextScale = prefs.i(PreferenceKeys.MAIN_TEXT_SIZE, 100).coerceIn(70, 150) / 100f
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(baseDensity.density * scale, baseDensity.fontScale * mainTextScale),
    ) {
        // (the cards follow the map's own light too: in the dim dusk and dawn light before sunset they stayed white on a dark map)
        VwTheme(dark || engine.mapLooksDark) {
            val c = LocalVw.current
            var settings by rememberSaveable { mutableStateOf(false) }
            // a destination shared from another app brings the map back
            val tick = engine.externalTick
            LaunchedEffect(tick) { if (tick > 0) settings = false }
            // Back closes the settings; on the map it sends the app to the background instead of closing it,
            // so a route in progress keeps going (and the map is ready straight away when you come back).
            BackHandler(enabled = settings) { settings = false }
            // (a remote's buttons do their jobs on the map, not in here, #828)
            androidx.compose.runtime.SideEffect { com.headunit.launcher.RemoteKeys.onMap = !settings }
            // (on a route a press by accident took the map away: it asks for a second one within 3 seconds, #867)
            val backAt = remember { longArrayOf(0L) }
            BackHandler(enabled = !settings) {
                val now = android.os.SystemClock.elapsedRealtime()
                if (engine.route != null && !engine.previewing && (backAt[0] == 0L || now - backAt[0] > 3000L)) {
                    backAt[0] = now; engine.toast(L.t("Press Back again to leave"), 3000)
                } else { backAt[0] = 0L; findActivity(hostCtx)?.moveTaskToBack(true) }
            }
            // (first whatever is open over the map, one at a time: a place's card, a list, a track, a route not started yet, #867)
            BackHandler(enabled = !settings && engine.previewing) { engine.endRoute() }
            BackHandler(enabled = !settings && engine.shownTrack != null) { engine.closeTrack() }
            BackHandler(enabled = !settings && engine.nearbyKind != null) { engine.clearNearby(back = true) }
            BackHandler(enabled = !settings && (engine.chain != null || engine.chainBusy)) { engine.closeChain(back = true) }
            BackHandler(enabled = !settings && engine.choose != null) { engine.choose = null }
            BackHandler(enabled = !settings && engine.here != null) { engine.here = null }
            // (the MapLibre test screen: Back returns to the settings; registered last so it wins)
            BackHandler(enabled = MapLibreTest.open) { MapLibreTest.open = false }

            // while the car screen is connected the phone shows a brief trip screen instead of a second map (unless asked for)
            val carOn = com.headunit.launcher.RouteSync.carOn
            LaunchedEffect(carOn) { if (!carOn) phoneMap = false }
            // the phone's engine leaves speed limit, camera and traffic lookups to the car while the phone isn't showing its map
            val mapShown = !carOn || phoneMap || settings
            androidx.compose.runtime.SideEffect { engine.showingMap = mapShown }
            Box(Modifier.fillMaxSize().background(c.bg)) {
                // first run: a short setup before the map (existing installs that are already set up skip it)
                LaunchedEffect(Unit) { if (prefs.s(PreferenceKeys.PLACE_HOME, "").isNotBlank() || prefs.s(PreferenceKeys.HABITS, "").isNotBlank()) prefs.put(PreferenceKeys.SETUP_DONE, true) }
                val setupDone = !prefs.b(PreferenceKeys.FORCESETUP, false) && (prefs.b(PreferenceKeys.SETUP_DONE, false) || prefs.s(PreferenceKeys.PLACE_HOME, "").isNotBlank() || prefs.s(PreferenceKeys.HABITS, "").isNotBlank())
                // The map stays open under the settings, resting (not drawing), so it's there at once when you come back: it used to be
                // closed and built again each time, a second or two of empty map. Only a settings page with its own live preview closes it
                // (one map can run at a time); it opens again as you leave that page.
                // (Android Auto has the MapLibre map: only one can run at a time, and two would cost the phone battery and heat, so the
                // phone says so in the map's place; the cards and buttons stay)
                val carHasMap = MapLibreTest.drive && com.headunit.launcher.MapLibreEngine.COMPILED_IN && (MapLibreTest.carWants || MapLibreTest.carShowing)
                val covered = settings && !PipUi.on && engine.pinPick == null
                val mapOpen = setupDone && (!carOn || phoneMap) && MapLibreTest.drive && com.headunit.launcher.MapLibreEngine.COMPILED_IN && !carHasMap &&
                    !(settings && MapLibreTest.open) && MapLibreTest.previews == 0
                androidx.compose.runtime.SideEffect { engine.mapCovered = covered && mapOpen }
                // (picking a spot ends with the settings it was started from, or with the map)
                LaunchedEffect(settings, mapOpen) { if (!settings || !mapOpen) engine.endPin() }
                if (mapOpen) {
                    val bleed = prefs.b(PreferenceKeys.FULLSCREEN, true)
                    androidx.compose.runtime.DisposableEffect(Unit) { MapLibreTest.mainMaps++; onDispose { MapLibreTest.mainMaps-- } }
                    PhoneMapLibreMark()
                    MapHost(map, Modifier.fillMaxSize().bleedCutout(bleed), hidden = true)
                    MapLibreNavMap(engine, Modifier.fillMaxSize().bleedCutout(bleed), resting = covered, here = true)
                }
                // (someone already sharing their reports: with Pusula Maps too? Once, over the map, parked, and only when that swap is running)
                // (in the map screen's own colours: these two are asked from outside it)
                val askLook = LocalVw.current.let { b -> remember(b) { navVw(b) } }
                if (setupDone && !settings && !carOn) androidx.compose.runtime.CompositionLocalProvider(LocalVw provides askLook) { PartnerAsk(engine, busy = engine.askShare || whatsNewVisible || donateVisible || playInviteVisible) }
                if (setupDone && !carOn) androidx.compose.runtime.CompositionLocalProvider(LocalVw provides askLook) { PlannedAsk(engine) }
                if (!setupDone) {
                    SetupScreen(prefs, engine) { settings = false }
                } else if (!settings && carOn && !phoneMap) {
                    // Android Auto is connected: the car screen has the map, so the phone shows the trip in brief
                    CarConnectedScreen(engine, onShowMap = { phoneMap = true }, onSettings = { settings = true })
                } else if (settings && MapLibreTest.open && !MapLibreTest.carShowing) {
                    PhoneMapLibreMark()
                    MapLibreSpikeScreen(engine)
                } else if (settings && !PipUi.on) {
                    // (the map under them is resting, see above, so it is not drawing underneath them)
                    // The settings rise and fade in over a moment, so opening them doesn't feel like a jump.
                    val inA = remember { androidx.compose.animation.core.Animatable(0f) }
                    LaunchedEffect(Unit) { inA.animateTo(1f, androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
                    // (touches on an empty part of the page stop here rather than reach the map underneath)
                    // (picking a favourite's new spot on the map: moved off the screen rather than closed, so they come back as they were, #867)
                    Box(Modifier.fillMaxSize().offset(x = if (engine.pinPick != null) 10_000.dp else 0.dp).pointerInput(Unit) { }.graphicsLayer { alpha = inA.value; val s = 0.97f + 0.03f * inA.value; scaleX = s; scaleY = s }) {
                        // (full screen: the settings' background runs on up behind the camera notch, their contents stay clear of it, GitHub #519)
                        Box(Modifier.fillMaxSize().bleedCutout(prefs.b(PreferenceKeys.FULLSCREEN, true)).background(navVw(c).bg))
                        SettingsScreen(prefs, engine, onClose = { settings = false })
                    }
                    if (engine.pinPick != null) PinPicker(engine, Modifier.fillMaxSize().bleedCutout(prefs.b(PreferenceKeys.FULLSCREEN, true)))
                } else {
                    // (in full screen the map reaches right up round the camera, while the cards and buttons stay clear of it, GitHub)
                    val bleed = prefs.b(PreferenceKeys.FULLSCREEN, true)
                    if (carHasMap) {
                        MapHost(map, Modifier.fillMaxSize().bleedCutout(bleed), hidden = true)
                        CarHasMapNote(Modifier.fillMaxSize().bleedCutout(bleed))
                    } else if (MapLibreTest.drive && com.headunit.launcher.MapLibreEngine.COMPILED_IN) {
                        // (the map itself is above, under everything here)
                        // (the colour wash for the chosen look, over this map too; touches pass through to the map)
                        val tint = c.mapTint
                        if (tint.alpha > 0f) Box(Modifier.fillMaxSize().bleedCutout(bleed).background(tint))
                    } else MapHost(map, Modifier.fillMaxSize().bleedCutout(bleed))
                    // at night in 3D, stars and the real moon phase in the sky above the horizon
                    if (!carHasMap && c.dark && engine.tilt3d && !sat && !engine.daylightOutside && prefs.b(PreferenceKeys.NIGHTSKY, true))
                        // (stretched up behind the camera notch with the map: it used to start under it, a hard edge across the top)
                        Box(Modifier.fillMaxSize().bleedCutout(bleed)) { NightSky(Modifier.fillMaxWidth().fillMaxHeight(0.2f)) }
                    // in a tunnel (no GPS) the map is dimmed a little, as the car's own screen would be
                    if (!carHasMap && engine.deadReckoning && !engine.deadReckoningLong && !c.dark && prefs.b(PreferenceKeys.TUNNELDIM, true)) Box(Modifier.fillMaxSize().bleedCutout(bleed).background(Color.Black.copy(alpha = 0.35f)))
                    val wxCode = prefs.mapWeather(engine.weather?.code)
                    // rain, snow or fog over the map to match the real weather where you are
                    // (the map draws rain and snow itself now; the screen overlay is kept for fog, and for when the map can't)
                    if (!carHasMap && prefs.b(PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong()) && wxCode != null && (wxCode == 45 || wxCode == 48 || !map.drawsWeather)) WeatherFx(wxCode, Modifier.fillMaxSize())
                    // (in the small picture-in-picture window, #301: just the turn and the time left over the map)
                    if (PipUi.on) PipOverlay(engine) else NavOverlays(engine, onSettings = { settings = true })
                    if (!PipUi.on && prefs.b(PreferenceKeys.PERFORMANCE_METER, false) && engine.perfLine.isNotEmpty()) Text(engine.perfLine, color = Color.White, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
                    // (with the heading switched off and no road name known, there's nothing to show)
                    // it stays up while you slow down or wait at lights (a minute below walking pace), instead of swapping back and
                    // forth with the bubble under your arrow every time you dropped under 9 mph (liamstears)
                    val fastNow = engine.cruising
                    val noRoute = engine.route == null && !engine.previewing
                    var cruiseHeld by remember { mutableStateOf(false) }
                    LaunchedEffect(fastNow, noRoute) {
                        if (fastNow) cruiseHeld = true
                        else if (!noRoute) cruiseHeld = false
                        else { kotlinx.coroutines.delay(60_000L); cruiseHeld = false }
                    }
                    // (Settings › While driving › Where the road name goes: "bottom" always uses this pill, "off" shows neither, #582)
                    val nameAt = prefs.s(PreferenceKeys.ROAD_NAME_AT, "arrow")
                    val cruiseShows = nameAt != "off" && (fastNow || (cruiseHeld && noRoute)) && engine.following && (nameAt == "bottom" || prefs.b(PreferenceKeys.CRUISE, true)) &&
                        (prefs.b(PreferenceKeys.CRUISE_HEADING, true) || engine.roadNow.isNotBlank())
                    // (above the media bar when that's showing at the bottom)
                    val mediaUp = prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.showing()
                    androidx.compose.runtime.SideEffect { val w = !engine.deadReckoning && !engine.gpsLost && cruiseShows; if (engine.cruisePillWanted != w) engine.cruisePillWanted = w }
                    // (with the portrait sheet up, the pill is the top line of the sheet instead)
                    if (!engine.deadReckoning && !engine.gpsLost && cruiseShows && !engine.portraitSheetOn && !PipUi.on) CruisePill(engine, Modifier.align(Alignment.BottomCenter).padding(bottom = if (mediaUp) maxOf(84f, engine.mediaLiftDp + 10f).dp else 18.dp)
                        // (clear of the speedometer in its bottom corner, on both sides so it stays centred; a long name is cut short, #421)
                        .padding(horizontal = if (mediaUp || engine.speedCornerDp == 0) 16.dp else (engine.speedCornerDp + 24).dp))
                    // that pill has the road name, so the one under your arrow steps aside while it's up (they overlapped)
                    val cruisePillUp = !engine.deadReckoning && !engine.gpsLost && cruiseShows
                    val arrowNameOff = nameAt != "arrow"
                    LaunchedEffect(cruisePillUp, arrowNameOff) { map.setRoadNameHidden(cruisePillUp || arrowNameOff) }
                    // coming back from the settings, the map fades up from the background instead of flashing in
                    val back = remember { androidx.compose.animation.core.Animatable(1f) }
                    LaunchedEffect(Unit) { back.animateTo(0f, androidx.compose.animation.core.tween(180)) }
                    if (back.value > 0.01f) Box(Modifier.fillMaxSize().bleedCutout(prefs.b(PreferenceKeys.FULLSCREEN, true)).graphicsLayer { alpha = back.value }.background(c.bg))
                }
                // the car has the map: the turns to come, in its place on the phone (#858)
                if (carHasMap && !settings && !PipUi.on) CarTurnList(engine)
                // a route asked for with no key and nothing downloaded: the box for one
                if (engine.askTomTomKey && !settings && !PipUi.on) TomTomKeyDialog(prefs) { engine.askTomTomKey = false }
                // no key and nothing downloaded: the roads a trip needs (asks first on mobile data, then how far it has got)
                if (!PipUi.on) RoadsDialog(engine)
                // short messages (saved, sent, no signal...) show over everything
                val curMsg = engine.message
                val lastMsg = remember { mutableStateOf(curMsg) }
                if (curMsg != null) lastMsg.value = curMsg
                // (on a route: just under the turn card where that reaches the middle of the screen, as it lay over the distance to the turn)
                val msgPlace = if (settings) Modifier.align(Alignment.BottomCenter).padding(top = 12.dp, bottom = 18.dp)
                    else Modifier.align(Alignment.TopCenter).layout { m, cons ->
                        val pl = m.measure(cons.copy(minWidth = 0, minHeight = 0))
                        val t = engine.panelAt(0)
                        val half = pl.width / 2f / cons.maxWidth.coerceAtLeast(1)
                        val under = engine.route != null && !engine.previewing && t[3] > 0f && t[3] < 0.6f && t[2] > 0.5f - half && t[0] < 0.5f + half
                        val top = if (under) (t[3] * cons.maxHeight).toInt() + 10.dp.roundToPx() else 12.dp.roundToPx()
                        layout(pl.width, pl.height + top) { pl.place(0, top) }
                    }
                androidx.compose.animation.AnimatedVisibility(
                    visible = curMsg != null && !PipUi.on,
                    modifier = msgPlace,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) + androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(240)) { if (settings) it / 2 else -it / 2 },
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)),
                ) {
                    val act = engine.msgAction
                    Row(
                        Modifier.shadow(10.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(navVw(c).surface).border(1.dp, navVw(c).line, RoundedCornerShape(50))
                            .padding(start = 22.dp, end = if (act != null) 8.dp else 22.dp, top = if (act != null) 7.dp else 11.dp, bottom = if (act != null) 7.dp else 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lastMsg.value ?: "", color = navVw(c).text, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                        // a button on the message (Undo straight after a report)
                        if (act != null) Box(
                            Modifier.padding(start = 14.dp).clip(RoundedCornerShape(50)).background(c.accent.copy(alpha = 0.16f))
                                .clickable { act.second() }.padding(horizontal = 16.dp, vertical = 7.dp),
                        ) { Text(act.first, color = c.accent, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
                    }
                }
                // one of your own cameras or speed-check zones, being added or changed
                val mc = if (settings || PipUi.on) null else engine.myCard
                if (mc != null) MyCamCard(engine, mc, navVw(c), Modifier.align(Alignment.BottomCenter).padding(8.dp))
                // a report tapped on the map: what it is and who it's from, with its buttons
                val rc = if (settings || PipUi.on) null else engine.reportCard
                // (above the trip card on a tall screen, where that card fills the bottom)
                val tallScreen = LocalConfiguration.current.screenHeightDp > LocalConfiguration.current.screenWidthDp
                // (a wide screen on a route: in the space beside the trip card, as it lay over its End button)
                val cardPlace = Modifier.align(Alignment.BottomCenter).layout { m, cons ->
                    val t = engine.panelAt(1); val w = cons.maxWidth
                    val left = t[0] < 0.5f
                    val taken = if (tallScreen || engine.route == null || engine.previewing || t[2] <= 0f || t[3] < 0.7f) 0 else ((if (left) t[2] else 1f - t[0]) * w).toInt()
                    val room = w - taken - 16.dp.roundToPx()
                    val beside = taken > 0 && room >= 340.dp.roundToPx()
                    val pl = m.measure(cons.copy(minWidth = 0, minHeight = 0, maxWidth = if (beside) room else (w - 16.dp.roundToPx()).coerceAtLeast(0)))
                    val x = if (!beside) (w - pl.width) / 2 else if (left) taken + (w - taken - pl.width) / 2 else (w - taken - pl.width) / 2
                    val under = if (tallScreen) 170.dp.roundToPx() else 18.dp.roundToPx()
                    layout(w, pl.height + under) { pl.place(x, 0) }
                }
                // roadworks or a closure tapped on the map
                val sc = if (settings || PipUi.on) null else engine.signCard
                if (sc != null) SignCard(engine, sc, navVw(c), cardPlace)
                if (rc != null) ReportCard(engine, rc, navVw(c), cardPlace)
            }
        }
    }
    // the first report: may it be shared with other drivers? (asked once)
    if (engine.askShare) ShareReportsDialog(engine)
    if (donateVisible) DonateDialog(dark) { prefs.put(PreferenceKeys.DONATE_SHOWN, true); donateVisible = false }
    if (playInviteVisible) PlayInviteDialog(dark) { how ->
        prefs.put(PreferenceKeys.PLAY_INVITE, if (how == InviteClose.LATER) (System.currentTimeMillis() + 3L * 24 * 3600_000L).toString() else "never")
        playInviteVisible = false
    }
    if (whatsNewVisible) WhatsNewDialog(dark, installedVersion, whatsNewNotes, whatsNewAll) {
        // (looked at from Settings, nothing is ticked off: a card still waiting to be shown stays waiting)
        if (whatsNewNotes.isNotBlank()) {
            prefs.put(PreferenceKeys.WHATS_NEW_SEEN_VERSION, installedVersion)
            prefs.put(PreferenceKeys.WHATS_NEW_SHOWN, com.headunit.launcher.ReleaseNotes.markShown(whatsNewNotes, prefs.s(PreferenceKeys.WHATS_NEW_SHOWN, "")))
        }
        whatsNewVisible = false
    }

} } }

/**
 * Keeps the app clear of the camera notch, and of the status and navigation bars when Full screen is off. Android 15 and newer
 * draw every app behind them (for apps targeting Android 15 and up); before, Android kept the app clear by itself. This keeps
 * it looking exactly as it did, with the gap filled black. (On older Android these gaps already come back as nothing, except the
 * notch's on Android 9 to 14 in full screen: see NotchUi.)
 */
@Composable
internal fun SafeArea(prefs: Prefs, content: @Composable () -> Unit) {
    // (the cards, buttons and screens stay clear of the camera; the map itself reaches round it in full screen: see bleedCutout)
    val full = prefs.b(PreferenceKeys.FULLSCREEN, true)
    val keep = prefs.b(PreferenceKeys.KEEP_CAMERA, true)
    val ins = if (full) notchInsets(keep) else notchInsets(keep).union(WindowInsets.systemBars)
    androidx.compose.runtime.CompositionLocalProvider(LocalKeepCamera provides keep) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).windowInsetsPadding(ins),
        ) { content() }
    }
}


/** Set by MainActivity on Android 9 to 14 while the window reaches into the camera notch's strip. */
internal object NotchUi { var reach by androidx.compose.runtime.mutableStateOf(false) }

/**
 * The camera notch's gap. Before Android 15 it only counts while the window reaches into it: otherwise Android keeps the app clear
 * by itself, and the last gap from full screen would stay (a second black strip when Full screen was switched off).
 */
@Composable
private fun notchInsets(keep: Boolean): WindowInsets {
    if (android.os.Build.VERSION.SDK_INT < 35 && !NotchUi.reach) return WindowInsets(0, 0, 0, 0)
    // switched off: a notch at the side (the phone held sideways) is used; one at the top stays clear, or it would hide the turn
    return if (keep) WindowInsets.displayCutout else WindowInsets.displayCutout.only(WindowInsetsSides.Vertical)
}

/** Settings › "Keep clear of the camera when sideways", handed down from SafeArea so the map's bleed matches it. */
private val LocalKeepCamera = androidx.compose.runtime.compositionLocalOf { true }

/**
 * Lets the map run under the camera notch in full screen: the screen's contents are kept clear of the notch, and this stretches the
 * map back out over that strip, so the camera sits on the map rather than in a black band (Samsung S24 Ultra, GitHub).
 */
@Composable
internal fun Modifier.bleedCutout(on: Boolean): Modifier {
    if (!on) return this
    val ins = notchInsets(LocalKeepCamera.current)
    val d = androidx.compose.ui.platform.LocalDensity.current
    val dir = androidx.compose.ui.platform.LocalLayoutDirection.current
    val l = ins.getLeft(d, dir); val t = ins.getTop(d); val rr = ins.getRight(d, dir); val b = ins.getBottom(d)
    if (l == 0 && t == 0 && rr == 0 && b == 0) return this
    return this.layout { m, c ->
        if (!c.hasBoundedWidth || !c.hasBoundedHeight) {
            val p = m.measure(c); layout(p.width, p.height) { p.place(0, 0) }
        } else {
            val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(c.maxWidth + l + rr, c.maxHeight + t + b))
            layout(c.maxWidth, c.maxHeight) { p.place(-l, -t) }
        }
    }
}

/** In the map's place on the phone while Android Auto shows the map (only one MapLibre map can run at a time). */
@Composable
private fun CarHasMapNote(modifier: Modifier) {
    val c = LocalVw.current
    Box(modifier.background(c.bg), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Monitor, null, tint = c.accent, modifier = Modifier.size(64.dp))
            Text(L.t("The map is on the car screen"), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
            Text(L.t("Your route and guidance carry on here, and the phone saves its battery"), color = c.sub, fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** Your saved places on the map (the phone's and the car's), with [taps] opening their place card. */
@Composable
internal fun SavedPlacesOnMap(engine: com.headunit.launcher.NavEngine, taps: Boolean) {
    val prefs = engine.prefs; val map = engine.map
    // your favourites as stars on the map (Settings > On the map; Xundey, #249): smaller and without names while navigating,
    // and a tap on one opens its place card, with Go
    // ...and Home, Work and the starred places in Your places too, with their own icons, all one size from Settings › On the map ›
    // Saved places icons (starred places in Your places never showed, so a list moved there looked lost)
    val favsOn = prefs.b(PreferenceKeys.FAVS_ON_MAP, true)
    val favsRaw = prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val customsRaw = prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
    val homeRaw = prefs.s(PreferenceKeys.PLACE_HOME, ""); val workRaw = prefs.s("place_work", "")
    val savedScale = prefs.i(PreferenceKeys.SAVED_ICON_SIZE, 100).coerceIn(50, 250) / 100f
    val favsSmall = engine.route != null && !engine.previewing
    val savedOnMap = remember(favsOn, favsRaw, customsRaw, homeRaw, workRaw) {
        if (!favsOn) emptyList() else {
            val out = ArrayList<Triple<com.headunit.launcher.Place, String, String>>()
            fun near(p: com.headunit.launcher.Place) = out.any { com.headunit.launcher.Geo.dist(it.first.pos, p.pos) < 30.0 }
            engine.places.slot("home")?.let { out += Triple(it, com.headunit.launcher.L.t("Home"), "home") }
            engine.places.slot("work")?.let { if (!near(it)) out += Triple(it, com.headunit.launcher.L.t("Work"), "work") }
            for (f in engine.places.favourites()) if (!near(f)) out += Triple(f, f.name, "fav")
            for (c in engine.places.customs()) if (c.pinned && !near(c.place)) out += Triple(c.place, c.label, "fav")
            out
        }
    }
    // (a saved place you're at, Home when you're home, is left off the map: its icon and name sat right under your arrow and the
    // road name. Worked out from your position here, but only a change in which places are that close redraws anything)
    val savedList = androidx.compose.runtime.rememberUpdatedState(savedOnMap)
    val atPlaces by remember { androidx.compose.runtime.derivedStateOf {
        val here = engine.fix?.pos
        if (here == null) emptySet() else savedList.value.indices.filter { com.headunit.launcher.Geo.dist(savedList.value[it].first.pos, here) < 100.0 }.toSet()
    } }
    val savedShown = remember(savedOnMap, atPlaces) { savedOnMap.filterIndexed { i, _ -> i !in atPlaces } }
    LaunchedEffect(savedShown, favsSmall, savedScale) {
        map.setFavourites(savedShown.map { it.first.pinPos to it.second }, favsSmall, savedShown.map { it.third }, savedScale)
    }
    val savedNow = androidx.compose.runtime.rememberUpdatedState(savedShown)
    if (taps) androidx.compose.runtime.DisposableEffect(map) {
        map.onFavTap = { i -> savedNow.value.getOrNull(i)?.let { engine.showHere(it.first) } }
        onDispose { map.onFavTap = null }
    }
}
