package com.headunit.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PmTilesTest {
    private fun varint(o: ByteArrayOutputStream, v0: Long) { var v = v0; while (v >= 0x80) { o.write((v and 0x7F or 0x80).toInt()); v = v shr 7 }; o.write(v.toInt()) }

    /** A tiny map file with one tile. */
    private fun file(z: Int, x: Int, y: Int, body: ByteArray): File {
        val dir = ByteArrayOutputStream()
        for (v in longArrayOf(1, PmTiles.tileId(z, x, y), 1, body.size.toLong(), 1)) varint(dir, v)
        val h = ByteBuffer.allocate(127).order(ByteOrder.LITTLE_ENDIAN)
        h.put("PMTiles".toByteArray()).put(3)
        h.putLong(8, 127).putLong(16, dir.size().toLong()).putLong(40, 127L + dir.size()).putLong(56, 127L + dir.size())
        h.put(97, 1).put(98, 1).put(101, 14)
        return File.createTempFile("map", ".pmtiles").apply { deleteOnExit(); writeBytes(h.array() + dir.toByteArray() + body) }
    }

    @Test fun findsATileAndOnlyThatOne() {
        val pm = PmTiles(file(13, 4200, 2700, byteArrayOf(1, 2, 3)))
        assertTrue(pm.has(13, 4200, 2700)); assertArrayEquals(byteArrayOf(1, 2, 3), pm.tile(13, 4200, 2700))
        assertFalse(pm.has(13, 4201, 2700)); assertNull(pm.tile(13, 4201, 2700)); assertFalse(pm.has(15, 0, 0))
        pm.close()
    }

    @Test fun aPlacesSquare() {
        assertEquals(4096 to 4095, OfflineRouter.tileOf(LL(0.01, 0.01), 13))
        // Brussels, from the usual slippy map formula
        assertEquals(524 to 343, OfflineRouter.tileOf(LL(50.8466, 4.3528), 10))
    }
}
