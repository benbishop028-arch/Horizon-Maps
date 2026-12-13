package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * The shapes of the lane markings on the MapLibre test map, worked out from OpenStreetMap's roads (no Android here: [LaneLines] does the
 * fetching, saving and handing to the map). Roads are joined into long lines, their bends rounded off, a change in the number of lanes
 * widened or narrowed gradually, and slip roads narrowed where they peel off a main road or join one.
 */
object LaneShapes {
    /** The most lane lines a road gets (8 lanes). */
    const val MAX_DIVIDERS = 7

    /** A road from OpenStreetMap: [pts] lon, lat pairs, in its direction of travel for a one-way road. */
    class Way(val id: Long, val highway: String, val lanes: Int?, val oneway: Boolean, val pts: DoubleArray, val bridge: Boolean = false,
        val ref: String = "", val name: String = "")

    /** Where a road's lines sit, in metres to the right of its direction: its full width, its two edge lines and the lines between its lanes. */
    class Lines(val width: Double, val edges: DoubleArray, val dividers: DoubleArray) {
        /** Every line across it, left edge first and right edge last. */
        fun all(): DoubleArray = doubleArrayOf(edges[0]) + dividers + doubleArrayOf(edges[1])
    }

    /**
     * A piece to draw: [link] a slip road, [width] metres, [lines] every line across it (left edge first, right edge last), [pts] lon, lat
     * pairs, [bridge] on a bridge (drawn over the roads that cross under it), [alpha] how solid (less where the lanes fade out at an end).
     */
    class Piece(val link: Boolean, val width: Double, val lines: DoubleArray, val pts: DoubleArray, val bridge: Boolean = false, val alpha: Double = 1.0)

    /**
     * The lines for a road: [highway] its kind, [lanes] its lane count (null: not mapped), [oneway] one carriageway of a dual road or a
     * one-way road, [leftHand] traffic drives on the left (the hard shoulder is then on the left of a motorway). Null when it gets none:
     * no lane count (slip roads are taken as one lane) or a single-lane road both ways.
     */
    fun linesFor(highway: String, lanes: Int?, oneway: Boolean, leftHand: Boolean): Lines? {
        val link = highway.endsWith("_link")
        val n = (lanes ?: if (link) 1 else return null).coerceIn(1, MAX_DIVIDERS + 1)
        val lw = if (highway.startsWith("motorway") || highway.startsWith("trunk")) 3.6 else 3.3
        if (oneway) {
            // a hard shoulder on the near side of a motorway (not its slip roads); a narrow margin elsewhere
            val shoulder = if (highway == "motorway") 3.3 else 0.5
            val far = 0.5
            val w = n * lw + shoulder + far
            val a = -w / 2 + (if (leftHand) shoulder else far)
            return Lines(w, doubleArrayOf(a, a + n * lw), DoubleArray(n - 1) { a + (it + 1) * lw })
        }
        if (n < 2) return null
        val w = n * lw + 1.0
        val a = -n * lw / 2
        return Lines(w, doubleArrayOf(a, -a), DoubleArray(n - 1) { a + (it + 1) * lw })
    }

    /**
     * Whether traffic drives on the left round here (roughly: Britain and Ireland, Japan, Australia and New Zealand, southern Africa, the
     * Indian subcontinent, Indonesia, Malaysia and Singapore). Only which side a motorway's hard shoulder is drawn on depends on it.
     */
    fun leftHand(lat: Double, lon: Double): Boolean = when {
        // (Britain and Ireland, not the French coast across the Channel)
        lat in 49.8..61.0 && lon in -11.0..2.0 -> !(lat < 50.6 && lon > -1.0) && !(lat < 51.05 && lon > 1.45)
        // (Japan, not Korea or Russia's coast)
        lat in 30.0..46.0 && lon in 129.3..146.0 -> !(lat > 42.5 && lon < 139.5)
        lat in -48.0..-9.0 && lon in 112.0..179.0 -> true
        lat in -35.0..-15.0 && lon in 16.0..41.0 -> true
        lat in 5.0..36.0 && lon in 67.0..92.0 -> true
        lat in -11.0..7.0 && lon in 95.0..120.0 -> true
        else -> false
    }

