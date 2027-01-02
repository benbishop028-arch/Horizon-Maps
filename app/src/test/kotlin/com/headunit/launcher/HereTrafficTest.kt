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
    @Test fun aTabletNotYetSeenUnpluggedIsToldApartForTheWarning() {
        val still = HereDevice.Battery(true, 80, 4000, 250, "Li-ion", true, false)
        assertTrue(HereDevice.unsure(HereDevice.decide(HereDevice.Signs(false, false, false, false, false, 800, still, false)).second))
        assertFalse(HereDevice.unsure(HereDevice.decide(HereDevice.Signs(false, true, false, false, false, 800, still, false)).second))
    }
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

    // ---- the time left
    // a road due north, 10 km, a point every 100 m, at 20 m/s with no traffic
    private val road = (0..100).map { LL(51.0 + it * 0.1 / 111.195, -1.0) }
    private val along = DoubleArray(101).also { for (i in 1..100) it[i] = it[i - 1] + Geo.dist(road[i - 1], road[i]) }
    private fun hereRoad(from: Int, to: Int, kmh: Double, level: Double, east: Double = 0.0, coarse: Boolean = false, closed: Boolean = false): List<HereTraffic.Line> {
        val lon = -1.0 + east / (111195 * Math.cos(Math.toRadians(51.0)))
        val up = doubleArrayOf(road[from].lat, lon, road[to].lat, lon); val down = doubleArrayOf(up[2], up[3], up[0], up[1])
        return listOf(HereTraffic.Line(up, level, closed, true, true, 5.0, kmh, coarse), HereTraffic.Line(down, 0.05, false, true, true, 5.0, 3.0, coarse))
    }
    private fun look(l: List<HereTraffic.Line>): HereTraffic.Look { HereTraffic.hold(mapOf(HereTraffic.key(11, 1, 1) to l)); return HereTraffic.look(road, along, 100) { it / 20.0 } }

    @Test fun `a slow stretch adds what it really costs, and the queue the other way nothing`() {
        // 2 km at 18 km/h (5 m/s): 400 s instead of 100
        val k = look(hereRoad(0, 40, 72.0, 1.0) + hereRoad(40, 60, 18.0, 0.45) + hereRoad(60, 100, 70.0, 1.0)); val l = k.live!!
        assertEquals(300.0, l.late(0.0), 20.0); assertEquals(1.0, l.share, 0.02); assertEquals(150.0, l.late(along[50]), 20.0); assertEquals(0.0, l.late(along[62]), 0.01)
        assertEquals(1, k.levels[50]); assertEquals(0, k.levels[10])
        // (no speed given: by how it moves, 0.45 of the usual speed)
        assertEquals(122.0, look(hereRoad(40, 60, -1.0, 0.45)).live!!.late(0.0), 10.0)
        // closed isn't slow
        assertEquals(0.0, look(hereRoad(40, 60, 0.0, 0.0, closed = true)).live!!.late(0.0), 0.0)
    }
    @Test fun `roughly drawn lines still count, other roads don't`() {
        assertEquals(1.0, look(hereRoad(0, 100, 72.0, 1.0, east = 30.0)).live!!.share, 0.02)
        assertEquals(1.0, look(hereRoad(0, 100, 72.0, 1.0, east = 60.0, coarse = true)).live!!.share, 0.02)
        assertNull(look(hereRoad(0, 100, 72.0, 1.0, east = 60.0)).live)
        // beside it for 200 m only
        assertNull(look(hereRoad(50, 52, 10.0, 0.2, east = 30.0)).live)
        assertNull(look(emptyList()).live)
    }
    @Test fun `motorways, whose two sides are apart, don't stop the traffic being used`() {
        // many roads with each side drawn on its own line, and only a few with both ways on the same spot
        fun apart(l: HereTraffic.Line) = HereTraffic.Line(l.pts, l.level, l.closed, l.left, false, l.minZoom, l.kmh, l.coarse)
        val far = (1..100).flatMap { hereRoad(0, 100, 100.0, 1.0, east = 5000.0 + it * 200) }.map { apart(it) }
        val k = look(hereRoad(40, 60, 18.0, 0.45).map { apart(it) } + hereRoad(0, 40, 72.0, 1.0) + hereRoad(60, 100, 72.0, 1.0) + (1..5).flatMap { hereRoad(0, 10, 50.0, 1.0, east = 3000.0 + it * 100) } + far)
        assertTrue(k.live != null); assertEquals(300.0, k.live!!.late(0.0), 20.0)
        // one line for both ways: still not used
        assertNull(look(hereRoad(0, 100, 18.0, 0.45).take(1).map { apart(it) } + far).live)
    }
    @Test fun `the allowance for usual traffic comes off only where the real traffic is known`() {
        val l = RouteLive(arrayOf(DelaySeg(1000.0, 2000.0, 60.0)), arrayOf(DelaySeg(0.0, 5000.0, 0.0)), 0.5)
        // 1150 s with 15% in it over 10 km: half is known, so half of the 150 comes off
        assertEquals(60.0 - 75.0, l.change(0.0, 1150.0, 10_000.0, 1.15), 0.01); assertEquals(0.0, l.change(6000.0, 1150.0, 10_000.0, 1.15), 0.01)
        assertEquals(30.0, l.change(1500.0, 1150.0, 10_000.0, 0.9), 0.01)
    }

    // ---- how much is asked for
    private val here = LL(50.9097, -1.4044)
    @Test fun `round the car there are small squares with it well inside, and a few larger ones`() {
        for (i in 0 until 200) { val p = LL(50.0 + i * 0.013, -3.0 + i * 0.017)
            for (moving in listOf(false, true)) { val k = HereTraffic.round(p, i * 7.0, moving); assertEquals(k.size, k.toSet().size)
                assertEquals(12, k.count { HereTraffic.zoomOf(it) == 13 }); assertTrue(k.count { HereTraffic.zoomOf(it) == 10 } in 1..4)
                val x = (p.lon + 180) / 360 * 8192; assertTrue(k.take(4).any { HereTraffic.xOf(it) == Math.floor(x).toInt() } || moving)
                assertTrue(k.any { HereTraffic.zoomOf(it) == 13 && HereTraffic.xOf(it) == Math.floor(x).toInt() }) } }
    }
    @Test fun `a route is never more than twenty-one squares, however long, and starts at the car`() {
        val far = (0..400).map { LL(50.9 + it * 0.02, -1.4 + it * 0.01) }
        val all = HereTraffic.along(far, null); assertTrue(all.size in 10..21); assertEquals(all.size, all.toSet().size)
        assertTrue(all.count { HereTraffic.zoomOf(it) == 13 } <= 14); assertTrue(all.count { HereTraffic.zoomOf(it) == 10 } == 4); assertTrue(all.count { HereTraffic.zoomOf(it) == 8 } <= 3)
        assertFalse(all.first() == HereTraffic.along(far, far[300]).first())
        assertTrue(HereTraffic.along(listOf(here, LL(50.915, -1.40)), here).let { k -> k.size <= 5 && k.all { HereTraffic.zoomOf(it) != 8 } })
        assertTrue(HereTraffic.along(emptyList(), here).isEmpty())
        // (one straight line with no points along it: the squares between are still found)
        assertTrue(HereTraffic.along(listOf(here, LL(52.5, -1.40)), here).size > 3)
    }
    @Test fun `only the part of a large square's line outside the small ones is used`() {
        val l = HereTraffic.Line(DoubleArray(12) { if (it % 2 == 0) 51.0 + it else -1.0 }, 1.0, false, true, true, 5.0, 60.0, true)
        fun cut(w: (LL) -> Boolean) = ArrayList<HereTraffic.Line>().also { HereTraffic.outside(l, it, w) }
        assertTrue(l === cut { true }.single()); assertTrue(cut { false }.isEmpty())
        val two = cut { it.lat < 53.5 || it.lat > 57.5 }; assertEquals(listOf(4, 6), two.map { it.pts.size }.sorted()); assertTrue(two.all { it.coarse && it.kmh == 60.0 })
        assertEquals(51.0, two.minOf { it.pts[0] }, 0.0); assertEquals(61.0, two.maxOf { it.pts[it.pts.size - 2] }, 0.0)
    }
    @Test fun `parked it is asked less often, until you move or open the map again`() {
        val m = 60_000L
        assertEquals(15 * m, HereTraffic.every(false, false, 0.0, 20.0)); assertEquals(5 * m, HereTraffic.every(false, true, 0.0, 0.0))
        assertEquals(5 * m, HereTraffic.every(false, false, 8.0, 50.0)); assertEquals(5 * m, HereTraffic.every(false, false, 0.0, 900.0))
        assertEquals(5 * m, HereTraffic.every(true, false, 0.0, 0.0)); assertEquals(5 * m, HereTraffic.every(true, true, 20.0, 900.0))
        // left in one place for hours with the map up; a queue isn't that
        assertEquals(30 * m, HereTraffic.every(false, false, 0.0, 20.0, 4)); assertEquals(5 * m, HereTraffic.every(true, false, 0.0, 20.0, 8)); assertEquals(30 * m, HereTraffic.every(true, false, 0.0, 20.0, 9))
        assertEquals(5 * m, HereTraffic.every(true, false, 0.0, 900.0, 50)); assertEquals(5 * m, HereTraffic.every(false, false, 9.0, 0.0, 50)); assertEquals(5 * m, HereTraffic.every(false, true, 0.0, 0.0, 50))
    }
    @Test fun `further along a route the small squares are only asked for where the larger ones don't know the road`() {
        // 24 km north, with a point every 100 m
        val pts = (0..240).map { LL(50.9 + it * 0.0009, -1.4) }; val a = HereTraffic.ahead(pts, null)
        assertEquals(HereTraffic.along(pts, null), a.near.keys.toList() + a.wide)
        fun road(from: Int, to: Int, zoom: Int = 10) = HereTraffic.key(zoom, 508, 342) to (from until to).flatMap { i -> listOf(0, 1).map { back ->
            val p = doubleArrayOf(pts[i].lat, -1.4 + back * 0.0002, pts[i + 1].lat, -1.4 + back * 0.0002)
            HereTraffic.Line(if (back == 1) doubleArrayOf(p[2], p[3], p[0], p[1]) else p, 1.0, false, true, true, 7.0, 90.0, true) } }
        HereTraffic.hold(emptyMap()); val none = HereTraffic.further(a, pts)
        assertTrue(none.size >= 4 && none.all { HereTraffic.zoomOf(it) == 13 && a.near.getValue(it)[0] > 8000.0 })
        HereTraffic.hold(mapOf(road(0, 240))); assertTrue(HereTraffic.further(a, pts).isEmpty())
        // the road is only known for the first 16 km
        HereTraffic.hold(mapOf(road(0, 160))); val some = HereTraffic.further(a, pts)
        assertTrue(some.isNotEmpty() && some.size < none.size && some.all { a.near.getValue(it)[1] > 15_800.0 })
        // a small square held says nothing about what the larger ones know
        HereTraffic.hold(mapOf(road(0, 240, 13))); assertEquals(none, HereTraffic.further(a, pts))
        HereTraffic.hold(emptyMap())
    }
    @Test fun `roadworks and closures come with the traffic`() {
        fun road(vararg tags: Long) = Out().sub(2, Out().also { o -> tags.forEach { o.v(it) } }.bytes).num(3, 2).sub(4, line(0, 0, 4096, 4096)).bytes
        val l = Out().sub(1, "traffic_incidents".toByteArray()).num(15, 2)
        for (t in listOf(longArrayOf(0, 0, 1, 1), longArrayOf(0, 2, 1, 3, 2, 4), longArrayOf(0, 5, 1, 1))) l.sub(2, road(*t))
        for (k in listOf("id", "kind", "road_closed", "start_time")) l.sub(3, k.toByteArray())
        for (v in listOf("a", "construction", "b", "other")) l.sub(4, Out().sub(1, v.toByteArray()).bytes)
        l.sub(4, Out().num(7, 1).bytes).sub(4, Out().sub(1, "c".toByteArray()).bytes).num(5, 4096)
        val ev = ArrayList<HereTraffic.Event>()
        assertTrue(HereTraffic.decode(Out().sub(3, l.bytes).bytes, 1, 1, 0, ev).isEmpty())
        assertEquals(listOf("a roadWorks", "b roadClosed", "c roadWorks"), ev.map { it.id + " " + it.cat }); assertEquals(85.0511, ev[0].pts[0].lat, 0.001); assertEquals(180.0, ev[0].pts[1].lon, 1e-9)
        assertNull(HereTraffic.happening("congestion", false)); assertNull(HereTraffic.happening("planned_event", false)); assertEquals("roadClosed", HereTraffic.happening("planned_event", true))
    }
    @Test fun `only what is on now, and each thing from its smallest square`() {
        fun e(id: String, lat: Double, from: Long = 0, to: Long = 0) = HereTraffic.Event(id, "roadWorks", listOf(LL(lat, -1.0), LL(lat + 0.001, -1.0)), from, to)
        HereTraffic.hold(emptyMap(), mapOf(HereTraffic.key(10, 1, 1) to listOf(e("a", 51.0), e("d", 51.02)), HereTraffic.key(13, 1, 1) to listOf(e("a", 51.0), e("b", 51.0, from = 2000), e("c", 51.0, to = 500), e("far", 53.0)),
            HereTraffic.key(13, 1, 2) to listOf(e("a", 51.001))))
        val got = HereTraffic.events(-1.1, 50.9, -0.9, 51.1, now = 1000)
        assertEquals(listOf("here-a", "here-a", "here-d"), got.map { HereTraffic.whole(it.id) }); assertEquals(3, got.map { it.id }.toSet().size); assertEquals("rte~1", HereTraffic.whole("rte~1"))
        HereTraffic.hold(emptyMap())
    }
    @Test fun `a clear road that is slower than thought isn't called traffic`() {
        // (clear, but at half the speed the route was planned with: it counts in the time only)
        val clear = look(hereRoad(40, 60, 36.0, 1.0)); assertTrue(clear.live!!.late(0.0) > 30.0); assertEquals(0.0, clear.live!!.late(0.0, jam = true), 0.0)
        assertTrue(clear.live!!.counted(0.0).all { it.secs == 0.0 }); assertTrue(clear.levels.all { it == 0 })
        val slow = look(hereRoad(40, 60, 36.0, 0.45)).live!!; assertEquals(slow.late(0.0), slow.late(0.0, jam = true), 1e-6)
        HereTraffic.hold(emptyMap())
    }
    @Test fun `a closed road with nothing said about it gets one sign`() {
        fun l(lat: Double, closed: Boolean = true) = HereTraffic.Line(doubleArrayOf(lat, -1.0, lat + 0.001, -1.0), 0.0, closed, true, false, 0.0)
        val k = HereTraffic.key(13, 1, 1)
        HereTraffic.hold(mapOf(k to listOf(l(51.0), l(51.001), l(51.02), l(51.04, false), l(51.06), l(60.0))),
            mapOf(k to listOf(HereTraffic.Event("a", "roadClosed", listOf(LL(51.02, -1.0), LL(51.021, -1.0)), 0, 0), HereTraffic.Event("b", "roadWorks", listOf(LL(51.06, -1.0), LL(51.061, -1.0)), 0, 0))))
        val got = HereTraffic.closedLines(-1.1, 50.9, -0.9, 51.1, now = 1000)
        assertEquals(listOf(51.0, 51.06), got.map { it.pts[0].lat }); assertTrue(got.all { it.cat == "roadClosed" && it.id.startsWith(HereTraffic.ID) })
        HereTraffic.hold(emptyMap())
    }
    @Test fun `where you look is a few squares, large ones until zoomed in`() {
        val c = LL(51.5074, -0.1278)
        // (a phone's screen, 400 by 870 dp)
        fun box(c: LL, z: Double, tall: Double = 870.0): DoubleArray { val d = 360 / Math.pow(2.0, z) / 512; val k = Math.cos(Math.toRadians(c.lat)); return doubleArrayOf(c.lon - 200 * d, c.lat - tall / 2 * d * k, c.lon + 200 * d, c.lat + tall / 2 * d * k) }
        for ((z, want) in listOf(8.5 to 8, 9.9 to 8, 10.0 to 10, 12.9 to 10, 13.0 to 13, 17.0 to 13)) {
            val l = HereTraffic.seen(c, z, box(c, z))
            assertTrue("$z: ${l.size}", l.size in 1..6); assertTrue(l.all { HereTraffic.zoomOf(it) == want }); assertEquals(l.size, l.toSet().size)
        }
        // zoomed in on a city it is one or two large ones, and none at all for a whole country
        assertTrue(HereTraffic.seen(c, 12.0, box(c, 12.0)).size <= 2)
        assertEquals(emptyList<Long>(), HereTraffic.seen(c, 7.9, box(c, 7.9))); assertEquals(emptyList<Long>(), HereTraffic.seen(c, Double.NaN, box(c, 12.0)))
        // tilted, it sees to the horizon: still only a few
        assertEquals(8, HereTraffic.seen(c, 14.0, doubleArrayOf(-3.0, 51.4, 3.0, 54.0)).size)
        // over the date line
        val f = HereTraffic.seen(LL(-17.0, 179.99), 10.0, doubleArrayOf(179.7, -17.5, -179.7, -16.5))
        assertTrue(f.map { HereTraffic.xOf(it) }.toSet() == setOf(1023, 0))
    }
    @Test fun `a clear road that is filling up is amber`() {
        for (f in listOf(-1.0, 0.0, 0.24)) assertEquals(1.0, HereTraffic.shown(1.0, f), 0.0)
        val a = HereTraffic.shown(1.0, 0.25); assertTrue(a < 0.75 && a > 0.7)
        // (what HERE calls slow stays as it is)
        for (l in listOf(0.7, 0.45, 0.2, 0.0)) assertEquals(l, HereTraffic.shown(l, 0.9), 0.0)
    }
    @Test fun `the report counts what HERE calls the roads`() {
        fun l(level: Double, full: Double, closed: Boolean = false) = HereTraffic.Line(doubleArrayOf(51.0, -1.0, 51.1, -1.0), level, closed, true, false, 0.0, full = full)
        assertEquals("clear 3 (over a quarter full 2, over 40% 1, not given 0), a little slow 1, slow 1, queuing 1, stopped 1, closed 1",
            HereTraffic.kinds(listOf(l(1.0, 0.1), l(1.0, 0.3), l(1.0, 0.5), l(0.7, 0.5), l(0.45, 0.6), l(0.2, 0.8), l(0.05, 0.9), l(0.0, 1.0, true))))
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
    @Test fun `the car's map always names its makers`() {
        assertEquals(listOf("© OpenMapTiles © OpenStreetMap"), com.headunit.launcher.ui.carCredit(false, true, false))
        assertTrue(com.headunit.launcher.ui.carCredit(true, false, false).any { "Sentinel-2" in it }); assertTrue(com.headunit.launcher.ui.carCredit(true, true, false).any { "TomTom" in it })
        assertTrue(com.headunit.launcher.ui.carCredit(false, false, true).last() == HereTraffic.CREDIT)
    }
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

    @Test fun `the car's credit never covers the road name`() {
        val whole = floatArrayOf(0f, 0f, 1f, 1f)
        val trip = floatArrayOf(0f, 0.6f, 0.3f, 1f); val name = floatArrayOf(0.5f, 0.75f, 0.7f, 0.97f); val turn = floatArrayOf(0f, 0f, 0.3f, 0.4f)
        fun at(vararg c: FloatArray) = com.headunit.launcher.ui.creditBottom(1000f, 500f, 280f, 25f, 10f, whole, c.toList())?.toList()
        fun clear(p: List<Float>, vararg c: FloatArray) = com.headunit.launcher.ui.creditClear(p[0], p[1], 280f, 25f, 1000f, 500f, 10f, whole, c.toList())
        // no name: beside the trip card; a name in the middle: beside that
        assertEquals(listOf(310f, 465f), at(trip, turn)); assertFalse(clear(at(trip, turn)!!, trip, turn, name))
        assertEquals(listOf(710f, 465f), at(trip, turn, name)); assertTrue(clear(at(trip, turn, name)!!, trip, turn, name))
        // the speed in the corner too: no room along the bottom, so it waits rather than going to the middle of the map
        assertEquals(null, at(trip, turn, name, floatArrayOf(0.85f, 0.7f, 1f, 1f)))
    }

    /** As on a real car screen: with the traffic's maker added it no longer fitted between the trip card and the road name, but does in two lines. */
    @Test fun `the car's credit in two lines along the bottom`() {
        val whole = floatArrayOf(0f, 0f, 1f, 1f)
        val cards = listOf(floatArrayOf(0.03f, 0.7f, 0.4f, 0.93f), floatArrayOf(0.64f, 0.89f, 0.69f, 0.93f), floatArrayOf(0.81f, 0.84f, 0.92f, 0.92f))
        fun low(w: Float, h: Float) = com.headunit.launcher.ui.creditBottom(1853f, 890f, w, h, 15f, whole, cards)
        assertEquals(null, low(497f, 54f)); val p = low(330f, 75f)!!; assertEquals(1853f * 0.4f + 15f, p[0], 0.5f); assertEquals(890f - 15f - 75f, p[1], 0.5f)
    }

    private val codes = ("nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq").split(" ")
    @Test fun `its words are in every language`() {
        for (c in codes) { val r = I18nHere.rows(c); assertEquals(c, 8, r.size); assertTrue(c, r.all { it.second.isNotBlank() && it.second != it.first }) }
        assertTrue(I18nHere.rows("en").isEmpty())
    }

    @Test fun `closed roads among what is happening are drawn once while they last`() {
        fun e(id: String, pts: List<LL>, cat: String = "roadClosed", from: Long = 0, to: Long = 0) = HereTraffic.Event(id, cat, pts, from, to)
        val a = listOf(LL(50.90, -1.40), LL(50.901, -1.40), LL(50.902, -1.40)); val b = listOf(LL(50.91, -1.41), LL(50.911, -1.41))
        val c = listOf(LL(50.92, -1.42), LL(50.921, -1.42)); val d = listOf(LL(50.93, -1.43), LL(50.931, -1.43))
        val already = HereTraffic.Line(doubleArrayOf(50.91, -1.41, 50.911, -1.41), 0.0, true, true, false, 0.0)
        val k = HereTraffic.key(13, 4064, 2742)
        HereTraffic.hold(mapOf(k to listOf(already)), mapOf(k to listOf(e("1", a), e("2", a.reversed()), e("3", b), e("4", c, "roadWorks"), e("5", d, from = 2000), e("6", d, to = 500))))
        try {
            val j = HereTraffic.geoJson(false, 1000)
            assertEquals("one of its two directions, and the one the traffic has", 2, Regex("\"road_closure\":true").findAll(j).count())
            assertTrue(j.contains("50.902")); assertTrue(!j.contains("50.92")); assertTrue(!j.contains("50.93"))
            assertEquals("later", 3, Regex("\"road_closure\":true").findAll(HereTraffic.geoJson(false, 2500)).count())
        } finally { HereTraffic.hold(emptyMap()) }
    }
}
