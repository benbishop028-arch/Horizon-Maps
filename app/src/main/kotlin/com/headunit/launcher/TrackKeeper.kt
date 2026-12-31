package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.hypot

/** Off the GPX track being driven: how far its nearest point is, which side of you that is on, and where. */
class OffTrack(val dist: Double, val left: Boolean, val point: LL)

/**
 * "If you leave the track: Show the way back" (Settings › Places & trips › GPX tracks, JoCarBin #885): no new route while you're off the
 * track, but the way back to its nearest point.
 */
object TrackKeeper {
    /** Further from the track than this is off it, and nearer than [BACK] is back on it (metres, before the GPS's own error). */
    const val OFF = 50.0
    const val BACK = 30.0

    /** The nearest point of a track: after its [index]th point, [dist] metres away. */
    class Near(val index: Int, val point: LL, val dist: Double)

    /**
     * The nearest point of [line] to [p]. A track that comes back along the same road is as near at both places: the one nearest to where you
     * were ([last]) counts then. No distances on the sphere: it's done at every position, on tracks of tens of thousands of points.
     */
    fun nearest(line: List<LL>, p: LL, last: Int = 0): Near? {
        if (line.size < 2) return null
        val kx = cos(Math.toRadians(p.lat)) * 111_320.0; val ky = 110_574.0
        val n = line.size - 1
        var x = 0.0; var y = 0.0
        // (how far the piece after point i is, its nearest point left in x and y)
        fun off(i: Int): Double {
            val a = line[i]; val b = line[i + 1]
            val ax = (a.lon - p.lon) * kx; val ay = (a.lat - p.lat) * ky
            val dx = (b.lon - a.lon) * kx; val dy = (b.lat - a.lat) * ky
            val l2 = dx * dx + dy * dy
            val f = if (l2 > 0.0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            x = ax + dx * f; y = ay + dy * f
            return hypot(x, y)
        }
        var best = Double.MAX_VALUE; var bi = 0
        for (i in 0 until n) { val d = off(i); if (d < best) { best = d; bi = i } }
        // from where you were, outwards, to the first place that is as near, give or take 15 m; then along to the nearest point there
        val from = last.coerceIn(0, n - 1)
        for (k in 0..n) {
            val i = if (from + k < n && off(from + k) <= best + 15.0) from + k else if (from - k >= 0 && off(from - k) <= best + 15.0) from - k else continue
            bi = i
            while (bi + 1 < n && off(bi + 1) < off(bi)) bi++
            while (bi > 0 && off(bi - 1) < off(bi)) bi--
            break
        }
        val d = off(bi)
        return Near(bi, LL(p.lat + y / ky, p.lon + x / kx), d)
    }

    /** Is [point] on your left, going [heading]? */
    fun onLeft(p: LL, heading: Double, point: LL): Boolean = ((Geo.bearing(p, point) - heading) % 360.0 + 360.0) % 360.0 > 180.0

    /** How many of [vias] (points of [line], in order) come before its [index]th point: those are behind you. */
    fun passed(line: List<LL>, vias: List<LL>, index: Int): Int {
        var k = 0
        for (i in 0..minOf(index, line.size - 1)) while (k < vias.size && line[i] == vias[k]) k++
        return k
    }
}
