package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** GPX tracks: "If you leave the track: Show the way back" (#885). */
class TrackKeeperTest {
    // (north along a line, a point about every 111 m)
    private val north = (0..100).map { LL(40.0 + it * 0.001, -3.0) }

    @Test fun `the nearest point is between the track's points, on the right side of you`() {
        val me = LL(40.0505, -2.998)
        val n = TrackKeeper.nearest(north, me)!!
        assertEquals(50, n.index)
        assertEquals(170.0, n.dist, 3.0)
        assertEquals(Geo.dist(me, n.point), n.dist, 2.0)
        assertTrue(TrackKeeper.onLeft(me, 0.0, n.point))
        assertFalse(TrackKeeper.onLeft(me, 180.0, n.point))
    }

    @Test fun `out and back on one road, it stays with the half you are on`() {
        val both = north + north.reversed()
        assertEquals(20, TrackKeeper.nearest(both, LL(40.0205, -3.0), 18)!!.index)
        val back = TrackKeeper.nearest(both, LL(40.0205, -3.0), 178)!!
        assertTrue("${back.index}", back.index > 170)
    }

    @Test fun `where you were does not hold it back on a track with a point every few metres`() {
        val fine = (0..4000).map { LL(40.0 + it * 0.00005, -3.0) }
        assertEquals(1000, TrackKeeper.nearest(fine, LL(40.050025, -2.9999), 3000)!!.index)
        assertEquals(1000, TrackKeeper.nearest(fine, LL(40.050025, -2.9999), 0)!!.index)
    }

    @Test fun `points of the track behind you are dropped, those ahead kept`() {
        val vias = listOf(north[10], north[30], north[60])
        assertEquals(0, TrackKeeper.passed(north, vias, 5))
        assertEquals(2, TrackKeeper.passed(north, vias, 50))
        assertEquals(3, TrackKeeper.passed(north, vias, 100))
    }

    @Test fun `a track with no line has no nearest point`() = assertEquals(null, TrackKeeper.nearest(listOf(north[0]), north[1]))
}