    /** The roads OpenStreetMap's servers gave back (with their shapes), turned the way traffic goes on one-way roads; tunnels left out. */
    fun waysFrom(elements: JSONArray): List<Way> {
        val out = ArrayList<Way>()
        for (i in 0 until elements.length()) {
            val e = elements.optJSONObject(i) ?: continue
            val tags = e.optJSONObject("tags") ?: continue
            val geom = e.optJSONArray("geometry") ?: continue
            if (geom.length() < 2) continue
            // (not roads in tunnels, which the map doesn't show)
            if (tags.has("tunnel") && tags.optString("tunnel") != "no") continue
            val hw = tags.optString("highway")
            val lanes = tags.optString("lanes").substringBefore(';').trim().toIntOrNull()
            val ow = tags.optString("oneway")
            val reversed = ow == "-1"
            val oneway = ow == "yes" || ow == "1" || ow == "true" || reversed || tags.optString("junction") == "roundabout" ||
                (ow != "no" && (hw == "motorway" || hw.endsWith("_link")))
            // (a point the server left out, outside the area asked for, breaks the shape: the longest unbroken run is kept)
            val n = geom.length()
            var best = 0; var bestLen = 0; var run = 0
            for (j in 0..n) {
                val p = if (j < n) geom.optJSONObject(j) else null
                val ok = p != null && !p.optDouble("lon").isNaN() && !p.optDouble("lat").isNaN()
                if (ok) run++ else { if (run > bestLen) { bestLen = run; best = j - run }; run = 0 }
            }
            if (bestLen < 2) continue
            val pts = DoubleArray(2 * bestLen)
            for (j in 0 until bestLen) {
                val p = geom.getJSONObject(if (reversed) best + bestLen - 1 - j else best + j)
                pts[2 * j] = p.optDouble("lon"); pts[2 * j + 1] = p.optDouble("lat")
            }
            val bridge = tags.has("bridge") && tags.optString("bridge") != "no"
            out += Way(e.optLong("id"), hw, lanes, oneway, pts, bridge, tags.optString("ref").trim(), tags.optString("name").trim())
        }
        return out
    }

    /** A road's points as one number (a point shared by two roads has the same number in both). */
    private fun key(lon: Double, lat: Double): Long = (Math.round(lat * 1e6) + 90_000_000L) * 400_000_000L + (Math.round(lon * 1e6) + 180_000_000L)

    private class Chain(val link: Boolean, val lines: DoubleArray, val width: Double, var pts: DoubleArray, val bridge: Boolean = false) {
        val start get() = key(pts[0], pts[1])
        val end get() = key(pts[pts.size - 2], pts[pts.size - 1])
    }

