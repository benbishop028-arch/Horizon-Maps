package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenReportsTest {
    private val now = 1_800_000_000_000L; private val h = 3600_000L

    @Test fun keptForADay() {
        val m = mapOf("dgt-1" to now - 2 * h, "dgt-2" to now - 25 * h, "abc" to now)
        assertEquals(setOf("dgt-1", "abc"), HiddenReports.parse(HiddenReports.text(m), now).keys)
        assertEquals(emptyMap<String, Long>(), HiddenReports.parse("", now)); assertEquals(emptyMap<String, Long>(), HiddenReports.parse("x\n12\n\n $now", now))
    }

    @Test fun onlyTheNewestHundred() {
        val back = HiddenReports.parse(HiddenReports.text((1..150).associate { "r$it" to now - (150 - it) }), now)
        assertEquals(100, back.size); assertEquals(true, "r150" in back && "r50" !in back)
    }
}
