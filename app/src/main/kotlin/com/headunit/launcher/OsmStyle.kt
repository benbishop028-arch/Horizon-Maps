package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * The OpenStreetMap map (free OpenFreeMap tiles), drawn with a style written here so it looks like the TomTom map: the same land,
 * park, water, road and building colours (as the TomTom map shows them in the Horizon colours, day, dusk and night), the same soft
 * light and shading on 3D buildings (set by the map when it loads), 3D buildings by night as well as by day, and grey upper-case place names. Switching between the two (or having no TomTom key)
 * is then hardly noticeable.
 */
object OsmStyle {
    const val HOST = "tiles.openfreemap.org"

    private fun arr(vararg v: Any?) = JSONArray().apply { v.forEach { put(it) } }
    private fun get(k: String) = arr("get", k)
    private fun cls(vararg names: String) = arr("match", get("class"), JSONArray().apply { names.forEach { put(it) } }, true, false)
    private fun notTunnel() = arr("!=", get("brunnel"), "tunnel")
    private fun stops(vararg zv: Pair<Number, Number>): JSONArray {
        val a = arr("interpolate", arr("exponential", 1.5), arr("zoom"))
        for ((z, v) in zv) { a.put(z); a.put(v) }
        return a
    }
    private fun lin(vararg zv: Pair<Number, Number>): JSONArray {
        val a = arr("interpolate", arr("linear"), arr("zoom"))
        for ((z, v) in zv) { a.put(z); a.put(v) }
        return a
    }
    private fun scaled(k: Double, vararg zv: Pair<Number, Double>) = stops(*zv.map { it.first to it.second * k }.toTypedArray())

    private class Pal(
        val land: String, val res: String, val industrial: String, val park: String, val wood: String, val grass: String,
        val school: String, val hospital: String,
        val water: String, val waterText: String, val bld: String, val ext: Array<String>,
        val road: String, val roadCase: String, val major: String, val majorCase: String, val motor: String, val motorCase: String,
        val path: String, val walk: String, val walkEdge: String, val rail: String, val text: String, val sub: String, val halo: String, val num: String,
    )

    // the same colours as the TomTom map in the Horizon colours (themselves after the Mapbox map's): a light ground, warm beige
    // buildings, blue-grey roads with darker main roads and soft yellow motorways, green parks and darker woods, sand schools and
    // pink hospitals; at night a deep navy ground and slate buildings; at dusk the night look, lighter and a touch violet
    private val day = Pal(
        land = "#EEEDE8", res = "#ECEBE6", industrial = "#ECEAEF", park = "#B8DEA3", wood = "#A3D28F", grass = "#C6E4B4",
        school = "#EEE2CB", hospital = "#F5DADA",
        water = "#B6DDF5", waterText = "#5B8FB5", bld = "#E6DCCD", ext = arrayOf("#EFE7DC", "#EAE1D4", "#E4DACC", "#DDD2C3"),
        road = "#C5CDDA", roadCase = "#AFB9C9", major = "#A9B5C8", majorCase = "#95A1B5", motor = "#F4D58F", motorCase = "#D9B666",
        path = "#D8D6D0", walk = "#D3D7DB", walkEdge = "#BCC2C8", rail = "#D2D0CB", text = "#5F6368", sub = "#7A7F87", halo = "#FFFFFF", num = "#9A9DA3",
    )
    private val night = Pal(
        land = "#232A3A", res = "#242B3B", industrial = "#2C3445", park = "#3A4B44", wood = "#30423A", grass = "#384A42",
        school = "#3E4256", hospital = "#463D52",
        water = "#2A6682", waterText = "#7FA6C4", bld = "#33384A", ext = arrayOf("#303544", "#353A4A", "#3B4051", "#424759"),
        road = "#4B5163", roadCase = "#3A3F4E", major = "#575D70", majorCase = "#40455A", motor = "#76829C", motorCase = "#4C566C",
        path = "#3A3F4E", walk = "#3A4152", walkEdge = "#2C3242", rail = "#48566D", text = "#CBD5E6", sub = "#A3A9C6", halo = "#232A3A", num = "#8F96BC",
    )
    private val dusk = Pal(
        land = "#262E44", res = "#283048", industrial = "#30384F", park = "#3E5048", wood = "#36483F", grass = "#3A4C44",
        school = "#46485E", hospital = "#4E4560",
        water = "#2E6A88", waterText = "#8AAFCC", bld = "#474859", ext = arrayOf("#45465A", "#4A4B5F", "#504F64", "#57566A"),
        road = "#5A5F76", roadCase = "#464A5E", major = "#686D84", majorCase = "#4C5064", motor = "#8A8FB4", motorCase = "#5E6286",
        path = "#464A5E", walk = "#474C62", walkEdge = "#383D53", rail = "#525A75", text = "#D3D8EE", sub = "#AAB0CC", halo = "#262E44", num = "#959CC0",
    )

