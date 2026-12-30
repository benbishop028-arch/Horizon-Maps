package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LimitCountTest {
    private fun at(n: Double) = LL(51.0 + n / 111195.0, -1.0)

    @Test fun roadsWithoutALimitAreCounted() {
        val t = LimitCount.Tally()
        assertEquals("", t.line())
        // 300 m with a limit, then 100 m without one (but with a usual one)
        for (m in 0..300 step 50) t.note(at(m.toDouble()), 1L, true, false)
        for (m in 300..400 step 50) t.note(at(m.toDouble()), 2L, false, true)
        assertEquals(2, t.roads); assertEquals(1, t.none); assertEquals(1, t.guess)
        assertEquals(400.0, t.metres, 2.0); assertEquals(100.0, t.noneMetres, 2.0)
        assertEquals("1 of 2 stretches (50%), 0.1 of 0.4 km (25%); 1 of them had a usual limit for that kind of road", t.line())
    }

    @Test fun aGapInTheGpsIsNotDriven() {
        val t = LimitCount.Tally()
        t.note(at(0.0), 1L, false, false); t.note(at(5000.0), 1L, false, false)
        assertEquals(1, t.roads); assertEquals(0.0, t.metres, 0.0)
        // off the mapped roads, and back on the same one
        t.note(at(5010.0), 0L, false, false); t.note(at(5100.0), 1L, false, false)
        assertEquals(2, t.roads); assertEquals(0.0, t.metres, 0.0)
    }
}
