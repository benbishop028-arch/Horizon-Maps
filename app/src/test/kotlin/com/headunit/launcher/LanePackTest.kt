package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPOutputStream

class LanePackTest {
    private fun zip(t: String) = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(t.toByteArray()) } }.toByteArray()

    @Test fun anAreasBlocksAreThoseItsRoadsAreIn() {
        // Southampton (50.90, -1.40) is in the router's square 563 up, 714 along
        val b = LanePack.blocks(listOf(563 * 1440 + 714))
        assertTrue(LaneFiles.blockOf(intArrayOf(Math.floor(50.905 / 0.02).toInt(), Math.floor(-1.40 / 0.03).toInt())).let { (it[0] to it[1]) in b })
        assertEquals(3 * 2, b.size)
        assertTrue(LanePack.blocks(listOf(100 * 1440 + 3)).all { it.first < 0 && it.second < 0 })
    }

    @Test fun nearbyBlocksAreFetchedTogether() {
        val l = listOf(LanePack.Bit(3, 300_000, 10), LanePack.Bit(1, 0, 100), LanePack.Bit(2, 100, 50), LanePack.Bit(4, 300_010, 5_000_000))
        assertEquals(listOf(listOf(1L, 2L), listOf(3L), listOf(4L)), LanePack.runs(l).map { r -> r.map { it.block } })
    }

    @Test fun anAreasFileIsReadBack() {
        val f = File.createTempFile("lanes", ".hzl")
        try {
            // two countries' pieces of one block (a border), one road in both; a block with nothing in it
            val a = zip("1|motorway|3|1|5.1,52.1;5.1,52.2|0|A1||||0|1\n2|primary|2|0|5.1,52.1;5.2,52.1|0|||||0|0"); val c = zip("2|primary|2|0|5.1,52.1;5.2,52.1|0|||||0|0\n3|trunk|2|1|5.1,52.1;5.1,52.0|0|||||0|1")
            val k = LaneFiles.key(521, 34); val e = LaneFiles.key(521, 35)
            val bits = arrayListOf(LanePack.Bit(k, 900, a.size.toLong()), LanePack.Bit(k, 7, c.size.toLong()).also { it.to = a.size.toLong() })
            f.writeBytes(LanePack.head(mapOf(k to bits, e to emptyList()), 5L, "x") + a + c)
            val got = LanePack.read(f, listOf(521 to 34, 521 to 35, 522 to 34))
            assertEquals(listOf(1L, 2L, 3L), got.first.map { it.id })
            assertEquals(setOf(521 to 34, 521 to 35), got.second)
            f.writeBytes("not one".toByteArray()); f.setLastModified(1000L)
            assertTrue(LanePack.read(f, listOf(521 to 34)).second.isEmpty())
        } finally { f.delete() }
    }
}
