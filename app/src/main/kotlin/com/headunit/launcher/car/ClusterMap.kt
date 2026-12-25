package com.headunit.launcher.car

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import com.headunit.launcher.LL
import com.headunit.launcher.OsmStyle
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/**
 * The driver's display map: a plain, flat MapLibre map (OpenStreetMap's, from OpenFreeMap) with the route and your arrow. Kept as
 * light as possible, as it's a second map for the phone to draw: no 3D buildings, trees, lamps or landmarks, and nothing of the
 * main map's own (so it can run beside it).
 */
class ClusterMap(ctx: Context) {
    val mapView: MapView
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private var night: Boolean? = null
    private var route: List<LL> = emptyList()
    /** Fork FR : le trafic sur chaque tronçon de l'itinéraire (0 fluide, 1 ralenti, 2 bouché) et les radars à venir. */
    private var routeSev: IntArray? = null
    private var cams: List<LL> = emptyList()
    private var me: LL? = null
    private var meBearing = 0.0
    private var arrowScale = 1f
    private var started = false
    /** The part of the display the car's own pictures leave free (left, top, right, bottom, in pixels). */
    @Volatile var viewInset: Rect? = null
    private val arrow: Bitmap = arrowBitmap((48 * ctx.resources.displayMetrics.density).toInt().coerceIn(48, 160))

    init {
        MapLibre.getInstance(ctx.applicationContext)
        com.headunit.launcher.MapNet.install(ctx)
        mapView = MapView(ctx)
        mapView.onCreate(null)
        mapView.getMapAsync { m ->
            map = m
            try {
                m.uiSettings.setAllGesturesEnabled(false)
                m.uiSettings.isCompassEnabled = false
                // (the map's credit stays, small, in the corner)
            } catch (e: Throwable) { }
            night?.let { load(it) }
        }
    }

    fun start() { if (started) return; started = true; try { mapView.onStart(); mapView.onResume() } catch (e: Throwable) { } }
    fun pause() { if (!started) return; started = false; try { mapView.onPause(); mapView.onStop() } catch (e: Throwable) { } }
    fun destroy() { pause(); try { mapView.onDestroy() } catch (e: Throwable) { }; map = null; style = null }

    /** Day or night: the map loads again in those colours (only when it changes). */
    fun setNight(n: Boolean) { if (n == night) return; night = n; load(n) }

