package com.headunit.launcher

import android.content.Context

/**
 * Which carriageway a speed camera belongs to, from the roads in the map's own tiles: on a motorway or dual carriageway one that stands by
 * the other side is no business of yours, whichever way it is mapped as pointing. Each camera is looked up once, as you come up to it.
 */
internal object CamRoads {
    /** A road by a camera: how far off (metres), which way it runs there (degrees), and whether that is the only way it can be driven. */
    class Near(val metres: Double, val runs: Double, val oneway: Boolean)
    enum class Side { YOURS, OTHERS, UNKNOWN }

    const val REACH = 40.0
    // (nearer to one than the other by at least this much, or it can't be told: one standing between the two carriageways)
    private const val CLEAR = 3.0
    private val DRIVEN = setOf("motorway", "trunk", "primary", "secondary", "tertiary", "minor")

    fun near(c: LL, lines: List<TileRoads.Line>): List<Near> {
        val ky = 111_320.0; val kx = ky * Math.cos(Math.toRadians(c.lat)); val out = ArrayList<Near>()
        for (l in lines) {
            if (l.cls !in DRIVEN) continue
            var best = REACH; var runs = -1.0; var i = 0; val p = l.pts
            while (i + 3 < p.size) {
                val ax = (p[i] - c.lon) * kx; val ay = (p[i + 1] - c.lat) * ky; val dx = (p[i + 2] - c.lon) * kx - ax; val dy = (p[i + 3] - c.lat) * ky - ay
                i += 2
                val q = dx * dx + dy * dy; if (q < 0.01) continue
                val f = (-(ax * dx + ay * dy) / q).coerceIn(0.0, 1.0); val d = Math.hypot(ax + dx * f, ay + dy * f)
                if (d < best) { best = d; runs = Math.toDegrees(Math.atan2(dx, dy)) + if (l.oneway < 0) 180.0 else 0.0 }
            }
            if (runs != -1.0) out += Near(best, runs, l.oneway != 0)
        }
        return out
    }

    /** Whose it is, for someone driving at [heading]. Unknown on an ordinary two-way road, and when it stands between two carriageways. */
    fun side(roads: List<Near>, heading: Double): Side {
        var yours = Double.MAX_VALUE; var oneway = false; var others = Double.MAX_VALUE
        for (r in roads) {
            val w = SpeedCams.way(r.runs, heading)
            if (w == 0) continue
            if (w > 0 || !r.oneway) { if (r.metres < yours) { yours = r.metres; oneway = r.oneway } } else if (r.metres < others) others = r.metres
        }
        return if (others + CLEAR < yours) Side.OTHERS else if (oneway && yours + CLEAR < others) Side.YOURS else Side.UNKNOWN
    }

    private val known = java.util.concurrent.ConcurrentHashMap<Long, List<Near>>()
    private val asked = java.util.concurrent.ConcurrentHashMap<Long, Long>()
    private val exec by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "cam-roads").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }

    fun knows(c: LL): Boolean = known.containsKey(Overpass.camKey(c))

    /** The roads by [c], or null while they aren't known: then they are looked up in the background, again after half a minute if that failed. */
    fun by(ctx: Context, c: LL): List<Near>? {
        val k = Overpass.camKey(c); known[k]?.let { return it }
        val now = android.os.SystemClock.elapsedRealtime(); val at = asked[k]
        if (at != null && now - at < 30_000L) return null
        if (known.size > 400) { known.clear(); asked.clear() }
        asked[k] = now
        exec.execute {
            try { StreetEnds.parts(ctx, c, REACH)?.let { l -> known[k] = near(c, l.flatMap { it.lines }) } } catch (e: Throwable) { }
        }
        return null
    }
}
