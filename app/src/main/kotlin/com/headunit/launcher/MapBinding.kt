package com.headunit.launcher

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import java.util.Locale
import android.content.Context
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.mapbox.bindgen.Value
import com.mapbox.common.Cancelable
import com.mapbox.common.MapboxOptions
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.LineString
import com.mapbox.geojson.MultiLineString
import com.mapbox.geojson.Point
import com.mapbox.geojson.Polygon
import com.mapbox.maps.CameraBoundsOptions
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.MapInitOptions
import com.mapbox.maps.MapLoadingErrorType
import com.mapbox.maps.MapOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.RenderedQueryGeometry
import com.mapbox.maps.RenderedQueryOptions
import com.mapbox.maps.ScreenBox
import com.mapbox.maps.ScreenCoordinate
import com.mapbox.maps.Style
import com.mapbox.maps.applyDefaultParams
import com.mapbox.maps.toCameraOptions
import com.mapbox.maps.toMapboxImage
import com.mapbox.maps.extension.style.expressions.generated.Expression
import com.mapbox.maps.extension.style.layers.Layer
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.addLayerAbove
import com.mapbox.maps.extension.style.layers.addLayerBelow
import com.mapbox.maps.extension.style.layers.getLayer
import com.mapbox.maps.extension.style.layers.generated.CircleLayer
import com.mapbox.maps.extension.style.layers.generated.FillExtrusionLayer
import com.mapbox.maps.extension.style.layers.generated.FillLayer
import com.mapbox.maps.extension.style.layers.generated.HillshadeLayer
import com.mapbox.maps.extension.style.layers.generated.LineLayer
import com.mapbox.maps.extension.style.layers.generated.ModelLayer
import com.mapbox.maps.interactions.standard.generated.standardBuildings
import com.mapbox.maps.interactions.standard.generated.standardPoi
import com.mapbox.maps.extension.style.layers.properties.generated.ModelType
import com.mapbox.maps.extension.style.layers.properties.generated.ModelScaleMode
import com.mapbox.maps.extension.style.layers.generated.RasterLayer
import com.mapbox.maps.extension.style.layers.generated.SymbolLayer
import com.mapbox.maps.extension.style.layers.properties.generated.CirclePitchAlignment
import com.mapbox.maps.extension.style.layers.properties.generated.CirclePitchScale
import com.mapbox.maps.extension.style.layers.properties.generated.IconAnchor
import com.mapbox.maps.extension.style.layers.properties.generated.IconPitchAlignment
import com.mapbox.maps.extension.style.layers.properties.generated.IconRotationAlignment
import com.mapbox.maps.extension.style.layers.properties.generated.LineCap
import com.mapbox.maps.extension.style.layers.properties.generated.LineJoin
import com.mapbox.maps.extension.style.layers.properties.generated.SymbolPlacement
import com.mapbox.maps.extension.style.layers.properties.generated.Visibility
import com.mapbox.maps.extension.style.layers.properties.generated.TextAnchor
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.extension.style.sources.generated.RasterSource
import com.mapbox.maps.extension.style.sources.generated.RasterDemSource
import com.mapbox.maps.extension.style.sources.generated.VectorSource
import com.mapbox.maps.extension.style.sources.getSourceAs
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.animation.easeTo
import com.mapbox.maps.plugin.attribution.attribution
import com.mapbox.maps.plugin.compass.compass
import com.mapbox.maps.plugin.gestures.OnMoveListener
import com.mapbox.maps.plugin.gestures.OnRotateListener
import com.mapbox.maps.plugin.gestures.OnScaleListener
import com.mapbox.maps.plugin.gestures.OnShoveListener
import com.mapbox.maps.plugin.gestures.gestures
import com.mapbox.maps.plugin.logo.logo
import com.mapbox.maps.plugin.scalebar.scalebar
import com.mapbox.android.gestures.MoveGestureDetector
import com.mapbox.android.gestures.RotateGestureDetector
import com.mapbox.android.gestures.ShoveGestureDetector
import com.mapbox.android.gestures.StandardScaleGestureDetector

/**
 * Owns the single map view (Mapbox Maps SDK, Standard style) so it can move between the Home preview and the full Navigation page.
 * Everything the app draws on the map goes through here; the rest of the app never talks to Mapbox directly.
 *
 * Mapbox edition notes:
 * - The base map is Mapbox Standard (or Standard Satellite). Its look is set with Standard's own settings (light preset for
 *   dawn / day / dusk / night, 3D objects, labels), never by recolouring its layers.
 * - The app's own layers sit in Standard's "slots": route, lanes and lamps in "middle" (above roads, below 3D buildings), icons
 *   on top. They are lit as "emissive", so Standard's night lighting doesn't darken the route or the icons.
 * - Asking the map what is on screen is asynchronous in Mapbox and never blocks the app; each question also has a time limit,
 *   so a map that isn't drawing (hidden, in the background) can't leave anything waiting.
 */
class MapBinding(private val ctx: Context, fast: Boolean = false, res: Float = 1f, ratio: Float = 0f, smoothing: Int = 1) : DefaultLifecycleObserver, ComponentCallbacks2 {
    val mapView: MapView
    private val mbMap: MapboxMap get() = mapView.mapboxMap
    private val prefs = Prefs(ctx)
    private var style: Style? = null
    private var wantedStyle: String? = null
    private var loadedStyle: String? = null
    private val main0 = android.os.Handler(android.os.Looper.getMainLooper())

    private var main: List<LL> = emptyList()
    private var alts: List<List<LL>> = emptyList()
    private var dest: LL? = null
    private var me: LL? = null
    private var meHeading = 0.0

    var onLongPress: ((LL) -> Unit)? = null
    /** The map's turn from north, in degrees, whenever the camera moves. */
    var onBearing: ((Double) -> Unit)? = null
    var onUserGesture: (() -> Unit)? = null
    /** A finger went down on the map, or left it. */
    var onTouched: (() -> Unit)? = null
    var onStyleLoaded: (() -> Unit)? = null

    /** True once a map style is showing (so a failed switch can keep it on screen). */
    fun hasStyle(): Boolean = style != null
    /** Tapped one of the grey alternative routes (or its time bubble) while driving. */
    var onAltTap: ((Int) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    /** Mapbox's own map couldn't get a piece of map (with no signal: an area it hasn't stored). */
    var onTileMissing: (() -> Unit)? = null
    private var satellite = false
    private var buildings3d = true
    private var lite = false
    private var hideTraffic = false
    private var trafficOn = true
    private var routing = false
    var tiltNow = 0.0
        private set
    private val subs = ArrayList<Cancelable>()
    // (declared before init: the logo is placed while the map is being set up, before later properties exist)
    private var brandInset: android.graphics.Rect? = null
    /** Where Mapbox's logo goes: "tl", "tr", "bl" or "br" (Settings > Map). */
    private var logoCorner = "tr"
    /** The scale the map is drawn at (screen pixels per map pixel). */
    private val pixelRatioUsed: Float

    /** Standard's import id when the style is loaded as a Mapbox style address. */
    private val BASE = "basemap"

    init {
        // a placeholder until a real token is entered: the Mapbox map refuses to be created with no token at all
        if (MapboxOptions.accessToken.isBlank()) MapboxOptions.accessToken = NO_TOKEN
        val dens = ctx.resources.displayMetrics.density
        // a lower render resolution is the biggest single saving on a slow GPU (the car screen asks for a set scale: see CarSurface)
        val pr = when {
            ratio > 0f -> ratio
            res < 1f -> max(0.6f, dens * res)
            else -> dens
        }
        pixelRatioUsed = pr
        val opts = MapInitOptions(
            context = ctx,
            mapOptions = MapOptions.Builder().applyDefaultParams(ctx).pixelRatio(pr).build(),
            cameraOptions = CameraOptions.Builder().center(Point.fromLngLat(-0.1276, 51.5072)).zoom(14.0).pitch(55.0).build(),
            // the phone moves the map between pages (texture view, can be clipped to round corners); the car draws straight to a surface
            textureView = !fast,
            // no style yet: it's chosen by the engine (and needs a token first)
            styleUri = null,
            // edge smoothing (the driver's display asks for it: its low-resolution screen showed jagged building edges, #566)
            antialiasingSampleCount = smoothing.coerceIn(1, 4),
        )
        mapView = MapView(ctx, opts)
        try { mapView.scalebar.enabled = false } catch (e: Throwable) { }
        try { mapView.compass.enabled = false } catch (e: Throwable) { }
        // Mapbox's logo and credits must stay visible: top right, clear of the app's own cards
        placeBranding(null)
        try { mbMap.setBounds(CameraBoundsOptions.Builder().maxPitch(75.0).build()) } catch (e: Throwable) { }
        try {
            mapView.gestures.rotateEnabled = true
            mapView.gestures.pitchEnabled = true
        } catch (e: Throwable) { }
        // two fingers moved up or down tilt the map even when they aren't held level: Mapbox only counts it as a tilt within 20
        // degrees of level, so most tries moved the map instead (ILDEMONICO, GitHub #335)
        try { mapView.gestures.getGesturesManager().shoveGestureDetector.setMaxShoveAngle(40f) } catch (e: Throwable) { }
        // counted all the time: the automatic frame rate compares frames drawn with camera moves asked for
        subs += mbMap.subscribeRenderFrameStarted { PerfStats.renders++ }
        subs += mbMap.subscribeMapLoadingError { e ->
            // only the style itself failing is reported (a missing tile now and then is normal)
            if (e.type == MapLoadingErrorType.STYLE) onError?.invoke(e.message)
            // the 3D model couldn't be loaded: the picture of the same shape instead (until the app is restarted)
            else if (modelOn && (e.sourceId ?: "").startsWith("dl-me-m")) main0.post {
                // your own model: only it is given up (until another file is picked), and the car picture shows; a built-in one: the
                // picture of the same shape for the rest of this run
                if (singleFileModel) { ownFailed = true; ownFailedStamp = ownStamp; ownFailReason = (e.message ?: "").take(120); if (modelShape == "own") onOwnModelFailed?.invoke(ownFailReason) } else modelBroken = true
                modelWanted = false; reinstall()
            }
            // the 3D beacon model couldn't be loaded: the flat pictures of them instead (until the app is restarted)
            else if (beacon3dOn && e.sourceId == "dl-beacon3d") main0.post {
                beaconBroken = true; beacon3dOn = false
                try { layer("dl-beacon")?.visibility(vis(true)); layer("dl-beacon3d-l")?.visibility(vis(false)) } catch (x: Throwable) { }
            }
            // a piece of Mapbox's map itself (not one of the app's extras, like traffic) couldn't be loaded
            else if ((e.type == MapLoadingErrorType.TILE || e.type == MapLoadingErrorType.SOURCE) && !(e.sourceId ?: "").startsWith("dl-")) {
                lastTileError = "${e.sourceId ?: "?"}: ${e.message}".take(140)
                onTileMissing?.invoke()
            }
        }
        mapView.gestures.addOnMapLongClickListener { p -> onLongPress?.invoke(LL(p.latitude(), p.longitude())); true }
        mapView.gestures.addOnMapClickListener { p ->
            main0.postDelayed({ tapClears() }, 150L)
            try {
                val s = mbMap.pixelForCoordinate(p)
                val pt = android.graphics.PointF(s.x.toFloat(), s.y.toFloat())
                val handled = tapAt(pt)
                if (!handled) { iconPoiTap(pt); classicPoiTap(pt) }
                handled
            } catch (e: Throwable) { false }
        }
        // any touch that moves the map (drag, pinch, twist, two-finger tilt) stops the follow camera
        mapView.gestures.addOnMoveListener(object : OnMoveListener {
            override fun onMoveBegin(detector: MoveGestureDetector) { onUserGesture?.invoke() }
            override fun onMove(detector: MoveGestureDetector): Boolean = false
            override fun onMoveEnd(detector: MoveGestureDetector) { }
        })
        mapView.gestures.addOnScaleListener(object : OnScaleListener {
            override fun onScaleBegin(detector: StandardScaleGestureDetector) { onUserGesture?.invoke() }
            override fun onScale(detector: StandardScaleGestureDetector) { }
            override fun onScaleEnd(detector: StandardScaleGestureDetector) { }
        })
        mapView.gestures.addOnRotateListener(object : OnRotateListener {
            override fun onRotateBegin(detector: RotateGestureDetector) { onUserGesture?.invoke() }
            override fun onRotate(detector: RotateGestureDetector) { }
            override fun onRotateEnd(detector: RotateGestureDetector) { }
        })
        mapView.gestures.addOnShoveListener(object : OnShoveListener {
            override fun onShoveBegin(detector: ShoveGestureDetector) { onUserGesture?.invoke() }
            override fun onShove(detector: ShoveGestureDetector) { }
            override fun onShoveEnd(detector: ShoveGestureDetector) { }
        })
        subs += mbMap.subscribeCameraChanged { if (camMap == null) cameraMoved() }
        subs += mbMap.subscribeMapIdle { if (camMap == null) cameraIdle() }
        installTapSelect()
        // Mapbox must receive Android's memory-pressure callbacks; otherwise native/GPU tile caches
        // can retain memory after the system has started reclaiming it.
        try { ctx.applicationContext.registerComponentCallbacks(this) } catch (e: Exception) { }
    }

    /** The camera moved (whichever map has it). */
    private fun cameraMoved() {
            mirrorCam()
            // zooming across the level where the turn arrow appears or goes: put the route back together (or cut it for the arrow)
            if (turnCut != null && cutZoomOk() != cutActive) try { setLine(main) } catch (e: Exception) { }
            placeAltCards(false)
            // the compass on the side follows the map's real turn, however it was turned (your heading, your fingers, north up)
            try { onBearing?.invoke(camState().bearing) } catch (e: Throwable) { }
            refreshLamps(); refreshSignals(); refreshScenery(); sizeFurniture()
            // (while you drive the map never stops moving, so the roads on screen are read on the move too, every few seconds)
            refreshRoads()
            // the 3D locator is sized from the zoom: rebuild it when you zoom, even if you are standing still
            if (locatorStyle != "flat") pushModel(false) else placeLocator()
    }

    /** The camera has stopped (whichever map has it). */
    private fun cameraIdle() { placeAltCards(true); refreshLamps(); refreshSignals(); refreshScenery(); refreshRoads() }

    /** This map is the car screen's (Android Auto): no app top bar there to keep the logo clear of. */
    @Volatile var onCar = false

    /** Puts Mapbox's logo and the (i) credits button top right, inside the visible part of the screen ([inset], null = whole view). */
    fun placeBranding(inset: android.graphics.Rect?) {
        brandInset = inset
        val d = ctx.resources.displayMetrics.density
        val top = logoCorner.startsWith("t")
        val left = logoCorner.endsWith("l")
        val v = if (top) android.view.Gravity.TOP else android.view.Gravity.BOTTOM
        val h = if (left) android.view.Gravity.START else android.view.Gravity.END
        // a little in from the edge (further down at the top, clear of the app's top bar), inside the visible part of the screen
        // (on the car screen there's no top bar to clear, and its high-density display made that gap a big one: the logo ended
        // up well down the screen instead of in the corner)
        val vEdge = (if (top) (inset?.top ?: 0) else (inset?.bottom ?: 0)) + (if (top && !onCar) 64f else 10f) * d
        val hEdge = (if (left) (inset?.left ?: 0) else (inset?.right ?: 0)) + 10f * d
        try {
            mapView.logo.position = v or h
            mapView.logo.marginTop = if (top) vEdge else 0f; mapView.logo.marginBottom = if (top) 0f else vEdge
            // the logo sits beside the (i) button, on the side away from the edge
            mapView.logo.marginLeft = if (left) hEdge + 30f * d else 0f; mapView.logo.marginRight = if (left) 0f else hEdge + 30f * d
        } catch (e: Throwable) { }
        try {
            mapView.attribution.position = v or h
            mapView.attribution.marginTop = if (top) vEdge else 0f; mapView.attribution.marginBottom = if (top) 0f else vEdge
            mapView.attribution.marginLeft = if (left) hEdge else 0f; mapView.attribution.marginRight = if (left) 0f else hEdge
        } catch (e: Throwable) { }
    }


    fun setLogoCorner(c: String) {
        if (c == logoCorner || c !in setOf("tl", "tr", "bl", "br")) return
        logoCorner = c
        placeBranding(brandInset)
    }

    // ---- lifecycle ----
    /**
     * Whether the map can be asked which features are on screen right now. In Mapbox the answer arrives later (it waits for a drawn
     * frame) and never blocks the app, but there's no point asking while the map isn't drawing (the app in the background, the
     * map hidden behind a settings page), so it's only asked while the map is started and actually on screen.
     */
    @Volatile private var started = true
    @Volatile private var destroyed = false
    private fun canQuery(): Boolean = started && mapView.isAttachedToWindow && mapView.isShown && mapView.windowVisibility == android.view.View.VISIBLE &&
        mapView.width > 50 && mapView.height > 50

    // (the Mapbox map also follows the screen it's on by itself; these calls are safe to repeat)
    override fun onStart(owner: LifecycleOwner) { started = true; try { mapView.onStart() } catch (e: Throwable) { } }
    override fun onResume(owner: LifecycleOwner) { started = true; try { flowAnim?.resume() } catch (e: Exception) { } }
    override fun onPause(owner: LifecycleOwner) { try { flowAnim?.pause() } catch (e: Exception) { } }
    override fun onStop(owner: LifecycleOwner) { started = false; try { mapView.onStop() } catch (e: Throwable) { } }

    /** The car screen went away for a while (another app full screen) or came back: stop or restart drawing. */
    fun carPause() { if (!started) return; started = false; try { flowAnim?.pause() } catch (e: Exception) { }; try { mapView.onStop() } catch (e: Throwable) { } }
    fun carResume() { if (started) return; try { mapView.onStart() } catch (e: Throwable) { }; started = true; try { flowAnim?.resume() } catch (e: Exception) { } }
    override fun onDestroy(owner: LifecycleOwner) = destroy()

    override fun onConfigurationChanged(newConfig: Configuration) { }

    override fun onLowMemory() {
        if (!destroyed) try { mapView.onLowMemory() } catch (e: Throwable) {
            android.util.Log.w("MapBinding", "Mapbox low-memory trim failed", e)
        }
    }

    override fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) onLowMemory()
    }

    /** Stops everything and frees the map (the car screen calls this when it goes away). */
    @Synchronized
    fun destroy() {
        if (destroyed) return
        destroyed = true
        started = false
        try { ctx.applicationContext.unregisterComponentCallbacks(this) } catch (e: Exception) { }
        try { lightHandler.removeCallbacksAndMessages(null) } catch (e: Throwable) { }
        try { lampExec.shutdownNow() } catch (e: Throwable) { }
        try { signalExec.shutdownNow() } catch (e: Throwable) { }
        try { sceneryExec.shutdownNow() } catch (e: Throwable) { }
        for (c in subs) try { c.cancel() } catch (e: Throwable) { }
        subs.clear()
        for (c in pendingQueries) try { c.cancel() } catch (e: Throwable) { }
        pendingQueries.clear()
        try { meAnim?.cancel(); lanePulse?.cancel(); pulseAnim?.cancel(); flowAnim?.cancel() } catch (e: Throwable) { }
        try { mapView.onStop(); mapView.onDestroy() } catch (e: Throwable) { }
    }

    // ---- token and style ----
    /** Applies the app's selected language to the loaded TomTom vector style's translated labels. */
    fun setTomTomLabelLanguage(locale: Locale) {
        if (wantedStyle?.contains("/assets/styles/") != true) return
        style?.let { tomTomLabels(it, locale) }
    }

    /**
     * TomTom's map in the app's language (GitHub #243, #278: still in Arabic in the UAE). Mapbox's own label translation only
     * touches Mapbox's map data, so it did nothing to TomTom's. TomTom's tiles carry each name as "name" (the local language)
     * and "name_<language>" ("name_en", "name_zh-Hant"), so every label that shows "name" is pointed at the app's language
     * first, then the local name where there's no translation. The original text is remembered, so changing language again works.
     */
    private val ttFieldOrig = HashMap<String, String>()
    private fun tomTomLabels(st: Style, locale: Locale) {
        try {
            val lang = locale.language.ifBlank { "en" }
            val tag = locale.toLanguageTag()
            val script = locale.script
            val keys = LinkedHashSet<String>().apply {
                if (script.isNotBlank()) add("name_$lang-$script")
                if (tag.contains('-') && tag != lang) add("name_$tag")
                if (lang == "zh") add(if (locale.country in setOf("TW", "HK", "MO")) "name_zh-Hant" else "name_zh-Hans")
                add("name_$lang")
                if (lang == "nb" || lang == "nn") add("name_no")
            }
            val coalesce = "[\"coalesce\"," + keys.joinToString(",") { "[\"get\",\"$it\"]" } + ",[\"get\",\"name\"]]"
            for (info in st.styleLayers) {
                if (info.type != "symbol") continue
                val id = info.id
                if (id.startsWith("dl-")) continue
                val orig = ttFieldOrig[id] ?: try { st.getStyleLayerProperty(id, "text-field").value.toJson() } catch (e: Throwable) { null }?.also { ttFieldOrig[id] = it } ?: continue
                if (!orig.contains("\"name\"")) continue
                val json = orig.replace(Regex("\\[\\s*\"get\"\\s*,\\s*\"name\"\\s*\\]"), coalesce)
                if (json == orig) continue
                val v = com.mapbox.bindgen.Value.fromJson(json).value ?: continue
                st.setStyleLayerProperty(id, "text-field", v)
            }
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "TomTom label language", e) }
    }

    /** Asks for a map style (a Mapbox style address such as [Style.STANDARD]). Loading the same one again does nothing. */
    fun setStyleUrl(url: String) {
        wantedStyle = url
        if (url != loadedStyle) loadStyle(url)
        // the same style asked for again after it failed to load: load it again
        else if (style == null) loadStyle(url)
    }

    /** "classic" or "immersive": the app always uses "immersive" now (kept so the screens can ask). */
    var theme = "immersive"
        private set

    fun setTheme(t: String) { theme = t }

    /** "full" (Standard in 3D), "lite" (Standard, flat, fewer labels) or "lightest" (Mapbox's classic 2D map). Settings > Map. */
    var mapDetail = "full"
        private set
    /** "mapbox", "horizon" (the app's own soft colours, slate blue at night), "twilight" (the same, with the original purple night), "faded" or "grey". Settings > Map. */
    private var colours = "horizon"
    /** Whether the style has Standard's slots (classic styles don't: the app's layers then simply go on top). */
    private var slotsOn = true
    /** Mapbox's own map is showing, whose light the app can set (the brightness slider is only offered then). */
    @Volatile var lightsAdjustable = true
        private set

    /** Puts a layer in one of Standard's slots (only when the style has them). */
    private fun <T : Layer> T.inSlot(s: String): T { if (slotsOn) slot(s); return this }

    fun setMapDetail(d: String) {
        val v = if (d in setOf("full", "lite", "lightest")) d else "full"
        if (v == mapDetail) return
        val wasLightest = mapDetail == "lightest"
        mapDetail = v
        lite = v != "full"
        main0.post { pushAllFurn() }
        try { glowLayer?.visibility(vis(!lite)) } catch (e: Exception) { }
        // to or from the classic map: a different style; between full and lite: just Standard's settings
        if (wasLightest || v == "lightest") { if (isMapboxStyle(wantedStyle)) setStyleUrl(baseStyle()) else if (ownLookMap() && style != null) reinstall() }
        else {
            setBase("show3dObjects", Value.valueOf(buildings3d && v == "full"))
            setBase("showPointOfInterestLabels", Value.valueOf(!lite && !poiMoving))
            setBase("showTransitLabels", Value.valueOf(!lite))
            setBase("showLandmarkIcons", Value.valueOf(!lite))
            setBase("showHdRoads", Value.valueOf(v == "full" && hdRoadsOn))
            // the real 3D arrow only shows on the full map
            if (style != null) reinstall()
        }
    }

    /** The map's lettering (Mapbox Standard's "font" setting): "" leaves Mapbox's own. Changes in place, no reload. */
    private var mapFont = ""
    fun setFont(f: String) {
        val v = if (f in MAP_FONTS) f else ""
        if (v == mapFont) return
        mapFont = v
        setBase("font", Value.valueOf(if (v.isEmpty()) "DIN Pro" else v))
    }

    fun setColours(c: String) {
        val v = if (c in setOf("mapbox", "horizon", "twilight", "faded", "grey") || c in ThemeLut.ids || c in MapThemes.ids) c else if (c == "moonlight") "horizon" else "mapbox"
        if (v == colours) return
        colours = v
        // (some themes have a route line of their own)
        main0.post { mirrorLook() }
        // the colours are part of how the map loads (and Horizon is a different base map), so it's loaded again
        if (isMapboxStyle(wantedStyle)) { loadedStyle = null; setStyleUrl(baseStyle()) }
        else if (wantedStyle != null && !slotsOn) { loadedStyle = null; setStyleUrl(wantedStyle!!) }
    }

    /** Asked to load the map style again (satellite switched): the engine knows which map source is chosen. */
    var onRestyle: (() -> Unit)? = null
    val isSatellite: Boolean get() = satellite
    /** For the feedback report: the last piece of Mapbox's map that wouldn't load, and which map is really on screen. */
    @Volatile var lastTileError = ""
    /** Why the map wouldn't load your own 3D model (Mapbox's words), and a hook to say so on screen. */
    @Volatile var ownFailReason = ""
    var onOwnModelFailed: ((String) -> Unit)? = null
    val shownMap: String get() = when (loadedStyle) {
        null -> "none"; Style.STANDARD_SATELLITE -> "satellite"; Style.STANDARD -> "standard"; Style.MAPBOX_STREETS, Style.DARK -> "classic"
        else -> if ((loadedStyle ?: "").startsWith("{")) "own style" else "other"
    }
    /** For the feedback report: what's drawing your arrow. */
    val arrowNote: String get() = when {
        singleFileModel && ownFailed -> "your 3D model wouldn't load (car picture instead)" + (if (ownFailReason.isNotBlank()) ": $ownFailReason" else "")
        modelOn -> "3D model ($modelShape)"
        modelWanted -> "3D model ($modelShape) waiting"
        else -> "picture ($locatorStyle)"
    }

    /** The colours, the light, and whether Mapbox's Standard map is showing: for the driver's display to look the same (#566). */
    val coloursNow: String get() = colours
    val lightNow: String get() = realLight
    val standardShown: Boolean get() = loadedStyle == Style.STANDARD || loadedStyle == Style.STANDARD_SATELLITE

    private fun isMapboxStyle(u: String?) = u == Style.STANDARD || u == Style.STANDARD_SATELLITE || u == Style.MAPBOX_STREETS || u == Style.DARK || u == NAV_DAY || u == NAV_NIGHT

    /** Standard's light: "day", "dawn", "dusk" or "night". Changing it fades smoothly, without reloading the map. */
    private var lightPreset = "night"
    /** The light the map shows now (day, dawn, dusk or night), for the MapLibre map shown in this one's place. */
    val lightShown = androidx.compose.runtime.mutableStateOf("night")

    /** The light the app wants now, and one forced for a while by the settings' map preview (Day / Night) to show the look. */
    private var realLight = "night"
    private var forcedLight: String? = null

    fun setLightPreset(p: String) {
        realLight = p
        if (forcedLight == null) applyLight(p)
    }

    /** The settings' map preview: show it in "day" or "night"; null goes back to the real light. */
    fun forceLight(p: String?) {
        if (p == forcedLight) return
        forcedLight = p
        applyLight(p ?: realLight)
    }

    private fun applyLight(p: String) {
        if (p == lightPreset) return
        val wasDusk = lightPreset == "dusk" || lightPreset == "dawn"
        lightPreset = p
        lightShown.value = p
        // (TomTom's map has its own dusk colours: painted again as dusk starts or ends)
        if (isTomTomMap() && style != null && wasDusk != (p == "dusk" || p == "dawn")) main0.post { reinstall() }
        setBase("lightPreset", Value.valueOf(satLight(p)))
        // Horizon at night: the buildings their own colour (below). Back to day, Mapbox's own building colours return; a colour once
        // given can't be taken back while the map is showing, so the map is loaded again (only at that switch, once or twice a day)
        if (horizonNightBuildings()) { setBase("colorBuildings", Value.valueOf(nightBuildings())); setBase("colorLand", Value.valueOf(hzLand())); buildingsTinted = true }
        else if (buildingsTinted) { buildingsTinted = false; if (isMapboxStyle(wantedStyle)) { loadedStyle = null; setStyleUrl(baseStyle()) } }
        applyLights()
        applyCustom()
        // the hill shading has its own day and night shades
        if (hillsOn) style?.let { installHills(it) }
    }

    // ---- the Custom theme (Settings > Map style > Colours > Custom) ----
    // The theme it starts from stays the map's colours ([colours]); only the parts changed are set on top, so an untouched Custom
    // looks exactly like that theme. A colour set can be changed live; one taken away (Reset, or a part set for day but not night)
    // can't be handed back while the map shows, so the map is loaded again. The route line's colour and width are part of the map's
    // layers, so changing those loads it again too.
    private var customOn = false
    private var customDay = CustomLook.Spec()
    private var customNight = CustomLook.Spec()
    private var customRouteK = 1f
    private var customApplied: Set<String> = emptySet()

    private fun customSpec(): CustomLook.Spec? = if (!customOn || satellite) null else if (lightPreset == "night" || lightPreset == "dusk") customNight else customDay
    // (Custom colours' route colour wins; otherwise the one picked in Settings > Route line colour, #623; blank = the theme's, or the usual blue)
    private fun customRouteCol(): String? = customSpec()?.route ?: prefs.s(PreferenceKeys.ROUTE_COLOUR, "").takeIf { it.isNotBlank() }
        ?: if (satellite) null else MapThemes.route(colours, nightStyle)

    fun setCustom(on: Boolean, dayJson: String?, nightJson: String?, widthPct: Int) {
        val d = CustomLook.parse(dayJson); val n = CustomLook.parse(nightJson)
        val k = (if (on) widthPct.coerceIn(60, 180) else 100) / 100f
        if (on == customOn && d == customDay && n == customNight && k == customRouteK) return
        val wasOn = customOn
        val reload = on != customOn || k != customRouteK || (on && (d.route != customDay.route || n.route != customNight.route))
        customOn = on; customDay = d; customNight = n; customRouteK = k
        // TomTom and OpenStreetMap: recoloured in place while Custom stays on, otherwise the map is loaded again (with or without the colours)
        if (!isMapboxStyle(wantedStyle)) {
            val st = style
            if (on && wasOn && st != null) { try { recolourClassic(st) } catch (e: Throwable) { } }
            else if (st != null && wantedStyle != null && !slotsOn) { loadedStyle = null; setStyleUrl(wantedStyle!!) }
            return
        }
        if (reload) { if (isMapboxStyle(wantedStyle) && style != null) { loadedStyle = null; setStyleUrl(baseStyle()) } }
        else applyCustom()
    }

    private fun applyCustom() {
        if (!slotsOn) return
        val st = style ?: return
        val sp = customSpec()
        val want = HashMap<String, String>()
        if (sp != null) for (part in CustomLook.parts) sp.colours[part.key]?.let { c -> for (k in part.config) want[k] = c }
        // a part that had its own colour and now doesn't (or the route colour changing between day and night): load again
        val routeNow = customRouteCol()
        if (customApplied.any { it !in want.keys } || routeNow != appliedRouteCol) {
            if (loadedStyle != null && isMapboxStyle(wantedStyle)) { loadedStyle = null; setStyleUrl(baseStyle()) }
            return
        }
        for ((k, v) in want) setBase(k, Value.valueOf(v))
        customApplied = want.keys.toSet()
    }
    /** The route colour the map's layers were made with (checked against the one wanted now). */
    private var appliedRouteCol: String? = null

    // ---- "Match my car": the car's interior lighting colour, and how strong ----
    private var carTint = "#8A5AD0"
    private var carTintStr = 40

    fun setCarTint(hex: String, pct: Int) {
        if (hex == carTint && pct == carTintStr) return
        carTint = hex; carTintStr = pct.coerceIn(0, 100)
        if (colours == "car" && !satellite && !slotsOn) style?.let { st -> try { recolourClassic(st) } catch (e: Throwable) { } }
        else if (colours == "car" && !satellite) ThemeLut.lut("car", carTint, carTintStr)?.let { setBase("theme-data", Value.valueOf(it)) }
    }

    // ---- Light and weather (Settings > Map look > Light and weather) ----
    // Mapbox's own light for each time of day, unless a setting here asks for something else; then the app sets its own two lights
    // (one all round, one from a direction). Pitched to Mapbox's own brightness: by night measured from screenshots, by day from
    // Mapbox's published daylight (expect a tuning round). Mapbox's light can't be handed back while the map is showing, so when
    // nothing calls for the app's own any more, the map is loaded again.
    class LightOpts(
        val nightBright: Int = 100, val moon: Boolean = false, val moonStr: Int = 100, val shadows: Boolean = true,
        val sunReal: Boolean = false, val overcast: Boolean = false, val weatherLight: Boolean = false, val dayBright: Int = 100,
    )
    private var lightOpts = LightOpts()
    private var lightsApplied: String? = null
    /** The weather here now (Open-Meteo's code), for Weather light; -1 when not known. */
    private var wxCode = -1
    private val lightHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val sunTick = object : Runnable {
        override fun run() { if (destroyed) return; applyLights(); lightHandler.postDelayed(this, 5 * 60_000L) }
    }

    fun setLightOpts(o: LightOpts) {
        // (the map may only be changed on the main thread)
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { lightHandler.post { setLightOpts(o) }; return }
        if (destroyed) return
        lightOpts = o
        lightHandler.removeCallbacks(sunTick)
        if (o.sunReal) lightHandler.postDelayed(sunTick, 5 * 60_000L)
        applyLights()
    }

    fun setWeatherCode(code: Int?) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { lightHandler.post { setWeatherCode(code) }; return }
        if (destroyed) return
        val c = code ?: -1
        if (c == wxCode) return
        wxCode = c
        applyLights()
    }

    private fun raining() = wxCode in 51..67 || wxCode in 80..82 || wxCode in 95..99
    private fun snowing() = wxCode in 71..77 || wxCode in 85..86

    private fun f3(x: Double) = String.format(java.util.Locale.US, "%.3f", x)
    private fun lightJson(ambCol: String, amb: Double, dirCol: String, dir: Double, az: Double, polar: Double, shadows: Boolean, shadowInt: Double) =
        "[{\"id\":\"hz-amb\",\"type\":\"ambient\",\"properties\":{\"color\":\"$ambCol\",\"intensity\":${f3(amb)}}}," +
            "{\"id\":\"hz-dir\",\"type\":\"directional\",\"properties\":{\"color\":\"$dirCol\",\"intensity\":${f3(dir)}," +
            "\"direction\":[${f3(az)},${f3(polar)}],\"cast-shadows\":$shadows,\"shadow-intensity\":${f3(shadowInt)}}}]"

    /** The app's own light for now, or null for Mapbox's own. */
    private fun wantedLights(): String? {
        if (ownLookMap() && !satellite && !slotsOn) return tomTomLights()
        if (!slotsOn || satellite) return null
        val o = lightOpts
        return when (lightPreset) {
            "night" -> {
                val k = o.nightBright / 100.0
                // the moon in its real place (with "Sun in its real place"): its light and shadows from where it is, as bright as
                // it is full; once it has set, an even light with no shadows (dubrava4ever, #178)
                // With Moonlight on there is always a moon: from where the real one is when it's up, otherwise (set, not risen yet)
                // the low moon in the south-west below, so the switch never looks like it does nothing
                if (o.sunReal) {
                    val m = try { val c = camState().center; Sun.moon(c.latitude(), c.longitude(), System.currentTimeMillis()) } catch (e: Throwable) { null }
                    if (m != null) {
                        val (az, alt, lit) = m
                        if (alt > 2.0) {
                            // (a thin moon still shows with Moonlight on: no weaker than 60% of full)
                            val str = if (o.moon) o.moonStr / 100.0 * (0.6 + 0.4 * lit) else 0.6 * (0.35 + 0.65 * lit)
                            return lightJson("#8C9CE0", 0.085 * k, "#C8D8FF", 0.22 * k * str, az, (90.0 - alt).coerceIn(15.0, 80.0), o.shadows, 0.7)
                        }
                        if (!o.moon) return lightJson("#B4BCE6", 0.12 * k, "#D2DCFF", 0.04 * k, 200.0, 20.0, false, 0.0)
                    }
                }
                if (!o.moon && o.nightBright == 100 && o.shadows) return null
                // the moon: Dusk's low light from one side and long shadows, from a low, pale blue moon in the south-west
                if (o.moon) lightJson("#8C9CE0", 0.085 * k, "#C8D8FF", 0.22 * k * o.moonStr / 100.0, 215.0, 68.0, o.shadows, 0.7)
                // otherwise an even light like Mapbox's night one, brighter or darker
                else lightJson("#B4BCE6", 0.11 * k, "#D2DCFF", 0.06 * k, 200.0, 40.0, o.shadows, 0.6)
            }
            "day" -> {
                val grey = o.overcast || (o.weatherLight && (raining() || snowing()))
                val kd = o.dayBright / 100.0
                if (!grey && !o.sunReal && o.shadows && o.dayBright == 100) return null
                if (grey) {
                    // overcast: soft light from all round, no hard shadows (greyer still when it's raining)
                    val wet = o.weatherLight && (raining() || snowing())
                    lightJson(if (wet) "#DCE0E6" else "#F2F4F7", (if (wet) 0.86 else 0.92) * kd, "#FFFFFF", 0.08 * kd, 180.0, 30.0, false, 0.0)
                } else {
                    var az = 180.0; var polar = 30.0; var sunUp = 1.0
                    if (o.sunReal) try {
                        val c = camState().center
                        val (a, el) = Sun.position(c.latitude(), c.longitude(), System.currentTimeMillis())
                        az = a; polar = (90.0 - el).coerceIn(15.0, 75.0)
                        // after sunset the sun's light and shadows fade out over the last few degrees, instead of staying on all evening (ILDEMONICO, #335)
                        sunUp = (el / 8.0).coerceIn(0.0, 1.0)
                    } catch (e: Throwable) { }
                    lightJson("#FFFFFF", 0.8 * kd, "#FFFFFF", 0.2 * kd * sunUp, az, polar, o.shadows && sunUp > 0.0, 0.3 * sunUp)
                }
            }
            else -> null
        }
    }

    private fun applyLights() {
        val want = wantedLights()
        if (want == null) {
            if (lightsApplied != null) {
                lightsApplied = null
                // (unless the map is already being loaded again, for the Horizon colours)
                if (loadedStyle != null && isMapboxStyle(wantedStyle)) { loadedStyle = null; setStyleUrl(baseStyle()); return }
            }
        } else if (want != lightsApplied) {
            val st = style ?: return
            try { Value.fromJson(want).value?.let { st.setStyleLights(it); lightsApplied = want } } catch (e: Throwable) { }
        }
    }


    /**
     * The Horizon theme at night and dusk: buildings a soft lavender-blue, a step lighter than the ground, rather than the same dark
     * shade as it (walls and roofs still take the map's light and shadow). Day keeps Mapbox's own building colours.
     */
    // Horizon at night (chosen by eye on the head unit): Mapbox's night light, the ground at 60% of the way from a deep blue-grey to
    // near white, and the buildings as far towards white as they go, so they stand out lighter than the ground
    private val hzLight = "night"
    private val hzBright = 60
    private val hzBld = 100

    private fun mix(a: Int, b: Int, t: Double): String {
        fun ch(x: Int, s: Int) = (x shr s) and 0xFF
        fun m(s: Int) = Math.round(ch(a, s) + (ch(b, s) - ch(a, s)) * t).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", m(16), m(8), m(0))
    }
    /** Horizon or Twilight: the two sets of the app's own colours (they differ only in the night tint). */
    private fun hzFamily() = colours == "horizon" || colours == "twilight"
    private fun twilight() = colours == "twilight"
    /** The other colour themes, painted colour by colour on the TomTom and OpenStreetMap maps. */
    private fun classicThemed() = colours in ThemeLut.classicIds
    /** The ground's two ends: Twilight from a deep violet-blue to a pale lavender; Horizon the same brightness in slate blue with a touch of purple. */
    private fun landDark() = if (twilight()) 0x3F3A66 else 0x37475F
    private fun landLight() = if (twilight()) 0xEAE4FF else 0xE4EDFB
    /** The ground: from deep (0%) to pale (100%), before the night light dims it. */
    private fun hzLand(): String = mix(landDark(), landLight(), hzBright / 100.0)
    /** The buildings: the ground's colour taken towards white (Twilight) or a very pale slate blue (Horizon) by the Buildings level. */
    private fun hzBuildings(): String {
        val land = Integer.parseInt(hzLand().substring(1), 16)
        return mix(land, if (twilight()) 0xF7F2FF else 0xEEF4FF, 0.15 + 0.85 * hzBld / 100.0)
    }
    private var buildingsTinted = false
    /** The buildings at night: the Horizon map colours' pale slate, or in the Horizon app theme warm brown, as Mapbox's demo has them. */
    private fun nightBuildings(): String = if (richRoute) "#9C7B63" else hzBuildings()

    private fun horizonNightBuildings(): Boolean = hzFamily() && !satellite && (lightPreset == "night" || lightPreset == "dusk")

    /** Satellite at "night" darkens the photos until there's next to nothing to see, and even dusk left them so dark that with
     *  Night chosen it still looked as if satellite wasn't working (Matattack99, #186): satellite's photos are shown in daylight at
     *  night (the screen's own night dimming still applies). */
    private fun satLight(p: String): String = if (satellite && p == "night") "day"
        else if (p == "night" && hzFamily() && hzLight == "dusk") "dusk" else p

    /** One of Standard's settings (only once a style is showing; they're also written into the style when it loads). */
    private fun setBase(key: String, v: Value) {
        val st = style ?: return
        try { st.setStyleImportConfigProperty(BASE, key, v) } catch (e: Throwable) { }
    }

    /** Standard's settings as they should be now, written into the style before it loads (so night never flashes up as day). */
    private fun baseConfig(): org.json.JSONObject {
        val sat = (wantedStyle ?: "") == Style.STANDARD_SATELLITE
        val c = org.json.JSONObject()
        c.put("lightPreset", if (sat && lightPreset == "night") "day" else if (!sat && lightPreset == "night" && hzFamily() && hzLight == "dusk") "dusk" else lightPreset)
        // shop and place labels rest on the light map and (on the full map) while you're on the move: placing them is the costly part
        c.put("showPointOfInterestLabels", !lite && !poiMoving)
        c.put("showTransitLabels", !lite)
        if (mapFont.isNotEmpty()) c.put("font", mapFont)
        if (!sat) c.put("show3dObjects", buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail))
        // (colour themes are only for the drawn map: Standard Satellite has none, so nothing is sent for it)
        if (!sat) when (colours) {
            "faded" -> c.put("theme", "faded")
            "grey" -> c.put("theme", "monochrome")
            // Mapbox's own colours with a gentle purple-blue hint (mostly at night), from a colour look-up table
            "horizon" -> if (!sat) { c.put("theme", "custom"); c.put("theme-data", HorizonLut.BASE64) }
            // the same with the original deeper purple-blue night
            "twilight" -> if (!sat) { c.put("theme", "custom"); c.put("theme-data", TwilightLut.BASE64) }
            // the other themes (Ember, Mono Night, Forest...): tables made on the device
            else -> if (colours in ThemeLut.ids) ThemeLut.lut(colours, carTint, carTintStr)?.let { c.put("theme", "custom"); c.put("theme-data", it) }
        }
        buildingsTinted = !sat && horizonNightBuildings()
        if (buildingsTinted) { c.put("colorBuildings", nightBuildings()); c.put("colorLand", hzLand()) }
        return c
    }

    /**
     * The style as JSON: Mapbox Standard (or Standard Satellite) imported as "basemap" with its settings, and nothing else; the
     * app's own sources and layers are added once it has loaded.
     */
    private fun wrapperJson(url: String): String {
        val imp = org.json.JSONObject().put("id", BASE).put("url", url).put("config", baseConfig())
        return org.json.JSONObject()
            .put("version", 8)
            .put("imports", org.json.JSONArray().put(imp))
            .put("sources", org.json.JSONObject())
            .put("layers", org.json.JSONArray())
            .toString()
    }

    private var styleToken = 0

    /** A map style has finished loading and is on screen. */
    val styleShown: Boolean get() = style != null

    private fun loadStyle(url: String) {
        // no real token yet: Mapbox's own maps can't load, but OpenStreetMap's and TomTom's (which come from elsewhere) can, so the
        // map is never left blank
        if (MapboxOptions.accessToken == NO_TOKEN && isMapboxStyle(url)) return
        loadedStyle = url
        style = null
        val token = ++styleToken
        // Standard (and Standard Satellite) come wrapped with their settings; Mapbox's classic 2D styles load as they are
        val standard = url == Style.STANDARD || url == Style.STANDARD_SATELLITE
        slotsOn = standard
        lightsAdjustable = standard
        try {
            mbMap.loadStyle(if (standard) wrapperJson(url) else url) { st ->
                if (token != styleToken) return@loadStyle
                style = st
                if (url.contains("/assets/styles/")) { ttFieldOrig.clear(); ttFillOrig.clear(); tomTomLabels(st, L.locale) }
                try { install(st) } catch (e: Throwable) { android.util.Log.w("MapBinding", "install failed", e) }
                onStyleLoaded?.invoke()
            }
        } catch (e: Throwable) { onError?.invoke(e.message ?: "Map failed to load") }
    }

    /** Adds a picture to the map at the size MapLibre gave it (its pixels at the bitmap's own density). */
    /** How wide each picture shows on the map at size 1 (map units), whatever pixels it was drawn with. */
    private val imgW = HashMap<String, Float>()

    private fun addImg(st: Style, id: String, b: Bitmap) {
        try {
            val scale = (if (b.density > 0) b.density else android.util.DisplayMetrics.DENSITY_DEFAULT) / android.util.DisplayMetrics.DENSITY_DEFAULT.toFloat()
            imgW[id] = b.width / scale.coerceAtLeast(0.1f)
            st.addStyleImage(id, scale, b.toMapboxImage(), false, emptyList(), emptyList(), null)
            // (kept for the second map, which is given the same pictures)
            mirImgs[id] = b; mirror?.image(id, b)
        } catch (e: Throwable) { }
    }

    // ---- small helpers for the map's expressions ----
    private fun lit(v: Number): Expression = Expression.literal(v.toDouble())
    private fun col(hex: String): Expression = Expression.color(android.graphics.Color.parseColor(hex))
    /** A value that changes with the zoom: [base] 1.0 = linear, otherwise exponential; pairs of (zoom, value). */
    private fun zoomed(base: Double, vararg zv: Pair<Number, Number>): Expression {
        val args = ArrayList<Expression>()
        args += if (base == 1.0) Expression.linear() else Expression.exponential(base)
        args += Expression.zoom()
        for ((z, v) in zv) { args += lit(z); args += lit(v) }
        return Expression.interpolate(*args.toTypedArray())
    }
    private fun zoomedExpr(base: Double, vararg zv: Pair<Number, Expression>): Expression {
        val args = ArrayList<Expression>()
        args += if (base == 1.0) Expression.linear() else Expression.exponential(base)
        args += Expression.zoom()
        for ((z, v) in zv) { args += lit(z); args += v }
        return Expression.interpolate(*args.toTypedArray())
    }
    /** Adds a layer; one that fails is skipped (and logged) instead of stopping the rest of the map's layers being added. */
    private fun addL(st: Style, l: Layer, below: String? = null) {
        try { if (below != null && st.styleLayerExists(below)) st.addLayerBelow(l, below) else st.addLayer(l) }
        catch (e: Throwable) { android.util.Log.w("MapBinding", "layer ${l.layerId}: ${e.message}") }
    }
    private fun addS(st: Style, s: com.mapbox.maps.extension.style.StyleContract.StyleSourceExtension) {
        try { st.addSource(s) } catch (e: Throwable) { android.util.Log.w("MapBinding", "source: ${e.message}") }
    }
    private fun vis(on: Boolean) = if (on) Visibility.VISIBLE else Visibility.NONE
    private fun layer(id: String): Layer? = try { style?.getLayer(id) } catch (e: Throwable) { null }

    // ---- asking the map what's on screen (asynchronous, with a time limit) ----
    private val pendingQueries = ArrayList<Cancelable>()

    /**
     * Asks which features of [layers] are drawn inside [box] (screen pixels). [done] runs on the main thread with the features, or
     * with null when the map didn't answer within [timeoutMs] (it's then cancelled), so callers can always clear their busy flags.
     */
    private fun query(box: RectF, layers: List<String>, timeoutMs: Long = 3000L, done: (List<Feature>?) -> Unit) {
        var finished = false
        fun finish(r: List<Feature>?) { if (finished) return; finished = true; try { done(r) } catch (e: Throwable) { } }
        // (the second map draws the same layers: it answers, when it can)
        camMap?.let { m ->
            val json = try { m.query(box.left, box.top, box.right, box.bottom, layers) } catch (e: Throwable) { null }
            if (json != null) {
                val list = try { FeatureCollection.fromJson(json).features() ?: emptyList() } catch (e: Throwable) { emptyList<Feature>() }
                main0.post { finish(list) }
                return
            }
        }
        val c = try {
            mbMap.queryRenderedFeatures(
                RenderedQueryGeometry(ScreenBox(ScreenCoordinate(box.left.toDouble(), box.top.toDouble()), ScreenCoordinate(box.right.toDouble(), box.bottom.toDouble()))),
                RenderedQueryOptions(layers, null),
            ) { res ->
                val list = try { res.value?.map { it.queriedFeature.feature } } catch (e: Throwable) { null }
                main0.post { finish(list ?: emptyList()) }
            }
        } catch (e: Throwable) { finish(null); return }
        pendingQueries += c
        main0.postDelayed({
            pendingQueries.remove(c)
            if (!finished) { try { c.cancel() } catch (e: Throwable) { }; finish(null) }
        }, timeoutMs)
    }

    // ---- your favourites as stars on the map (Settings > On the map > Favourites on the map; Xundey, #249) ----
    @Volatile private var favs: List<Pair<LL, String>> = emptyList()
    @Volatile private var favsSmall = false
    private val favImgs = HashSet<String>()
    /** A star tapped: which one, by its place in the list given to [setFavourites]. */
    var onFavTap: ((Int) -> Unit)? = null

    /**
     * Shows [list] (each place and its name) as stars, with the name under each; [small] (while navigating) shows smaller stars
     * with no names, so they don't crowd the route. An empty list hides them. Only sent again when something changed.
     */
    /**
     * Your saved places on the map: [list] is each place, its name and its kind ("home", "work" or "fav", a star), [scale] the
     * size set in Settings › On the map › Saved places icons (1 = normal). Smaller and without names while navigating ([small]).
     */
    fun setFavourites(list: List<Pair<LL, String>>, small: Boolean, kinds: List<String> = emptyList(), scale: Float = 1f) {
        if (list == favs && small == favsSmall && kinds == favKinds && scale == favScale) return
        favs = list; favsSmall = small; favKinds = kinds; favScale = scale
        main0.post { pushFavs() }
    }
    private var favKinds: List<String> = emptyList()
    private var favScale = 1f

    private fun pushFavs() {
        val st = style ?: return
        try {
            val fs = ArrayList<Feature>()
            for ((i, f) in favs.withIndex()) {
                val (pos, name) = f
                val kind = favKinds.getOrNull(i) ?: "fav"
                val id = "dl-fav-" + kind + "-" + (if (favsSmall) "s" else name.hashCode().toString()) + "-" + (if (nightStyle) "n" else "d") + "-" + Math.round(favScale * 100)
                if (favImgs.add(id)) addImg(st, id, favBitmap(if (favsSmall) "" else name, kind))
                // (zoomed out: the same icon with no name, one picture per kind, shared by every place of that kind)
                val far = "dl-fav-" + kind + "-s-" + (if (nightStyle) "n" else "d") + "-" + Math.round(favScale * 100)
                if (favImgs.add(far)) addImg(st, far, favBitmap("", kind))
                val rank = when (kind) { "home" -> 0; "work" -> 1; else -> 2 }
                fs += Feature.fromGeometry(Point.fromLngLat(pos.lon, pos.lat)).also {
                    it.addStringProperty("img", id); it.addStringProperty("far", far); it.addNumberProperty("i", i); it.addNumberProperty("rank", rank)
                }
            }
            srcM("dl-favs")?.featureCollection(FeatureCollection.fromFeatures(fs))
        } catch (e: Throwable) { }
    }

    /** A yellow star in a white-edged circle, with [name] in a small tag under it (none when blank). The star is the middle. */
    private fun favBitmap(name: String, kind: String = "fav"): Bitmap {
        val dm = mapView.resources.displayMetrics
        // (Settings › On the map › Saved places icons: everything in the picture grows or shrinks together)
        val d = dm.density * favScale.coerceIn(0.5f, 2.5f)
        val r = (if (name.isEmpty()) 9f else 12f) * d
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD; color = 0xFF3B2A00.toInt() }
        val label = if (name.length > 22) name.take(21) + "…" else name
        val tw = if (label.isEmpty()) 0f else text.measureText(label)
        val tagH = if (label.isEmpty()) 0f else 18f * d
        val w = maxOf(2 * r + 6 * d, tw + 14 * d)
        val half = r + 3 * d + (if (label.isEmpty()) 0f else 3 * d + tagH)
        val b = Bitmap.createBitmap(w.toInt() + 2, (half * 2).toInt() + 2, Bitmap.Config.ARGB_8888)
        b.density = dm.densityDpi
        val cv = Canvas(b)
        val cx = b.width / 2f; val cy = b.height / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0x55000000; cv.drawCircle(cx, cy + 1.5f * d, r + 1.5f * d, paint)
        paint.color = 0xFFFFFFFF.toInt(); cv.drawCircle(cx, cy, r + 1.5f * d, paint)
        // Home and Work: a house on blue and a briefcase on amber, like their tiles under the search bar, with a white name tag
        if (kind == "home" || kind == "work") {
            val home = kind == "home"
            paint.color = if (home) 0xFF3D7BF0.toInt() else 0xFFE39B1B.toInt(); cv.drawCircle(cx, cy, r, paint)
            paint.color = 0xFFFFFFFF.toInt()
            val k = r * 0.5f
            if (home) {
                cv.drawPath(Path().apply { moveTo(cx, cy - k * 1.05f); lineTo(cx + k * 1.05f, cy - k * 0.05f); lineTo(cx - k * 1.05f, cy - k * 0.05f); close() }, paint)
                cv.drawRect(cx - k * 0.72f, cy - k * 0.1f, cx + k * 0.72f, cy + k * 0.85f, paint)
                paint.color = if (home) 0xFF3D7BF0.toInt() else 0xFFE39B1B.toInt()
                cv.drawRect(cx - k * 0.2f, cy + k * 0.25f, cx + k * 0.2f, cy + k * 0.85f, paint)
            } else {
                cv.drawRoundRect(RectF(cx - k * 0.95f, cy - k * 0.45f, cx + k * 0.95f, cy + k * 0.8f), k * 0.18f, k * 0.18f, paint)
                val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = k * 0.2f }
                cv.drawRoundRect(RectF(cx - k * 0.4f, cy - k * 0.85f, cx + k * 0.4f, cy - k * 0.35f), k * 0.12f, k * 0.12f, hp)
            }
            if (label.isNotEmpty()) {
                val top = cy + r + 3 * d
                val rect = RectF(cx - tw / 2 - 7 * d, top, cx + tw / 2 + 7 * d, top + tagH)
                paint.color = 0xF2FFFFFF.toInt(); cv.drawRoundRect(rect, 6 * d, 6 * d, paint)
                text.color = if (home) 0xFF0B2A63.toInt() else 0xFF5A3A00.toInt()
                cv.drawText(label, cx - tw / 2, top + tagH / 2 - (text.ascent() + text.descent()) / 2, text)
            }
            return b
        }
        paint.color = 0xFFFFC83D.toInt(); cv.drawCircle(cx, cy, r, paint)
        // the five-pointed star
        val star = Path()
        val ro = r * 0.62f; val ri = ro * 0.45f
        for (k in 0 until 10) {
            val a = Math.toRadians(-90.0 + k * 36.0)
            val rr = if (k % 2 == 0) ro else ri
            val x = cx + (rr * Math.cos(a)).toFloat(); val y = cy + (rr * Math.sin(a)).toFloat()
            if (k == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        paint.color = 0xFF6B4A00.toInt(); cv.drawPath(star, paint)
        if (label.isNotEmpty()) {
            val top = cy + r + 3 * d
            val rect = RectF(cx - tw / 2 - 7 * d, top, cx + tw / 2 + 7 * d, top + tagH)
            paint.color = 0xF2FFFFFF.toInt(); cv.drawRoundRect(rect, 6 * d, 6 * d, paint)
            cv.drawText(label, cx - tw / 2, top + tagH / 2 - (text.ascent() + text.descent()) / 2, text)
        }
        return b
    }

    private fun favAt(sp: android.graphics.PointF): Int? {
        val list = favs
        if (list.isEmpty()) return null
        // (they show from zoom 5: small and without names up to zoom 10)
        if ((try { camState().zoom } catch (e: Throwable) { 15.0 }) < 5.0) return null
        val reach = 26f * mapView.resources.displayMetrics.density * favScale.coerceIn(0.8f, 2.5f)
        var best: Int? = null
        var bd = reach * reach
        for ((i, f) in list.withIndex()) {
            val px = try { pxFor(Point.fromLngLat(f.first.lon, f.first.lat)) } catch (e: Throwable) { continue }
            val dx = px.x.toFloat() - sp.x; val dy = px.y.toFloat() - sp.y
            val dd = dx * dx + dy * dy
            if (dd < bd) { bd = dd; best = i }
        }
        return best
    }

    /** Google-style destination pin: red teardrop with a white centre. */
    /** Where you parked, shown on the map ("Your car"), or null for none. */
    @Volatile private var parkedAt: LL? = null
    fun setParked(p: LL?) {
        if (p == parkedAt || (p != null && parkedAt != null && Geo.dist(p, parkedAt!!) < 1.0)) return
        parkedAt = p
        main0.post {
            try { srcM("dl-parked")?.featureCollection(FeatureCollection.fromFeatures(p?.let { listOf(Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat))) } ?: emptyList())) } catch (e: Throwable) { }
        }
    }

    // ---- the lane sign: an overhead sign standing at the junction, like a motorway gantry, with the lanes to use lit up ----
    @Volatile private var signAt: LL? = null
    @Volatile private var signBmp: Bitmap? = null
    private var signKey = ""

    /**
     * Shows the lane sign standing on the road at [at] (null hides it). [lanes] is each lane, left to right: its arrows (each
     * with whether it's the way to go) and whether it's a lane to use. It stays upright and faces you as the map tilts.
     */
    fun setLaneSign(at: LL?, lanes: List<Pair<List<Pair<String, Boolean>>, Boolean>>) {
        val key = if (at == null) "" else "${at.lat},${at.lon}|" + lanes.joinToString(";") { (d, on) -> d.joinToString(",") { "${it.first}${if (it.second) 1 else 0}" } + (if (on) "*" else "") }
        if (key == signKey) return
        signKey = key
        main0.post {
            if (style == null) {
                // (no style yet on this map: the sign is still made for the second map, if one is showing)
                if (mirror != null) try {
                    if (at != null && lanes.isNotEmpty()) { val b = laneSignBitmap(lanes); signBmp = b; signAt = at; mirror?.laneSign(at, b) }
                    else { signAt = null; mirror?.laneSign(null, null) }
                } catch (e: Throwable) { }
                return@post
            }
            val st = style ?: return@post
            try {
                if (at != null && lanes.isNotEmpty()) {
                    val b = laneSignBitmap(lanes)
                    signBmp = b; signAt = at
                    mirror?.laneSign(at, b)
                    addImg(st, "dl-lanesign", b)
                    srcM("dl-lanesign")?.featureCollection(FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(at.lon, at.lat)))))
                } else {
                    signAt = null
                    mirror?.laneSign(null, null)
                    srcM("dl-lanesign")?.featureCollection(FeatureCollection.fromFeatures(emptyList()))
                }
            } catch (e: Throwable) { }
        }
    }

    /** The sign itself: a panel with a white edge, one cell per lane (the ones to use lit), on two posts. */
    private fun laneSignBitmap(lanes: List<Pair<List<Pair<String, Boolean>>, Boolean>>): Bitmap {
        val cw = 64; val ch = 80; val pad = 10; val gap = 4; val post = 44
        val w = pad * 2 + cw * lanes.size + gap * (lanes.size - 1)
        val ph = ch + pad * 2
        val bmp = Bitmap.createBitmap(w, ph + post, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // posts
        p.color = 0xFF8A949C.toInt()
        c.drawRect(pad + 6f, ph - 4f, pad + 14f, (ph + post).toFloat(), p)
        c.drawRect(w - pad - 14f, ph - 4f, w - pad - 6f, (ph + post).toFloat(), p)
        // panel: dark teal (the turn card's colour) with a white edge
        val panel = android.graphics.RectF(1.5f, 1.5f, w - 1.5f, ph - 1.5f)
        p.color = 0xFF1F5E52.toInt(); c.drawRoundRect(panel, 14f, 14f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(panel, 14f, 14f, p)
        p.style = Paint.Style.FILL
        for ((i, lane) in lanes.withIndex()) {
            val x = pad + i * (cw + gap)
            val cell = android.graphics.RectF(x.toFloat(), pad.toFloat(), (x + cw).toFloat(), (pad + ch).toFloat())
            p.color = if (lane.second) 0xFF3FB596.toInt() else 0xFF173F37.toInt()
            c.drawRoundRect(cell, 9f, 9f, p)
            for ((d, hit) in lane.first.sortedBy { it.second }) c.drawBitmap(laneBitmap(d, hit && lane.second), x.toFloat(), pad.toFloat(), null)
        }
        return bmp
    }

    /** Where you parked: a pin like the report ones, with a car. */
    private fun parkedBitmap(): Bitmap = ReportArt.pin(ReportArt.PARKED, 128)

    /** The destination's pin, with a chequered flag; [plain]: the spot you tapped or held on the map, with a dot. */
    private fun pinBitmap(plain: Boolean = false): Bitmap = ReportArt.pin(if (plain) ReportArt.SPOT else ReportArt.FINISH, 116)

    private var locatorCache: Pair<String, Bitmap>? = null

    /** The same locator picture the map uses (for the current map colours), for drawing it small elsewhere. Points up. */
    fun locatorBitmap(): Bitmap {
        val key = theme + (if (richRoute) "-h" else "") + (if (newArrowLook()) (if (nightStyle) "-N" else "-D") + (arrowOwnColour() ?: 0) else "")
        locatorCache?.let { if (it.first == key) return it.second }
        val b = flatArrowBitmap(theme == "immersive")
        locatorCache = key to b
        return b
    }

    /**
     * The new arrow look: the blue arrow with a white outline by day, the pale one with a dark outline at night (and a ring that
     * shows up a little more at night). Used by the flat arrow, the 3D arrow and its picture; a colour picked for the arrow
     * replaces the blue / pale middle (the outline and ring stay). The car and your own picture are left as they were.
     */
    private fun newArrowLook(): Boolean = locatorStyle == "flat" || locatorStyle == "arrow"

    /** The colour picked for the arrow (it replaces the blue or the pale middle), or null while the automatic day / night colours are wanted. */
    private fun arrowOwnColour(): Int? =
        if (locatorColor.equals("#F2F2F6", true)) null else try { android.graphics.Color.parseColor(locatorColor) } catch (e: Exception) { null }

    /** The flat arrow's picture: the new look, or the old one when you've picked your own colour. */
    private fun flatArrowBitmap(im: Boolean): Bitmap =
        if (newArrowLook()) arrowBitmapNew(if (im) 384 else 128, nightStyle, arrowOwnColour())
        else if (richRoute) arrowBitmapHorizon() else if (im) arrowBitmapImmersive() else arrowBitmap()

    /** Your arrow, car or picture seen from straight above, pointing up, for the driver's display's flat map. Slow for a car: not on the main thread. */
    fun fromAbove(night: Boolean): Bitmap {
        val style = locatorStyle; val col = locatorColor
        if (style == "car" && !(modelWanted && singleFileModel)) {
            // (only the middle: the picture has room round it for the car to turn)
            val full = carSprite(col, 0.0, 0.0)
            return Bitmap.createBitmap(full, 30, 30, full.width - 60, full.height - 60)
        }
        if (style == "custom") {
            val o = col.split('|')
            customImage(o.getOrNull(0) ?: "", o.getOrNull(3) != "0")?.let { val full = renderCustom(it, 0.0, 0.0, true, o.getOrNull(2) == "1"); return Bitmap.createBitmap(full, 40, 40, 220, 220) }
        }
        return arrowBitmapNew(256, night, if (style == "flat" || style == "arrow") arrowOwnColour() else null)
    }
    /** What [fromAbove] would draw: the same key, the same picture. */
    fun fromAboveKey(night: Boolean): String = "$locatorStyle|$locatorColor|$carModel|$modelShape|$modelWanted|$night"

    /** The new locator in one picture (ring, soft shadow, outline and the coloured middle), [n] pixels square. Points up. */
    private fun arrowBitmapNew(n: Int, night: Boolean, own: Int? = null): Bitmap {
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = n / 1024f; val m = n / 2f
        // the ring: blue with a brighter edge, by day and by night (the night one is the old ring's colours, a little firmer)
        // a soft glow just outside the ring (drawn once into the picture, so it costs nothing while driving)
        c.drawCircle(m, m, 450f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 26f * s
            color = if (night) 0x8C8FD4F0.toInt() else 0x737BA6E8; maskFilter = android.graphics.BlurMaskFilter(maxOf(1f, 22f * s), android.graphics.BlurMaskFilter.Blur.NORMAL) })
        c.drawCircle(m, m, LocatorShape.RING * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0xBF2F78AE.toInt() else 0xB2B0C6EA.toInt() })
        c.drawCircle(m, m, 448f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 20f * s; color = if (night) 0xF29ED0E2.toInt() else 0xE67497D6.toInt() })
        fun poly(a: IntArray): Path = Path().apply {
            var i = 0
            while (i + 1 < a.size) { if (i == 0) moveTo(m + a[i] * s, m + a[i + 1] * s) else lineTo(m + a[i] * s, m + a[i + 1] * s); i += 2 }
            close()
        }
        val outer = poly(LocatorShape.OUTER); val fill = poly(LocatorShape.FILL)
        c.drawPath(Path(outer).apply { offset(0f, 22f * s) }, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (night) 0x55000000 else 0x470B1533; maskFilter = android.graphics.BlurMaskFilter(maxOf(1f, 14f * s), android.graphics.BlurMaskFilter.Blur.NORMAL) })
        // and a faint light glow round the arrow, so it reads a little brighter
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (night) 0x66D8E8FF else 0x59FFFFFF; maskFilter = android.graphics.BlurMaskFilter(maxOf(1f, 18f * s), android.graphics.BlurMaskFilter.Blur.OUTER) })
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0xFF3A4C73.toInt() else 0xFFFFFFFF.toInt() })
        var y0 = Int.MAX_VALUE; var y1 = Int.MIN_VALUE
        var i = 1
        while (i < LocatorShape.FILL.size) { y0 = minOf(y0, LocatorShape.FILL[i]); y1 = maxOf(y1, LocatorShape.FILL[i]); i += 2 }
        c.drawPath(fill, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, m + y0 * s, 0f, m + y1 * s,
                own ?: (if (night) 0xFFF6F9FF.toInt() else 0xFF7FAAEC.toInt()),
                own?.let { shade(String.format("#%06X", it and 0xFFFFFF), 0.85f) } ?: (if (night) 0xFFD9E5FA.toInt() else 0xFF5479E6.toInt()), android.graphics.Shader.TileMode.CLAMP)
        })
        return bmp
    }

    /** Google Maps locator: a chunky white chevron with a visible edge, lying flat on the map. Points up; the badge is rotated by heading. */
    /**
     * The Horizon theme's locator, as Mapbox's navigation demo draws it: a big blue arrowhead with a thick white edge and a soft
     * shadow, laid flat on the map. The same size as [arrowBitmapImmersive], so it sits in the same place. Points up.
     */
    private fun arrowBitmapHorizon(): Bitmap {
        val n = 384
        val cx = 192f; val cy = 192f
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val head = Path().apply {
            moveTo(cx, cy - 128f)
            lineTo(cx + 104f, cy + 92f)
            quadTo(cx, cy + 46f, cx - 104f, cy + 92f)
            close()
        }
        val round = android.graphics.CornerPathEffect(22f)
        c.drawPath(Path(head).apply { offset(0f, 18f) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x70000000; pathEffect = round; maskFilter = android.graphics.BlurMaskFilter(16f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
        c.drawPath(head, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 30f; strokeJoin = Paint.Join.ROUND; pathEffect = round })
        c.drawPath(head, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            pathEffect = round
            shader = android.graphics.LinearGradient(0f, cy - 128f, 0f, cy + 92f, 0xFF5A9BFF.toInt(), 0xFF2A62F0.toInt(), android.graphics.Shader.TileMode.CLAMP)
        })
        return bmp
    }

    private fun arrowBitmapImmersive(): Bitmap {
        // the whole locator in one picture (translucent ring plus a soft 3D slab arrow), laid flat on the map, so the ring and the arrow always keep the
        // same proportions and squash together as the view tilts. Drawn 4x larger than it is shown (the layer's icon size scales it back down).
        val n = 384
        val cx = 192f; val cy = 192f
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val ringR = 160f
        c.drawCircle(cx, cy, ringR - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB02F78AE.toInt() })
        c.drawCircle(cx, cy, ringR - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 7f; color = 0xB39ED0E2.toInt() })
        val top = Path().apply {
            moveTo(cx, cy - 125f)
            lineTo(cx + 91f, cy + 33f)
            lineTo(cx, cy + 11f)
            lineTo(cx - 91f, cy + 33f)
            close()
        }
        val round = android.graphics.CornerPathEffect(26f)
        val h = 34
        c.drawPath(Path(top).apply { offset(0f, h + 22f) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66102040; pathEffect = round; maskFilter = android.graphics.BlurMaskFilter(18f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
        // the slab's wall: lighter at the top edge, darker towards the ground, so it reads as a solid block
        for (d in h downTo 1) {
            val t = d / h.toFloat()
            val col = android.graphics.Color.rgb((0xA4 - 0x3A * t).toInt(), (0xA5 - 0x3A * t).toInt(), (0xC8 - 0x38 * t).toInt())
            c.drawPath(Path(top).apply { offset(0f, d.toFloat()) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; pathEffect = round })
        }
        c.drawPath(top, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            pathEffect = round
            shader = android.graphics.LinearGradient(0f, cy - 125f, 0f, cy + 33f, 0xFFF2F2F6.toInt(), 0xFFC4C5D0.toInt(), android.graphics.Shader.TileMode.CLAMP)
        })
        // a thin bright edge round the top face
        c.drawPath(top, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = 0x99FFFFFF.toInt(); pathEffect = round })
        return bmp
    }







    /** [nightStyle] for the screens that draw [locatorBitmap] small: they redraw it when the map turns to its night or day look. */
    var locatorNight by androidx.compose.runtime.mutableStateOf(true)
        private set

    /**
     * Set by the engine: true when the night look is showing. Standard's light changes by itself (see setLightPreset); the app's
     * own layers have day and night colours (and lamps only at night), so they're put back with the new colours.
     */
    var nightStyle = true
        set(v) {
            if (field == v) return
            field = v; locatorNight = v
            main0.post { reinstall() }
        }

    /**
     * Set by the engine: true when the night look has been picked (Always night) but the sun is actually up. The map stays dark,
     * but the street lamps aren't lit and the headlight beam is off, as they would be outside (bijindas, #225).
     */
    var daylightOutside = false
        set(v) {
            if (field == v) return
            field = v
            // (the lamps' lit pools are only added at night, so they're put back as on a day / night switch: twice a day at most)
            main0.post { reinstall(); try { placeBeam() } catch (e: Throwable) { } }
        }

    /** Night as far as the lights go: dark, and really after dark. */
    private val litNight get() = nightStyle && !daylightOutside


    // ---- extra 3D features (Settings > Map), see MapExtras.kt ----
    private var facadesOn = true
    private var landmarksOn = true
    private var pathsOn = true
    private var terrainOn = false
    private var tapSelectOn = true
    private var furnitureOn = true
    private var clearOn = true
    private var weatherCode: Int? = null
    /** The map is drawing the rain or snow itself (so the screen overlay only adds fog). */
    @Volatile var drawsWeather = false
    /** Which way the route runs at each traffic light (for turning its 3D model to face you). */
    private val signalHeading = HashMap<LL, Double>()
    @Volatile private var signalModels: FeatureCollection = FeatureCollection.fromFeatures(ArrayList<Feature>())
    /** The traffic lights shown on the route (the first one at each junction). */
    @Volatile private var signalKept: List<LL> = emptyList()
    /** Told the traffic lights on the route each time they change (the engine zooms in as you come up to one). */
    var onRouteSignals: ((List<LL>) -> Unit)? = null
    /** A place on Mapbox's map you tapped (its name and spot): holding on it then routes there by name. */
    var onPoiTap: ((String, LL, String) -> Unit)? = null

    /**
     * Mapbox's HD roads (lane markings, turn arrows, 3D overpasses). Where Mapbox thinks it has them it hides its ordinary roads,
     * and in some countries that left only the main roads on the map, with every street gone (GitHub #78, Reddit, Bulgaria and
     * Croatia): so it's a setting, on by itself only in the UK, where it's known to work.
     */
    private var hdRoadsOn = true
    fun setHdRoads(on: Boolean) {
        if (on == hdRoadsOn) return
        hdRoadsOn = on
        main0.post { if (!satellite) setBase("showHdRoads", Value.valueOf(hdRoadsOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail))) }
    }

    fun setExtras(facades: Boolean, landmarks: Boolean, paths: Boolean, terrain: Boolean, tapSelect: Boolean, furniture: Boolean, clear: Boolean) {
        val rebuild = terrain != terrainOn || furniture != furnitureOn || clear != clearOn
        val oldLandmarks = landmarksOn
        facadesOn = facades; landmarksOn = landmarks; pathsOn = paths; terrainOn = terrain; furnitureOn = furniture; clearOn = clear
        if (landmarks != oldLandmarks) sceneryChanged()
        if (tapSelect != tapSelectOn) { tapSelectOn = tapSelect; if (!tapSelect) clearSelection() }
        main0.post {
            setBase("show3dFacades", Value.valueOf(facadesOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("show3dLandmarks", Value.valueOf(landmarksOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("showPedestrianRoads", Value.valueOf(pathsOn))
            if (rebuild && style != null) reinstall()
            if (rebuild) pushAllFurn()
        }
    }

    private var skyCode: Int? = null
    /** The weather for the haze towards the horizon (Settings > Fog and sky); null leaves Mapbox's own sky. */
    fun setSky(code: Int?) {
        if (code == skyCode && style != null) return
        skyCode = code
        main0.post { style?.let { Sky.atmosphere(it, skyCode, nightStyle, daylightOutside) } }
    }

    /** The weather where you are now (Open-Meteo code), for rain or snow on the map; null for none. */
    fun setWeather(code: Int?) {
        if (code == weatherCode && style != null) return
        weatherCode = code
        main0.post { style?.let { drawsWeather = Sky.weather(it, if (noEffects) null else weatherCode) }; mirror?.weather(if (noEffects) null else weatherCode) }
    }

    /** No falling rain or snow on the map (Android Auto's cool running: the phone is hot). */
    @Volatile private var noEffects = false
    fun setNoEffects(on: Boolean) {
        if (on == noEffects) return
        noEffects = on
        main0.post { style?.let { drawsWeather = Sky.weather(it, if (noEffects) null else weatherCode) }; mirror?.weather(if (noEffects) null else weatherCode) }
    }

    /** Puts the extras on a freshly loaded (or rebuilt) map. */
    private fun installExtras(st: Style) {
        // hills and valleys (not on the classic 2D map)
        Sky.terrain(st, terrainOn && mapDetail != "lightest")
        drawsWeather = Sky.weather(st, if (noEffects) null else weatherCode)
        Sky.atmosphere(st, skyCode, nightStyle, daylightOutside)
        if (furnitureOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail)) {
            Furniture.addModels(st)
            addS(st, GeoJsonSource.Builder("dl-signals-m").featureCollection(keep("dl-signals-m", signalModels)).build())
            // sized by the zoom so they stay easy to see (see Furniture.SIGNAL_SIZE)
            addL(st, Furniture.layer("dl-sig-model", "dl-signals-m", Furniture.SIGNAL, 0.35, 14.0, sigSize()).inSlot(TOP))
            addL(st, Furniture.layer("dl-sig-lens", "dl-signals-m", Furniture.SIGNAL_LENS, 1.0, 14.0, sigSize()).inSlot(TOP))
            // the traffic lights round you that aren't on a route (or when there's no route): from the offline pack's list
            addS(st, GeoJsonSource.Builder("dl-signals-near").featureCollection(empty()).build())
            addL(st, Furniture.layer("dl-sign-model", "dl-signals-near", Furniture.SIGNAL, 0.35, 14.0, sigSize()).inSlot(TOP))
            addL(st, Furniture.layer("dl-sign-lens", "dl-signals-near", Furniture.SIGNAL_LENS, 1.0, 14.0, sigSize()).inSlot(TOP))
            main0.postDelayed({ refreshLamps(true) }, 400L)
            // (the flat traffic light badges on your route stay at every zoom)
            furnZoom = -1.0
            applyNearLook()
            addS(st, GeoJsonSource.Builder("dl-cams-m").featureCollection(empty()).build())
            addL(st, Furniture.layer("dl-cam-model", "dl-cams-m", Furniture.CAMERA, 0.5, 14.0, sigSize()).inSlot(TOP))
            // the average speed check cameras at each end of a zone on your route
            addS(st, GeoJsonSource.Builder("dl-avg-cams").featureCollection(keep("dl-avg-cams", FeatureCollection.fromFeatures(avgCamFeats()))).build())
            addL(st, Furniture.layer("dl-avgcam-model", "dl-avg-cams", Furniture.CAMERA, 0.5, 13.0, sigSize()).inSlot(TOP))
            // (the flat traffic light and camera badges stay on at every zoom: the 3D models are extra detail when you're close in)
        }
        // clear view: Mapbox's 3D trees and landmarks kept out of the way round your arrow and just ahead (Full 3D only)
        if (clearOn && slotsOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail) && !satellite) {
            addS(st, ClearView.source())
            addL(st, ClearView.layer())
            clearAt = null; updateClear(true)
        }
    }

    /** Settings > Map > Traffic light size (1 = 100%): the flat badge and the 3D light on the map. */
    private var lightScale = 1.0
    // on the car screen the traffic lights and the faster-route cards are drawn about 30% larger: they were too small to read (GitHub #517)
    private val carBoost: Double get() = if (onCar) 1.3 else 1.0
    // (and the other routes' cards and the limit signs on the route half as big again: still hard to read on a wide car screen, joebGer19 #745)
    // (a tall car screen is narrow: at the full size one card took nearly half its width)
    private val cardBoost: Double get() = if (!onCar) 1.0 else if (carTall) 1.35 else 1.95
    private val carTall: Boolean by lazy { try { val dm = ctx.resources.displayMetrics; dm.heightPixels > dm.widthPixels } catch (e: Throwable) { false } }
    /** The car screen's cards as parts of the screen (left, top, right, bottom): the turn card and what is along the bottom. */
    val covers = Array(7) { FloatArray(4) }
    private val limBoost: Double get() = if (onCar) minOf(limScale * 1.5, maxOf(limScale, 2.5)) else limScale
    /** How much bigger the 3D traffic lights are drawn than the rest of the street furniture (a little over it at 100%: they were easy to miss). */
    private val lightK: Double get() = 1.15 * lightScale * carBoost
    fun setLightSize(pct: Int) {
        val v = pct.coerceIn(40, 150) / 100.0
        if (v == lightScale) return
        lightScale = v
        mirror?.let { m -> for (kind in mirFurn.keys.toList()) pushFurn(m, kind) }
        furnZoom = -1.0
        sizeFurniture()
        refreshSigns()
    }
    private fun sigSize() = Furniture.sizeAt(Furniture.SIGNAL_SIZE, try { camState().zoom } catch (e: Throwable) { 16.0 }) * lightK
    private fun lampSize() = Furniture.sizeAt(Furniture.LAMP_SIZE, try { camState().zoom } catch (e: Throwable) { 16.0 })
    private var furnZoom = -1.0

    /** Resizes the 3D street furniture to the zoom, smoothly (only when the zoom has changed a little, so not on every frame). */
    private fun sizeFurniture() {
        if (style == null) return
        val z = try { camState().zoom } catch (e: Throwable) { return }
        if (Math.abs(z - furnZoom) < 0.03) return
        furnZoom = z
        // (written straight to the style by id: looking layers up first costs far more, and this runs as you zoom)
        val st = style ?: return
        val furnSigIds = arrayOf("dl-sig-model", "dl-sig-lens", "dl-sign-model", "dl-sign-lens")
        val furnCamIds = arrayOf("dl-cam-model", "dl-avgcam-model")
        val furnLampIds = arrayOf("dl-lamp-post", "dl-lamp-light")
        val ts = Furniture.sizeAt(treeSize, z)
        val s0 = Furniture.sizeAt(Furniture.SIGNAL_SIZE, z); val cv = Value(listOf(Value(s0), Value(s0), Value(s0)))
        val s = s0 * lightK; val sv = Value(listOf(Value(s), Value(s), Value(s)))
        val l = Furniture.sizeAt(Furniture.LAMP_SIZE, z); val lv = Value(listOf(Value(l), Value(l), Value(l)))
        try {
            for (id in furnSigIds) if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "model-scale", sv)
            for (id in furnCamIds) if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "model-scale", cv)
            for (id in furnLampIds) if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "model-scale", lv)
            if (sceneryOn) {
                for ((id, m) in listOf("dl-tree-0" to ts * treeScale[0], "dl-tree-1" to ts * treeScale[1], "dl-tree-2" to ts * treeScale[2]))
                    if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "model-scale", Value(listOf(Value(m), Value(m), Value(m))))
            }
        } catch (e: Throwable) { }
    }

    /** On a route, the traffic lights that aren't on it are greyed out (faded and dimmed), so the ones that matter stand out. */
    private fun applyNearLook() {
        try {
            // on a route every 3D traffic light is greyed out (the flat badges on the route are what to look at); lit when there's no route
            for ((b, l) in listOf("dl-sign-model" to "dl-sign-lens", "dl-sig-model" to "dl-sig-lens")) {
                val body = layer(b) as? ModelLayer
                val lens = layer(l) as? ModelLayer
                if (routing) {
                    body?.modelOpacity(0.45); body?.modelColor("#9A9EA6"); body?.modelColorMixIntensity(0.7)
                    lens?.modelOpacity(0.45); lens?.modelColor("#7C8088"); lens?.modelColorMixIntensity(1.0); lens?.modelEmissiveStrength(0.0)
                } else {
                    body?.modelOpacity(1.0); body?.modelColorMixIntensity(0.0)
                    lens?.modelOpacity(1.0); lens?.modelColorMixIntensity(0.0); lens?.modelEmissiveStrength(1.0)
                }
            }
        } catch (e: Throwable) { }
    }

    // ---- zebra crossings on the route ----
    /** Each crossing: where, the road's direction there, and whether it's a zebra (with Belisha beacons). */
    private var crossings: List<Triple<LL, Double, Boolean>> = emptyList()
    /** Speed bumps and raised tables on the active route, from the same OpenStreetMap lookup as route warnings. */
    private var speedBumps: List<LL> = emptyList()
    /** The country puts its warning signs on yellow diamonds (the Americas, Ireland, Australia...) rather than red triangles. */
    private var bumpDiamond = false
    private fun speedBumpFeats(): List<Feature> = speedBumps.map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)).also { f -> f.addStringProperty("img", if (bumpDiamond) "dl-bump-d" else "dl-bump") } }

    private fun zebraFeats(): List<Feature> = crossings.map { (p, b, _) ->
        Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addNumberProperty("r", b) }
    }

    // (one picture with both beacons, at the crossing itself: see beaconBitmap)
    // (one pair of beacons for crossings close together: a junction or a dual carriageway has a crossing on each arm, and their pairs
    // piled up into five or six poles; the stripes are still painted on every crossing)
    private fun beaconSpots(): List<Pair<LL, Double>> {
        val kept = ArrayList<Pair<LL, Double>>()
        for ((p, b, zebra) in crossings) if (zebra && kept.none { Geo.dist(it.first, p) < 30.0 }) kept += p to b
        return kept
    }
    private fun beaconFeats(): List<Feature> = beaconSpots().map { (p, _) -> Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)) }

    /** The 3D beacons: a pole on each kerb, 5 m either side of the crossing's middle across the road (the most 60 crossings, so a busy town stays light). */
    private fun beaconModels(): Value {
        val models = HashMap<String, Value>()
        for ((i, spot) in beaconSpots().take(60).withIndex()) {
            val (p, b) = spot
            for ((k, turn) in listOf(90.0, -90.0).withIndex()) {
                val r = Math.toRadians(b + turn)
                val lat = p.lat + 5.0 * Math.cos(r) / 111320.0
                val lon = p.lon + 5.0 * Math.sin(r) / (111320.0 * Math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2))
                val m = HashMap<String, Value>()
                m["uri"] = Value("asset://models/beacon.glb")
                m["position"] = Value(listOf(Value(lon), Value(lat)))
                m["orientation"] = Value(listOf(Value(0.0), Value(0.0), Value(0.0)))
                models["b${i}_$k"] = Value(m)
            }
        }
        // (never empty: a model source with no models may be refused, which would leave the flat pictures on; this one sits far out at sea)
        if (models.isEmpty()) {
            val m = HashMap<String, Value>()
            m["uri"] = Value("asset://models/beacon.glb")
            m["position"] = Value(listOf(Value(0.0), Value(0.0)))
            m["orientation"] = Value(listOf(Value(0.0), Value(0.0), Value(0.0)))
            models["none"] = Value(m)
        }
        return Value(models)
    }
    /** The 3D beacons are on the map (the flat pictures are the backup if the map can't load the model). */
    private var beacon3dOn = false
    private var beaconBroken = false
    /** Settings > On your route > 3D Belisha beacons: off shows the flat pictures instead (#605). */
    private var beacons3dWanted = true
    fun setBeacons3d(on: Boolean) {
        main0.post {
            if (on == beacons3dWanted) return@post
            beacons3dWanted = on
            if (style != null) reinstall()
        }
    }
    /** The spots the 3D beacons were last sent for. */
    private var beaconsSent: List<Pair<LL, Double>>? = null

    /** Stop signs on the route (from OpenStreetMap), drawn as small red octagon badges standing at the junction. */
    private var stopSigns: List<LL> = emptyList()
    private fun stopFeats(): List<Feature> = stopSigns.map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }
    fun setStopSigns(list: List<LL>) {
        main0.post {
            stopSigns = list
            try { srcM("dl-stops")?.featureCollection(FeatureCollection.fromFeatures(stopFeats())) } catch (e: Throwable) { }
        }
    }

    /** Give Way signs on the active route, kept separate from STOP markers so each uses its proper road-sign shape. */
    private var giveWaySigns: List<LL> = emptyList()
    private fun giveWayFeats(): List<Feature> = giveWaySigns.map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }
    fun setGiveWaySigns(list: List<LL>) {
        main0.post {
            giveWaySigns = list
            try { srcM("dl-giveways")?.featureCollection(FeatureCollection.fromFeatures(giveWayFeats())) } catch (e: Throwable) { }
        }
    }

    /** Yellow box junctions on the route (#603), drawn as a small badge with the yellow criss-cross. */
    private var boxJunctions: List<LL> = emptyList()
    private fun boxFeats(): List<Feature> = boxJunctions.map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }
    fun setBoxJunctions(list: List<LL>) {
        main0.post {
            boxJunctions = list
            try { srcM("dl-boxes")?.featureCollection(FeatureCollection.fromFeatures(boxFeats())) } catch (e: Throwable) { }
        }
    }

    /** A box junction badge: white rim, dark face and a yellow criss-cross in a yellow frame, like the paint on the road. */
    private fun boxBitmap(): Bitmap {
        val s = 72
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(2f, 2f, s - 2f, s - 2f, 14f, 14f, p)
        p.color = 0xFF2B2B2B.toInt(); c.drawRoundRect(8f, 8f, s - 8f, s - 8f, 10f, 10f, p)
        val a = 14f; val b = s - 14f; val w = b - a
        p.color = 0xFFFFC800.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.strokeCap = Paint.Cap.BUTT
        c.save(); c.clipRect(a, a, b, b)
        for (k in -1..1) {
            val x = a + k * w / 2f
            c.drawLine(x, a, x + w, b, p)
            c.drawLine(x + w, a, x, b, p)
        }
        c.restore()
        c.drawRect(a, a, b, b, p)
        return bmp
    }

    /** A stop sign: a red octagon with a white rim and STOP across it (drawn at 2x, shown at half). */
    private fun stopBitmap(): Bitmap {
        val s = 72
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun octagon(r: Float): Path = Path().apply {
            for (i in 0 until 8) {
                val a = Math.toRadians(22.5 + 45.0 * i)
                val x = s / 2f + r * Math.cos(a).toFloat(); val y = s / 2f + r * Math.sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        c.drawPath(octagon(35f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        c.drawPath(octagon(30f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC8102E.toInt() })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 18f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        c.drawText("STOP", s / 2f, s / 2f - (tp.descent() + tp.ascent()) / 2f, tp)
        return bmp
    }

    /** The Give Way sign: a triangle pointing down, red with a white middle. (It used to point up, the shape of a warning sign.) */
    private fun giveWayBitmap(): Bitmap {
        val s = 72
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun p(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        val red = Path().apply { moveTo(4f, 9f); lineTo(68f, 9f); lineTo(36f, 66f); close() }
        c.drawPath(red, p(0xFFFFFFFF.toInt()).apply { style = Paint.Style.STROKE; strokeWidth = 5f; strokeJoin = Paint.Join.ROUND })
        c.drawPath(red, p(0xFFD71920.toInt()))
        c.drawPath(Path().apply { moveTo(17f, 16.5f); lineTo(55f, 16.5f); lineTo(36f, 50.5f); close() }, p(0xFFFFFFFF.toInt()))
        return bmp
    }

    // ---- the distance beside the next STOP or Give Way sign or speed bump: one small pill, over the sign itself ----
    private class SignPill(val at: LL, val kind: String, val text: String, val sub: String, val diamond: Boolean)
    private var signPill: SignPill? = null
    private var signPillKey = ""
    private fun signPillFeats(): FeatureCollection = FeatureCollection.fromFeatures(signPill?.let { listOf(Feature.fromGeometry(Point.fromLngLat(it.at.lon, it.at.lat))) } ?: emptyList())

    /** Writes [text] beside the sign at [at] (null takes it away); [sub]: a smaller line under it. Nothing happens when it hasn't changed. */
    fun setSignPill(at: LL?, kind: String = "", text: String = "", sub: String = "", diamond: Boolean = false) {
        val key = if (at == null) "" else "${at.lat},${at.lon}|$kind|$text|$sub|$diamond"
        if (key == signPillKey) return
        signPillKey = key
        main0.post {
            val moved = signPill?.at != at
            signPill = at?.let { SignPill(it, kind, text, sub, diamond) }
            try {
                // (the picture first, so the new place never shows the last sign's)
                signPill?.let { p -> val b = signPillBitmap(p); val st = style; if (st != null) addImg(st, "dl-signpill", b) else { mirImgs["dl-signpill"] = b; mirror?.image("dl-signpill", b) } }
                if (moved) srcM("dl-signpill")?.featureCollection(signPillFeats())
            } catch (e: Throwable) { }
        }
    }

    /** The signs' pictures, kept: the pill is drawn again at each step of its distance. */
    private val signPillArt = HashMap<String, Bitmap>()
    /**
     * The pill: the sign, and the distance to its right. Drawn at the signs' own scale (72 pixels to a plain sign's width), with the sign in
     * the middle of the picture, so it stands where the sign does. The picture stays the same size while the distance counts down.
     */
    private fun signPillBitmap(p: SignPill): Bitmap {
        val art = signPillArt.getOrPut(if (p.diamond && p.kind == "bump") "bump-d" else p.kind) { when (p.kind) { "stop" -> stopBitmap(); "give" -> giveWayBitmap(); else -> speedBumpBitmap(p.diamond) } }
        val night = nightStyle
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0xFFFFFFFF.toInt() else 0xFF16181D.toInt(); textSize = 44f; typeface = android.graphics.Typeface.DEFAULT_BOLD }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0xFFB9C0CC.toInt() else 0xFF5A6270.toInt(); textSize = 32f }
        val sign = 77f; val h = 103f; val pad = 10f; val gap = 18f; val end = 34f
        val subW = if (p.sub.isEmpty()) 0f else small.measureText(p.sub)
        val room = maxOf(big.measureText("0000 yd"), big.measureText(p.text), subW)
        val half = Math.ceil((sign / 2 + gap + room + end + pad).toDouble()).toInt()
        val bmp = Bitmap.createBitmap(half * 2, (h + pad * 2).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val x0 = half - sign / 2 - 15f
        val x1 = half + sign / 2 + gap + maxOf(big.measureText(p.text), subW) + end
        c.drawRoundRect(x0, pad, x1, pad + h, h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (night) 0xFF1F232B.toInt() else 0xFFFFFFFF.toInt(); setShadowLayer(7f, 0f, 3f, 0x55000000)
        })
        c.drawBitmap(art, null, android.graphics.RectF(half - sign / 2, pad + (h - sign) / 2, half + sign / 2, pad + (h + sign) / 2), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val tx = half + sign / 2 + gap; val mid = pad + h / 2
        if (p.sub.isEmpty()) c.drawText(p.text, tx, mid - (big.descent() + big.ascent()) / 2f, big)
        else { c.drawText(p.text, tx, mid + 1f, big); c.drawText(p.sub, tx, mid + 35f, small) }
        return bmp
    }

    fun setCrossings(list: List<Triple<LL, Double, Boolean>>) {
        main0.post {
            crossings = list
            try {
                srcM("dl-zebras")?.featureCollection(FeatureCollection.fromFeatures(zebraFeats()))
                srcM("dl-beacons")?.featureCollection(FeatureCollection.fromFeatures(beaconFeats()))
            } catch (e: Throwable) { }
            // (the models are sent again only when the beacons' spots change: each send makes the map load them all again)
            if (beacon3dOn) { val spots = beaconSpots(); if (spots != beaconsSent) try { beaconsSent = spots; style?.setStyleSourceProperty("dl-beacon3d", "models", beaconModels()); mirrorBeacons() } catch (e: Throwable) { } }
        }
    }

    /** Speed-bump markers on the route. This reuses the route's existing hazard lookup; it makes no extra network request. */
    fun setSpeedBumps(list: List<LL>, diamond: Boolean = false) {
        main0.post {
            bumpDiamond = diamond
            speedBumps = list
            try { srcM("dl-bumps")?.featureCollection(FeatureCollection.fromFeatures(speedBumpFeats())) } catch (e: Throwable) { }
        }
    }

    /** White crossing stripes across the road (the picture's top is along the road; drawn wide, shown to scale by the zoom). */
    private fun zebraBitmap(): Bitmap {
        val w = 200; val h = 80
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2FFFFFF.toInt() }
        var x = 6f
        while (x < w - 10) { c.drawRoundRect(android.graphics.RectF(x, 4f, x + 14f, h - 4f), 2f, 2f, p); x += 26f }
        return bmp
    }

    /** A Belisha beacon: a black and white pole with an amber globe on top, its foot at the bottom of the picture. */
    private fun beaconBitmap(): Bitmap {
        // Both beacons of a crossing in one picture, one pole at each side, short (the pole twice the globe's height): drawn as two pictures
        // 5 m either side of the crossing they stood on top of each other at driving zoom, and were tall (karthikeyansr-lgtm, #481).
        // They stand upright, so they're either side of the road you're driving, whatever way the map is turned.
        val w = 120; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val globe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(-3f, -4f, 13f, intArrayOf(0xFFFFE08A.toInt(), 0xFFFFA000.toInt(), 0xFFE07B00.toInt()), floatArrayOf(0f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP)
        }
        for (cx in listOf(12f, 108f)) {
            for (k in 0 until 4) {
                val y0 = 24f + k * 10f
                c.drawRect(cx - 3f, y0, cx + 3f, y0 + 10f, Paint().apply { color = if (k % 2 == 0) 0xFF111111.toInt() else 0xFFFFFFFF.toInt() })
            }
            c.save(); c.translate(cx, 12f); c.drawCircle(0f, 0f, 11f, globe); c.restore()
        }
        return bmp
    }

    /** The country's warning sign for a speed bump, a red triangle or a yellow [diamond], kept small so it does not clutter the route. */
    private fun speedBumpBitmap(diamond: Boolean): Bitmap {
        val s = 72
        if (!diamond) return Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888).also { b ->
            // the red triangle, drawn like the Give Way sign beside it
            val c = Canvas(b)
            fun triangle(inset: Float) = Path().apply { moveTo(s / 2f, 4f + inset); lineTo(s - 4f - inset * 0.9f, s - 7f - inset * 0.55f); lineTo(4f + inset * 0.9f, s - 7f - inset * 0.55f); close() }
            fun p(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
            c.drawPath(triangle(0f), p(0xFFFFFFFF.toInt()).apply { style = Paint.Style.STROKE; strokeWidth = 5f; strokeJoin = Paint.Join.ROUND })
            c.drawPath(triangle(0f), p(0xFFD71920.toInt()))
            c.drawPath(triangle(11.5f), p(0xFFFFFFFF.toInt()))
            // the hump, solid
            c.drawPath(Path().apply { moveTo(20f, 55f); cubicTo(28f, 55f, 28f, 39f, 36f, 39f); cubicTo(44f, 39f, 44f, 55f, 52f, 55f); close() }, p(0xFF202124.toInt()))
        }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun diamond(inset: Float) = Path().apply {
            moveTo(s / 2f, 3f + inset)
            lineTo(s - 3f - inset, s / 2f)
            lineTo(s / 2f, s - 3f - inset)
            lineTo(3f + inset, s / 2f)
            close()
        }
        c.drawPath(diamond(0f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF202124.toInt() })
        c.drawPath(diamond(5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC928.toInt() })
        val hump = Path().apply {
            moveTo(15f, 44f)
            cubicTo(23f, 44f, 24f, 30f, 36f, 30f)
            cubicTo(48f, 30f, 49f, 44f, 57f, 44f)
        }
        c.drawPath(hump, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF202124.toInt(); style = Paint.Style.STROKE; strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        })
        c.drawLine(14f, 49f, 58f, 49f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF202124.toInt(); strokeWidth = 5f; strokeCap = Paint.Cap.ROUND })
        return bmp
    }

    // ---- route ribbon and tunnels ----
    /** Settings > Route ribbon: the route's soft shadow and the see-through copy over 3D buildings. */
    private var ribbonOn = true
    fun setRibbon(on: Boolean) { if (on == ribbonOn) return; ribbonOn = on; main0.post { if (style != null) reinstall(); mirrorLook() } }
    private var tunnelLines: List<List<LL>> = emptyList()

    /** The parts of the route that go through tunnels. */
    fun setTunnels(lines: List<List<LL>>) {
        main0.post {
            tunnelLines = lines
            try { srcM("dl-tunnels")?.featureCollection(FeatureCollection.fromFeatures(lines.filter { it.size >= 2 }.map { line(it) })) } catch (e: Throwable) { }
        }
    }

    // ---- closed roads the route still goes along: red and white stripes, like a barrier (#728) ----
    private var closedLines: List<List<LL>> = emptyList()
    fun setClosed(lines: List<List<LL>>) {
        main0.post {
            if (lines.isEmpty() && closedLines.isEmpty()) return@post
            closedLines = lines
            try { srcM("dl-closed")?.featureCollection(FeatureCollection.fromFeatures(lines.filter { it.size >= 2 }.map { line(it) })) } catch (e: Throwable) { }
        }
    }

    // ---- sharp bends on the route: yellow with black chevrons, like the warning sign ----
    private var bendLines: List<List<LL>> = emptyList()
    fun setBends(lines: List<List<LL>>) {
        main0.post {
            bendLines = lines
            try { srcM("dl-bends")?.featureCollection(FeatureCollection.fromFeatures(lines.filter { it.size >= 2 }.map { line(it) })) } catch (e: Throwable) { }
        }
    }

    /** The bend pattern: yellow with a black chevron pointing along the road (the line repeats it in the way you're going). */
    private fun bendChevronBitmap(): Bitmap {
        val w = 48; val h = 32
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        c.drawColor(android.graphics.Color.parseColor("#FACC15"))
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK; style = android.graphics.Paint.Style.STROKE; strokeWidth = 6f
            strokeJoin = android.graphics.Paint.Join.MITER; strokeCap = android.graphics.Paint.Cap.BUTT
        }
        val path = android.graphics.Path().apply { moveTo(16f, 6f); lineTo(30f, 16f); lineTo(16f, 26f) }
        c.drawPath(path, p)
        return b
    }

    // ---- the headlight beam: a soft cone of light ahead of the arrow at night, while moving ----
    @Volatile private var beamOn = false
    @Volatile private var beamSpeed = 0.0
    fun setBeam(on: Boolean, mps: Double) {
        val was = beamOn
        beamOn = on; beamSpeed = mps
        if (was != on) main0.post { try { pushBeam() } catch (e: Throwable) { } }
    }

    // The beam is a "location indicator" layer: its place and direction are set straight on the layer each time the arrow moves,
    // the way Mapbox moves its own location puck. (It used to be a GeoJSON symbol, re-sent 15 times a second: each update rebuilt
    // the symbol, so it flickered, sometimes vanished for a moment, and the extra work slowed the map.)
    private var beamShown = false
    private var beamLat = 0.0; private var beamLon = 0.0; private var beamHead = -999.0
    private var beamScale = -1.0

    private fun pushBeam() {
        // the old map-layer beam is kept hidden: the map engine placed its picture a cone-length behind the car, so the light
        // seemed to come from nowhere and shine back over the arrow or car (GitHub). The beam is now drawn by beamView instead.
        val st = style
        if (beamShown && st != null && st.styleLayerExists("dl-beam-l")) { st.setStyleLayerProperty("dl-beam-l", "visibility", Value.valueOf("none")); beamShown = false }
        placeBeam()
    }

    /**
     * The headlight beam, drawn just above the map and under the arrow / car, from the same spot on screen the arrow or car is
     * drawn at. Its corners are real places on the road ahead turned into screen points, so it lies flat on the road with the
     * map's tilt and turn, and moves with every camera move (placeLocator calls this).
     */
    val beamView: BeamView by lazy { BeamView(ctx) }

    class BeamView(c: android.content.Context) : android.view.View(c) {
        /** Screen points: nose, outer left, outer tip, outer right, inner left, inner tip, inner right, nose left, nose right, far middle. */
        val pts = FloatArray(20)
        var on = false
        /** The 3D car's outline on screen, left out of the light (null: nothing cut out). */
        var mask: android.graphics.Path? = null
        private val path = android.graphics.Path()
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        private var gx0 = 0f; private var gy0 = 0f; private var gx1 = 0f; private var gy1 = 0f
        init { isClickable = false; isFocusable = false; setWillNotDraw(false) }
        fun clear() { if (on) { on = false; invalidate() } }
        fun show() { on = true; invalidate() }
        override fun onDraw(canvas: android.graphics.Canvas) {
            if (!on) return
            val p = pts
            // the warm light fades from the nose to the far end (only rebuilt when the beam has moved on screen). One cone, about half
            // as bright as before: the second, wider cone for soft edges read as two beams on top of each other (liamstears)
            if (p[0] != gx0 || p[1] != gy0 || p[18] != gx1 || p[19] != gy1) {
                gx0 = p[0]; gy0 = p[1]; gx1 = p[18]; gy1 = p[19]
                paint.shader = android.graphics.LinearGradient(gx0, gy0, gx1, gy1,
                    intArrayOf(0x8CFFF4D6.toInt(), 0x40FFF4D6, 0x00FFF4D6), floatArrayOf(0f, 0.55f, 1f), android.graphics.Shader.TileMode.CLAMP)
            }
            path.reset()
            path.moveTo(p[14], p[15]); path.lineTo(p[8], p[9]); path.quadTo(p[10], p[11], p[12], p[13]); path.lineTo(p[16], p[17]); path.close()
            val m = mask
            if (m != null) { canvas.save(); canvas.clipOutPath(m) }
            canvas.drawPath(path, paint)
            if (m != null) canvas.restore()
        }
    }

    private fun placeBeam() {
        val bv = beamView
        val p = me
        val night = (lightPreset == "night" || lightPreset == "dusk") && !daylightOutside
        if (p == null || !beamOn || !night || satellite || bv.parent == null) { bv.clear(); return }
        try {
            val g = beamGeom(p) ?: run { bv.clear(); return }
            val (ahead, len) = g
            val h = meHeading
            // The car pictures and the 3D arrow are drawn on top of the beam: there the beam starts under the car, near its middle, so
            // the car itself hides where it begins and the light seems to come out of the headlights whatever the car's shape (it
            // used to start at the windscreen, liamstears). The flat arrow and the real 3D model are part of the map, under the beam,
            // so there it still starts at the nose.
            val carOnTop = locatorStyle != "flat" && !modelOn && locatorView.visibility == android.view.View.VISIBLE
            // the 3D car: the beam starts under it too, and the car's own shape on screen (its outline, roof included) is cut out
            // of the light, so the car looks drawn over it (the beam covered its roof, liamstears). The beam used to be a picture in
            // the map for this, re-placed many times a second, and it flickered
            // (only the car: the 3D arrow is low and flat, so its beam starts at its tip as before. Cutting the arrow's outline out
            // left a gap, and the light seemed to hover in front of it)
            // (not your own model: its shape is unknown, so a car-shaped box cut out of the light didn't match it and left an odd
            // dark patch round it, GitHub #152. Its beam starts at its nose instead, like the flat arrow's)
            val carModel = modelOn && carLike && !singleFileModel
            val start = if (carOnTop) ahead * 0.15 else if (carModel) ahead * 0.45 else ahead
            bv.mask = if (carModel) try { modelMask(p, h) } catch (e: Throwable) { null } else null
            val nose = if (start > 0.0) Furniture.offset(p, h, start) else p
            // a little longer the faster you go (up to about 70 mph); measured from the nose, so starting further back doesn't shorten it
            val sc = 0.8 + (beamSpeed.coerceIn(0.0, 31.0) / 31.0) * 0.5
            val l = len * sc + (ahead - start)
            val far = Furniture.offset(nose, h, l * 0.88)
            // (you are behind the camera: no light in the sky either, #754)
            if (camMap?.let { m -> m.pixelOf(p.lat, p.lon)?.let { m.inSky(it[1]) } } == true) { bv.clear(); return }
            val tipO = Furniture.offset(nose, h, l * 1.05); val tipI = Furniture.offset(nose, h, l)
            // (about half as wide as it was: the wide cone lit up the buildings either side, GitHub #152)
            val wO = l * 0.24; val wI = l * 0.19
            val places = arrayOf(nose, Furniture.offset(far, h - 90.0, wO), tipO, Furniture.offset(far, h + 90.0, wO),
                Furniture.offset(far, h - 90.0, wI), tipI, Furniture.offset(far, h + 90.0, wI),
                Furniture.offset(nose, h - 90.0, l * 0.025), Furniture.offset(nose, h + 90.0, l * 0.025), Furniture.offset(nose, h, l))
            val out = bv.pts
            for ((i, q) in places.withIndex()) {
                val px = pxFor(Point.fromLngLat(q.lon, q.lat))
                out[i * 2] = px.x.toFloat(); out[i * 2 + 1] = px.y.toFloat()
            }
            bv.show()
        } catch (e: Throwable) { bv.clear() }
    }

    /**
     * The 3D car's (or 3D arrow's) outline on screen: its footprint on the road, and the same lifted by its height (the camera looks
     * down at an angle, so the roof sits higher on screen), joined into one shape. A little generous, so no light shows on the body.
     */
    private fun modelMask(p: LL, h: Double): android.graphics.Path? {
        val tilt = try { camState().pitch } catch (e: Throwable) { tiltNow }
        val t = Math.toRadians(tilt)
        val k = modelPxPerCarUnit() * carGrow
        val a = pxFor(Point.fromLngLat(p.lon, p.lat))
        val f = Furniture.offset(p, h, 20.0)
        val b = pxFor(Point.fromLngLat(f.lon, f.lat))
        val dl = Math.hypot(b.x - a.x, b.y - a.y)
        if (dl < 1e-3 || k <= 0.0) return null
        val ux = (b.x - a.x) / dl; val uy = (b.y - a.y) / dl
        val nx = -uy; val ny = ux
        // model units: about 4.6 long, 2 wide and 1.6 tall for the car; the arrow is flatter
        val hl = k * (if (carLike) 2.45 else 0.95) * Math.cos(t).coerceAtLeast(0.2) * 1.08
        val hw = k * (if (carLike) 1.05 else 0.8) * 1.08
        val up = k * (if (carLike) 1.65 else 0.45) * Math.sin(t)
        val pts = ArrayList<Pair<Double, Double>>(8)
        for (lift in doubleArrayOf(0.0, up)) for (sl in doubleArrayOf(-1.0, 1.0)) for (sw in doubleArrayOf(-1.0, 1.0))
            pts += Pair(a.x + ux * hl * sl + nx * hw * sw, a.y + uy * hl * sl + ny * hw * sw - lift)
        // the outline round all eight corners (monotone chain)
        val q = pts.sortedWith(compareBy({ it.first }, { it.second }))
        fun cross(o: Pair<Double, Double>, a1: Pair<Double, Double>, b1: Pair<Double, Double>) =
            (a1.first - o.first) * (b1.second - o.second) - (a1.second - o.second) * (b1.first - o.first)
        val hull = ArrayList<Pair<Double, Double>>()
        for (pass in 0..1) {
            val start = hull.size
            for (pt in if (pass == 0) q else q.asReversed()) {
                while (hull.size >= start + 2 && cross(hull[hull.size - 2], hull[hull.size - 1], pt) <= 0) hull.removeAt(hull.size - 1)
                hull += pt
            }
            hull.removeAt(hull.size - 1)
        }
        if (hull.size < 3) return null
        return android.graphics.Path().apply {
            moveTo(hull[0].first.toFloat(), hull[0].second.toFloat())
            for (i in 1 until hull.size) lineTo(hull[i].first.toFloat(), hull[i].second.toFloat())
            close()
        }
    }

    /**
     * Where the beam starts (metres ahead of the car's spot: the arrow's or car's nose) and how long it is (metres, about three and
     * a half times the arrow's or car's length on screen, so it looks the same at any zoom). Null if it can't be worked out.
     */
    private fun beamGeom(p: LL): Pair<Double, Double>? {
        val tilt = try { camState().pitch } catch (e: Throwable) { tiltNow }
        val cosT = Math.cos(Math.toRadians(tilt)).coerceAtLeast(0.2)
        val bmp = spriteBmp
        val reachPx: Double = when {
            modelOn -> modelPxPerCarUnit() * carGrow * (if (carLike) 2.3 else 0.85) * cosT
            locatorStyle != "flat" && bmp != null -> drawnRadius(bmp) * spriteSize() * 0.8 * carGrow
            else -> ((flatArrow?.let { drawnRadius(it) * (if (theme == "immersive") 0.25f else 0.625f) * arrowScale } ?: 0f) * cosT)
        }
        val a = pxFor(Point.fromLngLat(p.lon, p.lat))
        val f = Furniture.offset(p, meHeading, 20.0)
        val b = pxFor(Point.fromLngLat(f.lon, f.lat))
        val pxPerM = Math.hypot(b.x - a.x, b.y - a.y) / 20.0
        if (pxPerM < 1e-3) return null
        val ahead = if (reachPx > 0.0) (reachPx / pxPerM).coerceIn(0.0, 60.0) else 0.0
        // the cone's length on screen: 3.5 times the arrow's or car's length, at least 120 px (the drawn arrow can be tiny)
        val lenPx = maxOf(120.0 * mapView.resources.displayMetrics.density / 2.0, reachPx * 2.0 * 3.5)
        return ahead to (lenPx / pxPerM).coerceIn(8.0, 400.0)
    }

    /** How far from the centre a picture's drawing really reaches (its empty margin left out), in its own pixels. */
    private val drawnReach = java.util.WeakHashMap<Bitmap, Float>()
    private fun drawnRadius(b: Bitmap): Float = drawnReach.getOrPut(b) {
        val w = b.width; val h = b.height; val cx = w / 2f; val cy = h / 2f
        val row = IntArray(w); var best = 0f
        var y = 0
        while (y < h) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            var x = 0
            while (x < w) { if ((row[x] ushr 24) > 40) { val d = Math.hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat(); if (d > best) best = d }; x += 2 }
            y += 2
        }
        best
    }

    /**
     * The beam: warm light fading out from the arrow, with soft edges. Drawn in the top half of a picture twice its height, as the
     * location indicator centres its picture on the car (so the cone starts at the arrow and reaches ahead).
     */
    private fun beamBitmap(): Bitmap {
        val w = 256; val h = 320
        val b = Bitmap.createBitmap(w, h * 2, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(w / 2f, h.toFloat(), h.toFloat(),
                intArrayOf(0xC8FFF4D6.toInt(), 0x66FFF4D6, 0x00FFF4D6), floatArrayOf(0f, 0.55f, 1f), android.graphics.Shader.TileMode.CLAMP)
            maskFilter = android.graphics.BlurMaskFilter(16f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val cone = android.graphics.Path().apply {
            moveTo(w / 2f - 6f, h.toFloat()); lineTo(22f, 40f); quadTo(w / 2f, 4f, w - 22f, 40f); lineTo(w / 2f + 6f, h.toFloat()); close()
        }
        c.drawPath(cone, p)
        return b
    }

    // ---- arriving: the building lit, its entrance marked, and a dotted walk from the car park ----
    @Volatile private var doorFrom: LL? = null
    private var door: LL? = null
    private var walkFrom: LL? = null

    fun showArrivalPlace(dest: LL?, from: LL?, parking: LL?) {
        main0.post {
            try {
                if (dest == null) { doorFrom = null; door = null; walkFrom = null; highlightDestination(null); pushDoor(); return@post }
                doorFrom = from; walkFrom = parking
                highlightDestination(dest)
                pushDoor()
            } catch (e: Throwable) { }
        }
    }

    private fun pushDoor() {
        val d = door
        srcM("dl-door")?.let { s -> if (d != null) s.feature(Feature.fromGeometry(Point.fromLngLat(d.lon, d.lat))) else s.featureCollection(empty()) }
        val w = walkFrom; val to = d ?: destLitFor
        srcM("dl-walk")?.let { s -> if (w != null && to != null && Geo.dist(w, to) > 15.0) s.feature(line(listOf(w, to))) else s.featureCollection(empty()) }
    }

    /** The point on a building's outline nearest [from] (where you pulled up): its likely entrance. */
    private fun nearestOnOutline(g: com.mapbox.geojson.Geometry?, from: LL): LL? {
        val rings: List<List<Point>> = when (g) {
            is com.mapbox.geojson.Polygon -> g.coordinates().take(1)
            is com.mapbox.geojson.MultiPolygon -> g.coordinates().mapNotNull { it.firstOrNull() }
            else -> return null
        }
        var best: LL? = null; var bd = 1e12
        val k = Math.cos(Math.toRadians(from.lat))
        for (ring in rings) for (i in 0 until ring.size - 1) {
            val ax = (ring[i].longitude() - from.lon) * k; val ay = ring[i].latitude() - from.lat
            val bx = (ring[i + 1].longitude() - from.lon) * k; val by = ring[i + 1].latitude() - from.lat
            val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val px = ax + dx * t; val py = ay + dy * t
            val dd = px * px + py * py
            if (dd < bd) { bd = dd; best = LL(from.lat + py, from.lon + px / k) }
        }
        return best
    }

    /** The entrance marker: a blue disc with a white door. */
    private fun doorBitmap(): Bitmap {
        val dn = mapView.resources.displayMetrics.density
        val sz = (30 * dn).toInt().coerceAtLeast(24)
        val b = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.WHITE; c.drawCircle(sz / 2f, sz / 2f, sz / 2f, p)
        p.color = android.graphics.Color.parseColor("#2E7CF6"); c.drawCircle(sz / 2f, sz / 2f, sz / 2f - 2.5f * dn, p)
        p.color = android.graphics.Color.WHITE
        val dw = sz * 0.30f; val dh = sz * 0.44f
        c.drawRoundRect(sz / 2f - dw / 2, sz / 2f - dh / 2, sz / 2f + dw / 2, sz / 2f + dh / 2, 2f * dn, 2f * dn, p)
        p.color = android.graphics.Color.parseColor("#2E7CF6"); c.drawCircle(sz / 2f + dw * 0.22f, sz / 2f + dh * 0.05f, 1.6f * dn, p)
        return b
    }

    // ---- average speed zones on the route ----
    private var avgZoneLines: List<List<LL>> = emptyList()
    private var avgCams: List<Pair<LL, Double>> = emptyList()

    /** The spot [m] metres to the side of [p] where signs and lights stand for traffic heading [dir]: the left kerb, or the right one where you drive on the right (#684). */
    private fun kerb(p: LL, dir: Double, m: Double): LL = Furniture.offset(p, dir + (if (LaneShapes.leftHand(p.lat, p.lon)) -90.0 else 90.0), m)

    private fun avgCamFeats(): List<Feature> = avgCams.map { (p, b) -> val at = kerb(p, b, 5.0); Furniture.point(at.lat, at.lon, b) }

    /** The average speed zones on the route: each as the route's line between its cameras, and the cameras (spot and road direction). */
    fun setAvgZones(lines: List<List<LL>>, cams: List<Pair<LL, Double>>) {
        main0.post {
            avgZoneLines = lines; avgCams = cams
            try {
                srcM("dl-avg")?.featureCollection(FeatureCollection.fromFeatures(lines.filter { it.size >= 2 }.map { line(it) }))
                srcM("dl-avg-cams")?.featureCollection(FeatureCollection.fromFeatures(avgCamFeats()))
            } catch (e: Throwable) { }
        }
    }

    // ---- your destination's building, lit up as you get close ----
    private var destLit: com.mapbox.maps.interactions.standard.generated.StandardBuildingsFeature? = null
    private var destLitFor: LL? = null
    private var destTryAt = 0L

    /**
     * Lights up the building at [p] (your destination, from about 400 m away) in Mapbox's building highlight colour; null puts it
     * back to normal. It keeps trying every few seconds until the building is on screen.
     */
    fun highlightDestination(p: LL?) {
        if (p == null) {
            val f = destLit
            destLit = null; destLitFor = null
            if (f != null) try { mbMap.setFeatureState(f, com.mapbox.maps.interactions.standard.generated.StandardBuildingsState { highlight(false) }) } catch (e: Throwable) { }
            if (door != null) { door = null; try { pushDoor() } catch (e: Throwable) { } }
            return
        }
        if (!slotsOn || satellite) return
        val prev = destLitFor
        if (prev != null && Geo.dist(prev, p) < 5.0 && destLit != null) return
        if (prev == null || Geo.dist(prev, p) >= 5.0) { highlightDestination(null); destLitFor = p }
        val now = android.os.SystemClock.uptimeMillis()
        if (now - destTryAt < 3000L || !canQuery()) return
        destTryAt = now
        try {
            val sc = pxFor(Point.fromLngLat(p.lon, p.lat))
            if (sc.x < 0 || sc.y < 0 || sc.x > mapView.width || sc.y > mapView.height) return
            val r = 14.0 * mapView.resources.displayMetrics.density
            val box = RenderedQueryGeometry(ScreenBox(ScreenCoordinate(sc.x - r, sc.y - r), ScreenCoordinate(sc.x + r, sc.y + r)))
            mbMap.queryRenderedFeatures(com.mapbox.maps.interactions.standard.generated.StandardBuildings(), box) { list ->
                val f = list.firstOrNull() ?: return@queryRenderedFeatures
                main0.post {
                    if (destLitFor == null || Geo.dist(destLitFor!!, p) >= 5.0) return@post
                    destLit = f
                    try { mbMap.setFeatureState(f, com.mapbox.maps.interactions.standard.generated.StandardBuildingsState { highlight(true) }) } catch (e: Throwable) { }
                    // arriving: the entrance is the side of the building nearest where you pulled up
                    val from = doorFrom
                    if (from != null) try { door = nearestOnOutline(f.geometry, from); pushDoor() } catch (e: Throwable) { }
                }
            }
        } catch (e: Throwable) { }
    }

    private var clearAt: LL? = null
    private var clearTime = 0L

    /** Moves the clear-view area along with you (at most about twice a second, and only once you've moved a few metres). */
    private fun updateClear(force: Boolean) {
        if (!clearOn) return
        val p = me ?: return
        val now = android.os.SystemClock.uptimeMillis()
        val last = clearAt
        if (!force && (now - clearTime < 500L || (last != null && Geo.dist(last, p) < 4.0))) return
        val s = srcM("dl-clip") ?: return
        clearAt = p; clearTime = now
        try { s.featureCollection(ClearView.shapes(p, meHeading, main)) } catch (e: Throwable) { }
    }

    // ---- tapping buildings and places on Mapbox's map: they light up (Settings > Map > Tap to highlight) ----
    private var selectAt = 0L

    /** A tap that didn't land on a building: whatever was lit up goes back to normal. */
    private fun tapClears() { if (tapSelectOn && android.os.SystemClock.uptimeMillis() - selectAt > 400L) clearSelection() }

    private fun clearSelection() {
        try {
            mbMap.resetFeatureStates(com.mapbox.maps.interactions.standard.generated.StandardBuildings())
            mbMap.resetFeatureStates(com.mapbox.maps.interactions.standard.generated.StandardPoi())
        } catch (e: Throwable) { }
    }

    /** A shop or place tapped on the TomTom or OpenStreetMap map (Mapbox's own map reports these itself): the same place card. */
    private fun classicPoiTap(sp: android.graphics.PointF) {
        if (!tapSelectOn || isMapboxStyle(wantedStyle) || wantedStyle == null) return
        val st = style ?: return
        val ids = try { st.styleLayers.filter { it.type == "symbol" && it.id.lowercase().contains("poi") }.map { it.id } } catch (e: Throwable) { emptyList() }
        if (ids.isEmpty()) return
        val r = 22f * mapView.resources.displayMetrics.density
        query(RectF(sp.x - r, sp.y - r, sp.x + r, sp.y + r), ids, 1500L) { list ->
            // (the first one with a name: nameless places are ignored)
            for (f in list ?: return@query) {
                var n: String? = null
                for (k in listOf("name:latin", "name", "name_en")) {
                    val v = try { f.getStringProperty(k) } catch (e: Throwable) { null }
                    if (!v.isNullOrBlank()) { n = v; break }
                }
                if (n == null) continue
                val g = f.geometry() as? com.mapbox.geojson.Point ?: continue
                onPoiTap?.invoke(n, LL(g.latitude(), g.longitude()), "")
                return@query
            }
        }
    }

    /**
     * One of the app's own petrol station, charger or car park icons tapped ([installPoiIcons]): its place card, with the price or
     * plugs when they can be found. They sit over the map's own place labels, so Mapbox's tap on a place never saw them. A place
     * with no name in the map's data goes by its kind.
     */
    private fun iconPoiTap(sp: android.graphics.PointF) {
        val st = style ?: return
        if (!(poiFuel || poiEv || poiPark)) return
        if (try { !st.styleLayerExists("dl-poi-icons") } catch (e: Throwable) { true }) return
        val r = 22f * mapView.resources.displayMetrics.density
        query(RectF(sp.x - r, sp.y - r, sp.x + r, sp.y + r), listOf("dl-poi-icons"), 1500L) { list ->
            val f = list?.firstOrNull() ?: return@query
            val g = f.geometry() as? com.mapbox.geojson.Point ?: return@query
            val n = try { f.getStringProperty("name") } catch (e: Throwable) { null }
            val maki = try { f.getStringProperty("maki") } catch (e: Throwable) { null } ?: ""
            val name = if (!n.isNullOrBlank()) n else when (maki) { "fuel" -> L.t("Fuel"); "charging-station" -> L.t("Charger"); else -> L.t("Car park") }
            onPoiTap?.invoke(name, LL(g.latitude(), g.longitude()), if (maki == "fuel") "fuel" else if (maki == "charging-station") "ev" else "park")
        }
    }

    private fun installTapSelect() {
        try {
            mbMap.addInteraction(com.mapbox.maps.ClickInteraction.standardBuildings { f, _ ->
                if (!tapSelectOn) return@standardBuildings false
                // (these run straight from the map's own tap handling, outside any try above: anything that went wrong in here
                // would close the app)
                try {
                    clearSelection()
                    selectAt = android.os.SystemClock.uptimeMillis()
                    mbMap.setFeatureState(f, com.mapbox.maps.interactions.standard.generated.StandardBuildingsState { select(true) })
                } catch (e: Throwable) { }
                // (not "handled": the app's own tap handling, like the route cards, still gets the tap)
                false
            })
            mbMap.addInteraction(com.mapbox.maps.ClickInteraction.standardPoi { f, _ ->
                if (!tapSelectOn) return@standardPoi false
                // a place with no name in Mapbox's data has a "null" name, which Mapbox's own name lookup can't read and throws on
                // (it closed the app when tapped): read safely, and a nameless place is just ignored
                try {
                    val g = f.geometry
                    val n = try { f.name } catch (e: Throwable) { null }
                    if (!n.isNullOrBlank()) onPoiTap?.invoke(n, LL(g.latitude(), g.longitude()), "")
                } catch (e: Throwable) { android.util.Log.w("MapBinding", "place tap: ${e.message}") }
                false
            })
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "tap highlight: ${e.message}") }
    }

    /** Takes the app's own layers off the map and puts them back (after a day / night change), leaving Standard as it is. */
    private fun reinstall() {
        val st = style ?: return
        try {
            Sky.clearTerrain(st)
            for (l in st.styleLayers.map { it.id }.filter { it.startsWith("dl-") }.reversed()) try { st.removeStyleLayer(l) } catch (e: Throwable) { }
            for (src in st.styleSources.map { it.id }.filter { it.startsWith("dl-") }) try { st.removeStyleSource(src) } catch (e: Throwable) { }
            install(st)
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "reinstall failed", e) }
    }

    /** Kept so the engine's settings still apply (the Mapbox edition always uses Mapbox's own map look). */
    @Volatile var keepBaseLook = false
    @Volatile var recolourBase = false
    /** (Standard Satellite has its own imagery, so this is no longer used.) */
    @Volatile var satTiles: String? = null


    /**
     * The roads on screen, for snapping your position to the road while off-route (any time) and placing guessed street lamps
     * (at night): Mapbox Streets' road lines, close in only. They're drawn almost invisibly (1% opacity): a fully transparent layer
     * isn't drawn at all, so the map couldn't be asked which roads are on screen.
     */
    private fun installRoadData(st: Style) {
        addS(st, VectorSource.Builder("dl-streets").url("mapbox://mapbox.mapbox-streets-v8").build())
        installPoiIcons(st)
        addL(st, LineLayer("dl-roadq", "dl-streets").sourceLayer("road").inSlot("bottom")
            .filter(Expression.fromRaw("[\"match\",[\"get\",\"class\"],[\"motorway\",\"motorway_link\",\"trunk\",\"trunk_link\",\"primary\",\"secondary\",\"tertiary\",\"street\",\"street_limited\",\"primary_link\",\"secondary_link\",\"tertiary_link\",\"service\"],true,false]"))
            .lineColor("#808080").lineOpacity(0.01).lineWidth(1.0).lineEmissiveStrength(1.0).minZoom(15.0))
        // Mapbox's HD roads (the lanes it paints on motorways, where it has them): the middle line of every lane, for lining the lane
        // guidance up with the painted lanes. Drawn almost invisibly, close in only, so the map can be asked where they are
        try {
            addS(st, VectorSource.Builder("dl-hd").url("mapbox://mapbox.hd-road-v1").build())
            addL(st, LineLayer("dl-hdq", "dl-hd").sourceLayer("hd_road_centerlines").inSlot("bottom")
                .lineColor("#808080").lineOpacity(0.01).lineWidth(1.0).lineEmissiveStrength(1.0).minZoom(15.5))
        } catch (e: Throwable) { }
    }

    // ---- petrol stations, chargers and car parks as clear icons (desko1973 #577) ----
    // The map's own shop and place labels rest while you move (to keep drawing light), so these went with them just when you'd
    // want them. These three kinds are drawn as their own round icons from the same Mapbox Streets data, and stay on while driving.
    // Each kind is switched in Settings › On the map.
    @Volatile private var poiFuel = true
    @Volatile private var poiEv = true
    @Volatile private var poiPark = false

    /** Which kinds of place get their own icon on the map. */
    fun setPoiKinds(fuel: Boolean, ev: Boolean, park: Boolean) {
        // (the MapLibre map: its own car park setting)
        try { MapLibreEngine.setPoiKinds(fuel, ev, park) } catch (e: Throwable) { }
        if (fuel == poiFuel && ev == poiEv && park == poiPark) return
        poiFuel = fuel; poiEv = ev; poiPark = park
        main0.post {
            val st = style ?: return@post
            try {
                if (st.styleLayerExists("dl-poi-icons")) {
                    st.setStyleLayerProperty("dl-poi-icons", "filter", poiFilter())
                    st.setStyleLayerProperty("dl-poi-icons", "visibility", com.mapbox.bindgen.Value.valueOf(if (fuel || ev || park) "visible" else "none"))
                }
            } catch (e: Throwable) { }
        }
    }

    /** The map symbols (Mapbox's "maki" names) of the kinds switched on. */
    private fun poiMakis(): List<String> = buildList {
        if (poiFuel) add("fuel")
        if (poiEv) add("charging-station")
        if (poiPark) { add("parking"); add("parking-garage") }
    }

    private fun poiFilter(): com.mapbox.bindgen.Value {
        val m = poiMakis().ifEmpty { listOf("-") }
        val json = "[\"match\",[\"get\",\"maki\"],[" + m.joinToString(",") { "\"$it\"" } + "],true,false]"
        return com.mapbox.bindgen.Value.fromJson(json).value ?: com.mapbox.bindgen.Value.valueOf(false)
    }

    private fun installPoiIcons(st: Style) {
        try {
            addPoiImgs(st)
            val icon = Expression.fromRaw("[\"match\",[\"get\",\"maki\"],\"fuel\",\"dl-poi-fuel\",\"charging-station\",\"dl-poi-ev\",\"dl-poi-park\"]")
            // (the name under it only close in, so a town view isn't covered in words; the icons keep clear of each other)
            val text = Expression.fromRaw("[\"step\",[\"zoom\"],\"\",15.5,[\"get\",\"name\"]]")
            val l = SymbolLayer("dl-poi-icons", "dl-streets").sourceLayer("poi_label").inSlot(TOP)
                .iconImage(icon).iconAllowOverlap(false).iconIgnorePlacement(false).iconPitchAlignment(IconPitchAlignment.VIEWPORT)
                .iconEmissiveStrength(1.0).iconAnchor(if (richRoute) IconAnchor.BOTTOM else IconAnchor.CENTER)
                // (sized like the other signs, from the app's own screen scale: a fixed picture size came out far bigger on a head
                // unit's low-density screen than on a phone, where it was right)
                .iconSize(sized("dl-poi-icons") { signSize("dl-poi-fuel", SIGN_POI, routeMin = false) })
                .textField(text).textFont(listOf("DIN Pro Medium", "Arial Unicode MS Regular")).textSize(12.0).textColor("#FFFFFF").textHaloColor("rgba(0,0,0,0.7)").textHaloWidth(1.4).textEmissiveStrength(1.0)
                .textAnchor(TextAnchor.TOP).textOffset(listOf(0.0, 1.3)).textOptional(true).textMaxWidth(8.0)
                .minZoom(10.5)
            l.filter(Expression.fromRaw(poiFilter().toJson()))
            if (!(poiFuel || poiEv || poiPark)) l.visibility(Visibility.NONE)
            addL(st, l)
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "place icons", e) }
    }

    private fun addPoiImgs(st: Style) {
        addImg(st, "dl-poi-fuel", poiBitmap(0xFFE0582B.toInt(), 0))
        addImg(st, "dl-poi-ev", poiBitmap(0xFF1F9D55.toInt(), 1))
        addImg(st, "dl-poi-park", poiBitmap(0xFF2F6FBF.toInt(), 2))
    }

    /**
     * A round icon in [col] with a white edge: 0 a petrol pump, 1 a lightning bolt (a charger), 2 a "P" (parking). In the Horizon
     * theme, as Mapbox's demo: a rounded square in the colour standing on a small dot that marks the spot (anchored at its bottom).
     */
    private fun poiBitmap(col: Int, kind: Int): Bitmap {
        val n = 72
        val hz = richRoute
        val bmp = Bitmap.createBitmap(n, if (hz) 92 else n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = n / 2f
        if (hz) {
            c.drawRoundRect(RectF(6f, 7.5f, 66f, 67.5f), 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 })
            c.drawRoundRect(RectF(6f, 6f, 66f, 66f), 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            c.drawCircle(cx, 83f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
            c.drawCircle(cx, 83f, 4.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        } else {
        c.drawCircle(cx, cx + 1.5f, 31f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 })
        c.drawCircle(cx, cx, 31f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        c.drawCircle(cx, cx, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        }
        val w = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.FILL }
        when (kind) {
            0 -> {
                // the pump's body with its window, and the hose curling round to the nozzle on the right
                c.drawRoundRect(RectF(22f, 20f, 42f, 54f), 3f, 3f, w)
                c.drawRect(RectF(26f, 24f, 38f, 33f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                c.drawRect(RectF(19f, 51f, 45f, 55f), w)
                c.drawPath(Path().apply { moveTo(42f, 28f); lineTo(48f, 28f); lineTo(50f, 33f); lineTo(50f, 46f); quadTo(50f, 50f, 46.5f, 50f); quadTo(44f, 50f, 44f, 46f); lineTo(44f, 38f) },
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND })
            }
            1 -> c.drawPath(Path().apply { moveTo(40f, 15f); lineTo(23f, 40f); lineTo(34f, 40f); lineTo(30f, 57f); lineTo(49f, 31f); lineTo(38f, 31f); close() }, w)
            else -> {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 40f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
                c.drawText("P", cx, cx + 14f, tp)
            }
        }
        return bmp
    }

    private var roadsAt = 0L
    private var roadsQuerying = false

    /** Reads the roads on screen (every few seconds at most, in the background), for snapping your position to the road. */
    private fun refreshRoads() {
        // (the map on screen has none of this one's layers to ask: its roads come through [roadsFromMirror], and an empty answer here wiped them)
        if (mirror != null) return
        val st = style ?: return
        if (roadsQuerying || !canQuery() || !st.styleLayerExists("dl-roadq")) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - roadsAt < 4000L) return
        if ((try { camState().zoom } catch (e: Throwable) { 0.0 }) < 15.0) return
        roadsAt = now; roadsQuerying = true
        query(RectF(0f, 0f, mapView.width.toFloat(), mapView.height.toFloat()), listOf("dl-roadq")) { feats ->
            roadsQuerying = false
            if (feats != null) rememberRoads(feats)
        }
    }

    // ---- street lamps: real 3D lamp posts (the lamp model in assets/models), their lamps lit at night ----
    //
    // Where they stand: the lamps surveyed in OpenStreetMap (the offline pack's lamps.tsv). Where nobody has mapped any (most of
    // the UK), lamps are placed along the streets on screen instead, a set distance apart at the kerb, arm over the road. Shown by
    // day and night (only lit at night), from zoom 15. Settings > On the map > Street lamps shows what they're doing.

    /** Settings > On the map > Street lamps at night. */
    var lampsOn = true
        private set
    /** How far apart lamps are placed along streets with no mapped lamps, in metres (Settings > Street lamp spacing). */
    var lampGap = 40.0
        private set
    /** What the lamps are doing now, for Settings. */
    @Volatile var lampStage = "waiting for the map"
    /** Real lamps and lit / unlit roads from OpenStreetMap online (never in offline mode: OsmLamps checks). */
    @Volatile var lampsOsmOn = true
    fun lampInfo(): String = if (!lampsOn) "off" else lampStage

    /** Streets lamps stand along (not motorways or tunnels), from the last look at the roads on screen. */
    @Volatile private var lampRoads: List<List<Point>> = emptyList()
    /**
     * Where the built-up places are, for guessed lamps: 200 m squares with at least 5 side streets in and around them (a town or
     * village, not a country road with a lane or two off it). Guessed lamps go only there, or on roads OpenStreetMap marks lit; real
     * mapped lamps show wherever they are (TheHairforce, #633). [cos] is the one the squares were cut with; null: not known (all
     * roads count, as before).
     */
    private class Town(val cos: Double, val cells: Set<Long>)
    @Volatile private var lampTown: Town? = null
    @Volatile private var lampRoadsNew = false
    private var lampsCentre: LL? = null
    private var lampsAt = 0L
    @Volatile private var lampsBusy = false
    private val lampExec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "lamps").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    fun lampsEnabled(on: Boolean) {
        if (on == lampsOn) return
        lampsOn = on; lampsCentre = null
        main0.post { if (style != null) reinstall(); pushAllFurn() }
    }

    fun applyLampGap(m: Double) {
        if (m == lampGap) return
        lampGap = m.coerceIn(10.0, 200.0); lampsCentre = null
        main0.post { refreshLamps(true) }
    }

    private fun installLamps(st: Style) {
        lampsCentre = null
        if (!lampsOn) { lampStage = "off"; return }
        Furniture.addModels(st)
        val night = litNight
        addS(st, GeoJsonSource.Builder("dl-lamps").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-lamp-pools").featureCollection(empty()).build())
        // at night, a soft warm pool of light on the road under each lamp (about 9 m across, growing with the map as you zoom)
        if (night) addL(st, CircleLayer("dl-lamp-pool", "dl-lamp-pools").inSlot(MID)
            .circleRadius(zoomed(2.0, 15 to 5.5, 22 to 5.5 * 128)).circleBlur(1.0).circleColor("#FFD9A0").circleOpacity(0.38)
            .circlePitchAlignment(CirclePitchAlignment.MAP).circlePitchScale(CirclePitchScale.MAP).circleEmissiveStrength(1.0).minZoom(15.0))
        // the lamp post itself, and its lamp (lit up at night)
        addL(st, Furniture.layer("dl-lamp-post", "dl-lamps", Furniture.LAMP, if (night) 0.3 else 0.0, 15.0, lampSize()).inSlot(MID))
        addL(st, Furniture.layer("dl-lamp-light", "dl-lamps", Furniture.LAMP_LENS, if (night) 1.0 else 0.15, 15.0, lampSize()).inSlot(MID))
        lampStage = "waiting for the map"
        main0.postDelayed({ refreshLamps(true) }, 300L)
    }

    // ---- the 3D buildings rising out of the ground when the map opens or 3D buildings are switched on (OpenStreetMap map) ----
    private var riseToken = 0

    /** A short one-off rise, about a second, on the Full map of a strong device only; the height is set in a few steps (not every frame). */
    private fun riseBuildings() {
        if (!isOsmMap() || satellite || lite || !buildings3d || !DeviceClass.strong()) return
        val st = style ?: return
        val l = (try { st.getLayer("building-3d") } catch (e: Throwable) { null }) as? FillExtrusionLayer ?: return
        val z = try { camState().zoom } catch (e: Throwable) { return }
        if (z < 14.5) return                         // (nothing to see yet: they rise as you zoom in)
        val token = ++riseToken
        val steps = 8
        for (i in 0..steps) {
            main0.postDelayed({
                if (token != riseToken || destroyed || style !== st) return@postDelayed
                val t = i / steps.toDouble()
                val f = 1 - (1 - t) * (1 - t) * (1 - t)       // fast at first, then settling
                try { l.fillExtrusionHeight(Expression.fromRaw(OsmStyle.buildingHeight(if (i == steps) 1.0 else Math.max(0.02, f)).toString())) } catch (e: Throwable) { }
            }, i * 110L)
        }
    }

    /** Settings > Soft rounded buildings (the OpenStreetMap map): rounded building corners with a deeper soft shade. */
    @Volatile private var softBuildings = true
    fun softBuildingsEnabled(on: Boolean) {
        if (on == softBuildings) return
        softBuildings = on
        main0.post { val st = style; if (st != null && ownLookMap()) tomTomLook(st) }
    }

    // ---- 3D scenery on the OpenStreetMap map: mapped trees and well-known buildings as small 3D models ----
    private val treeSize = arrayOf(15.5 to 2.6, 16.0 to 2.0, 17.0 to 1.4, 18.0 to 1.1, 19.0 to 1.0, 20.0 to 1.0)
    private val treeScale = doubleArrayOf(0.9, 1.2, 1.0)
    private var sceneryCentre: LL? = null
    /** The filter now on the map's own building layers that hides the blocks drawn as real landmark shapes (null: none). */
    private var lmHideApplied: String? = null
    private var sceneryAt = 0L
    @Volatile private var sceneryBusy = false
    @Volatile private var sceneryOn = false
    private val sceneryExec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "scenery").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    /** What the scenery is doing now, for Settings. */
    @Volatile var sceneryStage = "waiting for the map"
    fun sceneryInfo(): String = sceneryStage

    private fun installScenery(st: Style) {
        sceneryCentre = null
        sceneryOn = false
        sceneryStage = if (!isOsmMap()) "only on the OpenStreetMap map" else if (satellite) "not on satellite" else if (lite) "needs the Full map detail" else "waiting for the map"
        // (only on the app's own OpenStreetMap map, and not on the lighter map details, which have less to draw with)
        if (!isOsmMap() || satellite || lite) return
        try {
            for ((id, f) in listOf("dl-m-tree" to "tree", "dl-m-pine" to "tree_pine"))
                if (!st.hasStyleModel(id)) st.addStyleModel(id, "asset://models/$f.glb")
            addS(st, GeoJsonSource.Builder("dl-trees").featureCollection(empty()).build())
            // landmarks drawn from their real mapped shape (walls and roofs as blocks), where OpenStreetMap has it; the rest use a model
            addS(st, GeoJsonSource.Builder("dl-lmshapes").featureCollection(empty()).build())
            addL(st, FillExtrusionLayer("dl-lm-shapes", "dl-lmshapes").inSlot(MID).minZoom(14.5)
                .fillExtrusionColor(Expression.fromRaw(OsmStyle.extrusionColourJson(nightStyle))).fillExtrusionHeight(Expression.get("h")).fillExtrusionBase(Expression.get("b"))
                .fillExtrusionOpacity(1.0).fillExtrusionVerticalGradient(true))
            lmHideApplied = null
            val z = try { camState().zoom } catch (e: Throwable) { 16.0 }
            val ts = Furniture.sizeAt(treeSize, z)
            for (v in 0..2) addL(st, Furniture.layer("dl-tree-$v", "dl-trees", if (v == 2) "dl-m-pine" else "dl-m-tree", 0.0, 15.5, ts * treeScale[v])
                .filter(Expression.eq(Expression.get("v"), Expression.literal(v.toLong()))).inSlot(MID))
            sceneryOn = true
            main0.postDelayed({ refreshScenery(true) }, 400L)
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "scenery", e) }
    }

    /** Leaves the map's own blocks for the landmark parts drawn here out of its building layers ([filter] null: shows them all again). */
    private fun applyLmHide(filter: String?) {
        if (filter == lmHideApplied) return
        val st = style ?: return
        lmHideApplied = filter
        for (id in listOf("building-3d")) {
            try {
                if (!st.styleLayerExists(id)) continue
                val l = st.getLayer(id) as? FillExtrusionLayer ?: continue
                if (filter != null) l.filter(Expression.fromRaw(filter)) else l.filter(Expression.literal(true))
            } catch (e: Throwable) { android.util.Log.w("MapBinding", "landmark hide", e) }
        }
    }

    /** Called when the Trees or 3D landmarks switch changes. */
    private fun sceneryChanged() { sceneryCentre = null; main0.post { refreshScenery(true) } }

    private fun refreshScenery(force: Boolean = false) {
        if (!sceneryOn || sceneryBusy) return
        val st = style ?: return
        if (!st.styleSourceExists("dl-trees")) return
        val wantTrees = treesOn; val wantLms = landmarksOn && buildings3d
        val cam = try { camState() } catch (e: Throwable) { return }
        val c = LL(cam.center.latitude(), cam.center.longitude())
        val last = sceneryCentre
        if (!wantTrees && !wantLms) {
            sceneryStage = "off"
            if (last != null || force) { sceneryCentre = null; srcM("dl-trees")?.featureCollection(empty()) }
            return
        }
        if (cam.zoom < 14.0) { sceneryStage = "zoom in closer to see them"; return }
        val now = android.os.SystemClock.uptimeMillis()
        if (!(force || last == null || Geo.dist(last, c) > 150.0) || now - sceneryAt < 1500L) return
        sceneryBusy = true; sceneryAt = now; sceneryCentre = c
        val maxTrees = if (DeviceClass.strong()) 500 else 220
        try {
            sceneryExec.execute {
                try {
                    val dLat = 0.02; val dLon = dLat / Math.cos(Math.toRadians(c.lat))
                    val areas = OsmScenery.around(ctx, c.lat - dLat, c.lon - dLon, c.lat + dLat, c.lon + dLon) { main0.post { sceneryCentre = null; refreshScenery(true) } }
                    val kx = 111320.0 * Math.cos(Math.toRadians(c.lat)); val ky = 111320.0
                    val trees = ArrayList<Feature>()
                    if (wantTrees) {
                        // the nearest trees within about 600 m
                        val near = ArrayList<DoubleArray>()
                        for (a in areas) {
                            var i = 0
                            while (i + 1 < a.trees.size) {
                                val dx = (a.trees[i + 1] - c.lon) * kx; val dy = (a.trees[i] - c.lat) * ky
                                val d2 = dx * dx + dy * dy
                                if (d2 < 600.0 * 600.0) near += doubleArrayOf(a.trees[i], a.trees[i + 1], d2)
                                i += 2
                            }
                        }
                        near.sortBy { it[2] }
                        for (t in near.take(maxTrees)) {
                            val h = ((t[0] * 7919.0 + t[1] * 104729.0) * 1000.0).toLong()
                            val f = Furniture.point(t[0], t[1], Math.abs(h % 360).toDouble())
                            f.addNumberProperty("v", Math.abs(h / 7 % 10).let { if (it < 4) 0 else if (it < 8) 1 else 2 })
                            trees += f
                        }
                    }
                    var shapes: LandmarkShapes.Result? = null
                    var shaped = 0
                    if (wantLms) {
                        val all = areas.flatMap { a -> a.landmarks.mapIndexed { i, l -> Pair(l, a.details[i]) } }.sortedBy { Geo.dist(LL(it.first[0], it.first[1]), c) }.take(14)
                        val drawn = ArrayList<List<DoubleArray>>()
                        for ((_, parts) in all) {
                            // (only its real mapped shape; with none mapped, nothing is drawn)
                            if (parts != null && LandmarkShapes.usable(parts)) drawn += parts
                        }
                        shaped = drawn.size
                        if (drawn.isNotEmpty()) shapes = LandmarkShapes.build(drawn)
                    }
                    sceneryStage = if (areas.isEmpty()) "loading from OpenStreetMap" else "${trees.size} trees, $shaped landmarks drawn from their mapped shape (trees show from zoom 15.5)"
                    val shapeFc = try { shapes?.let { FeatureCollection.fromJson(it.geoJson) } } catch (e: Throwable) { null }
                    main0.post {
                        sceneryBusy = false
                        if (destroyed) return@post
                        srcM("dl-trees")?.featureCollection(FeatureCollection.fromFeatures(trees))
                        srcM("dl-lmshapes")?.featureCollection(shapeFc ?: empty())
                        applyLmHide(if (shapeFc != null) shapes?.hideFilter else null)
                    }
                } catch (e: Throwable) {
                    android.util.Log.w("MapBinding", "scenery", e)
                    main0.post { sceneryBusy = false }
                }
            }
        } catch (e: Throwable) { sceneryBusy = false }
    }

    /** Looks for the lamps round the middle of the screen again once you've moved on a bit (the work is done in the background). */
    /** The second map's middle and zoom, when it last gave its roads (the lamps are placed round it, as this map is hidden). */
    private var mirLampAt: LL? = null; private var mirLampZoom = 0.0
    private fun refreshLamps(force: Boolean = false) {
        if (lampsBusy) return
        val st = style ?: return
        val wantLamps = lampsOn && st.styleSourceExists("dl-lamps")
        val wantLights = signalsOn && st.styleSourceExists("dl-signals-near")
        if (!wantLamps && !wantLights) return
        val ml = if (mirror != null) mirLampAt else null
        val cam = if (ml != null) null else try { camState() } catch (e: Throwable) { return }
        val camZoom = cam?.zoom ?: (mirLampZoom - mirrorZoomShift)
        if (camZoom < 14.0) { if (wantLamps) lampStage = "zoom in closer to see them"; return }
        val c = ml ?: LL(cam!!.center.latitude(), cam.center.longitude())
        val now = android.os.SystemClock.uptimeMillis()
        val last = lampsCentre
        val again = force || lampRoadsNew || last == null || Geo.dist(last, c) > 120.0
        if (!again || now - lampsAt < 1200L) return
        lampsBusy = true; lampsAt = now; lampsCentre = c; lampRoadsNew = false
        val roads = lampRoads; val gap = lampGap; val night = litNight
        try {
            lampExec.execute {
                try {
                    val (posts, pools, note) = if (wantLamps) placeLamps(c, roads, gap) else Triple(emptyList(), emptyList(), "off")
                    if (wantLamps) lampStage = note
                    val lights = if (wantLights) nearLights(c) else emptyList()
                    main0.post {
                        lampsBusy = false
                        if (destroyed) return@post
                        if (wantLamps) {
                            srcM("dl-lamps")?.featureCollection(FeatureCollection.fromFeatures(posts))
                            if (night) srcM("dl-lamp-pools")?.featureCollection(FeatureCollection.fromFeatures(pools))
                        }
                        if (wantLights) {
                            srcM("dl-signals-near")?.featureCollection(FeatureCollection.fromFeatures(lights))
                            nearLightPts = lights.mapNotNull { f -> (f.geometry() as? Point)?.let { LL(it.latitude(), it.longitude()) } }
                        }
                    }
                } catch (e: Throwable) {
                    lampStage = "error: ${e.javaClass.simpleName} ${e.message ?: ""}".take(120)
                    main0.post { lampsBusy = false }
                }
            }
        } catch (e: Throwable) { lampsBusy = false }
    }

    /**
     * Where the lamps go round [c] (about 900 m each way): the mapped ones, each with its arm turned over the nearest street; and,
     * if the area has hardly any mapped, lamps every [gap] metres along the streets on screen, at the left kerb, arm over the road.
     * The nearest 90 are kept. Returns the posts, the light pools under their lamps, and a line for Settings.
     */
    /** The 200 m square [lat], [lon] is in (see [lampTown]). */
    private fun townCell(lat: Double, lon: Double, cos: Double): Long =
        Math.floor(lat * 111320.0 / 200.0).toLong() * 1000003L + Math.floor(lon * 111320.0 * cos / 200.0).toLong()

    private fun placeLamps(c: LL, roads: List<List<Point>>, gap: Double): Triple<List<Feature>, List<Feature>, String> {
        val dLat = 0.008; val dLon = dLat / Math.cos(Math.toRadians(c.lat))
        val packed = if (OfflineRouter.hasLamps(ctx)) OfflineRouter.lamps(ctx, c.lat - dLat, c.lon - dLon, c.lat + dLat, c.lon + dLon, maxTiles = 64) else emptyList()
        // OpenStreetMap online for the same area (without an offline pack too): its lamps, and the roads it says are lit or unlit.
        // Not there yet: fetched in the background and the lamps placed again when it arrives
        val areas = if (lampsOsmOn) OsmLamps.around(ctx, c.lat - dLat, c.lon - dLon, c.lat + dLat, c.lon + dLon) {
            main0.post { lampsCentre = null; refreshLamps(true) }
        } else emptyList()
        val kx = 111320.0 * Math.cos(Math.toRadians(c.lat)); val ky = 111320.0
        // every mapped lamp once (the pack and the online list overlap), within the area
        val mapped = ArrayList<DoubleArray>()
        run {
            val seen = HashSet<Long>()
            fun add(q: DoubleArray) {
                if (Math.abs(q[0] - c.lat) > dLat || Math.abs(q[1] - c.lon) > dLon) return
                if (seen.add(Math.floor(q[0] * ky / 3.0).toLong() * 1000003L + Math.floor(q[1] * kx / 3.0).toLong())) mapped += q
            }
            packed.forEach { add(it) }
            for (a in areas) a.lamps.forEach { add(it) }
        }
        // spots: lat, lon, bearing of the arm
        val spots = ArrayList<DoubleArray>()
        val near = mapped.sortedBy { Geo.dist(LL(it[0], it[1]), c) }.take(90)
        for (q in near) spots += doubleArrayOf(q[0], q[1], armTowardsRoad(q[0], q[1], roads))
        // where lamps are mapped thoroughly (a city that's had its lamp list added), guessed ones only go on roads marked lit that
        // have no mapped lamp near; elsewhere on any road not marked unlit, away from the mapped ones
        val thorough = mapped.size >= 40
        val clearOf = if (thorough) 45.0 else 28.0
        // the mapped lamps and the lit / unlit roads in a grid of 30 m squares, to look up quickly
        val cellM = 30.0
        fun cell(lat: Double, lon: Double) = Math.floor(lat * ky / cellM).toLong() * 1000003L + Math.floor(lon * kx / cellM).toLong()
        val lampGrid = HashMap<Long, MutableList<DoubleArray>>()
        for (q in mapped) lampGrid.getOrPut(cell(q[0], q[1])) { ArrayList() } += q
        // each road piece as lit flag, then the two ends (x, y in metres)
        val litGrid = HashMap<Long, MutableList<DoubleArray>>()
        var litWays = 0
        for (a in areas) for ((lit, g) in a.ways) {
            litWays++
            var i = 0
            while (i + 3 < g.size) {
                val ax = g[i + 1] * kx; val ay = g[i] * ky; val bx = g[i + 3] * kx; val by = g[i + 2] * ky
                val piece = doubleArrayOf(if (lit) 1.0 else 0.0, ax, ay, bx, by)
                // filed under every square the piece passes through (pieces are short; long ones are sampled)
                val len = Math.hypot(bx - ax, by - ay)
                val n = Math.max(1, Math.ceil(len / cellM).toInt())
                val keys = HashSet<Long>()
                for (t in 0..n) keys += cell((g[i] + (g[i + 2] - g[i]) * t / n), (g[i + 1] + (g[i + 3] - g[i + 1]) * t / n))
                for (kk in keys) litGrid.getOrPut(kk) { ArrayList() } += piece
                i += 2
            }
        }
        fun cellsNear(grid: HashMap<Long, MutableList<DoubleArray>>, lat: Double, lon: Double): List<DoubleArray> {
            val ci = Math.floor(lat * ky / cellM).toLong(); val cj = Math.floor(lon * kx / cellM).toLong()
            val out = ArrayList<DoubleArray>()
            for (di in -1L..1L) for (dj in -1L..1L) grid[(ci + di) * 1000003L + (cj + dj)]?.let { out += it }
            return out
        }
        /** OpenStreetMap's word on the road at this point: true lit, false unlit, null not said (nearest marked road within 12 m). */
        fun litAt(lat: Double, lon: Double): Boolean? {
            val px = lon * kx; val py = lat * ky
            var best = 12.0; var res: Boolean? = null
            for (q in cellsNear(litGrid, lat, lon)) {
                val dx = q[3] - q[1]; val dy = q[4] - q[2]
                val l2 = dx * dx + dy * dy
                val t = if (l2 < 1e-6) 0.0 else (((px - q[1]) * dx + (py - q[2]) * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(px - (q[1] + dx * t), py - (q[2] + dy * t))
                if (d < best) { best = d; res = q[0] > 0.5 }
            }
            return res
        }
        fun mappedNear(lat: Double, lon: Double): Boolean = cellsNear(lampGrid, lat, lon).any { Geo.dist(LL(it[0], it[1]), LL(lat, lon)) < clearOf }
        // every street piece on screen in the same 30 m squares, so a placed lamp can be kept off the carriageway: at the left kerb
        // of one road it could stand on another (the other half of a dual carriageway, a side road at a junction), which showed as
        // lamps in the middle of the road (ChrisSantosGarage, #296)
        val roadGrid = HashMap<Long, MutableList<DoubleArray>>()
        for (line in roads) for (i in 0 until line.size - 1) {
            val a = line[i]; val b = line[i + 1]
            val piece = doubleArrayOf(a.longitude() * kx, a.latitude() * ky, b.longitude() * kx, b.latitude() * ky)
            val len = Math.hypot(piece[2] - piece[0], piece[3] - piece[1])
            val n = Math.max(1, Math.ceil(len / cellM).toInt())
            val keys = HashSet<Long>()
            for (t in 0..n) keys += cell(a.latitude() + (b.latitude() - a.latitude()) * t / n, a.longitude() + (b.longitude() - a.longitude()) * t / n)
            for (kk in keys) roadGrid.getOrPut(kk) { ArrayList() } += piece
        }
        /** How far [lat], [lon] is from the middle of the nearest street on screen (up to 30 m). */
        fun roadGap(lat: Double, lon: Double): Double {
            val px = lon * kx; val py = lat * ky
            var best = 30.0
            for (q in cellsNear(roadGrid, lat, lon)) {
                val dx = q[2] - q[0]; val dy = q[3] - q[1]
                val l2 = dx * dx + dy * dy
                val t = if (l2 < 1e-6) 0.0 else (((px - q[0]) * dx + (py - q[1]) * dy) / l2).coerceIn(0.0, 1.0)
                best = minOf(best, Math.hypot(px - (q[0] + dx * t), py - (q[1] + dy * t)))
            }
            return best
        }
        var skippedUnlit = 0; var skippedRural = 0
        val town = lampTown
        if (roads.isNotEmpty()) {
            val taken = HashSet<Long>()
            val cell = Math.max(8.0, gap * 0.6)
            fun key(lat: Double, lon: Double) = Math.floor(lat * 111320.0 / cell).toLong() * 1000003L + Math.floor(lon * 111320.0 * Math.cos(Math.toRadians(lat)) / cell).toLong()
            for (q in spots) taken += key(q[0], q[1])
            for (line in roads) {
                if (line.size < 2) continue
                var carry = gap / 2
                for (i in 0 until line.size - 1) {
                    val a = line[i]; val b = line[i + 1]
                    val ax = a.longitude() * kx; val ay = a.latitude() * ky
                    val bx = b.longitude() * kx; val by = b.latitude() * ky
                    val len = Math.hypot(bx - ax, by - ay)
                    if (len < 0.5) continue
                    var d = carry
                    while (d <= len) {
                        val t = d / len
                        val lat = a.latitude() + (b.latitude() - a.latitude()) * t
                        val lon = a.longitude() + (b.longitude() - a.longitude()) * t
                        d += gap
                        val lit = litAt(lat, lon)
                        if (lit == false || (thorough && lit != true)) { skippedUnlit++; continue }
                        // (out in the country, only on a road marked lit)
                        if (lit != true && town != null && townCell(lat, lon, town.cos) !in town.cells) { skippedRural++; continue }
                        if (mappedNear(lat, lon)) continue
                        val dir = Math.toDegrees(Math.atan2(bx - ax, by - ay))
                        // at the left kerb, about 5.5 m from the middle of the road, arm reaching back over it
                        val at = Furniture.offset(LL(lat, lon), dir - 90.0, 5.5)
                        // (not where it would stand in another road: within 4.5 m of any street's middle, its own included)
                        if (roadGap(at.lat, at.lon) < 4.5) continue
                        if (taken.add(key(at.lat, at.lon)) && Geo.dist(at, c) < 900.0) spots += doubleArrayOf(at.lat, at.lon, dir + 90.0)
                    }
                    carry = d - len
                }
            }
        }
        val kept = spots.sortedBy { Geo.dist(LL(it[0], it[1]), c) }.take(90)
        val posts = kept.map { Furniture.point(it[0], it[1], it[2]) }
        // the lamp hangs about 2.5 m out along the arm
        val pools = kept.map { val h = Furniture.offset(LL(it[0], it[1]), it[2], 2.5); Feature.fromGeometry(Point.fromLngLat(h.lon, h.lat)) }
        val realShown = minOf(kept.size, near.size)
        val placedOnRoads = kept.size - realShown
        val litNote = (if (litWays > 0) ", $litWays roads marked lit or unlit" + (if (skippedUnlit > 0) " (dark ones left dark)" else "") else "") +
            (if (skippedRural > 0) ", none guessed out of town" else "")
        val note = when {
            kept.isEmpty() && roads.isEmpty() -> "no streets read from the map here yet"
            kept.isEmpty() -> "none here" + litNote
            mapped.isNotEmpty() -> "${kept.size} shown: $realShown mapped in OpenStreetMap, $placedOnRoads placed along the streets$litNote"
            else -> "${kept.size} placed along the streets (none mapped here)$litNote"
        }
        return Triple(posts, pools, note)
    }

    /**
     * The traffic lights round [c] from the offline pack's list (the ones not already shown on your route): each at the left kerb of
     * the road it stands on, facing the traffic coming up to it. The nearest 60.
     */
    private fun nearLights(c: LL): List<Feature> {
        if (!OfflineRouter.hasSignals(ctx)) return emptyList()
        val dLat = 0.008; val dLon = dLat / Math.cos(Math.toRadians(c.lat))
        val pts = OfflineRouter.lamps(ctx, c.lat - dLat, c.lon - dLon, c.lat + dLat, c.lon + dLon, file = "signals.tsv", maxTiles = 64)
        val onRoute = signalKept
        val out = ArrayList<Feature>()
        // one light for each junction, the nearest to you: the one on the far side is the oncoming traffic's (#821)
        val from = me?.takeIf { Geo.dist(it, c) < 800.0 } ?: c
        val taken = ArrayList<LL>()
        for (q in pts.sortedBy { Geo.dist(LL(it[0], it[1]), from) }) {
            val p = LL(q[0], q[1])
            if (onRoute.any { Geo.dist(it, p) < 45.0 } || taken.any { Geo.dist(it, p) < 40.0 }) continue
            taken += p
            // (the road isn't known when the map hasn't shown it close up yet: the light then stands where it's mapped, facing north)
            val dir = roadDirAt(p)?.let { (d, oneway) -> SignalFacing.dir(d, oneway, me?.let { Geo.bearing(it, p) }) }
            val at = if (dir != null) kerb(p, dir, 4.5) else p
            out += Furniture.point(at.lat, at.lon, dir ?: 0.0)
            if (out.size >= 60) break
        }
        return out
    }

    /** The direction of the road at [p] (within 15 m) and whether it's one-way (then it's the way it's driven), from the roads last read off the map, or null. */
    private fun roadDirAt(p: LL): Pair<Double, Boolean>? {
        val k = Math.cos(Math.toRadians(p.lat)) * 111320.0; val k2 = 110574.0
        var bd = 15.0; var dir: Pair<Double, Boolean>? = null
        for (rp in roadInfo) {
            val pts = rp.pts
            for (i in 0 until pts.size - 1) {
                val ax = (pts[i].longitude() - p.lon) * k; val ay = (pts[i].latitude() - p.lat) * k2
                val bx = (pts[i + 1].longitude() - p.lon) * k; val by = (pts[i + 1].latitude() - p.lat) * k2
                if ((ax > bd && bx > bd) || (ax < -bd && bx < -bd) || (ay > bd && by > bd) || (ay < -bd && by < -bd)) continue
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d < bd) { bd = d; dir = Math.toDegrees(Math.atan2(dx, dy)) to (rp.oneway == true) }
            }
        }
        return dir
    }

    /** The way a mapped lamp's arm points: towards the nearest street within 25 m (else north). */
    private fun armTowardsRoad(lat: Double, lon: Double, roads: List<List<Point>>): Double {
        val k = Math.cos(Math.toRadians(lat)) * 111320.0; val k2 = 111320.0
        var bd = 25.0; var bx = 0.0; var by = 0.0; var found = false
        for (pts in roads) for (i in 0 until pts.size - 1) {
            val ax = (pts[i].longitude() - lon) * k; val ay = (pts[i].latitude() - lat) * k2
            val cx = (pts[i + 1].longitude() - lon) * k; val cy = (pts[i + 1].latitude() - lat) * k2
            if ((ax > bd && cx > bd) || (ax < -bd && cx < -bd) || (ay > bd && cy > bd) || (ay < -bd && cy < -bd)) continue
            val dx = cx - ax; val dy = cy - ay
            val l2 = dx * dx + dy * dy
            if (l2 < 0.01) continue
            val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
            val px = ax + dx * t; val py = ay + dy * t
            val d = Math.hypot(px, py)
            if (d < bd && d > 0.3) { bd = d; bx = px; by = py; found = true }
        }
        return if (found) Math.toDegrees(Math.atan2(bx, by)) else 0.0
    }






    // ---- traffic lights (OpenStreetMap), fetched along the whole route (ahead first) so every light on it shows at any zoom ----
    var signalsOn = true
    @Volatile private var signalPts: List<LL> = emptyList()
    @Volatile private var signalErr = ""
    @Volatile private var signalStage = "not started"
    @Volatile private var signalToken = 0
    @Volatile private var signalBusy = false
    private var sigRoute: List<LL>? = null
    /** Every light found so far (kept across reroutes, so a new route only fetches the roads not already covered). */
    private val sigAll = LinkedHashMap<Long, LL>()
    /** Small grid cells (about 20 m) of road that have already been searched for lights. */
    private val sigCovered = HashSet<Long>()
    private val sigLock = Any()
    /** Speed cameras found along the route by the same search (the engine turns them into alerts and map badges). */
    private val camAll = LinkedHashMap<Long, LL>()
    /** Gets every speed camera found along routes so far, each time more arrive. */
    var onRouteCameras: ((List<LL>) -> Unit)? = null

    /** One line for the settings page: how many lights are known and whether the last fetch worked. */
    fun signalInfo(): String {
        if (!signalsOn) return "off"
        if (main.size < 2) return "no route (lights only show on your route)"
        val onR = signalShown
        return "$onR on the drawn route, ${signalPts.size} found along it" + (if (signalErr.isNotEmpty()) ", last error: $signalErr" else "") + ", status: $signalStage"
    }

    /** A short version for the performance meter. */
    fun signalShort(): String {
        if (!signalsOn) return "off"
        if (main.size < 2) return "no route"
        val onR = signalShown
        return "$onR shown/${signalPts.size} found" + (if (signalErr.isNotEmpty()) " ($signalErr)" else "") + " · $signalStage"
    }

    fun signalsEnabled(on: Boolean) {
        signalsOn = on
        // (the search along the route carries on either way: it also finds the speed cameras)
        pushSignals()
        if (!on) try { srcM("dl-signals-near")?.featureCollection(empty()) } catch (e: Throwable) { }
        else main0.post { lampsCentre = null; refreshLamps(true) }
    }

    /**
     * A traffic light the way Google Maps draws them on your route: a small, upright, dark-grey light with a crisp white outline,
     * a soft shadow and three little lamps (red, amber, green), sitting right on the road. Drawn at 3x and shown small.
     */
    private fun signalBitmap(): Bitmap {
        val s = 3f
        val bmp = Bitmap.createBitmap((30 * s).toInt(), (52 * s).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(s, s)
        val outer = RectF(4f, 3f, 26f, 47f)
        // shadow just below, then the white outline, then the dark body
        c.drawRoundRect(RectF(outer.left, outer.top + 2f, outer.right, outer.bottom + 2f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40000000 })
        c.drawRoundRect(outer, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        val inner = RectF(outer.left + 2.2f, outer.top + 2.2f, outer.right - 2.2f, outer.bottom - 2.2f)
        c.drawRoundRect(inner, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3C4043.toInt() })
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = (outer.left + outer.right) / 2f
        val r = 4.2f
        dot.color = 0xFFEA4335.toInt(); c.drawCircle(cx, 13.5f, r, dot)
        dot.color = 0xFFFBBC04.toInt(); c.drawCircle(cx, 25f, r, dot)
        dot.color = 0xFF34A853.toInt(); c.drawCircle(cx, 36.5f, r, dot)
        return bmp
    }

    // only the lights on the road you are following are drawn: the route is turned into a grid of small cells, each knowing which
    // bits of the route pass through it, so finding the route near a light is a quick look at its own and neighbouring cells
    private var cellsFor: List<LL>? = null
    private val routeCells = HashMap<Long, ArrayList<Int>>()
    private fun cellKey(lat: Double, lon: Double) = Math.floor(lat / 0.0002).toLong() * 1000003L + Math.floor(lon / 0.0003).toLong()

    private fun rebuildCells(r: List<LL>) {
        routeCells.clear()
        for (i in 0 until r.size - 1) {
            val a = r[i]; val b = r[i + 1]
            val steps = (Geo.dist(a, b) / 15.0).toInt()
            var lastK = Long.MIN_VALUE
            for (k in 0..steps + 1) {
                val t = k / (steps + 1.0)
                val key = cellKey(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                if (key == lastK) continue
                lastK = key
                val l = routeCells.getOrPut(key) { ArrayList(2) }
                if (l.isEmpty() || l[l.size - 1] != i) l.add(i)
            }
        }
        cellsFor = r
    }

    private fun onRoute(p: LL): Boolean {
        val k = cellKey(p.lat, p.lon)
        for (dy in -1..1) for (dx in -1..1) if (routeCells.containsKey(k + dy * 1000003L + dx)) return true
        return false
    }

    private fun signalFeatures(): FeatureCollection {
        val r = main
        signalModels = empty(); signalKept = emptyList()
        if (r.size < 2) return empty()
        if (cellsFor !== r) rebuildCells(r)
        // only lights that stand on the route's own road (within ~18 m of the line), and at each junction only the first one you reach:
        // a junction usually has a light on every arm, but only the one on your approach matters
        val near = signalPts.filter { onRoute(it) }
        if (near.isEmpty()) return empty()
        val cum = DoubleArray(r.size)
        for (i in 1 until r.size) cum[i] = cum[i - 1] + Geo.dist(r[i - 1], r[i])
        val placed = ArrayList<Pair<Double, LL>>()
        val segs = HashSet<Int>()
        signalHeading.clear()
        for (p in near) {
            segs.clear()
            val k = cellKey(p.lat, p.lon)
            for (dy in -1..1) for (dx in -1..1) routeCells[k + dy * 1000003L + dx]?.let { segs.addAll(it) }
            val kx = Math.cos(Math.toRadians(p.lat)) * 111320.0; val ky = 110574.0
            var bd = 18.0; var bo = -1.0; var bi = -1
            for (i in segs) {
                val ax = (r[i].lon - p.lon) * kx; val ay = (r[i].lat - p.lat) * ky
                val bx = (r[i + 1].lon - p.lon) * kx; val by = (r[i + 1].lat - p.lat) * ky
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d < bd) { bd = d; bo = cum[i] + (cum[i + 1] - cum[i]) * t; bi = i }
            }
            if (bo >= 0) { placed += bo to p; signalHeading[p] = Geo.bearing(r[bi], r[bi + 1]) }
        }
        placed.sortBy { it.first }
        val keep = ArrayList<Feature>()
        val keepPts = ArrayList<LL>()
        val models = ArrayList<Feature>()
        var lastOff = -1e9
        for ((off, p) in placed) {
            if (off - lastOff < 70.0) continue   // same junction: keep its first light, not the last one
            lastOff = off
            keep += Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat))
            keepPts += p
            // the 3D light: at your own side's kerb, facing you as you come up to it
            val hd = signalHeading[p]
            if (hd != null && models.size < 400) { val at = kerb(p, hd, 4.5); models += Furniture.point(at.lat, at.lon, hd) }
            if (keep.size >= 3000) break
        }
        signalModels = FeatureCollection.fromFeatures(models)
        signalKept = keepPts
        return FeatureCollection.fromFeatures(keep)
    }

    /** How many lights the last update put on the map (for the settings page and the performance meter, without working it out again). */
    @Volatile private var signalShown = 0

    /** Working out which lights sit on the route is done on its own thread (a long route can have thousands to check). */
    private val signalExec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "lights").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    @Volatile private var signalJob = false
    @Volatile private var signalDirty = false

    private fun pushSignals() {
        if (destroyed) return
        // one at a time; changes that arrive meanwhile are folded into one more pass when it finishes
        if (signalJob) { signalDirty = true; return }
        signalJob = true; signalDirty = false
        val on = signalsOn
        try {
            signalExec.execute {
                val fc = try { if (on) signalFeatures() else empty() } catch (e: Throwable) { empty() }
                main0.post {
                    if (destroyed) { signalJob = false; return@post }
                    try {
                        signalShown = fc.features()?.size ?: 0
                        srcM("dl-signals")?.featureCollection(fc)
                        srcM("dl-signals-m")?.featureCollection(if (on) signalModels else empty())
                        try { onRouteSignals?.invoke(signalKept) } catch (e: Throwable) { }
                    } catch (e: Throwable) { }
                    signalJob = false
                    if (signalDirty) pushSignals()
                }
            }
        } catch (e: Throwable) { signalJob = false }
    }

    /** Called as the map moves: only restarts the search along the route if an earlier one gave up (no signal). */
    private fun refreshSignals() {
        if (signalBusy) return
        val r = sigRoute ?: return
        if (signalErr.isNotEmpty() && android.os.SystemClock.uptimeMillis() - sigFailAt > 30_000L) { sigRoute = null; loadSignalsAlong(r) }
    }
    @Volatile private var sigFailAt = 0L

    /**
     * Finds every traffic light along [route] in the background: the route is cut into stretches of about 20 km (the first one
     * starting where you are), and each is asked for in one go as a corridor 30 m either side of the road. Roads already searched
     * (from an earlier route) are skipped, so a reroute usually needs little or nothing new.
     */
    private fun loadSignalsAlong(route: List<LL>) {
        if (route.size < 2 || route === sigRoute) return
        sigRoute = route
        val token = ++signalToken
        signalBusy = true; signalErr = ""; signalStage = "finding lights along the route…"
        // the cameras are known already with the world list: shown now, not when the first stretch has been searched
        if (SpeedCams.ready) { val c = synchronized(sigLock) { ArrayList(camAll.values) }; main0.post { try { onRouteCameras?.invoke(c) } catch (e: Throwable) { } } }
        Thread {
            try {
                // points every ~50 m along the route
                val pts = ArrayList<LL>()
                pts += route[0]
                var acc = 0.0
                for (i in 1 until route.size) {
                    acc += Geo.dist(route[i - 1], route[i])
                    if (acc >= 50.0 || i == route.size - 1) { pts += route[i]; acc = 0.0 }
                }
                fun cellsAlong(a: LL, b: LL, into: MutableCollection<Long>) {
                    val steps = (Geo.dist(a, b) / 15.0).toInt()
                    for (k in 0..steps + 1) { val t = k / (steps + 1.0); into += cellKey(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t) }
                }
                // stretches of route not searched yet, at most 400 points (~20 km) each
                val chunks = ArrayList<List<LL>>()
                var cur = ArrayList<LL>()
                for (i in pts.indices) {
                    val covered = synchronized(sigLock) { sigCovered.contains(cellKey(pts[i].lat, pts[i].lon)) }
                    if (covered) { if (cur.size >= 2) chunks += cur; cur = ArrayList(); continue }
                    if (cur.isEmpty() && i > 0) cur += pts[i - 1]
                    cur += pts[i]
                    // about 7.5 km per request: long enough to be few requests, short enough for a busy server to manage
                    if (cur.size >= 150) { chunks += cur; cur = arrayListOf(pts[i]) }
                }
                if (cur.size >= 2) chunks += cur
                var usedPack = false
                var n = 0
                // (a stretch that couldn't be searched is tried again later; a later stretch that worked used to clear the error, so
                // the failed one, and its cameras, were never looked for again)
                var anyFailed = false
                for (ch in chunks) {
                    if (token != signalToken) return@Thread
                    n++
                    signalStage = "finding lights along the route ($n of ${chunks.size})…"
                    val cells = HashSet<Long>()
                    for (i in 0 until ch.size - 1) cellsAlong(ch[i], ch[i + 1], cells)
                    var found: List<LL>? = null
                    var foundCams: List<LL> = emptyList()
                    var camsMissed = false
                    // a downloaded area covering this stretch: its traffic lights and cameras, straight from the files
                    // (only when the whole stretch is inside it: one that runs out of the area used to be taken from the files alone, which
                    // have nothing past their edge, so the lights stopped at the edge of the downloaded map, GitHub #601. Such a stretch is
                    // searched online, with the files' lights added)
                    val whole = OfflineRouter.areaFor(ctx, *ch.toTypedArray())
                    val area = whole ?: OfflineRouter.areaFor(ctx, ch[ch.size / 2])
                    val pd = area?.let { OfflineRouter.packDir(ctx, it) }
                    var s0 = 90.0; var n0 = -90.0; var w0 = 180.0; var e0 = -180.0
                    for (p in ch) { s0 = minOf(s0, p.lat); n0 = maxOf(n0, p.lat); w0 = minOf(w0, p.lon); e0 = maxOf(e0, p.lon) }
                    fun fromPack(name: String): List<LL>? {
                        if (pd == null || !java.io.File(pd, name).let { it.exists() && it.length() > 8 }) return null
                        return OfflineRouter.lamps(ctx, s0 - 0.0005, w0 - 0.0005, n0 + 0.0005, e0 + 0.0005, name, pd, 5000).map { a ->
                            LL(a[0], a[1]).also { c -> if (a.size > 2) Overpass.camDir[Overpass.camKey(c)] = a[2] }
                        }
                    }
                    val packLights = fromPack("signals.tsv")
                    // (the world list has the route's cameras already, newer than a downloaded area's)
                    val packCams = if (SpeedCams.ready) emptyList() else fromPack("cameras.tsv")
                    if (whole != null && (packLights != null || packCams != null)) usedPack = true
                    if (whole != null && packLights != null && packCams != null) { found = packLights; foundCams = packCams }
                    else for (attempt in 0 until 5) {
                        if (token != signalToken) return@Thread
                        try {
                            val online = Overpass.routeFeatures(ch, 30)
                            found = if (whole != null) packLights ?: online.first else (online.first + (packLights ?: emptyList())).distinct()
                            foundCams = if (whole != null) packCams ?: online.second else (online.second + (packCams ?: emptyList())).distinct()
                            break
                        } catch (e: Throwable) {
                            signalErr = (e.message ?: e.javaClass.simpleName).take(80)
                            // with the lights from the pack, only the cameras were missing: carry on without them (searched again later)
                            if (packLights != null) { found = packLights; camsMissed = true; break }
                            // a busy server: back off for longer each time (5, 10, 20, 30 s)
                            Thread.sleep(longArrayOf(5000L, 10000L, 20000L, 30000L, 30000L)[attempt])
                        }
                    }
                    if (found == null) { anyFailed = true; sigFailAt = android.os.SystemClock.uptimeMillis(); continue }
                    if (camsMissed) { anyFailed = true; sigFailAt = android.os.SystemClock.uptimeMillis() }
                    // keep only lights near this stretch (the offline search is a box, and the corridor search is a little generous)
                    val keep = found.filter { p ->
                        val k = cellKey(p.lat, p.lon)
                        var hit = false
                        for (dy in -1..1) for (dx in -1..1) if (cells.contains(k + dy * 1000003L + dx)) hit = true
                        hit
                    }
                    val snap: List<LL>
                    val camSnap: List<LL>
                    synchronized(sigLock) {
                        for (p in keep) sigAll[Math.round(p.lat * 1e6) * 1000003L + Math.round(p.lon * 1e6)] = p
                        for (p in foundCams) camAll[Math.round(p.lat * 1e6) * 1000003L + Math.round(p.lon * 1e6)] = p
                        while (camAll.size > 5000) camAll.remove(camAll.keys.first())
                        camSnap = ArrayList(camAll.values)
                        while (sigAll.size > 20000) sigAll.remove(sigAll.keys.first())
                        // (when the cameras couldn't be fetched, the stretch is searched again next time)
                        if (!camsMissed) sigCovered.addAll(cells)
                        if (sigCovered.size > 400_000) sigCovered.clear()
                        snap = ArrayList(sigAll.values)
                    }
                    if (token != signalToken) return@Thread
                    if (!anyFailed) signalErr = ""
                    main0.post {
                        if (token == signalToken) { signalPts = snap; pushSignals() }
                        try { onRouteCameras?.invoke(camSnap) } catch (e: Throwable) { }
                    }
                }
                if (anyFailed && signalErr.isEmpty()) signalErr = "part of the route couldn't be searched"
                val snap = synchronized(sigLock) { ArrayList(sigAll.values) }
                main0.post {
                    if (token == signalToken) {
                        signalPts = snap; pushSignals(); signalBusy = false
                        signalStage = if (signalErr.isEmpty()) "route searched (${if (usedPack) "downloaded area" else Overpass.lastNote})" else "some of the route couldn't be searched, will retry"
                    }
                }
            } catch (e: Throwable) {
                signalErr = "internal: " + (e.message ?: e.javaClass.simpleName).take(60); sigFailAt = android.os.SystemClock.uptimeMillis()
                main0.post { if (token == signalToken) signalBusy = false }
            }
        }.apply { priority = Thread.MIN_PRIORITY; isDaemon = true }.start()
    }








    /** Waze-style arrow: fat rounded chevron, blue fill, thick white outline and a soft shadow. Points up; rotated by heading. */
    private fun arrowBitmap(): Bitmap {
        val n = 128
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path().apply {
            moveTo(64f, 14f)
            quadTo(70f, 14f, 74f, 22f)
            lineTo(100f, 92f)
            quadTo(104f, 104f, 92f, 100f)
            lineTo(64f, 84f)
            lineTo(36f, 100f)
            quadTo(24f, 104f, 28f, 92f)
            lineTo(54f, 22f)
            quadTo(58f, 14f, 64f, 14f)
            close()
        }
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x00000000; style = Paint.Style.FILL; setShadowLayer(10f, 0f, 5f, 0x80000000.toInt())
        }
        c.drawPath(path, shadow)
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 12f; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
        }
        c.drawPath(path, edge)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = android.graphics.LinearGradient(0f, 14f, 0f, 104f, 0xFF3AA0FF.toInt(), 0xFF1263E0.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawPath(path, fill)
        return bmp
    }

    private fun empty() = FeatureCollection.fromFeatures(ArrayList<Feature>())

    // ---- the app's own layers ----
    /** Middle of Standard: above roads, below 3D buildings and labels. Top: above shop labels, below place names. */
    private val MID = "middle"
    private val TOP = "top"

    // layers changed often (every frame or on a timer) are kept, so they don't have to be looked up each time
    private var flowLayer: LineLayer? = null
    private var glowLayer: LineLayer? = null
    private var lanesOnLayer: SymbolLayer? = null

    private fun install(st: Style) {
        val im = theme == "immersive"
        val dayLook = !nightStyle
        bubImgs.clear(); laneImgs.clear()
        // the classic map in the Horizon colours
        // (not the OpenStreetMap map in the Horizon colours: it's drawn in them already, day, dusk and night, see [OsmStyle])
        if (!slotsOn && !osmOwnColours() && (hzFamily() || classicThemed() || recolourBase || (customOn && !isMapboxStyle(wantedStyle)))) try { recolourClassic(st) } catch (e: Throwable) { }
        // TomTom's map: softer buildings, fewer small labels (whatever its colours)
        if (!slotsOn) tomTomLook(st)
        // Standard's newer settings are set once it's loaded (so a style that doesn't know one can't stop the map loading)
        if (!satellite) {
            setBase("show3dObjects", Value.valueOf(buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("show3dTrees", Value.valueOf(treesOn)); setBase("showLandmarkIcons", Value.valueOf(!lite))
            // lane markings, turn arrows, stop lines and 3D overpasses where Mapbox has them (Full 3D only)
            setBase("showHdRoads", Value.valueOf(hdRoadsOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            // detailed building fronts, landmark buildings, footpaths (Settings > Map)
            setBase("show3dFacades", Value.valueOf(facadesOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("show3dLandmarks", Value.valueOf(landmarksOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("showPedestrianRoads", Value.valueOf(pathsOn))
            // your destination's building is lit up in the app's blue as you get close
            setBase("colorBuildingHighlight", Value.valueOf("#7FB3FF"))
        }
        // live traffic on the other roads (Mapbox Traffic): slow, heavy and stopped traffic coloured, and free-flowing roads in
        // green too unless that's switched off (Settings > Map), under the route
        addS(st, VectorSource.Builder("dl-traffic-src").url("mapbox://mapbox.mapbox-traffic-v1").build())
        // The map's first names: on maps with no layer slots (Mapbox's classic maps, as on the driver's display, and the TomTom and
        // OpenStreetMap maps) the traffic, the route and the other lines drawn on the roads go under them, so road names and numbers
        // stay readable on top (on the driver's display the route covered them, zoidbergdk #566). Standard puts them in its slots instead.
        val labelBelow = if (slotsOn) null else try { st.styleLayers.firstOrNull { it.type == "symbol" && !it.id.startsWith("dl-") }?.id } catch (e: Throwable) { null }
        addL(st, LineLayer("dl-traffic", "dl-traffic-src").sourceLayer("traffic").inSlot(MID)
            .filter(trafficFilter())
            .lineColor(Expression.fromRaw("[\"match\",[\"get\",\"congestion\"],\"low\",\"#1EA362\",\"moderate\",\"#F9AB00\",\"heavy\",\"#E8453C\",\"severe\",\"#A51D1D\",\"#F9AB00\"]"))
            .lineWidth(trafficWidth())
            .lineOffset(trafficOffset())
            .lineOpacity(trafficOpacity()).lineEmissiveStrength(1.0)
            .lineCap(LineCap.ROUND).lineJoin(LineJoin.ROUND)
            .minZoom(8.0)
            .visibility(vis(trafficOn && !(routing && hideTraffic))),
            // (the TomTom and OpenStreetMap maps have no layer slots: the traffic went on top of everything, and the green of the
            // free-flowing roads beside a motorway covered their names at night. It goes under the map's first names there.)
            labelBelow)
        addS(st, GeoJsonSource.Builder("dl-alts").featureCollection(empty()).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-live-alts").featureCollection(empty()).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-live-bub").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-route").featureCollection(empty()).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-flow").featureCollection(empty()).lineMetrics(true).build())
        addS(st, GeoJsonSource.Builder("dl-done").featureCollection(empty()).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-dest").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-flags").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-chain").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-chain-line").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-tap").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-jam").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-hazards").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-me").featureCollection(empty()).build())
        // the arrow at the next turn, drawn on the route; no simplification, so small shapes keep their corners
        addS(st, GeoJsonSource.Builder("dl-turn").featureCollection(empty()).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-turn-head").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-roadno").featureCollection(empty()).build())
        addS(st, GeoJsonSource.Builder("dl-lanes").featureCollection(empty()).build())
        // every lane arrow added now in one go (they're small), so nothing new is added to the map as you come up to a junction
        try {
            for (d in listOf("STRAIGHT", "SLIGHT_LEFT", "LEFT", "SHARP_LEFT", "LEFT_U_TURN", "SLIGHT_RIGHT", "RIGHT", "SHARP_RIGHT", "RIGHT_U_TURN"))
                for (on in listOf(true, false)) { val n = "ln-$d-${if (on) 1 else 0}"; addImg(st, n, laneBitmap(d, on, LANE_ARROW_K)); laneImgs.add(n) }
        } catch (e: Throwable) { laneImgs.clear() }
        // lane bands: each lane drawn as a strip along the road before a junction, the lane(s) you need lit, the others dimmed, with dashed dividers
        addS(st, GeoJsonSource.Builder("dl-lane-light").featureCollection(empty()).lineMetrics(true).tolerance(0.1).build())
        addS(st, GeoJsonSource.Builder("dl-lane-go").featureCollection(empty()).lineMetrics(true).tolerance(0.1).build())
        fun ln(id: String, src: String, slot: String = MID) = LineLayer(id, src).inSlot(slot).lineEmissiveStrength(1.0).lineCap(LineCap.ROUND).lineJoin(LineJoin.ROUND)
        // average speed zones on the route: the stretch between the cameras shaded yellow, with dashed yellow edges (under the route)
        addS(st, GeoJsonSource.Builder("dl-avg").featureCollection(keep("dl-avg", FeatureCollection.fromFeatures(avgZoneLines.filter { it.size >= 2 }.map { line(it) }))).build())
        val bandW = zoomed(2.0, 12 to 8.0, 16 to 30.0, 20 to 480.0)
        addL(st, LineLayer("dl-avg-band", "dl-avg").inSlot(MID).lineEmissiveStrength(1.0).lineCap(LineCap.BUTT).lineJoin(LineJoin.ROUND)
            .lineColor("#FFCC00").lineOpacity(if (nightStyle) 0.30 else 0.38).lineWidth(bandW), labelBelow)
        for ((id, side) in listOf("dl-avg-edge-l" to -1.0, "dl-avg-edge-r" to 1.0)) addL(st, LineLayer(id, "dl-avg").inSlot(MID).lineEmissiveStrength(1.0)
            .lineCap(LineCap.BUTT).lineJoin(LineJoin.ROUND).lineColor("#FFCC00").lineOpacity(0.95)
            .lineWidth(zoomed(2.0, 12 to 1.2, 16 to 2.6, 20 to 8.0)).lineDasharray(listOf(3.0, 2.2))
            .lineOffset(zoomed(2.0, 12 to 4.0 * side, 16 to 15.0 * side, 20 to 240.0 * side)), labelBelow)
        // your own speed-check zones: the stretch shaded teal, with a dashed line down it
        addS(st, GeoJsonSource.Builder("dl-myzones").featureCollection(empty()).build())
        addL(st, LineLayer("dl-myzone-band", "dl-myzones").inSlot(MID).lineEmissiveStrength(1.0).lineCap(LineCap.BUTT).lineJoin(LineJoin.ROUND)
            .lineColor("#1FB5A3").lineOpacity(if (nightStyle) 0.34 else 0.40).lineWidth(bandW).minZoom(11.0), labelBelow)
        addL(st, LineLayer("dl-myzone-dash", "dl-myzones").inSlot(MID).lineEmissiveStrength(1.0).lineCap(LineCap.BUTT).lineJoin(LineJoin.ROUND)
            .lineColor(if (nightStyle) "#3FE0CC" else "#0F7F74").lineOpacity(0.95)
            .lineWidth(zoomed(2.0, 12 to 1.2, 16 to 2.6, 20 to 8.0)).lineDasharray(listOf(3.0, 2.2)).minZoom(11.0), labelBelow)
        // zebra crossings on the route: white stripes painted across the road, with Belisha beacons at each side (close in only)
        addImg(st, "dl-zebra", zebraBitmap()); addImg(st, "dl-beacon", beaconBitmap())
        addS(st, GeoJsonSource.Builder("dl-zebras").featureCollection(keep("dl-zebras", FeatureCollection.fromFeatures(zebraFeats()))).build())
        addS(st, GeoJsonSource.Builder("dl-beacons").featureCollection(keep("dl-beacons", FeatureCollection.fromFeatures(beaconFeats()))).build())
        addL(st, SymbolLayer("dl-zebra", "dl-zebras").inSlot(MID).iconImage("dl-zebra").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.MAP).iconRotationAlignment(IconRotationAlignment.MAP).iconRotate(Expression.get("r"))
            // (sized to about 9 m across the road: the picture is 200 px wide, shown at the screen's density)
            // (the picture's own shrink, not the screen's density: on the car screen the two differ, and the stripes came out the wrong size)
            .iconSize(run { val d = imgW["dl-zebra"]?.let { 200.0 / it.coerceAtLeast(1f) } ?: mapView.resources.displayMetrics.density.toDouble(); zoomed(2.0, 16 to 0.06 * d, 20 to 0.96 * d) })
            .iconOpacity(0.92).iconEmissiveStrength(0.8).minZoom(16.0))
        // stop signs on the route: a small badge that stands up at the junction (from zoom 14)
        addImg(st, "dl-stop", stopBitmap())
        addS(st, GeoJsonSource.Builder("dl-stops").featureCollection(keep("dl-stops", FeatureCollection.fromFeatures(stopFeats()))).build())
        addL(st, SymbolLayer("dl-stop", "dl-stops").inSlot(TOP).iconImage("dl-stop").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            .iconSize(sized("dl-stop") { signSize("dl-stop", SIGN_SMALL) }).iconEmissiveStrength(1.0).minZoom(14.0))
        // Give Way signs use the same compact, upright route-marker treatment as STOP signs.
        addImg(st, "dl-giveway", giveWayBitmap())
        addS(st, GeoJsonSource.Builder("dl-giveways").featureCollection(keep("dl-giveways", FeatureCollection.fromFeatures(giveWayFeats()))).build())
        addL(st, SymbolLayer("dl-giveway", "dl-giveways").inSlot(TOP).iconImage("dl-giveway").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            .iconSize(sized("dl-giveway") { signSize("dl-giveway", SIGN_SMALL) }).iconEmissiveStrength(1.0).minZoom(14.0))
        // box junctions (#603): the same small upright badge as the signs
        addImg(st, "dl-box", boxBitmap())
        addS(st, GeoJsonSource.Builder("dl-boxes").featureCollection(keep("dl-boxes", FeatureCollection.fromFeatures(boxFeats()))).build())
        addL(st, SymbolLayer("dl-box", "dl-boxes").inSlot(TOP).iconImage("dl-box").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            .iconSize(sized("dl-box") { signSize("dl-box", SIGN_SMALL) }).iconEmissiveStrength(1.0).minZoom(14.0))
        // (on top of the whole map like the traffic lights, so street names don't cover them, #567)
        addL(st, SymbolLayer("dl-beacon", "dl-beacons").iconImage("dl-beacon").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            // (sized like the stop signs, from the app's own screen scale: a fixed size left them a few pixels across on a sharp
            // phone screen, where the picture is shrunk to the screen's density, so they seemed to be missing, #427. Both poles in one
            // picture, short and set apart, #481.)
            .iconSize(sized("dl-beacon") { signSize("dl-beacon", SIGN_BEACON, fallbackW = 120f, routeMin = false) }).iconEmissiveStrength(1.0).minZoom(14.0))
        // the same beacons as real 3D models (a striped pole with an amber globe), a pole on each kerb; the flat picture above is hidden
        // while they show, and comes back if the map can't load the model
        beacon3dOn = false
        if (!beaconBroken && beacons3dWanted) try {
            val props = HashMap<String, Value>()
            props["type"] = Value("model")
            props["models"] = beaconModels()
            beaconsSent = beaconSpots()
            st.addStyleSource("dl-beacon3d", Value(props))
            addL(st, ModelLayer("dl-beacon3d-l", "dl-beacon3d").modelType(ModelType.COMMON_3D).modelScale(beaconScale())
                .modelCastShadows(false).modelReceiveShadows(false).modelEmissiveStrength(0.5).minZoom(14.0))
            beacon3dOn = st.styleLayerExists("dl-beacon3d-l")
            if (beacon3dOn) st.getLayer("dl-beacon")?.visibility(Visibility.NONE)
        } catch (e: Throwable) { beacon3dOn = false; android.util.Log.w("MapBinding", "3D beacons: ${e.message}") }
        mirrorBeacons()
        // speed bumps and raised tables on the active route, from the same OpenStreetMap data as the warnings
        addImg(st, "dl-bump", speedBumpBitmap(false)); addImg(st, "dl-bump-d", speedBumpBitmap(true))
        addS(st, GeoJsonSource.Builder("dl-bumps").featureCollection(keep("dl-bumps", FeatureCollection.fromFeatures(speedBumpFeats()))).build())
        addL(st, SymbolLayer("dl-bump", "dl-bumps").inSlot(TOP).iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-bump") { signSize("dl-bump", SIGN_SMALL) }).minZoom(14.0))
        // the distance beside the next of them, over the plain sign (drawn at the same scale, so sized by the STOP sign's picture)
        signPill?.let { addImg(st, "dl-signpill", signPillBitmap(it)) }
        addS(st, GeoJsonSource.Builder("dl-signpill").featureCollection(keep("dl-signpill", signPillFeats())).build())
        addL(st, SymbolLayer("dl-signpill-l", "dl-signpill").inSlot(TOP).iconImage("dl-signpill").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.BOTTOM).iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-signpill-l") { signSize("dl-stop", SIGN_SMALL) }).minZoom(10.0))
        // a GPX track you're looking at or driving (GitHub #153): pink, under the routes, with its start (green) and end (red)
        addS(st, GeoJsonSource.Builder("dl-track").featureCollection(trackFeatures()).build())
        addL(st, ln("dl-track-line", "dl-track").filter(Expression.eq(Expression.geometryType(), Expression.literal("LineString")))
            .lineColor(trackColor()).lineWidth(zoomed(1.5, 8 to 3.0, 14 to 6.0, 18 to 12.0)).lineOpacity(if (trackFaint) 0.45 else 0.9), labelBelow)
        addL(st, CircleLayer("dl-track-ends", "dl-track").inSlot(MID).filter(Expression.eq(Expression.geometryType(), Expression.literal("Point")))
            .circleRadius(7.0).circleStrokeWidth(2.0).circleStrokeColor("#FFFFFF").circleEmissiveStrength(1.0)
            .circleColor(Expression.fromRaw("[\"case\",[\"==\",[\"get\",\"end\"],1],\"#E24B4A\",\"#1D9E75\"]")))
        addL(st, ln("dl-alts-line", "dl-alts").lineColor(altCol()).lineWidth(if (im) 8.0 else 7.0).lineOpacity(0.92), labelBelow)
        // other ways to go while driving: grey, under the route
        addL(st, ln("dl-live-alts-edge", "dl-live-alts").lineColor("#FFFFFF").lineWidth(routeW(1.05f)).lineOpacity(if (altEdge()) 1.0 else 0.0), labelBelow)
        addL(st, ln("dl-live-alts-line", "dl-live-alts").lineColor(altCol()).lineWidth(routeW(0.75f)).lineOpacity(0.92), labelBelow)
        // route ribbon: a soft shadow just below the line, so it looks lifted off the road (Full 3D, Settings > Route ribbon)
        if (ribbonOn && !lite) addL(st, ln("dl-route-shadow", "dl-route").lineColor("#000000").lineOpacity(if (dayLook) 0.22 else 0.35)
            .lineWidth(routeW(if (im) 1.2f else 1.1f)).lineBlur(5.0).lineTranslate(listOf(0.0, 5.0))
            .lineTranslateAnchor(com.mapbox.maps.extension.style.layers.properties.generated.LineTranslateAnchor.VIEWPORT), labelBelow)
        // the wide blurred glow under the route is one of the most expensive things to draw; the light map leaves it out
        val glow = ln("dl-route-glow", "dl-route").lineColor(sevColor(im, dayLook)).lineWidth(routeW(if (im) 1.45f else 1.3f)).lineBlur(4.0)
            .lineOpacity(if (im) 0.62 else 0.4).visibility(vis(!lite))
        addL(st, glow, labelBelow); glowLayer = glow
        // by day a light blue edge, but deep enough to show against the light map
        addL(st, ln("dl-route-casing", "dl-route").lineColor(if (richRoute && customRouteCol() == null) routeCaseRich(dayLook) else if (dayLook) ROUTE_EDGE_DAY else if (im) "#D4F4FF" else "#eaf2ff")
            .lineWidth(routeW(if (im) 1.5f else 1.25f)).lineOpacity(if (routeFaint) FAINT else if (dayLook) 1.0 else if (im) 0.95 else 0.92), labelBelow)
        addL(st, ln("dl-route-line", "dl-route").lineColor(sevColor(im, dayLook)).lineWidth(routeW(if (im) 1.0f else 0.85f)).lineOpacity(if (routeFaint) FAINT else 1.0), labelBelow)
        // ...and the route showing faintly through 3D buildings that stand in front of it: a see-through copy drawn above them
        if (ribbonOn && slotsOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail)) addL(st, LineLayer("dl-route-xray", "dl-route").inSlot(TOP).lineEmissiveStrength(1.0)
            .lineCap(LineCap.ROUND).lineJoin(LineJoin.ROUND).lineColor(sevColor(im, dayLook)).lineWidth(routeW(0.7f)).lineOpacity(0.28))
        // (TomTom's map has no slots: the see-through copy goes just above its 3D buildings, so it's drawn over them but under the names)
        else if (ribbonOn && !slotsOn && ownLookMap() && !satellite && MapStylePolicy.supportsFullDetailFeatures(mapDetail)) try {
            val top3d = st.styleLayers.lastOrNull { it.type == "fill-extrusion" }?.id
            if (top3d != null) st.addLayerAbove(LineLayer("dl-route-xray", "dl-route").lineCap(LineCap.ROUND).lineJoin(LineJoin.ROUND)
                .lineColor(sevColor(im, dayLook)).lineWidth(routeW(0.7f)).lineOpacity(0.28), top3d)
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "route x-ray: ${e.message}") }
        // tunnels on the route: the line turns dashed and see-through there (pale dashes over it)
        addS(st, GeoJsonSource.Builder("dl-tunnels").featureCollection(keep("dl-tunnels", FeatureCollection.fromFeatures(tunnelLines.filter { it.size >= 2 }.map { line(it) }))).build())
        addL(st, ln("dl-tunnel-dash", "dl-tunnels").lineCap(LineCap.BUTT).lineColor(if (dayLook) "#EEF2F7" else "#2B3150")
            .lineWidth(routeW(if (im) 1.55f else 1.3f)).lineOpacity(0.6).lineDasharray(listOf(0.9, 1.1)), labelBelow)
        addS(st, GeoJsonSource.Builder("dl-closed").featureCollection(keep("dl-closed", FeatureCollection.fromFeatures(closedLines.filter { it.size >= 2 }.map { line(it) }))).build())
        addL(st, ln("dl-closed-base", "dl-closed").lineColor("#FFFFFF").lineWidth(routeW(if (im) 1.3f else 1.1f)), labelBelow)
        addL(st, ln("dl-closed-dash", "dl-closed").lineCap(LineCap.BUTT).lineColor("#D7263D").lineWidth(routeW(if (im) 1.0f else 0.85f)).lineDasharray(listOf(1.3, 1.1)), labelBelow)
        // sharp bends: the route goes yellow with black chevrons through them, like the warning sign (from zoom 12)
        addImg(st, "dl-bend-chev", bendChevronBitmap())
        addS(st, GeoJsonSource.Builder("dl-bends").featureCollection(keep("dl-bends", FeatureCollection.fromFeatures(bendLines.filter { it.size >= 2 }.map { line(it) }))).build())
        addL(st, ln("dl-bend-line", "dl-bends").lineCap(LineCap.BUTT).linePattern("dl-bend-chev").lineWidth(routeW(if (im) 1.0f else 0.85f)).minZoom(12.0), labelBelow)
        // a band of light that runs along the route towards the destination
        val flow = ln("dl-flow-line", "dl-flow").lineWidth(routeW(if (im) 0.6f else 0.5f)).lineBlur(3.0)
            .lineGradient(flowGradient(0.5f)).visibility(vis(flowOn))
        addL(st, flow, labelBelow); flowLayer = flow
        // small direction chevrons along the route line (only close in, where they help)
        addImg(st, "dl-chev", chevronBitmap())
        addL(st, SymbolLayer("dl-route-chev", "dl-route").inSlot(MID)
            .symbolPlacement(SymbolPlacement.LINE).iconImage("dl-chev").symbolSpacing(110.0)
            .iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconRotationAlignment(IconRotationAlignment.MAP).iconPitchAlignment(IconPitchAlignment.MAP)
            .iconOpacity(0.75).iconEmissiveStrength(1.0)
            .iconSize(zoomed(1.0, 15 to 0.28, 18 to 0.5, 20 to 0.7))
            .minZoom(15.0).visibility(vis(chevOn)))
        // the part of the route you have already driven turns grey, drawn over the blue
        addL(st, ln("dl-done-casing", "dl-done").lineColor(if (im) "#B4B9CE" else "#C3C8D8").lineWidth(routeW(if (im) 1.5f else 1.25f)).lineOpacity(0.9).lineCap(LineCap.BUTT), labelBelow)
        addL(st, ln("dl-done-line", "dl-done").lineColor(if (im) "#7E849F" else "#8C92AC").lineWidth(routeW(if (im) 1.0f else 0.85f)).lineCap(LineCap.BUTT), labelBelow)
        // the lane you need: the route line turns green in it, with a soft glow, from before the junction to just round the turn (see
        // [GreenLane]). It fades in from the blue at its start and back out at its end
        greenLat = me?.lat ?: greenLat
        addL(st, ln("dl-lane-glow", "dl-lane-light").lineWidth(greenBy("l")).lineBlur(greenBy("b")).lineGradient(greenFade(0.6)).minZoom(14.0), labelBelow)
        addL(st, ln("dl-lane-green", "dl-lane-go").lineWidth(greenBy("w")).lineGradient(greenFade(1.0)).minZoom(14.0), labelBelow)
        for ((id, on) in listOf("dl-lanes-off" to 0, "dl-lanes-on" to 1)) {
            val l = SymbolLayer(id, "dl-lanes").inSlot(MID).filter(Expression.eq(Expression.get("on"), lit(on)))
                .iconImage(Expression.get("img")).iconRotate(Expression.get("rot"))
                .iconRotationAlignment(IconRotationAlignment.MAP).iconPitchAlignment(IconPitchAlignment.MAP)
                .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
                .iconSize(laneArrowW())
            addL(st, l)
            if (on == 1) lanesOnLayer = l
        }
        // Keep the entire turn arrow above the route x-ray (in Standard's top slot) and lane overlays; classic uses insertion order.
        // (as wide as the route's light edge, so no route shows either side of the arrow: the edge is wider on the immersive look)
        val tk = if (im) 1.5f / 1.25f else 1f
        if (dayLook) addL(st, ln("dl-turn-soft", "dl-turn", TOP).lineColor("#16467A").lineWidth(routeW(1.62f * tk)).lineBlur(routeW(0.3f)).lineOpacity(0.35).minZoom(13.0))
        addL(st, ln("dl-turn-case", "dl-turn", TOP).lineColor("#16467A").lineWidth(routeW(1.32f * tk)).minZoom(13.0))
        addL(st, ln("dl-turn-line", "dl-turn", TOP).lineColor("#FFFFFF").lineWidth(routeW(1.1f * tk)).minZoom(13.0))
        addImg(st, "dl-turn-head-img", turnHeadBitmap(dayLook))
        addL(st, SymbolLayer("dl-turn-head", "dl-turn-head").inSlot(TOP)
            .iconImage("dl-turn-head-img").iconRotate(Expression.get("b"))
            .iconRotationAlignment(IconRotationAlignment.MAP).iconPitchAlignment(IconPitchAlignment.MAP)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            // the head's base sits exactly on the end of the shaft, and grows with the zoom the same way the line does
            .iconAnchor(IconAnchor.BOTTOM)
            .iconSize(zoomed(1.7, *RouteWidth.ZOOMS.map { it to headSize(routeAt(it.toDouble()).toFloat()) * tk }.toTypedArray()))
            .minZoom(13.0))
        // the number of the road turned into, by the arrow's head (its picture has the room it stands off by, like the signs' distance pill)
        addL(st, SymbolLayer("dl-roadno-l", "dl-roadno").inSlot(TOP).iconImage("dl-roadno").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconAnchor(IconAnchor.CENTER).iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-roadno-l") { signSize("dl-stop", SIGN_SMALL) }).minZoom(13.0))
        // street lamps (3D models, see StreetLamps below); and the road data used for lamps and road snapping
        installLamps(st)
        installScenery(st)
        main0.postDelayed({ riseBuildings() }, 700L)
        installRoadData(st)
        installHills(st)
        // (the route line was just made with the colour wanted now)
        appliedRouteCol = customRouteCol(); customApplied = emptySet(); applyCustom()
        lightsApplied = null; applyLights()
        // traffic lights (icons stand on the road, above shop labels)
        addImg(st, "dl-signal", signalBitmap())
        addS(st, GeoJsonSource.Builder("dl-signals").featureCollection(empty()).build())
        // (in no slot: on top of the whole map, so Mapbox's own street names never cover them. In the top slot the names were still
        // drawn over the lights, karthikeyansr-lgtm #567)
        addL(st, SymbolLayer("dl-signals", "dl-signals")
            .iconImage("dl-signal").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            // (a tall, narrow picture: a bit narrower than the round signs, so it isn't taller than them by much)
            .iconSize(sized("dl-signals") { signSize("dl-signal", 19.5 * lightScale * carBoost, routeMin = lightScale >= 1.0) })
            .iconAnchor(IconAnchor.BOTTOM))
        // speed cameras, roadworks and closures on the route
        for ((kind, nm) in hazardNames.withIndex()) addImg(st, nm, hazardBitmap(kind))
        for (b in 1..10) addImg(st, "dl-hzb-$b", badgeBitmap(b))
        addImg(st, "dl-hz-camrl", cameraBitmap(true))
        // every speed camera around you, route or not: a small camera badge on the road (the route's own ones sit on top, bigger)
        // number-plate (ALPR) cameras such as Flock's, when switched on: a purple eye badge, so it's never taken for a speed camera
        addImg(st, "dl-alpr", alprBitmap())
        addS(st, GeoJsonSource.Builder("dl-alpr").featureCollection(empty()).build())
        addL(st, SymbolLayer("dl-alpr", "dl-alpr")
            .iconImage("dl-alpr").iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-alpr") { signSize("dl-alpr", SIGN_SMALL) }).minZoom(13.0))
        pushAlpr()
        // a lorry's height, weight and width limits ahead: a road sign with the limit, red when the lorry doesn't fit
        limImgs.clear()
        addS(st, GeoJsonSource.Builder("dl-lim").featureCollection(empty()).build())
        // (always shown, and the map's own road names and labels keep out of their way instead of being written over them; the
        // speed limit sign has its own size, the lorry signs as before)
        addL(st, SymbolLayer("dl-lim", "dl-lim")
            .iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(false)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            // (the zoom has to be the outermost part: Mapbox refuses a zoom curve inside a case, and then the whole layer was
            // never added, so neither the speed limit sign on the route nor the lorry signs ever showed)
            .iconSize(sized("dl-lim") { limSizeExpr() }))
        pushLimits()
        // your own cameras and speed-check zones (MyCams): teal with a star
        addImg(st, "dl-mycam-0", MyCamArt.disc(false, 96)); addImg(st, "dl-mycam-1", MyCamArt.disc(true, 96))
        addS(st, GeoJsonSource.Builder("dl-mycams").featureCollection(empty()).build())
        addL(st, SymbolLayer("dl-mycams", "dl-mycams")
            .iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-mycams") { signSize("dl-mycams", SIGN_SMALL) }).minZoom(11.0))
        pushMine()
        addS(st, GeoJsonSource.Builder("dl-cams").featureCollection(empty()).build())
        addL(st, SymbolLayer("dl-cams", "dl-cams")
            .iconImage(Expression.switchCase(Expression.eq(Expression.get("rl"), lit(1)), Expression.literal("dl-hz-camrl"), Expression.literal("dl-hz-cam")))
            .iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-cams") { camsSize() }).minZoom(12.0))
        // zoomed further out, and on the route overview: only the cameras on your route, a little smaller the further out it is
        addL(st, SymbolLayer("dl-cams-far", "dl-cams").filter(Expression.has("way"))
            .iconImage(Expression.switchCase(Expression.eq(Expression.get("rl"), lit(1)), Expression.literal("dl-hz-camrl"), Expression.literal("dl-hz-cam")))
            .iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-cams-far") { camsFarSize() }).maxZoom(12.0))
        // (the report pins stand on their tail's tip; the fixed camera's round sign sits on its middle as before)
        addL(st, SymbolLayer("dl-hazards", "dl-hazards")
            .iconAnchor(Expression.switchCase(Expression.eq(Expression.get("img"), Expression.literal("dl-hz-cam")), Expression.literal("center"), Expression.literal("bottom")))
            .iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-hazards") { signSize("dl-hz-work", SIGN_HAZ, perFeature = true) }).minZoom(12.0))
        // the tick and count badges on other drivers' reports: pictures the same size as the icons, transparent but for the
        // top-right corner, drawn over them at the same size so they always sit on the icon's corner
        addL(st, SymbolLayer("dl-hazards-badge", "dl-hazards").filter(Expression.has("badge")).iconAnchor(IconAnchor.BOTTOM)
            .iconImage(Expression.get("badge")).iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconSize(sized("dl-hazards-badge") { signSize("dl-hz-work", SIGN_HAZ, perFeature = true) }).minZoom(12.0))
        // where you parked (on the phone, after Android Auto disconnects)
        addImg(st, "dl-car-pin", parkedBitmap())
        addS(st, GeoJsonSource.Builder("dl-parked").featureCollection(FeatureCollection.fromFeatures(
            parkedAt?.let { listOf(Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat))) } ?: emptyList())).build())
        signBmp?.let { addImg(st, "dl-lanesign", it) }
        addS(st, GeoJsonSource.Builder("dl-lanesign").featureCollection(FeatureCollection.fromFeatures(
            signAt?.let { listOf(Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat))) } ?: emptyList())).build())
        // (it keeps its space on the map, so road names step aside instead of running across it, karthikeyansr-lgtm #429)
        addL(st, SymbolLayer("dl-lanesign-l", "dl-lanesign").iconImage("dl-lanesign").iconAnchor(IconAnchor.BOTTOM)
            .iconAllowOverlap(true).iconIgnorePlacement(false).iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .iconSize(zoomed(1.0, 13 to 0.45, 16 to 0.7, 18 to 0.9)))
        addL(st, SymbolLayer("dl-parked-l", "dl-parked").iconImage("dl-car-pin").iconAnchor(IconAnchor.BOTTOM).iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0).iconSize(zoomed(1.0, 10 to 0.4, 15 to 0.55, 18 to 0.7)))
        // your favourites as stars, with their names from zoom 10
        favImgs.clear()
        addS(st, GeoJsonSource.Builder("dl-favs").featureCollection(empty()).build())
        // zoomed further out (5 to 10) still there, small and without names, so you can find them on a region view
        // (lifeofmikey1); ones close together give way to each other so the map isn't covered, Home and Work first
        addL(st, SymbolLayer("dl-favs-far", "dl-favs").iconImage(Expression.get("far")).iconAllowOverlap(false).iconIgnorePlacement(true)
            .symbolSortKey(Expression.get("rank")).iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0)
            .minZoom(5.0).maxZoom(10.0).iconSize(zoomed(1.0, 5 to 0.6, 10 to 0.75)))
        addL(st, SymbolLayer("dl-favs-l", "dl-favs").iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0).minZoom(10.0).iconSize(sized("dl-favs-l") { signSize("", SIGN_FAV, fallbackW = 27f) }))
        pushFavs()
        if (im) {
            addImg(st, "dl-pin", pinBitmap())
            addL(st, SymbolLayer("dl-dest-dot", "dl-dest")
                .iconImage("dl-pin").iconAnchor(IconAnchor.BOTTOM).iconEmissiveStrength(1.0)
                .iconAllowOverlap(true).iconIgnorePlacement(true).iconSize(0.6))
        } else addL(st, CircleLayer("dl-dest-dot", "dl-dest")
            .circleRadius(10.0).circleColor("#ff3b30").circleStrokeColor("#ffffff").circleStrokeWidth(3.0).circleEmissiveStrength(1.0))
        // the stops' numbered pins, the size of the app's own buttons on this screen
        stopPinImgs.clear()
        addS(st, GeoJsonSource.Builder("dl-stoppins").featureCollection(empty()).build())
        addL(st, SymbolLayer("dl-stoppins-l", "dl-stoppins").iconImage(Expression.get("img")).iconAllowOverlap(true).iconIgnorePlacement(true)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconEmissiveStrength(1.0).iconSize(sized("dl-stoppins-l") { lit(kEff) }))
        pushStopPins()
        // the 3D flags (destination red, stops amber), lit from within so they stand out day and night
        if (!satellite) try {
            addL(st, FillExtrusionLayer("dl-flags-3d", "dl-flags").inSlot(MID).minZoom(12.0)
                .fillExtrusionColor(Expression.fromRaw("[\"case\",[\"==\",[\"get\",\"part\"],\"pole\"],\"#F2F4F8\",[\"==\",[\"get\",\"kind\"],\"stop\"],\"#FFB020\",\"#FF3B30\"]"))
                .fillExtrusionHeight(Expression.get("top")).fillExtrusionBase(Expression.get("base"))
                .fillExtrusionEmissiveStrength(0.85).fillExtrusionOpacity(1.0))
        } catch (e: Throwable) { }
        // the headlight beam (under the arrow; night only, while moving)
        addImg(st, "dl-beam", beamBitmap())
        beamShown = false; beamScale = -1.0; beamHead = -999.0
        try {
            // (no movement animation: it's moved with the arrow, which is already smoothed)
            val json = "{\"id\":\"dl-beam-l\",\"type\":\"location-indicator\",\"layout\":{\"bearing-image\":\"dl-beam\",\"visibility\":\"none\"}," +
                "\"paint\":{\"location\":[0,0,0],\"bearing\":0,\"bearing-image-size\":0.8,\"perspective-compensation\":0," +
                "\"accuracy-radius\":0,\"emphasis-circle-radius\":0,\"location-transition\":{\"duration\":0,\"delay\":0},\"bearing-transition\":{\"duration\":0,\"delay\":0}}}"
            Value.fromJson(json).value?.let { st.addStyleLayer(it, null) }
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "beam: ${e.message}") }
        // arriving: a dotted walk from the car park, and the entrance marked
        addS(st, GeoJsonSource.Builder("dl-walk").featureCollection(empty()).build())
        addL(st, LineLayer("dl-walk-line", "dl-walk").lineColor("#2E7CF6").lineWidth(5.0).lineOpacity(0.95)
            .lineCap(LineCap.ROUND).lineDasharray(listOf(0.1, 2.0)).lineEmissiveStrength(1.0))
        addImg(st, "dl-door", doorBitmap())
        addS(st, GeoJsonSource.Builder("dl-door").featureCollection(empty()).build())
        addL(st, SymbolLayer("dl-door-l", "dl-door").iconImage("dl-door").iconAnchor(IconAnchor.CENTER)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0).iconPitchAlignment(IconPitchAlignment.VIEWPORT))
        pushDoor()
        if (!im) {
            addL(st, CircleLayer("dl-me-halo", "dl-me")
                .circleRadius(15.0 * 0.625 * arrowScale).circleColor("#2e8bff").circleOpacity(if (newArrowLook()) 0.0 else 0.25).circleEmissiveStrength(1.0)
                .circlePitchAlignment(CirclePitchAlignment.MAP).circlePitchScale(CirclePitchScale.MAP))
        }
        // a soft ring that spreads out from you while the GPS is weak (see gpsFix); invisible otherwise
        addL(st, CircleLayer("dl-me-pulse", "dl-me")
            .circleRadius(30.0).circleColor("#4C9BE6").circleOpacity(0.0).circleBlur(0.5).circleEmissiveStrength(1.0)
            .circlePitchAlignment(CirclePitchAlignment.MAP))
        // the "+4 min" / "−2 min" bubbles on the alternatives (on top of everything, so they're always readable)
        // (about a quarter smaller than it was, and road names step aside for it: it was big and sat over them, #429, #430)
        addL(st, SymbolLayer("dl-live-bub", "dl-live-bub")
            .iconImage(Expression.get("img")).iconAnchor(IconAnchor.BOTTOM)
            .iconAllowOverlap(true).iconIgnorePlacement(false).iconEmissiveStrength(1.0)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            // (sized with the screen like the other signs, joel941703-hash, #444; the picture is drawn at twice its size)
            .iconSize(sized("dl-live-bub") { (AltCard.K * kEff * cardBoost / 2.0).let { k -> zoomed(1.0, 9 to k * 0.9, 14 to k, 18 to k * 1.12) } }))
        // "See all locations": a dotted line from you to the one picked, and every branch as its logo with the drive time
        addL(st, LineLayer("dl-chain-line", "dl-chain-line").lineColor("#4C8DFF").lineWidth(5.0).lineOpacity(0.9)
            .lineCap(LineCap.ROUND).lineDasharray(listOf(0.1, 2.2)).lineEmissiveStrength(1.0))
        addL(st, SymbolLayer("dl-chain-pins", "dl-chain")
            .iconImage(Expression.get("img")).iconAnchor(IconAnchor.CENTER)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT)
            .symbolSortKey(Expression.get("z")))
        pushChain()
        // how long each queue on the route holds you up ("+8 min"), at its start, in its own colour; other routes' ones dimmed
        addL(st, SymbolLayer("dl-jam-l", "dl-jam").iconImage(Expression.get("img")).iconAnchor(IconAnchor.BOTTOM)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).symbolSortKey(Expression.get("z"))
            .iconSize(zoomed(1.0, 9 to 0.75, 13 to 0.9, 16 to 1.0)))
        pushJams()
        // the spot you tapped or held on the map (while its card is open): the destination's red pin, a little smaller
        addImg(st, "dl-tap-pin", pinBitmap(plain = true))
        addL(st, SymbolLayer("dl-tap-l", "dl-tap").iconImage("dl-tap-pin").iconAnchor(IconAnchor.BOTTOM)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconPitchAlignment(IconPitchAlignment.VIEWPORT).iconSize(0.48))
        pushTap()
        // (a style change, day to night say, drops the searched place's building highlight: put it back)
        hlStyled = false; pushHl()
        flatArrow = flatArrowBitmap(im)
        addImg(st, "dl-arrow", flatArrow!!)
        mirrorLook()
        addL(st, SymbolLayer("dl-me-arrow", "dl-me")
            .iconImage("dl-arrow").iconRotate(Expression.get("h"))
            .iconRotationAlignment(IconRotationAlignment.MAP).iconPitchAlignment(IconPitchAlignment.MAP)
            .iconAllowOverlap(true).iconIgnorePlacement(true).iconEmissiveStrength(1.0)
            .iconSize((if (im) 0.25 else 0.625) * arrowScale)
            .visibility(vis(locatorStyle == "flat")))
        // the real 3D model (Full 3D only); otherwise the 3D locator is drawn by locatorView over the map, see pushModel
        modelOn = false; modelAt = null
        if (modelWanted && !modelBroken && MapStylePolicy.supportsFullDetailFeatures(mapDetail)) installModel(st)
        mirrorCar()
        // (the road-name pill is roadView, see placeLocator)
        spriteName = null
        placeLocator()
        pushAll()
        installExtras(st)
        // the rain radar, if it's on, goes back under the route
        pushRadar()
    }

    /** Just the 3D buildings setting, keeping the map as it is otherwise. */
    fun setBuildings3d(b3d: Boolean) = setView(satellite, b3d)

    fun setView(sat: Boolean, b3d: Boolean) {
        val satChanged = sat != satellite
        val was3d = buildings3d
        satellite = sat
        buildings3d = b3d
        if (b3d && !was3d) main0.postDelayed({ riseBuildings() }, 300L)
        // satellite is Mapbox's Standard Satellite style (a style of its own, so the map reloads); 3D buildings is one of Standard's settings
        if (satChanged && wantedStyle != null) { val r = onRestyle; if (r != null) r() else setStyleUrl(baseStyle()) }
        else if (!sat && slotsOn) {
            setBase("show3dObjects", Value.valueOf(buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            // (landmarks and building fronts are buildings too: with 3D buildings off they went on showing, GitHub)
            setBase("show3dLandmarks", Value.valueOf(landmarksOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
            setBase("show3dFacades", Value.valueOf(facadesOn && buildings3d && MapStylePolicy.supportsFullDetailFeatures(mapDetail)))
        }
        else if (!sat) style?.let { st ->
            // the Horizon colours' own 3D buildings
            try {
                if (st.styleLayerExists("dl-building-3d")) st.setStyleLayerProperty("dl-building-3d", "visibility", Value.valueOf(if (b3d) "visible" else "none"))
                // (not on the OpenStreetMap map, whose colours are its own: turning 3D buildings on repainted it)
                else if (b3d && !osmOwnColours() && (hzFamily() || classicThemed())) recolourClassic(st)
                // TomTom's and the OpenStreetMap map's own 3D buildings
                if (ownLookMap()) tomTomLook(st)
            } catch (e: Throwable) { }
        }
    }

    /** The style the map should show: Standard, or Standard Satellite when satellite is on. */
    fun baseStyle(): String = when (MapStylePolicy.choose(satellite, mapDetail, nightStyle)) {
        BaseMapStyle.STANDARD_SATELLITE -> Style.STANDARD_SATELLITE
        BaseMapStyle.DARK_STREETS -> Style.DARK
        BaseMapStyle.STREETS -> Style.MAPBOX_STREETS
        BaseMapStyle.STANDARD -> Style.STANDARD
    }

    private val NAV_DAY = "mapbox://styles/mapbox/navigation-day-v1"
    private val NAV_NIGHT = "mapbox://styles/mapbox/navigation-night-v1"

    /** While a route is on the map, traffic colours on every other road can be hidden so the route line stands out (the route itself shows its own traffic). */
    fun setHideOtherTraffic(b: Boolean) {
        if (hideTraffic == b) return
        hideTraffic = b
        applyTraffic()
    }

    /** Live traffic colours on the roads on or off (Settings > Map > Live traffic). */
    fun setTraffic(on: Boolean) {
        if (trafficOn == on) return
        trafficOn = on
        applyTraffic()
    }

    /** Free-flowing roads drawn green as well as the slow ones (Settings > Map > Light traffic in green). */
    private var trafficGreen = false
    // (green only on the main roads (motorways, A roads and the bigger B roads): on every side street it painted the whole map green)
    private fun trafficFilter(): Expression = Expression.fromRaw(
        if (trafficGreen) "[\"any\",[\"match\",[\"get\",\"congestion\"],[\"moderate\",\"heavy\",\"severe\"],true,false]," +
            "[\"all\",[\"==\",[\"get\",\"congestion\"],\"low\"],[\"match\",[\"get\",\"class\"],[\"motorway\",\"trunk\",\"primary\",\"secondary\"],true,false]]]"
        else "[\"match\",[\"get\",\"congestion\"],[\"moderate\",\"heavy\",\"severe\"],true,false]")
    fun setTrafficGreen(on: Boolean) {
        if (on == trafficGreen) return
        trafficGreen = on
        main0.post { try { (layer("dl-traffic") as? LineLayer)?.filter(trafficFilter()) } catch (e: Throwable) { } }
    }

    private fun applyTraffic() {
        try { layer("dl-traffic")?.visibility(vis(trafficOn && !(routing && hideTraffic))) } catch (e: Throwable) { }
        try { (layer("dl-traffic") as? LineLayer)?.let { it.lineWidth(trafficWidth()); it.lineOffset(trafficOffset()); it.lineOpacity(trafficOpacity()) } } catch (e: Throwable) { }
    }
    // Driving with no route, the traffic lines are all there is to show it: they're drawn about 1.6 times as wide and fully solid,
    // where on a route the route line itself carries the traffic colours (they were thin and faint then, José Antonio Arriaga)
    private fun trafficK() = if (routing) 1.0 else 1.6
    private fun trafficWidth(): Expression { val k = trafficK(); return zoomed(1.5, 8 to 1.0 * k, 13 to 2.5 * k, 16 to 4.5 * k, 19 to 9.0 * k) }
    // (moved out from the road's middle with the extra width, so the two directions still sit side by side)
    private fun trafficOffset(): Expression { val k = trafficK(); return zoomed(1.5, 10 to 0.5 * k, 16 to 2.5 * k, 19 to 5.0 * k) }
    private fun trafficOpacity() = if (routing) 0.85 else 1.0

    /** Light map: no points of interest and no route glow, so there is less to draw and place every frame. */
    private var poiMoving = false

    /** Set by the engine as you start and stop moving, so the full map can rest its shop labels while driving. */
    fun setMoving(m: Boolean) {
        if (m == poiMoving) return
        poiMoving = m
        if (!lite) setBase("showPointOfInterestLabels", Value.valueOf(!poiMoving))
        ttPoiVisible()
    }

    /** TomTom's place icon layers (found when its map loads). */
    private var ttPoiLayers: List<String> = emptyList()
    /** On TomTom's map too, the place icons and names rest while you're on the move and come back when you stop. */
    private fun ttPoiVisible() {
        val st = style ?: return
        if (!ownLookMap() || satellite) return
        val v = Value.valueOf(if (poiMoving) "none" else "visible")
        for (id in ttPoiLayers) try { st.setStyleLayerProperty(id, "visibility", v) } catch (e: Throwable) { }
    }

    /** (Kept for the old "Light map" switch; Map detail sets this now.) */
    fun setLite(b: Boolean) {
        if (lite == b || mapDetail != "full") return
        lite = b
        try { glowLayer?.visibility(vis(!lite)) } catch (e: Exception) { }
        setBase("showPointOfInterestLabels", Value.valueOf(!lite && !poiMoving))
        setBase("showTransitLabels", Value.valueOf(!lite))
        if (!satellite) {
            setBase("show3dObjects", Value.valueOf(buildings3d && !lite))
            setBase("showLandmarkIcons", Value.valueOf(!lite))
        }
    }


    /**
     * The Horizon colours, exactly as the original app painted its map: soft, light tones by day and a deep blue-grey at night, matched
     * to layers by name (land, water, parks, roads, buildings), green only for the shapes whose class is green, buildings shaded by
     * height, road fills a touch darker by day so they separate from the land, and the original label colours. Used for the Horizon
     * colours on Mapbox's map and for TomTom's map. Also adds 3D buildings when the map has none (as the original did).
     */
    private fun recolourClassic(st: Style) {
        val dark = nightStyle
        // Custom colours (Settings > Map) on the TomTom and OpenStreetMap maps: the parts picked there replace the Horizon colours
        val own = if (isMapboxStyle(wantedStyle)) emptyMap() else customSpec()?.colours ?: emptyMap()
        // Horizon at night is slate blue, as on Mapbox's map; Twilight (and the day colours, which are the same) keep the deeper purple-blue
        val slate = dark && colours != "twilight"
        fun nt(violet: String, slateBlue: String) = if (slate) slateBlue else violet
        // the other themes (Ember, Mono Night, Arctic...): each colour as that theme shows it
        val themed = classicThemed()
        fun th(hex: String) = if (themed) ThemeLut.recolour(colours, hex, carTint, carTintStr) else hex
        // TomTom's map in the Horizon colours: soft white buildings, white roads with cream main roads and soft yellow motorways,
        // fresher parks and water, like TomTom's own examples (by day; at night in Horizon's slate blue, with light road edges).
        // Twilight's purple night, the other themes and Custom colours keep their own colours.
        val freshDay = !dark && hzFamily() && isTomTomMap()
        val freshNight = slate && hzFamily() && isTomTomMap()
        fun fd(old: String, new: String) = if (freshDay) new else old
        // dusk and dawn on TomTom's map: the night look, but lighter and a touch violet, as Mapbox's evening light is
        val dusk = freshNight && lightPreset in setOf("dusk", "dawn")
        fun fn(old: String, new: String, duskV: String = new) = if (freshNight) (if (dusk) duskV else new) else old
        val land = th(own["land"] ?: if (dark) nt("#2D3358", fn("#303D55", "#212831", "#262E44")) else fd("#F4F2EE", "#EEEDE8"))
        val water = th(own["water"] ?: if (dark) "#2A6682" else fd("#AADAF5", "#B6DDF5"))
        // (night and dusk greens on TomTom's map muted, as Mapbox's)
        val park = th(own["green"] ?: if (dark) fn("#2E5C5E", "#33463B", "#3E5048") else fd("#CDEBC4", "#B8DEA3"))
        val bld = th(own["buildings"] ?: if (dark) nt("#454C78", fn("#495874", "#33384A", "#474859")) else fd("#E7E5E1", "#E6DCCD"))
        // (by day the original made road fills 20% darker after painting them white: #CCCCCC)
        val roadFill = th(own["roads"] ?: if (dark) nt("#464E7C", fn("#4A5B78", "#4B5163", "#5A5F76")) else fd("#CCCCCC", "#C5CDDA"))
        val roadCase = th(if (dark) nt("#262B4B", fn("#293448", "#3A3F4E", "#464A5E")) else fd("#DCDAD5", "#AFB9C9"))
        val hwyFill = th(own["main"] ?: if (dark) nt("#5E67A0", fn("#63779B", "#76829C", "#8A8FB4")) else fd("#CCCCCC", "#F4D58F"))
        val hwyCase = th(if (dark) nt("#2B3052", fn("#2E394F", "#4C566C", "#5E6286")) else fd("#CFCCC6", "#D9B666"))
        // main roads that aren't motorways (TomTom's map only, in the fresh colours): pale cream by day
        val fresh = freshDay || freshNight
        val mainFill = own["main"] ?: if (dark) (if (dusk) "#686D84" else "#575D70") else "#A9B5C8"
        val mainCase = if (dark) (if (dusk) "#4C5064" else "#40455A") else "#95A1B5"
        val mainWords = listOf("primary", "secondary")
        val tt = isTomTomMap()
        fun lulcColour(key: String): String = when {
            listOf("parking", "driving").any { key.contains(it) } -> th(if (dark) nt("#323858", "#343F58") else "#E6E4E0")
            listOf("wood", "forest", "tree").any { key.contains(it) } -> th(own["green"] ?: if (dark) "#28504F" else "#A3D28F")
            listOf("park", "grass", "garden", "golf", "sport", "recreation", "leisure", "cemetery", "meadow", "playground", "zoo",
                "nature", "heath", "green", "vegetation", "camp", "allotment").any { key.contains(it) } -> park
            listOf("farm", "agricultur", "orchard", "vineyard").any { key.contains(it) } -> th(if (dark) "#2F4A4D" else "#DCEBCB")
            listOf("education", "school", "universit", "college").any { key.contains(it) } -> th(if (dark) nt("#4A4566", "#4A4E63") else "#EEE2CB")
            listOf("hospital", "medical", "health").any { key.contains(it) } -> th(if (dark) nt("#4E4268", "#52455E") else "#F5DADA")
            listOf("sand", "beach", "dune").any { key.contains(it) } -> th(if (dark) "#4A4E5E" else "#F2E8C4")
            listOf("industr", "commercial", "retail", "airport", "aerodrome", "military").any { key.contains(it) } -> th(if (dark) nt("#33385A", "#36425A") else "#ECEAEF")
            listOf("water", "river", "lake", "sea").any { key.contains(it) } -> water
            else -> land
        }
        // one of TomTom's area colours as the matching colour here, by its hue: greys the ground, greens park or (darker ones)
        // wood green, blues water, sands and browns school sand, pinks and reds hospital pink, purples the industrial grey
        val wood = th(own["green"] ?: if (dark) fn("#28504F", "#2B3D33", "#36483F") else "#A3D28F")
        val sand = th(if (dark) nt("#4A4566", "#4A4E63") else "#EEE2CB")
        val pink = th(if (dark) nt("#4E4268", "#52455E") else "#F5DADA")
        val indus = th(if (dark) nt("#33385A", "#36425A") else "#ECEAEF")
        fun lulcByColour(c: FloatArray): String {
            val (h, sat, l) = Triple(c[0], c[1], c[2])
            return when {
                sat < 0.12f -> land
                // (TomTom's night greens are a dark teal: green, not water; its water has its own layers)
                h in 65f..200f && sat >= 0.15f -> if (l < (if (dark) 0.2f else 0.7f)) wood else park
                // (at night TomTom's near-black areas are ground)
                dark && l < 0.18f -> land
                h in 200f..250f && sat > 0.3f -> water
                h in 170f..260f -> land
                h in 20f..65f -> sand
                h >= 330f || h < 20f -> pink
                else -> indus
            }
        }
        val rail = th(if (dark) nt("#454C70", "#48566D") else "#D2D0CB")
        val text = th(if (dark) nt("#C9CEE8", "#CBD5E6") else "#5F6368")
        val halo = th(if (dark) nt("#2D3358", fn("#303D55", "#212831", "#262E44")) else "#FFFFFF")
        val roadText = th(if (dark) nt("#D3D8F0", "#D5DFEE") else "#3E4459")
        val roadHalo = th(if (dark) nt("#252A48", "#283245") else "#F4F6FB")
        val parkWords = listOf("park", "green", "forest", "wood", "grass", "vegetation", "nature", "garden", "golf", "cemetery", "recreation", "pitch", "meadow", "scrub", "farm")
        val roadWords = listOf("road", "street", "motorway", "trunk", "highway", "primary", "secondary", "tertiary", "residential", "service", "link", "ramp", "track", "bridge", "tunnel", "path", "pedestrian", "transportation")
        val hwyWords = listOf("motorway", "trunk", "highway", "freeway", "expressway")
        val greenKinds = "[\"grass\",\"wood\",\"forest\",\"park\",\"garden\",\"meadow\",\"scrub\",\"heath\",\"farmland\",\"farm\",\"orchard\",\"vineyard\",\"recreation_ground\",\"recreation\",\"pitch\",\"golf_course\",\"golf\",\"cemetery\",\"nature_reserve\",\"village_green\",\"allotments\",\"common\",\"grassland\",\"tree\",\"trees\",\"wetland\",\"playground\",\"sports_centre\",\"green\"]"
        val greenByClass = Expression.fromRaw("[\"match\",[\"downcase\",[\"to-string\",[\"coalesce\",[\"get\",\"class\"],[\"get\",\"subclass\"],[\"get\",\"kind\"],[\"get\",\"type\"],\"\"]]],$greenKinds,\"$park\",\"$land\"]")
        val cols = (if (dusk) listOf("#45465A", "#4A4B5F", "#504F64", "#57566A")
            else if (freshNight) listOf("#303544", "#353A4A", "#3B4051", "#424759") else if (freshDay) listOf("#EFE7DC", "#EAE1D4", "#E4DACC", "#DDD2C3")
            else if (dark) (if (slate) listOf("#404F6C", "#495A7A", "#56688A", "#64779B") else listOf("#3C4370", "#454C7E", "#51598F", "#5F68A0")) else listOf("#F1EFEB", "#E9E7E3", "#E0DED9", "#D6D4CF")).map { th(it) }
        val extColour = Expression.fromRaw("[\"interpolate\",[\"linear\"],[\"case\",[\"has\",\"render_height\"],[\"to-number\",[\"get\",\"render_height\"]],[\"has\",\"height\"],[\"to-number\",[\"get\",\"height\"]],10],0,\"${cols[0]}\",20,\"${cols[1]}\",60,\"${cols[2]}\",150,\"${cols[3]}\"]")
        fun set(id: String, prop: String, v: Value) { try { st.setStyleLayerProperty(id, prop, v) } catch (e: Throwable) { } }
        fun set(id: String, prop: String, hex: String) = set(id, prop, Value.valueOf(hex))
        var has3d = false
        var buildingSrc: String? = null
        var buildingLayer = "building"
        var firstSymbol: String? = null
        for (info in st.styleLayers) {
            val id = info.id
            if (id.startsWith("dl-")) continue
            val srcLayer = try { st.getStyleLayerProperty(id, "source-layer").value.contents as? String ?: "" } catch (e: Throwable) { "" }
            val key = (id + " " + srcLayer).lowercase()
            // the map's own traffic lines are hidden: the app draws live traffic itself (and hides it round your route)
            if (key.contains("traffic")) { set(id, "visibility", "none"); continue }
            if (key.contains("flow") || key.contains("incident")) continue
            when (info.type) {
                "background" -> set(id, "background-color", land)
                "fill" -> when {
                    key.contains("water") -> set(id, "fill-color", water)
                    // TomTom's ground areas ("LULC - Woodland", "LULC - Parking & Driving"...): each kind its own colour, as on
                    // Mapbox's map (parks green, woods a deeper green, schools sand, hospitals pink); car parks are not parks
                    // (the single-kind ones by name; the shared ones, "LULC - Landuse", "LULC - Landcover"..., hold parks, woods,
                    // schools and more, each coloured by TomTom: each of TomTom's colours is moved to the matching one here)
                    tt && key.contains("lulc") && listOf("parking", "driving", "sport").any { key.contains(it) } -> set(id, "fill-color", lulcColour(key))
                    // (the towns' ground: at night TomTom's is nearly black, which showed between every house)
                    tt && key.contains("lulc") && key.contains("built") -> set(id, "fill-color", land)
                    // (by day TomTom's own area colours are kept, as they look right; at night each is moved to the matching one)
                    tt && key.contains("lulc") && !dark -> Unit
                    tt && key.contains("lulc") -> {
                        val orig = ttFillOrig[id] ?: try { st.getStyleLayerProperty(id, "fill-color").value.toJson() } catch (e: Throwable) { null }?.also { ttFillOrig[id] = it }
                        val v = orig?.let { o -> try { Value.fromJson(recolourJson(o) { c -> lulcByColour(c) }).value } catch (e: Throwable) { null } }
                        if (v != null) set(id, "fill-color", v) else set(id, "fill-color", lulcColour(key))
                    }
                    parkWords.any { key.contains(it) } -> set(id, "fill-color", park)
                    key.contains("building") -> {
                        set(id, "fill-color", bld)
                        // (the map's flat buildings, whatever its data calls them: the 3D ones below are made from the same shapes)
                        if (buildingSrc == null && srcLayer.lowercase().contains("building")) {
                            buildingSrc = try { st.getStyleLayerProperty(id, "source").value.contents as? String } catch (e: Throwable) { null }
                            buildingLayer = srcLayer
                        }
                    }
                    // generic land-cover / land-use layers hold grass, woods and parks together with plain ground: tint by each shape's class
                    listOf("landcover", "land cover", "landuse", "land use", "vegetation", "natural", "leisure", "green").any { key.contains(it) } -> set(id, "fill-color", greenByClass)
                    listOf("land", "background", "urban", "residential", "commercial", "industrial").any { key.contains(it) } -> set(id, "fill-color", land)
                }
                "fill-extrusion" -> {
                    has3d = true
                    set(id, "fill-extrusion-color", extColour)
                    set(id, "fill-extrusion-opacity", Value.valueOf(if (dark) 0.9 else 0.96))
                    set(id, "fill-extrusion-vertical-gradient", Value.valueOf(true))
                }
                "line" -> {
                    val casing = key.contains("casing") || key.contains("case") || key.contains("outline") || key.contains("stroke")
                    val hwy = hwyWords.any { key.contains(it) }
                    when {
                        key.contains("water") || key.contains("river") || key.contains("stream") || key.contains("canal") -> set(id, "line-color", water)
                        key.contains("rail") || key.contains("subway") || key.contains("transit") -> set(id, "line-color", rail)
                        fresh && !hwy && mainWords.any { key.contains(it) } -> set(id, "line-color", if (casing) mainCase else mainFill)
                        roadWords.any { key.contains(it) } -> set(id, "line-color", if (casing) (if (hwy) hwyCase else roadCase) else (if (hwy) hwyFill else roadFill))
                    }
                }
                "symbol" -> {
                    if (firstSymbol == null) firstSymbol = id
                    val roadLabel = roadWords.any { key.contains(it) }
                    set(id, "text-color", if (roadLabel) roadText else text)
                    set(id, "text-halo-color", if (roadLabel) roadHalo else halo)
                    set(id, "text-halo-width", Value.valueOf(1.4))
                }
            }
        }
        // 3D buildings, as the original added to Mapbox's map (when 3D buildings are on), under the labels
        val src = buildingSrc ?: (if (st.styleSourceExists("composite")) "composite" else null)
        if (!has3d && src != null && buildings3d && !st.styleLayerExists("dl-building-3d")) {
            val l = FillExtrusionLayer("dl-building-3d", src).sourceLayer(buildingLayer).minZoom(15.0)
                .filter(Expression.fromRaw("[\"all\",[\"!=\",[\"get\",\"extrude\"],\"false\"],[\"!=\",[\"get\",\"underground\"],\"true\"]]"))
                .fillExtrusionColor(extColour)
                .fillExtrusionHeight(Expression.fromRaw("[\"interpolate\",[\"linear\"],[\"zoom\"],15,0,15.6,[\"to-number\",[\"get\",\"height\"],8]]"))
                .fillExtrusionBase(Expression.fromRaw("[\"interpolate\",[\"linear\"],[\"zoom\"],15,0,15.6,[\"to-number\",[\"get\",\"min_height\"],0]]"))
                .fillExtrusionOpacity(if (dark) 0.9 else 0.95).fillExtrusionVerticalGradient(true)
            addL(st, l, firstSymbol)
        }
    }

    /** TomTom's own area colours as it loaded them (so painting them again starts from TomTom's, not from ours). */
    private val ttFillOrig = HashMap<String, String>()

    /**
     * Every colour in a style value's JSON ("#8BC34A", "rgba(...)", "hsl(...)") replaced by [map]'s colour for it (given as
     * hue 0-360, saturation and lightness 0-1), its see-through part kept.
     */
    private fun recolourJson(json0: String, map: (FloatArray) -> String): String {
        // (colours can also be written as expressions, ["rgba", 24, 24, 32, 1] or ["hsl", 230, 15, 10]: made into strings first)
        val json = Regex("\\[\\s*\"(rgba?|hsla?)\"\\s*,\\s*([-0-9.eE]+)\\s*,\\s*([-0-9.eE]+)\\s*,\\s*([-0-9.eE]+)\\s*(?:,\\s*([-0-9.eE]+)\\s*)?\\]").replace(json0) { m ->
            val f = m.groupValues[1]; val a = m.groupValues[5].ifEmpty { "1" }
            if (f.startsWith("hsl")) "\"hsla(${m.groupValues[2]},${m.groupValues[3]}%,${m.groupValues[4]}%,$a)\""
            else "\"rgba(${m.groupValues[2]},${m.groupValues[3]},${m.groupValues[4]},$a)\""
        }
        return Regex("\"(#[0-9a-fA-F]{3,8}|rgba?\\([^)]*\\)|hsla?\\([^)]*\\))\"").replace(json) { m ->
            val hsl = parseCssColour(m.groupValues[1]) ?: return@replace m.value
            val out = android.graphics.Color.parseColor(map(hsl))
            if (hsl[3] >= 0.999f) "\"" + String.format("#%06X", out and 0xFFFFFF) + "\""
            else "\"rgba(${android.graphics.Color.red(out)},${android.graphics.Color.green(out)},${android.graphics.Color.blue(out)},${String.format(java.util.Locale.US, "%.3f", hsl[3])})\""
        }
    }

    /** A CSS colour as hue (0-360), saturation, lightness (0-1) and alpha, or null if it can't be read. */
    private fun parseCssColour(c: String): FloatArray? = try {
        val t = c.trim().lowercase()
        if (t.startsWith("#")) {
            var hx = t.substring(1)
            if (hx.length == 3 || hx.length == 4) hx = hx.map { "$it$it" }.joinToString("")
            val r = hx.substring(0, 2).toInt(16); val g = hx.substring(2, 4).toInt(16); val b = hx.substring(4, 6).toInt(16)
            val a = if (hx.length >= 8) hx.substring(6, 8).toInt(16) / 255f else 1f
            rgbToHsl(r, g, b, a)
        } else {
            val parts = t.substringAfter('(').substringBefore(')').split(',', ' ', '/').map { it.trim() }.filter { it.isNotEmpty() }
            fun num(x: String) = x.removeSuffix("%").removeSuffix("deg").toFloat()
            val a = parts.getOrNull(3)?.let { if (it.endsWith("%")) num(it) / 100f else num(it) } ?: 1f
            if (t.startsWith("hsl")) floatArrayOf(((num(parts[0]) % 360f) + 360f) % 360f, num(parts[1]) / 100f, num(parts[2]) / 100f, a)
            else rgbToHsl(num(parts[0]).toInt(), num(parts[1]).toInt(), num(parts[2]).toInt(), a)
        }
    } catch (e: Throwable) { null }

    private fun rgbToHsl(r: Int, g: Int, b: Int, a: Float): FloatArray {
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val mx = maxOf(rf, gf, bf); val mn = minOf(rf, gf, bf); val l = (mx + mn) / 2f
        if (mx == mn) return floatArrayOf(0f, 0f, l, a)
        val d = mx - mn
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        val h = when (mx) { rf -> ((gf - bf) / d + (if (gf < bf) 6f else 0f)); gf -> ((bf - rf) / d + 2f); else -> ((rf - gf) / d + 4f) } * 60f
        return floatArrayOf(h, s, l, a)
    }

    /** For the problem report: TomTom's map's own layers (see [tomTomLook]). */
    @Volatile var tomTomLayers = ""
        private set

    /** TomTom's map is showing (TomTom's style, from its Orbis map assets), not Mapbox's or OpenStreetMap's. */
    private fun isTomTomMap() = wantedStyle?.contains("/assets/styles/") == true
    /** The app's own OpenStreetMap map ([OsmStyle]). */
    private fun isOsmMap() = wantedStyle?.contains("\"Horizon OSM ") == true
    /** TomTom's or the OpenStreetMap map: the classic maps that get the app's own soft light, shading and touches. */
    private fun ownLookMap() = isTomTomMap() || isOsmMap()
    /** The OpenStreetMap map in its own Horizon colours (no other theme or Custom colours to paint over them). */
    private fun osmOwnColours() = isOsmMap() && colours == "horizon" && !customOn

    /**
     * TomTom's map, whatever its colours: buildings softly shaded where their walls meet the ground, far buildings fading out
     * instead of turning into thin slivers at a steep tilt, no dark building outlines, and the place icons (schools,
     * parks, car parks...) shown as on Mapbox's map. On the full map, a warm glow round buildings at night. Changes no colours.
     */
    private fun tomTomLook(st: Style) {
        if (!ownLookMap() || satellite) return
        val full = !lite
        val glow = full && nightStyle
        fun set(id: String, prop: String, v: Value) { try { st.setStyleLayerProperty(id, prop, v) } catch (e: Throwable) { } }
        fun soften(id: String) {
            set(id, "fill-extrusion-opacity", Value.valueOf(1.0))
            set(id, "fill-extrusion-vertical-gradient", Value.valueOf(true))
            // a soft shade at the foot of each wall (the ground part only on the full map by day: it adds a little drawing, and
            // on the dark night map it left a black ring round every building)
            // (on the OpenStreetMap map with "Soft rounded buildings": rounded corners and a deeper, wider soft shade,)
            val soft = softBuildings && isOsmMap() && full && (id == "dl-building-3d" || id == "building-3d")
            set(id, "fill-extrusion-edge-radius", Value.valueOf(if (soft) 0.4 else 0.0))
            set(id, "fill-extrusion-ambient-occlusion-intensity", Value.valueOf(if (soft) (if (nightStyle) 0.25 else 0.5) else if (nightStyle) 0.15 else 0.3))
            set(id, "fill-extrusion-ambient-occlusion-wall-radius", Value.valueOf(if (soft) 5.0 else 3.0))
            set(id, "fill-extrusion-ambient-occlusion-ground-radius", Value.valueOf(if (soft && !nightStyle) 5.0 else if (full && !nightStyle) 3.0 else 0.0))
            // far buildings fade out before the map stops drawing them (and the head unit has less to draw)
            set(id, "fill-extrusion-cutoff-fade-range", Value.valueOf(0.4))
            // at night a faint warm street-light glow low on the walls
            set(id, "fill-extrusion-flood-light-color", Value.valueOf("#FFC874"))
            set(id, "fill-extrusion-flood-light-intensity", Value.valueOf(if (glow) 0.15 else 0.0))
            set(id, "fill-extrusion-flood-light-wall-radius", Value.valueOf(if (glow) 2.0 else 0.0))
            // (none on the ground: a ring of it round every house looked like orange outlines)
            set(id, "fill-extrusion-flood-light-ground-radius", Value.valueOf(0.0))
        }
        val pois = ArrayList<String>()
        try {
            for (info in st.styleLayers) {
                val id = info.id
                if (id.startsWith("dl-")) continue
                val srcLayer = try { st.getStyleLayerProperty(id, "source-layer").value.contents as? String ?: "" } catch (e: Throwable) { "" }
                val key = (id + " " + srcLayer).lowercase()
                when (info.type) {
                    // (TomTom's plain street map ships its 3D buildings hidden: they're shown here, with 3D buildings on)
                    "fill-extrusion" -> { soften(id); set(id, "visibility", Value.valueOf(if (buildings3d) "visible" else "none")) }
                    // the thin dark lines round buildings, which looked like harsh dark edges
                    "line" -> if (key.contains("building")) set(id, "visibility", Value.valueOf("none"))
                    // place icons and names (schools, parks, car parks...), which TomTom's driving map may leave out, as on Mapbox's map
                    "symbol" -> if (key.contains("poi")) {
                        pois += id
                        // (resting while you drive, as on Mapbox's map)
                        set(id, "visibility", Value.valueOf(if (poiMoving) "none" else "visible"))
                        // (the driving map only shows places close in: from zoom 15, as on Mapbox's map)
                        val mz = try { (st.getStyleLayerProperty(id, "minzoom").value.contents as? Number)?.toDouble() } catch (e: Throwable) { null }
                        if (isTomTomMap() && !key.contains("micro") && mz != null && mz > 15.0) set(id, "minzoom", Value.valueOf(15.0))
                    }
                }
            }
            if (st.styleLayerExists("dl-building-3d")) soften("dl-building-3d")
            ttPoiLayers = pois
        } catch (e: Throwable) { android.util.Log.w("MapBinding", "TomTom look", e) }
        // for the problem report: TomTom's own layers for buildings, places, parks and roads, so their names don't have to be guessed
        if (isTomTomMap()) try {
            val sb = StringBuilder("TomTom map layers (${st.styleLayers.size}): ")
            for (info in st.styleLayers) {
                if (info.id.startsWith("dl-") && info.id != "dl-building-3d") continue
                val sl = try { st.getStyleLayerProperty(info.id, "source-layer").value.contents as? String ?: "" } catch (e: Throwable) { "" }
                val k = (info.id + " " + sl).lowercase()
                if (sl == "roads" || sl == "roads_points") continue
                if (listOf("lulc", "land", "build", "poi", "place", "park", "green", "wood", "water", "label").none { k.contains(it) } && info.type != "fill-extrusion" && info.type != "symbol") continue
                val vis = try { st.getStyleLayerProperty(info.id, "visibility").value.contents as? String ?: "" } catch (e: Throwable) { "" }
                val mz = try { (st.getStyleLayerProperty(info.id, "minzoom").value.contents as? Number)?.toDouble() } catch (e: Throwable) { null }
                val fc = if (info.type == "fill" && k.contains("lulc")) try { ttFillOrig[info.id] ?: st.getStyleLayerProperty(info.id, "fill-color").value.toJson() } catch (e: Throwable) { null } else null
                sb.append(info.id).append('/').append(info.type).append('/').append(sl).append(if (vis == "none") "/hidden" else "")
                    .append(if (fc != null) " [" + fc.take(160) + "]" else "")
                    .append(if (mz != null && mz > 0.0) "/z${mz.toInt()}" else "").append("; ")
                if (sb.length > 5000) { sb.append("…"); break }
            }
            tomTomLayers = sb.toString()
        } catch (e: Throwable) { }
    }

    /**
     * TomTom's map's light: soft and nearly even, with a gentle sun (where it really is with "Sun in its real place"), so walls are
     * only lightly shaded. Flat things (the ground, roads, names, the route) come out at their own colours. Sun shadows on the full
     * map when shadows are on (Settings).
     */
    private fun tomTomLights(): String {
        val o = lightOpts
        // Moonlight at night: a pale blue light from the moon (where the real one is when it's up with "Sun in its real place",
        // otherwise low in the south-west), lighting one side of each building and casting long soft shadows. Flat ground keeps
        // about its own brightness, so the night colours stay as they are.
        if (nightStyle && o.moon) {
            var maz = 215.0; var mpolar = 68.0; var str = o.moonStr / 100.0
            if (o.sunReal) try {
                val c = camState().center
                val (a, alt, lit) = Sun.moon(c.latitude(), c.longitude(), System.currentTimeMillis())
                if (alt > 2.0) { maz = a; mpolar = (90.0 - alt).coerceIn(30.0, 75.0); str *= 0.6 + 0.4 * lit }
            } catch (e: Throwable) { }
            // (strong: these maps' night colours are dark, so a gentle light hardly changed them. At full strength the walls facing
            // the moon come out about two and a half times as bright as those facing away, and the shadows are dark)
            val mdir = (1.0 * str).coerceIn(0.0, 1.6)
            val mamb = (1.0 - mdir * Math.cos(Math.toRadians(mpolar))).coerceIn(0.4, 1.0)
            val msh = !lite && o.shadows && mdir > 0.0
            return lightJson("#E4E9FF", mamb, "#A8C0FF", mdir, maz, mpolar, msh, if (msh) 0.85 else 0.0)
        }
        var az = 210.0; var polar = 40.0; var sunUp = !nightStyle
        if (o.sunReal && sunUp) try {
            val c = camState().center
            val (a, el) = Sun.position(c.latitude(), c.longitude(), System.currentTimeMillis())
            az = a; polar = (90.0 - el).coerceIn(30.0, 70.0)
            if (el < 2.0) sunUp = false
        } catch (e: Throwable) { }
        val dir = 0.3
        // ambient + the sun on flat ground comes to about 1, so the map's own colours stay as they are
        val amb = (1.0 - dir * Math.cos(Math.toRadians(polar))).coerceIn(0.7, 0.92)
        val shadows = !lite && o.shadows && sunUp
        return lightJson("#FFFFFF", amb, "#FFFFFF", dir, az, polar, shadows, if (shadows) 0.35 else 0.0)
    }

    // ---- trees: Standard draws its own 3D trees ----
    private var treesOn = true

    fun treesEnabled(on: Boolean) {
        if (treesOn == on) return
        treesOn = on
        if (!satellite) setBase("show3dTrees", Value.valueOf(on))
        sceneryChanged()
    }


    /** How much wider the route line is with its edge. */
    private fun routeEdgeK() = if (theme == "immersive") 1.5 else 1.25
    /** The route line's width at zoom [z] (as [routeW] draws it at scale 1): wider than its road far out, never wider than the street close in ([RouteWidth]). */
    private fun routeAt(z: Double): Double =
        RouteWidth.width(z, ROUTE_K.toDouble(), routeEdgeK(), customRouteK.toDouble(), pixelRatioUsed / mirrorRatioNow().toDouble(), mirrorZoomShift)
    /** Line width that grows with zoom the way road widths do: everything route-related (line, edge, glow, driven part, turn arrow) is sized from it, so they stay in step. */
    private fun routeW(scale: Float): Expression = zoomed(1.7, *RouteWidth.ZOOMS.map { it to routeAt(it.toDouble()) * scale }.toTypedArray())

    /**
     * Map units per unit of the app's own screen size (its buttons and text): set by the phone's screen and the car screen from
     * the same scale they draw everything else at, so the signs on the map grow with the screen as the rest does. Until then,
     * the phone's usual size.
     */
    private var uiK: Double = try { ctx.resources.displayMetrics.density / pixelRatioUsed.coerceAtLeast(0.5f) * 0.85 } catch (e: Throwable) { 1.0 }
    /** The screen's pixels per unit of the app's own size (what its screens draw buttons and text with). */
    fun setUiPx(pxPerUnit: Float) {
        if (pxPerUnit <= 0f) return
        val v = pxPerUnit / pixelRatioUsed.coerceAtLeast(0.5f).toDouble()
        if (Math.abs(v - uiK) < 0.01) return
        uiK = v
        refreshSigns()
    }
    private fun refreshSigns() {
        val st = style ?: return
        for ((id, f) in signLayers) try { if (st.styleLayerExists(id)) (layer(id) as? SymbolLayer)?.iconSize(f()) } catch (e: Throwable) { }
    }
    /** Android Auto: Settings › Overall size (1 = 100%), which the signs and cards on the map follow. */
    private var carUser = 1.0
    fun setCarUser(u: Double) {
        val v = u.coerceIn(0.4, 3.0)
        if (Math.abs(v - carUser) < 0.01) return
        carUser = v
        if (onCar) refreshSigns()
    }
    // the signs' widths at full size, in the app's own screen units (a button's icon is about 24): before their size settings
    // (56 before: that size covered the traffic light at the junction)
    private val SIGN_LIMIT = 44.0
    private val SIGN_LORRY = 42.0
    private val SIGN_CAM = 40.0
    // (the report and incident pins: 34 was too small to notice while driving, so half as big again)
    private val SIGN_HAZ = 50.0
    private val SIGN_SMALL = 28.0
    /** The beacon pair's width (both poles), in the app's units: the globes about 9 units across, the poles about 45 apart. */
    private val SIGN_BEACON = 56.0
    private val SIGN_FAV = 36.0
    /** The petrol, charger and car park icons' width, in the app's units. */
    private val SIGN_POI = 38.0
    /**
     * How much bigger than real life the 3D beacons are drawn (the model is a 2 m pole), so they can be seen from driving zoom: at
     * 1.6 times they were specks on a phone (#605), and at 5 times at driving zoom still too small (doubled). Bigger as you zoom out, so they stay about the same size on screen, and not
     * growing past 5.2 times close in, where they'd tower over the houses.
     */
    private fun beaconScale(): Expression {
        // (only about half as tall as wide: blown up evenly they towered over the street, though their size was right)
        fun s(v: Double) = "[\"literal\",[$v,$v,${v * 0.55}]]"
        return Expression.fromRaw("[\"interpolate\",[\"linear\"],[\"zoom\"],14,${s(18.0)},16,${s(13.0)},17,${s(10.0)},18,${s(7.0)},19,${s(5.2)}]")
    }
    /** Each sign layer and how its size is worked out, so they can all be resized when the screen's scale changes. */
    private val signLayers = LinkedHashMap<String, () -> Expression>()
    private fun sized(layerId: String, f: () -> Expression): Expression { signLayers[layerId] = f; return f() }

    /** How a sign's size changes with zoom: a little smaller zoomed out, full size close up (it used to vary eightfold). */
    // (full size from town level outwards: they used to shrink to 70% zoomed out, where they were hard to see; a little bigger close in)
    private val signZooms = listOf(10.0 to 1.0, 12.0 to 1.0, 13.0 to 1.0, 15.0 to 1.0, 17.0 to 1.1, 19.0 to 1.15)

    /** How wide a sign is at full size, in the app's own screen units, and so how wide it shows on the map at [z]. */
    private fun signWidth(baseUi: Double, z: Double, f: Double, routeMin: Boolean = true): Double =
        if (routeMin) maxOf(baseUi * kEff * f, 1.5 * routeAt(z)) else baseUi * kEff * f

    /**
     * [uiK] for sizing signs and cards on the map. On the car screen they follow the same unit as the car's cards, 1.4 times over,
     * kept so the speed limit sign is 7 to 9% of the screen's short edge ([ScreenFit.carSignPx]), growing with Overall size. They
     * used to be worked out from the pixels alone, apart from the cards, and the two didn't agree (TheHairforce #449, joebGer19
     * #455, desko1973 #470).
     */
    private val carShortPx: Int by lazy {
        try { val dm = ctx.resources.displayMetrics; minOf(dm.widthPixels, dm.heightPixels) } catch (e: Throwable) { 720 }
    }
    private val kEff: Double get() = if (onCar) {
        val pr = pixelRatioUsed.coerceAtLeast(0.5f)
        // (the cards' unit at Overall size 100%: what the car screen sent with setUiPx, without Overall size)
        val unit = (uiK * pr / carUser).toFloat()
        (ScreenFit.carSignPx(unit, carShortPx) * carUser / pr).coerceIn(0.4, 3.0)
    } else uiK

    /**
     * The size for a sign on the map drawn from picture [id] (or [fallbackW] map units wide when it isn't added yet): [baseUi]
     * units of the app's own screen size wide, so it's as readable as the rest of the screen and grows with it, a little smaller
     * zoomed out, and never narrower than one and a half route lines. They used to be fixed sizes of pictures drawn at a fixed
     * number of pixels, so they came out a different size on every screen. With [perFeature], each feature's "sc" (its own size
     * setting) multiplies it too.
     */
    private fun signSize(id: String, baseUi: Double, perFeature: Boolean = false, fallbackW: Float = 48f, routeMin: Boolean = true): Expression {
        val w = (imgW[id] ?: fallbackW).coerceAtLeast(4f).toDouble()
        val args = ArrayList<Expression>()
        args += Expression.linear(); args += Expression.zoom()
        for ((z, f) in signZooms) {
            val size = signWidth(baseUi, z, f, routeMin) / w
            args += lit(z)
            args += if (perFeature) Expression.product(lit(size), Expression.coalesce(Expression.get("sc"), lit(1.0))) else lit(size)
        }
        return Expression.interpolate(*args.toTypedArray())
    }

    /** How thick the route is drawn overall (1 = the standard width): Settings › Route line width. */
    private val ROUTE_K: Float get() = customRouteK

    // ---- the GPX track (GitHub #153) ----
    private var trackPts: List<LL> = emptyList()
    /** Fainter while you drive it, so your route line on top reads first. */
    private var trackFaint = false
    /** The line is a walk (blue), not a GPX track (pink). */
    private var trackWalk = false
    private var trackBike = false
    // (a ride is blue like a walk: green was hard to see among the green traffic lines)
    private fun trackColor(): String = if (trackWalk) "#2E7CF6" else "#D4537E"

    private fun trackFeatures(): FeatureCollection {
        val p = trackPts
        if (p.size < 2) return empty()
        val a = Feature.fromGeometry(Point.fromLngLat(p.first().lon, p.first().lat)).apply { addNumberProperty("end", 0) }
        val b = Feature.fromGeometry(Point.fromLngLat(p.last().lon, p.last().lat)).apply { addNumberProperty("end", 1) }
        return FeatureCollection.fromFeatures(listOf(line(p), a, b))
    }

    /** Shows a GPX track on the map (empty to take it away); [faint] while it's being driven. */
    /** The line of a GPX track (pink), or a walk or ride ([walk]: blue). */
    fun setTrack(pts: List<LL>, faint: Boolean = false, walk: Boolean = false, bike: Boolean = false) {
        main0.post {
            try {
                trackPts = pts; trackFaint = faint; trackWalk = walk; trackBike = bike
                mirror?.track(pts, faint)
                srcM("dl-track")?.featureCollection(trackFeatures())
                style?.let { st -> if (st.styleLayerExists("dl-track-line")) {
                    st.setStyleLayerProperty("dl-track-line", "line-opacity", Value.valueOf(if (faint) 0.45 else 0.9))
                    st.setStyleLayerProperty("dl-track-line", "line-color", Value.valueOf(trackColor()))
                } }
            } catch (e: Throwable) { }
        }
    }

    private fun line(p: List<LL>): Feature =
        Feature.fromGeometry(LineString.fromLngLats(p.map { Point.fromLngLat(it.lon, it.lat) }))

    private fun lineSev(p: List<LL>, level: Number): Feature {
        val f = line(p)
        f.addNumberProperty("sev", level)
        return f
    }

    /**
     * [seg] as lines coloured by traffic, where each point's level is [level] of its index from [firstIdx]. With blending on, the
     * colour runs from one level to the next over about 150 m each side of where it changes, in short pieces of in-between levels
     * (about 25 m each), instead of changing in one step (#334).
     */
    private fun trafficRuns(seg: List<LL>, firstIdx: Int, level: (Int) -> Int, out: ArrayList<Feature>) {
        if (seg.size < 2) return
        // the plain runs, as before
        val runs = ArrayList<Triple<Int, Int, Int>>()   // start index, end index (inclusive), level
        var start = 0; var cur = level(firstIdx)
        for (j in 1 until seg.size - 1) {
            val l = level(firstIdx + j)
            if (l != cur) { runs += Triple(start, j, cur); start = j; cur = l }
        }
        runs += Triple(start, seg.size - 1, cur)
        if (!blendTraffic || runs.size == 1) { for ((a, b, l) in runs) out += lineSev(seg.subList(a, b + 1), l); return }
        val cum = DoubleArray(seg.size); for (j in 1 until seg.size) cum[j] = cum[j - 1] + Geo.dist(seg[j - 1], seg[j])
        // where each change is, and the levels either side
        val changes = (1 until runs.size).map { k -> Triple(cum[runs[k].first], runs[k - 1].third, runs[k].third) }
        fun at(d: Double): LL {
            var i = java.util.Arrays.binarySearch(cum, d).let { if (it >= 0) it else -it - 2 }.coerceIn(0, seg.size - 2)
            val span = cum[i + 1] - cum[i]; val t = if (span > 0) ((d - cum[i]) / span).coerceIn(0.0, 1.0) else 0.0
            val a = seg[i]; val b = seg[i + 1]
            return LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
        }
        // the cuts: every route point, plus every 25 m inside a blend; each piece gets the level at its middle
        val total = cum.last()
        val cuts = java.util.TreeSet<Double>(); for (c0 in cum) cuts += c0
        for ((d, _, _) in changes) { var x = maxOf(0.0, d - 150.0); while (x < minOf(total, d + 150.0)) { cuts += x; x += 25.0 } }
        fun sevAt(d: Double): Double {
            var best = Double.MAX_VALUE; var v = 0.0; var near = false
            for ((cd, a, b) in changes) { val off = d - cd; if (kotlin.math.abs(off) < 150.0 && kotlin.math.abs(off) < best) { best = kotlin.math.abs(off); near = true
                val t = ((off + 150.0) / 300.0).coerceIn(0.0, 1.0); val sm = t * t * (3 - 2 * t); v = a + (b - a) * sm } }
            if (near) return v
            val k = runs.indexOfLast { cum[it.first] <= d }.coerceAtLeast(0); return runs[k].third.toDouble()
        }
        val list = cuts.toList()
        var pts = arrayListOf(at(list[0])); var lvl = Math.round(sevAt((list[0] + list.getOrElse(1) { list[0] }) / 2) * 10) / 10.0
        for (i in 1 until list.size) {
            val mid = (list[i - 1] + list[i]) / 2
            val l = Math.round(sevAt(mid) * 10) / 10.0
            val p = at(list[i])
            if (l != lvl && pts.size >= 2) { out += lineSev(pts, lvl); pts = arrayListOf(pts.last()) }
            lvl = l; pts += p
        }
        if (pts.size >= 2) out += lineSev(pts, lvl)
    }

    private var mainSev: IntArray? = null
    private var mainUnknown: BooleanArray? = null
    private var mainOff = 0
    /** For each of [main]'s points the route point it stands for, where points were put in between (see [RoadLine]); null: they are the route's own, from [mainOff] on. */
    private var mainIdx: IntArray? = null
    private fun routeIndex(j: Int): Int = mainIdx?.let { if (it.isEmpty()) 0 else it[j.coerceIn(0, it.size - 1)] } ?: (mainOff + j)

    /** Route colour: blue (a deeper blue by day, like the progress bar), amber where traffic is slow, red where it's heavy. */
    // (the same colours as before, now blended: "sev" is 0 for clear, 1 slow and 2 heavy, and between those where one turns into the
    // next along the route, #334. Whole numbers come out exactly as they did)
    private fun sevColor(im: Boolean = false, day: Boolean = false): Expression {
        fun rgba(hex: String): String { val c = android.graphics.Color.parseColor(hex)
            return "\"rgba(${android.graphics.Color.red(c)},${android.graphics.Color.green(c)},${android.graphics.Color.blue(c)},${String.format(java.util.Locale.US, "%.3f", android.graphics.Color.alpha(c) / 255.0)})\"" }
        // (by day on TomTom's map in the Horizon colours a deeper blue, with a white edge, as in TomTom's own examples)
        // (the Horizon app theme: a deeper blue, as Mapbox's navigation demo draws it)
        val base = rgba(customRouteCol() ?: if (richRoute) (if (day) "#2F6BF6" else "#2E8BFF")
            else if (day) (if (ownLookMap() && hzFamily()) "#1E6FE0" else "#2A7BE4") else if (im) "#2FC4F5" else "#4CC9FF")
        return Expression.fromRaw("[\"interpolate\",[\"linear\"],[\"to-number\",[\"get\",\"sev\"],0],0,$base,1,${rgba(if (im) "#F9AB00" else "#FFB020")},2,${rgba(if (im) "#D93025" else "#FF4D4D")}]")
    }

    /** Settings › On the map › Blend traffic colours (#334). */
    /**
     * Settings › Screen › App theme › Horizon, on the map: the route in a deeper blue with a dark edge at night (white by day), a big
     * blue arrow for you, fuel / charger / car park markers as squares on a dot, flat route-time cards and warm brown buildings at night.
     */
    @Volatile private var richRoute = false
    private fun routeCaseRich(day: Boolean) = if (day) ROUTE_EDGE_DAY else "#1C56C4"
    /** The route line's edge by day: a light blue (white disappeared into the light map and made the line look thinner than at night). */
    private val ROUTE_EDGE_DAY get() = "#8AB6F0"
    fun setRichRoute(on: Boolean) {
        // the map itself looks the same in both app themes (owner's choice): only the panels and buttons change, so this stays off
        val want = false
        if (want == richRoute) return
        richRoute = want
        // the route's colours changed in place (no reload of the map)
        main0.post {
            try {
                val st = style ?: return@post
                val im = theme == "immersive"; val day = !nightStyle
                for (id in listOf("dl-route-line", "dl-route-glow", "dl-route-xray")) if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "line-color", sevColor(im, day))
                if (st.styleLayerExists("dl-route-casing")) st.setStyleLayerProperty("dl-route-casing", "line-color", Value.valueOf(
                    if (want && customRouteCol() == null) routeCaseRich(day)
                    else if (day) ROUTE_EDGE_DAY else if (im) "#D4F4FF" else "#eaf2ff"))
                // your arrow, the fuel / charger / car park markers and the buildings' colour at night
                locatorCache = null
                if (st.styleLayerExists("dl-me-arrow")) { flatArrow = flatArrowBitmap(im); addImg(st, "dl-arrow", flatArrow!!) }
                if (st.styleLayerExists("dl-poi-icons")) {
                    addPoiImgs(st)
                    st.setStyleLayerProperty("dl-poi-icons", "icon-anchor", Value.valueOf(if (want) "bottom" else "center"))
                }
                if (buildingsTinted) setBase("colorBuildings", Value.valueOf(nightBuildings()))
            } catch (e: Throwable) { android.util.Log.w("MapBinding", "rich route: ${e.message}") }
        }
    }

    @Volatile private var blendTraffic = true
    fun setBlendTraffic(on: Boolean) { if (on == blendTraffic) return; blendTraffic = on; main0.post { try { setLine(main) } catch (e: Exception) { } } }

    private fun pushAll() {
        pushLive(); pushRadar(); pushSatFallback(); pushTurn()
        pushRoute(); pushDest(); pushFlags(); pushMe(); pushHazards(); pushCams(); pushSignals()
    }

    private var cams: List<LL> = emptyList()

    /** The speed cameras around you, shown on the map whether or not you're on a route. */
    // ---- number-plate (ALPR) cameras: where they are and what they are ("Flock Safety"), from OpenStreetMap ----
    @Volatile private var alprs: List<Pair<LL, String>> = emptyList()
    /** A number-plate camera on the map was tapped: what it is. */
    var onAlprTap: ((String) -> Unit)? = null
    /** A report (accident, police…) tapped on the map, with where it is. False: there is no card for it, so the tap is for whatever else is there. */
    var onReportTap: ((LL) -> Boolean)? = null

    /** The report nearest a tap, of any kind and with or without its small badge: they stand on their tip, so it is their middle that is looked at. */
    private fun reportBadgeAt(sp: android.graphics.PointF): LL? {
        val list = hazards.filter { it.second % 16 in 1..8 }
        // (they aren't drawn from further out than this)
        if (list.isEmpty() || !(zoomNow() >= 12.0)) return null
        val dp = mapView.resources.displayMetrics.density
        var best: LL? = null; var bd = 28f * dp * 28f * dp
        for ((p, _) in list) {
            val px = try { pxFor(Point.fromLngLat(p.lon, p.lat)) } catch (e: Throwable) { continue }
            val dx = px.x.toFloat() - sp.x; val dy = px.y.toFloat() - 18f * dp - sp.y
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = p }
        }
        return best
    }

    /** A roadworks or closure sign was tapped. False: there is no card for it, so the tap is for whatever else is there. */
    var onSignTap: ((LL, Boolean) -> Boolean)? = null

    /** The roadworks (1) or closure (2) sign under the finger: they stand on their tip, so it is their middle that is looked at. */
    private fun signAt(sp: android.graphics.PointF): Pair<LL, Int>? {
        val list = hazards.filter { it.second == 1 || it.second == 2 }
        // (they aren't drawn from further out than this)
        if (list.isEmpty() || !(zoomNow() >= 12.0)) return null
        val dp = mapView.resources.displayMetrics.density
        var best: Pair<LL, Int>? = null; var bd = 26f * dp * 26f * dp
        for (h in list) {
            val px = try { pxFor(Point.fromLngLat(h.first.lon, h.first.lat)) } catch (e: Throwable) { continue }
            val dx = px.x.toFloat() - sp.x; val dy = px.y.toFloat() - 18f * dp - sp.y
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = h }
        }
        return best
    }

    fun setAlpr(list: List<Pair<LL, String>>) {
        main0.post { if (list != alprs) { alprs = list; pushAlpr() } }
    }

    // ---- your own cameras and speed-check zones ----
    private var mine: List<MyCams.Item> = emptyList()
    /** One of your own cameras or zones was tapped. */
    var onMineTap: ((MyCams.Item) -> Unit)? = null
    fun setMine(list: List<MyCams.Item>) { main0.post { if (list !== mine) { mine = list; pushMine() } } }

    private fun pushMine() {
        try {
            srcM("dl-mycams")?.featureCollection(FeatureCollection.fromFeatures(mine.map { i ->
                Feature.fromGeometry(Point.fromLngLat(i.pos.lon, i.pos.lat)).also { it.addStringProperty("img", if (i.zone) "dl-mycam-1" else "dl-mycam-0") } }))
            srcM("dl-myzones")?.featureCollection(FeatureCollection.fromFeatures(mine.filter { it.zone }.map { line(it.pts) }))
        } catch (e: Exception) { }
    }

    /** Your own camera or zone sign under screen point [sp], within about 28 dp of it. */
    private fun mineAt(sp: android.graphics.PointF): MyCams.Item? {
        val at = me ?: mine.firstOrNull()?.pos ?: return null
        val reach = 28f * mapView.resources.displayMetrics.density
        var best: MyCams.Item? = null; var bd = reach * reach
        // (the nearest few hundred at most are ever kept, and only those drawn can be under a finger)
        for (i in mine) {
            if (Geo.dist(at, i.pos) > 400_000.0) continue
            val px = try { pxFor(Point.fromLngLat(i.pos.lon, i.pos.lat)) } catch (e: Throwable) { continue }
            val dx = px.x.toFloat() - sp.x; val dy = px.y.toFloat() - sp.y
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    /** The way the map faces now. */
    fun bearingNow(): Double = try { camState().bearing } catch (e: Throwable) { 0.0 }

    /** Which way the road at [p] goes (either way along it), or null when the map there isn't read yet. */
    fun roadDir(p: LL): Double? = try { roadDirAt(p)?.first } catch (e: Throwable) { null }

    private fun pushAlpr() {
        val s = srcM("dl-alpr") ?: return
        try { s.featureCollection(FeatureCollection.fromFeatures(alprs.map { Feature.fromGeometry(Point.fromLngLat(it.first.lon, it.first.lat)) })) } catch (e: Exception) { }
    }

    /** The number-plate camera drawn under screen point [sp] (within a finger's width), or null. */
    private fun alprAt(sp: android.graphics.PointF): Pair<LL, String>? {
        val list = alprs
        if (list.isEmpty()) return null
        val reach = 28f * mapView.resources.displayMetrics.density
        var best: Pair<LL, String>? = null
        var bd = reach * reach
        for (a in list) {
            val px = try { pxFor(Point.fromLngLat(a.first.lon, a.first.lat)) } catch (e: Throwable) { continue }
            val dx = px.x.toFloat() - sp.x
            val dy = px.y.toFloat() - sp.y
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = a }
        }
        return best
    }

    /** A lorry's limits on the map: where, the sign's text ("4.1m", "7.5t"), and whether the lorry is over it (red). */
    @Volatile private var limits: List<Triple<LL, String, Boolean>> = emptyList()
    @Volatile private var speedChange: List<Pair<LL, String>> = emptyList()
    /** The sign pictures already added to the current map style (they go when the style changes). */
    private val limImgs = HashSet<String>()

    fun setLimits(list: List<Triple<LL, String, Boolean>>) {
        main0.post { if (list != limits) { limits = list; pushLimits() } }
    }

    /** A speed limit's sign on the route line where it starts; at [before], a little sooner, when a traffic light is there. */
    class LimitAt(val pos: LL, val text: String, val before: LL?)
    /** The next posted speed-limit changes on the route: usually one, more when they follow each other closely. */
    fun setSpeedChanges(signs: List<LimitAt>, board: String) {
        val next = signs.map { (if (it.before != null && signalsOn) RouteLimitsAhead.clearOf(it.pos, it.before, signalPts) else it.pos) to it.text }
        main0.post { if (next != speedChange || board != limitBoard) { speedChange = next; limitBoard = board; pushLimits() } }
    }
    fun clearSpeedChanges() { main0.post { if (speedChange.isNotEmpty()) { speedChange = emptyList(); pushLimits() } } }
    /** How speed limit signs look here: "round" (the red ring), "us" or "ca" (the white board), like the main sign. */
    @Volatile private var limitBoard = "round"


    // ---- the speed limit signs on the route: sized with the screen (see signSize), times Settings › On the map › Limit signs on the route ----
    private var limScale = 1.0
    fun setRouteLimitSize(pct: Int) {
        val v = pct.coerceIn(50, 250) / 100.0
        if (v == limScale) return
        limScale = v
        val st = style ?: return
        try { if (st.styleLayerExists("dl-lim")) (layer("dl-lim") as? SymbolLayer)?.iconSize(limSizeExpr()) } catch (e: Throwable) { }
    }
    // (the zoom has to be the outermost part: Mapbox refuses a zoom curve inside a case, and then the whole layer was never added,
    // so neither the speed limit sign on the route nor the lorry signs ever showed. Lorry signs keep their own size)
    private fun limSizeExpr(): Expression {
        val isSpeed = Expression.eq(Expression.get("k"), lit(0))
        // (both pictures' real widths on the map: the round speed sign is 54 units, the lorry sign 104 pixels at the default density)
        val lorryW = 104f / ((Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8).density.takeIf { it > 0 } ?: 160) / 160f)
        val args = ArrayList<Expression>()
        args += Expression.linear(); args += Expression.zoom()
        for ((z, f) in signZooms) {
            args += lit(z); args += Expression.switchCase(isSpeed, lit(signWidth(SIGN_LIMIT, z, f) / 54.0 * limBoost),
                lit(signWidth(SIGN_LORRY, z, f) / lorryW))
        }
        return Expression.interpolate(*args.toTypedArray())
    }

    private fun pushLimits() {
        val st = style ?: return
        val s = srcM("dl-lim") ?: return
        try {
            val feats = ArrayList<Feature>()
            for ((p, text, over) in limits.take(60)) {
                val id = "dl-lim-" + (if (over) "r-" else "w-") + text
                if (limImgs.add(id)) addImg(st, id, limitBitmap(text, over))
                feats += Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addStringProperty("img", id); it.addNumberProperty("k", 1) }
            }
            // the next speed limit change on the route: the main sign's own look, larger, with a white halo (it was too small,
            // and covered by the road names)
            for ((p, text) in speedChange) {
                val id = "dl-lim-sp-$limitBoard-$text"
                if (limImgs.add(id)) addImg(st, id, routeLimitBitmap(text, limitBoard))
                // (on the line as it's drawn, also where that has moved into your lane)
                val q = onShift(p)
                feats += Feature.fromGeometry(Point.fromLngLat(q.lon, q.lat)).also { it.addStringProperty("img", id); it.addNumberProperty("k", 0) }
            }
            s.featureCollection(FeatureCollection.fromFeatures(feats))
        } catch (e: Throwable) { }
    }

    /**
     * The next speed limit on the route, drawn like the main sign: the domed roundel with its shaded red ring, or the US / Canada
     * board, on a white halo so it stands out from the map. Sized for the screen's density (the old one was a fixed 104 pixels,
     * tiny on a sharp screen).
     */
    private fun routeLimitBitmap(text: String, board: String): Bitmap {
        // (drawn at twice the detail and marked so, the same size on the map: it's shown half as big again or more now, and
        // stayed sharp only when drawn bigger)
        val d = mapView.resources.displayMetrics.density * 2f
        val tf = if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, 900, false) else android.graphics.Typeface.DEFAULT_BOLD
        val n0 = text.toIntOrNull() ?: 0
        fun p(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        if (board == "us" || board == "ca") {
            val w = (44f * d).toInt(); val h = (54f * d).toInt(); val m = 3f * d
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.density = mapView.resources.displayMetrics.densityDpi * 2
            val c = Canvas(bmp)
            c.drawRoundRect(RectF(m, m + 1.5f * d, w - m, h - m + 1.5f * d), 7f * d, 7f * d, p(0x55000000))
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h - 1.5f * d), 8f * d, 8f * d, p(0xFFFFFFFF.toInt()))
            c.drawRoundRect(RectF(m, m, w - m, h - m - 1.5f * d), 6f * d, 6f * d, p(0xFF151515.toInt()))
            c.drawRoundRect(RectF(m + 2f * d, m + 2f * d, w - m - 2f * d, h - m - 3.5f * d), 4.5f * d, 4.5f * d, p(0xFFFFFFFF.toInt()))
            val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF151515.toInt(); textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD; textSize = 6.2f * d }
            val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); textAlign = Paint.Align.CENTER; typeface = tf; textSize = (if (n0 >= 100) 15f else 19f) * d }
            if (board == "ca") c.drawText("MAXIMUM", w / 2f, 15f * d, small)
            else { c.drawText("SPEED", w / 2f, 13.5f * d, small); c.drawText("LIMIT", w / 2f, 20.5f * d, small) }
            c.drawText(text, w / 2f, 42f * d, big)
            return bmp
        }
        val size = (54f * d).toInt()
        // marked with the map's own screen density, as it's drawn at it: left unmarked it took the phone's, so on the car screen (a
        // lower density) the sign came out a fraction of its size (as the "what's here" card did, #240)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.density = mapView.resources.displayMetrics.densityDpi * 2
        val c = Canvas(bmp)
        val cx = size / 2f; val cy = size / 2f - 1f * d
        val halo = size / 2f - 1.5f * d
        val r = halo - 3f * d
        c.drawCircle(cx, cy + 1.5f * d, halo, p(0x55000000))
        c.drawCircle(cx, cy, halo, p(0xFFFFFFFF.toInt()))
        c.drawCircle(cx, cy, r, p(0xFF7A0A14.toInt()))
        c.drawCircle(cx, cy, r * 0.965f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, cy - r, 0f, cy + r, intArrayOf(0xFFFF5A5F.toInt(), 0xFFE0142B.toInt(), 0xFFB30C1F.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        })
        val face = r * 0.74f
        c.drawCircle(cx, cy, face + r * 0.03f, p(0x33000000))
        c.drawCircle(cx, cy, face, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(cx - face * 0.25f, cy - face * 0.35f, face * 1.5f,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFF1F1F3.toInt(), 0xFFE1E2E6.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111111.toInt(); textAlign = Paint.Align.CENTER; typeface = tf; letterSpacing = -0.03f
            textSize = 2f * r * (if (n0 >= 100) 0.31f else 0.39f)
        }
        val b = android.graphics.Rect(); tp.getTextBounds(text, 0, text.length, b)
        c.drawText(text, cx, cy - (b.top + b.bottom) / 2f, tp)
        return bmp
    }

    /** A round limit sign: white with a red ring and the limit in black, or filled red when the lorry is over the limit. */
    private fun limitBitmap(text: String, over: Boolean): Bitmap {
        val n = 104
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = n / 2f
        fun p(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        c.drawCircle(cx, cx + 2f, 46f, p(0x55000000))
        c.drawCircle(cx, cx, 46f, p(0xFFD93025.toInt()))
        c.drawCircle(cx, cx, 36f, p(if (over) 0xFFFFE3E0.toInt() else 0xFFFFFFFF.toInt()))
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF202124.toInt(); textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD
            textSize = if (text.length <= 4) 24f else if (text.length <= 5) 20f else 17f
        }
        c.drawText(text, cx, cx + tp.textSize * 0.36f, tp)
        return bmp
    }

    /** The purple eye badge for a number-plate camera. */
    private fun alprBitmap(): Bitmap {
        val n = 96
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = n / 2f
        fun p(col: Int, st: Paint.Style = Paint.Style.FILL, w: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = st; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        c.drawCircle(cx, cx + 2f, 38f, p(0x55000000))
        c.drawCircle(cx, cx, 38f, p(0xFFFFFFFF.toInt()))
        c.drawCircle(cx, cx, 32f, p(0xFF6A3FD1.toInt()))
        // an eye: the almond outline and the pupil
        val eye = android.graphics.Path().apply {
            moveTo(cx - 22f, cx)
            quadTo(cx, cx - 22f, cx + 22f, cx)
            quadTo(cx, cx + 22f, cx - 22f, cx)
            close()
        }
        c.drawPath(eye, p(0xFFFFFFFF.toInt(), Paint.Style.STROKE, 5f))
        c.drawCircle(cx, cx, 7f, p(0xFFFFFFFF.toInt()))
        return bmp
    }

    /** The cameras to show; the first [far] are on your route, and show however far out the map is. */
    fun setCameras(list: List<LL>, far: Int = 0) {
        main0.post { if (list != cams || far != camsFar) { cams = list; camsFar = far; pushCams() } }
    }
    private var camsFar = 0

    private fun pushCams() {
        val s = srcM("dl-cams") ?: return
        try { s.featureCollection(FeatureCollection.fromFeatures(cams.mapIndexed { i, c -> Feature.fromGeometry(Point.fromLngLat(c.lon, c.lat)).also { f ->
            if (Overpass.isRedLight(c)) f.addNumberProperty("rl", 1); if (i < camsFar) f.addNumberProperty("way", 1) } })) } catch (e: Exception) { }
        // the 3D cameras face you (turned towards where you are now), standing at your own side's kerb
        val m = srcM("dl-cams-m") ?: return
        try {
            val here = me
            m.featureCollection(FeatureCollection.fromFeatures(cams.take(200).map { c ->
                val b = if (here != null) Geo.bearing(here, c) else 0.0
                val at = kerb(c, b, 4.0)
                Furniture.point(at.lat, at.lon, b)
            }))
        } catch (e: Exception) { }
    }

    // (never throws: asking a style that's being replaced by a newer one is an error in the map engine, and these are called from
    // posted jobs that can run just as the map reloads; that was a crash in the old map engine)
    private fun src(id: String): GeoJsonSource? = try { style?.getSourceAs<GeoJsonSource>(id) } catch (e: Throwable) { null }

    /** The route line's stretch moved into the lane you need before a junction (from the road's line, back onto it), or empty. */
    private var routeShift: List<LL> = emptyList()

    fun setRouteShift(pts: List<LL>) {
        main0.post {
            if (pts.isEmpty() && routeShift.isEmpty()) return@post
            routeShift = pts
            try { setLine(main) } catch (e: Throwable) { }
            if (speedChange.isNotEmpty()) pushLimits()
        }
    }

    /** [p] moved onto the lane stretch when it's alongside it (within 10 m), else as it is. */
    private fun onShift(p: LL): LL = MapRouteGeometry.shiftPoint(p, routeShift)

    /**
     * [pts] with the lane stretch spliced in (where its ends sit on the line), and for each point the index of the route point it
     * stands for (so the traffic colours stay in the right places). Lane points already behind you are left out.
     */
    private fun withShift(pts: List<LL>): Pair<List<LL>, IntArray?> = MapRouteGeometry.spliceShift(pts, routeShift)
    /** The route line as it's drawn: moved into your lane, its corners rounded. */
    private fun drawn(pts: List<LL>): Pair<List<LL>, IntArray?> = withShift(pts).let { (p, i) -> MapRouteGeometry.roundCorners(p, i) }

    private fun setLine(pts0: List<LL>) {
        // (the map you see gets the line moved into your lane too: it was sent the road's own line, so the lit lane and the turn arrow
        // were in one place and the route line in another)
        val (pts, origIdx) = drawn(pts0)
        mirror?.route(pts, alts)
        fitTurn(pts)
        val s = srcM("dl-route") ?: return
        try { srcM("dl-flow")?.featureCollection(if (pts.size < 2) FeatureCollection.fromFeatures(ArrayList<Feature>()) else FeatureCollection.fromFeatures(arrayListOf(line(pts)))) } catch (e: Exception) { }
        if (pts.size < 2) { s.featureCollection(empty()); return }
        val sev = mainSev
        fun level(j0: Int): Int { val j = routeIndex(origIdx?.getOrNull(j0) ?: j0); return if (sev != null && j in sev.indices) sev[j] else 0 }
        // where the turn arrow is drawn, the route line underneath is left out (cut at the exact points where the arrow starts and ends,
        // not at the nearest route point), so none of it shows round the arrow's edges
        // ...but only while the arrow is drawn (zoom 13 and in): zoomed further out the arrow isn't shown, and the cut left a gap
        val cut = if (cutZoomOk()) turnCut else null
        cutActive = cut != null
        val feats = ArrayList<Feature>()
        fun addRun(seg: List<LL>, firstIdx: Int) = trafficRuns(seg, firstIdx, ::level, feats)
        val pa = cut?.firstOrNull()?.let { MapRouteGeometry.projectOn(pts, it) }
        val pb = cut?.lastOrNull()?.let { MapRouteGeometry.projectOn(pts, it) }
        if (pa != null && pb != null && pb.first > pa.first) {
            // before the arrow: up to the arrow's start point
            addRun(pts.subList(0, pa.first + 1) + pa.second, 0)
            // after the arrow: from its end point on
            addRun(listOf(pb.second) + pts.subList(pb.first + 1, pts.size), pb.first)
        } else addRun(pts, 0)
        s.featureCollection(FeatureCollection.fromFeatures(feats))
        // (the MapLibre map draws the route itself: its slow and stopped stretches go to it too, or its route stayed all blue)
        mirror?.let { m ->
            val slow = feats.filter { (it.getNumberProperty("sev")?.toDouble() ?: 0.0) > 0.0 }
            val json = FeatureCollection.fromFeatures(slow).toJson()
            if (json != mirTrafficSent) { mirTrafficSent = json; m.routeTraffic(json) }
            // (and with Horizon's own traffic, where it isn't known)
            val un = mainUnknown
            val hollow = if (un == null) HorizonTraffic.NONE else FeatureCollection.fromFeatures(
                HorizonTraffic.runs(pts.size - 1) { j0 -> un.getOrElse(routeIndex(origIdx?.getOrNull(j0) ?: j0)) { false } && level(j0) == 0 }.map { (a, b) -> line(pts.subList(a, b + 1)) }).toJson()
            if (hollow != mirUnknownSent) { mirUnknownSent = hollow; m.routeUnknown(hollow) }
        }
    }
    private var mirTrafficSent: String? = null
    private var mirUnknownSent: String = HorizonTraffic.NONE


    private fun pushRoute() {
        setLine(main)
        srcM("dl-alts")?.featureCollection(FeatureCollection.fromFeatures(ArrayList(alts.filter { it.size >= 2 }.map { line(it) })))
    }

    private var hazards: List<Pair<LL, Int>> = emptyList()
    /** Map icons by kind: camera, roadworks, closure, police, accident, hazard, breakdown, mobile camera, traffic jam. */
    private val hazardNames = arrayOf("dl-hz-cam", "dl-hz-work", "dl-hz-closed", "dl-hz-police", "dl-hz-accident", "dl-hz-hazard", "dl-hz-breakdown", "dl-hz-mobilecam", "dl-hz-traffic")

    /**
     * The part of the world on screen as (west, south, east, north), for asking for shared road reports there; null before the map
     * is ready or when it's tilted so far the box makes no sense. Cheap: no drawing, just the camera's arithmetic (main thread).
     */
    fun visibleBox(): DoubleArray? = try {
        val m = camMap
        if (m != null) m.visibleBounds()
        else { val b = mbMap.coordinateBoundsForCamera(mbMap.cameraState.toCameraOptions()); doubleArrayOf(b.west(), b.south(), b.east(), b.north()) }
    } catch (e: Throwable) { null }

    /**
     * Icons for speed cameras (0), roadworks (1) and closures (2) along the route, and reports (3-8). A kind can carry a small badge
     * as kind + 16 * badge: 1 a green tick (another driver's report, confirmed), 2-9 how many are grouped there, 10 "9+".
     */
    fun setHazards(list: List<Pair<LL, Int>>) { hazards = list; pushHazards() }

    // ---- the speed camera badge's size (Settings > Map look > On your route > Speed camera size): 50% to 350% ----
    private var camScale = 1.0
    fun setCameraSize(pct: Int) {
        val v = pct.coerceIn(50, 350) / 100.0
        if (v == camScale) return
        val before = camDetail()
        camScale = v
        val st = style ?: return
        if (camDetail() != before) { addImg(st, "dl-hz-cam", cameraBitmap()); addImg(st, "dl-hz-camrl", cameraBitmap(true)) }
        try { if (st.styleLayerExists("dl-cams")) (layer("dl-cams") as? SymbolLayer)?.iconSize(camsSize()) } catch (e: Throwable) { }
        try { if (st.styleLayerExists("dl-cams-far")) (layer("dl-cams-far") as? SymbolLayer)?.iconSize(camsFarSize()) } catch (e: Throwable) { }
        pushHazards()
    }
    /** How many times over the camera badge is drawn: twice over (for sharpness) once it's set above 150%. */
    private fun camDetail() = if (camScale > 1.5) 2 else 1
    /** Every camera around you: the badge's size by zoom, times the setting. */
    // (the camera badge a little bigger than the other signs, as it always was, times its size setting)
    private fun camsSize(): Expression = signSize("dl-hz-cam", SIGN_CAM * camScale)
    /** The same size where that layer takes over, down to two thirds of it. */
    private fun camsFarSize(): Expression {
        val full = signWidth(SIGN_CAM * camScale, 12.0, 1.0) / (imgW["dl-hz-cam"] ?: 48f).coerceAtLeast(4f)
        return Expression.interpolate(Expression.linear(), Expression.zoom(), lit(7.0), lit(full * 0.66), lit(12.0), lit(full))
    }

    // ---- the other signs on the route (roadworks, closures, hazards and reports): Settings > On the map > Hazard sign size ----
    // (sized with the screen at 100%, see signSize)
    private var hazScale = 1.0
    fun setHazardSize(pct: Int) {
        val v = pct.coerceIn(50, 300) / 100.0
        if (v == hazScale) return
        hazScale = v
        pushHazards()
    }

    private fun pushHazards() {
        val s = srcM("dl-hazards") ?: return
        val fs = hazards.map { (p, k0) ->
            val k = k0 % 16; val badge = k0 / 16
            Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also {
                val img = hazardNames[k.coerceIn(0, hazardNames.size - 1)]
                it.addStringProperty("img", img)
                if (badge in 1..10) it.addStringProperty("badge", "dl-hzb-$badge")
                // the speed camera badge follows its size setting; roadworks, closures and reports follow theirs (and each picture
                // is evened out against the roadworks one the layer's size is worked out from, as they're drawn at different sizes)
                val even = (imgW["dl-hz-work"] ?: 1f) / (imgW[img] ?: imgW["dl-hz-work"] ?: 1f).coerceAtLeast(1f)
                it.addNumberProperty("sc", (if (k == 0) SIGN_CAM / SIGN_HAZ * camScale else hazScale) * even)
            }
        }
        s.featureCollection(FeatureCollection.fromFeatures(fs))
    }
    /** Round badge with a simple glyph: camera on white with a red ring, amber warning triangle, red no-entry. */
    /**
     * The speed camera badge: a solid red disc with a thick white ring, a thin dark rim round the outside and a white camera, so it
     * stands out on any map colour, day or night. Drawn larger than the other badges (it shows bigger on the map).
     */
    private fun cameraBitmap(redLight: Boolean = false): Bitmap {
        val n = 136
        // drawn with extra pixels when the size setting makes it big (the same size on the map, but sharp rather than blurry)
        val k = camDetail()
        val bmp = Bitmap.createBitmap(n * k, n * k, Bitmap.Config.ARGB_8888)
        if (k > 1) bmp.density = bmp.density * k
        val c = Canvas(bmp)
        c.scale(k.toFloat(), k.toFloat())
        val cx = n / 2f
        fun p(col: Int, st: Paint.Style = Paint.Style.FILL, w: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = st; strokeWidth = w }
        // a soft shadow under it
        c.drawCircle(cx, cx + 4f, 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000; maskFilter = android.graphics.BlurMaskFilter(6f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
        c.drawCircle(cx, cx, 60f, p(0xFF1A1A1A.toInt()))           // dark rim
        c.drawCircle(cx, cx, 57f, p(0xFFFFFFFF.toInt()))           // white ring
        // the red face, a touch lighter at the top
        c.drawCircle(cx, cx, 46f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(0f, cx - 46f, 0f, cx + 46f, 0xFFFF3B3B.toInt(), 0xFFD0101E.toInt(), android.graphics.Shader.TileMode.CLAMP)
        })
        // white camera: body, viewfinder bump, lens with a red centre
        val white = p(0xFFFFFFFF.toInt())
        c.drawRoundRect(android.graphics.RectF(cx - 27f, cx - 13f, cx + 27f, cx + 21f), 7f, 7f, white)
        c.drawRoundRect(android.graphics.RectF(cx - 11f, cx - 23f, cx + 11f, cx - 11f), 4f, 4f, white)
        c.drawCircle(cx, cx + 4f, 12f, p(0xFFD0101E.toInt()))
        c.drawCircle(cx, cx + 4f, 6.5f, white)
        if (redLight) {
            // a small traffic light overlapping the camera's lower right, so a red-light camera can be told from a speed camera
            val box = android.graphics.RectF(cx + 12f, cx - 2f, cx + 44f, cx + 56f)
            c.drawRoundRect(android.graphics.RectF(box).apply { inset(-3f, -3f) }, 11f, 11f, p(0xFFFFFFFF.toInt()))
            c.drawRoundRect(box, 9f, 9f, p(0xFF1A1A1A.toInt()))
            val lx = box.centerX()
            c.drawCircle(lx, box.top + 11f, 7f, p(0xFFFF3B30.toInt()))
            c.drawCircle(lx, box.centerY(), 7f, p(0xFF6B5A12.toInt()))
            c.drawCircle(lx, box.bottom - 11f, 7f, p(0xFF14502A.toInt()))
        }
        return bmp
    }

    /** A report's corner badge on a 96 px see-through square (the icons' size): 1 a green tick, 2-9 a count, 10 "9+". */
    private fun badgeBitmap(b: Int): Bitmap {
        val n = 96
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = n - 18f; val cy = 18f; val r = 16f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = if (b == 1) 0xFF34C759.toInt() else 0xFF121922.toInt()
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.5f; paint.color = 0xFFFFFFFF.toInt()
        c.drawCircle(cx, cy, r, paint)
        if (b == 1) {
            paint.strokeWidth = 4.5f; paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
            c.drawPath(Path().apply { moveTo(cx - 7f, cy + 0.5f); lineTo(cx - 2f, cy + 5.5f); lineTo(cx + 7.5f, cy - 5f) }, paint)
        } else {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = if (b == 10) 15f else 20f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
            c.drawText(if (b == 10) "9+" else "$b", cx, cy + (if (b == 10) 5.5f else 7f), tp)
        }
        return bmp
    }

    /** The report and incident pins (see [ReportArt]); kind 0, the fixed camera, keeps its round sign. */
    private fun hazardBitmap(kind: Int): Bitmap = if (kind == 0) cameraBitmap() else ReportArt.pin(kind, 96)
    // ---- lane arrows painted on the road ----
    class LaneMark(val pt: LL, val bearing: Double, val dir: String, val on: Boolean)
    private val laneImgs = HashSet<String>()
    private var lanePulse: android.animation.ValueAnimator? = null

    /** The lane arrows on the road are drawn this much finer than those on the lane sign, as they're shown much bigger. */
    private val LANE_ARROW_K = 3
    private fun laneBitmap(dir: String, on: Boolean, k: Int = 1): Bitmap {
        val bmp = Bitmap.createBitmap(64 * k, 80 * k, Bitmap.Config.ARGB_8888)
        // (the same screen the size above is worked out for)
        bmp.density = ctx.resources.displayMetrics.densityDpi
        val c = Canvas(bmp)
        c.scale(k.toFloat(), k.toFloat())
        val ang = when (dir) {
            "SLIGHT_LEFT" -> -45f; "LEFT" -> -90f; "SHARP_LEFT" -> -135f; "LEFT_U_TURN" -> -180f
            "SLIGHT_RIGHT" -> 45f; "RIGHT" -> 90f; "SHARP_RIGHT" -> 135f; "RIGHT_U_TURN" -> 180f
            else -> 0f
        }
        // (on the road, an arrow pointing sideways is a little shorter, so its tip stays inside the lane)
        val ar = LaneArrow.of(ang, 32f, 74f, 44f, if (k > 1 && Math.abs(ang) in 80f..100f) 18f else 26f, 10f)
        val path = android.graphics.Path()
        for (l in arrayOf(ar.shaft, ar.head)) for (i in l.indices step 2) if (i == 0) path.moveTo(l[0], l[1]) else path.lineTo(l[i], l[i + 1])
        fun draw(p: Paint) { p.strokeJoin = Paint.Join.ROUND; c.drawPath(path, p) }
        val out = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = 12f; color = if (on) 0x66000000 else 0x99000000.toInt() }
        draw(out)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = 8f
            color = if (on) 0xFFFFFFFF.toInt() else 0xB8FFFFFF.toInt()
        }
        draw(fill)
        return bmp
    }

    /** The latitude the green lane's width was worked out for (a metre is more of the screen further from the equator). */
    private var greenLat = 51.0
    private fun greenRoute(z: Double) = routeAt(z) * routeEdgeK()
    /** True while the route line runs down a drawn lane: it is then no wider than the lane, close in (see [GreenLane.inLane]). */
    private var laneFit = false
    // (the green's widths come with its line, zoom by zoom: they go by how wide the lanes to use are drawn)
    private fun greenBy(p: String): Expression = zoomedExpr(2.0, *GreenLane.ZOOMS.map { z -> z to Expression.get("$p$z") }.toTypedArray())
    private fun greenProps(f: Feature, bandM: Double): Feature {
        for (z in GreenLane.ZOOMS) {
            val zd = z.toDouble()
            val line = if (bandM > 0) GreenLane.inLane(zd, greenLat, greenRoute(zd)) else greenRoute(zd)
            val w = GreenLane.width(line)
            val light = if (bandM > 0) GreenLane.light(zd, greenLat, bandM, line) else GreenLane.glow(zd, greenLat, line)
            // (the light fades out over the part of it that shows beside the green; over several lanes only at its very edge)
            val blur = Math.min((light - w) * 0.5, if (bandM > 0) Math.max(2.0, 0.5 * GreenLane.perMetre(zd, greenLat)) else 1e9)
            f.addNumberProperty("w$z", w); f.addNumberProperty("l$z", light); f.addNumberProperty("b$z", blur)
        }
        return f
    }
    /** The lane arrows' size: as long as a painted one on the road. Their picture is as tall in screen units as [addImg] says for this screen. */
    private fun laneArrowW(): Expression {
        val high = 80.0 * LANE_ARROW_K / (ctx.resources.displayMetrics.densityDpi / 160.0).coerceAtLeast(0.1)
        return zoomed(2.0, 15 to GreenLane.arrowSize(15.0, greenLat, high), 20 to GreenLane.arrowSize(20.0, greenLat, high))
    }
    private fun greenFade(a: Double): Expression {
        val c = GreenLane.colour(nightStyle)
        fun w(x: Double) = Expression.rgba((c shr 16 and 255).toDouble(), (c shr 8 and 255).toDouble(), (c and 255).toDouble(), x)
        return Expression.interpolate(Expression.linear(), Expression.lineProgress(),
            lit(0.0), w(0.0), lit(0.2), w(a), lit(0.86), w(a), lit(1.0), w(0.0))
    }

    /**
     * The route's stretch in the lane you need, drawn green (empty: none). [band] is the middle of the lanes to use, [bandM] metres wide as
     * the map draws them: they are lit up, softly (empty: the light goes round the line itself).
     */
    fun setGreenLane(pts: List<LL>, band: List<LL> = emptyList(), bandM: Double = 0.0) {
        main0.post {
            val st = style ?: return@post
            try {
                val fit = pts.size >= 2 && band.size >= 2 && bandM > 0
                if (fit != laneFit) { laneFit = fit; mirrorLook() }
                if (pts.size < 2) { srcM("dl-lane-light")?.featureCollection(empty()); srcM("dl-lane-go")?.featureCollection(empty()); return@post }
                if (Math.abs(pts[0].lat - greenLat) > 1.0) {
                    greenLat = pts[0].lat
                    for (id in listOf("dl-lanes-off", "dl-lanes-on")) if (st.styleLayerExists(id)) (layer(id) as? SymbolLayer)?.iconSize(laneArrowW())
                }
                val m = if (fit) bandM else 0.0
                srcM("dl-lane-light")?.feature(greenProps(line(if (fit) band else pts), m))
                srcM("dl-lane-go")?.feature(greenProps(line(pts), m))
            } catch (e: Throwable) { }
        }
    }

    fun setLanes(marks: List<LaneMark>) {
        main0.post {
            val st = style ?: return@post
            val feats = ArrayList<Feature>()
            for (m in marks) {
                val name = "ln-${m.dir}-${if (m.on) 1 else 0}"
                if (laneImgs.add(name)) addImg(st, name, laneBitmap(m.dir, m.on, LANE_ARROW_K))
                val f = Feature.fromGeometry(Point.fromLngLat(m.pt.lon, m.pt.lat))
                f.addStringProperty("img", name)
                f.addNumberProperty("rot", m.bearing)
                f.addNumberProperty("on", if (m.on) 1 else 0)
                feats.add(f)
            }
            srcM("dl-lanes")?.featureCollection(FeatureCollection.fromFeatures(feats))
            val layer = lanesOnLayer
            lanePulse?.cancel(); lanePulse = null
            if (feats.isEmpty()) { try { layer?.iconOpacity(1.0); mirror?.pulse("dl-lanes-on", 1.0) } catch (e: Throwable) { }; return@post }
            lanePulse = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 600; repeatMode = android.animation.ValueAnimator.REVERSE; repeatCount = android.animation.ValueAnimator.INFINITE
                // only four brightness steps, so the map is not asked to redraw on every screen refresh just for a blink
                var lastStep = -1
                addUpdateListener {
                    val step = Math.round((it.animatedValue as Float) * 3f)
                    if (step != lastStep) {
                        lastStep = step
                        try { layer?.iconOpacity(0.7 + 0.3 * step / 3.0) } catch (e: Throwable) { }
                        try { mirror?.pulse("dl-lanes-on", 0.7 + 0.3 * step / 3.0) } catch (e: Throwable) { }
                    }
                }
                start()
                if (standing) pause()
            }
        }
    }

    // ---- data from the engine ----
    fun setRoute(mainPts: List<LL>, altPts: List<List<LL>>, sev: IntArray? = null, unknown: BooleanArray? = null, idx: IntArray? = null) {
        mainIdx = idx; main = mainPts; alts = altPts.map { MapRouteGeometry.roundCorners(it).first }; mainSev = sev; mainUnknown = unknown; mainOff = 0; pushRoute(); pushSignals()
        if (mainPts.isEmpty()) { setAvgZones(emptyList(), emptyList()); setTunnels(emptyList()); setClosed(emptyList()); setCrossings(emptyList()); setSpeedBumps(emptyList()); setStopSigns(emptyList()); setGiveWaySigns(emptyList()); setBoxJunctions(emptyList()); setSignPill(null) }
        if (mainPts.size >= 2) loadSignalsAlong(mainPts) else { sigRoute = null; signalToken++; signalBusy = false; signalStage = "no route" }
        val on = mainPts.isNotEmpty()
        try { MapLibreEngine.setPoiQuiet(on) } catch (e: Throwable) { }
        if (on != routing) { routing = on; applyTraffic(); applyNearLook() }
        syncFlow()
    }

    // ---- live alternatives while driving ----
    private var liveLines: List<List<LL>> = emptyList()
    private var liveBubs: List<LL> = emptyList()
    private var liveDiffs: List<Int> = emptyList()
    private var liveTraffic: List<Int> = emptyList()
    private var liveBat: List<Int?> = emptyList()
    private var liveEco: List<Boolean> = emptyList()
    /** What each card's picture shows now: one picture a card, drawn over when it changes (one for every text shown used more and more memory). */
    private val bubImgs = HashMap<Int, String>()

    /** The card on another route ([AltCard]). */
    private fun bubbleBitmap(diff: Int, traffic: Int, picked: Boolean, bat: Int?, eco: Boolean): Bitmap =
        AltCard.draw(mapView.resources.displayMetrics.density * 2f, !nightStyle, diff, traffic, picked, bat,
            if (eco) androidx.core.content.ContextCompat.getDrawable(mapView.context, R.drawable.ic_eco_leaf) else null).also {
            // marked with the map's own screen density: left unmarked it took the phone's, so on the car screen (a lower density) the
            // card came out about a third of its size and couldn't be read (desko1973, #240)
            it.density = mapView.resources.displayMetrics.densityDpi
        }

    /** How many screen pixels one unit of the card on another route is, as its layer draws it at close zoom. */
    private val cardPx: Float get() = (AltCard.K * kEff * cardBoost * pixelRatioUsed.coerceAtLeast(0.5f)).toFloat()


    /** The other ways to go, in grey, with a bubble on each saying how it compares. Empty lists clear them. */
    fun setLiveAlts(lines: List<List<LL>>, bubbles: List<LL>, diffs: List<Int>, traffic: List<Int> = emptyList(), bat: List<Int?> = emptyList(), eco: List<Boolean> = emptyList()) {
        liveLines = lines; liveBubs = bubbles; liveDiffs = diffs; liveTraffic = traffic; liveBat = bat; liveEco = eco; cardSpots = emptyList()
        cardRouteFor = null; main0.post { pushLive(); placeAltCards(true) }
    }

    // where each alternative's card is shown: moved along its line so it's always on screen (null when its line is off screen)
    private var cardSpots: List<LL?> = emptyList()
    private var cardsAt = 0L

    /** Screen positions of many places at once (one call to the map rather than one each). */
    private fun pixels(pts: List<LL>): List<ScreenCoordinate> =
        try {
            if (camMap != null) pts.map { pxFor(Point.fromLngLat(it.lon, it.lat)) }
            else mbMap.pixelsForCoordinates(pts.map { Point.fromLngLat(it.lon, it.lat) })
        } catch (e: Throwable) { emptyList() }

    /** The first part of a line, with a point at least every [step] metres. */
    private fun fine(l: List<LL>, from: Int, step: Double, most: Int): List<LL> {
        val out = ArrayList<LL>(most)
        var i = from
        while (i < l.size && out.size < most) {
            if (i > from) {
                val a = l[i - 1]; val b = l[i]; val n = (Geo.dist(a, b) / step).toInt().coerceAtMost(most)
                for (k in 1..n) { if (out.size >= most) break; val f = k / (n + 1.0); out += LL(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f) }
            }
            out += l[i]; i++
        }
        return out
    }

    /**
     * Puts each other route's card a little way along its own line (see [AltCard.places]). Checked a few times a second while the map
     * moves and once when it stops.
     */
    private fun placeAltCards(now: Boolean) {
        if (liveLines.isEmpty()) return
        val t = android.os.SystemClock.uptimeMillis()
        if (!now && t - cardsAt < 350L) return
        cardsAt = t
        val w = mapView.width.toFloat(); val h = mapView.height.toFloat()
        if (w < 50 || h < 50) return
        val dp = mapView.resources.displayMetrics.density
        val zoom = try { camState().zoom } catch (e: Throwable) { 15.0 }
        val at0 = liveLines.firstOrNull { it.isNotEmpty() }?.first() ?: return
        // (points about 12 dp apart on the screen: a straight road has none of its own for hundreds of metres)
        val step = (156543.0 / 2 * Math.cos(Math.toRadians(at0.lat)) / Math.pow(2.0, zoom) * 12).coerceIn(1.0, 5000.0)
        val lines = liveLines.map { fine(it, 0, step, 120) }
        val m = main
        if (cardRouteFor !== liveLines) { cardRouteFor = liveLines; cardRouteAt = m.indices.minByOrNull { Geo.dist(m[it], at0) } ?: -1 }
        val route = if (cardRouteAt < 0) emptyList() else fine(m, (cardRouteAt - 6).coerceIn(0, m.size), step, 120)
        val px = pixels(lines.flatten() + route)
        if (px.size != lines.sumOf { it.size } + route.size) return
        val all = px.map { AltCard.Px(it.x.toFloat(), it.y.toFloat()) }
        var from = 0
        val shape = lines.map { l -> all.subList(from, from + l.size).also { from += l.size } }
        // (the card grows a little when zoomed right in)
        val grown = cardPx * 1.06f; val btn = 72f * dp; val tallScreen = h > w
        val taken = ArrayList<FloatArray>()
        for (c in covers) if (c[2] - c[0] > 0.02f && c[3] - c[1] > 0.02f) taken += floatArrayOf(c[0] * w, c[1] * h, c[2] * w, c[3] * h)
        // (on the car screen your arrow, and the road's name under it, as well)
        if (onCar) me?.let { pixels(listOf(it)).firstOrNull() }?.let { q ->
            val a = 30f * cardPx; taken += floatArrayOf(q.x.toFloat() - a, q.y.toFloat() - a, q.x.toFloat() + a, q.y.toFloat() + a * 2.1f)
        }
        val area = AltCard.Area(w, h, dp, taken) { x, y, half, tall ->
            if (tallScreen) y - tall > h * 0.18f && y < h * 0.84f && (y < h * 0.42f || (if (cardsMirrored && !onCar) x - half > btn else x + half < w - btn))
            else y - tall > h * 0.06f && y < h * 0.84f && (if (cardsMirrored) x - half > btn && x + half < w * 0.6f else x - half > w * 0.4f && x + half < w - btn)
        }
        val before = lines.mapIndexed { k, l -> cardSpots.getOrNull(k)?.let { c -> l.indices.minByOrNull { Geo.dist(l[it], c) } } ?: -1 }
        val half = lines.indices.map { AltCard.width(liveDiffs.getOrElse(it) { 0 }, liveTraffic.getOrElse(it) { 2 }, liveBat.getOrNull(it), liveEco.getOrElse(it) { false }) / 2f * grown }
        val spots = AltCard.places(shape, all.subList(from, all.size), half, AltCard.H * grown, area, before).mapIndexed { k, i -> if (i < 0) null else lines[k][i] }
        val moved = spots.size != cardSpots.size || spots.indices.any { k ->
            val a = spots[k]; val b = cardSpots.getOrNull(k)
            if (a == null || b == null) a != b else Geo.dist(a, b) > step
        }
        if (moved) { cardSpots = spots; pushCards() }
    }
    // where on the route being driven the others leave it, worked out once for each set of them
    private var cardRouteFor: List<List<LL>>? = null
    private var cardRouteAt = -1

    /** Set by the screen: the cards are on the right (left-hand drive), so the clear part of the map is on the left. */
    var cardsMirrored = false

    private fun pushLive() {
        if (style == null) return
        try {
            val fl = ArrayList<Feature>()
            liveLines.forEachIndexed { i, l -> if (l.size >= 2) fl += line(l).also { it.addNumberProperty("i", i) } }
            srcM("dl-live-alts")?.featureCollection(FeatureCollection.fromFeatures(fl))
        } catch (e: Exception) { }
        stylePicked()
        pushCards()
    }

    // the other route tapped once (fahadfadi): drawn in yellow on top of the others until it's tapped again to switch to it; -1 none
    private var pickedLive = -1

    /** Shows which other route has been tapped once ([i] its number; -1 for none). */
    fun setPickedAlt(i: Int) { main0.post { if (pickedLive != i) { pickedLive = i; stylePicked(); pushCards() } } }

    private fun stylePicked() {
        val ly = layer("dl-live-alts-line") as? LineLayer ?: return
        val base = altCol()
        try {
            val i = pickedLive
            if (i < 0) { ly.lineColor(base); ly.lineSortKey(0.0) }
            else {
                ly.lineColor(Expression.fromRaw("[\"case\",[\"==\",[\"get\",\"i\"],$i],\"#F0B429\",\"$base\"]"))
                ly.lineSortKey(Expression.fromRaw("[\"case\",[\"==\",[\"get\",\"i\"],$i],1,0]"))
            }
        } catch (e: Exception) { }
    }

    /** Where each card is on the map right now (for taps), by alternative number. */
    private var shownCards: List<Pair<Int, LL>> = emptyList()

    /** Just the cards (moved often as the map moves; the lines themselves are only sent when they change). */
    private fun pushCards() {
        val st = style ?: return
        try {
            val fb = ArrayList<Feature>()
            val shown = ArrayList<Pair<Int, LL>>()
            liveBubs.indices.forEach { i ->
                // (nothing until its place is worked out, or when there's none on the screen)
                val p = cardSpots.getOrNull(i) ?: return@forEach
                val diff = liveDiffs.getOrElse(i) { 0 }
                val tr = liveTraffic.getOrElse(i) { 2 }
                val bat = liveBat.getOrNull(i)
                val eco = liveEco.getOrElse(i) { false }
                val look = "$diff-$tr-$bat-$eco-${if (nightStyle) "n" else "d"}${if (i == pickedLive) "-p" else ""}"
                val nm = "dl-bub-$i"
                if (bubImgs.put(i, look) != look) addImg(st, nm, bubbleBitmap(diff, tr, i == pickedLive, bat, eco))
                fb += Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addNumberProperty("i", i); it.addStringProperty("img", nm)
                    // (not read by the layer: makes the cards be laid out again for a picture of another width)
                    it.addStringProperty("look", look) }
                shown += i to p
            }
            shownCards = shown
            srcM("dl-live-bub")?.featureCollection(FeatureCollection.fromFeatures(fb))
        } catch (e: Exception) { }
    }

    // ---- rain radar ----
    private var radarUrl: String? = null

    /** Shows the live rain radar tiles under the route ([url] with {z}/{x}/{y}), or hides it with null. */
    fun setRadar(url: String?) {
        radarUrl = url
        main0.post { try { mirror?.radar(url) } catch (e: Throwable) { } }
        main0.post { pushRadar() }
    }

    private fun pushRadar() {
        val st = style ?: return
        try {
            if (st.styleLayerExists("dl-radar")) st.removeStyleLayer("dl-radar")
            if (st.styleSourceExists("dl-radar")) st.removeStyleSource("dl-radar")
            val u = radarUrl ?: return
            addS(st, RasterSource.Builder("dl-radar").tiles(listOf(u)).tileSize(256).minzoom(0).maxzoom(7).build())
            addL(st, RasterLayer("dl-radar", "dl-radar").inSlot(MID).rasterOpacity(0.55).rasterFadeDuration(0.0).rasterEmissiveStrength(1.0), "dl-alts-line")
        } catch (e: Exception) { }
    }

    // ---- satellite from TomTom, when Mapbox turns its own away ----
    private var satFallbackUrl: String? = null
    /** True once TomTom's satellite pictures are standing in for Mapbox's (for the rest of this run). */
    val satFallbackOn: Boolean get() = satFallbackUrl != null

    /**
     * Mapbox has been refusing its satellite pictures for many people since late October 2026 ("429 Too Many Requests", even well
     * inside their limits), which left the satellite view a plain background. With a TomTom key, TomTom's satellite pictures
     * ([url] with {z}/{x}/{y}) are laid in under Mapbox's roads and names instead. TomTom's free allowance is 50,000 map
     * pictures a day.
     */
    fun setSatFallback(url: String?) {
        satFallbackUrl = url
        main0.post { pushSatFallback() }
    }

    private fun pushSatFallback() {
        val st = style ?: return
        try {
            if (st.styleLayerExists("dl-ttsat")) st.removeStyleLayer("dl-ttsat")
            if (st.styleSourceExists("dl-ttsat")) st.removeStyleSource("dl-ttsat")
            val u = satFallbackUrl ?: return
            // (only on the satellite view, and only where Standard's slots keep it under the roads, names and the app's own layers)
            if (!satellite || !slotsOn) return
            addS(st, RasterSource.Builder("dl-ttsat").tiles(listOf(u)).tileSize(256).minzoom(0).maxzoom(19).attribution("© TomTom").build())
            addL(st, RasterLayer("dl-ttsat", "dl-ttsat").inSlot("bottom").rasterFadeDuration(0.0).rasterEmissiveStrength(1.0), "dl-roadq")
        } catch (e: Exception) { }
    }

    // ---- cinematic route preview ----
    private var flyToken = 0
    private var flyDone: (() -> Unit)? = null

    /**
     * A short fly-through of a new route: the camera swoops low along it in 3D (about 3 s), then [done] runs (the overview).
     * Touching the map stops it straight away and goes to the overview.
     */
    fun flyRoute(pts: List<LL>, cum: DoubleArray, len: Double, tilt: Double = 60.0, full: Boolean = false, done: () -> Unit) {
        if (pts.size < 2) { done(); return }
        val token = ++flyToken
        flyDone = done
        val zoom = if (full) (if (len < 30_000) 15.2 else if (len < 120_000) 13.8 else 12.6)
            else when { len < 5_000 -> 15.0; len < 30_000 -> 13.0; len < 120_000 -> 11.2; len < 300_000 -> 10.0; else -> 9.0 }
        fun at(f: Double): Pair<LL, Double> {
            val d = len * f
            var i = cum.indexOfFirst { it >= d }; if (i < 1) i = 1
            val a = pts[i - 1]; val b = pts[min(pts.size - 1, i + 3)]
            return pts[i] to Geo.bearing(a, b)
        }
        // the full fly-over ("Fly over route"): about 20 to 40 seconds along the whole drive, closer in than the quick one
        val frames = if (!full) listOf(0.04 to 900, 0.45 to 1100, 0.9 to 1000) else {
            val n = 16
            val total = (len / 1000.0 * 1300.0).coerceIn(18_000.0, 40_000.0)
            (0 until n).map { i -> (0.02 + 0.96 * i / (n - 1)) to (total / n).toInt() }
        }
        fun step(n: Int) {
            if (token != flyToken) return
            if (n >= frames.size) { flyDone = null; done(); return }
            val (f, ms) = frames[n]
            val (c, br) = at(f)
            tiltNow = tilt
            val cam = CameraOptions.Builder().center(Point.fromLngLat(c.lon, c.lat)).zoom(zoom).pitch(tilt).bearing(br)
                .padding(EdgeInsets(0.0, 0.0, 0.0, 0.0)).build()
            try {
                camEase(cam, ms.toLong()) { cancelled ->
                    if (cancelled) { if (token == flyToken) { flyToken++; flyDone = null; done() } }
                    else step(n + 1)
                }
            } catch (e: Throwable) { if (token == flyToken) { flyToken++; flyDone = null; done() } }
        }
        step(0)
    }

    /** Stops a fly-through without running its ending. */
    fun stopFly() { flyToken++; flyDone = null }

    /** Ends a route fly-over now, as a tap on the map does (its finish runs: back to the overview). */
    fun endFly() { flyDone?.let { d -> flyDone = null; flyToken++; try { camCancel() } catch (e: Throwable) { }; d() } }

    /** The part of the map's width the route panel covers down the left (a phone held sideways), so the route fits beside it. */
    @Volatile var previewSide = 0.0
    /** The same panel on the right instead (the Horizon theme with the cards on the right). */
    @Volatile var previewRight = false
    /** An upright phone: the parts of the map's height the route choice covers at the top and at the bottom (0: the usual one panel along the bottom). */
    @Volatile var previewTop = 0.0
    @Volatile var previewBottom = 0.0

    // ---- flowing light along the route ----
    private var flowOn = false
    private var flowWanted = true
    private var flowAnim: android.animation.ValueAnimator? = null
    private var flowLastPush = 0L

    /** A soft band of white light that brightens towards the middle; [p] is where it is along the line (0..1). */
    private fun flowGradient(p: Float): Expression {
        val c = p.coerceIn(0.07f, 0.93f).toDouble()
        fun w(a: Double) = Expression.rgba(255.0, 255.0, 255.0, a)
        return Expression.interpolate(
            Expression.linear(), Expression.lineProgress(),
            lit(0.0), w(0.0),
            lit(c - 0.06), w(0.0),
            lit(c), w(0.7),
            lit(c + 0.06), w(0.0),
            lit(1.0), w(0.0),
        )
    }

    /** Switches the flowing light on or off (it only runs while there is a route). */
    fun setFlow(on: Boolean) { flowWanted = on; syncFlow() }

    private fun syncFlow() {
        val want = flowWanted && routing
        if (want == flowOn) return
        flowOn = want
        main0.post {
            flowAnim?.cancel(); flowAnim = null
            try { flowLayer?.visibility(vis(flowOn)) } catch (e: Exception) { }
        }
    }

    /**
     * Moves the flowing light on a step. Called by the engine on the same beat as the camera, so the light and the camera change in
     * the same drawn frame (on its own timer the map was redrawn up to twice as often as needed, which a slow head unit can't keep up with).
     */
    fun flowFrame() {
        if (!flowOn) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - flowLastPush < 30) return
        flowLastPush = now
        val phase = (now % 3200L) / 3200f
        try { flowLayer?.lineGradient(flowGradient(phase)) } catch (e: Exception) { }
        try { mirror?.flow(phase) } catch (e: Throwable) { }
    }

    private var pulseAnim: android.animation.ValueAnimator? = null

    /**
     * Standing still (at a red light): the blinking lane arrows and the turn pulse are paused, and come back when you move. Each
     * kept the map drawing about ten times a second for nothing, which a slow head unit feels (stingone #463).
     */
    @Volatile private var standing = false
    fun setStill(still: Boolean) {
        if (still == standing) return
        standing = still
        main0.post {
            try { for (a in listOf(lanePulse, pulseAnim)) if (a != null && a.isStarted) { if (still) a.pause() else a.resume() } } catch (e: Throwable) { }
        }
    }

    /** Pulses the glow under the route line (used when a turn is close; the Modern look keeps the glow steady). */
    fun setTurnPulse(on: Boolean) {
        if (theme == "immersive") return
        if (on == (pulseAnim != null)) return
        main0.post {
            pulseAnim?.cancel(); pulseAnim = null
            val layer = glowLayer
            if (!on) {
                try { layer?.lineOpacity(0.4); layer?.lineWidth(routeW(1.7f)) } catch (e: Throwable) { }
            } else {
                pulseAnim = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 650; repeatMode = android.animation.ValueAnimator.REVERSE; repeatCount = android.animation.ValueAnimator.INFINITE
                    addUpdateListener {
                        val v = (it.animatedValue as Float).toDouble()
                        try { layer?.lineOpacity(0.35 + 0.55 * v); layer?.lineWidth(18.0 + 16.0 * v) } catch (e: Throwable) { }
                    }
                    start()
                    if (standing) pause()
                }
            }
        }
    }

    /** Size of the locator arrow (and its glow) relative to normal: 1.0 is the base size. */
    var arrowScale = ARROW_FULL
        private set

    // ---- 3D locator ----
    /** "arrow" (3D arrow), "car" (3D car) or "flat" (the flat picture). */
    var locatorStyle = "arrow"
        private set
    private var locatorColor = "#F2F2F6"
    private var modelZoom = -1.0
    private var spriteName: String? = null
    private var spriteDrawing: String? = null
    private var spriteYaw = 0.0
    private var spriteRot = 0.0
    /** The car picture's heading relative to the map's bearing (degrees), for turning it about its rear wheels. */
    private var spriteRel = 0.0
    private var spriteWanted: String? = null

    fun setLocator(styleName: String, color: String) {
        // the real 3D model: [color] is "<arrow|car>|<colour>"; when it can't be shown (Lite, Lightest, satellite) the picture of the
        // same shape and colour is used
        val wantModel = styleName == "model"
        val oldModel = Triple(modelWanted, modelShape, modelColour + modelGlow + ownStamp)
        val oldTurn = ownTurn
        if (wantModel) {
            val parts = color.split('|')
            modelGlow = parts.getOrNull(2) != "0"
            // (your own model, but its file has gone: the car)
            val shape = PlusModels.effectiveShape(parts.getOrNull(0) ?: "arrow")
            modelShape = when (shape) { "car" -> "car"; "own" -> if (OwnModel.file(ctx) != null) "own" else "car"; else -> PlusModels.get(shape)?.id ?: "arrow" }
            modelColour = parts.getOrNull(1)?.takeIf { it.startsWith("#") } ?: (if (modelShape != "arrow") "#F4F5F7" else "#F2F2F6")
            ownTurn = if (modelShape == "own") parts.getOrNull(3)?.toDoubleOrNull() ?: 0.0 else 0.0
            ownStamp = if (modelShape == "own") parts.getOrNull(4) ?: "" else PlusModels.get(modelShape)?.id ?: ""
            ownSide = if (modelShape == "own") OwnModel.side(ctx, Prefs(ctx)) else PlusModels.get(modelShape)?.side ?: 4.4
        }
        // (your own model that wouldn't load isn't tried again until a different file is picked)
        if (singleFileModel && ownStamp != ownFailedStamp) ownFailed = false
        modelWanted = wantModel && !modelBroken && !(singleFileModel && ownFailed)
        // your own picture, but none saved (or it was deleted): the 3D arrow
        val noPic = styleName == "custom" && !java.io.File(ctx.filesDir, "locator.png").exists()
        // (your own model has no picture of its own: where it can't be drawn, the car picture stands in)
        locatorStyle = when { wantModel -> if (singleFileModel) "car" else modelShape; noPic -> "arrow"; else -> styleName }
        locatorColor = when { wantModel -> modelColour; noPic -> "#F2F2F6"; else -> color }
        if (style == null) return
        try { (layer("dl-me-halo") as? CircleLayer)?.circleOpacity(if (newArrowLook()) 0.0 else 0.25) } catch (e: Throwable) { }
        // (the flat arrow's picture is drawn again when its look or colour changes; the other kinds are put in with the layers below)
        val flatKey = "$locatorStyle|$locatorColor|$nightStyle"
        if (flatKey != flatLookKey) {
            flatLookKey = flatKey
            try {
                val st = style
                if (st != null && st.styleLayerExists("dl-me-arrow")) {
                    locatorCache = null
                    flatArrow = flatArrowBitmap(theme == "immersive"); addImg(st, "dl-arrow", flatArrow!!)
                    mirrorLook()
                }
            } catch (e: Throwable) { }
        }
        // the model's layers are put in (or taken out, or recoloured) with the rest of the app's layers
        if (oldModel != Triple(modelWanted, modelShape, modelColour + modelGlow + ownStamp)) reinstall() else {
            applyLocatorVisibility()
            // turned: only the model's direction changes
            if (oldTurn != ownTurn && modelOn) { modelHead = -999.0; moveModel() }
        }
        spriteName = null
        pushModel(true)
    }

    // ---- weak GPS: a soft ring spreads out from you ----
    /** False while the demo drive is running (its position isn't a real fix, so there's nothing to say about the GPS). */
    @Volatile var pulseAllowed = true
    @Volatile private var lastFixAt = 0L
    @Volatile private var lastAcc = 0f
    private var pulseOn = false

    /**
     * Called with every real GPS fix. While the fix is poor (worse than 35 m) or nothing has come in for 6 seconds, a faint ring spreads
     * out from the locator, so it's clear the dot is a rough guess. Nothing runs while the GPS is fine: only a check that is put back
     * with each fix, and while the ring shows, a small update about nine times a second.
     */
    fun gpsFix(acc: Float) {
        lastFixAt = android.os.SystemClock.elapsedRealtime(); lastAcc = acc
        main0.removeCallbacks(pulseTick)
        if (acc > 35f || pulseOn) main0.post(pulseTick) else main0.postDelayed(pulseTick, 6500L)
    }

    private val pulseTick = object : Runnable {
        override fun run() {
            try {
                val now = android.os.SystemClock.elapsedRealtime()
                val weak = pulseAllowed && lastFixAt > 0L && me != null && (lastAcc > 35f || now - lastFixAt > 6000L)
                val l = if (style != null) layer("dl-me-pulse") as? CircleLayer else null
                if (weak && l != null) {
                    val t = (now % 1800L) / 1800.0
                    l.circleRadius(pulseBase() * (1.0 + 0.8 * t)).circleOpacity(0.5 * (1.0 - t))
                    pulseOn = true
                    main0.postDelayed(this, 110L)
                } else if (pulseOn) {
                    l?.circleOpacity(0.0)
                    pulseOn = false
                }
            } catch (e: Throwable) { pulseOn = false }
        }
    }

    /** The locator ring's radius (map pixels), where the weak-GPS ring starts. */
    private fun pulseBase(): Double {
        val pr = max(0.1, pixelRatioUsed.toDouble())
        return when {
            modelOn -> if (carLike) modelGlowRadius() * carGrow else modelPxPerUnit() * 0.95 / pr
            locatorStyle == "flat" -> (if (theme == "immersive") 0.25 * 164.0 else 0.625 * 54.75) * arrowScale
            locatorStyle == "arrow" -> 119.7 * spriteSize() / pr
            else -> 20.0 * arrowScale * carGrow
        }
    }

    // ---- the real 3D model locator (Full 3D only) ----
    private var flatLookKey = ""
    private var modelWanted = false
    /** The 3D model failed to load once: it isn't tried again this run. */
    private var modelBroken = false
    private var modelShape = "arrow"
    private var modelColour = "#F2F2F6"
    /** Your own model (shape "own"): how far it's turned, which copy of the file, and its longest side in its own units. */
    private var ownTurn = 0.0
    private var ownStamp = ""
    private var ownSide = 4.4
    /** Your own model couldn't be loaded: the car picture is shown instead, and Settings says so. */
    @Volatile var ownFailed = false
        private set
    private var ownFailedStamp = ""
    /** The arrow or a car-sized model (the built-in car or your own). */
    private val carLike: Boolean get() = modelShape != "arrow"
    private val singleFileModel: Boolean get() = modelShape == "own" || modelShape.startsWith("plus_")
    /** Settings > Your arrow > Glow: a soft blue glow on the ground round the model, and the model fully lit. */
    private var modelGlow = true
    /** The 3D model is on the map now (it's then drawn instead of the picture). */
    private var modelOn = false
    private var modelAt: LL? = null
    private var modelHead = -999.0

    /** Screen pixels per model unit (the model is built in the same units as the picture's shape). */
    // (your own model is brought to the built-in car's length first, whatever scale it was made at)
    private fun modelPxPerUnit(): Double = arrowScale * (if (carLike) 300.0 / 4.4 * 0.6 * 0.28 * (if (singleFileModel) 4.4 / ownSide.coerceIn(1e-4, 1e6) else 1.0) else 300.0 * 0.42 * 0.31)

    /**
     * Screen pixels per "car unit" (a metre of the built-in car, which is 4.4 long). Your own model is sized by its own units, which
     * can be anything (millimetres, centimetres, or tiny units): the glow, the headlight beam and the car's outline are sized in car
     * units, so they fit round your model the same as round the built-in car (Matattack99: the glow filled nearly the whole screen).
     */
    private fun modelPxPerCarUnit(): Double = modelPxPerUnit() * (if (singleFileModel) ownSide.coerceIn(1e-4, 1e6) / 4.4 else 1.0)

    /** The glow's radius (map pixels): round the model, in step with its size on screen. */
    private fun modelGlowRadius(): Double = modelPxPerCarUnit() / max(0.1, pixelRatioUsed.toDouble()) * (if (carLike) 2.2 else 1.45)

    /**
     * The model's size: the same size on screen at every zoom, exactly like the picture locator. Mapbox's location-indicator models
     * are sized in screen pixels per model unit ("viewport" scale mode), in the map's own pixels (screen pixels / pixel ratio).
     */
    private fun modelScale(): List<Double> {
        val s = modelPxPerUnit() / max(0.1, pixelRatioUsed.toDouble())
        return listOf(s, s, s)
    }

    private fun modelSourceValue(uri: String, p: LL?, head: Double): Value {
        val m = HashMap<String, Value>()
        m["uri"] = Value(uri)
        m["position"] = Value(listOf(Value(p?.lon ?: 0.0), Value(p?.lat ?: 0.0)))
        m["orientation"] = Value(listOf(Value(0.0), Value(0.0), Value(head + (if (modelShape == "own") ownTurn else 0.0))))
        val models = HashMap<String, Value>()
        models["me"] = Value(m)
        return Value(models)
    }

    /** The real 3D car's files for the chosen car type (Settings > Your arrow > Car type); the saloon is the original model. */
    private fun carUri(part: String): String = if (carModel == "saloon" || carModel !in CAR_MODELS) "asset://models/car_$part.glb" else "asset://models/car_${part}_$carModel.glb"

    /** The model files: the coloured part and the untinted part (your own model is one file, used for both, the second hidden). */
    private fun modelUris(): Pair<String, String> = when (modelShape) {
        "car" -> carUri("body") to carUri("parts")
        "own" -> (OwnModel.uri(ctx) ?: carUri("body")).let { it to it }
        // (the new arrow: its middle, which your colour replaces, then the ring, side and outline)
        else -> PlusModels.get(modelShape)?.uri?.let { it to it } ?: run { val dn = if (nightStyle) "night" else "day"; "asset://models/arrow_fill_$dn.glb" to "asset://models/arrow_base_$dn.glb" }
    }

    private fun installModel(st: Style) {
        val car = carLike
        val own = singleFileModel
        val p = me
        val (uriA, uriB) = modelUris()
        try {
            for ((id, uri) in listOf("dl-me-ma" to uriA, "dl-me-mb" to uriB)) {
                val props = HashMap<String, Value>()
                props["type"] = Value("model")
                props["models"] = modelSourceValue(uri, p, meHeading)
                st.addStyleSource(id, Value(props))
            }
            val scale = modelScale()
            // the glow: a soft, blurred blue circle lying on the ground round the disc (under the model, same size on screen at every zoom)
            if (modelGlow) {
                addS(st, GeoJsonSource.Builder("dl-me-glow").featureCollection(FeatureCollection.fromFeatures(
                    if (p != null) listOf(Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat))) else emptyList())).build())
                addL(st, CircleLayer("dl-me-glow-l", "dl-me-glow").inSlot(TOP)
                    .circleRadius(modelGlowRadius()).circleBlur(0.85).circleColor("#4C9BE6").circleOpacity(0.55)
                    .circlePitchAlignment(CirclePitchAlignment.MAP).circleEmissiveStrength(1.0))
            }
            // the untinted part first (the blue disc under the arrow, or the car's glass, lights and tyres), then the coloured part
            // set up the way Mapbox's own location marker is (a "location indicator" model, no shadows): the tested path
            addL(st, ModelLayer("dl-me-model-b", "dl-me-mb").modelType(ModelType.LOCATION_INDICATOR).modelScaleMode(ModelScaleMode.VIEWPORT).modelScale(scale)
                .modelCastShadows(false).modelReceiveShadows(false).modelEmissiveStrength(if (car) (if (modelGlow) 0.85 else 0.6) else 1.0)
                .visibility(vis(p != null && !own)))
            // the arrow / car in your colour. In the default white it keeps the model's own shading (a white top over a grey-blue
            // edge, matched to the picture locator); a chosen colour tints it all. Mostly self-lit, so night doesn't grey it out
            addL(st, ModelLayer("dl-me-model-a", "dl-me-ma").modelType(ModelType.LOCATION_INDICATOR).modelScaleMode(ModelScaleMode.VIEWPORT).modelScale(scale)
                // (your own model keeps its own colours)
                .modelColor(if (own || modelColour.equals(if (car) "#F4F5F7" else "#F2F2F6", true)) "#FFFFFF" else modelColour)
                .modelColorMixIntensity(if (own || modelColour.equals(if (car) "#F4F5F7" else "#F2F2F6", true)) 0.0 else 1.0)
                .modelCastShadows(false).modelReceiveShadows(false).modelEmissiveStrength(if (modelGlow) 1.0 else if (car) 0.75 else 0.9)
                .visibility(vis(p != null)))
            modelOn = st.styleLayerExists("dl-me-model-a")
            modelAt = p; modelHead = meHeading
        } catch (e: Throwable) { modelOn = false; android.util.Log.w("MapBinding", "3D model: ${e.message}") }
    }

    /** Moves the 3D model to where the arrow is now (cheap: only its position and heading change, nothing is re-read). */
    private fun moveModel() {
        val st = style ?: return
        val p = me ?: return
        val prev = modelAt
        if (prev != null && Math.abs(prev.lat - p.lat) < 1e-8 && Math.abs(prev.lon - p.lon) < 1e-8 && Math.abs(modelHead - meHeading) < 0.2) return
        val first = prev == null
        modelAt = p; modelHead = meHeading
        val (uriA, uriB) = modelUris()
        try {
            st.setStyleSourceProperty("dl-me-ma", "models", modelSourceValue(uriA, p, meHeading))
            st.setStyleSourceProperty("dl-me-mb", "models", modelSourceValue(uriB, p, meHeading))
            if (modelGlow && (first || prev == null || Math.abs(prev.lat - p.lat) > 1e-8 || Math.abs(prev.lon - p.lon) > 1e-8))
                srcM("dl-me-glow")?.featureCollection(FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)))))
            if (first) { layer("dl-me-model-a")?.visibility(vis(true)); layer("dl-me-model-b")?.visibility(vis(!singleFileModel)) }
        } catch (e: Throwable) { }
    }

    /** Sprites are drawn at 2.4x; this brings them to the same on-screen size the flat arrow had (the car a little longer). */
    private fun spriteSize(): Float = arrowScale * 1.22f * (if (locatorStyle == "car") 0.28f else 0.31f)

    private fun shade(hex: String, f: Float): Int {
        val c = try { android.graphics.Color.parseColor(hex) } catch (e: Exception) { -1 }
        fun ch(v: Int) = (v * f).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(ch(android.graphics.Color.red(c)), ch(android.graphics.Color.green(c)), ch(android.graphics.Color.blue(c)))
    }

    /** A shape with soft corners: every corner of [pts] is replaced by a small curve of radius about [r] (in the same units). */
    private fun soften(pts: List<Pair<Double, Double>>, r: Double, steps: Int = 5): List<Pair<Double, Double>> {
        val n = pts.size
        val out = ArrayList<Pair<Double, Double>>()
        for (i in 0 until n) {
            val p0 = pts[(i - 1 + n) % n]; val p1 = pts[i]; val p2 = pts[(i + 1) % n]
            val d1 = Math.hypot(p1.first - p0.first, p1.second - p0.second); val d2 = Math.hypot(p2.first - p1.first, p2.second - p1.second)
            val rr = minOf(r, d1 * 0.45, d2 * 0.45)
            val a = (p1.first + (p0.first - p1.first) * rr / d1) to (p1.second + (p0.second - p1.second) * rr / d1)
            val b = (p1.first + (p2.first - p1.first) * rr / d2) to (p1.second + (p2.second - p1.second) * rr / d2)
            for (k in 0..steps) {
                val t = k / steps.toDouble(); val u = 1 - t
                out += (u * u * a.first + 2 * u * t * p1.first + t * t * b.first) to (u * u * a.second + 2 * u * t * p1.second + t * t * b.second)
            }
        }
        return out
    }

    private fun rrect(x0: Double, x1: Double, y0: Double, y1: Double, r: Double) = soften(listOf(x1 to y1, x0 to y1, x0 to y0, x1 to y0), r, 4)

    /** One solid piece of the model: a footprint pushed up from [z0] to [z1], in one colour. */
    private class Prism(val pts: List<Pair<Double, Double>>, val z0: Double, val z1: Double, val col: Int)

    /** The new arrow's outline (see [LocatorShape]) as a footprint in the sprite's units (the ring is 0.95 wide), listed anticlockwise. */
    private fun locatorPoly(a: IntArray): List<Pair<Double, Double>> {
        val k = 0.95 / LocatorShape.RING
        val l = ArrayList<Pair<Double, Double>>(a.size / 2)
        var i = 0
        while (i + 1 < a.size) { l += (a[i] * k) to (-a[i + 1] * k); i += 2 }
        var area = 0.0
        for (j in l.indices) { val p = l[j]; val q = l[(j + 1) % l.size]; area += p.first * q.second - q.first * p.second }
        return if (area < 0) l.asReversed() else l
    }

    private fun arrowParts(col: String, look: Int = 0): List<Prism> {
        // the new look: a thin slab with a side, an outline round the top and the coloured middle (day: blue and white; night: pale and dark)
        if (look > 0) {
            val night = look == 2
            val outer = locatorPoly(LocatorShape.OUTER); val mid = locatorPoly(LocatorShape.FILL)
            return listOf(
                Prism(outer, 0.0, 0.06, if (night) 0xFF6C84B8.toInt() else 0xFF2E43A0.toInt()),
                Prism(outer, 0.06, 0.1, if (night) 0xFF3A4C73.toInt() else 0xFFFFFFFF.toInt()),
                Prism(mid, 0.1, 0.108, try { android.graphics.Color.parseColor(col).takeIf { !col.equals("#F2F2F6", true) } } catch (e: Exception) { null }
                    ?: (if (night) 0xFFE2EBFC.toInt() else 0xFF5A86E2.toInt())))
        }
        // the same soft chevron as the flat arrow, now solid: a dark edge underneath and the arrow on top
        // (listed anticlockwise, so the walls face outwards)
        // very soft corners, like the flat arrow: a round nose, rounded wing tips and a smooth curve at the back
        // sized and shaped to match the flat arrow: it fills a little over half the ring's width, with a deep, smooth curve at the back
        val raw = listOf(0.0 to 0.58, -0.64 to -0.53, 0.0 to -0.28, 0.64 to -0.53)
        val soft = soften(soften(raw, 0.3, 8), 0.06, 2)
        // centre the arrow exactly on the ring: move it so the middle of its area sits on the centre point,
        // and mirror the right half onto the left so it is perfectly symmetrical from every angle
        var a2 = 0.0; var cyA = 0.0
        for (i in soft.indices) {
            val p0 = soft[i]; val p1 = soft[(i + 1) % soft.size]
            val cr = p0.first * p1.second - p1.first * p0.second
            a2 += cr; cyA += (p0.second + p1.second) * cr
        }
        val cy = if (Math.abs(a2) > 1e-9) cyA / (3.0 * a2) else 0.0
        val half = soft.filter { it.first <= 1e-9 }.map { 0.0.coerceAtMost(it.first) to it.second - cy }
        val right = half.asReversed().map { -it.first to it.second }.filter { it.first > 1e-9 }
        val shape = if (half.size >= 3) half + right else soft.map { it.first to it.second - cy }
        return listOf(Prism(shape, 0.0, 0.19, shade(col, 1f)))
    }

    /** Which car the "Car" locator is: saloon, hatch, estate, suv, pickup, van or sports (Settings > Your arrow). */
    @Volatile var carModel = "saloon"
        private set
    fun setCarModel(m: String) {
        val v = if (m in CAR_MODELS) m else "saloon"
        if (v == carModel) return
        carModel = v
        main0.post {
            spriteBmps.clear(); spriteName = null
            // the real 3D car: point it at the new car type's model files (only the two model sources change, nothing else is redrawn)
            try {
                val st = style
                if (st != null && modelOn && modelShape == "car") {
                    st.setStyleSourceProperty("dl-me-ma", "models", modelSourceValue(carUri("body"), me ?: modelAt, meHeading))
                    st.setStyleSourceProperty("dl-me-mb", "models", modelSourceValue(carUri("parts"), me ?: modelAt, meHeading))
                }
            } catch (e: Throwable) { }
            mirrorCar()
            try { pushModel(true) } catch (e: Throwable) { }
        }
    }

    /** A small picture of a car model in a colour, from behind and above, for choosing one in Settings. Slow: not on the main thread. */
    fun carPreview(model: String, col: String): Bitmap? =
        CarPicture.draw(ctx, model, try { android.graphics.Color.parseColor(col) } catch (e: Exception) { -1 }, 200, 200 / 5.6, 32.0, 58.0, 18.0)

    /** The Car picture locator: the newer cars from their 3D files, the older ones as their simple shapes. */
    private fun carSprite(col: String, yaw: Double, pitch: Double): Bitmap {
        val unit = 300.0 / 4.4 * 0.6
        val pic = if (carModel in MapThemes.newCars) CarPicture.draw(ctx, carModel, try { android.graphics.Color.parseColor(col) } catch (e: Exception) { -1 }, 300, unit, yaw, pitch) else null
        val under = renderSprite(if (pic != null) emptyList() else carParts(col), unit, yaw, pitch, true)
        if (pic != null) Canvas(under).drawBitmap(pic, 0f, 0f, null)
        return under
    }

    private fun carParts(col: String, model: String = carModel): List<Prism> {
        val body = shade(col, 1f); val lower = shade(col, 0.9f); val roof = shade(col, 1.05f)
        val glass = 0xFF2C4F8C.toInt(); val dark = 0xFF1B1E26.toInt(); val red = 0xFFE3262F.toInt()
        val l = ArrayList<Prism>()
        fun wheels(front: Double, back: Double, x: Double = 0.98, r: Double = 0.36, h: Double = 0.52) {
            for (sx in listOf(-1.0, 1.0)) for (sy in listOf(back, front)) l += Prism(rrect(sx * x - 0.13, sx * x + 0.13, sy - r, sy + r, 0.12), 0.0, h, 0xFF101114.toInt())
        }
        fun tails(y: Double, x: Double, z0: Double, z1: Double) {
            l += Prism(rrect(-x, -x + 0.32, y, y + 0.25, 0.12), z0, z1, red); l += Prism(rrect(x - 0.32, x, y, y + 0.25, 0.12), z0, z1, red)
        }
        fun mirrors(y: Double, x: Double, z: Double) {
            l += Prism(rrect(-x - 0.18, -x, y, y + 0.26, 0.08), z, z + 0.14, dark); l += Prism(rrect(x, x + 0.18, y, y + 0.26, 0.08), z, z + 0.14, dark)
        }
        when (model) {
            // a short, rounded hatchback
            "hatch" -> {
                wheels(1.2, -1.15)
                l += Prism(rrect(-0.9, 0.9, -1.92, -1.62, 0.28), 0.1, 0.36, dark)
                l += Prism(rrect(-1.0, 1.0, -1.86, 1.95, 0.8), 0.24, 0.6, lower)
                l += Prism(rrect(-1.06, 1.06, -1.82, 1.9, 0.9), 0.6, 0.98, body)
                tails(-1.87, 0.96, 0.5, 1.0)
                mirrors(0.3, 1.04, 0.96)
                l += Prism(rrect(-0.88, 0.88, -1.6, 0.75, 0.62), 0.98, 1.44, glass)
                l += Prism(rrect(-0.8, 0.8, -1.5, 0.48, 0.55), 1.44, 1.6, roof)
            }
            // a long estate with a long flat roof
            "estate" -> {
                wheels(1.42, -1.5)
                l += Prism(rrect(-0.92, 0.92, -2.42, -2.1, 0.28), 0.1, 0.36, dark)
                l += Prism(rrect(-1.02, 1.02, -2.36, 2.2, 0.7), 0.24, 0.6, lower)
                l += Prism(rrect(-1.08, 1.08, -2.32, 2.14, 0.8), 0.6, 0.98, body)
                tails(-2.37, 0.98, 0.46, 0.95)
                mirrors(0.42, 1.04, 0.96)
                l += Prism(rrect(-0.9, 0.9, -2.08, 0.95, 0.55), 0.98, 1.42, glass)
                l += Prism(rrect(-0.82, 0.82, -1.98, 0.66, 0.45), 1.42, 1.58, roof)
            }
            // a tall, square SUV with roof rails
            "suv" -> {
                wheels(1.45, -1.4, 1.02, 0.42, 0.66)
                l += Prism(rrect(-0.98, 0.98, -2.3, -2.0, 0.22), 0.14, 0.46, dark)
                l += Prism(rrect(-1.08, 1.08, -2.24, 2.24, 0.55), 0.3, 0.78, lower)
                l += Prism(rrect(-1.14, 1.14, -2.2, 2.18, 0.62), 0.78, 1.22, body)
                tails(-2.25, 1.04, 0.66, 1.18)
                mirrors(0.5, 1.1, 1.2)
                l += Prism(rrect(-0.98, 0.98, -2.0, 1.0, 0.4), 1.22, 1.74, glass)
                l += Prism(rrect(-0.92, 0.92, -1.92, 0.78, 0.34), 1.74, 1.88, roof)
                l += Prism(rrect(-0.84, -0.74, -1.8, 0.6, 0.04), 1.88, 1.96, dark)
                l += Prism(rrect(0.74, 0.84, -1.8, 0.6, 0.04), 1.88, 1.96, dark)
            }
            // a pickup: a cab at the front and an open load bed behind
            "pickup" -> {
                wheels(1.5, -1.55, 1.04, 0.42, 0.66)
                l += Prism(rrect(-1.0, 1.0, -2.5, -2.22, 0.18), 0.14, 0.46, dark)
                l += Prism(rrect(-1.1, 1.1, -2.44, 2.3, 0.5), 0.3, 0.78, lower)
                l += Prism(rrect(-1.14, 1.14, -0.25, 2.26, 0.6), 0.78, 1.2, body)
                l += Prism(rrect(-1.14, 1.14, -2.42, -0.25, 0.14), 0.78, 0.86, dark)                      // the bed floor
                l += Prism(rrect(-1.14, -0.98, -2.42, -0.25, 0.06), 0.86, 1.24, body)                    // bed sides and tailgate
                l += Prism(rrect(0.98, 1.14, -2.42, -0.25, 0.06), 0.86, 1.24, body)
                l += Prism(rrect(-1.14, 1.14, -2.42, -2.28, 0.06), 0.86, 1.24, body)
                tails(-2.45, 1.06, 0.7, 1.16)
                mirrors(0.95, 1.1, 1.2)
                l += Prism(rrect(-0.98, 0.98, -0.2, 1.3, 0.4), 1.2, 1.72, glass)
                l += Prism(rrect(-0.92, 0.92, -0.12, 1.06, 0.34), 1.72, 1.86, roof)
            }
            // a tall box van
            "van" -> {
                wheels(1.75, -1.6, 1.04, 0.4, 0.62)
                l += Prism(rrect(-1.0, 1.0, -2.55, -2.3, 0.14), 0.12, 0.44, dark)
                l += Prism(rrect(-1.1, 1.1, -2.5, 2.35, 0.45), 0.26, 0.74, lower)
                l += Prism(rrect(-1.14, 1.14, -2.48, 2.3, 0.5), 0.74, 1.1, body)
                tails(-2.52, 1.06, 0.7, 1.4)
                mirrors(1.55, 1.1, 1.15)
                l += Prism(rrect(-1.0, 1.0, 1.25, 2.0, 0.4), 1.1, 1.72, glass)                           // the windscreen
                l += Prism(rrect(-1.14, 1.14, -2.48, 1.3, 0.24), 1.1, 2.15, body)                       // the load box
                l += Prism(rrect(-1.06, 1.06, -2.4, 1.25, 0.2), 2.15, 2.22, roof)
            }
            // a low, wide sports car with a little spoiler
            "sports" -> {
                wheels(1.3, -1.38, 1.04, 0.38, 0.46)
                l += Prism(rrect(-0.95, 0.95, -2.28, -2.0, 0.3), 0.08, 0.3, dark)
                l += Prism(rrect(-1.1, 1.1, -2.22, 2.28, 0.95), 0.18, 0.5, lower)
                l += Prism(rrect(-1.16, 1.16, -2.18, 2.24, 1.0), 0.5, 0.78, body)
                tails(-2.22, 1.02, 0.42, 0.72)
                mirrors(0.25, 1.1, 0.78)
                l += Prism(rrect(-0.84, 0.84, -1.0, 0.85, 0.7), 0.78, 1.12, glass)
                l += Prism(rrect(-0.72, 0.72, -0.78, 0.5, 0.6), 1.12, 1.22, roof)
                l += Prism(rrect(-0.98, 0.98, -2.2, -1.96, 0.08), 0.86, 0.94, dark)                       // spoiler
            }
            else -> {
        // the saloon: a chunky, friendly, cartoon car in the style of the Google Maps one: short and wide, very rounded, a big domed
        // glasshouse, a fat white roof, tall red tail lights in the rear corners, a dark under-bumper and black mirrors. Length 4.4.
        for (sx in listOf(-1.0, 1.0)) for (sy in listOf(-1.38, 1.42)) l += Prism(rrect(sx * 0.98 - 0.13, sx * 0.98 + 0.13, sy - 0.36, sy + 0.36, 0.12), 0.0, 0.52, 0xFF101114.toInt())
        l += Prism(rrect(-0.92, 0.92, -2.24, -1.9, 0.3), 0.1, 0.36, dark)                // under-bumper
        l += Prism(rrect(-1.02, 1.02, -2.16, 2.2, 0.85), 0.24, 0.6, lower)             // lower body
        l += Prism(rrect(-1.08, 1.08, -2.12, 2.14, 0.95), 0.6, 0.98, body)             // big rounded shoulders
        l += Prism(rrect(-0.98, -0.66, -2.17, -1.92, 0.12), 0.46, 0.95, red)           // tall tail lights in the corners
        l += Prism(rrect(0.66, 0.98, -2.17, -1.92, 0.12), 0.46, 0.95, red)
        l += Prism(rrect(-1.22, -1.04, 0.42, 0.68, 0.08), 0.96, 1.1, dark)              // mirrors
        l += Prism(rrect(1.04, 1.22, 0.42, 0.68, 0.08), 0.96, 1.1, dark)
        l += Prism(rrect(-0.9, 0.9, -1.35, 0.95, 0.7), 0.98, 1.42, glass)             // domed glasshouse
        l += Prism(rrect(-0.8, 0.8, -1.05, 0.66, 0.62), 1.42, 1.58, roof)              // fat roof
            }
        }
        return l
    }

    /**
     * Draws the 3D model as seen from the camera: [yaw] is the model's heading relative to the top of the screen, [pitch] the map tilt.
     * Faces are flat-shaded (lit from the top left of the screen) and painted back to front.
     */
    private fun renderSprite(parts: List<Prism>, unitPx: Double, yaw: Double, pitch: Double, car: Boolean, look: Int = 0): Bitmap {
        val w = 300; val h = 300
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val ox = w / 2.0; val oy = h / 2.0
        val cy = Math.cos(Math.toRadians(yaw)); val sy = Math.sin(Math.toRadians(yaw))
        val cp = Math.cos(Math.toRadians(pitch)); val sp = Math.sin(Math.toRadians(pitch))
        fun rot(x: Double, y: Double) = (x * cy + y * sy) to (-x * sy + y * cy)
        fun proj(x: Double, y: Double, z: Double): Pair<Float, Float> {
            val (X, Y) = rot(x, y)
            return (ox + X * unitPx).toFloat() to (oy - (Y * cp + z * sp) * unitPx).toFloat()
        }
        fun depth(x: Double, y: Double, z: Double): Double { val (_, Y) = rot(x, y); return -Y * sp + z * cp }
        // soft glow / shadow on the road
        val glowR = if (car) 1.45 else 0.95
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (car) 0x667FC8FF else when (look) { 1 -> 0xB2B0C6EA.toInt(); 2 -> 0xBF2F78AE.toInt(); else -> 0x9E2F78AE.toInt() }
            if (car) maskFilter = android.graphics.BlurMaskFilter((unitPx * 0.45).toFloat(), android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val ring = Path()
        for (k in 0..40) { val a = 2 * Math.PI * k / 40; val (px, py) = proj(Math.cos(a) * glowR, Math.sin(a) * glowR * (if (car) 2.0 else 1.0), 0.0); if (k == 0) ring.moveTo(px, py) else ring.lineTo(px, py) }
        ring.close()
        c.drawPath(ring, glowPaint)
        if (!car) c.drawPath(ring, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = if (look == 0) 4f else 6f; color = when (look) { 1 -> 0xE67497D6.toInt(); 2 -> 0xF29ED0E2.toInt(); else -> 0xB39ED0E2.toInt() } })
        // light comes from the viewer's upper left
        val lx = -0.35; val ly = 0.45
        // each face: its outline on screen, depth, base colour and how brightly it's lit; walls get a top-to-bottom shade, tops a soft sheen
        class Face(val path: Path, val d: Double, val col: Int, val top: Boolean, val y0: Float, val y1: Float)
        val faces = ArrayList<Face>()
        for (pr in parts) {
            val n = pr.pts.size
            for (i in 0 until n) {
                val a = pr.pts[i]; val b = pr.pts[(i + 1) % n]
                // outward normal of this wall (footprints are anticlockwise), turned to the screen
                var nx = b.second - a.second; var ny = -(b.first - a.first)
                val nl = Math.hypot(nx, ny); if (nl < 1e-9) continue
                nx /= nl; ny /= nl
                val (NX, NY) = rot(nx, ny)
                // walls facing away from the camera can't be seen
                if (-NY * sp < -0.02 && pitch > 2) continue
                val bright = (0.62 + 0.38 * (NX * lx + NY * ly)).coerceIn(0.42, 1.04)
                val p1 = proj(a.first, a.second, pr.z0); val p2 = proj(b.first, b.second, pr.z0)
                val p3 = proj(b.first, b.second, pr.z1); val p4 = proj(a.first, a.second, pr.z1)
                val path = Path().apply { moveTo(p1.first, p1.second); lineTo(p2.first, p2.second); lineTo(p3.first, p3.second); lineTo(p4.first, p4.second); close() }
                val mx = (a.first + b.first) / 2; val my = (a.second + b.second) / 2
                faces += Face(path, depth(mx, my, (pr.z0 + pr.z1) / 2) - 0.001, scaleCol(pr.col, bright), false, minOf(p3.second, p4.second), maxOf(p1.second, p2.second))
            }
            val top = Path()
            var ty0 = Float.MAX_VALUE; var ty1 = -Float.MAX_VALUE
            pr.pts.forEachIndexed { i, q -> val (px, py) = proj(q.first, q.second, pr.z1); ty0 = minOf(ty0, py); ty1 = maxOf(ty1, py); if (i == 0) top.moveTo(px, py) else top.lineTo(px, py) }
            top.close()
            val cxm = pr.pts.sumOf { it.first } / n; val cym = pr.pts.sumOf { it.second } / n
            faces += Face(top, depth(cxm, cym, pr.z1) + 0.002, pr.col, true, ty0, ty1)
        }
        faces.sortBy { it.d }
        // a soft cartoon outline round the whole shape: every face stroked thickly underneath, then filled on top, so only the
        // outside edge of the stroke shows (much cheaper than joining all the faces into one outline)
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = if (car) 6.4f else 7.2f; strokeJoin = Paint.Join.ROUND; color = if (look == 1) 0x402E43A0 else if (look == 2) 0x663A4C73 else 0x8A0E1A33.toInt() }
        for (f in faces) c.drawPath(f.path, outline)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG)
        val seam = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f; strokeJoin = Paint.Join.ROUND }
        for (f in faces) {
            val lightC = if (f.top) scaleCol(f.col, 1.04) else scaleCol(f.col, 1.06)
            val darkC = if (f.top) scaleCol(f.col, 0.86) else scaleCol(f.col, 0.78)
            fp.shader = if (f.y1 - f.y0 > 1f) android.graphics.LinearGradient(0f, f.y0, 0f, f.y1, lightC, darkC, android.graphics.Shader.TileMode.CLAMP) else null
            fp.color = f.col
            c.drawPath(f.path, fp)
            // a hairline in the face colour hides tiny gaps between neighbouring faces
            seam.color = scaleCol(f.col, 0.95); c.drawPath(f.path, seam)
        }
        return bmp
    }

    private fun scaleCol(c: Int, f: Double): Int {
        fun ch(v: Int) = (v * f).toInt().coerceIn(0, 255)
        return android.graphics.Color.argb(android.graphics.Color.alpha(c), ch(android.graphics.Color.red(c)), ch(android.graphics.Color.green(c)), ch(android.graphics.Color.blue(c)))
    }

    /**
     * The 3D locator is an Android view laid over the map, not a picture inside it. A new picture is needed every 8 degrees of
     * turn and 5 of tilt, and adding a picture to the map makes it lay out every label and icon on screen again: going round a
     * roundabout (a full turn in a few seconds) did that dozens of times and the map dropped to a few frames a second. Swapping
     * the picture of a view costs nothing, and the view is moved to the car's spot on screen after every camera move.
     */
    val locatorView: android.widget.ImageView by lazy {
        android.widget.ImageView(ctx).apply {
            isClickable = false; isFocusable = false
            scaleType = android.widget.ImageView.ScaleType.FIT_XY
            visibility = android.view.View.GONE
        }
    }
    /** The road-name pill under the locator, also a view over the map. */
    val roadView: android.widget.ImageView by lazy {
        android.widget.ImageView(ctx).apply {
            isClickable = false; isFocusable = false
            scaleType = android.widget.ImageView.ScaleType.FIT_XY
            visibility = android.view.View.GONE
        }
    }
    private val spriteBmps = LinkedHashMap<String, Bitmap>()
    private var spriteBmp: Bitmap? = null

    /** Picks (and if needed draws, in the background) the picture for the current heading, map bearing and tilt. */
    private fun pushModel(force: Boolean) {
        if (locatorStyle == "flat" || modelOn) { placeLocator(); return }
        val cam = try { camState() } catch (e: Throwable) { return }
        modelZoom = cam.zoom
        val rel = ((meHeading - cam.bearing) % 360.0 + 360.0) % 360.0
        // pictures every 8 degrees of turn; the small difference in between is made up by turning the view itself, so the arrow/car
        // rotates perfectly smoothly instead of clicking from one picture to the next
        // your own picture: "<version>|<turns with you 1/0>|<circle 1/0>"
        val custom = locatorStyle == "custom"
        val cOpts = if (custom) locatorColor.split('|') else emptyList()
        val cTurns = cOpts.getOrNull(1) != "0"
        val cCircle = cOpts.getOrNull(2) == "1"
        val cClear = cOpts.getOrNull(3) != "0"
        val upright = custom && !cTurns
        val yawB = if (upright) 0L else (Math.round(rel / 8.0) * 8) % 360
        val pitB = if (upright) 0L else Math.round(cam.pitch / 5.0) * 5
        val key = "spr-$locatorStyle-${if (locatorStyle == "car") carModel else ""}-${locatorColor.removePrefix("#")}${if (newArrowLook()) (if (nightStyle) "N" else "D") else ""}-$yawB-$pitB"
        if (key != spriteName || force) {
            val have = spriteBmps[key]
            if (have != null) {
                spriteBmps.remove(key); spriteBmps[key] = have      // most recently used last
                spriteName = key; spriteYaw = yawB.toDouble()
                if (spriteBmp !== have) { spriteBmp = have; locatorView.setImageBitmap(have) }
            } else if (spriteDrawing == null) {
                spriteDrawing = key
                val car = locatorStyle == "car"; val col = locatorColor
                val look = if (newArrowLook()) (if (nightStyle) 2 else 1) else 0
                Thread {
                    val bmp = try {
                        if (custom) customImage(cOpts.getOrNull(0) ?: "", cClear)?.let { renderCustom(it, yawB.toDouble(), pitB.toDouble(), !upright, cCircle) }
                        else if (car) carSprite(col, yawB.toDouble(), pitB.toDouble())
                        else renderSprite(arrowParts(col, look), 300.0 * 0.42, yawB.toDouble(), pitB.toDouble(), false, look)
                    } catch (e: Throwable) { null }
                    main0.post {
                        spriteDrawing = null
                        if (bmp != null) {
                            spriteBmps[key] = bmp
                            // the last 48 pictures are kept (a full turn at one tilt is 45)
                            while (spriteBmps.size > 48) spriteBmps.remove(spriteBmps.keys.first())
                            pushModel(false)
                        } else spriteName = key      // couldn't draw it: don't keep retrying the same picture
                    }
                }.start()
            }
            // (while a picture is being drawn, the current one stays up, turned to the right angle)
        }
        spriteRot = if (upright) 0.0 else ((rel - spriteYaw + 540.0) % 360.0) - 180.0
        spriteRel = if (upright) 0.0 else rel
        placeLocator()
    }

    @Volatile private var customBase: Bitmap? = null
    @Volatile private var customVer: String? = null

    /** Your locator picture (saved small by the settings page), loaded once per version. */
    private fun customImage(ver: String, clearWhite: Boolean = true): Bitmap? {
        val stamp = ver + "|" + (if (clearWhite) "1" else "0")
        if (customVer == stamp) return customBase
        val f = java.io.File(ctx.filesDir, "locator.png")
        var b = try { if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.path) else null } catch (e: Throwable) { null }
        if (b != null && clearWhite) b = try { withoutWhiteBackground(b) } catch (e: Throwable) { b }
        customBase = b; customVer = stamp
        return b
    }

    /**
     * A picture saved with a solid white background (no real see-through part) gets that white made see-through, so it doesn't
     * show as a white box on the map. Only the white that touches the edge of the picture is removed, so white inside the
     * picture (a white car, say) stays. A picture that already has see-through pixels is returned as it is.
     */
    private fun withoutWhiteBackground(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        if (w < 2 || h < 2) return src
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (v in px) if ((v ushr 24) < 250) return src
        fun white(v: Int): Boolean = ((v shr 16) and 0xFF) >= 235 && ((v shr 8) and 0xFF) >= 235 && (v and 0xFF) >= 235
        // all four corners must be white, otherwise the picture's edge isn't a white background
        if (!white(px[0]) || !white(px[w - 1]) || !white(px[(h - 1) * w]) || !white(px[h * w - 1])) return src
        val seen = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var top = 0
        fun push(i: Int) { if (!seen[i] && white(px[i])) { seen[i] = true; stack[top++] = i } }
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        while (top > 0) {
            val i = stack[--top]
            val x = i % w; val y = i / w
            if (x > 0) push(i - 1)
            if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w)
            if (y < h - 1) push(i + w)
        }
        for (i in px.indices) if (seen[i]) px[i] = 0
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Your picture as the locator: the same size as the 3D arrow; when it turns with you it is also laid flat on the road
     * (squashed by the tilt, like the arrow), otherwise it stands upright facing you.
     */
    private fun renderCustom(base: Bitmap, yaw: Double, pitch: Double, lie: Boolean, circle: Boolean): Bitmap {
        val w = 300
        val bmp = Bitmap.createBitmap(w, w, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val side = 190f
        val src = if (circle) {
            // cut to a circle with a thin white edge, for photos and square logos
            val n = minOf(base.width, base.height)
            val out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            val oc = Canvas(out)
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            oc.drawCircle(n / 2f, n / 2f, n / 2f, p)
            p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
            oc.drawBitmap(base, -(base.width - n) / 2f, -(base.height - n) / 2f, p)
            p.xfermode = null; p.style = Paint.Style.STROKE; p.strokeWidth = n * 0.045f; p.color = 0xFFFFFFFF.toInt()
            oc.drawCircle(n / 2f, n / 2f, n / 2f - p.strokeWidth / 2f, p)
            out
        } else base
        val sc = side / maxOf(src.width, src.height)
        val m = android.graphics.Matrix()
        m.postTranslate(-src.width / 2f, -src.height / 2f)
        m.postScale(sc, sc)
        if (lie) {
            m.postRotate(yaw.toFloat())
            m.postScale(1f, Math.cos(Math.toRadians(pitch)).toFloat().coerceAtLeast(0.35f))
        }
        m.postTranslate(w / 2f, w / 2f)
        // a soft shadow under it so it stands out on any map colour
        val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000; maskFilter = android.graphics.BlurMaskFilter(14f, android.graphics.BlurMaskFilter.Blur.NORMAL) }
        val shadow = src.extractAlpha()
        c.save(); c.translate(0f, 6f); c.drawBitmap(shadow, m, sh); c.restore()
        c.drawBitmap(src, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        shadow.recycle()
        if (src !== base) src.recycle()
        return bmp
    }

    private val drawnBottom = java.util.WeakHashMap<Bitmap, Float>()
    /** The flat arrow's picture (for spacing the road name under it). */
    private var flatArrow: Bitmap? = null

    /** How far below the picture's centre its drawing reaches (in the picture's pixels), measured once per picture. */
    private fun drawnBelowCentre(b: Bitmap): Float = drawnBottom.getOrPut(b) {
        val w = b.width; val h = b.height
        val row = IntArray(w)
        var bottom = h / 2
        for (y in h - 1 downTo h / 2) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            if (row.any { (it ushr 24) > 40 }) { bottom = y; break }
        }
        (bottom - h / 2f).coerceAtLeast(0f)
    }

    /** How much bigger than usual your car is drawn now, zoomed in close ([CarGrow]; 1 for the arrows). */
    private var carGrow = 1.0
    private fun growNow(p: LL): Double {
        // (one of the car's metres in screen pixels: the picture is drawn a little larger than the 3D car)
        val carPx = if (modelOn) (if (carLike) modelPxPerCarUnit() else 0.0) else if (locatorStyle == "car") 300.0 / 4.4 * 0.6 * spriteSize() else 0.0
        if (carPx <= 0.0) return 1.0
        val cam = camState()
        // (never at driving zoom, so nothing is worked out for it there)
        if (cam.zoom < 16.0) return 1.0
        // (straight across the screen, where the tilt doesn't squash it)
        val o = Furniture.offset(p, cam.bearing + 90.0, 20.0)
        val a = pxFor(Point.fromLngLat(p.lon, p.lat)); val b = pxFor(Point.fromLngLat(o.lon, o.lat))
        return CarGrow.of(carPx, Math.hypot(b.x - a.x, b.y - a.y) / 20.0, minOf(mapView.width, mapView.height).toDouble())
    }

    /** Puts the locator view on the car's spot on screen (called after every camera move and every move of the car). */
    fun placeLocator() {
        val v = locatorView
        val p = me
        carGrow = if (p == null || style == null) 1.0 else try { growNow(p) } catch (e: Throwable) { 1.0 }
        val grow = carGrow.toFloat()
        try { placeBeam() } catch (e: Throwable) { }
        val bmp = spriteBmp
        fun gone(x: android.view.View) { if (x.visibility != android.view.View.GONE) x.visibility = android.view.View.GONE }
        if (p == null || style == null) { gone(v); gone(roadView); mirrorArrow(true); return }
        val pt = try { pxFor(Point.fromLngLat(p.lon, p.lat)).let { android.graphics.PointF(it.x.toFloat(), it.y.toFloat()) } } catch (e: Throwable) { return }
        // the road name: drawn at 2x and shown at half, its top a little below the locator (lower when the view is flatter)
        val rb = (roadView.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        // (behind the camera: the map still gives a place on the screen, mirrored up into the sky, so nothing is drawn there, #754)
        val behind = camMap?.inSky(pt.y) == true
        if (roadName.isBlank() || rb == null || roadNameHidden || behind) gone(roadView) else {
            // (times the road name size from Settings > Display)
            val rw = (rb.width / 2 * roadNameScale).toInt(); val rh = (rb.height / 2 * roadNameScale).toInt()
            val rlp = roadView.layoutParams
            if (rlp == null || rlp.width != rw || rlp.height != rh) roadView.layoutParams = android.widget.FrameLayout.LayoutParams(rw, rh)
            roadView.translationX = pt.x - rw / 2f
            // just below whichever reaches lower: the blue disc under the arrow (flattened by the tilt) or the arrow / car picture
            val dens = mapView.resources.displayMetrics.density
            val tilt = try { camState().pitch } catch (e: Throwable) { tiltNow }
            // the Classic look has a flat blue ring on the map under the arrow (the Modern look draws its ring in the picture itself)
            val discHalf = if (theme == "immersive") 0f else 15f * 0.625f * arrowScale * dens * Math.cos(Math.toRadians(tilt)).toFloat()
            // the picture has empty space round the arrow / car: measure where its drawing really ends at the bottom
            // (the 3D car reaches further down than its length flattened by the tilt: its back and the glow under it are drawn
            // nearer you, so the name sat on its back half, marcpapi-dotcom #582; a margin of most of a metre more keeps it clear)
            val below = if (modelOn) (modelPxPerCarUnit() * (if (carLike) 2.3 * Math.cos(Math.toRadians(tilt)) + 0.9 else 0.85 * Math.cos(Math.toRadians(tilt)))).toFloat()
                        // (the car picture sits ahead of your position now, turning about its rear wheels: its back is nearer)
                        else if (locatorStyle != "flat" && bmp != null) drawnBelowCentre(bmp) * spriteSize() * (if (locatorStyle == "car") 0.4f else 1f)
                        else flatArrow?.let { drawnBelowCentre(it) * (if (theme == "immersive") 0.25f else 0.625f) * arrowScale * Math.cos(Math.toRadians(tilt)).toFloat() } ?: 0f
            // (a car grown with the road pushes it down, but not off the bottom of the screen; never higher than under a car of the usual size)
            val usual = pt.y + maxOf(discHalf, below) + 3f * dens
            val underIt = if (grow <= 1f) usual else maxOf(usual, minOf(pt.y + maxOf(discHalf, below * grow) + 3f * dens, mapView.height - (viewInset?.bottom ?: 0) - rh - 4f * dens))
            // the lane sign and the traffic lights go in front of the road name: while one is over it, the name steps aside (#557)
            // (faded rather than switched, and only when the answer changes, so it doesn't blink as a light comes and goes at the edge)
            // (Android Auto's cards along the bottom: it moves over a little, or steps aside, rather than being half covered)
            // (on the car's screen with its bottom level with the cards, wherever that leaves it clear of your arrow, #935)
            val onLine = com.headunit.launcher.ScreenFit.nameOnLine(nameLine, rh.toFloat(), underIt, mapView.height.toFloat(), 6f * dens, nameOnLine)
            nameOnLine = !onLine.isNaN()
            roadView.translationY = if (nameOnLine) onLine else underIt
            fun clear(w: Float, h: Float) = com.headunit.launcher.ScreenFit.nameClear(pt.x - w / 2f, if (nameOnLine) nameLine - h else roadView.translationY, w, h, covers, 3, mapView.width.toFloat(), mapView.height.toFloat(), 6f * dens)
            val nx = clear(rw.toFloat(), rh.toFloat())
            // (no room for it on one line: on two, before giving up; back on one as soon as that fits again, #899)
            val other = roadOther
            if (other != null) {
                val ow = other.width / 2 * roadNameScale; val oh = other.height / 2 * roadNameScale
                if (if (roadInTwo) !clear(ow + 12f * dens, oh).isNaN() else nx.isNaN() && !clear(ow, oh).isNaN()) { swapRoadLines(); return placeLocator() }
            }
            if (!nx.isNaN()) roadView.translationX = nx
            val roadHide = nx.isNaN() || signOverRoadName(p, roadView.translationX, roadView.translationY, rw, rh, dens)
            if (roadHide != roadHidden) { roadHidden = roadHide; roadView.animate().cancel(); roadView.animate().alpha(if (roadHide) 0f else 1f).setDuration(180L).start() }
            if (roadView.visibility != android.view.View.VISIBLE) roadView.visibility = android.view.View.VISIBLE
        }
        // (the real 3D model is drawn by this map itself: while the second map shows, its flat arrow stands in)
        // (the second map draws the same 3D model now, so its flat arrow is hidden too; your own model it can't draw: it shows the arrow)
        if (modelOn) { gone(v); moveModel(); mirrorArrow(false); return }
        if (locatorStyle == "flat" || bmp == null) { gone(v); mirrorArrow(true); return }
        mirrorArrow(false)
        if (behind) { gone(v); return }
        // the same size the map gave the picture before: its pixels times the icon size
        val k = spriteSize()
        val w = Math.round(bmp.width * k); val h = Math.round(bmp.height * k)
        val lp = v.layoutParams
        if (lp == null || lp.width != w || lp.height != h) v.layoutParams = android.widget.FrameLayout.LayoutParams(w, h)
        // the car picture turns about its rear wheels, like a real car, not its middle: your position is where the rear axle is and
        // the car sits ahead of it, so in a turn the front swings round and the back follows (it swung the back out, karthikeyansr-lgtm #424)
        var ox = 0f; var oy = 0f
        if (locatorStyle == "car") {
            val tilt = try { camState().pitch } catch (e: Throwable) { tiltNow }
            val cosT = Math.cos(Math.toRadians(tilt)).coerceAtLeast(0.3)
            // (the rear axle is about 60% of the way from the middle to the back; the measured drawing below the middle is foreshortened by the tilt)
            val half = drawnBelowCentre(bmp) * k / cosT
            val d = (0.6 * half).toFloat()
            val r = Math.toRadians(spriteRel)
            ox = (d * Math.sin(r)).toFloat(); oy = (-d * Math.cos(r) * cosT).toFloat()
        }
        // (grown by the view's own scale: a new layout size would lay the screen out again with every frame of a zoom)
        if (v.scaleX != grow) { v.scaleX = grow; v.scaleY = grow }
        v.translationX = pt.x - w / 2f + ox * grow
        v.translationY = pt.y - h / 2f + oy * grow
        v.rotation = spriteRot.toFloat()
        if (v.visibility != android.view.View.VISIBLE) v.visibility = android.view.View.VISIBLE
    }
    /** A white chevron pointing along the line (to the right in the picture, which is "along the line" for line placement). */
    private fun chevronBitmap(onPale: Boolean = false): Bitmap {
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        // (dark on a pale route line, where white can't be seen)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (onPale) 0xFF1B2A45.toInt() else 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        c.drawPath(Path().apply { moveTo(20f, 12f); lineTo(42f, 32f); lineTo(20f, 52f) }, p)
        return b
    }

    /** Icon size for the arrow head at a zoom where the route line is [w] map pixels wide: about 2.4 times the shaft's width. */
    private fun headSize(w: Float): Float = 2.4f * 1.32f * w / 196f

    /**
     * The head of the turn arrow, pointing up, with its flat base along the bottom edge so it joins the shaft as one piece:
     * white with the same dark edge as the shaft, slightly rounded. Drawn at 1:1 map pixels (200 wide).
     */
    private fun turnHeadBitmap(day: Boolean): Bitmap {
        // the triangle is 196 wide inside a 220 wide picture, leaving room round it for the soft halo; its base is the bottom edge
        val b = Bitmap.createBitmap(220, 162, Bitmap.Config.ARGB_8888)
        b.density = android.util.DisplayMetrics.DENSITY_DEFAULT
        val c = Canvas(b)
        val ox = 12f; val top = 12f; val bot = 162f
        // the dark edge matches the shaft's: the shaft's edge is 0.1 of a route width each side, and the head is 3.07 route widths across
        val edgeW = 196f / 3.072f * 0.1f * 1.4f
        val outer = Path().apply { moveTo(ox + 98f, top); lineTo(ox + 196f, bot); lineTo(ox, bot); close() }
        if (day) c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x5916467A; style = Paint.Style.STROKE; strokeWidth = 12f; strokeJoin = Paint.Join.ROUND
            pathEffect = android.graphics.CornerPathEffect(30f); maskFilter = android.graphics.BlurMaskFilter(6f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        })
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF16467A.toInt(); pathEffect = android.graphics.CornerPathEffect(30f) })
        val inset = edgeW
        val inner = Path().apply { moveTo(ox + 98f, top + inset * 1.8f); lineTo(ox + 196f - inset * 1.7f, bot); lineTo(ox + inset * 1.7f, bot); close() }
        c.drawPath(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); pathEffect = android.graphics.CornerPathEffect(24f) })
        return b
    }

    private var chevOn = true
    /** Set by the engine: whether the turn arrow is switched on (so the route line is only cut when the arrow is really there). */
    var turnArrowsShown = true


    /** Chevrons along the route on or off (the turn arrow has its own setting, checked in the engine). */
    fun setRouteArrows(on: Boolean) {
        chevOn = on
        try { layer("dl-route-chev")?.visibility(vis(on)) } catch (e: Exception) { }
        mirrorLook()
    }

    /** The arrow's size as set, before [pipShrink]. */
    private var baseArrowScale = ARROW_FULL
    /** In the small picture-in-picture window the arrow is shrunk with the window (1 = full screen; #301). */
    @Volatile private var pipShrink = 1f
    fun setPipShrink(k: Float) {
        val v = k.coerceIn(0.2f, 1f)
        if (v == pipShrink) return
        pipShrink = v
        main0.post { setArrowScale(baseArrowScale) }
    }

    fun setArrowScale(want: Float) {
        baseArrowScale = want
        arrowScale = want * pipShrink
        val f = arrowScale
        val im = theme == "immersive"
        try {
            (layer("dl-me-arrow") as? SymbolLayer)?.iconSize((if (im) 0.25 else 0.625) * f)
            (layer("dl-me-halo") as? CircleLayer)?.circleRadius(15.0 * 0.625 * f)
            if (modelOn) { val sc = modelScale(); (layer("dl-me-model-a") as? ModelLayer)?.modelScale(sc); (layer("dl-me-model-b") as? ModelLayer)?.modelScale(sc)
                (layer("dl-me-glow-l") as? CircleLayer)?.circleRadius(modelGlowRadius()) }
        } catch (e: Exception) { }
        mirrorCar()
        placeLocator()
    }

    /** The arrow at the next turn, drawn along the route through the junction; an empty list clears it. */
    private var turnCut: List<LL>? = null
    private var cutActive = false
    private fun cutZoomOk(): Boolean = (try { camState().zoom } catch (e: Throwable) { 16.0 }) >= 13.0

    private var turnPath: List<LL> = emptyList()
    /** The turn arrow as the engine gave it, before it's laid on the drawn route line. */
    private var turnAsked: List<LL> = emptyList()

    /** Lays the turn arrow on the route line as it's drawn now ([pts]), and sends it to the map if that changed it. */
    private fun fitTurn(pts: List<LL>) {
        val path = if (turnAsked.size < 2) emptyList() else MapRouteGeometry.alongLine(pts, turnAsked) ?: MapRouteGeometry.roundCorners(turnAsked).first
        turnCut = if (path.size >= 2 && turnArrowsShown) path else null
        if (path == turnPath) { if (turnRef != turnRefDrawn) pushTurnRef(); return }
        turnPath = path
        pushTurn()
    }

    /** Puts the remembered turn arrow back (after the map style reloads, e.g. day to night, its layers start empty). */
    private fun pushTurn() {
        val path = turnPath
        pushTurnRef()
        try {
            if (path.size < 2) { srcM("dl-turn")?.featureCollection(empty()); srcM("dl-turn-head")?.featureCollection(empty()); return }
            // the shaft runs right to the end, where the head's flat base sits on it
            srcM("dl-turn")?.feature(line(path))
            val a = path[path.size - 2]; val b = path.last()
            srcM("dl-turn-head")?.feature(Feature.fromGeometry(Point.fromLngLat(b.lon, b.lat)).also { it.addNumberProperty("b", Geo.bearing(a, b)) })
        } catch (e: Exception) { }
    }

    private var turnRef = ""
    private var turnRefDrawn = ""
    /** The number of the road turned into, standing by the arrow's head (#819); none when it has no number, or there's no arrow. */
    private fun pushTurnRef() {
        val path = turnPath; val ref = turnRef
        turnRefDrawn = ref
        try {
            if (path.size < 2 || ref.isEmpty()) { srcM("dl-roadno")?.featureCollection(empty()); return }
            val turn = (Geo.bearing(path[path.size - 2], path.last()) - Geo.bearing(path[0], path[1]) + 540.0) % 360.0 - 180.0
            val b = roadNoBitmap(ref, TurnRef.side(turn)); val st = style
            if (st != null) addImg(st, "dl-roadno", b) else { mirImgs["dl-roadno"] = b; mirror?.image("dl-roadno", b) }
            srcM("dl-roadno")?.feature(Feature.fromGeometry(Point.fromLngLat(path.last().lon, path.last().lat)))
        } catch (e: Throwable) { }
    }

    /** A white plate with a black edge, as on the turn card, drawn to stand under (0) or beside (1 right, -1 left) the middle of the picture. */
    private fun roadNoBitmap(text: String, side: Int): Bitmap {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); textSize = 42f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val w = p.measureText(text) + 32f; val h = 60f
        val dx = if (side == 0) 0f else side * (62f + w / 2); val dy = if (side == 0) 92f else 0f
        val bmp = Bitmap.createBitmap(Math.ceil((w + 8f + 2 * Math.abs(dx)).toDouble()).toInt(), (h + 8f + 2 * dy).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val x = bmp.width / 2f + dx; val y = bmp.height / 2f + dy
        val box = android.graphics.RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
        c.drawRoundRect(box, 11f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        box.inset(1.5f, 1.5f)
        c.drawRoundRect(box, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f })
        c.drawText(text, x, y - (p.ascent() + p.descent()) / 2, p)
        return bmp
    }

    fun setTurnArrow(sharp: List<LL>, ref: String = "") {
        main0.post {
            turnAsked = sharp; turnRef = ref
            // (this lays the arrow on the line too: see fitTurn)
            try { setLine(main) } catch (e: Exception) { }
        }
    }
    private var roadName = ""
    private var roadOffTilt = -99.0

    /** How far below the locator the road pill sits: further down when the view is flat (ring is round), closer when tilted. */
    private fun roadOffset(): Float {
        val r = (if (theme == "immersive") 40f else 9.4f) * arrowScale
        val c = Math.cos(Math.toRadians(tiltNow))
        // (doubled: the offset is scaled by the pill's icon size of 0.5)
        return ((r * (0.2 + 0.22 * c) + 2f) * 2.0).toFloat()
    }

    /** The road you're on, in a Google-style pill: deep blue, fully rounded, bold white text, a soft shadow. Drawn at 2x (shown at half). */
    private fun roadBitmap(name: String, look: Pair<Int, Int>? = roadColours, inTwo: Pair<String, String>? = null): Bitmap {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD); color = look?.second ?: 0xFFFFFFFF.toInt(); letterSpacing = 0.02f }
        // (a second line, after a line break, is the town or district, smaller: after the name it cut long names short, desko1973 #574)
        val txt = if (name.isBlank()) " " else name.substringBefore('\n')
        val sub = name.substringAfter('\n', "")
        val sp = Paint(tp).apply { textSize = 30f; typeface = android.graphics.Typeface.DEFAULT; color = if (look?.second == 0xFF111111.toInt()) 0xFF3C4043.toInt() else 0xE6FFFFFF.toInt() }
        val maxText = 640f
        fun fit(t: String, p: Paint) = if (p.measureText(t) > maxText) android.text.TextUtils.ellipsize(t, android.text.TextPaint(p), maxText, android.text.TextUtils.TruncateAt.END).toString() else t
        val shown = fit(inTwo?.first ?: txt, tp); val more = if (inTwo == null) "" else fit(inTwo.second, tp)
        val shownSub = if (sub.isBlank()) "" else fit(sub, sp)
        val w = maxOf(tp.measureText(shown), tp.measureText(more), if (shownSub.isEmpty()) 0f else sp.measureText(shownSub)) + 64f
        val moreH = if (more.isEmpty()) 0f else 46f
        val hgt = (if (shownSub.isEmpty()) 80f else 118f) + moreH
        val rad = if (shownSub.isEmpty() && more.isEmpty()) hgt / 2 else 40f
        val bmp = Bitmap.createBitmap((w + 16f).toInt(), (hgt + 18f).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = android.graphics.RectF(8f, 6f, 8f + w, 6f + hgt)
        c.drawRoundRect(android.graphics.RectF(rect).apply { offset(0f, 4f) }, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000; maskFilter = android.graphics.BlurMaskFilter(6f, android.graphics.BlurMaskFilter.Blur.NORMAL) })
        if (look != null) {
            c.drawRoundRect(rect, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = look.second })
            c.drawRoundRect(android.graphics.RectF(rect).apply { inset(4f, 4f) }, rad - 4f, rad - 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = look.first })
        } else {
            c.drawRoundRect(rect, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(0f, rect.top, 0f, rect.bottom, 0xFF3B8BD0.toInt(), 0xFF2A72B5.toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            c.drawRoundRect(android.graphics.RectF(rect).apply { inset(1.5f, 1.5f) }, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f; color = 0x40FFFFFF })
        }
        if (shownSub.isEmpty() && more.isEmpty()) c.drawText(shown, rect.left + 32f, rect.centerY() - (tp.descent() + tp.ascent()) / 2, tp)
        else {
            // (two lines: each centred in the pill)
            c.drawText(shown, rect.left + (rect.width() - tp.measureText(shown)) / 2, rect.top + 52f, tp)
            if (more.isNotEmpty()) c.drawText(more, rect.left + (rect.width() - tp.measureText(more)) / 2, rect.top + 52f + moreH, tp)
            if (shownSub.isNotEmpty()) c.drawText(shownSub, rect.left + (rect.width() - sp.measureText(shownSub)) / 2, rect.top + 96f + moreH, sp)
        }
        return bmp
    }

    /** The name's other picture, ready for [placeLocator]: on two lines while one is shown, on one while two are. Null when it can't be split. */
    private var roadOther: Bitmap? = null
    private var roadInTwo = false
    private fun drawRoadName() {
        try {
            roadOther = null; roadInTwo = false
            if (roadName.isBlank()) return
            roadView.setImageBitmap(roadBitmap(roadName))
            // (only Android Auto has cards it has to keep clear of)
            if (onCar) com.headunit.launcher.ScreenFit.nameInTwo(roadName.substringBefore('\n'))?.let { roadOther = roadBitmap(roadName, inTwo = it) }
        } catch (e: Exception) { }
    }
    private fun swapRoadLines() {
        val next = roadOther ?: return
        roadOther = (roadView.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        roadView.setImageBitmap(next); roadInTwo = !roadInTwo
    }

    /** The road name's background and writing instead of the usual blue (Settings > Road name colour): white, or as the road signs (#907). */
    private var roadColours: Pair<Int, Int>? = null
    fun setRoadNameLook(c: Pair<Int, Int>?) {
        if (c == roadColours) return
        roadColours = c
        drawRoadName()
        placeLocator()
    }

    /** Size of the road name pill under the locator (1 = normal), from Settings > Display. */
    private var roadNameScale = 1f
    fun setRoadNameScale(s: Float) {
        val v = s.coerceIn(0.5f, 2.5f)
        if (v == roadNameScale) return
        roadNameScale = v
        try { roadView.scaleType = android.widget.ImageView.ScaleType.FIT_XY } catch (e: Throwable) { }
        placeLocator()
    }

    /**
     * Hides the road name pill under the locator while the screen shows the road elsewhere (the "road · Heading NW" pill at the
     * bottom when driving with no route): the two used to sit on top of each other.
     */
    /** The car screen's cards end here, in pixels from the top (NaN: no such line): the road name's bottom goes on it ([ScreenFit.nameOnLine]). */
    @Volatile private var nameLine = Float.NaN
    private var nameOnLine = false
    /**
     * Where the road name and your arrow above it are now, as parts of the screen (left, top, right, bottom), for what has to keep clear of
     * them (the map's credit on the car's screen, #949). All zero while no name shows. Main thread.
     */
    fun nameBox(): FloatArray {
        val v = roadView; val w = mapView.width.toFloat(); val h = mapView.height.toFloat()
        val lp = v.layoutParams
        if (v.visibility != android.view.View.VISIBLE || roadHidden || lp == null || lp.width <= 0 || w <= 0f || h <= 0f) return FloatArray(4)
        val up = 60f * mapView.resources.displayMetrics.density
        return floatArrayOf(v.translationX / w, (v.translationY - up) / h, (v.translationX + lp.width) / w, (v.translationY + lp.height) / h)
    }

    fun setNameLine(y: Float) {
        if (y == nameLine || y.isNaN() && nameLine.isNaN()) return
        nameLine = y
        main0.post { try { placeLocator() } catch (e: Throwable) { } }
    }
    @Volatile private var roadNameHidden = false
    fun setRoadNameHidden(h: Boolean) {
        if (h == roadNameHidden) return
        roadNameHidden = h
        main0.post { try { placeLocator() } catch (e: Throwable) { } }
    }

    @Volatile private var nearLightPts: List<LL> = emptyList()
    /** The road name is faded out for a sign or light over it (see [signOverRoadName]). */
    private var roadHidden = false

    /** True when the lane sign or a traffic light is drawn over the road name pill (only those close to you are measured: this runs as the map moves). */
    private fun signOverRoadName(me: LL, x: Float, y: Float, w: Int, h: Int, dens: Float): Boolean {
        val pad = 22f * dens
        fun over(at: LL?): Boolean {
            if (at == null || Geo.dist(me, at) > 90.0) return false
            val q = try { pxFor(Point.fromLngLat(at.lon, at.lat)) } catch (e: Throwable) { return false }
            return q.x >= x - pad && q.x <= x + w + pad && q.y >= y - pad && q.y <= y + h + pad
        }
        // a flat traffic light or Belisha beacon badge stands up from its spot on the road: it covers the area above the spot (it was
        // only checked against the 3D lights, so the pill sat over the flat badges, #567)
        fun badgeOver(at: LL): Boolean {
            // (a quick test first: a route can have hundreds of lights, and this runs as the arrow moves)
            if (abs(at.lat - me.lat) > 0.001 || abs(at.lon - me.lon) > 0.002 || Geo.dist(me, at) > 90.0) return false
            val q = try { pxFor(Point.fromLngLat(at.lon, at.lat)) } catch (e: Throwable) { return false }
            val half = 21f * dens; val tall = 66f * dens * lightScale.toFloat()
            return q.x + half >= x && q.x - half <= x + w && q.y + 6f * dens >= y && q.y - tall <= y + h
        }
        if (over(signAt)) return true
        for (l in nearLightPts) if (over(l)) return true
        for (l in signalKept) if (badgeOver(l)) return true
        for (c in crossings) if (c.third && badgeOver(c.first)) return true
        return false
    }

    /** Shows the name of the road you are on in a small pill under the locator (empty hides it). */
    fun setRoadName(name: String) {
        if (name == roadName) return
        roadName = name
        // a view over the map: a new name used to be a new map picture, which made the map lay out all its labels again
        drawRoadName()
        placeLocator()
    }

    /** Recolours your route straight away when its colour is picked in Settings (#623). */
    fun setRouteColour() {
        main0.post { mirrorLook() }
        main0.post {
            try {
                val st = style ?: return@post
                val im = theme == "immersive"; val day = !nightStyle
                for (id in listOf("dl-route-line", "dl-route-glow", "dl-route-xray")) if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "line-color", sevColor(im, day))
                if (st.styleLayerExists("dl-route-casing")) st.setStyleLayerProperty("dl-route-casing", "line-color", Value.valueOf(
                    if (richRoute && customRouteCol() == null) routeCaseRich(day)
                    else if (day) ROUTE_EDGE_DAY else if (im) "#D4F4FF" else "#eaf2ff"))
            } catch (e: Throwable) { }
        }
    }

    /** The other routes' colour: the one picked in Settings, or left alone, dark grey by day (the pale one vanished among the roads) and pale at night. */
    private fun altCol(): String = AltRoutes.colour(prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, ""), !nightStyle)
    private fun altEdge(): Boolean = AltRoutes.edged(prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, ""), !nightStyle)
    private fun mirrorAlts() { try { mirror?.altColour(altCol(), altEdge()) } catch (e: Throwable) { } }

    /** Recolours the other-route lines straight away when the colour is changed in Settings (the style itself is only built once). */
    fun setAltColour(hex: String) {
        try { android.graphics.Color.parseColor(hex) } catch (e: Exception) { return }
        main0.post { mirrorAlts() }
        main0.post {
            val st = style ?: return@post
            val c = altCol()
            try { if (st.styleLayerExists("dl-live-alts-edge")) st.setStyleLayerProperty("dl-live-alts-edge", "line-opacity", Value.valueOf(if (altEdge()) 1.0 else 0.0)) } catch (e: Throwable) { }
            for (id in listOf("dl-alts-line", "dl-live-alts-line")) try {
                if (st.styleLayerExists(id)) st.setStyleLayerProperty(id, "line-color", Value.valueOf(c))
            } catch (e: Throwable) { }
        }
    }

    /**
     * The map only redraws when something on it changes, and while following you that's the camera, which the engine moves on a steady
     * beat set by Settings > Display > Frame rate. The map itself is left free to draw each of those updates the moment it arrives: capping
     * it at the same rate made it drop the odd update (its timer and the screen's never line up exactly), which looked jumpy.
     */
    fun setMaxFps(n: Int) { if (drawingHidden) return; try { mapView.setMaximumFps(60) } catch (e: Exception) { } } // (deliberately not [n]: see above; never while another map shows in this one's place)

    private var doneEmpty = true

    /** The driven stretch of the route (a short trail behind the car), drawn in grey. */
    fun setDone(pts0: List<LL>) {
        // (in the lane stretch before a junction the driven part runs in the lane too, right up to your arrow)
        // (its corners rounded like the route line's own, or the blue showed beside the grey at bends)
        val pts = MapRouteGeometry.roundCorners(MapRouteGeometry.doneOnShift(pts0, routeShift)).first
        mirrorDone = pts; mirror?.done(pts)
        val s = srcM("dl-done") ?: return
        if (pts.size < 2) { if (!doneEmpty) { s.featureCollection(empty()); doneEmpty = true }; return }
        doneEmpty = false
        s.feature(line(pts))
    }

    fun setMainOnly(mainPts: List<LL>, sev: IntArray? = null, firstSeg: Int = 0, unknown: BooleanArray? = null, idx: IntArray? = null) {
        mainIdx = idx; main = mainPts; mainSev = sev; mainUnknown = unknown; mainOff = firstSeg; setLine(main)
        // the lights are picked against the route: as the drawn stretch of route moves on, pick them again (they used to stay as
        // they were for the first stretch, so lights further along never appeared)
        pushSignals()
    }
    fun setDest(p: LL?) { dest = p; mirror?.dest(p); pushDest(); pushFlags(); if (p == null) setStopPins(emptyList()) }

    // ---- 3D flags: a tall flag at the destination (and smaller ones at your stops) standing above the buildings ----
    private var flagsOn = true
    private var stopPts: List<LL> = emptyList()

    fun setFlags(on: Boolean) { if (on != flagsOn) { flagsOn = on; pushFlags() } }
    fun setStopFlags(stops: List<LL>) { if (stops != stopPts) { stopPts = stops; pushFlags() } }

    // ---- the stops on the way as numbered pins with their names, seen at every zoom (the 3D flags are too small to see on an
    // overview, d3stiny999 #437) ----
    private var stopPins: List<Pair<LL, String>> = emptyList()
    private val stopPinImgs = HashSet<String>()
    fun setStopPins(stops: List<Pair<LL, String>>) { if (stops != stopPins) { stopPins = stops; pushStopPins() } }
    /** The stops of the GPX track on the map, as the same pins (#710). */
    private var trackPins: List<Pair<LL, String>> = emptyList()
    fun setTrackPins(stops: List<Pair<LL, String>>) { if (stops != trackPins) { trackPins = stops; pushStopPins() } }
    private fun pushStopPins() {
        val st = style ?: return
        try {
            val fs = ArrayList<Feature>()
            for ((i, sp) in stopPins.take(10).withIndex() + trackPins.withIndex()) {
                val (pos, name) = sp
                val id = "dl-stoppin-" + (i + 1) + "-" + name.hashCode()
                if (stopPinImgs.add(id)) addImg(st, id, stopPinBitmap(i + 1, name))
                fs += Feature.fromGeometry(Point.fromLngLat(pos.lon, pos.lat)).also { it.addStringProperty("img", id) }
            }
            srcM("dl-stoppins")?.featureCollection(FeatureCollection.fromFeatures(fs))
        } catch (e: Throwable) { }
    }
    /** An orange disc with the stop's number, white-edged, and its name in a white tag to the right. The disc is the middle. */
    private fun stopPinBitmap(n: Int, name: String): Bitmap {
        val dm = mapView.resources.displayMetrics
        val d = dm.density
        val r = 14f * d
        val label = if (name.length > 26) name.take(25) + "…" else name
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD; color = 0xFF222222.toInt() }
        val tw = if (label.isBlank()) 0f else text.measureText(label)
        val gap = 6f * d; val padX = 8f * d; val tagH = 20f * d
        // (the disc in the middle of the picture, so it sits on the stop; the tag reaches out to the right, the left is left empty)
        val half = r + 2f * d + (if (tw > 0f) gap + tw + 2 * padX else 0f)
        val h = 2 * r + 6f * d
        val b = Bitmap.createBitmap((half * 2).toInt() + 2, h.toInt() + 2, Bitmap.Config.ARGB_8888)
        b.density = dm.densityDpi
        val cv = Canvas(b)
        val cx = b.width / 2f; val cy = b.height / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (tw > 0f) {
            val l = cx + r + gap; val rect = RectF(l, cy - tagH / 2, l + tw + 2 * padX, cy + tagH / 2)
            p.color = 0x55000000; cv.drawRoundRect(RectF(rect.left, rect.top + 1.5f * d, rect.right, rect.bottom + 1.5f * d), tagH / 2, tagH / 2, p)
            p.color = 0xF5FFFFFF.toInt(); cv.drawRoundRect(rect, tagH / 2, tagH / 2, p)
            cv.drawText(label, l + padX, cy - (text.descent() + text.ascent()) / 2, text)
        }
        p.color = 0x55000000; cv.drawCircle(cx, cy + 1.5f * d, r + 2.5f * d, p)
        p.color = 0xFFFFFFFF.toInt(); cv.drawCircle(cx, cy, r + 2.5f * d, p)
        p.color = 0xFFFF8A00.toInt(); cv.drawCircle(cx, cy, r, p)
        val num = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD; color = 0xFFFFFFFF.toInt(); textAlign = Paint.Align.CENTER }
        cv.drawText("$n", cx, cy - (num.descent() + num.ascent()) / 2, num)
        return b
    }

    /** A flag at [p], [h] metres tall: a thin pole and a flag near its top, as 3D shapes ("part" pole / flag, "kind" dest / stop). */
    private fun flagShapes(p: LL, h: Double, kind: String): List<Feature> {
        val kx = 1.0 / (111_320.0 * kotlin.math.cos(Math.toRadians(p.lat))); val ky = 1.0 / 110_540.0
        fun box(x0: Double, y0: Double, x1: Double, y1: Double): com.mapbox.geojson.Polygon = com.mapbox.geojson.Polygon.fromLngLats(listOf(listOf(
            Point.fromLngLat(p.lon + x0 * kx, p.lat + y0 * ky), Point.fromLngLat(p.lon + x1 * kx, p.lat + y0 * ky),
            Point.fromLngLat(p.lon + x1 * kx, p.lat + y1 * ky), Point.fromLngLat(p.lon + x0 * kx, p.lat + y1 * ky), Point.fromLngLat(p.lon + x0 * kx, p.lat + y0 * ky))))
        val w = h / 45.0   // thicker for a taller flag
        val pole = Feature.fromGeometry(box(-0.5 * w, -0.5 * w, 0.5 * w, 0.5 * w)).also { it.addStringProperty("part", "pole"); it.addStringProperty("kind", kind); it.addNumberProperty("base", 0.0); it.addNumberProperty("top", h) }
        val flag = Feature.fromGeometry(box(0.5 * w, -0.25 * w, h * 0.22, 0.25 * w)).also { it.addStringProperty("part", "flag"); it.addStringProperty("kind", kind); it.addNumberProperty("base", h * 0.74); it.addNumberProperty("top", h * 0.98) }
        return listOf(pole, flag)
    }

    private fun pushFlags() {
        mirror?.flags(if (flagsOn) dest else null, if (flagsOn && dest != null) stopPts.take(10) else emptyList())
        val s = srcM("dl-flags") ?: return
        val d = dest
        if (!flagsOn || d == null) { s.featureCollection(empty()); return }
        val fs = ArrayList<Feature>(flagShapes(d, 42.0, "dest"))
        for (q in stopPts.take(10)) fs += flagShapes(q, 28.0, "stop")
        s.featureCollection(FeatureCollection.fromFeatures(fs))
    }

    // ---- hill shading: soft shading on hillsides, even on a flat map (Settings > Light & 3D > 3D) ----
    private var hillsOn = false

    fun setHillShading(on: Boolean) {
        if (on == hillsOn) return
        hillsOn = on
        style?.let { installHills(it) }
    }

    private fun installHills(st: Style) {
        try {
            if (!hillsOn || satellite || !slotsOn || mapDetail == "lightest") { if (st.styleLayerExists("dl-hills")) st.removeStyleLayer("dl-hills"); return }
            if (!st.styleSourceExists("dl-dem")) st.addSource(Sky.demSource())
            if (st.styleLayerExists("dl-hills")) st.removeStyleLayer("dl-hills")
            val night = lightPreset == "night" || lightPreset == "dusk"
            addL(st, HillshadeLayer("dl-hills", "dl-dem").inSlot("bottom").maxZoom(17.0)
                .hillshadeExaggeration(if (night) 0.35 else 0.45)
                .hillshadeShadowColor(if (night) "#05070F" else "#3A4A5C")
                .hillshadeHighlightColor(if (night) "#2A3354" else "#FFFFFF")
                .hillshadeAccentColor(if (night) "#0B1020" else "#5A6B7A")
                .hillshadeIlluminationAnchor(com.mapbox.maps.extension.style.layers.properties.generated.HillshadeIlluminationAnchor.MAP))
        } catch (e: Throwable) { }
    }
    private var meAnim: android.animation.ValueAnimator? = null
    private var lastMePush = 0L

    /** Moves the arrow smoothly from where it is now to [p] over [durationMs] (one GPS interval). */
    /**
     * Opens the map where you were last time (saved every 15 s while driving), facing the same way, with your arrow already there,
     * instead of over London until the GPS answers.
     */
    fun startAt(p: LL, bearing: Double?) {
        try {
            val b = CameraOptions.Builder().center(Point.fromLngLat(p.lon, p.lat)).zoom(16.5).pitch(55.0)
            if (bearing != null) b.bearing(bearing)
            camSet(b.build())
        } catch (e: Throwable) { }
        try { setMe(p, bearing ?: 0.0, 0) } catch (e: Throwable) { }
    }

    fun setMe(p0: LL?, heading: Double = 0.0, durationMs: Long = 1000) {
        // in the lane stretch before a junction your arrow rides in the lane with the route line, not on the road's middle line
        val p = p0?.let { onShift(it) }
        meAnim?.cancel()
        if (durationMs <= 0 && p != null) {
            val o = me
            if (o != null && Math.abs(o.lat - p.lat) < 1e-8 && Math.abs(o.lon - p.lon) < 1e-8 && Math.abs(meHeading - heading) < 0.2) return
        }
        val from = me
        if (p == null || from == null || durationMs <= 0 || Geo.dist(from, p) > 300) {
            me = p; meHeading = heading; pushMe(); return
        }
        val fromH = meHeading
        val dH = ((heading - fromH + 540.0) % 360.0) - 180.0
        meAnim = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { a ->
                val t = a.animatedFraction.toDouble()
                me = LL(from.lat + (p.lat - from.lat) * t, from.lon + (p.lon - from.lon) * t)
                meHeading = (fromH + dH * t + 360.0) % 360.0
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastMePush >= 66 || t >= 1.0) { lastMePush = now; pushMe() }
            }
            start()
        }
    }

    private fun pushDest() {
        val s = srcM("dl-dest") ?: return
        val d = dest
        if (d != null) s.feature(Feature.fromGeometry(Point.fromLngLat(d.lon, d.lat))) else s.featureCollection(empty())
    }

    private var meShownFlat = false

    private fun pushMe() {
        mirror?.me(me, meHeading)
        if (mirror != null) mirrorParkedNear()
        pushModel(false)
        updateClear(false)
        try { pushBeam() } catch (e: Throwable) { }
        // the map's own (flat) arrow only needs moving when it's the one showing; the 3D one is a view over the map
        val flat = locatorStyle == "flat"
        if (!flat && !meShownFlat) return
        val s = srcM("dl-me") ?: return
        val p = me
        if (p != null && flat) {
            val f = Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat))
            f.addNumberProperty("h", meHeading)
            s.feature(f)
            meShownFlat = true
        } else { s.featureCollection(empty()); meShownFlat = false }
    }

    private fun applyLocatorVisibility() {
        try { layer("dl-me-arrow")?.visibility(vis(locatorStyle == "flat")) } catch (e: Exception) { }
        pushMe()
        placeLocator()
    }

    // ---- the camera: the shown map's own ----
    // With the MapLibre map shown (the GitHub version), its camera is the app's camera: everything below moves and reads it, and the
    // Mapbox map underneath no longer works it out. Otherwise (the Google Play version) it is this Mapbox map's, as before. Its zoom is
    // kept at this map's scale here (the MapLibre map draws at another scale: [mirrorZoomShift]).
    /** The camera as the Mapbox map gives it, whichever map has it (only the parts used here). */
    private class Cam(val center: Point, val padding: EdgeInsets, val zoom: Double, val bearing: Double, val pitch: Double) {
        fun toCameraOptions(): CameraOptions = CameraOptions.Builder().center(center).padding(padding).zoom(zoom).bearing(bearing).pitch(pitch).build()
    }
    /** The second map, when it has the camera. */
    private val camMap: NavMirror? get() = mirror?.takeIf { it.ownsCamera }
    /** The second map's camera when last seen (for calls off the main thread, and for handing back to this map when it closes). */
    @Volatile private var camLast: Cam? = null

    private fun camOf(m: NavMirror): Cam? {
        val v = m.cameraNow() ?: return camLast
        return Cam(Point.fromLngLat(v[1], v[0]), EdgeInsets(v[6], v[5], v[8], v[7]), v[2] - mirrorZoomShift, v[3], v[4]).also { camLast = it }
    }

    /** The camera now. */
    private fun camState(): Cam {
        camMap?.let { m -> camOf(m)?.let { return it } }
        val c = mbMap.cameraState
        return Cam(c.center, c.padding, c.zoom, c.bearing, c.pitch)
    }

    private fun camMove(m: NavMirror, o: CameraOptions, ms: Long, end: ((Boolean) -> Unit)?) {
        val c = o.center; val pd = o.padding; val a = o.anchor
        m.moveTo(c?.latitude(), c?.longitude(), o.zoom?.let { it + mirrorZoomShift }, o.bearing, o.pitch,
            pd?.let { doubleArrayOf(it.left, it.top, it.right, it.bottom) }, a?.x?.toFloat() ?: Float.NaN, a?.y?.toFloat() ?: Float.NaN, ms, end)
    }

    /** Moves the camera at once. */
    private fun camSet(o: CameraOptions) { val m = camMap; if (m != null) camMove(m, o, 0L, null) else mbMap.setCamera(o) }

    /** Moves the camera smoothly over [ms]; [end] runs once it's over (true: it was stopped first). */
    private fun camEase(o: CameraOptions, ms: Long, end: ((Boolean) -> Unit)? = null) {
        val m = camMap
        if (m != null) { camMove(m, o, ms, end); return }
        if (end == null) mbMap.easeTo(o, MapAnimationOptions.mapAnimationOptions { duration(ms) })
        else {
            var cancelled = false
            mbMap.easeTo(o, MapAnimationOptions.mapAnimationOptions { duration(ms) }, object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: android.animation.Animator) { cancelled = true; end(true) }
                override fun onAnimationEnd(animation: android.animation.Animator) { if (!cancelled) end(false) }
            })
        }
    }

    /** Stops a camera move under way. */
    private fun camCancel() { val m = camMap; if (m != null) m.stopMoving() else mapView.camera.cancelAllAnimators() }

    /** Where a place is on the screen (throws when it can't be told). */
    private fun pxFor(p: Point): ScreenCoordinate {
        val m = camMap ?: return mbMap.pixelForCoordinate(p)
        val f = m.pixelOf(p.latitude(), p.longitude()) ?: throw IllegalStateException("map not ready")
        return ScreenCoordinate(f[0].toDouble(), f[1].toDouble())
    }

    /** The second map's camera moved (a finger, or the app): what this map did when its own camera moved. */
    fun cameraMovedOnMirror() { if (camMap != null) { camMap?.let { camOf(it) }; cameraMoved() } }
    /** The second map's camera has stopped. */
    fun cameraIdleOnMirror() { if (camMap != null) cameraIdle() }

    fun center(): LL? = try { camState().center.let { LL(it.latitude(), it.longitude()) } } catch (e: Throwable) { null }

    /**
     * The part of the map that can actually be seen, as insets from the view's edges in pixels (on Android Auto its own cards and
     * buttons cover some of the car screen; null means the whole view). The locator and the follow camera are placed within it.
     */
    @Volatile var viewInset: android.graphics.Rect? = null
    /** The left and right edges of that part, as parts of the view's width. */
    fun freeAcross(): DoubleArray { val w = max(1, mapView.width).toDouble(); val i = viewInset; return if (i == null) doubleArrayOf(0.0, 1.0) else doubleArrayOf(i.left / w, 1.0 - i.right / w) }
    /** That part is one side of a split screen, and taller than it is wide. */
    fun freeUpright(): Boolean { val i = viewInset ?: return false; return ScreenFit.uprightPart(mapView.width, mapView.height, i.left, i.right) }
    /** How far down the locator may sit (as the top padding fraction): kept higher on tall, narrow car screens. */
    @Volatile var maxTopFrac = 1.0
    /** Pixels at the bottom of the visible part covered by the app's own cards (tall car screens), kept clear of the locator. */
    @Volatile var coverTarget = 0.0
    // eased towards coverTarget a little each frame, so the locator glides rather than jumps when a card comes or goes
    private var coverNow = 0.0
    private fun cover(): Double {
        val t = coverTarget
        coverNow += (t - coverNow) * 0.08
        if (abs(t - coverNow) < 1.0) coverNow = t
        return coverNow
    }

    /** Camera padding (left, top, right, bottom) for a locator place given as fractions, within [viewInset]; negative: from the other side. */
    private fun pads(topF: Double, leftF: Double): DoubleArray {
        val w = mapView.width.toDouble(); val h = mapView.height.toDouble()
        val tf = min(topF, maxTopFrac)
        val i = viewInset ?: return doubleArrayOf(w * max(0.0, leftF), h * max(0.0, tf), w * max(0.0, -leftF), h * max(0.0, -tf))
        val bot = i.bottom + min(cover(), (h - i.top - i.bottom) * 0.55)
        val vw = max(1.0, w - i.left - i.right); val vh = max(1.0, h - i.top - bot)
        return doubleArrayOf(i.left + vw * max(0.0, leftF), i.top + vh * tf, i.right + vw * max(0.0, -leftF), bot)
    }

    /** Mapbox's padding is (top, left, bottom, right); the app's is (left, top, right, bottom). Kept inside the view so the map never refuses it. */
    private fun edge(pd: DoubleArray): EdgeInsets {
        val w = max(1.0, mapView.width.toDouble()); val h = max(1.0, mapView.height.toDouble())
        val l = pd[0].coerceIn(0.0, w * 0.95); val r = pd[2].coerceIn(0.0, max(0.0, w * 0.95 - l))
        val t = pd[1].coerceIn(0.0, h * 0.95); val b = pd[3].coerceIn(0.0, max(0.0, h * 0.95 - t))
        return EdgeInsets(t, l, b, r)
    }

    fun cameraTo(c: LL, bearing: Double?, tilt: Double, zoom: Double, ms: Int, topPadFraction: Double, leftPadFraction: Double = 0.0) {
        val pd = pads(topPadFraction, leftPadFraction)
        val b = CameraOptions.Builder().center(Point.fromLngLat(c.lon, c.lat)).pitch(tilt).zoom(zoom).padding(edge(pd))
        if (bearing != null) b.bearing(bearing)
        tiltNow = tilt
        try { camEase(b.build(), max(1, ms).toLong()) } catch (e: Throwable) { }
    }

    /** Half the map's longer side, in pixels. */
    fun halfPx(): Double = max(mapView.width, mapView.height) / 2.0

    /** Moves the camera instantly (no animation). Called every frame by the glide loop so motion never stalls between GPS fixes. */
    fun cameraSet(c: LL, bearing: Double, tilt: Double, zoom: Double, topPadFraction: Double, leftPadFraction: Double) {
        // a negative side fraction pads from the right instead (the mirrored, left-hand drive layout)
        val pd = pads(topPadFraction, leftPadFraction)
        tiltNow = tilt
        try {
            // an eased move still running would fight this one (the old map stopped it the same way)
            camCancel()
            PerfStats.moves++
            camSet(CameraOptions.Builder().center(Point.fromLngLat(c.lon, c.lat)).pitch(tilt).zoom(zoom).bearing(bearing).padding(edge(pd)).build())
        } catch (e: Throwable) { }
        mirrorCam()
        placeLocator()
    }

    // roads on screen from the last lamp search (night), for snapping your position while off-route
    @Volatile private var roadSegs: List<List<Point>> = emptyList()

    /** A road line from Mapbox's road data: its points, its kind ("motorway", "primary", "street"...) and whether it's one-way. */
    class RoadPiece(val pts: List<Point>, val cls: String, val oneway: Boolean?, val name: String = "")
    @Volatile private var roadInfo: List<RoadPiece> = emptyList()
    /** A road as the second map gives it: its kind, one-way along its line (1), against it (-1) or not (0), its points (latitude, longitude) and its name or number. */
    class MirrorRoad(val cls: String, val oneway: Int, val pts: DoubleArray, val name: String = "")

    /**
     * The road at [p] running about the way [heading] goes (within 15 m), from the roads last read off the map: its kind and whether
     * it's one-way (null when the map hasn't shown that road yet).
     */
    fun roadAt(p: LL, heading: Double, maxDistance: Double = 15.0, headingTolerance: Double = 40.0): RoadPiece? {
        val list = roadInfo
        if (list.isEmpty() || android.os.SystemClock.uptimeMillis() - roadSegsAt > 30_000L) return null
        val k = Math.cos(Math.toRadians(p.lat)) * 111320.0; val k2 = 110574.0
        var best: RoadPiece? = null; var bd = maxDistance.coerceIn(1.0, 30.0)
        val tolerance = headingTolerance.coerceIn(5.0, 45.0)
        for (rp in list) {
            val pts = rp.pts
            for (i in 0 until pts.size - 1) {
                val ax = (pts[i].longitude() - p.lon) * k; val ay = (pts[i].latitude() - p.lat) * k2
                val bx = (pts[i + 1].longitude() - p.lon) * k; val by = (pts[i + 1].latitude() - p.lat) * k2
                if ((ax > bd && bx > bd) || (ax < -bd && bx < -bd) || (ay > bd && by > bd) || (ay < -bd && by < -bd)) continue
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d >= bd) continue
                // the same direction of travel (either way along the line: a two-way road's line may be drawn against you)
                val segB = Math.toDegrees(Math.atan2(dx, dy))
                val diff = Math.abs(((segB - heading + 540.0) % 360.0) - 180.0)
                if (diff > tolerance && diff < 180.0 - tolerance) continue
                bd = d; best = rp
            }
        }
        return best
    }
    @Volatile private var roadSegsAt = 0L

    /**
     * The roads on the second map, while this one is hidden behind it (a hidden map gives back no roads of its own): each as its kind
     * (as this map names them: "street", "primary", "primary_link"...) and its points (latitude, longitude pairs). The lamp posts
     * stand along them and turn their arms over them; the traffic lights turn to face along them. Main thread.
     */
    fun roadsFromMirror(roads: List<MirrorRoad>, centre: LL, zoom: Double) {
        // (zoomed out, only the big roads come: enough to know which kind of road you're on, but not to stand lamps along)
        val close = zoom >= 13.8
        // (the roads turned into this map's points in the background, then the lamps placed: none of it on the main thread)
        try {
            lampExec.execute {
                val all = ArrayList<List<Point>>(roads.size); val streets = ArrayList<List<Point>>()
                val lampClasses = setOf("primary", "secondary", "tertiary", "street", "street_limited", "primary_link", "secondary_link", "tertiary_link")
                val cos = Math.max(0.2, Math.cos(Math.toRadians(centre.lat)))
                val perCell = HashMap<Long, Int>()
                val info = ArrayList<RoadPiece>(roads.size)
                for (r in roads) {
                    val cls = r.cls; val g = r.pts
                    if (g.size < 4) continue
                    val pts = ArrayList<Point>(g.size / 2)
                    var i = 0
                    while (i + 1 < g.size) { pts += Point.fromLngLat(g[i + 1], g[i]); i += 2 }
                    all += pts
                    // (a road that is one-way against its line is turned round, so a one-way road always runs the way it is driven)
                    info += RoadPiece(if (r.oneway < 0) pts.asReversed() else pts, cls, r.oneway != 0, r.name)
                    if (cls in lampClasses) streets += pts
                    // each side street counted once in every square it passes through
                    if (cls == "street" || cls == "street_limited") {
                        val seen = HashSet<Long>()
                        var j = 0
                        while (j + 1 < g.size) { seen += townCell(g[j], g[j + 1], cos); j += 2 }
                        for (k in seen) perCell[k] = (perCell[k] ?: 0) + 1
                    }
                }
                if (!close) { main0.post { if (!destroyed) { roadInfo = info; roadSegs = all; roadSegsAt = android.os.SystemClock.uptimeMillis() } }; return@execute }
                val town = HashSet<Long>()
                // (a neighbouring square's key is this one's plus or minus a row (1000003) and a column (1), west of Greenwich too)
                for (k in perCell.keys) {
                    var n = 0
                    for (di in -1L..1L) for (dj in -1L..1L) n += perCell[k + di * 1000003L + dj] ?: 0
                    if (n >= 5) for (di in -1L..1L) for (dj in -1L..1L) town += k + di * 1000003L + dj
                }
                lampTown = Town(cos, town)
                main0.post {
                    if (destroyed) return@post
                    mirLampAt = centre; mirLampZoom = zoom
                    // (the kind of each road too: without it the turn card never took the motorway colour, the zoom didn't follow the kind of
                    // road, and the arrow wasn't kept on the road off a route)
                    roadInfo = info
                    roadSegs = all; roadSegsAt = android.os.SystemClock.uptimeMillis()
                    lampRoadsNew = true
                    lampRoads = streets
                    // (straight away, round the second map's middle: the lamps came in long after the map had moved)
                    refreshLamps(true)
                }
            }
        } catch (e: Throwable) { }
    }

    private fun rememberRoads(feats: List<Feature>) {
        val out = ArrayList<List<Point>>()
        for (f in feats) when (val g = f.geometry()) {
            is LineString -> out += g.coordinates()
            is MultiLineString -> out.addAll(g.coordinates())
            else -> { }
        }
        roadSegs = out; roadSegsAt = android.os.SystemClock.uptimeMillis()
        // the same roads with what kind they are and whether they're one-way, for lining the painted lane guidance up with the road
        val info = ArrayList<RoadPiece>()
        for (f in feats) {
            val cls = try { f.getStringProperty("class") } catch (e: Throwable) { null } ?: ""
            val ow = try { f.getStringProperty("oneway") } catch (e: Throwable) { null }
            val one = when (ow) { "true" -> true; "false" -> false; else -> null }
            // the road's name as the map shows it (or its number, "M27", when it has no name)
            val nm = try { f.getStringProperty("name") } catch (e: Throwable) { null }?.takeIf { it.isNotBlank() }
                ?: try { f.getStringProperty("ref") } catch (e: Throwable) { null }.orEmpty()
            when (val g = f.geometry()) {
                is LineString -> info += RoadPiece(g.coordinates(), cls, one, nm)
                is MultiLineString -> for (c in g.coordinates()) info += RoadPiece(c, cls, one, nm)
                else -> { }
            }
        }
        roadInfo = info
        // the streets lamps stand along: not motorways or trunk roads, links, service roads or tunnels
        val streets = ArrayList<List<Point>>()
        val lampClasses = setOf("primary", "secondary", "tertiary", "street", "street_limited", "primary_link", "secondary_link", "tertiary_link")
        for (f in feats) {
            val cls = try { f.getStringProperty("class") } catch (e: Throwable) { null } ?: continue
            val tunnel = try { f.getStringProperty("structure") == "tunnel" } catch (e: Throwable) { false }
            if (tunnel || cls !in lampClasses) continue
            when (val g = f.geometry()) {
                is LineString -> streets += g.coordinates()
                is MultiLineString -> streets.addAll(g.coordinates())
                else -> { }
            }
        }
        if (streets.size != lampRoads.size || streets.isNotEmpty() && lampRoads.isEmpty()) lampRoadsNew = true
        lampRoads = streets
        if (lampRoadsNew) main0.post { refreshLamps() }
    }

    /** The next [metres] of the road at [p] (already on it), heading [heading], from the same roads; null when that isn't known. */
    internal fun roadAhead(p: LL, heading: Double, metres: Double): RoadAhead.Path? {
        val list = roadInfo
        if (list.isEmpty() || android.os.SystemClock.uptimeMillis() - roadSegsAt > 60_000L) return null
        if (aheadFrom !== list) {
            aheadFrom = list
            aheadLines = list.map { r -> RoadAhead.Line(DoubleArray(r.pts.size * 2) { i -> r.pts[i / 2].let { if (i % 2 == 0) it.latitude() else it.longitude() } }, r.oneway == true || r.cls == "motorway" || r.cls == "motorway_link") }
        }
        return RoadAhead.path(p.lat, p.lon, heading, metres, aheadLines)
    }
    private var aheadFrom: List<RoadPiece>? = null
    private var aheadLines: List<RoadAhead.Line> = emptyList()

    /**
     * Moves a GPS position onto the nearest drawn road that runs the way you are heading, or returns null when none is close enough.
     * It never waits on the map: it uses the roads the map last reported (the engine tries the speed-limit roads first anyway).
     * A one-way road (each side of a divided road is drawn as one) only counts going its own way, so on a dual carriageway the arrow
     * stays on your side even when the GPS drifts towards the middle (GitHub #150). As with the speed-limit roads, your side is
     * looked for up to 45 m off when the nearer line is the other side's; with only the other side close, the GPS position is kept.
     */
    fun snapToRoad(p: LL, heading: Double): LL? {
        val list = roadInfo
        // (they are read again at least every 15 seconds while you move: a minute allows for a slow device)
        if (list.isEmpty() || android.os.SystemClock.uptimeMillis() - roadSegsAt > 60_000L) return null
        return try {
            val k = Math.cos(Math.toRadians(p.lat)) * 111320.0
            val k2 = 110574.0
            var best: LL? = null
            var bd = 45.0
            var againstNear = false
            for (rp in list) {
                val pts = rp.pts
                // Mapbox may omit the explicit flag on motorway features; those carriageways and their links are one-way regardless.
                val oneway = rp.oneway == true || rp.cls == "motorway" || rp.cls == "motorway_link"
                for (i in 0 until pts.size - 1) {
                    val ax = (pts[i].longitude() - p.lon) * k; val ay = (pts[i].latitude() - p.lat) * k2
                    val bx = (pts[i + 1].longitude() - p.lon) * k; val by = (pts[i + 1].latitude() - p.lat) * k2
                    if ((ax > bd && bx > bd) || (ax < -bd && bx < -bd) || (ay > bd && by > bd) || (ay < -bd && by < -bd)) continue
                    val dx = bx - ax; val dy = by - ay
                    val l2 = dx * dx + dy * dy
                    if (l2 < 0.01) continue
                    val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                    val d = Math.hypot(ax + dx * t, ay + dy * t)
                    if (d >= bd) continue
                    // only roads that run the way you are heading (a two-way road either way along its line), so a parallel street
                    // or a crossing road is not chosen
                    val segB = (Math.toDegrees(Math.atan2(dx, dy)) + 360.0) % 360.0
                    var diff = Math.abs(segB - heading) % 360.0
                    if (diff > 180.0) diff = 360.0 - diff
                    if (diff > 35.0 && diff < 145.0) continue
                    // a one-way line drawn against you is the other carriageway (or a one-way street you shouldn't be on)
                    if (oneway && diff >= 145.0) { if (d < 24.0) againstNear = true; continue }
                    bd = d
                    best = LL(p.lat + (ay + dy * t) / k2, p.lon + (ax + dx * t) / k)
                }
            }
            if (bd > 24.0) {
                if (best == null) return if (againstNear) p else null
                if (!againstNear) return null
            }
            best
        } catch (e: Exception) { null }
    }

    /**
     * A tap on the map at screen point [sp] (also used for taps on the Android Auto screen): skips the route fly-through, or picks an
     * alternative route by its card or line. True when it did something. Worked out from where the cards and lines are on screen,
     * so it never has to wait for the map.
     */
    // ---- "See all locations" ----
    /** One branch on the map: where, its drive time (or distance), its logo if there is one, and whether it's the one picked. */
    class ChainPin(val pos: LL, val label: String, val logo: Bitmap?, val selected: Boolean,
        /** A place in a list, with its number inside a pin whose point is on the place (rather than a branch's logo with its time under it). */
        val numbered: Boolean = false)
    private var chainPins: List<ChainPin> = emptyList()
    private var chainYou: LL? = null
    var onChainTap: ((Int) -> Unit)? = null

    /** A queue's delay label: where it starts, the minutes it adds, heavy (red) or slow (amber), and dimmed for another route. */
    class JamPin(val pos: LL, val mins: Int, val heavy: Boolean, val dim: Boolean)
    private var jamPins: List<JamPin> = emptyList()

    /** Shows the delay labels on the queues (empty: none). */
    fun showJams(pins: List<JamPin>) { jamPins = pins; pushJams() }

    private fun pushJams() {
        val st = style ?: return
        val s = srcM("dl-jam") ?: return
        if (jamPins.isEmpty()) { s.featureCollection(empty()); return }
        val fs = ArrayList<Feature>()
        for (p in jamPins) {
            val id = "dl-jam-${p.mins}-" + (if (p.heavy) "h" else "s") + (if (p.dim) "d" else "")
            try { if (!st.hasStyleImage(id)) addImg(st, id, jamBitmap(p)) } catch (e: Throwable) { }
            val f = Feature.fromGeometry(Point.fromLngLat(p.pos.lon, p.pos.lat))
            f.addStringProperty("img", id); f.addNumberProperty("z", if (p.dim) 0 else 1)
            fs += f
        }
        s.featureCollection(FeatureCollection.fromFeatures(fs))
    }

    /** A rounded pill with a white edge, "+N min" in white, red for heavy traffic and amber for slow (dimmer for another route). */
    private fun jamBitmap(p: JamPin): Bitmap {
        val dm = mapView.resources.displayMetrics
        val d = dm.density
        val label = L.t("+{0} min", p.mins)
        val text = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 15f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD; color = android.graphics.Color.WHITE
        }
        val w = text.measureText(label) + 22f * d
        val h = 27f * d
        val b = Bitmap.createBitmap((w + 6 * d).toInt(), (h + 7 * d).toInt(), Bitmap.Config.ARGB_8888)
        b.density = dm.densityDpi
        val cv = android.graphics.Canvas(b)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val box = android.graphics.RectF(3 * d, 2 * d, 3 * d + w, 2 * d + h)
        val rad = h / 2
        paint.color = android.graphics.Color.argb(if (p.dim) 60 else 110, 0, 0, 0)
        cv.drawRoundRect(android.graphics.RectF(box.left, box.top + 2 * d, box.right, box.bottom + 2 * d), rad, rad, paint)
        paint.color = android.graphics.Color.WHITE
        cv.drawRoundRect(box, rad, rad, paint)
        val fill = if (p.heavy) (if (p.dim) "#B0484B" else "#E5484D") else (if (p.dim) "#9A6A1C" else "#E08A00")
        paint.color = android.graphics.Color.parseColor(fill)
        val inset = 2f * d
        cv.drawRoundRect(android.graphics.RectF(box.left + inset, box.top + inset, box.right - inset, box.bottom - inset), rad - inset, rad - inset, paint)
        if (p.dim) text.alpha = 215
        val fm = text.fontMetrics
        cv.drawText(label, box.centerX() - text.measureText(label) / 2, box.centerY() - (fm.ascent + fm.descent) / 2, text)
        return b
    }

    private var tapAt: LL? = null

    /** Shows the red pin where you tapped ([p]), or takes it away (null). */
    fun setTapPin(p: LL?) { if (p == tapAt) return; tapAt = p; pushTap() }

    // ---- a searched place's building, lit up while its card is open ----
    // On Mapbox's own map (Plus) it's the map's "selected" building colour; on the free map, the building's outline drawn over it
    // in blue (lighter at night), and raised in blue when 3D buildings are on
    private var hlFor: LL? = null
    private var hlStd: com.mapbox.maps.interactions.standard.generated.StandardBuildingsFeature? = null
    private var hlFeature: Feature? = null
    private var hlStyled = false
    private var hlToken = 0

    fun highlightPlace(p: LL?) {
        if (p != null && hlFor != null && Geo.dist(hlFor!!, p) < 5.0 && (hlStd != null || hlFeature != null)) return
        val t = ++hlToken
        // the last one back to normal
        hlStd?.let { f -> try { mbMap.setFeatureState(f, com.mapbox.maps.interactions.standard.generated.StandardBuildingsState { select(false) }) } catch (e: Throwable) { } }
        hlStd = null; hlFeature = null; hlFor = p; pushHl()
        if (p == null || satellite) return
        // (after the map has finished moving there, so the building is drawn; once more a little later if it wasn't yet)
        main0.postDelayed({ if (t == hlToken) findHl(p, t, retry = true) }, 1_900L)
    }

    private fun findHl(p: LL, t: Int, retry: Boolean) {
        if (!canQuery()) return
        try {
            val sc = pxFor(Point.fromLngLat(p.lon, p.lat))
            if (sc.x < 0 || sc.y < 0 || sc.x > mapView.width || sc.y > mapView.height) return
            val r = 10.0 * mapView.resources.displayMetrics.density
            if (slotsOn) {
                val box = RenderedQueryGeometry(ScreenBox(ScreenCoordinate(sc.x - r, sc.y - r), ScreenCoordinate(sc.x + r, sc.y + r)))
                mbMap.queryRenderedFeatures(com.mapbox.maps.interactions.standard.generated.StandardBuildings(), box) { list ->
                    main0.post {
                        if (t != hlToken) return@post
                        val f = list.minByOrNull { distTo(it.geometry, p) }
                        if (f == null) { if (retry) main0.postDelayed({ if (t == hlToken) findHl(p, t, false) }, 1_500L); return@post }
                        hlStd = f
                        try { mbMap.setFeatureState(f, com.mapbox.maps.interactions.standard.generated.StandardBuildingsState { select(true) }) } catch (e: Throwable) { }
                    }
                }
                return
            }
            val st = style ?: return
            val layers = try { st.styleLayers.map { it.id }.filter { it.contains("building") && !it.startsWith("dl-hl") } } catch (e: Throwable) { emptyList() }
            if (layers.isEmpty()) return
            query(RectF((sc.x - r).toFloat(), (sc.y - r).toFloat(), (sc.x + r).toFloat(), (sc.y + r).toFloat()), layers, 2_500L) { list ->
                if (t != hlToken) return@query
                val f = list?.filter { it.geometry() is Polygon || it.geometry() is com.mapbox.geojson.MultiPolygon }?.minByOrNull { distTo(it.geometry(), p) }
                if (f == null) { if (retry) main0.postDelayed({ if (t == hlToken) findHl(p, t, false) }, 1_500L); return@query }
                hlFeature = f; pushHl()
            }
        } catch (e: Throwable) { }
    }

    /** 0 for a point inside the shape, otherwise roughly how far it is from the shape's corners (degrees, only for comparing). */
    private fun distTo(g: com.mapbox.geojson.Geometry?, p: LL): Double {
        val rings: List<List<Point>> = when (g) {
            is Polygon -> g.coordinates().take(1)
            is com.mapbox.geojson.MultiPolygon -> g.coordinates().mapNotNull { it.firstOrNull() }
            else -> return Double.MAX_VALUE
        }
        var best = Double.MAX_VALUE
        for (ring in rings) {
            var inside = false
            var j = ring.size - 1
            for (i in ring.indices) {
                val a = ring[i]; val b = ring[j]
                if ((a.latitude() > p.lat) != (b.latitude() > p.lat) &&
                    p.lon < (b.longitude() - a.longitude()) * (p.lat - a.latitude()) / (b.latitude() - a.latitude()) + a.longitude()) inside = !inside
                j = i
                best = minOf(best, Math.hypot(a.longitude() - p.lon, a.latitude() - p.lat))
            }
            if (inside) return 0.0
        }
        return best
    }

    private fun pushHl() {
        val st = style ?: return
        try {
            if (!hlStyled || !st.styleSourceExists("dl-hl")) {
                if (!st.styleSourceExists("dl-hl")) addS(st, GeoJsonSource.Builder("dl-hl").featureCollection(empty()).build())
                // (under the labels, so street and place names stay readable on top of it)
                val below = try { st.styleLayers.firstOrNull { it.type == "symbol" && !it.id.startsWith("dl-") }?.id } catch (e: Throwable) { null }
                val dark = nightStyle
                val fill = if (dark) "#85B7EB" else "#378ADD"; val edge = if (dark) "#85B7EB" else "#185FA5"
                if (!st.styleLayerExists("dl-hl-fill")) addL(st, FillLayer("dl-hl-fill", "dl-hl").fillColor(fill).fillOpacity(0.35), below)
                if (!st.styleLayerExists("dl-hl-3d")) addL(st, FillExtrusionLayer("dl-hl-3d", "dl-hl").fillExtrusionColor(fill).fillExtrusionOpacity(0.95)
                    .fillExtrusionHeight(Expression.fromRaw("[\"+\",[\"to-number\",[\"coalesce\",[\"get\",\"render_height\"],[\"get\",\"height\"]],8],0.6]"))
                    .fillExtrusionBase(Expression.fromRaw("[\"to-number\",[\"coalesce\",[\"get\",\"render_min_height\"],[\"get\",\"min_height\"]],0]")), below)
                if (!st.styleLayerExists("dl-hl-line")) addL(st, LineLayer("dl-hl-line", "dl-hl").lineColor(edge).lineWidth(2.5), below)
                hlStyled = true
            }
            // (day or night colours, as the map is now)
            val dark = nightStyle
            st.setStyleLayerProperty("dl-hl-fill", "fill-color", Value.valueOf(if (dark) "#85B7EB" else "#378ADD"))
            st.setStyleLayerProperty("dl-hl-3d", "fill-extrusion-color", Value.valueOf(if (dark) "#85B7EB" else "#378ADD"))
            st.setStyleLayerProperty("dl-hl-line", "line-color", Value.valueOf(if (dark) "#85B7EB" else "#185FA5"))
            // (raised only when the map's buildings are 3D, so it sits on the building as drawn)
            st.setStyleLayerProperty("dl-hl-3d", "visibility", Value.valueOf(if (buildings3d) "visible" else "none"))
            val f = hlFeature
            srcM("dl-hl")?.featureCollection(if (f == null) empty() else FeatureCollection.fromFeatures(listOf(f)))
        } catch (e: Throwable) { }
    }

    private fun pushTap() {
        val s = srcM("dl-tap") ?: return
        val p = tapAt
        s.featureCollection(if (p == null) empty() else FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)))))
    }

    fun showChain(pins: List<ChainPin>, you: LL?) { chainPins = pins; chainYou = you; pushChain() }

    fun clearChain() { chainPins = emptyList(); chainYou = null; pushChain() }

    /** The label of the [i]th pin shown (the round buttons' places use their number). */
    fun chainLabel(i: Int): String? = chainPins.getOrNull(i)?.label

    private var backFrom: LL? = null
    private var backTo: LL? = null

    /** The dotted line from you back to the GPX track you've left (nulls: none, #885). It gives way to the one of "all locations". */
    /** The route line paler while directions wait at a stop (#877). */
    fun faintRoute(on: Boolean) {
        if (routeFaint == on) return
        routeFaint = on
        for (id in listOf("dl-route-line", "dl-route-casing")) try { (layer(id) as? LineLayer)?.lineOpacity(if (on) FAINT else 1.0) } catch (e: Throwable) { }
    }
    private var routeFaint = false
    private val FAINT = 0.45

    fun wayBack(from: LL?, to: LL?) { backFrom = from; backTo = to; if (chainPins.isEmpty()) pushChain() }

    private fun dots(from: LL?, to: LL?): FeatureCollection = if (from == null || to == null) empty() else
        FeatureCollection.fromFeature(Feature.fromGeometry(com.mapbox.geojson.LineString.fromLngLats(listOf(Point.fromLngLat(from.lon, from.lat), Point.fromLngLat(to.lon, to.lat)))))

    private fun pushChain() {
        val st = style ?: return
        val s = srcM("dl-chain") ?: return
        val line = srcM("dl-chain-line")
        if (chainPins.isEmpty()) { s.featureCollection(empty()); line?.featureCollection(dots(backFrom, backTo)); return }
        val fs = ArrayList<Feature>()
        chainPins.forEachIndexed { i, p ->
            val id = "dl-chain-$i-" + (if (p.selected) "s" else "n") + "-" + (p.label.hashCode() and 0xffff) + (if (p.numbered) "N" else if (p.logo != null) "L" else "")
            try { if (!st.hasStyleImage(id)) addImg(st, id, chainPinBitmap(p)) } catch (e: Throwable) { }
            val f = Feature.fromGeometry(Point.fromLngLat(p.pos.lon, p.pos.lat))
            f.addStringProperty("img", id); f.addNumberProperty("i", i); f.addNumberProperty("z", if (p.selected) 1 else 0)
            fs += f
        }
        s.featureCollection(FeatureCollection.fromFeatures(fs))
        val sel = chainPins.firstOrNull { it.selected }
        val you = chainYou
        line?.featureCollection(if (sel != null && you != null)
            FeatureCollection.fromFeature(Feature.fromGeometry(com.mapbox.geojson.LineString.fromLngLats(listOf(Point.fromLngLat(you.lon, you.lat), Point.fromLngLat(sel.pos.lon, sel.pos.lat)))))
        else empty())
    }

    /** A branch's pin: its logo in a white circle (a blue ring and a blue time tag when picked), the drive time underneath. */
    private fun chainPinBitmap(p: ChainPin): Bitmap {
        if (p.numbered) return ListPin.draw(p.label, p.selected, mapView.resources.displayMetrics)
        val dm = mapView.resources.displayMetrics
        val d = dm.density
        val r = (if (p.selected) 29f else 20f) * d
        val text = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD; color = android.graphics.Color.WHITE
        }
        val tw = text.measureText(p.label)
        val tagH = 24f * d
        val w = maxOf(2 * r + 12 * d, tw + 24 * d)
        val h = 2 * r + 8 * d + tagH + 6 * d
        val b = Bitmap.createBitmap(w.toInt() + 2, (h * 2).toInt(), Bitmap.Config.ARGB_8888)
        b.density = dm.densityDpi
        val cv = android.graphics.Canvas(b)
        val cx = b.width / 2f
        // (the circle sits in the middle of the picture, so the pin's middle is the place itself; the label hangs below)
        val cy = b.height / 2f
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = android.graphics.Color.argb(110, 0, 0, 0)
        cv.drawCircle(cx, cy + 2 * d, r + 1.5f * d, paint)
        paint.color = if (p.selected) android.graphics.Color.parseColor("#4C8DFF") else android.graphics.Color.WHITE
        cv.drawCircle(cx, cy, r, paint)
        paint.color = android.graphics.Color.WHITE
        cv.drawCircle(cx, cy, r - (if (p.selected) 4f * d else 0f), paint)
        val inner = r - (if (p.selected) 4f * d else 0f)
        val logo = p.logo
        if (logo != null) {
            val s = inner * 1.25f
            val save = cv.save()
            val clip = android.graphics.Path().apply { addCircle(cx, cy, inner - 2 * d, android.graphics.Path.Direction.CW) }
            cv.clipPath(clip)
            cv.drawBitmap(logo, null, android.graphics.RectF(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            cv.restoreToCount(save)
        } else {
            // no logo: a red pin dot, like the usual search pin
            paint.color = android.graphics.Color.parseColor("#EA4335")
            cv.drawCircle(cx, cy, inner * 0.42f, paint)
        }
        // the label under the circle
        val ty = cy + r + 6 * d
        if (p.selected) {
            paint.color = android.graphics.Color.parseColor("#4C8DFF")
            cv.drawRoundRect(android.graphics.RectF(cx - tw / 2 - 10 * d, ty, cx + tw / 2 + 10 * d, ty + tagH), 12 * d, 12 * d, paint)
            cv.drawText(p.label, cx - tw / 2, ty + tagH / 2 + text.textSize * 0.35f, text)
        } else {
            val outline = android.graphics.Paint(text).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 4f * d; color = android.graphics.Color.argb(230, 10, 14, 22) }
            cv.drawText(p.label, cx - tw / 2, ty + tagH / 2 + text.textSize * 0.35f, outline)
            cv.drawText(p.label, cx - tw / 2, ty + tagH / 2 + text.textSize * 0.35f, text)
        }
        return b
    }

    /** All the branches fitted into the part of the map beside the list (on the driver's side: left, or right when [mirrored]). */
    /** One place, close in (street level), in the middle of the part of the screen left clear: the edges as parts of the screen covered. */
    fun centreIn(pos: LL, left: Double, top: Double, right: Double, bottom: Double) {
        val dLat = 0.0002; val dLon = dLat / Math.max(0.2, Math.cos(Math.toRadians(pos.lat)))
        fitFrac(listOf(LL(pos.lat - dLat, pos.lon - dLon), LL(pos.lat + dLat, pos.lon + dLon)), left + 0.02, top + 0.02, right + 0.02, bottom + 0.02)
    }

    fun fitChain(points: List<LL>, mirrored: Boolean) {
        val side = if (mapView.width > mapView.height) 0.40 else 0.06
        // (upright: the list is along the bottom and the turn card across the top, so the places go in the space between)
        val wide = mapView.width > mapView.height
        fitFrac(points, if (mirrored) 0.06 else side, if (wide) 0.12 else 0.2, if (mirrored) side else 0.06, if (wide) 0.10 else 0.52)
    }

    /** A tap near a branch's pin (within about 30 dp). */
    private fun chainAt(sp: android.graphics.PointF): Int? {
        if (chainPins.isEmpty()) return null
        val px = pixels(chainPins.map { it.pos })
        if (px.size != chainPins.size) return null
        val r = 30.0 * mapView.resources.displayMetrics.density
        var best: Int? = null; var bd = r
        val d = mapView.resources.displayMetrics.density
        // (a numbered pin stands on its place: the finger goes for its head)
        px.forEachIndexed { i, p -> val dd = Math.hypot(p.x - sp.x, p.y - (if (chainPins[i].numbered) ListPin.head(chainPins[i].selected) * d else 0f) - sp.y); if (dd < bd) { bd = dd; best = i } }
        return best
    }

    fun tapAt(sp: android.graphics.PointF): Boolean {
        chainAt(sp)?.let { i -> onChainTap?.invoke(i); return true }
        // a tap during the route fly-through skips straight to the overview
        flyDone?.let { d -> flyDone = null; flyToken++; try { camCancel() } catch (e: Throwable) { }; d(); return true }
        // a number-plate camera: say what it is
        alprAt(sp)?.let { a -> onAlprTap?.invoke(a.second); return true }
        // one of your favourites: its place card, with Go
        if (onFavTap != null) favAt(sp)?.let { i -> onFavTap?.invoke(i); return true }
        // one of your own cameras or speed-check zones: its card
        if (onMineTap != null && mine.isNotEmpty()) mineAt(sp)?.let { i -> onMineTap?.invoke(i); return true }
        // a report: yours, another driver's or the official traffic service's
        if (onReportTap != null) reportBadgeAt(sp)?.let { p -> if (onReportTap?.invoke(p) == true) return true }
        // roadworks or a closure: what it is and when it ends
        if (onSignTap != null) signAt(sp)?.let { (p, k) -> if (onSignTap?.invoke(p, k == 2) == true) return true }
        if (liveLines.isEmpty()) return false
        return try {
            val dp = mapView.resources.displayMetrics.density
            // the cards first (standing on their point), with a little room round them: easy to hit while driving
            val cards = shownCards
            val cpx = pixels(cards.map { it.second })
            val hw = AltCard.W / 2f * cardPx + 10 * dp; val hh = AltCard.H * cardPx + 10 * dp
            if (cpx.size == cards.size) for (k in cards.indices) {
                val p = cpx[k]
                if (sp.x >= p.x - hw && sp.x <= p.x + hw && sp.y >= p.y - hh && sp.y <= p.y + 12 * dp) { onAltTap?.invoke(cards[k].first); return true }
            }
            // then the lines: the nearest one within about 30 dp of the tap
            val r = 30.0 * dp
            var best = -1; var bd = r
            liveLines.forEachIndexed { i, line ->
                if (line.size < 2) return@forEachIndexed
                val step = maxOf(1, line.size / 300)
                val sample = ArrayList<LL>()
                var j = 0
                while (j < line.size) { sample += line[j]; j += step }
                if (sample.last() !== line.last()) sample += line.last()
                val px = pixels(sample)
                for (n in 0 until px.size - 1) {
                    val ax = px[n].x - sp.x; val ay = px[n].y - sp.y
                    val bx = px[n + 1].x - sp.x; val by = px[n + 1].y - sp.y
                    val dx = bx - ax; val dy = by - ay
                    val l2 = dx * dx + dy * dy
                    val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                    val d = Math.hypot(ax + dx * t, ay + dy * t)
                    if (d < bd) { bd = d; best = i }
                }
            }
            if (best >= 0) { onAltTap?.invoke(best); true } else false
        } catch (e: Exception) { false }
    }

    /** Current camera, as (lat, lon, bearing, tilt, zoom, topPadFraction, leftPadFraction). */
    // ---- the second map (MapLibre, while it is tried in place of this one) ----
    /**
     * A second map shown in this one's place: it is told everything this one is (camera, arrow, route, destination, lane sign). This
     * map keeps working out the camera underneath, without drawing (see [hideDrawing]).
     */
    var mirror: NavMirror? = null
        set(v) {
            // (a second map that had the camera is going: this map takes the camera back where it was left, so the next map, or this
            // one, carries on from there rather than from where it was when the second map opened)
            if (field?.ownsCamera == true && v !== field) {
                val c = camLast
                if (c != null) try { mbMap.setCamera(c.toCameraOptions()) } catch (e: Throwable) { }
                camLast = null
            }
            field = v; mirrorCamLast[0] = Double.NaN
            main0.removeCallbacks(mirrorTick)
            if (v != null) { main0.post { replayMirror() }; main0.postDelayed(mirrorTick, 4000L) }
        }
    private val mirrorCamLast = DoubleArray(9) { Double.NaN }
    private var mirrorEcho = false
    private var mirrorDone: List<LL> = emptyList()
    /**
     * The scale the second map is drawn at (0: the screen's own). On the car screen it is drawn at this map's own larger scale, so its
     * text and lines are as large as Mapbox's there, instead of small over a wider area.
     */
    var mirrorRatio: Float = 0f
        set(v) { field = v; mirrorShiftNow = shiftFor(v) }
    private fun mirrorRatioNow(): Float = if (mirrorRatio > 0f) mirrorRatio else try { ctx.resources.displayMetrics.density } catch (e: Throwable) { 1f }
    private fun shiftFor(r: Float): Double = try { Math.log(pixelRatioUsed.toDouble() / (if (r > 0f) r else ctx.resources.displayMetrics.density).toDouble()) / Math.log(2.0) } catch (e: Throwable) { 0.0 }
    private var mirrorShiftNow = Double.NaN
    /** This map is drawn at a lower resolution than the screen's, so it shows more at the same zoom: the second map is zoomed out to match. */
    private val mirrorZoomShift: Double
        get() { if (mirrorShiftNow.isNaN()) mirrorShiftNow = shiftFor(mirrorRatio); return mirrorShiftNow }

    /** Sends this map's camera to the second map: always while this map has the camera; only when [first] once the second map has it (when it opens). */
    private fun mirrorCam(first: Boolean = false) {
        val m = mirror ?: return
        if (mirrorEcho) return
        if (m.ownsCamera && !first) return
        try {
            val cs = mbMap.cameraState; val c = cs.center; val pd = cs.padding
            val z = cs.zoom + mirrorZoomShift
            val v = mirrorCamLast
            if (v[0] == c.latitude() && v[1] == c.longitude() && v[2] == z && v[3] == cs.bearing && v[4] == cs.pitch &&
                v[5] == pd.left && v[6] == pd.top && v[7] == pd.right && v[8] == pd.bottom) return
            v[0] = c.latitude(); v[1] = c.longitude(); v[2] = z; v[3] = cs.bearing; v[4] = cs.pitch; v[5] = pd.left; v[6] = pd.top; v[7] = pd.right; v[8] = pd.bottom
            m.camera(v[0], v[1], z, cs.bearing, cs.pitch, pd.left, pd.top, pd.right, pd.bottom)
        } catch (e: Throwable) { }
    }

    /** The second map was moved by hand: this one goes to the same place (without sending it back), so the next move starts from there. */
    fun cameraFromMirror(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double) {
        // (once the second map has the camera there is nothing to copy back: only the tilt is noted, for the next move)
        if (camMap != null) { tiltNow = tilt; return }
        mirrorEcho = true
        try {
            mbMap.setCamera(CameraOptions.Builder().center(Point.fromLngLat(lon, lat)).zoom(zoom - mirrorZoomShift).bearing(bearing).pitch(tilt).build())
            tiltNow = tilt
            // (remembered as already sent, for the camera event that may still come)
            val cs = mbMap.cameraState; val c = cs.center; val pd = cs.padding; val v = mirrorCamLast
            v[0] = c.latitude(); v[1] = c.longitude(); v[2] = cs.zoom + mirrorZoomShift; v[3] = cs.bearing; v[4] = cs.pitch; v[5] = pd.left; v[6] = pd.top; v[7] = pd.right; v[8] = pd.bottom
        } catch (e: Throwable) { } finally { mirrorEcho = false }
    }

    private fun mirrorLook() {
        val m = mirror ?: return
        try {
            val day = !nightStyle; val im = theme == "immersive"; val own = customRouteCol()
            val route0 = own ?: if (richRoute) (if (day) "#2F6BF6" else "#2E8BFF")
                else if (day) (if (ownLookMap() && hzFamily()) "#1E6FE0" else "#2A7BE4") else if (im) "#2FC4F5" else "#4CC9FF"
            val case0 = (if (own != null && !satellite && own == MapThemes.route(colours, !day)) MapThemes.routeEdge(colours, !day) else null)
                ?: if (richRoute && own == null) routeCaseRich(day)
                else if (day) ROUTE_EDGE_DAY else if (im) "#D4F4FF" else "#eaf2ff"
            // (Route line at night: toned down, for eyes used to the dark)
            val (route, case) = if (day) route0 to case0 else RouteNight.colours(prefs.s(PreferenceKeys.ROUTE_NIGHT, "bright"), route0, case0)
            val arrow = flatArrow ?: flatArrowBitmap(im).also { flatArrow = it }
            // (this map draws at a lower resolution: the second one's lines are made thinner by the same amount, to look the same. By the
            // second map's own scale: on the car screen that is this map's, and going by the screen's made the line 1.3 times too wide there)
            val rk = pixelRatioUsed / mirrorRatioNow().toDouble(); val edge = routeEdgeK()
            val look = RouteLook(RouteWidth.ZOOMS.map { it.toDouble() }.map { z ->
                    // (in a drawn lane: as wide as the lane close in, worked out as the green over it is, so no blue shows beside it)
                    z to if (laneFit) (z - mirrorZoomShift).let { GreenLane.inLane(it, greenLat, greenRoute(it)) } / edge * rk
                        else RouteWidth.width(z, ROUTE_K * rk, edge, customRouteK.toDouble()) },
                lineK = if (im) 1.0 else 0.85, casingK = if (im) 1.5 else 1.25, casingOpacity = if (day) 1.0 else if (im) 0.95 else 0.92,
                glowK = if (im) 1.45 else 1.3, glowOpacity = if (im) 0.62 else 0.4, glow = !lite && ribbonOn,
                chevron = mirrorChev?.takeIf { mirrorChevDark == MapThemes.pale(route) } ?: chevronBitmap(MapThemes.pale(route)).also { mirrorChev = it; mirrorChevDark = MapThemes.pale(route) }, chevrons = chevOn,
                doneCasing = if (im) "#B4B9CE" else "#C3C8D8", doneLine = if (im) "#7E849F" else "#8C92AC",
                // (a pale middle by day, a dark one at night, in the route's own colour)
                hollow = MapRouteGeometry.mix(route, if (day) "#FFFFFF" else "#04101C", if (day) 0.72 else 0.75))
            m.look(arrow, (if (im) 0.25 else 0.625) * arrowScale, route, case, look)
            mirrorAlts()
        } catch (e: Throwable) { }
    }

    private var mirrorFlat: Boolean? = null
    private var mirrorChev: Bitmap? = null
    private var mirrorChevDark = false
    /** Tells the second map whether its flat arrow shows (only when that changes). */
    private fun mirrorArrow(flat: Boolean) { if (mirrorFlat != flat) { mirrorFlat = flat; mirror?.arrowShown(flat) } }

    /**
     * A tap on the second map, where this one would have had it: the route cards and lines, your favourites, cameras and reports, the
     * fly-over. True when it was one of those.
     */
    fun tapFromMirror(p: LL): Boolean {
        main0.postDelayed({ tapClears() }, 150L)
        return try {
            val s = pxFor(Point.fromLngLat(p.lon, p.lat))
            tapAt(android.graphics.PointF(s.x.toFloat(), s.y.toFloat()))
        } catch (e: Throwable) { false }
    }
    /** Whether a tap on a shop or place opens its card (Settings). */
    val placeTapsOn: Boolean get() = tapSelectOn

    /** The names of the roads the route follows: left off the second map's road labels (they sat on top of the route line). */
    private var routeNamesNow: Set<String> = emptySet()
    fun setRouteNames(names: Set<String>) { if (names == routeNamesNow) return; routeNamesNow = names; mirror?.routeNames(names) }

    private fun replayMirror() {
        try { mirror?.routeNames(routeNamesNow) } catch (e: Throwable) { }
        val m = mirror ?: return
        try {
            mirrorLook()
            m.flags(if (flagsOn) dest else null, if (flagsOn && dest != null) stopPts.take(10) else emptyList())
            mirrorFlat?.let { m.arrowShown(it) }
            m.radar(radarUrl)
            // (with the stretch moved into your lane: a map shown again, or changing between day and night, drew it back on the road's middle)
            m.route(drawn(main).first, alts); mirTrafficSent?.let { m.routeTraffic(it) }; m.routeUnknown(mirUnknownSent); m.done(mirrorDone); m.track(trackPts, trackFaint); m.dest(dest)
            m.laneSign(signAt, signBmp); m.me(me, meHeading)
            mirrorCamLast[0] = Double.NaN; mirrorCam(first = true)
            for ((id, b) in mirImgs) m.image(id, b)
            for ((id, fc) in mirFc) m.data(id, fc.toJson())
            mirLayersSent = null; mirrorOverlays()
            m.weather(if (noEffects) null else weatherCode)
            for (kind in mirFurn.keys.toList()) pushFurn(m, kind)
            mirrorCar()
        } catch (e: Throwable) { }
    }

    // ---- the map's other layers on the second map (cameras, hazards, crossings, give-ways, bumps, tunnels, your places...) ----
    /**
     * Sources the second map doesn't take from here: its own driving layers draw the route, arrow, destination, flags and track; the trees,
     * lamp posts and 3D models are this map's own (the second map has its own trees); the rest have nothing to show there.
     */
    /** Copied layers whose values animate, sent on their own rather than by copying all the layers again. */
    private val mirrorAnimated = setOf("dl-flow-line", "dl-lanes-on")
    private val mirrorSkip = setOf("dl-me", "dl-me-glow", "dl-me-ma", "dl-me-mb", "dl-route", "dl-done", "dl-dest", "dl-flags", "dl-track", "dl-lanesign",
        "dl-alts", "dl-trees", "dl-lmshapes", "dl-lamps", "dl-signals-m", "dl-cams-m", "dl-beacon3d", "dl-clip", "dl-radar", "dl-ttsat", "dl-hills")
    private val mirImgs = LinkedHashMap<String, Bitmap>()
    private val mirFc = HashMap<String, FeatureCollection>()
    private var mirLayersSent: String? = null
    /** A source's data, as given to this map: kept (for a second map shown later) and passed on. */
    private fun mirrorData(id: String, fc0: FeatureCollection) {
        FURN_KIND[id]?.let { kind -> mirrorFurn(kind, fc0) }
        if (id in mirrorSkip) return
        // (the lamps' pools of light only under the lamps the second map keeps)
        if (id == "dl-parked") mirParked = fc0
        val fc = if (id == "dl-parked" && mirParkHidden) FeatureCollection.fromFeatures(emptyList<Feature>())
            else if (id == "dl-lamp-pools" && !fc0.features().isNullOrEmpty()) mirFurn["lamp"]?.let { l ->
            FeatureCollection.fromFeatures((0 until l.size / 3).map { i ->
                val h = Furniture.offset(LL(l[i * 3], l[i * 3 + 1]), l[i * 3 + 2], 2.5); Feature.fromGeometry(Point.fromLngLat(h.lon, h.lat)) })
        } ?: fc0 else fc0
        mirFc[id] = fc
        val m = mirror ?: return
        try { m.data(id, fc.toJson()) } catch (e: Throwable) { }
    }
    /**
     * Where you parked is left off the second map while you're standing there: it would sit on top of your arrow (that map draws your
     * 3D arrow or car under its other layers). Checked as you move, sent again only when it changes.
     */
    private var mirParked: FeatureCollection? = null
    private var mirParkHidden = false
    private fun mirrorParkedNear() {
        val p = parkedAt; val m = me
        val near = p != null && m != null && Geo.dist(p, m) < 40.0
        if (near == mirParkHidden) return
        mirParkHidden = near
        mirParked?.let { mirrorData("dl-parked", it) }
    }
    /** The sources of the 3D street models, and what the second map calls them (it draws them in its own 3D layer). */
    private val FURN_KIND = mapOf("dl-lamps" to "lamp", "dl-signals-m" to "signal", "dl-signals-near" to "signal-near",
        "dl-cams-m" to "camera", "dl-avg-cams" to "camera-avg")
    private val mirFurn = HashMap<String, DoubleArray>()
    /** A kind's extra size factor: the traffic lights and cameras follow the size set in Settings (and are larger on the car screen). */
    private fun furnK(kind: String) = if (kind == "lamp" || kind == "beacon") 1.0 else if (kind.startsWith("camera")) lightScale * carBoost else lightK
    /** Whether a kind of street model is switched on (Settings > 3D street furniture). */
    private fun furnShown(kind: String) = when (kind) {
        "lamp" -> lampsOn
        "beacon" -> true   // (its own switch: see [mirrorBeacons])
        else -> furnitureOn && MapStylePolicy.supportsFullDetailFeatures(mapDetail)
    }
    /** One kind passed on as it should show now: none while it's switched off (they stayed on the map before, whatever the switch said). */
    private fun pushFurn(m: NavMirror, kind: String) {
        val pts = mirFurn[kind] ?: return
        try { m.furniture(kind, if (furnShown(kind)) pts else DoubleArray(0), furnK(kind)) } catch (e: Throwable) { }
    }
    private fun pushAllFurn() { val m = mirror ?: return; for (kind in mirFurn.keys.toList()) pushFurn(m, kind) }
    /** The 3D street models' points (latitude, longitude, bearing), kept and passed on. */
    private fun mirrorFurn(kind: String, fc: FeatureCollection) {
        val feats = fc.features() ?: emptyList()
        val out = DoubleArray(feats.size * 3); var n = 0
        for (f in feats) {
            val pt = f.geometry() as? Point ?: continue
            val b = try { f.getProperty("r")?.asJsonArray?.get(2)?.asDouble ?: 0.0 } catch (e: Throwable) { 0.0 }
            out[n * 3] = pt.latitude(); out[n * 3 + 1] = pt.longitude(); out[n * 3 + 2] = b; n++
        }
        var pts = if (n * 3 == out.size) out else out.copyOf(n * 3)
        // (the lamp posts at least 40 m apart there: mapped ones often stand closer, and so many crowded the street)
        if (kind == "lamp" && n > 1) {
            val keep = ArrayList<Int>()
            for (i in 0 until n) if (keep.none { j -> Geo.dist(LL(pts[i * 3], pts[i * 3 + 1]), LL(pts[j * 3], pts[j * 3 + 1])) < 40.0 }) keep += i
            pts = DoubleArray(keep.size * 3).also { a -> for ((k, i) in keep.withIndex()) System.arraycopy(pts, i * 3, a, k * 3, 3) }
        }
        mirFurn[kind] = pts
        pushFurn(mirror ?: return, kind)
    }
    /** The 3D beacons for the second map: a pole on each kerb, as [beaconModels] (none while the 3D beacons are off). */
    private fun mirrorBeacons() {
        val spots = if (beacon3dOn) beaconSpots().take(60) else emptyList()
        val out = DoubleArray(spots.size * 6)
        for ((i, spot) in spots.withIndex()) {
            val (p, b) = spot
            for ((k, turn) in listOf(90.0, -90.0).withIndex()) {
                val at = Furniture.offset(p, b + turn, 5.0)
                out[i * 6 + k * 3] = at.lat; out[i * 6 + k * 3 + 1] = at.lon; out[i * 6 + k * 3 + 2] = 0.0
            }
        }
        mirFurn["beacon"] = out
        val m = mirror ?: return
        try { m.furniture("beacon", out, 1.0) } catch (e: Throwable) { }
    }
    /** The full 3D car or arrow for the second map (or none). */
    private fun mirrorCar() {
        val m = mirror ?: return
        try {
            if (!modelOn) { m.car(null, null, 0, false, 0.0, 0.0, 0.0); return }
            val car = carLike
            fun file(part: String) = if (carModel == "saloon" || carModel !in CAR_MODELS) "car_$part" else "car_${part}_$carModel"
            // (your own model goes as its file, keeping its own colours)
            if (singleFileModel) {
                val path = if (modelShape == "own") OwnModel.file(ctx)?.absolutePath else PlusModels.get(modelShape)?.uri
                if (path == null) m.car("own", "own", 0, false, 0.0, 0.0, 0.0) else m.car(path, "", -1, false, modelPxPerUnit(), if (modelGlow) 0.45 else 0.2, 0.2, ownTurn, modelPxPerCarUnit())
                return
            }
            val (a, b) = when (modelShape) { "car" -> file("body") to file("parts"); else -> { val dn = if (nightStyle) "night" else "day"; "arrow_fill_$dn" to "arrow_base_$dn" } }
            val col = try { android.graphics.Color.parseColor(modelColour) } catch (e: Exception) { -1 }
            val tint = !modelColour.equals(if (car) "#F4F5F7" else "#F2F2F6", true)
            // (only a little self-lit there, unlike on this map: lit by the light, its shape and bevels show; the disc under the arrow
            // keeps its own colour)
            m.car(a, b, col, tint, modelPxPerUnit(), if (modelGlow) 0.45 else 0.2, if (car) (if (modelGlow) 0.4 else 0.2) else 1.0, carPx = if (car) modelPxPerCarUnit() else 0.0)
        } catch (e: Throwable) { }
    }
    /** For a source made with its data: the data, also kept for the second map. */
    private fun keep(id: String, fc: FeatureCollection): FeatureCollection { mirrorData(id, fc); return fc }
    /** One of this map's sources, whose new data also goes to the second map. */
    private inner class Src(val id: String, val s: GeoJsonSource) {
        fun featureCollection(fc: FeatureCollection): Src { s.featureCollection(fc); mirrorData(id, fc); return this }
        fun feature(f: Feature): Src { s.feature(f); mirrorData(id, FeatureCollection.fromFeatures(listOf(f))); return this }
    }
    private fun srcM(id: String): Src? = src(id)?.let { Src(id, it) }

    /**
     * The layers the second map copies, as this map has them now (their style rules, bottom first; each marked "_low" when it is under the
     * route here), sent when they change: checked every few seconds while there is a second map (a setting may have changed one).
     */
    private fun mirrorOverlays() {
        val m = mirror ?: return
        val st = style ?: return
        try {
            val ids = st.styleLayers.map { it.id }
            val routeAt = ids.indexOfFirst { it.startsWith("dl-route") }
            // (each layer is written out once: this runs every few seconds while driving, on the main thread)
            val out = StringBuilder("["); val same = StringBuilder()
            // (the white turn arrow is painted on the road: over the route line, but under every sign and picture. It came after them here,
            // so a give way or stop sign at the junction was hidden under it)
            for (i in mirrorOrder(ids.map { it.startsWith("dl-turn") || it == "dl-zebra" }, st.styleLayers.map { it.type == "symbol" })) {
                val id = ids[i]
                if (!id.startsWith("dl-")) continue
                val v = st.getStyleLayerProperties(id).value ?: continue
                val j = org.json.JSONObject(v.toJson())
                if (j.optString("source") in mirrorSkip || !j.has("source")) continue
                if (j.optString("type") !in setOf("symbol", "line", "fill", "circle", "fill-extrusion")) continue
                // (signs and icons go over the route, as they did on the Mapbox map, where they sat in its top slot: give way, stop and
                // box junction signs showed under the route line here. Zebra crossings go over it too, but under the turn arrow, mronion212 #775)
                val sign = j.optString("type") == "symbol"
                j.put("_low", routeAt >= 0 && i < routeAt && !sign)
                val txt = j.toString()
                if (out.length > 1) out.append(',')
                out.append(txt)
                if (id in mirrorAnimated) {
                    for (p in listOf("line-gradient", "icon-opacity")) { j.remove(p); j.optJSONObject("paint")?.remove(p) }
                    same.append(j.toString())
                } else same.append(txt)
            }
            // (compared without the values that animate: the flowing light changes its layer on every frame and the lane arrows blink,
            // which made every copied layer be taken off and put back every 4 seconds while driving, a regular stutter on a head unit.
            // Those values go to the second map on their own, see flow() and pulse())
            val cmp = same.toString()
            if (cmp == mirLayersSent) return
            mirLayersSent = cmp
            m.overlays(out.append(']').toString(), (pixelRatioUsed / mirrorRatioNow()).toDouble(), mirrorZoomShift)
        } catch (e: Throwable) { }
    }
    private val mirrorTick = object : Runnable {
        override fun run() { if (destroyed || mirror == null) return; mirrorOverlays(); main0.postDelayed(this, 4000L) }
    }

    /**
     * While the second map shows in this one's place, this one stops drawing (it is hidden, and asked for very few frames) but keeps its
     * size, so the camera it works out (following you, the route overview) still fits the screen.
     */
    @Volatile private var drawingHidden = false
    fun hideDrawing(hidden: Boolean) {
        drawingHidden = hidden
        try { mapView.setMaximumFps(if (hidden) 2 else 60) } catch (e: Throwable) { }
    }

    fun cameraNow(): DoubleArray? {
        val c = try { camState() } catch (e: Throwable) { return null }
        val t = c.center
        val pd = c.padding
        val w = max(1, mapView.width).toDouble(); val h = max(1, mapView.height).toDouble()
        val i = viewInset
        if (i != null) {
            // back from padding within the visible part to the fractions the camera code works in
            val bot = pd.bottom
            val vw = max(1.0, w - i.left - i.right); val vh = max(1.0, h - i.top - bot)
            val l = pd.left - i.left; val r = pd.right - i.right
            return doubleArrayOf(t.latitude(), t.longitude(), c.bearing, c.pitch, c.zoom, (pd.top - i.top) / vh, (max(0.0, l) - max(0.0, r)) / vw)
        }
        return doubleArrayOf(t.latitude(), t.longitude(), c.bearing, c.pitch, c.zoom, pd.top / h, (pd.left - pd.right) / w)
    }

    /** A tall (portrait) screen: taller than it is wide. */
    fun isTall(): Boolean = try { mapView.height > mapView.width } catch (e: Throwable) { false }

    fun setTilt(tilt: Double) {
        tiltNow = tilt
        try { camEase(CameraOptions.Builder().pitch(tilt).build(), (500L)) } catch (e: Throwable) { }
    }

    /** The middle of the map on the screen. */
    fun middle(): LL? = try { camState().center.let { LL(it.latitude(), it.longitude()) } } catch (e: Throwable) { null }

    fun zoomNow(): Double = try { camState().zoom } catch (e: Throwable) { Double.NaN }

    /** The closest this map zooms in at [tilt], on the scale the app's own zooms are in. */
    fun zoomLimit(tilt: Double): Double = zoomCap(tilt) - mirrorZoomShift

    fun zoomBy(delta: Double) {
        try {
            val z = camState().zoom
            camEase(CameraOptions.Builder().zoom(z + delta).build(), (250L))
        } catch (e: Throwable) { }
    }

    fun resetNorth() {
        try { camEase(CameraOptions.Builder().bearing(0.0).build(), (400L)) } catch (e: Throwable) { }
    }

    /** Drags the map with the user's finger (the car screen's scroll gesture). Android Auto reports
     * finger displacement, while cameraForDrag expects the inverse camera displacement; negate it so
     * dragging right moves the map content right, and dragging down moves it down. */
    fun panBy(dx: Float, dy: Float) {
        try {
            val w = mapView.width / 2.0; val h = mapView.height / 2.0
            val m = camMap
            if (m != null) m.scrollBy(-dx, -dy) else mbMap.setCamera(mbMap.cameraForDrag(ScreenCoordinate(w, h), ScreenCoordinate(w - dx, h - dy)))
        } catch (e: Throwable) { }
    }

    /** Zooms by [dz] levels keeping the point under ([x], [y]) where it is (the car screen's pinch and double tap). */
    fun zoomAround(dz: Double, x: Float, y: Float) {
        try {
            val z = camState().zoom
            val b = CameraOptions.Builder().zoom((z + dz).coerceIn(1.0, 21.0))
            if (!x.isNaN() && !y.isNaN()) b.anchor(ScreenCoordinate(x.toDouble(), y.toDouble()))
            camSet(b.build())
        } catch (e: Throwable) { }
    }

    /** Smoothly zooms out (flat, north-up) so every point sits in the area above the route-preview panel. */
    /** [panel]: the bottom of the screen is covered by the route preview panel (false: only the turn card and trip card are in the way). */
    fun fit(points: List<LL>, panel: Boolean = true) =
        if (panel && previewSide > 0.0) (if (previewRight) fitFrac(points, 0.10, 0.12, previewSide + 0.05, 0.12) else fitFrac(points, previewSide + 0.05, 0.12, 0.10, 0.12))
        else if (panel && previewBottom > 0.0) fitFrac(points, 0.09, (previewTop + 0.05).coerceAtMost(0.4), 0.09, (previewBottom + 0.04).coerceAtMost(0.55))
        else fitFrac(points, 0.07, if (panel) 0.10 else 0.16, 0.07, if (panel) 0.60 else 0.20)

    /** Fits [points] into the map with these parts of it (fractions of its width and height) kept clear on each side. */
    fun fitFrac(points: List<LL>, plF: Double, ptF: Double, prF: Double, pbF: Double) {
        if (points.size < 2) return
        val d = mapView.resources.displayMetrics.density.toDouble()
        val w = mapView.width / d
        val h = mapView.height / d
        if (w < 50 || h < 50) return
        fun mx(lon: Double) = (lon + 180.0) / 360.0
        fun my(lat: Double): Double {
            val r = Math.toRadians(lat.coerceIn(-85.0, 85.0))
            return (1.0 - Math.log(Math.tan(r) + 1.0 / Math.cos(r)) / Math.PI) / 2.0
        }
        val xs = points.map { mx(it.lon) }; val ys = points.map { my(it.lat) }
        val x0 = xs.min(); val x1 = xs.max(); val y0 = ys.min(); val y1 = ys.max()
        // visible area (dp): the bottom half is covered by the preview panel
        val pl = w * plF; val pr = w * prF; val pt = h * ptF; val pb = h * pbF
        val aw = w - pl - pr; val ah = h - pt - pb
        val fx = max(x1 - x0, 1e-7); val fy = max(y1 - y0, 1e-7)
        // (zoom in this formula is for a map drawn at the screen's own density; a lower render scale shows more map, so it's corrected)
        val prK = d / max(0.1, mapPixelRatio())
        val z = (min(Math.log(aw * prK / (512.0 * fx)), Math.log(ah * prK / (512.0 * fy))) / Math.log(2.0))
        val zoom = z.coerceIn(2.0, 17.0)
        val world = 512.0 * Math.pow(2.0, zoom) / prK
        // bounds centre should land in the middle of the visible area, not the middle of the map
        val cx = (x0 + x1) / 2 + (w / 2 - (pl + aw / 2)) / world
        val cy = (y0 + y1) / 2 + (h / 2 - (pt + ah / 2)) / world
        val lon = cx * 360.0 - 180.0
        val lat = Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * cy))))
        tiltNow = 0.0
        val cp = CameraOptions.Builder().center(Point.fromLngLat(lon, lat)).zoom(zoom).pitch(0.0).bearing(0.0)
            .padding(EdgeInsets(0.0, 0.0, 0.0, 0.0)).build()
        // (a slower device gets there sooner: every zoom level on the way is map to load that is gone again at once)
        try { camEase(cp, if (DeviceClass.quick()) 1600L else 1000L) } catch (e: Throwable) { }
    }

    private fun mapPixelRatio(): Double = pixelRatioUsed.toDouble()

    companion object {
        /** Stands in for the access token until one is entered (the map can't even be created without some token). */
        const val NO_TOKEN = "pk.none"
        /** The car shapes for the "Car" locator, in the order they're offered. */
        val CAR_MODELS = MapThemes.cars
    }
}

/** The fonts offered for the map's lettering: wider and heavier than Mapbox's narrow DIN Pro, all with the weights the map uses. */
internal val MAP_FONTS = listOf("Roboto", "Open Sans", "Inter", "Lato", "Montserrat")

/**
 * The order the map's own layers go onto the visible map, as places in the list: as they are, but the crossings' and the turn arrow's ([turn]) moved to just
 * before the first picture ([symbol]) that isn't the arrow's own, and lines and shapes before that picture too, so nothing painted on the
 * road covers a sign.
 */
internal fun mirrorOrder(turn: List<Boolean>, symbol: List<Boolean>): List<Int> {
    val all = turn.indices
    return all.filter { !turn[it] && !symbol[it] } + all.filter { turn[it] } + all.filter { !turn[it] && symbol[it] }
}

/** Whether one of the map's own layers is painted on the road along the route (the green lane, the turn arrow, bends, tunnels, the moving light): these go under road numbers and names. */
internal fun paintedOnRoad(id: String): Boolean =
    id.startsWith("dl-turn") || id == "dl-zebra" || id == "dl-lane-glow" || id == "dl-lane-green" || id == "dl-flow-line" || id == "dl-tunnel-dash" || id == "dl-closed-base" || id == "dl-closed-dash" || id == "dl-bend-line"
