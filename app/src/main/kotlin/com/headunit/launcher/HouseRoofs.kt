package com.headunit.launcher

/**
 * Sloped roofs for ordinary houses (plain Kotlin, no Android, so it can be checked on a computer): which outlines are simple enough
 * for one, and which way its ridge runs. The shapes themselves are made in [BuildingMesh.build], in place of the flat roof.
 */
internal object HouseRoofs {
    /** How steep: the rise for each metre in from the wall (about 36 degrees), and the most a roof rises, in metres. */
    const val PITCH = 0.72
    const val MAX_RISE = 3.6

    /** One sloped roof: its four corners, counter-clockwise, turned so the gable ends are the first and third sides; and how far it rises. */
    class Roof(val c: DoubleArray, val rise: Double)

    /**
     * The roofs for a house with outline [ring] (metres) and height [h], or null where it keeps its flat one: bigger or taller than a
     * house, or not a plain rectangle or L. [joined]: whether another building stands at a place; a terrace's ridge runs along the row.
     */
    fun roofs(ring: DoubleArray, h: Double, joined: (Double, Double) -> Boolean): List<Roof>? {
        val area = Math.abs(area(ring))
        if (h > 9.0 || area < 18.0 || area > 240.0) return null
        val q = plain(ring) ?: return null
        val parts = when (q.size / 2) { 4 -> listOf(q); 6 -> twoParts(q) ?: return null; else -> return null }
        if (parts.any { !boxy(it) }) return null
        // (the slivers left out of the plain outline must be small, or the roof wouldn't sit on the walls)
        if (Math.abs(parts.sumOf { area(it) } - area) > 0.06 * area) return null
        return parts.mapIndexed { k, p -> roof(p, k > 0, joined) }
    }

    private fun roof(p: DoubleArray, wing: Boolean, joined: (Double, Double) -> Boolean): Roof {
        fun len(i: Int): Double { val j = (i + 1) % 4; return Math.hypot(p[2 * j] - p[2 * i], p[2 * j + 1] - p[2 * i + 1]) }
        fun next(i: Int): Boolean {
            val j = (i + 1) % 4; val l = Math.max(len(i), 0.01)
            return joined((p[2 * i] + p[2 * j]) / 2 + (p[2 * j + 1] - p[2 * i + 1]) / l * 0.6, (p[2 * i + 1] + p[2 * j + 1]) / 2 - (p[2 * j] - p[2 * i]) / l * 0.6)
        }
        // the gable ends: the short sides, or where neighbours are joined on
        var end = if (len(0) + len(2) < len(1) + len(3)) 0 else 1
        if (!wing) {
            val a = (if (next(0)) 1 else 0) + (if (next(2)) 1 else 0); val b = (if (next(1)) 1 else 0) + (if (next(3)) 1 else 0)
            if (a != b) end = if (a > b) 0 else 1
        }
        val c = DoubleArray(8) { p[(it + 2 * end) % 8] }
        val rise = Math.min(MAX_RISE, len(end) / 2 * PITCH) * (if (wing) 0.8 else 1.0)
        return Roof(c, rise)
    }

    /** Four corners that make nearly a rectangle, no side under 1.5 m. */
    private fun boxy(p: DoubleArray): Boolean {
        val s = DoubleArray(4) { val j = (it + 1) % 4; Math.hypot(p[2 * j] - p[2 * it], p[2 * j + 1] - p[2 * it + 1]) }
        return s.min() > 1.5 && area(p) > 0.9 * ((s[0] + s[2]) / 2) * ((s[1] + s[3]) / 2)
    }

