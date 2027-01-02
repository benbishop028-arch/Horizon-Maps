package com.headunit.launcher

import com.headunit.launcher.ui.mainUnit
import com.headunit.launcher.ui.openToAll
import com.headunit.launcher.ui.pricePence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelSetupTest {
    @Test fun aPriceInCentsIsShownInEuros() {
        assertEquals("1.899", mainUnit("189.9", true, 10.0)); assertEquals("1.899", mainUnit("189,9", true, 10.0))
        assertEquals("1,899", mainUnit("1,899", true, 10.0)); assertEquals("0.28", mainUnit("28", true, 2.0)); assertEquals("", mainUnit("", true, 10.0))
        assertEquals("139.9", mainUnit("139.9", false, 10.0))
        // and it costs the same either way
        for (s in listOf("189.9", "28.5", "12")) assertEquals(pricePence(s, false)!!, pricePence(mainUnit(s, true, 10.0), false)!!, 1e-6)
        for (s in listOf("28", "79", "5.5")) assertEquals(pricePence(s, true)!!, pricePence(mainUnit(s, true, 2.0), true)!!, 1e-6)
    }

    @Test fun eachVehicleHasItsOwnFuel() {
        val l = listOf(Garage.Saved("1", "Golf", mapOf(PreferenceKeys.FUEL_TYPE to "B7")), Garage.Saved("2", "Kona", emptyMap()))
        val b = Garage.read(Garage.write(Garage.fuelled(l, "2", "EV")))
        assertEquals("B7", b[0].set[PreferenceKeys.FUEL_TYPE]); assertEquals("EV", b[1].set[PreferenceKeys.FUEL_TYPE])
    }

    @Test fun theInviteWaitsForEveryone() {
        assertFalse(openToAll("open\n")); assertFalse(openToAll("")); assertTrue(openToAll("open to everyone\n")); assertTrue("open to everyone".startsWith("open"))
    }
}
