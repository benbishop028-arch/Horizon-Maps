package com.headunit.launcher

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.Deflater

class LimitFilesTest {
    private val lat0 = 51.5; private val lon0 = -1.0
    private val Z = 1 shl 14
    private val dir = File.createTempFile("limits", "").let { it.delete(); it.mkdirs(); it }

    @After fun done() { LimitFiles.reader = null; LimitFiles.forget(dir, "x"); dir.deleteRecursively() }

    /** One road north from ([lat0], [lon0]), as the pack workflow writes it. */
    private fun square(limit: String): ByteArray {
        val o = ByteArrayOutputStream()
        fun uv(v0: Long) { var v = v0; while (true) { val b = (v and 0x7f).toInt(); v = v ushr 7; if (v != 0L) o.write(b or 0x80) else { o.write(b); return } } }
        fun st(s: String) { uv(s.length.toLong()); o.write(s.toByteArray()) }
        uv(1); o.write(4); o.write(0); uv(77); st("High Street"); st("A1"); st(limit); st(""); st(""); st("")
        uv(2); uv(Math.round(lat0 * 1e5) + 9_000_000L); uv(Math.round(lon0 * 1e5) + 18_000_000L); uv(400); uv(0)
        val d = Deflater(9); d.setInput(o.toByteArray()); d.finish()
        val b = ByteArray(1000); return b.copyOf(d.deflate(b))
    }

    private fun file(limit: String): ByteArray {
        val z = square(limit); val o = ByteArrayOutputStream(); val s = DataOutputStream(o)
        s.writeBytes("HNL1"); s.writeInt(14); s.writeInt(1)
        s.writeInt(OfflineLimits.tileY(lat0, Z) * Z + OfflineLimits.tileX(lon0, Z)); s.writeInt(0); s.writeInt(z.size); s.write(z)
        return o.toByteArray()
    }

    @Test fun areasAreRead() {
        val a = LimitFiles.parseAreas("ew 1c+2 e8\nx 5\n")
        assertEquals(listOf("ew", "x"), a.map { it.id })
        assertTrue(a[0].has(48)); assertTrue(a[0].has(50)); assertFalse(a[0].has(51)); assertFalse(a[0].has(47)); assertTrue(a[0].has(50 + 512)); assertTrue(a[1].has(5)); assertFalse(a[1].has(4))
    }

    @Test fun theBuiltInListCoversTheWorld() {
        val a = LimitFiles.parseAreas(File("src/main/assets/limitareas.txt").readText())
        fun at(lat: Double, lon: Double) = (OfflineLimits.tileY(lat, Z) shr 5) * 512 + (OfflineLimits.tileX(lon, Z) shr 5)
        fun ids(lat: Double, lon: Double) = at(lat, lon).let { k -> a.filter { it.has(k) }.map { it.id } }
        assertEquals(listOf("great-britain"), ids(52.4, -1.9))
        assertTrue("germany" in ids(50.11, 8.68)); assertTrue("us-georgia" in ids(33.75, -84.39)); assertTrue("australia" in ids(-33.87, 151.2))
    }

    @Test fun aSquareIsFetchedOnceKeptAndReplacedByANewerFile() {
        var data = file("30 mph"); var tag = "one"; var asked = 0
        LimitFiles.reader = { _, from, len -> asked++; data.copyOfRange(from.toInt(), from.toInt() + len) to tag }
        val k = (OfflineLimits.tileY(lat0, Z) shr 5) * 512 + (OfflineLimits.tileX(lon0, Z) shr 5)
        val areas = listOf(LimitFiles.Area("x", intArrayOf(k), intArrayOf(k)))
        val p = LL(lat0 + 0.001, lon0)
        fun limit() = Overpass.matchLimit(LimitFiles.near(dir, areas, p, 100.0)!!, p, 0.0, "GB")!!
        assertEquals(30 * 0.44704, limit().ms, 0.01); assertFalse(limit().estimated)
        assertEquals(3, asked)          // the start, the list, the square; the second look needed nothing
        // somewhere no area covers
        assertNull(LimitFiles.near(dir, areas, LL(10.0, 10.0), 100.0))
        // the file is made again: seen at the weekly look, and everything kept of the old one goes
        LimitFiles.forget(File(dir, "none"), "x")
        data = file("20 mph"); tag = "two"
        File(dir, "x.idx").setLastModified(System.currentTimeMillis() - 8 * 24 * 3600_000L)
        assertEquals(20 * 0.44704, limit().ms, 0.01)
    }

    @Test fun aGapBetweenTwoOfTheSameLimitIsFilled() {
        fun w(id: Long, a: Double, b: Double, lim: String, name: String = "High Street") = Overpass.Way(id, JSONObject().put("highway", "primary").put("name", name)
            .also { if (lim.isNotEmpty()) it.put("maxspeed", lim) }, listOf(LL(lat0 + a, lon0), LL(lat0 + b, lon0)))
        val p = LL(lat0 + 0.0015, lon0)
        fun at(vararg l: Overpass.Way) = Overpass.matchLimit(l.toList(), p, 0.0, "GB")!!
        val gap = w(2, 0.001, 0.002, "")
        at(w(1, 0.0, 0.001, "40 mph"), gap, w(3, 0.002, 0.003, "40 mph")).let { assertFalse(it.estimated); assertEquals(40 * 0.44704, it.ms, 0.01) }
        assertTrue(at(w(1, 0.0, 0.001, "40 mph"), gap, w(3, 0.002, 0.003, "30 mph")).estimated)
        assertTrue(at(w(1, 0.0, 0.001, "40 mph"), gap).estimated)
        assertTrue(at(w(1, 0.0, 0.001, "40 mph", "Other"), gap, w(3, 0.002, 0.003, "40 mph")).estimated)
    }
}
