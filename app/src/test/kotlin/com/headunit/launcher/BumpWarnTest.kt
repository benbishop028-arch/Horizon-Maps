package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BumpWarnTest {
    @Test fun `bumps close together are one run`() {
        val r = BumpWarn.runs(listOf(1000.0, 1080.0, 1300.0, 1304.0, 2000.0))
        assertEquals(2, r.size)
        assertEquals(1000.0, r[0].from, 0.1); assertEquals(1304.0, r[0].to, 0.1); assertEquals(3, r[0].count)
        assertEquals(1, r[1].count)
        assertTrue(BumpWarn.runs(emptyList()).isEmpty())
    }

    /** Drives along at a steady speed, a position a second, as the app does. */
    private fun drive(offs: List<Double>, speed: Double, from: Double = 0.0): List<Double> {
        val runs = BumpWarn.runs(offs); val said = HashSet<Double>(); val left = ArrayList<Double>()
        var at = from
        while (at < offs.last() + 500) { BumpWarn.due(runs, at, speed)?.let { if (said.add(it.from)) left += it.from - at }; at += speed }
        return left
    }

    @Test fun `a road full of bumps warns once, in good time`() {
        for (mph in listOf(20, 30, 40, 60)) {
            val sp = mph * 0.44704
            val w = drive((0 until 20).map { 1000.0 + it * 90.0 }, sp)
            assertEquals("$mph mph", 1, w.size)
            assertTrue("$mph mph: ${w[0]} m", w[0] / sp in 4.0..7.5)
        }
    }

    @Test fun `the next road's bumps get their own warning`() = assertEquals(2, drive(listOf(1000.0, 1080.0, 1700.0, 1780.0), 13.4).size)

    @Test fun `no warning when it is too late to be any use, or already among them`() {
        val runs = BumpWarn.runs(listOf(1000.0, 1100.0))
        assertNull(BumpWarn.due(runs, 985.0, 13.4))
        assertNull(BumpWarn.due(runs, 1050.0, 13.4))
        assertNull(BumpWarn.due(runs, 1200.0, 13.4))
    }

    @Test fun `every language has the new words`() {
        for (c in listOf("de", "zh", "sq", "ar", "ptbr")) { val r = I18nBumps.rows(c); assertEquals(2, r.size); assertTrue(r[0].second.contains("{0}")) }
    }

    @Test fun `each country's own sign`() {
        for (c in listOf("us", "IE", "AU", "MX")) assertTrue(c, BumpWarn.diamond(c))
        for (c in listOf("GB", "FR", "DE", "ZA", "")) assertFalse(c, BumpWarn.diamond(c))
    }

    @Test fun `only no way through asks for a wider look`() {
        assertTrue(OfflineRouter.noPath("No path could be found for input")); assertTrue(OfflineRouter.noPath("{\"code\":442}"))
        assertFalse(OfflineRouter.noPath("No suitable edges near location")); assertFalse(OfflineRouter.noPath(null))
    }
}
