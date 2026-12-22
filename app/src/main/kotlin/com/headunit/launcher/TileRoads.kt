package com.headunit.launcher

import java.util.LinkedHashMap

/**
 * The roads, rails, woods and parks round a place, read in the background from the map's own tiles (the same files the 3D buildings are
 * made from). The open map used to be asked for them instead, and it can't draw until it has answered: in a city, with thousands of
 * roads, that was a pause every second or two while the map moved.
 */
internal object TileRoads {
    /** [pts]: longitude, latitude pairs. */
    class Line(val cls: String, val ramp: Boolean, val oneway: Int, val tunnel: Boolean, val pts: DoubleArray)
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

    fun read(tile: ByteArray, tx: Int, ty: Int, z: Int): Part {
        val lines = ArrayList<Line>(); val areas = ArrayList<Area>()
        BuildingMesh.features(tile, setOf("transportation", "landcover", "landuse")) { layer, extent, type, tag, geom ->
            val cls = tag("class") as? String ?: return@features
            fun geo(r: IntArray): DoubleArray {
                val a = DoubleArray(r.size)
                var i = 0
                while (i + 1 < r.size) { a[i] = tileLon(tx + r[i] / extent.toDouble(), z); a[i + 1] = tileLat(ty + r[i + 1] / extent.toDouble(), z); i += 2 }
                return a
            }
            if (layer == "transportation") {
                if (type != 2 || cls !in ROADS) return@features
                val ramp = (tag("ramp") as? Number)?.toInt() == 1; val one = (tag("oneway") as? Number)?.toInt() ?: 0
                val tunnel = tag("brunnel") == "tunnel"
                for (l in BuildingMesh.lines(geom())) if (l.size >= 4) lines += Line(cls, ramp, one, tunnel, geo(l))
            } else if (type == 3 && (if (layer == "landcover") cls in WOODS else cls in PARKS)) {
                // (closed, as the trees' own test of what is inside expects)
                for (poly in BuildingMesh.polygons(geom())) areas += Area(cls, poly.map { r -> val g = geo(r); if (g[0] == g[g.size - 2] && g[1] == g[g.size - 1]) g else g + doubleArrayOf(g[0], g[1]) })
            }
        }
        return Part(lines, areas)
    }
}
