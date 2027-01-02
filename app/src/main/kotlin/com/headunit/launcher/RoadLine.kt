package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Where the route line is drawn: on the streets as the map draws them. The route comes from TomTom's own map and the streets from
 * OpenStreetMap, so the same street can be a few metres apart in the two, and the blue line ran beside it.
 *
 * Only for drawing. The route itself (turns, voice, arrival time, rerouting, traffic) stays exactly as TomTom gave it; this holds how far
 * east and north each place along it is moved on the screen, in pieces of [PIECE] metres. A stretch is moved only where the drawn road is
 * clearly the same one (close by, running the same way, one you may drive along, for a good distance); where there is any doubt it isn't.
 *
 * In some places (parts of Malaysia) the whole of TomTom's map lies 20 m or so from OpenStreetMap's, and the line went through the houses
 * beside the street: see [shift]. The idea, the code and the tests it came with are CroniX-Business's (#783); [shift] was added for that.
 */
internal class RoadLine(private val pieces: Map<Int, Piece>) {
    /** One piece of the route: [east], [north] in metres every [STEP] metres from [from]; [extra]: where the drawn line needs a point of its own. */
    class Piece(val from: Double, val east: FloatArray, val north: FloatArray, val extra: DoubleArray)

    val size get() = pieces.size
    fun has(k: Int) = k in pieces
    /** With one more piece; the ones furthest from [here], the one you are in, go once there are more than [KEEP]. */
    fun with(k: Int, p: Piece, here: Int): RoadLine {
        val m = HashMap(pieces); m[k] = p
        while (m.size > KEEP) m.remove(m.keys.filter { it != k }.maxByOrNull { abs(it - here) })
        return RoadLine(m)
    }

    /** How far the line is moved [d] metres along the route: east into out[0], north into out[1]. Called for every frame, so it makes nothing new. */
    fun offset(d: Double, out: DoubleArray) {
        out[0] = 0.0; out[1] = 0.0
        if (d < 0.0) return
        val k = (d / PIECE).toInt(); val inPiece = d - k * PIECE
        // (where two pieces meet, one runs over into the other, or into no move at all where the next one isn't there)
        if (inPiece < EASE && k > 0) { val w = smooth((inPiece + EASE) / (2 * EASE)); add(k, d, w, out); add(k - 1, d, 1 - w, out) }
        else if (inPiece > PIECE - EASE) { val w = smooth((inPiece - PIECE + EASE) / (2 * EASE)); add(k, d, 1 - w, out); add(k + 1, d, w, out) }
        else add(k, d, 1.0, out)
    }

    private fun add(k: Int, d: Double, w: Double, out: DoubleArray) {
        val p = pieces[k] ?: return
        val at = ((d - p.from) / STEP).coerceIn(0.0, p.east.size - 1.0)
        val i = at.toInt().coerceAtMost(p.east.size - 2); val t = at - i
        out[0] += w * (p.east[i] + (p.east[i + 1] - p.east[i]) * t)
        out[1] += w * (p.north[i] + (p.north[i + 1] - p.north[i]) * t)
    }

    /** [p], a place [d] metres along the route, where it is drawn. */
    fun move(p: LL, d: Double): LL {
        val o = DoubleArray(2); offset(d, o)
        return if (o[0] == 0.0 && o[1] == 0.0) p else shifted(p, o[0], o[1])
    }

    /**
     * The route's points [i0]..[i1] as they are drawn, with the points in between that the drawn street needs; and for each the route point
     * it stands for (for the traffic colours). [cum]: metres along the route of every point.
     */
    fun line(pts: List<LL>, cum: DoubleArray, i0: Int, i1: Int): Pair<List<LL>, IntArray> {
        val out = ArrayList<LL>(i1 - i0 + 64); val idx = ArrayList<Int>(i1 - i0 + 64)
        for (i in i0..i1) {
            out += move(pts[i], cum[i]); idx += i
            if (i < i1) between(cum[i], cum[i + 1]) { d -> out += move(along(pts, cum, i, d), d); idx += i }
        }
        return out to idx.toIntArray()
    }

