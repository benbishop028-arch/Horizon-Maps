package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TollPolicyTest {
    @Test fun tomTomTollSectionsAreRecognised() {
        assertTrue(TollPolicy.isTollSection("TOLL"))
        assertTrue(TollPolicy.isTollSection("TOLL_VIGNETTE"))
        assertTrue(TollPolicy.isTollSection("toll"))
    }

    @Test fun otherSectionsAreNotTolls() {
        assertFalse(TollPolicy.isTollSection("TRAFFIC"))
        assertFalse(TollPolicy.isTollSection("MOTORWAY"))
        assertFalse(TollPolicy.isTollSection("TUNNEL"))
        assertFalse(TollPolicy.isTollSection(""))
    }

    @Test fun aDifferentTollFreeRoadNotFarSlowerIsOffered() {
        // 100 km in 60 min with tolls; 95 km in 75 min without
        assertTrue(TollPolicy.worthOffering(100_000.0, 3600.0, 95_000.0, 4500.0, false))
    }

    @Test fun aRouteThatStillHasTollsIsNotOffered() {
        assertFalse(TollPolicy.worthOffering(100_000.0, 3600.0, 95_000.0, 4500.0, true))
    }

    @Test fun theSameRoadIsNotOfferedTwice() {
        // under 1% longer and under 30 s apart: the same route
        assertFalse(TollPolicy.worthOffering(100_000.0, 3600.0, 100_500.0, 3620.0, false))
    }

    @Test fun aFarSlowerRouteIsNotOffered() {
        // more than twice the time plus 15 minutes
        assertFalse(TollPolicy.worthOffering(50_000.0, 1800.0, 60_000.0, 4600.0, false))
        assertTrue(TollPolicy.worthOffering(50_000.0, 1800.0, 60_000.0, 4500.0, false))
    }
}
