package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleighTest {
    @Test fun `the shapes hold together and stay light`() {
        for (s in listOf(SleighModel.reindeer(), SleighModel.sleigh())) { val n = s.v.size / SleighModel.STRIDE; assertTrue(s.v.none { it.isNaN() }); assertTrue(s.i.all { (it.toInt() and 0xFFFF) < n }); assertTrue("${s.i.size / 3}", s.i.size / 3 < 2600) }
    }

    /** On a phone and on a wide head unit: every way he crosses the view, in the sky, right way up, and ends out of sight or far off. */
    @Test fun `every way crosses the sky`() {
        for ((w, sky, h) in listOf(Triple(1440.0, 800.0, 3120.0), Triple(1280.0, 90.0, 720.0))) for (way in 0 until SleighModel.ways) for (mirror in listOf(false, true)) {
            val f = h / 2 / Math.tan(0.6435011087932844 / 2); val g = SleighModel.flight(way, mirror, w, sky, f, 217.0); val v = FloatArray(9); SleighModel.view(90.0, 217.0, v); val m = FloatArray(16)
            fun seen(t: Double, k: Int): Boolean { g.place(k, t, m); val x = v[0] * m[12] + v[3] * m[13] + v[6] * m[14]; val y = v[1] * m[12] + v[4] * m[13] + v[7] * m[14]; val z = v[2] * m[12] + v[5] * m[13] + v[8] * m[14]; return z > 1 && Math.abs(x / z) < w / 2 / f && y / z * f in -30.0..sky && z < g.near * 5 }
            assertTrue(g.seconds in 12.0..24.0); var n = 0; var t = 0.0
            while (t < g.seconds) { if (seen(t, 9)) n++; g.place(9, t, m); assertTrue("upright", m[10] > 0.6); assertTrue("above the horizon", m[14] > -4); t += 0.25 }
            assertTrue("way $way seen for ${n / 4.0} s of ${g.seconds}", n / 4.0 > 4.0); assertTrue("gone at the end, way $way", !seen(g.seconds, 9))
        }
    }

    @Test fun `each stands straight, and the speed is even`() {
        val g = SleighModel.flight(1, false, 1440.0, 800.0, 4680.0, 0.0); val m = FloatArray(16); val a = DoubleArray(3); val b = DoubleArray(3)
        for (i in 0..60) { g.place(i % 10, i / 60.0 * g.seconds, m); for (c in 0..2) assertEquals(1.0, Math.sqrt((0..2).sumOf { (m[4 * c + it] * m[4 * c + it]).toDouble() }), 0.01); assertEquals(0.0, (0..2).sumOf { (m[it] * m[4 + it]).toDouble() }, 0.01); assertEquals(0.0, (0..2).sumOf { (m[it] * m[8 + it]).toDouble() }, 0.01) }
        for (i in 1..40) { g.at(g.length * i / 41, a); g.at(g.length * i / 41 + 1, b); assertEquals(1.0, Math.sqrt((0..2).sumOf { (a[it] - b[it]) * (a[it] - b[it]) }), 0.03) }
    }
}