    /** The places between [a] and [b] metres along the route where the drawn line needs a point of its own, in order. */
    inline fun between(a: Double, b: Double, each: (Double) -> Unit) {
        for (k in (a / PIECE).toInt()..(b / PIECE).toInt()) for (d in extraOf(k)) if (d > a + 0.5 && d < b - 0.5) each(d)
    }
    @PublishedApi internal fun extraOf(k: Int): DoubleArray = pieces[k]?.extra ?: NONE

    companion object {
        const val PIECE = 2000.0
        const val STEP = 5.0
        /** Metres either side of where two pieces meet over which one becomes the other. */
        const val EASE = 40.0
        private const val KEEP = 14
        /** How much of the route before and after a piece is looked at with it, so both pieces come to the same answer where they meet. */
        private const val ROUND = 300.0
        /** Furthest a road can be from the route's line and still be taken for the same one: a road, and a service road or car park lane. */
        private const val FAR = 8.0
        private const val FAR_SERVICE = 4.0
        /** The same where the route's line lies on the side coming towards you (TomTom has one road where the map has one for each way). */
        private const val FAR_SPLIT = 15.0
        /** Metres of a corner's move along the road that are given back with every place after (or before) it. */
        private const val GIVE_BACK = 2.5
        private val NONE = DoubleArray(0)
        val EMPTY = RoadLine(emptyMap())

        private fun smooth(f: Double): Double { val t = f.coerceIn(0.0, 1.0); return t * t * (3 - 2 * t) }
        fun shifted(p: LL, east: Double, north: Double) = LL(p.lat + north / 111320.0, p.lon + east / (111320.0 * cos(Math.toRadians(p.lat))))
        private fun along(pts: List<LL>, cum: DoubleArray, i: Int, d: Double): LL {
            val a = pts[i]; val b = pts[i + 1]; val len = cum[i + 1] - cum[i]; val t = if (len > 0) (d - cum[i]) / len else 0.0
            return LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
        }

        /** The stretch of route (metres along it) that piece [k] needs roads round. */
        fun reach(k: Int, len: Double) = maxOf(0.0, k * PIECE - ROUND)..minOf(len, (k + 1) * PIECE + ROUND)

        /** A road beside a place on the route: [lat] metres to its right (measured across the road, whose right is [nx], [ny]). */
        private class Beside(val lat: Double, val nx: Double, val ny: Double, val cost: Double, val service: Boolean, val road: TileRoads.Line, val split: Boolean = false)

        /** Piece [k] of the route [pts] ([cum]: metres along it), from the [roads] round it. Pure arithmetic: background threads only. */
        fun match(pts: List<LL>, cum: DoubleArray, k: Int, roads: List<TileRoads.Line>): Piece {
            val len = cum.last(); val span = reach(k, len)
            val n = maxOf(2, ((span.endInclusive - span.start) / STEP).toInt() + 1)
            // the route every 5 m, in metres round its first point
            var s = 0; while (s < cum.size - 2 && cum[s + 1] <= span.start) s++
            val o = along(pts, cum, s, span.start); val kx = 111320.0 * cos(Math.toRadians(o.lat)); val ky = 111320.0
            val x = DoubleArray(n); val y = DoubleArray(n)
            for (i in 0 until n) {
                val d = span.start + i * STEP
                while (s < cum.size - 2 && cum[s + 1] <= d) s++
                val p = along(pts, cum, s, minOf(d, len)); x[i] = (p.lon - o.lon) * kx; y[i] = (p.lat - o.lat) * ky
            }
            // (the two maps some way apart all along here: everything is looked for from where the line really belongs)
            val sh = shift(x, y, roads, o, kx, ky)
            if (sh != null) for (i in 0 until n) { x[i] += sh[0]; y[i] += sh[1] }
            val beside = beside(x, y, roads, o, kx, ky)
            val pick = follow(beside)
            keepSure(pick, beside)
            val e = DoubleArray(n); val nn = DoubleArray(n)
            offsets(pick, x, y, e, nn)
            val side = sides(x, y)
            calm(side, e, nn)
            if (sh != null) for (i in 0 until n) { e[i] += sh[0]; nn[i] += sh[1] }
            val from = span.start; val a = maxOf(0, ((k * PIECE - EASE - 10 - from) / STEP).toInt())
            val b = minOf(n - 1, Math.ceil(((k + 1) * PIECE + EASE + 10 - from) / STEP).toInt()).coerceAtLeast(a + 1)
            val east = FloatArray(b - a + 1) { e[a + it].toFloat() }; val north = FloatArray(b - a + 1) { nn[a + it].toFloat() }
            return Piece(from + a * STEP, east, north, extra(cum, k, from, e, nn, side, len))
        }

        /** How far the two maps can be apart as a whole (metres), and how finely that is looked through. */
        private const val SHIFT_MOST = 36.0
        private const val SHIFT_STEP = 3.0

        /**
         * How far (east, north, in metres) the whole stretch has to move to lie on the drawn roads, where as it is it mostly lies beside them;
         * null when it's on them already, or when it isn't clear: one single move must put nearly all of it on roads going its way, turns and
         * bends included, and no other move onto other roads may do about as well (along one straight street in a grid there is no telling).
         */
        internal fun shift(x: DoubleArray, y: DoubleArray, roads: List<TileRoads.Line>, o: LL, kx: Double, ky: Double): DoubleArray? {
            val n = x.size; if (n < 60) return null
            val cell = 20.0; val near = 3.5
            val minX = x.min() - 60; val maxX = x.max() + 60; val minY = y.min() - 60; val maxY = y.max() + 60
            // (each piece of road: where it starts, its direction, its length, and which ways it may be driven)
            val segs = ArrayList<DoubleArray>(); val grid = HashMap<Long, ArrayList<DoubleArray>>()
            fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)
            fun c(v: Double) = Math.floor(v / cell).toInt()
            for (r in roads) {
                if (r.cls == "rail" || r.cls == "service") continue
                val g = r.pts
                for (j in 0 until g.size / 2 - 1) {
                    val ax = (g[2 * j] - o.lon) * kx; val ay = (g[2 * j + 1] - o.lat) * ky; val bx = (g[2 * j + 2] - o.lon) * kx; val by = (g[2 * j + 3] - o.lat) * ky
                    if (maxOf(ax, bx) < minX || minOf(ax, bx) > maxX || maxOf(ay, by) < minY || minOf(ay, by) > maxY) continue
                    val l = hypot(bx - ax, by - ay); if (l < 0.05) continue
                    val s = doubleArrayOf(ax, ay, (bx - ax) / l, (by - ay) / l, l, r.oneway.toDouble()); segs += s
                    // (only the squares it goes through, and those right beside: a long straight road would otherwise fill a whole block of them)
                    val steps = Math.ceil(l / (cell / 2)).toInt(); val done = HashSet<Long>()
                    for (q in 0..steps) { val px = ax + (bx - ax) * q / steps; val py = ay + (by - ay) * q / steps
                        for (cx in c(px - FAR - 1)..c(px + FAR + 1)) for (cy in c(py - FAR - 1)..c(py + FAR + 1)) { val k = key(cx, cy); if (done.add(k)) grid.getOrPut(k) { ArrayList(4) } += s } }
                }
            }
            if (segs.isEmpty()) return null
            // the stretch every 10 m, with the way it runs there
            val at = (2 until n - 2 step 2).filter { hypot(x[it + 2] - x[it - 2], y[it + 2] - y[it - 2]) > 5.0 }.toIntArray()
            if (at.size < 25) return null
            val ux = DoubleArray(at.size); val uy = DoubleArray(at.size)
            for ((m, i) in at.withIndex()) { val hx = x[i + 2] - x[i - 2]; val hy = y[i + 2] - y[i - 2]; val l = hypot(hx, hy); ux[m] = hx / l; uy[m] = hy / l }
            fun share(dx: Double, dy: Double, within: Double): Double {
                var hit = 0
                for (m in at.indices) {
                    val px = x[at[m]] + dx; val py = y[at[m]] + dy; val list = grid[key(c(px), c(py))] ?: continue
                    for (s in list) {
                        val dot = s[2] * ux[m] + s[3] * uy[m]
                        if (abs(dot) < 0.906 || s[5] * dot < 0) continue
                        val qx = px - s[0]; val qy = py - s[1]; val t = qx * s[2] + qy * s[3]
                        if (t < -within || t > s[4] + within || abs(qx * s[3] - qy * s[2]) > within) continue
                        hit++; break
                    }
                }
                return hit / at.size.toDouble()
            }
            if (share(0.0, 0.0, near) > 0.7) return null
            val k = (SHIFT_MOST / SHIFT_STEP).toInt(); var bx = 0.0; var by = 0.0; var best = -1.0; var bestShare = 0.0
            val all = ArrayList<DoubleArray>()
            for (i in -k..k) for (j in -k..k) {
                val dx = i * SHIFT_STEP; val dy = j * SHIFT_STEP; val far = hypot(dx, dy); if (far > SHIFT_MOST) continue
                val s = share(dx, dy, near); all += doubleArrayOf(dx, dy, s)
                // (of two about as good, the smaller move)
                if (s - far * 0.001 > best) { best = s - far * 0.001; bestShare = s; bx = dx; by = dy }
            }
            if (bestShare < 0.85) return null
            for (a in all) {
                if (a[2] < bestShare - 0.15) continue
                var off = 0.0; for (m in at.indices) off += abs((a[0] - bx) * uy[m] - (a[1] - by) * ux[m])
                if (off / at.size > 6.0) return null
            }
            return doubleArrayOf(bx, by)
        }

