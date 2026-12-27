package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which way the traffic lights round you face with no route (#749). */
class SignalFacingTest {
    @Test fun aOneWayRoadsLightFacesItsOwnTrafficWhereverYouAre() {
        // (the far side of a dual carriageway runs south; you come from the south, heading north)
        assertEquals(180.0, SignalFacing.dir(180.0, true, 0.0), 0.0)
        assertEquals(0.0, SignalFacing.dir(0.0, true, 0.0), 0.0)
        assertEquals(90.0, SignalFacing.dir(90.0, true, null), 0.0)
    }

    @Test fun aTwoWayRoadsLightFacesYouWhicheverWayTheRoadIsDrawn() {
        assertEquals(0.0, SignalFacing.dir(180.0, false, 10.0), 0.0)
        assertEquals(0.0, SignalFacing.dir(0.0, false, 350.0), 0.0)
        assertEquals(45.0, SignalFacing.dir(45.0, false, null), 0.0)
    }
}
