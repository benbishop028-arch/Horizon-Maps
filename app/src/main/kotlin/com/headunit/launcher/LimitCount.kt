package com.headunit.launcher

import android.content.Context

/**
 * How often the free maps have no speed limit for the road you're driving on, for the problem report. Counts only, kept on the device:
 * no places, road names or times.
 */
internal object LimitCount {
    private const val FILE = "diag"
    /** Further than this between two looks is a gap in the GPS, not a road driven. */
    private const val JUMP = 500.0

    /** Stretches of road (OpenStreetMap cuts a road up where something about it changes), and the metres driven on them. */
    internal class Tally(var roads: Int = 0, var none: Int = 0, var guess: Int = 0, var metres: Double = 0.0, var noneMetres: Double = 0.0) {
        private var way = 0L
        private var last: LL? = null
        private var bare = false

        /** One look at the road under the car: [way] is its stretch, [posted] when it has a limit, [guessed] when only one for its kind of road. */
        fun note(at: LL, way: Long, posted: Boolean, guessed: Boolean): Boolean {
            if (way == 0L) { last = null; this.way = 0L; return false }
            last?.let { val d = Geo.dist(it, at); if (d < JUMP) { metres += d; if (bare) noneMetres += d } }
            last = at; bare = !posted
            if (way == this.way) return false
            this.way = way; roads++
            if (!posted) { none++; if (guessed) guess++ }
            return true
        }

        fun line(): String = if (roads == 0) "" else String.format(java.util.Locale.UK,
            "%d of %d stretches (%d%%), %.1f of %.1f km (%d%%); %d of them had a usual limit for that kind of road",
            none, roads, Math.round(none * 100.0 / roads), noneMetres / 1000, metres / 1000, if (metres < 1) 0 else Math.round(noneMetres * 100 / metres), guess)
    }

    private var tally: Tally? = null
    private var unsaved = 0

    private fun read(ctx: Context): Tally = tally ?: run {
        val p = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        Tally(p.getInt("lim_roads", 0), p.getInt("lim_none", 0), p.getInt("lim_guess", 0), p.getFloat("lim_m", 0f).toDouble(), p.getFloat("lim_none_m", 0f).toDouble()).also { tally = it }
    }

    private fun save(ctx: Context, t: Tally) {
        unsaved = 0
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt("lim_roads", t.roads).putInt("lim_none", t.none).putInt("lim_guess", t.guess)
            .putFloat("lim_m", t.metres.toFloat()).putFloat("lim_none_m", t.noneMetres.toFloat()).apply()
    }

    /** Called with each look while driving, off the main thread. */
    @Synchronized fun note(ctx: Context, at: LL, r: Overpass.Limit) {
        try {
            val t = read(ctx)
            val posted = r.ms > 0.0 && !r.estimated
            if (t.note(at, r.wayId, posted, r.ms > 0.0 && r.estimated) && ++unsaved >= 10) save(ctx, t)
        } catch (e: Throwable) { }
    }

    @Synchronized fun text(ctx: Context): String = try { val t = read(ctx); save(ctx, t); t.line() } catch (e: Throwable) { "" }
}
