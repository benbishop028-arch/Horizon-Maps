package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarScalePolicyTest {
    @Test fun requestedOverallScaleIsAppliedWhenTheScreenHasRoom() {
        val result = CarScalePolicy.resolve(150, 2000f, 1200f)
        assertEquals(1.5f, result.requested, 0.0001f)
        assertEquals(1.5f, result.effective, 0.0001f)
        assertEquals(300, result.maximumPercent)
    }

    @Test fun overallScaleIsCappedByTheAvailableScreen() {
        val result = CarScalePolicy.resolve(300, 500f, 250f)
        assertEquals(3f, result.requested, 0.0001f)
        assertEquals(2.5f, result.effective, 0.0001f)
        assertEquals(250, result.maximumPercent)
    }

    @Test fun sizesBelowNormalAreNotRaisedToTheFitCap() {
        val result = CarScalePolicy.resolve(70, 500f, 250f)
        assertEquals(0.7f, result.effective, 0.0001f)
        assertEquals(100, result.maximumPercent)
    }

    @Test fun requestedSizeIsClampedToSupportedRange() {
        assertEquals(0.4f, CarScalePolicy.resolve(10, 2000f, 1200f).requested, 0.0001f)
        assertEquals(3f, CarScalePolicy.resolve(500, 2000f, 1200f).requested, 0.0001f)
    }

    @Test fun widescreenAndLandscapeHeadUnitsKeepTheirSize() {
        assertEquals(1f, CarScalePolicy.shapeFactor(1920, 1080), 0.0001f)
        assertEquals(1f, CarScalePolicy.shapeFactor(800, 480), 0.0001f)
        assertEquals(1f, CarScalePolicy.shapeFactor(1024, 768), 0.0001f)
        // a tall 9:16 screen measures by its width, as before
        assertEquals(1f, CarScalePolicy.shapeFactor(1080, 1920), 0.0001f)
    }

    @Test fun squarerScreensGetSmallerCards() {
        // an upright, almost square car screen (#418)
        val upright = CarScalePolicy.shapeFactor(1024, 1200)
        assertTrue(upright in 0.75f..0.85f)
        assertEquals(0.75f, CarScalePolicy.shapeFactor(1000, 1000), 0.0001f)
        // easing back to no change by 4:3, with no jump
        val a = CarScalePolicy.shapeFactor(1100, 1000); val b = CarScalePolicy.shapeFactor(1110, 1000)
        assertTrue(a in 0.75f..1f && b >= a && b - a < 0.02f)
    }

    // ---- the automatic size (#681) ----

    @Test fun automaticSizeGoesOnTopOfOverallSize() {
        assertEquals(200, CarScalePolicy.requestedPercent(100, 2f))
        assertEquals(100, CarScalePolicy.requestedPercent(100, 1f))
        assertEquals(300, CarScalePolicy.requestedPercent(200, 2f))
        assertEquals(140, CarScalePolicy.userMaximum(285, 2f))
    }

    @Test fun anOldOverallSizeLooksTheSameAfterwards() {
        assertEquals(100, CarScalePolicy.convertOldSetting(200, 2f))
        assertEquals(75, CarScalePolicy.convertOldSetting(150, 2f))
        assertEquals(40, CarScalePolicy.convertOldSetting(40, 2f))
        assertEquals(150, CarScalePolicy.convertOldSetting(150, 1f))
    }

    @Test fun sizeChoicesFollowWhatFits() {
        assertEquals(listOf(80, 100, 135, 175), CarScalePolicy.presets(0))
        assertEquals(listOf(80, 100), CarScalePolicy.presets(100))
        assertEquals(listOf(80, 100, 120), CarScalePolicy.presets(120))
        assertEquals(listOf(80, 100, 200, 300), CarScalePolicy.presets(300))
        for (most in listOf(0) + (100..300 step 5)) {
            val p = CarScalePolicy.presets(most)
            assertTrue("$most: $p", p.size in 2..4 && p == p.sorted() && p.distinct() == p)
        }
    }
}
