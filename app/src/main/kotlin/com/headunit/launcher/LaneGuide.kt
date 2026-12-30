package com.headunit.launcher

/**
 * Puts the lane to be in before a junction on the lanes as they are drawn on the map ([LaneShapes]), so the route line runs down the
 * middle of a drawn lane and the lit part covers exactly the lanes to use. (Without it the lanes were taken to be round the middle of the
 * road, which put the line up to a lane out wherever a hard shoulder, an exit lane or a slip road moves them.)
 */
internal object LaneGuide {
    /** The lanes drawn at one place on the route: their edges in metres from the route's own line (+ right), left to right. */
    class Spot(val off: Double, val edges: DoubleArray, val piece: LaneShapes.Piece) {
        val count get() = edges.size - 1
        fun mid(i: Int) = (edges[i] + edges[i + 1]) / 2
    }

    /**
     * What to draw for a junction at [off]: the route line's place ([lateral], metres from its own line, + right) from [from] to [to], the
     * lanes to use ([bandMid], [bandWidth]) up to the junction, and every lane's middle at the arrows ([arrows]; empty when the drawn road
     * has another number of lanes there than the route's list, [lit] then holds the ones to use, by their place in that list).
     */
    class Plan(val off: Double, val to: Double, private val at: DoubleArray, private val lat: DoubleArray, private val band: DoubleArray,
        val bandWidth: Double, val arrows: List<Double>, val lit: List<Pair<Int, Double>>, val gentle: Boolean) {
        /** How far back along the route the lanes were followed from. */
        val from get() = at[0]
        fun lateral(o: Double) = read(lat, o)
        fun bandMid(o: Double) = read(band, o)
        private fun read(v: DoubleArray, o: Double): Double {
            if (o <= at[0]) return v[0]
            val n = at.size; if (o >= at[n - 1]) return v[n - 1]
            var i = java.util.Arrays.binarySearch(at, o); if (i >= 0) return v[i]
            i = -i - 1
            return v[i - 1] + (v[i] - v[i - 1]) * (o - at[i - 1]) / (at[i] - at[i - 1])
        }
    }

    /** How far ahead of the arrows' place the lanes are looked at, how far back, and how far on after the junction (metres). */
    private const val BACK = 260.0
    private const val ON = 150.0
    private const val STEP = 5.0
    /** On motorways and dual carriageways the line moves over this far ahead: it stayed in the left lane until just before the exit (#835). */
    const val FAST_BACK = 800.0
    /** A turn this soon after the junction (metres) decides which of several lanes to take (#846). */
    const val SOON = 1000.0

    /** Which side the turn after the junction at [off] goes to, when it comes within [SOON] metres: left (-1), right (1), else 0 (a roundabout's lanes differ too much). */
    fun nextSide(steps: List<Step>, off: Double): Int {
        val s = steps.firstOrNull { it.off > off + 15.0 && it.maneuver.uppercase().let { m -> m != "STRAIGHT" && m != "FOLLOW" && !m.startsWith("DEPART") } } ?: return 0
        val m = s.maneuver.uppercase()
        if (s.off - off > SOON || m.startsWith("ARRIVE") || m.startsWith("ROUNDABOUT") || m.contains("UTURN") || m.contains("U_TURN")) return 0
        return if (m.contains("LEFT")) -1 else if (m.contains("RIGHT")) 1 else 0
    }
    /** Where before the junction the lane arrows stand. */
    const val ARROWS = 26.0

    /**
     * The drawn lane that lane [i] of the route's list of [n] is, on a stretch drawn with [d] lanes. [side]: the lanes to use turn off to
     * the left (-1) or right (1), or carry on (0); [left], [right]: they reach the road's left or right edge. Lanes added for an exit are
     * on the exit's side, so further back (fewer lanes) the ones turning off are still the outermost one.
     */
    fun laneOf(i: Int, n: Int, d: Int, side: Int, left: Boolean, right: Boolean): Int {
        if (d == n) return i
        val fromLeft = if (side != 0) side < 0 else left && !right
        val fromRight = if (side != 0) side > 0 else right && !left
        val k = d - n
        return (if (k > 0) (if (fromLeft) i else if (fromRight) i + k else i + k / 2)
            // (turning off right, or carrying on beside an exit on the right: counted from the left)
            else if (side > 0 || (side == 0 && fromLeft)) i else if (side < 0 || fromRight) i + k else i * d / n).coerceIn(0, d - 1)
    }

