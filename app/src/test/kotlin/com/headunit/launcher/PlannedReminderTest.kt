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
        assertFalse(PlannedReminder.due(p, leave - 10 * 60_000L, emptySet()))
        assertTrue(PlannedReminder.due(p, leave - 5 * 60_000L, emptySet())); assertTrue(PlannedReminder.due(p, leave + 60_000L, emptySet()))
        assertFalse(PlannedReminder.due(p, leave, setOf(p.id))); assertFalse(PlannedReminder.due(p, leave + PlannedReminder.KEEP_MS, emptySet()))
        assertFalse(PlannedReminder.due(trip(by = leave + 3_600_000L), leave, emptySet()))
    }

    @Test fun severalTripsAreKeptAndRemindedInTurn() {
        fun t(id: Long, at: Long, by: Long = 0L) = NavEngine.PlannedTrip(Place("P$id", "", LL(50.0, -1.0)), by, at, id = id)
        val list = listOf(t(1, leave + 7_200_000L), t(2, leave), t(3, leave - 60_000L, by = leave + 60_000L))
        val back = PlannedReminder.readAll(PlannedReminder.writeAll(list))
        assertEquals(listOf(3L, 2L, 1L), back.map { it.id })
        val now = leave - 3_600_000L
        assertEquals(2L, PlannedReminder.next(back, now, emptySet())!!.id)
        assertEquals(1L, PlannedReminder.next(back, now, setOf(2L))!!.id)
        assertEquals(1L, PlannedReminder.next(back, leave + 1, emptySet())!!.id)
        assertNull(PlannedReminder.next(back, now, setOf(1L, 2L)))
        assertTrue(PlannedReminder.readAll("[]").isEmpty()); assertTrue(PlannedReminder.readAll("").isEmpty()); assertTrue(PlannedReminder.readAll("{}").isEmpty())
        assertEquals(1, PlannedReminder.readAll(PlannedReminder.write(trip())).size)
    }
}
