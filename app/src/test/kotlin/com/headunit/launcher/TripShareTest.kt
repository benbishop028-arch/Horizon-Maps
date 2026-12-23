package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class TripShareTest {
    private fun line(n: Int): List<LL> = List(n) { LL(51.0 + it * 0.0001, -1.0 + Math.sin(it / 40.0) * 0.01) }
    private fun route(p: List<LL>): Route {
        val cum = DoubleArray(p.size); for (i in 1 until p.size) cum[i] = cum[i - 1] + Geo.dist(p[i - 1], p[i])
        return Route(p, cum, emptyList(), cum.last(), 100.0, 0.0)
    }

    @Test fun aLongLineIsThinnedButKeepsItsShape() {
        val p = line(20_000); val k = TripShare.thin(p, 480)
        assertTrue(k.size in 50..480); assertEquals(0, k.first()); assertEquals(p.size - 1, k.last())
        assertTrue(k.toList().zipWithNext().all { (a, b) -> a < b })
        assertEquals(2, TripShare.thin(List(50) { LL(51.0 + it * 0.001, -1.0) }, 480).size)
        assertEquals(2, TripShare.thin(List(5) { LL(51.0, -1.0) }, 480).size)
    }

    @Test fun onlyTheWayAheadIsSentAndNeverItsEnd() {
        val p = line(3_000); val r = route(p); val at = p[1_000]
        val l = TripShare.ahead(r, TripShare.thin(p, 480), at, r.cum[1_000])
        assertEquals(0, l.size % 2)
        val sent = l.chunked(2).map { LL(it[0] / 1e5, it[1] / 1e5) }
        assertTrue(Geo.dist(sent.first(), at) < 2.0)
        assertTrue("nothing from behind the car", sent.all { it.lat >= at.lat - 1e-5 })
        assertTrue("nothing near the end", sent.all { Geo.dist(it, p.last()) > TripShare.HIDE - 2.0 })
        assertTrue(sent.size > 10)
    }

    @Test fun nearTheEndCountsByRoadOrStraightLine() {
        val r = route(line(3_000)); val e = r.pts.last()
        fun s(pos: LL, left: Double) = TripShare.State(pos, 0.0, 10.0, 60.0, left, 0.0, r, e, false)
        assertTrue(TripShare.nearEnd(s(e, 4_000.0))); assertTrue(TripShare.nearEnd(s(r.pts[0], 500.0))); assertFalse(TripShare.nearEnd(s(r.pts[0], 30_000.0)))
    }

    @Test fun translated() {
        val codes = listOf("nl", "de", "zhhk", "esar", "sq", "ar", "ko")
        for (c in codes) { val t = I18nTripShare.rows(c); assertEquals(c, 16, t.size); assertTrue(c, t.last().second.contains("{0}")) }
    }
}
