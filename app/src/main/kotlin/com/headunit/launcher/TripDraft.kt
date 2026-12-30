package com.headunit.launcher

/**
 * A trip as it's being changed in Your trip: where it starts (null: where you are), the stops in order and where it ends. The route itself
 * stays as it is until Apply route (mronion212, #855).
 */
data class TripDraft(val start: Place?, val stops: List<Place>, val dest: Place) {
    /** Stop [i] goes to place [to] in the list. */
    fun move(i: Int, to: Int): TripDraft {
        if (i !in stops.indices || to !in stops.indices || i == to) return this
        return copy(stops = stops.toMutableList().also { l -> l.add(to, l.removeAt(i)) })
    }
    fun without(i: Int) = copy(stops = stops.filterIndexed { n, _ -> n != i })
    fun with(p: Place) = if (stops.size >= MOST) this else copy(stops = stops + p)
    fun changed(i: Int, p: Place) = if (i in stops.indices) copy(stops = stops.mapIndexed { n, s -> if (n == i) p else s }) else copy(dest = p)
    /** Stop [i] becomes where the trip ends, and the destination takes its place in the list: nothing is lost. */
    fun endAt(i: Int) = if (i !in stops.indices) this else copy(stops = stops.mapIndexed { n, s -> if (n == i) dest else s }, dest = stops[i])
    /** The whole trip the other way round. [here]: where you are, when it starts there. */
    fun reversed(here: Place?): TripDraft { val to = start ?: here ?: return this; return TripDraft(dest, stops.reversed(), to) }
    fun ordered(order: List<Int>) = copy(stops = order.map { stops[it] })
    /** The stops the car has reached meanwhile ([was] on the route before, [now] still on it) come off here too. */
    fun passed(was: List<Place>, now: List<Place>): TripDraft {
        val gone = was.filter { w -> now.none { it.same(w) } }
        return if (gone.isEmpty()) this else copy(stops = stops.filter { s -> gone.none { it.same(s) } })
    }

    companion object {
        const val MOST = 8
        // (planning a route may move a stop to the street it's on)
        private fun Place.same(o: Place) = this === o || name == o.name && Geo.dist(pos, o.pos) < 500.0
    }
}

/** The quickest order for the stops of a trip, from the driving time between every two places. */
internal object StopOrder {
    /** A saving under this (seconds) isn't worth moving anything for. */
    const val WORTH = 60.0

    /**
     * [t]: seconds from each place to each other one: the start first, the stops, the destination last (infinite: no way there). The order to
     * visit the stops in (0 is the first of them now) when one saves [WORTH] or more, or null when they're best as they are. Every order is
     * weighed (a stop set at a time, so eight stops are 1000 steps or so rather than 40 000 orders); the ends stay where they are.
     */
    fun best(t: Array<DoubleArray>): List<Int>? {
        val n = t.size - 2
        if (n < 2 || n > TripDraft.MOST || t.any { it.size != t.size }) return null
        val now = (0..n).sumOf { t[it][it + 1] }
        val all = 1 shl n
        val cost = Array(all) { DoubleArray(n) { Double.POSITIVE_INFINITY } }; val from = Array(all) { IntArray(n) { -1 } }
        for (i in 0 until n) cost[1 shl i][i] = t[0][i + 1]
        for (set in 1 until all) for (i in 0 until n) {
            val c = cost[set][i]
            if (c.isInfinite()) continue
            for (j in 0 until n) if (set and (1 shl j) == 0) {
                val s = set or (1 shl j); val x = c + t[i + 1][j + 1]
                if (x < cost[s][j]) { cost[s][j] = x; from[s][j] = i }
            }
        }
        var last = (0 until n).minByOrNull { cost[all - 1][it] + t[it + 1][n + 1] } ?: return null
        val least = cost[all - 1][last] + t[last + 1][n + 1]
        if (!least.isFinite() || now - least < WORTH) return null
        var set = all - 1
        val out = ArrayList<Int>()
        while (last >= 0) { out += last; val f = from[set][last]; set = set xor (1 shl last); last = f }
        return out.reversed()
    }
}

/**
 * Whether the car is on a drive, for what steps aside while you drive (the search on the car screen, #843). It takes a real stop to end one:
 * standing at traffic lights or in a queue doesn't count.
 */
internal class OnTheMove {
    private var still = 0L
    var driving = false
        private set

    /** With each position: [speed] in metres a second, [now] in milliseconds. */
    fun tick(speed: Double, now: Long): Boolean {
        if (speed > GOING) { driving = true; still = 0L }
        else if (speed > 1.0) still = 0L
        else if (driving) { if (still == 0L) still = now else if (now - still >= PARKED) { driving = false; still = 0L } }
        return driving
    }
    fun arrived() { driving = false; still = 0L }

    companion object { const val GOING = 5.0; const val PARKED = 5 * 60_000L }
}
