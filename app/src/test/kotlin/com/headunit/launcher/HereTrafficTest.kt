package com.headunit.launcher

import com.headunit.launcher.HereDevice.Battery
import com.headunit.launcher.HereDevice.Signs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class HereTrafficTest {
    // ---- a square made by hand (a Mapbox Vector Tile)
    private class Out { val o = ByteArrayOutputStream()
        fun v(x0: Long): Out { var x = x0; while (x and 0x7FL.inv() != 0L) { o.write(((x and 0x7F) or 0x80).toInt()); x = x ushr 7 }; o.write(x.toInt()); return this }
        fun sub(tag: Int, b: ByteArray): Out { v((tag shl 3 or 2).toLong()); v(b.size.toLong()); o.write(b, 0, b.size); return this }
        fun num(tag: Int, x: Long) = v((tag shl 3).toLong()).v(x)
        val bytes: ByteArray get() = o.toByteArray() }
    private fun zig(n: Int) = ((n shl 1) xor (n shr 31)).toLong() and 0xFFFFFFFFL
    private fun line(vararg p: Int): ByteArray { val o = Out(); o.v(9).v(zig(p[0])).v(zig(p[1])); o.v(((p.size / 2 - 1) shl 3 or 2).toLong())
        for (i in 2 until p.size step 2) { o.v(zig(p[i] - p[i - 2])); o.v(zig(p[i + 1] - p[i - 1])) }; return o.bytes }
    private val kinds = listOf("free", "minor", "slow", "queuing", "stationary", "none", "unknown")
    private fun square(vararg roads: Pair<String, IntArray>, layer: String = "traffic_flow"): ByteArray {
        val l = Out().sub(1, layer.toByteArray()).num(15, 2)
        for ((kind, p) in roads) l.sub(2, Out().sub(2, Out().v(0).v(kinds.indexOf(kind).toLong()).v(1).v(7).v(2).v(8).bytes).num(3, 2).sub(4, line(*p)).bytes)
        l.sub(3, "kind".toByteArray()).sub(3, "drives_on_left".toByteArray()).sub(3, "min_zoom".toByteArray())
        for (k in kinds) l.sub(4, Out().sub(1, k.toByteArray()).bytes)
        l.sub(4, Out().num(7, 1).bytes).sub(4, Out().num(4, 9).bytes).num(5, 4096)
        return Out().sub(3, l.bytes).bytes
    }

    @Test fun `a square is read, its corners land where they should, and roads with no news are left out`() {
        val got = HereTraffic.decode(square("queuing" to intArrayOf(0, 0, 4096, 4096), "unknown" to intArrayOf(5, 5, 9, 9), "none" to intArrayOf(10, 0, 20, 0)), 1, 1, 0)
        assertEquals(2, got.size)
        val q = got[0]; assertEquals(0.2, q.level, 0.0); assertTrue(q.left); assertFalse(q.closed); assertEquals(9.0, q.minZoom, 0.0)
        assertEquals(85.0511, q.pts[0], 0.001); assertEquals(0.0, q.pts[1], 1e-9); assertEquals(0.0, q.pts[2], 1e-9); assertEquals(180.0, q.pts[3], 1e-9)
        assertTrue(got[1].closed)
        assertTrue(HereTraffic.decode(square("free" to intArrayOf(0, 0, 9, 9), layer = "other"), 1, 1, 0).isEmpty())
        assertTrue(HereTraffic.decode(ByteArray(0), 1, 1, 0).isEmpty())
    }

    @Test fun `the speed is read where there is one`() {
        fun road(vararg tags: Long) = Out().sub(2, Out().also { o -> tags.forEach { o.v(it) } }.bytes).num(3, 2).sub(4, line(0, 0, 9, 9)).bytes
        val l = Out().sub(1, "traffic_flow".toByteArray()).num(15, 2)
        for (t in listOf(longArrayOf(0, 0, 1, 2), longArrayOf(0, 1, 1, 3), longArrayOf(0, 0), longArrayOf(0, 0, 1, 4))) l.sub(2, road(*t))
        l.sub(3, "kind".toByteArray()).sub(3, "speed".toByteArray())
        // slow, free, 17 (a whole number), 48.5 (a double), 9999 (nonsense)
        l.sub(4, Out().sub(1, "slow".toByteArray()).bytes).sub(4, Out().sub(1, "free".toByteArray()).bytes).sub(4, Out().num(5, 17).bytes)
        val d = java.nio.ByteBuffer.allocate(9).order(java.nio.ByteOrder.LITTLE_ENDIAN).put(25.toByte()).putDouble(48.5).array()
        l.sub(4, d).sub(4, Out().num(5, 9999).bytes).num(5, 4096)
        val got = HereTraffic.decode(Out().sub(3, l.bytes).bytes, 11, 1015, 685)
        assertEquals(listOf(17.0, 48.5, -1.0, -1.0), got.map { it.kmh })
        assertEquals("2 of 4 roads (slow 1 of 3)", HereTraffic.speeds(got))
    }

    @Test fun `a road drawn once for each way is known as that`() {
        val got = HereTraffic.decode(square("slow" to intArrayOf(0, 0, 50, 0, 100, 0), "free" to intArrayOf(100, 0, 50, 0, 0, 0), "free" to intArrayOf(0, 500, 90, 500)), 11, 1015, 685)
        assertEquals(listOf(true, true, false), got.map { it.both })
    }

    @Test fun `a damaged square is an error, never an endless loop or a wrong line`() {
        val ok = square("slow" to intArrayOf(0, 0, 50, 0, 100, 0), "free" to intArrayOf(100, 0, 50, 0))
        for (n in 1 until ok.size) try { HereTraffic.decode(ok.copyOf(n), 11, 1, 1) } catch (e: IllegalStateException) { }
        val r = java.util.Random(4)
        repeat(3000) { val b = ok.copyOf(); repeat(3) { b[r.nextInt(b.size)] = r.nextInt().toByte() }; try { HereTraffic.decode(b, 11, 1, 1) } catch (e: IllegalStateException) { } }
    }

    // ---- how much is asked for
    private val here = LL(50.9097, -1.4044)
    @Test fun `round the car it is always four squares, and the car is well inside them`() {
        for (i in 0 until 200) { val p = LL(50.0 + i * 0.013, -3.0 + i * 0.017)
            for (moving in listOf(false, true)) { val k = HereTraffic.round(p, i * 7.0, moving); assertEquals(4, k.size); assertTrue(k.all { HereTraffic.zoomOf(it) == 11 })
                val x = (p.lon + 180) / 360 * 2048; assertTrue(k.any { HereTraffic.xOf(it) == Math.floor(x).toInt() }) } }
    }
    @Test fun `a route is never more than seven squares, however long, and starts at the car`() {
        val far = (0..400).map { LL(50.9 + it * 0.02, -1.4 + it * 0.01) }
        val all = HereTraffic.along(far, null); assertTrue(all.size in 4..7); assertEquals(all.size, all.toSet().size)
        assertTrue(all.count { HereTraffic.zoomOf(it) == 11 } <= 4); assertTrue(all.count { HereTraffic.zoomOf(it) == 8 } <= 3)
        assertFalse(all.first() == HereTraffic.along(far, far[300]).first())
        assertTrue(HereTraffic.along(listOf(here, LL(50.915, -1.40)), here).all { HereTraffic.zoomOf(it) == 11 })
        assertTrue(HereTraffic.along(emptyList(), here).isEmpty())
        // (one straight line with no points along it: the squares between are still found)
        assertTrue(HereTraffic.along(listOf(here, LL(52.5, -1.40)), here).size > 3)
    }
    @Test fun `a refusal is left alone for a good while`() {
        for (c in listOf(400, 403, 424, 429, 500, 503)) assertTrue("$c", HereTraffic.pause(c, null) >= 5 * 60_000L)
        assertEquals(3 * 3600_000L, HereTraffic.pause(429, "2000000")); assertEquals(5 * 60_000L, HereTraffic.pause(429, "1"))
        assertTrue(HereTraffic.pause(401, null) >= 60_000L)
    }
    @Test fun `every kind of traffic has its level`() {
        assertEquals(kinds.dropLast(1).map { true }, kinds.dropLast(1).map { HereTraffic.level(it) != null }); assertNull(HereTraffic.level("unknown")); assertNull(HereTraffic.level("something new"))
    }

    // ---- where it may show
    private val phoneBattery = Battery(true, 80, 3900, 291, "Li-ion", false, true)
    private fun signs(car: Boolean = false, apps: Boolean = false, name: Boolean = false, tv: Boolean = false, calls: Boolean = true, size: Int = 411, b: Battery? = phoneBattery, ran: Boolean = false) = Signs(car, apps, name, tv, calls, size, b, ran)
    @Test fun `phones may, head units may not, tablets only once seen unplugged`() {
        fun ok(s: Signs) = HereDevice.decide(s).first
        assertTrue(ok(signs()))
        assertFalse(ok(signs(car = true, ran = true))); assertFalse(ok(signs(apps = true, ran = true))); assertFalse(ok(signs(name = true, ran = true))); assertFalse(ok(signs(tv = true, ran = true)))
        assertFalse(ok(signs(b = null))); assertFalse(ok(signs(b = Battery(false, 50, 4000, 250, "Li-ion", true, false), ran = true)))
        // a head unit with a SIM and a made-up battery, and one with a tablet's screen
        assertFalse(ok(signs(b = Battery(true, 50, 0, 0, "", true, false)))); assertFalse(ok(signs(size = 600))); assertFalse(ok(signs(size = 0)))
        assertFalse(ok(signs(calls = false))); assertTrue(ok(signs(calls = false, size = 800, ran = true)))
        assertTrue(HereDevice.named("rockchip", "UIS7862_4h10")); assertFalse(HereDevice.named("samsung", "SM-S921B", "Google", "Pixel 9 Pro", "Xiaomi", null))
    }
    @Test fun `running down is three points lower, unplugged all along`() {
        fun b(level: Int, plugged: Boolean = false, draining: Boolean = true) = Battery(true, level, 3900, 280, "Li-ion", plugged, draining)
        fun run(vararg s: Battery): Boolean { var st = -1; for (x in s) { val (n, d) = HereDevice.follow(st, x); st = n; if (d) return true }; return false }
        assertTrue(run(b(80), b(79), b(78), b(77))); assertFalse(run(b(80), b(78))); assertFalse(run(b(80), b(78), b(78, plugged = true), b(77), b(75)))
        assertFalse(run(b(50, draining = false), b(20, draining = false))); assertFalse(run(b(50, plugged = true), b(20, plugged = true)))
    }

    @Test fun `it is never in the GitHub edition`() { assertFalse(BuildConfig.STORE == "play"); assertFalse(HereTraffic.offered) }

    // ---- the credit
    @Test fun `the credit keeps clear of the cards`() {
        val whole = floatArrayOf(0f, 0f, 1f, 1f)
        fun at(beside: Boolean, vararg c: FloatArray) = com.headunit.launcher.ui.creditPlace(1000f, 2000f, 200f, 40f, 20f, whole, c.toList(), beside)
        assertEquals(listOf(20f, 1940f), at(false).toList())
        // a card right across the bottom: above it
        val y = at(false, floatArrayOf(0f, 0.8f, 1f, 1f))[1]; assertTrue(y + 40f <= 1600f && y > 1500f)
        // a card at the left with room beside it
        assertTrue(at(true, floatArrayOf(0f, 0.5f, 0.4f, 1f))[0] >= 400f)
        // no room anywhere: still on the screen
        assertEquals(listOf(20f, 1940f), at(true, floatArrayOf(0f, 0f, 1f, 1f)).toList())
    }

    private val codes = ("nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq").split(" ")
    @Test fun `its words are in every language`() {
        for (c in codes) { val r = I18nHere.rows(c); assertEquals(c, 8, r.size); assertTrue(c, r.all { it.second.isNotBlank() && it.second != it.first }) }
        assertTrue(I18nHere.rows("en").isEmpty())
    }
}
