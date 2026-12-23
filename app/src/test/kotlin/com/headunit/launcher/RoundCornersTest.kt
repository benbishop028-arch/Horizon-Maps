package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RoundCornersTest {
    private val k = 111320.0 * Math.cos(Math.toRadians(51.0))
    private fun p(x: Double, y: Double) = LL(51.0 + y / 110574.0, -1.0 + x / k)
    private fun turn(a: LL, b: LL, c: LL): Double { val d = Geo.bearing(b, c) - Geo.bearing(a, b); return abs(((d + 540.0) % 360.0) - 180.0) }

    @Test fun aSquareCornerBecomesACurveThatStaysCloseToIt() {
        val pts = listOf(p(0.0, 0.0), p(0.0, 100.0), p(100.0, 100.0))
        val (out, idx) = MapRouteGeometry.roundCorners(pts)
        assertEquals(pts.first(), out.first()); assertEquals(pts.last(), out.last())
        for (i in 1 until out.size - 1) assertTrue(turn(out[i - 1], out[i], out[i + 1]) < 25.0)
        assertTrue(out.minOf { Geo.dist(it, pts[1]) } < 5.0)
        // (the traffic colours: every point knows which piece of road it's on, in order, both pieces there)
        assertEquals(out.size, idx!!.size); assertEquals(idx.sorted(), idx.toList()); assertEquals(setOf(0, 1, 2), idx.toSet())
    }

    @Test fun aRoundaboutComesOutRound() {
        val pts = (0..8).map { val a = Math.toRadians(it * 40.0); p(15 * Math.sin(a), 15 * Math.cos(a)) }
        val out = MapRouteGeometry.roundCorners(pts).first
        for (i in 1 until out.size - 1) assertTrue(turn(out[i - 1], out[i], out[i + 1]) < 22.0)
    }

    @Test fun straightRoadsAndTurningRoundAreLeftAlone() {
        val straight = listOf(p(0.0, 0.0), p(0.0, 50.0), p(1.0, 100.0)); assertSame(straight, MapRouteGeometry.roundCorners(straight).first)
        val back = listOf(p(0.0, 0.0), p(0.0, 50.0), p(1.0, 0.0)); assertSame(back, MapRouteGeometry.roundCorners(back).first)
        val two = straight.take(2); assertSame(two, MapRouteGeometry.roundCorners(two).first)
    }
}
