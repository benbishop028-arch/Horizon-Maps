package com.headunit.launcher

import kotlin.math.abs

/** Settings › Routes › Eco routes: one economical route next to the quickest ones, first in the choice, never in place of them. */
internal object EcoPolicy {
    /** What TomTom's eco route is: the first or the toll-free route too (only marked), another of the normal ones, or a road of its own. */
    enum class Road { SAME, NORMAL, EXTRA }

    private fun mark(r: Route, road: Road) { r.ecoRoad = road; r.eco = road != Road.SAME; r.ecoSame = road == Road.SAME }

    private fun sameRoad(a: Route, b: Route) = abs(a.len - b.len) <= 0.02 * a.len && RoadGrid(a.pts).shareOf(b.pts) >= 0.95

    /**
     * [eco] added last to [rs]. When it's the same road as one of them there is no extra card: the first or the toll-free one is marked, any
     * other becomes the eco route.
     */
    fun merge(rs: List<Route>, eco: Route): List<Route> {
        val top = rs.firstOrNull() ?: return rs
        val twin = rs.firstOrNull { sameRoad(it, eco) }
        if (twin != null) {
            if (twin === top || twin.noToll) { mark(twin, Road.SAME); return rs }
            mark(twin, Road.NORMAL)
            return rs - twin + twin
        }
        mark(eco, Road.EXTRA)
        return rs + eco
    }

    /**
     * Avoiding clean air zones only keeps the first route out of them: the eco route, which can be put first, may go into no more of them
     * ([zones]: how many a route enters). Otherwise it's left out, or only loses its mark when it's one of the normal routes.
     */
    fun outOfZones(rs: List<Route>, zones: (Route) -> Int): List<Route> {
        val eco = rs.drop(1).firstOrNull { leaf(it) } ?: return rs
        if (zones(eco) <= zones(rs[0])) return rs
        if (eco.ecoRoad == Road.EXTRA) return rs - eco
        eco.eco = false; eco.ecoSame = false; eco.ecoRoad = null
        return rs
    }

    /** The route choice: three at most, your own saved ones first. The slowest makes room, never the quickest, the toll-free or the eco one. */
    fun three(rs: List<Route>): List<Route> {
        if (rs.size <= 3) return rs
        val (mine, net) = rs.partition { it.mine.isNotBlank() }
        val top = net.firstOrNull() ?: return rs
        val quick = net.filter { !it.eco }.minByOrNull { it.time }
        // (the toll-free route can be the eco one, and the quickest too: then another one fills the place)
        if (mine.isNotEmpty()) return mine + (net.firstOrNull { isEco(it) }?.let { (listOfNotNull(quick, it) + net).distinct() } ?: net).take(2)
        return net - (net.drop(1).filter { !it.noToll && !it.eco && it !== quick }.maxByOrNull { it.time } ?: top)
    }

    /** The two other ways shown while driving: the eco route stays one of them, next to the quickest. */
    fun two(rs: List<Route>): List<Route> {
        val eco = rs.firstOrNull { it.eco } ?: return rs.take(2)
        return listOfNotNull(rs.filter { it !== eco }.minByOrNull { it.time }, eco)
    }

    /** A trip planned again: true stays on the eco route, false on another one, null leaves it to the order of the choice. [underway]: while
     *  driving it, [trip] is its kind ([trip]); otherwise [before] is the kind driven before a restart. */
    fun stay(underway: Boolean, trip: Boolean?, ecoOn: Boolean, ecoPlanned: Boolean, before: Boolean?): Boolean? =
        if (!underway) before else if (ecoOn && !ecoPlanned) true else trip

    /**
     * The kind of trip once [r] is taken out of [offered]: true the eco route, false another one instead of it, null neither. It stays what it
     * [was] when there was no eco route to choose (planned offline, or refused), and on a route that is the eco one as well.
     */
    fun trip(r: Route?, offered: List<Route>, was: Boolean?): Boolean? =
        if (isEco(r)) true
        else if (offered.none { leaf(it) }) was
        else if (!leaf(r)) false
        // (marked only because the eco route saves no battery: nothing to stay on)
        else if (r?.ecoRoad == Road.SAME || was == false) was else null

    /** The kind both screens share once one sets off on [own]: one that only joined ([join]) a trip already being driven doesn't change it. */
    fun shared(now: Boolean?, own: Boolean?, join: Boolean, othersDrive: Boolean): Boolean? = if (join && othersDrive) now else own

    /** Whether staying on [r] means staying on the eco route: the eco one, or the toll-free one when TomTom's eco route is that road too. */
    fun isEco(r: Route?): Boolean = r != null && (r.eco || r.noToll && r.ecoSame && r.ecoRoad == Road.SAME)

    /** Whether [r] gets the eco leaf: the eco route, or one that is TomTom's eco route as well. */
    fun leaf(r: Route?): Boolean = r != null && (r.eco || r.ecoSame)

    /** Which of [rs] that is. */
    fun pick(rs: List<Route>, eco: Boolean): Int = rs.indexOfFirst { if (eco) it.eco || it.ecoSame else !isEco(it) }.coerceAtLeast(0)

    /**
     * An electric car: without the eco route when, by our own estimate ([kwh]), it takes no less of the battery (of [battKwh]) than the quickest,
     * which is then the eco one too (one of the normal routes, or one already tapped, only loses its mark). Compared in whole percent, as on the cards. Can be asked
     * again with better figures: it starts from what TomTom said ([Route.ecoRoad]), not from the marks.
     */
    fun worth(rs: List<Route>, kwh: Map<Route, Double>, battKwh: Double): List<Route> {
        val quick = rs.minByOrNull { it.time } ?: return rs
        val eco = rs.firstOrNull { it.ecoRoad != null } ?: return rs
        val own = kwh[eco]; val top = kwh[quick]
        val saves = eco === quick || own == null || top == null || EvText.pct(own, battKwh) < EvText.pct(top, battKwh)
        rs.forEach { it.ecoSame = false }
        if (saves) mark(eco, eco.ecoRoad!!) else eco.eco = false
        if (saves) return rs
        quick.ecoSame = true
        return if (eco.ecoRoad == Road.EXTRA) rs - eco else rs
    }

    /** How many minutes longer than the quickest an electric car's eco route may take for each percent of battery it saves, to go first by itself. */
    private const val MINS_PER_PCT = 2.0

    /**
     * The route choice with the eco route first, so it's the one picked by itself, unless an electric car's saves too little battery for the
     * extra time ([kwh], of [battKwh]): then it's only there to pick. Your own saved routes stay ahead of it.
     */
    fun first(rs: List<Route>, kwh: Map<Route, Double> = emptyMap(), battKwh: Double = 0.0): List<Route> {
        val quick = rs.minByOrNull { it.time } ?: return rs
        fun tooSlow(r: Route): Boolean {
            val saved = EvText.pct(kwh[quick] ?: return false, battKwh) - EvText.pct(kwh[r] ?: return false, battKwh)
            return (r.time - quick.time) / 60.0 > MINS_PER_PCT * saved
        }
        return rs.sortedBy { if (it.mine.isNotBlank()) 0 else if ((it.eco || it.ecoSame) && !tooSlow(it)) 1 else 2 }
    }
}
