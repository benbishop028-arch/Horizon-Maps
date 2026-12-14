@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.android.gestures

open class BaseGesture
class MoveGestureDetector : BaseGesture()
class RotateGestureDetector : BaseGesture()
class StandardScaleGestureDetector : BaseGesture()
class ShoveGestureDetector : BaseGesture() { fun setMaxShoveAngle(deg: Float) {} }
class AndroidGesturesManager { val shoveGestureDetector = ShoveGestureDetector() }
