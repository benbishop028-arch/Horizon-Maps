package com.headunit.launcher

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Which STOP sign, Give Way sign or speed bump ahead gets its distance written beside it on the map: only the next one. Bumps close
 * together count as one, at the first of them, so a road full of bumps shows one distance and then stays quiet (see [BumpWarn]).
 */
class NextSign(stops: List<Pair<Double, LL>>, giveWays: List<Pair<Double, LL>>, bumps: List<Pair<Double, LL>>, runs: List<BumpWarn.Run>) {
    /** [off]: metres along the route. [run]: how many metres the bumps go on for, 0 for one alone and for the signs. */
    class Item(val off: Double, val kind: String, val pos: LL, val run: Double = 0.0)

    val items: List<Item> = (stops.map { Item(it.first, "stop", it.second) } + giveWays.map { Item(it.first, "give", it.second) } +
        runs.mapNotNull { r -> bumps.firstOrNull { it.first == r.from }?.let { Item(r.from, "bump", it.second, if (r.count > 1) r.to - r.from else 0.0) } }).sortedBy { it.off }

    private var cur: Item? = null
    private var left = 0.0
    private var goneTo = Double.NEGATIVE_INFINITY

    /** How far there is still to go to the sign [next] gave: it only counts down, so a position that wobbles doesn't make it flicker. */
    val metres: Double get() = left

    /** The sign to show a distance for, or null. [at]: metres along the route; [speed]: metres a second. */
    fun next(at: Double, speed: Double): Item? {
        // (moved well back along the route: signs passed before are ahead again)
        if (at < goneTo - 40.0) goneTo = Double.NEGATIVE_INFINITY
        val i = items.firstOrNull { it.off > goneTo && it.off - at > GONE }
        // (passed: it doesn't come back if your position slips a metre or two)
        for (x in items) if (x.off - at <= GONE) { if (x.off > goneTo && x.off > at - 40.0) goneTo = x.off } else break
        if (i == null || i.off - at > reach(speed)) { cur = null; return null }
        val d = i.off - at
        left = if (i === cur && d > left && d < left + 15.0) left else d
        cur = i
        return i
    }

    companion object {
        /** This close, the distance goes: it would sit on top of your arrow. */
        const val GONE = 8.0

        /** Whether a sign [ahead] metres on is drawn on the map: from half a mile before it until just past it. */
        fun inSight(ahead: Double): Boolean = ahead >= -30.0 && ahead <= RouteLimitsAhead.TOGETHER

        /** From how far the distance shows: about 7 seconds away. */
        fun reach(speed: Double): Double = (speed * 7.0).coerceIn(100.0, 200.0)

        /** The distance in steps of ten metres or yards; in feet as everywhere else in the app. */
        fun label(m: Double, imperial: Boolean, yards: Boolean): String = when {
            !imperial -> "${max(10, (m / 10).roundToInt() * 10)} m"
            yards -> "${max(10, (m / 0.9144 / 10).roundToInt() * 10)} yd"
            else -> { val ft = m * 3.28084; "${if (ft < 100) max(10, (ft / 10).roundToInt() * 10) else (ft / 50).roundToInt() * 50} ft" }
        }
    }
}
