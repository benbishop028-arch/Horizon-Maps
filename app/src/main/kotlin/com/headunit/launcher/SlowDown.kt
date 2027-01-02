package com.headunit.launcher

/**
 * When "Slow down" is said for being further over the limit than the beep is for (Settings › Speed limits › Over the limit). Once as you go past,
 * and again only after you've been back down to the limit or the limit has changed, like the beep. All speeds in metres a second.
 */
internal class SlowDown {
    private var ready = true
    private var lim: Double? = null

    /** True when it's to be said now: at [v] with the limit [limit], [tol] over it for the beep and [more] on top of that. */
    fun due(v: Double, limit: Double?, tol: Double, more: Double): Boolean {
        if (limit == null || v <= limit || limit != lim) { ready = true; lim = limit }
        if (limit == null || more <= 0.0 || !ready || v <= limit + tol + more) return false
        ready = false
        return true
    }
}
