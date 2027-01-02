package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import android.widget.FrameLayout
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * MapLibre Native (the free, open-source map engine) drawing the app's own OpenStreetMap map, for the test screen in Settings
 * (GitHub edition). Real 3D landmark models and round-crowned 3D trees are drawn inside the map by [LandmarkLayer].
 */
object MapLibreEngine {
    const val COMPILED_IN = true

    /** For the problem report: what the last run said. */
    @Volatile var lastStatus = ""
    @Volatile private var tiltNote = ""

    // ---- how smooth the map is (for the status box): map frames per second while moving, the map's time per frame, slow screen updates ----
    private val frameEnds = LongArray(240); private var frameIdx = 0
    @Volatile private var mapMs = 0.0; @Volatile private var mapWorstMs = 0.0; private var mapWorstAt = 0L
    private val slowUi = java.util.ArrayDeque<Long>()
    private fun noteFrame(ms0: Double) {
        val now = android.os.SystemClock.uptimeMillis()
        // (MapLibre gives the times in seconds on some versions: a value under 1 is taken as seconds)
        val ms = if (ms0 < 1.0) ms0 * 1000.0 else ms0
        frameEnds[frameIdx % frameEnds.size] = now; frameIdx++
        // (the frames the map really drew, for the app's smoothness control and the performance meter: it counted the old Mapbox map's,
        // which draws nothing now, so it always thought the map was falling behind and held the camera at 20 moves a second)
        PerfStats.renders++
        mapMs = mapMs * 0.9 + ms * 0.1
        PerfStats.frame(ms)
        if (ms > mapWorstMs || now - mapWorstAt > 3000L) { mapWorstMs = ms; mapWorstAt = now }
    }
    private fun speed(overlay: LandmarkLayer): String {
        val now = android.os.SystemClock.uptimeMillis()
        var n = 0
        for (t in frameEnds) if (t != 0L && now - t <= 2000L) n++
        synchronized(slowUi) { while (slowUi.isNotEmpty() && now - slowUi.first > 10_000L) slowUi.removeFirst() }
        return String.format(java.util.Locale.US, "speed: %d map frames a second (only counts while it moves), map %.1f ms a frame (worst %.0f), landmarks and trees %s, screen stalls in last 10 s: %d",
            n / 2, mapMs, mapWorstMs, overlay.timing(), synchronized(slowUi) { slowUi.size })
    }

    /** Draws the map at [pct] percent of the view's own size each way (100: the view's size). */
    private fun drawAt(view: MapView, pct: Int) {
        try {
            val sv = view.renderView as? android.view.SurfaceView ?: return
            if (sv.width <= 0 || sv.height <= 0) return
            if (pct >= 100) { if (sv.tag != null) { sv.tag = null; sv.holder.setSizeFromLayout() }; return }
            val w = Math.round(sv.width * pct / 100f); val h = Math.round(sv.height * pct / 100f)
            val want = "${w}x$h"
            if (sv.tag != want) { sv.tag = want; sv.holder.setFixedSize(w, h) }
        } catch (e: Throwable) { lastStatus = "sharpness: ${e.javaClass.simpleName}" }
    }

    /** Test switches (Settings' MapLibre test screen): turn parts off to see which one makes the map slow. */
    @Volatile var showBuildings = true; private set
    @Volatile var showTrees = true; private set
    @Volatile var showLandmarks = true; private set
    /** Real shadows from the sun or moon (on by default; they draw the city a second time, but only when it has moved a fair way). */
    @Volatile var showShadows = true; private set
    fun setShadows(on: Boolean) { if (on != showShadows) { showShadows = on; switchHook?.invoke() } }
    @Volatile private var switchHook: (() -> Unit)? = null
    /** Satellite photos are showing: the 3D buildings, trees, landmarks and their shadows are left out, as on the Mapbox satellite map. */
    @Volatile private var satShown = false
    /** The seasonal decorations were switched on or off, or another season is being looked at. */
    fun seasonChanged() { switchHook?.invoke() }
    fun setShow(buildings: Boolean, trees: Boolean, landmarks: Boolean) {
        showBuildings = buildings; showTrees = trees; showLandmarks = landmarks
        switchHook?.invoke()
    }
    @Volatile private var tiltMap: MapLibreMap? = null

    /**
     * Settings › Places on the map: petrol stations and chargers (named or not) from zoom 13, and with Car parks the public car
     * parks (see PublicParking) from zoom 15; off, only close in. Applied to the map as it is.
     */
    fun setPoiKinds(fuel: Boolean, ev: Boolean, park: Boolean) {
        if (park == MapExtras.parkingAll && fuel == MapExtras.fuelAll && ev == MapExtras.evAll) return
        MapExtras.parkingAll = park; MapExtras.fuelAll = fuel; MapExtras.evAll = ev
        poiVersion.intValue++
    }
    /** Settings › Shops and places, and Lit windows at night. */
    fun setExtras(shops: Boolean, litWindows: Boolean) {
        if (shops == MapExtras.shopsAll && litWindows == MapExtras.litWindows) return
        MapExtras.shopsAll = shops; MapExtras.litWindows = litWindows
        poiVersion.intValue++
    }
    /** Settings › Fuel & charging › Your brands › Only these: the other petrol stations come off the map (see MapExtras.fuelOnly). */
    fun setFuelOnly(words: List<String>) { if (words != MapExtras.fuelOnly) { MapExtras.fuelOnly = words; poiVersion.intValue++ } }
    /** On a route: fewer places on the map (see MapExtras.quiet). */
    fun setPoiQuiet(on: Boolean) { if (on != MapExtras.quiet) { MapExtras.quiet = on; poiVersion.intValue++ } }
    /** Settings › Places on the map › Place icon size. */
    fun setPoiSize(size: String) { if (size != MapExtras.poiSize) { MapExtras.poiSize = size; poiVersion.intValue++ } }
    /** Goes up when the places settings change: every open map (the phone's and the car's) then redoes its places. */
    private val poiVersion = mutableIntStateOf(0)
    private fun applyPoi(st: Style) {
        try {
            val size = Expression.raw(MapExtras.poiIconSize().toString()); val under = Expression.raw(MapExtras.poiNameOffset().toString())
            for ((id, base) in MapExtras.poiBase) (st.getLayer(id) as? org.maplibre.android.style.layers.SymbolLayer)?.let { l ->
                l.setFilter(Expression.raw(MapExtras.poiFilter(base, MapExtras.parkingAll).toString()))
                l.setProperties(PropertyFactory.iconSize(size), PropertyFactory.textOffset(under))
            }
        } catch (e: Throwable) { }
    }

    /**
     * MapLibre's public setting won't allow more than 60 degrees of tilt (Mapbox goes to 85, which is how its sky shows), so the
     * limit is asked of MapLibre's native part directly. It may refuse that too; the result is reported, never assumed.
     */
    private fun liftTilt(map: MapLibreMap): String = try {
        val f = MapLibreMap::class.java.getDeclaredField("nativeMapView"); f.isAccessible = true
        val nm = f.get(map) ?: throw IllegalStateException()
        nm.javaClass.getMethod("setMaxPitch", Double::class.javaPrimitiveType).invoke(nm, 80.0)
        "tilt limit ${Math.round(map.maxPitch)}"
    } catch (e: Throwable) { "tilt limit 60 (${e.javaClass.simpleName})" }

    /** Tilts the map past 60 degrees (MapLibre's camera settings cut any tilt down to 60, so this too goes to its native part). */
    private fun tiltTo(map: MapLibreMap, deg: Double) {
        try {
            val f = MapLibreMap::class.java.getDeclaredField("nativeMapView"); f.isAccessible = true
            val nm = f.get(map) ?: return
            nm.javaClass.getMethod("setPitch", Double::class.javaPrimitiveType, Long::class.javaPrimitiveType).invoke(nm, deg, 0L)
        } catch (e: Throwable) { }
    }

    /**
     * The map draws the downloaded area's map (from the app's own server on the phone) [on], or is back on the online map. With no
     * signal MapLibre holds back every download until signal returns, the phone's own server included, so the downloaded map stayed
     * empty: while it is in use MapLibre is told it is connected (the online map isn't asked for then), and afterwards it goes back
     * to asking the phone. Call on the main thread.
     */
    fun packInUse(ctx: Context, on: Boolean) {
        try { MapLibre.getInstance(ctx.applicationContext); MapLibre.setConnected(if (on) true else null) } catch (e: Throwable) { }
    }

    /** Where the test screen opens: here if a landmark is within 30 km, else at the London Eye (the landmarks are in 69 cities, listed in the credits). */
    fun startFor(ctx: Context, lat: Double, lon: Double): Pair<Double, Double> {
        try {
            val l = LandmarkIndex.get(ctx)
            var best = Double.MAX_VALUE; var eye: Pair<Double, Double>? = null
            for (e in l) {
                val d = LandmarkIndex.metres(lat, lon, e.lat, e.lon)
                if (d < best) best = d
                if (e.id == "london-eye") eye = Pair(e.lat, e.lon)
            }
            if (best > 30000.0 && eye != null) return eye
        } catch (e: Throwable) { }
        return Pair(lat, lon)
    }

    /** Day colours of the 3D buildings: a warm cream, measured from Mapbox's own picture of its Standard map (greyer ones looked drab). */
    private val DAY_BUILDING = arrayOf("#F3EBE1", "#F1E9DF", "#EFE7DD", "#ECE4DA")
    // night: Mapbox's night buildings are a light grey slate (walls about #585C6E on screen), lighter and less purple than ours were,
    // getting lighter with height (these are before the light's shading, which darkens them by about a fifth)
    // (a cool moonlit blue-grey: with more red they looked purple)
    // (measured from Mapbox's night map, the same streets side by side: moonlit, roofs a light blue-grey about twice as bright as the
    // ground, the walls between; a dark slate made them vanish into the ground, the bright blue before that was too blue)
    // (then a little darker and bluer, with the roofs made lighter in the shader: the walls had come out as light as Mapbox's roofs)
    // (then the ground and the buildings darker together: both were too bright for a dark car, and the roofs keep their lead over the ground)
    private val NIGHT_BUILDING = arrayOf("#3E4453", "#414756", "#454B5A", "#4A505F")
    // (dusk keeps the colours it had before the bluer night ones: with those its roofs came out darker)
    // (then measured against Mapbox's dusk: a lighter, greyer mauve with a warm rose in it, not blue-grey)
    private val DUSK_BUILDING = arrayOf("#625F72", "#686578", "#6F6C7F", "#777487")
    // (dawn: the first light on them, a pale lilac-grey that the sun turns pink, clearly lighter than night's slate: see OsmStyle's dawn)
    private val DAWN_BUILDING = arrayOf("#928F9E", "#9895A4", "#9E9BAA", "#A5A2B0")
    /** The colour theme the map is painted in (Settings › Map colours): [key] changes whenever it does; [fn] gives a colour as it shows. */
    class MapTheme(val key: String, val look: MapThemes.Look? = null, private val f: (String) -> String) {
        private val done = HashMap<String, String>()
        fun fn(hex: String): String = synchronized(done) { done.getOrPut(hex) { f(hex) } }
    }
    private val HEX = Regex("#[0-9A-Fa-f]{6}\\b")
    private fun themed(json: String, t: MapTheme?): String = if (t == null) json else HEX.replace(json) { t.fn(it.value) }
    private fun themed(set: Array<String>, t: MapTheme?): Array<String> = if (t == null) set else Array(set.size) { t.fn(set[it]) }

    /**
     * The theme [id] (Horizon, Twilight, Ember...; for Custom the theme it starts from) with [own] colours by part (Custom colours,
     * see [CustomLook.parts]) for the map's day, dusk or night colours. Null: the map's own colours.
     */
    fun themeFor(id: String, dark: Boolean, dusk: Boolean, own: Map<String, String>, tint: String, str: Int, dawn: Boolean = false): MapTheme? {
        // (the themes with their own colours: the buildings and landmarks here, the rest of the map by layer, see withScenery)
        MapThemes.look(id, dark, own)?.let { l ->
            val b = MapThemes.buildings(l); val set = buildingSet(dark, dusk, dawn); val mark = landmarkTint(dark, dawn)
            return MapTheme(listOf(id, dark, dusk, dawn, own.toSortedMap().toString()).joinToString("|"), l) { hex -> val i = set.indexOf(hex); if (i >= 0) b[i] else if (hex == mark) b[2] else hex }
        }
        // (Twilight: Horizon by day, and a deeper purple-blue night, as it is on the other maps)
        val twi = if (id == "twilight" && dark && !dusk && !dawn) mapOf("land" to "#2D3358", "buildings" to "#454C78", "roads" to "#464E7C", "main" to "#5E67A0") else emptyMap()
        val want = twi + own
        if (want.isEmpty() && id !in ThemeLut.classicIds) return null
        val roles = OsmStyle.roles(dark, dusk, dawn).toMutableMap()
        roles["buildings"] = (roles["buildings"] ?: emptyList()) + buildingSet(dark, dusk, dawn).toList()
        // (the water and park colours withScenery puts in place of the palette's)
        roles["water"] = (roles["water"] ?: emptyList()) + listOf("#1E3455", "#182B49", "#9CCCF0")
        roles["green"] = (roles["green"] ?: emptyList()) + listOf("#3B4C46", "#304039", "#394A44", "#2D3D37", "#B2DDA8")
        val over = HashMap<String, String>()
        for ((role, hexes) in roles) { val to = want[role] ?: continue; for (h in hexes) over[h.uppercase()] = to }
        val key = listOf(id, tint, str, dark, dusk, dawn, want.toSortedMap().toString()).joinToString("|")
        return MapTheme(key) { hex -> ThemeLut.recolour(id, over[hex.uppercase()] ?: hex, tint, str) }
    }

