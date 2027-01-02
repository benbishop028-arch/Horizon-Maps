package com.headunit.launcher

import android.graphics.Bitmap
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/**
 * The driving layers on the MapLibre map (the route, the other routes, the driven stretch, a walk or track, the destination, the lane
 * sign and your arrow), and its camera, as the app gives them to the Mapbox map ([MapBinding.mirror]). Everything runs on the main
 * thread. The last of each is kept, so a new style (day to night) gets it all back.
 */
internal class MapLibreNav(private val map: MapLibreMap) : NavMirror {
    private var st: Style? = null
    private var route: List<LL> = emptyList(); private var alts: List<List<LL>> = emptyList()
    private var done: List<LL> = emptyList()
    private var track: List<LL> = emptyList(); private var trackFaint = false
    private var dest: LL? = null
    private var signAt: LL? = null; private var signBmp: Bitmap? = null
    private var meAt: LL? = null; private var meH = 0.0
    private var flagDest: LL? = null; private var flagStops: List<LL> = emptyList()
    private var arrowOn = true
    /** Where the 3D street models and the full 3D car are drawn (the map's 3D layer). */
    var street: StreetModels? = null
    /** Tells the 3D layer how much the Mapbox map's zoom differs from this one's. */
    var onZoomShift: ((Double) -> Unit)? = null
    /** Whether a full 3D car is wanted that this map can't draw (your own model): the flat arrow shows instead. */
    private var carMissing = false
    private fun arrowVisible() = arrowOn || carMissing
    private var arrow: Bitmap? = null; private var arrowSize = 0.625
    private var routeCol = "#2A7BE4"; private var caseCol = "#8AB6F0"
    private var rl = RouteLook(listOf(10.0 to 3.0, 13.0 to 6.5, 15.0 to 10.0, 17.0 to 16.0, 19.0 to 24.0), 0.85, 1.25, 0.92, 1.3, 0.4, true, null, true, "#C3C8D8", "#8C92AC")
    /** True while this class moves the camera, so the move isn't taken for a finger on the map. */
    var byCode = false; private set

    private val ui = android.os.Handler(android.os.Looper.getMainLooper())
    /** The map may only be touched on the main thread: a call from anywhere else is run there instead. */
    private fun elsewhere(work: () -> Unit): Boolean {
        if (android.os.Looper.myLooper() === android.os.Looper.getMainLooper()) return false
        ui.post { try { work() } catch (e: Throwable) { } }; return true
    }

    private fun src(id: String): GeoJsonSource? = try { st?.getSourceAs<GeoJsonSource>(id) } catch (e: Throwable) { null }
    private fun line(pts: List<LL>): Feature = Feature.fromGeometry(LineString.fromLngLats(pts.map { Point.fromLngLat(it.lon, it.lat) }))
    private fun none(): FeatureCollection = FeatureCollection.fromFeatures(ArrayList<Feature>())
    /** The route's width at each zoom, times [k] (the line, its edge and the glow are all sized from it, as on the Mapbox map). */
    private fun routeW(k: Double): Expression =
        Expression.interpolate(Expression.exponential(1.7f), Expression.zoom(), *rl.stops.map { Expression.stop(it.first, it.second * k) }.toTypedArray())
    private fun widths(vararg zw: Pair<Double, Double>): Expression =
        Expression.interpolate(Expression.exponential(1.5f), Expression.zoom(), *zw.map { Expression.stop(it.first, it.second) }.toTypedArray())

