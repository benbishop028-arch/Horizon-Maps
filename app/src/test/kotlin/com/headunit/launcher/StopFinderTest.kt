package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopFinderTest {
    /** A line north, a point about every kilometre. */
    private fun line(km: Int) = (0..km).map { LL(50.0 + it / 111.2, 5.0) }

    @Test fun everyButtonHasItsList() {
        for (t in listOf("petrol station", "EV charging station", "coffee", "restaurant", "rest area", "public toilet")) assertTrue(t, StopFinder.kind(t) != null)
        assertNull(StopFinder.kind("Lidl"))
    }

    @Test fun shortRoutesNeedOnePoint() = assertEquals(1, StopFinder.points(line(5), 6, 12_000.0).size)

    @Test fun pointsCoverALongRoute() {
        val l = line(300); val p = StopFinder.points(l, 6, 12_000.0)
        assertTrue(p.size in 5..6)
        assertEquals(l.first(), p.first())
        assertTrue(l.all { x -> p.any { Geo.dist(it, x) < 70_000 } })
    }

    @Test fun nothingInNothingOut() { assertTrue(StopFinder.points(emptyList(), 6, 1000.0).isEmpty()); assertEquals(1, StopFinder.points(line(50), 1, 1000.0).size) }
}
