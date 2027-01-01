package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {
    private val z = Zones.read("""[{"n":"Berlin","r":[[52.4,13.2,52.6,13.2,52.6,13.5,52.4,13.5,52.4,13.2]]},{"n":"","r":[[51.4,-0.2,51.6,-0.2,51.6,0.1,51.4,-0.2]]},{"n":"bad","r":[[1,2,3,4]]}]""")

    @Test fun `the world's list`() {
        assertEquals(2, z.size); assertEquals("Berlin", z[0].name); assertTrue(z[1].name.isNotBlank())
        assertTrue(Zones.inside(z[0], LL(52.5, 13.4))); assertFalse(Zones.inside(z[0], LL(52.5, 13.6)))
    }

    @Test fun `only the zones a trip could come near`() {
        assertEquals(listOf("Berlin"), Zones.near(z, listOf(LL(52.1, 11.6), LL(52.4, 14.5))).map { it.name })
        assertEquals(0, Zones.near(z, listOf(LL(48.1, 11.6), LL(48.4, 11.0))).size); assertEquals(0, Zones.near(z, emptyList()).size)
    }

    /** A straight drive east along [lat], from [lon0] to [lon1], a point every 0.01°. */
    private fun drive(lat: Double, lon0: Double, lon1: Double): Route {
        val pts = (0..Math.round((lon1 - lon0) / 0.01).toInt()).map { LL(lat, lon0 + it * 0.01) }
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, emptyList(), cum.last(), 600.0, 0.0)
    }

    @Test fun `a box only round the zones the route goes into`() {
        // ten small zones along the road, listed in the opposite order to the one the road reaches them (Z9 first), and one beside
        // the road that it never enters
        val row = (9 downTo 0).joinToString(",") { i ->
            val w = 10.05 + i * 0.1; val e = w + 0.05
            """{"n":"Z$i","r":[[40.9,$w,41.1,$w,41.1,$e,40.9,$e,40.9,$w]]}"""
        }
        val zs = Zones.read("""[{"n":"Aside","r":[[41.5,10.0,41.6,10.0,41.6,10.1,41.5,10.1,41.5,10.0]]},$row]""")
        val r = drive(41.0, 10.0, 11.1)
        fun west(boxes: List<Pair<LL, LL>>) = boxes.map { Math.round(it.first.lon * 100) / 100.0 }
        // in the order the route reaches them (Z0 to Z9), not the list's, and never the one beside the road
        assertEquals((0 until 10).map { 10.05 + it * 0.1 }.map { Math.round(it * 100) / 100.0 }, west(Zones.boxesFor(r, zs, 0)))
        val (sw, ne) = Zones.boxesFor(r, zs, 0).first()
        assertEquals(40.9, sw.lat, 1e-9); assertEquals(41.1, ne.lat, 1e-9); assertEquals(10.1, ne.lon, 1e-9)
        // with roads already avoided, only as many as fit in TomTom's ten: the first three the route reaches
        assertEquals(listOf(10.05, 10.15, 10.25), west(Zones.boxesFor(r, zs, 7)))
        assertEquals(0, Zones.boxesFor(r, zs, 10).size)
        // a route that misses them all needs none
        assertEquals(0, Zones.boxesFor(drive(42.0, 10.0, 11.1), zs, 0).size)
    }

    @Test fun `a route that only clips a corner of a zone counts`() {
        // a zone 0.003° wide sitting between two of the route's points (0.01° apart), with its corner over the road
        val zs = Zones.read("""[{"n":"Clip","r":[[40.999,10.004,41.002,10.004,41.002,10.007,40.999,10.007,40.999,10.004]]}]""")
        val r = drive(41.0, 10.0, 10.05)
        assertEquals(listOf("Clip"), Zones.touched(r, zs).map { it.first.name })
        assertEquals(1, Zones.boxesFor(r, zs, 0).size)
        // one that passes just beside it doesn't
        assertEquals(0, Zones.touched(drive(40.998, 10.0, 10.05), zs).size)
    }

    @Test fun `two zones on one stretch come in the order the route reaches them`() {
        // both between the same two points of the route (0.01° apart), the later one listed first
        val zs = Zones.read("""[{"n":"Later","r":[[40.999,10.007,41.001,10.007,41.001,10.009,40.999,10.009,40.999,10.007]]},""" +
            """{"n":"Earlier","r":[[40.999,10.001,41.001,10.001,41.001,10.003,40.999,10.003,40.999,10.001]]}]""")
        val r = drive(41.0, 10.0, 10.05)
        assertEquals(listOf("Earlier", "Later"), Zones.touched(r, zs).map { it.first.name })
        // with room for one box, it goes round the one reached first
        val one = Zones.boxesFor(r, zs, 9)
        assertEquals(1, one.size); assertEquals(10.001, one[0].first.lon, 1e-9)
    }
}
