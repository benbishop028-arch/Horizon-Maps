@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.interactions.standard.generated

import com.mapbox.geojson.Geometry
import com.mapbox.geojson.Point

/** Mapbox's own buildings and places (the GitHub version has none: these only keep the app's code the same). */
open class Featureset<F>
class StandardBuildings : Featureset<StandardBuildingsFeature>()
class StandardPoi : Featureset<StandardPoiFeature>()
class StandardBuildingsFeature(val geometry: Geometry)
class StandardPoiFeature(val geometry: Point, val name: String?)
class StandardBuildingsState(block: StandardBuildingsState.() -> Unit) {
    init { block() }
    fun highlight(v: Boolean) {}
    fun select(v: Boolean) {}
}

fun com.mapbox.maps.ClickInteraction.Companion.standardBuildings(radius: Double? = null, filter: com.mapbox.bindgen.Value? = null, action: (StandardBuildingsFeature, Any) -> Boolean) = com.mapbox.maps.ClickInteraction()
fun com.mapbox.maps.ClickInteraction.Companion.standardPoi(radius: Double? = null, filter: com.mapbox.bindgen.Value? = null, action: (StandardPoiFeature, Any) -> Boolean) = com.mapbox.maps.ClickInteraction()
