package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

class RoadLineTest {
    private val o = LL(45.25, 17.41)
    private val kx = 111320.0 * cos(Math.toRadians(o.lat))
    private fun at(x: Double, y: Double) = LL(o.lat + y / 111320.0, o.lon + x / kx)
    private fun road(cls: String, oneway: Int, vararg p: Double) = TileRoads.Line(cls, false, oneway, false, DoubleArray(p.size) { if (it % 2 == 0) o.lon + p[it] / kx else o.lat + p[it] / 111320.0 })
    private fun line(vararg p: Double) = List(p.size / 2) { at(p[2 * it], p[2 * it + 1]) }
    private fun cum(l: List<LL>) = DoubleArray(l.size).also { for (i in 1 until l.size) it[i] = it[i - 1] + Geo.dist(l[i - 1], l[i]) }
    /** Where the line is drawn [d] metres along [l], in metres from [o]. */
    private fun drawn(l: List<LL>, roads: List<TileRoads.Line>, d: Double): Pair<Double, Double> {
        val c = cum(l); val r = RoadLine.EMPTY.with(0, RoadLine.match(l, c, 0, roads), 0); val off = DoubleArray(2); r.offset(d, off)
        val i = (1 until l.size).first { c[it] >= d || it == l.size - 1 }; val f = (d - c[i - 1]) / (c[i] - c[i - 1])
        val p = LL(l[i - 1].lat + (l[i].lat - l[i - 1].lat) * f, l[i - 1].lon + (l[i].lon - l[i - 1].lon) * f)
        return Pair((p.lon - o.lon) * kx + off[0], (p.lat - o.lat) * 111320.0 + off[1])
    }

    @Test fun aStreetAFewMetresAside() { val y = drawn(line(0.0, 5.0, 1000.0, 5.0), listOf(road("minor", 0, 0.0, 0.0, 1000.0, 0.0)), 500.0).second; assertEquals(0.0, y, 0.8) }
    @Test fun noRoadsNothingMoves() { val y = drawn(line(0.0, 5.0, 1000.0, 5.0), emptyList(), 500.0).second; assertEquals(5.0, y, 0.05) }
    /** The other side of a motorway runs the other way: never onto that, however near. */
    @Test fun neverOntoTheOtherCarriageway() {
        val y = drawn(line(0.0, 7.0, 1000.0, 7.0), listOf(road("motorway", 1, 1000.0, 10.0, 0.0, 10.0), road("motorway", 1, 0.0, 0.0, 1000.0, 0.0)), 500.0).second
        assertTrue("$y", y < 7.1)
    }
    @Test fun notOntoAServiceRoadBesideIt() {
        val y = drawn(line(0.0, 3.0, 1000.0, 3.0), listOf(road("secondary", 0, 0.0, 0.0, 1000.0, 0.0), road("service", 0, 0.0, 7.0, 1000.0, 7.0)), 500.0).second
        assertTrue("$y", y < 3.1)
    }

    /** A town drive with turns, [dx], [dy] metres off the streets it follows. */
    private val town = doubleArrayOf(0.0, 0.0, 400.0, 0.0, 430.0, 380.0, 820.0, 400.0, 820.0, 700.0, 1200.0, 760.0)
    private fun moved(dx: Double, dy: Double) = line(*DoubleArray(town.size) { town[it] + if (it % 2 == 0) dx else dy })
    private val streets = listOf(road("minor", 0, *town), road("minor", 0, -300.0, 0.0, 0.0, 0.0), road("minor", 0, 400.0, 0.0, 800.0, -20.0), road("minor", 0, 820.0, 400.0, 1100.0, 380.0))
    private fun fromStreet(p: Pair<Double, Double>) = (0 until town.size / 2 - 1).minOf { i ->
        val ax = town[2 * i]; val ay = town[2 * i + 1]; val bx = town[2 * i + 2]; val by = town[2 * i + 3]; val l = hypot(bx - ax, by - ay)
        val t = (((p.first - ax) * (bx - ax) + (p.second - ay) * (by - ay)) / (l * l)).coerceIn(0.0, 1.0)
        hypot(p.first - ax - t * (bx - ax), p.second - ay - t * (by - ay)) }

    /** Parts of Malaysia: the whole map some 20 m away, and the line went through the houses. */
    @Test fun aWholeTownAside() {
        val l = moved(15.0, -14.0); assertTrue(fromStreet(Pair(215.0, -14.0)) > 13.0)
        for (d in listOf(200.0, 600.0, 1000.0, 1300.0)) assertTrue("$d", fromStreet(drawn(l, streets, d)) < 2.5)
    }
    /** One straight street in a row of them: it could be any, so the line stays. */
    @Test fun amongStreetsSideBySideItStays() {
        val grid = (-3..3).map { road("minor", 0, -200.0, it * 30.0, 1200.0, it * 30.0) }
        assertEquals(15.0, drawn(line(0.0, 15.0, 1000.0, 15.0), grid, 500.0).second, 0.1)
    }
    @Test fun theWholeMoveIsOnlyWhereItsNeeded() {
        fun shift(l: List<LL>): DoubleArray? { val c = cum(l); val n = (c.last() / RoadLine.STEP).toInt(); val x = DoubleArray(n); val y = DoubleArray(n)
            for (k in 0 until n) { val d = k * RoadLine.STEP; val i = (1 until l.size).first { c[it] >= d }; val f = (d - c[i - 1]) / (c[i] - c[i - 1]); x[k] = (l[i - 1].lon + (l[i].lon - l[i - 1].lon) * f - o.lon) * kx; y[k] = (l[i - 1].lat + (l[i].lat - l[i - 1].lat) * f - o.lat) * 111320.0 }
            return RoadLine.shift(x, y, streets, o, kx, 111320.0) }
        assertNull(shift(moved(0.5, -0.5))); assertNull(shift(moved(300.0, 150.0)))
        val s = shift(moved(15.0, -14.0)); assertNotNull(s); assertTrue(abs(s!![0] + 15.0) < 4.0 && abs(s[1] - 14.0) < 4.0)
    }
    /** Points put in between keep their place along the route: the traffic colours go by it. */
    @Test fun trafficColoursKeepTheirPlace() {
        val l = moved(3.0, -3.0); val c = cum(l); val r = RoadLine.EMPTY.with(0, RoadLine.match(l, c, 0, streets), 0)
        val (pts, idx) = r.line(l, c, 0, l.size - 1)
        assertEquals(pts.size, idx.size); assertEquals(0, idx.first()); assertTrue(idx.toList().zipWithNext().all { (a, b) -> b >= a }); assertEquals((0 until l.size).toSet() - (l.size - 1), idx.toSet() - (l.size - 1))
    }
    @Test fun nothingWorkedOutYetNothingMoves() { val off = doubleArrayOf(9.0, 9.0); RoadLine.EMPTY.offset(500.0, off); assertEquals(0.0, hypot(off[0], off[1]), 0.0); assertEquals(0, RoadLine.EMPTY.size) }
}
