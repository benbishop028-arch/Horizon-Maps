package com.headunit.launcher

/** Decides whether an offline route leg can use one pack, must cross two packs, or must stop at coverage. */
internal object OfflineRouteCoveragePolicy {
    enum class Leg { SAME_AREA, DIFFERENT_AREAS, DESTINATION_UNCOVERED, START_UNCOVERED }

    fun leg(startArea: String?, endArea: String?): Leg = when {
        startArea == null -> Leg.START_UNCOVERED
        endArea == null -> Leg.DESTINATION_UNCOVERED
        startArea == endArea -> Leg.SAME_AREA
        else -> Leg.DIFFERENT_AREAS
    }

    /** A route ending further than this from the destination (metres) has run out of roads: it isn't an arrival (#731). */
    const val SHORT_M = 400.0

    /** How long to wait before planning the rest again, after [tries] tries that also ended short: 30 seconds, doubling up to 8 minutes. */
    fun retryMs(tries: Int): Long = 30_000L shl tries.coerceIn(0, 4)
}
