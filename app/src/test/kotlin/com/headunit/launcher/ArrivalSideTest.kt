package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class ArrivalSideTest {
    private fun at(e: Double, n: Double) = LL(51.0 + n / 110574.0, -1.0 + e / (Math.cos(Math.toRadians(51.0)) * 111320.0))

    @Test fun whichSideOfTheRoad() {
        val a = at(0.0, -25.0); val b = at(0.0, 0.0)
        assertEquals("left", ArrivalSide.of(a, b, at(-15.0, 2.0))); assertEquals("right", ArrivalSide.of(a, b, at(15.0, 2.0)))
        // the other way along the same road
        assertEquals("right", ArrivalSide.of(at(0.0, 25.0), b, at(-15.0, 2.0)))
        for (d in listOf(b, at(3.0, 0.0), at(2.0, 30.0))) assertEquals("", ArrivalSide.of(a, b, d))
    }

    @Test fun theHouseIsRememberedForItsStreet() {
        val street = at(100.0, 0.0); val house = at(120.0, 0.0)
        assertEquals(street, ArrivalSide.houseAt(street))
        ArrivalSide.note(street, street); ArrivalSide.note(street, house)
        assertEquals(house, ArrivalSide.houseAt(street)); assertEquals("right", ArrivalSide.of(at(100.0, -25.0), street, ArrivalSide.houseAt(street)))
        for (i in 1..300) ArrivalSide.note(at(i.toDouble(), 500.0), house)
        assertEquals(street, ArrivalSide.houseAt(street))
    }

    @Test fun anOldLimitGoes() {
        assertFalse(RouteLimitsAhead.tooOld(20_000, 700.0, 10.0, 20.0)); assertTrue(RouteLimitsAhead.tooOld(20_000, 1100.0, 10.0, 20.0))
        assertTrue(RouteLimitsAhead.tooOld(20_000, 100.0, 350.0, 80.0)); assertFalse(RouteLimitsAhead.tooOld(20_000, 100.0, 350.0, 20.0))
        assertFalse(RouteLimitsAhead.tooOld(20_000, 100.0, -1.0, 90.0)); assertTrue(RouteLimitsAhead.tooOld(700_000, 0.0, 0.0, 0.0))
    }
}
