package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class YourPaceTest {
    private fun route(len: Double, secs: Double, late: Double = 0.0, marks: List<Pair<Double, Double>> = emptyList(), net: Boolean = true): Route {
        val r = Route(listOf(LL(51.0, 0.0), LL(51.1, 0.0)), doubleArrayOf(0.0, len), emptyList(), len, secs, late)
        r.clock = YourPace.clock(marks, len, secs, net)
        return r
    }

    private fun drive(l: YourPace.Learned, r: Route, slower: Double, traffic: Boolean = false, stand: Int = 0) {
        val t = YourPace.Timer { net, said, took, m -> l.add(net, said, took, m) }
        var now = 1_000_000L; var p = 0.0
        val v = r.len / r.time / slower
        repeat(stand) { t.tick(r.clock, 0.0, now, 0.0, false); now += 1000 }
        while (p < r.len) { t.tick(r.clock, p, now, v, traffic); p += v; now += 1000 }
    }

    @Test fun learnsASlowerPaceOnFastRoadsOnly() {
        val l = YourPace.Learned()
        val m = route(120_000.0, 4000.0)
        drive(l, m, 1.12)
        assertEquals(1.12, l.factor(true, true), 0.01)
        assertEquals(1.0, l.factor(true, false), 0.0)
        // (and the device's own routes are learned separately)
        assertEquals(1.0, l.factor(false, true), 0.0)
        assertEquals(4480.0, YourPace.adjust(l, m).time, 40.0)
    }

    @Test fun nothingChangesUntilThereIsEnough() {
        val l = YourPace.Learned()
        val r = route(30_000.0, 1000.0)
        drive(l, r, 1.2)
        assertSame(r, YourPace.adjust(l, r))
    }

    @Test fun trafficAndLongStopsAreNotYourPace() {
        val l = YourPace.Learned()
        drive(l, route(120_000.0, 4000.0), 1.4, traffic = true)
        assertTrue(l.empty)
        drive(l, route(120_000.0, 4000.0), 1.1, stand = 600)
        assertEquals(1.1, l.factor(true, true), 0.01)
    }

    @Test fun holdUpsAreNotStretched() {
        val l = YourPace.Learned()
        drive(l, route(120_000.0, 4000.0), 1.1)
        val r = YourPace.adjust(l, route(120_000.0, 4600.0, late = 600.0))
        assertEquals(600.0, r.delay, 0.0)
        assertEquals(4400.0 + 600.0, r.time, 40.0)
        assertEquals(4400.0, r.freeFlow, 40.0)
        // (trips are only remembered for offline routes, which this isn't)
        assertEquals(0.0, r.baseTime, 0.0)
    }

    @Test fun eachPartOfARouteGetsItsOwnPace() {
        val l = YourPace.Learned()
        drive(l, route(120_000.0, 4000.0), 1.1)
        // 1000 s of town, then 1000 s of motorway
        val r = route(40_000.0, 2000.0, marks = listOf(0.0 to 0.0, 10_000.0 to 1000.0))
        assertEquals(1.05, l.factor(r.clock!!), 0.01)
        assertEquals(500.0, r.clock!!.at(5000.0), 0.01)
        assertEquals(1500.0, r.clock!!.at(25_000.0), 0.01)
    }

    @Test fun keptAndBounded() {
        val l = YourPace.Learned()
        repeat(20) { drive(l, route(120_000.0, 4000.0), 1.5) }
        assertEquals(1.3, l.factor(true, true), 0.0)
        val again = YourPace.Learned().also { it.read(l.toString()) }
        assertEquals(1.3, again.factor(true, true), 0.0)
        // a change of habit shows within a few hours
        repeat(5) { drive(l, route(120_000.0, 4000.0), 1.0) }
        assertTrue(l.factor(true, true) < 1.2)
        YourPace.Learned().also { it.read("rubbish"); assertTrue(it.empty) }
    }

    @Test fun badMarksAreLeftOut() {
        val c = YourPace.clock(listOf(500.0 to 50.0, 400.0 to 60.0, 900.0 to 2000.0), 1000.0, 100.0, true)!!
        assertEquals(3, c.offs.size)
        assertNull(YourPace.clock(emptyList(), 1000.0, 0.0, true))
    }
}
