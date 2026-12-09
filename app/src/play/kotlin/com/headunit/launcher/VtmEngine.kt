package com.headunit.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The Google Play edition doesn't have the VTM test map. */
object VtmEngine {
    const val COMPILED_IN = false
    @Volatile var lastStatus = ""

    suspend fun tileBase(): String? = null

    @Composable
    fun Map(modifier: Modifier, lat: Double, lon: Double, tileBase: String?, dark: Boolean, onStatus: (String) -> Unit) { }
}
