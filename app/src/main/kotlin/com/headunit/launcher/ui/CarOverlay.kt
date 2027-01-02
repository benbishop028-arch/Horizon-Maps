package com.headunit.launcher.ui

import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Route
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.CarScalePolicy
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.carArrowScale
import com.headunit.launcher.hdRoadsWanted
import com.headunit.launcher.lightOptsFrom
import com.headunit.launcher.locatorSpec
import com.headunit.launcher.mapDetail
import com.headunit.launcher.mapSource

/**
 * The app's own screens on the Android Auto display, drawn over the car's map with the app's designs: alerts across the top, the
 * turn card (top left), hazard badges, speed and the trip card (bottom left), the route choice before setting off, and the arrival
 * summary. [scale] makes them the same size on the car screen as in the app (car screens have few pixels per inch for their size).
 * Nothing here can be tapped (Android Auto only lets its own buttons take touches), so the matching buttons are Android Auto's.
 */
/** Keep Android Auto's home/search shortcuts readable over every map colour without changing phone glass panels. */
/**
 * The Google Play edition's car screen draws only the map and driving information: Google's Android Auto review (Navigation
 * functionality, build 732) objected to other things drawn on the surface. So no fuel costs, weather, advice for the conditions,
 * fuel prices or demo button here. The GitHub edition and the phone screens keep them all.
 */
private val carDrivingOnly: Boolean get() = com.headunit.launcher.BuildConfig.STORE == "play"

private fun carQuickSurface(c: Vw): Color = c.surface.copy(alpha = maxOf(c.surface.alpha, 0.92f))
private fun carQuickTile(c: Vw): Color = c.tile.copy(alpha = maxOf(c.tile.alpha, 0.92f))
/** Home's or Work's drive time colour: green when the road is clear, orange when held up, the accent when not known. */
private fun carSlotTint(engine: NavEngine, id: String, c: Vw): Color = when (engine.slotDelay[id]) { null -> c.accent; 0 -> Good; else -> Warn }

@Composable
fun CarOverlay(engine: NavEngine, area: State<android.graphics.Rect?>, dark: State<Boolean>, scale: State<Float>, actions: CarActions, onCover: (Int) -> Unit = {},
    autoScale: State<Float>? = null, aaPx: State<Float>? = null) {
    val base = LocalDensity.current
    // the car's map follows the settings as soon as they change (on the phone or in the car's own settings)
    CarLiveSettings(engine, dark)
    // [scale] is worked out from the car screen's size (see CarSurface); the Android Auto size setting adjusts it either way.
    // [autoScale] makes 100% the size of Android Auto's own buttons and text on this screen (#681): put on top of Overall size
    val auto = autoScale?.value ?: 1f
    val userPct = engine.prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300)
    val reqPct = CarScalePolicy.requestedPercent(userPct, auto)
    val user = reqPct / 100f
    val textScale = engine.prefs.i(PreferenceKeys.CAR_TEXT_SIZE, 100).coerceIn(75, 200) / 100f
    // the signs on the car's map keep the plain setting: they have their own share of the screen (ScreenFit.carSignPx)
    val signUser = userPct / 100f
    val uiPx = base.density * scale.value * signUser
    LaunchedEffect(uiPx) { engine.map.setUiPx(uiPx) }
    LaunchedEffect(signUser) { engine.map.setCarUser(signUser.toDouble()) }
    CompositionLocalProvider(LocalDensity provides Density(base.density * scale.value * user, base.fontScale * textScale), LocalAaDpPx provides (aaPx?.value ?: 0f)) {
        // dark cards when the car says it's night, or when the map's light has gone dim (dusk) before the car switches
        // (not with "Always day" picked in the car's settings)
        VwTheme(dark.value || (engine.mapLooksDark && engine.prefs.s(PreferenceKeys.CARTHEME, "car") == "car")) {
            // the app's own palette and its see-through "glass" cards (Settings > Glass panels), as the map screen on the phone
            // has them (see ImmersiveNav): the car screen was left on the plain base colours with solid cards, so it looked
            // like a different app
            val plain = LocalVw.current
            val glass = engine.prefs.b(PreferenceKeys.GLASS, false)
            val v = remember(plain, glass) { navVw(plain).let { if (glass) glassVw(it) else it } }
            CompositionLocalProvider(LocalVw provides v) { CarScreen(engine, area.value, actions, onCover, reqPct, auto) }
        }
    }
}

/**
 * Runs [block] when any of [keys] changes after the first composition. The car's map is set up once with the settings as they
 * are when it starts (CarNavSession.startEngine), so only later changes need applying.
 */
@Composable
private fun OnChange(vararg keys: Any?, block: () -> Unit) {
    val now = keys.toList()
    // what was last applied: compared rather than counted, so a change isn't lost if an effect is cancelled before it runs
    val applied = remember { arrayOf(now) }
    LaunchedEffect(now) {
        if (applied[0] != now) {
            applied[0] = now
            try { block() } catch (e: Exception) { }
        }
    }
}

/**
 * Keeps the Android Auto map in step with the settings while it's connected, as the phone's own map is (see App.kt): the map
 * theme and detail, the locator, sizes and the 3D extras used to be read once when the car connected, so a change only showed
 * after reconnecting. The values mirror CarNavSession.startEngine, which applies them the first time.
 */
@Composable
private fun CarLiveSettings(engine: NavEngine, dark: State<Boolean>) {
    val prefs = engine.prefs
    val map = engine.map
    val (locStyle, locColor) = prefs.locatorSpec()
    OnChange(locStyle, locColor) { map.setLocator(locStyle, locColor) }
    // the route line's own settings, set from the start as well as on a change: the car's map never got them, so Chevrons, Route glow
    // and Flowing light stayed on whatever their switches said, and the other routes and saved places looked different from the phone's
    val chevrons = prefs.b(PreferenceKeys.ROUTECHEVRONS, true)
    LaunchedEffect(chevrons) { map.setRouteArrows(chevrons) }
    val glow = prefs.b(PreferenceKeys.RIBBON, com.headunit.launcher.DeviceClass.strong())
    LaunchedEffect(glow) { map.setRibbon(glow) }
    val flowOn = prefs.b(PreferenceKeys.ROUTEFLOW, true) && engine.route != null && !engine.previewing
    LaunchedEffect(flowOn) { map.setFlow(flowOn) }
    val altColour = prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, "#C4D9E6")
    LaunchedEffect(altColour) { map.setAltColour(altColour) }
    // (extras, so not in the Google Play edition, whose car screen shows only the map and driving information)
    if (com.headunit.launcher.BuildConfig.STORE != "play") {
        SavedPlacesOnMap(engine, taps = false)
        val radarOn = prefs.b(PreferenceKeys.RAIN_RADAR, false)
        LaunchedEffect(radarOn) { engine.setRadarOn(radarOn) }
    }
    val routeColour = prefs.s(PreferenceKeys.ROUTE_COLOUR, "")
    OnChange(routeColour) { map.setRouteColour() }
    val routeNight = prefs.s(PreferenceKeys.ROUTE_NIGHT, "bright")
    OnChange(routeNight) { map.setRouteColour() }
    val blendTraffic = prefs.b(PreferenceKeys.BLEND_TRAFFIC, true)
    OnChange(blendTraffic) { map.setBlendTraffic(blendTraffic) }
    val lightSize = prefs.i(PreferenceKeys.LIGHT_SIZE, 100)
    OnChange(lightSize) { map.setLightSize(lightSize) }
    val lampsOn = prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())
    val lampGap = prefs.s(PreferenceKeys.LAMPGAP, "40").toDoubleOrNull() ?: 40.0
    OnChange(lampsOn) { map.lampsEnabled(lampsOn) }
    OnChange(lampGap) { map.applyLampGap(lampGap) }
    val arrow = prefs.carArrowScale()
    OnChange(arrow) { map.setArrowScale(arrow) }
    val detail = prefs.mapDetail()
    OnChange(detail) { map.setMapDetail(detail) }
    val trafficGreen = prefs.b(PreferenceKeys.TRAFFIC_GREEN, false)
    OnChange(trafficGreen) { map.setTrafficGreen(trafficGreen) }
    val carModel = com.headunit.launcher.MapThemes.car(prefs)
    OnChange(carModel) { map.setCarModel(carModel) }
    val roadName = prefs.i(PreferenceKeys.CAR_ROAD_NAME_SIZE, 100).coerceIn(70, 200)
    OnChange(roadName) { map.setRoadNameScale(roadName / 100f) }
    RoadNameLook(engine)
    // the map theme (Custom: the theme it starts from, with its own colours on top)
    val mapCols = com.headunit.launcher.MapThemes.theme(prefs)
    val customOn = mapCols == "custom"
    val baseCols = if (customOn) com.headunit.launcher.MapThemes.customBase(prefs) else mapCols
    OnChange(baseCols) { map.setColours(baseCols) }
    val mapFont = prefs.s(PreferenceKeys.MAP_FONT, "")
    OnChange(mapFont) { map.setFont(mapFont) }
    val customDay = prefs.s(PreferenceKeys.CUSTOM_DAY, "")
    val customNight = prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")
    val customW = prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100)
    OnChange(customOn, customDay, customNight, customW) { map.setCustom(customOn, customDay, customNight, customW) }
    val richLook = com.headunit.launcher.AppLook.rich
    OnChange(richLook) { map.setRichRoute(richLook) }
    val camSize = prefs.i(PreferenceKeys.CAM_SIZE, 100)
    OnChange(camSize) { map.setCameraSize(camSize) }
    val hazSize = prefs.i(PreferenceKeys.HAZ_SIZE, 100)
    OnChange(hazSize) { map.setHazardSize(hazSize) }
    val routeLimSize = prefs.i(PreferenceKeys.ROUTE_LIMIT_SIZE, 100)
    OnChange(routeLimSize) { map.setRouteLimitSize(routeLimSize) }
    val flags3d = prefs.b(PreferenceKeys.FLAGS_3D, true)
    val hills = prefs.b(PreferenceKeys.HILLSHADE, false)
    OnChange(flags3d, hills) { map.setFlags(flags3d); map.setHillShading(hills) }
    val beacons3d = prefs.b(PreferenceKeys.BEACONS_3D, true)
    OnChange(beacons3d) { map.setBeacons3d(beacons3d) }
    val carTint = prefs.s(PreferenceKeys.CAR_TINT, "#8A5AD0")
    val carTintStr = prefs.i(PreferenceKeys.CAR_TINT_STR, 40)
    OnChange(carTint, carTintStr) { map.setCarTint(carTint, carTintStr) }
    val light = lightOptsFrom(prefs)
    OnChange(light.nightBright, light.dayBright, light.moon, light.moonStr, light.shadows, light.sunReal, light.overcast, light.weatherLight) { map.setLightOpts(light) }
    val logoCorner = prefs.s(PreferenceKeys.MAP_LOGO, "tr")
    OnChange(logoCorner) { map.setLogoCorner(logoCorner) }
    val xFacades = prefs.b(PreferenceKeys.FACADES, com.headunit.launcher.DeviceClass.strong()); val xLand = prefs.b(PreferenceKeys.LANDMARKS3D, com.headunit.launcher.DeviceClass.strong()); val xPaths = prefs.b(PreferenceKeys.PATHS, true)
    val xTerrain = prefs.b(PreferenceKeys.TERRAIN, false); val xFurn = prefs.b(PreferenceKeys.FURNITURE3D, com.headunit.launcher.DeviceClass.strong()); val xClear = prefs.b(PreferenceKeys.CLEARVIEW, true)
    // (tap-to-select stays off on the car, as when the map is made)
    OnChange(xFacades, xLand, xPaths, xTerrain, xFurn, xClear) { map.setExtras(xFacades, xLand, xPaths, xTerrain, false, xFurn, xClear) }
    val xHd = hdRoadsWanted(prefs, prefs.s(PreferenceKeys.COUNTRYDETECTED, ""))
    OnChange(xHd) { map.setHdRoads(xHd) }
    val b3d = prefs.b(PreferenceKeys.BUILDINGS_3D, true)
    // satellite as set on the phone (the car's map always stayed on the drawn map, so with Android Auto it looked as though
    // satellite didn't work)
    val satOn = prefs.b(PreferenceKeys.SATELLITE, false)
    OnChange(b3d, satOn) { map.setView(satOn, b3d) }
    val treesOn = prefs.b(PreferenceKeys.TREES, com.headunit.launcher.DeviceClass.strong())
    OnChange(treesOn) { map.treesEnabled(treesOn) }
    val seasonal = prefs.b(PreferenceKeys.SEASONAL, true)
    OnChange(seasonal) { com.headunit.launcher.Season.on = seasonal }
    val signalsOn = prefs.b(PreferenceKeys.SIGNALS, true)
    OnChange(signalsOn) { map.signalsEnabled(signalsOn) }
    // (petrol stations, chargers and car parks as their own icons, set from the start as well as on a change, #577)
    val poiFuel = prefs.b(PreferenceKeys.POI_FUEL, true); val poiEv = prefs.b(PreferenceKeys.POI_EV, true); val poiPark = prefs.b(PreferenceKeys.POI_PARK, false)
    androidx.compose.runtime.LaunchedEffect(poiFuel, poiEv, poiPark) { map.setPoiKinds(poiFuel, poiEv, poiPark) }
    val poiSize = prefs.s(PreferenceKeys.CAR_POI_SIZE, prefs.s(PreferenceKeys.POI_SIZE, "normal"))
    androidx.compose.runtime.LaunchedEffect(poiSize) { com.headunit.launcher.MapLibreEngine.setPoiSize(poiSize) }
    val fuelNames = prefs.s(PreferenceKeys.FUEL_BRANDS, ""); val fuelOnly = prefs.s(PreferenceKeys.FUEL_BRANDS_MODE, "first") == "only"
    androidx.compose.runtime.LaunchedEffect(fuelNames, fuelOnly, prefs.s(PreferenceKeys.FUEL_TYPE, "E10"), engine.detectedCountry) { com.headunit.launcher.MapLibreEngine.setFuelOnly(engine.fuelOnMap(fuelNames, fuelOnly)) }
    val poiShops = prefs.b(PreferenceKeys.POI_SHOPS, true); val litWindows = prefs.b(PreferenceKeys.LIT_WINDOWS, true)
    androidx.compose.runtime.LaunchedEffect(poiShops, litWindows) { com.headunit.launcher.MapLibreEngine.setExtras(poiShops, litWindows) }
    // the map source, traffic and key are read when the style is applied: apply it again in the car's current day / night
    val style = prefs.mapSource()
    val traffic = prefs.b(PreferenceKeys.TRAFFIC, true)
    val key = prefs.s(PreferenceKeys.API_KEY, "")
    val plusOn = com.headunit.launcher.Plus.active
    OnChange(style, traffic, key, plusOn) { engine.applyStyle(dark.value) }
}

/** What taps on the app's cards do that needs Android Auto's own screens (search, the places list). */
interface CarActions {
    /** The search bar: opens the app's search card over the map (see CarSearch). */
    fun search()
    /** The microphone button: the search card, listening straight away (tapped again, it stops). */
    fun voiceSearch() = search()
    /** The search card's own bar: Android Auto's search screen, which has the car's keyboard. */
    fun typeSearch() = search()
    fun closeSearch() {}
    /** The stops card (see CarStops), and the search card opened from it to add one. */
    fun stops() {}
    fun addStopSearch() {}
    /** The settings card (see CarSettingsCard): closing it, the day / night choice changing, and the other routes' screen. */
    fun closeSettings() {}
    fun themeChanged() {}
    fun otherRoutes() {}
    /** The trip card's report button: in the Google Play edition, Android Auto's own "Report here" screen. */
    fun report() {}
    fun places()
    fun nearby(kind: String)
    fun settings()
}

/**
 * Taps on the car screen: Android Auto passes a tap's position (on newer cars), and it's matched against where the app's cards and
 * buttons are drawn, so the search bar, chips, route cards and Start work by touch as in the app.
 */
object CarTaps {
    const val ASK_CARD = "askcard"
    private val regions = java.util.LinkedHashMap<String, Pair<androidx.compose.ui.geometry.Rect, () -> Unit>>()
    fun set(id: String, r: androidx.compose.ui.geometry.Rect, a: () -> Unit) { synchronized(regions) { regions.remove(id); regions[id] = r to a } }
    fun remove(id: String) { synchronized(regions) { regions.remove(id) } }
    /** Runs what's under (x, y); true when something was there. */
    fun hit(x: Float, y: Float): Boolean {
        val at = androidx.compose.ui.geometry.Offset(x, y)
        // (the sharing question lies over the other cards, which may have been placed after it: its answers first, then its card, which
        // keeps a tap on its words from pressing End underneath)
        val a = synchronized(regions) { regions.entries.toList().asReversed().filter { it.value.first.contains(at) }
            .let { all -> (all.firstOrNull { it.key.startsWith("ask-") } ?: all.firstOrNull { it.key == ASK_CARD } ?: all.firstOrNull())?.value?.second } } ?: return false
        a(); return true
    }
}

/**
 * When Android Auto's own buttons were last brought up on the car screen: a touch on the map, or its buttons being laid out
 * again. They fold away by themselves about ten seconds later. Android Auto doesn't always say when they do (the Desktop Head
 * Unit keeps reporting the same visible area with them folded away), so what has to keep out of their way goes by this.
 */
object CarButtons {
    var shownAt by androidx.compose.runtime.mutableLongStateOf(0L)
        private set
    fun poke() { shownAt = android.os.SystemClock.uptimeMillis(); upAt = shownAt }
    /** The last time the buttons came up, by a touch or by themselves (Android Auto then takes a part of the map away, #757). */
    var upAt by androidx.compose.runtime.mutableLongStateOf(0L)
        private set
    fun cameUp() { upAt = android.os.SystemClock.uptimeMillis() }
    /** Android Auto's row holds a button that doesn't fade (Report, #768): the row's room is then never given up. */
    var stays by androidx.compose.runtime.mutableStateOf(false)
    /** The right edge of the part of the screen that stays free with every one of Android Auto's buttons up, in pixels (0: not known). */
    var stableRight by androidx.compose.runtime.mutableIntStateOf(0)
    /** Split screen: the right edge of the app's part of the screen, in pixels, as far as it's known ([com.headunit.launcher.ScreenFit.tileEdge]; 0: not in split screen). */
    var tileEdge by androidx.compose.runtime.mutableFloatStateOf(0f)
    /**
     * With the cards on the right, on a car screen worked by touch: Android Auto's row along the top is cut to one button and the app draws the
     * others itself down the left ([SideButtons]), so the cards needn't start under that row. Android Auto has no say in where its
     * buttons go. [side] is the car screen asking for it, [single] that the row up now does have just the one.
     */
    var side by androidx.compose.runtime.mutableStateOf(false)
    var single by androidx.compose.runtime.mutableStateOf(false)
    /** The app draws the Report button that stays, so Android Auto's own fades with the others (#886, #916). */
    var ownReport by androidx.compose.runtime.mutableStateOf(false)
    /** About how wide Android Auto's row is when its buttons have words on them, in its dp (0: pictures only, which fit beside the cards). */
    var rowDp by androidx.compose.runtime.mutableFloatStateOf(0f)
}

/** Example figures for the car's trip card, drawn in Settings › Android Auto: null on the car screen itself. */
internal val LocalTripDemo = androidx.compose.runtime.compositionLocalOf<com.headunit.launcher.EtaInfo?> { null }

/** The car's own trip card with example figures, for the settings' picture of the car screen. */
@Composable
internal fun CarTripExample(engine: NavEngine, eta: com.headunit.launcher.EtaInfo, fill: Boolean, oneLine: Boolean, buttonsShown: Boolean, bar: Boolean,
    screenW: Dp, minW: Dp) {
    val none = remember { object : CarActions { override fun search() {}; override fun places() {}; override fun nearby(kind: String) {}; override fun settings() {} } }
    CompositionLocalProvider(LocalTripDemo provides eta, LocalCarWidth provides screenW) { TripCard(engine, none, fill = fill, oneLine = oneLine, buttonsShown = buttonsShown, bar = bar, minW = minW) }
}

/** Car screen card [i]'s place is forgotten when it goes, so the road name and the route labels don't keep clear of nothing. */
@Composable
private fun CoverGone(engine: NavEngine, i: Int) = androidx.compose.runtime.DisposableEffect(i) { onDispose { engine.setCover(i, 0f, 0f, 0f, 0f) } }

