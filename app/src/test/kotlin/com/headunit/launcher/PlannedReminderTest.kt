package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannedReminderTest {
    private val leave = 1_800_000_000_000L
    private fun trip(by: Long = 0L) = NavEngine.PlannedTrip(Place("Beach", "Coast Road", LL(50.1, -1.2)), by, leave,
        listOf(Place("Café", "", LL(50.2, -1.3))), "A3", "Station")

    @Test fun aScheduledTripComesBackWithItsStopsRoadAndStart() {
        val p = PlannedReminder.read(PlannedReminder.write(trip()))!!
        assertTrue(p.scheduled); assertEquals("Beach", p.dest.name); assertEquals(leave, p.leaveBy)
        assertEquals(listOf("Café"), p.stops.map { it.name }); assertEquals("A3", p.road); assertEquals("Station", p.from)
    }

    @Test fun aTripSavedByAnEarlierVersionStillOpens() {
        val p = PlannedReminder.read("""{"n":"Beach","s":"","la":50.1,"lo":-1.2,"a":$leave,"l":${leave - 1000}}""")!!
        assertFalse(p.scheduled); assertTrue(p.stops.isEmpty()); assertEquals(leave, p.until)
        assertNull(PlannedReminder.read("{}")); assertNull(PlannedReminder.read("nonsense"))
    }

    @Test fun theNotificationShowsOnceAndOnlyRoundItsTime() {
        val p = trip()
        assertFalse(PlannedReminder.due(p, leave - 10 * 60_000L, ""))
        assertTrue(PlannedReminder.due(p, leave - 5 * 60_000L, "")); assertTrue(PlannedReminder.due(p, leave + 60_000L, ""))
        assertFalse(PlannedReminder.due(p, leave, leave.toString())); assertFalse(PlannedReminder.due(p, leave + PlannedReminder.KEEP_MS, ""))
        assertFalse(PlannedReminder.due(trip(by = leave + 3_600_000L), leave, "")); assertFalse(PlannedReminder.due(null, leave, ""))
    }
}
