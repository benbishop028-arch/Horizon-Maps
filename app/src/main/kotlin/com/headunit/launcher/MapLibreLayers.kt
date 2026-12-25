package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LayoutPropertyValue
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PaintPropertyValue
import org.maplibre.android.style.layers.PropertyValue
import org.maplibre.android.style.layers.SymbolLayer

/**
 * One of the Mapbox map's layers (its style rules, as Mapbox gives them) made into the same layer on the MapLibre map: the settings
 * MapLibre doesn't have are left out, the fonts become the MapLibre map's own, sizes are made smaller by [fromJson]'s k (the Mapbox map
 * draws at a lower resolution) and zoom levels are moved by its shift (so each thing appears at the same place on screen).
 */
internal object MapLibreLayers {
    /** Settings MapLibre has (anything else, Mapbox's own, is left out). */
    private val KNOWN = setOf(
        "circle-blur", "circle-color", "circle-opacity", "circle-pitch-alignment", "circle-pitch-scale", "circle-radius", "circle-sort-key",
        "circle-stroke-color", "circle-stroke-opacity", "circle-stroke-width", "circle-translate", "circle-translate-anchor",
        "fill-antialias", "fill-color", "fill-opacity", "fill-outline-color", "fill-pattern", "fill-sort-key", "fill-translate", "fill-translate-anchor",
        "fill-extrusion-base", "fill-extrusion-color", "fill-extrusion-height", "fill-extrusion-opacity", "fill-extrusion-pattern",
        "fill-extrusion-translate", "fill-extrusion-translate-anchor", "fill-extrusion-vertical-gradient",
        "icon-allow-overlap", "icon-anchor", "icon-color", "icon-halo-blur", "icon-halo-color", "icon-halo-width", "icon-ignore-placement",
        "icon-image", "icon-keep-upright", "icon-offset", "icon-opacity", "icon-optional", "icon-padding", "icon-pitch-alignment", "icon-rotate",
        "icon-rotation-alignment", "icon-size", "icon-text-fit", "icon-text-fit-padding", "icon-translate", "icon-translate-anchor",
        "line-blur", "line-cap", "line-color", "line-dasharray", "line-gap-width", "line-gradient", "line-join", "line-miter-limit", "line-offset",
        "line-opacity", "line-pattern", "line-round-limit", "line-sort-key", "line-translate", "line-translate-anchor", "line-width",
        "symbol-avoid-edges", "symbol-placement", "symbol-sort-key", "symbol-spacing", "symbol-z-order",
        "text-allow-overlap", "text-anchor", "text-color", "text-field", "text-font", "text-halo-blur", "text-halo-color", "text-halo-width",
        "text-ignore-placement", "text-justify", "text-keep-upright", "text-letter-spacing", "text-line-height", "text-max-angle", "text-max-width",
        "text-offset", "text-opacity", "text-optional", "text-padding", "text-pitch-alignment", "text-radial-offset", "text-rotate",
        "text-rotation-alignment", "text-size", "text-transform", "text-translate", "text-translate-anchor", "text-variable-anchor",
        "text-writing-mode", "visibility")
    /** Sizes in screen pixels (made smaller by k). */
    private val SIZES = setOf("icon-size", "text-size", "line-width", "line-gap-width", "line-offset", "line-blur", "circle-radius",
        "circle-stroke-width", "text-halo-width", "text-halo-blur", "icon-halo-width", "icon-padding", "text-padding", "symbol-spacing")
    /** Settings whose value is a plain list (not a rule). */
    private val LISTS = setOf("text-offset", "icon-offset", "line-dasharray", "icon-text-fit-padding", "text-variable-anchor", "circle-translate",
        "icon-translate", "text-translate", "line-translate", "fill-translate", "fill-extrusion-translate")
    private val OPS = setOf("literal", "case", "match", "step", "interpolate", "coalesce", "get", "let", "var", "*", "+", "-", "/", "array", "to-number")

    fun fromJson(j: JSONObject, k: Double, shift: Double): Layer? {
        val id = j.optString("id"); val source = j.optString("source")
        if (id.isEmpty() || source.isEmpty()) return null
        val l: Layer = when (j.optString("type")) {
            "symbol" -> SymbolLayer(id, source); "line" -> LineLayer(id, source); "fill" -> FillLayer(id, source)
            "circle" -> CircleLayer(id, source); "fill-extrusion" -> FillExtrusionLayer(id, source)
            else -> return null
        }
        if (j.has("minzoom")) l.minZoom = Math.max(0.0, j.optDouble("minzoom") + shift).toFloat()
        if (j.has("maxzoom")) l.maxZoom = Math.min(24.0, j.optDouble("maxzoom") + shift).toFloat()
        j.opt("filter")?.let { f ->
            if (f is JSONArray) try {
                val e = Expression.raw(shifted(f, shift).toString())
                when (l) {
                    is SymbolLayer -> l.setFilter(e); is LineLayer -> l.setFilter(e); is FillLayer -> l.setFilter(e)
                    is CircleLayer -> l.setFilter(e); is FillExtrusionLayer -> l.setFilter(e)
                }
            } catch (e: Throwable) { }
        }
        // (the settings, whether given grouped as "layout" and "paint" or all at the top: which kind each is goes by its name)
        for (o in listOf(j.optJSONObject("layout"), j.optJSONObject("paint"), j)) {
            if (o == null) continue
            for (key in o.keys()) {
                if (key !in KNOWN) continue
                val pv = try { value(key, o.get(key), k, shift, !isLayout(key)) } catch (e: Throwable) { null } ?: continue
                try { l.setProperties(pv) } catch (e: Throwable) { }
            }
        }
        return l
    }

