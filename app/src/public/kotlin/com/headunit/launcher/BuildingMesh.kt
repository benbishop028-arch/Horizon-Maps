package com.headunit.launcher

/**
 * Our own 3D buildings, part 1 (plain Kotlin, no Android, so it can be checked on a computer): reading the buildings out of an
 * OpenMapTiles vector tile (the same tiles the map draws), and turning them into one shape per tile: walls and roofs, with the
 * light and colour details the drawing needs. Drawn by [LandmarkLayer] together with the landmarks and trees, so all of them hide
 * each other properly.
 */
object BuildingMesh {

    /** One building (or building part): its outline rings in tile units (outer first, then courtyards), height and base in metres. */
    class Bld(val rings: List<IntArray>, val height: Double, val base: Double)

    /** Bytes per corner in [Mesh.verts]: position (3 x 16-bit, in units of [Q] metres), normal (3 x 8-bit), height colour, light gradient, tone. */
    const val STRIDE = 12
    const val Q = 0.05

    class Mesh(val verts: ByteArray, val nVerts: Int, val index: IntArray, val nIndex: Int, val buildings: Int)

    // ---------- reading a vector tile (Mapbox Vector Tile, protocol buffers) ----------

    private class Pb(val b: ByteArray, var p: Int, val end: Int) {
        fun more() = p < end
        fun varint(): Long {
            var r = 0L; var s = 0
            while (true) {
                val x = b[p++].toInt() and 0xFF
                r = r or ((x and 0x7F).toLong() shl s)
                if (x < 0x80) return r
                s += 7
                if (s > 63) throw IllegalStateException("bad varint")
            }
        }
        fun sub(): Pb { val n = varint().toInt(); val q = Pb(b, p, p + n); p += n; return q }
        fun skip(wire: Int) {
            when (wire) { 0 -> varint(); 1 -> p += 8; 2 -> { val n = varint().toInt(); p += n }; 5 -> p += 4; else -> throw IllegalStateException("wire $wire") }
        }
        fun fixed32(): Int { val v = (b[p].toInt() and 255) or ((b[p + 1].toInt() and 255) shl 8) or ((b[p + 2].toInt() and 255) shl 16) or ((b[p + 3].toInt() and 255) shl 24); p += 4; return v }
        fun fixed64(): Long { var v = 0L; for (i in 0 until 8) v = v or ((b[p + i].toLong() and 255) shl (8 * i)); p += 8; return v }
    }

    /** The buildings in a tile (layer "building"), and the tile's extent (usually 4096 units a side). */
    fun read(tile: ByteArray): Pair<List<Bld>, Int> {
        val t = Pb(tile, 0, tile.size)
        while (t.more()) {
            val key = t.varint().toInt()
            if (key ushr 3 == 3 && key and 7 == 2) {
                val l = t.sub()
                val r = readLayer(l)
                if (r != null) return r
            } else t.skip(key and 7)
        }
        return Pair(emptyList(), 4096)
    }

