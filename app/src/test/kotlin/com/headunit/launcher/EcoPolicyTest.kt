package com.headunit.launcher

import com.headunit.launcher.ui.routeChoiceLabel
import com.headunit.launcher.ui.routesToShow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Settings › Routes › Eco routes: one eco route next to the real fastest ones. */
class EcoPolicyTest {
    private val was = L.lang
    @After fun back() { L.set(was) }
    @Before fun en() { L.set("en") }

    // a road straight north from [lon], so two of them with different [lon] share nothing
    private fun road(lon: Double, mins: Int, km: Double = 10.0): Route {
        val pts = (0..200).map { LL(47.0 + it * km / 111.2 / 200, lon) }
        return Route(pts, DoubleArray(pts.size) { it * km * 5 }, emptyList(), km * 1000, mins * 60.0, 0.0)
    }

    @Test fun ecoComesLastNextToTheFastest() {
        val a = road(14.0, 20); val b = road(14.1, 22); val eco = road(14.2, 25, 9.0)
        val rs = EcoPolicy.merge(listOf(a, b), eco)
        assertEquals(listOf(a, b, eco), rs)
        assertTrue(eco.eco); assertFalse(a.eco || a.ecoSame || b.eco)
        assertEquals("Eco", routeChoiceLabel(rs, 2))
        // (an electric car: how much less than the fastest it takes)
        assertEquals("Eco · 9% less battery", routeChoiceLabel(rs, 2, mapOf(a to 34, eco to 25)::get))
        // (our own estimate says it saves nothing: still the eco route, with no saving claimed)
        assertEquals("Eco", routeChoiceLabel(rs, 2, mapOf(a to 34, eco to 34)::get))
        assertEquals("Eco", routeChoiceLabel(rs, 2, mapOf(a to 34, eco to 35)::get))
    }

    @Test fun theSlowestMakesRoomNeverTheQuickestOrTheTollFree() {
        val a = road(14.0, 20); val b = road(14.1, 24); val quick = road(14.2, 19); val eco = road(14.3, 25)
        // (all of them are kept until the choice is made: while driving, the slowest may be the road you're on)
        assertEquals(listOf(a, b, quick, eco), EcoPolicy.merge(listOf(a, b, quick), eco))
        assertEquals(listOf(a, quick, eco), EcoPolicy.three(listOf(a, b, quick, eco)))
        val free = road(14.4, 40).also { it.noToll = true }
        assertEquals(listOf(a, free, eco), EcoPolicy.three(listOf(a, free, b, eco)))
        // (a simpler one first: the quickest still stays)
        assertEquals(listOf(quick, free, eco), EcoPolicy.three(listOf(a, quick, free, eco)))
        val mine = road(14.5, 23).also { it.mine = "x" }
        assertEquals(listOf(mine, a, eco), EcoPolicy.three(listOf(mine, a, b, eco)))
        assertEquals(listOf(mine, a, b), EcoPolicy.three(listOf(mine, a, b, quick)))
        // (your own route, a simpler one, the quickest and eco: the quickest stays)
        assertEquals(listOf(mine, quick, eco), EcoPolicy.three(listOf(mine, a, quick, eco)))
        // (the toll-free route is TomTom's eco one too: it stays, and when it's also the quickest another one fills the place)
        val both = road(14.6, 40).also { it.noToll = true }
        EcoPolicy.merge(listOf(quick, both), road(14.6, 40))
        assertEquals(listOf(mine, quick, both), EcoPolicy.three(listOf(mine, a, quick, both)))
        val best = road(14.7, 10).also { it.noToll = true }
        EcoPolicy.merge(listOf(a, best), road(14.7, 10))
        assertEquals(listOf(mine, best, a), EcoPolicy.three(listOf(mine, a, b, best)))
        // while driving: two others, eco one of them
        assertEquals(listOf(quick, eco), EcoPolicy.two(listOf(b, quick, eco)))
        assertEquals(listOf(a, b), EcoPolicy.two(listOf(a, b, quick)))
    }

    @Test fun anEcoRouteThatSavesNothingCostsNoOtherRoute() {
        val a = road(14.0, 20); val b = road(14.1, 22); val c = road(14.2, 24)
        val eco = road(14.3, 25)
        val use = mapOf(a to 20.0, b to 21.0, c to 22.0, eco to 20.0)
        assertEquals(listOf(a, b, c), EcoPolicy.three(EcoPolicy.worth(EcoPolicy.merge(listOf(a, b, c), eco), use, 100.0)))
        // the same road as one of the normal ones: that one stays, without the mark
        val rs = EcoPolicy.worth(EcoPolicy.merge(listOf(a, b, c), road(14.1, 22)), use, 100.0)
        assertEquals(setOf(a, b, c), rs.toSet())
        assertFalse(b.eco); assertTrue(a.ecoSame)
        // the hills come in late and say it does save: it's the eco route again
        assertEquals(rs, EcoPolicy.worth(rs, use + (b to 15.0), 100.0))
        assertTrue(b.eco); assertFalse(a.ecoSame)
    }

