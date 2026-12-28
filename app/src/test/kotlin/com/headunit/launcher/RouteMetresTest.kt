package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteMetresTest {
    /** 100 km going east, then 40 km going north, near Hannover: our metres every 100 m, and the service's (longer by 0.32% and 0.07%). */
    private val cum = DoubleArray(1401) { it * 100.0 }
    private fun theirs(m: Double) = minOf(m, 100_000.0) * 1.0032 + maxOf(0.0, m - 100_000.0) * 1.0007
    private val said = theirs(140_000.0)

    @Test fun `the end of the route is where its line ends`() {
        assertEquals(140_000.0, RouteMetres.own(said, -1, cum, said), 0.01); assertEquals(140_000.0, RouteMetres.own(said, 1400, cum, said), 0.01)
        assertEquals(0.0, RouteMetres.own(0.0, 0, cum, said), 0.0)
    }

    @Test fun `a turn is at its own point`() {
        assertEquals(97_000.0, RouteMetres.own(theirs(97_000.0), 970, cum, said), 0.0)
        // (without the point: spread evenly, within 100 m instead of 310)
        assertEquals(97_000.0, RouteMetres.own(theirs(97_000.0), -1, cum, said), 100.0)
    }

    @Test fun `a point that can't be right isn't used`() {
        val even = RouteMetres.own(theirs(97_000.0), -1, cum, said)
        assertEquals(even, RouteMetres.own(theirs(97_000.0), 12, cum, said), 0.0); assertEquals(even, RouteMetres.own(theirs(97_000.0), 5000, cum, said), 0.0)
    }

    @Test fun `with nothing to go by it stays as it came`() {
        assertEquals(500.0, RouteMetres.own(500.0, 3, DoubleArray(0), 1000.0), 0.0); assertEquals(500.0, RouteMetres.own(500.0, -1, cum, 0.0), 0.0)
    }
}
