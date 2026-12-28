package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The car screen's turn and trip cards kept off each other, and nothing on the trip card cut off (lucslav #662). */
class TripCardSizeTest {
    @Test fun cardsThatFitStayAsTheyAre() { assertEquals(1f, ScreenFit.squeeze(1f, 280f, 300f), 0f); assertEquals(0.8f, ScreenFit.squeeze(0.8f, 280f, 300f), 0f) }
    @Test fun cardsTooTallTogetherGetSmallerButNotTiny() {
        val k = ScreenFit.squeeze(1f, 360f, 300f)
        assertTrue(360f * k < 300f); assertEquals(0.6f, ScreenFit.squeeze(1f, 2000f, 300f), 0f); assertEquals(1f, ScreenFit.squeeze(1f, 300f, 0f), 0f)
    }
    @Test fun figuresShrinkToFitAndSettle() {
        var fit = 1f
        repeat(6) { fit = ScreenFit.tripFit(fit, 0.83f / fit) }
        assertEquals(0.8f, fit, 0.001f)
        // a digit more or less doesn't resize it
        assertEquals(0.8f, ScreenFit.tripFit(0.8f, 0.86f / 0.8f), 0.001f)
        // room again: back to full size
        assertEquals(1f, ScreenFit.tripFit(0.8f, 1.6f), 0.001f)
    }
}