        /** For every place, the roads beside it that run the same way and may be driven along. */
        private fun beside(x: DoubleArray, y: DoubleArray, roads: List<TileRoads.Line>, o: LL, kx: Double, ky: Double): Array<List<Beside>> {
            val n = x.size; val cell = 40.0
            // (the places by 40 m square, so each piece of road only meets the few near it)
            val grid = HashMap<Long, IntArray>(); val count = HashMap<Long, Int>()
            fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)
            fun c(v: Double) = Math.floor(v / cell).toInt()
            for (i in 0 until n) {
                val id = key(c(x[i]), c(y[i])); val m = count[id] ?: 0; var arr = grid[id] ?: IntArray(8)
                if (m == arr.size) arr = arr.copyOf(m * 2)
                arr[m] = i; grid[id] = arr; count[id] = m + 1
            }
            val found = arrayOfNulls<ArrayList<Beside>>(n)
            // (the nearest road that is one-way against you, for every place, and how far off it is)
            val against = arrayOfNulls<TileRoads.Line>(n); val againstBy = DoubleArray(n) { FAR }
            val minX = x.min() - 20; val maxX = x.max() + 20; val minY = y.min() - 20; val maxY = y.max() + 20
            for (r in roads) {
                if (r.cls == "rail") continue
                val service = r.cls == "service"; val far = if (service) FAR_SERVICE else FAR; val g = r.pts; val m = g.size / 2
                for (j in 0 until m - 1) {
                    val ax = (g[2 * j] - o.lon) * kx; val ay = (g[2 * j + 1] - o.lat) * ky; val bx = (g[2 * j + 2] - o.lon) * kx; val by = (g[2 * j + 3] - o.lat) * ky
                    if (maxOf(ax, bx) < minX || minOf(ax, bx) > maxX || maxOf(ay, by) < minY || minOf(ay, by) > maxY) continue
                    val l = hypot(bx - ax, by - ay); if (l < 0.05) continue
                    val ux = (bx - ax) / l; val uy = (by - ay) / l
                    // (a road's own ends reach a little further: the route may turn off just past them)
                    val lo = if (j == 0) -6.0 else -0.3; val hi = l + (if (j == m - 2) 6.0 else 0.3)
                    for (cx in c(minOf(ax, bx) - 16)..c(maxOf(ax, bx) + 16)) for (cy in c(minOf(ay, by) - 16)..c(maxOf(ay, by) + 16)) {
                        val id = key(cx, cy); val arr = grid[id] ?: continue
                        for (q in 0 until (count[id] ?: 0)) {
                            val i = arr[q]; val px = x[i] - ax; val py = y[i] - ay; val t = px * ux + py * uy
                            if (t < lo || t > hi) continue
                            // (the way the route runs here: from 10 m before to 10 m after)
                            val i0 = maxOf(0, i - 2); val i1 = minOf(n - 1, i + 2); val hx = x[i1] - x[i0]; val hy = y[i1] - y[i0]; val hl = hypot(hx, hy)
                            if (hl < 1.0) continue
                            val dot = (hx * ux + hy * uy) / hl
                            if (abs(dot) < 0.906) continue
                            val sg = if (dot < 0) -1.0 else 1.0; val nx = uy * sg; val ny = -ux * sg
                            val lat = -(px * nx + py * ny)
                            if ((r.oneway == 1 && dot < 0) || (r.oneway == -1 && dot > 0)) { if (abs(lat) < againstBy[i]) { againstBy[i] = abs(lat); against[i] = r }; continue }
                            if (abs(lat) > (if (r.oneway != 0 && !service) FAR_SPLIT else far + 4.0)) continue
                            val bend = Math.toDegrees(Math.acos(abs(dot).coerceAtMost(1.0))) / 25.0
                            val b = Beside(lat, nx, ny, (lat / 5.0) * (lat / 5.0) + bend * bend * 0.5 + (if (service) 0.8 else 0.0), service, r)
                            val list = found[i] ?: ArrayList<Beside>(4).also { found[i] = it }
                            val same = list.indexOfFirst { abs(it.lat - lat) < 0.7 }
                            if (same < 0) list += b else if (b.cost < list[same].cost) list[same] = b
                        }
                    }
                }
            }
            // On the side coming towards you, with your own side further off: the map has two roads here where the route has one. Yours is
            // the other one, so it may be further away. (Looked for 20 m either way: at a junction the two often bend apart.)
            fun other(i: Int, b: Beside): Boolean {
                if (b.road.oneway == 0 || b.service) return false
                for (q in maxOf(0, i - 4)..minOf(n - 1, i + 4)) { val a = against[q] ?: continue; if (a.cls == b.road.cls && a.ramp == b.road.ramp && againstBy[q] < abs(b.lat)) return true }
                return false
            }
            return Array(n) { i ->
                found[i]?.mapNotNull { b -> if (other(i, b)) Beside(b.lat, b.nx, b.ny, minOf(b.cost, 1.0), false, b.road, true) else b.takeIf { abs(it.lat) <= (if (it.service) FAR_SERVICE else FAR) + 4.0 } } ?: emptyList()
            }
        }

        /** The one road followed along the whole stretch: near the route, and not hopping from one road to another. Null where none is. */
        private fun follow(beside: Array<List<Beside>>): Array<Beside?> {
            val n = beside.size; val none = 2.2; val off = 1.5
            var cost = DoubleArray(beside[0].size + 1) { if (it < beside[0].size) beside[0][it].cost else none }
            val back = arrayOfNulls<IntArray>(n)
            for (i in 1 until n) {
                val was = beside[i - 1]; val now = beside[i]; val next = DoubleArray(now.size + 1); val from = IntArray(now.size + 1)
                for (j in 0..now.size) {
                    var best = Double.MAX_VALUE; var at = 0
                    for (q in 0..was.size) {
                        val step = if (j == now.size && q == was.size) 0.0 else if (j == now.size || q == was.size) off else minOf(6.0, abs(now[j].lat - was[q].lat))
                        if (cost[q] + step < best) { best = cost[q] + step; at = q }
                    }
                    next[j] = best + (if (j == now.size) none else now[j].cost); from[j] = at
                }
                back[i] = from; cost = next
            }
            val out = arrayOfNulls<Beside>(n); var j = cost.indices.minByOrNull { cost[it] } ?: 0
            for (i in n - 1 downTo 0) { out[i] = beside[i].getOrNull(j); if (i > 0) j = back[i]!![j] }
            return out
        }

        /** Lets go of every place that isn't sure: too far off, another road about as near, or a match too short to mean anything. */
        private fun keepSure(pick: Array<Beside?>, beside: Array<List<Beside>>) {
            for (i in pick.indices) {
                val p = pick[i] ?: continue
                val far = abs(p.lat) > (if (p.split) FAR_SPLIT else if (p.service) FAR_SERVICE else FAR)
                if (far || beside[i].any { it !== p && abs(it.lat) < abs(p.lat) + 2.5 && abs(it.lat - p.lat) > 2.0 }) pick[i] = null
            }
            // (a corner has no match for a few places: the stretch goes on past it)
            var i = 0
            while (i < pick.size) {
                if (pick[i] == null) { i++; continue }
                var end = i; var j = i; var sure = 0
                while (j < pick.size && j - end <= 5) { if (pick[j] != null) { end = j; sure++ }; j++ }
                if (sure * STEP < 50.0) for (q in i..end) pick[q] = null
                i = end + 1
            }
        }

        /** How far each place moves: onto its road, and at a corner onto both of its roads at once; eased to nothing where there is no match. */
        private fun offsets(pick: Array<Beside?>, x: DoubleArray, y: DoubleArray, east: DoubleArray, north: DoubleArray) {
            val n = pick.size; val known = BooleanArray(n); val corner = BooleanArray(n)
            for (i in 0 until n) {
                var xx = 0.0; var xy = 0.0; var yy = 0.0; var bx = 0.0; var by = 0.0; var all = 0.0; var most = FAR + 1
                for (j in maxOf(0, i - 2)..minOf(n - 1, i + 2)) {
                    val p = pick[j] ?: continue; val w = 1.0 - abs(j - i) / 3.0
                    if (p.split) most = FAR_SPLIT + 1
                    xx += w * p.nx * p.nx; xy += w * p.nx * p.ny; yy += w * p.ny * p.ny; bx += w * p.lat * p.nx; by += w * p.lat * p.ny; all += w
                }
                if (all <= 0.0) continue
                // (two roads well across each other)
                corner[i] = xx * yy - xy * xy > 0.1 * all * all
                val keep = all * 0.02; xx += keep; yy += keep; val det = xx * yy - xy * xy
                var e = (bx * yy - by * xy) / det; var m = (by * xx - bx * xy) / det; val l = hypot(e, m)
                if (l > most) { e *= most / l; m *= most / l }
                east[i] = e; north[i] = m; known[i] = true
            }
            var i = 0
            while (i < n) {
                if (known[i]) { i++; continue }
                var j = i; while (j < n && !known[j]) j++
                val a = i - 1; val b = j
                for (q in i until j) {
                    val da = if (a >= 0) (q - a) * STEP else 1e9; val db = if (b < n) (b - q) * STEP else 1e9
                    val fa = smooth(1.0 - da / 60.0); val fb = smooth(1.0 - db / 60.0)
                    // (a short gap between two matches: straight across it; a long one: back to the route's own line in between)
                    if (da + db <= 70.0) { val t = da / (da + db); east[q] = east[a] * (1 - t) + east[b] * t; north[q] = north[a] * (1 - t) + north[b] * t }
                    else {
                        east[q] = (if (fa > 0) east[a] * fa else 0.0) + (if (fb > 0) east[b] * fb else 0.0)
                        north[q] = (if (fa > 0) north[a] * fa else 0.0) + (if (fb > 0) north[b] * fb else 0.0)
                        val l = hypot(east[q], north[q]); if (l > FAR_SPLIT + 1) { east[q] *= (FAR_SPLIT + 1) / l; north[q] *= (FAR_SPLIT + 1) / l }
                    }
                }
                i = j
            }
            // A corner moves along its roads too, not only across them. The places next to it are moved along with it, a little less each time:
            // left where they were, the first ones after a corner could come out behind it, and your car would go back there.
            fun give(c: Int, dir: Int) {
                var left = Double.NaN; var j = c + dir
                while (j - 1 >= 0 && j + 1 < n && !corner[j]) {
                    val hx = x[j + 1] - x[j - 1]; val hy = y[j + 1] - y[j - 1]; val l = hypot(hx, hy); if (l < 1.0) return
                    val ux = hx / l; val uy = hy / l
                    if (left.isNaN()) left = east[c] * ux + north[c] * uy
                    left = if (left > 0) maxOf(0.0, left - GIVE_BACK) else minOf(0.0, left + GIVE_BACK)
                    if (left == 0.0) return
                    val more = left - (east[j] * ux + north[j] * uy)
                    if (more * left > 0) { east[j] += more * ux; north[j] += more * uy }
                    j += dir
                }
            }
            for (c in 0 until n) if (corner[c]) { give(c, 1); give(c, -1) }
        }

        /** For every place, which way is to the right of the route there (x, y one after the other); 0, 0 at a corner. */
        private fun sides(x: DoubleArray, y: DoubleArray): DoubleArray {
            val n = x.size; val s = DoubleArray(2 * n)
            for (i in 0 until n) {
                val a = maxOf(0, i - 1); val b = minOf(n - 1, i + 1)
                val ux = x[i] - x[a]; val uy = y[i] - y[a]; val vx = x[b] - x[i]; val vy = y[b] - y[i]
                val hx = ux + vx; val hy = uy + vy; val l = hypot(hx, hy)
                val corner = Math.toDegrees(abs(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy))) > 25.0
                if (l > 0.5 && !corner) { s[2 * i] = hy / l; s[2 * i + 1] = -hx / l }
            }
            return s
        }

        /** A sudden step sideways (two carriageways drawn as one from there on, say) becomes a gentle one, over about 40 m. Not at corners. */
        private fun calm(side: DoubleArray, east: DoubleArray, north: DoubleArray) {
            val n = east.size; val rough = BooleanArray(n)
            for (i in 1 until n - 1) {
                val step = abs((east[i + 1] - east[i - 1]) * side[2 * i] + (north[i + 1] - north[i - 1]) * side[2 * i + 1])
                if (step > 1.0) for (q in maxOf(0, i - 4)..minOf(n - 1, i + 4)) rough[q] = true
            }
            val e0 = east.copyOf(); val n0 = north.copyOf()
            for (i in 0 until n) if (rough[i] && (maxOf(0, i - 4)..minOf(n - 1, i + 4)).all { side[2 * it] != 0.0 || side[2 * it + 1] != 0.0 }) {
                var e = 0.0; var m = 0.0; var all = 0.0
                for (j in maxOf(0, i - 4)..minOf(n - 1, i + 4)) { val w = 5.0 - abs(j - i); e += w * e0[j]; m += w * n0[j]; all += w }
                east[i] = e / all; north[i] = m / all
            }
        }

        /**
         * Where the line needs points besides the route's own: wherever a straight piece between two of them would be over 15 cm to one side.
         * (Only sideways: along the line it makes no difference, and points close by a corner leave no room to round it.)
         */
        private fun extra(cum: DoubleArray, k: Int, from: Double, e: DoubleArray, n: DoubleArray, side: DoubleArray, len: Double): DoubleArray {
            val a = k * PIECE; val b = minOf(len, a + PIECE); val out = ArrayList<Double>()
            fun e(d: Double, v: DoubleArray): Double { val at = ((d - from) / STEP).coerceIn(0.0, v.size - 1.0); val i = at.toInt().coerceAtMost(v.size - 2); return v[i] + (v[i + 1] - v[i]) * (at - i) }
            fun split(p: Double, q: Double) {
                if (q - p < STEP) return
                val pe = e(p, e); val pn = e(p, n); val qe = e(q, e); val qn = e(q, n)
                var worst = 0.15; var at = -1.0; var d = Math.ceil((p - from) / STEP) * STEP + from
                while (d < q) { val t = (d - p) / (q - p); val i = Math.round((d - from) / STEP).toInt().coerceIn(0, e.size - 1); val w = abs((e(d, e) - pe - (qe - pe) * t) * side[2 * i] + (e(d, n) - pn - (qn - pn) * t) * side[2 * i + 1]); if (w > worst) { worst = w; at = d }; d += STEP }
                if (at > p && at < q) { split(p, at); out += at; split(at, q) }
            }
            var last = a
            for (c in cum) if (c > a && c < b) { split(last, c); last = c }
            split(last, b)
            // (and where the pieces meet)
            for (j in 0..2) { val d = j * EASE / 2; if (k > 0) out += a + d; if (b < len && b - d > a + EASE) out += b - d }
            return out.toDoubleArray().also { it.sort() }.distinct().toDoubleArray()
        }
    }
}
