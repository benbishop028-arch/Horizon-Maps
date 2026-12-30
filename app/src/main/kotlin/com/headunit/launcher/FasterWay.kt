package com.headunit.launcher

import kotlin.math.max

/** The sums for a faster way round the traffic ahead, on routes planned on the device (their own times know nothing of traffic). */
internal object FasterWay {
    /** Worth saying: at least three minutes, and a twentieth of what is left of the trip. */
    fun worth(savedSecs: Double, leftSecs: Double): Boolean = savedSecs >= 180.0 && savedSecs >= leftSecs * 0.05

    /** The least that has to be lost to traffic ahead before another way is looked for: with less, none could save three minutes. */
    const val LOOK_FROM = 170.0

    /**
     * The seconds a stretch takes now. [plain]: with no traffic; [known]: how much of it the live traffic knows about (0 to 1), and [late] what that
     * adds; [usual]: how much longer such roads take at this hour, for the rest; [doubt]: a little more for not knowing, so that a road with no
     * traffic news never wins just for that.
     */
    fun secs(plain: Double, known: Double, late: Double, usual: Double, doubt: Double): Double {
        val not = 1.0 - known.coerceIn(0.0, 1.0)
        return plain * (1.0 + not * (max(1.0, usual) - 1.0 + doubt)) + late
    }

    /** [r] from [p] metres along it to its end, now. */
    fun left(r: Route, p: Double, atMs: Long, doubt: Double): Double {
        val rest = r.len - p; if (r.len <= 0 || rest <= 0) return 0.0
        val k = r.clock
        val whole = if (r.baseTime > 0) r.baseTime else r.freeFlow
        val plain = if (k != null) max(0.0, (k.at(r.len) - k.at(p)) / k.scale) else whole * rest / r.len
        val l = r.live
        return secs(plain, (l?.known(p) ?: 0.0) / rest, l?.late(p) ?: 0.0, JourneyTimes.usualOver(r.len / max(1.0, whole), atMs, plain), doubt)
    }

    /**
     * Where to keep off to find a way round the worst queue ahead, in metres along the route: its beginning, middle and end. Pieces less than 1.5 km
     * apart are one queue. [from], [to]: none nearer than that (there would be no turning off, or no getting there). Empty when none costs two minutes.
     */
    fun spots(delays: Array<DelaySeg>, from: Double, to: Double): List<Double> {
        var best: DelaySeg? = null; var cur: DelaySeg? = null
        for (d in delays.sortedBy { it.off }) {
            if (d.end <= from || d.off >= to || d.secs <= 0) continue
            val c = cur
            cur = if (c != null && d.off - c.end < 1500.0) DelaySeg(c.off, max(c.end, d.end), c.secs + d.secs) else DelaySeg(d.off, d.end, d.secs)
            if (cur.secs > (best?.secs ?: 0.0)) best = cur
        }
        val b = best?.takeIf { it.secs >= 120.0 } ?: return emptyList()
        val a = max(b.off, from); val z = minOf(b.end, to)
        return if (z - a < 600.0) listOf((a + z) / 2) else listOf(a + 150.0, (a + z) / 2, z - 150.0)
    }

    /** A small square round [p], 25 m each way: only the road it is on. */
    fun box(p: LL): List<LL> {
        val y = 25.0 / 111_195.0; val x = y / kotlin.math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.05)
        return listOf(LL(p.lat - y, p.lon - x), LL(p.lat - y, p.lon + x), LL(p.lat + y, p.lon + x), LL(p.lat + y, p.lon - x), LL(p.lat - y, p.lon - x))
    }
}
