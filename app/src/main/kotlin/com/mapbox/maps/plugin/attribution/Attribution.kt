@file:Suppress("unused")
package com.mapbox.maps.plugin.attribution

import com.mapbox.maps.MapView

/** Where Mapbox's credits would go (the MapLibre map shows its own in the GitHub version). */
class AttributionPlugin internal constructor() {
    var enabled = false; var clickable = false; var position = 0
    var marginTop = 0f; var marginBottom = 0f; var marginLeft = 0f; var marginRight = 0f
}
private val plugins = java.util.WeakHashMap<MapView, AttributionPlugin>()
val MapView.attribution: AttributionPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { AttributionPlugin() } }
