package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class LaneChoiceTest {
    private fun sec(off: Double, end: Double, vararg use: Boolean) =
        LaneSec(off, end, use.map { Lane(listOf(if (it) "STRAIGHT" else "SLIGHT_LEFT"), if (it) "STRAIGHT" else null) })

    @Test fun lanesForAJunctionYouDriveThroughAreShown() {
        val a = sec(900.0, 1200.0, false, true, true)
        val list = listOf(sec(100.0, 300.0, false, true), a, sec(2500.0, 2700.0, false, true))
        assertSame(a, LaneChoice.through(list, 500.0, 9000.0, 1200.0))
        assertNull(LaneChoice.through(list, 500.0, 9000.0, 450.0))      // too far off yet
        assertNull(LaneChoice.through(list, 500.0, 1250.0, 1200.0))     // that's the turn's own junction
        assertNull(LaneChoice.through(listOf(sec(900.0, 1200.0, true, true)), 500.0, 9000.0, 1200.0))   // every lane works
    }

    @Test fun theTurnsLanesAreTheWidestSectionRunningUpToIt() {
        val wide = sec(700.0, 960.0, false, false, true); val near = sec(960.0, 1000.0, false, true)
        val list = listOf(sec(300.0, 600.0, false, false, false, true), wide, near, sec(1100.0, 1290.0, false, false, false, true))
        assertSame(wide, LaneChoice.turn(list, 400.0, 1000.0, 1300.0, false))
        // (once passed it's no longer offered: NavEngine keeps the first answer for the whole way in)
        assertSame(near, LaneChoice.turn(list, 970.0, 1000.0, 1300.0, false))
        assertNull(LaneChoice.turn(list, 1010.0, 1000.0, 1300.0, false))
    }

    /** A two-lane road that splits, then splits again into four 180 m on: the first turn has its own two lanes (#772). */
    @Test fun theNextJunctionsLanesAreNotTakenForThisTurn() {
        val own = sec(800.0, 1000.0, false, true)
        val after = sec(1030.0, 1180.0, false, false, true, true); val across = sec(900.0, 1180.0, false, false, true, true)
        assertSame(own, LaneChoice.turn(listOf(own, after), 400.0, 1000.0, null, true))
        assertSame(own, LaneChoice.turn(listOf(own, across), 400.0, 1000.0, null, true))
        assertNull(LaneChoice.turn(listOf(after), 400.0, 1000.0, null, true))
        assertSame(across, LaneChoice.turn(listOf(across), 400.0, 1000.0, null, true))     // (the only one there is)
    }

    @Test fun paintedArrowsBecomeLanes() {
        val t = listOf(listOf("LEFT"), listOf("STRAIGHT"), listOf("STRAIGHT", "RIGHT"))
        assertEquals(listOf("LEFT", null, null), LaneChoice.fromPainted(t, "TURN_LEFT", 500.0)!!.lanes.map { it.follow })
        assertEquals(listOf(null, null, "RIGHT"), LaneChoice.fromPainted(t, "TURN_RIGHT", 500.0)!!.lanes.map { it.follow })
        val exit = listOf(listOf("STRAIGHT"), listOf("STRAIGHT"), listOf("SLIGHT_RIGHT"))
        assertEquals(listOf("STRAIGHT", "STRAIGHT", null), LaneChoice.fromPainted(exit, "KEEP_LEFT", 500.0)!!.lanes.map { it.follow })
        assertNull(LaneChoice.fromPainted(exit, "TURN_LEFT", 500.0))
        assertNull(LaneChoice.fromPainted(listOf(listOf("RIGHT_U_TURN"), listOf("STRAIGHT")), "TURN_RIGHT", 500.0))
    }

    /** The A12 at Utrecht (#714): five lanes, the first one ending (merge to the right), the last two for the exit. */
    @Test fun lanesThatAreNotSideBySideAreNotCalledTheLeftThree() {
        fun l(d: String, use: Boolean) = Lane(listOf(d), if (use) d else null)
        val a12 = LaneSec(0.0, 300.0, listOf(l("SLIGHT_RIGHT", true), l("STRAIGHT", false), l("STRAIGHT", false), l("SLIGHT_RIGHT", true), l("SLIGHT_RIGHT", true)))
        assertNull(Geo.laneAdvice(a12, "KEEP_RIGHT"))
        val one = LaneChoice.oneSide(a12, "KEEP_RIGHT")
        assertEquals(listOf(false, false, false, true, true), one.lanes.map { it.follow != null })
        assertEquals("Use the right two lanes", Geo.laneAdvice(one, "KEEP_RIGHT"))
        assertEquals(listOf(true, false, false, false, false), LaneChoice.oneSide(a12, "KEEP_LEFT").lanes.map { it.follow != null })
        assertSame(a12, LaneChoice.oneSide(a12, "STRAIGHT"))
        val fine = LaneSec(0.0, 300.0, listOf(l("STRAIGHT", false), l("RIGHT", true), l("RIGHT", true)))
        assertSame(fine, LaneChoice.oneSide(fine, "TURN_RIGHT"))
        // the same road's own arrows, as OpenStreetMap has them
        val way = LaneShapes.Way(1, "motorway", 5, true, doubleArrayOf(5.0853, 52.0615, 5.0891, 52.0612), turn = "merge_to_right|none|none|slight_right|slight_right")
        val t = LaneShapes.turnsAt(listOf(way), 52.06135, 5.0872, 97.0)!!
        assertEquals("Use the right two lanes", Geo.laneAdvice(LaneChoice.fromPainted(t, "KEEP_RIGHT", 500.0)!!, "KEEP_RIGHT"))
    }

    @Test fun aRoundaboutsExitGoesTheWayItReallyPoints() {
        fun at(e: Double, n: Double) = LL(50.0 + n / 111_195.0, 10.0 + e / (111_195.0 * Math.cos(Math.toRadians(50.0))))
        // driving on the right: in from the south, out by the first exit, to the east
        val first = listOf(at(0.0, -60.0), at(0.0, -30.0), at(0.0, 0.0), at(10.0, 5.0), at(15.0, 12.0), at(45.0, 12.0), at(80.0, 12.0))
        assertEquals("ROUNDABOUT_RIGHT", Geo.roundName(Geo.roundTurn(first, 2, 4)))
        val left = listOf(at(0.0, -60.0), at(0.0, 0.0), at(15.0, 15.0), at(0.0, 30.0), at(-15.0, 15.0), at(-50.0, 15.0))
        assertEquals("ROUNDABOUT_LEFT", Geo.roundName(Geo.roundTurn(left, 1, 4)))
        val on = listOf(at(0.0, -60.0), at(0.0, 0.0), at(15.0, 15.0), at(0.0, 30.0), at(0.0, 70.0))
        assertEquals("ROUNDABOUT_CROSS", Geo.roundName(Geo.roundTurn(on, 1, 3)))
        val back = listOf(at(0.0, -60.0), at(0.0, 0.0), at(15.0, 15.0), at(0.0, 30.0), at(-8.0, 2.0), at(-8.0, -60.0))
        assertEquals("ROUNDABOUT_BACK", Geo.roundName(Geo.roundTurn(back, 1, 4)))
        assertEquals(0.0, Geo.roundTurn(first, 2, 6), 0.0)      // it ends there: not known
    }

    /** A motorway going north that splits at 50.902: [n] lanes before, [m] after, [k] on the slip road, off to the [right] or left. */
    private fun split(n: Int?, m: Int?, k: Int?, right: Boolean) = listOf(
        LaneShapes.Way(1, "motorway", n, true, doubleArrayOf(-1.4, 50.9, -1.4, 50.9018)),
        LaneShapes.Way(2, "motorway", n, true, doubleArrayOf(-1.4, 50.9018, -1.4, 50.902)),      // (a short piece on the way)
        LaneShapes.Way(3, "motorway", m, true, doubleArrayOf(-1.4, 50.902, -1.4, 50.904)),
        LaneShapes.Way(4, "motorway_link", k, true, doubleArrayOf(-1.4, 50.902, if (right) -1.3995 else -1.4005, 50.904)))
    private fun use(ways: List<LaneShapes.Way>, man: String, shared: Boolean = false, lat: Double = 50.9017) =
        LaneShapes.exitLanesAt(ways, lat, -1.4, 1.0, shared)?.let { LaneChoice.fromCounts(it, man, 500.0) }?.lanes?.map { it.follow != null }

    @Test fun exitLanesComeFromTheLaneCounts() {
        assertEquals(listOf(true, false, false), use(split(3, 2, 1, false), "MOTORWAY_EXIT_LEFT"))
        assertEquals(listOf(false, false, false, true), use(split(4, 3, null, true), "KEEP_RIGHT"))
        assertEquals(listOf(true, true, false), use(split(3, 2, 1, true), "KEEP_LEFT"))              // staying on
        // (out of any lane that may leave: a slip road of two, or the same number of lanes after it)
        assertEquals(listOf(true, false, false), use(split(3, 2, 2, true), "KEEP_LEFT"))
        assertEquals(listOf(true, true, false), use(split(3, 3, 1, true), "KEEP_LEFT"))
        assertEquals(listOf(true, true, false, false, false), use(split(5, 3, 2, false), "MOTORWAY_EXIT_LEFT"))
        // the same number of lanes after it: the outside lane goes both ways
        assertEquals(listOf(true, false, false), use(split(3, 3, 1, false), "MOTORWAY_EXIT_LEFT"))
        // one lane leaves for a slip road of two: only that one is sure, except where the next one goes both ways
        assertEquals(listOf(false, false, true), use(split(3, 2, 2, true), "MOTORWAY_EXIT_RIGHT"))
        assertEquals(listOf(false, true, true), use(split(3, 2, 2, true), "MOTORWAY_EXIT_RIGHT", shared = true))
    }

    @Test fun noExitLanesWhenTheCountsAreNotClear() {
        assertNull(use(split(null, 2, 1, false), "MOTORWAY_EXIT_LEFT"))
        assertNull(use(split(3, null, 1, false), "MOTORWAY_EXIT_LEFT"))
        assertNull(use(split(5, 2, 1, false), "MOTORWAY_EXIT_LEFT"))        // two lanes gone, a slip road of one
        assertNull(use(split(2, 3, 1, false), "MOTORWAY_EXIT_LEFT"))        // more lanes after it
        assertNull(use(split(3, 2, 1, true), "MOTORWAY_EXIT_LEFT"))         // it leaves on the other side
        assertNull(use(split(3, 2, 1, false), "MOTORWAY_EXIT_LEFT", lat = 50.9005))   // not near enough
        assertNull(LaneShapes.exitLanesAt(split(3, 2, 1, false), 50.9017, -1.4, 181.0, false))   // going the other way
    }

    @Test fun eachWaysLanesAndBusLanesAreReadFromTheTags() {
        fun more(tags: String, lanes: Int?, one: Boolean = false, rev: Boolean = false) =
            LaneShapes.moreOf(org.json.JSONObject(tags), lanes, one, rev)
        assertEquals("x2,2,0,0", more("{}", 4))
        assertEquals("x0,0,0,0", more("{}", 3))
        assertEquals("x2,1,0,0", more("""{"lanes:forward":"2"}""", 3))
        assertEquals("x2,1,0,0", more("""{"lanes:backward":"1"}""", 3))
        assertEquals("x0,0,4,4", more("""{"centre_turn_lane":"yes"}""", 4))
        assertEquals("x3,0,0,0", more("{}", 3, one = true))
        assertEquals("x3,0,1,0", more("""{"bus:lanes":"designated|yes|yes"}""", 3, one = true))
        assertEquals("x3,0,2,0", more("""{"bus:lanes":"designated|yes|yes"}""", 3, one = true, rev = true))
        assertEquals("x2,0,3,0", more("""{"busway:left":"lane"}""", 2, one = true))
        assertEquals("x2,2,0,1", more("""{"psv:lanes:forward":"yes|yes","psv:lanes:backward":"designated|","lanes:psv:backward":"1"}""", 4))
    }

    @Test fun aTurnUsesTheOutsideLane() {
        fun road(more: String, one: Boolean = false, lat: Double = 50.9) = listOf(LaneShapes.Way(1, "primary", 4, one, doubleArrayOf(-1.4, lat, -1.4, lat + 0.002), more = more))
        fun use(ways: List<LaneShapes.Way>, man: String, round: Double = 0.0, head: Double = 0.0, lat: Double = 50.901) =
            LaneShapes.sideLanesAt(ways, lat, -1.4, head)?.let { LaneChoice.fromSide(it, man, round, 500.0) }
        val l = use(road("x3,2,0,0"), "TURN_LEFT")!!
        assertEquals(listOf("LEFT", null, null), l.lanes.map { it.follow })
        assertEquals(listOf(listOf("LEFT"), emptyList(), emptyList()), l.lanes.map { it.dirs })     // (where the others lead isn't known)
        assertEquals("Use the left lane", Geo.laneAdvice(l, "TURN_LEFT"))
        assertEquals(listOf(null, "SHARP_RIGHT"), use(road("x3,2,0,0"), "SHARP_RIGHT", head = 180.0)!!.lanes.map { it.follow })
        // not for a bus lane, a single lane, an unknown number, or a turn with no side
        assertNull(use(road("x3,2,1,0"), "TURN_LEFT")); assertNotNull(use(road("x3,2,1,0"), "TURN_RIGHT"))
        assertNull(use(road("x1,1,0,0"), "TURN_LEFT")); assertNull(use(road("x0,0,0,0"), "TURN_LEFT")); assertNull(use(road(""), "TURN_LEFT"))
        assertNull(use(road("x3,2,0,0"), "STRAIGHT")); assertNull(use(road("x3,2,0,0"), "KEEP_LEFT"))
        // a middle lane both ways turn from: on the right in Britain, on the left in France
        assertNull(use(road("x2,2,4,4"), "TURN_RIGHT")); assertNotNull(use(road("x2,2,4,4"), "TURN_LEFT"))
        assertNull(use(road("x2,2,4,4", lat = 44.0), "TURN_LEFT", lat = 44.001)); assertNotNull(use(road("x2,2,4,4", lat = 44.0), "TURN_RIGHT", lat = 44.001))
        // roundabouts: a clear left or right only
        assertNotNull(use(road("x2,2,0,0"), "ROUNDABOUT_RIGHT", 90.0)); assertNotNull(use(road("x2,2,0,0"), "ROUNDABOUT_LEFT", -90.0))
        assertNull(use(road("x2,2,0,0"), "ROUNDABOUT_RIGHT", 35.0)); assertNull(use(road("x2,2,0,0"), "ROUNDABOUT_RIGHT")); assertNull(use(road("x2,2,0,0"), "ROUNDABOUT_CROSS", 5.0))
    }

    @Test fun lanesEachWayAreSavedAndReadBack() {
        val a = LaneShapes.Way(1, "primary", 3, false, doubleArrayOf(-1.4, 50.9, -1.4, 50.902), more = "x2,1,0,3"); val b = LaneShapes.Way(2, "primary", 2, true, a.pts, round = true)
        val got = LaneShapes.load(LaneShapes.save(listOf(a, b)))
        assertEquals(listOf("x2,1,0,3", ""), got.map { it.more }); assertEquals(listOf(false, true), got.map { it.round })
        assertEquals("", LaneShapes.load("1|primary|3|0|5.1,52.1;5.1,52.2|0|||||0|0")[0].more)
    }

    @Test fun arrowsAreReadTheWayYouDrive() {
        // a two-way road running north
        val w = LaneShapes.Way(1, "primary", 5, false, doubleArrayOf(-1.4, 50.9, -1.4, 50.902), turn = "left|through|through;right", turnB = "left|none")
        assertEquals(listOf(listOf("LEFT"), listOf("STRAIGHT"), listOf("STRAIGHT", "RIGHT")), LaneShapes.turnsAt(listOf(w), 50.901, -1.4, 2.0))
        assertEquals(listOf(listOf("LEFT"), listOf("STRAIGHT")), LaneShapes.turnsAt(listOf(w), 50.901, -1.4, 181.0))
        assertNull(LaneShapes.turnsAt(listOf(w), 50.901, -1.4, 90.0))
        assertNull(LaneShapes.turnsAt(listOf(w), 50.901, -1.401, 0.0))
    }

    @Test fun theDrivenLineStaysInTheLaneUpToTheCar() {
        val lonPerM = 1.0 / (111320.0 * Math.cos(Math.toRadians(50.9)))
        fun at(north: Double, east: Double) = LL(50.9 + north / 110574.0, -1.4 + east * lonPerM)
        val shift = listOf(at(100.0, 0.0), at(130.0, 3.0), at(160.0, 3.0), at(190.0, 3.0), at(210.0, 0.0))
        val out = MapRouteGeometry.doneOnShift(listOf(at(0.0, 0.0), at(150.0, 0.0)), shift)
        assertTrue(Geo.dist(out.last(), at(150.0, 3.0)) < 0.5)
        assertTrue(Geo.dist(out.first(), at(0.0, 0.0)) < 0.1)
        val before = listOf(at(0.0, 0.0), at(40.0, 0.0))
        assertSame(before, MapRouteGeometry.doneOnShift(before, shift))
    }

    @Test fun onTopOfItSaysNow() {
        assertEquals("Now", Geo.fmtNear(9.0, true))
        assertEquals("70 ft", Geo.fmtNear(20.0, true))
    }
}
