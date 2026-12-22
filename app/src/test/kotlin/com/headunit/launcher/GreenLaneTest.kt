package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class GreenLaneTest {
    @Test fun asWideAsTheLaneCloseInAndNeverNarrowerThanTheRoute() {
        // (at zoom 20 in Southampton a metre is about 21 units)
        assertEquals(21.2, GreenLane.perMetre(20.0, 50.9), 0.4)
        assertEquals(66.0, GreenLane.width(20.0, 50.9, 42.0), 3.0)
        for (z in GreenLane.ZOOMS) assertTrue(GreenLane.width(z.toDouble(), 50.9, 25.0) > 25.0)
    }

    @Test fun keepsClearOfTheJunctionBefore() {
        assertEquals(905.0 to 1030.0, GreenLane.span(1000.0, 300.0, 95.0, 30.0, 5000.0))
        assertEquals(960.0 to 1030.0, GreenLane.span(1000.0, 940.0, 95.0, 30.0, 5000.0))
        assertNull(GreenLane.span(1000.0, 970.0, 95.0, 30.0, 5000.0))
        assertEquals(1010.0, GreenLane.span(1000.0, -1.0, 95.0, 30.0, 1010.0)!!.second, 0.01)
    }

    @Test fun bothLinesBendAtTheSamePlaces() {
        val a = GreenLane.steps(850.0, 1025.0, 1000.0); val b = GreenLane.steps(905.0, 1032.0, 1000.0)
        assertTrue(1000.0 in a && 1000.0 in b)
        assertEquals(a.filter { it > 910 && it < 1020 }, b.filter { it > 910 && it < 1020 })
        assertEquals(850.0, a.first(), 0.0); assertEquals(1025.0, a.last(), 0.0)
        for (i in 1 until a.size) assertTrue(a[i] > a[i - 1])
    }

    @Test fun laneArrowsAreTheSameLengthOnEveryScreen() {
        // the picture is 240 dots tall: that many screen units on a 1x head unit, a third of it on a 3x phone
        for (high in listOf(240.0, 160.0, 80.0)) for (z in listOf(16.0, 18.0, 20.0)) {
            val drawn = GreenLane.arrowSize(z, 50.9, high) * high * GreenLane.ARROW_PART
            assertEquals(4.6, drawn / GreenLane.perMetre(z, 50.9), 0.01)
        }
    }
}
