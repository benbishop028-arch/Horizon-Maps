package com.headunit.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A round car screen (a Mini's): the cards stay inside the circle, and clear of the car's own controls at the top (#763). */
class RoundScreenTest {
    @Test fun onlyASquareScreenIsTakenForRound() {
        assertTrue(ScreenFit.round(1080, 1080, "auto")); assertTrue(ScreenFit.round(1000, 960, "auto"))
        for ((w, h) in listOf(800 to 480, 1280 to 720, 1024 to 768, 1080 to 1920, 720 to 640, 0 to 0)) assertFalse("$w x $h", ScreenFit.round(w, h, "auto"))
        assertFalse(ScreenFit.round(1080, 1080, "off")); assertTrue(ScreenFit.round(1280, 720, "on"))
    }

    @Test fun cornersAreInsideTheCircle() {
        for (n in listOf(600, 800, 1080, 1300)) {
            val a = ScreenFit.insideCircle(n, n, 0, n / 10, n - n / 10, n)
            for (x in listOf(a[0], a[2])) for (y in listOf(a[1], a[3])) assertTrue(Math.hypot(x - n / 2.0, y - n / 2.0) <= n / 2.0)
            assertTrue(a[2] - a[0] > n * 0.6 && a[3] - a[1] > n * 0.55)
        }
    }

    @Test fun aSliverIsLeftAsItWas() = assertArrayEquals(intArrayOf(0, 0, 250, 1080), ScreenFit.insideCircle(1080, 1080, 0, 0, 250, 1080))

    @Test fun wideScreensOnlyMoveForMoreThanTheButtons() {
        assertEquals(12f, ScreenFit.wideTop(84f, 1f, 12f), 0f)
        assertEquals(0f, ScreenFit.wideTop(0f, 1f, 12f), 0f)
        assertEquals(74f, ScreenFit.wideTop(150f, 1f, 12f), 0f)
    }
}