    // dawn: between night and day, so it is never taken for night: a cool blue-grey ground and lighter roads, with pale lilac-grey buildings
    // that the low sun turns pink where it hits them (the owner's choice: a rose ground with pink-brown buildings just looked brown, and
    // Mapbox's own dawn is as bright as day and glared beside the dark cards). White street names stay readable on it
    private val dawn = Pal(
        land = "#464C64", res = "#484E66", industrial = "#4C536D", park = "#4A655F", wood = "#445E58", grass = "#4B665F",
        school = "#565973", hospital = "#625A75",
        water = "#355680", waterText = "#B9D3EA", bld = "#928F9E", ext = arrayOf("#96939F", "#9C99A5", "#A29FAB", "#A9A6B2"),
        road = "#7B839B", roadCase = "#5C637A", major = "#8E95AB", majorCase = "#697087", motor = "#969CB1", motorCase = "#70778E",
        path = "#646B82", walk = "#646B82", walkEdge = "#535A72", rail = "#6B728A", text = "#F1F2F8", sub = "#CACFDE", halo = "#262B3D", num = "#C2C8DA",
    )

    private fun layer(id: String, type: String, src: String?, paint: JSONObject, filter: JSONArray? = null, layout: JSONObject? = null, minz: Number? = null, maxz: Number? = null): JSONObject {
        val o = JSONObject().put("id", id).put("type", type)
        if (src != null) o.put("source", "omt").put("source-layer", src)
        if (filter != null) o.put("filter", filter)
        if (minz != null) o.put("minzoom", minz)
        if (maxz != null) o.put("maxzoom", maxz)
        if (layout != null) o.put("layout", layout)
        o.put("paint", paint)
        return o
    }

    private val round get() = JSONObject().put("line-cap", "round").put("line-join", "round")

    /** The colour landmarks are drawn in: the same as the other 3D buildings (the colour of a tall one), so they fit in. */
    fun landmarkColour(dark: Boolean, dawn: Boolean = false): String = (if (!dark) day else if (dawn) this.dawn else night).ext[2]

    /** The 3D building colour by height, as an expression on the feature's "h" (the same blend the map's own buildings use). */
    fun extrusionColourJson(dark: Boolean): String {
        val p = if (!dark) day else night
        return arr("interpolate", arr("linear"), get("h"), 0, p.ext[0], 20, p.ext[1], 60, p.ext[2], 150, p.ext[3]).toString()
    }

    /** A building's height: as mapped, except the tiles' flat 5 m and 6 m (no height mapped, or 2 storeys), which are drawn as 9 m. */
    private fun heightExpr(): JSONArray {
        val h0 = arr("coalesce", get("render_height"), 5)
        return arr("case", arr("all", arr(">=", h0, 4.5), arr("<=", h0, 6.5), arr("==", arr("coalesce", get("render_min_height"), 0), 0)), 9, h0)
    }

    /** The 3D building height setting: rising out of the ground between zoom 14.5 and 15.5, at [factor] (0 to 1) of full height. */
    fun buildingHeight(factor: Double): JSONArray =
        arr("interpolate", arr("linear"), arr("zoom"), 14.5, 0, 15.5, if (factor >= 1.0) heightExpr() else arr("*", factor, heightExpr()))

    /** [dawn]: the early morning look, only with [dark]. [dusk]: the evening look (at dusk, or all night with "Night looks like dusk"), only with [dark]. */
    /** The palette's colours by the parts Custom colours can change (see [CustomLook.parts]). */
    fun roles(dark: Boolean, dusk: Boolean, dawn: Boolean = false): Map<String, List<String>> {
        val p = if (!dark) day else if (dawn) this.dawn else if (dusk) this.dusk else night
        return mapOf(
            "land" to listOf(p.land, p.res), "water" to listOf(p.water), "green" to listOf(p.park, p.wood, p.grass),
            "buildings" to listOf(p.bld) + p.ext.toList(), "roads" to listOf(p.road), "main" to listOf(p.major, p.motor),
        )
    }

