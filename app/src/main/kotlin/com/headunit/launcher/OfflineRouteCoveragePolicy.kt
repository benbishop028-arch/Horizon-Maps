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

    /**
     * The best answer from several downloaded areas whose boxes all hold the trip ([areas], the smallest first). A box is bigger than the
     * area in it: a town just over a border is inside the neighbour's box too, whose roads stop short of it (#731, #792). [plan] gives a
     * route in one area, [reaches] says whether it goes all the way, and [join] makes one from the first area into another. The first
     * answer, short as it is, when nothing does better. Only a route that falls short costs a second try.
     */
    fun <R : Any> best(areas: List<String>, plan: (String) -> R, reaches: (R) -> Boolean, join: ((String, String) -> R?)?): R {
        var first: R? = null; var firstIn = ""; var why: Exception? = null
        val few = areas.take(3)
        for (a in few) {
            val r = try { plan(a) } catch (e: Exception) { if (why == null) why = e; continue }
            if (reaches(r)) return r
            if (first == null) { first = r; firstIn = a }
        }
        val got = first ?: throw why ?: IllegalStateException("no area")
        if (join != null) for (b in few) if (b != firstIn) {
            val r = try { join(firstIn, b) } catch (e: Exception) { null }
            if (r != null && reaches(r)) return r
        }
        return got
    }

    /** How long to wait before planning the rest again, after [tries] tries that also ended short: 30 seconds, doubling up to 8 minutes. */
    fun retryMs(tries: Int): Long = 30_000L shl tries.coerceIn(0, 4)
}
