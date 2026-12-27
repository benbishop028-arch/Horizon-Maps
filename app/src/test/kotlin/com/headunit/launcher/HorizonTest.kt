package com.headunit.launcher

import org.junit.Assert.assertTrue
import org.junit.Test

/** A place behind the camera comes out above the horizon, one in front of it below (#754). */
class HorizonTest {
    /** Where a spot [ahead] of the middle of the map (in map pixels, behind it when negative) falls on a screen [h] high, and whether it is in front of the camera. */
    private fun spot(ahead: Double, tilt: Double, h: Double, padY: Double): Pair<Double, Boolean> {
        val t = Math.toRadians(tilt); val d = 1.5 * h
        val depth = d + ahead * Math.sin(t)
        return (h / 2 + padY / 2 - d * ahead * Math.cos(t) / depth) to (depth > 0)
    }

    @Test fun behindIsAboveAndInFrontIsBelow() {
        for (h in listOf(480.0, 1080.0, 2300.0)) for (pad in listOf(-300.0, 0.0, 600.0)) for (tilt in listOf(45.0, 60.0, 70.0, 80.0)) {
            val y = horizonY(h, pad, tilt)
            for (k in -400..400) {
                val (at, front) = spot(k * h / 50, tilt, h, pad)
                if (at.isInfinite() || at.isNaN()) continue
                if (front) assertTrue("in front $k at $tilt", at > y) else assertTrue("behind $k at $tilt", at < y)
            }
        }
    }
}