    fun json(dark: Boolean, dusk: Boolean = false, dawn: Boolean = false): String {
        val p = if (!dark) day else if (dawn) this.dawn else if (dusk) this.dusk else night
        val L = JSONArray()
        L.put(JSONObject().put("id", "background").put("type", "background").put("paint", JSONObject().put("background-color", p.land)))
        // land use: built-up areas a touch off the land colour, then the greens (parks, woods, grass, pitches...)
        L.put(layer("landuse-residential", "fill", "landuse", JSONObject().put("fill-color", p.res), cls("residential", "suburb", "neighbourhood", "quarter")))
        L.put(layer("landuse-industrial", "fill", "landuse", JSONObject().put("fill-color", p.industrial), cls("commercial", "retail", "industrial", "railway", "garages")))
        L.put(layer("landcover-grass", "fill", "landcover", JSONObject().put("fill-color", p.grass), cls("grass", "farmland", "scrub", "heath", "wetland")))
        L.put(layer("landcover-wood", "fill", "landcover", JSONObject().put("fill-color", p.wood), cls("wood", "forest")))
        L.put(layer("landuse-school", "fill", "landuse", JSONObject().put("fill-color", p.school), cls("school", "university", "college", "kindergarten")))
        L.put(layer("landuse-hospital", "fill", "landuse", JSONObject().put("fill-color", p.hospital), cls("hospital")))
        L.put(layer("landuse-green", "fill", "landuse", JSONObject().put("fill-color", p.park),
            cls("cemetery", "playground", "pitch", "stadium", "track", "garden", "allotments", "park", "recreation_ground", "village_green", "golf_course")))
        L.put(layer("park", "fill", "park", JSONObject().put("fill-color", p.park)))
        // water
        L.put(layer("water", "fill", "water", JSONObject().put("fill-color", p.water).put("fill-antialias", true), arr("!=", get("brunnel"), "tunnel")))
        L.put(layer("waterway", "line", "waterway", JSONObject().put("line-color", p.water).put("line-width", stops(10 to 0.6, 14 to 2.0, 18 to 6.0)),
            arr("!=", get("brunnel"), "tunnel"), round, 10))
        L.put(layer("aeroway-area", "fill", "aeroway", JSONObject().put("fill-color", p.industrial), arr("==", arr("geometry-type"), "Polygon"), minz = 11))
        L.put(layer("aeroway-runway", "line", "aeroway", JSONObject().put("line-color", p.path).put("line-width", stops(11 to 3.0, 17 to 50.0)), cls("runway", "taxiway"), round, 11))
        // railways under the roads
        L.put(layer("rail", "line", "transportation", JSONObject().put("line-color", p.rail).put("line-width", stops(11 to 0.6, 15 to 1.6, 18 to 3.0)),
            arr("all", cls("rail", "transit"), notTunnel()), minz = 11))
        // roads: an edge for each class, then the fills, small roads first so the big ones end up on top
        data class R(val id: String, val classes: Array<String>, val fill: String, val edge: String, val k: Double, val z: Int)
        val roads = listOf(
            R("road-path", arrayOf("path", "track", "pedestrian"), p.walk, p.walkEdge, 0.42, 15),
            R("road-service", arrayOf("service"), p.road, p.roadCase, 0.65, 14),
            R("road-minor", arrayOf("minor"), p.road, p.roadCase, 1.0, 12),
            R("road-tertiary", arrayOf("tertiary"), p.road, p.roadCase, 1.1, 9),
            R("road-secondary", arrayOf("secondary"), p.major, p.majorCase, 1.15, 9),
            R("road-primary", arrayOf("primary"), p.major, p.majorCase, 1.3, 7),
            R("road-trunk", arrayOf("trunk"), p.motor, p.motorCase, 1.4, 5),
            R("road-motorway", arrayOf("motorway"), p.motor, p.motorCase, 1.5, 5),
        )
        // tunnels drawn faintly underneath everything else
        L.put(layer("road-tunnel", "line", "transportation",
            JSONObject().put("line-color", p.roadCase).put("line-opacity", 0.6).put("line-width", stops(10 to 1.0, 14 to 4.0, 18 to 16.0)),
            arr("all", arr("==", get("brunnel"), "tunnel"), cls("motorway", "trunk", "primary", "secondary", "tertiary", "minor")), round, 12))
        // (footpaths, cycle paths and tracks: thin, pale and solid, always narrower than any road you can drive on; squares and other
        // places you can walk across are filled in, instead of only their outline being drawn, #756)
        fun shape(vararg kinds: String) = arr("match", arr("geometry-type"), arr(*kinds), true, false)
        L.put(layer("road-path-area", "fill", "transportation", JSONObject().put("fill-color", p.walk),
            arr("all", cls("path", "pedestrian"), notTunnel(), shape("Polygon", "MultiPolygon")), minz = 15))
        for (r in roads) {
            val filt = if (r.id == "road-path") arr("all", cls(*r.classes), notTunnel(), shape("LineString", "MultiLineString")) else arr("all", cls(*r.classes), notTunnel())
            L.put(layer(r.id + "-casing", "line", "transportation",
                JSONObject().put("line-color", r.edge).put("line-width", scaled(r.k, 6 to 1.0, 10 to 2.0, 12 to 3.4, 14 to 6.0, 16 to 11.5, 18 to 22.0, 20 to 50.0)),
                filt, round, r.z))
            L.put(layer(r.id, "line", "transportation",
                JSONObject().put("line-color", r.fill).put("line-width", scaled(r.k, 6 to 0.6, 10 to 1.2, 12 to 2.4, 14 to 4.6, 16 to 9.5, 18 to 19.0, 20 to 45.0)),
                filt, round, r.z))
        }
        // the borders between countries (not the ones out at sea), fading away close in
        L.put(layer("border", "line", "boundary", JSONObject().put("line-color", p.sub).put("line-opacity", lin(8 to 0.75, 12 to 0.35))
            .put("line-width", lin(1 to 0.6, 5 to 1.2, 10 to 2.0)).put("line-dasharray", arr(4, 2)),
            arr("all", arr("==", get("admin_level"), 2), arr("!=", get("maritime"), 1)), round))
        // buildings: flat footprints (kept for when 3D buildings are turned off), solid 3D blocks from close in, day and night
        L.put(layer("building", "fill", "building", JSONObject().put("fill-color", p.bld).put("fill-opacity", lin(13 to 0.0, 14 to 1.0)), minz = 13))
        // (buildings with no mapped height come from the tiles as a flat 5 m, and 2-storey ones as 6 m: both drawn at 9 m, as most
        // real houses and shops are; taller and lower-block parts are left as mapped)
        val h = heightExpr()
        L.put(layer("building-3d", "fill-extrusion", "building",
            JSONObject().put("fill-extrusion-color", arr("interpolate", arr("linear"), h, 0, p.ext[0], 20, p.ext[1], 60, p.ext[2], 150, p.ext[3]))
                .put("fill-extrusion-opacity", if (dark) 0.9 else 0.96).put("fill-extrusion-vertical-gradient", true)
                .put("fill-extrusion-height", buildingHeight(1.0))
                .put("fill-extrusion-base", arr("coalesce", get("render_min_height"), 0)), minz = 14.5))
        // labels
        val reg = arr("Noto Sans Regular")
        val bold = arr("Noto Sans Bold")
        val ital = arr("Noto Sans Italic")
        val name = arr("coalesce", get("name:en"), get("name:latin"), get("name"))
        fun halo(col: String, w: Double = 1.6) = JSONObject().put("text-color", col).put("text-halo-color", p.halo).put("text-halo-width", w)
        L.put(layer("water-name-line", "symbol", "waterway", halo(p.waterText, 1.2),
            arr("has", "name"),
            JSONObject().put("symbol-placement", "line").put("text-field", name).put("text-font", ital).put("text-size", lin(13 to 11, 18 to 15))
                .put("text-letter-spacing", 0.15).put("symbol-spacing", 400).put("text-max-angle", 30), 13))
        L.put(layer("water-name", "symbol", "water_name", halo(p.waterText, 1.2),
            arr("has", "name"),
            JSONObject().put("text-field", name).put("text-font", ital).put("text-size", lin(10 to 12, 16 to 17)).put("text-letter-spacing", 0.15).put("text-max-width", 6), 10))
        L.put(layer("road-label", "symbol", "transportation_name", halo(p.text),
            arr("has", "name"),
            JSONObject().put("symbol-placement", "line").put("text-field", name).put("text-font", reg)
                .put("text-size", lin(14 to 11, 17 to 13.5, 19 to 16)).put("text-max-angle", 30).put("symbol-spacing", 320).put("text-padding", 6)
                .put("text-pitch-alignment", "viewport").put("text-rotation-alignment", "map"), 14.5))
        L.put(layer("housenumber", "symbol", "housenumber", halo(p.num, 1.2),
            layout = JSONObject().put("text-field", get("housenumber")).put("text-font", reg).put("text-size", 11).put("text-padding", 4), minz = 17))
        // points of interest (shops, cafés, stations...) with the OpenFreeMap icons, only close in
        val icon = arr("match", get("subclass"), arr("florist", "furniture"), get("subclass"), get("class"))
        fun poi(id: String, lo: Int, hi: Int?, z: Int) {
            // (car parks, petrol stations and chargers always with the first group, which shows on the tilted driving view too; the
            // second group is hidden then)
            val ranked = arr("all", arr(">=", get("rank"), lo)).apply { if (hi != null) put(arr("<", get("rank"), hi)) }
            val park = arr("any", arr("==", get("class"), "parking"), arr("match", get("subclass"), arr("fuel", "charging_station"), true, false))
            val f = arr("all", arr("match", arr("geometry-type"), arr("MultiPoint", "Point"), true, false),
                if (lo <= 1) arr("any", park, ranked) else arr("all", arr("!", park), ranked))
            L.put(layer(id, "symbol", "poi", halo(p.sub, 1.4), f,
                JSONObject().put("icon-image", icon).put("text-field", name).put("text-font", reg).put("text-size", 11).put("text-max-width", 8)
                    .put("text-anchor", "top").put("text-offset", arr(0, 0.7)).put("text-optional", true), z))
        }
        poi("poi-r1", 1, 7, 16)
        poi("poi-r7", 7, 20, 17)
        // places: grey upper case with a little spacing, like the TomTom map
        fun place(id: String, names: Array<String>, size: JSONArray, f: JSONArray, minz: Int, maxz: Int, col: String, caps: Boolean) {
            L.put(layer(id, "symbol", "place", halo(col, 1.8), cls(*names),
                JSONObject().put("text-field", name).put("text-font", f).put("text-size", size).put("text-max-width", 8)
                    .put("text-transform", if (caps) "uppercase" else "none").put("text-letter-spacing", if (caps) 0.08 else 0.0), minz, maxz))
        }
        place("place-city", arrayOf("city"), lin(5 to 13, 10 to 20), bold, 4, 13, p.text, false)
        place("place-town", arrayOf("town"), lin(7 to 12, 13 to 18), bold, 7, 15, p.text, false)
        place("place-village", arrayOf("village", "suburb"), lin(10 to 11, 15 to 16), reg, 10, 17, p.text, true)
        place("place-small", arrayOf("hamlet", "neighbourhood", "quarter"), lin(12 to 10, 17 to 14), reg, 12, 18, p.sub, true)
        // (last, so a country's name wins over its cities' where there is only room for one)
        place("place-country", arrayOf("country"), lin(1 to 10, 6 to 17), bold, 1, 7, p.text, true)
        val src = JSONObject().put("type", "vector").put("url", "https://$HOST/planet")
        return JSONObject().put("version", 8).put("name", if (!dark) "Horizon OSM day" else if (dawn) "Horizon OSM dawn" else if (dusk) "Horizon OSM dusk" else "Horizon OSM dark")
            .put("sprite", "https://$HOST/sprites/ofm_f384/ofm")
            .put("glyphs", "https://$HOST/fonts/{fontstack}/{range}.pbf")
            // the same soft, even lighting as the TomTom map gets
            .put("light", JSONObject().put("anchor", "viewport").put("position", arr(1.25, 215, 48)).put("intensity", if (dark) 0.36 else 0.3).put("color", "#FFFFFF"))
            .put("sources", JSONObject().put("omt", src)).put("layers", L).toString()
    }
}