    /** The pieces to draw for [ways]: joined, smoothed and tapered (see the class notes). [leftHand]: traffic drives on the left. */
    fun pieces(ways: List<Way>, leftHand: Boolean, fades: Boolean = true): List<Piece> {
        // each road with its lines
        val roads = ArrayList<Chain>()
        val mainNodes = HashSet<Long>()
        val lanes = guessLanes(ways)
        ways.forEachIndexed { wi, w ->
            val l = linesFor(w.highway, lanes[wi], w.oneway, leftHand) ?: return@forEachIndexed
            if (w.pts.size < 4) return@forEachIndexed
            val link = w.highway.endsWith("_link")
            roads += Chain(link, l.all(), l.width, w.pts, w.bridge)
            if (!link) for (i in 0 until w.pts.size / 2) mainNodes += key(w.pts[2 * i], w.pts[2 * i + 1])
        }
        val chains = join(roads)
        // where the lanes just stop (no other lane road there, ends or passing through): faded out over the last stretch, not cut off
        val endCount = HashMap<Long, Int>(); val inner = HashSet<Long>()
        for (c in chains) {
            endCount[c.start] = (endCount[c.start] ?: 0) + 1; endCount[c.end] = (endCount[c.end] ?: 0) + 1
            for (i in 1 until c.pts.size / 2 - 1) inner += key(c.pts[2 * i], c.pts[2 * i + 1])
        }
        fun loose(k: Long) = (endCount[k] ?: 0) <= 1 && k !in inner
        for (c in chains) c.pts = smooth(c.pts)
        // where each chain starts and ends (to find a lane count changing from one to the next)
        val starts = HashMap<Long, MutableList<Chain>>(); val ends = HashMap<Long, MutableList<Chain>>()
        for (c in chains) { starts.getOrPut(c.start) { ArrayList(1) } += c; ends.getOrPut(c.end) { ArrayList(1) } += c }
        val out = ArrayList<Piece>()
        for (c in chains) {
            val total = length(c.pts)
            var from = 0.0; var to = total
            val fade = Math.min(60.0, total * 0.4)
            // (main roads only: a slip road's loose end is rare, and each fade is several more pieces of map data)
            val looseStart = fades && !c.link && loose(c.start) && fade > 5.0
            val looseEnd = fades && !c.link && loose(c.end) && fade > 5.0
            if (looseStart) { out += steps(c, 0.0, fade, 4) { f -> Piece(c.link, c.width, c.lines, DoubleArray(0), c.bridge, f) }; from = fade }
            if (looseEnd && total - fade > from) { out += steps(c, total - fade, total, 4) { f -> Piece(c.link, c.width, c.lines, DoubleArray(0), c.bridge, 1.0 - f) }; to = total - fade }
            if (c.link) {
                // a slip road narrowed where it peels off a main road (its start on the main road) and where it joins one
                val taper = Math.min(60.0, total * 0.4)
                if (c.start in mainNodes && taper > 5.0 && from == 0.0) { steps(c, 0.0, taper, 6) { f -> scaled(c, 0.15 + 0.85 * f) }.let { out += it }; from = taper }
                if (c.end in mainNodes && taper > 5.0 && total - taper > from && to == total) { steps(c, total - taper, total, 6) { f -> scaled(c, 1.0 - 0.85 * f) }.let { out += it }; to = total - taper }
            } else {
                // a main road whose number of lanes changes from the road before it: widened or narrowed over its first 80 m
                val prev = ends[c.start]?.singleOrNull()
                if (prev != null && !prev.link && starts[c.start]?.size == 1 && !(prev.lines contentEquals c.lines) && from == 0.0) {
                    val taper = Math.min(80.0, total * 0.6)
                    if (taper > 5.0) {
                        val (a, b) = pad(prev.lines, c.lines, leftHand)
                        out += steps(c, 0.0, taper, 8) { f -> Piece(false, prev.width + (c.width - prev.width) * f, DoubleArray(a.size) { a[it] + (b[it] - a[it]) * f }, DoubleArray(0), c.bridge) }
                        from = taper
                    }
                }
            }
            if (to - from > 0.5) {
                val pts = if (from == 0.0 && to == total) c.pts else cut(c.pts, from, to)
                if (pts.size >= 4) out += Piece(c.link, c.width, c.lines, pts, c.bridge)
            }
        }
        return out
    }

    /** Roads joined end to start into long lines where nothing else meets them there and they have the same lanes. */
    private fun join(roads: List<Chain>): List<Chain> {
        val starts = HashMap<Long, MutableList<Int>>(); val ends = HashMap<Long, MutableList<Int>>()
        roads.forEachIndexed { i, c -> starts.getOrPut(c.start) { ArrayList(1) } += i; ends.getOrPut(c.end) { ArrayList(1) } += i }
        fun same(a: Chain, b: Chain) = a.link == b.link && a.bridge == b.bridge && a.lines contentEquals b.lines
        fun next(i: Int): Int? {
            val c = roads[i]
            val n = starts[c.end]?.singleOrNull() ?: return null
            return if (n != i && ends[c.end]?.size == 1 && same(c, roads[n])) n else null
        }
        fun prev(i: Int): Int? {
            val c = roads[i]
            val p = ends[c.start]?.singleOrNull() ?: return null
            return if (p != i && starts[c.start]?.size == 1 && same(roads[p], c)) p else null
        }
        val used = BooleanArray(roads.size)
        val out = ArrayList<Chain>()
        for (i in roads.indices) {
            if (used[i]) continue
            // back to the first road of the line (a loop stops where it started)
            var head = i; var guard = 0
            while (guard++ < roads.size) { val p = prev(head) ?: break; if (p == i || used[p]) break; head = p }
            val parts = ArrayList<DoubleArray>()
            var cur: Int? = head
            while (cur != null && !used[cur]) { used[cur] = true; parts += roads[cur].pts; cur = next(cur) }
            var size = parts[0].size; for (k in 1 until parts.size) size += parts[k].size - 2
            val pts = DoubleArray(size)
            var at = 0
            parts.forEachIndexed { k, p -> val s = if (k == 0) 0 else 2; System.arraycopy(p, s, pts, at, p.size - s); at += p.size - s }
            out += Chain(roads[head].link, roads[head].lines, roads[head].width, pts, roads[head].bridge)
        }
        return out
    }

