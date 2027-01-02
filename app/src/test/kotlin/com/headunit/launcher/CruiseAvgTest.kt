package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class CruiseAvgTest {
    // a check 2 km long, running north, at 22 m/s (about 50 mph)
    private val a = LL(51.5, 0.4); private val b = LL(51.518, 0.4)
    private val z = listOf(AvgDef(1, "", listOf(a), listOf(b), 22.0))
    private fun drive(c: CruiseAvg, from: Double, to: Double, ms: Double, head: Double, lon: Double = 0.4): List<String> {
        val out = ArrayList<String>(); var lat = from; var t = 0L; val step = ms / 111_200.0 * (if (to > from) 1 else -1)
        while (if (step > 0) lat < to else lat > to) { c.tick(z, LL(lat, lon), head, ms, t, 500.0, null)?.let { out += it.javaClass.simpleName }; lat += step; t += 1000 }
        return out
    }
    @Test fun warnsEntersAndEnds() = assertEquals(listOf("Ahead", "Ended"), drive(CruiseAvg(), 51.48, 51.525, 20.0, 0.0))
    @Test fun tellsWhenTheAverageIsOver() = assertEquals(listOf("Ahead", "Over", "Ended"), drive(CruiseAvg(), 51.48, 51.525, 27.0, 0.0))
    @Test fun notTheOtherWayOrOnTheNextRoad() {
        assertTrue(drive(CruiseAvg(), 51.525, 51.48, 27.0, 180.0).isEmpty()); assertTrue(drive(CruiseAvg(), 51.48, 51.525, 27.0, 0.0, lon = 0.402).isEmpty())
    }
    @Test fun turningOffEndsItQuietly() {
        val c = CruiseAvg(); drive(c, 51.499, 51.508, 20.0, 0.0); assertTrue(c.inside)
        var lon = 0.4; repeat(80) { lon += 20 / 69_000.0; assertNull(c.tick(z, LL(51.508, lon), 90.0, 20.0, 60_000L + it * 1000, 500.0, null)) }
        assertFalse(c.inside)
    }
    @Test fun itsCameraIsNotAnnouncedTwice() { val c = CruiseAvg(); assertTrue(c.starts(z, a, 0.0)); assertFalse(c.starts(z, a, 180.0)); assertFalse(c.starts(z, b, 0.0)) }
}
