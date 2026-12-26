package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RainLookTest {
    @Test fun heavyRainHasMoreDropsAndASlowDeviceFewer() {
        for (asp in listOf(0.45f, 1.71f, 1.78f, 2.2f)) {
            val light = RainLook.count(false, true, asp); val heavy = RainLook.count(true, true, asp)
            assertTrue("$asp $light $heavy", heavy >= light * 1.6 && heavy <= RainLook.MAX)
            assertEquals(heavy * 0.75, RainLook.count(true, false, asp).toDouble(), 1.0)
        }
        // (never more points than were made, however wide the screen)
        assertEquals(RainLook.MAX, RainLook.count(true, true, 9f))
    }
    @Test fun dropSizesAreSpreadAsInMapboxsOwnRain() {
        // (measured from a recording of it, against the middle drop: a quarter are at least 1.3 times as big, a tenth twice, a few many times)
        val b = (0..1000).map { RainLook.near(it / 1000f) }.sorted()
        assertEquals(1.0f, b[500], 0.02f); assertEquals(1.33f, b[750], 0.08f); assertEquals(2.0f, b[900], 0.1f); assertEquals(3.3f, b[970], 0.2f)
        assertTrue(b.first() > 0.7f && b.last() in 5f..6f)
    }
    @Test fun onlyTheGlassyDropsLookAtTheMapBehind() { assertFalse("texture2D" in RainLook.FS); assertTrue("texture2D" in RainLook.FS_GLASS) }
}
