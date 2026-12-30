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

    @Test fun `a jam hours away counts for less, and more as you get nearer`() {
        val km = 1000.0
        // (500 km at 90 km/h)
        val l = RouteLive(arrayOf(DelaySeg(20 * km, 22 * km, 600.0), DelaySeg(168 * km, 170 * km, 600.0), DelaySeg(400 * km, 402 * km, 600.0)), arrayOf(DelaySeg(0.0, 500 * km, 0.0)), 1.0, 3600.0 / 90_000)
        assertEquals("the near one in full, half of the one two hours away, none of the last", 900.0, l.late(0.0), 15.0)
        assertEquals("two hours on, with a little of the last", 657.0, l.late(150 * km), 10.0)
        assertEquals("the last in full when it's near", 600.0, l.late(380 * km), 1.0)
        assertTrue(l.known(0.0) in 160 * km..176 * km)
        assertEquals("a short trip is as it was", 100 * km / 2, RouteLive(emptyArray(), arrayOf(DelaySeg(0.0, 50 * km, 0.0)), 1.0, 0.04).known(0.0), 1.0)
        assertEquals("the far one isn't worth going round yet", 1, FasterWay.spots(l.counted(0.0).drop(2).toTypedArray(), 0.0, 500 * km).size.let { if (it == 0) 1 else 0 })
    }

    @Test fun `a long trip isn't all in the rush hour it leaves in`() {
        val at = java.util.Calendar.getInstance().apply { set(2026, 5, 10, 17, 30, 0) }.timeInMillis
        assertEquals("short", JourneyTimes.usualFactor(25.0, at), JourneyTimes.usualOver(25.0, at, 1200.0), 0.001)
        assertTrue(JourneyTimes.usualOver(25.0, at, 5 * 3600.0) < JourneyTimes.usualFactor(25.0, at) - 0.08)
    }

    @Test fun `each size of square is there until it is asked for again`() {
        for (z in listOf(8, 10, 13)) for (close in listOf(true, false)) assertTrue(HereTraffic.old(z) > HereTraffic.renewFrom(z, close) + 15 * 60_000L)
        assertTrue(HereTraffic.renewFrom(13, true) < HereTraffic.renewFrom(13, false)); assertTrue(HereTraffic.renewFrom(10, true) < HereTraffic.renewFrom(8, true))
    }
}
