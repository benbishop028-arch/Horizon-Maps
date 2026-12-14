@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.plugin.gestures

import com.mapbox.android.gestures.AndroidGesturesManager
import com.mapbox.android.gestures.MoveGestureDetector
import com.mapbox.android.gestures.RotateGestureDetector
import com.mapbox.android.gestures.ShoveGestureDetector
import com.mapbox.android.gestures.StandardScaleGestureDetector
import com.mapbox.geojson.Point
import com.mapbox.maps.MapView

fun interface OnMapClickListener { fun onMapClick(point: Point): Boolean }
fun interface OnMapLongClickListener { fun onMapLongClick(point: Point): Boolean }
interface OnMoveListener { fun onMoveBegin(detector: MoveGestureDetector); fun onMove(detector: MoveGestureDetector): Boolean; fun onMoveEnd(detector: MoveGestureDetector) }
interface OnScaleListener { fun onScaleBegin(detector: StandardScaleGestureDetector); fun onScale(detector: StandardScaleGestureDetector); fun onScaleEnd(detector: StandardScaleGestureDetector) }
interface OnRotateListener { fun onRotateBegin(detector: RotateGestureDetector); fun onRotate(detector: RotateGestureDetector); fun onRotateEnd(detector: RotateGestureDetector) }
interface OnShoveListener { fun onShoveBegin(detector: ShoveGestureDetector); fun onShove(detector: ShoveGestureDetector); fun onShoveEnd(detector: ShoveGestureDetector) }

/** The map's touch handling (the MapLibre map in front takes the touches in the GitHub version). */
class GesturesPlugin internal constructor() {
    var rotateEnabled = true; var pitchEnabled = true; var scrollEnabled = true; var pinchToZoomEnabled = true
    var doubleTapToZoomInEnabled = true; var doubleTouchToZoomOutEnabled = true; var quickZoomEnabled = true
    private val manager = AndroidGesturesManager()
    fun getGesturesManager(): AndroidGesturesManager = manager
    fun addOnMapClickListener(l: OnMapClickListener) {}
    fun removeOnMapClickListener(l: OnMapClickListener) {}
    fun addOnMapLongClickListener(l: OnMapLongClickListener) {}
    fun removeOnMapLongClickListener(l: OnMapLongClickListener) {}
    fun addOnMoveListener(l: OnMoveListener) {}
    fun addOnScaleListener(l: OnScaleListener) {}
    fun addOnRotateListener(l: OnRotateListener) {}
    fun addOnShoveListener(l: OnShoveListener) {}
}
private val plugins = java.util.WeakHashMap<MapView, GesturesPlugin>()
val MapView.gestures: GesturesPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { GesturesPlugin() } }
