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
}
