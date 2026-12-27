package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class SpeedCamsTest {
    // (the same file cameras_test.py makes: .github/scripts/cameras/sample.txt)
    private val raw = java.util.Base64.getDecoder().decode("SENBTQEAAAAE/8xF0AB+RDgAA+QYAAAnEADmtoAAA5X4//+x4P//2PD/////AV4ALQABAQA=")
    private val l = SpeedCams.read(ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(raw) } }.toByteArray())

    @Test fun readsTheListTheBuilderMakes() {
        assertArrayEquals(intArrayOf(-3390000, 4885000, 5140000, 5150000), l.lat); assertArrayEquals(intArrayOf(15120000, 235000, -20000, -10000), l.lon)
        assertArrayEquals(shortArrayOf(-1, -1, 350, 45), l.dir)
    }

    @Test fun findsTheOnesInABoxWithWhatTheyCheck() {
        val a = SpeedCams.inside(l, 51.3, -1.0, 51.6, 1.0) { _, _ -> true }
        assertEquals(listOf(LL(51.4, -0.2), LL(51.5, -0.1)), a)
        assertTrue(Overpass.isRedLight(a[0])); assertFalse(Overpass.isRedLight(a[1])); assertEquals(45.0, Overpass.camDir[Overpass.camKey(a[1])]!!, 0.0)
        assertEquals(1, SpeedCams.inside(l, -34.0, 151.0, -33.0, 152.0) { _, _ -> true }.size)
        assertEquals(1, SpeedCams.inside(l, 51.3, -1.0, 51.6, 1.0) { y, _ -> y > 51.45 }.size)
        assertEquals(0, SpeedCams.inside(l, 60.0, -180.0, 90.0, 180.0) { _, _ -> true }.size)
    }

    @Test fun aBrokenFileIsRefused() {
        for (b in listOf(raw.copyOf(raw.size - 1), raw.copyOf(5), ByteArray(60))) assertThrows(java.io.IOException::class.java) { SpeedCams.parse(b) }
    }

    @Test fun aCameraFacingYouStillCounts() {
        // driving north: one pointing the way you go, one looking at you, one on a road across yours
        org.junit.Assert.assertEquals(listOf(1, 1, -1, -1, 0, 0), listOf(0.0, 340.0, 180.0, 200.0, 90.0, 270.0).map { SpeedCams.way(it, 0.0) })
        org.junit.Assert.assertEquals(listOf(1, -1, 0), listOf(10.0, 175.0, 80.0).map { SpeedCams.way(it, 350.0) })
    }

    @Test fun aCameraByTheOtherCarriagewayIsNotYours() {
        // a motorway running north on the west side and south on the east side, 20 m apart (a degree of longitude is about 69 km here)
        fun road(m: Double, up: Boolean, one: Int = 1) = TileRoads.Line("motorway", false, one, false, (m / 69_300.0).let { x -> if (up) doubleArrayOf(x, 51.49, x, 51.51) else doubleArrayOf(x, 51.51, x, 51.49) })
        val both = listOf(road(0.0, true), road(20.0, false))
        fun side(m: Double, h: Double, l: List<TileRoads.Line> = both) = CamRoads.side(CamRoads.near(LL(51.5, m / 69_300.0), l), h)
        assertEquals(CamRoads.Side.YOURS, side(-6.0, 0.0)); assertEquals(CamRoads.Side.OTHERS, side(-6.0, 180.0))
        assertEquals(CamRoads.Side.OTHERS, side(26.0, 5.0)); assertEquals(CamRoads.Side.YOURS, side(26.0, 185.0))
        // between the two, or on an ordinary two-way road, the roads can't say
        assertEquals(CamRoads.Side.UNKNOWN, side(10.0, 0.0)); assertEquals(CamRoads.Side.UNKNOWN, side(3.0, 0.0, listOf(road(0.0, true, 0))))
        // drawn the other way round and marked so
        assertEquals(CamRoads.Side.YOURS, side(-6.0, 0.0, listOf(road(0.0, false, -1))))
    }

    @Test fun onAnOrdinaryRoadTheCountrysWayOfMappingDecides() {
        assertEquals(listOf(false, true, true, false, true, true, false), listOf(SpeedCams.checks(0.0, 0.0, "DE"), SpeedCams.checks(180.0, 0.0, "DE"), SpeedCams.checks(0.0, 0.0, "ES"),
            SpeedCams.checks(180.0, 0.0, "ES"), SpeedCams.checks(0.0, 0.0, "GB"), SpeedCams.checks(180.0, 0.0, "GB"), SpeedCams.checks(90.0, 0.0, "GB")))
    }
}
