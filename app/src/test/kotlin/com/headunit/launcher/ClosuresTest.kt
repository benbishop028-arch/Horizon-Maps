package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class ClosuresTest {
    // a motorway going north for 5 km, a point every 100 m
    private val pts = (0..50).map { LL(50.70 + it * 0.0009, 7.05) }
    private val cum = DoubleArray(pts.size).also { for (i in 1 until pts.size) it[i] = it[i - 1] + Geo.dist(pts[i - 1], pts[i]) }
    private fun east(m: Double) = m / (111_320.0 * Math.cos(Math.toRadians(50.7)))
    private fun at(m: Double, e: Double = 0.0) = LL(50.70 + m / 110_540.0, 7.05 + east(e))
    private fun hit(vararg l: LL) = Closures.onRoute(pts, cum, l.toList(), 2000.0)

    @Test fun theRoadItselfClosed() {
        assertTrue(hit(at(2000.0), at(2300.0)))
        assertTrue(hit(at(2000.0, 5.0), at(2100.0, 4.0), at(2600.0, 6.0)))
        // closed for a long way, on past where the route turns off
        assertTrue(hit(at(2000.0), at(4900.0), at(12000.0, 3000.0)))
    }

    @Test fun aClosedExitIsNotTheRoad() = assertFalse(hit(at(2000.0, 3.0), at(2060.0, 8.0), at(2150.0, 40.0), at(2300.0, 120.0)))

    @Test fun theOtherCarriageway() {
        assertFalse(hit(at(2600.0, 20.0), at(2000.0, 20.0)))
        // even drawn right on top of ours
        assertFalse(hit(at(2600.0, 3.0), at(2000.0, 3.0)))
    }

    @Test fun aSideRoadMeetingIt() = assertFalse(hit(at(2000.0), at(2000.0, 200.0)))
}
