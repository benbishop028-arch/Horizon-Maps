package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Finding where a planned route leaves a GPX track, and the points that bring it back (#845). */
class TrackHugTest {
    // 2 km north, 1 km east, 2 km north again
    private val track = (0..20).map { LL(50.0 + it * 0.0009, 5.0) } + (1..10).map { LL(50.018, 5.0 + it * 0.0014) } + (1..20).map { LL(50.018 + it * 0.0009, 5.014) }

    @Test fun `a route along the track is left alone`() {
        assertTrue(GpxStore.strays(track, listOf(track.first(), LL(50.018, 5.0), LL(50.018, 5.014), track.last())).isEmpty())
        assertTrue(GpxStore.strays(track, listOf(track.first())).isEmpty())
    }

    @Test fun `a short cut gets points on the stretch it misses, in order`() {
        val cut = listOf(track.first(), LL(50.009, 5.0), LL(50.027, 5.014), track.last())
        val s = GpxStore.strays(track, cut)
        assertTrue(s.isNotEmpty() && s == s.sorted() && s.all { it in 11..40 })
    }

    @Test fun `one stray point in a dense track is no short cut`() {
        val t = (0..200).map { LL(50.0 + it * 0.0001, if (it == 90) 5.002 else 5.0) }
        assertTrue(GpxStore.strays(t.mapIndexed { i, p -> if (i == 90) LL(p.lat, 5.00095) else p }, listOf(t.first(), t.last())).isEmpty())
    }

    @Test fun `the new points go in where they come along the track`() {
        assertEquals(listOf(track[5], track[12], track[30], track[33]), GpxStore.withMore(track, listOf(track[5], track[30]), listOf(12, 33)))
    }
}