    @Test fun lateFiguresBringTheEcoRouteBack() {
        val a = road(14.0, 20); val b = road(14.1, 22); val eco = road(14.3, 25)
        val all = EcoPolicy.merge(listOf(a, b), eco)
        assertEquals(listOf(a, b), EcoPolicy.worth(all, mapOf(a to 20.0, eco to 20.0), 100.0)); assertTrue(a.ecoSame)
        assertFalse(eco.eco)   // (one already tapped stays on the choice, no longer called eco)
        assertEquals(all, EcoPolicy.worth(all, mapOf(a to 20.0, eco to 15.0), 100.0))
        assertTrue(eco.eco); assertFalse(a.ecoSame)
    }

    @Test fun aTollFreeRouteThatSavesNothingIsNotCalledEco() {
        val a = road(14.0, 20); val free = road(14.1, 30).also { it.noToll = true }
        val rs = EcoPolicy.merge(listOf(a, free), road(14.1, 30))
        assertTrue(free.ecoSame)
        assertEquals(rs, EcoPolicy.worth(rs, mapOf(a to 20.0, free to 21.0), 100.0))
        assertFalse(free.ecoSame); assertTrue(a.ecoSame)
        assertEquals("No tolls", routeChoiceLabel(rs, 1))
        EcoPolicy.worth(rs, mapOf(a to 20.0, free to 15.0), 100.0)
        assertTrue(free.ecoSame); assertFalse(a.ecoSame)
    }

    @Test fun aTripPlannedAgainStaysOnItsKindOfRoute() {
        fun driving(trip: Boolean?, ecoOn: Boolean, planned: Boolean) = EcoPolicy.stay(true, trip, ecoOn, planned, null)
        assertEquals(true, driving(true, ecoOn = true, planned = true))
        assertEquals(false, driving(false, ecoOn = true, planned = true))
        assertEquals(null, driving(null, ecoOn = true, planned = true))
        assertEquals(true, driving(null, ecoOn = true, planned = false))   // Eco only just switched on
        assertEquals(null, driving(null, ecoOn = false, planned = false))
        // after a restart, and a new trip
        for (before in listOf(true, false, null)) assertEquals(before, EcoPolicy.stay(false, null, true, false, before))
        val a = road(14.0, 20); val eco = road(14.1, 25).also { it.eco = true }
        assertEquals(0, EcoPolicy.pick(listOf(eco, a), true)); assertEquals(1, EcoPolicy.pick(listOf(eco, a), false))
        // the toll-free route that is the eco one too counts as eco; the fastest marked with it doesn't
        val free = road(14.2, 30).also { it.noToll = true }
        val rs = EcoPolicy.merge(listOf(a, free), road(14.2, 30))
        assertTrue(EcoPolicy.isEco(free)); assertEquals(1, EcoPolicy.pick(listOf(free, a), false))
        EcoPolicy.worth(rs, mapOf(a to 20.0, free to 21.0), 100.0)
        assertTrue(a.ecoSame); assertFalse(EcoPolicy.isEco(a) || EcoPolicy.isEco(free))
    }

    @Test fun theKindOfTripLastsTheWholeTrip() {
        val a = road(14.0, 20); val eco = road(14.1, 25).also { it.eco = true }
        for (was in listOf(true, false, null)) {
            assertEquals(true, EcoPolicy.trip(eco, listOf(eco, a), was))
            assertEquals(false, EcoPolicy.trip(a, listOf(eco, a), was))
            // planned offline: no eco route to choose, so nothing was turned down
            assertEquals(was, EcoPolicy.trip(a, listOf(a), was))
        }
        // "Fastest · Eco" isn't turning eco down either
        val both = EcoPolicy.merge(listOf(road(14.0, 20), road(14.1, 22)), road(14.0, 20))
        for (was in listOf(true, false, null)) assertEquals(was, EcoPolicy.trip(both[0], both, was))
        // only marked as the eco route saves no battery: nothing to stay on
        val quick = road(14.0, 20).also { it.ecoSame = true }
        assertEquals(null, EcoPolicy.trip(quick, listOf(quick, a), true))
    }

    @Test fun aScreenThatJoinsLateDoesntChangeTheSharedKind() {
        assertEquals(false, EcoPolicy.shared(now = false, own = true, join = true, othersDrive = true))
        assertEquals(true, EcoPolicy.shared(now = false, own = true, join = false, othersDrive = true))   // started by the driver
        assertEquals(true, EcoPolicy.shared(now = false, own = true, join = true, othersDrive = false))
    }

    @Test fun anEcoRouteJustLikeTheFastestSaysBoth() {
        // (the same minutes, distance and way, so only the first card is shown)
        val eco = road(14.1, 20).let { Route(it.pts, it.cum, emptyList(), it.len, it.time + 10, 0.0) }.also { it.eco = true }
        val rs = listOf(eco, road(14.0, 20), road(14.2, 30))
        assertEquals(listOf(0, 2), routesToShow(rs))
        assertEquals("Fastest · Eco", routeChoiceLabel(rs, 0))
    }

