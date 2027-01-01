package com.headunit.launcher

/**
 * Our own 3D buildings, part 1 (plain Kotlin, no Android, so it can be checked on a computer): reading the buildings out of an
 * OpenMapTiles vector tile (the same tiles the map draws), and turning them into one shape per tile: walls and roofs, with the
 * light and colour details the drawing needs. Drawn by [LandmarkLayer] together with the landmarks and trees, so all of them hide
 * each other properly.
 */
object BuildingMesh {

    /** One building (or building part): its outline rings in tile units (outer first, then courtyards), height and base in metres. */
    class Bld(val rings: List<IntArray>, val height: Double, val base: Double, val colour: Int = -1)

    /**
     * The building colours (0: none, the map's own colour by height). A building's colour comes from the map data where it has one
     * (the nearest of these); the others keep the map's own colour.
     */
    val PALETTE = intArrayOf(0x000000,
        0xC9987C, 0xD9C3A5, 0xB87F63, 0xE0D6C4, 0xBFB5A8,
        0xB8725A, 0xC9BBA2, 0xA9A8A4, 0xC2A58E,
        0x9FB4C4, 0xB8B8B4, 0x8E9AA6,
        0xA0603C, 0xE6DCC8, 0x5C646C)

    /** The nearest palette colour (1 to 15) to [rgb]. */
    fun nearest(rgb: Int): Int {
        var best = 1; var bd = Int.MAX_VALUE
        for (i in 1 until PALETTE.size) {
            val p = PALETTE[i]
            val dr = (p shr 16 and 255) - (rgb shr 16 and 255); val dg = (p shr 8 and 255) - (rgb shr 8 and 255); val db = (p and 255) - (rgb and 255)
            val d = 2 * dr * dr + 4 * dg * dg + 3 * db * db
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    /** The map data's colour ("#rrggbb" or "#rgb"), or -1. */
    fun parseColour(v: Any?): Int {
        val t = (v as? String)?.trim() ?: return -1
        if (!t.startsWith("#")) return -1
        return try {
            when (t.length) {
                7 -> t.substring(1).toInt(16)
                4 -> { val r = t.substring(1, 2).toInt(16); val g = t.substring(2, 3).toInt(16); val b = t.substring(3, 4).toInt(16); (r * 17 shl 16) or (g * 17 shl 8) or (b * 17) }
                else -> -1
            }
        } catch (e: NumberFormatException) { -1 }
    }

    /**
     * The palette colour for a building: from the map data's colour only, else 0 (the map's own colour). (Guessing the rest from
     * their size made the map far too busy.)
     */
    fun colourIndex(colour: Int, top: Double, area: Double, tone: Int): Int = if (colour >= 0) nearest(colour) else 0

    /** In place of a building's own small shade (0 to 14): a tank or silo, drawn without windows. */
    const val NO_WINDOWS = 15

    /**
     * A storage tank or silo, told by its outline, as the map tiles don't say: round, with eight corners or more (the tiles leave corners out), and not as tall as a round
     * tower block (#829).
     */
    internal fun tank(b: Bld): Boolean {
        if (b.height > 30.0 || b.rings.size != 1) return false
        val r = b.rings[0]; var n = r.size / 2
        if (n > 1 && r[0] == r[2 * n - 2] && r[1] == r[2 * n - 1]) n--
        if (n < 8) return false
        // (the middle of its box, not of its corners, which can be closer together on one side)
        var x0 = r[0]; var x1 = x0; var y0 = r[1]; var y1 = y0
        for (i in 0 until n) { x0 = Math.min(x0, r[2 * i]); x1 = Math.max(x1, r[2 * i]); y0 = Math.min(y0, r[2 * i + 1]); y1 = Math.max(y1, r[2 * i + 1]) }
        val cx = (x0 + x1) / 2.0; val cy = (y0 + y1) / 2.0; val rad = (x1 - x0 + y1 - y0) / 4.0
        // (the tiles round corners to whole units, about half a metre, and a tank left with few corners is further from round)
        val off = Math.max(1.5, rad * (if (n < 12) 0.09 else 0.05)); val side = rad * 0.9
        for (i in 0 until n) {
            if (Math.abs(Math.hypot(r[2 * i] - cx, r[2 * i + 1] - cy) - rad) > off) return false
            val j = (i + 1) % n
            if (Math.hypot((r[2 * j] - r[2 * i]).toDouble(), (r[2 * j + 1] - r[2 * i + 1]).toDouble()) > side) return false
        }
        return true
    }

    /** Bytes per corner in [Mesh.verts]: position (3 x 16-bit, in units of [Q] metres), normal (3 x 8-bit), height colour, light gradient, colour and tone. */
    const val STRIDE = 12
    const val Q = 0.05

    /** Part of a tile's shapes (at most 65,535 corners, so 16-bit numbers can name them): corners, then the solid triangles and the ground-shade ones. */
    class Chunk(val verts: ByteArray, val nVerts: Int, val solid: ShortArray, val nSolid: Int, val shade: ShortArray, val nShade: Int, val lines: ShortArray, val nLines: Int, val blocks: Blocks)
    /**
     * A part's buildings by where they stand, [GRID] by [GRID] blocks to a tile, each block's triangles together, so only the blocks on
     * the screen are drawn. [at]: per block its first solid number and how many, then its first ground-shade number and how many (counted
     * from the shade's own start). [box]: per block its west, north, east and south edge and its top, in metres.
     */
    class Blocks(val n: Int, val at: IntArray, val box: FloatArray, val one: Ones)
    /**
     * The buildings one by one, in the same order: [from] per block its first building (and one more, the end), [first] per building its first
     * solid number (and the end), [shape] its box (see [SeePast]). The rest changes as it is drawn: how see-through each is now ([see]) and
     * when it last hid the route ([hid]), and how many in each block are see-through ([busy]).
     */
    class Ones(val from: IntArray, val first: IntArray, val shape: FloatArray) {
        val see = FloatArray(first.size - 1); val hid = LongArray(first.size - 1); val busy = IntArray(from.size - 1)
    }
    const val GRID = 8
    /** [homes]: a few of the houses, for seasonal decorations (see [Homes]). */
    class Mesh(val chunks: List<Chunk>, val buildings: Int, val homes: FloatArray = FloatArray(0), val ground: BuiltGround? = null)

    // ---------- reading a vector tile (Mapbox Vector Tile, protocol buffers) ----------

    internal class Pb(val b: ByteArray, var p: Int, val end: Int) {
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
        val kH = keys.indexOf("render_height"); val kB = keys.indexOf("render_min_height"); val kHide = keys.indexOf("hide_3d"); val kC = keys.indexOf("colour")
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
            var h = 5.0; var base = 0.0; var hide = false; var colour = -1
            if (tags != null) while (tags.more()) {
                val k = tags.varint().toInt(); if (!tags.more()) break
                val v = values.getOrNull(tags.varint().toInt())
                when (k) {
                    kH -> (v as? Number)?.let { h = it.toDouble() }
                    kB -> (v as? Number)?.let { base = it.toDouble() }
                    kHide -> hide = v == true
                    kC -> colour = parseColour(v)
                }
            }
            if (hide) continue
            // (houses and shops with the map data's default height: a low two storeys, as Mapbox draws them)
            if (h >= 4.5 && h <= 6.5 && base == 0.0) h = 5.0
            if (h <= base) continue
            for (poly in polygons(geom)) out.add(Bld(poly, h, base, colour))
        }
        return Pair(out, extent)
    }

    /**
     * Each feature of the layers named in [want]: the layer, its extent, the feature's kind (2 a line, 3 an area), a look-up for its tags
     * and its geometry (only worked out when asked for).
     */
    internal fun features(tile: ByteArray, want: Set<String>, each: (String, Int, Int, (String) -> Any?, () -> Pb) -> Unit) {
        val t = Pb(tile, 0, tile.size)
        while (t.more()) {
            val key0 = t.varint().toInt()
            if (key0 ushr 3 != 3 || key0 and 7 != 2) { t.skip(key0 and 7); continue }
            val l0 = t.sub()
            // (the name first, so the layers not wanted are passed over)
            var name = ""
            val n = Pb(l0.b, l0.p, l0.end)
            while (n.more() && name.isEmpty()) { val k = n.varint().toInt(); if (k ushr 3 == 1 && k and 7 == 2) { val s = n.sub(); name = String(s.b, s.p, s.end - s.p, Charsets.UTF_8) } else n.skip(k and 7) }
            if (name !in want) continue
            var extent = 4096
            val keys = ArrayList<String>(); val values = ArrayList<Any?>(); val feats = ArrayList<Pb>()
            while (l0.more()) {
                val k = l0.varint().toInt(); val f = k ushr 3; val w = k and 7
                when {
                    f == 2 && w == 2 -> feats.add(l0.sub())
                    f == 3 && w == 2 -> { val s = l0.sub(); keys.add(String(s.b, s.p, s.end - s.p, Charsets.UTF_8)) }
                    f == 4 && w == 2 -> values.add(readValue(l0.sub()))
                    f == 5 && w == 0 -> extent = l0.varint().toInt()
                    else -> l0.skip(w)
                }
            }
            for (fp in feats) {
                var type = 0; var tags: Pb? = null; var geom: Pb? = null
                while (fp.more()) {
                    val k = fp.varint().toInt(); val f = k ushr 3; val w = k and 7
                    when { f == 2 && w == 2 -> tags = fp.sub(); f == 3 && w == 0 -> type = fp.varint().toInt(); f == 4 && w == 2 -> geom = fp.sub(); else -> fp.skip(w) }
                }
                val g = geom ?: continue; val tg = tags
                each(name, extent, type, { want1 ->
                    var v: Any? = null
                    if (tg != null) { val q = Pb(tg.b, tg.p, tg.end); while (q.more()) { val a = q.varint().toInt(); if (!q.more()) break; val b = q.varint().toInt(); if (keys.getOrNull(a) == want1) { v = values.getOrNull(b); break } } }
                    v
                }, { Pb(g.b, g.p, g.end) })
            }
        }
    }

    /** The geometry's lines, each as x, y pairs. */
    /** The spots of a point feature, as x, y pairs. */
    internal fun points(g: Pb): IntArray {
        val out = IntArrayList(); var x = 0; var y = 0
        while (g.more()) {
            val c = g.varint().toInt()
            if (c and 7 != 1) break
            for (i in 0 until (c ushr 3)) {
                val dx = g.varint().toInt(); val dy = g.varint().toInt()
                x += (dx ushr 1) xor -(dx and 1); y += (dy ushr 1) xor -(dy and 1)
                out.add(x); out.add(y)
            }
        }
        return out.toArray()
    }

    internal fun lines(g: Pb): List<IntArray> {
        val out = ArrayList<IntArray>(); var x = 0; var y = 0; var cur = IntArrayList()
        while (g.more()) {
            val c = g.varint().toInt(); val id = c and 7
            if (id != 1 && id != 2) return out
            for (i in 0 until (c ushr 3)) {
                if (id == 1) { if (cur.size >= 4) out.add(cur.toArray()); cur = IntArrayList() }
                val dx = g.varint().toInt(); val dy = g.varint().toInt()
                x += (dx ushr 1) xor -(dx and 1); y += (dy ushr 1) xor -(dy and 1)
                cur.add(x); cur.add(y)
            }
        }
        if (cur.size >= 4) out.add(cur.toArray())
        return out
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
    internal fun polygons(g: Pb): List<List<IntArray>> {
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
     * The tile's buildings as shapes, in metres around the tile's middle (x east, y south, z up). [unit]: metres per tile unit.
     * [skip]: buildings to leave out (a landmark's own block: the model stands there instead); it gets the outer ring in metres.
     *
     * Like Mapbox's: the upright corners are rounded, the top edge is rounded over onto the roof, and each building on the ground has a
     * soft shade on the ground around it (drawn in a second pass, see [Chunk.nSolid]). Corners have one normal each (blended between the
     * walls they join), so the light runs smoothly round a rounded corner.
     */
    fun build(blds: List<Bld>, extent: Int, unit: Double, skip: (DoubleArray) -> Boolean, simple: Boolean = false, minArea: Double = 0.0, sloped: Boolean = false): Mesh {
        // [simple]: for buildings far away (plain blocks: no rounding, no shade, no outline; buildings under [minArea] square metres left out)
        val half = extent / 2.0
        val K = if (simple) 3 else 4   // corners stored per outline corner
        val eW = extent * unit / 2 - 0.01
        val chunks = ArrayList<Chunk>()
        var v = ByteBuf(); var solid = ShortBuf(); var shade = ShortBuf(); var lines = ShortBuf(); var blocks = BlockBuf()
        fun close() { if (v.n > 0) chunks.add(Chunk(v.b, v.n, solid.a, solid.n, shade.a, shade.n, lines.a, lines.n, blocks.done(solid.n, shade.n))); blocks = BlockBuf(); v = ByteBuf(); solid = ShortBuf(); shade = ShortBuf(); lines = ShortBuf() }
        var nb = 0
        // ([sloped]: ordinary houses get a sloped roof, see [HouseRoofs])
        class Plot(val b: Bld, val rings: List<DoubleArray>, val area: Double, val tone0: Int, eW: Double) {
            val x0 = low(0); val y0 = low(1); val x1 = -low(0, -1.0); val y1 = -low(1, -1.0)
            /** The block it stands in, by its middle. */
            val block = place((y0 + y1) / 2, eW) * GRID + place((x0 + x1) / 2, eW)
            private fun low(k: Int, by: Double = 1.0): Double { var m = Double.MAX_VALUE; val r = rings[0]; var i = k; while (i < r.size) { m = Math.min(m, r[i] * by); i += 2 }; return m }
            private fun place(v: Double, eW: Double) = ((v / eW + 1) / 2 * GRID).toInt().coerceIn(0, GRID - 1)
        }
        val plots = ArrayList<Plot>(blds.size)
        val ground = if (simple) null else BuiltGround(extent * unit / 2)
        for (b in blds) {
            val rings = ArrayList<DoubleArray>(b.rings.size)
            for ((k, r) in b.rings.withIndex()) {
                val c = clip(r, extent)
                if (c == null) { if (k == 0) break else continue }
                for (i in 0 until c.size / 2) { c[2 * i] = (c[2 * i] - half) * unit; c[2 * i + 1] = (c[2 * i + 1] - half) * unit }
                rings.add(dedupe(c) ?: if (k == 0) break else continue)
            }
            if (rings.isEmpty()) continue
            if (minArea > 0.0 && Math.abs(areaD(rings[0])) < minArea) continue
            if (b.base < 2.0) ground?.add(rings)   // (landmarks too)
            if (skip(rings[0])) continue
            val area = Math.abs(areaD(rings[0])); val tone0 = ((rings[0][0] * 7.31 + rings[0][1] * 3.17).let { Math.abs(it * 1000.0).toLong() } % 256).toInt()
            val whole = Plot(b, rings, area, tone0, eW)
            // (a distant tile is four of the near ones: a building across the line between two is cut there, so the part a near tile
            // draws can be left out)
            if (!simple || (whole.x0 >= 0 || whole.x1 <= 0) && (whole.y0 >= 0 || whole.y1 <= 0)) { plots.add(whole); continue }
            for (q in 0 until 4) {
                val dx = (q and 1) * (extent / 2); val dy = (q shr 1) * (extent / 2); val part = ArrayList<DoubleArray>()
                for ((k, r) in b.rings.withIndex()) {
                    val c = clip(IntArray(r.size) { r[it] - if (it and 1 == 0) dx else dy }, extent / 2)
                    if (c != null) for (i in 0 until c.size / 2) { c[2 * i] = (c[2 * i] + dx - half) * unit; c[2 * i + 1] = (c[2 * i + 1] + dy - half) * unit }
                    part.add(c?.let { dedupe(it) } ?: if (k == 0) break else continue)
                }
                if (part.isNotEmpty() && Math.abs(areaD(part[0])) > 1.0) plots.add(Plot(b, part, area, tone0, eW))
            }
        }
        val homes = if (simple) FloatArray(0) else Homes.pick(plots.filter { it.b.base == 0.0 && it.b.height <= 10.0 && it.rings.size == 1 }.map { it.rings[0] }, eW)
        val beside = if (sloped && !simple) HouseRoofs.Plots(plots.map { it.rings[0] }) else null
        plots.sortBy { it.block }
        for (pl in plots) {
            val b = pl.b; val rings = pl.rings
            val base = b.base; var top = b.height
            val hc = (Math.min(top, 150.0) / 150.0 * 255).toInt()
            val tone0 = pl.tone0
            // (the last byte: the colour (high four bits) and a small shade of its own (low four bits), so a street isn't one flat colour)
            val tone = (colourIndex(b.colour, top, pl.area, tone0) shl 4) or (if (tank(b)) NO_WINDOWS else (tone0 and 15).coerceAtMost(NO_WINDOWS - 1))
            val gTop = grad(1.0 + base, top); val gBot = grad(base, top)
            // (a building cut by the tile's edge goes on in the next tile: no rounding or rounded top there, so the two halves meet)
            var cut = false
            for (r in rings) for (i in 0 until r.size / 2) if (Math.abs(r[2 * i]) >= eW || Math.abs(r[2 * i + 1]) >= eW) cut = true
            val roofs = if (beside != null && !cut && base == 0.0 && rings.size == 1) HouseRoofs.roofs(rings[0], top) { x, y -> beside.other(rings[0], x, y) } else null
            // (the walls end lower than the flat roof did, so the ridge stands only a little above it and hides no more of the road)
            if (roofs != null) top = Math.max(top - roofs[0].rise / 2, Math.min(top, 4.0))
            val ents = rings.mapIndexed { k, r -> corners(r, k == 0, !cut && !simple) }
            var minEdge = Double.MAX_VALUE
            // (measured on the walls as mapped, not on the corners' own short cuts)
            for (r in rings) for (i in 0 until r.size / 2) { val j = (i + 1) % (r.size / 2); val d = Math.hypot(r[2 * j] - r[2 * i], r[2 * j + 1] - r[2 * i + 1]); if (d > 0.5) minEdge = Math.min(minEdge, d) }
            // (the roof edge rounded as much as the upright corners, as Mapbox's)
            val bev = if (cut || simple) 0.0 else Math.max(0.0, Math.min(0.7, Math.min(0.12 * (top - base), 0.12 * minEdge)))
            // (the soft shade on the ground round a building: wider round taller ones)
            val shadeW = if (base > 0.0 || simple) 0.0 else Math.min(6.0, Math.max(2.5, 0.35 * top))
            val total = ents.sumOf { it.size / 4 }
            if (total * K > 65000) continue   // (a single enormous outline: left to the map)
            if (v.n + total * K > 65535) close()
            if (roofs != null) {
                if (v.n + 400 > 65535) close()
                blocks.add(pl.block, solid.n, shade.n, pl.x0 - shadeW, pl.y0 - shadeW, pl.x1 + shadeW, pl.y1 + shadeW, top + roofs[0].rise, rings[0])
                for (r in roofs) house(v, solid, r, top, bev, hc, gBot, gTop, tone)
                // (the soft shade on the ground, round the whole outline)
                val e = ents[0]; val n = e.size / 4; val s0 = v.n
                for (i in 0 until n) {
                    v.put(e[4 * i], e[4 * i + 1], base, 0.0, 0.0, 0.0, hc, gBot, tone)
                    v.put(e[4 * i] + e[4 * i + 2] * shadeW, e[4 * i + 1] + e[4 * i + 3] * shadeW, base, 0.0, 0.0, -1.0, hc, 0, tone)
                }
                for (i in 0 until n) { val a = s0 + 2 * i; val c = s0 + 2 * ((i + 1) % n); shade.tri(a, c, c + 1); shade.tri(a, c + 1, a + 1) }
                nb++; continue
            }
            blocks.add(pl.block, solid.n, shade.n, pl.x0 - shadeW, pl.y0 - shadeW, pl.x1 + shadeW, pl.y1 + shadeW, top, rings[0])
            val start = v.n
            // per corner: foot of the wall, top of the wall (below the rounded edge), the roof's edge (set in by the rounding), the shade's outer edge
            for (e in ents) for (i in 0 until e.size / 4) {
                val x = e[4 * i]; val y = e[4 * i + 1]; val nx = e[4 * i + 2]; val ny = e[4 * i + 3]
                v.put(x, y, base, nx, ny, 0.0, hc, gBot, tone)
                v.put(x, y, top - bev, nx, ny, 0.0, hc, gTop, tone)
                v.put(x - nx * bev, y - ny * bev, top, 0.0, 0.0, 1.0, hc, 255, tone)
                if (!simple) v.put(x + nx * shadeW, y + ny * shadeW, base, 0.0, 0.0, -1.0, hc, 0, tone)
            }
            var off = 0
            for (e in ents) {
                val n = e.size / 4
                for (i in 0 until n) {
                    val j = (i + 1) % n
                    val ax = e[4 * i]; val ay = e[4 * i + 1]; val bx = e[4 * j]; val by = e[4 * j + 1]
                    val a0 = start + K * (off + i); val b0 = start + K * (off + j)
                    val onEdge = (ax <= -eW && bx <= -eW) || (ax >= eW && bx >= eW) || (ay <= -eW && by <= -eW) || (ay >= eW && by >= eW)
                    val long = Math.hypot(bx - ax, by - ay) >= 0.05
                    if (!onEdge && long) {
                        // the wall, and the rounded strip from its top onto the roof
                        solid.tri(a0, b0, b0 + 1); solid.tri(a0, b0 + 1, a0 + 1)
                        if (bev > 0.0) { solid.tri(a0 + 1, b0 + 1, b0 + 2); solid.tri(a0 + 1, b0 + 2, a0 + 2) }
                    }
                    // the shade on the ground (also across a sharp corner's gap, where the two corners stand at the same place)
                    if (shadeW > 0.0 && !onEdge) { shade.tri(a0, b0, b0 + 3); shade.tri(a0, b0 + 3, a0 + 3) }
                }
                off += n
            }
            // the roof, on the set-in edge, courtyards left open
            val flat = DoubleArray(total * 2); val holes = ArrayList<Int>()
            var q = 0
            for ((k, e) in ents.withIndex()) {
                if (k > 0) holes.add(q)
                for (i in 0 until e.size / 4) { flat[2 * q] = e[4 * i] - e[4 * i + 2] * bev; flat[2 * q + 1] = e[4 * i + 1] - e[4 * i + 3] * bev; q++ }
            }
            val tri = Earcut.triangulate(flat, holes.toIntArray())
            var t = 0
            while (t + 2 < tri.size) { solid.tri(start + K * tri[t] + 2, start + K * tri[t + 1] + 2, start + K * tri[t + 2] + 2); t += 3 }
            nb++
        }
        close()
        return Mesh(chunks, nb, homes, ground)
    }

    /**
     * A house with a sloped roof: its walls (rounded corners and all) carried up to the roof, a rounded edge where they meet it, as the
     * flat roofs have, then the two slopes, meeting at the ridge. [top]: the eaves' height.
     */
    private fun house(v: ByteBuf, solid: ShortBuf, r: HouseRoofs.Roof, top: Double, bev: Double, hc: Int, gBot: Int, gTop: Int, tone: Int) {
        val e = corners(r.ring, true, true); val n = e.size / 4
        // the corners, and one more where the walls pass under the ridge; for each its distance from the ridge (0: on it)
        val c = ArrayList<DoubleArray>(n + 2)
        fun dist(i: Int): Double { val d = r.off(e[4 * i], e[4 * i + 1]); return if (Math.abs(d) < 0.02) 0.0 else d }
        for (i in 0 until n) {
            val j = (i + 1) % n; val da = dist(i); val db = dist(j)
            c.add(doubleArrayOf(e[4 * i], e[4 * i + 1], e[4 * i + 2], e[4 * i + 3], da))
            if (da * db >= 0) continue
            val t = da / (da - db)
            fun at(k: Int) = e[4 * i + k] + (e[4 * j + k] - e[4 * i + k]) * t
            val l = Math.max(Math.hypot(at(2), at(3)), 1e-6)
            c.add(doubleArrayOf(at(0), at(1), at(2) / l, at(3) / l, 0.0))
        }
        val h = Math.hypot(r.half, r.rise); val lean = r.rise / h; val nz = r.half / h; val m = c.size
        // each corner's foot, wall top and roof edge; on the ridge the roof edge twice, once for each slope
        val foot = IntArray(m); val one = IntArray(m); val other = IntArray(m)
        for ((i, p) in c.withIndex()) {
            val x = p[0] - p[2] * bev; val y = p[1] - p[3] * bev; val z = top + r.up(r.off(x, y))
            foot[i] = v.n
            v.put(p[0], p[1], 0.0, p[2], p[3], 0.0, hc, gBot, tone)
            v.put(p[0], p[1], Math.max(top + r.up(p[4]) - bev, 0.5), p[2], p[3], 0.0, hc, gTop, tone)
            one[i] = v.n; other[i] = v.n
            if (p[4] >= 0) v.put(x, y, z, r.ux * lean, r.uy * lean, nz, hc, 255, tone)
            if (p[4] <= 0) { other[i] = v.n; v.put(x, y, z, -r.ux * lean, -r.uy * lean, nz, hc, 255, tone) }
        }
        val away = BooleanArray(m) { r.hidden(c[it][0], c[it][1]) }
        for (i in 0 until m) {
            val j = (i + 1) % m
            if ((away[i] && away[j]) || Math.hypot(c[j][0] - c[i][0], c[j][1] - c[i][1]) < 0.02) continue
            val a = foot[i]; val b = foot[j]; val edge = if (c[i][4] + c[j][4] >= 0) one else other
            solid.tri(a, b, b + 1); solid.tri(a, b + 1, a + 1); solid.tri(a + 1, b + 1, edge[j]); solid.tri(a + 1, edge[j], edge[i])
        }
        for (side in 0..1) {
            var first = -1; var last = -1
            for (i in 0 until m) if (if (side == 0) c[i][4] >= 0 else c[i][4] <= 0) {
                val k = if (side == 0) one[i] else other[i]
                if (first < 0) first = k else { if (last >= 0) solid.tri(first, last, k); last = k }
            }
        }
    }

    /**
     * A ring's corners for drawing: x, y and the outward normal (nx, ny), four numbers each. With [round], a corner turning more than
     * 25 degrees is cut back along both walls (up to 0.7 m) and replaced by two (or for a sharp one, three) corners whose normals blend from
     * one wall to the other, which the light shows as a rounded corner; a smaller turn keeps its corner, sharp; a slight bend is smoothed.
     */
    private fun corners(r: DoubleArray, outer: Boolean, round: Boolean): DoubleArray {
        val n = r.size / 2
        val sgn = if (outer == (areaD(r) > 0)) 1.0 else -1.0
        val ex = DoubleArray(n); val ey = DoubleArray(n); val len = DoubleArray(n); val nx = DoubleArray(n); val ny = DoubleArray(n)
        for (i in 0 until n) {
            val j = (i + 1) % n
            val dx = r[2 * j] - r[2 * i]; val dy = r[2 * j + 1] - r[2 * i + 1]; val l = Math.max(Math.hypot(dx, dy), 1e-9)
            ex[i] = dx / l; ey[i] = dy / l; len[i] = l; nx[i] = sgn * ey[i]; ny[i] = -sgn * ex[i]
        }
        val o = ArrayList<Double>(n * 12)
        fun add(x: Double, y: Double, a: Double, b: Double) { o.add(x); o.add(y); o.add(a); o.add(b) }
        for (i in 0 until n) {
            val p = (i + n - 1) % n   // the edge coming in
            val px = r[2 * i]; val py = r[2 * i + 1]
            val cos = (ex[p] * ex[i] + ey[p] * ey[i]).coerceIn(-1.0, 1.0)
            val turn = Math.toDegrees(Math.acos(cos))
            // (only slightly rounded, as Mapbox's are: a big rounding turned small houses into blobs)
            val s = Math.min(0.7, 0.12 * Math.min(len[p], len[i]))
            if (round && turn > 25.0 && s >= 0.12) {
                val t1x = px - ex[p] * s; val t1y = py - ey[p] * s; val t2x = px + ex[i] * s; val t2y = py + ey[i] * s
                add(t1x, t1y, nx[p], ny[p])
                if (turn > 100.0) {
                    var mx = nx[p] + nx[i]; var my = ny[p] + ny[i]; val ml = Math.hypot(mx, my)
                    if (ml > 1e-6) { mx /= ml; my /= ml; add(0.25 * t1x + 0.5 * px + 0.25 * t2x, 0.25 * t1y + 0.5 * py + 0.25 * t2y, mx, my) }
                }
                add(t2x, t2y, nx[i], ny[i])
            } else if (turn > 8.0) {
                add(px, py, nx[p], ny[p]); add(px, py, nx[i], ny[i])
            } else {
                var mx = nx[p] + nx[i]; var my = ny[p] + ny[i]; val ml = Math.max(Math.hypot(mx, my), 1e-9); mx /= ml; my /= ml
                add(px, py, mx, my)
            }
        }
        return o.toDoubleArray()
    }

    /**
     * Whether any of a box (as in [Blocks.box], at [o]) can be on the screen, through the matrix [m]: not if all its corners are past the
     * same edge of it. Cheap: it is asked for every block, every frame.
     */
    fun inView(m: FloatArray, box: FloatArray, o: Int): Boolean {
        var left = 0; var right = 0; var below = 0; var above = 0; var behind = 0
        for (k in 0 until 8) {
            val x = box[o + (if (k and 1 == 0) 0 else 2)]; val y = box[o + (if (k and 2 == 0) 1 else 3)]; val z = if (k and 4 == 0) 0f else box[o + 4]
            val w = m[3] * x + m[7] * y + m[11] * z + m[15]; val cx = m[0] * x + m[4] * y + m[8] * z + m[12]; val cy = m[1] * x + m[5] * y + m[9] * z + m[13]
            if (cx < -w) left++; if (cx > w) right++; if (cy < -w) below++; if (cy > w) above++; if (w <= 0f) behind++
        }
        return left < 8 && right < 8 && below < 8 && above < 8 && behind < 8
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
    /** Collects [Blocks]: a new one each time the buildings, sorted by block, come to another. */
    private class BlockBuf {
        private var id = -1; private var n = 0; private var at = IntArray(64); private var box = FloatArray(80)
        private var ones = 0; private var from = IntArray(65); private var first = IntArray(256); private var shape = FloatArray(256 * SeePast.STEP)
        fun add(block: Int, solid: Int, shade: Int, x0: Double, y0: Double, x1: Double, y1: Double, top: Double, ring: DoubleArray) {
            if (ones + 1 > first.size) { first = first.copyOf(ones * 2); shape = shape.copyOf(shape.size * 2) }
            first[ones] = solid; SeePast.shape(ring, top, shape, ones * SeePast.STEP); ones++
            if (block != id) {
                end(solid, shade); id = block; n++
                if (n > from.size) from = from.copyOf(from.size * 2)
                from[n - 1] = ones - 1
                if (n * 4 > at.size) { at = at.copyOf(at.size * 2); box = box.copyOf(box.size * 2) }
                val o = 5 * (n - 1); at[4 * n - 4] = solid; at[4 * n - 2] = shade; box[o] = 1e9f; box[o + 1] = 1e9f; box[o + 2] = -1e9f; box[o + 3] = -1e9f; box[o + 4] = 0f
            }
            val o = 5 * (n - 1)
            box[o] = Math.min(box[o], x0.toFloat()); box[o + 1] = Math.min(box[o + 1], y0.toFloat()); box[o + 2] = Math.max(box[o + 2], x1.toFloat()); box[o + 3] = Math.max(box[o + 3], y1.toFloat()); box[o + 4] = Math.max(box[o + 4], top.toFloat())
        }
        private fun end(solid: Int, shade: Int) { if (n > 0) { at[4 * n - 3] = solid - at[4 * n - 4]; at[4 * n - 1] = shade - at[4 * n - 2] } }
        fun done(solid: Int, shade: Int): Blocks {
            end(solid, shade)
            return Blocks(n, at, box, Ones(from.copyOf(n + 1).also { it[n] = ones }, first.copyOf(ones + 1).also { it[ones] = solid }, shape.copyOf(ones * SeePast.STEP)))
        }
    }

    private class ShortBuf {
        var a = ShortArray(4096); var n = 0
        fun pair(x: Int, y: Int) { if (n + 2 > a.size) a = a.copyOf(a.size * 2); a[n++] = x.toShort(); a[n++] = y.toShort() }
        fun tri(x: Int, y: Int, z: Int) { if (n + 3 > a.size) a = a.copyOf(a.size * 2); a[n++] = x.toShort(); a[n++] = y.toShort(); a[n++] = z.toShort() }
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
