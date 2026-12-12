package com.headunit.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The Google Play edition doesn't have the MapLibre test map yet. */
object MapLibreEngine {
    const val COMPILED_IN = false
    @Volatile var lastStatus = ""

    fun startFor(ctx: android.content.Context, lat: Double, lon: Double): Pair<Double, Double> = Pair(lat, lon)

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, dark: Boolean = false, light: FloatArray? = null, onStatus: (String) -> Unit) { }
}
