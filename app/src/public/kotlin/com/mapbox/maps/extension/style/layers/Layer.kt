@file:Suppress("unused")
package com.mapbox.maps.extension.style.layers

import com.mapbox.bindgen.Value
import com.mapbox.maps.Style

/**
 * A map layer, kept as its style data ([data]: id, type, source, filter, zoom range, and its "layout" and "paint" settings). Once it's
 * on a style, changing it changes the style's copy (they are the same data).
 */
abstract class Layer internal constructor(id: String, type: String, source: String?) {
    internal var data: HashMap<String, Value> = HashMap<String, Value>().also { d ->
        d["id"] = Value(id); d["type"] = Value(type); if (source != null) d["source"] = Value(source)
    }
    val layerId: String get() = data["id"]?.contents as? String ?: ""
    val layerType: String get() = data["type"]?.contents as? String ?: ""
    val sourceId: String get() = data["source"]?.contents as? String ?: ""
    internal var style: Style? = null

    internal fun put(key: String, v: Any?) { Style.putProp(data, key, v) }

    open fun visibility(v: Any?): Layer { put("visibility", v); return this }
    open fun minZoom(v: Any?): Layer { put("minzoom", v); return this }
    open fun maxZoom(v: Any?): Layer { put("maxzoom", v); return this }
    open fun filter(v: Any?): Layer { put("filter", v); return this }
    open fun sourceLayer(v: Any?): Layer { put("source-layer", v); return this }
    open fun slot(v: Any?): Layer { put("slot", v); return this }
    open fun circleBlur(v: Any?): Layer { put("circle-blur", v); return this }
    open fun circleColor(v: Any?): Layer { put("circle-color", v); return this }
    open fun circleEmissiveStrength(v: Any?): Layer { put("circle-emissive-strength", v); return this }
    open fun circleOpacity(v: Any?): Layer { put("circle-opacity", v); return this }
    open fun circlePitchAlignment(v: Any?): Layer { put("circle-pitch-alignment", v); return this }
    open fun circlePitchScale(v: Any?): Layer { put("circle-pitch-scale", v); return this }
    open fun circleRadius(v: Any?): Layer { put("circle-radius", v); return this }
    open fun circleStrokeColor(v: Any?): Layer { put("circle-stroke-color", v); return this }
    open fun circleStrokeWidth(v: Any?): Layer { put("circle-stroke-width", v); return this }
    open fun circleStrokeOpacity(v: Any?): Layer { put("circle-stroke-opacity", v); return this }
    open fun circleTranslate(v: Any?): Layer { put("circle-translate", v); return this }
    open fun circleSortKey(v: Any?): Layer { put("circle-sort-key", v); return this }
    open fun clipLayerScope(v: Any?): Layer { put("clip-layer-scope", v); return this }
    open fun clipLayerTypes(v: Any?): Layer { put("clip-layer-types", v); return this }
    open fun fillColor(v: Any?): Layer { put("fill-color", v); return this }
    open fun fillEmissiveStrength(v: Any?): Layer { put("fill-emissive-strength", v); return this }
    open fun fillOpacity(v: Any?): Layer { put("fill-opacity", v); return this }
    open fun fillOutlineColor(v: Any?): Layer { put("fill-outline-color", v); return this }
    open fun fillPattern(v: Any?): Layer { put("fill-pattern", v); return this }
    open fun fillSortKey(v: Any?): Layer { put("fill-sort-key", v); return this }
    open fun fillTranslate(v: Any?): Layer { put("fill-translate", v); return this }
    open fun fillAntialias(v: Any?): Layer { put("fill-antialias", v); return this }
    open fun fillExtrusionBase(v: Any?): Layer { put("fill-extrusion-base", v); return this }
    open fun fillExtrusionColor(v: Any?): Layer { put("fill-extrusion-color", v); return this }
    open fun fillExtrusionEmissiveStrength(v: Any?): Layer { put("fill-extrusion-emissive-strength", v); return this }
    open fun fillExtrusionHeight(v: Any?): Layer { put("fill-extrusion-height", v); return this }
    open fun fillExtrusionOpacity(v: Any?): Layer { put("fill-extrusion-opacity", v); return this }
    open fun fillExtrusionVerticalGradient(v: Any?): Layer { put("fill-extrusion-vertical-gradient", v); return this }
    open fun fillExtrusionEdgeRadius(v: Any?): Layer { put("fill-extrusion-edge-radius", v); return this }
    open fun fillExtrusionTranslate(v: Any?): Layer { put("fill-extrusion-translate", v); return this }
    open fun hillshadeAccentColor(v: Any?): Layer { put("hillshade-accent-color", v); return this }
    open fun hillshadeExaggeration(v: Any?): Layer { put("hillshade-exaggeration", v); return this }
    open fun hillshadeHighlightColor(v: Any?): Layer { put("hillshade-highlight-color", v); return this }
    open fun hillshadeIlluminationAnchor(v: Any?): Layer { put("hillshade-illumination-anchor", v); return this }
    open fun hillshadeShadowColor(v: Any?): Layer { put("hillshade-shadow-color", v); return this }
    open fun hillshadeIlluminationDirection(v: Any?): Layer { put("hillshade-illumination-direction", v); return this }
    open fun iconAllowOverlap(v: Any?): Layer { put("icon-allow-overlap", v); return this }
    open fun iconAnchor(v: Any?): Layer { put("icon-anchor", v); return this }
    open fun iconEmissiveStrength(v: Any?): Layer { put("icon-emissive-strength", v); return this }
    open fun iconIgnorePlacement(v: Any?): Layer { put("icon-ignore-placement", v); return this }
    open fun iconImage(v: Any?): Layer { put("icon-image", v); return this }
    open fun iconOpacity(v: Any?): Layer { put("icon-opacity", v); return this }
    open fun iconPitchAlignment(v: Any?): Layer { put("icon-pitch-alignment", v); return this }
    open fun iconRotate(v: Any?): Layer { put("icon-rotate", v); return this }
    open fun iconRotationAlignment(v: Any?): Layer { put("icon-rotation-alignment", v); return this }
    open fun iconSize(v: Any?): Layer { put("icon-size", v); return this }
    open fun iconOffset(v: Any?): Layer { put("icon-offset", v); return this }
    open fun iconOptional(v: Any?): Layer { put("icon-optional", v); return this }
    open fun iconPadding(v: Any?): Layer { put("icon-padding", v); return this }
    open fun iconKeepUpright(v: Any?): Layer { put("icon-keep-upright", v); return this }
    open fun iconColor(v: Any?): Layer { put("icon-color", v); return this }
    open fun iconHaloColor(v: Any?): Layer { put("icon-halo-color", v); return this }
    open fun iconHaloWidth(v: Any?): Layer { put("icon-halo-width", v); return this }
    open fun iconTranslate(v: Any?): Layer { put("icon-translate", v); return this }
    open fun iconTextFit(v: Any?): Layer { put("icon-text-fit", v); return this }
    open fun lineBlur(v: Any?): Layer { put("line-blur", v); return this }
    open fun lineCap(v: Any?): Layer { put("line-cap", v); return this }
    open fun lineColor(v: Any?): Layer { put("line-color", v); return this }
    open fun lineDasharray(v: Any?): Layer { put("line-dasharray", v); return this }
    open fun lineEmissiveStrength(v: Any?): Layer { put("line-emissive-strength", v); return this }
    open fun lineGradient(v: Any?): Layer { put("line-gradient", v); return this }
    open fun lineJoin(v: Any?): Layer { put("line-join", v); return this }
    open fun lineOffset(v: Any?): Layer { put("line-offset", v); return this }
    open fun lineOpacity(v: Any?): Layer { put("line-opacity", v); return this }
    open fun linePattern(v: Any?): Layer { put("line-pattern", v); return this }
    open fun lineSortKey(v: Any?): Layer { put("line-sort-key", v); return this }
    open fun lineTranslate(v: Any?): Layer { put("line-translate", v); return this }
    open fun lineTranslateAnchor(v: Any?): Layer { put("line-translate-anchor", v); return this }
    open fun lineWidth(v: Any?): Layer { put("line-width", v); return this }
    open fun lineGapWidth(v: Any?): Layer { put("line-gap-width", v); return this }
    open fun lineMiterLimit(v: Any?): Layer { put("line-miter-limit", v); return this }
    open fun lineRoundLimit(v: Any?): Layer { put("line-round-limit", v); return this }
    open fun lineOcclusionOpacity(v: Any?): Layer { put("line-occlusion-opacity", v); return this }
    open fun lineZOffset(v: Any?): Layer { put("line-z-offset", v); return this }
    open fun lineTrimOffset(v: Any?): Layer { put("line-trim-offset", v); return this }
    open fun modelCastShadows(v: Any?): Layer { put("model-cast-shadows", v); return this }
    open fun modelColor(v: Any?): Layer { put("model-color", v); return this }
    open fun modelColorMixIntensity(v: Any?): Layer { put("model-color-mix-intensity", v); return this }
    open fun modelEmissiveStrength(v: Any?): Layer { put("model-emissive-strength", v); return this }
    open fun modelId(v: Any?): Layer { put("model-id", v); return this }
    open fun modelOpacity(v: Any?): Layer { put("model-opacity", v); return this }
    open fun modelReceiveShadows(v: Any?): Layer { put("model-receive-shadows", v); return this }
    open fun modelRotation(v: Any?): Layer { put("model-rotation", v); return this }
    open fun modelScale(v: Any?): Layer { put("model-scale", v); return this }
    open fun modelScaleMode(v: Any?): Layer { put("model-scale-mode", v); return this }
    open fun modelType(v: Any?): Layer { put("model-type", v); return this }
    open fun modelTranslation(v: Any?): Layer { put("model-translation", v); return this }
    open fun rasterEmissiveStrength(v: Any?): Layer { put("raster-emissive-strength", v); return this }
    open fun rasterFadeDuration(v: Any?): Layer { put("raster-fade-duration", v); return this }
    open fun rasterOpacity(v: Any?): Layer { put("raster-opacity", v); return this }
    open fun rasterBrightnessMin(v: Any?): Layer { put("raster-brightness-min", v); return this }
    open fun rasterBrightnessMax(v: Any?): Layer { put("raster-brightness-max", v); return this }
    open fun rasterSaturation(v: Any?): Layer { put("raster-saturation", v); return this }
    open fun rasterContrast(v: Any?): Layer { put("raster-contrast", v); return this }
    open fun rasterResampling(v: Any?): Layer { put("raster-resampling", v); return this }
    open fun symbolPlacement(v: Any?): Layer { put("symbol-placement", v); return this }
    open fun symbolSortKey(v: Any?): Layer { put("symbol-sort-key", v); return this }
    open fun symbolSpacing(v: Any?): Layer { put("symbol-spacing", v); return this }
    open fun symbolZOrder(v: Any?): Layer { put("symbol-z-order", v); return this }
    open fun symbolAvoidEdges(v: Any?): Layer { put("symbol-avoid-edges", v); return this }
    open fun textAnchor(v: Any?): Layer { put("text-anchor", v); return this }
    open fun textColor(v: Any?): Layer { put("text-color", v); return this }
    open fun textEmissiveStrength(v: Any?): Layer { put("text-emissive-strength", v); return this }
    open fun textField(v: Any?): Layer { put("text-field", v); return this }
    open fun textFont(v: Any?): Layer { put("text-font", v); return this }
    open fun textHaloColor(v: Any?): Layer { put("text-halo-color", v); return this }
    open fun textHaloWidth(v: Any?): Layer { put("text-halo-width", v); return this }
    open fun textHaloBlur(v: Any?): Layer { put("text-halo-blur", v); return this }
    open fun textMaxWidth(v: Any?): Layer { put("text-max-width", v); return this }
    open fun textOffset(v: Any?): Layer { put("text-offset", v); return this }
    open fun textOptional(v: Any?): Layer { put("text-optional", v); return this }
    open fun textSize(v: Any?): Layer { put("text-size", v); return this }
    open fun textAllowOverlap(v: Any?): Layer { put("text-allow-overlap", v); return this }
    open fun textIgnorePlacement(v: Any?): Layer { put("text-ignore-placement", v); return this }
    open fun textLetterSpacing(v: Any?): Layer { put("text-letter-spacing", v); return this }
    open fun textLineHeight(v: Any?): Layer { put("text-line-height", v); return this }
    open fun textJustify(v: Any?): Layer { put("text-justify", v); return this }
    open fun textPadding(v: Any?): Layer { put("text-padding", v); return this }
    open fun textRotationAlignment(v: Any?): Layer { put("text-rotation-alignment", v); return this }
    open fun textPitchAlignment(v: Any?): Layer { put("text-pitch-alignment", v); return this }
    open fun textKeepUpright(v: Any?): Layer { put("text-keep-upright", v); return this }
    open fun textTransform(v: Any?): Layer { put("text-transform", v); return this }
    open fun textRadialOffset(v: Any?): Layer { put("text-radial-offset", v); return this }
    open fun textVariableAnchor(v: Any?): Layer { put("text-variable-anchor", v); return this }
    open fun textOpacity(v: Any?): Layer { put("text-opacity", v); return this }
    open fun textTranslate(v: Any?): Layer { put("text-translate", v); return this }
    open fun textMaxAngle(v: Any?): Layer { put("text-max-angle", v); return this }
}