    private const val M_LAT = 110_540.0
    private fun mLon(lat: Double) = 111_320.0 * Math.cos(Math.toRadians(lat))

    /** A line's length in metres. */
    fun length(pts: DoubleArray): Double {
        var d = 0.0
        for (i in 1 until pts.size / 2) d += dist(pts, i - 1, i)
        return d
    }
    private fun dist(p: DoubleArray, i: Int, j: Int): Double {
        val ml = mLon(p[2 * i + 1])
        return Math.hypot((p[2 * j] - p[2 * i]) * ml, (p[2 * j + 1] - p[2 * i + 1]) * M_LAT)
    }

    /**
     * Bends rounded off: each corner (turning more than a couple of degrees) cut into two points a little way along its sides (at most 12 m),
     * three times over, so a bend becomes a smooth curve; the ends stay where they are (where roads meet).
     */
    fun smooth(pts: DoubleArray): DoubleArray {
        var p = pts
        repeat(3) {
            val n = p.size / 2
            if (n < 3) return p
            val out = DoubleArray(2 * (2 * n)); var k = 0
            fun put(x: Double, y: Double) { out[k++] = x; out[k++] = y }
            put(p[0], p[1])
            for (i in 1 until n - 1) {
                val ml = mLon(p[2 * i + 1])
                val ax = (p[2 * i - 2] - p[2 * i]) * ml; val ay = (p[2 * i - 1] - p[2 * i + 1]) * M_LAT
                val bx = (p[2 * i + 2] - p[2 * i]) * ml; val by = (p[2 * i + 3] - p[2 * i + 1]) * M_LAT
                val la = Math.hypot(ax, ay); val lb = Math.hypot(bx, by)
                if (la < 0.01 || lb < 0.01) { put(p[2 * i], p[2 * i + 1]); continue }
                // (the turn: 180 degrees between the two sides is straight on)
                val cos = (ax * bx + ay * by) / (la * lb)
                if (cos < -0.9994) { put(p[2 * i], p[2 * i + 1]); continue }
                val ta = Math.min(0.25 * la, 12.0) / la; val tb = Math.min(0.25 * lb, 12.0) / lb
                put(p[2 * i] + (p[2 * i - 2] - p[2 * i]) * ta, p[2 * i + 1] + (p[2 * i - 1] - p[2 * i + 1]) * ta)
                put(p[2 * i] + (p[2 * i + 2] - p[2 * i]) * tb, p[2 * i + 1] + (p[2 * i + 3] - p[2 * i + 1]) * tb)
            }
            put(p[2 * n - 2], p[2 * n - 1])
            p = out.copyOf(k)
        }
        return p
    }

    /** The part of a line from [d0] to [d1] metres along it. */
    fun cut(pts: DoubleArray, d0: Double, d1: Double): DoubleArray {
        val out = ArrayList<Double>()
        var at = 0.0
        val n = pts.size / 2
        for (i in 1 until n) {
            val len = dist(pts, i - 1, i)
            val s = at; val e = at + len
            if (e >= d0 && s <= d1 && len > 0.0) {
                if (out.isEmpty()) { val f = ((d0 - s) / len).coerceIn(0.0, 1.0); out += lerp(pts, i - 1, i, f).toList() }
                if (e <= d1) out += listOf(pts[2 * i], pts[2 * i + 1])
                else { val f = ((d1 - s) / len).coerceIn(0.0, 1.0); out += lerp(pts, i - 1, i, f).toList(); break }
            }
            at = e
            if (at > d1) break
        }
        if (out.size < 4) return DoubleArray(0)
        return out.toDoubleArray()
    }
    private fun lerp(p: DoubleArray, i: Int, j: Int, f: Double) = doubleArrayOf(p[2 * i] + (p[2 * j] - p[2 * i]) * f, p[2 * i + 1] + (p[2 * j + 1] - p[2 * i + 1]) * f)

    /** [n] short pieces from [d0] to [d1] metres along [c], each with the look [look] gives for how far along the stretch it is (0 to 1). */
    private fun steps(c: Chain, d0: Double, d1: Double, n: Int, look: (Double) -> Piece): List<Piece> {
        val out = ArrayList<Piece>(n)
        for (i in 0 until n) {
            val pts = cut(c.pts, d0 + (d1 - d0) * i / n, d0 + (d1 - d0) * (i + 1) / n)
            if (pts.isEmpty()) continue
            val l = look((i + 0.5) / n)
            out += Piece(c.link, l.width, l.lines, pts, l.bridge, l.alpha)
        }
        return out
    }
    private fun scaled(c: Chain, s: Double) = Piece(c.link, c.width * s, DoubleArray(c.lines.size) { c.lines[it] * s }, DoubleArray(0), c.bridge)

