package com.headunit.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The Google Play edition doesn't have the MapLibre test map yet. */
object MapLibreEngine {
    const val COMPILED_IN = false
    @Volatile var lastStatus = ""
    val showBuildings = false; val showTrees = false; val showLandmarks = false; val showShadows = false
    fun setShow(buildings: Boolean, trees: Boolean, landmarks: Boolean) { }
    fun setShadows(on: Boolean) { }

    fun packInUse(ctx: android.content.Context, on: Boolean) { }
    fun startFor(ctx: android.content.Context, lat: Double, lon: Double): Pair<Double, Double> = Pair(lat, lon)

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, dark: Boolean = false, light: FloatArray? = null, trafficKey: String? = null, nav: MapBinding? = null, duskLook: Boolean = false, pixelRatio: Float = 0f, onStatus: (String) -> Unit) { }
}
