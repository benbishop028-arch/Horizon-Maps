package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The list of fuel brands to tick (#880). */
class FuelBrandListTest {
    @Test fun `yours come first, then the country's, each once`() {
        val l = FuelBrandList.shown(listOf("tango", "My Garage"), "nl", listOf("Shell Hoofdstraat", "Peut"))
        assertEquals(listOf("tango", "My Garage"), l.take(2))
        assertEquals(1, l.count { it.equals("tango", true) }); assertEquals(1, l.count { it == "Shell" }); assertTrue("Peut" in l)
        assertTrue(FuelBrandList.of("xx").isNotEmpty())
    }
    @Test fun `typing looks in every country's brands`() {
        assertTrue("Repsol" in FuelBrandList.shown(emptyList(), "NL", emptyList(), "reps"))
        assertFalse("Shell" in FuelBrandList.shown(emptyList(), "NL", emptyList(), "reps"))
    }
    @Test fun `a new brand can be added, one that's there can't`() {
        assertEquals("Joe Fuel", FuelBrandList.toAdd(" Joe, Fuel ".replace(", ", ","), emptyList()))
        assertNull(FuelBrandList.toAdd("shell", listOf("Shell"))); assertNull(FuelBrandList.toAdd(" , ", emptyList()))
    }
    @Test fun `ticking and unticking`() {
        assertEquals(listOf("Shell", "Esso"), FuelBrandList.flip(listOf("Shell"), "Esso")); assertEquals(listOf("Esso"), FuelBrandList.flip(listOf("Shell", "Esso"), "shell"))
    }
    @Test fun `a station's name gives its brand`() {
        assertEquals("Esso Express", FuelBrandList.inName("Esso Express Lille")); assertEquals("TotalEnergies", FuelBrandList.inName("TotalEnergies Relais"))
        assertNull(FuelBrandList.inName("Garage Jansen en Zonen Autobedrijf 24"))
    }
    /** A brand with a comma in it would come apart when it's saved. */
    @Test fun `every brand is kept as it is`() {
        for (c in listOf("GB", "NL", "DE", "FR", "IT", "US", "JP", "")) for (b in FuelBrandList.of(c)) assertEquals(listOf(b), FuelBrands.names(b))
    }
}
