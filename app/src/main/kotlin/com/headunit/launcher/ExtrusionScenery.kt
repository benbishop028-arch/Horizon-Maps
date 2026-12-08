package com.headunit.launcher

/**
 * Trees and landmarks drawn as stacked flat-topped 3D shapes (map "extrusions") instead of 3D model files, for map engines that have
 * no model layer (MapLibre). Builds one GeoJSON string: each piece is a small polygon with a base height "b", a top height "h" and a
 * colour "c", for a fill-extrusion layer that reads those three.
 */
object ExtrusionScenery {
    private class Out(val lat0: Double, val lon0: Double) {
        val sb = StringBuilder("{\"type\":\"FeatureCollection\",\"features\":[")
        var n = 0
        private val ky = 111320.0
        private val kx = 111320.0 * Math.cos(Math.toRadians(lat0))

        /** A ring of [sides] points [r] metres from ([lat], [lon]), turned by [rot] radians, from [b] to [h] metres up. */
        fun ngon(lat: Double, lon: Double, r: Double, sides: Int, rot: Double, b: Double, h: Double, c: String) {
            val pts = ArrayList<DoubleArray>()
            for (i in 0 until sides) {
                val a = rot + 2 * Math.PI * i / sides
                pts += doubleArrayOf(lon + r * Math.cos(a) / (111320.0 * Math.cos(Math.toRadians(lat))), lat + r * Math.sin(a) / ky)
            }
            add(pts, b, h, c)
        }

        /** A rectangle [w] metres east-west and [d] north-south round ([lat], [lon]). */
        fun rect(lat: Double, lon: Double, w: Double, d: Double, b: Double, h: Double, c: String) {
            val dx = w / 2 / (111320.0 * Math.cos(Math.toRadians(lat))); val dy = d / 2 / ky
            add(listOf(doubleArrayOf(lon - dx, lat - dy), doubleArrayOf(lon + dx, lat - dy), doubleArrayOf(lon + dx, lat + dy), doubleArrayOf(lon - dx, lat + dy)), b, h, c)
        }

        fun add(pts: List<DoubleArray>, b: Double, h: Double, c: String) {
            if (n > 0) sb.append(',')
            n++
            sb.append("{\"type\":\"Feature\",\"properties\":{\"b\":").append(b).append(",\"h\":").append(h).append(",\"c\":\"").append(c)
                .append("\"},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
            for ((i, p) in (pts + pts[0]).withIndex()) {
                if (i > 0) sb.append(',')
                sb.append('[').append(String.format(java.util.Locale.US, "%.6f,%.6f", p[0], p[1])).append(']')
            }
            sb.append("]]}}")
        }

        fun done(): String = sb.append("]}").toString()
    }

    /** The nearest [maxTrees] trees within [radius] metres and the nearest [maxLandmarks] landmarks round ([lat], [lon]). */
    fun build(areas: List<OsmScenery.Area>, lat: Double, lon: Double, maxTrees: Int = 400, radius: Double = 500.0, maxLandmarks: Int = 12): String {
        val o = Out(lat, lon)
        val kx = 111320.0 * Math.cos(Math.toRadians(lat)); val ky = 111320.0
        val near = ArrayList<DoubleArray>()
        for (a in areas) {
            var i = 0
            while (i + 1 < a.trees.size) {
                val dx = (a.trees[i + 1] - lon) * kx; val dy = (a.trees[i] - lat) * ky
                val d2 = dx * dx + dy * dy
                if (d2 < radius * radius) near += doubleArrayOf(a.trees[i], a.trees[i + 1], d2)
                i += 2
            }
        }
        near.sortBy { it[2] }
        for (t in near.take(maxTrees)) tree(o, t[0], t[1])
        val lms = areas.flatMap { it.landmarks }.sortedBy { Math.hypot((it[0] - lat) * ky, (it[1] - lon) * kx) }.take(maxLandmarks)
        for (l in lms) when (l[2].toInt()) {
            OsmScenery.SPIRE -> church(o, l[0], l[1])
            OsmScenery.CASTLE -> castle(o, l[0], l[1])
            else -> tower(o, l[0], l[1])
        }
        return o.done()
    }

