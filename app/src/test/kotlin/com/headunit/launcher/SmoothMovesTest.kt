package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SmoothMovesTest {
    private fun drive(zoom: Double, metres: Double, turn: Double = 0.0) = glideStep(50.9, -1.4, 50.9 + metres / 110574.0, -1.4, zoom, turn, 0.0, 0.0, 0.0, 0.0, 640.0)

    @Test fun closeInEveryStepIsDrawnAndFarOutOnlyWhatShows() {
        assertTrue(drive(16.5, 0.5) > 0.4)      // town speed, a thirtieth of a second
        assertTrue(drive(12.0, 1.0) < 0.4)      // motorway speed, far out
        assertTrue(drive(12.0, 10.0) > 0.4)     // but it adds up
        assertTrue(drive(12.0, 0.0, 0.5) > 0.4) // and a turn always shows
    }

    @Test fun slowerDevicesFlattenSoonerButNotCloseIn() {
        for (q in listOf(true, false)) { assertEquals(90.0, tiltCap(15.0, q), 0.0); assertEquals(20.0, tiltCap(8.0, q), 0.0) }
        assertEquals(90.0, tiltCap(13.5, true), 0.0)
        assertTrue(tiltCap(14.4, false) > 60.0)
        var last = 0.0; var z = 8.0
        while (z < 15.0) { val t = tiltCap(z, false); assertTrue(t >= last && t <= tiltCap(z, true)); last = t; z += 0.1 }
        assertEquals(44.5, tiltCap(12.0, false), 1.0)
    }
}