    private fun readLayer(l0: Pb): Pair<List<Bld>, Int>? {
        // first the name, keys, values and extent (they may come after the features), then the features
        var name = ""; var extent = 4096
        val keys = ArrayList<String>(); val values = ArrayList<Any?>(); val feats = ArrayList<Pb>()
        val l = Pb(l0.b, l0.p, l0.end)
        while (l.more()) {
            val key = l.varint().toInt(); val f = key ushr 3; val w = key and 7
            when {
                f == 1 && w == 2 -> { val s = l.sub(); name = String(s.b, s.p, s.end - s.p, Charsets.UTF_8) }
                f == 2 && w == 2 -> feats.add(l.sub())
                f == 3 && w == 2 -> { val s = l.sub(); keys.add(String(s.b, s.p, s.end - s.p, Charsets.UTF_8)) }
                f == 4 && w == 2 -> values.add(readValue(l.sub()))
                f == 5 && w == 0 -> extent = l.varint().toInt()
                else -> l.skip(w)
            }
        }
        if (name != "building") return null
        val kH = keys.indexOf("render_height"); val kB = keys.indexOf("render_min_height"); val kHide = keys.indexOf("hide_3d")
        val out = ArrayList<Bld>(feats.size)
        for (fp in feats) {
            var type = 0; var tags: Pb? = null; var geom: Pb? = null
            while (fp.more()) {
                val key = fp.varint().toInt(); val f = key ushr 3; val w = key and 7
                when {
                    f == 2 && w == 2 -> tags = fp.sub()
                    f == 3 && w == 0 -> type = fp.varint().toInt()
                    f == 4 && w == 2 -> geom = fp.sub()
                    else -> fp.skip(w)
                }
            }
            if (type != 3 || geom == null) continue
            var h = 5.0; var base = 0.0; var hide = false
            if (tags != null) while (tags.more()) {
                val k = tags.varint().toInt(); if (!tags.more()) break
                val v = values.getOrNull(tags.varint().toInt())
                when (k) {
                    kH -> (v as? Number)?.let { h = it.toDouble() }
                    kB -> (v as? Number)?.let { base = it.toDouble() }
                    kHide -> hide = v == true
                }
            }
            if (hide) continue
            // (the same rule as the map: houses and shops with the map data's default height are drawn a little taller)
            if (h >= 4.5 && h <= 6.5 && base == 0.0) h = 9.0
            if (h <= base) continue
            for (poly in polygons(geom)) out.add(Bld(poly, h, base))
        }
        return Pair(out, extent)
    }

    private fun readValue(v: Pb): Any? {
        var r: Any? = null
        while (v.more()) {
            val key = v.varint().toInt(); val f = key ushr 3; val w = key and 7
            r = when {
                f == 1 && w == 2 -> { val s = v.sub(); String(s.b, s.p, s.end - s.p, Charsets.UTF_8) }
                f == 2 && w == 5 -> java.lang.Float.intBitsToFloat(v.fixed32()).toDouble()
                f == 3 && w == 1 -> java.lang.Double.longBitsToDouble(v.fixed64())
                f == 4 && w == 0 -> v.varint()
                f == 5 && w == 0 -> v.varint()
                f == 6 && w == 0 -> { val z = v.varint(); (z ushr 1) xor -(z and 1) }
                f == 7 && w == 0 -> v.varint() != 0L
                else -> { v.skip(w); r }
            }
        }
        return r
    }

    /** The geometry's polygons: each a list of rings (x, y pairs; outer ring first, then its holes). */
    private fun polygons(g: Pb): List<List<IntArray>> {
        val rings = ArrayList<IntArray>()
        var x = 0; var y = 0
        var cur = IntArrayList()
        while (g.more()) {
            val c = g.varint().toInt(); val id = c and 7; val n = c ushr 3
            when (id) {
                1 -> for (i in 0 until n) {
                    if (cur.size >= 6) rings.add(cur.toArray())
                    cur = IntArrayList()
                    val dx = g.varint().toInt(); val dy = g.varint().toInt()
                    x += (dx ushr 1) xor -(dx and 1); y += (dy ushr 1) xor -(dy and 1)
                    cur.add(x); cur.add(y)
                }
                2 -> for (i in 0 until n) {
                    val dx = g.varint().toInt(); val dy = g.varint().toInt()
                    x += (dx ushr 1) xor -(dx and 1); y += (dy ushr 1) xor -(dy and 1)
                    cur.add(x); cur.add(y)
                }
                7 -> { if (cur.size >= 6) rings.add(cur.toArray()); cur = IntArrayList() }
                else -> return emptyList()
            }
        }
        if (cur.size >= 6) rings.add(cur.toArray())
        // an outer ring turns one way (positive area in tile units), its holes the other
        val out = ArrayList<List<IntArray>>()
        var poly: ArrayList<IntArray>? = null
        var outerSign = 0
        for (r in rings) {
            val a = area(r)
            if (a == 0.0) continue
            val s = if (a > 0) 1 else -1
            if (outerSign == 0) outerSign = s
            if (s == outerSign || poly == null) { poly = arrayListOf(r); out.add(poly) } else poly.add(r)
        }
        return out
    }

