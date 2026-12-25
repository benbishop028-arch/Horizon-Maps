package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YardsTest {
    @After fun back() { Geo.yards = false }

    @Test fun shortDistancesInYards() {
        Geo.yards = true
        assertEquals("300 yd", Geo.fmtDist(300 * 0.9144, true))
        assertEquals("100 yd", Geo.fmtDist(97 * 0.9144, true))
        assertEquals("20 yd", Geo.fmtDist(18.0, true))
        assertEquals("400 yd", Geo.fmtDist(424 * 0.9144, true))
        assertEquals("0.3 mi", Geo.fmtDist(450 * 0.9144, true))
        assertEquals("200 yards", Geo.spoken(200 * 0.9144, true))
        assertEquals("50 yards", Geo.spoken(15.0, true))
        assertEquals("300 m", Geo.fmtDist(300.0, false))   // kilometres are left alone
    }

    @Test fun feetStayAsTheyWere() {
        assertEquals("500 ft", Geo.fmtDist(500 / 3.28084, true))
        assertEquals("0.1 mi", Geo.fmtDist(200 * 0.9144, true))
    }

    @Test fun everyLanguageHasYards() {
        for (c in listOf("nl", "zhs", "ptbr", "sq", "ar", "te")) { assertEquals(2, I18nYards.rows(c).size); assertTrue("{0}" in I18nYards.rows(c)[1].second) }
    }
}
