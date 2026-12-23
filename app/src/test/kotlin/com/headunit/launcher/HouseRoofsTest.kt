package com.headunit.launcher

import org.junit.Assert.assertEquals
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
            assertEquals(3.0, f.half, 0.01); assertEquals(1.0, Math.abs(f.ux), 0.01)   // the slopes face the long sides
            assertEquals(3.0 * HouseRoofs.PITCH, f.rise, 0.01)
        }
    }

    @Test fun aTerracesRidgeRunsAlongTheRow() {
        val next = r(6.0, 0.0, 12.0, 0.0, 12.0, 10.0, 6.0, 10.0)
        val p = HouseRoofs.Plots(listOf(house, next))
        val f = HouseRoofs.roofs(house, 5.0) { x, y -> p.other(house, x, y) }!!.single()
        assertEquals(5.0, f.half, 0.01); assertEquals(1.0, Math.abs(f.uy), 0.01)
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

    /** Every corner of the shape as x, y, z. */
    private fun points(m: BuildingMesh.Mesh) = m.chunks.flatMap { c -> (0 until c.nVerts).map { i -> List(3) { k -> val o = i * BuildingMesh.STRIDE + 2 * k; ((c.verts[o].toInt() and 255) or (c.verts[o + 1].toInt() shl 8)) * BuildingMesh.Q } } }

    @Test fun theRoofNeverHangsOutPastTheRoundedWalls() {
        val b = listOf(BuildingMesh.Bld(listOf(intArrayOf(2000, 2000, 2060, 2000, 2060, 2100, 2000, 2100)), 5.0, 0.0))
        val m = BuildingMesh.build(b, 4096, 0.1, { false }, sloped = true); val c = m.chunks.single(); val p = points(m)
        val solid = (0 until c.nSolid).map { p[c.solid[it].toInt() and 0xFFFF] }
        val foot = solid.filter { it[2] == 0.0 }; val x1 = foot.maxOf { it[0] }; val y1 = foot.maxOf { it[1] }
        // the walls' corners are cut back, and nothing above stands in the corner cut off
        assertTrue(foot.none { it[0] > x1 - 0.1 && it[1] > y1 - 0.1 }); assertTrue(solid.none { it[0] > x1 - 0.1 && it[1] > y1 - 0.1 })
        val top = solid.maxOf { it[2] }; assertTrue("$top", top > 5.0 && top < 6.5)
        // watertight: each edge of the upper shape is shared by two triangles, except the foot of the walls
        val edges = HashMap<Set<List<Double>>, Int>()
        for (t in solid.chunked(3)) for (k in 0..2) { val e = setOf(t[k], t[(k + 1) % 3]); if (e.size == 2 && e.any { it[2] > 0.0 }) edges.merge(e, 1, Int::plus) }
        assertTrue(edges.values.all { it == 2 })
    }
}
