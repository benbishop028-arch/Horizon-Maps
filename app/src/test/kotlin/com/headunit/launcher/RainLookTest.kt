package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RainLookTest {
    @Test fun heavyRainHasMoreDropsAndASlowDeviceFewer() {
        for (asp in listOf(0.45f, 1.71f, 1.78f, 2.2f)) {
            val light = RainLook.count(false, true, asp); val heavy = RainLook.count(true, true, asp)
            assertTrue("$asp $light $heavy", heavy >= light * 1.55 && heavy <= RainLook.MAX)
            assertEquals(heavy * 0.75, RainLook.count(true, false, asp).toDouble(), 1.0)
        }
        // (never more points than were made, however wide the screen)
        assertEquals(RainLook.MAX, RainLook.count(true, true, 9f))
    }
    @Test fun mostDropsAreSmallAndAFewComeClose() {
        val b = (0..1000).map { RainLook.near(it / 1000f) }.sorted()
        assertEquals(1.0f, b[500], 0.02f); assertEquals(1.33f, b[750], 0.08f); assertEquals(2.0f, b[900], 0.1f)
        assertTrue(b.first() > 0.7f && b.last() in 3f..3.5f)
    }
    @Test fun anUprightPhoneIsNotLeftWithOnlyAFewDrops() { assertTrue(RainLook.count(false, true, 0.46f) > 500) }
    @Test fun onlyTheGlassyDropsLookAtTheMapBehind() { assertFalse("texture2D" in RainLook.FS); assertTrue("texture2D" in RainLook.FS_GLASS) }

    @Test fun maliChipsGetPlainDrops() {
        org.junit.Assert.assertTrue(RainLook.plainOnly("Mali-G68 MC4"))
        org.junit.Assert.assertFalse(RainLook.plainOnly("Adreno (TM) 740"))
        org.junit.Assert.assertFalse(RainLook.plainOnly(null))
    }
}