    private class IntArrayList {
        var a = IntArray(16); var size = 0
        fun add(v: Int) { if (size == a.size) a = a.copyOf(size * 2); a[size++] = v }
        fun toArray() = a.copyOf(size)
    }

    private fun area(r: IntArray): Double {
        var s = 0.0; val n = r.size / 2
        for (i in 0 until n) { val j = (i + 1) % n; s += r[2 * i].toDouble() * r[2 * j + 1] - r[2 * j].toDouble() * r[2 * i + 1] }
        return s / 2
    }
    private fun areaD(r: DoubleArray): Double {
        var s = 0.0; val n = r.size / 2
        for (i in 0 until n) { val j = (i + 1) % n; s += r[2 * i] * r[2 * j + 1] - r[2 * j] * r[2 * i + 1] }
        return s / 2
    }

    // ---------- the shape ----------

    /** Cuts a ring down to the tile square (0..[e] each way): what sticks out belongs to the next tile, which draws it. */
    private fun clip(r: IntArray, e: Int): DoubleArray? {
        var pts = DoubleArray(r.size) { r[it].toDouble() }
        val E = e.toDouble()
        // (most rings are inside already)
        var inside = true
        for (i in 0 until r.size / 2) { val x = pts[2 * i]; val y = pts[2 * i + 1]; if (x < 0 || y < 0 || x > E || y > E) { inside = false; break } }
        if (inside) return pts
        for (edge in 0 until 4) {
            val n = pts.size / 2
            if (n < 3) return null
            val o = ArrayList<Double>(n * 2 + 8)
            fun inn(x: Double, y: Double) = when (edge) { 0 -> x >= 0; 1 -> x <= E; 2 -> y >= 0; else -> y <= E }
            fun cut(ax: Double, ay: Double, bx: Double, by: Double) {
                val t = when (edge) { 0 -> (0 - ax) / (bx - ax); 1 -> (E - ax) / (bx - ax); 2 -> (0 - ay) / (by - ay); else -> (E - ay) / (by - ay) }
                o.add(ax + (bx - ax) * t); o.add(ay + (by - ay) * t)
            }
            for (i in 0 until n) {
                val ax = pts[2 * i]; val ay = pts[2 * i + 1]; val j = (i + 1) % n; val bx = pts[2 * j]; val by = pts[2 * j + 1]
                val ai = inn(ax, ay); val bi = inn(bx, by)
                if (ai) { o.add(ax); o.add(ay); if (!bi) cut(ax, ay, bx, by) } else if (bi) cut(ax, ay, bx, by)
            }
            pts = o.toDoubleArray()
        }
        return if (pts.size >= 6) pts else null
    }

