package com.headunit.launcher

/**
 * A second map that shows what the main map is told while you drive: the camera, your arrow, the route, the driven stretch, the
 * destination and the lane sign (the MapLibre map, while it is being tried in place of Mapbox). Every call comes on the main thread.
 */
interface NavMirror {
    /** The camera, as the main map has it now (its zoom already matched to the second map's own drawing scale; padding in pixels). */
    fun camera(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double, padL: Double, padT: Double, padR: Double, padB: Double)
    /** Your arrow (null: hidden), [heading] in degrees. Called every frame while you move. */
    fun me(p: LL?, heading: Double)
    /** The route being followed and the other routes on offer (empty: none). */
    fun route(main: List<LL>, alts: List<List<LL>>)
    /** The slow and stopped stretches of the route (GeoJSON lines, each with "sev": 1 slow, 2 stopped, in between where blended), drawn over it. */
    fun routeTraffic(json: String) {}
    /** The stretches of the route whose traffic isn't known (GeoJSON lines; none: all of it is, or the traffic isn't ours): drawn hollow. */
    fun routeUnknown(json: String) {}
    /** The flowing light along the route: where its band is now (0..1 along the route). */
    fun flow(phase: Float) {}
    /** The other routes' colour (Settings › Alternative route line colour), and whether they have a white edge. */
    fun altColour(hex: String, edge: Boolean) {}
    /** The rain radar's picture tiles ({z}/{x}/{y}; null: no radar). */
    fun radar(url: String?) {}
    /** A copied layer's opacity changed by a pulse (the lane arrows' blink): set straight on it, without copying the layers again. */
    fun pulse(id: String, opacity: Double) {}
    /** The names of the roads the route follows (empty: none): their names are left off the map while it's shown, so they don't sit on the line. */
    fun routeNames(names: Set<String>) {}
    /** The stretch already driven, in grey (empty: none). */
    fun done(pts: List<LL>)
    /** A walk, ride or recorded track (empty: none). */
    fun track(pts: List<LL>, faint: Boolean)
    fun dest(p: LL?)
    /** The lane sign before a junction (null: none). */
    fun laneSign(at: LL?, bmp: android.graphics.Bitmap?)
    /** The 3D flags: a tall one at the destination (null: none) and smaller ones at the stops. */
    fun flags(dest: LL?, stops: List<LL>)
    /** Whether the flat arrow shows (false: the 3D car or arrow picture laid over the map takes its place). */
    fun arrowShown(on: Boolean)
    /** The arrow's picture and size, and the route's colour and shape, as the main map draws them. */
    fun look(arrow: android.graphics.Bitmap?, arrowSize: Double, routeColour: String, casingColour: String, route: RouteLook)
    /**
     * The main map's other layers (cameras, hazards, crossings, your places...): their style rules as the main map has them (a JSON
     * array, bottom first; "_low" on those under the route), [k] how much smaller sizes are drawn on the second map, [zoomShift] how
     * much its zoom differs.
     */
    fun overlays(layers: String, k: Double, zoomShift: Double) {}
    /** New data for one of those layers' sources (GeoJSON). */
    fun data(source: String, json: String) {}
    /** A picture those layers use. */
    fun image(id: String, bmp: android.graphics.Bitmap) {}
    /** The weather to show falling on the map (Open-Meteo's code; null: none). */
    fun weather(code: Int?) {}
    /**
     * The 3D street models of one [kind] ("lamp", "signal", "signal-near", "camera", "camera-avg", "beacon"), as latitude, longitude,
     * bearing triples (empty: none); [k] an extra size factor (the traffic light size from Settings).
     */
    fun furniture(kind: String, pts: DoubleArray, k: Double) {}
    /**
     * The full 3D car or arrow at your position (null [body]: none; "own": your own model, which the second map can't draw): the model
     * files (the part in your colour, then the rest), the colour and whether it replaces the paint, the size in screen pixels per model
     * unit, and how self-lit each part is.
     */
    fun car(body: String?, parts: String?, colour: Int, tint: Boolean, pxPerUnit: Double, glowBody: Double, glowParts: Double, turn: Double = 0.0, carPx: Double = 0.0) {}

    // ---- the camera: a second map that [ownsCamera] is moved and read directly, and the map underneath no longer works it out ----
    /** Whether [y] on the screen is above the horizon: nothing on the ground in front of the camera is, so a place there is behind you. */
    fun inSky(y: Float): Boolean = false
    /** True: this map's own camera is the app's camera (all the calls below work); false: it only copies the main map's. */
    val ownsCamera: Boolean get() = false
    /** The camera now, at this map's own zoom: lat, lon, zoom, bearing, tilt, then the padding left, top, right, bottom in pixels. Null off the main thread or before the map is ready. */
    fun cameraNow(): DoubleArray? = null
    /**
     * Moves the camera (a null part stays as it is; [pad] left, top, right, bottom in pixels; [zoom] at this map's own scale) over
     * [ms] milliseconds (0: at once). With [anchorX], [anchorY] given, only the zoom changes, keeping that point of the screen where it
     * is. [end] runs once the move is over: true if it was stopped first.
     */
    fun moveTo(lat: Double?, lon: Double?, zoom: Double?, bearing: Double?, tilt: Double?, pad: DoubleArray?, anchorX: Float, anchorY: Float, ms: Long, end: ((Boolean) -> Unit)?) {}
    /** Stops a camera move under way. */
    fun stopMoving() {}
    /** Where on the screen a place is (x, y in pixels), or null off the main thread or before the map is ready. */
    fun pixelOf(lat: Double, lon: Double): FloatArray? = null
    /** Drags the map by these pixels, as a finger would. */
    fun scrollBy(dx: Float, dy: Float) {}
    /** The part of the world on screen as (west, south, east, north), or null. */
    fun visibleBounds(): DoubleArray? = null
    /** The features of [layers] drawn inside the box (screen pixels), as GeoJSON (a FeatureCollection); null if it can't say. Main thread only. */
    fun query(left: Float, top: Float, right: Float, bottom: Float, layers: List<String>): String? = null
}

/**
 * How the route is drawn: its width at each zoom ([stops], zoom to width, already at the second map's scale), the line, edge and glow as
 * parts of that, the glow's strength (none on the light map), the chevrons along it, and the driven part's colours.
 */
class RouteLook(
    val stops: List<Pair<Double, Double>>, val lineK: Double, val casingK: Double, val casingOpacity: Double,
    val glowK: Double, val glowOpacity: Double, val glow: Boolean,
    val chevron: android.graphics.Bitmap?, val chevrons: Boolean,
    val doneCasing: String, val doneLine: String,
    /** The middle of the line where the traffic isn't known. */
    val hollow: String = "#C4DAF7",
)

/** How the other routes on offer are coloured. */
object AltRoutes {
    /** The pale blue-grey, and what "Automatic" is saved as. */
    const val PALE = "#C4D9E6"
    const val DAY = "#707C8C"
    private fun auto(picked: String) = picked.isBlank() || picked.equals(PALE, true)
    fun colour(picked: String, day: Boolean): String = if (!auto(picked)) picked else if (day) DAY else PALE
    /** A white edge, by day only, so it isn't taken for a road; a colour somebody picked is left as it was. */
    fun edged(picked: String, day: Boolean): Boolean = day && auto(picked)
}
