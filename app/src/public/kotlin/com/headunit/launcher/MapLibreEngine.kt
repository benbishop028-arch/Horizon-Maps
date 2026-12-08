package com.headunit.launcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * MapLibre Native (the free, open-source map engine) drawing the app's own OpenStreetMap map, for the test screen in Settings
 * (GitHub edition). The building layer gets rounded corners; trees and landmarks are extruded shapes ([ExtrusionScenery]).
 */
object MapLibreEngine {
    const val COMPILED_IN = true

    /** For the problem report: what the last run said. */
    @Volatile var lastStatus = ""

    private fun withScenery(style: String): String {
        val j = JSONObject(style)
        j.getJSONObject("sources").put("scenery", JSONObject().put("type", "geojson")
            .put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}")))
        val get = { k: String -> org.json.JSONArray().put("get").put(k) }
        j.getJSONArray("layers").put(JSONObject().put("id", "scenery").put("type", "fill-extrusion").put("source", "scenery").put("minzoom", 15)
            .put("paint", JSONObject().put("fill-extrusion-color", get("c")).put("fill-extrusion-height", get("h"))
                .put("fill-extrusion-base", get("b")).put("fill-extrusion-opacity", 1).put("fill-extrusion-vertical-gradient", true)))
        return j.toString()
    }

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, onStatus: (String) -> Unit) {
        val ctx = LocalContext.current
        val view = remember {
            MapLibre.getInstance(ctx.applicationContext)
            MapView(ctx)
        }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(lifecycle, view) {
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
        val styleJson = remember(style) { withScenery(style) }
        AndroidView(factory = {
            view.also { mv ->
                mv.getMapAsync { map ->
                    map.setCameraPosition(CameraPosition.Builder().target(LatLng(lat, lon)).zoom(zoom).tilt(60.0).build())
                    map.setStyle(Style.Builder().fromJson(styleJson)) { st ->
                        try {
                            // rounded building corners, if this version of MapLibre has the setting (it's reported either way)
                            (st.getLayer("building-3d") as? FillExtrusionLayer)?.setProperties(PropertyFactory.fillExtrusionRoundedCornerDistance(1.5f))
                            lastStatus = "style loaded, rounded corners set"
                        } catch (e: Throwable) { lastStatus = "style loaded, no rounded corners: ${e.javaClass.simpleName}" }
                        onStatus(lastStatus)
                    }
                }
            }
        }, modifier = modifier, update = { })
        LaunchedEffect(scenery) {
            val data = scenery ?: return@LaunchedEffect
            view.getMapAsync { map -> map.getStyle { st -> try { st.getSourceAs<GeoJsonSource>("scenery")?.setGeoJson(data) } catch (e: Throwable) { lastStatus = "scenery: ${e.javaClass.simpleName}" } } }
        }
    }
}
