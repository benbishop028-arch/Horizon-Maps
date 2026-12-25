package com.headunit.launcher

/**
 * Santa's sleigh and one reindeer as simple 3D shapes, and the way they fly (plain Kotlin, no Android). Metres; x forward, y left, z up.
 * Each corner is 13 numbers: place, facing, colour (2 and more glows), and what moves it: the joint's x and z, its place in the stride,
 * and which kind it is (0 fixed, 1 upper leg, 2 lower leg, 3 the head and neck, 4 Santa's waving arm, 5 the nose; a hind leg is 1.5, 2.5).
 */
internal object SleighModel {
    const val STRIDE = 13
    class Shape(val v: FloatArray, val i: ShortArray)

    private class Make {
        val v = ArrayList<Float>(); val idx = ArrayList<Short>(); var j = floatArrayOf(0f, 0f, 0f, 0f)
        fun put(p: DoubleArray, n: DoubleArray, c: Int, glow: Boolean = false): Int {
            val l = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]).coerceAtLeast(1e-9)
            for (q in 0..2) v.add(p[q].toFloat()); for (q in 0..2) v.add((n[q] / l).toFloat())
            for (q in 0..2) v.add((c shr (16 - 8 * q) and 255) / 255f + if (glow) 2f else 0f)
            for (q in j) v.add(q); return v.size / STRIDE - 1
        }
        fun tri(a: Int, b: Int, c: Int) { idx.add(a.toShort()); idx.add(b.toShort()); idx.add(c.toShort()) }
        fun ball(x: Double, y: Double, z: Double, rx: Double, ry: Double, rz: Double, c: Int, n: Int = 10, m: Int = 7, glow: Boolean = false) {
            val o = v.size / STRIDE
            for (a in 0..m) for (b in 0 until n) { val t = Math.PI * a / m; val u = 2 * Math.PI * b / n; val dx = Math.cos(t); val dy = Math.sin(t) * Math.cos(u); val dz = Math.sin(t) * Math.sin(u)
                put(doubleArrayOf(x + dx * rx, y + dy * ry, z + dz * rz), doubleArrayOf(dx / rx, dy / ry, dz / rz), c, glow) }
            for (a in 0 until m) for (b in 0 until n) { val p = o + a * n + b; val q = o + a * n + (b + 1) % n; tri(p, q, p + n); tri(q, q + n, p + n) }
        }
        /** A tube through [p] (x, y, z for each point), as thick as [r] at each. */
        fun tube(p: DoubleArray, r: DoubleArray, c: Int, n: Int = 6) {
            val k = p.size / 3; val o = v.size / STRIDE
            for (i in 0 until k) {
                val a = Math.max(0, i - 1) * 3; val b = Math.min(k - 1, i + 1) * 3; var tx = p[b] - p[a]; var ty = p[b + 1] - p[a + 1]; var tz = p[b + 2] - p[a + 2]
                val l = Math.sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-9); tx /= l; ty /= l; tz /= l
                // two directions across it
                var ux = 0.0; var uy = tz; var uz = -ty; if (uy * uy + uz * uz < 0.05) { ux = -tz; uy = 0.0; uz = tx }
                val m = Math.sqrt(ux * ux + uy * uy + uz * uz); ux /= m; uy /= m; uz /= m
                val wx = ty * uz - tz * uy; val wy = tz * ux - tx * uz; val wz = tx * uy - ty * ux
                for (b2 in 0 until n) { val t = 2 * Math.PI * b2 / n; val s = Math.sin(t); val q = Math.cos(t); val nx = ux * q + wx * s; val ny = uy * q + wy * s; val nz = uz * q + wz * s
                    put(doubleArrayOf(p[3 * i] + nx * r[i], p[3 * i + 1] + ny * r[i], p[3 * i + 2] + nz * r[i]), doubleArrayOf(nx, ny, nz), c) }
            }
            for (i in 0 until k - 1) for (b in 0 until n) { val a = o + i * n + b; val q = o + i * n + (b + 1) % n; tri(a, q, a + n); tri(q, q + n, a + n) }
        }
        fun tube(c: Int, r0: Double, r1: Double, vararg p: Double) = tube(p, DoubleArray(p.size / 3) { r0 + (r1 - r0) * it / (p.size / 3 - 1) }, c)
        fun quad(a: DoubleArray, b: DoubleArray, c: DoubleArray, d: DoubleArray, n: DoubleArray, col: Int) { val o = put(a, n, col); put(b, n, col); put(c, n, col); put(d, n, col); tri(o, o + 1, o + 2); tri(o, o + 2, o + 3) }
        fun box(x: Double, y: Double, z: Double, a: Double, b: Double, h: Double, col: Int) {
            for (s in intArrayOf(-1, 1)) {
                quad(doubleArrayOf(x + s * a, y - b, z - h), doubleArrayOf(x + s * a, y + b, z - h), doubleArrayOf(x + s * a, y + b, z + h), doubleArrayOf(x + s * a, y - b, z + h), doubleArrayOf(s * 1.0, 0.0, 0.0), col)
                quad(doubleArrayOf(x - a, y + s * b, z - h), doubleArrayOf(x + a, y + s * b, z - h), doubleArrayOf(x + a, y + s * b, z + h), doubleArrayOf(x - a, y + s * b, z + h), doubleArrayOf(0.0, s * 1.0, 0.0), col)
                quad(doubleArrayOf(x - a, y - b, z + s * h), doubleArrayOf(x + a, y - b, z + s * h), doubleArrayOf(x + a, y + b, z + s * h), doubleArrayOf(x - a, y + b, z + s * h), doubleArrayOf(0.0, 0.0, s * 1.0), col)
            }
        }
        fun shape() = Shape(v.toFloatArray(), idx.toShortArray())
    }

    /** Where the nose is, for its glow. */
    val NOSE = floatArrayOf(1.62f, 0f, 1.80f)

    fun reindeer(): Shape = Make().run {
        val coat = 0xA8744A; val pale = 0xE2CDAE; val dark = 0x4A3324; val horn = 0xE8D2A6
        ball(-0.05, 0.0, 1.17, 0.86, 0.29, 0.33, coat); ball(0.48, 0.0, 1.19, 0.36, 0.30, 0.37, 0xB98659); ball(-0.62, 0.0, 1.22, 0.32, 0.28, 0.32, coat)
        ball(-0.98, 0.0, 1.36, 0.13, 0.08, 0.12, 0xF6EFE2, 6, 4)
        // the harness, with bells, and the traces along both sides to the one behind
        ball(0.30, 0.0, 1.18, 0.07, 0.325, 0.40, 0xD0302F, 14, 4); ball(-0.28, 0.0, 1.17, 0.06, 0.315, 0.36, 0xD0302F, 14, 4)
        for (s in intArrayOf(-1, 1)) { tube(0xE7BE58, 0.028, 0.028, 0.32, s * 0.33, 1.2, -1.0, s * 0.36, 1.12, -2.3, s * 0.36, 1.14); ball(0.30, s * 0.33, 1.05, 0.06, 0.06, 0.06, 0xFFD75E, 6, 4) }
        // the legs: hip or shoulder, knee, hoof (a gallop: the front pair nearly together, then the hind pair)
        for (s in intArrayOf(-1, 1)) for (front in booleanArrayOf(true, false)) {
            val x = if (front) 0.52 else -0.68; val y = s * 0.17; val ph = (if (front) 0.0 else 2.6) + if (s > 0) 0.5 else 0.0; val h = if (front) 0f else 0.5f
            j = floatArrayOf(x.toFloat(), 1.08f, ph.toFloat(), 1f + h); tube(coat, if (front) 0.12 else 0.15, 0.065, x, y, 1.12, x, y, 0.60)
            j = floatArrayOf(x.toFloat(), 1.08f, ph.toFloat(), 2f + h); tube(0x8F613D, 0.065, 0.05, x, y, 0.62, x, y, 0.14); tube(dark, 0.06, 0.075, x, y, 0.15, x + 0.02, y, 0.03)
        }
        j = floatArrayOf(0.62f, 1.3f, 0f, 3f)
        tube(0xC79A6E, 0.25, 0.14, 0.55, 0.0, 1.22, 0.85, 0.0, 1.50, 1.12, 0.0, 1.82); ball(0.80, 0.0, 1.32, 0.16, 0.17, 0.24, pale, 8, 5)
        ball(1.24, 0.0, 1.88, 0.27, 0.135, 0.15, 0xB98659); ball(1.46, 0.0, 1.81, 0.15, 0.095, 0.095, pale, 8, 5)
        for (s in intArrayOf(-1, 1)) {
            ball(1.27, s * 0.12, 1.93, 0.03, 0.025, 0.035, 0x1A120E, 6, 4)
            tube(0xB98659, 0.055, 0.012, 1.08, s * 0.11, 1.97, 0.98, s * 0.30, 2.02)
            tube(horn, 0.042, 0.018, 1.10, s * 0.07, 2.0, 0.92, s * 0.22, 2.28, 0.86, s * 0.40, 2.62, 1.06, s * 0.46, 2.95)
            tube(horn, 0.034, 0.014, 0.93, s * 0.21, 2.26, 1.16, s * 0.26, 2.50); tube(horn, 0.032, 0.014, 0.86, s * 0.36, 2.55, 0.64, s * 0.44, 2.82); tube(horn, 0.030, 0.014, 0.87, s * 0.41, 2.66, 0.86, s * 0.42, 2.96)
        }
        tube(0xD0302F, 0.030, 0.030, 1.34, 0.125, 1.86, 1.36, 0.0, 2.0, 1.34, -0.125, 1.86)
        j = floatArrayOf(0.62f, 1.3f, 0f, 5f); ball(1.60, 0.0, 1.82, 0.075, 0.075, 0.07, 0x201510, 8, 5)
        shape()
    }

    fun sleigh(): Shape = Make().run {
        val red = 0xC4262B; val deep = 0x8E1B20; val gold = 0xE9BF55; val white = 0xF7F4EE
        // the body, from the high back round to the curl at the front: for each step x, the bottom, the top and half the width
        val st = arrayOf(doubleArrayOf(-1.55, 0.95, 2.05, 0.60), doubleArrayOf(-1.40, 0.70, 1.98, 0.68), doubleArrayOf(-1.05, 0.56, 1.66, 0.74), doubleArrayOf(-0.5, 0.50, 1.36, 0.77), doubleArrayOf(0.1, 0.50, 1.24, 0.77), doubleArrayOf(0.65, 0.54, 1.28, 0.74),
            doubleArrayOf(1.05, 0.66, 1.48, 0.68), doubleArrayOf(1.32, 0.88, 1.74, 0.60), doubleArrayOf(1.46, 1.20, 1.90, 0.52))
        for (s in intArrayOf(-1, 1)) {
            for (i in 0 until st.size - 1) { val a = st[i]; val b = st[i + 1]; val n = doubleArrayOf(-(b[3] - a[3]) / (b[0] - a[0]), s * 1.0, -0.12)
                quad(doubleArrayOf(a[0], s * (a[3] - 0.10), a[1]), doubleArrayOf(b[0], s * (b[3] - 0.10), b[1]), doubleArrayOf(b[0], s * b[3], b[2]), doubleArrayOf(a[0], s * a[3], a[2]), n, red) }
            tube(st.flatMap { listOf(it[0], s * it[3], it[2]) }.toDoubleArray(), DoubleArray(st.size) { 0.055 }, gold)
            tube(gold, 0.03, 0.03, -1.15, s * 0.735, 1.0, -0.5, s * 0.765, 0.82, 0.2, s * 0.765, 0.80, 0.85, s * 0.72, 1.02)
            // the runner, curling up at the front, and its struts
            tube(gold, 0.055, 0.045, -1.75, s * 0.62, 0.16, -1.5, s * 0.62, 0.08, 0.9, s * 0.62, 0.08, 1.5, s * 0.62, 0.16, 1.95, s * 0.62, 0.42, 2.08, s * 0.62, 0.80, 1.88, s * 0.62, 1.04, 1.70, s * 0.62, 0.92)
            for (x in doubleArrayOf(-1.0, 0.0, 0.8)) tube(gold, 0.04, 0.04, x, s * 0.62, 0.1, x + 0.04, s * 0.62, 0.62)
            // a lantern at the front
            ball(1.50, s * 0.50, 1.98, 0.085, 0.085, 0.11, 0xFFD88A, 6, 4, true)
        }
        for (i in 0 until st.size - 1) { val a = st[i]; val b = st[i + 1]; quad(doubleArrayOf(a[0], -a[3] + 0.1, a[1]), doubleArrayOf(b[0], -b[3] + 0.1, b[1]), doubleArrayOf(b[0], b[3] - 0.1, b[1]), doubleArrayOf(a[0], a[3] - 0.1, a[1]), doubleArrayOf(-(a[1] - b[1]), 0.0, -(b[0] - a[0])), deep) }
        run { val a = st.first(); quad(doubleArrayOf(a[0], -a[3], a[1]), doubleArrayOf(a[0], a[3], a[1]), doubleArrayOf(a[0], a[3], a[2]), doubleArrayOf(a[0], -a[3], a[2]), doubleArrayOf(-1.0, 0.0, 0.0), red)
            val b = st.last(); quad(doubleArrayOf(b[0], -b[3], b[1]), doubleArrayOf(b[0], b[3], b[1]), doubleArrayOf(b[0], b[3], b[2]), doubleArrayOf(b[0], -b[3], b[2]), doubleArrayOf(1.0, 0.0, 0.0), red)
            for (e in arrayOf(a, b)) tube(gold, 0.055, 0.055, e[0], -e[3], e[2], e[0], e[3], e[2]) }
        // the sack, full of presents
        ball(-0.85, 0.0, 1.62, 0.56, 0.60, 0.78, 0x7A5232, 12, 8); ball(-0.85, 0.0, 2.26, 0.36, 0.40, 0.14, 0x946540, 10, 5)
        box(-1.02, 0.18, 2.42, 0.17, 0.16, 0.20, 0x2F66C8); box(-1.02, 0.18, 2.42, 0.175, 0.035, 0.205, white); box(-0.68, -0.16, 2.44, 0.16, 0.17, 0.24, 0x2C9458); box(-0.68, -0.16, 2.44, 0.04, 0.175, 0.245, gold); box(-1.0, -0.22, 2.36, 0.13, 0.13, 0.15, 0xD8443F)
        // Santa
        ball(0.18, 0.0, 1.62, 0.40, 0.44, 0.60, 0xD12E31, 12, 8); ball(0.18, 0.0, 1.46, 0.425, 0.465, 0.09, 0x1E1A1A, 12, 4); ball(0.60, 0.0, 1.46, 0.03, 0.08, 0.08, 0xFFD75E, 6, 4); ball(0.46, 0.0, 1.78, 0.14, 0.07, 0.36, white, 8, 5)
        ball(0.24, 0.0, 2.38, 0.24, 0.23, 0.25, 0xEDBE9B); ball(0.38, 0.0, 2.20, 0.19, 0.24, 0.27, white, 10, 6); ball(0.14, 0.0, 2.34, 0.19, 0.25, 0.20, white, 8, 5); ball(0.49, 0.0, 2.38, 0.05, 0.05, 0.05, 0xE2907A, 6, 4)
        ball(0.21, 0.0, 2.55, 0.28, 0.27, 0.08, white, 12, 4); tube(0xD12E31, 0.25, 0.05, 0.20, 0.0, 2.56, 0.06, 0.0, 2.84, -0.18, 0.0, 2.95, -0.36, 0.0, 2.80); ball(-0.38, 0.0, 2.76, 0.095, 0.095, 0.095, white, 8, 5)
        // one hand on the reins, the other waving
        tube(0xD12E31, 0.16, 0.12, 0.22, 0.36, 1.98, 0.58, 0.40, 1.70, 0.86, 0.26, 1.74); ball(0.88, 0.25, 1.74, 0.13, 0.13, 0.12, white, 8, 5); ball(0.99, 0.24, 1.75, 0.10, 0.10, 0.10, 0x2B5F3C, 8, 5)
        tube(0x5B3A22, 0.022, 0.022, 1.0, 0.24, 1.76, 1.9, 0.30, 1.5, 3.0, 0.36, 1.22); tube(0x5B3A22, 0.022, 0.022, 1.0, 0.22, 1.76, 1.9, -0.10, 1.5, 3.0, -0.36, 1.22)
        j = floatArrayOf(-0.36f, 2.0f, 0f, 4f)
        tube(0xD12E31, 0.16, 0.12, 0.20, -0.36, 1.98, 0.26, -0.68, 2.16, 0.30, -0.82, 2.52); ball(0.30, -0.83, 2.58, 0.13, 0.13, 0.08, white, 8, 5); ball(0.31, -0.85, 2.72, 0.10, 0.10, 0.12, 0x2B5F3C, 8, 5)
        shape()
    }

    // ---- the flight ----
    /** The team, as [behind the leader, to the left] in metres: Rudolph, four pairs, and last the sleigh. */
    val TEAM = arrayOf(floatArrayOf(0f, 0f), floatArrayOf(2.6f, 0.62f), floatArrayOf(2.6f, -0.62f), floatArrayOf(5.1f, 0.62f), floatArrayOf(5.1f, -0.62f), floatArrayOf(7.6f, 0.62f), floatArrayOf(7.6f, -0.62f), floatArrayOf(10.1f, 0.62f), floatArrayOf(10.1f, -0.62f), floatArrayOf(13.8f, 0f))
    private const val TAIL = 17.0
    // ways across the sky, as: how far to the side (1: the screen's edge), how high (0 the horizon, 1 the top of the screen), how far away
    private val WAYS = arrayOf(
        doubleArrayOf(-1.45, 0.62, 1.75, -0.75, 0.36, 1.35, -0.1, 0.32, 1.05, 0.45, 0.48, 1.0, 0.95, 0.70, 1.1, 1.5, 0.85, 1.35),
        doubleArrayOf(0.75, 0.16, 5.6, 0.35, 0.24, 4.2, -0.40, 0.40, 2.8, -0.60, 0.58, 1.8, 0.0, 0.50, 1.15, 0.8, 0.42, 1.0, 1.5, 0.58, 1.1),
        doubleArrayOf(1.45, 0.40, 1.15, 0.7, 0.34, 1.0, -0.15, 0.40, 1.1, -0.62, 0.58, 1.7, -0.35, 0.72, 2.6, 0.25, 0.62, 3.8, 0.55, 0.48, 5.6),
    )

    /**
     * One flight: [side] is half the screen's width and [top] the height of the sky's top above the horizon, both as slopes (1 is 45
     * degrees); [bearing] is where the map faces; [near] how far off he is at his nearest, in metres. Worked out once, then only read.
     */
    class Flight(way: Int, mirror: Boolean, side: Double, top: Double, bearing: Double, val near: Double) {
        private val n = 240; private val pts = DoubleArray(3 * (n + 1)); val length: Double; val seconds: Double
        init {
            val w = WAYS[way]; val k = w.size / 3; val fine = 1200; val raw = DoubleArray(3 * (fine + 1)); val c = DoubleArray(3 * k); val b = Math.toRadians(bearing)
            for (i in 0 until k) { val az = b + Math.atan(w[3 * i] * side * if (mirror) -1 else 1); val el = Math.atan(w[3 * i + 1] * top); val d = w[3 * i + 2] * near
                c[3 * i] = Math.sin(az) * Math.cos(el) * d; c[3 * i + 1] = Math.cos(az) * Math.cos(el) * d; c[3 * i + 2] = Math.sin(el) * d }
            // a smooth line through them (Catmull-Rom), then the same line in equal steps, so his speed is even
            for (i in 0..fine) { val u = i / fine.toDouble() * (k - 1); val s = Math.min(k - 2, u.toInt()); val t = u - s
                for (q in 0..2) { val p1 = c[3 * s + q]; val p2 = c[3 * s + 3 + q]; val p0 = if (s > 0) c[3 * s - 3 + q] else 2 * p1 - p2; val p3 = if (s < k - 2) c[3 * s + 6 + q] else 2 * p2 - p1
                    raw[3 * i + q] = 0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t) } }
            val at = DoubleArray(fine + 1); for (i in 1..fine) at[i] = at[i - 1] + Math.sqrt((0..2).sumOf { q -> val d = raw[3 * i + q] - raw[3 * i - 3 + q]; d * d })
            length = at[fine]; var i = 0
            for (m in 0..n) { val s = length * m / n; while (i < fine - 1 && at[i + 1] < s) i++; val t = ((s - at[i]) / (at[i + 1] - at[i]).coerceAtLeast(1e-9)).coerceIn(0.0, 1.0); for (q in 0..2) pts[3 * m + q] = raw[3 * i + q] + (raw[3 * i + 3 + q] - raw[3 * i + q]) * t }
            seconds = ((length + TAIL) / 9.0).coerceIn(12.0, 24.0)
        }
        val speed = (length + TAIL) / seconds
        /** Where the leader is, in metres along the way, [t] seconds in. */
        fun lead(t: Double) = t * speed
        /** The place [s] metres along (straight on before the start and after the end), into [o] (east, north, up). */
        fun at(s: Double, o: DoubleArray) {
            val u = s / length * n; val i = Math.max(0, Math.min(n - 1, Math.floor(u).toInt())); val t = u - i
            for (q in 0..2) o[q] = pts[3 * i + q] + (pts[3 * i + 3 + q] - pts[3 * i + q]) * t
        }
        private val a = DoubleArray(3); private val c = DoubleArray(3); private val d = DoubleArray(3); private val e = DoubleArray(3)
        /**
         * How member [m] of the [TEAM] stands [t] seconds in, as a 4 by 4 matrix (by columns) from its own metres to east, north, up from
         * you, into [o]: along the line, leaning into its curves, rising and falling with the gallop.
         */
        fun place(m: Int, t: Double, o: FloatArray) {
            val s = lead(t) - TEAM[m][0]; at(s - 1.6, a); at(s + 1.6, c); at(s, e)
            var fx = c[0] - a[0]; var fy = c[1] - a[1]; var fz = c[2] - a[2]; val fl = Math.sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-9); fx /= fl; fy /= fl; fz /= fl
            // how sharply it turns: the change in heading over a few metres, to the left positive
            at(s - 7.0, a); at(s + 7.0, c); val h0 = Math.atan2(e[1] - a[1], e[0] - a[0]); val h1 = Math.atan2(c[1] - e[1], c[0] - e[0]); var turn = h1 - h0; while (turn > Math.PI) turn -= 2 * Math.PI; while (turn < -Math.PI) turn += 2 * Math.PI
            val sleigh = m == TEAM.size - 1; val w = t * GALLOP + m * 0.9
            val bank = -(turn * 1.9).coerceIn(-0.65, 0.65) + if (sleigh) 0.05 * Math.sin(t * 1.7) else 0.03 * Math.sin(w * 0.5)
            val nod = if (sleigh) 0.035 * Math.sin(t * 2.3) else 0.075 * Math.sin(w + 0.6)
            val rise = if (sleigh) 0.12 * Math.sin(t * 2.3 + 1) else 0.13 * Math.sin(w)
            // forward, left and up, before leaning
            var lx = -fy; var ly = fx; val ll = Math.hypot(lx, ly).coerceAtLeast(1e-6); lx /= ll; ly /= ll
            var ux = fy * 0.0 - fz * ly; var uy = fz * lx; var uz = fx * ly - fy * lx
            // (nose up and down)
            val cn = Math.cos(nod); val sn = Math.sin(nod); val gx = fx * cn + ux * sn; val gy = fy * cn + uy * sn; val gz = fz * cn + uz * sn; ux = ux * cn - fx * sn; uy = uy * cn - fy * sn; uz = uz * cn - fz * sn
            val cb = Math.cos(bank); val sb = Math.sin(bank)
            val mx = lx * cb + ux * sb; val my = ly * cb + uy * sb; val mz = uz * sb; val vx = ux * cb - lx * sb; val vy = uy * cb - ly * sb; val vz = uz * cb
            val y = TEAM[m][1]
            o[0] = gx.toFloat(); o[1] = gy.toFloat(); o[2] = gz.toFloat(); o[3] = 0f; o[4] = mx.toFloat(); o[5] = my.toFloat(); o[6] = mz.toFloat(); o[7] = 0f; o[8] = vx.toFloat(); o[9] = vy.toFloat(); o[10] = vz.toFloat(); o[11] = 0f
            o[12] = (e[0] + mx * y + vx * (rise - 1.2)).toFloat(); o[13] = (e[1] + my * y + vy * (rise - 1.2)).toFloat(); o[14] = (e[2] + mz * y + vz * (rise - 1.2)).toFloat(); o[15] = 1f
        }
        /** The sparks left behind [t] seconds in, into [o] as east, north, up and how bright, big first; gives how many. */
        fun sparks(t: Double, o: FloatArray): Int {
            val s = lead(t) - TEAM[TEAM.size - 1][0] - 1.6; val step = 0.3; val first = Math.floor(s / step).toLong(); val max = o.size / 4
            for (i in 0 until max) {
                val k = first - i; var h = k * -7046029254386353131L; h = h xor (h ushr 29); h *= -4658895280553007687L; h = h xor (h ushr 32)
                val r1 = (h and 1023) / 1023.0 - 0.5; val r2 = (h ushr 10 and 1023) / 1023.0 - 0.5; val r3 = (h ushr 20 and 1023) / 1023.0
                val age = (s - k * step) / (max * step); at(k * step, d); val wide = 0.5 + 2.4 * age
                o[4 * i] = (d[0] + r1 * wide).toFloat(); o[4 * i + 1] = (d[1] + r1 * wide).toFloat(); o[4 * i + 2] = (d[2] - 0.75 + r2 * wide - 3.2 * age * age).toFloat()
                o[4 * i + 3] = ((1 - age) * (0.45 + 0.65 * r3) * (0.6 + 0.4 * Math.sin(t * (6 + 9 * r3) + r2 * 40))).coerceAtLeast(0.0).toFloat()
            }
            return max
        }
    }
    /** The reindeer's stride, in radians a second. */
    const val GALLOP = 11.0

    /** A new flight for a sky [skyPx] high over a screen [w] wide seen with [f] (pixels for a slope of 1). */
    fun flight(way: Int, mirror: Boolean, w: Double, skyPx: Double, f: Double, bearing: Double): Flight {
        // near enough for the team to fill most of a narrow screen, but not taller than about half the sky
        val near = Math.max(16.0 * f / (0.80 * w), 3.4 * f / (0.42 * skyPx)).coerceIn(28.0, 400.0)
        return Flight(way, mirror, w / 2 / f, skyPx / f, bearing, near)
    }
    val ways get() = WAYS.size

    /** From east, north, up to the camera's right, up and forward, for a view tilted [tilt] facing [bearing], by columns into [o]. */
    fun view(tilt: Double, bearing: Double, o: FloatArray) {
        val p = Math.toRadians(90.0 - tilt); val b = Math.toRadians(bearing); val sb = Math.sin(b); val cb = Math.cos(b); val sp = Math.sin(p); val cp = Math.cos(p)
        o[0] = cb.toFloat(); o[1] = (sp * sb).toFloat(); o[2] = (cp * sb).toFloat(); o[3] = -sb.toFloat(); o[4] = (sp * cb).toFloat(); o[5] = (cp * cb).toFloat(); o[6] = 0f; o[7] = cp.toFloat(); o[8] = -sp.toFloat()
    }
}
