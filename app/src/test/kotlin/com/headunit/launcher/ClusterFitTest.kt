package com.headunit.launcher

import com.headunit.launcher.car.ClusterFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Your arrow on the driver's display: big enough to see on any of them, and never most of a small one. */
class ClusterFitTest {
    @Test fun usualDisplay() = assertEquals(62.4f, ClusterFit.arrowDp(800f, 480f, 100), 0.1f)

    @Test fun smallAndBigDisplays() {
        assertTrue(ClusterFit.arrowDp(480f, 240f, 100) in 38f..60f)
        assertTrue(ClusterFit.arrowDp(1920f, 1080f, 100) in 80f..110f)
    }

    @Test fun theSettingIsKeptInItsRange() {
        assertEquals(ClusterFit.arrowDp(800f, 480f, 200), ClusterFit.arrowDp(800f, 480f, 900), 0.01f)
        assertEquals(ClusterFit.arrowDp(800f, 480f, 50), ClusterFit.arrowDp(800f, 480f, 0), 0.01f)
    }
}
