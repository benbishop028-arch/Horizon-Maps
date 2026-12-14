@file:Suppress("unused")
package com.mapbox.maps.extension.style.layers.properties.generated

/** A named style setting: its text in the style. */
interface StyleEnum { val value: String }
enum class Visibility(override val value: String) : StyleEnum { VISIBLE("visible"), NONE("none"); override fun toString() = value }
enum class LineCap(override val value: String) : StyleEnum { BUTT("butt"), ROUND("round"), SQUARE("square"); override fun toString() = value }
enum class LineJoin(override val value: String) : StyleEnum { BEVEL("bevel"), ROUND("round"), MITER("miter"), NONE("none"); override fun toString() = value }
enum class IconAnchor(override val value: String) : StyleEnum { CENTER("center"), LEFT("left"), RIGHT("right"), TOP("top"), BOTTOM("bottom"), TOP_LEFT("top-left"), TOP_RIGHT("top-right"), BOTTOM_LEFT("bottom-left"), BOTTOM_RIGHT("bottom-right"); override fun toString() = value }
enum class TextAnchor(override val value: String) : StyleEnum { CENTER("center"), LEFT("left"), RIGHT("right"), TOP("top"), BOTTOM("bottom"), TOP_LEFT("top-left"), TOP_RIGHT("top-right"), BOTTOM_LEFT("bottom-left"), BOTTOM_RIGHT("bottom-right"); override fun toString() = value }
enum class IconPitchAlignment(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"), AUTO("auto"); override fun toString() = value }
enum class IconRotationAlignment(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"), AUTO("auto"); override fun toString() = value }
enum class TextPitchAlignment(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"), AUTO("auto"); override fun toString() = value }
enum class TextRotationAlignment(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"), AUTO("auto"); override fun toString() = value }
enum class CirclePitchAlignment(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"); override fun toString() = value }
enum class CirclePitchScale(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"); override fun toString() = value }
enum class SymbolPlacement(override val value: String) : StyleEnum { POINT("point"), LINE("line"), LINE_CENTER("line-center"); override fun toString() = value }
enum class ModelType(override val value: String) : StyleEnum { COMMON_3D("common-3d"), LOCATION_INDICATOR("location-indicator"); override fun toString() = value }
enum class ModelScaleMode(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"); override fun toString() = value }
enum class LineTranslateAnchor(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"); override fun toString() = value }
enum class HillshadeIlluminationAnchor(override val value: String) : StyleEnum { MAP("map"), VIEWPORT("viewport"); override fun toString() = value }
enum class TextJustify(override val value: String) : StyleEnum { AUTO("auto"), LEFT("left"), CENTER("center"), RIGHT("right"); override fun toString() = value }
enum class TextTransform(override val value: String) : StyleEnum { NONE("none"), UPPERCASE("uppercase"), LOWERCASE("lowercase"); override fun toString() = value }
