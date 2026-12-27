package com.headunit.launcher.car

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import com.headunit.launcher.LL
import com.headunit.launcher.OsmStyle
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.RouteNight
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
    private var me: LL? = null
    private var meBearing = 0.0
    private var arrowDp = 56f
    private var started = false
    /** The part of the display the car's own pictures leave free (left, top, right, bottom, in pixels). */
    @Volatile var viewInset: Rect? = null
    /** Your arrow or car from above, pointing up (a plain arrow until the main screen's own has been drawn). */
    private var arrow: Bitmap = arrowBitmap(160)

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
                val look = if (n) Prefs(mapView.context).s(PreferenceKeys.ROUTE_NIGHT, "bright") else ""
                val (line, edge) = RouteNight.colours(look, "#2E7CF6", if (n) "#D4F4FF" else "#FFFFFF")
                st.addSource(GeoJsonSource("cl-route"))
                st.addSource(GeoJsonSource("cl-me", GeoJsonOptions().withSynchronousUpdate(true)))
                st.addImage("cl-arrow", arrow)
                st.addLayer(LineLayer("cl-route-case", "cl-route").withProperties(
                    PropertyFactory.lineColor(edge), PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineWidth(11f)))
                st.addLayer(LineLayer("cl-route-line", "cl-route").withProperties(
                    PropertyFactory.lineColor(line), PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineWidth(7f)))
                st.addLayer(SymbolLayer("cl-me-arrow", "cl-me").withProperties(
                    PropertyFactory.iconImage("cl-arrow"), PropertyFactory.iconRotate(org.maplibre.android.style.expressions.Expression.get("h")),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                    PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true), PropertyFactory.iconSize(iconSize())))
            } catch (e: Throwable) { }
            style = st
            pushRoute(); pushMe()
        }
    }

    fun setRoute(pts: List<LL>) { route = pts; pushRoute() }
    private fun pushRoute() {
        val st = style ?: return
        try {
            (st.getSource("cl-route") as? GeoJsonSource)?.setGeoJson(
                if (route.size >= 2) FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(route.map { Point.fromLngLat(it.lon, it.lat) })))
                else FeatureCollection.fromFeatures(ArrayList<Feature>()))
        } catch (e: Throwable) { }
    }

    /** Your arrow's picture, and how wide it is on the display (in dp). */
    fun setArrow(b: Bitmap) {
        arrow = b
        try { style?.addImage("cl-arrow", b) } catch (e: Throwable) { }
        size()
    }
    fun setArrowSize(dp: Float) { if (dp != arrowDp) { arrowDp = dp; size() } }
    private fun size() { try { style?.getLayer("cl-me-arrow")?.setProperties(PropertyFactory.iconSize(iconSize())) } catch (e: Throwable) { } }
    // (the map library divides a picture by its density mark, which is the phone's own unless told: on a sharp phone the arrow came out
    // a third of the size it was meant to be on the driver's display)
    private fun iconSize(): Float = arrowDp * (arrow.density.coerceAtLeast(1) / 160f) / arrow.width.coerceAtLeast(1)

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