    @Test fun theSameRoadIsNoSecondCard() {
        val a = road(14.0, 20, 9.0); val b = road(14.1, 22)
        val rs = EcoPolicy.merge(listOf(a, b), road(14.0, 20, 9.0))
        assertEquals(listOf(a, b), rs)
        assertTrue(a.ecoSame); assertFalse(a.eco)
        assertEquals("Fastest · Eco", routeChoiceLabel(rs, 0))
        // the same as another choice: that one becomes the eco route
        val c = road(14.2, 21); val d = road(14.3, 23)
        assertEquals(listOf(a, d, c), EcoPolicy.merge(listOf(a, c, d), road(14.2, 21)))
        assertTrue(c.eco)
    }

    @Test fun ecoIsFirstInTheChoiceAfterYourOwnRoutes() {
        val a = road(14.0, 20); val b = road(14.1, 22); val eco = road(14.2, 25).also { it.eco = true }
        assertEquals(listOf(eco, a, b), EcoPolicy.first(listOf(a, b, eco)))
        assertEquals("Eco", routeChoiceLabel(listOf(eco, a, b), 0))
        assertEquals("Fastest", routeChoiceLabel(listOf(eco, a, b), 1).substringBefore(" ·"))
        val mine = road(14.3, 23).also { it.mine = "x" }
        assertEquals(listOf(mine, eco, a), EcoPolicy.first(listOf(mine, a, eco)))
        // (without eco routes nothing moves)
        assertEquals(listOf(b, a), EcoPolicy.first(listOf(b, a)))
    }

    @Test fun aSlowerEcoRouteThatSavesNothingIsLeftOut() {
        fun trip(ecoKwh: Double?, quickKwh: Double): Pair<List<Route>, Map<Route, Double>> {
            val quick = road(14.0, 74); val other = road(14.1, 89); val eco = road(14.2, 91).also { it.eco = true; it.ecoRoad = EcoPolicy.Road.EXTRA }
            return listOf(quick, other, eco) to listOfNotNull(quick to quickKwh, other to 23.5, ecoKwh?.let { eco to it }).toMap()
        }
        val (saves, a) = trip(15.3, 17.1)
        assertEquals(saves, EcoPolicy.worth(saves, a, 81.0)); assertFalse(saves[0].ecoSame)
        // (23% against 21%, and the same whole percent)
        for (kwh in listOf(18.6, 17.0)) {
            val (no, b) = trip(kwh, 17.1)
            assertEquals(no.take(2), EcoPolicy.worth(no, b, 81.0)); assertTrue(no[0].ecoSame)
        }
        val (unknown, c) = trip(null, 17.1)
        assertEquals(unknown, EcoPolicy.worth(unknown, c, 81.0))
    }

    @Test fun ecoGoesFirstOnlyWhenTheBatterySavedIsWorthTheTime() {
        fun order(mins: Int, pct: Double): List<Boolean> {
            val a = road(14.0, 74); val b = road(14.1, 80); val eco = road(14.2, 74 + mins).also { it.eco = true }
            return EcoPolicy.first(listOf(a, b, eco), mapOf(a to 21.0, b to 27.0, eco to 21.0 - pct), 100.0).map { it.eco }
        }
        val first = listOf(true, false, false); val last = listOf(false, false, true)
        assertEquals(last, order(20, 3.0))
        assertEquals(last, order(7, 3.0))
        assertEquals(first, order(6, 3.0))
        assertEquals(first, order(20, 10.0))
    }

    @Test fun ecoGoesIntoNoMoreCleanAirZonesThanTheFirst() {
        val a = road(14.0, 20); val eco = road(14.2, 25, 9.0)
        val rs = EcoPolicy.merge(listOf(a), eco)
        assertEquals(rs, EcoPolicy.outOfZones(rs) { 1 })
        assertEquals(listOf(a), EcoPolicy.outOfZones(rs) { if (it === eco) 1 else 0 })
        // (the toll-free route is TomTom's eco one too: it stays in the choice, but isn't the eco route and doesn't go first)
        val free = road(14.4, 40).also { it.noToll = true }
        val both = EcoPolicy.merge(listOf(a, free), road(14.4, 40))
        assertTrue(EcoPolicy.leaf(free))
        assertEquals(both, EcoPolicy.outOfZones(both) { if (it === free) 1 else 0 })
        assertFalse(EcoPolicy.leaf(free))
        assertEquals(listOf(a, free), EcoPolicy.first(both))
    }

    @Test fun yourPaceKeepsTheMarks() {
        val r = road(14.0, 20).also { it.eco = true; it.ecoSame = true; it.ecoRoad = EcoPolicy.Road.EXTRA }.withTime(1300.0)
        assertTrue(r.eco && r.ecoSame && r.ecoRoad == EcoPolicy.Road.EXTRA)
    }
}
