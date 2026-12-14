@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps

import android.content.Context
import com.mapbox.bindgen.Expected
import com.mapbox.bindgen.Value
import com.mapbox.common.Cancelable
import com.mapbox.geojson.Feature
import com.mapbox.geojson.Point

@RequiresOptIn @Retention(AnnotationRetention.BINARY) annotation class MapboxExperimental

class EdgeInsets(val top: Double, val left: Double, val bottom: Double, val right: Double)
class ScreenCoordinate(val x: Double, val y: Double)
class ScreenBox(val min: ScreenCoordinate, val max: ScreenCoordinate)
class RenderedQueryGeometry(val box: ScreenBox?) { constructor(p: ScreenCoordinate) : this(ScreenBox(p, p)) }
class RenderedQueryOptions(val layerIds: List<String>?, val filter: Value?)
class QueriedFeature(val feature: Feature, val source: String, val sourceLayer: String?, val state: Value?)
class QueriedRenderedFeature(val queriedFeature: QueriedFeature, val layers: List<String?>)
class CoordinateBounds(val southwest: Point, val northeast: Point) {
    fun west() = southwest.longitude(); fun south() = southwest.latitude(); fun east() = northeast.longitude(); fun north() = northeast.latitude()
}

class CameraOptions private constructor(val center: Point?, val padding: EdgeInsets?, val anchor: ScreenCoordinate?, val zoom: Double?, val bearing: Double?, val pitch: Double?) {
    fun toBuilder() = Builder().center(center).padding(padding).anchor(anchor).zoom(zoom).bearing(bearing).pitch(pitch)
    class Builder {
        private var center: Point? = null; private var padding: EdgeInsets? = null; private var anchor: ScreenCoordinate? = null
        private var zoom: Double? = null; private var bearing: Double? = null; private var pitch: Double? = null
        fun center(v: Point?) = apply { center = v }
        fun padding(v: EdgeInsets?) = apply { padding = v }
        fun anchor(v: ScreenCoordinate?) = apply { anchor = v }
        fun zoom(v: Double?) = apply { zoom = v }
        fun bearing(v: Double?) = apply { bearing = v }
        fun pitch(v: Double?) = apply { pitch = v }
        fun build() = CameraOptions(center, padding, anchor, zoom, bearing, pitch)
    }
}
class CameraState(val center: Point, val padding: EdgeInsets, val zoom: Double, val bearing: Double, val pitch: Double)
fun CameraState.toCameraOptions(anchor: ScreenCoordinate? = null): CameraOptions =
    CameraOptions.Builder().center(center).padding(padding).anchor(anchor).zoom(zoom).bearing(bearing).pitch(pitch).build()
class CameraBoundsOptions private constructor() {
    class Builder { fun maxPitch(v: Double?) = this; fun minPitch(v: Double?) = this; fun maxZoom(v: Double?) = this; fun minZoom(v: Double?) = this; fun bounds(v: Any?) = this; fun build() = CameraBoundsOptions() }
}

class MapOptions private constructor() {
    class Builder { fun pixelRatio(v: Float) = this; fun glyphsRasterizationOptions(v: Any?) = this; fun contextMode(v: Any?) = this; fun constrainMode(v: Any?) = this; fun build() = MapOptions() }
}
fun MapOptions.Builder.applyDefaultParams(context: Context): MapOptions.Builder = this
class MapInitOptions(
    val context: Context,
    val mapOptions: MapOptions = MapOptions.Builder().build(),
    val cameraOptions: CameraOptions? = null,
    val textureView: Boolean = false,
    val styleUri: String? = null,
    val antialiasingSampleCount: Int = 1,
)

enum class MapLoadingErrorType { STYLE, SPRITE, SOURCE, TILE, GLYPHS }
class MapLoadingError(val type: MapLoadingErrorType, val message: String, val sourceId: String?, val tileId: Any?)

/**
 * The map's answers, with nothing drawn: the style (the app's layers, for the MapLibre map to copy), a camera that is only kept (the
 * MapLibre map's camera is the app's camera), and queries that find nothing (the MapLibre map answers those).
 */
class MapboxMap internal constructor(private val view: MapView) {
    private val ui = android.os.Handler(android.os.Looper.getMainLooper())
    private var cam = CameraState(Point.fromLngLat(-0.1276, 51.5072), EdgeInsets(0.0, 0.0, 0.0, 0.0), 14.0, 0.0, 55.0)
    private val cameraSubs = ArrayList<(Any) -> Unit>()
    private val idleSubs = ArrayList<(Any) -> Unit>()
    private var token = 0

    val cameraState: CameraState get() = cam

    fun loadStyle(style: String, onStyleLoaded: Style.OnStyleLoaded?) {
        val t = ++token
        val st = Style(style)
        ui.post { if (t == token) onStyleLoaded?.onStyleLoaded(st) }
    }
    fun loadStyle(style: String) = loadStyle(style, null)

