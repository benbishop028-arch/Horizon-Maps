@file:Suppress("unused")
package com.mapbox.maps.plugin.logo

import com.mapbox.maps.MapView

/** Where Mapbox's logo would go (none is shown in the GitHub version). */
class LogoPlugin internal constructor() {
    var enabled = false; var position = 0
    var marginTop = 0f; var marginBottom = 0f; var marginLeft = 0f; var marginRight = 0f
}
private val plugins = java.util.WeakHashMap<MapView, LogoPlugin>()
val MapView.logo: LogoPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { LogoPlugin() } }
