package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos

/**
 * Which side of the road the destination is on. A route to a house ends on the street in front of it, and the place itself was
 * then taken to be there too: with nothing to either side, it only ever said "You have arrived". The house's own spot is kept here for that.
 */
object ArrivalSide {
    /** The house behind each point on a street, in memory only. */
    private val houses = LinkedHashMap<LL, LL>()
    fun note(street: LL, house: LL) { if (street != house) synchronized(houses) { houses[street] = house; if (houses.size > 200) houses.remove(houses.keys.first()) } }
    fun houseAt(p: LL): LL = synchronized(houses) { houses[p] } ?: p

    /** "left" or "right" of the way from [a] to [b], the last of the route, for a place at [d]; "" when it's too near the road, or almost straight ahead, to tell. */
    fun of(a: LL, b: LL, d: LL): String {
        if (Geo.dist(a, b) < 5.0) return ""
        val kx = cos(Geo.rad(b.lat)) * 111320.0; val ky = 110574.0
        val vx = (b.lon - a.lon) * kx; val vy = (b.lat - a.lat) * ky
        val wx = (d.lon - b.lon) * kx; val wy = (d.lat - b.lat) * ky
        val vl = Math.hypot(vx, vy); val wl = Math.hypot(wx, wy)
        if (wl < 6.0) return ""
        val cross = (vx * wy - vy * wx) / vl
        // sideways by at least 5 m, and not within about 25° of dead ahead or behind
        if (abs(cross) < 5.0 || abs(cross) / wl < 0.42) return ""
        return if (cross > 0) "left" else "right"
    }
}
