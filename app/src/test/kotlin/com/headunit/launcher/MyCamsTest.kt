package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class MyCamsTest {
    // (a road running north; 0.001 of latitude is about 111 m)
    private fun n(m: Double, e: Double = 0.0) = LL(51.0 + m / 111_195.0, e / 70_000.0)
    private fun cam(side: Int, dir: Double = 0.0) = MyCams.Item(1, false, listOf(n(400.0)), dir, side, 48.28, "A1")
    private fun zone(side: Int) = MyCams.Item(2, true, (0..10).map { n(400.0 + it * 80) }, -1.0, side)

    @Test fun aCameraWarnsOnlyTheSideItWatches() {
        val at = n(0.0)
        assertEquals(400.0, MyCams.ahead(listOf(cam(MyCams.MINE)), at, 0.0, 500.0)!!.dist, 3.0)
        assertNull(MyCams.ahead(listOf(cam(MyCams.OTHER)), at, 0.0, 500.0))
        assertNotNull(MyCams.ahead(listOf(cam(MyCams.BOTH)), at, 0.0, 500.0))
        // coming the other way
        assertNotNull(MyCams.ahead(listOf(cam(MyCams.OTHER)), n(800.0), 180.0, 500.0))
        assertNull(MyCams.ahead(listOf(cam(MyCams.MINE)), n(800.0), 180.0, 500.0))
        // passed, too far, on a road alongside, and a direction that isn't known
        assertNull(MyCams.ahead(listOf(cam(MyCams.BOTH)), n(500.0), 0.0, 500.0))
        assertNull(MyCams.ahead(listOf(cam(MyCams.BOTH)), n(-300.0), 0.0, 500.0))
        assertNull(MyCams.ahead(listOf(cam(MyCams.BOTH)), n(0.0, 80.0), 0.0, 500.0))
        assertNotNull(MyCams.ahead(listOf(cam(MyCams.MINE, -1.0)), n(800.0), 180.0, 500.0))
    }

    @Test fun aZoneWarnsBeforeItAndAllTheWayThrough() {
        val z = listOf(zone(MyCams.MINE))
        MyCams.ahead(z, n(0.0), 0.0, 500.0)!!.let { assertFalse(it.inside); assertEquals(400.0, it.dist, 3.0) }
        MyCams.ahead(z, n(700.0), 0.0, 500.0)!!.let { assertTrue(it.inside); assertEquals(500.0, it.dist, 5.0) }
        assertNull(MyCams.ahead(z, n(1210.0), 0.0, 500.0))
        assertNull(MyCams.ahead(z, n(700.0), 180.0, 500.0))
        // the other side starts at the far end
        MyCams.ahead(listOf(zone(MyCams.OTHER)), n(1500.0), 180.0, 500.0)!!.let { assertFalse(it.inside); assertEquals(300.0, it.dist, 3.0) }
        MyCams.ahead(listOf(zone(MyCams.BOTH)), n(700.0), 180.0, 500.0)!!.let { assertTrue(it.inside); assertEquals(300.0, it.dist, 5.0) }
    }

    @Test fun theyreFoundAlongARoute() {
        val pts = (0..40).map { n(it * 50.0) }
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val s = MyCams.along(listOf(cam(MyCams.MINE), cam(MyCams.OTHER).copy(id = 3), zone(MyCams.MINE), zone(MyCams.OTHER).copy(id = 4)), pts, cum)
        assertEquals(listOf(1L, 2L), s.map { it.item.id }.sorted())
        val z = listOf(s.first { it.item.zone })
        assertEquals(1200.0, z[0].end, 8.0)
        assertNull(MyCams.next(z, 0.0, 300.0))
        assertFalse(MyCams.next(z, 0.0, 500.0)!!.inside)
        assertTrue(MyCams.next(z, 800.0, 500.0)!!.inside)
        assertNull(MyCams.next(z, 1300.0, 500.0))
        // a route that only crosses the zone's road
        val across = (0..40).map { n(700.0, (it - 20) * 50.0) }
        val c2 = DoubleArray(across.size); for (i in 1 until across.size) c2[i] = c2[i - 1] + Geo.dist(across[i - 1], across[i])
        assertTrue(MyCams.along(listOf(zone(MyCams.BOTH)), across, c2).isEmpty())
    }

    @Test fun theySurviveBeingSavedAndABadFileDoesNoHarm() {
        val l = listOf(cam(MyCams.OTHER, 123.4), zone(MyCams.BOTH))
        val back = MyCams.parse(MyCams.write(l))
        assertEquals(2, back.size)
        assertEquals(123.4, back[0].dir, 0.01); assertEquals(MyCams.OTHER, back[0].side); assertEquals(48.28, back[0].kmh, 0.001); assertEquals("A1", back[0].road)
        assertEquals(11, back[1].pts.size); assertEquals(l[1].pts[5].lat, back[1].pts[5].lat, 2e-5)
        assertTrue(MyCams.parse("not a list").isEmpty()); assertTrue(MyCams.parse("[{\"id\":1},{\"id\":2,\"pts\":[999,0]}]").isEmpty())
        assertEquals("", MyCams.write(emptyList()))
        assertEquals(400, MyCams.thin((0..2000).map { n(it * 30.0) }).size)
    }
}
