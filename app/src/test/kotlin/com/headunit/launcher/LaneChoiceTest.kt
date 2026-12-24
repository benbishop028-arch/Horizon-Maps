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