    fun subscribeRenderFrameStarted(cb: (Any) -> Unit): Cancelable = Cancelable { }
    fun subscribeMapLoadingError(cb: (MapLoadingError) -> Unit): Cancelable = Cancelable { }
    fun subscribeCameraChanged(cb: (Any) -> Unit): Cancelable { cameraSubs += cb; return Cancelable { cameraSubs -= cb } }
    fun subscribeMapIdle(cb: (Any) -> Unit): Cancelable { idleSubs += cb; return Cancelable { idleSubs -= cb } }
    fun subscribeStyleLoaded(cb: (Any) -> Unit): Cancelable = Cancelable { }

    fun setCamera(o: CameraOptions) {
        val c = cam
        cam = CameraState(o.center ?: c.center, o.padding ?: c.padding, o.zoom ?: c.zoom, o.bearing ?: c.bearing, o.pitch ?: c.pitch)
        ui.post { for (s in cameraSubs.toList()) try { s(Unit) } catch (e: Throwable) { }; for (s in idleSubs.toList()) try { s(Unit) } catch (e: Throwable) { } }
    }
    fun setBounds(o: CameraBoundsOptions) {}

    // (a flat Web Mercator view of the kept camera: only used before the MapLibre map is there)
    private fun world() = 512.0 * Math.pow(2.0, cam.zoom)
    private fun wx(lon: Double) = (lon + 180.0) / 360.0 * world()
    private fun wy(lat: Double): Double { val s = Math.sin(Math.toRadians(lat.coerceIn(-85.0, 85.0))); return (0.5 - Math.log((1 + s) / (1 - s)) / (4 * Math.PI)) * world() }
    private fun d() = view.resources.displayMetrics.density.toDouble().coerceAtLeast(0.5)
    private fun mid(): Pair<Double, Double> { val p = cam.padding; return (view.width / d() + p.left - p.right) / 2.0 to (view.height / d() + p.top - p.bottom) / 2.0 }
    fun pixelForCoordinate(p: Point): ScreenCoordinate {
        val (mx, my) = mid()
        return ScreenCoordinate((mx + wx(p.longitude()) - wx(cam.center.longitude())) * d(), (my + wy(p.latitude()) - wy(cam.center.latitude())) * d())
    }
    fun pixelsForCoordinates(ps: List<Point>): List<ScreenCoordinate> = ps.map { pixelForCoordinate(it) }
    fun coordinateForPixel(s: ScreenCoordinate): Point {
        val (mx, my) = mid()
        val x = wx(cam.center.longitude()) + s.x / d() - mx; val y = wy(cam.center.latitude()) + s.y / d() - my
        val lon = x / world() * 360.0 - 180.0
        val lat = Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * y / world()))))
        return Point.fromLngLat(lon, lat)
    }
    fun coordinateBoundsForCamera(o: CameraOptions): CoordinateBounds {
        val a = coordinateForPixel(ScreenCoordinate(0.0, view.height.toDouble())); val b = coordinateForPixel(ScreenCoordinate(view.width.toDouble(), 0.0))
        return CoordinateBounds(a, b)
    }
    fun cameraForDrag(from: ScreenCoordinate, to: ScreenCoordinate): CameraOptions {
        val a = coordinateForPixel(from); val b = coordinateForPixel(to); val c = cam.center
        return CameraOptions.Builder().center(Point.fromLngLat(c.longitude() + a.longitude() - b.longitude(), c.latitude() + a.latitude() - b.latitude())).build()
    }

    fun queryRenderedFeatures(geometry: RenderedQueryGeometry, options: RenderedQueryOptions, callback: (Expected<String, List<QueriedRenderedFeature>>) -> Unit): Cancelable {
        ui.post { try { callback(Expected(null, emptyList())) } catch (e: Throwable) { } }
        return Cancelable { }
    }
    fun <F> queryRenderedFeatures(descriptor: com.mapbox.maps.interactions.standard.generated.Featureset<F>, geometry: RenderedQueryGeometry? = null, callback: (List<F>) -> Unit): Cancelable = Cancelable { }
    fun setFeatureState(feature: Any, state: Any): Cancelable = Cancelable { }
    fun resetFeatureStates(descriptor: Any): Cancelable = Cancelable { }
    fun addInteraction(interaction: ClickInteraction): Cancelable = Cancelable { }
}

/** A tap on one of Mapbox's own map features (none in the GitHub version). */
class ClickInteraction internal constructor() { companion object }

/**
 * The map view: an empty, see-through view (the MapLibre map draws in front of it). It stays in the layout so the app's sizes,
 * positions and touch handling work as before.
 */
class MapView(context: Context, options: MapInitOptions) : android.widget.FrameLayout(context) {
    constructor(context: Context) : this(context, MapInitOptions(context))
    val mapboxMap: MapboxMap = MapboxMap(this)
    init {
        setWillNotDraw(true)
        options.cameraOptions?.let { mapboxMap.setCamera(it) }
    }
    fun onStart() {}
    fun onStop() {}
    fun onDestroy() {}
    fun onLowMemory() {}
    fun setMaximumFps(fps: Int) {}
}