    /** Hill shading has been on since the app started (its tiles' credit then shows in Data and credits). */
    @Volatile var hillsUsed = false
    /** Free elevation tiles for the hill shading (Terrain Tiles on the AWS Open Data registry, Mapzen's terrarium format). */
    const val HILLS_URL = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"
    const val HILLS_CREDIT = "Terrain Tiles: © Mapzen and others (SRTM, GMTED2010, ETOPO1, NED and other open sources), on AWS Open Data"

    /** The layers footpaths, cycle paths, tracks and squares are drawn with. */
    private val PATHS = listOf("road-path-area", "road-path-casing", "road-path")
    /** Footpaths shown or not, light traffic in green or not, and hill shading on or off, on the map [st] as it is. */
    private class LayerOpts(val paths: Boolean, val green: Boolean, val hills: Boolean, val heavy: Boolean)
    private fun applyLayerOpts(st: Style, o: LayerOpts, night: Boolean) {
        val paths = o.paths; val green = o.green; val hills = o.hills
        for (id in PATHS) try { st.getLayer(id)?.setProperties(PropertyFactory.visibility(if (paths) "visible" else "none")) } catch (e: Throwable) { }
        try {
            (st.getLayer("traffic") as? org.maplibre.android.style.layers.LineLayer)?.let { l ->
                l.setFilter(if (green) Expression.literal(true) else Expression.raw(MapExtras.trafficShown(o.heavy)))
                l.setProperties(PropertyFactory.lineColor(Expression.raw(MapExtras.trafficColour(o.heavy).toString())))
            }
        } catch (e: Throwable) { }
        try {
            val has = st.getLayer("hills") != null
            if (hills) hillsUsed = true
            if (hills && !has) {
                if (st.getSource("hills-dem") == null) st.addSource(org.maplibre.android.style.sources.RasterDemSource("hills-dem",
                    org.maplibre.android.style.sources.TileSet("2.2.0", HILLS_URL).also { it.encoding = "terrarium"; it.setMaxZoom(11f) }, 256))
                // (soft, over the ground and parks but under the water, so lakes and the sea stay flat, in darker shades at night. Zoom 11 at
                // most, about 49 m a pixel, is plenty for shading and far fewer pictures to fetch; not drawn right up close)
                // (soft on gentle hills, clear on mountains, and stronger the closer in. The colours go in as lists: the map turns a
                // colour expression down here, and shaded in plain black instead)
                val l = org.maplibre.android.style.layers.HillshadeLayer("hills", "hills-dem").withProperties(
                    PropertyFactory.hillshadeMethod(org.maplibre.android.style.layers.Property.HILLSHADE_METHOD_IGOR),
                    PropertyFactory.hillshadeExaggeration(Expression.interpolate(Expression.linear(), Expression.zoom(),
                        Expression.stop(6, 0.25f), Expression.stop(9, 0.4f), Expression.stop(11, 0.62f), Expression.stop(13, 0.72f))),
                    PropertyFactory.hillshadeShadowColor(arrayOf(if (night) "#070A16" else "#5E6E82")),
                    PropertyFactory.hillshadeHighlightColor(arrayOf(if (night) "#55628C" else "#FFFFFF")))
                l.maxZoom = 17f
                // (satellite has no footpaths or buildings: its first roads instead, or the shading covered the route and the names)
                val below = listOf("water-edge-soft", "water", "road-path-area", "road-service", "road-minor", "building").firstOrNull { st.getLayer(it) != null }
                if (below != null) st.addLayerBelow(l, below) else st.addLayer(l)
            } else if (!hills && has) st.removeLayer("hills")
        } catch (e: Throwable) { lastStatus += "; hills: ${e.javaClass.simpleName}" }
    }

    private fun buildingSet(dark: Boolean, dusk: Boolean, dawn: Boolean) = if (!dark) DAY_BUILDING else if (dawn) DAWN_BUILDING else if (dusk) DUSK_BUILDING else NIGHT_BUILDING
    fun landmarkTint(dark: Boolean, dawn: Boolean = false): String = if (dark) OsmStyle.landmarkColour(true, dawn) else "#E5E2DE"

    // Where a landmark stands, the map's own building block is left out at every zoom (like Mapbox, where a landmark replaces its building;
    // the main layer and the shading skip those blocks). Only the landmarks near the map are in the filters, and they
    // are changed only when the map has moved a long way, because testing every building against hundreds of outlines would be slow and
    // a changed filter makes the map redo its building tiles.
    private val groups = arrayOf("building-3d")
    private val baseFilters = HashMap<String, Expression?>()
    private var hiddenLat = 999.0; private var hiddenLon = 999.0
    private var hiddenSig = ""   // which landmarks the filters were last made for (a changed filter makes the map redo its building tiles, so don't redo it for nothing)
    private var hiddenAt = 0L    // when the filter last changed (each change makes the map rebuild every building tile, which is what delayed the buildings)
    private var hiddenPending = false

    /** A footprint ring with at most [max] corners (every building is tested against these, so fewer corners is much less work for the map). */
    private fun thin(ring: JSONArray, max: Int): JSONArray {
        val n = ring.length() - 1   // (the last corner repeats the first)
        if (n <= max) return ring
        val out = JSONArray(); val step = n.toDouble() / max
        for (k in 0 until max) out.put(ring.getJSONArray((k * step).toInt()))
        out.put(ring.getJSONArray(0))
        return out
    }

