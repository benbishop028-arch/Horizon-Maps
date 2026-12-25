package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HazardReachTest {
    @Test fun theHazardLineIsShorterInTownAndDoesntFlick() {
        assertTrue(RouteExtras.nearRadar(true, 13.0))
        assertTrue(RouteExtras.nearRadar(true, 20.0)); assertFalse(RouteExtras.nearRadar(false, 20.0))
        assertFalse(RouteExtras.nearRadar(true, 30.0)); assertTrue(RouteExtras.nearRadar(false, 10.0))
        assertEquals(1000.0, RouteExtras.radarReach(true, false), 0.0)
        assertEquals(805.0, RouteExtras.radarReach(true, true), 0.0)
    }
}
