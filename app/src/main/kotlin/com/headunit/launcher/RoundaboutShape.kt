package com.headunit.launcher

/**
 * The real shape of a roundabout, for the turn picture, where the route service only says "left, 4th exit" (TomTom): the way in and the
 * way out come from the route's own line, the other roads from the map. Without it the picture shows a road to the left, ahead and right
 * whether they are there or not, and an exit far back looks like one straight to the side (#803).
 */
internal object RoundaboutShape {
    /** Compass degrees: heading on the way [into] it, heading on the way [out], and where the other roads leave the ring. */
    class Shape(val into: Double, val out: Double, val others: List<Double>)
    /** The ring on the route's line: where you join and leave it (metres along), the way in and out, its middle and its size. */
    class Ring(val from: Double, val to: Double, val into: Double, val out: Double, val mid: LL, val radius: Double)

    private const val STEP = 4.0

    /** [a] minus [b] as -180..180. */
    private fun off(a: Double, b: Double) = ((a - b) % 360.0 + 540.0) % 360.0 - 180.0
    private fun norm(a: Double) = (a % 360.0 + 360.0) % 360.0
    private fun brg(p: LL, q: LL) = norm(Math.toDegrees(Math.atan2((q.lon - p.lon) * Math.cos(Math.toRadians(p.lat)), q.lat - p.lat)))

    private fun ahead(p: LL, deg: Double, m: Double) = LL(p.lat + m * Math.cos(Math.toRadians(deg)) / 110540.0,
        p.lon + m * Math.sin(Math.toRadians(deg)) / (111320.0 * Math.cos(Math.toRadians(p.lat))))

    /**
     * The ring the route [pts] ([cum]: metres along) goes round near [at], or null when the line doesn't clearly bend round one (a tiny one
     * driven straight over). [clockwise]: which way traffic goes round. The ring is the longest steady bend that way.
     */
    fun ring(pts: List<LL>, cum: DoubleArray, at: Double, clockwise: Boolean): Ring? {
        val end = cum.lastOrNull() ?: return null
        val lo = maxOf(0.0, at - 40.0); val hi = minOf(end, at + 320.0)
        if (hi - lo < 60.0) return null
        val n = ((hi - lo) / STEP).toInt()
        var i = 0
        val p = List(n + 1) { k ->
            val d = lo + k * STEP
            while (i < cum.size - 2 && cum[i + 1] < d) i++
            val seg = cum[i + 1] - cum[i]; val t = if (seg > 0) ((d - cum[i]) / seg).coerceIn(0.0, 1.0) else 0.0
            LL(pts[i].lat + (pts[i + 1].lat - pts[i].lat) * t, pts[i].lon + (pts[i + 1].lon - pts[i].lon) * t)
        }
        // how far the line has turned the way the traffic goes round, up to each point (over 4 m each side, so a corner in the line is a bend)
        val head = DoubleArray(n + 1) { k -> brg(p[maxOf(0, k - 1)], p[minOf(n, k + 1)]) }
        val turned = DoubleArray(n + 1)
        for (k in 1..n) turned[k] = turned[k - 1] + off(head[k], head[k - 1]) * (if (clockwise) 1 else -1)
        // the first bend that way of 45 degrees or more: it ends where the line bends back, or runs straight for 30 m
        var s = 0; var top = 0
        for (k in 1..n) {
            if (turned[k] > turned[top] + 2.0) top = k
            else if (turned[top] - turned[s] >= 45.0) { if (turned[k] < turned[top] - 10.0 || (k - top) * STEP >= 30.0) break }
            else if ((k - top) * STEP >= 30.0) { s = k; top = k }
            if (turned[k] <= turned[s]) { s = k; top = k }
        }
        while (s < top - 1 && turned[s + 1] <= turned[s] + 1.0) s++
        if (turned[top] - turned[s] < 45.0) return null
        val sD = lo + s * STEP; val eD = lo + top * STEP
        // (it has to be the roundabout asked for, not a bend further on)
        if (sD > at + 60.0) return null
        val round = p.subList(s, top + 1)
        // the ring's size from how sharply it bends, and its middle to the side of the line it bends to
        val radius = (eD - sD) / Math.toRadians(turned[top] - turned[s])
        if (radius < 5.0 || radius > 120.0) return null
        val m = round.size / 2
        val mid = ahead(round[m], head[s + m] + (if (clockwise) 90.0 else -90.0), radius)
        fun far(d: Double): LL { var j = cum.indexOfFirst { it >= d }; if (j < 1) j = if (d <= 0) 1 else cum.size - 1
            val seg = cum[j] - cum[j - 1]; val t = if (seg > 0) ((d - cum[j - 1]) / seg).coerceIn(0.0, 1.0) else 0.0
            return LL(pts[j - 1].lat + (pts[j].lat - pts[j - 1].lat) * t, pts[j - 1].lon + (pts[j].lon - pts[j - 1].lon) * t) }
        val back = far(maxOf(0.0, sD - 45.0)); val on2 = far(minOf(end, eD + 45.0))
        // (seen from the middle: the little swerves onto and off the ring don't count)
        if (Geo.dist(back, mid) < radius || Geo.dist(on2, mid) < radius) return null
        return Ring(sD, eD, norm(brg(back, mid)), brg(mid, on2), mid, radius)
    }

