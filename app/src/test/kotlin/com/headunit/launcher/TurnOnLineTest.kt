package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The white turn arrow and the round start of the driven stretch, laid on the route line as it's drawn. */
class TurnOnLineTest {
    private val k = 111320.0 * Math.cos(Math.toRadians(51.0))
    private fun p(x: Double, y: Double) = LL(51.0 + y / 110574.0, -1.0 + x / k)
    // a right-angle turn 100 m along, and the arrow over it as the engine gives it: a point every 4 m, missing the corner itself
    private val line = MapRouteGeometry.roundCorners(listOf(p(0.0, 0.0), p(0.0, 100.0), p(100.0, 100.0))).first
    private val arrow = (0..9).map { p(0.0, 62.0 + it * 4.0) } + (0..7).map { p(2.0 + it * 4.0, 100.0) }

    @Test fun theArrowTakesTheRoutesOwnBend() {
        val own = MapRouteGeometry.roundCorners(arrow).first
        fun off(a: List<LL>) = line.filter { q -> Geo.dist(q, p(0.0, 100.0)) < 12.5 }.maxOf { q -> Geo.dist(q, MapRouteGeometry.projectOn(a, q)!!.second) }
        assertTrue("" + off(own), off(own) > 1.0)
        val on = MapRouteGeometry.alongLine(line, arrow)!!
        assertTrue("" + off(on), off(on) < 0.05)
        assertTrue(Geo.dist(on.first(), arrow.first()) < 0.1); assertTrue(Geo.dist(on.last(), arrow.last()) < 0.1)
        assertEquals(90.0, Geo.bearing(on[on.size - 2], on.last()), 1.0)
    }

    @Test fun aLineWithoutThatStretchLeavesTheArrowAlone() {
        assertNull(MapRouteGeometry.alongLine(line.subList(0, 2), arrow))
        assertNull(MapRouteGeometry.alongLine(emptyList(), arrow))
        assertNull(MapRouteGeometry.alongLine(line.reversed(), arrow))
    }

    @Test fun theDrivenPartsStartIsShortAndWaitsForSixMetres() {
        assertTrue(MapRouteGeometry.startTip(listOf(p(0.0, 0.0), p(0.0, 5.0))).isEmpty())
        val t = MapRouteGeometry.startTip(listOf(p(0.0, 0.0), p(0.0, 40.0)))
        assertEquals(2, t.size); assertEquals(0.5, Geo.dist(t[0], t[1]), 0.05); assertEquals(p(0.0, 0.0), t[0])
    }
}
