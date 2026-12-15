package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanesTest {
    private val lat0 = 51.0
    private val lon0 = -1.0
    private val dLon = 0.0001 / kotlin.math.cos(Math.toRadians(lat0)) * (110574.0 / 111320.0)

    /** North for [n] points (about 11 m apart) to a junction, then [turn] east (+1), west (-1) or straight on (0) for 20 more. */
    private fun turning(n: Int = 30, turn: Int = 1, maneuver: String = "TURN_RIGHT", lanes: List<LaneSec> = emptyList()): Route {
        val pts = ArrayList<LL>()
        for (i in 0..n) pts += LL(lat0 + i * 0.0001, lon0)
        val j = pts.last()
        for (i in 1..20) pts += if (turn == 0) LL(j.lat + i * 0.0001, j.lon) else LL(j.lat, j.lon + turn * i * dLon)
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val steps = listOf(Step(0.0, "DEPART", "", ""), Step(cum[n], maneuver, "High St", ""), Step(cum.last(), "ARRIVE", "", ""))
        return Route(pts, cum, steps, cum.last(), 0.0, 0.0, lanes)
    }

    private fun lanes(vararg d: String) = d.map { Lane(it.split(';'), null) }

    @Test fun anExitWithNoSideLightsNoLaneRatherThanTheStraightOnes() {
        assertFalse(Lanes.fits("STRAIGHT", "TAKE_EXIT"))
        assertFalse(Lanes.fits("STRAIGHT", "ENTER_MOTORWAY"))
        assertTrue(Lanes.fits("LEFT_U_TURN", "MAKE_UTURN"))
        assertFalse(Lanes.fits("LEFT", "MAKE_UTURN"))
        assertFalse(Lanes.fits("LEFT_U_TURN", "TURN_LEFT"))
        assertTrue(Lanes.fits("STRAIGHT", "ROUNDABOUT_CROSS"))
        assertTrue(Lanes.fits("RIGHT", "MOTORWAY_EXIT_RIGHT"))
    }

    @Test fun theTurnComesFromTheSideSaidAndTheRoutesOwnAngle() {
        val keep = Step(0.0, "KEEP_RIGHT", "", "")
        // a fork that hardly bends: still a slight right, not straight on
        assertEquals(35.0, Lanes.intent(keep, 6.0, false)!!, 0.1)
        assertEquals(-95.0, Lanes.intent(Step(0.0, "TURN_LEFT", "", ""), -95.0, false)!!, 0.1)
        // the line says left while the instruction says right: the instruction's side wins
        assertEquals(90.0, Lanes.intent(Step(0.0, "TURN_RIGHT", "", ""), -80.0, false)!!, 0.1)
        assertNull(Lanes.intent(Step(0.0, "TAKE_EXIT", "", ""), 4.0, false))
        assertEquals(40.0, Lanes.intent(Step(0.0, "TAKE_EXIT", "", ""), 40.0, false)!!, 0.1)
        assertEquals(-180.0, Lanes.intent(Step(0.0, "ROUNDABOUT_BACK", "", ""), null, false)!!, 0.1)
        assertEquals(180.0, Lanes.intent(Step(0.0, "ROUNDABOUT_BACK", "", ""), null, true)!!, 0.1)
        assertEquals(-90.0, Lanes.intent(Step(0.0, "ROUNDABOUT_LEFT", "", "", rbIn = 0.0, rbOut = 270.0), null, false)!!, 0.1)
    }

    @Test fun pickLightsTheLanesThatLeadTheWay() {
        val p = Lanes.pick(lanes("LEFT", "STRAIGHT", "STRAIGHT;RIGHT"), 90.0)!!
        assertNull(p[0].follow); assertNull(p[1].follow); assertEquals("RIGHT", p[2].follow)
        // a slight right with only a "right" arrow to choose: that one
        assertEquals("RIGHT", Lanes.pick(lanes("STRAIGHT", "RIGHT"), 30.0)!![1].follow)
        // a lane that ends is never the one to be in
        val m = Lanes.pick(lanes("STRAIGHT", "STRAIGHT", "STRAIGHT"), 0.0, setOf(2))!!
        assertNull(m[2].follow); assertEquals("STRAIGHT", m[0].follow)
        assertNull(Lanes.pick(lanes("LEFT", "STRAIGHT"), 90.0))
    }

    @Test fun openStreetMapTurnLanesAreRead() {
        val (l, merges) = Lanes.parseTurnLanes("left|through;right||merge_to_left", false)!!
        assertEquals(4, l.size)
        assertEquals(listOf("LEFT"), l[0].dirs)
        assertEquals(listOf("STRAIGHT", "RIGHT"), l[1].dirs)
        assertEquals(listOf("STRAIGHT"), l[2].dirs)
        assertEquals(setOf(3), merges)
        // driving on the left, a U-turn lane turns round to the right
        assertEquals(listOf("RIGHT_U_TURN", "RIGHT"), Lanes.parseTurnLanes("reverse;right|through", true)!!.first[0].dirs)
        assertNull(Lanes.parseTurnLanes("through|through", false))
        assertNull(Lanes.parseTurnLanes("left", false))
    }

    @Test fun openStreetMapLanesGoOnTheRoadTheRouteArrivesOn() {
        val r = turning()
        val j = r.pts[30]
        // the approach, a one-way road ending at the junction, with a right-turn lane
        val approach = Lanes.OsmWay(1, (20..30).map { r.pts[it] }, "primary", "yes", "left|through|right", "", "")
        // the road it turns onto: ends nowhere near the approach, and isn't the route's road before the junction
        val onto = Lanes.OsmWay(2, (30..40).map { r.pts[it] }, "primary", "yes", "left|right", "", "")
        // a crossing road ending at the junction from the east
        val cross = Lanes.OsmWay(3, listOf(LL(j.lat, j.lon + 10 * dLon), j), "primary", "yes", "left|right", "", "")
        val secs = Lanes.osmSections(r, listOf(onto, cross, approach), false)
        assertEquals(1, secs.size)
        val s = secs[0]
        assertEquals("osm", s.src)
        assertEquals(r.steps[1].off, s.end, 1.0)
        assertEquals(listOf(null, null, "RIGHT"), s.lanes.map { it.follow })
    }

    @Test fun aTwoWayRoadsLanesAreTakenForTheWayItIsDriven() {
        val r = turning(turn = -1, maneuver = "TURN_LEFT")
        // drawn the other way (from the junction back south): its backward lanes are the ones driven
        val g = (30 downTo 18).map { r.pts[it] }
        val w = Lanes.OsmWay(1, g, "secondary", "", "", "through|through", "left|through")
        val s = Lanes.osmSections(r, listOf(w), false).single()
        assertEquals(listOf("LEFT", null), s.lanes.map { it.follow })
        // only forward lanes given: none for this way
        val w2 = Lanes.OsmWay(1, g, "secondary", "", "", "left|through", "")
        assertTrue(Lanes.osmSections(r, listOf(w2), false).isEmpty())
    }

    @Test fun turnsThatAlreadyHaveLanesAreLeftAlone() {
        val r0 = turning()
        val own = LaneSec(r0.steps[1].off - 100.0, r0.steps[1].off, listOf(Lane(listOf("STRAIGHT"), null), Lane(listOf("RIGHT"), "RIGHT")))
        val r = turning(lanes = listOf(own))
        val approach = Lanes.OsmWay(1, (20..30).map { r.pts[it] }, "primary", "yes", "through|right", "", "")
        assertTrue(Lanes.osmSections(r, listOf(approach), false).isEmpty())
        assertTrue(Lanes.junctionsWanting(r, 0.0).isEmpty())
        assertEquals(1, Lanes.junctionsWanting(r0, 0.0).size)
    }

    @Test fun lanesWithoutFollowGetItFromTheRoutesTurn() {
        val r0 = turning()
        val sec = LaneSec(r0.steps[1].off - 80.0, r0.steps[1].off - 5.0, lanes("LEFT", "STRAIGHT", "RIGHT"), "tomtom")
        val r = turning(lanes = listOf(sec))
        Lanes.fillFollow(r, false)
        assertEquals(listOf(null, null, "RIGHT"), r.lanes[0].lanes.map { it.follow })
        assertEquals("tomtom", r.lanes[0].src)
    }

    @Test fun aJunctionDrivenStraightThroughShowsItsLanes() {
        val r0 = turning(n = 60)
        // a junction 200 m along, far from the turn, where the right lane turns off
        val mid = LaneSec(150.0, 220.0, listOf(Lane(listOf("STRAIGHT"), "STRAIGHT"), Lane(listOf("RIGHT"), null)))
        val atTurn = LaneSec(r0.steps[1].off - 80.0, r0.steps[1].off, listOf(Lane(listOf("STRAIGHT"), null), Lane(listOf("RIGHT"), "RIGHT")))
        val r = turning(n = 60, lanes = listOf(mid, atTurn))
        assertEquals(mid, Lanes.passThrough(r, 0.0, 600.0))
        // passed: nothing
        assertNull(Lanes.passThrough(r, 230.0, 600.0))
        // the turn's own lanes are never taken for a junction on the way
        assertNull(Lanes.passThrough(turning(n = 60, lanes = listOf(atTurn)), 0.0, 2000.0))
        assertNotNull(Geo.laneAdvice(mid, "STRAIGHT"))
    }
}
