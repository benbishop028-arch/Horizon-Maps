package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RouteStripTest {
    private fun my(lat: Double) = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    private val mx = (-0.1275 + 180) / 360; private val y0 = my(51.5)
    @Test fun aStreetIsAStripEitherSideOfIt() {
        val s = RouteStrip(); val m = 1 / 111_320.0 / Math.cos(Math.toRadians(51.5))
        // 100 m due east from the middle
        assertEquals(6, s.points(listOf(LL(51.5, -0.1275), LL(51.5, -0.1275 + 100 * m)), mx, y0, 400.0))
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        for (i in 0 until 6) { xs += s.buf.get(i * 4) + 5f * s.buf.get(i * 4 + 2); ys += s.buf.get(i * 4 + 1) + 5f * s.buf.get(i * 4 + 3) }
        assertEquals(-5f, xs.minOrNull()!!, 0.3f); assertEquals(105f, xs.maxOrNull()!!, 0.5f); assertEquals(-5f, ys.minOrNull()!!, 0.1f); assertEquals(5f, ys.maxOrNull()!!, 0.1f)
        // two triangles that make up the whole of it
        fun area(a: Int) = Math.abs((xs[a + 1] - xs[a]) * (ys[a + 2] - ys[a]) - (xs[a + 2] - xs[a]) * (ys[a + 1] - ys[a])) / 2
        assertEquals(1100f, area(0) + area(3), 12f)
    }
    @Test fun aLongRouteKeepsOnlyWhatIsNearAndNeverRunsOver() {
        val far = (0..40_000).map { LL(51.5 + (it - 20_000) * 0.0001, -0.1275) }
        val s = RouteStrip(); val n = s.points(far, mx, y0, 400.0)
        assertTrue("$n", n in 200..700)
        assertEquals(RouteStrip.MOST * 6, s.points((0..5000).map { LL(51.5 + (it % 2) * 0.001, -0.1275 + it * 1e-6) }, mx, y0, 400.0))
        assertEquals(0, s.points(emptyList(), mx, y0, 400.0))
    }
    @Test fun itIsAsWideAsTheLine() {
        val st = listOf(10.0 to 3.0, 13.0 to 6.5, 20.0 to 42.0)
        assertEquals(3.0, RouteStrip.width(st, 5.0), 1e-9); assertEquals(6.5, RouteStrip.width(st, 13.0), 1e-9); assertEquals(42.0, RouteStrip.width(st, 21.0), 1e-9)
        assertTrue(RouteStrip.width(st, 16.0) in 6.5..24.0)
    }
}
