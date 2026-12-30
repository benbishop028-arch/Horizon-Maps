package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class TripDraftTest {
    private fun p(n: String, at: Double) = Place(n, "", LL(50.0 + at, -1.0))
    private val a = p("A", 0.1); private val b = p("B", 0.2); private val c = p("C", 0.3); private val d = p("D", 0.9); private val here = p("Here", 0.0)
    private val t = TripDraft(null, listOf(a, b, c), d)
    private fun names(x: TripDraft) = (listOfNotNull(x.start) + x.stops + x.dest).joinToString("") { it.name }

    @Test fun nothingIsLostOnTheWay() {
        assertEquals("BCAD", names(t.move(0, 2))); assertEquals("CABD", names(t.move(2, 0))); assertSame(t, t.move(0, 5))
        assertEquals("ACD", names(t.without(1)))
        assertEquals("ADCB", names(t.endAt(1)))
        assertEquals("DCBAHere", names(t.reversed(here))); assertEquals("DCBAHere", names(t.copy(start = here).reversed(null)))
        assertSame(t, t.reversed(null))
        assertEquals("AHereCD", names(t.changed(1, here))); assertEquals("ABCHere", names(t.changed(-1, here)))
        var full = t; repeat(20) { full = full.with(here) }; assertEquals(TripDraft.MOST, full.stops.size)
    }

    @Test fun aStopReachedComesOff() {
        val moved = b.copy(pos = LL(50.2001, -1.0))
        assertEquals("CBD", names(t.move(2, 0).passed(listOf(a, b, c), listOf(moved, c))))
        assertSame(t, t.passed(listOf(a, b, c), listOf(a, moved, c)))
    }

    /** Places along a line, a minute apart for each step: going back and forth is what costs. */
    private fun line(vararg x: Int) = Array(x.size) { i -> DoubleArray(x.size) { j -> Math.abs(x[i] - x[j]) * 60.0 } }

    @Test fun theQuickestOrderIsFound() {
        assertEquals(listOf(1, 2, 0), StopOrder.best(line(0, 30, 10, 20, 40)))
        assertNull(StopOrder.best(line(0, 10, 20, 30, 40)))         // (already)
        assertNull(StopOrder.best(line(0, 10, 40)))                 // (one stop)
        // one way streets: there and back differ
        val one = line(0, 10, 20, 30); one[1][2] = 5000.0
        assertEquals(listOf(1, 0), StopOrder.best(one))
        // no road between two of them in that order, and none at all
        one[1][2] = Double.POSITIVE_INFINITY; assertEquals(listOf(1, 0), StopOrder.best(one))
        assertNull(StopOrder.best(Array(4) { DoubleArray(4) { Double.POSITIVE_INFINITY } }))
        // half a minute isn't worth it
        assertNull(StopOrder.best(Array(4) { i -> DoubleArray(4) { j -> if (i == 1 && j == 2) 130.0 else 100.0 } }))
    }

    @Test fun everyOrderIsWeighed() {
        val r = java.util.Random(7)
        repeat(30) {
            val n = 5; val m = Array(n + 2) { DoubleArray(n + 2) { 100.0 + r.nextInt(3000) } }
            fun len(o: List<Int>): Double { var s = m[0][o[0] + 1]; for (k in 1 until n) s += m[o[k - 1] + 1][o[k] + 1]; return s + m[o[n - 1] + 1][n + 1] }
            fun all(l: List<Int>): List<List<Int>> = if (l.size < 2) listOf(l) else l.flatMap { x -> all(l - x).map { listOf(x) + it } }
            val least = all((0 until n).toList()).minOf { len(it) }
            val got = StopOrder.best(m) ?: (0 until n).toList()
            assertEquals((0 until n).toList(), got.sorted())
            assertTrue(len(got) - least < StopOrder.WORTH)
        }
    }

    @Test fun trafficLightsArentParking() {
        val m = OnTheMove(); var now = 1000L
        assertFalse(m.tick(2.0, now)); assertTrue(m.tick(9.0, now))
        repeat(200) { now += 1000; assertTrue(m.tick(0.0, now)) }       // over three minutes at a level crossing
        now += 1000; assertTrue(m.tick(2.0, now))                       // the queue moves up
        repeat(290) { now += 1000; assertTrue(m.tick(0.0, now)) }
        repeat(20) { now += 1000; m.tick(0.0, now) }
        assertFalse(m.driving); assertFalse(m.tick(2.0, now))
        m.tick(9.0, now); m.arrived(); assertFalse(m.driving)
    }
}