    /**
     * The tile's buildings as one shape, in metres around the tile's middle (x east, y south, z up). [unit]: metres per tile unit.
     * [skip]: buildings to leave out (a landmark's own block: the model stands there instead); it gets the outer ring in metres.
     */
    fun build(blds: List<Bld>, extent: Int, unit: Double, skip: (DoubleArray) -> Boolean): Mesh {
        val half = extent / 2.0
        val v = ByteBuf(); val idx = IntBuf()
        var nb = 0
        for (b in blds) {
            val rings = ArrayList<DoubleArray>(b.rings.size)
            for ((k, r) in b.rings.withIndex()) {
                val c = clip(r, extent)
                if (c == null) { if (k == 0) break else continue }
                // to metres around the tile's middle
                for (i in 0 until c.size / 2) { c[2 * i] = (c[2 * i] - half) * unit; c[2 * i + 1] = (c[2 * i + 1] - half) * unit }
                rings.add(dedupe(c) ?: if (k == 0) break else continue)
            }
            if (rings.isEmpty()) continue
            if (skip(rings[0])) continue
            val top = b.height; val base = b.base
            val hc = (Math.min(top, 150.0) / 150.0 * 255).toInt()
            // (each building a shade lighter or darker, by where it stands, so a street of them isn't one flat colour)
            val tone = ((rings[0][0] * 7.31 + rings[0][1] * 3.17).let { Math.abs(it * 1000.0).toLong() } % 256).toInt()
            val gTop = grad(1.0 + base, top); val gBot = grad(base, top)
            val eW = extent * unit / 2 - 0.01
            for ((k, r) in rings.withIndex()) {
                val n = r.size / 2
                val a = areaD(r)
                val s = if ((k == 0) == (a > 0)) 1.0 else -1.0
                for (i in 0 until n) {
                    val j = (i + 1) % n
                    val ax = r[2 * i]; val ay = r[2 * i + 1]; val bx = r[2 * j]; val by = r[2 * j + 1]
                    // (no wall along the tile's edge: the building goes on in the next tile)
                    if ((ax <= -eW && bx <= -eW) || (ax >= eW && bx >= eW) || (ay <= -eW && by <= -eW) || (ay >= eW && by >= eW)) continue
                    val dx = bx - ax; val dy = by - ay; val len = Math.sqrt(dx * dx + dy * dy)
                    if (len < 0.05) continue
                    val nx = s * dy / len; val ny = -s * dx / len
                    val i0 = v.n
                    v.put(ax, ay, base, nx, ny, 0.0, hc, gBot, tone); v.put(bx, by, base, nx, ny, 0.0, hc, gBot, tone)
                    v.put(bx, by, top, nx, ny, 0.0, hc, gTop, tone); v.put(ax, ay, top, nx, ny, 0.0, hc, gTop, tone)
                    idx.add(i0); idx.add(i0 + 1); idx.add(i0 + 2); idx.add(i0); idx.add(i0 + 2); idx.add(i0 + 3)
                }
            }
            // the roof
            val flat = ArrayList<Double>(); val holes = ArrayList<Int>()
            for ((k, r) in rings.withIndex()) { if (k > 0) holes.add(flat.size / 2); for (d in r) flat.add(d) }
            val fa = flat.toDoubleArray()
            val tri = Earcut.triangulate(fa, holes.toIntArray())
            val r0 = v.n
            for (i in 0 until fa.size / 2) v.put(fa[2 * i], fa[2 * i + 1], top, 0.0, 0.0, 1.0, hc, 255, tone)
            for (t in tri) idx.add(r0 + t)
            nb++
        }
        return Mesh(v.b, v.n, idx.a, idx.n, nb)
    }

    /** MapLibre's darkening towards the foot of tall buildings' walls (as a 0..255 fraction; the drawing keeps it above its floor). */
    private fun grad(t: Double, h: Double): Int = (Math.min(1.0, Math.max(0.0, t * Math.sqrt(h / 150.0))) * 255).toInt()

    /** The ring without corners that repeat (and without the closing corner), or null if fewer than 3 are left. */
    private fun dedupe(r: DoubleArray): DoubleArray? {
        val o = ArrayList<Double>(r.size)
        val n = r.size / 2
        for (i in 0 until n) {
            val x = r[2 * i]; val y = r[2 * i + 1]
            if (o.size >= 2 && Math.abs(o[o.size - 2] - x) < 0.01 && Math.abs(o[o.size - 1] - y) < 0.01) continue
            o.add(x); o.add(y)
        }
        while (o.size >= 4 && Math.abs(o[0] - o[o.size - 2]) < 0.01 && Math.abs(o[1] - o[o.size - 1]) < 0.01) { o.removeAt(o.size - 1); o.removeAt(o.size - 1) }
        return if (o.size >= 6) o.toDoubleArray() else null
    }

