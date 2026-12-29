package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RoundaboutShapeTest {
    private val lat0 = 59.95; private val lon0 = 11.05
    private fun ll(x: Double, y: Double) = LL(lat0 + y / 110540.0, lon0 + x / (111320.0 * Math.cos(Math.toRadians(lat0))))

    /** In from the south, round a ring of [r] m at the origin and out at compass direction [out]. */
    private fun drive(out: Double, r: Double, clockwise: Boolean, step: Double = 15.0): Pair<List<LL>, DoubleArray> {
        val p = ArrayList<LL>()
        for (y in listOf(-300.0, -150.0, -r - 60, -r - 20)) p += ll(0.0, y)
        var a = 180.0; val turn = if (clockwise) (out - 180.0 + 360.0) % 360.0 else (180.0 - out + 360.0) % 360.0
        var done = 0.0
        while (done <= turn) { val t = Math.toRadians(a); p += ll(r * Math.sin(t), r * Math.cos(t)); a += if (clockwise) step else -step; done += step }
        val t = Math.toRadians(out)
        for (d in listOf(r, r + 20, r + 80, r + 400)) p += ll(d * Math.sin(t), d * Math.cos(t))
        val cum = DoubleArray(p.size); for (i in 1 until p.size) cum[i] = cum[i - 1] + Geo.dist(p[i - 1], p[i])
        return p to cum
    }
    private fun gap(a: Double, b: Double) = Math.abs(((a - b) % 360.0 + 540.0) % 360.0 - 180.0)
    private fun line(deg: Double, from: Double, to: Double): DoubleArray { val t = Math.toRadians(deg)
        return listOf(ll(from * Math.sin(t), from * Math.cos(t)), ll(to * Math.sin(t), to * Math.cos(t))).flatMap { listOf(it.lon, it.lat) }.toDoubleArray() }

    @Test fun `the way in and out are read off the route`() {
        for (r in listOf(12.0, 20.0, 35.0)) for (cw in listOf(true, false)) for (out in listOf(0.0, 60.0, 90.0, 240.0, 270.0, 300.0)) {
            val (p, c) = drive(out, r, cw)
            val turn = if (cw) (out + 180.0) % 360.0 else (180.0 - out + 360.0) % 360.0
            if (turn < 90.0) continue
            val g = RoundaboutShape.ring(p, c, c[3], cw)
            // (a quarter turn round a tiny one hardly bends the line: not known is fine there, wrong isn't)
            if (g == null && r < 15.0 && turn <= 90.0) continue
            assertNotNull("r $r cw $cw out $out", g)
            assertTrue("in ${g!!.into} for r $r cw $cw out $out", gap(g.into, 0.0) < 20.0)
            assertTrue("out ${g.out} for r $r cw $cw out $out", gap(g.out, out) < 22.0)
        }
    }

    @Test fun `a fourth exit back to the left isn't drawn like the third`() {
        val (p, c) = drive(235.0, 22.0, false)
        val g = RoundaboutShape.ring(p, c, c[3], false)!!
        assertEquals(-125.0, com.headunit.launcher.ui.roundaboutTurn(g.into, g.out).toDouble(), 20.0)
    }

    @Test fun `only roads that are there are drawn`() {
        val (p, c) = drive(270.0, 20.0, false)
        val g = RoundaboutShape.ring(p, c, c[3], false)!!
        // the way in, the exit, and one road to the north-east drawn as two halves; a street that passes by outside
        val lines = listOf(line(180.0, 20.0, 200.0), line(270.0, 20.0, 200.0), line(40.0, 20.0, 200.0), line(52.0, 20.0, 200.0),
            doubleArrayOf(ll(-200.0, 90.0).lon, ll(-200.0, 90.0).lat, ll(200.0, 90.0).lon, ll(200.0, 90.0).lat))
        val a = RoundaboutShape.arms(g, lines)
        assertEquals(1, a.size); assertTrue("${a[0]}", gap(a[0], 46.0) < 25.0)
        assertEquals(1, com.headunit.launcher.ui.roundaboutArms(g.into, g.out, a)!!.size)
    }

    @Test fun `a straight road or a bend the other way is no roundabout`() {
        val p = (0..20).map { ll(0.0, it * 30.0) }
        val c = DoubleArray(p.size) { it * 30.0 }
        assertNull(RoundaboutShape.ring(p, c, 200.0, false))
        val (q, d) = drive(90.0, 60.0, true)
        assertNull(RoundaboutShape.ring(listOf(q[0], q[1], q[2], ll(200.0, -80.0), ll(500.0, -80.0)), doubleArrayOf(0.0, 150.0, 180.0, 380.0, 680.0), 180.0, false))
        assertTrue(d.isNotEmpty())
    }

    @Test fun `a shape that contradicts the route is left out`() {
        val st = Step(0.0, "ROUNDABOUT_LEFT", "", "", rbTurn = -90.0)
        assertTrue(RoundaboutShape.agrees(RoundaboutShape.Shape(0.0, 235.0, emptyList()), st))
        assertFalse(RoundaboutShape.agrees(RoundaboutShape.Shape(0.0, 90.0, emptyList()), st))
    }
}