    private fun isLayout(key: String): Boolean = when {
        key == "visibility" || key.startsWith("symbol-") || key.endsWith("-sort-key") -> true
        key in setOf("line-cap", "line-join", "line-miter-limit", "line-round-limit") -> true
        key.startsWith("icon-") || key.startsWith("text-") ->
            !(key.endsWith("-color") || key.contains("-halo-") || key.endsWith("-opacity") || key.contains("-translate"))
        else -> false
    }

    private fun value(key: String, v0: Any, k: Double, shift: Double, paint: Boolean): PropertyValue<*>? {
        fun <T> pv(x: T): PropertyValue<*> = if (paint) PaintPropertyValue(key, x) else LayoutPropertyValue(key, x)
        if (key == "text-font") {
            val s = v0.toString()
            val font = if (Regex("Bold|Medium|Semi|Black|Heavy|Demi").containsMatchIn(s)) "Noto Sans Bold" else if (s.contains("Italic")) "Noto Sans Italic" else "Noto Sans Regular"
            return pv(arrayOf(font))
        }
        if (key == "visibility") return pv(v0.toString())
        var v: Any = if (shift != 0.0 && v0 is JSONArray) shifted(v0, shift) else v0
        if (key in SIZES && k != 1.0) v = scaled(v, k)
        return when (v) {
            is Number -> pv(v.toFloat())
            is Boolean -> pv(v)
            is String -> pv(v)
            is JSONArray -> {
                var a: JSONArray = v
                if (a.length() == 2 && a.opt(0) == "literal" && a.opt(1) is JSONArray) a = a.getJSONArray(1)
                else if (key !in LISTS || (a.length() > 0 && a.opt(0) is String && a.optString(0) in OPS)) return pv(Expression.raw(a.toString()))
                if (key in LISTS && a.length() > 0 && a.opt(0) is String) pv(Array(a.length()) { a.optString(it) })
                else pv(Array(a.length()) { a.optDouble(it).toFloat() })
            }
            else -> null
        }
    }

    private fun isZoom(x: Any?) = x is JSONArray && x.length() == 1 && x.opt(0) == "zoom"

    /** The rule with every zoom level in it moved by [d]. */
    private fun shifted(a: JSONArray, d: Double): JSONArray {
        val out = JSONArray()
        for (i in 0 until a.length()) { val x = a.opt(i); out.put(if (x is JSONArray) shifted(x, d) else x) }
        val op = out.opt(0) as? String ?: return out
        when {
            op.startsWith("interpolate") && isZoom(out.opt(2)) -> { var i = 3; while (i < out.length()) { (out.opt(i) as? Number)?.let { out.put(i, it.toDouble() + d) }; i += 2 } }
            op == "step" && isZoom(out.opt(1)) -> { var i = 3; while (i < out.length()) { (out.opt(i) as? Number)?.let { out.put(i, it.toDouble() + d) }; i += 2 } }
            op in setOf(">", ">=", "<", "<=", "==", "!=") && out.length() == 3 -> {
                if (isZoom(out.opt(1)) && out.opt(2) is Number) out.put(2, (out.opt(2) as Number).toDouble() + d)
                else if (isZoom(out.opt(2)) && out.opt(1) is Number) out.put(1, (out.opt(1) as Number).toDouble() + d)
            }
        }
        return out
    }

    /** A size times [k]: a number at once; a rule's results each (a zoom rule must stay outermost), anything else wrapped in a product. */
    private fun scaled(v: Any, k: Double): Any {
        if (v is Number) return v.toDouble() * k
        if (v !is JSONArray || v.length() == 0) return v
        val op = v.opt(0) as? String ?: return v
        val out = JSONArray(); for (i in 0 until v.length()) out.put(v.opt(i))
        fun at(i: Int) { out.put(i, scaled(out.opt(i), k)) }
        when {
            op.startsWith("interpolate") -> { var i = 4; while (i < out.length()) { at(i); i += 2 } }
            op == "step" -> { at(2); var i = 4; while (i < out.length()) { at(i); i += 2 } }
            op == "case" -> { var i = 2; while (i < out.length()) { at(i); i += 2 }; at(out.length() - 1) }
            op == "match" -> { var i = 3; while (i < out.length()) { at(i); i += 2 }; at(out.length() - 1) }
            op == "coalesce" -> for (i in 1 until out.length()) at(i)
            op == "literal" -> return v
            else -> return JSONArray().put("*").put(k).put(v)
        }
        return out
    }
}
