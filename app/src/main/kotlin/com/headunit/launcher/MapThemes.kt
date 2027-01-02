package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * The map's colour themes and the 3D cars: which ones there are, which are part of Plus (on Google Play), and what to show for one that
 * is no longer there. Everything that reads those two settings goes through [theme], [customBase] and [car].
 *
 * The six themes in [looks] are painted layer by layer in their own colours ([paint]); the others are recipes that shift the map's own
 * colours ([ThemeLut]).
 */
object MapThemes {
    /** One theme by day or by night. [low] and [tall]: buildings, from low to tall. */
    data class Look(
        val land: String, val built: String, val works: String, val green: String, val water: String, val road: String, val main: String, val motor: String,
        val low: String, val tall: String, val text: String, val halo: String, val route: String,
    )

    /** The themes with their own colours: night, then day. The route is never red, orange or green, so it can't be taken for traffic. */
    private val looks: Map<String, Pair<Look, Look>> = mapOf(
        "gold" to (Look("#101012", "#131316", "#1A1917", "#1B1D17", "#0A1016", "#38342B", "#7A6438", "#A88B5C", "#24231F", "#3A3528", "#E9D9B0", "#0C0C0E", "#FFF4DA") to
            Look("#F6F1E6", "#F4EEE2", "#EFE8D8", "#DDE0C0", "#CFDDE0", "#DACFB6", "#C9B48A", "#A8895A", "#EDE3CE", "#DCCDAA", "#5B4A22", "#FFFBF0", "#2B2A2E")),
        "synth" to (Look("#1B1036", "#1E123C", "#241546", "#1D2350", "#10224F", "#46307C", "#8E3A96", "#C653A8", "#2B1B55", "#5A2F8E", "#F3CFFF", "#170C30", "#35E4F5") to
            Look("#F9EDF6", "#F7E9F4", "#F0E0F0", "#D6E8E4", "#BFDDF7", "#DBC5E2", "#D79CCB", "#E083B8", "#EFDDEE", "#D9BCE0", "#5A2C6B", "#FFF8FE", "#0FA6C2")),
        "blueprint" to (Look("#0D2A52", "#0F2D57", "#12335F", "#12385C", "#0A2142", "#3C6799", "#6F99C8", "#A9C8E8", "#173A6B", "#2F5B94", "#E4F0FF", "#0A2347", "#5CF2FF") to
            Look("#E9F1FA", "#E5EEF8", "#DDE8F4", "#D3E6E6", "#BCD6F0", "#A9C2DE", "#6F97C6", "#3F70AE", "#DAE6F3", "#B5CCE6", "#1F4678", "#FFFFFF", "#0B1F45")),
        "blossom" to (Look("#2A1D2B", "#2E2030", "#352538", "#2B3130", "#1D2840", "#533D55", "#8C5B7B", "#C27E9C", "#3A293C", "#5C4059", "#FFDCE8", "#231825", "#F9C2FF") to
            Look("#FDF3F4", "#FCEFF1", "#F8E7EB", "#D5E8CC", "#C5E1EF", "#EBCFD7", "#E8AFC0", "#DE8AA4", "#F8E2E6", "#EBC6CF", "#7A3B50", "#FFFFFF", "#8A2BA8")),
        "carbon" to (Look("#17181A", "#1A1B1D", "#202124", "#1C211E", "#12181F", "#3B3D42", "#6A6D74", "#8E98A6", "#26282B", "#44474D", "#E6E7EA", "#121314", "#7FE6FF") to
            Look("#EDEEEF", "#EAEBEC", "#E2E3E5", "#D3DBD2", "#C3CFD8", "#C2C5C9", "#9A9EA5", "#6E7681", "#DFE1E3", "#C3C6CB", "#2B2D31", "#FFFFFF", "#0077C8")),
        "aurora" to (Look("#0E1F2B", "#10232F", "#142A37", "#12332F", "#0B1A33", "#2C4F5C", "#3F8C86", "#58B89A", "#17303D", "#2E5560", "#CFF7EA", "#0A1822", "#9D7BFF") to
            Look("#EFF7F5", "#EBF5F2", "#E1EEEB", "#C8E8D0", "#B9DFEC", "#BFD8D3", "#8CC4B6", "#4FB193", "#DFEEEA", "#BBD8D1", "#1F5A50", "#FFFFFF", "#6B4BE0")),
    )

