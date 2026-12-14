@file:Suppress("unused", "UNUSED_PARAMETER")
package com.mapbox.maps

import com.mapbox.bindgen.Expected
import com.mapbox.bindgen.None
import com.mapbox.bindgen.Value
import com.mapbox.maps.extension.style.layers.Layer
import com.mapbox.maps.extension.style.layers.properties.generated.StyleEnum

class StyleObjectInfo(val id: String, val type: String)
enum class StylePropertyValueKind { UNDEFINED, CONSTANT, EXPRESSION, TRANSITION }
class StylePropertyValue(val value: Value, val kind: StylePropertyValueKind)
class LayerPosition(val above: String?, val below: String?, val at: Int?)
/** A picture for the map (the GitHub version keeps only its pixels). */
class Image(val bitmap: android.graphics.Bitmap)
fun android.graphics.Bitmap.toMapboxImage(): Image = Image(this)

/**
 * The style: the app's own layers and sources as data, in drawing order. Nothing draws it: the MapLibre map is given a copy of the
 * layers (see MapBinding's mirror). No base map is kept (the MapLibre map has its own).
 */
class Style internal constructor(val styleURI: String) {
    private val layers = ArrayList<HashMap<String, Value>>()
    private val sources = LinkedHashMap<String, Any>()
    private val images = HashSet<String>()
    private val models = HashSet<String>()

    fun isValid(): Boolean = true
    fun isStyleLoaded(): Boolean = true

    private fun idOf(l: HashMap<String, Value>) = l["id"]?.contents as? String ?: ""
    private fun find(id: String): HashMap<String, Value>? = layers.firstOrNull { idOf(it) == id }
    private fun ok(): Expected<String, None> = Expected(null, None.getInstance())
    private fun bad(why: String): Expected<String, None> = Expected(why, null)

    val styleLayers: List<StyleObjectInfo> get() = layers.map { StyleObjectInfo(idOf(it), it["type"]?.contents as? String ?: "") }
    val styleSources: List<StyleObjectInfo> get() = sources.map { (id, s) -> StyleObjectInfo(id, (s as? com.mapbox.maps.extension.style.sources.Source)?.type ?: ((s as? Value)?.let { (it.contents as? Map<*, *>)?.get("type") as? Value }?.contents as? String ?: "")) }

    fun styleLayerExists(layerId: String): Boolean = find(layerId) != null
    fun styleSourceExists(sourceId: String): Boolean = sources.containsKey(sourceId)

    fun getStyleLayerProperty(layerId: String, property: String): StylePropertyValue {
        val l = find(layerId) ?: return StylePropertyValue(Value.nullValue(), StylePropertyValueKind.UNDEFINED)
        val v = getProp(l, property) ?: return StylePropertyValue(Value.nullValue(), StylePropertyValueKind.UNDEFINED)
        return StylePropertyValue(v, if (v.contents is List<*>) StylePropertyValueKind.EXPRESSION else StylePropertyValueKind.CONSTANT)
    }
    fun getStyleLayerProperties(layerId: String): Expected<String, Value> {
        val l = find(layerId) ?: return Expected("no layer $layerId", null)
        return Expected(null, Value(HashMap(l)))
    }
    fun setStyleLayerProperty(layerId: String, property: String, value: Value): Expected<String, None> {
        val l = find(layerId) ?: return bad("no layer $layerId")
        putProp(l, property, value); return ok()
    }
    fun setStyleLayerProperties(layerId: String, properties: Value): Expected<String, None> {
        val l = find(layerId) ?: return bad("no layer $layerId")
        (properties.contents as? Map<*, *>)?.forEach { (k, v) -> if (k is String && k != "id") putProp(l, k, v) }
        return ok()
    }
    fun addStyleLayer(parameters: Value, position: LayerPosition?): Expected<String, None> {
        val m = HashMap<String, Value>()
        (parameters.contents as? Map<*, *>)?.forEach { (k, v) -> if (k is String && v is Value) m[k] = v }
        val id = idOf(m); if (id.isEmpty() || find(id) != null) return bad("layer $id")
        insert(m, position?.below ?: position?.above, position?.above != null && position.below == null)
        return ok()
    }
    fun removeStyleLayer(layerId: String): Expected<String, None> { layers.removeAll { idOf(it) == layerId }; return ok() }
    fun moveStyleLayer(layerId: String, position: LayerPosition?): Expected<String, None> {
        val l = find(layerId) ?: return bad("no layer"); layers.remove(l); insert(l, position?.below ?: position?.above, position?.above != null && position.below == null); return ok()
    }

    fun addStyleSource(sourceId: String, properties: Value): Expected<String, None> { if (sources.containsKey(sourceId)) return bad("exists"); sources[sourceId] = properties; return ok() }
    fun removeStyleSource(sourceId: String): Expected<String, None> { sources.remove(sourceId); return ok() }
    fun setStyleSourceProperty(sourceId: String, property: String, value: Value): Expected<String, None> = if (sources.containsKey(sourceId)) ok() else bad("no source")
    fun setStyleSourceProperties(sourceId: String, properties: Value): Expected<String, None> = ok()

    fun addStyleImage(imageId: String, scale: Float, image: Image, sdf: Boolean, stretchX: List<Any?>, stretchY: List<Any?>, content: Any?): Expected<String, None> { images += imageId; return ok() }
    fun hasStyleImage(imageId: String): Boolean = imageId in images
    fun removeStyleImage(imageId: String): Expected<String, None> { images -= imageId; return ok() }
    fun addStyleModel(modelId: String, modelUri: String): Expected<String, None> { models += modelId; return ok() }
    fun hasStyleModel(modelId: String): Boolean = modelId in models
    fun removeStyleModel(modelId: String): Expected<String, None> { models -= modelId; return ok() }
    fun setStyleImportConfigProperty(importId: String, config: String, value: Value): Expected<String, None> = ok()
    fun setStyleImportConfigProperties(importId: String, configs: HashMap<String, Value>): Expected<String, None> = ok()
    fun setStyleLights(lights: Value): Expected<String, None> = ok()
    fun setStyleTerrain(properties: Value): Expected<String, None> = ok()
    fun setStyleAtmosphere(properties: Value): Expected<String, None> = ok()

