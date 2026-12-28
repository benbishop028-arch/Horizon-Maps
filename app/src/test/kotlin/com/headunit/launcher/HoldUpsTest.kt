package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldUpsTest {
    private val m = 1 / 110_540.0
    /** Due north, a point every [step] metres. */
    private fun north(from: Int, to: Int, step: Int, east: Double = 0.0) = (from..to step step).map { LL(50 + it * m, 8 + east / (111_320.0 * Math.cos(Math.toRadians(50.0)))) }
    private val pts = north(0, 20_000, 500)
    private val cum = DoubleArray(pts.size) { it * 500.0 }
    private fun inc(id: String, cat: String = "jam", delay: Int = 0) = Incident(id, cat, "", delay, emptyList())
    private fun on(id: String, a: Double, b: Double, cat: String = "jam", delay: Int = 0) = OnRoute(inc(id, cat, delay), a, cat, b)

    @Test fun measuredToTheBeginningNotTheNearestPoint() {
        // 1 km to 5 km ahead, its last point the closest to the route: it was announced as 5 km ahead
        val line = north(1000, 4900, 100, 9.0) + north(5000, 5000, 100, 0.0)
        val (a, b) = HoldUps.extent(line, pts, cum, -200.0, 40_000.0)!!
        assertEquals(1000.0, a, 20.0); assertEquals(5000.0, b, 20.0)
    }

    @Test fun theOtherWayOrAnotherRoadIsNotOnIt() {
        assertNull(HoldUps.extent(north(1000, 5000, 100, 9.0).reversed(), pts, cum, -200.0, 40_000.0))
        assertNull(HoldUps.extent(north(1000, 5000, 100, 60.0), pts, cum, -200.0, 40_000.0))
    }

    @Test fun aRouteThatPassesTwiceIsNotOneLongHoldUp() {
        // out north 5 km, a loop, and the same 5 km again
        val loop = north(0, 5000, 500) + LL(50 + 5000 * m, 8.05) + LL(50.0, 8.05) + north(0, 5000, 500)
        val c = DoubleArray(loop.size); for (i in 1 until loop.size) c[i] = c[i - 1] + Geo.dist(loop[i - 1], loop[i])
        val (a, b) = HoldUps.extent(north(1000, 2000, 100), loop, c, 0.0, 40_000.0)!!
        assertEquals(1000.0, b - a, 30.0)
    }

    @Test fun joiningPartWayCountsFromThere() {
        val (a, b) = HoldUps.extent(north(-3000, 2000, 100, 5.0), pts, cum, -200.0, 40_000.0)!!
        assertEquals(0.0, a, 20.0); assertEquals(2000.0, b, 20.0)
    }

    @Test fun piecesOfOneJamAreOne() {
        val l = HoldUps.joined(listOf(on("b", 2100.0, 3000.0, delay = 60), on("a", 1000.0, 2000.0, delay = 120), on("c", 6000.0, 7000.0), on("w", 2500.0, 5000.0, "roadWorks")))
        assertEquals(3, l.size)
        assertEquals(listOf("a", "b"), l[0].ids); assertEquals(3000.0, l[0].end, 0.1); assertEquals(180, l[0].delaySec)
        assertEquals(2, HoldUps.joined(listOf(on("x", 1000.0, 1000.0, "accident"), on("y", 1100.0, 1100.0, "accident"))).size)
    }

    /** Drives up to a hold-up at 10 km and says where the warnings came. */
    private fun warned(speed: Double, how: String, closed: Boolean = false): List<Int> {
        var done = 0; val out = ArrayList<Int>(); var d = 10_000.0
        while (d > 0) { val s = HoldUps.due(d, speed, how, false, closed, done); if (s > 0) { out += d.toInt(); done = HoldUps.said(s, d, speed) }; d -= speed }
        return out
    }

    @Test fun warnedTwiceAndNotFromFarAway() {
        val town = warned(14.0, "normal"); assertEquals(2, town.size); assertTrue(town[0] in 1980..2000 && town[1] in 480..500)
        val fast = warned(36.0, "normal"); assertEquals(2, fast.size); assertTrue(fast[0] in 2100..2160 && fast[1] in 600..648)
        assertTrue(warned(14.0, "near")[0] in 980..1000)
        assertTrue(warned(36.0, "early")[0] in 7960..8000)
        assertTrue(warned(14.0, "near", closed = true)[0] in 7980..8000)
    }

    @Test fun oneWarningWhenItTurnsUpClose() {
        assertEquals(2, HoldUps.said(HoldUps.due(600.0, 14.0, "normal", false, false, 0), 600.0, 14.0))
        assertEquals(0, HoldUps.due(400.0, 14.0, "normal", false, false, 2))
    }

    @Test fun theOneYoureInShowsUntilItEnds() {
        val l = HoldUps.joined(listOf(on("w", 1000.0, 6000.0, "roadWorks"), on("x", 5000.0, 5000.0, "accident")))
        assertEquals("w", HoldUps.shown(l, 0.0, 2000.0)!!.inc.id)
        assertEquals("w", HoldUps.shown(l, 2000.0, 2000.0)!!.inc.id)
        assertEquals("x", HoldUps.shown(l, 3500.0, 2000.0)!!.inc.id)
        assertEquals("w", HoldUps.shown(l, 5100.0, 2000.0)!!.inc.id)
        assertNull(HoldUps.shown(l, 5990.0, 2000.0)); assertTrue(l[0].over(5990.0))
        val shut = HoldUps.joined(listOf(on("c", 1000.0, 6000.0, "roadClosed")))[0]
        assertFalse(shut.inside(2000.0)); assertTrue(shut.over(1100.0))
    }
}
