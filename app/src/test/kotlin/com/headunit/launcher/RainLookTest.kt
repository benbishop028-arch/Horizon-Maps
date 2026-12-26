package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RainLookTest {
    @Test fun aDownpourIsHeavierOnEveryScreenAndASlowDeviceDrawsHalf() {
        for (asp in listOf(0.45f, 0.75f, 1.6f, 1.78f, 2.67f)) for (strong in listOf(true, false)) {
            val light = RainLook.count(false, strong, asp); val heavy = RainLook.count(true, strong, asp)
            assertTrue("$asp $light $heavy", heavy >= light * 1.9 && heavy <= RainLook.MAX)
            assertEquals(RainLook.count(true, true, asp) / 2.0, RainLook.count(true, false, asp).toDouble(), 1.0)
        }
        // a wide screen has more of them than a tall one, so it doesn't look thinner
        assertTrue(RainLook.count(false, true, 1.78f) >= 2 * RainLook.count(false, true, 0.45f))
    }
    @Test fun onlyTheGlassyDropsLookAtTheMapBehind() { assertFalse("texture2D" in RainLook.FS); assertTrue("texture2D" in RainLook.FS_GLASS) }
}