    /**
     * Each road's lane count, with a motorway or main road that has none mapped given the count of one it carries straight on from (a
     * short stretch, often a bridge, is often left without one), so the lanes don't stop and start along it: the same kind of road, or
     * the same road by its number or name (an A-road that changes from trunk to primary; an ordinary main road only this way), going the
     * same way(s). Up to a dozen pieces on.
     */
    private fun guessLanes(ways: List<Way>): Array<Int?> {
        val lanes = Array(ways.size) { ways[it].lanes }
        val at = HashMap<Long, MutableList<Int>>()
        ways.forEachIndexed { i, w ->
            if (w.pts.size < 4 || w.highway.endsWith("_link")) return@forEachIndexed
            at.getOrPut(key(w.pts[0], w.pts[1])) { ArrayList(2) } += i
            at.getOrPut(key(w.pts[w.pts.size - 2], w.pts[w.pts.size - 1])) { ArrayList(2) } += i
        }
        // (a few rounds, so a run of several untagged pieces fills in from both ends)
        repeat(12) {
            var changed = false
            ways.forEachIndexed { i, w ->
                if (lanes[i] != null || w.pts.size < 4 || w.highway.endsWith("_link")) return@forEachIndexed
                val ends = listOf(key(w.pts[0], w.pts[1]), key(w.pts[w.pts.size - 2], w.pts[w.pts.size - 1]))
                for (k in ends) {
                    val n = at[k]?.firstOrNull { o ->
                        val x = ways[o]
                        o != i && lanes[o] != null && x.oneway == w.oneway &&
                            // (the same kind of road only for motorways and trunk roads: an ordinary main road meets many others)
                            ((x.highway == w.highway && w.highway != "primary") || (w.ref.isNotEmpty() && x.ref == w.ref) || (w.name.isNotEmpty() && x.name == w.name))
                    } ?: continue
                    lanes[i] = lanes[n]; changed = true; break
                }
            }
            if (!changed) return lanes
        }
        return lanes
    }

    /**
     * The lines of two roads made the same count, so one can turn into the other: the road with fewer gets its extra lines starting at
     * its near-side edge (where a lane is usually added or dropped: the left where traffic drives on the left).
     */
    fun pad(a: DoubleArray, b: DoubleArray, leftHand: Boolean): Pair<DoubleArray, DoubleArray> {
        fun grow(x: DoubleArray, n: Int): DoubleArray {
            if (x.size >= n) return x
            val extra = n - x.size
            return if (leftHand) doubleArrayOf(x[0]) + DoubleArray(extra) { x[0] } + x.copyOfRange(1, x.size)
            else x.copyOfRange(0, x.size - 1) + DoubleArray(extra) { x[x.size - 1] } + doubleArrayOf(x[x.size - 1])
        }
        val n = Math.max(a.size, b.size)
        return grow(a, n) to grow(b, n)
    }

