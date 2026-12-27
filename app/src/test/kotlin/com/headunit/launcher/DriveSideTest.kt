package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DriveSideTest {
    /** A route file with junctions as (country found, marked as driving on the right, metres of nothing). */
    private fun tile(nodes: List<Pair<Int, Boolean>>, version: String = "3.9.1", lon: Float = -86.25f, lat: Float = 39.75f): ByteArray {
        val b = ByteBuffer.allocate(272 + nodes.size * 32 + 100).order(ByteOrder.LITTLE_ENDIAN)
        b.putLong(0, 2L); b.putFloat(8, lon); b.putFloat(12, lat)
        version.toByteArray().forEachIndexed { i, c -> b.put(16 + i, c) }
        b.putLong(40, nodes.size.toLong() or (7L shl 21))
        nodes.forEachIndexed { i, (admin, right) ->
            val o = 272 + i * 32
            b.putLong(o, 100_000L or (200_000L shl 26)); b.putLong(o + 8, (admin.toLong() shl 28) or 5L or (1L shl 63))
            b.putLong(o + 16, 77L or (if (right) 1L shl 43 else 0L)); b.putLong(o + 24, -1L)
        }
        return b.array()
    }

    private fun tar(f: File, vararg files: Pair<String, ByteArray>) = f.outputStream().use { o ->
        for ((n, b) in files) {
            val h = ByteArray(512)
            n.toByteArray().copyInto(h); "%011o".format(b.size).toByteArray().copyInto(h, 124)
            o.write(h); o.write(b); o.write(ByteArray((512 - b.size % 512) % 512))
        }
        o.write(ByteArray(1024))
    }

    private fun sides(b: ByteArray, at: Int, n: Int) = (0 until n).map { (ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).getLong(at + 272 + it * 32 + 16) ushr 43) and 1L }

    @Test fun onlyJunctionsWithNoCountryAreChanged() {
        val f = File.createTempFile("side", ".tar")
        val many = List(9000) { 0 to false }
        tar(f, "index.bin" to ByteArray(700), "2/000/747/734.gph" to tile(listOf(0 to false, 3 to false, 4 to true, 0 to true)), "1/046/533.gph" to tile(many),
            "0/000/001.gph" to tile(listOf(0 to false), version = "4.0.0"))
        val before = f.readBytes()
        assertEquals(9001, RandomAccessFile(f, "rw").use { DriveSide.fix(it) })
        val b = f.readBytes()
        assertEquals(before.size, b.size)
        val first = 512 + 1024 + 512
        assertEquals(listOf(1L, 0L, 1L, 1L), sides(b, first, 4))
        // (one bit per junction, and nothing else)
        assertEquals(9001, before.indices.sumOf { Integer.bitCount((before[it].toInt() xor b[it].toInt()) and 255) })
        // a second look finds nothing
        assertEquals(0, RandomAccessFile(f, "rw").use { DriveSide.fix(it) })
        f.delete()
    }

    @Test fun anAreaIsDoneOnceForEachDownload() {
        val d = File.createTempFile("side", "").also { it.delete(); it.mkdirs() }
        val t = File(d, "tiles.tar")
        tar(t, "2/0.gph" to tile(listOf(0 to false))); t.setLastModified(1_700_000_000_000L)
        DriveSide.area(d, "US")
        assertEquals(listOf(1L), sides(t.readBytes(), 512, 1))
        assertEquals(1_700_000_000_000L, t.lastModified())
        assertTrue(File(d, "side.txt").exists())
        // a new download is looked at again
        tar(t, "2/0.gph" to tile(listOf(0 to false))); t.setLastModified(1_700_000_100_000L)
        DriveSide.area(d, "US")
        assertEquals(listOf(1L), sides(t.readBytes(), 512, 1))
        // Britain stays on the left, and so does Hong Kong in China's file
        tar(t, "2/0.gph" to tile(listOf(0 to false))); t.setLastModified(1_700_000_200_000L)
        DriveSide.area(d, "GB")
        assertEquals(listOf(0L), sides(t.readBytes(), 512, 1))
        tar(t, "2/0.gph" to tile(listOf(0 to false), lon = 114.0f, lat = 22.25f), "2/1.gph" to tile(listOf(0 to false), lon = 121.0f, lat = 31.0f))
        t.setLastModified(1_700_000_300_000L)
        DriveSide.area(d, "CN")
        val b = t.readBytes()
        assertEquals(listOf(0L), sides(b, 512, 1)); assertEquals(listOf(1L), sides(b, 1024 + 512, 1))
        d.deleteRecursively()
    }

    @Test fun aBrokenFileIsLeftAlone() {
        val f = File.createTempFile("side", ".tar")
        f.writeBytes(ByteArray(3000) { (it * 7 + 1).toByte() })
        val b = f.readBytes()
        assertEquals(0, RandomAccessFile(f, "rw").use { DriveSide.fix(it) })
        assertArrayEquals(b, f.readBytes()); f.delete()
    }

    /** Every area in the app has a country the side can be told from (or is right-hand all over). */
    @Test fun areasKnowTheirSide() {
        assertTrue(PackRegions.all.filter { it.country.isBlank() }.all { it.id == "dutch-caribbean" || it.id == "central-america" })
        for (id in listOf("us-texas", "germany-bayern", "france-bretagne", "netherlands-utrecht")) assertTrue(id, DriveSide.right(PackRegions.all.first { it.id == id }.country))
        for (id in listOf("ew", "australia", "japan")) assertFalse(id, DriveSide.right(PackRegions.all.first { it.id == id }.country))
    }
}