    private class ByteBuf {
        var b = ByteArray(STRIDE * 1024); var n = 0
        private fun s16(o: Int, v: Double) {
            val q = Math.round(v / Q).coerceIn(-32767L, 32767L).toInt()
            b[o] = q.toByte(); b[o + 1] = (q shr 8).toByte()   // (little-endian, as the graphics chip reads it on Android)
        }
        fun put(x: Double, y: Double, z: Double, nx: Double, ny: Double, nz: Double, hc: Int, g: Int, tone: Int) {
            if ((n + 1) * STRIDE > b.size) b = b.copyOf(b.size * 2)
            val o = n * STRIDE
            s16(o, x); s16(o + 2, y); s16(o + 4, z)
            b[o + 6] = Math.round(nx * 127).toInt().toByte(); b[o + 7] = Math.round(ny * 127).toInt().toByte(); b[o + 8] = Math.round(nz * 127).toInt().toByte()
            b[o + 9] = hc.toByte(); b[o + 10] = g.toByte(); b[o + 11] = tone.toByte()
            n++
        }
    }
    private class IntBuf {
        var a = IntArray(4096); var n = 0
        fun add(v: Int) { if (n == a.size) a = a.copyOf(n * 2); a[n++] = v }
    }
}

/**
 * Fills a polygon (with holes) with triangles: the "earcut" method (after Mapbox's earcut, ISC licence), so courtyards stay open.
 * [data]: x, y pairs, outer ring first; [holes]: where each hole starts (in corners). Returns corner numbers, three per triangle.
 */
object Earcut {
    private class N(val i: Int, val x: Double, val y: Double) {
        var prev: N = this; var next: N = this; var steiner = false
    }

    fun triangulate(data: DoubleArray, holes: IntArray): IntArray {
        val hasHoles = holes.isNotEmpty()
        val outerLen = if (hasHoles) holes[0] * 2 else data.size
        var outer = linked(data, 0, outerLen, true) ?: return IntArray(0)
        val tri = ArrayList<Int>()
        if (outer.next === outer.prev) return IntArray(0)
        if (hasHoles) outer = eliminateHoles(data, holes, outer)
        earcutLinked(outer, tri, 0)
        return tri.toIntArray()
    }

    private fun linked(d: DoubleArray, start: Int, end: Int, clockwise: Boolean): N? {
        var last: N? = null
        if (clockwise == (signedArea(d, start, end) > 0)) {
            var i = start; while (i < end) { last = insert(i / 2, d[i], d[i + 1], last); i += 2 }
        } else {
            var i = end - 2; while (i >= start) { last = insert(i / 2, d[i], d[i + 1], last); i -= 2 }
        }
        if (last != null && equals(last, last.next)) { remove(last); last = last.next }
        return last
    }

    private fun filter(start: N, end0: N? = null): N {
        var end = end0 ?: start
        var p = start
        var again: Boolean
        do {
            again = false
            if (!p.steiner && (equals(p, p.next) || area(p.prev, p, p.next) == 0.0)) {
                remove(p); p = p.prev; end = p
                if (p === p.next) break
                again = true
            } else p = p.next
        } while (again || p !== end)
        return end
    }

    private fun earcutLinked(ear0: N?, tri: ArrayList<Int>, pass: Int) {
        var ear = ear0 ?: return
        var stop = ear
        var guard = 0
        while (ear.prev !== ear.next) {
            if (++guard > 200000) return
            val prev = ear.prev; val next = ear.next
            if (isEar(ear)) {
                tri.add(prev.i); tri.add(ear.i); tri.add(next.i)
                remove(ear)
                ear = next.next; stop = next.next
                continue
            }
            ear = next
            if (ear === stop) {
                when (pass) {
                    0 -> earcutLinked(filter(ear), tri, 1)
                    1 -> { val e = cure(filter(ear), tri); earcutLinked(e, tri, 2) }
                    2 -> split(ear, tri)
                }
                return
            }
        }
    }

