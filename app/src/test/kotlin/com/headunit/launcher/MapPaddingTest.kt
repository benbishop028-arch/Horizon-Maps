package com.headunit.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The 3D buildings are drawn round the same middle as the map under them. */
class MapPaddingTest {
    @Test fun middleMovesByTheShareOfTheView() {
        // the arrow kept low: 760 px more padding above than below on a view 2160 px high
        assertArrayEquals(doubleArrayOf(0.0, 760.0 / 2160), LandmarkLayer.padShare(doubleArrayOf(0.0, 760.0, 0.0, 0.0), 1080, 2160)!!, 1e-9)
        assertArrayEquals(doubleArrayOf(0.25, -0.1), LandmarkLayer.padShare(doubleArrayOf(300.0, 0.0, 30.0, 216.0), 1080, 2160)!!, 1e-9)
    }

    @Test fun nothingToMoveBy() {
        assertNull(LandmarkLayer.padShare(null, 1080, 2160))
        assertNull(LandmarkLayer.padShare(doubleArrayOf(0.0, 10.0, 0.0, 0.0), 0, 0))
    }
}
