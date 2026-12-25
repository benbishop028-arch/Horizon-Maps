package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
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

    @Test fun tollIsPlacedInItsCountry() {
        val s = listOf(TollPolicy.Sec("COUNTRY", 0, 100, "GBR"), TollPolicy.Sec("COUNTRY", 100, 300, "FRA"), TollPolicy.Sec("COUNTRY", 300, 400, "ESP"),
            TollPolicy.Sec("TOLL", 150, 250, ""))
        assertEquals(setOf("FR"), TollPolicy.countries(s))
    }

    @Test fun tollAcrossABorderCountsForBothAndTouchingDoesNot() {
        val lands = listOf(TollPolicy.Sec("COUNTRY", 0, 100, "FRA"), TollPolicy.Sec("COUNTRY", 100, 200, "ESP"))
        assertEquals(setOf("FR", "ES"), TollPolicy.countries(lands + TollPolicy.Sec("TOLL", 50, 150, "")))
        assertEquals(setOf("FR"), TollPolicy.countries(lands + TollPolicy.Sec("TOLL", 50, 100, "")))
    }

    @Test fun vignetteSaysItsOwnCountryAndNoTollsGiveNone() {
        assertEquals(setOf("AT"), TollPolicy.countries(listOf(TollPolicy.Sec("TOLL_VIGNETTE", 0, 10, "AUT"))))
        assertEquals(emptySet<String>(), TollPolicy.countries(listOf(TollPolicy.Sec("COUNTRY", 0, 10, "FRA"), TollPolicy.Sec("TUNNEL", 1, 3, ""))))
    }
}
