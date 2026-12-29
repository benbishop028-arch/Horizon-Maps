package com.headunit.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Live traffic put on a route planned from the device's own roads (#776). */
class SameRoadTest {
    // (the same straight road, about 11 km, drawn by one through points 1.1 km apart and by the other through points 0.4 km apart, 5 m to the side)
    private val live = (0..10).map { LL(51.0 + it * 0.01, 7.0) }
    private val mine = (0..25).map { LL(51.0 + it * 0.004 + 0.0003, 7.00007) }

    @Test fun `the same road through other points gets the live colours`() {
        val sev = IntArray(10) { if (it in 4..5) 2 else 0 }
        val got = SameRoad.levels(live, sev, mine, 24)
        assertTrue(got.none { it < 0 })
        assertEquals(2, got[12]); assertEquals(0, got[2]); assertEquals(0, got[20])
    }

    @Test fun `another road gets nothing`() {
        val got = SameRoad.levels(live, IntArray(10) { 1 }, mine.map { LL(it.lat, it.lon + 0.002) }, 25)
        assertTrue(got.all { it == -1 })
    }

    @Test fun `nothing to go on`() {
        assertArrayEquals(intArrayOf(-1, -1), SameRoad.levels(emptyList(), IntArray(0), mine, 2))
        assertEquals(1, HorizonTraffic.room(mine.take(2)).size)
    }
}
