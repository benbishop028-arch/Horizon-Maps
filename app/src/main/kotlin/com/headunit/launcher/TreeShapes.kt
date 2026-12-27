package com.headunit.launcher

/**
 * The 3D trees' shapes (plain Kotlin, no Android), about 7 m tall before each tree's own size: a broad round tree, a forked one, a tall
 * street tree, a conifer and a young tree. A crown is one surface pushed out into leafy clumps, darker in the dips between them and
 * underneath, so it reads as leaves and not as a pile of balls. Kept light: a few hundred trees are drawn at once.
 */
internal object TreeShapes {
    const val KINDS = 5

    /**
     * All the shapes in one: the corners (position 3, facing 3, colour 3 each), the triangles, and for each shape where its triangles
     * start and how many corners they have.
     */
    val shapes: Triple<FloatArray, ShortArray, IntArray> by lazy { make() }

    /**
     * The same trees, for further off: a plain rounded crown (a cone for the firs) on a three-sided trunk, about a tenth of the work each.
     * [fine]: with rounder crowns, for fast phones. As [shapes].
     */
    @Synchronized
    fun light(fine: Boolean): Triple<FloatArray, ShortArray, IntArray> {
        shapes   // (made first: the two share their working lists)
        val f = if (fine) 2 else 1; val ranges = IntArray(2 * KINDS)
        fun kind(k: Int, shape: () -> Unit) { val from = idx.size; shape(); ranges[2 * k] = from; ranges[2 * k + 1] = idx.size - from }
        kind(0) { blob(0.0, 0.0, 5.3, 3.8, 3.7, f); limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 3.4), 0.38, 0.26, 3) }
        kind(1) { blob(0.2, -0.1, 6.1, 3.5, 3.0, f); limb(p(0.0, 0.0, 0.0), p(0.1, 0.0, 4.6), 0.42, 0.34, 3) }
        kind(2) { blob(0.0, 0.0, 6.7, 2.15, 2.8, f); limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 5.4), 0.27, 0.15, 3) }
        kind(3) { limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 1.6), 0.24, 0.2, 3); cone(1.2, 2.1, 4.4, 0.0); cone(4.0, 1.4, 4.0, 0.5) }
        kind(4) { blob(0.0, 0.0, 4.0, 1.1, 1.5, 1); limb(p(0.0, 0.0, 0.0), p(0.05, 0.0, 3.2), 0.13, 0.08, 3) }
        return Triple(v.toFloatArray(), idx.toShortArray(), ranges).also { v.clear(); idx.clear() }
    }

    /** A plain crown, as [crown] without its clumps: rings of corners, a little uneven, as leaves are; [f]: 2 for a rounder one. */
    private fun blob(x: Double, y: Double, z: Double, r: Double, h: Double, f: Int) {
        val sides = if (f == 2) 10 else 7; val rings = if (f == 2) 3 else 2; val o = v.size / 9; val rnd = java.util.Random((r * 100 + z * 10).toLong())
        fun one(a: Double, up: Double) {
            // (the uneven bits: out in the light, in in the shade, as the full crowns' clumps are)
            val u = rnd.nextDouble(); val k = 0.80 + 0.16 * u; val s = Math.sqrt(Math.max(0.0, 1 - up * up))
            val c = (0.72 + 0.24 * u) * (0.72 + 0.28 * (up * 0.5 + 0.5)); val sun = 0.5 + 0.5 * up; val n = doubleArrayOf(s * Math.cos(a), s * Math.sin(a), up)
            put(doubleArrayOf(x + n[0] * r * k * 1.03, y + n[1] * r * k * 1.03, z + up * h * k * (if (up < 0) 0.86 else 1.04)), n, (0.50 + 0.08 * sun) * c, 0.80 * c, (0.44 - 0.02 * sun) * c)
        }
        for (q in 0 until rings) { val up = if (rings == 2) (if (q == 0) -0.42 else 0.42) else doubleArrayOf(-0.55, 0.12, 0.68)[q]; for (i in 0 until sides) one(2 * Math.PI * (i + 0.5 * (q % 2)) / sides, up) }
        one(0.0, -1.0); one(0.0, 1.0); val low = o + rings * sides
        for (i in 0 until sides) {
            val n = (i + 1) % sides
            for (q in intArrayOf(o + i, o + n, low, o + (rings - 1) * sides + i, o + (rings - 1) * sides + n, low + 1)) idx.add(q.toShort())
            for (q in 0 until rings - 1) { val a = o + q * sides; val b = a + sides; for (w in if (q % 2 == 0) intArrayOf(a + i, a + n, b + i, a + n, b + n, b + i) else intArrayOf(a + i, a + n, b + n, a + i, b + n, b + i)) idx.add(w.toShort()) }
        }
    }

    /** A plain cone for the distant firs. */
    private fun cone(z: Double, r: Double, h: Double, turn: Double) {
        val s = 6; val o = v.size / 9
        for (i in 0 until s) { val t = 2 * Math.PI * i / s + turn; put(p(Math.cos(t) * r, Math.sin(t) * r, z), p(Math.cos(t), Math.sin(t), 0.6), 0.29, 0.49, 0.36) }
        put(p(0.0, 0.0, z + h), p(0.0, 0.0, 1.0), 0.33, 0.54, 0.40)
        for (i in 0 until s) for (q in intArrayOf(o + i, o + (i + 1) % s, o + s)) idx.add(q.toShort())
    }

    private val v = ArrayList<Float>(); private val idx = ArrayList<Short>()

    /** A ball of 20 [f] squared triangles: its points (on a ball of 1) and its faces. */
    private fun ball(f: Int): Pair<List<DoubleArray>, List<IntArray>> {
        val g = (1.0 + Math.sqrt(5.0)) / 2.0
        val c = listOf(doubleArrayOf(-1.0, g, 0.0), doubleArrayOf(1.0, g, 0.0), doubleArrayOf(-1.0, -g, 0.0), doubleArrayOf(1.0, -g, 0.0),
            doubleArrayOf(0.0, -1.0, g), doubleArrayOf(0.0, 1.0, g), doubleArrayOf(0.0, -1.0, -g), doubleArrayOf(0.0, 1.0, -g),
            doubleArrayOf(g, 0.0, -1.0), doubleArrayOf(g, 0.0, 1.0), doubleArrayOf(-g, 0.0, -1.0), doubleArrayOf(-g, 0.0, 1.0))
        val t = intArrayOf(0, 11, 5, 0, 5, 1, 0, 1, 7, 0, 7, 10, 0, 10, 11, 1, 5, 9, 5, 11, 4, 11, 10, 2, 10, 7, 6, 7, 1, 8, 3, 9, 4, 3, 4, 2, 3, 2, 6, 3, 6, 8, 3, 8, 9,
            4, 9, 5, 2, 4, 11, 6, 2, 10, 8, 6, 7, 9, 8, 1)
        val pts = ArrayList<DoubleArray>(); val faces = ArrayList<IntArray>(); val at = HashMap<List<Long>, Int>()
        for (k in 0 until 20) {
            val a = c[t[3 * k]]; val b = c[t[3 * k + 1]]; val d = c[t[3 * k + 2]]
            fun p(i: Int, j: Int): Int {
                val q = DoubleArray(3) { m -> a[m] + (b[m] - a[m]) * i / f + (d[m] - a[m]) * j / f }
                val l = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]); for (m in 0..2) q[m] /= l
                return at.getOrPut(q.map { Math.round(it * 1e4) }) { pts.add(q); pts.size - 1 }
            }
            for (i in 0 until f) for (j in 0 until f - i) {
                faces += intArrayOf(p(i, j), p(i + 1, j), p(i, j + 1))
                if (i + j < f - 1) faces += intArrayOf(p(i + 1, j), p(i + 1, j + 1), p(i, j + 1))
            }
        }
        return pts to faces
    }

    /** A crown round ([x], [y], [z]), [r] wide and [h] tall from its middle, of [clumps] clumps; [f]: how finely (see [ball]). */
    private fun crown(x: Double, y: Double, z: Double, r: Double, h: Double, clumps: Int, f: Int, seed: Int) {
        val (pts, faces) = ball(f); val rnd = java.util.Random(seed.toLong())
        // the clumps' middles: spread evenly over the ball (a spiral), each nudged a little and of its own size
        val mid = List(clumps) { i ->
            val u = 1 - 2 * (i + 0.5) / clumps + (rnd.nextDouble() - 0.5) * 0.18; val t = i * 2.39996 + (rnd.nextDouble() - 0.5) * 0.6
            val s = Math.sqrt(Math.max(0.0, 1 - u * u)); doubleArrayOf(s * Math.cos(t), s * Math.sin(t), u, 0.80 + 0.28 * rnd.nextDouble())
        }
        val wide = Math.sqrt(4.0 / clumps) * 1.02   // (about how far each clump reaches, as an angle)
        val out = DoubleArray(pts.size)
        val cp = pts.mapIndexed { i, p ->
            var b = 0.0
            for (m in mid) {
                val ang = Math.acos((p[0] * m[0] + p[1] * m[1] + p[2] * m[2]).coerceIn(-1.0, 1.0)) / wide
                if (ang < 1) b = Math.max(b, Math.sqrt(1 - ang * ang) * m[3])
            }
            out[i] = b.coerceIn(0.0, 1.0)
            val k = 0.60 + 0.40 * out[i]
            // (flatter underneath, as crowns are)
            doubleArrayOf(x + p[0] * r * k, y + p[1] * r * k, z + p[2] * h * k * (if (p[2] < 0) 0.72 else 1.0))
        }
        val n = Array(cp.size) { DoubleArray(3) }
        for (q in faces) {
            val a = cp[q[0]]; val b = cp[q[1]]; val c = cp[q[2]]
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]; val wx = c[0] - a[0]; val wy = c[1] - a[1]; val wz = c[2] - a[2]
            var nx = uy * wz - uz * wy; var ny = uz * wx - ux * wz; var nz = ux * wy - uy * wx
            if (nx * (a[0] - x) + ny * (a[1] - y) + nz * (a[2] - z) < 0) { nx = -nx; ny = -ny; nz = -nz }
            for (i in q) { n[i][0] += nx; n[i][1] += ny; n[i][2] += nz }
        }
        val first = v.size / 9
        for (i in cp.indices) {
            val k = (0.50 + 0.46 * out[i]) * (0.72 + 0.28 * (pts[i][2] * 0.5 + 0.5)); val sun = 0.5 + 0.5 * pts[i][2]
            put(cp[i], n[i], (0.50 + 0.08 * sun) * k, 0.80 * k, (0.44 - 0.02 * sun) * k)
        }
        for (q in faces) for (i in q) idx.add((first + i).toShort())
    }

    private fun put(p: DoubleArray, n: DoubleArray, r: Double, g: Double, b: Double) {
        val l = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]).coerceAtLeast(1e-9)
        for (x in doubleArrayOf(p[0], p[1], p[2], n[0] / l, n[1] / l, n[2] / l, r, g, b)) v.add(x.toFloat())
    }

    /** A trunk or branch: [s] sides from [a] ([r0] thick) to [b] ([r1] thick), darker at the top where the crown shades it. */
    private fun limb(a: DoubleArray, b: DoubleArray, r0: Double, r1: Double, s: Int = 5) {
        val d = DoubleArray(3) { b[it] - a[it] }; val l = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]); for (i in 0..2) d[i] /= l
        var u = doubleArrayOf(-d[1], d[0], 0.0); val ul = Math.hypot(u[0], u[1])
        u = if (ul < 0.2) doubleArrayOf(1.0, 0.0, 0.0) else doubleArrayOf(u[0] / ul, u[1] / ul, 0.0)
        val w = doubleArrayOf(d[1] * u[2] - d[2] * u[1], d[2] * u[0] - d[0] * u[2], d[0] * u[1] - d[1] * u[0])
        val base = v.size / 9
        for (i in 0 until s) {
            val t = 2 * Math.PI * i / s; val n = DoubleArray(3) { u[it] * Math.cos(t) + w[it] * Math.sin(t) }
            put(DoubleArray(3) { a[it] + n[it] * r0 }, n, 0.47, 0.38, 0.30); put(DoubleArray(3) { b[it] + n[it] * r1 }, n, 0.36, 0.30, 0.24)
        }
        for (i in 0 until s) { val p = base + 2 * i; val q = base + 2 * ((i + 1) % s); for (x in intArrayOf(p, q, q + 1, p, q + 1, p + 1)) idx.add(x.toShort()) }
    }
    private fun p(x: Double, y: Double, z: Double) = doubleArrayOf(x, y, z)

    /** One tier of the conifer: a skirt of branches [r] wide from [z] up [h] metres, its edge in points that droop. */
    private fun tier(z: Double, r: Double, h: Double, turn: Double) {
        val s = 14; val base = v.size / 9; val lean = r / h
        for (i in 0 until s) {
            val t = 2 * Math.PI * i / s + turn; val tip = i % 2 == 0; val q = if (tip) r else r * 0.76
            val k = if (tip) 1.0 else 0.72
            put(p(Math.cos(t) * q, Math.sin(t) * q, z + (if (tip) 0.0 else 0.28)), p(Math.cos(t), Math.sin(t), lean), 0.34 * k, 0.57 * k, 0.42 * k)
        }
        for (i in 0 until s) {
            val t = 2 * Math.PI * (i + 0.5) / s + turn
            put(p(0.0, 0.0, z + h), p(Math.cos(t), Math.sin(t), lean), 0.33, 0.54, 0.40)
            for (x in intArrayOf(base + i, base + (i + 1) % s, base + s + i)) idx.add(x.toShort())
        }
    }

    private fun make(): Triple<FloatArray, ShortArray, IntArray> {
        val ranges = IntArray(2 * KINDS)
        fun kind(k: Int, shape: () -> Unit) { val from = idx.size; shape(); ranges[2 * k] = from; ranges[2 * k + 1] = idx.size - from }
        // 0: the broad round tree
        kind(0) { crown(0.0, 0.0, 5.3, 3.8, 3.7, 14, 4, 3); limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 3.4), 0.38, 0.26) }
        // 1: the forked one, its crown leaning a little
        kind(1) {
            crown(0.2, -0.1, 6.1, 3.5, 3.0, 9, 3, 8)
            limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 2.6), 0.38, 0.28); limb(p(0.0, 0.0, 2.4), p(-1.3, 0.3, 4.9), 0.22, 0.12, 4); limb(p(0.0, 0.0, 2.4), p(1.3, -0.4, 4.9), 0.22, 0.12, 4)
        }
        // 2: the tall street tree
        kind(2) { crown(0.0, 0.0, 6.7, 2.15, 2.8, 9, 3, 5); limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 5.4), 0.27, 0.15) }
        // 3: the conifer
        kind(3) { limb(p(0.0, 0.0, 0.0), p(0.0, 0.0, 1.6), 0.24, 0.2); tier(1.1, 2.4, 3.0, 0.0); tier(2.7, 1.95, 2.7, 0.3); tier(4.3, 1.45, 2.4, 0.7); tier(5.8, 0.95, 2.3, 1.1) }
        // 4: the young tree
        kind(4) { crown(0.0, 0.0, 4.0, 1.1, 1.5, 6, 2, 2); limb(p(0.0, 0.0, 0.0), p(0.05, 0.0, 3.2), 0.13, 0.08) }
        val r = Triple(v.toFloatArray(), idx.toShortArray(), ranges)
        v.clear(); idx.clear(); v.trimToSize(); idx.trimToSize()
        return r
    }
}