    /**
     * Keeps street names off the route line. The names of the route's own roads are left out already, but a crossing road's name still ran
     * over the line, and so did the same road under another spelling. A clear picture as wide as the line, set close together along it, takes the
     * room: the map then finds no place for a street name there. (Shops and town names are placed before it, so they stay.)
     */
    private fun keepNamesOff(style: Style) {
        try {
            if (style.getLayer("road-label") == null) return
            style.addSource(GeoJsonSource("nav-clear"))
            style.addImage("nav-clear", Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { density = 160 })
            style.addLayerAbove(SymbolLayer("nav-clear", "nav-clear").withProperties(
                PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE), PropertyFactory.symbolSpacing(24f), PropertyFactory.iconImage("nav-clear"),
                PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(false), PropertyFactory.iconPadding(1f),
                PropertyFactory.iconSize(routeW(Math.max(rl.casingK, rl.lineK) / 16.0))).also { it.minZoom = 14f }, "road-label")
        } catch (e: Throwable) { }
    }

    /** Adds the layers to a newly loaded style: the lines just under the 3D buildings (so buildings in front hide them), the rest on top. */
    fun install(style: Style) {
        st = style
        try {
            keepNamesOff(style)
            for (id in listOf("nav-alts", "nav-done", "nav-done-start", "nav-track", "nav-dest", "nav-sign", "nav-flags")) style.addSource(GeoJsonSource(id))
            // (the route knows how far along it each point is, so the glow can start at the car: see [pushGlow])
            style.addSource(GeoJsonSource("nav-route", GeoJsonOptions().withLineMetrics(true)))
            style.addSource(GeoJsonSource("nav-sev"))
            style.addSource(GeoJsonSource("nav-unknown"))
            // (your arrow is moved every frame: drawn the same frame it's set, so it never trails the camera)
            style.addSource(GeoJsonSource("nav-me", GeoJsonOptions().withSynchronousUpdate(true)))
            val under = if (style.getLayer("landmarks-3d") != null) "landmarks-3d" else style.layers.firstOrNull { it is SymbolLayer && it.id != MapExtras.ONEWAY }?.id
            roadTop = under
            fun low(l: Layer) { if (under != null) style.addLayerBelow(l, under) else style.addLayer(l) }
            low(LineLayer("nav-alts-edge", "nav-alts").withProperties(
                PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.visibility(if (altEdge) Property.VISIBLE else Property.NONE),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(widths(10.0 to 5.0, 16.0 to 10.0, 19.0 to 23.0))))
            low(LineLayer("nav-alts-line", "nav-alts").withProperties(
                PropertyFactory.lineColor(altCol), PropertyFactory.lineOpacity(if (altEdge) 1f else 0.85f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(widths(10.0 to 3.0, 16.0 to 7.0, 19.0 to 18.0))))
            low(LineLayer("nav-track-line", "nav-track").withProperties(
                PropertyFactory.lineColor(routeCol), PropertyFactory.lineOpacity(if (trackFaint) 0.45f else 0.9f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(widths(10.0 to 3.0, 16.0 to 6.0, 19.0 to 14.0))))
            // the wide blurred glow under the route (none on the light map: it is one of the most expensive things to draw)
            low(LineLayer("nav-route-glow", "nav-route").withProperties(
                PropertyFactory.lineColor(routeCol), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.glowK)), PropertyFactory.lineBlur(4f), PropertyFactory.lineOpacity(rl.glowOpacity.toFloat()),
                PropertyFactory.visibility(if (rl.glow) Property.VISIBLE else Property.NONE), glowFrom(glowAt)))
            low(LineLayer("nav-route-casing", "nav-route").withProperties(
                PropertyFactory.lineColor(caseCol), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.casingK)), PropertyFactory.lineOpacity(rl.casingOpacity.toFloat())))
            low(LineLayer("nav-route-line", "nav-route").withProperties(
                PropertyFactory.lineColor(routeCol), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.lineK))))
            // hollow where the traffic isn't known, so it can't be taken for clear (Horizon's own traffic only)
            low(LineLayer("nav-route-unknown", "nav-unknown").withProperties(
                PropertyFactory.lineColor(rl.hollow), PropertyFactory.lineCap(Property.LINE_CAP_BUTT), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.lineK * 0.5))))
            // the slow (amber) and stopped (red) stretches of the route, over its blue (as on the Mapbox map)
            low(LineLayer("nav-route-sev", "nav-sev").withProperties(
                PropertyFactory.lineColor(Expression.raw("[\"interpolate\",[\"linear\"],[\"to-number\",[\"get\",\"sev\"],0],0,\"rgba(255,176,32,0)\",0.5,\"#FFB020\",1,\"#FFB020\",2,\"#FF4D4D\"]")),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.lineK))))
            // small direction chevrons along the route line (only close in, where they help)
            low(SymbolLayer("nav-route-chev", "nav-route").withProperties(
                PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE), PropertyFactory.iconImage("nav-chev"), PropertyFactory.symbolSpacing(110f),
                PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconOpacity(0.75f),
                PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15, 0.28), Expression.stop(18, 0.5), Expression.stop(20, 0.7))),
                PropertyFactory.visibility(if (rl.chevrons) Property.VISIBLE else Property.NONE)).also { it.minZoom = 15f })
            // the part already driven turns grey, drawn over the blue
            low(LineLayer("nav-done-casing", "nav-done").withProperties(
                PropertyFactory.lineColor(rl.doneCasing), PropertyFactory.lineCap(Property.LINE_CAP_BUTT), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.casingK)), PropertyFactory.lineOpacity(0.9f)))
            // (and round where it starts, as the blue is there: with a flat end the blue's round tip stuck out behind it)
            low(LineLayer("nav-done-tip-casing", "nav-done-start").withProperties(
                PropertyFactory.lineColor(rl.doneCasing), PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineWidth(routeW(rl.casingK))))
            low(LineLayer("nav-done-tip", "nav-done-start").withProperties(
                PropertyFactory.lineColor(rl.doneLine), PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineWidth(routeW(rl.lineK))))
            low(LineLayer("nav-done-line", "nav-done").withProperties(
                PropertyFactory.lineColor(rl.doneLine), PropertyFactory.lineCap(Property.LINE_CAP_BUTT), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(routeW(rl.lineK))))
            // the 3D flags (destination red, stops amber), standing among the buildings: drawn after our own 3D buildings, or the buildings
            // painted over the flag even where it stands in front of them or above them
            fun overBuildings(l: Layer) { if (style.getLayer("landmarks-3d") != null) style.addLayerAbove(l, "landmarks-3d") else low(l) }
            overBuildings(FillExtrusionLayer("nav-flags-3d", "nav-flags").withProperties(
                PropertyFactory.fillExtrusionColor(Expression.raw("[\"case\",[\"==\",[\"get\",\"part\"],\"pole\"],\"#F2F4F8\",[\"==\",[\"get\",\"kind\"],\"stop\"],\"#FFB020\",\"#FF3B30\"]")),
                PropertyFactory.fillExtrusionHeight(Expression.get("top")), PropertyFactory.fillExtrusionBase(Expression.get("base")),
                PropertyFactory.fillExtrusionOpacity(1f)).also { it.minZoom = 12f })
            style.addLayer(CircleLayer("nav-dest-dot", "nav-dest").withProperties(
                PropertyFactory.circleRadius(10f), PropertyFactory.circleColor("#ff3b30"),
                PropertyFactory.circleStrokeColor("#ffffff"), PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT)))
            style.addLayer(SymbolLayer("nav-sign-l", "nav-sign").withProperties(
                PropertyFactory.iconImage("nav-sign"), PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(),
                    Expression.stop(13, 0.45), Expression.stop(16, 0.7), Expression.stop(18, 0.9)))))
            style.addLayer(SymbolLayer("nav-me-arrow", "nav-me").withProperties(
                PropertyFactory.iconImage("nav-arrow"), PropertyFactory.iconRotate(Expression.get("h")),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true), PropertyFactory.iconSize(arrowSize.toFloat()),
                PropertyFactory.visibility(if (arrowVisible()) Property.VISIBLE else Property.NONE)))
        } catch (e: Throwable) { MapLibreEngine.lastStatus = "driving layers: ${e.javaClass.simpleName}" }
        arrow?.let { try { style.addImage("nav-arrow", it) } catch (e: Throwable) { } }
        rl.chevron?.let { try { style.addImage("nav-chev", it) } catch (e: Throwable) { } }
        signBmp?.let { try { style.addImage("nav-sign", it) } catch (e: Throwable) { } }
        pushRadar(); pushRoute(); pushTraffic(); doneTip = null; pushDone(); pushTrack(); pushDest(); pushSign(); pushFlags(); me(meAt, meH); pushRouteNames()
        ovAdded.clear(); ovSources.clear(); ovImgsIn.clear()
        installOverlays()
    }

    // ---- the main map's other layers (cameras, hazards, crossings, give-ways, bumps, tunnels, your places...), copied ----
    private var ovJson: String? = null; private var ovK = 1.0; private var ovShift = 0.0
    private val ovData = HashMap<String, String>()
    private val ovImgs = LinkedHashMap<String, Bitmap>()
    private val ovImgsIn = HashSet<String>()
    private val ovAdded = ArrayList<String>()
    private val ovSources = HashSet<String>()

    override fun overlays(layers: String, k: Double, zoomShift: Double) {
        if (elsewhere { overlays(layers, k, zoomShift) }) return
        if (layers == ovJson && k == ovK && zoomShift == ovShift) return
        ovJson = layers; ovK = k; ovShift = zoomShift
        onZoomShift?.invoke(zoomShift)
        installOverlays()
    }
    override fun data(source: String, json: String) {
        if (elsewhere { data(source, json) }) return
        ovData[source] = json
        if (source in ovSources) try { src(source)?.setGeoJson(json) } catch (e: Throwable) { }
    }
    /** Where the weather goes (the map's 3D layer draws the rain or snow). */
    var onWeather: ((Int?) -> Unit)? = null
    /** The route changed (empty: none). */
    var onRoute: ((List<LL>) -> Unit)? = null
    /** Told how wide the route is drawn, edge and all, zoom by zoom. */
    var onRouteWide: ((List<Pair<Double, Double>>) -> Unit)? = null
        set(v) { field = v; v?.invoke(wide()) }
    /** Told how far along the route you are (the number of its piece). */
    var onAhead: ((Int) -> Unit)? = null
    private fun wide() = rl.stops.map { it.first to it.second * Math.max(rl.casingK, rl.lineK) }
    override fun weather(code: Int?) { if (elsewhere { weather(code) }) return; onWeather?.invoke(code) }
    override fun furniture(kind: String, pts: DoubleArray, k: Double) {
        if (elsewhere { furniture(kind, pts, k) }) return
        val i = when (kind) {
            "lamp" -> StreetModels.LAMP; "signal" -> StreetModels.SIGNAL; "signal-near" -> StreetModels.SIGNAL_NEAR
            "camera" -> StreetModels.CAMERA; "camera-avg" -> StreetModels.CAMERA_AVG; "beacon" -> StreetModels.BEACON; else -> return
        }
        street?.set(i, pts, k)
        try { map.triggerRepaint() } catch (e: Throwable) { }
    }
    override fun car(body: String?, parts: String?, colour: Int, tint: Boolean, pxPerUnit: Double, glowBody: Double, glowParts: Double, turn: Double, carPx: Double) {
        if (elsewhere { car(body, parts, colour, tint, pxPerUnit, glowBody, glowParts, turn, carPx) }) return
        // (your own model is a file, read in the background: the flat arrow shows until it's ready, and stays if it can't be read)
        val own = body != null && PlusModels.singleFile(body)
        val ok = body != null && parts != null && body != "own"
        val sm = street
        sm?.onLocatorVisibility = if (own) { { ui.post {
            if (street === sm && sm.car?.body == body) {
                val missing = !sm.locatorVisibility.ready(body)
                if (carMissing != missing) { carMissing = missing; arrowShown(arrowOn) }
            }
        }; Unit } } else null
        sm?.locatorVisibility?.select(if (own) body else null)
        street?.car = if (ok) StreetModels.Car(body!!, parts!!, colour, tint, pxPerUnit, glowBody, glowParts, turn, carPx) else null
        carMissing = body == "own" || (own && sm?.locatorVisibility?.ready(body) != true)
        arrowShown(arrowOn)
        try { map.triggerRepaint() } catch (e: Throwable) { }
    }
    override fun image(id: String, bmp: Bitmap) {
        if (elsewhere { image(id, bmp) }) return
        ovImgs[id] = bmp
        val style = st ?: return
        try { style.addImage(id, bmp); ovImgsIn += id } catch (e: Throwable) { }
    }

    /** The layer everything painted on the road goes just under: our 3D buildings, or else the map's first label (set in [install]). */
    private var roadTop: String? = null

    /** (Re)builds the copied layers on this style: the old ones out, the sources and pictures they need in, then each layer in order. */
    private fun installOverlays() {
        val style = st ?: return
        val txt = ovJson ?: return
        try {
            for (id in ovAdded) try { style.removeLayer(id) } catch (e: Throwable) { }
            ovAdded.clear()
            for ((id, b) in ovImgs) if (id !in ovImgsIn) try { style.addImage(id, b); ovImgsIn += id } catch (e: Throwable) { }
            val arr = org.json.JSONArray(txt)
            // (under the route: just under its lowest line; the rest over the route, under the destination, lane sign and your arrow)
            val lowAnchor = listOf("nav-alts-edge", "nav-alts-line", "nav-track-line", "nav-route-glow").firstOrNull { style.getLayer(it) != null }
            val highAnchor = if (style.getLayer("nav-dest-dot") != null) "nav-dest-dot" else null
            // (painted on the road: just over the route line, but under the map's road numbers and names, which the green lane covered)
            val roadAnchor = roadTop?.takeIf { style.getLayer(it) != null } ?: highAnchor
            var bad = 0
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                val source = j.optString("source")
                if (source !in ovSources && style.getSource(source) == null) {
                    // (a line coloured along its length, like the route's traffic, needs its source to know the lengths)
                    val gradient = j.has("line-gradient") || j.optJSONObject("paint")?.has("line-gradient") == true
                    try {
                        style.addSource(if (gradient) GeoJsonSource(source, GeoJsonOptions().withLineMetrics(true)) else GeoJsonSource(source))
                        ovSources += source; ovData[source]?.let { src(source)?.setGeoJson(it) }
                    } catch (e: Throwable) { }
                } else if (source !in ovSources && style.getSource(source) != null) ovSources += source
                val l = MapLibreLayers.fromJson(j, ovK, ovShift)
                if (l == null) { bad++; continue }
                try {
                    val anchor = if (j.optBoolean("_low")) lowAnchor else if (paintedOnRoad(l.id)) roadAnchor else highAnchor
                    if (anchor != null) style.addLayerBelow(l, anchor) else style.addLayer(l)
                    ovAdded += l.id
                } catch (e: Throwable) { bad++ }
            }
            MapLibreEngine.lastStatus = "map layers copied: ${ovAdded.size}" + (if (bad > 0) ", $bad skipped" else "")
        } catch (e: Throwable) { MapLibreEngine.lastStatus = "copied layers: ${e.javaClass.simpleName}" }
    }

    /** The style is being replaced: nothing is sent to it until the new one is installed. */
    fun detach() { st = null }

    override fun camera(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double, padL: Double, padT: Double, padR: Double, padB: Double) {
        if (elsewhere { camera(lat, lon, zoom, bearing, tilt, padL, padT, padR, padB) }) return
        byCode = true
        try {
            map.cancelTransitions()
            // (made directly, not by MapLibre's builder: that cuts any tilt down to 60, so the 80 of the tilt settings never came, #759)
            map.moveCamera(CameraUpdateFactory.newCameraPosition(MapCamera.at(LatLng(lat, lon), zoom, Math.min(tilt, tiltCap(zoom)), bearing, doubleArrayOf(padL, padT, padR, padB))))
        } catch (e: Throwable) { } finally { byCode = false }
    }

    /** The most the map may tilt at [zoom]: no limit from street level to town level, flatter the further out (a whole region seen
     *  tilted is mostly haze, and fills the screen out to the horizon with map to load and label: the stalls on a fast zoom out). */
    fun tiltCap(zoom: Double): Double = tiltCap(zoom, DeviceClass.quick())
    /** Told when the camera sets off on a long sweep (how many ms it takes), and when it's over (0). */
    /** A sweep across the map started (how long it takes, and where it ends when that's far off: latitude, longitude, zoom) or ended (0). */
    var onSweep: ((Long, DoubleArray?) -> Unit)? = null

    /** A finger zoomed out past the tilt allowed there: flattened to it (from the map's camera listener). */
    fun keepTiltInBounds() {
        try {
            val cp = map.cameraPosition; val cap = tiltCap(cp.zoom)
            // (and, zoomed far out, the middle kept short of the poles, or the whole world slid off the screen)
            val at = cp.target; val latCap = LandmarkMath.latCap(cp.zoom)
            val tilted = cp.tilt > cap + 0.5; val lost = at != null && Math.abs(at.latitude) > latCap + 0.1
            if (tilted || lost) {
                val b = CameraPosition.Builder(cp)
                if (tilted) b.tilt(cap)
                if (lost && at != null) b.target(LatLng(at.latitude.coerceIn(-latCap, latCap), at.longitude))
                byCode = true; try { map.moveCamera(CameraUpdateFactory.newCameraPosition(b.build())) } finally { byCode = false }
            }
        } catch (e: Throwable) { }
    }

    // ---- the app's camera is this map's own (the Mapbox map underneath no longer works it out) ----
    override val ownsCamera: Boolean get() = true
    private fun onMain() = android.os.Looper.myLooper() === android.os.Looper.getMainLooper()

    override fun query(left: Float, top: Float, right: Float, bottom: Float, layers: List<String>): String? {
        if (!onMain()) return null
        val style = st ?: return null
        return try {
            val ids = layers.filter { style.getLayer(it) != null }
            val fs = if (ids.isEmpty()) emptyList() else map.queryRenderedFeatures(android.graphics.RectF(left, top, right, bottom), *ids.toTypedArray())
            org.maplibre.geojson.FeatureCollection.fromFeatures(fs).toJson()
        } catch (e: Throwable) { null }
    }

    override fun cameraNow(): DoubleArray? {
        if (!onMain()) return null
        return try {
            val cp = map.cameraPosition; val t = cp.target ?: return null
            val pd = cp.padding ?: doubleArrayOf(0.0, 0.0, 0.0, 0.0)
            doubleArrayOf(t.latitude, t.longitude, cp.zoom, cp.bearing, cp.tilt, pd.getOrElse(0) { 0.0 }, pd.getOrElse(1) { 0.0 }, pd.getOrElse(2) { 0.0 }, pd.getOrElse(3) { 0.0 })
        } catch (e: Throwable) { null }
    }

    /** A move further than this (metres) is to another place: nothing is loaded for what it passes over, on any device. */
    private val FAR_SWEEP = 4000.0
    override fun moveTo(lat: Double?, lon: Double?, zoom: Double?, bearing: Double?, tilt: Double?, pad: DoubleArray?, anchorX: Float, anchorY: Float, ms: Long, end: ((Boolean) -> Unit)?) {
        if (elsewhere { moveTo(lat, lon, zoom, bearing, tilt, pad, anchorX, anchorY, ms, end) }) return
        byCode = true
        try {
            // (a zoom kept round a point of the screen: the car screen's pinch and double tap)
            if (!anchorX.isNaN() && !anchorY.isNaN() && zoom != null && lat == null) {
                map.cancelTransitions()
                map.moveCamera(CameraUpdateFactory.zoomBy(zoom - map.cameraPosition.zoom, android.graphics.Point(anchorX.toInt(), anchorY.toInt())))
                end?.invoke(false); return
            }
            val b = CameraPosition.Builder(map.cameraPosition)
            if (lat != null && lon != null) b.target(LatLng(lat, lon))
            if (zoom != null) b.zoom(zoom)
            if (bearing != null) b.bearing(bearing)
            if (pad != null && pad.size >= 4) b.padding(pad[0], pad[1], pad[2], pad[3])
            // (the tilt put in directly: the builder cuts it down to 60, see camera())
            val cp = b.build()
            val u = CameraUpdateFactory.newCameraPosition(MapCamera.at(cp.target, cp.zoom, Math.min(tilt ?: map.cameraPosition.tilt, tiltCap(cp.zoom)), cp.bearing, cp.padding))
            if (ms <= 0L) {
                map.cancelTransitions()
                map.moveCamera(u)
                end?.invoke(false)
            } else {
                // (stopped first, so an earlier sweep's ending comes before this one starts)
                map.cancelTransitions()
                // (to somewhere else altogether, a place searched for say, not just along the road)
                val t = cp.target; val from = map.cameraPosition.target
                val to = if (t != null && from != null && LandmarkIndex.metres(from.latitude, from.longitude, t.latitude, t.longitude) > FAR_SWEEP) doubleArrayOf(t.latitude, t.longitude, cp.zoom) else null
                if (ms >= 600L || to != null) onSweep?.invoke(ms, to)
                map.easeCamera(u, ms.toInt().coerceAtLeast(1), object : MapLibreMap.CancelableCallback {
                    override fun onCancel() { onSweep?.invoke(0L, null); end?.invoke(true) }
                    override fun onFinish() { onSweep?.invoke(0L, null); end?.invoke(false) }
                })
            }
        } catch (e: Throwable) { end?.invoke(true) } finally { byCode = false }
    }

    override fun stopMoving() {
        if (elsewhere { stopMoving() }) return
        try { map.cancelTransitions() } catch (e: Throwable) { }
    }

    override fun pixelOf(lat: Double, lon: Double): FloatArray? {
        if (!onMain()) return null
        return try { val p = map.projection.toScreenLocation(LatLng(lat, lon)); floatArrayOf(p.x, p.y) } catch (e: Throwable) { null }
    }

    override fun inSky(y: Float): Boolean {
        if (!onMain()) return false
        return try {
            val cp = map.cameraPosition; val h = map.height.toDouble(); val pd = cp.padding
            h > 0.0 && y < horizonY(h, if (pd != null && pd.size >= 4) pd[1] - pd[3] else 0.0, cp.tilt)
        } catch (e: Throwable) { false }
    }

    override fun scrollBy(dx: Float, dy: Float) {
        if (elsewhere { scrollBy(dx, dy) }) return
        // (through moveTo, not the map's own scrollBy: that one never says the camera moved, so while the map was dragged on Android Auto
        // the car picture and the road name stayed where they were on the screen, CroniX-Business #742)
        try {
            val at = map.cameraPosition.target ?: return
            val px = map.projection.toScreenLocation(at)
            val to = map.projection.fromScreenLocation(android.graphics.PointF(px.x - dx, px.y - dy))
            if (to.latitude.isNaN() || to.longitude.isNaN()) return
            moveTo(to.latitude, to.longitude, null, null, null, null, Float.NaN, Float.NaN, 0L, null)
        } catch (e: Throwable) { }
    }

    override fun visibleBounds(): DoubleArray? {
        if (!onMain()) return null
        return try { val b = map.projection.visibleRegion.latLngBounds; doubleArrayOf(b.longitudeWest, b.latitudeSouth, b.longitudeEast, b.latitudeNorth) } catch (e: Throwable) { null }
    }

    override fun me(p: LL?, heading: Double) {
        if (elsewhere { me(p, heading) }) return
        meAt = p; meH = heading
        street?.me(p, heading)
        val s = src("nav-me") ?: return
        try {
            if (p == null) s.setGeoJson(none())
            else { val f = Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)); f.addNumberProperty("h", heading); s.setGeoJson(f) }
        } catch (e: Throwable) { }
    }

    override fun route(main: List<LL>, alts: List<List<LL>>) {
        if (elsewhere { route(main, alts) }) return
        if (main === route && alts === this.alts) return
        route = main; this.alts = alts; pushRoute(); pushTraffic(); onRoute?.invoke(main); pushGlow()
    }
    private var flowAt = 0L
    /** The flowing light (a copied layer): its band moved along the route, as on the Mapbox map. */
    override fun flow(phase: Float) {
        if (elsewhere { flow(phase) }) return
        // (at most 16 times a second: it is a slow, soft light, and each step is work for a slow head unit)
        val now = android.os.SystemClock.uptimeMillis()
        if (now - flowAt < 60) return
        flowAt = now
        val l = st?.getLayer("dl-flow-line") as? LineLayer ?: return
        val c = phase.coerceIn(0.07f, 0.93f).toDouble()
        fun w(a: Double) = Expression.rgba(255, 255, 255, a)
        try {
            l.setProperties(PropertyFactory.lineGradient(Expression.interpolate(Expression.linear(), Expression.lineProgress(),
                Expression.stop(0.0, w(0.0)), Expression.stop(c - 0.06, w(0.0)), Expression.stop(c, w(0.7)),
                Expression.stop(c + 0.06, w(0.0)), Expression.stop(1.0, w(0.0)))))
        } catch (e: Throwable) { }
    }
    override fun pulse(id: String, opacity: Double) {
        if (elsewhere { pulse(id, opacity) }) return
        try { (st?.getLayer(id) as? SymbolLayer)?.setProperties(PropertyFactory.iconOpacity(opacity.toFloat())) } catch (e: Throwable) { }
    }

    private var altCol = "#8E9AA8"
    private var altEdge = false
    override fun altColour(hex: String, edge: Boolean) {
        if (elsewhere { altColour(hex, edge) }) return
        altCol = hex; altEdge = edge
        try {
            st?.getLayer("nav-alts-line")?.setProperties(PropertyFactory.lineColor(hex), PropertyFactory.lineOpacity(if (edge) 1f else 0.85f))
            st?.getLayer("nav-alts-edge")?.setProperties(PropertyFactory.visibility(if (edge) Property.VISIBLE else Property.NONE))
        } catch (e: Throwable) { }
    }
    private var radarUrl: String? = null
    override fun radar(url: String?) {
        if (elsewhere { radar(url) }) return
        radarUrl = url; pushRadar()
    }
    /** The rain radar, see-through over the ground and under the routes (as on the Mapbox map). */
    private fun pushRadar() {
        val style = st ?: return
        try {
            style.getLayer("nav-radar")?.let { style.removeLayer(it) }
            style.getSource("nav-radar")?.let { style.removeSource(it) }
            val u = radarUrl ?: return
            style.addSource(org.maplibre.android.style.sources.RasterSource("nav-radar",
                org.maplibre.android.style.sources.TileSet("2.2.0", u).also { it.setMinZoom(0f); it.setMaxZoom(7f) }, 256))
            val l = org.maplibre.android.style.layers.RasterLayer("nav-radar", "nav-radar").withProperties(
                PropertyFactory.rasterOpacity(0.55f), PropertyFactory.rasterFadeDuration(0f))
            if (style.getLayer("nav-alts-edge") != null) style.addLayerBelow(l, "nav-alts-edge") else style.addLayer(l)
        } catch (e: Throwable) { }
    }

    private var sevJson: String? = null
    override fun routeTraffic(json: String) {
        if (elsewhere { routeTraffic(json) }) return
        sevJson = json; pushTraffic()
    }
    private fun pushTraffic() {
        try { src("nav-sev")?.setGeoJson(sevJson?.takeIf { route.size >= 2 } ?: "{\"type\":\"FeatureCollection\",\"features\":[]}") } catch (e: Throwable) { }
    }
    private var unknownJson: String? = null
    override fun routeUnknown(json: String) {
        if (elsewhere { routeUnknown(json) }) return
        unknownJson = json; pushUnknown()
    }
    private fun pushUnknown() {
        try { src("nav-unknown")?.setGeoJson(unknownJson?.takeIf { route.size >= 2 } ?: HorizonTraffic.NONE) } catch (e: Throwable) { }
    }
    // ---- the road names along the route go beside the line (they sat on top of it and hid it) ----
    private var routeNames: Set<String> = emptySet()
    override fun routeNames(names: Set<String>) {
        if (elsewhere { routeNames(names) }) return
        if (names == routeNames) return
        routeNames = names; pushRouteNames()
    }
    private fun pushRouteNames() {
        val l = st?.getLayer("road-label") as? SymbolLayer ?: return
        try {
            val has = org.json.JSONArray().put("has").put("name")
            var beside = org.json.JSONArray().put("==").put(org.json.JSONArray().put("get").put("name")).put(MapExtras.NO_NAME)
            val f = if (routeNames.isEmpty()) has else {
                val name = org.json.JSONArray("[\"coalesce\",[\"get\",\"name:en\"],[\"get\",\"name:latin\"],[\"get\",\"name\"]]")
                val list = org.json.JSONArray(); for (n in routeNames) list.put(n)
                // (shown unless the name is one of the route's)
                beside = org.json.JSONArray().put("all").put(has).put(org.json.JSONArray().put("match").put(name).put(list).put(true).put(false))
                org.json.JSONArray().put("all").put(has).put(org.json.JSONArray().put("match").put(name).put(list).put(false).put(true))
            }
            l.setFilter(Expression.raw(f.toString()))
            (st?.getLayer(MapExtras.ROUTE_NAMES) as? SymbolLayer)?.setFilter(Expression.raw(beside.toString()))
        } catch (e: Throwable) { }
    }

    private fun pushRoute() {
        try {
            val r = if (route.size >= 2) FeatureCollection.fromFeature(line(route)) else none()
            src("nav-route")?.setGeoJson(r); src("nav-clear")?.setGeoJson(r)
            src("nav-alts")?.setGeoJson(FeatureCollection.fromFeatures(alts.filter { it.size >= 2 }.map { line(it) }))
        } catch (e: Throwable) { }
    }

    override fun done(pts: List<LL>) { if (elsewhere { done(pts) }) return; if (pts === done) return; done = pts; pushDone(); pushGlow() }

    // ---- the glow only on the route still ahead (it showed round the grey driven stretch behind the arrow) ----
    /** How far along the drawn route the glow starts (0..1): where the car is. */
    private var glowAt = 0.0
    private var cum = DoubleArray(0)
    private var cumOf: List<LL>? = null
    private var near = 0
    /** The glow's colour from [from] (0..1 along the route) on; nothing before it. */
    private fun glowFrom(from: Double) = PropertyFactory.lineGradient(
        if (from <= 0.0005) Expression.color(colourInt(routeCol))
        else Expression.step(Expression.lineProgress(), Expression.color(0x00000000), Expression.stop(from, Expression.color(colourInt(routeCol)))))
    private fun colourInt(c: String): Int = try { android.graphics.Color.parseColor(c) } catch (e: Throwable) { 0xFF2F7BFF.toInt() }
    /** Works out where the car is along the route (from the end of the driven stretch) and moves the glow's start there. */
    private fun pushGlow() {
        val r = route
        val car = done.lastOrNull()
        var f = 0.0
        if (r.size >= 2 && car != null && done.size >= 2) {
            if (cumOf !== r) {
                // (the length along the route at each point, worked out once per route)
                cum = DoubleArray(r.size); val k = Math.cos(Math.toRadians(r[0].lat))
                for (i in 1 until r.size) { val dx = (r[i].lon - r[i - 1].lon) * k; val dy = r[i].lat - r[i - 1].lat; cum[i] = cum[i - 1] + Math.sqrt(dx * dx + dy * dy) }
                cumOf = r; near = 0
            }
            val total = cum[r.size - 1]
            if (total > 0.0) {
                // (the nearest piece of route: looked for just round the last one first, the whole route only if that's far off)
                val k = Math.cos(Math.toRadians(car.lat))
                fun best(a: Int, b: Int): Pair<Int, Double> {
                    var bi = a; var bd = Double.MAX_VALUE
                    for (i in a until b) {
                        val ax = r[i].lon * k; val ay = r[i].lat; val ex = r[i + 1].lon * k - ax; val ey = r[i + 1].lat - ay
                        val l2 = ex * ex + ey * ey
                        val t = if (l2 > 0) (((car.lon * k - ax) * ex + (car.lat - ay) * ey) / l2).coerceIn(0.0, 1.0) else 0.0
                        val dx = ax + ex * t - car.lon * k; val dy = ay + ey * t - car.lat; val d = dx * dx + dy * dy
                        if (d < bd) { bd = d; bi = i }
                    }
                    return bi to bd
                }
                var (i, d) = best(Math.max(0, near - 20), Math.min(r.size - 1, near + 200))
                if (d > 1e-7) { val all = best(0, r.size - 1); i = all.first }   // (more than about 30 m off: look along it all)
                near = i
                val ax = r[i].lon * k; val ay = r[i].lat; val ex = r[i + 1].lon * k - ax; val ey = r[i + 1].lat - ay
                val l2 = ex * ex + ey * ey
                val t = if (l2 > 0) (((car.lon * k - ax) * ex + (car.lat - ay) * ey) / l2).coerceIn(0.0, 1.0) else 0.0
                f = ((cum[i] + (cum[i + 1] - cum[i]) * t) / total).coerceIn(0.0, 1.0)
            }
        }
        onAhead?.invoke(if (f > 0.0) near else 0)
        // (only sent to the map when it has moved on a little: cheap on a slow head unit)
        if (Math.abs(f - glowAt) < 0.0003 && !(f == 0.0 && glowAt != 0.0)) return
        glowAt = f
        try { st?.getLayer("nav-route-glow")?.setProperties(glowFrom(f)) } catch (e: Throwable) { }
    }
    private var doneTip: LL? = null
    private fun pushDone() {
        try { src("nav-done")?.setGeoJson(if (done.size >= 2) FeatureCollection.fromFeature(line(done)) else none()) } catch (e: Throwable) { }
        // its round start: only sent when it moves
        val tip = MapRouteGeometry.startTip(done)
        if (tip.firstOrNull() == doneTip) return
        doneTip = tip.firstOrNull()
        try { src("nav-done-start")?.setGeoJson(if (tip.size >= 2) FeatureCollection.fromFeature(line(tip)) else none()) } catch (e: Throwable) { }
    }

    override fun track(pts: List<LL>, faint: Boolean) {
        if (elsewhere { track(pts, faint) }) return
        track = pts
        if (faint != trackFaint) { trackFaint = faint; try { st?.getLayer("nav-track-line")?.setProperties(PropertyFactory.lineOpacity(if (faint) 0.45f else 0.9f)) } catch (e: Throwable) { } }
        pushTrack()
    }
    private fun pushTrack() { try { src("nav-track")?.setGeoJson(if (track.size >= 2) FeatureCollection.fromFeature(line(track)) else none()) } catch (e: Throwable) { } }

    override fun dest(p: LL?) { if (elsewhere { dest(p) }) return; dest = p; pushDest() }
    private fun pushDest() {
        try { src("nav-dest")?.setGeoJson(dest?.let { FeatureCollection.fromFeature(Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat))) } ?: none()) } catch (e: Throwable) { }
    }

    override fun laneSign(at: LL?, bmp: Bitmap?) {
        if (elsewhere { laneSign(at, bmp) }) return
        signAt = if (bmp != null) at else null
        if (bmp != null && bmp !== signBmp) { signBmp = bmp; try { st?.addImage("nav-sign", bmp) } catch (e: Throwable) { } }
        pushSign()
    }
    private fun pushSign() {
        try { src("nav-sign")?.setGeoJson(signAt?.let { FeatureCollection.fromFeature(Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat))) } ?: none()) } catch (e: Throwable) { }
    }

    override fun flags(dest: LL?, stops: List<LL>) {
        if (elsewhere { flags(dest, stops) }) return
        if (dest == flagDest && stops == flagStops) return
        flagDest = dest; flagStops = stops; pushFlags()
    }
    /** A flag as two boxes standing on the map: a pole, and the flag near its top ([h] metres tall). */
    private fun flagShapes(p: LL, h: Double, kind: String): List<Feature> {
        val kx = 1.0 / (111_320.0 * Math.cos(Math.toRadians(p.lat))); val ky = 1.0 / 110_540.0
        fun box(x0: Double, y0: Double, x1: Double, y1: Double) = org.maplibre.geojson.Polygon.fromLngLats(listOf(listOf(
            Point.fromLngLat(p.lon + x0 * kx, p.lat + y0 * ky), Point.fromLngLat(p.lon + x1 * kx, p.lat + y0 * ky),
            Point.fromLngLat(p.lon + x1 * kx, p.lat + y1 * ky), Point.fromLngLat(p.lon + x0 * kx, p.lat + y1 * ky), Point.fromLngLat(p.lon + x0 * kx, p.lat + y0 * ky))))
        val w = h / 45.0
        val pole = Feature.fromGeometry(box(-0.5 * w, -0.5 * w, 0.5 * w, 0.5 * w)).also { it.addStringProperty("part", "pole"); it.addStringProperty("kind", kind); it.addNumberProperty("base", 0.0); it.addNumberProperty("top", h) }
        val flag = Feature.fromGeometry(box(0.5 * w, -0.25 * w, h * 0.22, 0.25 * w)).also { it.addStringProperty("part", "flag"); it.addStringProperty("kind", kind); it.addNumberProperty("base", h * 0.74); it.addNumberProperty("top", h * 0.98) }
        return listOf(pole, flag)
    }
    private fun pushFlags() {
        try {
            val d = flagDest
            val fs = ArrayList<Feature>()
            if (d != null) { fs += flagShapes(d, 42.0, "dest"); for (q in flagStops) fs += flagShapes(q, 28.0, "stop") }
            src("nav-flags")?.setGeoJson(FeatureCollection.fromFeatures(fs))
        } catch (e: Throwable) { }
    }

    override fun arrowShown(on: Boolean) {
        if (elsewhere { arrowShown(on) }) return
        arrowOn = on
        try { st?.getLayer("nav-me-arrow")?.setProperties(PropertyFactory.visibility(if (arrowVisible()) Property.VISIBLE else Property.NONE)) } catch (e: Throwable) { }
    }

    /** The name and place of a shop or place drawn by the map near a tap (within about 22 dp), or null. */
    fun placeAt(lat: Double, lon: Double, density: Float): Pair<String, LL>? {
        val s = st ?: return null
        return try {
            val ids = s.layers.filter { it is SymbolLayer && it.id.lowercase().contains("poi") }.map { it.id }.toTypedArray()
            if (ids.isEmpty()) return null
            val sp = map.projection.toScreenLocation(LatLng(lat, lon)); val r = 22f * density
            for (f in map.queryRenderedFeatures(android.graphics.RectF(sp.x - r, sp.y - r, sp.x + r, sp.y + r), *ids)) {
                var n: String? = null
                for (k in listOf("name:latin", "name", "name_en")) { val v = try { f.getStringProperty(k) } catch (e: Throwable) { null }; if (!v.isNullOrBlank()) { n = v; break } }
                val g = f.geometry() as? Point ?: continue
                if (n != null) return n to LL(g.latitude(), g.longitude())
            }
            null
        } catch (e: Throwable) { null }
    }

    override fun look(arrow: Bitmap?, arrowSize: Double, routeColour: String, casingColour: String, route: RouteLook) {
        if (elsewhere { look(arrow, arrowSize, routeColour, casingColour, route) }) return
        if (route.chevron != null && route.chevron !== rl.chevron) try { st?.addImage("nav-chev", route.chevron) } catch (e: Throwable) { }
        rl = route; onRouteWide?.invoke(wide())
        if (arrow != null && arrow !== this.arrow) { this.arrow = arrow; try { st?.addImage("nav-arrow", arrow) } catch (e: Throwable) { } }
        this.arrowSize = arrowSize; routeCol = routeColour; caseCol = casingColour
        val s = st ?: return
        try {
            s.getLayer("nav-me-arrow")?.setProperties(PropertyFactory.iconSize(arrowSize.toFloat()))
            s.getLayer("nav-route-line")?.setProperties(PropertyFactory.lineColor(routeColour), PropertyFactory.lineWidth(routeW(route.lineK)))
            s.getLayer("nav-clear")?.setProperties(PropertyFactory.iconSize(routeW(Math.max(route.casingK, route.lineK) / 16.0)))
            s.getLayer("nav-route-sev")?.setProperties(PropertyFactory.lineWidth(routeW(route.lineK)))
            s.getLayer("nav-route-unknown")?.setProperties(PropertyFactory.lineColor(route.hollow), PropertyFactory.lineWidth(routeW(route.lineK * 0.5)))
            s.getLayer("nav-route-glow")?.setProperties(PropertyFactory.lineColor(routeColour), glowFrom(glowAt), PropertyFactory.lineWidth(routeW(route.glowK)),
                PropertyFactory.lineOpacity(route.glowOpacity.toFloat()), PropertyFactory.visibility(if (route.glow) Property.VISIBLE else Property.NONE))
            s.getLayer("nav-route-chev")?.setProperties(PropertyFactory.visibility(if (route.chevrons) Property.VISIBLE else Property.NONE))
            s.getLayer("nav-done-casing")?.setProperties(PropertyFactory.lineColor(route.doneCasing), PropertyFactory.lineWidth(routeW(route.casingK)))
            s.getLayer("nav-done-tip-casing")?.setProperties(PropertyFactory.lineColor(route.doneCasing), PropertyFactory.lineWidth(routeW(route.casingK)))
            s.getLayer("nav-done-tip")?.setProperties(PropertyFactory.lineColor(route.doneLine), PropertyFactory.lineWidth(routeW(route.lineK)))
            s.getLayer("nav-done-line")?.setProperties(PropertyFactory.lineColor(route.doneLine), PropertyFactory.lineWidth(routeW(route.lineK)))
            s.getLayer("nav-track-line")?.setProperties(PropertyFactory.lineColor(routeColour))
            s.getLayer("nav-route-casing")?.setProperties(PropertyFactory.lineColor(casingColour), PropertyFactory.lineWidth(routeW(route.casingK)),
                PropertyFactory.lineOpacity(route.casingOpacity.toFloat()))
        } catch (e: Throwable) { }
    }
}