    private fun isEar(ear: N): Boolean {
        val a = ear.prev; val b = ear; val c = ear.next
        if (area(a, b, c) >= 0) return false
        var p = ear.next.next
        while (p !== ear.prev) {
            if (inTri(a.x, a.y, b.x, b.y, c.x, c.y, p.x, p.y) && area(p.prev, p, p.next) >= 0) return false
            p = p.next
        }
        return true
    }

    private fun cure(start0: N, tri: ArrayList<Int>): N {
        var start = start0
        var p = start
        do {
            val a = p.prev; val b = p.next.next
            if (!equals(a, b) && intersects(a, p, p.next, b) && locallyInside(a, b) && locallyInside(b, a)) {
                tri.add(a.i); tri.add(p.i); tri.add(b.i)
                remove(p); remove(p.next)
                p = b; start = b
            }
            p = p.next
        } while (p !== start)
        return filter(p)
    }

    private fun split(start: N, tri: ArrayList<Int>) {
        var a = start
        do {
            var b = a.next.next
            while (b !== a.prev) {
                if (a.i != b.i && isValidDiagonal(a, b)) {
                    var c = splitPolygon(a, b)
                    val a2 = filter(a, a.next); c = filter(c, c.next)
                    earcutLinked(a2, tri, 0); earcutLinked(c, tri, 0)
                    return
                }
                b = b.next
            }
            a = a.next
        } while (a !== start)
    }

    private fun eliminateHoles(d: DoubleArray, holes: IntArray, outer0: N): N {
        var outer = outer0
        val queue = ArrayList<N>()
        for (k in holes.indices) {
            val s = holes[k] * 2; val e = if (k < holes.size - 1) holes[k + 1] * 2 else d.size
            val list = linked(d, s, e, false) ?: continue
            if (list === list.next) list.steiner = true
            queue.add(leftmost(list))
        }
        queue.sortWith(compareBy<N> { it.x }.thenBy { it.y })
        for (h in queue) outer = eliminateHole(h, outer)
        return outer
    }

    private fun eliminateHole(hole: N, outer: N): N {
        val bridge = findBridge(hole, outer) ?: return outer
        val rev = splitPolygon(bridge, hole)
        filter(rev, rev.next)
        return filter(bridge, bridge.next)
    }

    private fun findBridge(hole: N, outer: N): N? {
        var p = outer
        val hx = hole.x; val hy = hole.y
        var qx = Double.NEGATIVE_INFINITY
        var m: N? = null
        if (equals(hole, p)) return p
        do {
            if (equals(hole, p.next)) return p.next
            if (hy <= p.y && hy >= p.next.y && p.next.y != p.y) {
                val x = p.x + (hy - p.y) * (p.next.x - p.x) / (p.next.y - p.y)
                if (x <= hx && x > qx) {
                    qx = x
                    m = if (p.x < p.next.x) p else p.next
                    if (x == hx) return m
                }
            }
            p = p.next
        } while (p !== outer)
        if (m == null) return null
        val stop = m
        val mx = m.x; val my = m.y
        var tanMin = Double.POSITIVE_INFINITY
        p = m
        do {
            if (hx >= p.x && p.x >= mx && hx != p.x &&
                inTri(if (hy < my) hx else qx, hy, mx, my, if (hy < my) qx else hx, hy, p.x, p.y)) {
                val tan = Math.abs(hy - p.y) / (hx - p.x)
                if (locallyInside(p, hole) && (tan < tanMin || (tan == tanMin && (p.x > m!!.x || (p.x == m.x && sectorContains(m, p)))))) {
                    m = p; tanMin = tan
                }
            }
            p = p.next
        } while (p !== stop)
        return m
    }

    private fun sectorContains(m: N, p: N) = area(m.prev, m, p.prev) < 0 && area(p.next, m, m.next) < 0

    private fun leftmost(start: N): N {
        var p = start; var l = start
        do { if (p.x < l.x || (p.x == l.x && p.y < l.y)) l = p; p = p.next } while (p !== start)
        return l
    }