/** A layer whose settings hand back its own kind (so a chain of settings stays a LineLayer, a ModelLayer...). */
abstract class TypedLayer<T : TypedLayer<T>> internal constructor(id: String, type: String, source: String?) : Layer(id, type, source) {
    override fun visibility(v: Any?): T { put("visibility", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun minZoom(v: Any?): T { put("minzoom", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun maxZoom(v: Any?): T { put("maxzoom", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun filter(v: Any?): T { put("filter", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun sourceLayer(v: Any?): T { put("source-layer", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun slot(v: Any?): T { put("slot", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleBlur(v: Any?): T { put("circle-blur", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleColor(v: Any?): T { put("circle-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleEmissiveStrength(v: Any?): T { put("circle-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleOpacity(v: Any?): T { put("circle-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circlePitchAlignment(v: Any?): T { put("circle-pitch-alignment", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circlePitchScale(v: Any?): T { put("circle-pitch-scale", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleRadius(v: Any?): T { put("circle-radius", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleStrokeColor(v: Any?): T { put("circle-stroke-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleStrokeWidth(v: Any?): T { put("circle-stroke-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleStrokeOpacity(v: Any?): T { put("circle-stroke-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleTranslate(v: Any?): T { put("circle-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun circleSortKey(v: Any?): T { put("circle-sort-key", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun clipLayerScope(v: Any?): T { put("clip-layer-scope", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun clipLayerTypes(v: Any?): T { put("clip-layer-types", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillColor(v: Any?): T { put("fill-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillEmissiveStrength(v: Any?): T { put("fill-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillOpacity(v: Any?): T { put("fill-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillOutlineColor(v: Any?): T { put("fill-outline-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillPattern(v: Any?): T { put("fill-pattern", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillSortKey(v: Any?): T { put("fill-sort-key", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillTranslate(v: Any?): T { put("fill-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillAntialias(v: Any?): T { put("fill-antialias", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionBase(v: Any?): T { put("fill-extrusion-base", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionColor(v: Any?): T { put("fill-extrusion-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionEmissiveStrength(v: Any?): T { put("fill-extrusion-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionHeight(v: Any?): T { put("fill-extrusion-height", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionOpacity(v: Any?): T { put("fill-extrusion-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionVerticalGradient(v: Any?): T { put("fill-extrusion-vertical-gradient", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionEdgeRadius(v: Any?): T { put("fill-extrusion-edge-radius", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun fillExtrusionTranslate(v: Any?): T { put("fill-extrusion-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeAccentColor(v: Any?): T { put("hillshade-accent-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeExaggeration(v: Any?): T { put("hillshade-exaggeration", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeHighlightColor(v: Any?): T { put("hillshade-highlight-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeIlluminationAnchor(v: Any?): T { put("hillshade-illumination-anchor", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeShadowColor(v: Any?): T { put("hillshade-shadow-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun hillshadeIlluminationDirection(v: Any?): T { put("hillshade-illumination-direction", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconAllowOverlap(v: Any?): T { put("icon-allow-overlap", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconAnchor(v: Any?): T { put("icon-anchor", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconEmissiveStrength(v: Any?): T { put("icon-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconIgnorePlacement(v: Any?): T { put("icon-ignore-placement", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconImage(v: Any?): T { put("icon-image", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconOpacity(v: Any?): T { put("icon-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconPitchAlignment(v: Any?): T { put("icon-pitch-alignment", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconRotate(v: Any?): T { put("icon-rotate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconRotationAlignment(v: Any?): T { put("icon-rotation-alignment", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconSize(v: Any?): T { put("icon-size", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconOffset(v: Any?): T { put("icon-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconOptional(v: Any?): T { put("icon-optional", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconPadding(v: Any?): T { put("icon-padding", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconKeepUpright(v: Any?): T { put("icon-keep-upright", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconColor(v: Any?): T { put("icon-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconHaloColor(v: Any?): T { put("icon-halo-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconHaloWidth(v: Any?): T { put("icon-halo-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconTranslate(v: Any?): T { put("icon-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun iconTextFit(v: Any?): T { put("icon-text-fit", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineBlur(v: Any?): T { put("line-blur", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineCap(v: Any?): T { put("line-cap", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineColor(v: Any?): T { put("line-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineDasharray(v: Any?): T { put("line-dasharray", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineEmissiveStrength(v: Any?): T { put("line-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineGradient(v: Any?): T { put("line-gradient", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineJoin(v: Any?): T { put("line-join", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineOffset(v: Any?): T { put("line-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineOpacity(v: Any?): T { put("line-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun linePattern(v: Any?): T { put("line-pattern", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineSortKey(v: Any?): T { put("line-sort-key", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineTranslate(v: Any?): T { put("line-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineTranslateAnchor(v: Any?): T { put("line-translate-anchor", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineWidth(v: Any?): T { put("line-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineGapWidth(v: Any?): T { put("line-gap-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineMiterLimit(v: Any?): T { put("line-miter-limit", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineRoundLimit(v: Any?): T { put("line-round-limit", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineOcclusionOpacity(v: Any?): T { put("line-occlusion-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineZOffset(v: Any?): T { put("line-z-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun lineTrimOffset(v: Any?): T { put("line-trim-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelCastShadows(v: Any?): T { put("model-cast-shadows", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelColor(v: Any?): T { put("model-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelColorMixIntensity(v: Any?): T { put("model-color-mix-intensity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelEmissiveStrength(v: Any?): T { put("model-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelId(v: Any?): T { put("model-id", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelOpacity(v: Any?): T { put("model-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelReceiveShadows(v: Any?): T { put("model-receive-shadows", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelRotation(v: Any?): T { put("model-rotation", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelScale(v: Any?): T { put("model-scale", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelScaleMode(v: Any?): T { put("model-scale-mode", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelType(v: Any?): T { put("model-type", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun modelTranslation(v: Any?): T { put("model-translation", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterEmissiveStrength(v: Any?): T { put("raster-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterFadeDuration(v: Any?): T { put("raster-fade-duration", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterOpacity(v: Any?): T { put("raster-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterBrightnessMin(v: Any?): T { put("raster-brightness-min", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterBrightnessMax(v: Any?): T { put("raster-brightness-max", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterSaturation(v: Any?): T { put("raster-saturation", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterContrast(v: Any?): T { put("raster-contrast", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun rasterResampling(v: Any?): T { put("raster-resampling", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun symbolPlacement(v: Any?): T { put("symbol-placement", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun symbolSortKey(v: Any?): T { put("symbol-sort-key", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun symbolSpacing(v: Any?): T { put("symbol-spacing", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun symbolZOrder(v: Any?): T { put("symbol-z-order", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun symbolAvoidEdges(v: Any?): T { put("symbol-avoid-edges", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textAnchor(v: Any?): T { put("text-anchor", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textColor(v: Any?): T { put("text-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textEmissiveStrength(v: Any?): T { put("text-emissive-strength", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textField(v: Any?): T { put("text-field", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textFont(v: Any?): T { put("text-font", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textHaloColor(v: Any?): T { put("text-halo-color", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textHaloWidth(v: Any?): T { put("text-halo-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textHaloBlur(v: Any?): T { put("text-halo-blur", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textMaxWidth(v: Any?): T { put("text-max-width", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textOffset(v: Any?): T { put("text-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textOptional(v: Any?): T { put("text-optional", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textSize(v: Any?): T { put("text-size", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textAllowOverlap(v: Any?): T { put("text-allow-overlap", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textIgnorePlacement(v: Any?): T { put("text-ignore-placement", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textLetterSpacing(v: Any?): T { put("text-letter-spacing", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textLineHeight(v: Any?): T { put("text-line-height", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textJustify(v: Any?): T { put("text-justify", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textPadding(v: Any?): T { put("text-padding", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textRotationAlignment(v: Any?): T { put("text-rotation-alignment", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textPitchAlignment(v: Any?): T { put("text-pitch-alignment", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textKeepUpright(v: Any?): T { put("text-keep-upright", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textTransform(v: Any?): T { put("text-transform", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textRadialOffset(v: Any?): T { put("text-radial-offset", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textVariableAnchor(v: Any?): T { put("text-variable-anchor", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textOpacity(v: Any?): T { put("text-opacity", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textTranslate(v: Any?): T { put("text-translate", v); @Suppress("UNCHECKED_CAST") return this as T }
    override fun textMaxAngle(v: Any?): T { put("text-max-angle", v); @Suppress("UNCHECKED_CAST") return this as T }
}

fun Style.addLayer(layer: Layer) = addLayerAt(layer, null, false)
fun Style.addLayerBelow(layer: Layer, below: String?) = addLayerAt(layer, below, false)
fun Style.addLayerAbove(layer: Layer, above: String?) = addLayerAt(layer, above, true)
fun Style.addLayerAt(layer: Layer, index: Int) = addLayerAt(layer, styleLayers.getOrNull(index)?.id, false)
fun Style.getLayer(layerId: String): Layer? = layerFor(layerId)
