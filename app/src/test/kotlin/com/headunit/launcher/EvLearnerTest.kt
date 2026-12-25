package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvLearnerTest {
    private val saved = ArrayList<EvModel.Piece>()
    private val l = EvLearner { saved += it }
    private var t = 0L

    /** [secs] one-second fixes at [level], moving at 90 km/h (or standing still when [moving] is false). */
    private fun go(level: Int, secs: Int, moving: Boolean = true, cold: Double = 0.0) {
        repeat(secs) { t += 1000L; l.tick(level, t, if (moving) 25.0 else 0.0, if (moving) 25.0 else 0.0, Double.NaN, cold) }
    }

    /** The first reading, then the first drop that starts a piece. */
    private fun armed() { go(80, 1); go(79, 1) }

    @Test fun fivePointsOfBatteryMakeOnePiece() {
        armed()
        for (level in 79 downTo 75) go(level, 600)
        go(74, 1)
        assertEquals(1, saved.size)
        assertEquals(0.05, saved[0].frac, 1e-9)
        assertEquals(75.0, saved[0].d90, 0.1)      // 5 × 600 s at 25 m/s
        assertEquals(3000.0 / 3600.0, saved[0].hours, 0.01)
    }

    @Test fun chargingInTheMiddleThrowsThePieceAway() {
        armed(); go(79, 600); go(76, 600)
        go(80, 5)                                    // plugged in
        go(79, 600); go(78, 600); go(77, 600)
        assertTrue(saved.isEmpty())
    }

    @Test fun oneUpTickFromRegenerationDoesNotThrowItAway() {
        armed(); go(79, 600); go(80, 5); go(79, 600); go(78, 600); go(77, 600); go(76, 600); go(74, 1)
        assertEquals(1, saved.size)
    }

    @Test fun aGapInTheFixesThrowsThePieceAway() {
        armed(); go(79, 600)
        t += 30_000L; l.tick(74, t, 25.0, 25.0, Double.NaN, 0.0)   // 30 s without a fix, the level fell 5 meanwhile
        go(74, 600)
        assertTrue(saved.isEmpty())
    }

    @Test fun standingInTheColdCountsHoursButNotDistance() {
        armed(); go(79, 120, cold = 10.0)            // 3 km
        for (level in 78 downTo 75) go(level, 900, moving = false, cold = 10.0)
        go(74, 1, moving = false, cold = 10.0)
        assertEquals(1, saved.size)
        assertEquals(3.0, saved[0].d90, 0.1)
        assertTrue(saved[0].hours > 1.0)
        assertEquals(saved[0].hours * 10.0, saved[0].coldH, 0.05)
    }

    @Test fun theEndOfATripCountsAPieceOfThreeOrMore() {
        armed(); for (level in 79 downTo 77) go(level, 600)
        l.end(76)
        assertEquals(1, saved.size)
        assertEquals(0.03, saved[0].frac, 1e-9)
    }

    @Test fun climbsAndDescentsAreCountedSeparately() {
        armed()
        var alt = 100.0
        for (i in 0 until 2400) { t += 1000L; alt += if (i % 400 < 200) 0.1 else -0.1; l.tick(79 - i / 600, t, 25.0, 25.0, alt, 0.0) }
        go(74, 1)
        assertEquals(1, saved.size)
        // 5 up and down legs of 20 m: the climb and the descent both count (hill kWh = 20 × 5 m climbed less what the 5 m of descent give back)
        assertEquals(EvModel.hillKwh(100.0, 100.0), saved[0].hill, EvModel.hillKwh(100.0, 100.0) * 0.5)
    }
}