/** Makes this card or button react to taps on the car screen. */
@Composable
internal fun Modifier.carTap(id: String, action: () -> Unit): Modifier {
    // (the trip card drawn as an example in the settings takes no taps, and must not register any over the real ones)
    if (LocalTripDemo.current != null) return this
    val act = androidx.compose.runtime.rememberUpdatedState(action)
    androidx.compose.runtime.DisposableEffect(id) { onDispose { CarTaps.remove(id) } }
    return this.then(Modifier.onGloballyPositioned { CarTaps.set(id, it.boundsInRoot()) { act.value() } })
}

/**
 * Overall size (Settings > Android Auto) used to make the app think the car screen was smaller: everything is laid out in the
 * enlarged units, so past about 150% a roomy screen fell into the cramped small-screen layouts (cards squashed, labels dropped,
 * the speedometer smaller) and the room kept for Android Auto's own buttons grew with it (magnazan, #234).
 * So the layout is now picked from the screen's size at 100%, and the size is held at the most that layout still fits; the
 * cards then lay themselves out as before, in the larger units. (Making things smaller than 100% is never held back.)
 */
@Composable
private fun CarScreen(engine: NavEngine, a: android.graphics.Rect?, actions: CarActions, onCover: (Int) -> Unit, reqPct: Int, auto: Float) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // (the same size CarOverlay drew at, automatic size included, or the correction below comes out wrong, #397, #418)
        val scale = CarScalePolicy.resolve(reqPct, maxWidth.value, maxHeight.value)
        val user = scale.requested
        val eff = scale.effective
        // (kept as an Overall size setting, without the automatic size: Settings' "up to …% fits" and its size choices)
        val most = CarScalePolicy.userMaximum(scale.maximumPercent, auto)
        androidx.compose.runtime.SideEffect { if (engine.prefs.i(PreferenceKeys.CARSCALE_MAX, 0) != most) engine.prefs.put(PreferenceKeys.CARSCALE_MAX, most) }
        val d = LocalDensity.current
        // CarOverlay has already drawn everything at the requested size: here it's brought to the size the screen fits (the same
        // when there's room). Multiplying by it again, as for a day after #397, applied Overall size twice (130% came out as 169%,
        // 70% as 49%), and made the cards far too big on cars where it had been raised (#418)
        CompositionLocalProvider(LocalDensity provides Density(d.density * eff / user, d.fontScale)) {
            CarScreenBody(engine, a, actions, onCover, eff)
        }
    }
}

/** Car screen pixels per Android Auto dp (0: not known), for sizing things like Android Auto's own buttons ([aaSize], #681). */
internal val LocalAaDpPx = androidx.compose.runtime.compositionLocalOf { 0f }

/** [aaDp] of Android Auto's dp in the units the cards are drawn in, never smaller than [fallback] (the size before #681). */
@Composable
internal fun aaSize(aaDp: Float, fallback: Dp): Dp {
    val px = LocalAaDpPx.current
    if (px <= 0f) return fallback
    return maxOf(with(LocalDensity.current) { (aaDp * px).toDp() }, fallback)
}

/** The car screen's width, in the units the cards are laid out in (so a card's minimum width can't be wider than the room). */
private val LocalCarWidth = androidx.compose.runtime.compositionLocalOf { 1000.dp }