    private fun tree(o: Out, lat: Double, lon: Double) {
        val h = Math.abs(((lat * 7919.0 + lon * 104729.0) * 1000.0).toLong())
        val s = 0.85 + (h / 13 % 40) / 100.0           // 0.85 to 1.24 times
        val rot = (h % 360) * Math.PI / 180
        o.ngon(lat, lon, 0.38 * s, 6, rot, 0.0, 3.4 * s, "#6B4A2F")
        if (h / 7 % 10 >= 8) {
            // a conifer: four steps narrowing to the top
            o.ngon(lat, lon, 3.0 * s, 8, rot, 1.4 * s, 4.6 * s, "#2F5F3A")
            o.ngon(lat, lon, 2.3 * s, 8, rot, 4.6 * s, 7.2 * s, "#376B41")
            o.ngon(lat, lon, 1.6 * s, 8, rot, 7.2 * s, 9.5 * s, "#3F7849")
            o.ngon(lat, lon, 0.8 * s, 8, rot, 9.5 * s, 11.5 * s, "#478451")
        } else {
            o.ngon(lat, lon, 2.9 * s, 8, rot, 3.2 * s, 7.0 * s, "#3B7536")
            o.ngon(lat, lon, 2.2 * s, 8, rot, 7.0 * s, 9.6 * s, "#4A8A40")
            o.ngon(lat, lon, 1.2 * s, 8, rot, 9.6 * s, 11.8 * s, "#62AB54")
        }
    }

    private fun tower(o: Out, lat: Double, lon: Double) {
        o.ngon(lat, lon, 3.6, 8, 0.39, 0.0, 34.0, "#C9C2B6")
        o.ngon(lat, lon, 5.8, 8, 0.39, 34.0, 38.0, "#8E8679")
        o.ngon(lat, lon, 1.2, 6, 0.0, 38.0, 50.0, "#7A8691")
    }

    private fun church(o: Out, lat: Double, lon: Double) {
        val dy = 1.0 / 111320.0
        o.rect(lat, lon, 12.0, 32.0, 0.0, 10.0, "#CBBFA9")
        o.rect(lat, lon, 6.0, 32.0, 10.0, 14.0, "#6F5A4E")
        o.rect(lat, lon, 28.0, 10.0, 0.0, 9.0, "#CBBFA9")
        val tLat = lat + 18.0 * dy
        o.rect(tLat, lon, 8.0, 8.0, 0.0, 24.0, "#CBBFA9")
        o.rect(tLat, lon, 6.6, 6.6, 24.0, 30.0, "#4E5F68")
        o.rect(tLat, lon, 4.6, 4.6, 30.0, 36.0, "#4E5F68")
        o.rect(tLat, lon, 3.0, 3.0, 36.0, 42.0, "#4E5F68")
        o.rect(tLat, lon, 1.4, 1.4, 42.0, 50.0, "#4E5F68")
    }

    private fun castle(o: Out, lat: Double, lon: Double) {
        val dy = 1.0 / 111320.0; val dx = 1.0 / (111320.0 * Math.cos(Math.toRadians(lat)))
        o.rect(lat, lon, 20.0, 20.0, 0.0, 18.0, "#A89D8D")
        o.rect(lat, lon, 8.0, 8.0, 18.0, 24.0, "#6B5A52")
        for (sx in intArrayOf(-1, 1)) for (sz in intArrayOf(-1, 1)) {
            val la = lat + sz * 16.0 * dy; val lo = lon + sx * 16.0 * dx
            o.ngon(la, lo, 5.0, 10, 0.0, 0.0, 20.0, "#B6AB9A")
            o.ngon(la, lo, 5.6, 10, 0.0, 20.0, 23.0, "#6B5A52")
            o.ngon(la, lo, 3.8, 10, 0.0, 23.0, 26.0, "#6B5A52")
            o.ngon(la, lo, 2.0, 10, 0.0, 26.0, 29.0, "#6B5A52")
        }
        for (sz in intArrayOf(-1, 1)) o.rect(lat + sz * 16.0 * dy, lon, 32.0, 2.4, 0.0, 9.0, "#9E9383")
        for (sx in intArrayOf(-1, 1)) o.rect(lat, lon + sx * 16.0 * dx, 2.4, 32.0, 0.0, 9.0, "#9E9383")
    }
}
