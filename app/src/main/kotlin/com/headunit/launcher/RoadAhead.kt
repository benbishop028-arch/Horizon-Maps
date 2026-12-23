package com.headunit.launcher

/**
 * The road in front of you when there is no route: from where you are, along the road you're on, round its bends. Between two GPS
 * positions the arrow used to run straight on the way you were last heading, so on a bend it left the road until the next one came.
 */
internal object RoadAhead {
    /** One road: latitude, longitude pairs, and whether it may only be driven the way it is drawn. */
    class Line(val pts: DoubleArray, val oneway: Boolean)

    /** [pts]: latitude, longitude pairs from where you are; [cum]: metres along to each. */
    class Path(val pts: DoubleArray, val cum: DoubleArray) {
        val length: Double get() = cum[cum.size - 1]
        /** Into [out]: the place [metres] along (carrying straight on past the end) and the way the road runs there. */
        fun at(metres: Double, out: DoubleArray) {
            val m = Math.max(0.0, metres)
            var i = 1
            while (i < cum.size - 1 && cum[i] < m) i++
            val seg = Math.max(0.01, cum[i] - cum[i - 1]); val t = (m - cum[i - 1]) / seg
            val a = 2 * (i - 1); val b = 2 * i
            out[0] = pts[a] + (pts[b] - pts[a]) * t; out[1] = pts[a + 1] + (pts[b + 1] - pts[a + 1]) * t
            out[2] = bearing(pts[a], pts[a + 1], pts[b], pts[b + 1])
        }
    }

    private const val M = 111320.0
    private fun kx(lat: Double) = M * Math.max(0.05, Math.cos(Math.toRadians(lat)))
    private fun bearing(la: Double, lo: Double, la2: Double, lo2: Double) = (Math.toDegrees(Math.atan2((lo2 - lo) * kx(la), (la2 - la) * M)) + 360.0) % 360.0
    private fun turn(a: Double, b: Double) = Math.abs(((a - b + 540.0) % 360.0 + 360.0) % 360.0 - 180.0)

    /**
     * The next [metres] of road from [lat], [lon], heading [heading]. Where a road ends, or is cut at the edge of a map tile, the one that
     * carries on straightest is taken. Null when you aren't on any of the [roads].
     */
    fun path(lat: Double, lon: Double, heading: Double, metres: Double, roads: List<Line>): Path? {
        val k = kx(lat); val reach = metres + 60.0
        // (only the roads near enough to matter: a city has thousands)
        val near = roads.filter { r ->
            var s = 90.0; var n = -90.0; var w = 180.0; var e = -180.0; var i = 0
            while (i + 1 < r.pts.size) { val y = r.pts[i]; val x = r.pts[i + 1]; if (y < s) s = y; if (y > n) n = y; if (x < w) w = x; if (x > e) e = x; i += 2 }
            r.pts.size >= 4 && (s - lat) * M < reach && (lat - n) * M < reach && (w - lon) * k < reach && (lon - e) * k < reach
        }
        val pts = ArrayList<Double>(); val cum = ArrayList<Double>()
        var y = lat; var x = lon; var h = heading; var gone = 0.0
        pts += y; pts += x; cum += 0.0
        var most = 40.0
        for (round in 0 until 12) {
            if (gone >= metres) break
            var best: Line? = null; var seg = 0; var fwd = true; var score = 1e9
            for (r in near) for (i in 0 until r.pts.size / 2 - 1) {
                val ax = (r.pts[2 * i + 1] - x) * k; val ay = (r.pts[2 * i] - y) * M
                val dx = (r.pts[2 * i + 3] - x) * k - ax; val dy = (r.pts[2 * i + 2] - y) * M - ay
                val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d > 3.0) continue
                val b = (Math.toDegrees(Math.atan2(dx, dy)) + 360.0) % 360.0
                for (f in 0..1) {
                    if (f == 1 && r.oneway) continue
                    // (nothing of this piece is left that way: its end is where we are)
                    val left = (if (f == 0) 1.0 - t else t) * Math.sqrt(l2)
                    val last = if (f == 0) i == r.pts.size / 2 - 2 else i == 0
                    if (last && left < 1.0) continue
                    val off = turn(if (f == 0) b else (b + 180.0) % 360.0, h)
                    if (off > most) continue
                    val sc = off + d * 4.0
                    if (sc < score) { score = sc; best = r; seg = i; fwd = f == 0 }
                }
            }
            val r = best ?: break
            var i = if (fwd) seg + 1 else seg
            val before = gone
            while (i >= 0 && i < r.pts.size / 2 && gone < metres) {
                val ny = r.pts[2 * i]; val nx = r.pts[2 * i + 1]
                val d = Math.hypot((nx - x) * k, (ny - y) * M)
                if (d > 0.3) { h = bearing(y, x, ny, nx); gone += d; y = ny; x = nx; pts += y; pts += x; cum += gone }
                i += if (fwd) 1 else -1
            }
            if (gone - before < 0.3) break
            most = 50.0
        }
        return if (cum.size < 2) null else Path(pts.toDoubleArray(), cum.toDoubleArray())
    }
}
