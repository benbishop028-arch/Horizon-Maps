package com.headunit.launcher

/** Whether a road closure from the traffic service really is on your route, not just beside it. */
internal object Closures {
    /** Within this far of the route's line counts as on it (metres): less than the gap to the other carriageway or a slip road pulling away. */
    private const val ON_M = 14.0
    /** A closure this long on the route counts, even when it carries on somewhere the route doesn't go (metres). */
    private const val LONG_M = 600.0

    /**
     * True when the closure [line] runs along the route [pts] ([cum]: metres to each point) near [atOff] metres, the way you're going, for
     * most of its length. A closed exit or slip road lies beside the route only at its start, and the other carriageway only at a
     * distance, so a motorway with those closed is still open to you (andi73-t900 #704).
     */
    fun onRoute(pts: List<LL>, cum: DoubleArray, line: List<LL>, atOff: Double): Boolean {
        if (line.isEmpty() || pts.size < 2) return false
        val len = (1 until line.size).sumOf { Geo.dist(line[it - 1], line[it]) }
        if (line.size < 2 || len < 1.0) return near(pts, cum, line[0], null, atOff, 0.0)
        // (every 15 m at most, so a closure drawn with few points is judged along its whole length)
        val step = maxOf(15.0, len / 200.0)
        var on = 0.0; var all = 0.0
        for (i in 1 until line.size) {
            val a = line[i - 1]; val b = line[i]; val l = Geo.dist(a, b)
            if (l < 0.5) continue
            val head = Geo.bearing(a, b); val n = maxOf(1, Math.ceil(l / step).toInt())
            for (k in 0 until n) {
                val f = (k + 0.5) / n
                all += l / n
                if (near(pts, cum, LL(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f), head, atOff, len)) on += l / n
            }
        }
        return on >= LONG_M || (all > 0 && on / all >= 0.6)
    }

    /** Whether [q] is on the route's line within [reach] (and 600) metres of [atOff], where the route heads within 50 degrees of [head]. */
    private fun near(pts: List<LL>, cum: DoubleArray, q: LL, head: Double?, atOff: Double, reach: Double): Boolean {
        val k = 111_320.0 * Math.cos(Math.toRadians(q.lat))
        for (i in 0 until pts.size - 1) {
            if (cum[i + 1] < atOff - 600 - reach || cum[i] > atOff + 600 + reach) continue
            val ax = (pts[i].lon - q.lon) * k; val ay = (pts[i].lat - q.lat) * 110_540.0
            val dx = (pts[i + 1].lon - pts[i].lon) * k; val dy = (pts[i + 1].lat - pts[i].lat) * 110_540.0
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val cx = ax + dx * t; val cy = ay + dy * t
            if (cx * cx + cy * cy > ON_M * ON_M) continue
            if (head == null) return true
            val turn = Math.abs(((Geo.bearing(pts[i], pts[i + 1]) - head) % 360.0 + 540.0) % 360.0 - 180.0)
            if (turn < 50.0) return true
        }
        return false
    }
}
