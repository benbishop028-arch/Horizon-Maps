package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreetEndsTest {
    // two streets running east to west: the house (at 51, 0) is on Acacia Avenue, 60 m north, but Back Lane is only 20 m south
    private val m = 1.0 / 111_320.0
    private fun row(north: Double) = doubleArrayOf(-0.002, 51 + north * m, 0.002, 51 + north * m)
    private val house = LL(51.0, 0.0)
    private val own = StreetEnds.Street(listOf("Acacia Avenue"), row(60.0)); private val back = StreetEnds.Street(listOf("Back Lane"), row(-20.0))
    private val all = listOf(back, own)

    @Test fun namesMatchHoweverTheyAreWritten() {
        for ((a, b) in listOf("St. John's Rd" to "Saint Johns Road", "High St" to "High Street", "Hauptstr. " to "Hauptstraße", "Haupt Straße" to "Hauptstrasse",
                "C. Mayor" to "Calle Mayor", "Rue de l’Église" to "rue de l'eglise", "N Main St" to "North Main Street", "ул. Ленина" to "ул Ленина", "中山路" to "中山路"))
            assertEquals(StreetEnds.key(a), StreetEnds.key(b))
        assertTrue(StreetEnds.key("Church Lane") != StreetEnds.key("Church Close"))
    }

    @Test fun theRouteEndsOnTheAddressesOwnStreet() {
        val n = StreetEnds.on(house, "Acacia Ave", all)!!
        assertEquals(60.0, n.metres, 0.5); assertTrue(n.at.lat > 51.0)
        assertNull(StreetEnds.on(house, "Elm Road", all)); assertNull(StreetEnds.on(LL(51.01, 0.0), "Acacia Avenue", all)); assertNull(StreetEnds.on(house, "", all))
        // (a street known by two names)
        assertNotNull(StreetEnds.on(house, "Leoforos Athinon", listOf(StreetEnds.Street(listOf("Λεωφόρος Αθηνών", "Leoforos Athinon"), row(30.0)))))
    }

    @Test fun aTripStartsOnTheHousesOwnStreet() {
        val roads = listOf(row(60.0), row(-20.0))
        assertEquals(60.0, Geo.dist(house, StreetEnds.start(house, "Acacia Avenue", all, roads)!!), 1.0)
        // already out on the other road: that is where you are
        assertNull(StreetEnds.start(LL(51 - 18 * m, 0.0), "Acacia Avenue", all, roads))
        // on the street already
        assertNull(StreetEnds.start(LL(51 + 57 * m, 0.0), "Acacia Avenue", all, roads))
        assertNull(StreetEnds.start(house, "Elm Road", all, roads))
    }

    @Test fun addressesGiveTheirStreet() {
        assertEquals("Acacia Avenue", Overpass.streetOf("28 Acacia Avenue")); assertEquals("Hauptstraße", Overpass.streetOf("Hauptstraße 12"))
        assertEquals("Calle Mayor", Overpass.streetOf("Calle Mayor, 12")); assertNull(Overpass.streetOf("Tesco Extra"))
    }
}
