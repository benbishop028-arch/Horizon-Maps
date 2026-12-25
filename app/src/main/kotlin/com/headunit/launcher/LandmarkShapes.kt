package com.headunit.launcher

/**
 * A landmark drawn from its real shape in OpenStreetMap (see [OsmScenery.Area.details]) instead of a generic model: each part of the
 * building as a block from its lowest height to the top of its walls, in its own colours, with its roof (gabled, hipped, dome, cone)
 * built up as a few thin steps that narrow towards the top. Gives one GeoJSON string for an extrusion layer that reads "b" (base),
 * "h" (top) and "c" (colour).
 */
object LandmarkShapes {
    class Result(val geoJson: String, val hideFilter: String?)

    /** Worth drawing from its parts: the map tiles carry a height for it too, so the tile's own block can be hidden under ours. */
    fun usable(parts: List<DoubleArray>): Boolean = parts.any { it.size >= 16 && it[7] > 0.0 }

    private const val STEPS = 5
    private const val MAX_PIECES = 1800

    /** Builds the shapes for the landmarks in [all] (each the parts of one landmark that [usable]). */
    fun build(all: List<List<DoubleArray>>): Result {
        val sb = StringBuilder("{\"type\":\"FeatureCollection\",\"features\":[")
        var n = 0
        val hide = ArrayList<Pair<Double, Double>>()
        fun add(lat: DoubleArray, lon: DoubleArray, b: Double, h: Double, c: Int) {
            if (n >= MAX_PIECES || h - b < 0.05) return
            if (n > 0) sb.append(',')
            n++
            sb.append("{\"type\":\"Feature\",\"properties\":{\"b\":").append(String.format(java.util.Locale.US, "%.2f", b))
                .append(",\"h\":").append(String.format(java.util.Locale.US, "%.2f", h)).append(",\"c\":\"#").append(String.format("%06X", c and 0xFFFFFF))
                .append("\"},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
            for (i in 0..lat.size) {
                val k = i % lat.size
                if (i > 0) sb.append(',')
                sb.append('[').append(String.format(java.util.Locale.US, "%.6f,%.6f", lon[k], lat[k])).append(']')
            }
            sb.append("]]}}")
        }
        for (parts in all) {
            // (when a building has mapped parts, they replace its plain outline)
            val hasParts = parts.any { it[6] < 0.5 && it.size >= 16 }
            for (p in parts) {
                if (p.size < 16 || (hasParts && p[6] > 0.5)) continue
                val cnt = (p.size - 8) / 2
                val m = cnt - 1                         // (the last point repeats the first)
                if (m < 3) continue
                val lat0 = p[8]; val kx = 111320.0 * Math.cos(Math.toRadians(lat0)); val ky = 111320.0
                var cx = 0.0; var cy = 0.0
                for (i in 0 until m) { cx += p[9 + i * 2]; cy += p[8 + i * 2] }
                cx /= m; cy /= m                        // centre as lon, lat
                val xs = DoubleArray(m) { (p[9 + it * 2] - cx) * kx }
                val ys = DoubleArray(m) { (p[8 + it * 2] - cy) * ky }
                fun emit(sx: DoubleArray, sy: DoubleArray, b: Double, h: Double, c: Int) {
                    add(DoubleArray(m) { cy + sy[it] / ky }, DoubleArray(m) { cx + sx[it] / kx }, b, h, c)
                }
                val minH = p[0]; val wallTop = p[1]; val code = p[2].toInt(); val roofH = p[3]
                emit(xs, ys, minH, wallTop, p[4].toInt())
                if (p[7] > 0.0) hide += Pair(p[7], minH)
                if (code == 0 || roofH < 0.5) continue
                // the long direction of the part, for gabled roofs (which narrow across it only)
                var th = 0.0; var bestLen = 0.0
                for (i in 0 until m) {
                    val j = (i + 1) % m
                    val l = Math.hypot(xs[j] - xs[i], ys[j] - ys[i])
                    if (l > bestLen) { bestLen = l; th = Math.atan2(ys[j] - ys[i], xs[j] - xs[i]) }
                }
                val steps = if (code == 3 || code == 4) 6 else STEPS
                for (s in 0 until steps) {
                    val t = (s + 0.5) / steps
                    val z0 = wallTop + roofH * s / steps; val z1 = wallTop + roofH * (s + 1) / steps
                    val k = when (code) {
                        3 -> Math.sqrt(Math.max(0.0, 1 - t * t))
                        else -> 1 - t
                    }.coerceIn(0.05, 1.0)
                    if (code == 1) {
                        val c = Math.cos(th); val sn = Math.sin(th)
                        val rx = DoubleArray(m); val ry = DoubleArray(m)
                        for (i in 0 until m) {
                            val u = xs[i] * c + ys[i] * sn; val v = -xs[i] * sn + ys[i] * c
                            val v2 = v * k
                            rx[i] = u * c - v2 * sn; ry[i] = u * sn + v2 * c
                        }
                        emit(rx, ry, z0, z1, p[5].toInt())
                    } else {
                        emit(DoubleArray(m) { xs[it] * k }, DoubleArray(m) { ys[it] * k }, z0, z1, p[5].toInt())
                    }
                }
            }
        }
        sb.append("]}")
        return Result(sb.toString(), hideFilterFor(hide))
    }

    /**
     * A filter for the map's own building layers that leaves out the tile's block for each part drawn here: the one with the same
     * mapped height (and lowest height) as the part. (Tile buildings have no id and can't be matched by place, so by height.)
     */
    private fun hideFilterFor(heights: List<Pair<Double, Double>>): String? {
        val uniq = heights.distinctBy { Math.round(it.first * 10) * 1000 + Math.round(it.second * 10) }.take(60)
        if (uniq.isEmpty()) return null
        val sb = StringBuilder("[\"!\",[\"any\"")
        for ((h, m) in uniq) {
            sb.append(String.format(java.util.Locale.US,
                ",[\"all\",[\"<\",[\"abs\",[\"-\",[\"get\",\"render_height\"],%.2f]],0.06],[\"<\",[\"abs\",[\"-\",[\"coalesce\",[\"get\",\"render_min_height\"],0],%.2f]],0.06]]", h, m))
        }
        return sb.append("]]").toString()
    }
}