    /** The themes to choose from, in order. */
    val ids = listOf("horizon", "twilight", "ember", "mono", "contrast", "gold", "synth", "blueprint", "blossom", "carbon", "aurora", "car", "custom")
    /** The cars to choose from, in order. */
    val cars = listOf("saloon", "hatch", "estate", "suv", "pickup", "van", "sports", "supercar", "roadster", "city", "offroad", "camper", "taxi", "lorry", "racer", "moto")
    /** The newer cars: drawn from their 3D files wherever they show (the older ones also have a simpler flat-sided shape). */
    val newCars = cars.drop(7).toSet()

    /** Themes that are gone (they hardly changed the map, or looked poor), and what they become. */
    private val gone = mapOf("mapbox" to "horizon", "moonlight" to "horizon", "faded" to "horizon", "grey" to "mono", "arctic" to "horizon", "pastel" to "horizon",
        "neon" to "twilight", "forest" to "horizon", "sepia" to "ember")

    /** Only on Google Play, with Plus ([Plus.looks]). (The motorcycle is free: it comes with the vehicle of that name.) */
    fun needsPlus(id: String) = id in looks || (id in newCars && id != "moto")

    /** The choices to show: the extra ones too where Plus can be bought (with a Plus tag until it is). */
    fun offered(ids: List<String>, plus: Boolean = Plus.offered): List<String> = if (plus) ids else ids.filter { !needsPlus(it) }

    /** The theme to show for the one kept in the settings ([free]: without the extra ones). */
    fun theme(kept: String, free: Boolean = !Plus.looks): String {
        val t = gone[kept] ?: kept
        return if (t !in ids || (free && needsPlus(t))) "horizon" else t
    }
    fun theme(prefs: Prefs): String = theme(prefs.s(PreferenceKeys.MAP_COLOURS, "horizon"))

    /** The theme a Custom one starts from. (One made from a theme that has since gone keeps that theme's colours: it's yours.) */
    fun customBase(kept: String, free: Boolean = !Plus.looks): String =
        if (kept == "custom" || kept.isBlank() || kept == "mapbox" || (free && needsPlus(kept))) "horizon" else kept
    fun customBase(prefs: Prefs): String = customBase(prefs.s(PreferenceKeys.CUSTOM_BASE, "horizon"))

    /** The car to show for the one kept in the settings. */
    fun car(kept: String, free: Boolean = !Plus.looks): String = if (kept !in cars || (free && needsPlus(kept))) "saloon" else kept
    fun car(prefs: Prefs): String = car(prefs.s(PreferenceKeys.CAR_MODEL, "saloon"))

    /** Theme [id]'s own colours, with your Custom colours [own] (by part, see [CustomLook.parts]) on top; null for a theme without its own. */
    fun look(id: String, night: Boolean, own: Map<String, String> = emptyMap()): Look? {
        val l = looks[id]?.let { if (night) it.first else it.second } ?: return null
        if (own.isEmpty()) return l
        val land = own["land"]; val main = own["main"]; val b = own["buildings"]
        return l.copy(land = land ?: l.land, built = land ?: l.built, works = land ?: l.works, green = own["green"] ?: l.green, water = own["water"] ?: l.water,
            road = own["roads"] ?: l.road, main = main ?: l.main, motor = main ?: l.motor, low = b ?: l.low, tall = b ?: l.tall)
    }

    /** The colour of the route line in theme [id], and of its edge; null where the theme leaves it as it is. */
    fun route(id: String, night: Boolean): String? = look(id, night)?.route
    fun routeEdge(id: String, night: Boolean): String? = look(id, night)?.halo

    fun mix(a: String, b: String, t: Double): String {
        fun c(h: String, i: Int) = h.substring(i, i + 2).toInt(16)
        return "#" + listOf(1, 3, 5).joinToString("") { i -> Math.round(c(a, i) * (1 - t) + c(b, i) * t).toInt().coerceIn(0, 255).toString(16).padStart(2, '0') }.uppercase()
    }

