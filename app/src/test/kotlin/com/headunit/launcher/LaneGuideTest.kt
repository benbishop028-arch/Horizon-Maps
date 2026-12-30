package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** The route line and the light over the lanes to use, on the lanes as the map draws them. */
class LaneGuideTest {
    private val lat0 = 51.0; private val lon0 = -1.4
    private val kx = 111_320.0 * Math.cos(Math.toRadians(lat0)); private val ky = 110_540.0
    private fun pts(vararg en: Pair<Double, Double>) = en.flatMap { (e, n) -> listOf(lon0 + e / kx, lat0 + n / ky) }.toDoubleArray()
    private fun ll(e: Double, n: Double) = LL(lat0 + n / ky, lon0 + e / kx)

    // four lanes going north; at 400 m the two on the left leave, the two on the right carry on
    private val ways = listOf(
        LaneShapes.Way(1, "motorway", 4, true, pts(0.0 to 0.0, 0.0 to 200.0, 0.0 to 400.0)),
        LaneShapes.Way(2, "motorway", 2, true, pts(0.0 to 400.0, 0.0 to 600.0, 0.0 to 800.0)),
        LaneShapes.Way(3, "motorway_link", 2, true, pts(0.0 to 400.0, -12.0 to 500.0, -60.0 to 700.0)))
    private val pieces = LaneShapes.pieces(ways, true)
    private val on = { o: Double -> ll(0.0, o) to 0.0 }

    private fun plan(use: List<Int>, side: Int, n: Int = 4, prev: Double = -1.0) = LaneGuide.plan(pieces, 400.0, n, use, side, prev, 800.0, true, on)

    @Test fun theLanesAreWhereTheyAreDrawn() {
        val (e, _) = LaneShapes.across(pieces, lat0 + 200 / ky, lon0, 0.0)!!
        assertEquals(5, e.size)
        for (i in 1 until e.size) assertEquals(3.6, e[i] - e[i - 1], 0.4)
        assertNull(LaneShapes.across(pieces, lat0 + 200 / ky, lon0, 180.0))
        assertNull(LaneShapes.across(pieces, lat0 + 200 / ky, lon0 + 60 / kx, 0.0))
    }

    @Test fun theLineRunsDownTheMiddleOfOneLane() {
        val (e, _) = LaneShapes.across(pieces, lat0 + 340 / ky, lon0, 0.0)!!
        val p = plan(listOf(2, 3), 0)!!
        assertEquals((e[2] + e[3]) / 2, p.lateral(340.0), 0.2)
        // and the light covers both lanes to use
        assertEquals(e[3], p.bandMid(340.0), 0.2); assertEquals(e[4] - e[2], p.bandWidth, 0.2)
        assertEquals(4, p.arrows.size)
        // straight on, back on the road's own line at the end, with no jump on the way
        assertEquals(0.0, p.lateral(p.to), 0.1)
        for (o in 160..540) assertTrue(Math.abs(p.lateral(o + 1.0) - p.lateral(o.toDouble())) < 0.35)
    }

    @Test fun nothingWhereNoLanesAreDrawnOrThereIsNoRoom() {
        assertNull(LaneGuide.plan(emptyList(), 400.0, 4, listOf(0), -1, -1.0, 800.0, true, on))
        assertNull(plan(emptyList(), 0)); assertNull(plan(listOf(0), -1, prev = 385.0))
    }

    @Test fun aListWithMoreLanesThanAreDrawnKeepsToItsSide() {
        val p = plan(listOf(4), 1, n = 5)!!
        assertTrue(p.arrows.isEmpty()); assertEquals(listOf(4), p.lit.map { it.first })
        val (e, _) = LaneShapes.across(pieces, lat0 + 340 / ky, lon0, 0.0)!!
        assertEquals((e[3] + e[4]) / 2, p.lateral(340.0), 0.2)
        assertEquals(0, LaneGuide.laneOf(0, 4, 3, -1, true, false)); assertEquals(0, LaneGuide.laneOf(1, 4, 3, -1, true, false))
        assertEquals(2, LaneGuide.laneOf(3, 4, 3, 1, false, true)); assertEquals(3, LaneGuide.laneOf(2, 3, 4, 1, false, true))
        for (n in 2..6) for (d in 1..6) for (i in 0 until n) for (s in -1..1) assertTrue(LaneGuide.laneOf(i, n, d, s, i == 0, i == n - 1) in 0 until d)
    }

    @Test fun cornersInTheMappedLineAreEvenedOut() {
        val raw = (0..20).map { ll(0.0, it * 4.0) } + (1..20).map { ll(-it * 1.5, 80.0 + it * 4.0) }
        val out = LaneGuide.glide(raw)
        assertEquals(raw.size, out.size); assertEquals(raw.first(), out.first()); assertEquals(raw.last(), out.last())
        for (i in 1 until out.size - 1) assertTrue(Math.abs((Geo.bearing(out[i], out[i + 1]) - Geo.bearing(out[i - 1], out[i]) + 540.0) % 360.0 - 180.0) < 5.0)
        assertTrue(LaneGuide.glide(emptyList()).isEmpty())
    }

    @Test fun aTurnSoonAfterPicksTheLane() {
        val (e, _) = LaneShapes.across(pieces, lat0 + 340 / ky, lon0, 0.0)!!
        fun at(next: Int) = LaneGuide.plan(pieces, 400.0, 4, listOf(2, 3), 0, -1.0, 800.0, true, next = next, at = on)!!.lateral(340.0)
        assertEquals((e[2] + e[3]) / 2, at(-1), 0.2); assertEquals((e[3] + e[4]) / 2, at(1), 0.2)
        fun st(off: Double, m: String) = Step(off, m, "", "")
        val steps = listOf(st(400.0, "TURN_RIGHT"), st(500.0, "STRAIGHT"), st(700.0, "TURN_LEFT"))
        assertEquals(-1, LaneGuide.nextSide(steps, 400.0)); assertEquals(0, LaneGuide.nextSide(steps, 700.0))
        assertEquals(0, LaneGuide.nextSide(listOf(st(400.0, "TURN_RIGHT"), st(1500.0, "TURN_LEFT")), 400.0))
        assertEquals(0, LaneGuide.nextSide(listOf(st(400.0, "TURN_RIGHT"), st(600.0, "ROUNDABOUT_LEFT")), 400.0))
    }

    @Test fun onAMotorwayTheLineMovesOverEarly() {
        fun road(first: Int) = LaneShapes.pieces(listOf(
            LaneShapes.Way(1, "motorway", first, true, pts(0.0 to 0.0, 0.0 to 500.0)),
            LaneShapes.Way(2, "motorway", 3, true, pts(0.0 to 500.0, 0.0 to 700.0, 0.0 to 1000.0)),
            LaneShapes.Way(3, "motorway", 2, true, pts(0.0 to 1000.0, 0.0 to 1300.0)),
            LaneShapes.Way(4, "motorway_link", 1, true, pts(0.0 to 1000.0, 12.0 to 1100.0, 60.0 to 1300.0))), false)
        fun go(first: Int, back: Double) = LaneGuide.plan(road(first), 1000.0, 3, listOf(2), 1, -1.0, 1300.0, false, on, back)!!
        val far = go(3, LaneGuide.FAST_BACK)
        assertTrue("from ${far.from}", far.from < 220.0); assertTrue(far.lateral(300.0) > 2.0)
        assertTrue(go(3, 260.0).from > 735.0)
        // an earlier exit's extra lane isn't followed
        assertTrue("from ${go(5, LaneGuide.FAST_BACK).from}", go(5, LaneGuide.FAST_BACK).from > 400.0)
    }
}