    private fun load(n: Boolean) {
        val m = map ?: return
        style = null
        m.setStyle(Style.Builder().fromJson(OsmStyle.json(n))) { st ->
            if (night != n) return@setStyle
            // (flat: the style's 3D buildings off, the lightest map to draw)
            for (id in listOf("building-3d", "building-extrusion")) try { st.getLayer(id)?.setProperties(PropertyFactory.visibility(Property.NONE)) } catch (e: Throwable) { }
            try {
                st.addSource(GeoJsonSource("cl-route"))
                st.addSource(GeoJsonSource("cl-me", GeoJsonOptions().withSynchronousUpdate(true)))
                st.addSource(GeoJsonSource("cl-cams"))
                st.addImage("cl-arrow", arrow)
                st.addLayer(LineLayer("cl-route-case", "cl-route").withProperties(
                    PropertyFactory.lineColor(if (n) "#D4F4FF" else "#FFFFFF"), PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineWidth(11f)))
                st.addLayer(LineLayer("cl-route-line", "cl-route").withProperties(
                    // (fork FR : orange ralenti, rouge bouché, comme sur l'écran principal)
                    PropertyFactory.lineColor(org.maplibre.android.style.expressions.Expression.raw(
                        "[\"match\",[\"coalesce\",[\"get\",\"sev\"],0],1,\"#F9AB00\",2,\"#E8453C\",\"#2E7CF6\"]")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineWidth(7f)))
                st.addLayer(org.maplibre.android.style.layers.CircleLayer("cl-cams-dot", "cl-cams").withProperties(
                    PropertyFactory.circleColor("#E53935"), PropertyFactory.circleRadius(7f),
                    PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f)))
                st.addLayer(SymbolLayer("cl-me-arrow", "cl-me").withProperties(
                    PropertyFactory.iconImage("cl-arrow"), PropertyFactory.iconRotate(org.maplibre.android.style.expressions.Expression.get("h")),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                    PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true), PropertyFactory.iconSize(arrowScale)))
            } catch (e: Throwable) { }
            style = st
            pushRoute(); pushCams(); pushMe()
        }
    }

    fun setRoute(pts: List<LL>, sev: IntArray? = null) { route = pts; routeSev = sev; pushRoute() }
    private fun pushRoute() {
        val st = style ?: return
        try {
            val feats = ArrayList<Feature>()
            if (route.size >= 2) {
                // fork FR : un morceau de ligne par suite de tronçons au même niveau de trafic
                val sev = routeSev
                fun lv(i: Int) = if (sev != null && i in sev.indices) sev[i].coerceIn(0, 2) else 0
                var start = 0
                for (i in 1 until route.size) {
                    val last = i == route.size - 1
                    if (last || lv(i) != lv(start)) {
                        val seg = route.subList(start, i + 1)
                        if (seg.size >= 2) feats += Feature.fromGeometry(LineString.fromLngLats(seg.map { Point.fromLngLat(it.lon, it.lat) }))
                            .also { it.addNumberProperty("sev", lv(start)) }
                        start = i
                    }
                }
            }
            (st.getSource("cl-route") as? GeoJsonSource)?.setGeoJson(FeatureCollection.fromFeatures(feats))
        } catch (e: Throwable) { }
    }

    /** Fork FR : les radars à venir, en points rouges. */
    fun setCameras(list: List<LL>) { cams = list; pushCams() }
    private fun pushCams() {
        val st = style ?: return
        try {
            (st.getSource("cl-cams") as? GeoJsonSource)?.setGeoJson(
                FeatureCollection.fromFeatures(cams.map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }))
        } catch (e: Throwable) { }
    }

    fun setArrowScale(s: Float) {
        if (s == arrowScale) return
        arrowScale = s
        try { style?.getLayer("cl-me-arrow")?.setProperties(PropertyFactory.iconSize(s)) } catch (e: Throwable) { }
    }

    fun setMe(p: LL, bearing: Double) { me = p; meBearing = bearing; pushMe() }
    private fun pushMe() {
        val st = style ?: return
        val p = me ?: return
        try {
            (st.getSource("cl-me") as? GeoJsonSource)?.setGeoJson(
                Feature.fromGeometry(Point.fromLngLat(p.lon, p.lat)).also { it.addNumberProperty("h", meBearing) })
        } catch (e: Throwable) { }
    }

    /** The camera: centred on [c] looking along [bearing], your position [topPadFraction] of the way down from the middle. */
    fun cameraSet(c: LL, bearing: Double, tilt: Double, zoom: Double, topPadFraction: Double) {
        val m = map ?: return
        val w = mapView.width; val h = mapView.height
        if (w <= 0 || h <= 0) return
        val ins = viewInset
        val top = (ins?.top ?: 0) + h * topPadFraction
        try {
            m.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder()
                .target(LatLng(c.lat, c.lon)).bearing(bearing).tilt(tilt).zoom(zoom)
                .padding((ins?.left ?: 0).toDouble(), top, (ins?.right ?: 0).toDouble(), (ins?.bottom ?: 0).toDouble()).build()))
        } catch (e: Throwable) { }
    }

    private fun arrowBitmap(n: Int): Bitmap {
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); val s = n / 100f
        val path = Path().apply { moveTo(50f * s, 8f * s); lineTo(86f * s, 88f * s); lineTo(50f * s, 70f * s); lineTo(14f * s, 88f * s); close() }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 9f * s; strokeJoin = Paint.Join.ROUND })
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2E7CF6.toInt() })
        return b
    }
}