    /** The outline counter-clockwise without corners that hardly turn, or null if more than six real ones are left. */
    private fun plain(r: DoubleArray): DoubleArray? {
        val n = r.size / 2; if (n < 4 || n > 24) return null
        val rev = area(r) < 0
        fun x(i: Int) = r[2 * (if (rev) n - 1 - i else i)]
        fun y(i: Int) = r[2 * (if (rev) n - 1 - i else i) + 1]
        val o = DoubleArray(12); var k = 0
        for (i in 0 until n) {
            val a = (i + n - 1) % n; val b = (i + 1) % n
            val ux = x(i) - x(a); val uy = y(i) - y(a); val vx = x(b) - x(i); val vy = y(b) - y(i)
            if (Math.abs(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)) < 0.16) continue
            if (k == 6) return null
            o[2 * k] = x(i); o[2 * k + 1] = y(i); k++
        }
        return if (k < 4) null else o.copyOf(2 * k)
    }

    /** An L-shaped outline as two rectangles, the bigger first, or null if it isn't an L. */
    private fun twoParts(q: DoubleArray): List<DoubleArray>? {
        var inner = -1
        for (i in 0 until 6) {
            val a = (i + 5) % 6; val b = (i + 1) % 6
            if ((q[2 * i] - q[2 * a]) * (q[2 * b + 1] - q[2 * i + 1]) - (q[2 * i + 1] - q[2 * a + 1]) * (q[2 * b] - q[2 * i]) < 0) { if (inner >= 0) return null; inner = i }
        }
        if (inner < 0) return null
        fun g(i: Int) = doubleArrayOf(q[2 * ((inner + i) % 6)], q[2 * ((inner + i) % 6) + 1])
        // from the inner corner straight on along either of its walls, to the wall across
        fun cross(from: DoubleArray, a: DoubleArray, b: DoubleArray): DoubleArray? {
            val p = g(0); val dx = p[0] - from[0]; val dy = p[1] - from[1]; val ex = b[0] - a[0]; val ey = b[1] - a[1]
            val den = dx * ey - dy * ex; if (Math.abs(den) < 1e-6) return null
            val t = ((a[0] - p[0]) * ey - (a[1] - p[1]) * ex) / den
            return doubleArrayOf(p[0] + dx * t, p[1] + dy * t)
        }
        val h1 = cross(g(5), g(2), g(3)) ?: return null; val h2 = cross(g(1), g(3), g(4)) ?: return null
        val one = listOf(g(0) + g(1) + g(2) + h1, h1 + g(3) + g(4) + g(5)); val two = listOf(g(0) + h2 + g(4) + g(5), g(1) + g(2) + g(3) + h2)
        val best = if (one.maxOf { area(it) } >= two.maxOf { area(it) }) one else two
        return best.sortedByDescending { area(it) }
    }

    private fun area(r: DoubleArray): Double {
        var s = 0.0; val n = r.size / 2; var j = n - 1
        for (i in 0 until n) { s += r[2 * j] * r[2 * i + 1] - r[2 * i] * r[2 * j + 1]; j = i }
        return s / 2
    }

    /** Which building outlines stand where, in 30 m squares, to see whether houses are joined. */
    class Plots(val rings: List<DoubleArray>) {
        private val cells = HashMap<Long, IntArray>()
        private fun key(x: Int, y: Int) = (x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)
        private fun cell(v: Double) = Math.floor(v / 30.0).toInt()
        init {
            for ((k, r) in rings.withIndex()) {
                var x0 = Double.MAX_VALUE; var y0 = Double.MAX_VALUE; var x1 = -Double.MAX_VALUE; var y1 = -Double.MAX_VALUE
                for (i in 0 until r.size / 2) { x0 = Math.min(x0, r[2 * i]); x1 = Math.max(x1, r[2 * i]); y0 = Math.min(y0, r[2 * i + 1]); y1 = Math.max(y1, r[2 * i + 1]) }
                for (x in cell(x0)..cell(x1)) for (y in cell(y0)..cell(y1)) { val a = cells[key(x, y)]; cells[key(x, y)] = if (a == null) intArrayOf(k) else a + k }
            }
        }
        /** Another outline than [me] covers this place. */
        fun other(me: DoubleArray, x: Double, y: Double): Boolean {
            val c = cells[key(cell(x), cell(y))] ?: return false
            for (k in c) {
                val r = rings[k]; if (r === me) continue
                var inside = false; val n = r.size / 2; var j = n - 1
                for (i in 0 until n) {
                    if ((r[2 * i + 1] > y) != (r[2 * j + 1] > y) && x < (r[2 * j] - r[2 * i]) * (y - r[2 * i + 1]) / (r[2 * j + 1] - r[2 * i + 1]) + r[2 * i]) inside = !inside
                    j = i
                }
                if (inside) return true
            }
            return false
        }
    }
}
