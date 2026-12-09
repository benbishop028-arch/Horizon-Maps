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
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import android.widget.FrameLayout
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * MapLibre Native (the free, open-source map engine) drawing the app's own OpenStreetMap map, for the test screen in Settings
 * (GitHub edition). The building layer gets rounded corners; trees are extruded shapes ([ExtrusionScenery]); real 3D landmark models are
 * drawn over the map by [LandmarkOverlay].
 */
object MapLibreEngine {
    const val COMPILED_IN = true

    /** For the problem report: what the last run said. */
    @Volatile var lastStatus = ""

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

    // the map's own building blocks are hidden wherever a landmark stands; only the landmarks near the map are in the filter (and it is
    // changed when the map has moved a fair way), because testing every building against hundreds of outlines would be slow
    private var baseFilter: Expression? = null
    private var hiddenLat = 999.0; private var hiddenLon = 999.0

    private fun hideUnderLandmarks(ctx: Context, st: Style, lat: Double, lon: Double, force: Boolean = false): String {
        val layer = st.getLayer("building-3d") as? FillExtrusionLayer ?: return "no building layer"
        if (force || baseFilter == null && hiddenLat == 999.0) baseFilter = layer.filter
        if (!force && LandmarkIndex.metres(lat, lon, hiddenLat, hiddenLon) < 1000.0) return ""
        hiddenLat = lat; hiddenLon = lon
        val polys = JSONArray()
        for (e in LandmarkIndex.get(ctx)) {
            if (LandmarkIndex.metres(lat, lon, e.lat, e.lon) > 3500.0) continue
            val fp = e.footprint ?: continue
            for (k in 0 until fp.length()) polys.put(JSONArray().put(fp.getJSONArray(k)))
        }
        val old = baseFilter
        if (polys.length() == 0) { layer.setFilter(old ?: Expression.literal(true)); return "0 footprints hidden here" }
        val mp = org.maplibre.geojson.MultiPolygon.fromJson(JSONObject().put("type", "MultiPolygon").put("coordinates", polys).toString())
        val hide = Expression.not(Expression.lt(Expression.distance(mp), Expression.literal(0.5)))
        layer.setFilter(if (old == null) hide else Expression.all(old, hide))
        return "${polys.length()} footprints hidden"
    }

    /** Light direction for the 3D buildings, the same numbers the style's light uses (radial, azimuth, polar), shared with the landmark drawing. */
    const val LIGHT_AZIMUTH = 215.0
    const val LIGHT_POLAR = 48.0

