package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * Extra layers for the MapLibre test map's style: road number badges (in the UK colours) and live traffic colours from TomTom (with the
 * user's own TomTom key, entered in Settings). Plain style rules, no Android here, so they can be checked away from a phone.
 */
object MapExtras {
    const val TRAFFIC = "traffic"
    /** The badge pictures the map is given ([MapLibreEngine] draws them): blue for motorways, green for main roads, white for the rest. */
    const val SHIELD_BLUE = "hn-shield-blue"; const val SHIELD_GREEN = "hn-shield-green"; const val SHIELD_WHITE = "hn-shield-white"

    private fun a(vararg v: Any): JSONArray = JSONArray().apply { v.forEach { put(it) } }

    /**
     * Road number badges along the roads ("M3", "A31", "B3000"), from the map tiles' road numbers: always upright and facing the
     * screen, spaced out, from zoom 10 (main roads) and 13 (the rest). UK colours: motorways blue with white numbers, trunk and primary
     * roads green with yellow numbers, others white with black.
     */
    fun shieldLayer(source: String): JSONObject {
        val cls = a("get", "class")
        val main = a("trunk", "primary")
        return JSONObject().put("id", "road-shield").put("type", "symbol").put("source", source).put("source-layer", "transportation_name")
            .put("minzoom", 10)
            .put("filter", a("all", a("has", "ref"), a("<=", a("coalesce", a("get", "ref_length"), a("length", a("to-string", a("get", "ref")))), 6),
                a("any", a("match", cls, a("motorway", "trunk", "primary"), true, false),
                    a("all", a(">=", a("zoom"), 13), a("match", cls, a("secondary", "tertiary"), true, false)))))
            .put("layout", JSONObject()
                .put("symbol-placement", "line")
                // (a road comes in many short pieces, each one getting its own badge, and a dual road in two: so far apart along a road, and
                // with a wide clear space round each badge that other badges keep out of, which leaves about one per road on screen)
                .put("symbol-spacing", 900)
                .put("icon-padding", a("interpolate", a("linear"), a("zoom"), 10, 70, 16, 110))
                .put("text-field", a("get", "ref"))
                .put("text-font", a("Noto Sans Bold"))
                .put("text-size", a("interpolate", a("linear"), a("zoom"), 10, 10, 16, 12))
                .put("text-rotation-alignment", "viewport").put("text-pitch-alignment", "viewport")
                .put("icon-rotation-alignment", "viewport").put("icon-pitch-alignment", "viewport")
                .put("icon-image", a("match", cls, "motorway", SHIELD_BLUE, main, SHIELD_GREEN, SHIELD_WHITE))
                .put("icon-text-fit", "both").put("icon-text-fit-padding", a(2, 5, 2, 5))
                .put("text-padding", 6).put("symbol-avoid-edges", true))
            .put("paint", JSONObject().put("text-color", a("match", cls, "motorway", "#FFFFFF", main, "#FFD200", "#111111")))
    }

    /** TomTom's live traffic for the map (their flow tiles, with [key]; null: no key, no traffic). */
    fun trafficSource(key: String): JSONObject =
        JSONObject().put("type", "vector").put("minzoom", 0).put("maxzoom", 22).put("tileSize", 512)
            .put("tiles", a("https://api.tomtom.com/traffic/map/4/tile/flow/relative0/{z}/{x}/{y}.pbf?key=" + java.net.URLEncoder.encode(key, "UTF-8")))

    /**
     * The traffic colours: a line along each side of the road (on the side traffic drives, where TomTom gives each direction its own
     * line), green flowing, orange slow, red queuing, dark red stopped or closed. From zoom 9; a little see-through.
     */
    fun trafficLayer(): JSONObject {
        val level = a("coalesce", a("get", "traffic_level"), 1)
        val oneSide = a("==", a("get", "traffic_road_coverage"), "one_side")
        val side = a("case", a("==", a("get", "left_hand_traffic"), true), -1, 1)
        fun off(px: Double) = a("case", oneSide, a("*", side, px), 0)
        return JSONObject().put("id", "traffic").put("type", "line").put("source", TRAFFIC).put("source-layer", "Traffic flow").put("minzoom", 9)
            .put("layout", JSONObject().put("line-join", "round").put("line-cap", "round"))
            .put("paint", JSONObject()
                .put("line-color", a("case", a("==", a("get", "road_closure"), true), "#8E1C1C",
                    a("step", level, "#8E1C1C", 0.15, "#E03A32", 0.4, "#F39A1E", 0.75, "#2FB55A")))
                .put("line-width", a("interpolate", a("exponential", 1.5), a("zoom"), 9, 1.0, 13, 2.2, 16, 4.0, 19, 8.0))
                .put("line-offset", a("interpolate", a("exponential", 1.5), a("zoom"), 9, off(0.8), 13, off(2.0), 16, off(5.0), 19, off(14.0)))
                .put("line-opacity", 0.85))
    }
}
