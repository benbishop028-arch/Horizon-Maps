package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** How close the map may zoom in (#755). */
class CameraLimitsTest {
    /** The camera's height over the ground, in map pixels at zoom 0, for a screen [h] high. */
    private fun height(zoom: Double, tilt: Double, h: Double = 850.0) = 1.5 * h * Math.cos(Math.toRadians(tilt)) / Math.pow(2.0, zoom)

    @Test fun neverLowerThanAtTheLimit() {
        val least = height(MAX_ZOOM, 60.0)
        for (t in 0..80) assertTrue("tilt $t", height(zoomCap(t.toDouble()), t.toDouble()) >= least * 0.999)
        assertEquals(MAX_ZOOM, zoomCap(0.0), 1e-9); assertEquals(MAX_ZOOM, zoomCap(60.0), 1e-9)
        assertEquals(19.5, zoomCap(80.0), 0.05)
    }

    @Test fun theAutomaticZoomStillFits() { for (t in 0..80) assertTrue(zoomCap(t.toDouble()) > 19.3) }
}