    /**
     * The plan for the junction at [off], with [n] lanes listed of which [use] are the ones to be in, turning off to a [side] (see [laneOf]).
     * [at]: the route's place and direction at a distance along it, [len] its length, [prev] the junction before (or below 0). Null where
     * no lanes are drawn on the way in. [back]: how far before it to start; [next]: the side of a turn soon after it ([nextSide]), so that
     * with two lanes turning right and then a left, it's the left one of the two.
     */
    fun plan(pieces: List<LaneShapes.Piece>, off: Double, n: Int, use: List<Int>, side: Int, prev: Double, len: Double, leftHand: Boolean,
             at: (Double) -> Pair<LL, Double>, back: Double = BACK, next: Int = 0): Plan? {
        if (use.isEmpty() || n < 2 || pieces.isEmpty()) return null
        val from = maxOf(0.0, off - back, if (prev >= 0) prev + 10.0 else 0.0); val to = minOf(len, off + ON)
        if (off - from < 25.0) return null
        val (p0, _) = at(off)
        val near = pieces.filter { it.near(p0.lat, p0.lon, back + 40.0) && it.alpha >= 1.0 }
        if (near.isEmpty()) return null
        fun spot(o: Double, only: LaneShapes.Piece? = null): Spot? {
            val (p, b) = at(o)
            return LaneShapes.across(if (only != null) listOf(only) else near, p.lat, p.lon, b)?.let { (e, pc) -> Spot(o, e, pc) }
        }
        // on the way in, up to the junction itself
        val before = ArrayList<Spot>()
        var o = off - 2.0
        while (o >= from) {
            val s = spot(o)
            // (further back than usual: only while the lanes are drawn without a gap, and no wider than here, as an extra lane there is
            // an earlier exit's)
            if (off - o > BACK) { if (s == null || s.count > n || before.isEmpty() || before.last().off - o > 40.0) break; before += s }
            else if (s != null) before += s
            o -= if (off - o >= BACK) STEP * 2 else STEP
        }
        before.reverse()
        val last = before.lastOrNull() ?: return null
        if (before.count { it.off > off - 100.0 } < 4 || off - last.off > 40.0) return null
        val l = 0 in use; val r = n - 1 in use
        fun lane(i: Int, s: Spot) = laneOf(i, n, s.count, side, l, r)
        // (one lane is followed: of the ones to use, the one nearest the middle of the road, or of two as near the slower one)
        val ref = before.lastOrNull { it.off <= off - 35.0 } ?: last
        val target = if (next < 0) use.min() else if (next > 0) use.max() else use.minByOrNull { i -> Math.abs(ref.mid(lane(i, ref))) + (if (leftHand) i else n - i) * 0.01 } ?: return null
        val ats = ArrayList<Double>(); val lat = ArrayList<Double>(); val band = ArrayList<Double>()
        for (s in before) {
            val a = use.minOf { lane(it, s) }; val b = use.maxOf { lane(it, s) }
            ats += s.off; lat += s.mid(lane(target, s)); band += (s.edges[a] + s.edges[b + 1]) / 2
        }
        // through the junction: the same lane carried on into the road taken, then gently back to the route's own line. (Only where the way
        // on is much the same direction: round a corner it goes straight back.)
        val turn = Math.abs((at(minOf(len, off + 40.0)).second - at(maxOf(0.0, off - 15.0)).second + 540.0) % 360.0 - 180.0)
        // (the road taken, looked for where it's clear of the one left)
        val onto = if (turn > 35.0) null else listOf(120.0, 90.0, 60.0, 35.0).firstNotNullOfOrNull { d -> if (off + d < len) spot(off + d) else null }?.piece
        val end: Double
        if (onto != null) {
            end = to
            var was = lat.last(); var x = off + 3.0
            while (x <= to) {
                val s = spot(x, onto) ?: spot(x)
                if (s != null) { val i = (0 until s.count).minByOrNull { Math.abs(s.mid(it) - was) } ?: 0; was = s.mid(i) }
                val f = ease((to - x) / 80.0)
                ats += x; lat += was * f; band += was * f
                x += STEP
            }
        } else {
            end = minOf(len, off + 25.0)
            val was = lat.last(); val wb = band.last()
            for (k in 0..5) { val x = off - 1.0 + k * (end - off + 1.0) / 5; if (x <= ats.last()) continue; val f = ease((end - x) / 30.0); ats += x; lat += was * f; band += wb * f }
        }
        val a = ats.toDoubleArray()
        val arrow = before.lastOrNull { it.off <= off - ARROWS + STEP / 2 } ?: last
        val width = use.map { lane(it, ref) }.distinct().let { u -> ref.edges[u.max() + 1] - ref.edges[u.min()] }
        return Plan(off, end, a, even(a, lat.toDoubleArray()), even(a, band.toDoubleArray()), width,
            if (arrow.count == n) (0 until n).map { arrow.mid(it) } else emptyList(), use.distinctBy { lane(it, arrow) }.map { it to arrow.mid(lane(it, arrow)) }, onto != null)
    }

    /**
     * [pts], places every 4 m or so, evened out over 28 m each way (less near its ends, which stay): the route's own line often turns off
     * at a corner where the slip road leaves the middle of the road, which a car doesn't.
     */
    fun glide(pts: List<LL>): List<LL> = pts.indices.map { i ->
        val w = minOf(7, i, pts.size - 1 - i)
        var a = 0.0; var b = 0.0; var n = 0.0
        for (k in -w..w) { val f = (w + 1 - Math.abs(k)).toDouble(); a += pts[i + k].lat * f; b += pts[i + k].lon * f; n += f }
        LL(a / n, b / n)
    }

    private fun ease(f: Double): Double { val g = f.coerceIn(0.0, 1.0); return g * g * (3 - 2 * g) }

    /** [v] evened out over 15 m each way, so the line glides where the number of lanes changes. The ends stay. */
    private fun even(at: DoubleArray, v: DoubleArray): DoubleArray = DoubleArray(v.size) { i ->
        val w = minOf(15.0, at[i] - at[0], at[at.size - 1] - at[i])
        var sum = 0.0; var n = 0; var j = i
        while (j > 0 && at[i] - at[j - 1] <= w + 0.01) j--
        while (j < v.size && at[j] - at[i] <= w + 0.01) { sum += v[j]; n++; j++ }
        sum / n
    }
}
