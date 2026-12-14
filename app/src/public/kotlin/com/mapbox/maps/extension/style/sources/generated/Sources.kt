@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.extension.style.sources.generated

import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.Geometry
import com.mapbox.maps.extension.style.sources.Source

enum class Encoding(val value: String) { TERRARIUM("terrarium"), MAPBOX("mapbox") }

/** GeoJSON data: taken and let go (the app sends the same data to the MapLibre map itself). */
class GeoJsonSource private constructor(id: String) : Source(id, "geojson") {
    fun featureCollection(value: FeatureCollection, dataId: String? = null): GeoJsonSource = this
    fun feature(value: Feature, dataId: String? = null): GeoJsonSource = this
    fun geometry(value: Geometry, dataId: String? = null): GeoJsonSource = this
    fun data(value: String, dataId: String? = null): GeoJsonSource = this
    fun url(value: String): GeoJsonSource = this

    class Builder(private val id: String) {
        fun featureCollection(value: FeatureCollection, dataId: String? = null) = this
        fun feature(value: Feature, dataId: String? = null) = this
        fun geometry(value: Geometry, dataId: String? = null) = this
        fun data(value: String, dataId: String? = null) = this
        fun url(value: String) = this
        fun lineMetrics(value: Boolean) = this
        fun tolerance(value: Double) = this
        fun buffer(value: Long) = this
        fun maxzoom(value: Long) = this
        fun minzoom(value: Long) = this
        fun cluster(value: Boolean) = this
        fun clusterRadius(value: Long) = this
        fun clusterMaxZoom(value: Long) = this
        fun generateId(value: Boolean) = this
        fun prefetchZoomDelta(value: Long) = this
        fun attribution(value: String) = this
        fun build(): GeoJsonSource = GeoJsonSource(id)
    }
}

/** A tiled source (vector, picture or height tiles): only its name is kept. */
open class TiledSource internal constructor(id: String, type: String) : Source(id, type)

class VectorSource internal constructor(id: String) : TiledSource(id, "vector") {
    class Builder(private val id: String) {
        fun url(value: String) = this
        fun tiles(value: List<String>) = this
        fun minzoom(value: Long) = this
        fun maxzoom(value: Long) = this
        fun bounds(value: List<Double>) = this
        fun scheme(value: Any) = this
        fun attribution(value: String) = this
        fun promoteId(value: Any) = this
        fun volatile(value: Boolean) = this
        fun prefetchZoomDelta(value: Long) = this
        fun build() = VectorSource(id)
    }
}
class RasterSource internal constructor(id: String) : TiledSource(id, "raster") {
    class Builder(private val id: String) {
        fun url(value: String) = this
        fun tiles(value: List<String>) = this
        fun tileSize(value: Long) = this
        fun minzoom(value: Long) = this
        fun maxzoom(value: Long) = this
        fun bounds(value: List<Double>) = this
        fun scheme(value: Any) = this
        fun attribution(value: String) = this
        fun volatile(value: Boolean) = this
        fun prefetchZoomDelta(value: Long) = this
        fun build() = RasterSource(id)
    }
}
class RasterDemSource internal constructor(id: String) : TiledSource(id, "raster-dem") {
    class Builder(private val id: String) {
        fun url(value: String) = this
        fun tiles(value: List<String>) = this
        fun tileSize(value: Long) = this
        fun minzoom(value: Long) = this
        fun maxzoom(value: Long) = this
        fun encoding(value: Encoding) = this
        fun attribution(value: String) = this
        fun build() = RasterDemSource(id)
    }
}
