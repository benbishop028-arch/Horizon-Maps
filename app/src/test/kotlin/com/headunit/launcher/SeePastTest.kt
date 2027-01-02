package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SeePastTest {
    // a building 20 m long (along x) and 10 m wide round (0, 0), 30 m high; the eye 200 m south of it and 200 m up
    private val s = FloatArray(7).also { SeePast.shape(doubleArrayOf(-10.0, -5.0, 10.0, -5.0, 10.0, 5.0, -10.0, 5.0), 30.0, it, 0) }
    private fun hides(x: Float, y: Float, eh: Double = 200.0) = SeePast.hides(s, 0, floatArrayOf(x, y), 1, 0.0, 200.0, eh)

    @Test fun onlyWhatStandsInFront() {
        assertTrue(hides(0f, -15f))      // a road just behind it
        assertFalse(hides(0f, 15f))      // a road in front of it
        assertFalse(hides(0f, -80f))     // far enough behind to be seen over it
        assertTrue(hides(0f, -80f, 60.0))   // until the map is tilted further
        assertFalse(hides(60f, -15f))    // to one side
        assertTrue(SeePast.hides(-10f, -5f, 10f, 5f, 30f, floatArrayOf(60f, -15f, 0f, -15f), 2, 0.0, 200.0, 200.0))
    }

    @Test fun lookingARunAtATimeChangesNothing() {
        val r = java.util.Random(7); var yes = 0
        repeat(20_000) {
            val n = r.nextInt(130); var x = r.nextFloat() * 200 - 100; var y = r.nextFloat() * 200 - 100
            val at = FloatArray(2 * n) { i -> if (i % 2 == 0) { x += r.nextFloat() * 30 - 10; x } else { y += r.nextFloat() * 30 - 10; y } }
            val a = r.nextDouble() * 6.28; val cx = r.nextDouble() * 800 - 300; val cy = r.nextDouble() * 800 - 300
            val b = floatArrayOf(cx.toFloat(), cy.toFloat(), Math.cos(a).toFloat(), Math.sin(a).toFloat(), 5 + r.nextFloat() * 20, 3 + r.nextFloat() * 8, 4 + r.nextFloat() * 150)
            val ex = r.nextDouble() * 800 - 400; val ey = r.nextDouble() * 800 - 400; val eh = 20 + r.nextDouble() * 400
            val want = SeePast.hides(b, 0, at, n, ex, ey, eh); if (want) yes++
            assertEquals(want, SeePast.hides(b, 0, at, n, SeePast.spans(at, n, FloatArray(0)), ex, ey, eh))
            val w = b[4]; val h = b[5]; val spans = SeePast.spans(at, n, FloatArray(200))
            assertEquals(SeePast.hides(b[0] - w, b[1] - h, b[0] + w, b[1] + h, b[6], at, n, ex, ey, eh), SeePast.hides(b[0] - w, b[1] - h, b[0] + w, b[1] + h, b[6], at, n, spans, ex, ey, eh))
        }
        assertTrue(yes in 1000..19_000)
    }

    @Test fun boxFollowsTheLongestWall() {
        val c = Math.sqrt(0.5); val r = doubleArrayOf(-20.0, -5.0, 20.0, -5.0, 20.0, 5.0, -20.0, 5.0)
        val t = DoubleArray(8) { if (it % 2 == 0) 100 + (r[it] - r[it + 1]) * c else 50 + (r[it - 1] + r[it]) * c }
        val o = FloatArray(7); SeePast.shape(t, 12.0, o, 0)
        assertEquals(100f, o[0], 0.01f); assertEquals(50f, o[1], 0.01f); assertEquals(20f, o[4], 0.01f); assertEquals(5f, o[5], 0.01f); assertEquals(12f, o[6], 0f)
    }

    @Test fun findsTheEye() {
        // looking straight down from 300 m over (40, -20): across, down the screen and how far away
        val m = floatArrayOf(2f, 0f, 0f, 0f, 0f, -2f, 0f, 0f, 0f, 0f, -1f, -1f, -80f, -40f, 290f, 300f)
        val e = SeePast.eye(m)!!
        assertEquals(40.0, e[0], 1e-6); assertEquals(-20.0, e[1], 1e-6); assertEquals(300.0, e[2], 1e-6)
        assertNull(SeePast.eye(FloatArray(16)))
    }

    @Test fun pointsStartWhereYouAre() {
        val r = (0..400).map { LL(51.5 + it * 0.0001, -0.1) }
        val a = SeePast.points(r, 0); val b = SeePast.points(r, 100)
        assertTrue(a.size / 2 in 90..140); assertTrue(b[1] < a[1])
        assertEquals(0, SeePast.points(emptyList(), 0).size); assertEquals(0, SeePast.points(r, 900).size)
    }

    @Test fun everyBuildingKnowsItsOwnTriangles() {
        val sq = { x: Int, y: Int -> intArrayOf(x, y, x + 40, y, x + 40, y + 40, x, y + 40) }
        val m = BuildingMesh.build((0 until 60).map { BuildingMesh.Bld(listOf(sq(100 + it % 10 * 380, 100 + it / 10 * 600)), 12.0 + it, 0.0) }, 4096, 0.4, { false })
        for (c in m.chunks) {
            val o = c.blocks.one
            assertEquals(c.nSolid, o.first.last()); assertEquals(m.buildings, o.see.size)
            for (k in 0 until c.blocks.n) { assertEquals(c.blocks.at[4 * k], o.first[o.from[k]]); assertEquals(c.blocks.at[4 * k] + c.blocks.at[4 * k + 1], o.first[o.from[k + 1]]) }
        }
    }
}
