package com.headunit.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The Google Play edition doesn't have the MapLibre test map yet. */
object MapLibreEngine {
    const val COMPILED_IN = false
    @Volatile var lastStatus = ""

    @Composable
    fun Map(modifier: Modifier, style: String, lat: Double, lon: Double, zoom: Double, scenery: String?, onStatus: (String) -> Unit) { }
}
