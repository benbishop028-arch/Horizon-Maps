package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor

/**
 * A road's points sorted into squares of about 44 m, to tell how much of another route runs along it. Each point is then compared only
 * with the few near it: compared with every point of the road, two long routes took so many sums that the screen froze (#735).
 */
internal class RoadGrid(road: List<LL>) {
    private val dLat = 0.0004
    // (as wide as that at the end of the road furthest from the equator, so a square is never narrower than the distance looked for)
    private val dLon = dLat / cos(Geo.rad((road.maxOfOrNull { abs(it.lat) } ?: 0.0).coerceAtMost(85.0)))
    private val cells = HashMap<Long, ArrayList<LL>>(road.size * 2)

    private fun row(p: LL) = floor(p.lat / dLat).toLong()
    private fun col(p: LL) = floor(p.lon / dLon).toLong()
    private fun key(y: Long, x: Long) = y * 100_000_007L + x

    init { for (p in road) cells.getOrPut(key(row(p), col(p))) { ArrayList(2) }.add(p) }

    /** Is [p] within [NEAR] of one of the road's points? Only the 9 squares round it are looked at. */
    fun near(p: LL): Boolean {
        val y0 = row(p); val x0 = col(p)
        for (y in y0 - 1..y0 + 1) for (x in x0 - 1..x0 + 1) {
            val c = cells[key(y, x)] ?: continue
            for (q in c) if (Geo.dist(p, q) < NEAR) return true
        }
        return false
    }

    /** How much of [pts] runs along the road, 0 to 1 (every tenth point is looked at). */
    fun shareOf(pts: List<LL>): Double {
        var n = 0; var on = 0
        for (i in pts.indices step 10) { n++; if (near(pts[i])) on++ }
        return if (n == 0) 0.0 else on.toDouble() / n
    }

    companion object { const val NEAR = 40.0 }
}