/**
 * The most the map may tilt at [zoom]. On a [quick] phone only from town level out; on anything slower it already flattens from street level
 * out: far out, a steep view draws up to half as many map tiles again, all of them small and distant.
 */
/** Where the horizon is, in pixels from the top of a map [height] high whose camera has [padY] more padding at the top than at the bottom. */
internal fun horizonY(height: Double, padY: Double, tilt: Double): Double =
    height / 2.0 + padY / 2.0 - 1.5 * height * Math.tan(Math.toRadians(90.0 - tilt))

/** The closest the map zooms in: nearer than this the camera is lower than the roofs, and the buildings and the map came apart (#755). */
internal const val MAX_ZOOM = 21.0

/** The closest zoom at [tilt]: a little sooner past 60 degrees, so the camera never gets lower than it is at [MAX_ZOOM] and 60. */
internal fun zoomCap(tilt: Double): Double =
    if (tilt <= 60.0) MAX_ZOOM else MAX_ZOOM + Math.log(Math.cos(Math.toRadians(tilt.coerceAtMost(85.0))) / 0.5) / Math.log(2.0)

internal fun tiltCap(zoom: Double, quick: Boolean): Double {
    val fast = if (zoom >= 13.5) 90.0 else if (zoom <= 9.0) 20.0 else 20.0 + (zoom - 9.0) / 4.5 * 60.0
    if (quick || zoom >= 14.5) return fast
    return Math.min(fast, 20.0 + Math.max(0.0, zoom - 9.0) / 5.5 * 45.0)
}
