package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RoadAheadTest {
    private val lat0 = 50.9; private val lon0 = -1.4
    private val kx = 111320.0 * Math.cos(Math.toRadians(lat0))
    /** Metres east and north of the start. */
    private fun line(vararg m: Double, oneway: Boolean = false) = RoadAhead.Line(DoubleArray(m.size) { i -> if (i % 2 == 0) lat0 + m[i + 1] / 111320.0 else lon0 + m[i - 1] / kx }, oneway)
    private fun path(h: Double, m: Double, vararg r: RoadAhead.Line) = RoadAhead.path(lat0, lon0, h, m, r.toList())
    private fun RoadAhead.Path.xy(m: Double): Triple<Double, Double, Double> { val o = DoubleArray(3); at(m, o); return Triple((o[1] - lon0) * kx, (o[0] - lat0) * 111320.0, o[2]) }

    @Test fun followsABend() {
        val p = path(0.0, 60.0, line(0.0, -20.0, 0.0, 20.0, 40.0, 20.0, 80.0, 20.0))!!
        val (x, y, h) = p.xy(50.0)
        assertEquals(30.0, x, 0.5); assertEquals(20.0, y, 0.5); assertEquals(90.0, h, 1.0)
    }

    @Test fun drivesALineBackwardsUnlessOneWay() {
        val (x, y, h) = path(180.0, 40.0, line(0.0, -80.0, 0.0, 20.0))!!.xy(30.0)
        assertEquals(0.0, x, 0.1); assertEquals(-30.0, y, 0.5); assertEquals(180.0, h, 1.0)
        assertNull(path(180.0, 40.0, line(0.0, -80.0, 0.0, 20.0, oneway = true)))
    }

    @Test fun carriesOnOverTileEdgesAndTakesTheStraightestRoad() {
        // (the next tile's piece starts a little before this one's end; a side road leaves at the join)
        val p = path(0.0, 100.0, line(0.0, -5.0, 0.0, 40.0), line(0.0, 35.0, 5.0, 80.0, 20.0, 140.0), line(0.0, 40.0, 60.0, 45.0))!!
        assertTrue(p.length >= 100.0)
        val (x, y, _) = p.xy(80.0)
        assertTrue("$x $y", x in 2.0..8.0 && y in 75.0..81.0)
    }

    @Test fun runsStraightOnPastTheEndAndNeedsARoad() {
        val (x, y, h) = path(0.0, 100.0, line(0.0, -5.0, 0.0, 40.0))!!.xy(60.0)
        assertEquals(0.0, x, 0.1); assertEquals(60.0, y, 0.5); assertEquals(0.0, h, 1.0)
        assertNull(path(0.0, 50.0, line(30.0, -5.0, 30.0, 40.0)))
        assertNull(path(90.0, 50.0, line(0.0, -5.0, 0.0, 40.0)))
    }

    @Test fun aLoopEnds() { assertTrue(path(0.0, 400.0, line(0.0, 0.0, 0.0, 20.0, 20.0, 20.0, 20.0, 0.0, 0.0, 0.0))!!.length < 1300.0) }
}
