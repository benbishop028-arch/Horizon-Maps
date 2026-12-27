package com.headunit.launcher

/**
 * Which 3D buildings stand between you and the route ahead (plain Kotlin, no Android, so it can be checked on a computer). Those are drawn
 * see-through, whole, over everything behind them: the road, the route on it, trees and other buildings.
 *
 * A line of sight runs from the eye to each of a row of points along the route. It passes a building at some height; where that is lower
 * than the building's top, the building hides the point.
 */
object SeePast {
    /** How see-through such a building is (0 solid, 1 gone). */
    const val SEE = 0.6f
    /** Over how long it turns see-through or solid again, and for how long it stays so after it last hid the route, in ms (so one at the edge doesn't flicker). */
    const val TURN = 350f; const val HOLD = 700L
    /** Numbers per building in a shape list: its box's middle (x, y), the way its length runs (x, y), half its length and width, and its top. */
    const val STEP = 7
    /** How far ahead along the route is looked at, in metres. */
    const val AHEAD = 2500.0

    /** Where the eye is (x, y and height), seen through the matrix [m]: the one place that is nowhere on the screen. Null for a flat view. */
    fun eye(m: FloatArray): DoubleArray? {
        val a = m[0].toDouble(); val b = m[4].toDouble(); val c = m[8].toDouble(); val p = -m[12].toDouble()
        val d = m[1].toDouble(); val e = m[5].toDouble(); val f = m[9].toDouble(); val q = -m[13].toDouble()
        val g = m[3].toDouble(); val h = m[7].toDouble(); val i = m[11].toDouble(); val r = -m[15].toDouble()
        val det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g)
        if (det == 0.0 || det.isNaN()) return null
        val x = (p * (e * i - f * h) - b * (q * i - f * r) + c * (q * h - e * r)) / det
        val y = (a * (q * i - f * r) - p * (d * i - f * g) + c * (d * r - q * g)) / det
        val z = (a * (e * r - q * h) - b * (d * r - q * g) + p * (d * h - e * g)) / det
        return if (z > 1.0 && z < 1e6) doubleArrayOf(x, y, z) else null
    }

    /**
     * Points along the [route] from piece [from] on, as the map's own 0..1 places (x, y), nearest first: every 10 metres to begin with, further
     * apart further off.
     */
    fun points(route: List<LL>, from: Int): DoubleArray {
        val out = ArrayList<Double>(256)
        var gone = 0.0; var next = 0.0
        for (i in Math.max(0, from) until route.size - 1) {
            val a = route[i]; val b = route[i + 1]
            val kx = 40075016.686 * Math.cos(Math.toRadians(a.lat))
            val ax = mx(a.lon); val ay = my(a.lat); val bx = mx(b.lon); val by = my(b.lat)
            val len = Math.hypot(bx - ax, by - ay) * kx
            while (next <= gone + len) {
                val t = if (len > 0.0) (next - gone) / len else 0.0
                out.add(ax + (bx - ax) * t); out.add(ay + (by - ay) * t)
                next += if (next < 400.0) 10.0 else if (next < 1000.0) 16.0 else 30.0
                if (next > AHEAD) return out.toDoubleArray()
            }
            gone += len
        }
        return out.toDoubleArray()
    }
    private fun mx(lon: Double) = (lon + 180.0) / 360.0
    private fun my(lat: Double) = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)

    /** Whether the box at [o] in [s] hides any of the first [n] points [at] (x, y, in the same metres) from the eye [ex], [ey], [eh] metres up. */
    fun hides(s: FloatArray, o: Int, at: FloatArray, n: Int, ex: Double, ey: Double, eh: Double): Boolean =
        crosses(s[o].toDouble(), s[o + 1].toDouble(), s[o + 2].toDouble(), s[o + 3].toDouble(), s[o + 4].toDouble(), s[o + 5].toDouble(), s[o + 6].toDouble(), at, n, ex, ey, eh)

    /** The same for a plain box, its sides along the axes: [x0], [y0] to [x1], [y1], [top] high. */
    fun hides(x0: Float, y0: Float, x1: Float, y1: Float, top: Float, at: FloatArray, n: Int, ex: Double, ey: Double, eh: Double): Boolean =
        crosses((x0 + x1) / 2.0, (y0 + y1) / 2.0, 1.0, 0.0, (x1 - x0) / 2.0, (y1 - y0) / 2.0, top.toDouble(), at, n, ex, ey, eh)

    private fun crosses(cx: Double, cy: Double, ux: Double, uy: Double, hl: Double, hw: Double, top: Double, at: FloatArray, n: Int, ex: Double, ey: Double, eh: Double): Boolean {
        val far = Math.min(1.0, top / eh)   // (how far up the line of sight the building's top is)
        val eu = (ex - cx) * ux + (ey - cy) * uy; val ev = (ey - cy) * ux - (ex - cx) * uy
        for (k in 0 until n) {
            val px = at[2 * k] - cx; val py = at[2 * k + 1] - cy
            val u = px * ux + py * uy; val v = py * ux - px * uy
            // the part of the line inside the box, both ways
            var t0 = 0.0; var t1 = far
            val du = eu - u; val dv = ev - v
            if (Math.abs(du) < 1e-9) { if (Math.abs(u) > hl) continue } else {
                val a = (-hl - u) / du; val b = (hl - u) / du
                t0 = Math.max(t0, Math.min(a, b)); t1 = Math.min(t1, Math.max(a, b)); if (t0 >= t1) continue
            }
            if (Math.abs(dv) < 1e-9) { if (Math.abs(v) > hw) continue } else {
                val a = (-hw - v) / dv; val b = (hw - v) / dv
                t0 = Math.max(t0, Math.min(a, b)); t1 = Math.min(t1, Math.max(a, b))
            }
            if (t0 < t1) return true
        }
        return false
    }

    /** Puts a building's outline [r] (x, y pairs) into [s] at [o]: the box round it whose length runs along its longest wall. */
    fun shape(r: DoubleArray, top: Double, s: FloatArray, o: Int) {
        val n = r.size / 2; var ux = 1.0; var uy = 0.0; var most = 0.0
        for (i in 0 until n) {
            val j = (i + 1) % n; val dx = r[2 * j] - r[2 * i]; val dy = r[2 * j + 1] - r[2 * i + 1]; val l = Math.hypot(dx, dy)
            if (l > most) { most = l; ux = dx / l; uy = dy / l }
        }
        var u0 = Double.MAX_VALUE; var u1 = -Double.MAX_VALUE; var v0 = Double.MAX_VALUE; var v1 = -Double.MAX_VALUE
        for (i in 0 until n) {
            val u = r[2 * i] * ux + r[2 * i + 1] * uy; val v = r[2 * i + 1] * ux - r[2 * i] * uy
            u0 = Math.min(u0, u); u1 = Math.max(u1, u); v0 = Math.min(v0, v); v1 = Math.max(v1, v)
        }
        val u = (u0 + u1) / 2; val v = (v0 + v1) / 2
        s[o] = (u * ux - v * uy).toFloat(); s[o + 1] = (u * uy + v * ux).toFloat(); s[o + 2] = ux.toFloat(); s[o + 3] = uy.toFloat()
        s[o + 4] = ((u1 - u0) / 2).toFloat(); s[o + 5] = ((v1 - v0) / 2).toFloat(); s[o + 6] = top.toFloat()
    }
}
