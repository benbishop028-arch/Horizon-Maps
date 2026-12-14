@file:Suppress("unused")
package com.mapbox.maps.plugin.compass

import com.mapbox.maps.MapView

class CompassPlugin internal constructor() { var enabled = false }
private val plugins = java.util.WeakHashMap<MapView, CompassPlugin>()
val MapView.compass: CompassPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { CompassPlugin() } }
