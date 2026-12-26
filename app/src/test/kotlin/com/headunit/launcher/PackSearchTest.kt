package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** Searching for an area to download: countries and islands inside a bigger area lead to it. */
class PackSearchTest {
    private fun ids(q: String, l: String = "en") = PackRegions.find(q, java.util.Locale(l)).map { it.first.id }

    @Test fun anIslandLeadsToTheAreaThatHasIt() {
        for (q in listOf("Barbados", "Saint Lucia", "st lucia", "Trinidad", "cayman")) assertEquals(q, listOf("central-america"), ids(q))
        // the Dutch islands have a small area of their own, offered first
        for (q in listOf("Curaçao", "curacao", "Aruba", "Bonaire", "Sint Maarten", "saba", "Statia", "caribbean")) assertEquals(q, "dutch-caribbean", ids(q).first())
        assertEquals("Curaçao", PackRegions.find("curac").first { it.first.id == "central-america" }.second)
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
        assertEquals("dutch-caribbean", PackRegions.suggestFor("CW")!!.id); assertEquals("central-america", PackRegions.suggestFor("BB")!!.id)
        for ((la, lo) in listOf(12.52 to -69.98, 12.11 to -68.93, 12.15 to -68.27, 18.03 to -63.05, 17.63 to -63.24, 17.48 to -62.98)) assertTrue("$la", PackRegions.inDutchCaribbean(LL(la, lo)))
        for ((la, lo) in listOf(12.0 to -70.0, 18.0 to -66.6, 13.1 to -59.6, 52.1 to 5.1)) assertFalse("$la", PackRegions.inDutchCaribbean(LL(la, lo)))
        assertEquals("cut/dutch-caribbean", PackRegions.byId("dutch-caribbean").path)
        assertEquals("gcc-states", PackRegions.suggestFor("qa")!!.id)
        assertEquals("singapore", PackRegions.suggestFor("SG")!!.id); assertEquals("ew", PackRegions.suggestFor("GB")!!.id); assertNull(PackRegions.suggestFor("US")); assertNull(PackRegions.suggestFor("ZZ"))
    }
}
