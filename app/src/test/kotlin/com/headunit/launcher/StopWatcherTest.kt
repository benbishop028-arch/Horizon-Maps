package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class StopWatcherTest {
    private val stop = LL(51.0, 1.0)
    private fun off(m: Double) = LL(51.0 + m / 111_195.0, 1.0)

    @Test fun parkingAtTheStopPausesAndDrivingOffCarriesOn() {
        val w = StopWatcher(); w.reached(stop)
        assertFalse(w.step(off(50.0), 6.0, 0)); assertFalse(w.step(off(20.0), 0.2, 1000)); assertFalse(w.step(off(20.0), 0.0, 30_000)); assertFalse(w.paused)
        assertTrue(w.step(off(20.0), 0.0, 31_000)); assertTrue(w.paused)
        // the GPS wanders, then the car is moved a few metres: still paused
        assertFalse(w.step(off(45.0), 0.5, 40_000)); assertFalse(w.step(off(40.0), 5.0, 41_000)); assertFalse(w.step(off(95.0), 5.0, 42_000)); assertTrue(w.paused)
        assertTrue(w.step(off(110.0), 8.0, 43_000)); assertFalse(w.paused)
        // and it doesn't pause a second time at the same stop
        assertFalse(w.step(off(110.0), 0.0, 50_000)); assertFalse(w.step(off(110.0), 0.0, 500_000)); assertFalse(w.paused)
    }
    @Test fun drivingPastDoesNothing() {
        val w = StopWatcher(); w.reached(stop)
        // held at the lights 200 m on for a minute
        assertFalse(w.step(off(200.0), 0.0, 0)); assertFalse(w.step(off(200.0), 0.0, 60_000)); assertFalse(w.step(off(250.0), 9.0, 61_000)); assertFalse(w.step(off(450.0), 14.0, 70_000))
        assertFalse(w.step(off(450.0), 0.0, 71_000)); assertFalse(w.step(off(450.0), 0.0, 900_000)); assertFalse(w.paused)
    }
}
