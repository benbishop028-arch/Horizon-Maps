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

    /**
     * Shops and places as on the Mapbox map: the map's own little icon in a circle coloured by what the place is (food and drink amber,
     * shops blue, parks green, health red, schools tan, travel violet, things to do pink, the rest grey), its name in the same colour,
     * from zoom 15. The circle pictures are made only when the map first needs one (see [poiIcon]).
     */
    fun restylePoi(l: JSONObject, dark: Boolean) {
        val lay = l.optJSONObject("layout") ?: return
        val icon = lay.opt("icon-image") ?: return
        val cls = a("get", "class")
        val cat = a("match", cls,
            a("restaurant", "fast_food", "cafe", "bar", "beer", "ice_cream", "bakery", "alcohol_shop", "food_court", "pub"), "food",
            a("shop", "grocery", "clothing_store", "convenience", "supermarket", "hairdresser", "laundry", "jewelry", "florist", "furniture", "gift",
                "books", "shoes", "mobile_phone", "hardware", "electronics", "bag", "pet", "toys", "doityourself", "garden_centre", "optician", "stationery",
                "butcher", "bank", "atm", "post"), "shop",
            a("park", "garden", "playground", "pitch", "golf", "zoo", "campsite", "dog_park", "nature_reserve", "picnic_site"), "park",
            a("hospital", "doctors", "dentist", "pharmacy", "veterinary", "clinic"), "health",
            a("school", "college", "university", "kindergarten", "library"), "edu",
            a("bus", "railway", "fuel", "parking", "car", "bicycle", "bicycle_rental", "ferry_terminal", "harbor", "airport", "aerialway", "charging_station", "taxi"), "travel",
            a("lodging", "attraction", "museum", "theatre", "cinema", "art_gallery", "castle", "monument", "music", "stadium", "swimming", "fitness_centre", "sports"), "fun",
            "other")
        lay.put("icon-image", a("concat", "hzp|" + (if (dark) "d" else "l") + "|", cat, "|", icon))
        lay.put("text-anchor", "top").put("text-offset", a(0, 0.95)).put("text-size", 12).put("text-font", a("Noto Sans Bold"))
        val col = if (dark) a("match", cat, "food", "#E2B04A", "shop", "#8DB6EA", "park", "#7CC48A", "health", "#EE8A8A", "edu", "#CFA67E", "travel", "#A9A8F0", "fun", "#E19AD6", "#B4BAC6")
            else a("match", cat, "food", "#B5770E", "shop", "#2F6DC0", "park", "#2E8A48", "health", "#C23B3B", "edu", "#8A5A2E", "travel", "#5A55C8", "fun", "#A8459A", "#5D6470")
        val paint = l.optJSONObject("paint") ?: JSONObject().also { l.put("paint", it) }
        paint.put("text-color", col).put("text-halo-color", if (dark) "#1C2130" else "#FFFFFF").put("text-halo-width", 1.4)
    }

    /** One of [restylePoi]'s pictures ("hzp|d or l|kind|the map's own icon"): the map's icon drawn small in a coloured circle; null if not one of ours or the map's icon isn't there. */
    fun poiIcon(density: Float, id: String, base: (String) -> android.graphics.Bitmap?): android.graphics.Bitmap? {
        val p = id.split('|'); if (p.size != 4 || p[0] != "hzp") return null
        val dark = p[1] == "d"
        val fill = when (p[2]) {
            "food" -> if (dark) 0xFFE2B04A else 0xFFE59A1C; "shop" -> if (dark) 0xFF7FA9E6 else 0xFF3B7DD8; "park" -> if (dark) 0xFF6DBA7D else 0xFF3E9E58
            "health" -> if (dark) 0xFFE47A7A else 0xFFD94848; "edu" -> if (dark) 0xFFC79A70 else 0xFFA06A3A; "travel" -> if (dark) 0xFF9C9BEA else 0xFF6A64D6
            "fun" -> if (dark) 0xFFD98BCD else 0xFFB8559F; else -> if (dark) 0xFFA3A9B6 else 0xFF6F7682
        }.toInt()
        val src = base(p[3])?.let { glyphMask(it) }
        val size = Math.round(20 * density)
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp); val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        val r = size / 2f
        // (a thin dark ring, so the circle stands out on any ground)
        paint.color = if (dark) 0xFF1C2130.toInt() else 0xFFFFFFFF.toInt(); c.drawCircle(r, r, r, paint)
        paint.color = fill; c.drawCircle(r, r, r - Math.max(1f, 1.2f * density), paint)
        if (src != null) {
            // the map's own icon, all one colour: dark on the night map's circles, white on the day map's (as Mapbox's)
            val g = 12 * density
            paint.colorFilter = android.graphics.PorterDuffColorFilter(if (dark) 0xFF1A1E2A.toInt() else 0xFFFFFFFF.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
            c.drawBitmap(src, null, android.graphics.RectF(r - g / 2, r - g / 2, r + g / 2, r + g / 2), paint)
        } else { paint.color = if (dark) 0xFF1A1E2A.toInt() else 0xFFFFFFFF.toInt(); c.drawCircle(r, r, 2.2f * density, paint) }
        return bmp
    }

    /**
     * The map's icon as a plain shape (only its alpha used): the map's icons may be "distance fields" (a soft grey haze filling the whole
     * square, the shape where it's darkest), which drawn as they are came out as a filled square; those are cut at the shape's edge.
     * An icon with no see-through parts at all is cut by how much each pixel differs from its corner. Null if nothing is left.
     */
    private fun glyphMask(src: android.graphics.Bitmap): android.graphics.Bitmap? {
        val w = src.width; val h = src.height; if (w < 2 || h < 2) return null
        val px = IntArray(w * h)
        src.copy(android.graphics.Bitmap.Config.ARGB_8888, false).getPixels(px, 0, w, 0, 0, w, h)
        var some = 0; var opaque = 0
        for (c in px) { val a = c ushr 24; if (a > 0) some++; if (a == 255) opaque++ }
        val n = px.size
        val out = IntArray(n)
        if (opaque == n) {
            // (no see-through pixels: the shape is what differs from the corner's colour)
            val bg = px[0]
            fun ch(c: Int, s: Int) = (c shr s) and 255
            for (i in 0 until n) {
                val c = px[i]
                val d = Math.abs(ch(c, 16) - ch(bg, 16)) + Math.abs(ch(c, 8) - ch(bg, 8)) + Math.abs(ch(c, 0) - ch(bg, 0))
                out[i] = (Math.min(255, Math.max(0, (d - 30) * 4)) shl 24) or 0xFFFFFF
            }
        } else if (some > n * 0.85) {
            // (a distance field: the shape's edge is at three quarters, as the map draws them)
            for (i in 0 until n) { val a = (px[i] ushr 24) / 255f; out[i] = (Math.round(Math.min(1f, Math.max(0f, (a - 0.70f) / 0.10f)) * 255f) shl 24) or 0xFFFFFF }
        } else for (i in 0 until n) out[i] = (px[i] and 0xFF000000.toInt()) or 0xFFFFFF
        if (out.none { (it ushr 24) > 40 }) return null
        return android.graphics.Bitmap.createBitmap(out, w, h, android.graphics.Bitmap.Config.ARGB_8888)
    }

    /** TomTom's live traffic for the map (their flow tiles, with [key]; null: no key, no traffic). */
    fun trafficSource(key: String): JSONObject =
        JSONObject().put("type", "vector").put("minzoom", 0).put("maxzoom", 22).put("tileSize", 512)
            .put("tiles", a("https://api.tomtom.com/traffic/map/4/tile/flow/relative/{z}/{x}/{y}.pbf?key=" + java.net.URLEncoder.encode(key, "UTF-8")))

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
