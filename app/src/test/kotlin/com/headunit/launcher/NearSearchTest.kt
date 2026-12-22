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
}
