package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.floor

/**
 * Finds a live route's traffic for a route planned from the device's own roads. The two draw the same road through different points, so
 * matching them point by point never worked and the trip card went on saying "No live traffic" (GitHub #776). Here it's by closeness.
 */
object SameRoad {
    /** Metres across one square; a point matches within its own square or the ones round it. */
    private const val CELL = 25.0

    /** The traffic level beside each of the first [n] of [pts], from the live route [live] and its [sev]; -1 where that goes another way. Not for the main thread. */
    fun levels(live: List<LL>, sev: IntArray, pts: List<LL>, n: Int): IntArray {
        val out = IntArray(n) { -1 }
        if (live.size < 2 || sev.isEmpty()) return out
        val kx = 111320.0 * cos(Math.toRadians(live[0].lat)).coerceAtLeast(0.05); val ky = 110540.0
        fun key(x: Long, y: Long) = x * 4_000_037L + y
        val cells = HashMap<Long, Int>(live.size * 4)
        for (i in 0 until minOf(sev.size, live.size - 1)) {
            val ax = live[i].lon * kx; val ay = live[i].lat * ky; val dx = live[i + 1].lon * kx - ax; val dy = live[i + 1].lat * ky - ay
            val steps = (Math.hypot(dx, dy) / CELL).toInt() + 1
            for (s in 0..steps) { val t = s.toDouble() / steps; cells[key(floor((ax + dx * t) / CELL).toLong(), floor((ay + dy * t) / CELL).toLong())] = sev[i] }
        }
        for (i in 0 until minOf(n, pts.size)) {
            val x = floor(pts[i].lon * kx / CELL).toLong(); val y = floor(pts[i].lat * ky / CELL).toLong()
            var best = cells[key(x, y)] ?: -1
            if (best < 0) for (a in -1..1) for (b in -1..1) { val v = cells[key(x + a, y + b)]; if (v != null && v > best) best = v }
            out[i] = best
        }
        return out
    }
}