    private fun withScenery(style: String, dark: Boolean): String {
        val j = JSONObject(style)
        // lighting: a stronger, warm sun by day and a cool light at night, so building walls have clearer light and dark sides
        j.put("light", JSONObject().put("anchor", "viewport").put("position", JSONArray().put(1.25).put(LIGHT_AZIMUTH).put(LIGHT_POLAR))
            .put("intensity", if (dark) 0.5 else 0.55).put("color", if (dark) "#C4CFFF" else "#FFF1DC"))
        // soft shading at the foot of every building (a blurred dark outline under the 3D shapes), like the ambient occlusion Mapbox has
        val layers = j.getJSONArray("layers"); val withAo = JSONArray()
        for (i in 0 until layers.length()) {
            val l = layers.getJSONObject(i)
            if (l.optString("id") == "building-3d") {
                val z = { a: Number, b: Number, c: Number, d: Number, e: Number, f: Number -> JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom")).put(a).put(b).put(c).put(d).put(e).put(f) }
                val ao = JSONObject().put("id", "building-ao").put("type", "line").put("source", l.optString("source")).put("source-layer", l.optString("source-layer"))
                    .put("minzoom", 14.5)
                    .put("layout", JSONObject().put("line-join", "round"))
                    .put("paint", JSONObject().put("line-color", if (dark) "#000000" else "#3A3F55")
                        .put("line-width", z(14.5, 5, 17, 11, 19, 18))
                        .put("line-blur", z(14.5, 4, 17, 8, 19, 12))
                        .put("line-opacity", z(14.5, 0, 15.5, if (dark) 0.55 else 0.3, 19, if (dark) 0.55 else 0.3)))
                l.opt("filter")?.let { ao.put("filter", it) }
                withAo.put(ao)
            }
            withAo.put(l)
        }
        j.put("layers", withAo)
        j.getJSONObject("sources").put("scenery", JSONObject().put("type", "geojson")
            .put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}")))
        val get = { k: String -> org.json.JSONArray().put("get").put(k) }
        j.getJSONArray("layers").put(JSONObject().put("id", "scenery").put("type", "fill-extrusion").put("source", "scenery").put("minzoom", 15)
            .put("paint", JSONObject().put("fill-extrusion-color", get("c")).put("fill-extrusion-height", get("h"))
                .put("fill-extrusion-base", get("b")).put("fill-extrusion-opacity", 1).put("fill-extrusion-vertical-gradient", true)))
        return j.toString()
    }

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, dark: Boolean = false, onStatus: (String) -> Unit) {
        val ctx = LocalContext.current
        val view = remember {
            MapLibre.getInstance(ctx.applicationContext)
            MapView(ctx)
        }
        val overlay = remember { LandmarkOverlay(ctx) { n -> lastStatus = "landmarks: $n loaded"; onStatus(lastStatus) } }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(lifecycle, view, overlay) {
            // (each step only once, in order, however the screen and the app end up closing)
            var stage = 0
            fun upTo(s: Int) {
                while (stage < s) {
                    when (stage) { 0 -> view.onCreate(null); 1 -> view.onStart(); 2 -> { view.onResume(); overlay.onResume() } }
                    stage++
                }
                while (stage > s) {
                    stage--
                    when (stage) { 2 -> { overlay.onPause(); view.onPause() }; 1 -> view.onStop(); 0 -> view.onDestroy() }
                }
            }
            val obs = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_CREATE -> upTo(1)
                    Lifecycle.Event.ON_START -> upTo(2)
                    Lifecycle.Event.ON_RESUME -> upTo(3)
                    Lifecycle.Event.ON_PAUSE -> upTo(2)
                    Lifecycle.Event.ON_STOP -> upTo(1)
                    Lifecycle.Event.ON_DESTROY -> upTo(0)
                    else -> {}
                }
            }
            lifecycle.addObserver(obs)
            onDispose { lifecycle.removeObserver(obs); upTo(0) }
        }
        val tiltDeg = remember { mutableIntStateOf(60) }
        val styleJson = remember(style) { withScenery(style, dark) }
        AndroidView(factory = { c ->
            val box = FrameLayout(c)
            box.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            box.addView(overlay, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            overlay.setLook(dark, OsmStyle.landmarkColour(dark))
            overlay.load(c.applicationContext.assets)
            view.getMapAsync { map ->
                map.setCameraPosition(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).tilt(60.0).build())
                // the landmarks are drawn from the map's camera: copied the moment it changes (before the map redraws, so both draw the
                // same camera) and again after every map frame (to catch anything else)
                val follow = {
                    val cp = map.cameraPosition; val t = cp.target
                    if (t != null) overlay.setCamera(t.latitude, t.longitude, cp.zoom, cp.bearing, cp.tilt)
                    val ti = Math.round(cp.tilt).toInt(); if (ti != tiltDeg.intValue) tiltDeg.intValue = ti
                }
                map.addOnCameraMoveListener { follow() }
                map.addOnCameraIdleListener {
                    follow()
                    val t = map.cameraPosition.target
                    if (t != null && map.cameraPosition.zoom >= 13.5) map.getStyle { st -> try { hideUnderLandmarks(c, st, t.latitude, t.longitude) } catch (e: Throwable) { } }
                }
                view.addOnDidFinishRenderingFrameListener(object : MapView.OnDidFinishRenderingFrameListener {
                    override fun onDidFinishRenderingFrame(fully: Boolean, frameEncodingTime: Double, frameRenderingTime: Double) { follow() }
                })
                map.setStyle(Style.Builder().fromJson(styleJson)) { st ->
                    try {
                        // rounded building corners, if this version of MapLibre has the setting (it's reported either way)
                        (st.getLayer("building-3d") as? FillExtrusionLayer)?.setProperties(PropertyFactory.fillExtrusionRoundedCornerDistance(2.5f))
                        lastStatus = "style loaded, rounded corners set"
                    } catch (e: Throwable) { lastStatus = "style loaded, no rounded corners: ${e.javaClass.simpleName}" }
                    // the flat building outlines (seen from far out, before the 3D ones grow) get the same soft corners
                    try {
                        (st.getLayer("building") as? org.maplibre.android.style.layers.FillLayer)?.setProperties(PropertyFactory.fillRoundedCornerDistance(2f))
                        lastStatus += "; flat outlines rounded"
                    } catch (e: Throwable) { lastStatus += "; flat outlines not rounded: ${e.javaClass.simpleName}" }
                    try { baseFilter = null; hiddenLat = 999.0; lastStatus += "; " + hideUnderLandmarks(c, st, lat, lon, true) } catch (e: Throwable) { lastStatus += "; hiding buildings failed: ${e.javaClass.simpleName}" }
                    onStatus(lastStatus)
                }
            }
            box
        }, modifier = modifier, update = { })
        // haze: the far end of a tilted map fades into the sky colour, like Mapbox's (MapLibre 13.8 has no fog setting, so it is drawn over the map)
        val haze = if (dark) Color(0xFF151A28) else Color(0xFFDCE6EF)
        Canvas(modifier) {
            val a = Math.min(1.0, Math.max(0.0, (tiltDeg.intValue - 35) / 25.0)).toFloat() * 0.9f
            if (a > 0.01f) drawRect(Brush.verticalGradient(0f to haze.copy(alpha = a), 0.1f to haze.copy(alpha = a * 0.75f), 0.42f to haze.copy(alpha = 0f), startY = 0f, endY = size.height))
        }
        LaunchedEffect(scenery) {
            val data = scenery ?: return@LaunchedEffect
            view.getMapAsync { map -> map.getStyle { st -> try { st.getSourceAs<GeoJsonSource>("scenery")?.setGeoJson(data) } catch (e: Throwable) { lastStatus = "scenery: ${e.javaClass.simpleName}" } } }
        }
    }
}