    // ---- for the layer and source stand-ins ----
    internal fun addLayerAt(layer: Layer, ref: String?, above: Boolean) {
        val id = layer.layerId
        if (find(id) != null) throw IllegalStateException("Layer $id already exists")
        insert(layer.data, ref, above)
        layer.style = this
    }
    private fun insert(m: HashMap<String, Value>, ref: String?, above: Boolean) {
        val i = if (ref == null) -1 else layers.indexOfFirst { idOf(it) == ref }
        if (i < 0) layers += m else layers.add(if (above) i + 1 else i, m)
    }
    internal fun layerFor(id: String): Layer? {
        val m = find(id) ?: return null
        val src = m["source"]?.contents as? String ?: ""
        val l: Layer = when (m["type"]?.contents as? String) {
            "line" -> com.mapbox.maps.extension.style.layers.generated.LineLayer(id, src)
            "symbol" -> com.mapbox.maps.extension.style.layers.generated.SymbolLayer(id, src)
            "fill" -> com.mapbox.maps.extension.style.layers.generated.FillLayer(id, src)
            "circle" -> com.mapbox.maps.extension.style.layers.generated.CircleLayer(id, src)
            "fill-extrusion" -> com.mapbox.maps.extension.style.layers.generated.FillExtrusionLayer(id, src)
            "raster" -> com.mapbox.maps.extension.style.layers.generated.RasterLayer(id, src)
            "hillshade" -> com.mapbox.maps.extension.style.layers.generated.HillshadeLayer(id, src)
            "model" -> com.mapbox.maps.extension.style.layers.generated.ModelLayer(id, src)
            "clip" -> com.mapbox.maps.extension.style.layers.generated.ClipLayer(id, src)
            else -> com.mapbox.maps.extension.style.layers.generated.BackgroundLayer(id)
        }
        l.data = m; l.style = this
        return l
    }
    internal fun addSourceObj(id: String, s: Any) { if (sources.containsKey(id)) throw IllegalStateException("Source $id already exists"); sources[id] = s }
    internal fun sourceObj(id: String): Any? = sources[id]
    /** (for the source helpers, which are inline) */
    fun sourceObjPublic(id: String): Any? = sources[id]

    fun interface OnStyleLoaded { fun onStyleLoaded(style: Style) }

    companion object {
        const val STANDARD = "mapbox://styles/mapbox/standard"
        const val STANDARD_SATELLITE = "mapbox://styles/mapbox/standard-satellite"
        const val MAPBOX_STREETS = "mapbox://styles/mapbox/streets-v12"
        const val OUTDOORS = "mapbox://styles/mapbox/outdoors-v12"
        const val LIGHT = "mapbox://styles/mapbox/light-v11"
        const val DARK = "mapbox://styles/mapbox/dark-v11"
        const val SATELLITE = "mapbox://styles/mapbox/satellite-v9"
        const val SATELLITE_STREETS = "mapbox://styles/mapbox/satellite-streets-v12"

        private val TOP = setOf("id", "type", "source", "source-layer", "minzoom", "maxzoom", "filter", "slot")
        /** Whether a setting goes under "layout" (the rest are "paint"), as the style rules have it. */
        internal fun isLayout(key: String): Boolean = when {
            key == "visibility" || key.startsWith("symbol-") || key.endsWith("-sort-key") -> true
            key in setOf("line-cap", "line-join", "line-miter-limit", "line-round-limit", "model-id", "clip-layer-types", "clip-layer-scope", "fill-extrusion-edge-radius") -> true
            key.startsWith("icon-") || key.startsWith("text-") ->
                !(key.endsWith("-color") || key.contains("-halo-") || key.endsWith("-opacity") || key.contains("-translate") || key.endsWith("-emissive-strength") || key.contains("-occlusion-"))
            else -> false
        }
        private fun asValue(key: String, v: Any?): Value = when (v) {
            is Value -> v
            is StyleEnum -> Value(v.value)
            is Int -> if (key.endsWith("color")) Value(String.format(java.util.Locale.US, "rgba(%d, %d, %d, %.3f)", (v shr 16) and 255, (v shr 8) and 255, v and 255, ((v ushr 24) and 255) / 255.0)) else Value(v.toDouble())
            is Long -> Value(v.toDouble())
            is Float -> Value(v.toDouble())
            else -> Value.of(v)
        }
        internal fun putProp(l: HashMap<String, Value>, key: String, v: Any?) {
            val value = asValue(key, v)
            if (key in TOP) { if (value.contents == null) l.remove(key) else l[key] = value; return }
            val sect = if (isLayout(key)) "layout" else "paint"
            @Suppress("UNCHECKED_CAST")
            val m = (l[sect]?.contents as? HashMap<String, Value>) ?: HashMap<String, Value>().also { l[sect] = Value(it) }
            if (value.contents == null) m.remove(key) else m[key] = value
        }
        internal fun getProp(l: HashMap<String, Value>, key: String): Value? {
            if (key in TOP) return l[key]
            return ((l[if (isLayout(key)) "layout" else "paint"]?.contents as? Map<*, *>)?.get(key)) as? Value
        }
    }
}
