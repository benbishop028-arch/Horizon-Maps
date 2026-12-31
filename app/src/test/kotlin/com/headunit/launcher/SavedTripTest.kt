package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SavedTripTest {
    @Test fun theLastRouteIsKeptForTwoDays() {
        val raw = SavedTrip.write(Place("Lyndhurst", "", LL(50.87, -1.57)), listOf(Place("Romsey", "", LL(50.99, -1.49))), "A337", 1_000_000_000L)
        val h = 3_600_000L
        val t = SavedTrip.read(raw, 1_000_000_000L + 47 * h, SavedTrip.LAST_MS)
        org.junit.Assert.assertEquals("Lyndhurst", t?.dest?.name); org.junit.Assert.assertEquals(1, t?.stops?.size)
        org.junit.Assert.assertNull(SavedTrip.read(raw, 1_000_000_000L + 49 * h, SavedTrip.LAST_MS))
        org.junit.Assert.assertNull(SavedTrip.read(raw, 1_000_000_000L + 47 * h))
    }

    private val hour = 3_600_000L

    @Test fun comesBackWithItsStops() {
        val raw = SavedTrip.write(Place("Garden Centre", "Long Road", LL(50.9, -1.4)), listOf(Place("Fuel", "", LL(50.8, -1.3))), "M27", 1000L)
        val t = SavedTrip.read(raw, 1000L + hour)!!
        assertEquals("Garden Centre", t.dest.name); assertEquals("Long Road", t.dest.sub); assertEquals(50.9, t.dest.pos.lat, 1e-9)
        assertEquals(listOf("Fuel"), t.stops.map { it.name }); assertEquals("M27", t.road); assertEquals(1000L, t.at)
    }

    @Test fun isForgottenAfterTwelveHours() {
        val raw = SavedTrip.write(Place("Garden Centre", "", LL(50.9, -1.4)), emptyList(), "", 1000L)
        assertNotNull(SavedTrip.read(raw, 1000L + 12 * hour)); assertNull(SavedTrip.read(raw, 1001L + 12 * hour))
        assertNull(SavedTrip.read("", 1000L)); assertNull(SavedTrip.read("{}", 1000L)); assertNull(SavedTrip.read("oops", 1000L))
    }
}
