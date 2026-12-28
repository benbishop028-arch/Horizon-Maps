package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class I18nDutchEvTest {
    @Test fun chargingAvailabilityAndPowerAreClear() {
        val nl = L.tableFor("nl")
        assertEquals("Bezetting onbekend", nl["No live info"])
        assertEquals("Actuele beschikbaarheid van laadpunten", nl["Live chargers"])
        assertEquals("Minimaal laadvermogen", nl["Charger speed"])
        assertEquals("Laadpunten onder dit vermogen worden verborgen. Laadpunten met onbekend vermogen blijven zichtbaar.",
            nl["Hide chargers slower than this. Chargers whose speed isn't known are still shown"])
    }

    @Test fun evSamplesAndFreeChargerCountsKeepTheirArguments() {
        val previous = if (L.us) "enus" else L.lang
        try {
            L.set("nl")
            assertEquals("0 van 2 vrij", L.t("{0} of {1} free", 0, 2))
            assertEquals("1 van 2 vrij", L.t("{0} of {1} free", 1, 2))
            assertEquals("Bezetting onbekend", L.t("No live info"))
            assertEquals("Gemeten trajecten: 1 · totale afstand: 5 km",
                L.t("Learned from {0} stretches of driving, {1} in all", 1, "5 km"))
            assertEquals("Gemeten trajecten: 12 · totale afstand: 60 km",
                L.t("Learned from {0} stretches of driving, {1} in all", 12, "60 km"))
            assertEquals("Geleerde verbruiksgegevens wissen", L.t("Forget what it learned"))
            L.set("en")
            assertEquals("0 of 2 free", L.t("{0} of {1} free", 0, 2))
        } finally {
            L.set(previous)
        }
    }
}
