package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class GpxStopsTest {
    private val track = (0..100).map { LL(40.0 + it * 0.001, -3.0) }   // about 11 km north

    @Test fun `named waypoints on the way are the stops, in the order you reach them`() {
        val got = GpxStore.stopsOn(track, listOf("Viewpoint" to LL(40.08, -3.002), "Coffee" to LL(40.02, -3.001), "" to LL(40.05, -3.0), "Elsewhere" to LL(40.05, -3.1)))
        assertEquals(listOf("Coffee", "Viewpoint"), got.map { it.name })
        assertEquals(2224.0, got[0].off, 25.0); assertEquals(8896.0, got[1].off, 60.0)
    }

    @Test fun `never more than twenty-five`() {
        assertEquals(25, GpxStore.stopsOn(track, (0 until 300).map { "p$it" to LL(40.0 + it * 0.0003, -3.0) }).size)
        assertEquals(0, GpxStore.stopsOn(track.take(1), listOf("a" to track[0])).size)
    }
}
