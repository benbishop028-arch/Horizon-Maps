package com.headunit.launcher

/** Parked at one of the trip's stops, directions waiting (mronion212 #877): which stop of how many, and where the trip goes next. [fuel]: a fuel station's prices (ZarulOfficial, #928). */
class StopPause(val n: Int, val of: Int, val name: String, val next: String, val fuel: List<Pair<String, String>> = emptyList())

/** When directions pause at a stop and when they carry on, from each GPS position. */
internal class StopWatcher {
    private var stop: LL? = null
    private var still = -1L
    private var from: LL? = null
    private var moving = 0
    /** A fuel station whose prices are known: paused as soon as you're stood at it, to be read while you fill up. */
    var fuel = false
    var paused = false
        private set

    /** The stop at [at] has just been reached: directions pause if you park there. */
    fun reached(at: LL) { clear(); stop = at }
    fun clear() { fuel = false; stop = null; still = -1L; from = null; moving = 0; paused = false }

    /** A new position; [now] in milliseconds. True when [paused] changed. */
    fun step(p: LL, speed: Double, now: Long): Boolean {
        if (paused) {
            val f = from ?: p
            // (driving off, not the GPS wandering or a car shuffled along: two positions in a row at more than a walk, well away from where you parked)
            moving = if (speed > 4.0 && Geo.dist(p, f) > 60.0) moving + 1 else 0
            if (moving < 2) return false
            clear()
            return true
        }
        val s = stop ?: return false
        val d = Geo.dist(p, s)
        // driven on past it: never mind
        if (d > 400.0) { clear(); return false }
        if (speed >= 1.0) { still = -1L; return false }
        if (still < 0L) still = now
        // (at the stop itself; standing further off may only be a queue at the lights, so that takes longer)
        if (now - still < (if (fuel && d < 70.0) 6_000L else if (d < 120.0) 30_000L else 90_000L)) return false
        paused = true; from = p; moving = 0
        return true
    }
}
