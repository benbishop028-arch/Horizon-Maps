package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** Searching for an area to download: countries and islands inside a bigger area lead to it. */
class PackSearchTest {
    private fun ids(q: String, l: String = "en") = PackRegions.find(q, java.util.Locale(l)).map { it.first.id }

    @Test fun anIslandLeadsToTheAreaThatHasIt() {
        for (q in listOf("Curaçao", "curacao", "Aruba", "Bonaire", "Barbados", "Saint Lucia", "st lucia", "Trinidad", "Sint Maarten", "cayman", "caribbean")) assertEquals(q, listOf("central-america"), ids(q))
        assertEquals("Curaçao", PackRegions.find("curac").single().second)
        for ((q, id) in listOf("Qatar" to "gcc-states", "Kuwait" to "gcc-states", "Gambia" to "senegal-and-gambia", "Hong Kong" to "china", "Haiti" to "haiti-and-domrep", "Jersey" to "guernsey-jersey"))
            assertTrue(q, id in ids(q))
    }
    @Test fun whatWasFoundBeforeStillIs() {
        for ((q, id) in listOf("France" to "france", "Texas" to "us-texas", "Bavaria" to "germany-bayern", "Bayern" to "germany-bayern", "Kent" to "united-kingdom-england-kent", "singapore" to "singapore", "réunion" to "france-reunion", "reunion" to "france-reunion", "Africa" to "kenya"))
            assertTrue(q, id in ids(q))
        assertEquals("", PackRegions.find("France").first { it.first.id == "france" }.second)
        assertTrue(ids("zzzz").isEmpty()); assertTrue(ids(" ").isEmpty())
        // a US search isn't every state
        assertTrue(ids("texas").size == 1)
    }
    @Test fun countriesAreFoundInTheAppsOwnLanguage() { assertEquals(listOf("germany"), ids("Duitsland", "nl")); assertTrue("spain" in ids("Espagne", "fr")) }
    @Test fun whereYouAreSuggestsTheAreaThatHasIt() {
        assertEquals("central-america", PackRegions.suggestFor("CW")!!.id); assertEquals("gcc-states", PackRegions.suggestFor("qa")!!.id)
        assertEquals("singapore", PackRegions.suggestFor("SG")!!.id); assertEquals("ew", PackRegions.suggestFor("GB")!!.id); assertNull(PackRegions.suggestFor("US")); assertNull(PackRegions.suggestFor("ZZ"))
    }
}