    /**
     * [pts] (lon, lat pairs) moved [off] metres to the right of their direction (left when negative), each corner moved along the
     * middle of its two sides (and further at a bend, up to twice, so the line keeps its distance), the ends stretched [ext] metres on.
     */
    fun offset(pts: DoubleArray, off: Double, ext: Double = 0.0): DoubleArray {
        val n = pts.size / 2
        if (n < 2) return DoubleArray(0)
        val lat0 = pts[1]; val lon0 = pts[0]
        val kx = 111320.0 * Math.cos(Math.toRadians(lat0)); val ky = 110540.0
        val x = DoubleArray(n) { (pts[2 * it] - lon0) * kx }; val y = DoubleArray(n) { (pts[2 * it + 1] - lat0) * ky }
        // each side's right-hand direction
        val nx = DoubleArray(n - 1); val ny = DoubleArray(n - 1)
        for (i in 0 until n - 1) {
            val dx = x[i + 1] - x[i]; val dy = y[i + 1] - y[i]; val l = Math.hypot(dx, dy)
            if (l > 1e-9) { nx[i] = dy / l; ny[i] = -dx / l } else if (i > 0) { nx[i] = nx[i - 1]; ny[i] = ny[i - 1] }
        }
        val out = DoubleArray(2 * n)
        for (i in 0 until n) {
            var mx: Double; var my: Double
            if (i == 0) { mx = nx[0]; my = ny[0] } else if (i == n - 1) { mx = nx[n - 2]; my = ny[n - 2] }
            else {
                mx = nx[i - 1] + nx[i]; my = ny[i - 1] + ny[i]
                val l = Math.hypot(mx, my)
                if (l < 1e-6) { mx = nx[i]; my = ny[i] } else {
                    mx /= l; my /= l
                    val c = mx * nx[i] + my * ny[i]
                    val k = 1.0 / Math.max(c, 0.5)
                    mx *= k; my *= k
                }
            }
            var px = x[i] + mx * off; var py = y[i] + my * off
            if (ext != 0.0 && (i == 0 || i == n - 1)) {
                // (along the road: the right-hand direction turned back a quarter)
                val s = if (i == 0) -ext else ext
                val tx = -(if (i == 0) ny[0] else ny[n - 2]); val ty = if (i == 0) nx[0] else nx[n - 2]
                px += tx * s; py += ty * s
            }
            out[2 * i] = lon0 + px / kx; out[2 * i + 1] = lat0 + py / ky
        }
        return out
    }

    private fun coords(pts: DoubleArray): JSONArray {
        val c = JSONArray()
        // (to about 10 cm, which keeps the data small)
        for (i in 0 until pts.size / 2) c.put(JSONArray().put(Math.round(pts[2 * i] * 1e6) / 1e6).put(Math.round(pts[2 * i + 1] * 1e6) / 1e6))
        return c
    }

    /**
     * The pieces as map data (a GeoJSON collection), worked out in metres here rather than by the map: each road's surface as an area
     * (k "s"), and its edge lines (k "e") and lines between the lanes (k "d") as lines already moved to their places. (The map's own
     * widths and offsets taken from the data came out too narrow in the distance on a tilted map, where it uses less detailed tiles,
     * and the road stepped in.)
     */
    fun geoJson(pieces: List<Piece>, @Suppress("UNUSED_PARAMETER") lat: Double): String {
        val feats = JSONArray()
        fun add(p: Piece, l: Int, k: String, type: String, geom: Any) {
            val props = JSONObject().put("l", l).put("k", k).put("b", if (p.bridge) 1 else 0).put("a", Math.round(p.alpha * 100) / 100.0)
            feats.put(JSONObject().put("type", "Feature").put("properties", props)
                .put("geometry", JSONObject().put("type", type).put("coordinates", geom)))
        }
        for (p in pieces) {
            if (p.pts.size < 4) continue
            val l = if (p.link) 1 else 0
            // the surface: its left side out, its right side back (stretched a little at each end, so pieces meet without a gap)
            // (not the see-through pieces of a faded end, where the overlap would show as a lighter band)
            val ext = if (p.alpha < 1.0) 0.0 else 0.6
            val left = offset(p.pts, -p.width / 2, ext); val right = offset(p.pts, p.width / 2, ext)
            val ring = coords(left)
            for (i in right.size / 2 - 1 downTo 0) ring.put(JSONArray().put(Math.round(right[2 * i] * 1e6) / 1e6).put(Math.round(right[2 * i + 1] * 1e6) / 1e6))
            ring.put(ring.get(0))
            add(p, l, "s", "Polygon", JSONArray().put(ring))
            // (both edge lines as one feature, and all the lines between the lanes as another)
            val edges = JSONArray(); val divs = JSONArray()
            for (i in p.lines.indices) (if (i == 0 || i == p.lines.size - 1) edges else divs).put(coords(offset(p.pts, p.lines[i])))
            add(p, l, "e", "MultiLineString", edges)
            if (divs.length() > 0) add(p, l, "d", "MultiLineString", divs)
        }
        return JSONObject().put("type", "FeatureCollection").put("features", feats).toString()
    }