    /** The other roads off [r], from the map's [lines] (longitude, latitude pairs): where they cross a circle a little outside the ring. */
    fun arms(r: Ring, lines: List<DoubleArray>): List<Double> {
        val kx = 111320.0 * Math.cos(Math.toRadians(r.mid.lat)); val ky = 110540.0
        val reach = r.radius + maxOf(14.0, r.radius * 0.5)
        val got = ArrayList<Double>()
        for (l in lines) for (i in 0 until l.size / 2 - 1) {
            val ax = (l[2 * i] - r.mid.lon) * kx; val ay = (l[2 * i + 1] - r.mid.lat) * ky
            val bx = (l[2 * i + 2] - r.mid.lon) * kx; val by = (l[2 * i + 3] - r.mid.lat) * ky
            val da = Math.hypot(ax, ay) - reach; val db = Math.hypot(bx, by) - reach
            if (da * db > 0.0 || da == db) continue
            val t = da / (da - db)
            got += norm(Math.toDegrees(Math.atan2(ax + (bx - ax) * t, ay + (by - ay) * t)))
        }
        // (a road's two halves, one each way, are one road; the way you come in and your exit aren't others)
        val out = ArrayList<MutableList<Double>>()
        for (g in got.sorted()) if (out.isNotEmpty() && off(g, out.last().last()) < 28.0) out.last() += g else out += mutableListOf(g)
        if (out.size > 1 && off(out.first().first(), out.last().last()) < 28.0) { val f = out.removeAt(0); out.last() += f }
        return out.map { c -> norm(c.first() + c.sumOf { off(it, c.first()) } / c.size) }
            .filter { Math.abs(off(it, r.out)) > 30.0 && Math.abs(off(it, r.into + 180.0)) > 30.0 }
    }

    /** Whether [s] fits what the route says of the roundabout [st]: a line that was read wrong is left out, and the plain picture stays. */
    fun agrees(s: Shape, st: Step): Boolean = st.rbTurn == 0.0 || Math.abs(off(s.out - s.into, st.rbTurn)) <= 75.0

    private val CARS = setOf("motorway", "trunk", "primary", "secondary", "tertiary", "minor")

    /** The shape of the roundabout at [at] metres along [route], or null when it can't be told. May fetch the map there: background threads only. */
    fun of(ctx: android.content.Context, route: Route, at: Double, clockwise: Boolean): Shape? {
        val r = ring(route.pts, route.cum, at, clockwise) ?: return null
        val parts = try { StreetEnds.parts(ctx, r.mid, r.radius + 80.0) } catch (e: Exception) { null } ?: return Shape(r.into, r.out, emptyList())
        return Shape(r.into, r.out, arms(r, parts.flatMap { it.lines }.filter { it.cls in CARS && !it.tunnel }.map { it.pts }))
    }
}