    /** Landmarks whose model is ready to draw: the bundled ones, and the library's once downloaded (a block is hidden only where a model will be). */
    // the landmarks whose model is on the unit, and their badges, worked out in the background: checking thousands of downloads one by one
    // on the screen's own thread made the map stall
    private val bg = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "maplibre-bg").apply { priority = Thread.NORM_PRIORITY - 1 } }
    @Volatile private var readyList: List<LandmarkIndex.Entry> = emptyList()
    @Volatile private var pinsJson: String? = null
    private var pinsSet = ""
    private var smallOn = true
    private fun refreshReady(ctx: Context, main: android.os.Handler, then: () -> Unit) {
        bg.execute {
            try {
                // (every landmark drawn, with its full model or its distant copy, gets its badge and name)
                val l = LandmarkIndex.get(ctx).filter { !it.remote || LandmarkStore.isCached(ctx, it.id) || LandmarkStore.isCached(ctx, it.id + ".far") }
                val fs = JSONArray()
                // (a badge for every landmark in the library, not only those downloaded yet: models download as the map comes near, and
                // badges waiting on them were missing from most of the city)
                for (e in LandmarkIndex.get(ctx)) fs.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("name", e.name))
                    .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(e.lon).put(e.lat))))
                pinsJson = JSONObject().put("type", "FeatureCollection").put("features", fs).toString()
                readyList = l
            } catch (e: Throwable) { }
            main.post(then)
        }
    }
    private fun ready(@Suppress("UNUSED_PARAMETER") ctx: Context): List<LandmarkIndex.Entry> = if (showLandmarks) readyList else emptyList()

    private fun hideUnderLandmarks(ctx: Context, st: Style, lat: Double, lon: Double, force: Boolean = false, keepBase: Boolean = false): String {
        if (force) { if (!keepBase) { if (filterSet[st] == null) baseFilters.clear(); hiddenSig = "" }; hiddenLat = 999.0 }
        if (baseFilters.isEmpty()) for (id in groups) { val l = st.getLayer(id); baseFilters[id] = if (l is FillExtrusionLayer) l.filter else (l as? org.maplibre.android.style.layers.LineLayer)?.filter }
        if (!force && !hiddenPending && LandmarkIndex.metres(lat, lon, hiddenLat, hiddenLon) < 800.0) return ""
        // (not more than once every 10 seconds: in a big city the downloads keep arriving, and every change made the map rebuild all its buildings)
        val now = android.os.SystemClock.uptimeMillis()
        if (keepBase && now - hiddenAt < 10_000L) { hiddenPending = true; return "" }
        hiddenLat = lat; hiddenLon = lon
        // the closest dozen within 1.5 km get the thorough test (any block touching the outline); the next 40 within 4 km the cheap one
        // (a block lying wholly inside the outline, grown by a few metres): every building in every tile is tested, so the thorough list stays small
        val all = ready(ctx).filter { it.footprint != null }
            .map { Pair(LandmarkIndex.metres(lat, lon, it.lat, it.lon), it) }.filter { it.first < 4000.0 }.sortedBy { it.first }.take(52)
        val near = all.take(12).filter { it.first < 1500.0 }
        val wider = all.filter { it !in near }
        val sig = all.joinToString(",") { it.second.id }
        hiddenPending = false
        if (keepBase && sig == hiddenSig) return ""
        if (!force && sig == hiddenSig) return ""
        hiddenSig = sig; hiddenAt = now
        val polys = JSONArray()
        for ((_, e) in near) { val fp = e.footprint ?: continue; for (k in 0 until fp.length()) polys.put(JSONArray().put(thin(fp.getJSONArray(k), 16))) }
        var inside: Expression = Expression.literal(false)
        var outside: Expression? = null
        if (polys.length() > 0) {
            val mp = org.maplibre.geojson.MultiPolygon.fromJson(JSONObject().put("type", "MultiPolygon").put("coordinates", polys).toString())
            inside = Expression.lt(Expression.distance(mp), Expression.literal(0.5))
            outside = Expression.not(inside)
        }
        // (one test per outline: each starts with a quick box check, so a building far from it costs almost nothing)
        val grown = ArrayList<Expression>()
        for ((_, e) in wider) { val fp = e.footprint ?: continue
            for (k in 0 until fp.length()) {
                val pg = org.maplibre.geojson.Polygon.fromJson(JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(grow(thin(fp.getJSONArray(k), 16), 6.0))).toString())
                grown += Expression.within(pg)
            } }
        if (grown.isNotEmpty()) {
            val notIn = Expression.not(Expression.any(*grown.toTypedArray()))
            outside = if (outside == null) notIn else Expression.all(outside, notIn)
        }
        lmOutside = outside
        // (with our own buildings drawn the map's are off: its tiles would all be made again for nothing)
        PerfStats.timed("hiding blocks") { applyFilters(st) }
        return "${polys.length() + grown.size} footprints near"
    }

    @Volatile private var lmOutside: Expression? = null
    /** Where our own 3D buildings are made (west, south, east, north): the map's own are switched off there, so each is drawn once. */
    // (off from the start: ours are on their way, and every change of this makes the map do all its tiles again, with the shops' and
    // places' icons last of all)
    @Volatile private var mapsOwnOff = true
    private val filterSet = java.util.WeakHashMap<Style, String>()
    private var lapse: Runnable? = null
    /** The place icons each open style asked for before they had been made ahead. */
    private val iconsIn = java.util.WeakHashMap<Style, HashSet<String>>()

    /**
     * Whether the map's own 3D buildings are needed: only with ours on and none of them ready 4 seconds after they were wanted (no signal,
     * say). It used to change each time ours covered a new area, so while the map moved through a city it was for ever starting again.
     */
    private fun settleOwn(overlay: LandmarkLayer, main: android.os.Handler, map: MapLibreMap) {
        fun ready() = overlay.buildings.covered != null || overlay.farBuildings.covered != null
        fun set(off: Boolean) {
            lapse?.let { main.removeCallbacks(it) }; lapse = null
            mapsOwnOff = off
            map.getStyle { st -> try { applyFilters(st) } catch (e: Throwable) { lastStatus = "own buildings: ${e.javaClass.simpleName}" } }
        }
        when {
            !overlay.showBuildings || !LandmarkLayer.available -> set(false)
            ready() -> set(true)
            overlay.buildings.idle -> { }
            lapse == null -> lapse = Runnable { lapse = null; if (overlay.showBuildings && !ready() && !overlay.buildings.idle) set(false) }.also { main.postDelayed(it, 4000L) }
        }
    }

    /**
     * The map's own 3D buildings shown or not. Hidden altogether while ours are drawn, not only emptied by their filter: MapLibre stops
     * hiding the names above the horizon behind the sky (see LandmarkLayer.drawCap) as soon as a 3D layer lies under them, even an
     * empty one, and the names of streets behind you hung in the sky (#753).
     */
    private fun showOwn(st: Style) {
        try { st.getLayer("building-3d")?.setProperties(PropertyFactory.visibility(if (showBuildings && !satShown && !mapsOwnOff) "visible" else "none")) } catch (e: Throwable) { }
    }

    /** The map's building filter: its own, less the blocks under landmarks, less our own buildings' area. */
    private fun applyFilters(st: Style) {
        if (baseFilters.isEmpty()) for (id in groups) { val l = st.getLayer(id); baseFilters[id] = (l as? FillExtrusionLayer)?.filter }
        val off = mapsOwnOff
        showOwn(st)
        // (MapLibre's "within" test only works on points and lines, never on building outlines, so the map's own buildings can't be
        // switched off area by area: once ours are drawn, theirs are off altogether; ours reach to the distance the map shows)
        fun both(old: Expression?, x: Expression?): Expression? = if (x == null) old else if (old == null) x else Expression.all(old, x)
        val fs = groups.map { id -> if (off) Expression.literal(false) else both(baseFilters[id], lmOutside) ?: Expression.literal(true) }
        val sig = fs.joinToString("|")
        if (filterSet[st] == sig) return
        filterSet[st] = sig
        for ((k, id) in groups.withIndex()) {
            val f = fs[k]
            when (val l = st.getLayer(id)) { is FillExtrusionLayer -> l.setFilter(f); is org.maplibre.android.style.layers.LineLayer -> l.setFilter(f) }
        }
    }

    /** The ring pushed out from its middle by [m] metres (the outlines are close to convex, so this is a fair way to grow one). */
    private fun grow(ring: JSONArray, m: Double): JSONArray {
        val n = ring.length() - 1
        if (n < 3) return ring
        var cx = 0.0; var cy = 0.0
        for (i in 0 until n) { val p = ring.getJSONArray(i); cx += p.getDouble(0); cy += p.getDouble(1) }
        cx /= n; cy /= n
        val kx = 111320.0 * Math.cos(Math.toRadians(cy)); val ky = 110574.0
        val out = JSONArray()
        for (i in 0 until n) {
            val p = ring.getJSONArray(i)
            val dx = (p.getDouble(0) - cx) * kx; val dy = (p.getDouble(1) - cy) * ky
            val d = Math.max(Math.sqrt(dx * dx + dy * dy), 0.1); val f = (d + m) / d
            out.put(JSONArray().put(cx + dx * f / kx).put(cy + dy * f / ky))
        }
        out.put(out.getJSONArray(0))
        return out
    }

    /** A round landmark badge (a pale blue disc with a white ring and a small columned building), like Mapbox's landmark icons. */
    private fun badge(): android.graphics.Bitmap {
        val n = 96; val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val m = n / 2f
        p.color = 0x33000000; c.drawCircle(m, m + 2f, 44f, p)
        p.color = android.graphics.Color.WHITE; c.drawCircle(m, m, 44f, p)
        p.shader = android.graphics.LinearGradient(0f, 8f, 0f, n - 8f, 0xFFD6E8F8.toInt(), 0xFF9CC4E8.toInt(), android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(m, m, 38f, p); p.shader = null
        p.color = android.graphics.Color.WHITE
        val path = android.graphics.Path(); path.moveTo(m, 24f); path.lineTo(m + 22f, 40f); path.lineTo(m - 22f, 40f); path.close(); c.drawPath(path, p)
        c.drawRect(m - 22f, 43f, m + 22f, 47f, p)
        for (k in -1..1) c.drawRect(m + k * 14f - 3.5f, 49f, m + k * 14f + 3.5f, 66f, p)
        c.drawRect(m - 24f, 68f, m + 24f, 72f, p)
        return bmp
    }

    /** The landmark badges and names (only for landmarks whose model is ready). */
    private fun setPins(@Suppress("UNUSED_PARAMETER") ctx: Context, st: Style) {
        // (only when the set has changed: handing the map thousands of badges again is slow)
        val j = pinsJson ?: return
        val sig = "${readyList.size}:${j.length}"
        if (sig == pinsSet) return
        pinsSet = sig
        st.getSourceAs<GeoJsonSource>("landmark-pins")?.setGeoJson(j)
    }

    /** The one-way street arrow, pointing along the road: white with a thin grey edge (softer at night). */
    private fun onewayArrow(d: Float, night: Boolean): android.graphics.Bitmap {
        val bmp = android.graphics.Bitmap.createBitmap(Math.round(26 * d), Math.round(14 * d), android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); c.scale(d, d)
        val a = android.graphics.Path().apply { moveTo(3f, 7f); lineTo(21f, 7f); moveTo(16f, 3f); lineTo(22f, 7f); lineTo(16f, 11f) }
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND
        }
        p.color = if (night) 0xFF2E3444.toInt() else 0xFF7F8CA3.toInt(); p.strokeWidth = 4.2f; c.drawPath(a, p)
        p.color = if (night) 0xFFC9D3E8.toInt() else 0xFFFFFFFF.toInt(); p.strokeWidth = 2.2f; c.drawPath(a, p)
        return bmp
    }

    /** The road number badges' pictures: a rounded box with a thin edge, stretched round the number (only its middle stretches, so the corners stay round). */
    private fun addShields(ctx: Context, st: Style) {
        val d = ctx.resources.displayMetrics.density
        fun shield(fill: Int, edge: Int): android.graphics.Bitmap {
            val w = Math.round(20 * d); val h = Math.round(16 * d); val r = 3.5f * d; val e = Math.max(1f, 1.2f * d)
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            p.color = edge; c.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, p)
            p.color = fill; c.drawRoundRect(e, e, w - e, h - e, r - e / 2, r - e / 2, p)
            return bmp
        }
        val w = 20 * d; val h = 16 * d; val k = 5f * d
        val sx = listOf(org.maplibre.android.maps.ImageStretches(k, w - k)); val sy = listOf(org.maplibre.android.maps.ImageStretches(k, h - k))
        val content = org.maplibre.android.maps.ImageContent(2f * d, 2f * d, w - 2f * d, h - 2f * d)
        for (night in listOf(false, true)) st.addImage(MapExtras.onewayIcon(night), onewayArrow(d, night))
        st.addImage(MapExtras.SHIELD_BLUE, shield(0xFF2D6FD0.toInt(), 0xFFFFFFFF.toInt()), sx, sy, content)
        st.addImage(MapExtras.SHIELD_GREEN, shield(0xFF1F7A3C.toInt(), 0xFFFFFFFF.toInt()), sx, sy, content)
        st.addImage(MapExtras.SHIELD_WHITE, shield(0xFFFFFFFF.toInt(), 0xFF111111.toInt()), sx, sy, content)
    }

    private fun addPins(ctx: Context, st: Style, dark: Boolean): String {
        st.addImage("lm-badge", badge())
        setPins(ctx, st)
        val layer = org.maplibre.android.style.layers.SymbolLayer("landmark-pins", "landmark-pins").withProperties(
            PropertyFactory.iconImage("lm-badge"), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(false), PropertyFactory.iconPadding(3f),
            PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, 0.42f), Expression.stop(14, 0.62f), Expression.stop(18, 0.5f))),
            PropertyFactory.textField(Expression.get("name")), PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(11f), PropertyFactory.textOffset(arrayOf(0f, 1.5f)), PropertyFactory.textAnchor(org.maplibre.android.style.layers.Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textOptional(true), PropertyFactory.textMaxWidth(7f),
            PropertyFactory.textColor(if (dark) "#CDD1DE" else "#B2478F"), PropertyFactory.textHaloColor(if (dark) "#212831" else "#FFFFFF"), PropertyFactory.textHaloWidth(1.4f))
        layer.minZoom = 10f
        layer.setProperties(PropertyFactory.visibility(if (showLandmarks) "visible" else "none"))
        st.addLayer(layer)
        return "pins"
    }

    private var lastOccAt = 0L

    /**
     * Landmarks are drawn over the map, so a map building in front of one wouldn't hide it. This asks the map for the building blocks it is drawing
     * around the landmarks in view and hands them to the landmark layer as hiding shapes (the buildings stay put in the world, so a lookup stays good as
     * the camera moves). [full]: when the map has stopped (every landmark in view, up to 8); while it moves, only up to 2 landmarks that have none yet,
     * and not more often than every 1.5 s.
     */
    private fun updateOccluders(map: MapLibreMap, view: MapView, overlay: LandmarkLayer, full: Boolean) {
        val cp = map.cameraPosition; val tg = cp.target ?: return
        if (cp.zoom < 14.6) return
        val now = android.os.SystemClock.uptimeMillis()
        if (!full && now - lastOccAt < 1500L) return
        lastOccAt = now
        val d = view.resources.displayMetrics.density
        val w = view.width.toFloat(); val h = view.height.toFloat()
        if (w <= 0f || h <= 0f) return
        for (c in overlay.occlusionTargets(tg.latitude, tg.longitude, if (full) 5 else 2, !full)) {
            val p = map.projection.toScreenLocation(LatLng(c.lat, c.lon))
            if (p.x < -300f * d || p.x > w + 300f * d || p.y < -300f * d || p.y > h + 300f * d) continue
            val r = android.graphics.RectF((p.x - 320f * d).coerceAtLeast(0f), (p.y - 380f * d).coerceAtLeast(0f), (p.x + 320f * d).coerceAtMost(w), (p.y + 260f * d).coerceAtMost(h))
            if (r.width() < 4f || r.height() < 4f) continue
            val feats = map.queryRenderedFeatures(r, "building-3d")
            overlay.setOccluders(c.id, cp.zoom, feats)
        }
    }

    private var areaAt = doubleArrayOf(999.0, 999.0, 0.0, 0.0, 0.0)

    /**
     * The map's buildings in view, for the trees (so a building in front hides a tree). Only when the map has stopped and has moved or turned
     * a fair way since last time, as looking up every building on the screen is slow in a big city.
     */
    private fun updateAreaOccluders(map: MapLibreMap, @Suppress("UNUSED_PARAMETER") view: MapView, overlay: LandmarkLayer) {
        val cp = map.cameraPosition; val tg = cp.target ?: return
        if (cp.zoom < 14.0) return
        val a = areaAt
        // (the copy reaches 1.25 km round where it was made, so it's only remade after the map has moved a fair way)
        if (LandmarkIndex.metres(tg.latitude, tg.longitude, a[0], a[1]) < 450.0) return
        val st = map.style ?: return
        val src = st.getSourceAs<org.maplibre.android.style.sources.VectorSource>("omt") ?: return
        // every building in the map's loaded tiles (not only those on the screen), so the copy still hides things after the map turns or moves
        val feats = src.querySourceFeatures(arrayOf("building"), null)
        areaAt = doubleArrayOf(tg.latitude, tg.longitude, cp.zoom, cp.bearing, cp.tilt)
        overlay.setAreaOccluders(tg.latitude, tg.longitude, cp.zoom, feats)
    }

    /** Until when the camera is on a long sweep (a route's overview, flying to a place) on a slower device; 0: it isn't. */
    @Volatile private var sweepUntil = 0L
    fun sweeping(): Boolean = sweepUntil != 0L && android.os.SystemClock.uptimeMillis() < sweepUntil

    @Volatile private var greensAt = doubleArrayOf(999.0, 999.0)
    private var greensWhen = 0L

    /**
     * The map's woods and parks around the camera, from its own tiles, for the trees, and its roads, so no tree stands on one. [moving]:
     * while the map moves (only after it has gone 300 m, and at most every 3 s); when it stops also again after 5 s in the same place, as
     * map tiles still loading the first time had left the trees out until it moved on.
     */
    private fun updateGreens(map: MapLibreMap, overlay: LandmarkLayer, moving: Boolean = false) {
        val cp = map.cameraPosition; val tg = cp.target ?: return
        if (cp.zoom < 14.2) return
        val now = android.os.SystemClock.elapsedRealtime()
        val far = LandmarkIndex.metres(tg.latitude, tg.longitude, greensAt[0], greensAt[1]) >= 300.0
        if (moving) { if (!far || now - greensWhen < 3000L) return }
        else if (!far && now - greensWhen < 5000L) return
        // (read in the background from the map's own tiles: asking the open map for them stopped it drawing, see [TileRoads])
        if (!roadBusy.compareAndSet(false, true)) return
        greensWhen = now
        val lat = tg.latitude; val lon = tg.longitude
        roadWork.execute {
            try {
                val parts = PerfStats.timed("parks and roads (background)") { TileRoads.around(overlay.buildings, lat, lon, 1800.0) } ?: return@execute
                fun pts(a: DoubleArray) = List(a.size / 2) { org.maplibre.geojson.Point.fromLngLat(a[2 * it], a[2 * it + 1]) }
                val greens = ArrayList<org.maplibre.geojson.Feature>(); val roads = ArrayList<org.maplibre.geojson.Feature>()
                for (p in parts) {
                    for (g in p.areas) greens += org.maplibre.geojson.Feature.fromGeometry(org.maplibre.geojson.Polygon.fromLngLats(g.rings.map { pts(it) })).also { it.addStringProperty("class", g.cls) }
                    for (l in p.lines) if (!l.tunnel) roads += org.maplibre.geojson.Feature.fromGeometry(org.maplibre.geojson.LineString.fromLngLats(pts(l.pts))).also { it.addStringProperty("class", l.cls) }
                }
                greensAt = doubleArrayOf(lat, lon)
                overlay.setGreens(greens, roads)
                overlay.farGreens(lat, lon)
            } catch (e: Throwable) { lastStatus = "greens: ${e.javaClass.simpleName}" } finally { roadBusy.set(false) }
        }
    }

    private val roadWork = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "tile-roads").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }
    private val roadBusy = java.util.concurrent.atomic.AtomicBoolean(false); private val sendBusy = java.util.concurrent.atomic.AtomicBoolean(false)

    @Volatile private var roadsSentAt = doubleArrayOf(0.0, 0.0); private var roadsSentWhen = 0L
    /**
     * While driving on this map, the Mapbox map underneath is hidden and can't read its roads: this map's roads near the middle are
     * given to it instead (the lamp posts stand along them, and their arms and the traffic lights turn by them, round this map's
     * middle). Only after the map has moved on 100 m, at most about once a second.
     */
    private fun sendRoads(map: MapLibreMap, nav: MapBinding, overlay: LandmarkLayer) {
        val cp = map.cameraPosition; val tg = cp.target ?: return
        // (however far out the map is: the arrow is kept on these roads with no route. It used to get only the big ones zoomed out, and
        // none at all further out, so it drifted off the road there)
        val close = cp.zoom >= 13.8
        val now = android.os.SystemClock.elapsedRealtime()
        if (LandmarkIndex.metres(tg.latitude, tg.longitude, roadsSentAt[0], roadsSentAt[1]) < 100.0 && now - roadsSentWhen < 15000L) return
        if (now - roadsSentWhen < (if (close) 1200L else 3000L)) return
        if (!sendBusy.compareAndSet(false, true)) return
        roadsSentWhen = now
        val lat0 = tg.latitude; val lon0 = tg.longitude; val zoom = cp.zoom
        roadWork.execute {
            try {
                val parts = PerfStats.timed("roads (background)") { TileRoads.around(overlay.buildings, lat0, lon0, if (close) 1300.0 else 600.0) } ?: return@execute
                val dLat = (if (close) 1300.0 else 600.0) / 111320.0; val dLon = dLat / Math.max(0.2, Math.cos(Math.toRadians(lat0)))
                val out = ArrayList<MapBinding.MirrorRoad>()
                // (the roads right round you first: in a big city the limit was reached before the one you were on)
                for (round in 0..1) for (p in parts) for (l in p.lines) {
                    if (out.size > 3000) break
                    if (l.tunnel || l.cls == "rail") continue
                    val a = DoubleArray(l.pts.size); var near = false; var beside = false; var i = 0
                    while (i + 1 < a.size) {
                        a[i] = l.pts[i + 1]; a[i + 1] = l.pts[i]
                        if (Math.abs(a[i] - lat0) < dLat && Math.abs(a[i + 1] - lon0) < dLon) near = true
                        if (Math.abs(a[i] - lat0) < 0.0036 && Math.abs(a[i + 1] - lon0) < 0.0036 * dLon / dLat) beside = true
                        i += 2
                    }
                    if (!near || beside != (round == 0)) continue
                    // (named as the Mapbox map names its roads)
                    val cls = when (l.cls) { "minor" -> "street"; "motorway", "trunk", "primary", "secondary", "tertiary" -> if (l.ramp) l.cls + "_link" else l.cls; else -> l.cls }
                    out += MapBinding.MirrorRoad(cls, l.oneway, a, l.name)
                }
                roadsSentAt = doubleArrayOf(lat0, lon0)
                nav.roadsFromMirror(out, LL(lat0, lon0), zoom)
            } catch (e: Throwable) { lastStatus = "roads: ${e.javaClass.simpleName}" } finally { sendBusy.set(false) }
        }
    }

    /** Set by the open map: re-does the hidden blocks and badges (after the library listed or downloaded something). */
    @Volatile private var refreshHook: (() -> Unit)? = null
    fun libraryChanged() { refreshHook?.invoke() }
    /** Set by the map on the main screen: a two-finger tilt started (false) or ended (true). */
    @Volatile private var gestureHook: ((Boolean) -> Unit)? = null

    /** Light direction for the 3D buildings, the same numbers the style's light uses (radial, azimuth, polar), shared with the landmark drawing. */
    const val LIGHT_AZIMUTH = 215.0
    const val LIGHT_POLAR = 48.0

    /** The free satellite photos (Sentinel-2 cloudless 2016 by EOX, CC BY 4.0: free for any use), for everyone with no TomTom key. */
    private const val FREE_SAT = "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg"
    const val FREE_SAT_CREDIT = "Sentinel-2 cloudless 2016 by EOX (contains modified Copernicus Sentinel data 2016)"
    const val TOMTOM_SAT_CREDIT = "© TomTom"

    /**
     * Satellite photos under the map's roads and names: TomTom's sharp ones with [tomTomKey] (the user's own key), otherwise the free
     * Sentinel-2 ones (sharp from far out, blurry at street level). The map's own ground, water, parks and buildings are hidden, and its
     * roads are drawn faintly over the photos, as on the Mapbox satellite map.
     */
    private fun withSatellite(j: JSONObject, tomTomKey: String?) {
        val src = JSONObject().put("type", "raster").put("tileSize", 256).put("minzoom", 0)
        if (tomTomKey != null) src.put("tiles", JSONArray().put("https://api.tomtom.com/map/1/tile/sat/main/{z}/{x}/{y}.jpg?key=" + java.net.URLEncoder.encode(tomTomKey, "UTF-8")))
            .put("maxzoom", 19).put("attribution", TOMTOM_SAT_CREDIT)
        // (the free photos have no more detail past zoom 15: closer in, the map enlarges those, which saves downloads)
        else src.put("tiles", JSONArray().put(FREE_SAT)).put("maxzoom", 15).put("attribution", FREE_SAT_CREDIT)
        j.getJSONObject("sources").put("satellite", src)
        val layers = j.getJSONArray("layers"); val out = JSONArray()
        val hidden = setOf("water", "waterway", "park", "aeroway-area", "aeroway-runway", "rail", "building", "building-3d", "scenery", "road-path", "road-path-area", "road-tunnel")
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i); val id = l.optString("id")
            if (id in hidden || id.startsWith("landuse-") || id.startsWith("landcover-") || id.contains("-casing")) continue
            if (id.startsWith("road-") && l.optString("type") == "line") l.optJSONObject("paint")?.put("line-opacity", 0.5)
            // (names: white with a thin dark edge. The map's own grey letters in a thick white edge were hard to read over photos, #778)
            if (l.optString("type") == "symbol" && "shield" !in id) l.optJSONObject("paint")?.let { p -> if (p.has("text-halo-color")) {
                p.put("text-color", "#FFFFFF").put("text-halo-color", "#1B2233").put("text-halo-width", 1.3)
                if (id == "road-label") l.optJSONObject("layout")?.put("text-font", JSONArray().put("Noto Sans Bold"))
            } }
            out.put(l)
            if (id == "background") out.put(JSONObject().put("id", "satellite").put("type", "raster").put("source", "satellite")
                .put("paint", JSONObject().put("raster-fade-duration", 200)))
        }
        j.put("layers", out)
    }

    /** For each map style in use (the phone's and the car's), whether its standard lanes are showing. */
    private val stdLanes = java.util.WeakHashMap<Style, Boolean>()

    /** The lane data each map style in use was last given. Main thread. */
    private val lanesIn = java.util.WeakHashMap<Style, String>()
    private fun giveLanes(st: Style, data: String) {
        val src = st.getSourceAs<GeoJsonSource>(LaneLines.SOURCE) ?: return
        PerfStats.timed("lanes to the map") { src.setGeoJson(data) }; lanesIn[st] = data
    }

    /** The standard lanes shown only where the real ones aren't here (yet). The map is only touched when that changes. Main thread. */
    private fun standardLanes(map: MapLibreMap, lat: Double, lon: Double, zoom: Double) {
        if (zoom < 14.5) return
        val st = map.style ?: return
        // (the newest lanes given to this map if it hasn't got them: they go to the map that asked, and one set up while they were on
        // their way, or the car's beside the phone's, was left with none)
        val d = LaneLines.data
        if (d != null && lanesIn[st] !== d) giveLanes(st, d)
        val on = lanesIn[st] == null || !LaneLines.covers(lat, lon)
        if ((stdLanes[st] ?: true) == on) return
        stdLanes[st] = on
        try { for (l in st.layers) if (l.id.startsWith(LaneShapes.STANDARD)) l.setProperties(PropertyFactory.visibility(if (on) "visible" else "none")) } catch (e: Throwable) { }
    }

    /** [a] with a share [k] of [b] mixed in (#RRGGBB). */
    internal fun mix(a: String, b: String, k: Double): String {
        fun c(s: String, i: Int) = s.substring(1 + 2 * i, 3 + 2 * i).toInt(16)
        return "#" + (0..2).joinToString("") { i -> String.format(java.util.Locale.US, "%02X", Math.round(c(a, i) + (c(b, i) - c(a, i)) * k).toInt().coerceIn(0, 255)) }
    }
    private val HEX6 = Regex("#[0-9A-Fa-f]{6}")
    /**
     * At night, zoomed far out, the land and the sea were almost equally dark: there the land is lighter and the sea darker, both easing
     * back to their usual colours by the time a town fills the screen. Done last, so it follows the theme or your own colours.
     */
    internal fun farOut(layers: JSONArray) {
        for (i in 0 until layers.length()) {
            val l = layers.optJSONObject(i) ?: continue
            val id = l.optString("id")
            val sea = id == "water"
            val land = id == "background" || id == "park" || id.startsWith("landuse-") || id.startsWith("landcover-")
            if (!sea && !land) continue
            val pt = l.optJSONObject("paint") ?: continue
            val key = if (id == "background") "background-color" else "fill-color"
            val v = pt.opt(key) as? String ?: continue
            if (!HEX6.matches(v)) continue
            pt.put(key, JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom"))
                .put(6.5).put(if (sea) mix(v, "#000000", 0.28) else mix(v, "#C8D0E4", 0.24)).put(10).put(v))
        }
    }

    /**
     * A soft lighter edge round lakes, rivers and the sea, in the water's own colour (the theme's or yours) made paler: fainter at night, so
     * it's never taken for a route. Drawn under the water, so only the part outside it shows: a river the map data cuts into several areas
     * gets no lines across it. From zoom 11 (further out it would only thicken the coast).
     */
    internal fun shoreline(layers: JSONArray, dark: Boolean): JSONArray {
        val out = JSONArray()
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i)
            val v = if (l.optString("id") == "water") l.optJSONObject("paint")?.opt("fill-color") as? String else null
            if (v != null && HEX6.matches(v)) for ((id, white, wide) in listOf(Triple("water-edge-soft", if (dark) 0.09 else 0.55, 3.2), Triple("water-edge", if (dark) 0.16 else 0.30, 1.5))) {
                val soft = id == "water-edge-soft"
                fun by(a: Double, b: Double, c: Double) = JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom")).put(11).put(a * wide).put(15).put(b * wide).put(18).put(c * wide)
                val e = JSONObject().put("id", id).put("type", "line").put("source", l.opt("source")).put("source-layer", l.opt("source-layer")).put("minzoom", 11)
                    .put("layout", JSONObject().put("line-join", "round"))
                    .put("paint", JSONObject().put("line-color", mix(v, "#FFFFFF", white)).put("line-width", by(1.2, 4.0, 7.0)).put("line-blur", if (soft) by(0.4, 1.2, 2.0) else 0.5))
                l.opt("filter")?.let { e.put("filter", it) }
                out.put(e)
            }
            out.put(l)
        }
        return out
    }

    /** The map's street names as chosen for the car screen (#840): "main" keeps those of the main roads, "off" none. */
    private fun fewerStreetNames(style: String, mode: String): String {
        if (mode != "main" && mode != "off") return style
        val j = JSONObject(style); val layers = j.getJSONArray("layers")
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i); val id = l.optString("id")
            if (id != "road-label" && id != MapExtras.ROUTE_NAMES) continue
            val layout = l.optJSONObject("layout") ?: continue
            if (mode == "off") { layout.put("visibility", "none"); continue }
            // (the roads along your route keep theirs: that layer is left as it is)
            val name = layout.opt("text-field") ?: continue
            if (id == "road-label") layout.put("text-field", JSONArray().put("match").put(JSONArray().put("get").put("class"))
                .put(JSONArray().put("motorway").put("trunk").put("primary").put("secondary")).put(name).put(""))
        }
        return j.toString()
    }

    internal fun withScenery(style: String, dark: Boolean, trafficKey: String? = null, dusk: Boolean = false, satellite: Boolean = false, satKey: String? = null, theme: MapTheme? = null, lat: Double = 51.0, lon: Double = 0.0, dawn: Boolean = false): String {
        val j = JSONObject(style)
        // the light for the 3D buildings (white, so it doesn't tint them), a little stronger than the Mapbox-engine map's
        j.put("light", JSONObject().put("anchor", "viewport").put("position", JSONArray().put(1.25).put(LIGHT_AZIMUTH).put(LIGHT_POLAR))
            .put("intensity", if (dark) 0.4 else 0.15).put("color", "#FFFFFF"))
        val z = { a: Number, b: Number, c: Number, d: Number, e: Number, f: Number -> JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom")).put(a).put(b).put(c).put(d).put(e).put(f) }
        // (these colours are put in after the theme has been applied, so they go through it too)
        fun tc(hex: String) = theme?.fn(hex) ?: hex
        val layers = j.getJSONArray("layers"); val out = JSONArray()
        // day colours measured from Mapbox's own map: light grey-white ground, white roads with blue-grey edges
        // (measured again from the Mapbox map in its Horizon look: a neutral light grey ground, blue-grey streets with slightly darker
        // main roads and only a faint edge, and a fresher green)
        val swap = mapOf("#EEEDE8" to "#EAEAEA", "#ECEBE6" to "#EAEAEA", "#C5CDDA" to "#B5BDC2", "#AFB9C9" to "#AAB2B8", "#A9B5C8" to "#ACB4BA", "#95A1B5" to "#9AA3AA",
            "#C6E4B4" to "#B4DDAB", "#A3D28F" to "#ACD8A2", "#B8DEA3" to "#B2DDA8", "#B6DDF5" to "#9CCCF0")
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i)
            if (!dark) l.optJSONObject("paint")?.let { pt ->
                for (key in arrayOf("background-color", "fill-color", "line-color")) { val v = pt.opt(key); if (v is String) swap[v.uppercase()]?.let { pt.put(key, it) } }
            }
            // (Mapbox's night ground, measured: a slate a touch lighter than ours, with lighter, greyer streets)
            if (dark && !dusk && !dawn) l.optJSONObject("paint")?.let { pt ->
                // (then darker: that ground was measured from a map seen by day, and glared in a dark car)
                val night = mapOf("#232A3A" to "#222737", "#242B3B" to "#232838", "#4B5163" to "#4B5162", "#3A3F4E" to "#363B4A", "#575D70" to "#585E70", "#40455A" to "#3D4254")
                for (key in arrayOf("background-color", "fill-color", "line-color")) { val v = pt.opt(key); if (v is String) night[v.uppercase()]?.let { pt.put(key, it) } }
            }
            // (Mapbox's dusk ground, measured: a lighter, greyer slate than ours)
            if (dark && dusk) l.optJSONObject("paint")?.let { pt ->
                val ev = mapOf("#262E44" to "#2F3247", "#283048" to "#313449")
                for (key in arrayOf("background-color", "fill-color", "line-color")) { val v = pt.opt(key); if (v is String) ev[v.uppercase()]?.let { pt.put(key, it) } }
            }
            // (Mapbox's water at night is a deep navy)
            if (dark && l.optString("id") == "water") l.optJSONObject("paint")?.put("fill-color", tc(if (dawn) "#355680" else if (dusk) "#1E3455" else "#182B49"))
            // (rivers' and streams' lines the same colour as the water, so no lighter line runs up the middle of a river)
            if (dark && l.optString("id") == "waterway") l.optJSONObject("paint")?.put("line-color", tc(if (dawn) "#355680" else if (dusk) "#1E3455" else "#182B49"))
            // (Mapbox's night greens, measured: parks, grass and woods all one soft grey-green)
            if (dark) when (l.optString("id")) {
                // (measured again: a little lighter and greener than they were)
                "park", "landuse-green", "landcover-grass" -> l.getJSONObject("paint").put("fill-color", tc(if (dawn) "#4A655F" else if (dusk) "#3B4C46" else "#304039"))
                "landcover-wood" -> l.getJSONObject("paint").put("fill-color", tc(if (dawn) "#445E58" else if (dusk) "#394A44" else "#2D3D37"))
            }
            if (!dark) when (l.optString("id")) {
                "water" -> l.getJSONObject("paint").put("fill-color", tc("#9CCCF0"))
                "waterway" -> l.getJSONObject("paint").put("line-color", tc("#9CCCF0"))
                "park", "landuse-green" -> l.getJSONObject("paint").put("fill-color", tc("#B2DDA8"))
            }
            // roads a little wider close in, with softer edges, as Mapbox's are at street level; and much thinner further out, as Mapbox's
            // are (they stayed too wide as you zoomed out, and the streets ran together)
            val rid = l.optString("id")
            if (rid.startsWith("road-") && rid != "road-label" && rid != "road-tunnel" && l.optString("type") == "line") {
                val w = l.optJSONObject("paint")?.optJSONArray("line-width")
                if (w != null && w.optString(0) == "interpolate") {
                    var k = 3
                    while (k + 1 < w.length()) { val zz = w.optDouble(k); val f = if (zz >= 16.0) 1.25 else if (zz >= 14.0) 0.92 else if (zz >= 12.0) 0.55 else 0.45; w.put(k + 1, w.optDouble(k + 1) * f); k += 2 }
                }
                if (rid.endsWith("-casing")) l.getJSONObject("paint").put("line-blur", z(14, 0, 16, 0.8, 19, 1.6))
            }
            // with Horizon's own traffic, motorways and trunk roads are grey by day, not yellow: it doesn't cover every road, and a yellow road
            // with no traffic on it looked like a slow one (left alone where the driver chose their own colour for the main roads)
            if (!dark && trafficKey == HorizonTraffic.MARK && (rid.startsWith("road-motorway") || rid.startsWith("road-trunk")) && tc("#F4D58F") != tc("#A9B5C8"))
                l.optJSONObject("paint")?.put("line-color", tc(if (rid.endsWith("-casing")) "#8E979F" else "#A3ABB4"))
            // motorways and trunk roads turn from yellow to the lanes' own grey as you get close, whether or not their lanes have loaded
            if (rid.startsWith("road-motorway") || rid.startsWith("road-trunk")) l.optJSONObject("paint")?.let { pt ->
                val far = pt.opt("line-color")
                if (far is String) pt.put("line-color", JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom"))
                    .put(14.8).put(far).put(15.6).put(LaneShapes.surface(dark)))
            }
            // fewer labels, as Mapbox's 3D view has: street names from town zoom in, spaced out (#733); district names only from further out
            when (l.optString("id")) {
                // street names in spaced capitals, as on the Mapbox map
                "road-label" -> { l.put("minzoom", 14.3); l.getJSONObject("layout").put("symbol-spacing", 300).put("text-padding", 8).put("text-transform", "uppercase").put("text-letter-spacing", 0.12) }
                // shops and places with coloured circle icons, from zoom 15, as on the Mapbox map
                // (petrol stations and chargers from zoom 13, the rest closer in, the most useful first: see MapExtras.poiFilter)
                "poi-r1" -> { for (x in MapExtras.poiLayers(l, dark)) out.put(x); continue }
                "poi-r7" -> { l.put("minzoom", 18.0); MapExtras.restylePoi(l, dark) }
                "place-village", "place-small" -> { l.put("maxzoom", 15.0); l.optJSONObject("paint")?.put("text-opacity", 0.85) }
            }
            // the lane markings (from OpenStreetMap, see LaneLines): just under the buildings, over the map's own roads; then the roads on
            // bridges again, so one that crosses over a motorway is drawn over its lanes, and the lanes on bridges over those
            if (l.optString("id") == "building") {
                for (x in LaneShapes.standardLayers(dark, lat, lon)) out.put(x)
                for (x in LaneShapes.layers(LaneLines.SOURCE, dark)) out.put(x)
                val bridges = ArrayList<JSONObject>()
                for (k in 0 until out.length()) {
                    val r = out.optJSONObject(k) ?: continue
                    val id = r.optString("id")
                    if (!id.startsWith("road-") || id == "road-tunnel" || id == "road-label" || r.optString("type") != "line") continue
                    val copy = JSONObject(r.toString()).put("id", "$id-bridge")
                    val f = r.opt("filter")
                    val isBridge = JSONArray().put("==").put(JSONArray().put("get").put("brunnel")).put("bridge")
                    copy.put("filter", if (f != null) JSONArray().put("all").put(f).put(isBridge) else isBridge)
                    bridges += copy
                }
                for (x in bridges) out.put(x)
                for (x in LaneShapes.standardLayers(dark, lat, lon, bridge = true)) out.put(x)
                for (x in LaneShapes.layers(LaneLines.SOURCE, dark, bridge = true)) out.put(x)
                // live traffic colours over the roads (with the user's own TomTom key), under the buildings and labels
                if (trafficKey == HorizonTraffic.MARK) out.put(MapExtras.horizonLayer())
                else if (trafficKey == HereTraffic.MARK) { out.put(MapExtras.hereLayer(MapExtras.trafficLayer())); for (x in MapExtras.closedLayers()) out.put(MapExtras.hereLayer(x)) }
                else if (trafficKey != null) { out.put(MapExtras.trafficLayer()); for (x in MapExtras.closedLayers()) out.put(x) }
            }
            if (l.optString("id") == "building-3d") {
                // 3D buildings from zoom 14.1, full height by 15.1 (a bit earlier than the Mapbox-engine map; earlier than that was too slow, as a tilted view then holds thousands of buildings)
                l.put("minzoom", 14.0)
                // solid, not see-through (Mapbox's are solid; 90 to 96 percent made overlapping buildings show through each other, and is slower to draw)
                l.getJSONObject("paint").put("fill-extrusion-opacity", 1.0)
                l.getJSONObject("paint").getJSONArray("fill-extrusion-height").let { it.put(3, 14.1); it.put(5, 15.1) }
                // (houses with the default height at a low two storeys, as ours and Mapbox's are)
                fun six(a: JSONArray) { for (k in 0 until a.length()) { val x = a.opt(k); if (x is JSONArray) six(x) else if (x is Number && x.toDouble() == 9.0) a.put(k, 5.0) } }
                six(l.getJSONObject("paint").getJSONArray("fill-extrusion-height"))
                run { val col = l.getJSONObject("paint").getJSONArray("fill-extrusion-color"); val set = themed(buildingSet(dark, dusk, dawn), theme); for (k in 0 until 4) col.put(4 + 2 * k, set[k]) }
                // soft shading at the foot of every building (a faint blurred outline on the ground, under the 3D shapes; it only shows once the buildings have grown)
                val ao = JSONObject().put("id", "building-ao").put("type", "line").put("source", l.optString("source")).put("source-layer", l.optString("source-layer"))
                    .put("minzoom", 15.3)
                    .put("layout", JSONObject().put("line-join", "round"))
                    .put("paint", JSONObject().put("line-color", if (dark) "#000000" else "#4A4F63")
                        .put("line-width", z(15.3, 3, 17, 6, 19, 10))
                        .put("line-blur", z(15.3, 3, 17, 5, 19, 8))
                        .put("line-opacity", z(15.4, 0, 16.0, if (dark) 0.4 else 0.2, 19, if (dark) 0.4 else 0.2)))
                l.opt("filter")?.let { ao.put("filter", it) }
                // (the soft shading is no longer added: a blurred outline round every building was too much work in dense cities like New York)
                out.put(l); continue
            }
            out.put(l)
            // arrows on one-way streets: on the road, under the 3D buildings and the route line
            if (l.optString("id") == "building") out.put(MapExtras.onewayLayer("omt", dark))
        }
        if (!satellite) theme?.look?.let { MapThemes.paint(out, it, dark) }
        val edged = if (satellite) out else shoreline(out, dark)
        if (dark && !satellite) farOut(edged)
        // road number badges, just over the street names
        val withBadges = JSONArray(); var names: JSONObject? = null
        for (i in 0 until edged.length()) { val l = edged.getJSONObject(i); withBadges.put(l); if (l.optString("id") == "housenumber") withBadges.put(HouseNumbers.nearLayer(l)); if (l.optString("id") == "road-label") { names = l; withBadges.put(MapExtras.shieldLayer("omt")) } }
        // (last, so the road you're following gets its name before the shops along it take the room)
        names?.let { withBadges.put(MapExtras.routeNameLayer(it)) }
        j.put("layers", withBadges)
        if (trafficKey != null) j.getJSONObject("sources").put(MapExtras.TRAFFIC, if (trafficKey == HorizonTraffic.MARK || trafficKey == HereTraffic.MARK) MapExtras.horizonSource() else MapExtras.trafficSource(trafficKey))
        // (the lanes: less simplified and cut into finer tiles than the map does by default, so their lines stay smooth close in)
        j.getJSONObject("sources").put(LaneLines.SOURCE, JSONObject().put("type", "geojson").put("tolerance", 0.15).put("maxzoom", 19)
            .put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}")))
        j.getJSONObject("sources").put(HouseNumbers.NEAR, JSONObject().put("type", "geojson").put("data", JSONObject(HouseNumbers.NONE)))
        j.getJSONObject("sources").put("scenery", JSONObject().put("type", "geojson")
            .put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}")))
        val get = { k: String -> org.json.JSONArray().put("get").put(k) }
        j.getJSONArray("layers").put(JSONObject().put("id", "scenery").put("type", "fill-extrusion").put("source", "scenery").put("minzoom", 15)
            .put("paint", JSONObject().put("fill-extrusion-color", get("c")).put("fill-extrusion-height", get("h"))
                .put("fill-extrusion-base", get("b")).put("fill-extrusion-opacity", 1).put("fill-extrusion-vertical-gradient", true)))
        // landmark pins: a round badge and the name at each landmark (they show from far out, like Mapbox's landmark icons)
        j.getJSONObject("sources").put("landmark-pins", JSONObject().put("type", "geojson").put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}")))
        if (satellite) withSatellite(j, satKey)
        // (the lanes' road surface: at dawn the same lighter grey as the rest of its roads)
        if (dawn && !satellite && theme == null) return j.toString().replace(LaneShapes.surface(true), "#969CB1").replace("107,113,132", "150,156,177")
        return j.toString()
    }

    private var cacheSet = false
    /**
     * Keeps more of the map seen recently on the device (MapLibre keeps 50 MB by default), so places driven through lately still show
     * with no signal: 300 MB on faster devices, 150 MB on others. Set once; the oldest pieces go first when it's full.
     */
    private fun keepMore(ctx: Context) {
        MapNet.install(ctx)
        if (cacheSet) return
        cacheSet = true
        try {
            val mb = if (DeviceClass.strong()) 300L else 150L
            org.maplibre.android.offline.OfflineManager.getInstance(ctx.applicationContext).setMaximumAmbientCacheSize(mb * 1024 * 1024,
                object : org.maplibre.android.offline.OfflineManager.FileSourceCallback { override fun onSuccess() {}; override fun onError(message: String) {} })
        } catch (e: Throwable) { }
    }

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, dark: Boolean = false, light: FloatArray? = null, trafficKey: String? = null, nav: MapBinding? = null, duskLook: Boolean = false, dawnLook: Boolean = false, pixelRatio: Float = 0f, satellite: Boolean = false, satKey: String? = null, hideTraffic: Boolean = false, buildingSee: Int = 0, roofs: Boolean = true, theme: MapTheme? = null, paths: Boolean = true, streetNames: String = "all", trafficGreen: Boolean = true, hills: Boolean = false, trafficHeavy: Boolean = false, sharp: Int = 100, resting: Boolean = false, onStatus: (String) -> Unit) {
        // (Settings › Footpaths and trails, Light traffic in green and Hill shading: set on each new style and when they change)
        val layerOpts = androidx.compose.runtime.rememberUpdatedState(LayerOpts(paths, trafficGreen, hills, trafficHeavy))
        // (walking or cycling: the traffic colours are hidden, as they showed through the route line; switched without reloading the map)
        val trafficHidden = androidx.compose.runtime.rememberUpdatedState(hideTraffic)
        val ctx = LocalContext.current
        // (on the main screen: the route, your arrow and the camera, as the app gives them to the Mapbox map)
        val navLayers = remember { arrayOfNulls<MapLibreNav>(1) }
        // (told by the screen, not worked out from the light: that only arrives a moment after the map opens, and the night colours were
        // then kept at dusk)
        val dusk = dark && duskLook; val dawn = dark && dawnLook
        val view = remember {
            MapLibre.getInstance(ctx.applicationContext)
            keepMore(ctx)
            // (on the car screen drawn at the car map's own larger scale, as Mapbox's is there)
            if (pixelRatio > 0f) MapView(ctx, org.maplibre.android.maps.MapLibreMapOptions.createFromAttributes(ctx).pixelRatio(pixelRatio)) else MapView(ctx)
        }
        val listed = remember { intArrayOf(0) }
        lateinit var overlay: LandmarkLayer
        // (Settings › Performance › Map sharpness: the map is drawn into a smaller picture, which the screen's own hardware scales up to
        // fill the view. Fewer pixels to draw is the biggest saving on a slow graphics chip, and nothing changes size)
        val sharpNow = androidx.compose.runtime.rememberUpdatedState(sharp)
        DisposableEffect(view) {
            val l = android.view.View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> v.post { drawAt(view, sharpNow.value) } }
            view.addOnLayoutChangeListener(l)
            onDispose { view.removeOnLayoutChangeListener(l) }
        }
        LaunchedEffect(sharp) { drawAt(view, sharp) }
        // (Android running low on memory: the map lets go of the tiles it is only keeping in case)
        DisposableEffect(view) {
            val low = object : android.content.ComponentCallbacks2 {
                override fun onConfigurationChanged(c: android.content.res.Configuration) {}
                @Deprecated("Deprecated in Android") override fun onLowMemory() { try { view.onLowMemory() } catch (e: Throwable) { } }
                override fun onTrimMemory(level: Int) { if (level == 10 || level == 15 || level >= 60) try { view.onLowMemory() } catch (e: Throwable) { } }
            }
            ctx.applicationContext.registerComponentCallbacks(low)
            onDispose { try { ctx.applicationContext.unregisterComponentCallbacks(low) } catch (e: Throwable) { } }
        }
        // the status box: the map's own messages, the landmark counts and the landmark layer's state (so a problem can be seen in a screenshot)
        val line = { overlay.check() + "\n" + speed(overlay) + "\nlandmarks: ${listed[0]} listed" + (if (LandmarkStore.status.isNotEmpty()) "; " + LandmarkStore.status else "") + "\n" + overlay.diag() + "\n" + lastStatus + (if (LaneLines.note.isNotEmpty()) "\n" + LaneLines.note + (if (LaneLines.drawn >= 0) "; ${LaneLines.drawn} in view" else "") else "") + (if (tiltNote.isNotEmpty()) "\n" + tiltNote else "") }
        overlay = remember { LandmarkLayer(ctx) { n -> listed[0] = n; android.os.Handler(android.os.Looper.getMainLooper()).post { onStatus(line()) } }.also { it.showShadows = showShadows; it.pxRatio = pixelRatio } }
        val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
        // (day and night: the landmarks' and our own buildings' colours follow the map's)
        // The ground's colours come with a new map style, which takes a moment to load; the 3D buildings' colours and light are ours and change at
        // once, so under a bridge the buildings went dark on a daylight map (joebGer19, #745). They wait for the ground: [groundIs] is the
        // style it has now (null until the first), [newest] the one asked for. 4 seconds at most.
        val groundIs = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
        val newest = remember { arrayOf<Any>("", dark) }
        suspend fun awaitGround() {
            if (groundIs.value == null) return
            kotlinx.coroutines.withTimeoutOrNull(4_000L) { androidx.compose.runtime.snapshotFlow { groundIs.value }.first { it == newest[0] } }
        }
        LaunchedEffect(dark, dusk, dawn, theme?.key) { awaitGround(); overlay.setLook(dark, theme?.fn(landmarkTint(dark, dawn)) ?: landmarkTint(dark, dawn)); overlay.setBuildingColours(themed(buildingSet(dark, dusk, dawn), theme)) }
        // (Settings > Light & 3D: how see-through the 3D buildings are)
        LaunchedEffect(buildingSee) { overlay.buildingSee = buildingSee.coerceIn(0, 85) / 100f; view.getMapAsync { m -> try { m.triggerRepaint() } catch (e: Throwable) { } } }
        LaunchedEffect(roofs) { overlay.buildings.setSloped(roofs) }
        LaunchedEffect(nav) { overlay.sleighOk = !(nav?.onCar == true && BuildConfig.STORE == "play") }
        val refresh = remember {
            Runnable {
                view.getMapAsync { map ->
                    val t = map.cameraPosition.target
                    if (t != null) refreshReady(ctx, main) { map.getStyle { st ->
                        try { overlay.landmarksArrived(); hideUnderLandmarks(ctx, st, t.latitude, t.longitude, true, true); setPins(ctx, st) } catch (e: Throwable) { }
                    } }
                }
            }
        }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        // (resting: covered by the settings. The map stays open but stops drawing and loading, exactly as when the app is put away)
        val rest = androidx.compose.runtime.rememberUpdatedState(resting)
        val restHook = remember { arrayOfNulls<() -> Unit>(1) }
        val myGesture = remember { arrayOfNulls<(Boolean) -> Unit>(1) }; val myMap = remember { arrayOfNulls<MapLibreMap>(1) }
        DisposableEffect(lifecycle, view, overlay) {
            // landmarks newly listed or downloaded by the library: the overlay picks them up, and the hidden blocks and badges are redone (after a short wait, once, for a burst)
            // (once for a burst, but not put off by each new one: in a big city the badges waited until everything had been downloaded)
            val waiting = java.util.concurrent.atomic.AtomicBoolean(false)
            fun soon(ms: Long) { if (waiting.compareAndSet(false, true)) main.postDelayed({ waiting.set(false); refresh.run() }, ms) }
            // (the phone's map and the car screen's take turns, and the one closing may do so after the other has opened: each only ever clears its own)
            val changed: () -> Unit = { overlay.sync(); soon(300L) }; val again: () -> Unit = { soon(1500L) }
            LandmarkStore.onChanged = changed; refreshHook = again
            // (each step only once, in order, however the screen and the app end up closing)
            var stage = 0
            fun upTo(s: Int) {
                while (stage < s) {
                    when (stage) { 0 -> view.onCreate(null); 1 -> view.onStart(); 2 -> view.onResume() }
                    stage++
                }
                while (stage > s) {
                    stage--
                    when (stage) { 2 -> view.onPause(); 1 -> view.onStop(); 0 -> view.onDestroy() }
                }
            }
            var app = 0
            fun go(s: Int) { app = s; upTo(if (rest.value) minOf(s, 1) else s) }
            restHook[0] = { go(app) }
            val obs = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_CREATE -> go(1)
                    Lifecycle.Event.ON_START -> go(2)
                    Lifecycle.Event.ON_RESUME -> go(3)
                    Lifecycle.Event.ON_PAUSE -> go(2)
                    Lifecycle.Event.ON_STOP -> go(1)
                    Lifecycle.Event.ON_DESTROY -> go(0)
                    else -> {}
                }
            }
            lifecycle.addObserver(obs)
            onDispose { restHook[0] = null; nav?.mirror = null; navLayers[0] = null; if (gestureHook === myGesture[0]) gestureHook = null; if (tiltMap === myMap[0]) tiltMap = null; lifecycle.removeObserver(obs); upTo(0); if (LandmarkStore.onChanged === changed) LandmarkStore.onChanged = null; if (refreshHook === again) refreshHook = null; main.removeCallbacks(refresh) }
        }
        LaunchedEffect(resting) { restHook[0]?.invoke() }
        val tiltDeg = remember { mutableIntStateOf(60) }
        val styleJson = remember(style, trafficKey, dusk, dawn, satellite, satKey, theme?.key, streetNames) { fewerStreetNames(withScenery(themed(style, if (satellite) null else theme), dark, trafficKey, dusk, satellite, satKey, if (satellite) null else theme, lat, lon, dawn), streetNames) }
        // (read by the 3D drawing's switches, which the new style sets again once it has loaded)
        satShown = satellite
        // the light (day, dawn, dusk, night): handed to the 3D drawing, fading over two seconds once the map is showing
        val lightShown = remember { arrayOf<FloatArray?>(null) }
        LaunchedEffect(light) {
            val l = light ?: return@LaunchedEffect
            awaitGround()
            overlay.setLight(l, lightShown[0] != null); lightShown[0] = l
        }
        // the style the map has (null until the first is set): a new one (the map switching between its day and night colours) is set on
        // the same map, and the layers this screen adds are added to it again
        val styleShown = remember { arrayOf<String?>(null) }
        val houseNums = remember { HouseNumbers() }
        // (the newest style and colours, for the map's first style: they may change while the map is still starting)
        newest[0] = styleJson; newest[1] = dark
        fun loadStyle(map: MapLibreMap, json: String, dk: Boolean) {
            if (styleShown[0] != null) { pinsSet = ""; smallOn = true; houseNums.reset() }
            else {
                // (the first time the map opens: our 3D layer waits until the map's own ground has fully drawn, at most 3 seconds)
                overlay.groundReady = false
                main.postDelayed({ overlay.groundReady = true; try { map.triggerRepaint() } catch (e: Throwable) { } }, 3000L)
            }
            styleShown[0] = json
            navLayers[0]?.detach()
            map.setStyle(Style.Builder().fromJson(json)) { st ->
                if (styleShown[0] != json) return@setStyle
                groundIs.value = json
                if (trafficHidden.value) for (id in MapExtras.CLOSED + "traffic") try { st.getLayer(id)?.setProperties(PropertyFactory.visibility("none")) } catch (e: Throwable) { }
                applyLayerOpts(st, layerOpts.value, dk || dusk)
                applyPoi(st)
                // (the shops' and places' circle icons made ahead, in the background: made one at a time as the map met each kind, a street's
                // names and icons waited for them)
                bg.execute {
                    val all = HashMap<String, android.graphics.Bitmap>()
                    for (n in MapExtras.poiIconNames(dk)) try { MapExtras.poiIcon(ctx.resources.displayMetrics.density, n)?.let { all[n] = it } } catch (e: Throwable) { }
                    main.post { if (styleShown[0] == json) try { val had = iconsIn[st]; if (had != null) all.keys.removeAll(had); st.addImagesAsync(all) } catch (e: Throwable) { } }
                }
                // (no rounded corners on the 3D buildings: each corner becomes many, which in a big city was a lot of extra work and slowed the map)
                lastStatus = "style loaded"
                // the flat building outlines (seen from far out, before the 3D ones grow) get the same soft corners
                try {
                    (st.getLayer("building") as? org.maplibre.android.style.layers.FillLayer)?.setProperties(PropertyFactory.fillRoundedCornerDistance(2f))
                    lastStatus += "; flat outlines rounded"
                } catch (e: Throwable) { lastStatus += "; flat outlines not rounded: ${e.javaClass.simpleName}" }
                // the landmarks: a layer of the map's own, just under its first labels (so names and icons stay on top)
                try {
                    if (!LandmarkLayer.available) { lastStatus += "; landmark layer missing"; overlay.layerState = "missing (native part not loaded)" }
                    else {
                        val below = st.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer && it.id != MapExtras.ONEWAY }?.id
                        val cl = org.maplibre.android.style.layers.CustomLayer("landmarks-3d", LandmarkLayer.createHost(overlay))
                        if (below != null) st.addLayerBelow(cl, below) else st.addLayer(cl)
                        lastStatus += "; landmarks in the map"; overlay.layerState = "added"
                    }
                } catch (e: Throwable) { lastStatus += "; landmark layer failed: ${e.javaClass.simpleName}"; overlay.layerState = "failed: ${e.javaClass.simpleName}" }
                navLayers[0]?.install(st)
                val t = map.cameraPosition.target
                try { lastStatus += "; " + hideUnderLandmarks(ctx, st, t?.latitude ?: lat, t?.longitude ?: lon, true) } catch (e: Throwable) { lastStatus += "; hiding buildings failed: ${e.javaClass.simpleName}" }
                try { lastStatus += "; " + addPins(ctx, st, dk) } catch (e: Throwable) { lastStatus += "; pins failed: ${e.javaClass.simpleName}" }
                try { addShields(ctx, st); lastStatus += "; badges" } catch (e: Throwable) { lastStatus += "; badges failed: ${e.javaClass.simpleName}" }
                // (live traffic: kept out of the map's saved tiles, and fetched again at most every 2 minutes)
                try {
                    st.getSourceAs<org.maplibre.android.style.sources.VectorSource>(MapExtras.TRAFFIC)?.let { it.setVolatile(true); it.setMinimumTileUpdateInterval(120_000L); lastStatus += "; traffic" }
                } catch (e: Throwable) { lastStatus += "; traffic failed: ${e.javaClass.simpleName}" }
                // (the lanes already fetched, on a new style: handed over here rather than written into the style, as the map reads them
                // in the background and a big city's lanes would have been read on the main thread)
                try { LaneLines.data?.let { giveLanes(st, it) } } catch (e: Throwable) { lastStatus += "; lanes failed: ${e.javaClass.simpleName}" }
                // (whether the map took all the lane layers: one it can't read is left out without a word)
                try { lastStatus += "; lane layers ${st.layers.count { it.id.startsWith("lanes-") }} of 12" } catch (e: Throwable) { }
                // (the 3D flags over the names: under them, a 3D layer puts the names behind you back in the sky, see showOwn)
                try { st.getLayer("nav-flags-3d")?.let { if (st.removeLayer(it)) st.addLayer(it) } } catch (e: Throwable) { }
                // your 3D car or arrow: a layer of its own at the very top, so it's over the route, its turn arrows and the labels
                try {
                    if (LandmarkLayer.available && st.getLayer("landmarks-3d") != null) {
                        st.addLayer(org.maplibre.android.style.layers.CustomLayer("car-on-top", LandmarkLayer.createHost(LandmarkLayer.CarOnTop(overlay))))
                        overlay.carOnTopAdded = true
                    }
                } catch (e: Throwable) { overlay.carOnTopAdded = false; lastStatus += "; car layer failed: ${e.javaClass.simpleName}" }
                // (the test switches, again on a new style: the map's own 3D buildings shown or hidden)
                switchHook?.invoke()
                // (the list of landmarks on the unit is worked out in the background; the badges and hidden blocks follow when it's ready)
                main.post(refresh)
                onStatus(lastStatus)
            }
        }
        LaunchedEffect(styleJson) {
            if (styleShown[0] == null || styleShown[0] == styleJson) return@LaunchedEffect
            view.getMapAsync { map -> loadStyle(map, styleJson, dark) }
        }
        AndroidView(factory = { c ->
            // two fingers dragged up or down tilt the map. MapLibre's own tilt gesture stops at 60 degrees (and snaps back to it if the map
            // is tilted further), so it is turned off and replaced by this one, which goes to 80 through MapLibre's native part
            val box = object : FrameLayout(c) {
                var lastY = 0f; var lastDist = 0f; var tilting = false; var tiltNow = 0.0
                override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
                    if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN || e.actionMasked == android.view.MotionEvent.ACTION_UP) nav?.onTouched?.invoke()
                    try {
                        val map = tiltMap
                        if (map != null) when (e.actionMasked) {
                            android.view.MotionEvent.ACTION_POINTER_DOWN -> if (e.pointerCount == 2) {
                                lastY = (e.getY(0) + e.getY(1)) / 2f; lastDist = Math.hypot((e.getX(0) - e.getX(1)).toDouble(), (e.getY(0) - e.getY(1)).toDouble()).toFloat()
                                tilting = false; tiltNow = map.cameraPosition.tilt
                            }
                            android.view.MotionEvent.ACTION_MOVE -> if (e.pointerCount == 2) {
                                val y = (e.getY(0) + e.getY(1)) / 2f
                                val dist = Math.hypot((e.getX(0) - e.getX(1)).toDouble(), (e.getY(0) - e.getY(1)).toDouble()).toFloat()
                                val dy = y - lastY
                                // a tilt is both fingers moving the same way up or down, with the gap between them staying about the same
                                if (Math.abs(dy) > 2f && Math.abs(dist - lastDist) < Math.abs(dy)) {
                                    if (!tilting) gestureHook?.invoke(false)
                                    tilting = true
                                    tiltNow = (tiltNow - dy * 0.12).coerceIn(0.0, 80.0)
                                    tiltTo(map, tiltNow)
                                }
                                lastY = y; lastDist = dist
                            }
                            android.view.MotionEvent.ACTION_POINTER_UP, android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> { if (tilting) gestureHook?.invoke(true); tilting = false }
                        }
                    } catch (t: Throwable) { }
                    return super.dispatchTouchEvent(e)
                }
            }
            box.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            // (on the main screen: the headlight beam, the 3D car or arrow picture and the road name, laid over this map as they were over
            // the Mapbox one, and placed by it: both maps show the same camera)
            if (nav != null) try {
                for (v in listOf<android.view.View>(nav.beamView, nav.roadView, nav.locatorView)) (v.parent as? android.view.ViewGroup)?.removeView(v)
                box.addView(nav.beamView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                box.addView(nav.roadView, FrameLayout.LayoutParams(1, 1))
                box.addView(nav.locatorView, FrameLayout.LayoutParams(1, 1))
                box.post { try { nav.placeLocator() } catch (e: Throwable) { } }
            } catch (e: Throwable) { lastStatus = "locator: ${e.javaClass.simpleName}" }
            overlay.setLook(dark, theme?.fn(landmarkTint(dark, dawn)) ?: landmarkTint(dark, dawn))
            overlay.setBuildingColours(themed(buildingSet(dark, dusk, dawn), theme))
            overlay.load(c.applicationContext.assets)
            view.getMapAsync { map ->
                // tilted far enough to see the sky over the horizon, like Mapbox. MapLibre's own setting refuses more than 60 degrees, so the
                // limit is asked of its native part directly; whether that was accepted is shown in the status box
                tiltNote = liftTilt(map)
                tiltMap = map; myMap[0] = map
                try { map.uiSettings.isTiltGesturesEnabled = false } catch (t: Throwable) { }
                // (the app has its own compass, with its buttons; and the map library's name showed through the panel along the bottom,
                // behind its figures. The map's credits, the round i, stay)
                try { map.uiSettings.isCompassEnabled = false; map.uiSettings.isLogoEnabled = false } catch (t: Throwable) { }
                // (but not on the car's screen, where it can't be tapped: the names are there in words, see CarMapCredit)
                if (nav?.onCar == true) try { map.uiSettings.isAttributionEnabled = false } catch (t: Throwable) { }
                map.setCameraPosition(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).tilt(60.0).build())
                tiltTo(map, 72.0)
                tiltNote += ", now ${Math.round(map.cameraPosition.tilt)}"
                // fewer, lighter tiles far from the camera when the map is tilted (the far ones use a lower zoom, so no 3D buildings there, as in Mapbox):
                // far fewer building tiles to fetch and draw, so the near ones arrive sooner and the map is smoother
                // (a model that finished loading asks the map for a new frame)
                overlay.repaint = { main.post { try { map.triggerRepaint() } catch (e: Throwable) { } } }
                // our own buildings' area changed: the map's own are switched off there (only once all its tiles are made)
                overlay.onBuildings = {
                    main.post {
                        settleOwn(overlay, main, map)
                    }
                }
                try { map.setTileLodPitchThreshold(Math.toRadians(40.0)); map.setTileLodMinRadius(1.5); map.setTileLodScale(1.6) } catch (e: Throwable) { }
                // the landmarks are drawn from the map's camera: copied the moment it changes (before the map redraws, so both draw the
                // same camera) and again after every map frame (to catch anything else)
                // the house numbers (see [HouseNumbers])
                var numsWait = false
                fun showNums(all: Boolean, near: String) {
                    val st = map.style ?: return
                    st.getLayer("housenumber")?.setProperties(PropertyFactory.visibility(if (all) "visible" else "none"))
                    st.getSourceAs<GeoJsonSource>(HouseNumbers.NEAR)?.setGeoJson(near)
                }
                fun nearNums(c: LL) = bg.execute {
                    val l = try { TileRoads.numbers(overlay.buildings, c.lat, c.lon, HouseNumbers.RADIUS) } catch (e: Throwable) { null }
                    val json = if (l == null) null else HouseNumbers.json(l)
                    // (only if they're still wanted there: you may have started a route or moved on)
                    main.post { if (view.isAttachedToWindow && houseNums.wants(c)) { if (json != null) showNums(false, json) else houseNums.missed() } }
                }
                fun numbers(c: LL, tilt: Double, zoom: Double) {
                    when (houseNums.step(tilt, zoom, overlay.seeRoute.size >= 2, c)) {
                        // (and then the near ones looked for, if the map was tilted in one go and won't move again)
                        HouseNumbers.Do.HIDE -> { showNums(false, HouseNumbers.NONE); numbers(c, tilt, zoom) }
                        HouseNumbers.Do.ALL -> showNums(true, HouseNumbers.NONE)
                        HouseNumbers.Do.WAIT -> if (!numsWait) {
                            numsWait = true
                            main.postDelayed({
                                numsWait = false
                                if (view.isAttachedToWindow) try {
                                    val cp = map.cameraPosition
                                    cp.target?.let { val now = LL(it.latitude, it.longitude); if (houseNums.settled(c, now)) nearNums(now) else numbers(now, cp.tilt, cp.zoom) }
                                } catch (e: Throwable) { }
                            }, 900L)
                        }
                        HouseNumbers.Do.KEEP -> { }
                    }
                }
                val follow = {
                    val cp = map.cameraPosition; val t = cp.target
                    // (the size the map is really drawn at, smaller than the view with Map sharpness lowered; the 3D drawing's scale goes with it)
                    val drawn = (view.renderView as? android.view.SurfaceView)?.holder?.surfaceFrame
                    val dw = drawn?.width() ?: 0; val dh = drawn?.height() ?: 0
                    if (dw > 0 && dh > 0 && view.width > 0 && dw < view.width) {
                        overlay.fullRatio = if (pixelRatio > 0f) pixelRatio else ctx.resources.displayMetrics.density
                        overlay.pxRatio = overlay.fullRatio * dw / view.width
                        overlay.viewHeightPx = dh; overlay.viewWidthPx = dw
                    } else { overlay.pxRatio = pixelRatio; overlay.fullRatio = 0f; overlay.viewHeightPx = view.height; overlay.viewWidthPx = view.width }
                    // (the camera's padding is in the view's pixels, not the smaller picture's: measured against the picture, the buildings sat
                    // too low and slid over the roads whenever Map sharpness was below Full)
                    if (t != null) overlay.setCamera(t.latitude, t.longitude, cp.zoom, cp.bearing, cp.tilt,
                        LandmarkLayer.padShare(cp.padding, view.width, view.height))
                    val ti = Math.round(cp.tilt).toInt(); if (ti != tiltDeg.intValue) tiltDeg.intValue = ti
                    // (minor places only close in and not tilted far over: tilted, the distant tiles filled the screen with them; only
                    // switched when the state changes)
                    val small = cp.tilt < 50.0 || cp.zoom >= 18.6
                    if (small != smallOn) {
                        smallOn = small
                        map.style?.getLayer("poi-r7")?.setProperties(PropertyFactory.visibility(if (small) "visible" else "none"))
                    }
                    if (t != null) numbers(LL(t.latitude, t.longitude), cp.tilt, cp.zoom)
                }
                // the lane markings: got ready round the map from zoom 13 as it moves (often from the device's own copy), handed to the map
                // as each part is ready
                val lanesReady = { data: String ->
                    main.post { map.getStyle { st -> try {
                        if (lanesIn[st] !== data) giveLanes(st, data)
                        // (and the standard ones hidden at once, not at the next movement)
                        map.cameraPosition.let { cp -> cp.target?.let { standardLanes(map, it.latitude, it.longitude, cp.zoom) } }
                    } catch (e: Throwable) { lastStatus = "lanes: ${e.javaClass.simpleName}" } } }
                    Unit
                }
                val lanes = { moving: Boolean -> map.cameraPosition.let { cp -> cp.target?.let { t ->
                    LaneLines.want(c, t.latitude, t.longitude, cp.zoom, moving, lanesReady, cp.bearing, cp.tilt)
                    standardLanes(map, t.latitude, t.longitude, cp.zoom)
                } }; Unit }
                // (how close it may zoom in, by the tilt: only told to the map when it changes)
                var closest = -1.0
                fun keepZoom() { val z = zoomCap(map.cameraPosition.tilt); if (Math.abs(z - closest) > 0.01) { closest = z; try { map.setMaxZoomPreference(z) } catch (e: Throwable) { } } }
                keepZoom()
                map.addOnCameraMoveListener { keepZoom() }
                map.addOnCameraMoveListener { follow(); if (sweeping()) return@addOnCameraMoveListener; lanes(true)
                    if (mapsOwnOff && lapse == null && overlay.showBuildings && !overlay.buildings.idle && overlay.buildings.covered == null && overlay.farBuildings.covered == null) settleOwn(overlay, main, map)
                    try { updateGreens(map, overlay, true) } catch (e: Throwable) { }
                    // (while driving the map never stops: the roads go across as it moves on, every 100 m at most)
                    try { nav?.let { sendRoads(map, it, overlay) } } catch (e: Throwable) { } }
                // the map's slow look-ups are done once it has stopped, one at a time a few frames apart (all at once they made a stall
                // you could see), and dropped if it moves again first
                var idleToken = 0
                map.addOnCameraMoveStartedListener { idleToken++ }
                fun stopped() {
                    val tok = ++idleToken
                    fun later(ms: Long, work: () -> Unit) = main.postDelayed({ if (tok == idleToken) try { work() } catch (e: Throwable) { lastStatus = "idle work: ${e.javaClass.simpleName}" } }, ms)
                    // (with our own buildings drawn, the stand-in shapes for the map's are not needed: that look-up is skipped)
                    later(0L) { if (overlay.drawing && !overlay.ownBuildings) updateOccluders(map, view, overlay, true) }
                    later(250L) { if (overlay.drawing && !overlay.ownBuildings) updateAreaOccluders(map, view, overlay) }
                    later(100L) { updateGreens(map, overlay) }
                    // (again a little later, for tiles that were still being fetched)
                    later(5400L) { updateGreens(map, overlay); nav?.let { sendRoads(map, it, overlay) } }
                    later(500L) { nav?.let { sendRoads(map, it, overlay) } }
                    later(750L) {
                        settleOwn(overlay, main, map)
                        val t = map.cameraPosition.target
                        if (t != null && map.cameraPosition.zoom >= 12.5) map.getStyle { st -> try { hideUnderLandmarks(c, st, t.latitude, t.longitude) } catch (e: Throwable) { } }
                    }
                    nav?.cameraIdleOnMirror()
                    lanes(false)
                    // (for the status box: how many lane pieces the map is drawing in view)
                    later(1000L) { if (nav == null && map.cameraPosition.zoom >= 15.3) LaneLines.drawn = map.queryRenderedFeatures(android.graphics.RectF(0f, 0f, view.width.toFloat(), view.height.toFloat()), "lanes-0-road", "lanes-1-road", "lanes-0-road-bridge", "lanes-1-road-bridge").size }
                    later(900L) { if (nav == null) onStatus(line()) }
                }
                // (the map says it has stopped after every single move, so while driving all of that was set up 30 times a second and thrown away
                // again: it's now done once the map has been still for a moment, looked at by one waiting check, #736)
                var idleAt = 0L; var idleTok = 0; var idleWaiting = false
                val idleCheck = object : Runnable {
                    override fun run() {
                        val left = idleAt + 200L - android.os.SystemClock.uptimeMillis()
                        if (idleTok == idleToken && left > 0L) { main.postDelayed(this, left); return }
                        idleWaiting = false
                        // (moving again: that move ends with a stop of its own)
                        if (idleTok == idleToken) try { stopped() } catch (e: Throwable) { lastStatus = "idle work: ${e.javaClass.simpleName}" }
                    }
                }
                map.addOnCameraIdleListener {
                    follow()
                    idleAt = android.os.SystemClock.uptimeMillis(); idleTok = idleToken
                    if (!idleWaiting) { idleWaiting = true; main.postDelayed(idleCheck, 200L) }
                }
                // (the shops' and places' circle icons: each made the first time the map asks for it, from the map's own icon)
                view.addOnStyleImageMissingListener { id ->
                    if (id.startsWith("hzp|")) map.style?.let { st ->
                        try { MapExtras.poiIcon(ctx.resources.displayMetrics.density, id)?.let { st.addImage(id, it); iconsIn.getOrPut(st) { HashSet() } += id } } catch (e: Throwable) { }
                    }
                }
                view.addOnDidFinishRenderingFrameListener(object : MapView.OnDidFinishRenderingFrameListener {
                    override fun onDidFinishRenderingFrame(fully: Boolean, frameEncodingTime: Double, frameRenderingTime: Double) {
                        noteFrame(frameEncodingTime + frameRenderingTime); follow()
                        if (fully && !overlay.groundReady && map.style?.isFullyLoaded == true) { overlay.groundReady = true; map.triggerRepaint() }
                    }
                })
                if (nav != null) {
                    val nl = MapLibreNav(map)
                    navLayers[0] = nl
                    nl.street = overlay.street
                    nl.onZoomShift = { overlay.mapZoomShift = it }
                    // (a sweep across the map: on anything but a fast phone drawn at an even 30 a second, rather than as many as it can
                    // manage with gaps between, and with no buildings, trees, lanes or roads read for the places it passes over)
                    nl.onSweep = { ms, to ->
                        if (ms > 0L) {
                            // (far off: on a fast phone too. It asked for the buildings and trees of everywhere on the way, hundreds of squares, and
                            // the place itself then waited behind them for up to a minute; now its own are asked for as the map sets off)
                            if (to != null || !DeviceClass.quick()) sweepUntil = android.os.SystemClock.uptimeMillis() + ms + 400L
                            if (!DeviceClass.quick()) try { view.setMaximumFps(30) } catch (e: Throwable) { }
                            if (to != null) overlay.headingFor(to[0], to[1], to[2])
                        }
                        else if (sweepUntil != 0L) { sweepUntil = 0L; try { view.setMaximumFps(120) } catch (e: Throwable) { } }
                    }
                    // rain or snow: drawn by the 3D layer; while it falls the map is redrawn all the time: about 60 times a second on a fast
                    // phone, 30 on another good one and 20 on a slower device
                    val gap = if (DeviceClass.quick()) 15L else if (DeviceClass.strong()) 31L else 50L
                    val wxTick = object : Runnable, android.view.Choreographer.FrameCallback {
                        private var on = false; private var last = 0L
                        fun wake() { if (!on && overlay.weatherOn) { on = true; next() } }
                        // (in step with the screen where it is quick enough, so the drops move evenly)
                        private fun next() { if (gap < 50L) android.view.Choreographer.getInstance().postFrameCallback(this) else main.postDelayed(this, gap) }
                        override fun doFrame(t: Long) { if (t / 1_000_000L - last >= gap - 3L) { last = t / 1_000_000L; run() } else next() }
                        override fun run() {
                            // (out of sight, it stops. Any picture the map draws starts it again: it used to stay stopped, and the rain then only
                            // moved when something else moved the map)
                            if (!overlay.weatherOn || !view.isAttachedToWindow || !view.isShown) { on = false; return }
                            map.triggerRepaint(); next()
                        }
                    }
                    view.addOnDidFinishRenderingFrameListener(object : MapView.OnDidFinishRenderingFrameListener {
                        override fun onDidFinishRenderingFrame(fully: Boolean, frameEncodingTime: Double, frameRenderingTime: Double) { wxTick.wake() }
                    })
                    // (the route you follow: 3D buildings standing in front of what's left of it are drawn see-through)
                    nl.onRoute = { pts -> overlay.seeRoute = pts; map.triggerRepaint() }
                    nl.onRouteWide = { w -> overlay.routeWide = w }
                    nl.onAhead = { i -> overlay.seeAhead = i }
                    nl.onWeather = { code -> overlay.setWeather(code); wxTick.wake(); if (!overlay.weatherOn) map.triggerRepaint() }
                    // a finger on the map (drag, pinch, twist, tilt) stops the follow camera, as on the Mapbox map; once it lets go, the
                    // Mapbox map is moved to the same place, so the app's next move (the zoom buttons, back to you) starts from there
                    var byHand = false
                    fun handDone() {
                        if (!byHand) return
                        byHand = false
                        val cp = map.cameraPosition; val t = cp.target ?: return
                        nav.cameraFromMirror(t.latitude, t.longitude, cp.zoom, cp.bearing, cp.tilt)
                    }
                    val byFinger: (Boolean) -> Unit = { end -> if (end) main.postDelayed({ handDone() }, 300L) else { byHand = true; nav.onUserGesture?.invoke() } }
                    gestureHook = byFinger; myGesture[0] = byFinger
                    map.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE && !nl.byCode) { byHand = true; nav.onUserGesture?.invoke() }
                    }
                    map.addOnCameraIdleListener { handDone() }
                    // (this map's camera is the app's camera: what the Mapbox map did when its own camera moved happens from here now)
                    map.addOnCameraMoveListener { nav.cameraMovedOnMirror() }
                    // (while a finger moves the map, the Mapbox camera keeps up, so the car picture and the road name move with it)
                    map.addOnCameraMoveListener {
                        if (byHand && !nl.byCode) nl.keepTiltInBounds()
                        if (byHand && !nl.byCode) { val cp = map.cameraPosition; val t = cp.target; if (t != null) nav.cameraFromMirror(t.latitude, t.longitude, cp.zoom, cp.bearing, cp.tilt) }
                    }
                    // a tap: the app's own things on the map first (the route cards and lines, favourites, cameras), then a shop or place
                    map.addOnMapClickListener { p ->
                        if (nav.tapFromMirror(LL(p.latitude, p.longitude))) true
                        else {
                            if (nav.placeTapsOn) nl.placeAt(p.latitude, p.longitude, c.resources.displayMetrics.density)?.let { (n, at) -> nav.onPoiTap?.invoke(n, at, "") }
                            false
                        }
                    }
                    map.addOnMapLongClickListener { p -> nav.onLongPress?.invoke(LL(p.latitude, p.longitude)); true }
                    loadStyle(map, newest[0] as String, newest[1] as Boolean)
                    nav.mirror = nl
                } else loadStyle(map, newest[0] as String, newest[1] as Boolean)
            }
            box
        }, modifier = modifier, update = { })
        // (the sky and the haze towards the horizon are drawn inside the map, by distance, behind nearer buildings: see LandmarkLayer)
        // the status box is refreshed every second (the speed numbers), and the screen's own frames are watched for stalls
        // (only while the map is on screen: it kept waking the phone at every screen refresh behind other apps, #737)
        LaunchedEffect(lifecycle, resting) { if (!resting) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val cho = android.view.Choreographer.getInstance()
            var last = 0L
            val cb = object : android.view.Choreographer.FrameCallback {
                override fun doFrame(t: Long) {
                    if (last != 0L && t - last > 50_000_000L) PerfStats.stall((t - last) / 1_000_000L)
                    if (last != 0L && t - last > 50_000_000L) synchronized(slowUi) { slowUi.addLast(android.os.SystemClock.uptimeMillis()) }
                    last = t; cho.postFrameCallback(this)
                }
            }
            cho.postFrameCallback(cb)
            try { while (true) { kotlinx.coroutines.delay(1000); if (nav == null) onStatus(line()) } } finally { cho.removeFrameCallback(cb) }
        } }
        LaunchedEffect(poiVersion.intValue) { view.getMapAsync { map -> map.getStyle { st -> applyPoi(st) } } }
        LaunchedEffect(paths, trafficGreen, hills, trafficHeavy) {
            view.getMapAsync { map -> map.getStyle { st -> applyLayerOpts(st, LayerOpts(paths, trafficGreen, hills, trafficHeavy), dark || dusk) } }
        }
        // (Horizon's own traffic, or HERE's: its lines are put in again when there is newer traffic, and whenever the map's style was loaded afresh)
        val hereKey = trafficKey == HereTraffic.MARK
        if (hereKey || trafficKey == HorizonTraffic.MARK) LaunchedEffect(if (hereKey) HereTraffic.stamp.intValue else HorizonTraffic.stamp.intValue, trafficGreen, styleJson, hideTraffic) {
            if (hideTraffic) return@LaunchedEffect
            val lines = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { try { if (hereKey) HereTraffic.geoJson(trafficGreen) else HorizonTraffic.geoJson(trafficGreen) } catch (e: Throwable) { HorizonTraffic.NONE } }
            view.getMapAsync { map -> map.getStyle { st -> try { (st.getSource(MapExtras.TRAFFIC) as? org.maplibre.android.style.sources.GeoJsonSource)?.setGeoJson(lines) } catch (e: Throwable) { } } }
        }
        LaunchedEffect(hideTraffic) {
            view.getMapAsync { map -> map.getStyle { st -> for (id in MapExtras.CLOSED + "traffic") try { st.getLayer(id)?.setProperties(PropertyFactory.visibility(if (hideTraffic) "none" else "visible")) } catch (e: Throwable) { } } }
        }
        DisposableEffect(Unit) {
            var marksWere = showLandmarks
            val mine: () -> Unit = {
                main.post {
                    val sat = satShown
                    overlay.showTrees = showTrees && !sat; overlay.showLandmarks = showLandmarks && !sat; overlay.showBuildings = showBuildings && !sat; overlay.showShadows = showShadows && !sat
                    overlay.seasonChanged()
                    overlay.onBuildings?.invoke()
                    // (landmarks switched on or off: their badges go too, and the ordinary buildings come back in their place)
                    if (marksWere != showLandmarks) { marksWere = showLandmarks; hiddenAt = 0L; if (showLandmarks) overlay.sync(); refreshHook?.invoke() }
                    view.getMapAsync { map ->
                        map.getStyle { st -> try { showOwn(st)
                            st.getLayer("landmark-pins")?.setProperties(PropertyFactory.visibility(if (showLandmarks) "visible" else "none")) } catch (e: Throwable) { } }
                        try { map.triggerRepaint() } catch (e: Throwable) { }
                    }
                }
            }
            switchHook = mine; mine()
            onDispose { if (switchHook === mine) switchHook = null }
        }
        LaunchedEffect(scenery) {
            val data = scenery ?: return@LaunchedEffect
            view.getMapAsync { map -> map.getStyle { st -> try { st.getSourceAs<GeoJsonSource>("scenery")?.setGeoJson(data) } catch (e: Throwable) { lastStatus = "scenery: ${e.javaClass.simpleName}" } } }
        }
    }
}