    /** A pale colour, on which white wouldn't show. */
    fun pale(hex: String): Boolean = try {
        fun c(i: Int) = hex.substring(i, i + 2).toInt(16)
        0.2126 * c(1) + 0.7152 * c(3) + 0.0722 * c(5) > 165
    } catch (e: Exception) { false }

    /** The buildings' colours from low to tall. */
    fun buildings(l: Look): Array<String> = Array(4) { mix(l.low, l.tall, it / 3.0) }

    /**
     * Paints the finished map's [layers] in the colours of [l], each by its name: ground, water, parks, roads (with the lanes drawn on them
     * close in) and lettering. The lane markings stay white, and live traffic, places and road numbers keep their own colours.
     */
    fun paint(layers: JSONArray, l: Look, night: Boolean) {
        val dark = if (night) "#000000" else l.text
        for (i in 0 until layers.length()) {
            val o = layers.optJSONObject(i) ?: continue
            val id = o.optString("id"); val p = o.optJSONObject("paint") ?: continue
            if (o.optString("type") == "symbol") {
                if (id.startsWith("poi-")) { p.put("text-halo-color", l.halo); continue }
                if (id == "road-label" || id == "housenumber" || id.startsWith("place-") || id.startsWith("water-name")) {
                    p.put("text-color", if (id.startsWith("water-name")) mix(l.text, l.water, 0.3) else if (id == "housenumber" || id == "place-small") mix(l.text, l.land, 0.3) else l.text)
                    p.put("text-halo-color", l.halo)
                }
                continue
            }
            // (the lanes' own surface: solid, or fading out at an end)
            if (id.startsWith("lanes-") && id.contains("-road")) {
                val c = l.main.substring(1).toInt(16)
                p.put("fill-color", JSONArray().put("rgba").put((c shr 16) and 255).put((c shr 8) and 255).put(c and 255).put(JSONArray().put("get").put("a")))
                continue
            }
            if (id.startsWith(LaneShapes.STANDARD) && id.contains("-road")) { p.put("line-color", l.main); continue }
            val edge = id.contains("-casing")
            val colour = when {
                id == "background" -> l.land
                id == "landuse-residential" -> l.built
                id == "landuse-industrial" || id == "landuse-school" || id == "landuse-hospital" || id.startsWith("aeroway") -> l.works
                id == "landcover-grass" || id == "landcover-wood" || id == "landuse-green" || id == "park" -> l.green
                id == "water" || id == "waterway" -> l.water
                id == "building" -> l.low
                id.startsWith("road-motorway") || id.startsWith("road-trunk") -> l.motor
                id.startsWith("road-primary") || id.startsWith("road-secondary") -> l.main
                id.startsWith("road-path") -> mix(l.road, l.land, 0.45)
                id.startsWith("road-") || id == "rail" -> l.road
                else -> null
            } ?: continue
            fun shown(c: String) = if (edge) mix(c, dark, if (night) 0.35 else 0.22) else c
            val key = when (o.optString("type")) { "background" -> "background-color"; "fill" -> "fill-color"; "line" -> "line-color"; else -> continue }
            // (motorways and trunk roads turn into the colour of the lanes as you get close)
            if (colour == l.motor && colour != l.main && id.startsWith("road-"))
                p.put(key, JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom")).put(14.8).put(shown(l.motor)).put(15.6).put(if (edge) shown(l.main) else l.main))
            else p.put(key, shown(colour))
        }
    }

    /** Ground, water, park, road, building and route colours of theme [id], for its little picture in Settings. */
    fun swatch(id: String, night: Boolean, tint: String, strength: Int): List<String> {
        look(id, night)?.let { return listOf(it.land, it.water, it.green, it.main, mix(it.low, it.tall, 0.5), it.route) }
        val base = if (!night) listOf("#EAEAEA", "#9CCCF0", "#B2DDA8", "#ACB4BA", "#E6DCCD")
            else if (id == "twilight") listOf("#2D3358", "#182B49", "#304039", "#5E67A0", "#454C78")
            else listOf("#222737", "#182B49", "#304039", "#585E70", "#414756")
        return base.map { ThemeLut.recolour(id, it, tint, strength) } + "#2A7BE4"
    }
}
