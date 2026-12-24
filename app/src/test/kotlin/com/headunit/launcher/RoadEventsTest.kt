package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadEventsTest {
    private fun text(q: Int) = """{"format":1,"square":$q,"at":1000,"incidents":[["roadClosed-a","roadClosed","M3",0,0,[5099197,-136013,5102913,-132767],0],
        ["roadWorks-b","roadWorks","",0,1,[5090000,-140000,5090100,-140000],1],["jam-c","jam","M3",1800,0,[5097028,-137808,5099197,-136013],0],["new-d","aliens","",0,0,[1,2],0],["roadWorks-e","roadWorks","",0,0,[5095000,-139000]]]}"""

    @Test fun `a square's closures, works and delays`() {
        val (l, at) = RoadEvents.read(text(7), 7); assertEquals(1_000_000L, at)
        assertEquals(listOf("hz-roadClosed-a", "hz-roadWorks-b", "hz-jam-c", "hz-roadWorks-e"), l.map { it.inc.id }); assertEquals(1800, l[2].inc.delaySec); assertEquals("M3", l[0].inc.text)
        assertEquals(50.99197, l[0].inc.pts[0].lat, 1e-9); assertEquals(-1.32767, l[0].inc.pts[1].lon, 1e-9)
        assertThrows(Exception::class.java) { RoadEvents.read(text(7), 8) }
    }

    @Test fun `both ways along a street for a route, and no small streets on the map`() {
        val l = RoadEvents.read(text(7), 7).first
        val route = RoadEvents.pick(l, -2.0, 50.0, -1.0, 52.0, true); assertEquals(5, route.size)
        val (go, back) = route.filter { it.id.startsWith("hz-roadWorks-b") }; assertEquals(go.pts, back.pts.reversed()); assertEquals("hz-roadWorks-b-r", back.id)
        assertEquals(listOf("hz-roadClosed-a", "hz-jam-c", "hz-roadWorks-e"), RoadEvents.pick(l, -2.0, 50.0, -1.0, 52.0, false).map { it.id })
        // (a long closure counts when it only passes through the box, with none of its points in it)
        assertEquals(listOf("hz-roadClosed-a"), RoadEvents.pick(l, -1.345, 51.005, -1.340, 51.010, false).map { it.id })
        assertEquals(0, RoadEvents.pick(l, 0.0, 51.0, 1.0, 52.0, true).size)
    }

    @Test fun `the squares of a box, and where it works`() {
        val l = RoadEvents.squares(-1.5, 50.9, -1.2, 51.1); assertEquals(4, l.size); assertTrue(LiveSquares.square(51.1, -1.2) in l && LiveSquares.square(50.9, -1.5) in l)
        assertTrue(RoadEvents.squares(-6.0, 50.0, 2.0, 55.0).size <= 30)
        RoadEvents.base = "https://x.example"; assertTrue(RoadEvents.covers(LL(50.9, -1.4))); assertFalse(RoadEvents.covers(LL(40.4, -3.7)))
        RoadEvents.base = ""; assertFalse(RoadEvents.covers(LL(50.9, -1.4)))
    }

    @Test fun `on the route, going your way`() {
        // (a long straight road north, with a point only every 5 km, as routes on a motorway have)
        val pts = (0..4).map { LL(51.0 + it * 0.045, -1.0) }; val cum = DoubleArray(5); for (i in 1..4) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        fun off(vararg l: LL) = RoadEvents.along(l.toList(), pts, cum, 0.0, 40_000.0)
        assertEquals(2226.0, off(LL(51.02, -1.0001)), 20.0)
        assertEquals(-1.0, off(LL(51.02, -1.001)), 0.0)
        assertEquals(2226.0, off(LL(51.02, -1.0), LL(51.03, -1.0)), 20.0)
        assertEquals("the other way", -1.0, off(LL(51.03, -1.0), LL(51.02, -1.0)), 0.0)
        assertEquals("a street that crosses it", -1.0, off(LL(51.02, -1.0), LL(51.02, -0.99)), 0.0)
        assertEquals("a slip road pulling away", -1.0, off(LL(51.02, -1.0), LL(51.0205, -0.9998), LL(51.025, -0.995)), 0.0)
        fun inc(id: String, p: LL) = Incident(id, "roadWorks", "", 0, listOf(p))
        val near = listOf(inc("a", LL(51.02, -1.0001)), inc("far", LL(51.02, -0.95)), inc("behind", LL(51.0, -1.0)))
        assertEquals(listOf("a"), RoadEvents.beside(near, pts, cum, 1500.0, 40_000.0).map { it.id }.filter { it != "behind" })
        val many = (0 until 4000).map { inc("$it", LL(51.0 + it % 60 * 0.003, -1.1 + it / 60 * 0.003)) }
        assertTrue(RoadEvents.beside(many, pts, cum, 0.0, 40_000.0).size < 500)
    }

    @Test fun `said in every language`() { for (c in listOf("nl", "de", "cy", "sq", "ja")) assertEquals(if (c == "cy") 0 else 1, I18nRoadEvents.rows(c).size) }
}
