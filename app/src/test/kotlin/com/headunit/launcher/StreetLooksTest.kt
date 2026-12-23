package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreetLooksTest {
    @Test fun aJunctionsLightsThinOutFurtherAway() {
        // six lights at one junction and one 200 m off
        val a = floatArrayOf(0f, 0f, 1f, 0f, 9f, 0f, 2f, 0f, 30f, 0f, 3f, 0f, 38f, 0f, 4f, 0f, 0f, 28f, 5f, 0f, 6f, 30f, 6f, 0f, 200f, 0f, 7f, 0f)
        val (order, far, mid) = StreetModels.spread(a)
        assertEquals((0..6).toList(), order.sorted())
        assertEquals(listOf(0, 6), order.take(far)); assertEquals(4, mid)
    }

    @Test fun lightsStayNearRealSize() {
        for (z in 14..20) assertTrue(Furniture.sizeAt(Furniture.SIGNAL_SIZE, z.toDouble()) <= 5.0)
        assertTrue(3.7 * Furniture.sizeAt(Furniture.SIGNAL_SIZE, 16.0) < 14.0)
    }

    @Test fun treesAreWholeAndLight() {
        val (v, idx, r) = TreeShapes.shapes
        assertEquals(2 * TreeShapes.KINDS, r.size); assertEquals(idx.size, (0 until TreeShapes.KINDS).sumOf { r[2 * it + 1] })
        assertTrue(v.none { it.isNaN() }); assertTrue(idx.all { (it.toInt() and 0xFFFF) < v.size / 9 })
        for (k in 0 until TreeShapes.KINDS) {
            assertTrue(r[2 * k + 1] / 3 <= 340)
            // no wider than the room TreeSpots keeps for it
            for (i in r[2 * k] until r[2 * k] + r[2 * k + 1]) { val c = (idx[i].toInt() and 0xFFFF) * 9; assertTrue(Math.hypot(v[c].toDouble(), v[c + 1].toDouble()) <= TreeSpots.crown(k, 1.0) + 0.01) }
        }
    }
}
