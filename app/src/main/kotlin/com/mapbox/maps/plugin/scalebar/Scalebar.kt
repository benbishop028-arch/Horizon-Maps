@file:Suppress("unused")
package com.mapbox.maps.plugin.scalebar

import com.mapbox.maps.MapView

class ScaleBarPlugin internal constructor() { var enabled = false }
private val plugins = java.util.WeakHashMap<MapView, ScaleBarPlugin>()
val MapView.scalebar: ScaleBarPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { ScaleBarPlugin() } }
