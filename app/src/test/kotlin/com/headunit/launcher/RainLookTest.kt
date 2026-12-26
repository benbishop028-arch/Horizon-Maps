package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RainLookTest {
    @Test fun heavyRainHasMoreDropsAndASlowDeviceFewer() {
        for ((w, h) in listOf(360f to 780f, 780f to 360f, 1024f to 600f, 1280f to 720f)) {
            val light = RainLook.count(false, true, w, h); val heavy = RainLook.count(true, true, w, h)
            assertTrue("$w $light $heavy", heavy >= light * 1.6 && heavy <= RainLook.MAX)
            assertEquals(heavy * 0.75, RainLook.count(true, false, w, h).toDouble(), 1.0)
        }
        // (never more points than were made, however big the screen)
        assertEquals(RainLook.MAX, RainLook.count(true, true, 4000f, 3000f))
    }
    @Test fun mostDropsAreFarOffAndAFewAreClose() {
        val b = (0..1000).map { RainLook.near(it / 1000f) }.sorted()
        assertEquals(1.0f, b[500], 0.02f); assertTrue(b.first() > 0.7f && b.last() < 8f && b[950] > 2f && b[900] < 2f)
    }
    @Test fun onlyTheGlassyDropsLookAtTheMapBehind() { assertFalse("texture2D" in RainLook.FS); assertTrue("texture2D" in RainLook.FS_GLASS) }
}
