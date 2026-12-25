package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPOutputStream

class ExtraBuildingsTest {
    private val K = "9/253/171"
    private fun b(h: Int, vararg c: Int): ByteArray = ByteBuffer.allocate(2 + c.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply { put((c.size / 2).toByte()); put(h.toByte()); c.forEach { putShort(it.toShort()) } }.array()
    private fun sq(x: Int, y: Int, side: Int = 40) = BuildingMesh.Bld(listOf(intArrayOf(x, y, x + side, y, x + side, y + side, x, y + side)), 5.0, 0.0)

    /** A file with [pieces]: where in it (row * 32 + column) and what. */
    private fun file(vararg pieces: Pair<Int, ByteArray>): File {
        val z = pieces.sortedBy { it.first }.map { (i, d) -> i to ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(d) } }.toByteArray() }
        val h = ByteBuffer.allocate(8 + 4096).order(ByteOrder.LITTLE_ENDIAN); h.put("HZB1".toByteArray()); h.putInt(1000); for ((i, d) in z) h.putInt(8 + 4 * i, d.size)
        return File.createTempFile("extra", ".bin").apply { deleteOnExit(); outputStream().use { o -> o.write(h.array()); z.forEach { o.write(it.second) } } }
    }

    @Test fun `a piece of the file`() {
        // (piece 8111, 5492 is column 15, row 20 of file 253/171)
        assertEquals("9/253/171", ExtraBuildings.file(14, 8111, 5492)); assertEquals("9/253/171", ExtraBuildings.file(13, 4055, 2746)); assertEquals("11/1013/686", ExtraBuildings.file(14, 8111, 5492, 11))
        val f = file(3 to b(9, 1, 2, 3, 4, 5, 6), 20 * 32 + 15 to b(16, 100, 200, 40, 0, 0, 40, -40, 0) + b(0, 4000, 10, 200, 0, 0, 40))
        val l = ExtraBuildings.read(f, K, 14, 8111, 5492, 4096); assertEquals(2, l.size)
        assertEquals(listOf(100, 200, 140, 200, 140, 240, 100, 240), l[0].rings[0].toList()); assertEquals(8.0, l[0].height, 0.0); assertEquals(5.0, l[1].height, 0.0); assertEquals(4200, l[1].rings[0][2])
        assertEquals(0, ExtraBuildings.read(f, K, 14, 8110, 5492, 4096).size); assertTrue(ExtraBuildings.whole(f, K))
        // further away: a quarter of a bigger piece
        val far = ExtraBuildings.read(f, K, 13, 4055, 2746, 4096); assertEquals(2, far.size); assertEquals(listOf(2098, 100), far[0].rings[0].take(2))
    }

    @Test fun `half a file isn't used`() {
        val f = file(0 to b(9, 1, 2, 3, 4, 5, 6)); f.writeBytes(f.readBytes().dropLast(3).toByteArray()); assertFalse(ExtraBuildings.whole(f, K)); f.writeText("<html>"); assertFalse(ExtraBuildings.whole(f, K))
    }

    @Test fun `one that is on the map already is left out`() {
        val mapped = listOf(sq(1000, 1000), sq(3000, 3000, 600))
        val more = listOf(sq(1010, 990), sq(1050, 1000), sq(3300, 3300), sq(2900, 2900, 900), sq(-10, 50))
        assertEquals(listOf(1050, -10), ExtraBuildings.missing(mapped, more).map { it.rings[0][0] }); assertEquals(5, ExtraBuildings.missing(emptyList(), more).size)
    }

    @Test fun `houses beside a slanting terrace don't hide it`() {
        val t = BuildingMesh.Bld(listOf(intArrayOf(1000, 1000, 1040, 960, 1440, 1360, 1400, 1400)), 5.0, 0.0)
        assertEquals(1, ExtraBuildings.missing(listOf(sq(1300, 1050)), listOf(t)).size); assertEquals(0, ExtraBuildings.missing(listOf(sq(1200, 1160)), listOf(t)).size)
    }

    @Test fun `a newer file is used over the downloaded area's`() {
        fun f(made: Int) = File.createTempFile("extra", ".bin").apply { deleteOnExit(); writeBytes(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).put("HZB2".toByteArray()).putInt(made).array()) }
        val a = f(1_798_000_000); val b = f(1_798_200_000); val none = File(a.path + ".none"); assertEquals(1_798_000_000L, ExtraBuildings.made(a)); assertEquals(0L, ExtraBuildings.made(none))
        assertEquals(b, ExtraBuildings.newer(a, b)); assertEquals(b, ExtraBuildings.newer(b, a)); assertEquals(a, ExtraBuildings.newer(a, none))
    }

    @Test fun `the map is drawn again only for a first or a newer file`() {
        assertTrue(ExtraBuildings.fresh(-1L, 0L)); assertTrue(ExtraBuildings.fresh(-1L, 1_798_200_000L)); assertTrue(ExtraBuildings.fresh(0L, 1_798_200_000L))
        assertTrue(ExtraBuildings.fresh(1_798_000_000L, 1_798_200_000L)); assertFalse(ExtraBuildings.fresh(1_798_200_000L, 1_798_200_000L)); assertFalse(ExtraBuildings.fresh(0L, 0L))
    }

    @Test fun `a crowded square is split`() {
        val f = File.createTempFile("extra", ".bin").apply { deleteOnExit(); writeBytes("HZB2....".toByteArray()) }
        assertTrue(ExtraBuildings.whole(f, K)); assertFalse(ExtraBuildings.whole(f, "11/1013/686"))
    }

    @Test fun `the squares an area's roads are in`() {
        // (0.25 degrees from 50.75 north, 2 west, by the router's numbers)
        val t = ((50.75 + 90) / 0.25).toInt() * 1440 + ((-2.0 + 180) / 0.25).toInt()
        assertEquals(setOf("253/171"), ExtraBuildings.squares(listOf(t), 9)); val s = ExtraBuildings.squares(listOf(t), 11); assertTrue("1013/686" in s); assertTrue(s.size in 4..9)
        val h = { n: String, size: Int -> ByteArray(512).also { b -> n.toByteArray().copyInto(b); "%011o".format(size).toByteArray().copyInto(b, 124) } }
        val tar = File.createTempFile("tiles", ".tar").apply { deleteOnExit(); writeBytes(h("index.bin", 5) + ByteArray(512) + h("2/000/810/712.gph", 513) + ByteArray(1024) + h("1/045/001.gph", 0) + h("./2/001/000/002.gph", 0) + ByteArray(1024)) }
        assertEquals(listOf(810712, 1000002), ExtraBuildings.tilesIn(tar))
    }

    @Test fun `with an offline area`() {
        val d = java.nio.file.Files.createTempDirectory("area").toFile(); val t = ((50.75 + 90) / 0.25).toInt() * 1440 + ((-2.0 + 180) / 0.25).toInt(); val n = t.toString().padStart(9, '0').chunked(3).joinToString("/", "2/", ".gph")
        File(d, "tiles.tar").writeBytes(ByteArray(512).also { b -> n.toByteArray().copyInto(b); "00000000000".toByteArray().copyInto(b, 124) } + ByteArray(1024))
        val f = file(0 to b(9, 1, 2, 3, 4, 5, 6)).readBytes(); val asked = java.util.Collections.synchronizedList(ArrayList<String>())
        val list = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write("11/1/1 50\n9/253/171 ${f.size}\n9/9/9 70\n".toByteArray()) } }.toByteArray()
        val web = java.net.ServerSocket(0, 50, java.net.InetAddress.getLoopbackAddress())
        Thread { try { while (true) web.accept().use { c ->
            val r = c.getInputStream().bufferedReader(); val p = r.readLine().split(' ')[1]; while (!r.readLine().isNullOrEmpty()) { }; asked += p
            val a = if (p.endsWith("index.gz")) list else f
            c.getOutputStream().apply { write("HTTP/1.1 200 OK\r\nContent-Length: ${a.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(a); flush() }
        } } catch (e: java.io.IOException) { } }.apply { isDaemon = true; start() }
        val was = ExtraBuildings.base
        try {
            ExtraBuildings.base = "http://127.0.0.1:${web.localPort}"; File(d, "extra-buildings").mkdirs(); File(d, "extra-buildings/9_1_1.bin").writeText("old")
            ExtraBuildings.download(d) { }; ExtraBuildings.download(d) { }
            assertEquals(listOf("9_253_171.bin"), File(d, "extra-buildings").list()!!.toList()); assertEquals(listOf("/buildings/index.gz", "/buildings/9/253/171.bin", "/buildings/index.gz"), asked)
        } finally { ExtraBuildings.base = was; web.close(); d.deleteRecursively() }
    }
}