    /**
     * The map layers for the lanes (to go just under the buildings, over the map's own roads): the road's surface, the edge lines and
     * the lines between the lanes, slip roads first so a main road is drawn over where one leaves it. They fade in from zoom 15.3 to
     * 15.8, as Mapbox's do; further out the roads look as before.
     */
    fun layers(source: String, dark: Boolean, bridge: Boolean = false): List<JSONObject> {
        fun a(vararg v: Any): JSONArray = JSONArray().apply { v.forEach { put(it) } }
        // painted lines: a little wider than real ones (about 15 cm), so they show on a phone screen (by the zoom alone, the same
        // everywhere on the screen)
        fun paint(w15: Double) = a("interpolate", a("exponential", 2), a("zoom"), 15, w15, 17, w15 * 1.6, 19, w15 * 4.0, 22, w15 * 32.0)
        val fade = a("interpolate", a("linear"), a("zoom"), 15.3, 0, 15.8, 1)
        // (each piece's own solidity in its colour: less where the lanes fade out at an end)
        val surface = if (dark) a("rgba", 0x6B, 0x71, 0x84, a("get", "a")) else a("rgba", 0xB4, 0xB9, 0xC6, a("get", "a"))
        val line = if (dark) a("rgba", 232, 236, 244, a("*", 0.85, a("get", "a"))) else a("rgba", 255, 255, 255, a("get", "a"))
        val b = if (bridge) 1 else 0
        val sfx = if (bridge) "-bridge" else ""
        val out = ArrayList<JSONObject>()
        fun layer(id: String, type: String, paint: JSONObject, layout: JSONObject, filter: JSONArray) =
            JSONObject().put("id", id).put("type", type).put("source", source).put("minzoom", 15.3)
                .put("layout", layout).put("paint", paint).put("filter", filter)
        for (g in intArrayOf(1, 0)) {
            fun of(k: String) = a("all", a("==", a("get", "l"), g), a("==", a("get", "k"), k), a("==", a("get", "b"), b))
            out += layer("lanes-$g-road$sfx", "fill", JSONObject().put("fill-color", surface).put("fill-opacity", fade).put("fill-antialias", false), JSONObject(), of("s"))
            out += layer("lanes-$g-edge$sfx", "line", JSONObject().put("line-color", line).put("line-width", paint(0.75)).put("line-opacity", fade),
                JSONObject().put("line-join", "round"), of("e"))
            // (dashes about 3 m long with 6 m gaps; the pattern is in line widths)
            out += layer("lanes-$g-div$sfx", "line",
                JSONObject().put("line-color", line).put("line-width", paint(0.6)).put("line-dasharray", a(9, 18)).put("line-opacity", fade),
                JSONObject().put("line-join", "round"), of("d"))
        }
        return out
    }

    /** Roads saved on the device, one per line: id, kind, lanes (-1: none), one-way (1/0), lon,lat pairs, on a bridge (1/0), number, name. */
    fun save(ways: List<Way>): String {
        val sb = StringBuilder()
        for (w in ways) {
            sb.append(w.id).append('|').append(w.highway).append('|').append(w.lanes ?: -1).append('|').append(if (w.oneway) 1 else 0).append('|')
            for (i in 0 until w.pts.size / 2) {
                if (i > 0) sb.append(';')
                sb.append(String.format(java.util.Locale.US, "%.6f,%.6f", w.pts[2 * i], w.pts[2 * i + 1]))
            }
            // (the road's number and name, without the characters this format uses)
            fun clean(t: String) = t.replace('|', ' ').replace('\n', ' ').replace('\r', ' ')
            sb.append('|').append(if (w.bridge) 1 else 0).append('|').append(clean(w.ref)).append('|').append(clean(w.name)).append('\n')
        }
        return sb.toString()
    }

    /** The roads [save] wrote (a broken line is skipped). */
    fun load(text: String): List<Way> {
        val out = ArrayList<Way>()
        for (line in text.lineSequence()) {
            val f = line.split('|')
            if (f.size < 5 || f.size > 8) continue
            val ps = f[4].split(';')
            val pts = DoubleArray(2 * ps.size)
            var ok = ps.size >= 2
            ps.forEachIndexed { i, s -> val c = s.split(','); val x = c.getOrNull(0)?.toDoubleOrNull(); val y = c.getOrNull(1)?.toDoubleOrNull(); if (x == null || y == null) ok = false else { pts[2 * i] = x; pts[2 * i + 1] = y } }
            val id = f[0].toLongOrNull()
            if (!ok || id == null) continue
            out += Way(id, f[1], f[2].toIntOrNull()?.takeIf { it > 0 }, f[3] == "1", pts, f.getOrNull(5) == "1", f.getOrNull(6) ?: "", f.getOrNull(7) ?: "")
        }
        return out
    }
}
