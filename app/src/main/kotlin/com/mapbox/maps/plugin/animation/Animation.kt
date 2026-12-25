@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps.plugin.animation

import com.mapbox.common.Cancelable
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.MapboxMap

/** How a camera move is animated (the kept camera jumps straight there in the GitHub version). */
class MapAnimationOptions private constructor(val duration: Long?) {
    class Builder { private var d: Long? = null; fun duration(v: Long) { d = v }; fun startDelay(v: Long) {}; fun interpolator(v: Any?) {}; fun owner(v: String?) {}; fun build() = MapAnimationOptions(d) }
    companion object { fun mapAnimationOptions(block: Builder.() -> Unit): MapAnimationOptions = Builder().apply(block).build() }
}
fun MapboxMap.easeTo(cameraOptions: CameraOptions, animationOptions: MapAnimationOptions? = null, animatorListener: android.animation.Animator.AnimatorListener? = null): Cancelable {
    setCamera(cameraOptions)
    if (animatorListener != null) {
        val a = android.animation.ValueAnimator()
        android.os.Handler(android.os.Looper.getMainLooper()).post { try { animatorListener.onAnimationStart(a); animatorListener.onAnimationEnd(a) } catch (e: Throwable) { } }
    }
    return Cancelable { }
}
fun MapboxMap.flyTo(cameraOptions: CameraOptions, animationOptions: MapAnimationOptions? = null, animatorListener: android.animation.Animator.AnimatorListener? = null): Cancelable = easeTo(cameraOptions, animationOptions, animatorListener)

class CameraAnimationsPlugin internal constructor() { fun cancelAllAnimators(exceptOwnerList: List<String> = emptyList()) {} }
private val plugins = java.util.WeakHashMap<MapView, CameraAnimationsPlugin>()
val MapView.camera: CameraAnimationsPlugin get() = synchronized(plugins) { plugins.getOrPut(this) { CameraAnimationsPlugin() } }
