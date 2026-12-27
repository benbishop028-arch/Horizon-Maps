package com.headunit.launcher

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class PeopleAndDatesTest {
    private fun e(n: String, a: String = "1 Elm Road") = ContactPlaces.Entry(n, a, "")
    private val all = listOf(e("Andy Smith"), e("Sandy Andrews"), e("Mandy Jones"), e("José Núñez"), e("王小明"))
    private fun hits(q: String) = ContactPlaces.match(all, q).map { it.name }

    @Test fun namesByTheirStart() {
        assertEquals(listOf("Andy Smith", "Sandy Andrews"), hits("and"))
        assertEquals(listOf("Andy Smith"), hits("smith an"))
        assertEquals(listOf("José Núñez"), hits("jose nun"))
        assertEquals(listOf("王小明"), hits("王小"))
        assertTrue(hits("a").isEmpty()); assertTrue(hits("smith smith").isEmpty()); assertTrue(hits("  ").isEmpty())
    }

    @Test fun addressOnOneLine() {
        assertEquals("12 Elm Road, Sampletown, AB1 2CD", ContactPlaces.oneLine("12 Elm Road,\nSampletown\n\nAB1 2CD "))
        assertEquals("", ContactPlaces.oneLine(null))
    }

    @Test fun onlyTheRightPlaceCounts() {
        val at = LL(51.0, -1.0)
        val a = "12 Elm Road, Sampletown, AB1 2CD"
        assertTrue(AddressSpots.fits(a, Place("12 Elm Road", "Sampletown AB1 2CD, United Kingdom", at)))
        assertTrue(AddressSpots.fits(a, Place("Elm Rd", "Sampletown", at)))
        assertFalse(AddressSpots.fits(a, Place("Elm Road", "Othertown, United Kingdom", at)))
        assertFalse(AddressSpots.fits(a, Place("The Red Lion", "Sampletown", at)))
        assertTrue(AddressSpots.fits("Hauptstraße 5, Köln", Place("Hauptstrasse 5", "Köln, Deutschland", at)))
        assertTrue(AddressSpots.fits("東京都千代田区丸の内1丁目", Place("丸の内", "千代田区, 日本", at)))
        assertFalse(AddressSpots.fits("", Place("Elm Road", "", at)))
    }

    @Test fun theNextAppointmentSomewhere() {
        val now = 1_000_000_000_000L; val h = 3600_000L
        fun ev(t: String, inH: Double, w: String, allDay: Boolean = false, off: Boolean = false) = CalendarNext.Event(t, now + (inH * h).toLong(), w, allDay, off)
        val l = CalendarNext.pick(listOf(ev("Later", 2.5, "3 High Street"), ev("Dentist", 1.0, "3 High Street, Sampletown"), ev("Call", 0.5, "https://zoom.us/j/1"),
            ev("Tomorrow", 20.0, "3 High Street"), ev("Holiday", 1.0, "Sampletown", allDay = true), ev("Declined", 1.0, "3 High Street", off = true), ev("Started", -0.1, "3 High Street")), now)
        assertEquals(listOf("Dentist", "Later"), l.map { it.title })
    }

    @Test fun placesAndNotRooms() {
        for (s in listOf("3 High Street", "General Hospital", "Meeting Room 2, 5 Long Road, Sampletown", "東京都千代田区")) assertTrue(s, CalendarNext.isPlace(s))
        for (s in listOf("", "TBC", "Room 3", "Meeting room 4", "Microsoft Teams Meeting", "Google Meet", "www.example.com", "12345", "Office")) assertFalse(s, CalendarNext.isPlace(s))
    }

    @Test fun whenToLeave() {
        assertEquals(0L, CalendarNext.leaveBy(100L, -1))
        assertEquals(3_600_000L - 23 * 60_000L, CalendarNext.leaveBy(3_600_000L, 18))
    }

    @Test fun aContactIsNeverAShop() {
        assertNotNull(Logos.domainFor(Place("Shell", "", LL(0.0, 0.0))))
        assertNull(Logos.domainFor(Place("Shell", "", LL(0.0, 0.0), ContactPlaces.MARK + "1 Elm Road")))
    }

    /** Google Play wants its picker used, not the contacts permission. */
    @Test fun contactsPermissionOnlyOnGitHub() {
        assertTrue("READ_CONTACTS" in File("src/public/AndroidManifest.xml").readText())
        assertFalse("READ_CONTACTS" in File("src/main/AndroidManifest.xml").readText())
        assertFalse("READ_CONTACTS" in File("src/play/AndroidManifest.xml").readText())
    }
}
