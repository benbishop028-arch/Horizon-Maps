package com.headunit.launcher

/**
 * When to warn about speed bumps. Bumps close together count as one run, warned about once, before its first bump: a road with
 * twenty of them gives one warning, not twenty. [offs]: every bump on the route, metres along it, in order.
 */
object BumpWarn {
    /** Bumps no further apart than this are the same run. */
    const val GAP = 250.0

    /** A run of bumps: metres along the route of the first and the last, and how many (the same bump mapped twice counts once). */
    class Run(val from: Double, val to: Double, val count: Int)

    fun runs(offs: List<Double>): List<Run> {
        val out = ArrayList<Run>()
        var from = 0.0; var last = 0.0; var n = 0
        for (o in offs.sorted()) {
            if (n > 0 && o - last > GAP) { out += Run(from, last, n); n = 0 }
            if (n == 0) { from = o; n = 1 } else if (o - last > 12.0) n++
            last = o
        }
        if (n > 0) out += Run(from, last, n)
        return out
    }

    /** Countries whose warning signs are yellow diamonds, not red triangles. */
    private val DIAMONDS = setOf("US", "PR", "GU", "VI", "AS", "MP", "CA", "MX", "GT", "BZ", "HN", "SV", "NI", "CR", "PA", "CO", "VE", "EC", "PE", "BO", "BR", "PY", "UY", "AR", "CL",
        "DO", "IE", "AU", "NZ", "JP", "TH", "MY", "ID", "PG", "LK")
    fun diamond(country: String): Boolean = country.uppercase() in DIAMONDS

    /** How far before the first bump the warning comes, at [speed] metres a second: about 6 seconds, enough to read it and slow down. */
    fun lead(speed: Double): Double = (speed * 6.0).coerceIn(60.0, 150.0)

    /**
     * The run to warn about now, or null. [at]: metres along the route. Too late to be any use (under about 2 seconds away) is no
     * warning at all, and so is a run you are already in the middle of.
     */
    fun due(runs: List<Run>, at: Double, speed: Double): Run? =
        runs.firstOrNull { it.from > at }?.takeIf { val d = it.from - at; d <= lead(speed) && d >= maxOf(15.0, speed * 2.0) }
}
