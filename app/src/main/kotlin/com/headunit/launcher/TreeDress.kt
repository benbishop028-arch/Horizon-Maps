package com.headunit.launcher

/**
 * What the 3D trees wear in season (plain Kotlin, no Android): lights and presents at Christmas, pumpkins at Halloween, painted eggs at
 * Easter, hearts for Valentine's. One light shape for each kind of tree, drawn over the trees nearest you (those further off wear a far lighter one, [far]), and one ([ITEM]) that stands on
 * its own outside a few houses or on the grass, facing east. A colour of 2 and more glows (its own colour is what is over 2); of 4 and
 * more is light on the ground, only there at night.
 */
internal object TreeDress {
    /** After the kinds of tree: what stands on its own. */
    const val ITEM = TreeShapes.KINDS
    const val SHAPES = ITEM + 1
    private val v = ArrayList<Float>(); private val idx = ArrayList<Short>()
    private const val G = 2.0   // glows

    private fun put(x: Double, y: Double, z: Double, nx: Double, ny: Double, nz: Double, c: DoubleArray): Int {
        val l = Math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-9)
        for (q in doubleArrayOf(x, y, z, nx / l, ny / l, nz / l, c[0], c[1], c[2])) v.add(q.toFloat()); return v.size / 9 - 1
    }
    private fun tri(a: Int, b: Int, c: Int) { idx.add(a.toShort()); idx.add(b.toShort()); idx.add(c.toShort()) }
    private fun rgb(h: Int, glow: Boolean = false) = DoubleArray(3) { (h shr (16 - 8 * it) and 255) / 255.0 + if (glow) G else 0.0 }

    /** Light on the ground [r] metres round, fading to nothing. */
    private fun pool(x: Double, y: Double, r: Double, c: Int, k: Double) {
        val m = put(x, y, 0.05, 0.0, 0.0, 1.0, DoubleArray(3) { 2 * G + (c shr (16 - 8 * it) and 255) / 255.0 * k }); val o = v.size / 9; val e = doubleArrayOf(2 * G, 2 * G, 2 * G)
        for (i in 0 until 12) put(x + Math.cos(i * Math.PI / 6) * r, y + Math.sin(i * Math.PI / 6) * r, 0.05, 0.0, 0.0, 1.0, e)
        for (i in 0 until 12) tri(m, o + i, o + (i + 1) % 12)
    }
    /** A bulb: a small eight-sided bead. */
    private fun bulb(x: Double, y: Double, z: Double, r: Double, c: DoubleArray) {
        val d = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(-1.0, 0.0, 0.0), doubleArrayOf(0.0, -1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0), doubleArrayOf(0.0, 0.0, -1.0))
        val p = d.map { put(x + it[0] * r, y + it[1] * r, z + it[2] * r, it[0], it[1], it[2], c) }
        for (i in 0..3) { tri(p[i], p[(i + 1) % 4], p[4]); tri(p[(i + 1) % 4], p[i], p[5]) }
    }
    /** A box turned [t], from the ground up (no underside). */
    private fun box(x: Double, y: Double, z: Double, a: Double, b: Double, h: Double, t: Double, c: DoubleArray) {
        val co = Math.cos(t); val s = Math.sin(t); val px = { i: Double, j: Double -> x + i * co - j * s }; val py = { i: Double, j: Double -> y + i * s + j * co }
        val q = arrayOf(-a to -b, a to -b, a to b, -a to b)
        for (k in 0..3) { val (i0, j0) = q[k]; val (i1, j1) = q[(k + 1) % 4]; val nx = j1 - j0; val ny = i0 - i1; val wx = nx * co - ny * s; val wy = nx * s + ny * co
            val o = put(px(i0, j0), py(i0, j0), z, wx, wy, 0.0, c); put(px(i1, j1), py(i1, j1), z, wx, wy, 0.0, c); put(px(i1, j1), py(i1, j1), z + h, wx, wy, 0.0, c); put(px(i0, j0), py(i0, j0), z + h, wx, wy, 0.0, c)
            tri(o, o + 1, o + 2); tri(o, o + 2, o + 3) }
        val o = v.size / 9; for ((i, j) in q) put(px(i, j), py(i, j), z + h, 0.0, 0.0, 1.0, c); tri(o, o + 1, o + 2); tri(o, o + 2, o + 3)
    }
    private fun present(x: Double, y: Double, a: Double, h: Double, t: Double, paper: Int, ribbon: Int) {
        val r = rgb(ribbon); box(x, y, 0.0, a, a, h, t, rgb(paper)); box(x, y, 0.0, a * 0.2, a * 1.04, h * 1.03, t, r); box(x, y, 0.0, a * 1.04, a * 0.2, h * 1.03, t, r)
        for (k in 0..1) { val u = t + 0.8 + k * Math.PI; val dx = Math.cos(u) * a * 0.42; val dy = Math.sin(u) * a * 0.42; bulb(x + dx, y + dy, h * 1.03 + a * 0.2, a * 0.3, r) }
    }
    /** A round shape turned about its middle: [rings] of (height, width), [s] sides, each corner coloured by [c]. */
    private fun turned(x: Double, y: Double, z: Double, rings: List<Pair<Double, Double>>, s: Int, c: (Int, Int) -> DoubleArray, ribs: Double = 0.0) {
        val o = v.size / 9
        for ((k, r) in rings.withIndex()) for (i in 0 until s) {
            val t = 2 * Math.PI * i / s; val q = r.second * (if (i % 2 == 0) 1.0 else 1 - ribs); val a = rings[Math.max(0, k - 1)]; val b = rings[Math.min(rings.size - 1, k + 1)]
            val nz = -(b.second - a.second); val nr = b.first - a.first; put(x + Math.cos(t) * q, y + Math.sin(t) * q, z + r.first, Math.cos(t) * nr, Math.sin(t) * nr, nz, c(k, i))
        }
        for (k in 0 until rings.size - 1) for (i in 0 until s) { val a = o + k * s + i; val b = o + k * s + (i + 1) % s; tri(a, b, b + s); tri(a, b + s, a + s) }
    }
    private fun pumpkin(x: Double, y: Double, r: Double, face: Double) {
        val h = r * 1.5; val R = listOf(0.0 to 0.35, 0.18 to 0.86, 0.5 to 1.0, 0.82 to 0.84, 0.97 to 0.42, 0.93 to 0.02).map { it.first * h to it.second * r }
        val a = rgb(0xF08A24); val b = rgb(0xC9661A); turned(x, y, 0.0, R, 14, { _, i -> if (i % 2 == 0) a else b }, 0.09)
        box(x, y, h * 0.92, r * 0.11, r * 0.11, h * 0.24, 0.4, rgb(0x5E7A34))
        // the carved face, lit from inside
        val g = rgb(0xFFD24A, true)
        for (turn in 0..1) { fun at(u: Double, z: Double): Int { val t = face + turn * Math.PI + u; val w = r * (1.06 - 0.35 * Math.abs(z - 0.5) * Math.abs(z - 0.5) * 4); return put(x + Math.cos(t) * w, y + Math.sin(t) * w, z * h, Math.cos(t), Math.sin(t), 0.0, g) }
        for (e in doubleArrayOf(-0.42, 0.42)) tri(at(e - 0.2, 0.55), at(e + 0.2, 0.55), at(e, 0.8))
        tri(at(-0.08, 0.46), at(0.08, 0.46), at(0.0, 0.56))
        val m = doubleArrayOf(-0.62, -0.35, -0.12, 0.12, 0.35, 0.62); val lo = doubleArrayOf(0.38, 0.22, 0.17, 0.17, 0.22, 0.38); val up = doubleArrayOf(0.42, 0.36, 0.27, 0.34, 0.31, 0.42)
        val l = m.indices.map { at(m[it], lo[it]) }; val u = m.indices.map { at(m[it], up[it]) }; for (i in 0..4) { tri(l[i], l[i + 1], u[i + 1]); tri(l[i], u[i + 1], u[i]) } }
    }
    private fun egg(x: Double, y: Double, r: Double, a: Int, b: Int, c: Int) {
        val R = listOf(0.0 to 0.3, 0.2 to 0.75, 0.42 to 0.98, 0.44 to 0.99, 0.62 to 1.0, 0.92 to 0.98, 0.94 to 0.97, 1.16 to 0.88, 1.18 to 0.87, 1.5 to 0.66, 1.52 to 0.65, 1.78 to 0.34, 1.86 to 0.02).map { it.first * r * 1.25 to it.second * r }
        val col = intArrayOf(a, a, a, b, b, b, c, c, a, a, b, b, b); turned(x, y, 0.0, R, 8, { k, i -> rgb(if (k in 6..7 && i % 2 == 0) b else col[k]) })
    }
    private fun ballAt(x: Double, y: Double, z: Double, r: Double, h: Double, c: DoubleArray, s: Int = 8) = turned(x, y, z, listOf(0.0 to 0.05, 0.15 to 0.7, 0.5 to 1.0, 0.85 to 0.7, 1.0 to 0.03).map { it.first * h to it.second * r }, s, { _, _ -> c })
    private fun bunny(x: Double, y: Double, t: Double) {
        val w = rgb(0xF4EFE8); val p = rgb(0xF3B7C2); val c = Math.cos(t); val s = Math.sin(t); fun q(f: Double, l: Double) = (x + c * f - s * l) to (y + s * f + c * l)
        ballAt(x, y, 0.0, 0.62, 1.15, w); q(0.45, 0.0).let { ballAt(it.first, it.second, 0.75, 0.42, 0.8, w) }; q(-0.6, 0.0).let { ballAt(it.first, it.second, 0.25, 0.2, 0.38, w, 6) }
        for (l in doubleArrayOf(-0.17, 0.17)) { val e = q(0.36, l); ballAt(e.first, e.second, 1.4, 0.13, 0.85, w, 6); val i = q(0.43, l); ballAt(i.first, i.second, 1.5, 0.085, 0.62, p, 6) }
        q(0.86, 0.0).let { bulb(it.first, it.second, 1.18, 0.07, p) }; for (l in doubleArrayOf(-0.2, 0.2)) q(0.78, l).let { bulb(it.first, it.second, 1.32, 0.06, rgb(0x2A2430)) }
    }
    private fun heart(p: DoubleArray, n: DoubleArray, r: Double, c: DoubleArray) {
        val l = Math.hypot(n[0], n[1]).coerceAtLeast(1e-6); val ux = -n[1] / l; val uy = n[0] / l
        val o = doubleArrayOf(0.0, -1.0, 0.75, -0.2, 1.0, 0.35, 0.8, 0.78, 0.42, 0.85, 0.0, 0.45, -0.42, 0.85, -0.8, 0.78, -1.0, 0.35, -0.75, -0.2)
        val m = put(p[0] + n[0] * 0.18, p[1] + n[1] * 0.18, p[2] + n[2] * 0.1, n[0], n[1], n[2], c); val f = v.size / 9
        for (i in 0 until o.size / 2) put(p[0] + ux * o[2 * i] * r, p[1] + uy * o[2 * i] * r, p[2] + o[2 * i + 1] * r, n[0], n[1], n[2], DoubleArray(3) { c[it] * 0.82 }); val k = o.size / 2
        for (i in 0 until k) tri(m, f + i, f + (i + 1) % k)
    }
    /** A tier of the conifer's snow: a cap over the inner part of its branches. */
    private fun cap(z: Double, r: Double, h: Double, turn: Double) {
        val s = 9; val w = rgb(0xF3F7FC); val o = v.size / 9; val top = put(0.0, 0.0, z + h + 0.05, 0.0, 0.0, 1.0, w)
        for (i in 0 until s) { val t = 2 * Math.PI * i / s + turn; val f = if (i % 2 == 0) 0.74 else 0.5; put(Math.cos(t) * r * f, Math.sin(t) * r * f, z + h * (1 - f) + 0.09, Math.cos(t), Math.sin(t), r / h + 0.4, w) }
        for (i in 0 until s) tri(top, o + 1 + i, o + 1 + (i + 1) % s)
    }

    private val MID = arrayOf(doubleArrayOf(0.0, 0.0, 5.3), doubleArrayOf(0.2, -0.1, 6.1), doubleArrayOf(0.0, 0.0, 6.7), doubleArrayOf(0.0, 0.0, 3.5), doubleArrayOf(0.0, 0.0, 4.0))
    private val TIERS = arrayOf(doubleArrayOf(1.1, 2.4, 3.0, 0.0), doubleArrayOf(2.7, 1.95, 2.7, 0.3), doubleArrayOf(4.3, 1.45, 2.4, 0.7), doubleArrayOf(5.8, 0.95, 2.3, 1.1))

    /** Places on a crown's surface, wound round it from the top down: each a point and the way it faces. */
    private fun spots(kind: Int, n: Int, turns: Double): List<Pair<DoubleArray, DoubleArray>> {
        if (kind == 3) return TIERS.flatMap { (z, r, _, t) -> (0 until 7).map { i -> val a = 4 * Math.PI * i / 14 + t; doubleArrayOf(Math.cos(a) * r, Math.sin(a) * r, z + 0.05) to doubleArrayOf(Math.cos(a), Math.sin(a), 0.3) } }.let { l -> if (n >= l.size) l else l.filterIndexed { i, _ -> i * n / l.size != (i - 1) * n / l.size || i == 0 } }
        val (vs, ix, rg) = TreeShapes.shapes; val m = MID[kind]; val seen = (rg[2 * kind] until rg[2 * kind] + rg[2 * kind + 1]).map { ix[it].toInt() and 0xFFFF }.toSet().filter { vs[9 * it + 7] > vs[9 * it + 6] * 1.05f }
        return (0 until n).map { i ->
            val u = 0.93 - 1.35 * (i + 0.5) / n; val t = turns * 2 * Math.PI * (i + 0.5) / n; val s = Math.sqrt(1 - u * u); val d = doubleArrayOf(s * Math.cos(t), s * Math.sin(t), u)
            val b = seen.maxByOrNull { val x = vs[9 * it] - m[0]; val y = vs[9 * it + 1] - m[1]; val z = vs[9 * it + 2] - m[2]; (x * d[0] + y * d[1] + z * d[2]) / Math.sqrt(x * x + y * y + z * z) }!!
            doubleArrayOf(vs[9 * b] + d[0] * 0.1, vs[9 * b + 1] + d[1] * 0.1, vs[9 * b + 2] + d[2] * 0.1) to d
        }.distinctBy { it.first.map { q -> Math.round(q * 20) } }
    }

    /** A light seen from afar: a flat diamond facing out. Its corners sit at its middle, with the way out to each where the facing goes, so the shader can keep it big enough to see. */
    private fun dot(p: DoubleArray, n: DoubleArray, r: Double, c: DoubleArray) {
        val l = Math.hypot(n[0], n[1]).coerceAtLeast(1e-6); val ux = -n[1] / l * r; val uy = n[0] / l * r; val o = v.size / 9
        for (e in arrayOf(doubleArrayOf(ux, uy, 0.0), doubleArrayOf(0.0, 0.0, r), doubleArrayOf(-ux, -uy, 0.0), doubleArrayOf(0.0, 0.0, -r)))
            // (one that doesn't glow is an ordinary shape)
            if (c[0] < G) put(p[0] + n[0] * 0.3 + e[0], p[1] + n[1] * 0.3 + e[1], p[2] + n[2] * 0.3 + e[2], n[0], n[1], n[2], c) else
            for (q in doubleArrayOf(p[0] + n[0] * 0.3, p[1] + n[1] * 0.3, p[2] + n[2] * 0.3, e[0], e[1], e[2], c[0], c[1], c[2])) v.add(q.toFloat())
        tri(o, o + 1, o + 2); tri(o, o + 2, o + 3)
    }
    /**
     * What the trees further off wear: a few dozen triangles each instead of hundreds, and of those only the first few on every tree as far
     * as trees go. For each kind of tree: where its triangles start, how many corners they have, and how many of those are the first few.
     */
    @Synchronized
    fun far(season: Int): Triple<FloatArray, ShortArray, IntArray> {
        v.clear(); idx.clear(); val rg = IntArray(3 * TreeShapes.KINDS); var core = 0
        fun glow(r: Double, c: Int, k: Double) {
            val m = put(0.0, 0.0, 0.05, 0.0, 0.0, 1.0, DoubleArray(3) { 2 * G + (c shr (16 - 8 * it) and 255) / 255.0 * k }); val o = v.size / 9; val e = doubleArrayOf(2 * G, 2 * G, 2 * G)
            for (i in 0 until 6) put(Math.cos(i * Math.PI / 3) * r, Math.sin(i * Math.PI / 3) * r, 0.05, 0.0, 0.0, 1.0, e)
            for (i in 0 until 6) tri(m, o + i, o + (i + 1) % 6)
        }
        for (k in 0 until TreeShapes.KINDS) {
            val from = idx.size; val small = k == 4; val d = if (small) 0.75 else 1.0; val out = if (k == 3) 2.5 else 1.7 * d
            when (season) {
                Season.CHRISTMAS -> {
                    val c = intArrayOf(0xFFD88A, 0xFF4A3D, 0xFFD88A, 0x53E07A, 0xFFD88A, 0x5AA8FF)
                    val l = spots(k, if (small) 8 else 13, if (k == 2) 4.0 else 3.5).withIndex().toList(); val first = intArrayOf(0, 3, 5, 7, 10)
                    fun light(q: IndexedValue<Pair<DoubleArray, DoubleArray>>) = dot(q.value.first, q.value.second, 0.22, rgb(c[q.index % 6], true))
                    if (k == 3) for (a in 0..1) dot(doubleArrayOf(0.0, 0.0, 8.35), doubleArrayOf(a.toDouble(), 1.0 - a, 0.0), 0.42, rgb(0xFFE27A, true))
                    l.filter { it.index in first }.forEach { light(it) }; glow(5.5 * d, 0xFFC878, 0.42); core = idx.size - from
                    l.filter { it.index !in first }.forEach { light(it) }
                    // (the presents, without their ribbons: as the full ones, so they don't appear as you come up to them)
                    box(out * 0.95, 0.5, 0.0, 0.62 * d, 0.62 * d, 0.95 * d, 0.3, rgb(0xD23B3B)); box(-0.5, out, 0.0, 0.52 * d, 0.52 * d, 0.7 * d, 1.0, rgb(0x2F8F5B)); box(-out * 0.85, -out * 0.55, 0.0, 0.7 * d, 0.7 * d, 0.6 * d, 0.6, rgb(0x3E6FD0))
                }
                Season.HALLOWEEN -> {
                    glow(5.0 * d, 0xFF8A2A, 0.45); val o = rgb(0xF08A24); val f = rgb(0xFFD24A, true)
                    for ((x, y, r) in listOf(Triple(out, 0.5, 0.85 * d), Triple(-0.8, out, 0.62 * d), Triple(-out * 0.6, -out, 0.75 * d))) { bulb(x, y, r * 0.75, r, o); val l = Math.hypot(x, y); dot(doubleArrayOf(x + x / l * r * 0.6, y + y / l * r * 0.6, r * 0.8), doubleArrayOf(x / l, y / l, 0.0), r * 0.35, f); if (core == 0) core = idx.size - from }
                }
                Season.EASTER -> for ((x, y, c) in listOf(Triple(out, 0.4, 0xF6A5C0), Triple(0.4, out, 0x9CC7F2), Triple(-out * 0.9, 0.7, 0xF7D774), Triple(-0.2, -out, 0xB9A5EC))) { bulb(x, y, 0.5 * d, 0.55 * d, rgb(c)); if (core == 0) core = idx.size - from }
                Season.VALENTINE -> for (p in spots(k, if (small) 7 else 15, 3.3)) { val i = Math.abs((p.first[2] * 10).toInt()); dot(p.first, p.second, 0.42 * d, rgb(if (i % 3 == 0) 0xF58FB0 else 0xE0344E)); if (idx.size - from == 5 * 6) core = 5 * 6 }
            }
            rg[3 * k] = from; rg[3 * k + 1] = idx.size - from; rg[3 * k + 2] = core; core = 0
        }
        return Triple(v.toFloatArray(), idx.toShortArray(), rg).also { v.clear(); idx.clear() }
    }

    /** The shapes for [season] (as in [Season]): corners, triangles, and for each kind of tree where its triangles start and how many corners they have. */
    @Synchronized
    fun shapes(season: Int): Triple<FloatArray, ShortArray, IntArray> {
        v.clear(); idx.clear(); val rg = IntArray(2 * SHAPES)
        for (k in 0 until TreeShapes.KINDS) {
            val from = idx.size; val small = k == 4; val d = if (small) 0.75 else 1.0; val out = if (k == 3) 2.5 else 1.7 * d
            when (season) {
                Season.CHRISTMAS -> {
                    val c = intArrayOf(0xFFD88A, 0xFF4A3D, 0xFFD88A, 0x53E07A, 0xFFD88A, 0x5AA8FF)
                    for ((i, p) in spots(k, if (small) 12 else 26, if (k == 2) 4.0 else 3.5).withIndex()) bulb(p.first[0], p.first[1], p.first[2], 0.2, rgb(c[i % 6], true))
                    if (k == 3) { for (t in TIERS) cap(t[0], t[1], t[2], t[3]); bulb(0.0, 0.0, 8.35, 0.38, rgb(0xFFE27A, true)) }
                    pool(0.0, 0.0, 5.5 * d, 0xFFC878, 0.42)
                    present(out * 0.95, 0.5, 0.62 * d, 0.95 * d, 0.3, 0xD23B3B, 0xF6E3A1); present(-0.5, out, 0.52 * d, 0.7 * d, 1.0, 0x2F8F5B, 0xF4F1EA); present(-out * 0.85, -out * 0.55, 0.7 * d, 0.6 * d, 0.6, 0x3E6FD0, 0xF6E3A1); if (!small) present(out * 0.5, -out * 0.9, 0.42, 0.85, 0.2, 0xF2EEE6, 0xD23B3B)
                }
                Season.HALLOWEEN -> { pool(0.0, 0.0, 5.0 * d, 0xFF8A2A, 0.45); pumpkin(out, 0.5, 0.85 * d, 0.3); pumpkin(-0.8, out, 0.62 * d, 2.1); pumpkin(-out * 0.6, -out, 0.75 * d, 4.2) }
                Season.EASTER -> {
                    egg(out, 0.4, 0.5 * d, 0xF6A5C0, 0xFFF4D6, 0x8ED1C6); egg(0.4, out, 0.45 * d, 0x9CC7F2, 0xFFFFFF, 0xF7D774); egg(-out * 0.9, 0.7, 0.52 * d, 0xF7D774, 0xF58FA8, 0xFFFFFF); egg(-0.2, -out, 0.46 * d, 0xB9A5EC, 0xFFF4D6, 0x9BE0A0)
                    if (k == 0) bunny(out * 0.95, -out * 0.95, -0.7)
                }
                Season.VALENTINE -> for (p in spots(k, if (small) 7 else 15, 3.3)) { val i = Math.abs((p.first[2] * 10).toInt()); heart(p.first, p.second, 0.42 * d, rgb(if (i % 3 == 0) 0xF58FB0 else 0xE0344E)) }
            }
            rg[2 * k] = from; rg[2 * k + 1] = idx.size - from
        }
        val from = idx.size
        when (season) {
            Season.HALLOWEEN -> { pool(0.3, 0.0, 2.6, 0xFF8A2A, 0.55); pumpkin(0.0, 0.0, 0.62, 0.0); pumpkin(0.15, 0.98, 0.42, 0.25) }
            Season.EASTER -> { egg(0.0, 0.0, 0.42, 0xF6A5C0, 0xFFF4D6, 0x8ED1C6); egg(0.35, 0.8, 0.36, 0x9CC7F2, 0xFFFFFF, 0xF7D774); egg(-0.3, -0.75, 0.38, 0xB9A5EC, 0xFFF4D6, 0x9BE0A0) }
        }
        rg[2 * ITEM] = from; rg[2 * ITEM + 1] = idx.size - from
        return Triple(v.toFloatArray(), idx.toShortArray(), rg).also { v.clear(); idx.clear() }
    }
}
