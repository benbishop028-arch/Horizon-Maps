package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FasterWayTest {
    @Test fun `three minutes and a twentieth of the trip is worth saying`() {
        assertTrue(FasterWay.worth(200.0, 1800.0))
        assertFalse(FasterWay.worth(170.0, 1800.0))
        assertFalse("four minutes of a two hour trip", FasterWay.worth(240.0, 7200.0))
    }

    @Test fun `a road with no traffic news doesn't win just for that`() {
        val known = FasterWay.secs(1000.0, 1.0, 60.0, 1.2, 0.1)
        val unknown = FasterWay.secs(1000.0, 0.0, 0.0, 1.2, 0.1)
        assertEquals(1060.0, known, 0.1); assertEquals(1300.0, unknown, 0.1)
        assertEquals("half known", 1150.0, FasterWay.secs(1000.0, 0.5, 0.0, 1.2, 0.1), 0.1)
    }

    @Test fun `close queues count as one and the worst is gone round`() {
        val d = arrayOf(DelaySeg(1000.0, 2000.0, 130.0), DelaySeg(20_000.0, 21_000.0, 100.0), DelaySeg(22_000.0, 24_000.0, 200.0))
        assertEquals(listOf(20_150.0, 22_000.0, 23_850.0), FasterWay.spots(d, 0.0, 50_000.0))
        assertTrue("nothing big enough", FasterWay.spots(arrayOf(DelaySeg(1000.0, 2000.0, 60.0)), 0.0, 9000.0).isEmpty())
        assertTrue("already passed", FasterWay.spots(d, 30_000.0, 50_000.0).isEmpty())
    }

    @Test fun `the square to keep out of is small and closed`() {
        val b = FasterWay.box(LL(50.9, -1.4))
        assertEquals(5, b.size); assertTrue(b.first() == b.last())
        assertEquals(50.0, Geo.dist(b[0], b[1]), 2.0); assertEquals(50.0, Geo.dist(b[1], b[2]), 2.0)
    }

    @Test fun `the time left has the traffic still ahead in it`() {
        val pts = (0..100).map { LL(50.0 + it * 0.001, 0.0) }; val cum = DoubleArray(101) { it * 111.195 }; val len = cum.last()
        val r = Route(pts, cum, emptyList(), len, 1000.0, 0.0, emptyList(), IntArray(101))
        r.live = RouteLive(arrayOf(DelaySeg(len * 0.6, len * 0.8, 300.0)), arrayOf(DelaySeg(0.0, len, 0.0)), 1.0)
        assertEquals(1300.0, FasterWay.left(r, 0.0, 0L, 0.1), 2.0)
        assertEquals("past the queue", 100.0, FasterWay.left(r, len * 0.9, 0L, 0.1), 2.0)
        assertEquals("on the choice", 1000.0, r.shownTime, 0.0); r.nowTime = 1300.0; r.nowDelay = 300.0
        assertEquals(1300.0, r.shownTime, 0.0); assertEquals(300.0, r.shownDelay, 0.0)
    }
}
