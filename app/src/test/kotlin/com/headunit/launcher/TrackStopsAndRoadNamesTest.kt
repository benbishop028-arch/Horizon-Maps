package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackStopsAndRoadNamesTest {
    private val line = (0..10).map { LL(51.0, -1.0 + it * 0.01) }

    @Test fun aStopHalfwayAlongATrackIsNotVisitedBeforeItsStart() {
        val stop = LL(51.0001, -0.95)
        val track = listOf(line[0], line[3], line[8])
        val out = GpxStore.withStops(line, listOf(stop), track, LL(51.0, -1.1))
        assertEquals(listOf(line[0], line[3], stop, line[8]), out)
    }

    @Test fun aStopOffTheTrackOnTheWayToItsStartComesFirst() {
        val stop = LL(51.05, -1.08)
        val out = GpxStore.withStops(line, listOf(stop), listOf(line[0], line[5]), LL(51.05, -1.1))
        assertEquals(listOf(stop, line[0], line[5]), out)
    }

    @Test fun aRoadIsCutWhereItsNameChanges() {
        val road = intArrayOf(0, 0, 1000, 0)
        val names = listOf(RoadLabel.Named("A", intArrayOf(0, 0, 500, 0)), RoadLabel.Named("B", intArrayOf(500, 0, 1000, 0)))
        val out = RoadLabel.pieces(road, names, 3.0, 20.0)
        assertEquals(listOf("A", "B"), out.map { it.second })
        assertEquals(500, out[0].first[2])
        assertEquals(1000, out[1].first[out[1].first.size - 2])
    }

    @Test fun aRoadWithOneNameStaysWhole() {
        val road = intArrayOf(0, 0, 1000, 0)
        val out = RoadLabel.pieces(road, listOf(RoadLabel.Named("A", road)), 3.0, 20.0)
        assertEquals(1, out.size); assertEquals("A", out[0].second)
    }

    /** A UK roundabout of radius [r]: 0 is the way in (north), then clockwise to the exit [out] degrees round. */
    private fun heading(r: Double, turn: Double): (Double) -> Double = { at ->
        // in on the south side bearing left, round to the exit, then off it
        val sweep = 180.0 + turn; val arc = Math.toRadians(sweep) * r
        if (at < 100.0) 0.0 else if (at < 100.0 + arc) (270.0 + (at - 100.0) / arc * sweep) % 360.0 else (turn + 360.0) % 360.0
    }

    @Test fun theArrowReachesTheExitGoingStraightOver() {
        for (r in listOf(10.0, 20.0, 40.0)) {
            val arc = Math.PI * r
            val l = Geo.roundLength(100.0, 1000.0, 0.0, heading(r, 0.0))
            assertEquals("radius $r", arc + 20.0, l, 12.0)
        }
        // (turning right: past the top of the circle, which heads that way too)
        assertEquals(Math.PI * 1.5 * 30.0 + 20.0, Geo.roundLength(100.0, 1000.0, 90.0, heading(30.0, 90.0)), 12.0)
        assertEquals(0.0, Geo.roundLength(0.0, 1000.0, 90.0) { 0.0 }, 0.0)
    }
}
