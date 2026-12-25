package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicParkingTest {
    private fun ok(vararg t: Pair<String, String>): Boolean { val m = mapOf(*t); return PublicParking.isPublic { m[it] ?: "" } }

    @Test fun publicOnesStay() {
        assertTrue(ok("name" to "West Quay Car Park"))
        assertTrue(ok("access" to "yes"))
        assertTrue(ok("fee" to "yes"))
        assertTrue(ok("parking" to "multi-storey"))
        assertTrue(ok("park_ride" to "bus"))
    }

    @Test fun privateOnesGo() {
        assertFalse(ok())                                              // no name, nothing known: a residents' court, nearly always
        assertFalse(ok("parking" to "surface", "capacity" to "12"))
        assertFalse(ok("name" to "West Quay Car Park", "access" to "private"))
        assertFalse(ok("name" to "Supermarket", "access" to "customers"))
        assertFalse(ok("name" to "Hospital Staff Car Park"))
        assertFalse(ok("name" to "Residents' Parking"))
        assertFalse(ok("name" to "Vehicle Holding Compound"))
        assertFalse(ok("parking" to "garage_boxes", "access" to "yes"))
    }
}
