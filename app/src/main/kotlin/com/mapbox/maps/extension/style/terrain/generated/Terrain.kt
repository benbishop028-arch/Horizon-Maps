@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.extension.style.terrain.generated

import com.mapbox.maps.Style

/** 3D hills (nothing draws them in the GitHub version). */
class Terrain(val sourceId: String) { fun exaggeration(v: Double) = this; fun exaggeration(v: Any) = this }
fun Style.setTerrain(terrain: Terrain) {}
fun Style.removeTerrain() {}
