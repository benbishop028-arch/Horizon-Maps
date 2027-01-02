package com.headunit.launcher

import kotlin.math.abs

/**
 * Average speed checks while you drive with no route (#946): worked out from where each one starts and ends. With a route they're placed along it
 * instead (see RouteExtras.placeAvg). Straight lines stand in for the road, so it only counts a check when you're heading the way it runs.
 */
internal class CruiseAvg {
    sealed class Event {
        class Ahead(val lengthM: Double) : Event()
        class Entered(val lengthM: Double) : Event()
        object Over : Event()
        object Ended : Event()
    }

    private var zone: AvgDef? = null
    private var end = LL(0.0, 0.0)
    private var last = LL(0.0, 0.0)
    private var since = 0L
    private var driven = 0.0
    private var nearest = 0.0
    private var span = 0.0
    private var told = false
    private val warned = HashSet<Long>()
    val inside: Boolean get() = zone != null

    fun reset() { zone = null; warned.clear() }

    /** One position. [at]: when it was measured (ms); [warnAt]: how far ahead to warn (m); [limit]: the road's own limit (m/s), for a check with none. */
    fun tick(zones: List<AvgDef>, p: LL, heading: Double, speed: Double, at: Long, warnAt: Double, limit: Double?): Event? {
        val z = zone
        if (z != null) {
            driven += Geo.dist(last, p); last = p
            val left = Geo.dist(p, end)
            nearest = minOf(nearest, left)
            // (past the end, or off on another road)
            if (left < 60.0 || left > nearest + 500.0 || driven > span * 2.0 + 1000.0) { zone = null; return if (left < 60.0) Event.Ended else null }
            val lim = z.limit ?: limit ?: return null
            val secs = (at - since) / 1000.0
            val avg = if (secs > 0) driven / secs else 0.0
            if (secs > 15.0 && avg > lim + 0.45) { if (!told) { told = true; return Event.Over } } else if (avg < lim - 0.5) told = false
            return null
        }
        if (speed < 4.0) return null
        for (d in zones) {
            val s = d.starts.minByOrNull { Geo.dist(it, p) } ?: continue
            val away = Geo.dist(s, p)
            if (away > maxOf(warnAt, 60.0)) continue
            val e = farEnd(d, s) ?: continue
            if (turn(Geo.bearing(s, e), heading) > 75.0) continue
            val long = Geo.dist(s, e)
            if (away < 60.0) {
                zone = d; end = e; last = p; since = at; driven = 0.0; nearest = Geo.dist(p, e); span = long; told = false
                val first = warned.add(d.id)
                return if (first) Event.Entered(long) else null
            }
            // (ahead on the road you're on, not on one beside it)
            val t = Math.toRadians(turn(Geo.bearing(p, s), heading))
            if (t < 1.2 && away * Math.sin(t) < 40.0 && warned.add(d.id)) return Event.Ahead(long)
        }
        return null
    }

    /** A camera at [c] that starts one of [zones] the way you're going: that's announced as the check, not as a camera too. */
    fun starts(zones: List<AvgDef>, c: LL, heading: Double): Boolean = zones.any { d -> d.starts.any { s -> Geo.dist(s, c) < 80.0 && farEnd(d, s)?.let { turn(Geo.bearing(s, it), heading) <= 75.0 } == true } }

    private fun farEnd(d: AvgDef, s: LL): LL? = d.ends.maxByOrNull { Geo.dist(s, it) }?.takeIf { Geo.dist(s, it) in 400.0..60_000.0 }
    private fun turn(a: Double, b: Double) = abs(((a - b) % 360.0 + 540.0) % 360.0 - 180.0)
}
