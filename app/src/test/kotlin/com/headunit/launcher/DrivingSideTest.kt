package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class DrivingSideTest {
    @Test fun whichSideTrafficDrives() {
        assertTrue(LaneShapes.leftHand(51.5, -0.1)); assertTrue(LaneShapes.leftHand(13.75, 100.5)); assertTrue(LaneShapes.leftHand(18.79, 98.98))
        for ((la, lo) in listOf(52.2 to 21.0, 48.85 to 2.35, 50.7 to 7.1, 40.7 to -74.0, 11.55 to 104.92, 17.97 to 102.63, 23.13 to 113.26)) assertFalse("$la $lo", LaneShapes.leftHand(la, lo))
    }
}
