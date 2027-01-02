package com.headunit.launcher

import java.util.LinkedHashMap

/**
 * The roads, rails, woods and parks round a place, read in the background from the map's own tiles (the same files the 3D buildings are
 * made from). The open map used to be asked for them instead, and it can't draw until it has answered: in a city, with thousands of
 * roads, that was a pause every second or two while the map moved.
 */
internal object TileRoads {
    /** [pts]: longitude, latitude pairs. [name]: its name, or its number ("" when the map has neither), see [RoadLabel]. */
    class Line(val cls: String, val ramp: Boolean, val oneway: Int, val tunnel: Boolean, val pts: DoubleArray, val name: String = "")
    class Area(val cls: String, val rings: List<DoubleArray>)
    class Part(val lines: List<Line>, val areas: List<Area>)

    private val ROADS = setOf("motorway", "trunk", "primary", "secondary", "tertiary", "minor", "service", "rail")
    private val WOODS = setOf("wood", "forest", "scrub")
    private val PARKS = setOf("park", "garden", "village_green", "recreation_ground", "cemetery", "allotments")

    // (the last few tiles, already read: moving about within them costs nothing)
    private val kept = object : LinkedHashMap<String, Part>(16, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Part>?) = size > 12 }

    private fun tileLon(x: Double, z: Int) = x / (1 shl z) * 360.0 - 180.0
    private fun tileLat(y: Double, z: Int): Double = Math.toDegrees(Math.atan(Math.sinh(Math.PI - 2.0 * Math.PI * y / (1 shl z))))
    private fun tileX(lon: Double, z: Int) = (lon + 180.0) / 360.0 * (1 shl z)
    private fun tileY(lat: Double, z: Int): Double { val r = Math.toRadians(lat); return (1.0 - Math.log(Math.tan(r) + 1.0 / Math.cos(r)) / Math.PI) / 2.0 * (1 shl z) }

    /** Everything within [reachM] metres of a place, or null while a tile there still has to be fetched. Background threads only. */
    @Synchronized
    fun around(tiles: BuildingTiles, lat: Double, lon: Double, reachM: Double): List<Part>? {
        val d = reachM / (40075016.686 * Math.max(0.05, Math.cos(Math.toRadians(lat))) / (1 shl tiles.Z))
        val fx = tileX(lon, tiles.Z); val fy = tileY(lat, tiles.Z)
        val out = ArrayList<Part>(); var all = true
        for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt()) {
            val p = kept["$x/$y"] ?: tiles.bytes(x, y)?.let { b -> read(b, x, y, tiles.Z).also { kept["$x/$y"] = it } }
            if (p == null) all = false else out += p
        }
        return if (all) out else null
    }

    private val keptRoads = object : LinkedHashMap<String, List<Line>>(8, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, List<Line>>?) = size > 4 }

    /**
     * Only the roads along a line ([at]: places on it, close together), or null when one of its tiles can't be had now. Fetches if it must:
     * background threads only. (Its own few tiles, kept apart from [around]'s: following a route would push out the ones round you.)
     */
    fun along(tiles: BuildingTiles, at: List<LL>): List<Line>? {
        val want = LinkedHashSet<Pair<Int, Int>>(); val d = 0.03   // (about 50 m: a road can lie just over the edge)
        for (p in at) {
            val fx = tileX(p.lon, tiles.Z); val fy = tileY(p.lat, tiles.Z)
            for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt()) want += x to y
        }
        val out = ArrayList<Line>()
        for ((x, y) in want) out += synchronized(keptRoads) { keptRoads["$x/$y"] } ?:
            readRoads(tiles.bytes(x, y) ?: return null, x, y, tiles.Z).also { synchronized(keptRoads) { keptRoads["$x/$y"] = it } }
        return out
    }

    fun readRoads(tile: ByteArray, tx: Int, ty: Int, z: Int): List<Line> {
        val out = ArrayList<Line>()
        BuildingMesh.features(tile, setOf("transportation")) { _, extent, type, tag, geom ->
            val cls = tag("class") as? String
            if (type != 2 || cls == null || cls !in ROADS || cls == "rail") return@features
            val ramp = (tag("ramp") as? Number)?.toInt() == 1; val one = (tag("oneway") as? Number)?.toInt() ?: 0; val tunnel = tag("brunnel") == "tunnel"
            for (l in BuildingMesh.lines(geom())) if (l.size >= 4)
                out += Line(cls, ramp, one, tunnel, DoubleArray(l.size) { i -> if (i % 2 == 0) tileLon(tx + l[i] / extent.toDouble(), z) else tileLat(ty + l[i] / extent.toDouble(), z) })
        }
        return out
    }

    private val BIG = setOf("motorway", "trunk", "primary", "secondary")
    // (as [kept], for the larger tiles: only the woods, the parks and the big roads through them)
    private val keptWide = object : LinkedHashMap<String, Part>(16, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Part>?) = size > 16 }

    /**
     * The woods, parks and big roads within [reachM] metres, for the distant trees, from the larger tiles the distant buildings are made from;
     * and whether every tile was there. Background threads only.
     */
    fun wide(tiles: BuildingTiles, lat: Double, lon: Double, reachM: Double): Pair<List<Part>, Boolean> {
        val d = reachM / (40075016.686 * Math.max(0.05, Math.cos(Math.toRadians(lat))) / (1 shl tiles.Z))
        val fx = tileX(lon, tiles.Z); val fy = tileY(lat, tiles.Z)
        val out = ArrayList<Part>(); var all = true
        for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt()) {
            val k = "$x/$y"
            val p = synchronized(keptWide) { keptWide[k] } ?: tiles.bytes(x, y)?.let { b -> read(b, x, y, tiles.Z, names = false).let { p -> Part(p.lines.filter { it.cls in BIG && !it.tunnel }, p.areas) }.also { synchronized(keptWide) { keptWide[k] = it } } }
            if (p == null) all = false else out += p
        }
        return out to all
    }

    /** [named]: the streets by name. [roads]: every road cars use, named or not (longitude, latitude pairs). */
    class Streets(val named: List<StreetEnds.Street>, val roads: List<DoubleArray>)
    private val keptStreets = object : LinkedHashMap<String, Streets>(8, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Streets>?) = size > 4 }
    private val CARS = setOf("motorway", "trunk", "primary", "secondary", "tertiary", "minor")

    /** The streets within [reachM] metres of a place, or null when a tile there can't be had now. Background threads only. (See [StreetEnds].) */
    fun streets(tiles: BuildingTiles, lat: Double, lon: Double, reachM: Double): Streets? {
        val d = reachM / (40075016.686 * Math.max(0.05, Math.cos(Math.toRadians(lat))) / (1 shl tiles.Z))
        val fx = tileX(lon, tiles.Z); val fy = tileY(lat, tiles.Z)
        val named = ArrayList<StreetEnds.Street>(); val roads = ArrayList<DoubleArray>()
        for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt()) {
            val s = synchronized(keptStreets) { keptStreets["$x/$y"] } ?: tiles.bytes(x, y)?.let { b -> readStreets(b, x, y, tiles.Z).also { synchronized(keptStreets) { keptStreets["$x/$y"] = it } } }
            // (the tile it is in must be there; a neighbour missing only means a street just over the edge isn't found)
            if (s == null) { if (x == Math.floor(fx).toInt() && y == Math.floor(fy).toInt()) return null else continue }
            named += s.named; roads += s.roads
        }
        return Streets(named, roads)
    }

    /** A house number and where it is. */
    class HouseNumber(val text: String, val lat: Double, val lon: Double)

    /** The house numbers within [reachM] metres of a place, or null while a tile there can't be had. Background threads only. */
    fun numbers(tiles: BuildingTiles, lat: Double, lon: Double, reachM: Double): List<HouseNumber>? {
        val d = reachM / (40075016.686 * Math.max(0.05, Math.cos(Math.toRadians(lat))) / (1 shl tiles.Z))
        val fx = tileX(lon, tiles.Z); val fy = tileY(lat, tiles.Z); val out = ArrayList<HouseNumber>(); val c = LL(lat, lon)
        for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt())
            readNumbers(tiles.bytes(x, y) ?: return null, x, y, tiles.Z).filterTo(out) { Geo.dist(LL(it.lat, it.lon), c) <= reachM }
        return out
    }

    /** (every house with the same number is one feature in the tile, so each of its spots is taken by itself) */
    fun readNumbers(tile: ByteArray, tx: Int, ty: Int, z: Int): List<HouseNumber> {
        val out = ArrayList<HouseNumber>()
        BuildingMesh.features(tile, setOf("housenumber")) { _, extent, type, tag, geom ->
            val n = tag("housenumber")?.toString()?.takeIf { it.isNotBlank() }
            if (type != 1 || n == null) return@features
            val g = BuildingMesh.points(geom()); var i = 0
            while (i + 1 < g.size) { out += HouseNumber(n, tileLat(ty + g[i + 1] / extent.toDouble(), z), tileLon(tx + g[i] / extent.toDouble(), z)); i += 2 }
        }
        return out
    }

    /** A motorway junction: its name and number ("" for either it hasn't got). */
    class Junction(val name: String, val ref: String, val lat: Double, val lon: Double)

    /** The junctions within [reachM] metres of a place, or null while a tile there can't be had. Background threads only. (See [JunctionNames].) */
    fun junctions(tiles: BuildingTiles, lat: Double, lon: Double, reachM: Double): List<Junction>? {
        val d = reachM / (40075016.686 * Math.max(0.05, Math.cos(Math.toRadians(lat))) / (1 shl tiles.Z))
        val fx = tileX(lon, tiles.Z); val fy = tileY(lat, tiles.Z); val out = ArrayList<Junction>(); val c = LL(lat, lon)
        for (x in Math.floor(fx - d).toInt()..Math.floor(fx + d).toInt()) for (y in Math.floor(fy - d).toInt()..Math.floor(fy + d).toInt())
            readJunctions(tiles.bytes(x, y) ?: return null, x, y, tiles.Z).filterTo(out) { Geo.dist(LL(it.lat, it.lon), c) <= reachM }
        return out
    }

    fun readJunctions(tile: ByteArray, tx: Int, ty: Int, z: Int): List<Junction> {
        val out = ArrayList<Junction>()
        BuildingMesh.features(tile, setOf("transportation_name")) { _, extent, type, tag, geom ->
            if (type != 1 || tag("subclass") != "junction") return@features
            val name = (tag("name") as? String).orEmpty().trim(); val ref = tag("ref")?.toString().orEmpty().trim()
            if (name.isEmpty() && ref.isEmpty()) return@features
            val g = BuildingMesh.points(geom()); var i = 0
            while (i + 1 < g.size) { out += Junction(name, ref, tileLat(ty + g[i + 1] / extent.toDouble(), z), tileLon(tx + g[i] / extent.toDouble(), z)); i += 2 }
        }
        return out
    }

    fun readStreets(tile: ByteArray, tx: Int, ty: Int, z: Int): Streets {
        val named = ArrayList<StreetEnds.Street>(); val roads = ArrayList<DoubleArray>()
        BuildingMesh.features(tile, setOf("transportation", "transportation_name")) { layer, extent, type, tag, geom ->
            if (type != 2) return@features
            val names = if (layer != "transportation_name") emptyList() else listOf("name", "name:latin", "name_en", "name:en").mapNotNull { tag(it) as? String }.filter { it.isNotBlank() }.distinct()
            if (if (layer == "transportation_name") names.isEmpty() || tag("class") as? String == "path" || tag("class") as? String == "rail" else tag("class") as? String !in CARS) return@features
            for (l in BuildingMesh.lines(geom())) if (l.size >= 4) {
                val g = DoubleArray(l.size) { i -> if (i % 2 == 0) tileLon(tx + l[i] / extent.toDouble(), z) else tileLat(ty + l[i] / extent.toDouble(), z) }
                if (names.isEmpty()) roads += g else named += StreetEnds.Street(names, g)
            }
        }
        return Streets(named, roads)
    }

    /** (the names' lines are about a metre off the roads' own at most) */
    private const val NAME_REACH = 3.0

    /** [names]: the roads' names too (not needed for the distant trees). */
    fun read(tile: ByteArray, tx: Int, ty: Int, z: Int, names: Boolean = true): Part {
        val lines = ArrayList<Line>(); val areas = ArrayList<Area>()
        val raw = ArrayList<IntArray>(); val named = ArrayList<RoadLabel.Named>(); var unit = 1.0; var extentOf = 4096.0
        BuildingMesh.features(tile, if (names) setOf("transportation", "landcover", "landuse", "transportation_name") else setOf("transportation", "landcover", "landuse")) { layer, extent, type, tag, geom ->
            val cls = tag("class") as? String ?: return@features
            fun geo(r: IntArray): DoubleArray {
                val a = DoubleArray(r.size)
                var i = 0
                while (i + 1 < r.size) { a[i] = tileLon(tx + r[i] / extent.toDouble(), z); a[i + 1] = tileLat(ty + r[i + 1] / extent.toDouble(), z); i += 2 }
                return a
            }
            if (layer == "transportation_name") {
                if (type != 2 || cls !in ROADS || cls == "rail") return@features
                val label = RoadLabel.of(cls, (tag("name") as? String).orEmpty(), tag("ref")?.toString().orEmpty())
                if (label.isNotEmpty()) for (l in BuildingMesh.lines(geom())) if (l.size >= 4) named += RoadLabel.Named(label, l)
            } else if (layer == "transportation") {
                if (type != 2 || cls !in ROADS) return@features
                val ramp = (tag("ramp") as? Number)?.toInt() == 1; val one = (tag("oneway") as? Number)?.toInt() ?: 0
                val tunnel = tag("brunnel") == "tunnel"
                for (l in BuildingMesh.lines(geom())) if (l.size >= 4) { raw += l; lines += Line(cls, ramp, one, tunnel, geo(l)) }
                extentOf = extent.toDouble()
                unit = extent / (40075016.686 / (1 shl z) * Math.cos(Math.toRadians(tileLat(ty + 0.5, z))))
            } else if (type == 3 && (if (layer == "landcover") cls in WOODS else cls in PARKS)) {
                // (closed, as the trees' own test of what is inside expects)
                for (poly in BuildingMesh.polygons(geom())) areas += Area(cls, poly.map { r -> val g = geo(r); if (g[0] == g[g.size - 2] && g[1] == g[g.size - 1]) g else g + doubleArrayOf(g[0], g[1]) })
            }
        }
        if (named.isEmpty()) return Part(lines, areas)
        fun geoAll(r: IntArray) = DoubleArray(r.size) { i -> if (i % 2 == 0) tileLon(tx + r[i] / extentOf, z) else tileLat(ty + r[i] / extentOf, z) }
        val out = ArrayList<Line>(lines.size)
        for ((i, l) in lines.withIndex()) {
            if (l.cls == "rail") { out += l; continue }
            // (looked at every 20 m or so)
            val parts = RoadLabel.pieces(raw[i], named, NAME_REACH * unit, 20.0 * unit)
            for ((pts, name) in parts) out += Line(l.cls, l.ramp, l.oneway, l.tunnel, if (parts.size == 1) l.pts else geoAll(pts), name)
        }
        return Part(out, areas)
    }
}
