package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextSignTest {
    private fun p(o: Double) = o to LL(50.0 + o / 111_000.0, 0.0)
    private fun signs(stops: List<Double> = emptyList(), gives: List<Double> = emptyList(), bumps: List<Double> = emptyList()) =
        NextSign(stops.map { p(it) }, gives.map { p(it) }, bumps.map { p(it) }, BumpWarn.runs(bumps))

    /** Every different sign shown on a drive past them, in order. */
    private fun drive(n: NextSign, speed: Double, to: Double): List<NextSign.Item> {
        val out = ArrayList<NextSign.Item>(); var at = 0.0
        while (at < to) { n.next(at, speed)?.let { if (out.lastOrNull() !== it) out += it }; at += speed }
        return out
    }

    @Test fun `a road full of bumps shows one distance, for the whole run`() {
        val d = drive(signs(bumps = (0 until 20).map { 1000.0 + it * 90.0 }), 13.4, 4000.0)
        assertEquals(1, d.size); assertEquals(1000.0, d[0].off, 0.1); assertEquals(1710.0, d[0].run, 0.1)
    }

    @Test fun `one bump alone has no length`() = assertEquals(0.0, drive(signs(bumps = listOf(1000.0)), 13.4, 2000.0).single().run, 0.0)

    @Test fun `a stop sign among bumps still gets its distance`() =
        assertEquals(listOf("bump", "stop", "give"), drive(signs(stops = listOf(1200.0), gives = listOf(1500.0), bumps = listOf(1000.0, 1100.0, 1250.0, 1350.0)), 9.0, 2000.0).map { it.kind })

    @Test fun `only the nearest, only when close, and gone once passed`() {
        val n = signs(stops = listOf(500.0, 560.0))
        assertNull(n.next(300.0, 10.0))
        assertEquals(500.0, n.next(420.0, 10.0)!!.off, 0.0)
        assertEquals(560.0, n.next(495.0, 10.0)!!.off, 0.0)
        // your position slips back a little: the one you've passed stays gone
        assertEquals(560.0, n.next(488.0, 10.0)!!.off, 0.0)
        assertNull(n.next(600.0, 10.0))
        assertEquals(500.0, n.next(430.0, 10.0)!!.off, 0.0)
    }

    @Test fun `it only counts down`() {
        val n = signs(stops = listOf(500.0))
        n.next(440.0, 5.0); assertEquals(60.0, n.metres, 0.01)
        n.next(437.0, 5.0); assertEquals(60.0, n.metres, 0.01)
        n.next(450.0, 5.0); assertEquals(50.0, n.metres, 0.01)
    }

    @Test fun `the distance is there by the time the chime sounds`() {
        for (mph in 5..80 step 5) assertTrue(NextSign.reach(mph * 0.44704) >= BumpWarn.lead(mph * 0.44704))
    }

    @Test fun `steps of ten`() {
        assertEquals("120 m", NextSign.label(123.0, false, false)); assertEquals("10 m", NextSign.label(8.5, false, false))
        assertEquals("130 yd", NextSign.label(120.0, true, true)); assertEquals("400 ft", NextSign.label(120.0, true, false))
    }

    @Test fun `every language has the words`() {
        for (c in "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" "))
            assertTrue(c, "{0}" in I18nNextSign.rows(c).single().second)
    }

    @Test fun `signs are drawn from half a mile before them until just past`() {
        org.junit.Assert.assertTrue(NextSign.inSight(800.0)); org.junit.Assert.assertTrue(NextSign.inSight(-10.0))
        org.junit.Assert.assertFalse(NextSign.inSight(900.0)); org.junit.Assert.assertFalse(NextSign.inSight(-40.0))
    }
}
