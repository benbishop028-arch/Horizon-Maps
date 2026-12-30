package com.headunit.launcher

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** What the card for a tapped roadworks or closure sign says: [until] and [long] (metres) are blank and 0 when not known. */
class SignInfo(val pos: LL, val closed: Boolean, val until: String, val long: Double)

/** The words for when roadworks or a closure end. */
internal object SignWords {
    private const val DAY = 86_400_000L

    /**
     * When it ends ([to], in seconds) as words, or "" when that isn't known or can't be right. A time for the next few days, and only the date after
     * that. [monthDay]: how a day and a month are written ("d MMM"), and [year] with the year.
     */
    fun until(to: Long, now: Long, hm: String, locale: Locale, monthDay: String, year: String, zone: TimeZone = TimeZone.getDefault()): String {
        val at = to * 1000
        // (some have a date many years off, put in when nobody knows)
        if (to <= 0 || at <= now || at - now > 3 * 365 * DAY) return ""
        fun say(p: String, ms: Long = at) = SimpleDateFormat(p, locale).also { it.timeZone = zone }.format(Date(ms))
        return when (val d = days(now, at, zone)) {
            0 -> L.t("Until {0} today", say(hm)); 1 -> L.t("Until {0} tomorrow", say(hm))
            in 2..6 -> L.t("Until {0}", say("EEEE") + ", " + say(hm))
            // (one that ends as the day starts has the day before as its last)
            else -> L.t("Until {0}", say(if (d > 300) year else monthDay, at - 60_000L))
        }
    }

    /** How many midnights there are between the two. */
    private fun days(a: Long, b: Long, zone: TimeZone): Int {
        fun noon(ms: Long) = Calendar.getInstance(zone).run { timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); timeInMillis }
        return Math.round((noon(b) - noon(a)) / DAY.toDouble()).toInt()
    }

    /** About how long the stretch is: from one end to the other, however many pieces it is in and whichever way they run. */
    fun span(pts: List<LL>): Double {
        val a = pts.firstOrNull() ?: return 0.0
        val b = pts.maxBy { Geo.dist(a, it) }
        return pts.maxOf { Geo.dist(b, it) }
    }
}
