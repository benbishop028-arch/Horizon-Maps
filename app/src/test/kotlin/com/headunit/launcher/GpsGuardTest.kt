package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** False positions where GPS is jammed (#908). */
class GpsGuardTest {
    private val home = LL(32.06, 34.86)
    private val far = LL(35.55, 51.37)
    private fun on(m: Double) = LL(home.lat + m / 111_320.0, home.lon)

    @Test fun aLeapToAnotherCountryIsLeftOutUntilTheGpsIsBack() {
        val g = GpsGuard(); var t = 1_000L
        for (i in 0..20) { assertTrue(g.ok(on(i * 25.0), t)); t += 1000 }
        g.network(on(500.0), 30.0, t)
        for (i in 0..600) { if (i % 20 == 0) g.network(on(500.0), 30.0, t); assertFalse(g.ok(far, t)); t += 1000 }
        assertTrue(g.ok(on(520.0), t)); assertFalse(g.doubting)
    }
    @Test fun openedWhileJammed() {
        val g = GpsGuard(); g.network(on(300.0), 40.0, 1000)
        assertFalse(g.ok(far, 2000)); assertTrue(g.ok(on(310.0), 3000))
    }
    @Test fun theFalseOneCameInBeforeTheNetwork() {
        val g = GpsGuard(); assertTrue(g.ok(far, 1000)); g.network(home, 60.0, 9000); assertFalse(g.ok(far, 10_000))
        for (t in 11..400) { g.network(home, 60.0, t * 1000L); assertFalse(g.ok(far, t * 1000L)) }
        assertTrue(g.ok(on(50.0), 401_000))
    }
    @Test fun openedAfterAFlight() {
        assertTrue(GpsGuard().ok(far, 1000))
        val h = GpsGuard(); h.network(far, 500.0, 1000)
        assertTrue(h.ok(far, 2000))
    }
    @Test fun aWrongNetworkNeverStopsASteadyGps() {
        val g = GpsGuard(); var t = 1000L
        // (a router that used to be in the next city)
        for (i in 0..200) { g.network(LL(32.8, 35.0), 25.0, t); assertTrue(g.ok(on(i * 30.0), t)); t += 1000 }
    }
    @Test fun gapsAndSpeedAreFine() {
        val g = GpsGuard(); assertTrue(g.ok(home, 1000))
        assertTrue(g.ok(on(40_000.0), 1_000_000))           // a ferry or a long tunnel
        assertTrue(g.ok(on(40_250.0), 1_001_000))           // 250 m/s, in the air
    }
    @Test fun withNothingToCheckAgainstTheDoubtEnds() {
        val g = GpsGuard(); g.ok(home, 1000); assertFalse(g.ok(far, 2000)); assertFalse(g.ok(far, 60_000)); assertTrue(g.ok(far, 123_000)); assertTrue(g.ok(far, 124_000))
    }
}
