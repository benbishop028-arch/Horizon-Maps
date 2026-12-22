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

    /**
     * A road from OpenStreetMap: [pts] lon, lat pairs, in its direction of travel for a one-way road; [turn] its lanes' arrows (OpenStreetMap's
     * turn:lanes, or turn:lanes:forward on a two-way road), [turnB] those going the other way, [round] part of a roundabout. A painted
     * crossing or a give-way or stop line is kept the same way, as a single point: [highway] "_crossing", "_giveway" or "_stop", [ref] the
     * way it faces when mapped ("forward" or "backward").
     */
    class Way(val id: Long, val highway: String, val lanes: Int?, val oneway: Boolean, val pts: DoubleArray, val bridge: Boolean = false,
        val ref: String = "", val name: String = "", val turn: String = "", val turnB: String = "", val round: Boolean = false,
        val fast: Boolean? = null) {
        val point get() = highway.startsWith("_")
    }

    /**
     * The painted arrows of the lanes you are in at [lat], [lon] going the way [heading] points (degrees), left to right in the words of the
     * route's own lane lists ("STRAIGHT", "SLIGHT_LEFT"...); null when the road there isn't in [ways], has none mapped or has only one lane.
     */
    fun turnsAt(ways: List<Way>, lat: Double, lon: Double, heading: Double): List<List<String>>? {
        val kx = 111_320.0 * Math.cos(Math.toRadians(lat)); val ky = 110_540.0
        var best: String? = null; var bestD = 12.0
        for (w in ways) {
            if (w.point) continue
            val p = w.pts
            var i = 0
            while (i + 3 < p.size) {
                val ax = (p[i] - lon) * kx; val ay = (p[i + 1] - lat) * ky
                val bx = (p[i + 2] - lon) * kx; val by = (p[i + 3] - lat) * ky
                i += 2
                if (Math.min(ax, bx) > bestD || Math.max(ax, bx) < -bestD || Math.min(ay, by) > bestD || Math.max(ay, by) < -bestD) continue
                val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d >= bestD) continue
                val off = Math.abs((Math.toDegrees(Math.atan2(dx, dy)) - heading + 900.0) % 360.0 - 180.0)
                if (off < 30.0) { bestD = d; best = w.turn }
                else if (off > 150.0 && !w.oneway) { bestD = d; best = w.turnB }
            }
        }
        val t = best?.takeIf { it.isNotEmpty() } ?: return null
        val out = t.split('|').mapIndexed { n, lane ->
            lane.split(';').map { a ->
                when (a.trim()) {
                    "left" -> "LEFT"; "slight_left" -> "SLIGHT_LEFT"; "sharp_left" -> "SHARP_LEFT"
                    "right" -> "RIGHT"; "slight_right" -> "SLIGHT_RIGHT"; "sharp_right" -> "SHARP_RIGHT"
                    "reverse" -> if (n == 0) "LEFT_U_TURN" else "RIGHT_U_TURN"
                    else -> "STRAIGHT"
                }
            }.distinct()
        }
        return out.takeIf { it.size >= 2 }
    }

    /** The kinds of road that get lanes (with a lane count; the first three also take one from the same road, see [guessLanes]), and roundabouts. */
    private val LANE_ROADS = setOf("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link")

    /** A road marking to draw: [k] "z" a zebra crossing (areas), "g" a give-way line, "h" a stop line, "t" turn arrows (lines); [parts] lon, lat pairs. */
    class Mark(val k: String, val parts: List<DoubleArray>, val bridge: Boolean = false)

    /** Where a road's lines sit, in metres to the right of its direction: its full width, its two edge lines and the lines between its lanes. */
    class Lines(val width: Double, val edges: DoubleArray, val dividers: DoubleArray) {
        /** Every line across it, left edge first and right edge last. */
        fun all(): DoubleArray = doubleArrayOf(edges[0]) + dividers + doubleArrayOf(edges[1])
    }

    /**
     * A piece to draw: [link] a slip road, [width] metres, [lines] every line across it (left edge first, right edge last), [pts] lon, lat
     * pairs, [bridge] on a bridge (drawn over the roads that cross under it), [alpha] how solid (less where the lanes fade out at an end),
     * [atStart] and [atEnd] what it grows out of and into there, when that's another width or number of lanes.
     */
    class Piece(val link: Boolean, val width: Double, val lines: DoubleArray, val pts: DoubleArray, val bridge: Boolean = false, val alpha: Double = 1.0,
        val trimStart: Double = 0.0, val trimEnd: Double = 0.0,
        val atStart: Taper? = null, val atEnd: Taper? = null)

    /** A road's [width] and [lines] (as many as its piece's own) at one end, changing to the piece's own over [len] metres. */
    class Taper(val len: Double, val width: Double, val lines: DoubleArray)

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
     * Indian subcontinent, Indonesia, Malaysia, Singapore, Thailand and Hong Kong). It decides which side
     * a motorway's hard shoulder is drawn on, and which kerb traffic lights and cameras stand at.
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
        // (Thailand, not Laos, Cambodia or most of Myanmar; Hong Kong and Macau; Cyprus; Malta; Jamaica)
        lat in 7.0..14.0 && lon in 98.2..102.4 || lat in 14.0..18.0 && lon in 98.9..102.3 || lat in 18.0..20.4 && lon in 97.8..100.4 || lat in 14.4..17.6 && lon in 102.3..104.6 -> true
        lat in 22.1..22.53 && lon in 113.52..114.5 -> true
        lat in 34.5..35.75 && lon in 32.2..34.7 -> true
        lat in 35.75..36.1 && lon in 14.1..14.6 -> true
        lat in 17.6..18.6 && lon in -78.5..-76.1 -> true
        else -> false
    }

    /** The roads OpenStreetMap's servers gave back (with their shapes), turned the way traffic goes on one-way roads; tunnels left out. */
    fun waysFrom(elements: JSONArray): List<Way> {
        val out = ArrayList<Way>()
        for (i in 0 until elements.length()) {
            val e = elements.optJSONObject(i) ?: continue
            val tags = e.optJSONObject("tags") ?: continue
            if (e.optString("type") == "node") {
                // a painted crossing, or a give-way or stop line (kept with a minus number, so it can't be taken for a road)
                val lat = e.optDouble("lat"); val lon = e.optDouble("lon")
                if (lat.isNaN() || lon.isNaN()) continue
                val kind = when (tags.optString("highway")) { "crossing" -> "_crossing"; "give_way" -> "_giveway"; "stop" -> "_stop"; else -> continue }
                val dir = tags.optString("direction").let { if (it == "forward" || it == "backward") it else "" }
                out += Way(-e.optLong("id"), kind, null, false, doubleArrayOf(lon, lat), ref = dir)
                continue
            }
            val geom = e.optJSONArray("geometry") ?: continue
            if (geom.length() < 2) continue
            // (not roads in tunnels, which the map doesn't show)
            if (tags.has("tunnel") && tags.optString("tunnel") != "no") continue
            val hw = tags.optString("highway")
            val lanes = tags.optString("lanes").substringBefore(';').trim().toIntOrNull()
            val ow = tags.optString("oneway")
            val reversed = ow == "-1"
            val round = tags.optString("junction").let { it == "roundabout" || it == "circular" }
            val oneway = ow == "yes" || ow == "1" || ow == "true" || reversed || round ||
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
            // (a road mapped against its direction of travel: its arrows' order turned round too)
            var turn = tags.optString("turn:lanes").ifEmpty { if (oneway) "" else tags.optString("turn:lanes:forward") }.trim()
            var turnB = if (oneway) "" else tags.optString("turn:lanes:backward").trim()
            if (reversed && turn.isNotEmpty()) turn = turn.split('|').reversed().joinToString("|")
            out += Way(e.optLong("id"), hw, lanes, oneway, pts, bridge, tags.optString("ref").trim(), tags.optString("name").trim(), turn, turnB, round,
                fastLimit(tags.optString("maxspeed")))
        }
        return out
    }

    /**
     * Whether a speed limit (OpenStreetMap's maxspeed) is 40 mph (64 km/h) or more: true or false, or null when it isn't mapped or can't be
     * read. ("national" and the UK's national limits count as fast.)
     */
    fun fastLimit(v: String): Boolean? {
        val t = v.trim().lowercase()
        if (t.isEmpty()) return null
        if (t.contains("national") || t.contains("nsl") || t.contains("motorway") || t == "none") return true
        if (t.contains("urban") || t.contains("zone") || t == "walk" || t == "living_street") return false
        val n = Regex("[0-9]+").find(t)?.value?.toDoubleOrNull() ?: return null
        val kmh = if (t.contains("mph")) n * 1.609 else n
        return kmh >= 63.0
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
        // only where lanes help: motorways and dual carriageways (each side mapped as a one-way road), their slip roads, and the roundabouts
        // they meet (lanes on every road were too busy)
        // (a dual carriageway only where it's fast: 40 mph or more, or a trunk road with no limit mapped. Town streets mapped as two one-way
        // halves, and the short one-way pieces round traffic islands, got lanes that looked a mess; slip roads only of motorways and trunk roads)
        fun big(w: Way) = !w.point && !w.round && (w.highway.startsWith("motorway") || w.highway == "trunk_link" ||
            (w.oneway && w.highway in LANE_ROADS && !w.highway.endsWith("_link") && (w.fast ?: (w.highway == "trunk"))))
        val bigNodes = HashSet<Long>()
        for (w in ways) if (big(w)) { bigNodes += key(w.pts[0], w.pts[1]); bigNodes += key(w.pts[w.pts.size - 2], w.pts[w.pts.size - 1]) }
        fun meetsBig(w: Way): Boolean { for (i in 0 until w.pts.size / 2) if (key(w.pts[2 * i], w.pts[2 * i + 1]) in bigNodes) return true; return false }
        ways.forEachIndexed { wi, w ->
            if (w.point || w.pts.size < 4 || !(big(w) || (w.round && meetsBig(w)))) return@forEachIndexed
            val l = linesFor(w.highway, lanes[wi], w.oneway, leftHand) ?: return@forEachIndexed
            if (w.pts.size < 4) return@forEachIndexed
            val link = w.highway.endsWith("_link")
            roads += Chain(link, l.all(), l.width, w.pts, w.bridge)
            if (!link) for (i in 0 until w.pts.size / 2) mainNodes += key(w.pts[2 * i], w.pts[2 * i + 1])
        }
        // (a short piece left on its own, at a junction or round an island, isn't drawn: under 80 m, not a slip road, with no lane road
        // carrying on from either end)
        val chains0 = join(roads)
        val endsAt = HashMap<Long, Int>()
        for (c in chains0) { endsAt[c.start] = (endsAt[c.start] ?: 0) + 1; endsAt[c.end] = (endsAt[c.end] ?: 0) + 1 }
        val chains = chains0.filter { c -> c.link || length(c.pts) >= 80.0 || ((endsAt[c.start] ?: 0) > 1 && (endsAt[c.end] ?: 0) > 1) }
        // where the lanes just stop (no other lane road there, ends or passing through): faded out over the last stretch, not cut off
        val endCount = HashMap<Long, Int>(); val inner = HashSet<Long>()
        for (c in chains) {
            endCount[c.start] = (endCount[c.start] ?: 0) + 1; endCount[c.end] = (endCount[c.end] ?: 0) + 1
            for (i in 1 until c.pts.size / 2 - 1) inner += key(c.pts[2 * i], c.pts[2 * i + 1])
        }
        fun loose(k: Long) = (endCount[k] ?: 0) <= 1 && k !in inner
        // (a junction: three or more lane roads meet there, counting one passing through as two; the lines between the lanes stop short of it)
        fun junction(k: Long) = (endCount[k] ?: 0) + (if (k in inner) 2 else 0) >= 3
        // where each chain starts and ends (to find a lane count changing from one to the next)
        val starts = HashMap<Long, MutableList<Chain>>(); val ends = HashMap<Long, MutableList<Chain>>()
        for (c in chains) { starts.getOrPut(c.start) { ArrayList(1) } += c; ends.getOrPut(c.end) { ArrayList(1) } += c }
        // (bends rounded, each road heading into the one that carries it on, so there's no kink where the lanes change)
        val before = chains.map { c -> ends[c.start]?.singleOrNull()?.takeIf { it !== c && starts[c.start]?.size == 1 }?.pts?.let { doubleArrayOf(it[it.size - 4], it[it.size - 3]) } }
        val after = chains.map { c -> starts[c.end]?.singleOrNull()?.takeIf { it !== c && ends[c.end]?.size == 1 }?.pts?.let { doubleArrayOf(it[2], it[3]) } }
        chains.forEachIndexed { i, c -> c.pts = smooth(c.pts, before[i], after[i]) }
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
            // (each change of width is one smooth shape with the rest of the road: made of short pieces, each a little wider than the last, it
            // showed as a staircase, with the dashes starting again at every step)
            var atStart: Taper? = null; var atEnd: Taper? = null; var lines = c.lines
            if (c.link) {
                // a slip road narrowed where it peels off a main road (its start on the main road) and where it joins one
                val taper = Math.min(60.0, total * 0.4)
                fun thin() = Taper(taper, c.width * 0.15, DoubleArray(c.lines.size) { c.lines[it] * 0.15 })
                if (c.start in mainNodes && taper > 5.0 && from == 0.0) atStart = thin()
                if (c.end in mainNodes && taper > 5.0 && to == total) atEnd = thin()
            }
            // a road whose number of lanes changes from the road before it: widened or narrowed over its first 80 m
            val prev = ends[c.start]?.singleOrNull()
            if (atStart == null && prev != null && prev.link == c.link && starts[c.start]?.size == 1 && !(prev.lines contentEquals c.lines) && from == 0.0) {
                val taper = Math.min(80.0, total * 0.6)
                if (taper > 5.0) {
                    val (a, b) = pad(prev.lines, c.lines, leftHand)
                    atStart = Taper(taper, prev.width, a); lines = b
                    atEnd = atEnd?.let { Taper(it.len, it.width, DoubleArray(b.size) { i -> b[i] * 0.15 }) }
                }
            }
            if (to - from > 0.5) {
                val pts = if (from == 0.0 && to == total) c.pts else cut(c.pts, from, to)
                val ts = if (from == 0.0 && junction(c.start)) JUNCTION_GAP else 0.0
                val te = if (to == total && junction(c.end)) JUNCTION_GAP else 0.0
                if (pts.size >= 4) out += Piece(c.link, c.width, lines, pts, c.bridge, 1.0, ts, te, atStart, atEnd)
            }
        }
        return out
    }

    /** How far short of a junction the lines between the lanes stop (metres). */
    const val JUNCTION_GAP = 10.0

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
     * Bends made smooth: a curve through the mapped points (they are on the real road; the straight lines between them aren't), which stays
     * straight where the road is. A sharp corner (over 35 degrees) is cut off first. The ends stay where they are (where roads meet);
     * [before] and [after] are the next points of the roads carrying on there, so the curve heads the right way into them.
     */
    fun smooth(pts: DoubleArray, before: DoubleArray? = null, after: DoubleArray? = null): DoubleArray {
        val p = cutCorners(pts)
        val n = p.size / 2
        if (n < 2 || (n < 3 && before == null && after == null)) return p
        val kx = mLon(p[1]); val lon0 = p[0]; val lat0 = p[1]
        val x = DoubleArray(n) { (p[2 * it] - lon0) * kx }; val y = DoubleArray(n) { (p[2 * it + 1] - lat0) * M_LAT }
        // each side as x, y metres; the last two are the ones before the start and after the end
        val sx = DoubleArray(n + 1); val sy = DoubleArray(n + 1)
        for (i in 1 until n) { sx[i] = x[i] - x[i - 1]; sy[i] = y[i] - y[i - 1] }
        if (before != null) { sx[0] = -(before[0] - lon0) * kx; sy[0] = -(before[1] - lat0) * M_LAT }
        if (after != null) { sx[n] = (after[0] - lon0) * kx - x[n - 1]; sy[n] = (after[1] - lat0) * M_LAT - y[n - 1] }
        // which way the road heads at each point: between its two sides, nearer the longer one (a long straight stays straight)
        val tx = DoubleArray(n); val ty = DoubleArray(n)
        for (i in 0 until n) {
            var ax = sx[i]; var ay = sy[i]; var bx = sx[i + 1]; var by = sy[i + 1]
            // (a sharp corner between two roads isn't a bend)
            if (ax * bx + ay * by < 0.8 * Math.hypot(ax, ay) * Math.hypot(bx, by)) { if (i == 0) { ax = 0.0; ay = 0.0 } else if (i == n - 1) { bx = 0.0; by = 0.0 } }
            val la = Math.hypot(ax, ay); val lb = Math.hypot(bx, by)
            val vx = ax * la + bx * lb; val vy = ay * la + by * lb; val l = Math.hypot(vx, vy)
            if (l > 1e-9) { tx[i] = vx / l; ty[i] = vy / l }
        }
        val out = ArrayList<Double>(p.size * 2)
        out += p[0]; out += p[1]
        for (i in 1 until n) {
            val l = Math.hypot(sx[i], sy[i])
            if (l > 1.0) {
                fun off(k: Int) = Math.abs(Math.atan2(tx[k] * sy[i] - ty[k] * sx[i], tx[k] * sx[i] + ty[k] * sy[i]))
                val turn = Math.toDegrees(off(i - 1) + off(i))
                if (turn > 0.8) {
                    val m = Math.ceil(turn / 2.0).toInt().coerceIn(2, 12); val h = l / 3
                    val x1 = x[i - 1] + tx[i - 1] * h; val y1 = y[i - 1] + ty[i - 1] * h; val x2 = x[i] - tx[i] * h; val y2 = y[i] - ty[i] * h
                    for (j in 1 until m) {
                        val t = j.toDouble() / m; val u = 1 - t
                        val a = u * u * u; val b = 3 * u * u * t; val c = 3 * u * t * t; val d = t * t * t
                        out += lon0 + (a * x[i - 1] + b * x1 + c * x2 + d * x[i]) / kx
                        out += lat0 + (a * y[i - 1] + b * y1 + c * y2 + d * y[i]) / M_LAT
                    }
                }
            }
            out += p[2 * i]; out += p[2 * i + 1]
        }
        return out.toDoubleArray()
    }

    /** Sharp corners cut into two points a little way along their sides (at most 12 m), up to three times over, until none is over 35 degrees. */
    private fun cutCorners(pts: DoubleArray): DoubleArray {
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
                // (180 degrees between the two sides is straight on)
                if (la < 0.01 || lb < 0.01 || (ax * bx + ay * by) / (la * lb) < -0.819) { put(p[2 * i], p[2 * i + 1]); continue }
                val ta = Math.min(0.25 * la, 12.0) / la; val tb = Math.min(0.25 * lb, 12.0) / lb
                put(p[2 * i] + (p[2 * i - 2] - p[2 * i]) * ta, p[2 * i + 1] + (p[2 * i - 1] - p[2 * i + 1]) * ta)
                put(p[2 * i] + (p[2 * i + 2] - p[2 * i]) * tb, p[2 * i + 1] + (p[2 * i + 3] - p[2 * i + 1]) * tb)
            }
            put(p[2 * n - 2], p[2 * n - 1])
            if (k == p.size) return p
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
    /** A piece ready to draw: its points and how far along each is, its sides, and every line across it, as metres to the right at each point. */
    class Shape(val pts: DoubleArray, val at: DoubleArray, val left: DoubleArray, val right: DoubleArray, val lines: List<DoubleArray>)

    /** [p] with points every 4 m where its width changes, easing in and out so the sides have no corners there. */
    fun shape(p: Piece): Shape {
        val n0 = p.pts.size / 2
        val d0 = DoubleArray(n0); for (i in 1 until n0) d0[i] = d0[i - 1] + dist(p.pts, i - 1, i)
        val len = d0[n0 - 1]
        val s = p.atStart; val e = p.atEnd
        val extra = ArrayList<Double>()
        if (s != null) { var d = 4.0; while (d < s.len + 3.9) { extra += Math.min(d, s.len); d += 4.0 } }
        if (e != null) { var d = Math.max(0.0, len - e.len); while (d < len) { extra += d; d += 4.0 } }
        if (p.trimStart > 0.0) extra += p.trimStart
        if (p.trimEnd > 0.0) extra += len - p.trimEnd
        extra.sort()
        val pts = ArrayList<Double>(p.pts.size + extra.size * 2); val at = ArrayList<Double>(n0 + extra.size)
        var k = 0
        for (i in 0 until n0) {
            while (k < extra.size && extra[k] < d0[i] - 0.05) {
                val d = extra[k++]
                if (i > 0 && d > at[at.size - 1] + 0.05) { val q = lerp(p.pts, i - 1, i, (d - d0[i - 1]) / (d0[i] - d0[i - 1])); pts += q[0]; pts += q[1]; at += d }
            }
            pts += p.pts[2 * i]; pts += p.pts[2 * i + 1]; at += d0[i]
        }
        fun ease(f: Double): Double { val g = f.coerceIn(0.0, 1.0); return g * g * (3 - 2 * g) }
        fun mix(own: Double, a: Double?, b: Double?): DoubleArray = DoubleArray(at.size) { i ->
            var v = own
            if (s != null && a != null) v = a + (v - a) * ease(at[i] / s.len)
            if (e != null && b != null) v = b + (v - b) * ease((len - at[i]) / e.len)
            v
        }
        val w = mix(p.width / 2, s?.let { it.width / 2 }, e?.let { it.width / 2 })
        return Shape(pts.toDoubleArray(), at.toDoubleArray(), DoubleArray(w.size) { -w[it] }, w, p.lines.indices.map { mix(p.lines[it], s?.lines?.get(it), e?.lines?.get(it)) })
    }

    /**
     * Each road's lane count, with a motorway or main road that has none mapped given the count of one it carries straight on from (a
     * short stretch, often a bridge, is often left without one), so the lanes don't stop and start along it: the same kind of road, or
     * the same road by its number or name (an A-road that changes from trunk to primary; an ordinary main road only this way), going the
     * same way(s). Up to a dozen pieces on.
     */
    private fun guessLanes(ways: List<Way>): Array<Int?> {
        // (a roundabout with no lane count: two lanes on a main road's, one on a smaller road's)
        val lanes = Array(ways.size) { val w = ways[it]; w.lanes ?: if (w.round && !w.point) (if (w.highway == "primary" || w.highway == "trunk") 2 else 1) else null }
        val at = HashMap<Long, MutableList<Int>>()
        ways.forEachIndexed { i, w ->
            if (w.point || w.pts.size < 4 || w.highway.endsWith("_link")) return@forEachIndexed
            at.getOrPut(key(w.pts[0], w.pts[1])) { ArrayList(2) } += i
            at.getOrPut(key(w.pts[w.pts.size - 2], w.pts[w.pts.size - 1])) { ArrayList(2) } += i
        }
        // (a few rounds, so a run of several untagged pieces fills in from both ends)
        repeat(12) {
            var changed = false
            ways.forEachIndexed { i, w ->
                // (only motorways, trunk roads and main roads borrow one: those are all fetched, smaller roads only with a count)
                if (lanes[i] != null || w.pts.size < 4 || w.round || !(w.highway == "motorway" || w.highway == "trunk" || w.highway == "primary")) return@forEachIndexed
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
    fun offset(pts: DoubleArray, off: Double, ext: Double = 0.0): DoubleArray = offset(pts, DoubleArray(pts.size / 2) { off }, ext)

    /** The same with its own distance for each point. */
    fun offset(pts: DoubleArray, offs: DoubleArray, ext: Double = 0.0): DoubleArray {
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
            var px = x[i] + mx * offs[i]; var py = y[i] + my * offs[i]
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
        // (to about 1 cm: at 10 cm the lines showed steps close in)
        for (i in 0 until pts.size / 2) c.put(JSONArray().put(Math.round(pts[2 * i] * 1e7) / 1e7).put(Math.round(pts[2 * i + 1] * 1e7) / 1e7))
        return c
    }

    /**
     * The pieces as map data (a GeoJSON collection), worked out in metres here rather than by the map: each road's surface as an area
     * (k "s"), and its edge lines (k "e") and lines between the lanes (k "d") as lines already moved to their places. (The map's own
     * widths and offsets taken from the data came out too narrow in the distance on a tilted map, where it uses less detailed tiles,
     * and the road stepped in.)
     */
    fun geoJson(pieces: List<Piece>, @Suppress("UNUSED_PARAMETER") lat: Double, marks: List<Mark> = emptyList()): String {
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
            val sh = shape(p)
            val left = offset(sh.pts, sh.left, ext); val right = offset(sh.pts, sh.right, ext)
            val ring = coords(left)
            for (i in right.size / 2 - 1 downTo 0) ring.put(JSONArray().put(Math.round(right[2 * i] * 1e7) / 1e7).put(Math.round(right[2 * i + 1] * 1e7) / 1e7))
            ring.put(ring.get(0))
            add(p, l, "s", "Polygon", JSONArray().put(ring))
            // (both edge lines as one feature, and all the lines between the lanes as another)
            val edges = JSONArray(); val divs = JSONArray()
            // (the lines between the lanes stopped short of a junction; none on a piece too short for that)
            val len = sh.at[sh.at.size - 1]
            val dFrom = p.trimStart - 0.1; val dTo = len - p.trimEnd + 0.1
            val room = p.trimStart + p.trimEnd <= 0.0 || len > p.trimStart + p.trimEnd + 3.0
            val e0 = sh.lines[0]; val e1 = sh.lines[sh.lines.size - 1]
            for (i in sh.lines.indices) {
                val o = sh.lines[i]
                val whole = offset(sh.pts, o)
                if (i == 0 || i == sh.lines.size - 1) { edges.put(coords(whole)); continue }
                if (!room) continue
                // (where a lane starts or ends, its line only from where it's clear of the road's edge: along the edge it doubled that up)
                var a = -1
                for (j in 0..o.size) {
                    val on = j < o.size && sh.at[j] in dFrom..dTo && o[j] - e0[j] > 1.2 && e1[j] - o[j] > 1.2
                    if (on && a < 0) a = j
                    if (!on && a >= 0) { if (j - a >= 2) divs.put(coords(whole.copyOfRange(2 * a, 2 * j))); a = -1 }
                }
            }
            add(p, l, "e", "MultiLineString", edges)
            if (divs.length() > 0) add(p, l, "d", "MultiLineString", divs)
        }
        for (m in marks) {
            if (m.parts.isEmpty()) continue
            val props = JSONObject().put("l", 2).put("k", m.k).put("b", if (m.bridge) 1 else 0).put("a", 1)
            val geom = JSONArray()
            val type = if (m.k == "z") { for (r in m.parts) geom.put(JSONArray().put(coords(r))); "MultiPolygon" } else { for (r in m.parts) geom.put(coords(r)); "MultiLineString" }
            feats.put(JSONObject().put("type", "Feature").put("properties", props).put("geometry", JSONObject().put("type", type).put("coordinates", geom)))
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
        // the road markings (crossings, give-way and stop lines, turn arrows), from zoom 16
        val mfade = a("interpolate", a("linear"), a("zoom"), 16, 0, 16.5, 1)
        val white = if (dark) "rgba(232,236,244,0.8)" else "#ffffff"
        fun mk(k: String) = a("all", a("==", a("get", "l"), 2), a("==", a("get", "k"), k), a("==", a("get", "b"), b))
        fun mlayer(id: String, type: String, paint: JSONObject, layout: JSONObject, k: String) =
            JSONObject().put("id", "marks-$id$sfx").put("type", type).put("source", source).put("minzoom", 16).put("layout", layout).put("paint", paint).put("filter", mk(k))
        out += mlayer("zebra", "fill", JSONObject().put("fill-color", white).put("fill-opacity", mfade), JSONObject(), "z")
        out += mlayer("giveway", "line", JSONObject().put("line-color", white).put("line-width", paint(0.6)).put("line-dasharray", a(3, 2)).put("line-opacity", mfade), JSONObject(), "g")
        out += mlayer("stop", "line", JSONObject().put("line-color", white).put("line-width", paint(0.9)).put("line-opacity", mfade), JSONObject(), "h")
        out += mlayer("arrows", "line", JSONObject().put("line-color", white).put("line-width", paint(0.8)).put("line-opacity", mfade),
            JSONObject().put("line-join", "round").put("line-cap", "round"), "t")
        return out
    }

    /** The lanes' road surface colour (also the big roads' own colour close in, so they are never yellow with the lanes missing). */
    fun surface(dark: Boolean) = if (dark) "#6B7184" else "#B4B9C6"

    /**
     * Standard lanes for motorways and dual carriageways, drawn from the map's own roads, until the real lane counts have arrived from
     * OpenStreetMap's servers (which are often busy or down, and the roads then had no lanes at all): three lanes and a hard shoulder on a
     * motorway, two lanes on a trunk road's carriageway, one on their slip roads. Widths are in metres, for round latitude [lat].
     */
    fun standardLayers(dark: Boolean, lat: Double, lon: Double, bridge: Boolean = false): List<JSONObject> {
        fun a(vararg v: Any): JSONArray = JSONArray().apply { v.forEach { put(it) } }
        val pxPerM = 512.0 / (40_075_016.7 * Math.max(0.2, Math.cos(Math.toRadians(lat))))
        fun metres(m: Double) = a("interpolate", a("exponential", 2), a("zoom"), 14, m * pxPerM * (1 shl 14), 22, m * pxPerM * (1 shl 22))
        fun paint(w15: Double) = a("interpolate", a("exponential", 2), a("zoom"), 15, w15, 17, w15 * 1.6, 19, w15 * 4.0, 22, w15 * 32.0)
        val fade = a("interpolate", a("linear"), a("zoom"), 15.3, 0, 15.8, 1)
        val line = if (dark) "rgba(232,236,244,0.85)" else "#ffffff"
        val left = leftHand(lat, lon)
        val sfx = if (bridge) "-bridge" else ""
        val out = ArrayList<JSONObject>()
        fun layer(id: String, cls: List<String>, ramp: Boolean, paint: JSONObject): JSONObject {
            val isRamp = a("==", a("to-number", a("get", "ramp"), 0), 1)
            val b = a("==", a("get", "brunnel"), "bridge")
            val f = a("all", a("match", a("get", "class"), JSONArray(cls), true, false), a("==", a("to-number", a("get", "oneway"), 0), 1), a("!=", a("get", "brunnel"), "tunnel"),
                if (ramp) isRamp else a("!", isRamp))
            if (bridge) f.put(b)
            return JSONObject().put("id", "$STANDARD$id$sfx").put("type", "line").put("source", "omt").put("source-layer", "transportation").put("minzoom", 15.3)
                .put("layout", JSONObject().put("line-join", "round").put("line-cap", "butt")).put("paint", paint.put("line-opacity", fade)).put("filter", f)
        }
        // (as few layers as will do, for slow head units: slip roads of both kinds together, and both edge lines in one where they sit evenly)
        for ((id, cls) in listOf("slip" to listOf("motorway", "trunk"), "trunk" to listOf("trunk"), "motorway" to listOf("motorway"))) {
            val ramp = id == "slip"
            val l = linesFor(if (ramp) "motorway_link" else id, if (ramp) 1 else if (id == "motorway") 3 else 2, true, left) ?: continue
            fun white(w: Double) = JSONObject().put("line-color", line).put("line-width", paint(w))
            out += layer("$id-road", cls, ramp, JSONObject().put("line-color", surface(dark)).put("line-width", metres(l.width)))
            if (Math.abs(l.edges[0] + l.edges[1]) < 0.01) out += layer("$id-edge", cls, ramp, white(0.75).put("line-gap-width", metres(l.edges[1] - l.edges[0])))
            else l.edges.forEachIndexed { i, o -> out += layer("$id-edge$i", cls, ramp, white(0.75).put("line-offset", metres(o))) }
            l.dividers.forEachIndexed { i, o ->
                out += layer("$id-div$i", cls, ramp, white(0.6).put("line-dasharray", a(9, 18)).apply { if (Math.abs(o) > 0.01) put("line-offset", metres(o)) })
            }
        }
        return out
    }
    /** What the standard lanes' layer names start with. */
    const val STANDARD = "std-lanes-"

    /** A point [d] metres along [pts] (clamped to it): lon, lat, and its direction east and north (a unit length, in metres). */
    fun pointAt(pts: DoubleArray, d: Double): DoubleArray? {
        val n = pts.size / 2
        if (n < 2) return null
        var at = 0.0
        for (i in 1 until n) {
            val len = dist(pts, i - 1, i)
            if (len <= 1e-6) continue
            if (at + len >= d || i == n - 1) {
                val f = ((d - at) / len).coerceIn(0.0, 1.0)
                val ml = mLon(pts[2 * i - 1])
                val dx = (pts[2 * i] - pts[2 * i - 2]) * ml / len; val dy = (pts[2 * i + 1] - pts[2 * i - 1]) * M_LAT / len
                return doubleArrayOf(pts[2 * i - 2] + (pts[2 * i] - pts[2 * i - 2]) * f, pts[2 * i - 1] + (pts[2 * i + 1] - pts[2 * i - 1]) * f, dx, dy)
            }
            at += len
        }
        return null
    }

    /** A road's points the other way round. */
    private fun reversedPts(p: DoubleArray): DoubleArray { val n = p.size / 2; return DoubleArray(p.size) { i -> p[2 * (n - 1 - i / 2) + i % 2] } }

    /** Shapes given as (along, across) metres round point [at] (from [pointAt]: across is to the right of its direction), as lon, lat pairs. */
    private fun place(at: DoubleArray, vararg xy: Double): DoubleArray {
        val dx = at[2]; val dy = at[3]; val rx = dy; val ry = -dx
        val ml = mLon(at[1])
        return DoubleArray(xy.size) { i ->
            val a = xy[i - i % 2]; val c = xy[i - i % 2 + 1]
            if (i % 2 == 0) at[0] + (a * dx + c * rx) / ml else at[1] + (a * dy + c * ry) / M_LAT
        }
    }

    /** A road's carriageway: its left and right edges (metres right of its direction), from its lanes or else a usual width for its kind. */
    private fun carriageway(w: Way, lanes: Int?, leftHand: Boolean): DoubleArray {
        linesFor(w.highway, lanes, w.oneway, leftHand)?.let { return doubleArrayOf(it.edges[0], it.edges[1]) }
        val wd = when (w.highway) { "motorway", "trunk", "primary" -> 7.3; "secondary" -> 7.0; "tertiary" -> 6.5; "service" -> 4.5; "living_street" -> 5.0; else -> 5.5 }
        return doubleArrayOf(-wd / 2, wd / 2)
    }

    /**
     * The road markings for [ways]: a zebra's stripes across the road at each painted crossing; a give-way line across the lanes going
     * into each roundabout, and where a give-way or stop line is mapped; and the arrows on each lane before a junction, where the
     * lanes' directions are mapped. [leftHand]: traffic drives on the left.
     */
    fun markings(ways: List<Way>, leftHand: Boolean): List<Mark> {
        val out = ArrayList<Mark>()
        // (turn arrows only on the roads that get lanes drawn: on others they sat on the plain road)
        fun lanesFor(w: Way) = w.highway.startsWith("motorway") || w.highway == "trunk_link" ||
            (w.highway in LANE_ROADS && !w.highway.endsWith("_link") && (w.fast ?: (w.highway == "trunk")))
        val lanes = guessLanes(ways)
        // where each road's points are (to find the road a crossing or a give-way line is on)
        val onRoad = HashMap<Long, MutableList<Int>>()
        val roundAt = HashMap<Long, Double>()
        ways.forEachIndexed { wi, w ->
            if (w.point || w.pts.size < 4) return@forEachIndexed
            for (i in 0 until w.pts.size / 2) {
                val k = key(w.pts[2 * i], w.pts[2 * i + 1])
                onRoad.getOrPut(k) { ArrayList(2) } += wi
                if (w.round) { val c = carriageway(w, lanes[wi], leftHand); roundAt[k] = Math.max(roundAt[k] ?: 0.0, (c[1] - c[0]) / 2) }
            }
        }
        fun indexOf(w: Way, k: Long): Int { for (i in 0 until w.pts.size / 2) if (key(w.pts[2 * i], w.pts[2 * i + 1]) == k) return i; return -1 }
        fun along(pts: DoubleArray, i: Int): Double { var d = 0.0; for (j in 1..i) d += dist(pts, j - 1, j); return d }
        val lines = ArrayList<DoubleArray>()
        // a give-way (or stop) line across the lanes going [into] a junction on [w], [back] metres before the point [d] metres along it
        fun giveWay(wi: Int, d: Double, into: Boolean, stop: Boolean) {
            val w = ways[wi]
            val pts = if (into) w.pts else reversedPts(w.pts)
            val len = length(pts)
            val dd = if (into) d else len - d
            val at = pointAt(pts, dd.coerceIn(0.0, len)) ?: return
            if (lines.any { Math.hypot((it[0] - at[0]) * mLon(at[1]), (it[1] - at[1]) * M_LAT) < 15.0 }) return
            lines += at
            val c = carriageway(w, lanes[wi], leftHand)
            // (the lanes going in: all of a one-way road; on a two-way road, the half on the side traffic keeps to)
            val l: Double; val r: Double
            if (w.oneway) { l = c[0] + 0.3; r = c[1] - 0.3 }
            else { val mid = (c[0] + c[1]) / 2 * (if (into) 1.0 else -1.0); val half = (c[1] - c[0]) / 2
                if (leftHand) { l = mid - half + 0.3; r = mid - 0.15 } else { l = mid + 0.15; r = mid + half - 0.3 } }
            if (r - l < 1.0) return
            val parts = if (stop) listOf(place(at, -0.3, l, -0.3, r)) else listOf(place(at, -0.3, l, -0.3, r), place(at, -0.9, l, -0.9, r))
            out += Mark(if (stop) "h" else "g", parts, w.bridge)
        }
        // into each roundabout: where a road ends on one (a one-way road only at its far end, the way it goes)
        ways.forEachIndexed { wi, w ->
            if (w.point || w.round || w.pts.size < 4) return@forEachIndexed
            val n = w.pts.size / 2
            val kEnd = key(w.pts[2 * n - 2], w.pts[2 * n - 1]); val kStart = key(w.pts[0], w.pts[1])
            roundAt[kEnd]?.let { h -> val len = length(w.pts); if (len > h + 4.0) giveWay(wi, len - h - 1.5, true, false) }
            if (!w.oneway) roundAt[kStart]?.let { h -> if (length(w.pts) > h + 4.0) giveWay(wi, h + 1.5, false, false) }
        }
        for (m in ways) {
            if (!m.point) continue
            val k = key(m.pts[0], m.pts[1])
            if (m.highway == "_crossing") {
                // the road it's on (the busiest, if two meet there), and its direction there
                val wi = onRoad[k]?.filter { !ways[it].round }?.maxByOrNull { rank(ways[it].highway) } ?: continue
                val w = ways[wi]; val i = indexOf(w, k); if (i < 0) continue
                val at = pointAt(w.pts, along(w.pts, i)) ?: continue
                val c = carriageway(w, lanes[wi], leftHand)
                val wd = c[1] - c[0] - 0.4
                val n = Math.max(2, (wd / 1.0).toInt())
                val step = wd / n
                // (stripes along the road, about half a metre wide and 2.8 m long, across its whole width)
                val rings = ArrayList<DoubleArray>()
                for (s in 0 until n) {
                    val x0 = c[0] + 0.2 + step * s + (step - 0.5) / 2; val x1 = x0 + 0.5
                    rings += place(at, -1.4, x0, 1.4, x0, 1.4, x1, -1.4, x1, -1.4, x0)
                }
                out += Mark("z", rings, w.bridge)
            } else {
                // a give-way or stop line: on its road, facing the way it was mapped, or else the nearer end (the junction)
                val wi = onRoad[k]?.filter { !ways[it].round }?.minByOrNull { rank(ways[it].highway) } ?: continue
                val w = ways[wi]; val i = indexOf(w, k); if (i < 0) continue
                val d = along(w.pts, i); val len = length(w.pts)
                val into = when (m.ref) { "forward" -> true; "backward" -> false; else -> w.oneway || len - d <= d }
                if (w.oneway && !into) continue
                // (one mapped on the junction itself: drawn a couple of metres before it)
                val dd = if (into) Math.min(d, len - 2.0) else Math.max(d, 2.0)
                giveWay(wi, dd, into, m.highway == "_stop")
            }
        }
        // turn arrows: on each lane, about 18 m before the end of the road they're mapped on (and 48 m, on a longer one)
        ways.forEachIndexed { wi, w ->
            if (w.point || w.pts.size < 4 || (w.turn.isEmpty() && w.turnB.isEmpty()) || !w.oneway || !lanesFor(w)) return@forEachIndexed
            val l = linesFor(w.highway, lanes[wi], w.oneway, leftHand) ?: return@forEachIndexed
            val all = l.all(); val n = all.size - 1
            for (back in booleanArrayOf(false, true)) {
                val t = if (back) w.turnB else w.turn
                if (t.isEmpty()) continue
                val e = t.split('|')
                val m = e.size
                if (m > n || (w.oneway && m != n)) continue
                val pts = if (back) reversedPts(w.pts) else w.pts
                val len = length(pts)
                if (len < 30.0) continue
                val parts = ArrayList<DoubleArray>()
                for (dist in if (len > 80.0) doubleArrayOf(len - 18.0, len - 48.0) else doubleArrayOf(len - 18.0)) {
                    val at = pointAt(pts, dist) ?: continue
                    for (j in 0 until m) {
                        // (the lane's middle, to the right of the way it goes: its lanes counted from the left as the driver sees them)
                        val wj = when {
                            w.oneway -> j
                            !back -> if (leftHand) j else n - m + j
                            else -> if (leftHand) n - 1 - j else m - 1 - j
                        }
                        var cx = (all[wj] + all[wj + 1]) / 2
                        if (back) cx = -cx
                        parts += arrow(at, cx, e[j])
                    }
                }
                if (parts.isNotEmpty()) out += Mark("t", parts, w.bridge)
            }
        }
        return out
    }

    /** How busy a kind of road is (higher: busier). */
    private fun rank(h: String): Int = when (h.removeSuffix("_link")) { "motorway" -> 9; "trunk" -> 8; "primary" -> 7; "secondary" -> 6; "tertiary" -> 5; "unclassified" -> 4; "residential" -> 3; "living_street" -> 2; else -> 1 }

    /** One lane's arrow, [c] metres right of the road's middle at [at], for OpenStreetMap's turn value [v] (e.g. "left;through"). */
    private fun arrow(at: DoubleArray, c: Double, v: String): List<DoubleArray> {
        val out = ArrayList<DoubleArray>()
        val kinds = v.split(';').map { it.trim() }.filter { it.isNotEmpty() && it != "none" && it != "reverse" && !it.startsWith("merge") }
        if (kinds.isEmpty()) return out
        // the shaft, then each way's branch and its head (two short lines back from its tip)
        out += place(at, -3.0, c, 0.8, c)
        for (k in kinds) {
            val s = if (k.endsWith("left")) -1.0 else if (k.endsWith("right")) 1.0 else 0.0
            val tip: DoubleArray
            if (s == 0.0) { tip = doubleArrayOf(3.2, c); out += place(at, 0.8, c, tip[0], tip[1]) }
            else if (k.startsWith("slight")) { tip = doubleArrayOf(3.0, c + 0.9 * s); out += place(at, 0.8, c, tip[0], tip[1]) }
            else { tip = doubleArrayOf(2.0, c + 1.3 * s); out += place(at, 0.8, c, 1.6, c + 0.45 * s, tip[0], tip[1]) }
            // (the direction of the branch's last part)
            val px = if (s == 0.0 || k.startsWith("slight")) 0.8 else 1.6
            val py = if (s == 0.0 || k.startsWith("slight")) c else c + 0.45 * s
            var ux = tip[0] - px; var uy = tip[1] - py; val ul = Math.hypot(ux, uy); ux /= ul; uy /= ul
            for (r in doubleArrayOf(-0.55, 0.55)) {
                val cs = Math.cos(Math.PI - r); val sn = Math.sin(Math.PI - r)
                val bx = ux * cs - uy * sn; val by = ux * sn + uy * cs
                out += place(at, tip[0], tip[1], tip[0] + bx * 1.2, tip[1] + by * 1.2)
            }
        }
        return out
    }

    /**
     * Roads saved on the device, one per line: id, kind, lanes (-1: none), one-way (1/0), lon,lat pairs, on a bridge (1/0), number, name,
     * turn arrows (each lane's split by /), turn arrows the other way, roundabout (1/0), speed limit 40 mph or more (1/0/-1 unknown). (Crossings and give-way lines the same, with one point.)
     */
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
            sb.append('|').append(if (w.bridge) 1 else 0).append('|').append(clean(w.ref)).append('|').append(clean(w.name))
            sb.append('|').append(clean(w.turn.replace('|', '/'))).append('|').append(clean(w.turnB.replace('|', '/'))).append('|').append(if (w.round) 1 else 0)
            sb.append('|').append(when (w.fast) { true -> 1; false -> 0; null -> -1 }).append('\n')
        }
        return sb.toString()
    }

    /** The roads [save] wrote (a broken line is skipped). */
    fun load(text: String): List<Way> {
        val out = ArrayList<Way>()
        for (line in text.lineSequence()) {
            val f = line.split('|')
            if (f.size < 5 || f.size > 12) continue
            val ps = f[4].split(';')
            val pts = DoubleArray(2 * ps.size)
            var ok = ps.size >= 2 || (ps.size == 1 && f[1].startsWith("_"))
            ps.forEachIndexed { i, s -> val c = s.split(','); val x = c.getOrNull(0)?.toDoubleOrNull(); val y = c.getOrNull(1)?.toDoubleOrNull(); if (x == null || y == null) ok = false else { pts[2 * i] = x; pts[2 * i + 1] = y } }
            val id = f[0].toLongOrNull()
            if (!ok || id == null) continue
            out += Way(id, f[1], f[2].toIntOrNull()?.takeIf { it > 0 }, f[3] == "1", pts, f.getOrNull(5) == "1", f.getOrNull(6) ?: "", f.getOrNull(7) ?: "",
                (f.getOrNull(8) ?: "").replace('/', '|'), (f.getOrNull(9) ?: "").replace('/', '|'), f.getOrNull(10) == "1",
                when (f.getOrNull(11)) { "1" -> true; "0" -> false; else -> null })
        }
        return out
    }
}
