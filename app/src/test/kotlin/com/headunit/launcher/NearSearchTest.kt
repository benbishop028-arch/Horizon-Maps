package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class NearSearchTest {
    private val here = LL(40.0, -80.0)
    private fun shop(name: String, km: Double) = Place(name, "", LL(40.0 + km / 110.54, -80.0))

    @Test fun askedAgainOnlyWhenAllAreFar() {
        assertTrue(NearSearch.wanted(here, listOf(shop("Costco", 80.0), shop("Costco", 95.0)), true))
        assertFalse(NearSearch.wanted(here, listOf(shop("Costco", 80.0), shop("Costco", 3.0)), true))
        assertFalse(NearSearch.wanted(here, listOf(shop("Boston", 800.0)), false))
        assertFalse(NearSearch.wanted(null, listOf(shop("Costco", 80.0)), true))
    }

    @Test fun nearbyOnesFirstAndNotTwice() {
        val l = arrayListOf(shop("Costco", 80.0), shop("Costco", 20.0))
        NearSearch.merge(listOf(shop("Costco", 3.0), shop("Costco", 20.0)), l)
        assertEquals(3, l.size); assertTrue(Geo.dist(l[0].pos, here) < 4000)
    }

    @Test fun theBoxGoesWestSouthEastNorth() {
        val b = NearSearch.box(here).split(",").map { it.toDouble() }
        assertTrue(b[0] < -80.0 && b[2] > -80.0 && b[1] < 40.0 && b[3] > 40.0)
    }

    @Test fun aRoadOfThatNameRoundHere() {
        assertTrue(NearSearch.hasNear("church road", here, listOf(shop("Church Road", 200.0), shop("Church Road", 6.0))))
        assertFalse(NearSearch.hasNear("church road", here, listOf(shop("Church Road", 200.0), shop("Church Lane", 1.0))))
        assertFalse(NearSearch.hasNear("12 church road", here, emptyList()))
        assertTrue(NearSearch.hasNear("12 church road", here, listOf(shop("12 Church Road", 6.0))))
        // can't be told: no position, or a postcode
        assertTrue(NearSearch.hasNear("church road", null, emptyList())); assertTrue(NearSearch.hasNear("SO17 1BJ", here, emptyList()))
    }

    @Test fun aUkRoadHasNoPostcodeOfItsOwn() {
        assertTrue(OsmSearch.ukRoad("highway", "GB")); assertFalse(OsmSearch.ukRoad("place", "GB")); assertFalse(OsmSearch.ukRoad("highway", "DE"))
        assertEquals("Alderholt, Dorset, England, United Kingdom", OsmSearch.withoutUkPostcode("Alderholt, Dorset, England, SP6 3PT, United Kingdom"))
        assertEquals("Mitte, Berlin, 10117, Germany", OsmSearch.withoutUkPostcode("Mitte, Berlin, 10117, Germany"))
    }
}
