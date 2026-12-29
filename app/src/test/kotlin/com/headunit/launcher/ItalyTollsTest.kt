package com.headunit.launcher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItalyTollsTest {
    private val rates = ItalyTolls.read("""{"format": 1, "updated": "2026-12-29", "rates": {"flat": 0.08, "hills": 0.1, "free": 0},
        "roads": {"A1": [["hills", 44, 11, 45, 12], ["flat"]], "A9": [["?"]], "A56": [["free"]], "A7/A26": [["hills"]]},
        "flat": {"A56": 1.05}, "end_km": 0, "booths": [["Barrier", 43.5, 11.0, 1.4]]}""")!!

    /** A route due north along 11° E from [south], a point every [step] degrees (0.01 is 1.11 km). */
    private fun north(south: Double, points: Int, step: Double = 0.01, east: Double = 11.0) = List(points) { LL(south + it * step, east) }
    private fun metres(pts: List<LL>) = DoubleArray(pts.size).also { for (i in 1 until pts.size) it[i] = it[i - 1] + kotlin.math.abs(pts[i].lat - pts[i - 1].lat) * 111195.0 }
    private fun span(from: Int, to: Int, name: String = "") = ItalyTolls.Span(from, to, name)
    private fun cost(pts: List<LL>, tolls: List<ItalyTolls.Span>, signs: List<ItalyTolls.Span>, countries: List<ItalyTolls.Span> = listOf(span(0, maxOf(0, pts.lastIndex), "ITA")), with: ItalyTolls.Rates = rates) =
        ItalyTolls.cost(with, pts, metres(pts), tolls, countries, signs)

    @Test fun theFileInTheAppIsComplete() {
        val file = listOf("src/main/assets/tolls-it.json", "app/src/main/assets/tolls-it.json").map(::File).first { it.exists() }
        val real = ItalyTolls.read(file.readText())
        assertNotNull(real)
        for (road in listOf("A1", "A4", "A14", "A22", "SPV")) assertTrue(road, road in real!!.roads)
        // (each name written the way a sign is read, or it would never be found)
        for (road in real!!.roads.keys) assertEquals(road, ItalyTolls.roadOf(road))
        for (b in real.barriers) assertTrue("${b.at}", ItalyTolls.inItaly(b.at) && b.eur > 0.0)
    }

    @Test fun readsMotorwaysFromSigns() {
        assertEquals("A1", ItalyTolls.roadOf("A1"))
        assertEquals("A1", ItalyTolls.roadOf("A1dir"))
        assertEquals("A14", ItalyTolls.roadOf("a 14"))
        assertEquals("A7/A26", ItalyTolls.roadOf("A26/A7"))
        assertEquals("SPV", ItalyTolls.roadOf("SPV"))
        for (other in listOf("", "E35", "SS1", "RA3", "SPA1")) assertNull(other, ItalyTolls.roadOf(other))
    }

    @Test fun aFileFromTheFutureIsLeftAlone() {
        assertNull(ItalyTolls.read("""{"format": 2, "updated": "2030-01-01"}"""))
        assertNull(ItalyTolls.read("not a file"))
    }

    @Test fun kilometresTimesTheRoadsRate() {
        val pts = north(42.0, 101)   // 111.2 km at 0.08
        val c = cost(pts, listOf(span(0, 100)), listOf(span(0, 100, "A1")))!!
        assertEquals(8.9, c.eur, 0.001)
        assertFalse(c.part)
    }

    @Test fun theHillsCostMore() {
        val pts = north(44.1, 51)    // 55.6 km at 0.1
        assertEquals(5.6, cost(pts, listOf(span(0, 50)), listOf(span(0, 50, "A1")))!!.eur, 0.001)
    }

    @Test fun aSlipRoadCountsWithItsMotorway() {
        val pts = north(42.0, 101)
        assertEquals(8.9, cost(pts, listOf(span(0, 100)), listOf(span(3, 50, "A1"), span(60, 96, "A1")))!!.eur, 0.001)
    }

    @Test fun theStretchesOfOneTripCanBeInPieces() {
        val pts = north(42.0, 101)
        val pieces = listOf(span(0, 2), span(2, 50), span(50, 60), span(60, 96), span(96, 100))
        val c = cost(pts, pieces, listOf(span(2, 50, "A1"), span(60, 96, "A1")))!!
        assertEquals(8.9, c.eur, 0.001)
        assertFalse(c.part)
    }

    @Test fun barriersCountOnlyWhenGoneThrough() {
        val through = north(43.0, 101)
        val signs = listOf(span(0, 100, "A1"))
        assertEquals(8.9 + 1.4, cost(through, listOf(span(0, 100)), signs)!!.eur, 0.001)
        // (a road 800 m away, and one past it with the toll far behind)
        assertEquals(8.9, cost(north(43.0, 101, east = 11.01), listOf(span(0, 100)), signs)!!.eur, 0.001)
        assertEquals(0.9, cost(through, listOf(span(0, 10)), signs)!!.eur, 0.001)
    }

    @Test fun thereAndBackPaysTheBarrierTwice() {
        val pts = north(43.0, 101).let { it + it.reversed() }   // 222.4 km at 0.08
        val tolls = listOf(span(0, pts.lastIndex)); val signs = listOf(span(0, pts.lastIndex, "A1"))
        assertEquals(17.8 + 2.8, cost(pts, tolls, signs)!!.eur, 0.001)
        // (a tunnel's return ticket costs less than two single ones)
        val tunnel = ItalyTolls.read("""{"format": 1, "updated": "", "rates": {"flat": 0.08}, "roads": {"A1": [["flat"]]}, "flat": {}, "end_km": 0,
            "booths": [["Tunnel", 43.5, 11.0, 56.4, 70.4]]}""")!!
        assertEquals(17.8 + 70.4, cost(pts, tolls, signs, with = tunnel)!!.eur, 0.001)
        assertEquals(8.9 + 56.4, cost(north(43.0, 101), listOf(span(0, 100)), listOf(span(0, 100, "A1")), with = tunnel)!!.eur, 0.001)
    }

    @Test fun theBoothsAreCountedOnceATrip() {
        val far = ItalyTolls.Rates("", 10.0, rates.roads, emptyMap(), emptyList())
        val pts = north(42.0, 101)
        val signs = listOf(span(0, 100, "A1"))
        assertEquals(10.5, cost(pts, listOf(span(0, 100)), signs, with = far)!!.eur, 0.001)
        assertEquals(10.3, cost(pts, listOf(span(0, 50), span(52, 100)), signs, with = far)!!.eur, 0.001)   // 2.2 km apart: one trip
        assertEquals(11.2, cost(pts, listOf(span(0, 50), span(60, 100)), signs, with = far)!!.eur, 0.001)   // 11 km apart: two
        assertEquals(10.5, cost(pts, listOf(span(0, 60), span(40, 100)), signs, with = far)!!.eur, 0.001)   // overlapping: nothing twice
    }

    @Test fun aFixedAmountForTheWholeRoad() {
        val pts = north(40.8, 11)
        assertEquals(1.1, cost(pts, listOf(span(0, 3), span(5, 9)), listOf(span(0, 10, "A56")))!!.eur, 0.001)
        // (off it for 7.8 km and on again: paid again)
        assertEquals(2.1, cost(north(40.8, 21), listOf(span(0, 3), span(10, 14)), listOf(span(0, 20, "A56")))!!.eur, 0.001)
    }

    @Test fun saysWhenPartOfItIsNotKnown() {
        val pts = north(42.0, 101)
        val road = cost(pts, listOf(span(0, 100)), listOf(span(0, 50, "A1"), span(50, 100, "A9")))!!
        assertTrue(road.part); assertEquals(4.4, road.eur, 0.001)
        val abroad = cost(pts, listOf(span(0, 100)), listOf(span(0, 100, "A1")), listOf(span(0, 50, "ITA"), span(50, 100, "AUT")))!!
        assertTrue(abroad.part); assertEquals(4.4, abroad.eur, 0.001)
        val croatia = cost(pts, listOf(span(0, 100)), listOf(span(0, 100, "A1")), listOf(span(0, 100, "HRV")))!!
        assertTrue(croatia.part); assertEquals(0.0, croatia.eur, 0.001)
        val noSigns = cost(pts, listOf(span(0, 100)), emptyList())!!
        assertTrue(noSigns.part); assertEquals(0.0, noSigns.eur, 0.001)
    }

    @Test fun nothingWithoutTolls() {
        val pts = north(42.0, 11)
        assertNull(cost(pts, emptyList(), listOf(span(0, 10, "A1"))))
        assertNull(cost(pts, listOf(span(5, 5)), listOf(span(0, 10, "A1"))))
        assertNull(cost(emptyList(), listOf(span(0, 5)), emptyList()))
    }
}
