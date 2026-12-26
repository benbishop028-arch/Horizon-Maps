package com.headunit.launcher

import java.time.LocalDate

/** What the 3D trees and houses wear today (Settings › 3D & light › Seasonal decorations). Plain Kotlin, worked out from the date alone. */
object Season {
    const val NONE = 0; const val CHRISTMAS = 1; const val HALLOWEEN = 2; const val EASTER = 3; const val VALENTINE = 4
    /** Only for a preview: the leaves of these two change with the dates of the others too. */
    const val AUTUMN = 5; const val BLOSSOM = 6
    val ALL = intArrayOf(CHRISTMAS, VALENTINE, BLOSSOM, EASTER, AUTUMN, HALLOWEEN)

    /** [dress]: the decorations; [leaves]: [AUTUMN], [BLOSSOM] or none; [snow] on the trees; [sleigh]: Santa may fly over at night. */
    data class Look(val dress: Int = NONE, val leaves: Int = NONE, val snow: Boolean = false, val sleigh: Boolean = false)

    @Volatile var on = true
        set(v) { if (v != field) { field = v; version++ } }
    /** A season being looked at on the map test screen (none: today's), until the app is closed. */
    @Volatile var preview = NONE
        set(v) { if (v != field) { field = v; version++ } }
    /** Goes up when either is changed. */
    @Volatile var version = 0; private set

    fun now(lat: Double): Look = when {
        preview != NONE -> sample(preview)
        !on -> Look()
        else -> look(LocalDate.now(), lat)
    }

    private fun sample(s: Int) = when (s) {
        CHRISTMAS -> Look(CHRISTMAS, snow = true, sleigh = true)
        HALLOWEEN -> Look(HALLOWEEN, AUTUMN)
        EASTER -> Look(EASTER)
        VALENTINE -> Look(VALENTINE)
        else -> Look(leaves = s)
    }

    fun look(d: LocalDate, lat: Double): Look {
        val md = d.monthValue * 100 + d.dayOfMonth; val easter = easter(d.year)
        val dress = when {
            md >= 1201 -> CHRISTMAS
            md in 210..214 -> VALENTINE
            // (the Monday before Good Friday, to Easter Monday)
            !d.isBefore(easter.minusDays(6)) && !d.isAfter(easter.plusDays(1)) -> EASTER
            md in 1016..1101 -> HALLOWEEN
            else -> NONE
        }
        // (the leaves turn with the hemisphere; near the equator they don't)
        val leaves = if (Math.abs(lat) < 23.5) NONE else if (lat > 0) { if (md in 922..1130) AUTUMN else if (md in 320..430) BLOSSOM else NONE }
            else if (md in 322..531) AUTUMN else if (md in 920..1031) BLOSSOM else NONE
        return Look(dress, leaves, snow = dress == CHRISTMAS && lat > 25.0, sleigh = md in 1201..1225)
    }

    /** Easter Sunday (the Western one). */
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100; val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
        val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7; val m = (a + 11 * h + 22 * l) / 451; val n = h + l - 7 * m + 114
        return LocalDate.of(y, n / 31, n % 31 + 1)
    }
}