@Composable
private fun CarScreenBody(engine: NavEngine, a: android.graphics.Rect?, actions: CarActions, onCover: (Int) -> Unit, sizeScale: Float) {
    BoxWithConstraints(Modifier.fillMaxSize()) { CompositionLocalProvider(LocalCarWidth provides maxWidth) {
        val dens = LocalDensity.current
        // making room (ScreenFit.needsRoom): when the cards on the left cover too much of the map, they're drawn a size smaller and
        // the optional cards (services, car parks, advice) are left off. Given back only when there's clearly room, so it can't go
        // back and forth as they shrink
        val cardSize0 = engine.prefs.i(PreferenceKeys.CAR_CARD_SIZE, 100).coerceIn(70, 150)
        // (the trip card's own size, #662: the same as Card size until it's set)
        val tripSize0 = engine.prefs.i(PreferenceKeys.CAR_TRIP_SIZE, cardSize0).coerceIn(70, 150)
        var tight by remember(maxWidth.value.toInt(), maxHeight.value.toInt(), cardSize0, tripSize0, sizeScale) { mutableStateOf(false) }
        // the turn card and the trip card taller together than the screen (big sizes on a short screen): both a little smaller, so they
        // don't run into each other (#662). Given back a few seconds after there's room again (#769)
        var squeeze by remember(maxWidth.value.toInt(), maxHeight.value.toInt(), cardSize0, tripSize0, sizeScale) { mutableStateOf(1f) }
        androidx.compose.runtime.SideEffect { if (engine.carTight != tight) engine.carTight = tight }
        // (left-hand drive: Android Auto's buttons, up for a few seconds after a touch, take the top of the cards' own side meanwhile)
        var squeezeUp by remember(maxWidth.value.toInt(), maxHeight.value.toInt(), cardSize0, tripSize0, sizeScale) { mutableStateOf(1f) }
        val room0 = squeeze * squeezeUp * (if (tight) com.headunit.launcher.ScreenFit.TIGHT_SCALE else 1f)
        val cardScale0 = cardSize0 / 100f * room0
        val buttonScale = engine.prefs.i(PreferenceKeys.CAR_BUTTON_SIZE, 100).coerceIn(50, 150) / 100f
        val requestedSpeedScale = engine.prefs.i(PreferenceKeys.CAR_SPEED_SIZE, 100).coerceIn(40, 180) / 100f
        // Conservative auto-fit for the compact layout; the edge-positioned layout applies a second fit to its exact bounds.
        val speedScale0 = requestedSpeedScale * minOf(1f, (maxWidth.value / 220f).coerceAtLeast(0.25f), (maxHeight.value / 150f).coerceAtLeast(0.25f))
        val hPx = with(dens) { maxHeight.toPx() }
        val wPx = with(dens) { maxWidth.toPx() }
        // tall screens (portrait car displays, or Android Auto's split layouts) get their own layout: cards across the full width,
        // the turn card under Android Auto's buttons, and everything else stacked at the bottom
        // (also any screen too narrow for cards beside each other, so square and small screens get the stacked layout too)
        // Switch to a stacked layout when either the aspect ratio or the actual usable width makes a side-by-side
        // arrangement cramped. Keep this threshold lower than before so medium-width landscape screens retain the map.
        // Infer constrained/split-screen surfaces from the actual available Compose area rather than device model.
        // Android Auto reports its usable surface here, so a split-screen map naturally trips these thresholds.
        // the screen's size at 100% (or as made smaller): which layout to use is picked from this, not from the enlarged units, so a
        // bigger Overall size makes everything bigger in the same layout instead of switching to the cramped small-screen one (#242)
        val layoutW = maxWidth * sizeScale.coerceAtLeast(1f)
        val layoutH = maxHeight * sizeScale.coerceAtLeast(1f)
        // Include shorter usable areas common in split-screen Android Auto and ultra-wide dashboards.
        // Use the available content bounds, not physical display dimensions, so insets are respected.
        // the layout for the space Android Auto actually leaves (the same car gets the roomy layout full-screen and a small one in
        // a split-screen tile): "short" keeps the essentials and one row of shortcuts; "tile" (split screen) only the turn, a
        // one-line trip strip and the speed. Text stays its normal size: the layout gets simpler instead of smaller. Picked in
        // ScreenFit, where it's checked against real car screens
        // (a round screen, #763: the free part is smaller than the screen there without being a split screen)
        val round = com.headunit.launcher.ScreenFit.round(wPx.toInt(), hPx.toInt(), engine.prefs.s(PreferenceKeys.CAR_ROUND, "auto"))
        val lay = com.headunit.launcher.ScreenFit.carLayout(layoutW.value, layoutH.value, maxWidth.value, maxHeight.value)
        // Android Auto's split screen: the surface stays full size and only the tile's part of it is visible
        val splitView = a != null && !round && a.width() < wPx * 0.75f
        val upTile = splitView && com.headunit.launcher.ScreenFit.uprightTile(a!!.width().toFloat(), hPx)
        val portrait = lay.portrait || upTile
        // a tall car screen with room to spare: one column of full-size cards down the left, all the same width, and the speed in the other
        // corner. (It had the small screens' cards pulled out across the whole width)
        val tall = portrait && !lay.small && layoutW >= 560.dp && !(a != null && !round && a.width() < with(dens) { maxWidth.toPx() } * 0.75f)
        val compact = lay.compact && !tall
        // (on a big one the cards grow with it, words and all, instead of only getting wider)
        val tallK = if (tall) (maxWidth.value * sizeScale.coerceAtLeast(1f) / 760f).coerceIn(1f, 1.25f) else 1f
        val cardScale = cardScale0 * tallK
        val tripScale = tripSize0 / 100f * room0 * tallK
        val tile = lay.tile
        val short = lay.short
        val small = lay.small
        // A short car screen is laid out as the app on a phone held sideways: the trip card bottom left with the route bar (the
        // figures stay on one line under it, without their labels: those were too much on a small screen) and the speed bottom
        // right. Only a tile or split screen, with no room, keeps the bare strip with the speed beside it
        val slim = tile || (short && splitView)
        // Settings > Android Auto > Card positions: the trip card under the cards on the left ("auto"), in the middle or on the right
        // of the bottom; the speedometer bottom right ("auto") or bottom left (it moves left by itself when the trip card takes the right)
        val carTripAt = engine.prefs.s(PreferenceKeys.CAR_TRIP_POS, "auto")
        // (where it goes is worked out below, once it's known whether the turn card is showing)
        val carSpeedSide = engine.prefs.s(PreferenceKeys.CAR_SPEED_SIDE, "auto").let { if (!engine.layoutMirrored || (portrait && !tall)) it else when (it) { "left" -> "right"; "right" -> "left"; else -> it } }
        // ("corner" was a separate choice for a few builds: it's what "top" does now)
        val carSpeedPos = engine.prefs.s(PreferenceKeys.SPEED_POS_CAR, "bottom").let { if (it == "corner") "top" else it }
        val speedScale = speedScale0 * tallK * (if (tile) 0.7f else if (short) 0.85f else 1f)
        val insL = with(dens) { (a?.left ?: 0).toDp() }
        // (whether Android Auto's own buttons are up: they fold away about ten seconds after they came, on a car screen worked by touch)
        var stripTimed by remember { mutableStateOf(true) }
        LaunchedEffect(CarButtons.upAt) { stripTimed = true; kotlinx.coroutines.delay(12_500L); stripTimed = false }
        // (a button that doesn't fade keeps its row: the cards and the speed never move up into it. What's at the bottom still takes the
        // room of the zoom buttons there, which do fade: that goes by [stripTimed])
        val stripShown = stripTimed || CarButtons.stays
        val aaTouch = engine.prefs.b(PreferenceKeys.CAR_TAPS_SEEN, false)
        // (on a tall screen the cards take the room of the buttons once those have hidden, the whole screen being the map's)
        val folded = portrait && aaTouch && !stripShown && a != null && a.height() > hPx * 0.75f
        val insT = with(dens) { com.headunit.launcher.ScreenFit.cardsTop((a?.top ?: 0).toFloat(), LocalAaDpPx.current, !(folded || (engine.layoutMirrored && tall && CarButtons.side && CarButtons.single && a != null && a.height() > hPx * 0.75f))).toDp() }
        val insR = with(dens) { (wPx - (a?.right ?: wPx.toInt())).coerceAtLeast(0f).toDp() }
        val insB = with(dens) { (hPx - (a?.bottom ?: hPx.toInt())).coerceAtLeast(0f).toDp() }
        // the space round the edge: from 8 on a small screen to 24 on a wide one, smoothly (it used to jump at set widths, and those
        // jumps were among the limits that held the Overall size back)
        val edge = if (portrait && layoutW >= 600.dp) 10.dp else (8f + 16f * ((layoutW.value - 600f) / 450f).coerceIn(0f, 1f)).dp
        // Left-hand drive: the cards on the right and the speed on the left, as in the app, with your arrow between them on the driver's side.
        // Android Auto's own buttons stay on the right, so the cards keep below and beside them while they're up and take their room once
        // they have hidden. (Not on a narrow upright screen, where the cards are as wide as the screen)
        val mir = engine.layoutMirrored && (!portrait || tall)
        val stripUp = !(aaTouch && !stripShown)
        val foldedLow = portrait && aaTouch && !stripTimed && a != null && a.height() > hPx * 0.75f
        val sideWanted = mir && aaTouch && !round && !tile && engine.prefs.b(PreferenceKeys.CAR_MAPUI, true)
        LaunchedEffect(sideWanted) { CarButtons.side = sideWanted }
        val sideRow = sideWanted && CarButtons.single
        // (Report in the app's own orange once Android Auto's buttons have faded, joebGer19 #916; under the speed when that's top right, TheHairforce #886)
        val ownReport = com.headunit.launcher.ScreenFit.ownReport(engine.prefs.b(PreferenceKeys.CAR_REPORT_KEEP, true), aaTouch, portrait, mir, round)
        LaunchedEffect(ownReport) { CarButtons.ownReport = ownReport }
        val aaBtn = com.headunit.launcher.ScreenFit.AA_BUTTONS * LocalAaDpPx.current
        val mirLeft by androidx.compose.animation.core.animateDpAsState(if (!mir) 0.dp else with(dens) {
            val r = if (a == null) 0f else com.headunit.launcher.ScreenFit.speedRight(wPx, a.right.toFloat(), a.top.toFloat(), CarButtons.stableRight.toFloat(), LocalAaDpPx.current, stripUp, CarButtons.tileEdge)
            (if (stripUp) maxOf(r, aaBtn) else r).toDp() } + edge, tween(300), label = "carMirror")
        fun al(p: Alignment): Alignment = if (!mir) p else when (p) {
            Alignment.TopStart -> Alignment.TopEnd; Alignment.TopEnd -> Alignment.TopStart; Alignment.BottomStart -> Alignment.BottomEnd; Alignment.BottomEnd -> Alignment.BottomStart; else -> p
        }
        fun Modifier.pads(start: Dp = 0.dp, top: Dp = 0.dp, end: Dp = 0.dp, bottom: Dp = 0.dp): Modifier =
            if (mir) padding(start = end, top = top, end = start, bottom = bottom) else padding(start = start, top = top, end = end, bottom = bottom)
        // ("left" is the cards' side, "right" the other one)
        val left = if (mir) mirLeft else insL + edge
        val farIns = if (mir) insL else insR
        // (Android Auto's own buttons don't grow with Overall size, so the room kept for them is taken back out of it)
        val aaUnit = 1f / sizeScale.coerceAtLeast(1f)
        val controlsGap = when {
            portrait -> 64.dp
            maxWidth * sizeScale < 900.dp -> 68.dp
            maxWidth * sizeScale < 1250.dp -> 80.dp
            else -> 92.dp
        } * aaUnit
        // (a narrow split screen with the buttons already taken out of its free part: the turn card is under their row, so it needn't be
        // narrower for them as well, and what's at the bottom only once)
        // (the column on the right is out of it too while the buttons are up. Later on only the row may be, for a Report button that stays:
        // the cards then went past the edge, under the other app)
        val tileEnd = CarButtons.tileEdge
        val seenWider = a != null && tileEnd > a.right + aaBtn * 0.5f
        val outAlready = upTile && a!!.top >= aaBtn * 0.8f && (seenWider || stripTimed)
        val tileR = if (!outAlready) insR else if (seenWider) with(dens) { (wPx - tileEnd).coerceAtLeast(0f).toDp() } else (insR - with(dens) { aaBtn.toDp() }).coerceAtLeast(0.dp)
        val rightTop = if (mir) insL + edge else if (portrait) tileR + edge else insR + controlsGap
        // Android Auto's zoom and re-centre buttons, bottom right; reserve less space on smaller displays.
        val rightBottomTo = if (mir) insL + edge else if (upTile && (small || outAlready)) (if (small) tileR else insR) + edge else if (foldedLow) with(dens) { com.headunit.launcher.ScreenFit.speedRight(wPx, a!!.right.toFloat(), a.top.toFloat(), CarButtons.stableRight.toFloat(), LocalAaDpPx.current, false, CarButtons.tileEdge).toDp() } + edge
            else insR + if (portrait) 64.dp * aaUnit else controlsGap
        val rightBottom by androidx.compose.animation.core.animateDpAsState(rightBottomTo, tween(300), label = "carRight")
        val bottom = insB + edge
        val previewing = engine.previewing
        val guiding = engine.route != null && !previewing
        val arriving = engine.arrival != null
        // the search card (also while navigating, from the trip card's search button: a place picked then is asked about, a
        // stop or where to go instead)
        // (the Google Play edition never draws the app's own panels over the map: Android Auto's list screens are used instead)
        val searching = !carDrivingOnly && CarSearch.open && !previewing && !arriving
        // the stops card, and the question about a place picked while driving
        val stopsOpen = !carDrivingOnly && CarStops.open && guiding && !arriving && !searching
        val choosing = guiding && !arriving && engine.choose != null && !searching && !stopsOpen
        // the settings card: over the map, across the part of the screen Android Auto leaves clear (in split screen, the tile)
        val settingsOpen = !carDrivingOnly && CarSettingsCard.open && !arriving && !previewing && !searching && !stopsOpen && !choosing
        // Other routes: the routes box is up and the map is zoomed out to the grey routes. The other cards (the turn, the trip,
        // the speed, alerts) step aside so the routes on the map can be seen; they're back when it closes or a route is picked
        val altsOpen = guiding && !arriving && engine.altListOpen && !searching && !settingsOpen && !stopsOpen && !choosing
        // (a place's card while driving: the trip card made it unreadable, the two being in the same place along the bottom)
        val covered = searching || settingsOpen || altsOpen || stopsOpen || choosing || (guiding && !arriving && engine.here != null)
        // the places card (fuel, chargers, food...): in the trip card's place, with the turn card and the speed still up
        val placesOpen = !carDrivingOnly && CarPlaces.open && !previewing && !arriving && !covered && engine.here == null
        val c = LocalVw.current
        val topW = if (portrait) {
            val room = (maxWidth - left - rightTop).coerceAtLeast(0.dp)
            // (wide enough for the cards' words, never past Android Auto's buttons in the other corner)
            if (tall) minOf(room, maxOf(400.dp, maxWidth * 0.62f), 460.dp * tallK) else room.coerceAtMost(600.dp)
        } else {
            minOf((380f + 60f * ((layoutW.value - 1000f) / 100f).coerceIn(0f, 1f)).dp, maxWidth * 0.38f)
        }
        // (the turn card's width, which the trip card under it on the same side takes too, so the two line up)
        // (Settings › Android Auto › sizes › Turn card width, ZarulOfficial #317; never more than about half the screen)
        // (once sized with its own sliders it keeps that size whatever Overall size becomes: [pinTurnCard], by email)
        val turnPin = engine.prefs.i(PreferenceKeys.CAR_TURN_AT_SCALE, 0)
        val turnK = if (turnPin in 40..300) turnPin / engine.prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300).toFloat() else 1f
        val turnWK = engine.prefs.i(PreferenceKeys.CAR_TURN_WIDTH, 100).coerceIn(60, 130) / 100f * turnK
        // (the share of the screen it may take grows with Overall size, from 36% (42% on a small screen) at 100% to 50% at 250%: at a fixed
        // share the card stopped growing while its writing kept on, and got cramped, magnazan #487)
        // (from the size really drawn, automatic size included: at the new 100% the trip card stayed narrow and labels were cut, #681)
        val ovr = ((sizeScale * 100f - 100f) / 150f).coerceIn(0f, 1f)
        val turnCardW = (if (portrait) topW else if (small) minOf(340.dp, maxWidth * (0.42f + 0.08f * ovr)) else minOf(420.dp, maxWidth * (0.36f + 0.14f * ovr))).let { (it * turnWK).coerceAtMost(maxWidth * (if (portrait) 1f else 0.55f)) }
            // (never wider than the part of the screen the app has in split screen)
            .let { if (splitView && !portrait) minOf(it, maxWidth - left - farIns - edge).coerceAtLeast(120.dp) else it }
        // Wide screens: level with Android Auto's buttons (top right); narrow/tall screens: below them.
        // (a row with words on its buttons, as in a demo drive, can reach over the cards on the left, more so in split screen: they go below it)
        val overRow = !mir && !portrait && !round && stripUp && CarButtons.rowDp > 0f && engine.route != null && !engine.previewing &&
            CarButtons.rowDp * LocalAaDpPx.current > (if (a != null) a.right.toFloat() else wPx) - with(dens) { (left + turnCardW).toPx() }
        val topTarget = if ((mir && stripUp && !sideRow) || overRow) maxOf(insT, with(dens) { aaBtn.toDp() }) + 6.dp else if (portrait || round) insT + edge
            else with(dens) { com.headunit.launcher.ScreenFit.wideTop((a?.top ?: 0).toFloat(), LocalAaDpPx.current, 12.dp.toPx()).toDp() } + edge
        // Split screen: once most of Android Auto's buttons have hidden, the turn card goes up into their row, beside the one that stays (Report),
        // instead of leaving a strip of map above it (frjunakovic, #883). Only the turn card: the panels keep clear of the row
        // (wide or stacked: both were kept under the row for as long as one button stayed. A car screen that has never passed on a touch may never
        // hide its buttons, unless Android Auto says that the top is free)
        val rowHidden = splitView && !stripTimed && (aaTouch || a!!.top < aaBtn * 0.5f)
        val besideW = if (!rowHidden || mir || round || tall || folded || !guiding || arriving || covered || CarReportCard.open || !(overRow || (portrait && a!!.top >= aaBtn))) 0f
            else com.headunit.launcher.ScreenFit.besideButtons((maxWidth - left - tileR - edge).value, if (CarButtons.stays || ownReport) 1 else 0, with(dens) { aaBtn.toDp() }.value)
        val turnTopTarget = if (besideW > 0f) with(dens) { com.headunit.launcher.ScreenFit.cardsTop((a?.top ?: 0).toFloat(), LocalAaDpPx.current, false).toDp() } + edge else topTarget
        val turnTopW = if (besideW > 0f) minOf(turnCardW, besideW.dp) else turnCardW
        val turnTop by androidx.compose.animation.core.animateDpAsState(turnTopTarget, tween(300), label = "carTurnTop")
        // On tall screens Android Auto's buttons hide after a few seconds and the cards move up smoothly.
        val top by androidx.compose.animation.core.animateDpAsState(topTarget, tween(300), label = "carTop")
        // (the app's own buttons down the left and, under them, the speed)
        var sideH by remember { mutableStateOf(0) }
        var sideW by remember { mutableStateOf(0) }
        var farSpeedH by remember { mutableStateOf(0) }
        var farSpeedW by remember { mutableStateOf(0) }
        var turnH by remember { mutableStateOf(0) }
        var speedHPx by remember { mutableStateOf(0) }
        var speedOnlyH by remember { mutableStateOf(0) }
        var turnW by remember { mutableStateOf(0) }
        // the turn card and what's under it, without the lane picture, and the cards along the bottom on the same side: the lane
        // picture gets the room left between them
        var aboveH by remember { mutableStateOf(0) }
        var bottomColH by remember { mutableStateOf(0) }
        var tripColH by remember { mutableStateOf(0) }
        var colAway by remember { mutableStateOf(false) }
        var optionalColH by remember { mutableStateOf(0) }
        var topBlockH by remember { mutableStateOf(0) }
        var topBlockW by remember { mutableStateOf(0) }

        // where the cards are, for placing your arrow the way the app does: on wide screens it moves sideways clear of the cards on
        // the left; on tall ones it stays centred and sits just above the cards along the bottom. Measured within the part of the
        // screen Android Auto leaves visible (the map's camera works within that part too).
        val vL = (a?.left ?: 0).toFloat(); val vT = (a?.top ?: 0).toFloat()
        val vW = (a?.width()?.toFloat() ?: wPx).coerceAtLeast(1f); val vH = (a?.height()?.toFloat() ?: hPx).coerceAtLeast(1f)
        fun cover(i: Int, r: androidx.compose.ui.geometry.Rect) = engine.setCover(i, r.left / wPx, r.top / hPx, r.right / wPx, r.bottom / hPx)
        fun report(i: Int, r: androidx.compose.ui.geometry.Rect) =
            engine.setPanel(i, (r.left - vL) / vW, (r.top - vT) / vH, (r.right - vL) / vW, (r.bottom - vT) / vH)
        // (Search bar and places on the map switched off: nothing drawn top left with no route, so the map has the whole screen)
        // ...and with Hide them after set, they fold away once the screen hasn't been touched for that long (a touch anywhere brings
        // them back: CarButtons is poked by every tap, drag and pinch), for a clean map with no route (ZarulOfficial #315)
        val hideAfter = engine.prefs.s(PreferenceKeys.CAR_MAPUI_HIDE, "0").toIntOrNull() ?: 0
        var uiAsleep by remember { mutableStateOf(false) }
        LaunchedEffect(CarButtons.shownAt, hideAfter, engine.route == null) {
            uiAsleep = false
            if (hideAfter > 0 && engine.route == null) { kotlinx.coroutines.delay(hideAfter * 1000L); uiAsleep = true }
        }
        // (the Google Play edition: only the search bar, with no place chips under it, and it makes way for Android Auto's panels)
        val mapUiOn = !(carDrivingOnly && com.headunit.launcher.car.CarPanel.open) && engine.prefs.b(PreferenceKeys.CAR_MAPUI, true)
        // Settings › Places & trips › Search as a button, on the car screen too (GitHub #586): with no route, a small round search button
        // in place of the bar and the chips under it. It stays up when the rest would fold away (Hide them after); Search bar and places
        // on the map off still leaves the map clear
        // (and while driving, #843: it's back once you've parked, not at every traffic light)
        val searchBtnCar = mapUiOn && (engine.prefs.b(PreferenceKeys.SEARCH_BUTTON, false) || engine.onDrive && engine.prefs.b(PreferenceKeys.CAR_SEARCH_FOLD, true))
        val mapUi = mapUiOn && !(uiAsleep && !CarSearch.open) && !searchBtnCar
        // (the sound button when not navigating can be left off: Settings > Android Auto)
        // (in the Google Play edition it's in Android Auto's row of buttons)
        val soundBtn = !carDrivingOnly && engine.prefs.b(PreferenceKeys.CAR_SOUND_BTN, true)
        // (whether there's a turn, and whether its card is slim, are read here; the turn itself, which changes every few metres, only in
        // the card, so the rest of the car screen isn't redrawn several times a second)
        val hasTurn by remember { derivedStateOf { engine.turn != null } }
        // (nothing under the search bar: your arrow sits near the middle, as in the app with them folded away)
        androidx.compose.runtime.SideEffect { engine.recentsFolded = carDrivingOnly || !mapUi || tile || !engine.prefs.b(PreferenceKeys.QUICKLIST, true) }
        val topShown = !portrait && !arriving && ((engine.route == null && (mapUi || searchBtnCar)) || (guiding && hasTurn))
        val colShown = !portrait && !previewing && !arriving
        val stackShown = portrait && !previewing && !arriving
        androidx.compose.runtime.SideEffect {
            if (!topShown && !previewing && !(arriving && !portrait)) engine.setPanel(0, 0f, 0f, 0f, 0f)
            if (!colShown) engine.setPanel(1, 0f, 0f, 0f, 0f)
            if (!stackShown) { if (!(arriving && portrait) && !(colShown && guiding && carTripAt != "auto")) engine.bottomCover = 0.0; engine.setCover(1, 0f, 0f, 0f, 0f) }
            if (!(guiding && hasTurn) || arriving) engine.setCover(0, 0f, 0f, 0f, 0f)
        }

        // the road name under your arrow goes on the same line as the bottom of these cards (#935, #899); not on an upright screen, where they go right across
        androidx.compose.runtime.SideEffect { engine.map.setNameLine(if (!portrait && !round && colShown && guiding) hPx - with(dens) { bottom.toPx() } else Float.NaN) }
        // the map's credits (and HERE's): under the cards, and clear of them and of what Android Auto itself covers
        CarMapCredit(engine, floatArrayOf(vL / wPx, vT / hPx, (vL + vW) / wPx, (vT + vH) / hPx)) {
            engine.map.covers.toList() + listOf(engine.map.nameBox()) + (0..2).map { i -> val p = engine.panelAt(i); floatArrayOf((vL + p[0] * vW) / wPx, (vT + p[1] * vH) / hPx, (vL + p[2] * vW) / wPx, (vT + p[3] * vH) / hPx) }
        }

        // the turn card, top left (as in the app)
        val showTurn = guiding && hasTurn && !arriving
        // hazards ahead (an incident, a speed camera) go along the bottom of the turn card when it's showing, instead of a
        // separate pill: the left side is then just the turn card and the trip card
        val alert = engine.alert
        val inc = engine.incidentAhead; val cam = engine.camNext
        // roadworks on the turn card show once, as the line on the card: the pop-up for them is left out while the card is
        // there (desko1973, #309). Accidents and closures still get their pop-up.
        val worksOnCard = showTurn && inc != null && inc.label == "Roadworks"
        val incShown = inc != null && ((alert?.kind != "incident" && alert?.kind != "jam") || worksOnCard)
        // (while the average speed card shows under the turn card, it takes the speed camera line's place, so the column
        // doesn't grow too tall on a short car screen: magnazan, #177)
        val camShown = cam != null && !engine.camPopup && engine.avgInfo == null
        // one slim line while the turn is far off (about 2 km), the full card as it comes up (a little either side, so it can't flicker)
        val slimHold = remember { booleanArrayOf(false) }
        val slimNow by remember { derivedStateOf {
            engine.turn?.let { t -> slimHold[0] = if (t.dist > 2100.0) true else if (t.dist < 1900.0) false else slimHold[0] }
            // (off unless chosen: the card shrinking to one line was hard to read from the driver's seat, fahadfadi #743)
            slimHold[0] && !engine.prefs.b(PreferenceKeys.CAR_TURN_FULL_FAR, true)
        } }
        // Speed position (Settings > Android Auto, and the car's own settings). Every place is anchored to a card or a corner:
        // floating half-way up the right-hand side, beside Android Auto's zoom buttons, it looked lost and sat in from the edge.
        //  "bottom": the bottom corner, on the side picked under Card positions (bottom left on a short screen, #67)
        //  "middle": under the turn card (the stored name is from when it was the middle of the right-hand side); with no turn
        //            card showing it waits bottom left
        //  "top":    top right. Not navigating: under Android Auto's buttons (on a short screen the ring has no room there
        //            between Android Auto's two groups of buttons, so it waits bottom left; the compact pill is small enough).
        val topRightFits = !small || engine.prefs.s(PreferenceKeys.CAR_SPEED_STYLE, "app") == "compact"
        //            It's right in the top right corner itself, where Android Auto's own buttons come up, and makes way while
        //            they're showing: a touch brings them up and they fold away again by themselves about ten seconds later
        //            (see CarButtons). The same with or without a route
        // (not with a button of Android Auto's that stays up in that corner: the speed then goes under it)
        val speedCorner = carSpeedPos == "top" && !portrait && !CarButtons.stays
        val speedUnderTurn = !portrait && showTurn && carSpeedPos == "middle"
        // Android Auto's split screen, with Settings › Android Auto › Trip card in split screen on "Column on the left": the trip
        // card is a narrow column under the turn card instead of a bar along the bottom, leaving the road ahead of the car clear
        val tripCol = splitView && guiding && showTurn && !portrait && engine.prefs.s(PreferenceKeys.CAR_SPLIT_TRIP, "bar") == "column"
        // Horizon: warnings go on the trip card (not on the one-line card of a small screen, or the column in split screen)
        val alertOnTrip = c.dock && guiding && !arriving && !covered && !small && !tripCol && !placesOpen
        // (the trip card, the warning on it, and in split screen your speed above that: about this much under the turn card)
        val alertAlone = alertOnTrip && (!portrait || upTile) && turnH > 0 &&
            maxHeight - turnTop - bottom - with(dens) { turnH.toDp() } < (190.dp + (if (splitView) 86.dp else 0.dp) + (if (alert?.voteId?.isNotBlank() == true) 68.dp else 0.dp)) * tripScale
        // Keep Android Auto's Stop available for the column, which can be clipped on a short split screen.
        val endOnCard = guiding && !arriving && !tile && !tripCol && "end" in carTripButtonsOn(engine.prefs)
        androidx.compose.runtime.SideEffect { com.headunit.launcher.car.CarLayout.endOnCard = endOnCard }
        val speedTopRight = carSpeedPos == "top" && topRightFits && !speedCorner
        val carSpeedLeft = when {
            speedUnderTurn || speedTopRight || speedCorner -> false
            // (never in the corner the trip card has been put in: the two were on top of each other)
            carSpeedPos == "bottom" -> carSpeedSide == "left" || carTripAt == "right" || (carSpeedSide == "auto" && slim)
            else -> true
        }
        // Cards on the right, and Android Auto's whole row of buttons up there as well (no tap on the map seen yet, or the demo drive is switched on):
        // with no route the search bar goes in the free corner on the left, level with those buttons. Under the row and clear of the zoom
        // buttons it hung in the middle of the map. Not where the speed has that corner, or the two wouldn't fit beside each other
        val barTop = with(dens) { (16f * LocalAaDpPx.current).toDp() }
        val barLeft = mir && !sideRow && !portrait && !round && engine.route == null && !arriving && !speedCorner && !speedTopRight &&
            with(dens) { (insL + edge + maxOf(topW, maxWidth * 0.42f)).toPx() } < (a?.right?.toFloat() ?: wPx) -
            com.headunit.launcher.ScreenFit.stripWidth(listOfNotNull(if (engine.resume != null) L.t("Carry on") else null, "", L.t("Places"), "")) * LocalAaDpPx.current
        androidx.compose.runtime.SideEffect { engine.carBarLeft = barLeft }
        val barAt = if (barLeft) Modifier.align(Alignment.TopStart).padding(start = insL + edge, top = barTop) else Modifier.align(al(Alignment.TopStart)).pads(start = left, top = top)
        var speedUnderH by remember { mutableStateOf(0) }
        // (worked out here: the screen's height can't be read from inside the column below)
        val optionalRoom = (maxHeight - turnTop - bottom - with(dens) { (aboveH + bottomColH + (if (tripCol) tripColH else 0) + (if (speedUnderTurn) speedUnderH else 0)).toDp() } - 28.dp - (if (speedUnderTurn) 8.dp else 0.dp)).coerceAtLeast(0.dp)
        // the lines along the bottom of the turn card (average speed check, services, parking...: they were cards of their own
        // under it): as many as leave the turn card clear of what's at the bottom of the screen (the trip card, the speed), one
        // taken away when it would reach them and one given back when there's room again (with a margin, so it can't flicker)
        val extraCap = if (tile) 1 else if (small) 2 else 4
        var extraMax by remember { mutableStateOf(extraCap) }
        // the card's height when it last had one line more: a line is only given back when there's room for that much again. A car
        // park line is taller than the 48 dp margin, so near the end it was taken away and given back over and over (Dotancom
        // #324). Forgotten when the lines themselves change
        val extraWhat = "${engine.parkingNear.size}|${engine.avgInfo != null}|${engine.lorryWarn != null}|${engine.servicesAhead.size}|${engine.advice != null}"
        val grownH = remember(extraWhat) { intArrayOf(0) }
        // (judged once the cards have been laid out: their share of the screen beside the map)
        LaunchedEffect(turnW, aboveH, bottomColH, portrait) {
            if (tight || turnW == 0 || portrait || placesOpen) return@LaunchedEffect
            kotlinx.coroutines.delay(400)
            // (a warning on the trip card makes it taller for a few seconds: not a reason to make the cards smaller for good)
            if (alertOnTrip && engine.alert != null) return@LaunchedEffect
            val cover = turnW.toFloat() * (aboveH + bottomColH) / (wPx * hPx).coerceAtLeast(1f)
            if (com.headunit.launcher.ScreenFit.needsRoom(cover, portrait)) tight = true
        }
        // (and back to full size once they'd cover clearly less than that, not only for one crowded junction, #769)
        LaunchedEffect(tight, turnW, aboveH, bottomColH, portrait) {
            if (!tight || turnW == 0 || placesOpen) return@LaunchedEffect
            kotlinx.coroutines.delay(5_000)
            val cover = turnW.toFloat() * (aboveH + bottomColH) / (wPx * hPx).coerceAtLeast(1f)
            if (com.headunit.launcher.ScreenFit.roomAgain(cover, room0)) tight = false
        }
        // (what the turn card is showing, without the distance: a size that turned out not to fit isn't tried again until this changes)
        val turnIs by remember { derivedStateOf { engine.turn?.let { "${it.maneuver}|${it.street}|${it.sign}|${it.thenText}|${it.lanes != null}" }.orEmpty() } }
        val grew = remember { arrayOf("", "") }
        // (inside an average speed check its line stays, whatever the room: it went just before the end camera, magnazan #486)
        // (two with a lorry's limit showing too: that one comes first and must stay as well)
        val inCheck = engine.avgInfo?.let { !it.ahead } == true
        val extraKeep = if (inCheck) (if (engine.lorryWarn != null) 2 else 1) else 0
        val showing = "$turnIs|$extraWhat"
        LaunchedEffect(turnH, bottomColH, portrait, placesOpen, tripCol, alertAlone, stripUp, mir, extraMax) {
            if ((portrait && !upTile) || placesOpen || tripCol || !guiding || !showTurn || turnH == 0 || bottomColH == 0) return@LaunchedEffect
            kotlinx.coroutines.delay(300)
            // (a warning on the trip card makes it taller for a few seconds; one in its place is shorter than it, so that counts)
            if (alertOnTrip && engine.alert != null && !alertAlone) return@LaunchedEffect
            val need = turnH + bottomColH + with(dens) { 8.dp.toPx() }; val have = with(dens) { (maxHeight - turnTopTarget - bottom).toPx() }
            // (the extra lines on the turn card go first, one at a time, see below)
            if (need > have && extraMax > extraKeep) return@LaunchedEffect
            if (need > have && grew[0] == showing) grew[1] = showing
            if ((mir && stripUp) || overRow) squeezeUp = com.headunit.launcher.ScreenFit.squeeze(squeezeUp, need, have)
            else if (squeezeUp < 1f) squeezeUp = 1f
            else squeeze = com.headunit.launcher.ScreenFit.squeeze(squeeze, need, have)
        }
        LaunchedEffect(turnH, bottomColH, portrait, placesOpen, tripCol, alertAlone, stripUp, mir, squeeze, squeezeUp, showing) {
            if ((squeeze >= 1f && squeezeUp >= 1f) || (portrait && !upTile) || placesOpen || tripCol || !guiding || !showTurn || turnH == 0 || bottomColH == 0) return@LaunchedEffect
            kotlinx.coroutines.delay(5_000)
            if ((alertOnTrip && engine.alert != null) || grew[1] == showing) return@LaunchedEffect
            val need = turnH + bottomColH + with(dens) { 8.dp.toPx() }; val have = with(dens) { (maxHeight - turnTopTarget - bottom).toPx() }
            val up = ((mir && stripUp) || overRow) && squeezeUp < 1f
            val now = if (up) squeezeUp else squeeze
            val back = com.headunit.launcher.ScreenFit.unsqueeze(now, need, have)
            if (back > now) { grew[0] = showing; if (up) squeezeUp = back else squeeze = back }
        }
        val extraFreePx = with(dens) { (maxHeight - turnTop - bottom - 12.dp).toPx() } - bottomColH - aboveH - (if (tripCol) tripColH else 0) - (if (speedUnderTurn) speedUnderH else 0)
        // (judged a moment after each change, once the card has been laid out again: judged straight away, the card's height was
        // still the old, taller one, so every line was taken away in one go and the car parks never came back, Dotancom #324)
        androidx.compose.runtime.LaunchedEffect(extraMax, extraCap, extraWhat, extraFreePx.toInt()) {
            kotlinx.coroutines.delay(150)
            val step = with(dens) { 48.dp.toPx() }
            val need = if (grownH[0] > aboveH) (grownH[0] - aboveH) + with(dens) { 8.dp.toPx() } else step
            val keep = extraKeep
            if (extraMax > extraCap) extraMax = extraCap
            else if (extraMax < keep) extraMax = minOf(keep, extraCap)
            else if (extraFreePx < 0f && extraMax > keep) { grownH[0] = maxOf(grownH[0], aboveH); extraMax -= 1 }
            else if (extraFreePx > need && extraMax < extraCap) extraMax += 1
        }
        if (showTurn && !settingsOpen && !altsOpen && !searching && !stopsOpen) Box(Modifier.align(al(Alignment.TopStart)).pads(start = left, top = turnTop).width(turnTopW)
            .onSizeChanged { turnH = it.height; turnW = it.width }.onGloballyPositioned { if (topShown) report(0, it.boundsInRoot()); cover(0, it.boundsInRoot()) }) {
            // the turn card, with the junction sign or roundabout diagram under it and any advice for the conditions, as on the head unit
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
              Column(Modifier.onSizeChanged { aboveH = it.height }, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)) {
                // (the car's "Navigation arrow size" is the arrow on the map, as on the phone: CarNav applies it there)
                CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale * turnK, dens.fontScale)) {
                    engine.turn?.let { t -> ImmTurnCard(engine, t, compact = compact, car = true, slim = slimNow,
                        footer = {
                            if (incShown || camShown) Column(Modifier.fillMaxWidth().background(turnCardDeep(engine)).padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (incShown && inc != null) CarHazardLine("incident", L.t(inc.label), Geo.fmtDist(inc.left ?: inc.dist, engine.imperial), left = inc.left != null)
                                if (camShown && cam != null) CarHazardLine("camera", engine.camName(), Geo.fmtNear(cam.toDouble(), engine.imperial))
                            }
                            // a lorry's limit ahead, an average speed check (magnazan, #177), the next services, car parks near the
                            // end and advice for the conditions, as lines of the card instead of cards stacked under it
                            // (car parks are their own card again, under it: liked better that way)
                            TurnCardExtras(engine, if (placesOpen) minOf(extraMax, 1) else extraMax, advice = !small && !tight && !carDrivingOnly, parking = false)
                        }) }
                }
                // the next services: a card of its own under the turn card again, not joined to it (not on a tile: no room)
                if (!tile && !tripCol && !tight && !placesOpen) CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { ServicesCard(engine) }
              }
                // car parks near the end: as many as there is room for down to the trip card (they ran under it, or all went, on a short car
                // screen, Dotancom #618). Outside the part measured above, so showing them can't make the cards change size
                if (!tile && !tripCol && !placesOpen && engine.parkingNear.isNotEmpty()) {
                    val rows = ((optionalRoom.value / cardScale - 50f) / 48f).toInt()
                    if (rows >= 1) CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { ParkingCard(engine, rows = rows) }
                }
                // Speed position "Under the turn card": in the left-hand column the app's own cards already keep clear
                if (speedUnderTurn) Box(Modifier.onSizeChanged { speedUnderH = it.height }) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * speedScale, dens.fontScale)) { ImmSpeed(engine) }
                }
                if (tripCol && !colAway && !placesOpen) Box(Modifier.onSizeChanged { tripColH = it.height }) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { TripColumn(engine, showEnd = !tile) }
                }
                if (!tile && tripCol && !colAway && !placesOpen) Box(Modifier.heightIn(max = optionalRoom).clipToBounds().onSizeChanged { optionalColH = it.height }) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { ServicesCard(engine); ParkingCard(engine) }
                    }
                }
                // (no close-up lane picture of its own here: the turn card always has the lanes, so they showed twice, desko1973 #732)
            }
        }

        // not navigating: the app's search bar and quick chips, top left (tap them as in the app)
        // as many saved places as fit above the sound pill / speed (0 to 3), so the list never runs into what's below it
        // (worked out here: the screen's height can't be read from inside the column below)
        // The height the chips under the bar may take: down to the column at the bottom left (the sound pill at its button size,
        // the speed, hazards), all measured. Fixed guesses (242 + 96 dp) used to leave out the green suggestion card and the button
        // size, so on a short screen Recent ran under "Alerts only". CarChips fits the suggestion and Recent rows into it.
        var chipsPx by remember { mutableStateOf(0) }
        val chipsBudget = with(dens) {
            if (topBlockH == 0 || chipsPx == 0) 0.dp
            // (in the corner away from the cards, what's below it is the speed)
            else (maxHeight - (if (barLeft) barTop else top) - bottom - (if (barLeft) farSpeedH else bottomColH).toDp() - 10.dp - (topBlockH - chipsPx).toDp()).coerceAtLeast(0.dp)
        }
        // (a car with a rotary knob and no touchscreen can't reach any of this: Settings › Android Auto can leave it off, and
        // Places (★) in Android Auto's own buttons has Search, Home, Work and the rest, wass0035 #222)
        // a trip paused by a stop on the way (or stopped a few minutes ago): "Carry on to …", which starts by itself after 10 seconds
        // unless "Not now" is tapped, as Waze does (pc4096). It takes the search bar's place while it's up
        val resumeTo = if (engine.route == null && !arriving && !covered && !placesOpen && !engine.busy && !(carDrivingOnly && com.headunit.launcher.car.CarPanel.open)) engine.resume else null
        if (resumeTo != null) Column(barAt.width(topW).onGloballyPositioned { if (topShown) report(0, it.boundsInRoot()) }
            .panel(10.dp, Look.CardShape, c.surface).padding(horizontal = 16.dp, vertical = 12.dp)) {
            val left10 = remember(resumeTo) { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(resumeTo) {
                left10.animateTo(0f, androidx.compose.animation.core.tween(10_000, easing = androidx.compose.animation.core.LinearEasing))
                if (engine.resume === resumeTo && engine.route == null) engine.startRoute(resumeTo, startNow = true)
            }
            Text(L.t("Carry on to"), color = c.sub, fontSize = 15.sp)
            Text(resumeTo.name, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (resumeTo.sub.isNotBlank()) Text(resumeTo.sub, color = c.sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.line)) {
                Box(Modifier.fillMaxWidth(left10.value).fillMaxHeight().background(Good))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.accent).carTap("resume-go") { engine.startRoute(resumeTo, startNow = true) }
                    .padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(L.t("Go") + " (" + kotlin.math.ceil(left10.value * 10f).toInt() + ")", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.line).carTap("resume-no") { engine.forgetResume() }
                    .padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(L.t("Not now"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        // the round search button and the search bar are as tall as Android Auto's own round buttons (never smaller than before), times
        // Settings › Button size; everything inside the bar grows with it, and the bar gets wider so "Where to?" isn't cut short (#681)
        else if (engine.route == null && !arriving && !covered && !placesOpen && searchBtnCar) {
            val searchBtnSize = aaSize(com.headunit.launcher.ScreenFit.AA_BUTTON_DP, if (small) 48.dp else 56.dp) * carButtonScale(engine)
            Box(barAt
                .onSizeChanged { topBlockH = it.height; topBlockW = it.width }.onGloballyPositioned { if (topShown) report(0, it.boundsInRoot()) }
                .size(searchBtnSize).panel(10.dp, carShape(searchBtnSize), carQuickSurface(c)).carTap("search") { actions.search() },
                contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Search, L.t("Search"), tint = c.text, modifier = Modifier.size(searchBtnSize * 0.54f))
            }
        }
        else if (engine.route == null && !arriving && !covered && !placesOpen && mapUi) {
            val barH = aaSize(com.headunit.launcher.ScreenFit.AA_BUTTON_DP, if (small) 48.dp else 60.dp) * carButtonScale(engine) *
                (engine.prefs.i(PreferenceKeys.CAR_BAR_HEIGHT, 100).coerceIn(70, 100) / 100f)
            val barK = barH / 60.dp
            val searchW = if (portrait) topW else minOf(topW * barK.coerceIn(1f, 1.6f), maxOf(topW, maxWidth * 0.5f))
            Column(barAt.width(searchW).onSizeChanged { topBlockH = it.height; topBlockW = it.width }.onGloballyPositioned { if (topShown) report(0, it.boundsInRoot()) },
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // the search bar: on its own it's a panel; with Home / Work and the round buttons under it, all of them share one panel
            // and the bar is a flat tile in it (the panel's 5 dp edges and gaps take the room the 10 dp gaps did, so it's no taller)
            val bar: @Composable (Boolean) -> Unit = { flat -> Row(Modifier.fillMaxWidth().height(barH)
                .then(if (flat) Modifier.clip(if (c.rich) RoundedCornerShape(16.dp * barK) else RoundedCornerShape(barH / 2)).background(carQuickTile(c))
                    else Modifier.panel(10.dp, if (c.rich) RoundedCornerShape(18.dp * barK) else RoundedCornerShape(barH / 2), carQuickSurface(c))).padding(end = 8.dp * barK),
                verticalAlignment = Alignment.CenterVertically) {
                // the bar opens the search; the arrow folds Home / Work, the round buttons and Saved & recent away and back (as in the app),
                // so it has a tap area of its own
                Row(Modifier.weight(1f).fillMaxHeight().carTap("search") { actions.search() }.padding(start = 18.dp * barK), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Search, null, tint = c.sub, modifier = Modifier.size(24.dp * barK))
                    Text(L.t("Where to?"), color = c.sub, fontSize = 18.sp * barK.coerceIn(0.8f, 1.6f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp * barK))
                }
                if (!carDrivingOnly) {
                val open = engine.prefs.b(PreferenceKeys.QUICKLIST, true)
                // (the fold arrow and the microphone are sized by the bar: at a lower bar height they used to stand taller than it)
                val fold = minOf(44.dp * barK, barH)
                Box(Modifier.padding(end = 4.dp * barK).size(fold).clip(androidx.compose.foundation.shape.CircleShape).carTap("fold") { engine.prefs.put(PreferenceKeys.QUICKLIST, !open) }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(if (open) androidx.compose.material.icons.Icons.Rounded.KeyboardArrowUp else androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown, null, tint = c.sub, modifier = Modifier.size(fold * 0.64f))
                }
                }
                val mic = minOf((if (small) 38.dp else 44.dp) * barK, barH - 4.dp)
                Box(Modifier.size(mic).clip(carShape(mic)).background(c.accent).carTap("search-mic") { actions.voiceSearch() }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Mic, null, tint = Color.White, modifier = Modifier.size(mic * 0.52f))
                }
            } }
            // (folded away, with everything in it, by the arrow in the bar)
            if (!carDrivingOnly && engine.prefs.b(PreferenceKeys.QUICKLIST, true) && !tile) {
                if (short) CarChipsCompact(engine, actions) { bar(true) } else Box(Modifier.onSizeChanged { chipsPx = it.height }) { CarChips(engine, actions, chipsBudget) { bar(true) } }
            } else bar(false)
        } }

        // the places card on a wide screen: under the turn card, as wide as it; beside it where there is no room under it. (Drawn before the
        // warnings, so one is never under it)
        if (placesOpen && !portrait) {
            val turnBottom = if (showTurn) with(dens) { (aboveH + (if (speedUnderTurn) speedUnderH else 0)).toDp() } + 10.dp else 0.dp
            val under = maxHeight - top - bottom - turnBottom
            // (the speed keeps its corner)
            val speedRoom = 96.dp * speedScale
            val besideAt = left + turnCardW + 10.dp
            val beside = maxWidth - besideAt - farIns - 8.dp - (if (carSpeedLeft || speedUnderTurn) 0.dp else speedRoom)
            val aside = under < 250.dp * cardScale && beside >= 280.dp
            val from = if (aside) besideAt else left + (if (carSpeedLeft) speedRoom else 0.dp)
            Box(Modifier.align(al(Alignment.BottomStart)).pads(start = from, bottom = bottom).width(if (aside) minOf(beside, 440.dp * cardScale) else turnCardW)
                .heightIn(max = (if (aside) maxHeight - top - bottom else under).coerceAtLeast(1.dp))) {
                CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { CarPlacesPanel(engine, actions) }
            }
        }

        // alerts (cameras, limits, hazards...): beside the turn card on wide screens, under it on tall ones
        val below = if (showTurn && turnH > 0) with(dens) { turnH.toDp() } + 10.dp else if (engine.route == null && topBlockH > 0) with(dens) { topBlockH.toDp() } + 10.dp else 0.dp
        // (a narrow split screen has no room beside the turn card: squeezed in there the alert was a sliver that couldn't be read, so it goes under it)
        val alertSide = if (showTurn && turnW > 0) left + with(dens) { turnW.toDp() } + 10.dp else 0.dp
        // (with the cards on the right Report is the app's own button, down the left: it stays too, on its own, #768)
        val reportStays = engine.prefs.b(PreferenceKeys.CAR_REPORT_KEEP, true)
        val sideOn = sideRow && (stripUp || reportStays) && !previewing && !arriving && !settingsOpen && !searching && !stopsOpen && !choosing && !placesOpen && !CarReportCard.open &&
            !(carDrivingOnly && com.headunit.launcher.car.CarPanel.open)
        val alertUnder = !portrait && showTurn && turnW > 0 && maxWidth - alertSide - maxOf(rightTop, maxWidth * 0.30f) < 200.dp
        // (the trip figures in a column under the turn card can leave no room at all under them, and the warning went off the bottom of the
        // screen: the column makes way while it's up. Once gone it stays gone until
        // the warning ends, as its going changes the sizes)
        LaunchedEffect(alert != null, tripCol, alertUnder, below) {
            if (alert == null || !tripCol) colAway = false
            else if (alertUnder && maxHeight - turnTop - bottom - below < (if (alert?.voteId?.isNotBlank() == true) 150.dp else 84.dp)) colAway = true
        }
        val alertMod = if (alertUnder) Modifier.align(al(Alignment.TopStart)).pads(start = left, end = rightTop, top = turnTop + below)
            else if (tall) Modifier.align(al(Alignment.TopStart)).pads(start = left, top = top + below).width(turnCardW)
            else if (portrait) Modifier.align(al(Alignment.TopStart)).pads(start = left, end = rightTop + 64.dp, top = turnTop + below)
            // (beside the turn card, from where it actually ends: it was started 42% of the way across, which a turn card of that
            // width, set in from the edge, ran a little past, so the two overlapped)
            else if (barLeft) Modifier.align(Alignment.TopCenter).padding(top = top, start = insL + edge + with(dens) { topBlockW.toDp() } + 10.dp, end = left)
            else Modifier.align(Alignment.TopCenter).pads(top = top,
                start = if (showTurn && turnW > 0) left + with(dens) { turnW.toDp() } + 10.dp else if (guiding) maxWidth * 0.42f + left
                    // (no route: beside the search bar and what is under it, not over them)
                    else if (!covered && engine.route == null && topBlockW > 0 && (mapUi || searchBtnCar)) left + with(dens) { topBlockW.toDp() } + 10.dp else left, end = maxOf(rightTop + (if (sideOn) with(dens) { sideW.toDp() } + 8.dp else 0.dp), maxWidth * 0.30f))
        // (only that roadworks pop-up: another one, "Road closed ahead", still shows)
        val worksPopup = worksOnCard && alert?.kind == "incident" && alert?.text?.startsWith(L.t("Roadworks")) == true
        // (Horizon: a strip across the top of the trip card instead, as on the phone and head unit; the pop-up is for when that card isn't up)
        AnimatedVisibility(alert != null && !altsOpen && !worksPopup && !alertOnTrip, modifier = alertMod, enter = fadeIn(), exit = fadeOut()) { alert?.let { a ->
            // (the speed limit pop-up follows Speed-limit sign size, like the sign itself: it was small on an 8-inch screen, José Antonio Arriaga)
            val ls = if (a.kind == "limit") engine.prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).coerceIn(80, 170) / 100f else 1f
            val vote = { id: String, still: Boolean -> engine.voteShared(id, still) }
            val far = if (!c.dock && a.kind == "rail") engine.railDist?.let { Geo.fmtNear(it.toDouble(), engine.imperial) } ?: "" else ""
            if (c.dock) CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { DockAlertCard(engine, Modifier.widthIn(max = 420.dp), car = true) }
            else if (ls == 1f) AlertBanner(a, car = true, onVote = vote, dist = far) else CompositionLocalProvider(LocalDensity provides Density(dens.density * ls, dens.fontScale)) { AlertBanner(a, car = true, onVote = vote, dist = far) }
        } }

        // the first report made on Android Auto: may it be shared with other drivers? (asked once, over the map)
        if (engine.askShare && !searching && !settingsOpen) ShareReportsCard(engine, car = true,
            Modifier.align(Alignment.Center).pads(start = left, top = top, end = farIns + 8.dp, bottom = bottom).zIndex(6f))

        // the search card: over the map from the left edge to Android Auto's zoom buttons (its other buttons give way to one
        // Close button while it's open, see MapScreen)
        if (searching) CarSearchPanel(engine, actions, small, Modifier.pads(start = left, top = top, end = farIns + 8.dp, bottom = bottom).fillMaxSize())

        if (stopsOpen) CarStopsPanel(engine, actions, small, Modifier.pads(start = left, top = top, end = farIns + 8.dp, bottom = bottom).fillMaxSize())
        // a place's card (tapped on the map, or picked from the search): Go, or Add stop on a route
        if (!searching && !arriving && !stopsOpen && !settingsOpen) engine.here?.let { h ->
            Box((if (tall) Modifier.align(al(Alignment.BottomStart)).pads(start = left, bottom = bottom).width(turnCardW) else Modifier.align(Alignment.BottomCenter).pads(start = left, end = rightBottom, bottom = bottom))) { CarHereCard(engine, h) }
        }
        // (in the middle of what's clear of the turn card, which stays up)
        if (choosing) engine.choose?.let { p ->
            Box((if (tall) Modifier.align(al(Alignment.BottomStart)).pads(start = left, bottom = bottom).width(turnCardW) else Modifier.align(Alignment.BottomCenter).pads(start = left, end = rightBottom, bottom = bottom))) { CarChooseCard(engine, p) }
        }

        if (settingsOpen) {
            CarSettingsPanel(engine, actions, small, Modifier.pads(start = left, top = top, end = farIns + 8.dp, bottom = bottom).fillMaxSize())
        }
        // the buttons that don't fit beside the cards in Android Auto's own row, while those are up
        val sideUnder = if (portrait) below + (if (!guiding && !small && soundBtn) 62.dp * buttonScale else 0.dp) else 0.dp
        AnimatedVisibility(sideOn, Modifier.align(al(Alignment.TopEnd)).pads(end = insL + edge, top = top + sideUnder).onSizeChanged { sideH = it.height; sideW = it.width }, enter = fadeIn(), exit = fadeOut()) {
            val room = (maxHeight - top - sideUnder - bottom - with(dens) { farSpeedH.toDp() } - 10.dp).coerceAtLeast(1.dp)
            CompositionLocalProvider(LocalDensity provides Density(dens.density * buttonScale, dens.fontScale)) { SideButtons(engine, actions, guiding, room / buttonScale, reportOnly = !stripUp) }
        }
        // quick reports (the flag on the trip card): top right, beside Android Auto's own buttons (GitHub #290)
        if (!carDrivingOnly && CarReportCard.open && guiding && !covered && !arriving) {
            // (a short screen: beside the speed in the corner under it, which lay over "Road closed")
            val besideSpeed = farSpeedH > 0 && maxHeight - top - bottom - with(dens) { farSpeedH.toDp() } < 352.dp
            Box(Modifier.align(al(Alignment.TopEnd)).pads(top = top, end = maxOf(rightTop, if (besideSpeed) with(dens) { farSpeedW.toDp() } + 8.dp else 0.dp) + 8.dp)) { CarReportPanel(engine) }
        }

        // (the speed set to the top goes under those buttons)
        val sideEnd = if (sideOn && !portrait) top + with(dens) { sideH.toDp() } + 8.dp else 0.dp
        if (!previewing && !arriving && !covered) {
            // the phone's battery away from the speed, in the corner chosen (#856): under whatever is at the top of that side (the turn
            // card, Android Auto's buttons, or the speed, [underTop0]), or this far up from the bottom ([up])
            val battery: @Composable (Dp, Dp) -> Unit = { underTop0, up ->
                val at = engine.prefs.s(PreferenceKeys.CAR_BATTERY_AT, "speed")
                if (at != "speed" && engine.prefs.b(PreferenceKeys.CAR_PHONE_BATTERY, false) && !(at == "tr" && (engine.altListOpen || CarReportCard.open))) {
                    val withCards = (portrait && !tall) || (at == "tl") != mir
                    val clear = if (at == "tr") top + 72.dp else top
                    val down = if (withCards) (if (below > 0.dp) top + below else clear) else maxOf(clear, sideEnd, underTop0)
                    Box(when (at) {
                        "tl" -> Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft).absolutePadding(left = insL + edge, top = down)
                        "br" -> Modifier.align(androidx.compose.ui.AbsoluteAlignment.BottomRight).absolutePadding(right = insR + 8.dp, bottom = up)
                        else -> Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopRight).absolutePadding(right = insR + 8.dp, top = down)
                    }) { PhoneBattery(engine) }
                }
            }
            val hazards: @Composable () -> Unit = {
                // (only when there's no turn card to carry them)
                if (!showTurn && (incShown || camShown)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (incShown && inc != null) HazardBadge("incident", L.t(inc.label), inc.left?.let { "${Geo.fmtDist(it, engine.imperial)} ${L.t("left")}" } ?: Geo.fmtDist(inc.dist, engine.imperial))
                    if (camShown && cam != null) HazardBadge("camera", engine.camName(), Geo.fmtNear(cam.toDouble(), engine.imperial))
                }
            }
            if (portrait) {
                // tall: laid out like the app on a phone. The sound button sits on the right edge under the top cards; along the
                // bottom, the trip card spans the width (clear of Android Auto's buttons) with the hazards on the left above it and
                // your speed on the right above it
                var tripPx by remember { mutableStateOf(0) }
                // (while guiding, the sound button is on the trip card)
                if (!guiding && !small && soundBtn && !placesOpen) CompositionLocalProvider(LocalDensity provides Density(dens.density * buttonScale, dens.fontScale)) {
                    ImmRound(engine.soundIcon(), "sound", { engine.cycleSound() }, Modifier.align(al(Alignment.TopEnd)).pads(end = rightTop, top = top + below))
                }
                // (at most half the screen, so the road ahead stays clear)
                val placesMax = (maxHeight * 0.52f).coerceAtMost((maxHeight - top - bottom - below).coerceAtLeast(1.dp))
                val places: @Composable () -> Unit = { Box(Modifier.heightIn(max = placesMax)) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { CarPlacesPanel(engine, actions, Modifier.fillMaxWidth()) } } }
                // (on a narrow split screen it lies down: standing up it reached the turn card)
                val speed: @Composable () -> Unit = { CompositionLocalProvider(LocalDensity provides Density(dens.density * speedScale, dens.fontScale),
                    LocalDockSpeed provides (if (upTile) 2 else LocalDockSpeed.current)) { ImmSpeed(engine) } }
                battery(0.dp, bottom + 8.dp + with(dens) { (if (tall && !mir) (if (carSpeedSide == "left") 0 else speedHPx) else bottomColH).toDp() })
                // the trip card under the turn card's column, as wide as it, with the speed level with it in the other corner (Card positions >
                // Speedometer on "Left": above the trip card)
                if (tall) {
                    val speedLeft = carSpeedSide == "left"
                    if (!speedLeft) Box(Modifier.align(al(Alignment.BottomEnd)).pads(end = rightBottom, bottom = bottom).onSizeChanged { speedHPx = it.height }.onGloballyPositioned { cover(1, it.boundsInRoot()) }) { speed() }
                    Column(Modifier.align(al(Alignment.BottomStart)).pads(start = left, bottom = bottom).width(turnCardW).onSizeChanged { bottomColH = it.height }
                        .onGloballyPositioned { engine.bottomCover = ((vT + vH - it.boundsInRoot().top) / vH).coerceIn(0f, 0.6f).toDouble(); cover(2, it.boundsInRoot()) },
                        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = if (mir) Alignment.End else Alignment.Start) {
                        if (speedLeft) speed()
                        hazards()
                        if (placesOpen) places()
                        else if (guiding) CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { TripCard(engine, actions, alertAlone = alertAlone, fill = true, buttonsShown = true, bar = true) }
                    }
                } else Column(
                    Modifier.align(Alignment.BottomStart).padding(start = left, bottom = bottom)
                        .width((maxWidth - left - rightBottom).coerceAtLeast(0.dp)).onSizeChanged { bottomColH = it.height }
                        .onGloballyPositioned { engine.bottomCover = ((vT + vH - it.boundsInRoot().top) / vH).coerceIn(0f, 0.6f).toDouble(); cover(1, it.boundsInRoot()) },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (guiding && tripCol) CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { FasterCard(engine, Modifier.fillMaxWidth()) }
                    // (the row keeps the speed's height, so the hazards line up with it)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        // (Card positions > Speedometer on "Left" works here too)
                        if (carSpeedSide == "left") { Box(Modifier.padding(end = 30.dp, top = 14.dp)) { speed() }; Box(Modifier.weight(1f)) { hazards() } }
                        else { Box(Modifier.weight(1f)) { hazards() }; Box(Modifier.padding(start = 30.dp, top = 14.dp)) { speed() } }
                    }
                    if (placesOpen) places()
                    else if (guiding) CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { Box(Modifier.onSizeChanged { tripPx = it.height }) { TripCard(engine, actions, alertAlone = alertAlone, fill = !small, oneLine = small, buttonsShown = !tile, bar = !slim) } }
                }
            } else {
                var leftColW by remember { mutableStateOf(0) }
                var leftColH by remember { mutableStateOf(0) }
                var speedW by remember { mutableStateOf(0) }
                // (the speedometer's own width standing up, and the width of the coming limits when they're beside it)
                var speedUpW by remember(speedScale) { mutableStateOf(0) }
                var limitsW by remember(speedScale) { mutableStateOf(with(dens) { (130.dp * speedScale).roundToPx() }) }
                // Android Auto's split screen (the map in a tile beside another app: the surface stays full size and only the
                // tile's part of it is visible): while navigating, the trip strip is a bar docked along the tile's bottom edge,
                // centred, as Google Maps has it, instead of floating above the edge beside the other cards
                val split = splitView
                val tripDocked = split && small && guiding && !tripCol && !placesOpen
                var dockH by remember { mutableStateOf(0) }
                var tripFarH by remember { mutableStateOf(0) }
                // (right down on the edge: Android Auto leaves a small margin for the tile's rounded corners, which the bar's
                // own rounded top doesn't need. A big bottom inset is something really covering the map, so that's kept clear)
                val dockBottom = if (with(dens) { insB.toPx() } < hPx * 0.12f) 0.dp else insB
                val colBottom = if (tripDocked) dockBottom + with(dens) { dockH.toDp() } + 8.dp else bottom
                Column(
                    Modifier.align(al(Alignment.BottomStart)).pads(start = left, bottom = colBottom).onSizeChanged { leftColW = it.width; leftColH = it.height; bottomColH = it.height }
                        .onGloballyPositioned { report(1, it.boundsInRoot()); cover(3, it.boundsInRoot()) },
                    verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = if (mir) Alignment.End else Alignment.Start,
                ) {
                    CoverGone(engine, 3)
                    if (guiding && tripCol) CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { FasterCard(engine, Modifier.widthIn(max = 520.dp)) }
                    // (while guiding, the sound button is on the trip card instead of a pill of its own)
                    if (!guiding && !small && soundBtn && !placesOpen) CompositionLocalProvider(LocalDensity provides Density(dens.density * buttonScale, dens.fontScale)) { SoundPill(engine) }
                    hazards()
                    if (carSpeedLeft) {
                        // bottom left (picked, or a short screen (#67)): the speed stays put in the bottom-left corner, with the one-line trip strip beside it
                        // while navigating. Bottom right, it slid in and out with Android Auto's zoom buttons, sat on the Mapbox logo,
                        // and went up the side whenever the trip strip needed the room
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!mir) CompositionLocalProvider(LocalDensity provides Density(dens.density * speedScale, dens.fontScale)) { ImmSpeed(engine) }
                            // (allowed to shrink, so on the narrowest tiles it gives way rather than pushing past the edge)
                            if (guiding && carTripAt == "auto" && !tripDocked && !tripCol && !placesOpen) Box(Modifier.weight(1f, fill = false)) { CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { TripCard(engine, actions, alertAlone = alertAlone, fill = false, oneLine = small, buttonsShown = !tile, bar = !slim) } }
                            if (mir) CompositionLocalProvider(LocalDensity provides Density(dens.density * speedScale, dens.fontScale)) { ImmSpeed(engine) }
                        }
                    } else if (guiding && carTripAt == "auto" && !tripDocked && !tripCol && !placesOpen) {
                        // as wide as the turn card above it (with more than a couple of buttons picked for it, it needs its own width)
                        // (Add stop doesn't count: it sits at the end of the route bar, not among the buttons)
                        val sameW = (carTripButtonsOn(engine.prefs) - "stop").size <= 2
                        Box(if (sameW) Modifier.width(turnCardW) else Modifier) {
                            CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { TripCard(engine, actions, alertAlone = alertAlone, fill = sameW, oneLine = small, buttonsShown = !tile, bar = !slim, minW = if (sameW) 0.dp else turnCardW / tripScale) }
                        }
                    }
                }
                // your speed and the limit, bottom right as in the app (clear of Android Auto's zoom buttons); on a small screen where
                // it would run into the cards on the left, it sits above them instead
                // (with some leeway before it moves back down: right on the edge, the cards' width changes with their text, and the
                // speed sign kept jumping up and down between the two places)
                // (Android Auto's buttons are only counted once: in split screen the free part often has them taken out already)
                val columnOut = a != null && (seenWider || (a.top >= aaBtn * 0.8f && wPx - a.right in aaBtn * 0.9f..aaBtn * 1.5f))
                val sideRoom = with(dens) { (left + 16.dp + 34.dp + (if (columnOut && !mir && !portrait) minOf(rightBottom, insR + 6.dp) else rightBottom)).toPx() } + leftColW
                // (by the speedometer standing up, without the coming limits beside it: those go on top of it instead when there's no room.
                // They made it jump up above the trip card, and it stayed there, being wider lying down, JMonkeyy64)
                val needPx = sideRoom + if (speedUpW > 0) speedUpW else speedW
                var crowdedHeld by remember { mutableStateOf(false) }
                val crowdedNow = needPx > wPx
                val roomy = needPx + with(dens) { 48.dp.toPx() } < wPx
                val limitsOnTop = splitView && !portrait && sideRoom + speedUpW + limitsW > wPx
                androidx.compose.runtime.SideEffect { if (crowdedNow) crowdedHeld = true else if (roomy) crowdedHeld = false }
                val crowded = crowdedNow || crowdedHeld
                // Down in the bottom corner, level with the trip card and just left of Android Auto's zoom and re-centre buttons
                // (halfway up the side it looked lost in the middle of the screen)
                // (no route, on half a split screen: the recent places reach down to where the speed stands, so it lies down there too)
                val underTop = !guiding && !crowded && topBlockW > 0 && speedW > 0 && with(dens) { (left + 16.dp).toPx() + farIns.toPx() } + topBlockW + speedW > wPx
                val speedBottom = if (crowded && leftColH > 0) colBottom + with(dens) { leftColH.toDp() } + 10.dp else colBottom
                // right up against the edge of the clear map: Android Auto reports the part of the screen its own buttons leave free,
                // which shrinks while its zoom and re-centre buttons are showing, so the sign sits just beside them then and slides
                // into the corner when they hide (it used to keep a fixed 92dp gap as well, so it sat well in from either)
                // (small screens often aren't told when the buttons hide, nor always when they come back, so it goes by the time since they
                // came up as well, #757. Only on a car screen that has passed on a touch: one worked by a knob may never hide them)
                val aaPx = LocalAaDpPx.current
                val touch = aaTouch
                val freeR = if (portrait || a == null || !touch) insR else with(dens) {
                    com.headunit.launcher.ScreenFit.speedRight(wPx, a.right.toFloat(), a.top.toFloat(), CarButtons.stableRight.toFloat(), aaPx, stripTimed, CarButtons.tileEdge).toDp() }
                val speedEnd by androidx.compose.animation.core.animateDpAsState(if (mir) insL + edge else freeR + 6.dp, tween(280), label = "speedEnd")
                // (Settings > Android Auto > Speed position on the car screen: bottom as always, or up the side, clear of the cards on
                // the left; at the top it sits below Android Auto's own buttons in the top corner)
                // (right up in the corner of the screen, or of the tile in split screen: the visible area Android Auto reports
                // still leaves room for its buttons there, folded away or not, so it isn't gone by here)
                val cornerGap = with(dens) { 12f.toDp() } + 2.dp
                // (split screen, with the app's own Report: only up while Android Auto's buttons are hidden, so right in the corner of the app's part)
                val speedMod = if (speedCorner && ownReport && splitView) Modifier.align(Alignment.TopEnd).padding(end = freeR + 6.dp, start = 34.dp, bottom = bottom,
                        top = with(dens) { com.headunit.launcher.ScreenFit.cardsTop((a?.top ?: 0).toFloat(), aaPx, false).toDp() } + 6.dp)
                    else if (speedCorner) Modifier.align(al(Alignment.TopEnd)).pads(end = if (mir) maxOf(insL, cornerGap) else if (splitView) insR + 6.dp else cornerGap, top = maxOf(if (splitView) insT + 6.dp else cornerGap, sideEnd), start = 34.dp, bottom = bottom)
                    else if (speedTopRight) Modifier.align(al(Alignment.TopEnd)).pads(end = speedEnd, top = if (mir) maxOf(insT + edge, sideEnd) else top + 72.dp, start = 34.dp, bottom = bottom)
                    else Modifier.align(al(Alignment.BottomEnd)).pads(end = speedEnd, bottom = speedBottom, start = 34.dp, top = 20.dp)
                run {
                    val speedFar = !carSpeedLeft && !speedUnderTurn
                    val speedUp = speedTopRight || speedCorner
                    val tall0 = with(dens) { speedHPx.toDp() } + 8.dp
                    val tripFar = guiding && carTripAt != "auto" && !tripDocked && !tripCol && !placesOpen
                    // (under the speed when that's at the top of the same side; above the cards or the speed at the bottom)
                    battery(if (!speedFar || !speedUp) 0.dp else (if (speedCorner) maxOf(cornerGap, sideEnd) else top + 72.dp) + tall0,
                        if (mir) colBottom + with(dens) { leftColH.toDp() } + 8.dp
                        else maxOf(if (speedFar && !speedUp) speedBottom + tall0 else colBottom + 8.dp, if (tripFar) bottom + with(dens) { tripFarH.toDp() } + 8.dp else 0.dp))
                }
                // Card positions (Settings > Android Auto): the trip card in the middle or on the right, along the bottom
                if (tripDocked) Box(
                    Modifier.align(Alignment.BottomStart).padding(start = insL, end = insR, bottom = dockBottom).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) {
                        Box(Modifier.onSizeChanged { dockH = it.height }.onGloballyPositioned { cover(5, it.boundsInRoot()) }) { CoverGone(engine, 5); TripCard(engine, actions, alertAlone = alertAlone, fill = false, oneLine = true, buttonsShown = !tile, docked = true) }
                    }
                }
                if (guiding && carTripAt != "auto" && !tripDocked && !tripCol && !placesOpen) Box(
                    Modifier.align(if (carTripAt == "centre") Alignment.BottomCenter else al(Alignment.BottomEnd))
                        .pads(bottom = bottom, end = if (carTripAt == "right") speedEnd else 0.dp)
                        .onSizeChanged { tripFarH = it.height }
                        // (your arrow goes above it)
                        .onGloballyPositioned { engine.bottomCover = ((vT + vH - it.boundsInRoot().top) / vH).coerceIn(0f, 0.6f).toDouble(); cover(5, it.boundsInRoot()) }
                ) { CoverGone(engine, 5); CompositionLocalProvider(LocalDensity provides Density(dens.density * tripScale, dens.fontScale)) { TripCard(engine, actions, alertAlone = alertAlone, fill = false, oneLine = small, buttonsShown = !tile, bar = !slim) } }
                // Report on its own in that corner, with the speed somewhere else (#916)
                // (level with the turn card when that's only a little lower, mronion212 #935)
                val ownCorner = if (splitView) with(dens) { com.headunit.launcher.ScreenFit.cardsTop((a?.top ?: 0).toFloat(), aaPx, false).toDp() } + 6.dp else cornerGap
                val ownTop = com.headunit.launcher.ScreenFit.levelWith(ownCorner.value, if (showTurn) turnTop.value else Float.NaN).dp
                if (ownReport && !speedCorner && !stripShown && !engine.altListOpen && !CarReportCard.open && engine.simMode == 0 && !placesOpen && !(carDrivingOnly && com.headunit.launcher.car.CarPanel.open))
                    Box(Modifier.align(Alignment.TopEnd).padding(end = if (splitView) freeR + 6.dp else cornerGap, top = ownTop).onGloballyPositioned { cover(6, it.boundsInRoot()) }) {
                        CoverGone(engine, 6)
                        val sz = (if (tile) 44.dp else 52.dp) * buttonScale
                        // (the sound under it while there's a route, where that leaves the speed below it room, em-pi-three #940)
                        val soundFits = this@BoxWithConstraints.maxHeight - ownTop - sz * 2 - 8.dp - (if (carSpeedLeft || speedUnderTurn) bottom else speedBottom + with(dens) { speedHPx.toDp() }) > 12.dp
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OwnReport(actions, sz); if (guiding && soundBtn && soundFits) OwnSound(engine, sz) }
                    }
                // (in the top corner it makes way for Android Auto's buttons, and for the routes box, which opens there)
                if (!carSpeedLeft && !speedUnderTurn && !(speedCorner && !mir && (stripShown || engine.altListOpen))) BoxWithConstraints(speedMod.onSizeChanged { speedHPx = it.height }.onGloballyPositioned { cover(4, it.boundsInRoot()) }.onSizeChanged { val up = speedTopRight || speedCorner; speedW = if (up) 0 else it.width; farSpeedH = if (up) 0 else it.height; farSpeedW = it.width }) {
                    CoverGone(engine, 4)
                    val availableFit = minOf(1f, (maxWidth.value / 220f).coerceAtLeast(0.25f), (maxHeight.value / 150f).coerceAtLeast(0.25f))
                    val fittedScale = requestedSpeedScale * availableFit * (if (tile) 0.7f else if (short) 0.85f else 1f)
                    val lying = (crowded || underTop) && !speedCorner && !speedTopRight
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompositionLocalProvider(LocalDensity provides Density(dens.density * fittedScale, dens.fontScale), LocalSpeedAtTop provides (speedCorner || speedTopRight),
                        LocalSpeedRoom provides SpeedRoom(limitsOnTop, { if (!lying) speedUpW = it }, { limitsW = it }),
                        // (Horizon: squeezed above the trip card, it lies down, so it keeps off the turn card)
                        LocalDockSpeed provides (if (lying) 2 else 0)) { Box(Modifier.onSizeChanged { speedOnlyH = it.height }) { ImmSpeed(engine) } }
                    if (speedCorner && ownReport && engine.simMode == 0 && !CarReportCard.open) {
                        val sz = (if (tile) 44.dp else 52.dp) * buttonScale
                        OwnReport(actions, sz)
                        if (guiding && soundBtn && this@BoxWithConstraints.maxHeight > with(dens) { speedOnlyH.toDp() } + sz * 2 + 28.dp) OwnSound(engine, sz)
                    }
                    }
                }
            }
        }

        // before setting off: the destination, the route choices and the Start bar that starts by itself after 10 s. As in the app: a card at
        // the top left with the routes one under another and the map beside it (across the bottom, side by side, it covered the very
        // routes to choose from); on a tall screen, along the bottom
        if (previewing) {
            // Android Auto's own buttons along the top are wide here (words, not pictures): where the card would reach them it goes below,
            // and moves up once they have hidden. Their size is worked out from their words, in Android Auto's dp
            val aaPx = LocalAaDpPx.current
            val titles = listOfNotNull(L.t(if (engine.demoNext) "Start demo drive" else "Start"), if (engine.prefs.b(PreferenceKeys.DEMO, false)) L.t("Demo") else null,
                if (engine.routes.size > 1) L.t("Next route") else null, L.t("Cancel"))
            val stripPx = com.headunit.launcher.ScreenFit.stripWidth(titles) * aaPx
            val room = with(dens) { (if (splitView && a != null) a.width() else wPx.toInt()).toDp() }
            val cardW = if (portrait) room else minOf(turnCardW, room * 0.6f)
            val meets = aaPx <= 0f || with(dens) { (left + cardW).toPx() } > (a?.right?.toFloat() ?: wPx) - stripPx
            val cardTop by androidx.compose.animation.core.animateDpAsState(if (portrait || !meets || mir) topTarget else maxOf(topTarget, insT + 4.dp), tween(300), label = "routesTop")
            val report0: Modifier = Modifier.onGloballyPositioned { q ->
                val was = engine.panelAt(0); report(0, q.boundsInRoot()); val now = engine.panelAt(0)
                // (the routes on the map are fitted beside the card, again when it turns out a different size)
                if ((if (portrait) kotlin.math.abs(was[1] - now[1]) else if (mir) kotlin.math.abs(was[0] - now[0]) else kotlin.math.abs(was[2] - now[2])) > 0.02f) engine.refitPreview()
            }
            Box((if (tall) Modifier.align(al(Alignment.BottomStart)).pads(start = left, top = top, bottom = bottom).width(turnCardW)
                else if (portrait) Modifier.align(Alignment.BottomCenter).padding(start = left, end = rightBottom, top = top, bottom = bottom)
                else Modifier.align(al(Alignment.TopStart)).pads(start = left, top = cardTop, bottom = bottom).width(cardW)).then(report0)) {
                // ("Card size" covers the route cards too)
                CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale, dens.fontScale)) { CarRoutePreview(engine) }
            }
        }

        // working out a route: a small spinner at the top, as in the app
        AnimatedVisibility(engine.busy, modifier = Modifier.align(Alignment.TopCenter).padding(top = top + (if (portrait) below else 0.dp)),
            enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.size(48.dp).panel(6.dp, androidx.compose.foundation.shape.CircleShape, c.surface), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(Modifier.size(26.dp), color = c.accent, strokeWidth = 3.dp)
            }
        }

        // the GPS gone (a tunnel, a car park): said here too, where a warning pops up (a warning comes first)
        if ((engine.deadReckoning || engine.gpsLost) && (alert == null || alertOnTrip) && !engine.busy && !previewing && !altsOpen && !searching && !settingsOpen && engine.arrival == null)
            DeadReckoningChip(alertMod, engine.deadReckoning)

        // Other routes (the round button among Android Auto's): the routes box, as in the app, with each way's time, when it
        // gets there and how it compares; tap one to switch. It was only ever drawn on the phone, so on the car screen the button
        // just zoomed the map out to the grey routes. On the right, under Android Auto's buttons and beside its zoom buttons;
        // drawn smaller when it's taller than the room there (as the arrival card is)
        if (altsOpen) {
            // Fit the route-choice panel to the car screen; the list can still scroll if several routes need more room.
            val boxTop = if (portrait) top + below else insT + 6.dp
            val room = (maxHeight - boxTop - bottom).coerceAtLeast(1.dp)
            // This is the Android Auto route-choice panel: follow the car-card size setting,
            // then shrink further on narrow or short displays so it doesn't cover the map.
            val routesFit = minOf(1f, maxWidth.value / 520f, room.value / 460f).coerceIn(0.68f, 1f)
            Box(Modifier.align(Alignment.TopEnd).padding(end = insR + 8.dp, top = boxTop, bottom = bottom)) {
                CompositionLocalProvider(LocalDensity provides Density(dens.density * cardScale * routesFit, dens.fontScale)) {
                    RoutesBox(engine, Modifier.heightIn(max = room), maxH = room)
                }
            }
        }

        // the arrival summary
        val arr = engine.arrival
        // (drawn smaller when it's taller than the screen: on a short car screen it ran off the bottom, squashing "Nearest
        // parking" and losing the buttons. It's measured at its own height, and the scale that makes that fit is used)
        if (arr != null) {
            // (only ever grows while one summary is up: drawn smaller, its lines had more room and fewer of them wrapped, so it measured shorter,
            // was drawn bigger, wrapped again, and flickered between the two, #937)
            var arrH by remember(arr, maxWidth) { mutableStateOf(0f) }
            // (an average speed check still being driven keeps its line, under the card: it went with the turn card, #486)
            val avgStrip = engine.avgInfo?.let { !it.ahead } == true
            val room = (maxHeight - top - bottom - (if (avgStrip) 64.dp else 0.dp)).coerceAtLeast(1.dp)
            val fit = if (arrH > 0f) (room.value / arrH).coerceIn(0.5f, 1f) else 1f
            // (top left, where the turn card was, on a wide screen; along the bottom of a tall one)
            Box(Modifier.align(if (tall) al(Alignment.BottomStart) else if (portrait) Alignment.BottomCenter else al(Alignment.TopStart)).pads(start = left, end = rightBottom, top = top, bottom = bottom).then(if (tall) Modifier.width(turnCardW) else Modifier)
                // (your arrow keeps clear of it too: it was under it on a short screen)
                .onGloballyPositioned { if (portrait) engine.bottomCover = ((vT + vH - it.boundsInRoot().top) / vH).coerceIn(0f, 0.6f).toDouble() else report(0, it.boundsInRoot()) }) {
                CompositionLocalProvider(LocalDensity provides Density(dens.density * fit, dens.fontScale)) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // (its height in this screen's dp at full size, whatever scale it's drawn at now)
                    ArrivalCard(engine, arr, Modifier.wrapContentHeight(unbounded = true, align = Alignment.Top).onSizeChanged { val h = it.height / dens.density / fit; if (h > arrH * 1.02f) arrH = h }, compact = small)
                    if (avgStrip) AvgCheckStrip(engine)
                  }
                }
            }
        }
    } }
}

