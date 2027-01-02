package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NameLineTest {
    private fun y(under: Float, h: Float = 40f, was: Boolean = false) = ScreenFit.nameOnLine(696f, h, under, 720f, 6f, was)

    @Test fun sameBottomWhateverTheModelOrLines() {
        assertEquals(656f, y(600f), 0f); assertEquals(656f, y(640f), 0f)
        assertEquals(696f, y(580f, 70f) + 70f, 0f)
    }
    @Test fun neverOnTopOfTheArrowNorFarUnderIt() { assertTrue(y(660f).isNaN()); assertTrue(y(300f).isNaN()); assertTrue(ScreenFit.nameOnLine(Float.NaN, 40f, 600f, 720f, 6f, false).isNaN()) }
    @Test fun staysOnceThere() { assertEquals(656f, y(660f, was = true), 0f); assertTrue(y(665f, was = true).isNaN()) }
    @Test fun reportLevelWithTheTurnCard() {
        assertEquals(24f, ScreenFit.levelWith(6f, 24f), 0f); assertEquals(6f, ScreenFit.levelWith(6f, 80f), 0f)
        assertEquals(14f, ScreenFit.levelWith(14f, 12f), 0f); assertEquals(14f, ScreenFit.levelWith(14f, Float.NaN), 0f)
    }
}