    private fun isValidDiagonal(a: N, b: N): Boolean =
        a.next.i != b.i && a.prev.i != b.i && !intersectsPolygon(a, b) &&
            ((locallyInside(a, b) && locallyInside(b, a) && middleInside(a, b) && (area(a.prev, a, b.prev) != 0.0 || area(a, b.prev, b) != 0.0)) ||
                (equals(a, b) && area(a.prev, a, a.next) > 0 && area(b.prev, b, b.next) > 0))

    private fun area(p: N, q: N, r: N) = (q.y - p.y) * (r.x - q.x) - (q.x - p.x) * (r.y - q.y)
    private fun equals(a: N, b: N) = a.x == b.x && a.y == b.y
    private fun inTri(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double, px: Double, py: Double) =
        (cx - px) * (ay - py) >= (ax - px) * (cy - py) && (ax - px) * (by - py) >= (bx - px) * (ay - py) && (bx - px) * (cy - py) >= (cx - px) * (by - py)

    private fun intersects(p1: N, q1: N, p2: N, q2: N): Boolean {
        val o1 = sign(area(p1, q1, p2)); val o2 = sign(area(p1, q1, q2)); val o3 = sign(area(p2, q2, p1)); val o4 = sign(area(p2, q2, q1))
        if (o1 != o2 && o3 != o4) return true
        if (o1 == 0 && onSeg(p1, p2, q1)) return true
        if (o2 == 0 && onSeg(p1, q2, q1)) return true
        if (o3 == 0 && onSeg(p2, p1, q2)) return true
        if (o4 == 0 && onSeg(p2, q1, q2)) return true
        return false
    }
    private fun onSeg(p: N, q: N, r: N) = q.x <= Math.max(p.x, r.x) && q.x >= Math.min(p.x, r.x) && q.y <= Math.max(p.y, r.y) && q.y >= Math.min(p.y, r.y)
    private fun sign(v: Double) = if (v > 0) 1 else if (v < 0) -1 else 0

    private fun intersectsPolygon(a: N, b: N): Boolean {
        var p = a
        do {
            if (p.i != a.i && p.next.i != a.i && p.i != b.i && p.next.i != b.i && intersects(p, p.next, a, b)) return true
            p = p.next
        } while (p !== a)
        return false
    }

    private fun locallyInside(a: N, b: N) =
        if (area(a.prev, a, a.next) < 0) area(a, b, a.next) >= 0 && area(a, a.prev, b) >= 0 else area(a, b, a.prev) < 0 || area(a, a.next, b) < 0

    private fun middleInside(a: N, b: N): Boolean {
        var p = a; var inside = false
        val px = (a.x + b.x) / 2; val py = (a.y + b.y) / 2
        do {
            if (((p.y > py) != (p.next.y > py)) && p.next.y != p.y && (px < (p.next.x - p.x) * (py - p.y) / (p.next.y - p.y) + p.x)) inside = !inside
            p = p.next
        } while (p !== a)
        return inside
    }

    private fun splitPolygon(a: N, b: N): N {
        val a2 = N(a.i, a.x, a.y); val b2 = N(b.i, b.x, b.y)
        val an = a.next; val bp = b.prev
        a.next = b; b.prev = a
        a2.next = an; an.prev = a2
        b2.next = a2; a2.prev = b2
        bp.next = b2; b2.prev = bp
        return b2
    }

    private fun insert(i: Int, x: Double, y: Double, last: N?): N {
        val p = N(i, x, y)
        if (last == null) { p.prev = p; p.next = p } else { p.next = last.next; p.prev = last; last.next.prev = p; last.next = p }
        return p
    }

    private fun remove(p: N) { p.next.prev = p.prev; p.prev.next = p.next }

    private fun signedArea(d: DoubleArray, start: Int, end: Int): Double {
        var sum = 0.0; var j = end - 2; var i = start
        while (i < end) { sum += (d[j] - d[i]) * (d[i + 1] + d[j + 1]); j = i; i += 2 }
        return sum
    }
}
