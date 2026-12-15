package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelsTest {
    private val lat0 = 12.97
    private val lon0 = 77.59
    private fun at(northM: Double, eastM: Double) = LL(lat0 + northM / 110574.0, lon0 + eastM / (111320.0 * Math.cos(Math.toRadians(lat0))))

    /** Straight north for 2 km, with [steps] (maneuver at metres along). */
    private fun route(vararg steps: Pair<Double, String>): Route {
        val pts = (0..200).map { at(it * 10.0, 0.0) }
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val st = listOf(Step(0.0, "DEPART", "", "")) + steps.map { (o, m) -> Step(o, m, "", "") } + Step(cum.last(), "ARRIVE", "", "")
        return Route(pts, cum, st, cum.last(), 0.0, 0.0)
    }

    /** A road running north from [from] to [to] m, [east] m to the side (negative: west), at [level]. */
    private fun road(from: Double, to: Double, east: Double, level: Int): Levels.Road {
        val g = ArrayList<LL>(); var m = from
        while (m <= to) { g += at(m, east); m += 20.0 }
        return Levels.Road(g, level)
    }

    @Test fun aFlyoverRisingBesideYourRoadSaysStayBelowOnTheOtherSide() {
        val r = route()
        val roads = listOf(road(0.0, 2000.0, 0.0, 0), road(600.0, 1400.0, 14.0, 1))
        val s = Levels.find(r, roads, 0.0, 1000.0)
        assertNotNull(s)
        assertEquals(Levels.Kind.STAY_BELOW, s!!.kind)
        // (the flyover is on the right, so you keep left)
        assertTrue(s.left)
        assertTrue(s.off in 450.0..620.0)
        assertFalse(s.deckMine)
        assertTrue(s.deck.isNotEmpty())
    }

    @Test fun yourRoadClimbingWithAGroundRoadCarryingOnSaysClimbOnTheRouteServicesSide() {
        val r = route(560.0 to "KEEP_RIGHT")
        val roads = listOf(road(0.0, 600.0, 0.0, 0), road(600.0, 1400.0, 0.0, 1), road(560.0, 1400.0, -15.0, 0))
        val s = Levels.find(r, roads, 0.0, 1000.0)
        assertNotNull(s)
        assertEquals(Levels.Kind.CLIMB, s!!.kind)
        assertFalse(s.left)
        assertEquals(560.0, s.off, 1.0)
        assertTrue(s.deckMine)
    }

    @Test fun comingDownOffTheElevatedRoadWhileItCarriesOnSaysComeDown() {
        val r = route(760.0 to "KEEP_LEFT")
        val roads = listOf(road(0.0, 800.0, 0.0, 1), road(800.0, 2000.0, 0.0, 0), road(760.0, 1600.0, 16.0, 1))
        val s = Levels.find(r, roads, 300.0, 1100.0)
        assertNotNull(s)
        assertEquals(Levels.Kind.COME_DOWN, s!!.kind)
        assertTrue(s.left)
    }

    @Test fun aBridgeWithNoOtherRoadIsNoChoice() {
        // a bridge over a river: your road goes up and comes down, and there's no road beside it and no split from the route service
        val r = route()
        val roads = listOf(road(0.0, 600.0, 0.0, 0), road(600.0, 760.0, 0.0, 1), road(760.0, 2000.0, 0.0, 0))
        assertNull(Levels.find(r, roads, 0.0, 1200.0))
    }

    @Test fun aFlyoverAlreadyBesideYouIsNoNewChoice() {
        // the flyover has run beside you all along: nothing to decide here
        val r = route()
        val roads = listOf(road(0.0, 2000.0, 0.0, 0), road(0.0, 2000.0, 14.0, 1))
        assertNull(Levels.find(r, roads, 300.0, 1000.0))
    }

    @Test fun theMapsSayWhichLevelInTheirOwnWords() {
        assertEquals(1, Levels.levelOf(bridge = true, tunnel = false, layer = null))
        assertEquals(2, Levels.levelOf(bridge = true, tunnel = false, layer = 2))
        assertEquals(-1, Levels.levelOf(bridge = false, tunnel = true, layer = null))
        // (a level number alone, on an embankment, isn't a bridge)
        assertEquals(0, Levels.levelOf(bridge = false, tunnel = false, layer = 1))
        assertTrue(Levels.phrase(Levels.Kind.CLIMB, true).contains("[climb]"))
    }

    /** Like [road] but running south (against the route), as the other carriageway of a divided road is drawn. */
    private fun roadBack(from: Double, to: Double, east: Double, level: Int): Levels.Road = Levels.Road(road(from, to, east, level).g.reversed(), level)

    @Test fun theEndOfAFlyoverWithOnlyItsOtherCarriagewayBesideSaysNothing() {
        // (driving on the left: the other way's carriageway is 9 m to the right, still up while yours comes down)
        val r = route()
        val roads = listOf(road(0.0, 800.0, 0.0, 1), road(800.0, 2000.0, 0.0, 0), roadBack(0.0, 1000.0, -9.0, 1))
        assertNull(Levels.find(r, roads, 300.0, 1100.0))
    }

    @Test fun groundRoadsOnBothSidesOfTheFlyoverGiveNoSide() {
        // (service roads along both sides: which one "stays" can't tell you which way to keep)
        val r = route()
        val roads = listOf(road(0.0, 600.0, 0.0, 0), road(600.0, 1400.0, 0.0, 1), road(540.0, 1400.0, 15.0, 0), road(540.0, 1400.0, -15.0, 0))
        assertNull(Levels.find(r, roads, 0.0, 1000.0))
    }

    @Test fun turningRightOntoAFlyoverSaysRightNotTheGeometrysGuess() {
        // (the ground road carrying on is on the right, which alone would say keep left; the route service says turn right)
        val r = route(540.0 to "TURN_RIGHT")
        val roads = listOf(road(0.0, 600.0, 0.0, 0), road(600.0, 1400.0, 0.0, 1), road(560.0, 1400.0, 15.0, 0))
        val s = Levels.find(r, roads, 0.0, 1000.0)
        assertNotNull(s)
        assertEquals(Levels.Kind.CLIMB, s!!.kind)
        assertFalse(s.left)
        assertEquals(540.0, s.off, 1.0)
    }

    @Test fun theFlyoversOwnLanesRisingBesideYouAreNotStayBelow() {
        // (your road climbs too, 60 m on: the same flyover, its lanes drawn apart)
        val r = route()
        val roads = listOf(road(0.0, 660.0, 0.0, 0), road(660.0, 1400.0, 0.0, 1), road(600.0, 1400.0, 12.0, 1), road(600.0, 1400.0, -15.0, 0))
        val s = Levels.find(r, roads, 0.0, 1000.0)
        assertTrue(s == null || s.kind != Levels.Kind.STAY_BELOW)
    }
}
