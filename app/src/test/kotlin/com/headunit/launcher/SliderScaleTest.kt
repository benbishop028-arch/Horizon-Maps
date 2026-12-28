package com.headunit.launcher

import com.headunit.launcher.ui.SliderScale
import org.junit.Assert.assertEquals
import org.junit.Test

class SliderScaleTest {
    @Test fun theUsualButtonSizeReadsAHundredOnEveryScreen() {
        for (usual in listOf(100, 140)) {
            assertEquals(100, com.headunit.launcher.ui.ButtonSize.shown(usual, usual))
            assertEquals(70, com.headunit.launcher.ui.ButtonSize.stored(com.headunit.launcher.ui.ButtonSize.least(usual), usual))
            for (p in com.headunit.launcher.ui.ButtonSize.least(usual)..150 step 5) assertEquals(p, com.headunit.launcher.ui.ButtonSize.shown(com.headunit.launcher.ui.ButtonSize.stored(p, usual), usual))
        }
    }

    @Test fun aHundredIsInTheMiddleAndTheEndsStay() {
        for ((lo, hi) in listOf(70f to 150f, 80f to 200f, 40f to 300f)) {
            assertEquals(0.5f, SliderScale.place(100f, lo, hi), 1e-6f)
            assertEquals(lo, SliderScale.value(0f, lo, hi, 0), 1e-3f)
            assertEquals(100f, SliderScale.value(0.5f, lo, hi, 0), 1e-3f)
            assertEquals(hi, SliderScale.value(1f, lo, hi, 0), 1e-3f)
        }
        // in the slider's own steps: 70 to 150 in 15 steps goes by 5
        assertEquals(125f, SliderScale.value(0.76f, 70f, 150f, 15), 1e-3f)
    }
}