/** A faster route turned up while driving: switch or keep, as in the app. */
@Composable
private fun FasterCard(engine: NavEngine, modifier: Modifier) {
    val fr = engine.faster ?: return
    val c = LocalVw.current
    Row(
        modifier.panel(10.dp, RoundedCornerShape(24.dp), c.surface).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Good.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Route, null, tint = Good, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f, fill = false)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("Faster route found"), Modifier.weight(1f, fill = false), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (com.headunit.launcher.EcoPolicy.leaf(fr.route)) EcoLeaf(18.dp)
            }
            Text(L.t("Saves about {0} min", fr.savedMin) + (fr.batDiff?.let { " · " + com.headunit.launcher.EvText.diff(it) } ?: ""), color = Good, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        }
        Box(Modifier.carTap("faster-yes") { engine.acceptFaster() }) { ImmPill(L.t("Switch"), {}, filled = true) }
        Box(Modifier.carTap("faster-no") { engine.dismissFaster() }) { ImmPill(L.t("Keep"), {}) }
    }
}

/** Voice guidance: tap for all / alerts only / off (as the app's sound button). */
@Composable
private fun SoundPill(engine: NavEngine) {
    val c = LocalVw.current
    val sm = engine.prefs.i(PreferenceKeys.SOUND_MODE, if (engine.prefs.b(PreferenceKeys.VOICE, true)) 0 else 2).coerceIn(0, 3)
    Row(
        Modifier.height(46.dp).panel(6.dp, RoundedCornerShape(23.dp), c.surface).carTap("sound") { engine.cycleSound() }.padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = when (sm) { 0, 3 -> c.accent; 1 -> Warn; else -> Bad }
        Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(
                when (sm) { 0 -> androidx.compose.material.icons.Icons.Rounded.VolumeUp; 1 -> androidx.compose.material.icons.Icons.Rounded.NotificationsActive; 3 -> androidx.compose.material.icons.Icons.Rounded.MusicNote; else -> androidx.compose.material.icons.Icons.Rounded.VolumeOff },
                null, tint = tint, modifier = Modifier.size(18.dp),
            )
        }
        Text(L.t(when (sm) { 0 -> "Sound on"; 1 -> "Alerts only"; 3 -> "Chimes for turns"; else -> "Muted" }), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
    }
}

