package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseRoofsTest {
    private fun r(vararg v: Double) = v
    private val alone = { _: Double, _: Double -> false }
    private val house = r(0.0, 0.0, 6.0, 0.0, 6.0, 10.0, 0.0, 10.0)

    @Test fun aHouseGetsARidgeAlongItsLength() {
        for (o in listOf(house, r(0.0, 10.0, 6.0, 10.0, 6.0, 0.0, 0.0, 0.0))) {   // (either way round)
            val f = HouseRoofs.roofs(o, 5.0, alone)!!.single()
            assertEquals(6.0, Math.hypot(f.c[2] - f.c[0], f.c[3] - f.c[1]), 0.01)   // the gable end is a short side
            assertEquals(3.0 * HouseRoofs.PITCH, f.rise, 0.01)
        }
    }

    @Test fun aTerracesRidgeRunsAlongTheRow() {
        val next = r(6.0, 0.0, 12.0, 0.0, 12.0, 10.0, 6.0, 10.0)
        val p = HouseRoofs.Plots(listOf(house, next))
        val f = HouseRoofs.roofs(house, 5.0) { x, y -> p.other(house, x, y) }!!.single()
        assertEquals(10.0, Math.hypot(f.c[2] - f.c[0], f.c[3] - f.c[1]), 0.01)
    }

    @Test fun anLGetsTwoTheBiggerFirst() {
        val l = HouseRoofs.roofs(r(0.0, 0.0, 12.0, 0.0, 12.0, 6.0, 5.0, 6.0, 5.0, 10.0, 0.0, 10.0), 5.0, alone)
        assertEquals(2, l!!.size); assertTrue(l[0].rise > l[1].rise)
    }

    @Test fun othersKeepTheirFlatRoof() {
        assertNull(HouseRoofs.roofs(house, 12.0, alone))   // too tall
        assertNull(HouseRoofs.roofs(DoubleArray(8) { house[it] * 4 }, 5.0, alone))   // too big
        assertNull(HouseRoofs.roofs(r(0.0, 0.0, 10.0, 0.0, 5.0, 10.0), 5.0, alone))   // a triangle
        assertNull(HouseRoofs.roofs(r(0.0, 0.0, 10.0, 0.0, 14.0, 8.0, 0.0, 4.0), 5.0, alone))   // crooked
    }

    @Test fun theShapeIsNoHeavierThanTheFlatOne() {
        fun b() = listOf(BuildingMesh.Bld(listOf(intArrayOf(2000, 2000, 2060, 2000, 2060, 2100, 2000, 2100)), 5.0, 0.0))
        val flat = BuildingMesh.build(b(), 4096, 0.1, { false }); val slope = BuildingMesh.build(b(), 4096, 0.1, { false }, sloped = true)
        assertNotNull(slope.chunks.single()); assertEquals(1, slope.buildings)
        assertTrue(slope.chunks[0].nSolid <= flat.chunks[0].nSolid)
        // highest point: the ridge, a little above where the flat roof was
        val c = slope.chunks[0]; val top = (0 until c.nVerts).maxOf { i -> val o = i * BuildingMesh.STRIDE + 4; ((c.verts[o].toInt() and 255) or (c.verts[o + 1].toInt() shl 8)) * BuildingMesh.Q }
        assertTrue("$top", top > 5.0 && top < 7.0)
    }
}