/** The trip card standing up: time left, arrival and distance one under the other, then the button that ends the route (Android
 *  Auto's split screen with Trip card in split screen on "Column on the left"). */
@Composable
private fun TripColumn(engine: NavEngine, showEnd: Boolean = true) {
    val e = engine.eta ?: return
    val c = LocalVw.current
    val dc = if (e.noLive) c.text else delayTint(e.delayMin, c.surface)
    Column(Modifier.panel(10.dp, RoundedCornerShape(18.dp), c.surface).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(Geo.fmtDur(e.secs), color = dc, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(e.arrive, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(Geo.fmtDist(e.dist, engine.imperial), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        if (!carDrivingOnly) LiveFuelLine(engine, column = true)
        if (showEnd && "end" in carTripButtonsOn(engine.prefs)) {
            val sz = 34.dp * carButtonScale(engine)
            Box(Modifier.padding(top = 6.dp).size(sz).clip(carShape(sz)).background(Bad).carTap("end") { engine.endRoute() }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(sz * 0.52f))
            }
        }
    }
}

/** Time left, arrival, distance and the route bar, with the sound button and the red button that ends the route.
 *  [fill]: across the width, compact (tall screens). [docked]: a bar on the bottom edge (Android Auto's split screen).
 *  [bar]: the route bar over the one-line strip too (a short car screen: the progress along the route as in the app, without
 *  the labels under the figures, which were too much on a small screen). */
@Composable
private fun TripCard(engine: NavEngine, actions: CarActions, fill: Boolean, alertAlone: Boolean = false, oneLine: Boolean = false, buttonsShown: Boolean = true, docked: Boolean = false, bar: Boolean = false, minW: androidx.compose.ui.unit.Dp = 0.dp) {
    // as wide as the turn card however big it's set: everything on it a little smaller when it wouldn't fit across, so the arrival
    // time and the distance are never cut off (lucslav #662)
    val dens = LocalDensity.current
    var fit by remember { mutableStateOf(1f) }
    CompositionLocalProvider(LocalDensity provides Density(dens.density * fit, dens.fontScale)) {
        TripCardBody(engine, actions, fill, alertAlone, oneLine, buttonsShown, docked, bar, minW) { share -> fit = com.headunit.launcher.ScreenFit.tripFit(fit, share) }
    }
}

/** [onFit]: told how the room across compares with what the figures, Add stop and End need (1 = just enough). */
@Composable
private fun TripCardBody(engine: NavEngine, actions: CarActions, fill: Boolean, alertAlone: Boolean, oneLine: Boolean, buttonsShown: Boolean, docked: Boolean, bar: Boolean, minW: androidx.compose.ui.unit.Dp, onFit: (Float) -> Unit) {
    val demo = LocalTripDemo.current
    val e = demo ?: engine.eta ?: return
    val c = LocalVw.current
    val dc = if (e.noLive) c.text else delayTint(e.delayMin, c.surface)
    // the card is as wide as its figures and buttons (at least 400dp), never the whole screen: the figures used to share a row that
    // was told to fill the space, so on a very wide car screen the card stretched right across and its sound and end buttons ended
    // up under Android Auto's own buttons on the right. The route bar is set to the row's measured width (it can't be asked for
    // its natural width).
    var rowW by remember { mutableStateOf(0) }
    val dens = LocalDensity.current
    val w = if (fill) Modifier.fillMaxWidth() else Modifier.width(if (rowW > 0) with(dens) { rowW.toDp() } else 400.dp)
    // ([docked]: sitting on the bottom edge of the screen, so only its top corners are rounded)
    // (Horizon's card has a set width: the turn card's, or about 400 dp when it's in the middle or on the right)
    val outer = if (fill) Modifier.fillMaxWidth() else if (c.dock && !oneLine) Modifier.width(maxOf(minW, minOf(400.dp, LocalCarWidth.current * 0.5f))) else Modifier.widthIn(min = minW)
    Column(outer.panel(10.dp, if (docked) RoundedCornerShape(topStart = Look.CARD, topEnd = Look.CARD) else Look.CardShape,
        // (docked on the bottom edge it sits over the road's name on the map: solid there even with glass panels on, or the
        // name showed through its figures)
        if (docked) c.surface.copy(alpha = 1f) else c.surface)) {
        // a slim bar: the full-height one took up nearly half the card
        // Add stop sits at its far end, in the height the bar already takes, so the card is no wider for it (among the buttons it
        // pushed the card out over the road ahead); with no bar it goes with the other buttons
        val onTrip = if (buttonsShown) carTripButtonsOn(engine.prefs) else emptySet()
        val barShown = (if (demo != null) engine.prefs.b(PreferenceKeys.ROUTEBAR, true) else engine.showRouteBar) && (!oneLine || bar)
        // (an example has no route: a plain line with some of it done, in the route bar's place)
        val routeBar: @Composable (Modifier, Boolean, Boolean) -> Unit = { m, thin, line ->
            if (demo == null) RouteBar(engine, m, thin = thin, line = line)
            else Box(m.padding(vertical = 4.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.tile)) { Box(Modifier.fillMaxWidth(0.35f).fillMaxHeight().background(c.accent)) }
        }
        // (Horizon: the plain progress line with your arrow on it, and Add stop beside End)
        val dock = c.dock && !oneLine
        val pinOnBar = barShown && "stop" in onTrip && !dock
        // "Faster route found" across the top of the card (it was a box of its own floating above it)
        // (roadworks already have their line on the turn card; only whether there is a turn is read here, not its distance)
        val turnUp by remember { derivedStateOf { engine.turn != null } }
        if (dock && demo == null) DockAlertStrip(engine, car = true, hide = turnUp && engine.incidentAhead?.label == "Roadworks" && engine.alert?.kind == "incident" && engine.alert?.text?.startsWith(L.t("Roadworks")) == true)
        // ([alertAlone]: no room for both on a tiny split screen, so the warning takes the card's place for the few seconds it's up)
        if (dock && alertAlone && engine.alert != null) return@Column
        if (demo == null) FasterStrip(engine, if (dock) Modifier.fillMaxWidth() else w)
        if (dock) { if (barShown) routeBar(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 9.dp), false, true) }
        else if (pinOnBar) Row(w.padding(start = 16.dp, end = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            routeBar(Modifier.weight(1f), true, false)
            Box(Modifier.padding(start = 8.dp).size(32.dp).clip(carShape(32.dp)).background(c.line).carTap("tripstop") { actions.stops() },
                contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.AddLocationAlt, L.t("Add stop"), tint = c.text, modifier = Modifier.size(19.dp))
            }
        } else if (barShown) routeBar(w.padding(start = 16.dp, end = 16.dp, top = 6.dp), true, false)
        // stops on the way: the next one and when you get there, over the figures for the whole trip (tap for the stops card)
        val nextStop = if (demo != null) null else engine.via.firstOrNull()
        if (nextStop != null) Row((if (dock) Modifier.fillMaxWidth() else w).carTap("trip-stop") { actions.stops() }.padding(start = 16.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val n = engine.via.size
            // (sized from the text, so it grows with Text size instead of the number spilling out of it)
            Box(Modifier.size(with(LocalDensity.current) { 22.sp.toDp() }).clip(androidx.compose.foundation.shape.CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                Text(if (n > 1) "$n" else "1", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(nextStop.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp))
            engine.stopEtas.firstOrNull { it.place === nextStop }?.let { s ->
                Text(s.arrive + " · " + Geo.fmtDur(s.secs), color = Good, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        val end: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { sz ->
            // end the route, as in the app
            Box(Modifier.size(sz).clip(carShape(sz)).background(if (dock) DockRed else Bad).carTap("end") { engine.endRoute() }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, L.t("End"), tint = Color.White, modifier = Modifier.size(sz * 0.52f))
            }
        }
        // sound: tap for all / alerts only / off, as the app's sound button; lit up in its colour unless it's fully on
        val sound: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { sz ->
            val sm = engine.prefs.i(PreferenceKeys.SOUND_MODE, if (engine.prefs.b(PreferenceKeys.VOICE, true)) 0 else 2).coerceIn(0, 3)
            val tint = when (sm) { 0, 3 -> c.sub; 1 -> Warn; else -> Bad }
            Box(Modifier.size(sz).clip(if (c.dock) carShape(sz) else androidx.compose.foundation.shape.CircleShape).background(if (sm == 0 || sm == 3) c.line else tint.copy(alpha = 0.22f))
                .carTap("sound") { engine.cycleSound() }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(engine.soundIcon(), null, tint = if (sm == 0 || sm == 3) c.text else tint, modifier = Modifier.size(sz * 0.52f))
            }
        }
        val stats: @Composable androidx.compose.foundation.layout.RowScope.(Boolean) -> Unit = { share ->
            // ([share]: a set width (as wide as the turn card), split evenly, each figure's text shrinking to fit its part: spread out
            // with nothing between them, they ran into each other when the card was narrow, "19:206.2 …")
            // (each figure keeps its own width, up to its share, so they sit together at the start of the card with a gap between, #507)
            val m = if (share) Modifier.weight(1f, fill = false) else Modifier
            CarStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) "+${e.delayMin} min" else L.t("left"), dc, m, share)
            CarStat(e.arrive, L.t("arrive"), c.text, m, share)
            CarStat(Geo.fmtDist(e.dist, engine.imperial), L.t("to go"), c.text, m, share)
            (if (demo != null) null else engine.evCardPct())?.let { p -> CarStat("$p%", L.t("on arrival") + (if (engine.evHasLearned) " · " + L.t("learned") else ""), if (p < 10) Bad else if (p < 20) Warn else Good, m, share) }
        }
        // the whole route, and other routes (as in the app): Android Auto has no room left for them among its own buttons
        val small: @Composable (androidx.compose.ui.graphics.vector.ImageVector, String, () -> Unit, androidx.compose.ui.unit.Dp) -> Unit = { icon, id, act, sz ->
            Box(Modifier.size(sz).clip(carShape(sz)).background(c.line).carTap(id, act), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(icon, null, tint = c.text, modifier = Modifier.size(sz * 0.52f))
            }
        }
        // only the buttons chosen (Settings > Android Auto > Buttons on the trip card), at the size chosen there; with fewer of them
        // the card is narrower and leaves more of the map clear
        val on = if (pinOnBar) onTrip - "stop" else onTrip
        // Horizon, as on the phone and head unit: the time left big, arrival and distance beside it, Add stop and End at the far end, and
        // any other buttons picked for the card in a row under them
        if (dock) {
            val sz = 50.dp * (when (engine.prefs.s(PreferenceKeys.CAR_TRIP_BTN_SIZE, "normal")) { "large" -> 1.25f; "xl" -> 1.5f; else -> 1f }) * carButtonScale(engine)
            // the other buttons go beside End while they fit, and only then in a row of their own under it (just Search on its own line made
            // the card a third taller, fahadfadi #743). The room is worked out from the figures' own width, which doesn't depend on the buttons
            val rest = on - "stop" - "end"
            var topW by remember { mutableStateOf(0) }; var figsW by remember { mutableStateOf(0) }; var endW by remember { mutableStateOf(0) }
            // (in dp, so a width measured at one size of the card still holds at the next: mixing the two had it changing size for ever)
            var figsDp by remember { mutableStateOf(0f) }; var endDp by remember { mutableStateOf(0f) }
            val inTop = rest.isNotEmpty() && topW > 0 && figsW > 0 && with(dens) {
                topW - 30.dp.toPx() - figsW - (if ("end" in on) endW + 8.dp.toPx() else 0f) - (rest.size + (if ("stop" in on) 1 else 0)) * (sz + 8.dp).toPx() >= 0f }
            // (just short of the room: all the buttons a little smaller, with a cross for End, rather than a line of their own under it)
            val slim = if (inTop || rest.isEmpty() || topW == 0 || figsW == 0) 0.dp else with(dens) {
                val n = rest.size + (if ("stop" in on) 1 else 0) + (if ("end" in on) 1 else 0)
                minOf(sz, ((topW - figsW * 0.86f).toDp() - 30.dp) / n - 8.dp).let { if (it >= 40.dp) it else 0.dp } }
            val oneRow = inTop || slim > 0.dp
            val bs = if (slim > 0.dp) slim else sz
            if (fill && topW > 0 && figsDp > 0f) androidx.compose.runtime.SideEffect {
                val need = figsDp * 0.86f + 30f + (if ("stop" in on) sz.value + 8f else 0f) + (if ("end" in on) endDp + 8f else 0f)
                onFit(topW / (need * dens.density))
            }
            val restButtons: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { s2 ->
                if ("overview" in rest) small(androidx.compose.material.icons.Icons.Rounded.ZoomOutMap, "overview", { engine.overview() }, s2)
                if ("routes" in rest) small(androidx.compose.material.icons.Icons.Rounded.AltRoute, "altroutes", { engine.findAlternatives() }, s2)
                if ("sound" in rest) sound(s2)
                if ("search" in rest) small(androidx.compose.material.icons.Icons.Rounded.Search, "tripsearch", { actions.search() }, s2)
                if ("report" in rest) small(androidx.compose.material.icons.Icons.Rounded.Campaign, "tripreport", { if (carDrivingOnly) actions.report() else CarReportCard.open = !CarReportCard.open }, s2)
            }
            Row(Modifier.fillMaxWidth().onSizeChanged { if (it.width != topW) topW = it.width }.padding(start = 18.dp, end = 12.dp, top = if (barShown) 5.dp else 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // (wider than the room left: the whole row of figures a little smaller, to 70% at most, rather than its end cut off, #758)
                var roomW by remember { mutableStateOf(0) }
                Row(Modifier.weight(1f).clipToBounds().onSizeChanged { if (it.width != roomW) roomW = it.width }.carTap("trip-figs") { actions.stops() }.wrapContentWidth(Alignment.Start, unbounded = true)
                    .graphicsLayer { val k = if (figsW > 0 && roomW in 1 until figsW) (roomW.toFloat() / figsW).coerceAtLeast(0.7f) else 1f; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }.onSizeChanged { figsDp = it.width / dens.density; if (it.width != figsW) figsW = it.width }, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    DockFigures(e.arrive, Geo.fmtDur(e.secs), Geo.fmtDist(e.dist, engine.imperial), e.delayMin, e.noLive, car = true, noSignal = e.noSignal)
                    (if (demo != null) null else engine.evCardPct())?.let { p -> CarStat("$p%", L.t("on arrival"), if (p < 10) Bad else if (p < 20) Warn else Good) }
                }
                if ("stop" in on) Box(Modifier.size(bs).clip(carShape(bs)).background(c.tile).carTap("tripstop") { actions.stops() }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.AddLocationAlt, L.t("Add stop"), tint = c.accent, modifier = Modifier.size(bs * 0.52f))
                }
                if (oneRow) restButtons(bs)
                if ("end" in on && slim > 0.dp) end(bs)
                else if ("end" in on) {
                    val word = L.t("End")
                    Box(Modifier.onSizeChanged { endDp = it.width / dens.density; if (it.width != endW) endW = it.width }.height(sz).widthIn(min = sz).clip(carShape(sz)).background(DockRed).carTap("end") { engine.endRoute() }.padding(horizontal = if (word.length > 5) 0.dp else 14.dp), contentAlignment = Alignment.Center) {
                        // (a longer word for it: the cross, as it pushed the arrival time off the card)
                        if (word.length > 5) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(sz * 0.48f))
                        else Text(word, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
            if (rest.isNotEmpty() && !oneRow) BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 9.dp)) {
                val s2 = minOf(sz * 0.88f, (maxWidth - 8.dp * (rest.size - 1)) / rest.size)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { restButtons(s2) }
            }
            if (!carDrivingOnly && demo == null) LiveFuelLine(engine, Modifier.padding(start = 18.dp, end = 12.dp, top = 6.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
            return@Column
        }
        // a short screen or a split-screen tile: one line, the figures without their labels, then the buttons kept
        if (oneLine) {
            val grow1 = (when (engine.prefs.s(PreferenceKeys.CAR_TRIP_BTN_SIZE, "normal")) { "large" -> 1.25f; "xl" -> 1.5f; else -> 1f }) * carButtonScale(engine)
            // (measured, so the route bar over it can be made the same width)
            Row((if (fill) Modifier.fillMaxWidth() else Modifier).onSizeChanged { if (it.width != rowW) rowW = it.width }.padding(start = 14.dp, end = if (on.isEmpty()) 14.dp else 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val sz = 36.dp * grow1
                // (the figures open the stops card)
                Row(Modifier.carTap("trip-figs") { actions.stops() }, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Geo.fmtDur(e.secs), color = dc, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text(e.arrive, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text(Geo.fmtDist(e.dist, engine.imperial), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                // (across a set width, the buttons go to the far end)
                if (fill) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                // (just the one that ends the route, unless others are picked in Settings > Android Auto > Buttons on the trip card)
                if (on.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if ("overview" in on) small(androidx.compose.material.icons.Icons.Rounded.ZoomOutMap, "overview", { engine.overview() }, sz)
                    if ("routes" in on) small(androidx.compose.material.icons.Icons.Rounded.AltRoute, "altroutes", { engine.findAlternatives() }, sz)
                    if ("sound" in on) sound(sz)
                    if ("stop" in on) small(androidx.compose.material.icons.Icons.Rounded.AddLocationAlt, "tripstop", { actions.stops() }, sz)
                    if ("search" in on) small(androidx.compose.material.icons.Icons.Rounded.Search, "tripsearch", { actions.search() }, sz)
                    if ("report" in on) small(androidx.compose.material.icons.Icons.Rounded.Campaign, "tripreport", { if (carDrivingOnly) actions.report() else CarReportCard.open = !CarReportCard.open }, sz)
                    if ("end" in on) end(sz)
                }
            }
            return@Column
        }
        val grow = (when (engine.prefs.s(PreferenceKeys.CAR_TRIP_BTN_SIZE, "normal")) { "large" -> 1.25f; "xl" -> 1.5f; else -> 1f }) * carButtonScale(engine)
        val buttons: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { base ->
            val sz = base * grow
            if ("overview" in on) small(androidx.compose.material.icons.Icons.Rounded.ZoomOutMap, "overview", { engine.overview() }, sz)
            if ("routes" in on) small(androidx.compose.material.icons.Icons.Rounded.AltRoute, "altroutes", { engine.findAlternatives() }, sz)
            if ("sound" in on) sound(sz)
            // add a stop: the stops card (the phone's pin button), with fuel and the like along the route one tap away
            if ("stop" in on) small(androidx.compose.material.icons.Icons.Rounded.AddLocationAlt, "tripstop", { actions.stops() }, sz)
            // search while navigating: a stop on the way, or somewhere else to go
            if ("search" in on) small(androidx.compose.material.icons.Icons.Rounded.Search, "tripsearch", { actions.search() }, sz)
            if ("report" in on) small(androidx.compose.material.icons.Icons.Rounded.Campaign, "tripreport", { if (carDrivingOnly) actions.report() else CarReportCard.open = !CarReportCard.open }, sz)
            if ("end" in on) end(sz)
        }
        if (fill) Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).carTap("trip-figs") { actions.stops() }, horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) { stats(true) }
            if (on.isNotEmpty()) Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { buttons(36.dp) }
        // three buttons or more: the figures on top and the buttons in a row under them, so the card stays narrow and the road
        // and the street name under the arrow stay clear (one long row ran right across the bottom of the screen, by email)
        } else if (on.size >= 3) Column(Modifier.width(IntrinsicSize.Max).widthIn(min = maxOf(250.dp, minW)).onSizeChanged { if (it.width != rowW) rowW = it.width }
            .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().carTap("trip-figs") { actions.stops() }, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) { stats(false) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { buttons(40.dp) }
        } else Row(Modifier.widthIn(min = if ((on - "stop").size >= 3) minOf(400.dp, LocalCarWidth.current * 0.45f) else 0.dp).onSizeChanged { if (it.width != rowW) rowW = it.width }.padding(start = 16.dp, end = 10.dp, top = 4.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.carTap("trip-figs") { actions.stops() }, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) { stats(false) }
            if (on.isNotEmpty()) Row(Modifier.padding(start = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { buttons(40.dp) }
        }
        // what the trip has cost so far (#316; not on the one-line card of a short screen)
        if (!oneLine && !carDrivingOnly && demo == null) LiveFuelLine(engine, Modifier.padding(start = 16.dp, end = 12.dp, bottom = 8.dp))
    }
}

/** Settings > Android Auto > Button size, for the round buttons the app draws on the car screen. */
private fun carButtonScale(engine: NavEngine): Float = engine.prefs.i(PreferenceKeys.CAR_BUTTON_SIZE, 100).coerceIn(50, 150) / 100f

/** A figure on the car trip card, with a label big enough to read at a glance (the app's own labels were tiny on a car screen). */
@Composable
private fun CarStat(value: String, label: String, color: Color, modifier: Modifier = Modifier, fit: Boolean = false) {
    val c = LocalVw.current
    Column(modifier) {
        // ([fit]: shrinks a little, down to 15sp, to fit a narrow share of the card, before it would ever be cut short)
        if (fit) androidx.compose.foundation.text.BasicText(value, style = androidx.compose.ui.text.TextStyle(color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 15.sp, maxFontSize = 22.sp, stepSize = 1.sp))
        else Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(label, color = c.sub, fontSize = 15.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

/** One hazard along the bottom of the car turn card: its road sign, what it is and how far. */
@Composable
private fun CarHazardLine(kind: String, label: String, dist: String, left: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AlertSign(com.headunit.launcher.AlertInfo(kind, label), 22.dp)
        Text(hazardLineText(label, dist, left), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
    }
}

/** The shape of the app's own buttons on the car screen: round, or Horizon's rounded squares. */
@Composable
private fun carShape(size: Dp): androidx.compose.ui.graphics.Shape = if (LocalVw.current.dock) RoundedCornerShape(size * 0.34f) else btnShape(LocalVw.current.rich, size)

/** A round button like the app's (sound and so on), tappable on the car screen. */
@Composable
private fun ImmRound(icon: androidx.compose.ui.graphics.vector.ImageVector, id: String, action: () -> Unit, modifier: Modifier) {
    val c = LocalVw.current
    Box(modifier.size(52.dp).panel(6.dp, carShape(52.dp), c.surface).carTap(id, action), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(icon, null, tint = c.text, modifier = Modifier.size(24.dp))
    }
}

/**
 * The app's own strip of buttons on the car screen, on the side away from the cards ([CarButtons.side]): the whole route, other routes and Report
 * while navigating; Report and Places (and the voice, in the Google Play edition) otherwise. No taller than [room].
 */
@Composable
private fun SideButtons(engine: NavEngine, actions: CarActions, guiding: Boolean, room: Dp, reportOnly: Boolean = false) {
    val c = LocalVw.current
    val list = if (reportOnly) listOf("report") else if (guiding) listOf("overview", "routes", "report")
        else listOfNotNull(if (carDrivingOnly && engine.prefs.b(PreferenceKeys.CAR_SOUND_BTN, true)) "sound" else null, "report", "places")
    val sz = ((room - 8.dp) / list.size).coerceIn(38.dp, 54.dp)
    Column(Modifier.panel(6.dp, RoundedCornerShape((sz + 8.dp) / 2), c.surface).padding(4.dp)) {
        for (id in list) Box(Modifier.size(sz).carTap("side-$id") { when (id) {
            "overview" -> engine.overview()
            "routes" -> engine.findAlternatives()
            "report" -> actions.report()
            "places" -> actions.places()
            else -> engine.cycleSound()
        } }, contentAlignment = Alignment.Center) {
            if (id == "sound") androidx.compose.material3.Icon(engine.soundIcon(), null, tint = c.text, modifier = Modifier.size(sz * 0.5f))
            else androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(when (id) {
                "overview" -> com.headunit.launcher.R.drawable.ic_car_overview
                "routes" -> com.headunit.launcher.R.drawable.ic_car_altroute
                "report" -> com.headunit.launcher.R.drawable.ic_car_report
                else -> com.headunit.launcher.R.drawable.ic_car_star
            }), null, tint = if (id == "report") DockAmberBtn else c.text, modifier = Modifier.size(sz * 0.5f))
        }
    }
}

/** Report as on the phone, white on orange, where Android Auto's own would stay up in black or white (#886, #916). */
@Composable
private fun OwnReport(actions: CarActions, size: Dp) {
    Box(Modifier.size(size).panel(6.dp, androidx.compose.foundation.shape.CircleShape, Color(0xFFF28C28)).carTap("own-report") { actions.report() }, contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(com.headunit.launcher.R.drawable.ic_car_report), null, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}

/** And the sound, under it during a route: each tap goes on to the next ([NavEngine.cycleSound], #940). */
@Composable
private fun OwnSound(engine: NavEngine, size: Dp) {
    val c = LocalVw.current
    Box(Modifier.size(size).panel(6.dp, androidx.compose.foundation.shape.CircleShape, c.surface).carTap("own-sound") { engine.cycleSound() }, contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(engine.soundIcon(), null, tint = c.text, modifier = Modifier.size(size * 0.48f))
    }
}

/** Report's orange, clear on both the light and the dark cards. */
private val DockAmberBtn = Color(0xFFF08C00)

private fun NavEngine.soundIcon(): androidx.compose.ui.graphics.vector.ImageVector = when (prefs.i(PreferenceKeys.SOUND_MODE, if (prefs.b(PreferenceKeys.VOICE, true)) 0 else 2).coerceIn(0, 3)) {
    0 -> androidx.compose.material.icons.Icons.Rounded.VolumeUp
    1 -> androidx.compose.material.icons.Icons.Rounded.NotificationsActive
    3 -> androidx.compose.material.icons.Icons.Rounded.MusicNote
    else -> androidx.compose.material.icons.Icons.Rounded.VolumeOff
}

/** The route choice as the app has it: the destination, the routes one under another with the chosen one outlined, then Start (or wait
 *  10 s). With little height each route is two lines instead of three, and past that they scroll, so Start is always there. */
@Composable
private fun CarRoutePreview(engine: NavEngine) {
    val c = LocalVw.current
    val rs = engine.routes.take(3)
    if (rs.isEmpty()) return
    val progress = remember { Animatable(0f) }
    val autoStart = engine.prefs.b(PreferenceKeys.AUTO_START_ROUTE, true)
    val countdownSeconds = engine.prefs.i(PreferenceKeys.AUTO_START_SECONDS, 10).coerceIn(3, 30)
    // (setting the battery starts the countdown again, so the trip doesn't set off half way through)
    var battTaps by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(engine.active, engine.routes, autoStart, countdownSeconds, engine.voiceHold, battTaps) {
        progress.snapTo(0f)
        if (!autoStart || engine.voiceHold) return@LaunchedEffect
        progress.animateTo(1f, tween(countdownSeconds * 1000, easing = LinearEasing))
        if (engine.previewing) engine.beginNavigation()
    }
    val fmt = com.headunit.launcher.Clock.format()
    val baseMs = if (engine.departAtMs > 0) engine.departAtMs else System.currentTimeMillis()
    // roughly what the route costs in fuel (or charging), from Settings › Fuel, as on the phone (pc4096: it wasn't on Android Auto)
    val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    val mpg = engine.prefs.s(if (ev) "evmpk" else "fuelmpg", "").toDoubleOrNull()?.takeIf { it > 0 }
    val ppl = pricePence(engine.prefs.s(if (ev) "evppk" else "fuelppl", ""), ev, engine.prefs)
    // "Demo" (with the demo drive switched on in Settings): the countdown or Start then begins this trip as a demo drive
    val demoOn = engine.prefs.b(PreferenceKeys.DEMO, false) && !carDrivingOnly
    // a clean air or low emission zone on the way (a charge may apply), with Avoid zones, as in the app; then the weather along
    // the route ([withWeather]: left off on a small screen)
    val extras: @Composable (Boolean) -> Unit = { withWeather ->
        val z = engine.routeZones
        if (z.isNotEmpty()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Warn.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Eco, null, tint = Warn, modifier = Modifier.size(18.dp))
            Text(L.t("Goes into ") + z.joinToString(", ") + L.t(". A charge may apply."), color = c.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp))
            if (!engine.prefs.b(PreferenceKeys.AVOIDZONES, false)) Box(Modifier.clip(RoundedCornerShape(16.dp)).background(c.tile)
                .carTap("avoid-zones") { engine.prefs.put(PreferenceKeys.AVOIDZONES, true); engine.dest?.let { engine.startRoute(it, engine.departMin, true) } }
                .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(L.t("Avoid zones"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        }
        if (withWeather && !carDrivingOnly && engine.routeWx.isNotEmpty()) {
            val fahr = isImperial(engine.prefs)
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(L.t("Weather on route"), color = c.sub, fontSize = 15.sp, maxLines = 1)
                engine.routeWx.take(3).forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(wxIcon(w.code), null, tint = wxTint(w.code), modifier = Modifier.size(18.dp))
                        Text((if (fahr) Math.round(w.temp * 9 / 5 + 32) else Math.round(w.temp)).toString() + "°" + (if (w.rain >= 40) " · ${w.rain}%" else ""),
                            color = if (w.rain >= 60) Warn else c.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
    val shown = remember(rs, engine.choiceTick) { routesToShow(rs) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // (three lines a route take about 84 dp, two about 58, the fuel cost 21 more, and everything round them about 160)
        // (and what the tolls cost, and what an electric car would arrive with, as much again)
        val tollCosts = !carDrivingOnly && shown.any { (rs[it].tollCost?.eur ?: 0.0) > 0.0 }
        val low = maxHeight < 160.dp + (84.dp + (if (mpg != null && ppl != null && !carDrivingOnly) 21.dp else 0.dp) + (if (tollCosts) 21.dp else 0.dp) + (if (engine.evOnCards && engine.evLevelKnown) 21.dp else 0.dp)) * shown.size
        val gap = if (low) 6.dp else 10.dp
        Column(Modifier.fillMaxWidth().floating(if (low) 24.dp else 28.dp).padding(if (low) 10.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp, end = 8.dp)) {
                    if (engine.savedOffer) Text(L.t("Saved on your phone").uppercase(), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    else if (!low) Text(L.t("Destination"), color = c.sub, fontSize = 15.sp, maxLines = 1)
                    Text(engine.dest?.name ?: "", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = if (low) 1 else 2, overflow = TextOverflow.Ellipsis)
                }
                val b = if (low) 38.dp else 46.dp
                Box(Modifier.size(b).clip(carShape(b)).background(c.tile).carTap("cancel") { engine.endRoute() }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, null, tint = c.text, modifier = Modifier.size(22.dp))
                }
            }
            // electric: the battery now, as on the phone (5% a tap); the car's own level when it gives one (marcpapi-dotcom #948)
            if (ev) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (low) 16.dp else 20.dp)).background(c.tile).padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                val own = com.headunit.launcher.CarData.soc
                val pct = own ?: engine.prefs.i(PreferenceKeys.EV_CHARGE_PCT, 80).coerceIn(5, 100)
                val bs = if (low) 36.dp else 44.dp
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.EvStation, null, tint = c.accent, modifier = Modifier.size(20.dp))
                Text(L.t("Battery now"), color = c.text, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 6.dp))
                @Composable fun step(id: String, sign: String, d: Int) = Box(Modifier.size(bs).clip(carShape(bs)).background(c.surface).carTap(id) {
                    engine.prefs.put(PreferenceKeys.EV_CHARGE_PCT, ((engine.prefs.i(PreferenceKeys.EV_CHARGE_PCT, 80).coerceIn(5, 100) + d) / 5 * 5).coerceIn(5, 100)); battTaps++; engine.refreshEvPlan() }, contentAlignment = Alignment.Center) {
                    Text(sign, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                if (own == null) step("batt-less", "−", -5)
                Text(if (own == null) "$pct%" else "$pct% · " + L.t("from car"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 8.dp))
                if (own == null) step("batt-more", "+", 5)
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // (above the routes: under them it was out of sight on a short screen)
                if (engine.avoidingMotorways) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Warn.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Block, null, tint = Warn, modifier = Modifier.size(18.dp))
                    Text(L.t("Avoiding motorways"), color = c.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(c.tile).carTap("use-motorways") { engine.useMotorways() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)) { Text(L.t("Use motorways"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                }
                if (engine.fuelSuggestion != null) FuelStopNote(engine, 15, Modifier.inset(if (low) 16.dp else 20.dp)) { t -> carTap("fuel-stop") { t() } }
                for (i in shown) {
                    val r = rs[i]; val sel = i == engine.active; val shape = RoundedCornerShape(if (low) 16.dp else 20.dp)
                    val via = viaOf(r); val delayMin = Math.round(r.shownDelay / 60.0).toInt(); val mine = mineLine(rs, r)
                    val way = mine ?: if (delayMin >= 1) L.t("+{0} min traffic", delayMin) else if (via.isNotEmpty()) L.t("via {0}", via) else L.t("No delays")
                    val wayTint = if (mine != null) delayTint(0, c.surface) else if (delayMin >= 1) delayTint(delayMin, c.surface) else c.sub
                    val label = routeChoiceLabel(rs, i, engine::evUsePct)
                    Column(Modifier.fillMaxWidth().inset(if (low) 16.dp else 20.dp, if (sel) c.accent else null).then(if (sel) Modifier.border(2.dp, c.accent, shape) else Modifier)
                        .carTap("route-$i") { engine.selectRoute(i) }.padding(horizontal = if (low) 12.dp else 14.dp, vertical = if (low) 5.dp else 7.dp)) {
                        val eco = isEcoChoice(rs, r)
                        if (!low) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label.uppercase(), Modifier.weight(1f, fill = false), color = if (sel) c.accent else c.sub, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (eco) EcoLeaf(18.dp, null)
                        }
                        val at = fmt.format(java.util.Date(baseMs + (r.shownTime * 1000).toLong())); val dist = Geo.fmtDist(r.len, engine.imperial)
                        val use = engine.evUseText(r)
                        if (use != null) EvTimeRow(Geo.fmtDur(r.shownTime), if (low) 19.sp else 22.sp, "$dist · $use · $at", 15.sp)
                        else Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Geo.fmtDur(r.shownTime), color = c.text, fontSize = if (low) 19.sp else 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Text(if (low) "$dist · $at" else L.t("{0} · arrive {1}", dist, at), color = c.sub, fontSize = 15.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (low) "$label · $way" else way, Modifier.weight(1f, fill = false), color = if (low && sel && delayMin < 1 && mine == null) c.accent else wayTint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (low && eco) EcoLeaf(16.dp, null)
                        }
                        // toll roads: which routes have them, and how much longer the toll-free one takes, as in the app
                        if (r.noToll) {
                            val extra = Math.round((r.shownTime - rs.minOf { it.shownTime }) / 60.0).toInt()
                            if (extra >= 1) Text(L.t("No tolls · +{0} min", extra), color = delayTint(0, c.surface), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else if (sel || !low || rs.any { it.noToll }) tollLine(engine.prefs, rs, r, costs = !carDrivingOnly)?.let {
                            Text(it, color = delayTint(1, c.surface), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BatteryLine(engine, r, 15.sp)
                        // (just the chosen route's when there's little height, so the list doesn't grow past the screen)
                        if (mpg != null && ppl != null && !carDrivingOnly && (sel || !low)) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            androidx.compose.material3.Icon(if (ev) androidx.compose.material.icons.Icons.Rounded.EvStation else androidx.compose.material.icons.Icons.Rounded.LocalGasStation, null, tint = c.sub, modifier = Modifier.size(14.dp))
                            Text("≈ " + formatMoney(engine.prefs, if (ev) (engine.evUse[r] ?: (r.len / 1609.344 / mpg)) * ppl / 100.0 else r.len / 1609.344 / mpg * 4.54609 * ppl / 100.0),
                                color = c.text.copy(alpha = 0.8f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                        }
                        LorryBadge(r)
                        if (sel) LorryCheck(engine, r)
                    }
                }
                extras(!low)
            }
            val btnH = if (low) 50.dp else 60.dp; val btnShape = if (c.dock) RoundedCornerShape(20.dp) else RoundedCornerShape(36.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (demoOn) {
                    val on = engine.demoNext
                    Row(Modifier.height(btnH).clip(btnShape).background(if (on) c.accent else c.accent.copy(alpha = 0.14f)).carTap("demo") { engine.toggleDemoNext() }
                        .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.DirectionsCar, null, tint = if (on) Color.White else c.accent, modifier = Modifier.size(22.dp))
                        Text(L.t("Demo"), color = if (on) Color.White else c.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                val counting = autoStart && !engine.voiceHold
                Box(Modifier.weight(1f).height(btnH).clip(btnShape)
                    // (by day the part still to fill is a darker blue, as in the app: a pale one left the white writing unreadable)
                    .background(if (!counting) c.accent else if (!c.dark) androidx.compose.ui.graphics.lerp(c.accent, Color.Black, 0.38f) else c.accent.copy(alpha = 0.30f))
                    .carTap("start") { engine.beginNavigation() }, contentAlignment = Alignment.Center) {
                    if (counting) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(progress.value).background(c.accent))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(L.t(if (engine.demoNext && !carDrivingOnly) "Start demo drive" else if (low || demoOn || engine.savedOffer) "Start" else "Start navigation"), color = Color.White, fontSize = if (low) 15.sp else 17.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
                        Text(if (counting) L.t("Starting in {0} s", kotlin.math.ceil((1f - progress.value) * countdownSeconds).toInt()) else L.t("Tap to start"), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
                    }
                }
                // (the trip saved on the phone: it stays saved, and is offered again next time)
                if (engine.savedOffer) Box(Modifier.weight(1f).height(btnH).clip(btnShape).background(c.tile).carTap("not-now") { engine.endRoute() }, contentAlignment = Alignment.Center) {
                    Text(L.t("Not now"), color = c.text, fontSize = if (low) 15.sp else 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp))
                }
            }
        }
    }
}

/**
 * Not navigating, under the search bar, as in the app: Home and Work as two tiles with the drive time, five round buttons to find
 * things nearby (they open a list to pick from), then Saved & recent with the first few places ([rows], as many as fit) and "All" for
 * the rest. Every part works by touch on cars that pass taps on.
 */
/**
 * The short-screen version of the chips under the search bar (#67): Home and Work as slim pills, then one row of four shortcuts
 * and ⋯ (the rest, and Saved & recent, are in Places).
 */
@Composable
private fun CarChipsCompact(engine: NavEngine, actions: CarActions, bar: @Composable () -> Unit) {
    val c = LocalVw.current
    val home = engine.places.slot("home"); val work = engine.places.slot("work")
    // (capped: five of them share one row of a short screen)
    val bs = carButtonScale(engine).coerceAtMost(1.25f)
    // (the size of Android Auto's own buttons on this screen, never smaller than before, #681)
    val k = (aaSize(com.headunit.launcher.ScreenFit.AA_BUTTON_DP, 60.dp) / 60.dp).coerceIn(1f, 1.5f)
    LaunchedEffect(Unit) { while (true) { engine.refreshSlotTimes(); kotlinx.coroutines.delay(60_000) } }
    @Composable fun pill(id: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String, place: com.headunit.launcher.Place?, mins: Int?) {
        Row(Modifier.height(38.dp * k).clip(RoundedCornerShape(19.dp * k)).background(carQuickTile(c)).carTap(id) { if (place != null) engine.startRoute(place) else { engine.pendingSave = id; actions.search() } }
            .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Text(if (place == null) L.t(if (id == "work") "Set work" else "Set home") else label, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            if (place != null && mins != null && mins > 0) Text(Geo.fmtDur(mins * 60.0), color = carSlotTint(engine, id, c), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
        }
    }
    @Composable fun round(id: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, sz: androidx.compose.ui.unit.Dp, act: () -> Unit) {
        Box(Modifier.size(sz).clip(carShape(sz)).background(carQuickTile(c)).carTap(id, act), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(sz * 0.5f))
        }
    }
    // (one panel: the search bar, Home / Work and the round buttons, flat inside it)
    Column(Modifier.panel(10.dp, Look.CardShape, carQuickSurface(c)).padding(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        bar()
        // (each can be left off: Settings > Android Auto, or the car's own settings)
        val showHome = engine.prefs.b(PreferenceKeys.HOME_BTN, true); val showWork = engine.prefs.b(PreferenceKeys.WORK_BTN, true)
        if (showHome || showWork) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showHome) pill("home", androidx.compose.material.icons.Icons.Rounded.Home, Color(0xFF4C8DFF), L.t("Home"), home, engine.slotMins["home"])
            if (showWork) pill("work", androidx.compose.material.icons.Icons.Rounded.Work, Color(0xFFF29900), L.t("Work"), work, engine.slotMins["work"])
        }
        // (five across, never more than the row has room for)
        BoxWithConstraints { val sz = minOf(40.dp * bs * k, (maxWidth - 32.dp) / 5)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // the shortcuts picked in Settings > Places & trips, in that order (the first four: the row is short), then the rest
            for (sc in chosenShortcuts(engine).take(4)) round("n-${sc.kind}", sc.icon, sc.color, sz) { actions.nearby(sc.kind) }
            round("more", androidx.compose.material.icons.Icons.Rounded.MoreHoriz, c.sub, sz) { actions.places() }
        } }
    }
}

@Composable
private fun CarChips(engine: NavEngine, actions: CarActions, budget: androidx.compose.ui.unit.Dp, bar: @Composable () -> Unit) {
    val c = LocalVw.current
    val home = engine.places.slot("home"); val work = engine.places.slot("work")
    // the drive times (the engine throttles this itself: online only, every 10 minutes or after moving 3 km)
    LaunchedEffect(Unit) { while (true) { engine.refreshSlotTimes(); kotlinx.coroutines.delay(60_000) } }
    val here = engine.fix?.pos
    // (the size of Android Auto's own buttons on this screen, never smaller than before, #681)
    val k = (aaSize(com.headunit.launcher.ScreenFit.AA_BUTTON_DP, 60.dp) / 60.dp).coerceIn(1f, 1.5f)
    @Composable fun tile(id: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, label: String, place: com.headunit.launcher.Place?, mins: Int?, m: Modifier) {
        val sub = when {
            place == null -> L.t("Tap to set")
            mins == 0 -> L.t("You're here")
            mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0)
            here != null -> Geo.fmtDist(Geo.dist(here, place.pos), engine.imperial)
            else -> place.sub
        }
        Row(m.height(58.dp * k).clip(Look.TileShape).background(carQuickTile(c)).carTap(id) { if (place != null) engine.startRoute(place) else { engine.pendingSave = id; actions.search() } }
            .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp * k).clip(androidx.compose.foundation.shape.CircleShape).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp * k))
            }
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Text(if (place == null) L.t(if (id == "work") "Set work" else "Set home") else label, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // (the drive time in the traffic's colour: green clear, orange held up)
                val timed = place != null && mins != null && mins > 0
                Text(sub, color = if (timed) carSlotTint(engine, id, c) else c.sub, fontSize = 15.sp, fontWeight = if (timed) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    @Composable fun find(kind: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, sz: androidx.compose.ui.unit.Dp) {
        Box(Modifier.size(sz).clip(carShape(sz)).background(carQuickTile(c)).carTap("n-$kind") { actions.nearby(kind) }, contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(sz * 0.48f))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Home and Work, then your starred places and favourites in the same row, as many as fit, and All for the rest (as in the
        // app, where the row scrolls sideways; Android Auto passes on taps only, so there's All instead). The list below is then
        // recent places only, so nothing is shown twice. (Home and Work can each be left off: Settings > Places & trips)
        val showHome = engine.prefs.b(PreferenceKeys.HOME_BTN, true); val showWork = engine.prefs.b(PreferenceKeys.WORK_BTN, true)
        val rawC = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, ""); val rawF = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, ""); val rawR = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
        val rowPlaces = engine.prefs.b(PreferenceKeys.ROW_PLACES, true)
        val savedRow: List<Pair<String, com.headunit.launcher.Place>> = remember(rawC, rawF, rowPlaces) {
            val all = engine.places.customs()
            val mine = if (rowPlaces) all.filter { it.pinned } else emptyList()
            val favs = engine.places.favourites().filter { f -> all.none { Geo.dist(it.place.pos, f.pos) < 60 } &&
                listOfNotNull(home, work).none { Geo.dist(it.pos, f.pos) < 60 } }
            (mine.map { it.label to it.place } + favs.map { it.name to it }).take(20)
        }
        // (Home / Work / saved places and the round shortcut buttons are always shown: measured, so what's left of [budget] is known)
        val dens = LocalDensity.current
        var fixedPx by remember { mutableStateOf(0) }
        var predPx by remember { mutableStateOf(0) }
        // (one panel: the search bar, Home / Work / saved places and the round buttons, flat inside it; measured with the bar)
        Column(Modifier.fillMaxWidth().onSizeChanged { fixedPx = it.height }.panel(10.dp, Look.CardShape, carQuickSurface(c)).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
        bar()
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fixed = (if (showHome) 1 else 0) + (if (showWork) 1 else 0)
            val allW = 50.dp
            // tiles at least 104 dp wide; what's left after Home, Work and the All button goes to saved places
            val fits = ((maxWidth - allW + 8.dp) / 112.dp).toInt().coerceAtLeast(fixed)
            val shownSaved = savedRow.take((fits - fixed).coerceAtLeast(0))
            if (fixed + shownSaved.size > 0 || savedRow.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showHome) tile("home", androidx.compose.material.icons.Icons.Rounded.Home, Color(0xFF4C8DFF), L.t("Home"), home, engine.slotMins["home"], Modifier.weight(1f))
                if (showWork) tile("work", androidx.compose.material.icons.Icons.Rounded.Work, Color(0xFFF29900), L.t("Work"), work, engine.slotMins["work"], Modifier.weight(1f))
                for ((i, sp) in shownSaved.withIndex()) tile("row-$i", androidx.compose.material.icons.Icons.Rounded.Star, Warn, sp.first, sp.second, null, Modifier.weight(1f))
                if (savedRow.size > shownSaved.size) Box(Modifier.width(allW).height(58.dp * k).clip(Look.TileShape).background(carQuickTile(c)).carTap("row-all") { actions.places() },
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.MoreHoriz, null, tint = c.accent, modifier = Modifier.size(22.dp))
                        Text(L.t("All"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Settings > Android Auto > Button size, kept to what five across the row have room for
            val sz = minOf(50.dp * carButtonScale(engine) * k, (maxWidth - 16.dp) / 5)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // the shortcuts picked in Settings > Places & trips > Shortcuts under the search bar, in that order, as in the
                // app (they used to be a fixed five here, whatever was picked)
                for (sc in chosenShortcuts(engine)) find(sc.kind, sc.icon, sc.color, sz)
            }
        }
        }
        // where you're probably heading now, with the live drive time (as in the app; Settings "Suggest where you're going")
        LaunchedEffect(engine.fix != null) { while (true) { engine.refreshPrediction(); kotlinx.coroutines.delay(60_000) } }
        val pr0 = engine.prediction?.takeIf { it.begin > 0L || engine.prefs.b(PreferenceKeys.PREDICT, true) }
        // what fits under the always-shown part: the suggestion card (its measured height; about 62 dp before it's been shown),
        // then Recent with as many rows as fit (a row 54 dp: 38 dp icon + 8 dp above and below; its header and padding about 46 dp),
        // each after a 10 dp gap. Nothing until the fixed part has been measured.
        var left = with(dens) { if (fixedPx == 0) 0.dp else budget - fixedPx.toDp() }
        val predH = with(dens) { if (predPx > 0) predPx.toDp() else 62.dp }
        val pr = pr0?.takeIf { left >= predH + 10.dp }
        if (pr != null) left -= predH + 10.dp
        // (a row less when the suggestion is showing, so the map keeps its room)
        // (the text is in sp, so with a bigger Text size the rows grow: two lines of 16 + 13 sp are about 38 sp, the header line 19 sp)
        // (measured once they've been drawn: a script or a font with taller lines made them taller than that, and the last row ran under
        // the sound button)
        var recRowPx by remember(dens) { mutableStateOf(0) }; var recHeadPx by remember(dens) { mutableStateOf(0) }
        val rowH = with(dens) { if (recRowPx > 0) recRowPx.toDp() else maxOf(38.dp, 40.sp.toDp()) + 16.dp }
        val headH = with(dens) { if (recHeadPx > 0) recHeadPx.toDp() + 4.dp else 24.dp + maxOf(22.dp, 20.sp.toDp()) }
        val fitRows = ((left - 10.dp - headH) / rowH).toInt().coerceIn(0, if (pr != null) 2 else 3)
        if (pr != null) Row(
            Modifier.fillMaxWidth().onSizeChanged { predPx = it.height }.clip(Look.CardShape).background(GmGreen).carTap("predict") { engine.startRoute(pr.place) }.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(if (pr.begin > 0L) androidx.compose.material.icons.Icons.Rounded.CalendarMonth else when (pr.title) { "Home" -> androidx.compose.material.icons.Icons.Rounded.Home; "Work" -> androidx.compose.material.icons.Icons.Rounded.Work
                else -> androidx.compose.material.icons.Icons.Rounded.History }, null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(if (pr.begin > 0L) eventTitle(pr) else listOfNotNull(L.t(pr.title), if (pr.mins >= 0) Geo.fmtDur(pr.mins * 60.0) else null, L.t(pr.note).ifBlank { null }).joinToString(" · "),
                    color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val arrive = if (pr.mins >= 0) L.t("Arrive about ") + com.headunit.launcher.Clock.hm(System.currentTimeMillis() + pr.mins * 60_000L) else pr.place.sub
                Text(if (pr.begin > 0L) eventLine(pr) else arrive, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(L.t("Go"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        // recent places only (the saved ones are in the row above)
        val recents = remember(rawC, rawF, rawR) {
            val all = engine.places.customs(); val favs = engine.places.favourites()
            engine.places.recents().filter { r -> favs.none { Geo.dist(it.pos, r.pos) < 60 } && all.none { Geo.dist(it.place.pos, r.pos) < 60 } }
        }
        val listRows = fitRows
        // (folded away with the arrow in the search bar)
        if (engine.prefs.b(PreferenceKeys.QUICKLIST, true) && recents.isNotEmpty() && listRows > 0) Column(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, carQuickSurface(c)).padding(vertical = 2.dp)) {
            Row(Modifier.fillMaxWidth().onSizeChanged { recHeadPx = it.height }.carTap("saved") { actions.places() }.padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("Recent").uppercase(), color = c.sub, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                Text(L.t("Open"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            for ((i, p) in recents.take(listRows).withIndex()) {
                Row(Modifier.fillMaxWidth().onSizeChanged { if (it.height > recRowPx) recRowPx = it.height }.carTap("saved-$i") { engine.startRoute(p) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(androidx.compose.foundation.shape.CircleShape).background(carQuickTile(c)), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.History, null, tint = c.sub, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(p.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (here != null) Text(Geo.fmtDist(Geo.dist(here, p.pos), engine.imperial), color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}


/**
 * The place card on the car, kept simple for driving: the name, open or closed, how far and when you'd arrive, a petrol station's
 * price or a charger's plugs, then Go and (on a route) Add stop.
 */
@Composable
private fun CarHereCard(engine: NavEngine, h: NavEngine.HereCard) {
    val c = LocalVw.current
    val dropped = h.place.name == "Dropped pin" || h.place.name == L.t("Dropped pin")
    val title = if (!dropped) h.place.name else h.road.ifBlank { if (h.loading) L.t("Looking…") else L.t("This spot") }
    val driving = engine.route != null && engine.dest != null
    val d = h.details
    Column(Modifier.widthIn(min = 300.dp, max = 440.dp).panel(10.dp, RoundedCornerShape(24.dp), c.surface).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, color = c.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val st = d?.hours?.let { com.headunit.launcher.OpeningHours.state(it) }
                if (st != null) Row {
                    Text(if (st.first) L.t("Open now") else L.t("Closed"), color = if (st.first) Good else Bad, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    val more = if (st.first) (if (st.second.isBlank()) L.t("Open 24 hours") else L.t("closes {0}", st.second)) else if (st.second.isNotBlank()) L.t("opens {0}", st.second) else ""
                    if (more.isNotBlank()) Text(" · $more", color = c.sub, fontSize = 15.sp, maxLines = 1)
                }
                if (h.distM >= 0) Text(if (h.etaSecs > 0) L.t("{0} · arrive {1}", Geo.fmtDist(h.distM, engine.imperial),
                        com.headunit.launcher.Clock.format().format(java.util.Date(System.currentTimeMillis() + (h.etaSecs * 1000).toLong())))
                    else L.t("{0} away", Geo.fmtDist(h.distM, engine.imperial)), color = c.sub, fontSize = 15.sp, maxLines = 1)
            }
            Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).carTap("here-x") { engine.here = null }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, null, tint = c.sub, modifier = Modifier.size(22.dp))
            }
        }
        val extra = if (carDrivingOnly) "" else if (h.fuelPrice.isNotBlank()) h.fuelPrice else d?.plugs?.takeIf { it.isNotEmpty() }?.joinToString(" · ").orEmpty()
        if (extra.isNotBlank()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.tile).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(if (h.fuelPrice.isNotBlank()) androidx.compose.material.icons.Icons.Rounded.LocalGasStation else androidx.compose.material.icons.Icons.Rounded.EvStation, null,
                tint = if (h.fuelPrice.isNotBlank()) Color(0xFFEA4335) else Color(0xFF34A853), modifier = Modifier.size(18.dp))
            Text(extra, color = Good, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1.3f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.accent).carTap("here-go") { engine.hereGo(false) }, contentAlignment = Alignment.Center) {
                Text(if (driving) L.t("Go here instead") else if (h.etaSecs > 0) L.t("Go · {0}", Geo.fmtDur(h.etaSecs)) else L.t("Go"),
                    color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (driving) Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.tile).carTap("here-stop") { engine.hereGo(true) }, contentAlignment = Alignment.Center) {
                Text(L.t("Add stop"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
