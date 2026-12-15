package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Flyovers and underpasses: where the road splits into one that climbs (or dips) and one that stays level, which one is yours and
 * which side it's on. The route services say "keep left" but not that left goes up, so the level comes from the map's own road
 * data (TomTom's and Mapbox's maps mark each road as bridge or tunnel with a level number; OpenStreetMap as backup), compared
 * between your road and the others beside it just after the split.
 */
object Levels {
    /** A piece of road near the route: [level] above 0 raised (bridge, flyover), below 0 sunk (tunnel, underpass), 0 on the ground. */
    class Road(val g: List<LL>, val level: Int)

    /** [CROSS_UNDER]: a turn just after passing under a flyover (onto the road along its far side); [TURN_UNDER]: a turn onto a road
     *  that passes under a flyover right after the corner. Both at a real turn, not a fork. */
    /** [CONTINUE_UP]: your own road climbs onto the flyover where the route has no fork (a road stays on the ground beside it):
     *  no side to keep, just stay on it. */
    enum class Kind { CLIMB, STAY_BELOW, COME_DOWN, STAY_UP, UNDERPASS, STAY_ABOVE, CROSS_UNDER, TURN_UNDER, CONTINUE_UP }

    /**
     * The split at [off] m along the route: keep [left] (or right) for [kind]. [deck] is the raised (or sunk) road after the
     * split with its height above the ground at each point (m), for the 3D map; [deckMine] when it's your road. [many]: under two
     * flyovers or more (going different ways), for [Kind.CROSS_UNDER] and [Kind.TURN_UNDER].
     */
    data class Split(val off: Double, val left: Boolean, val kind: Kind, val deck: List<Pair<LL, Double>> = emptyList(), val deckMine: Boolean = false,
        val many: Boolean = false)

    /** The words on the card and in the voice; the part in [brackets] is the action, shown highlighted. */
    fun phrase(kind: Kind, left: Boolean, many: Boolean = false): String = when (kind) {
        Kind.CLIMB -> if (left) "Keep left and [climb] the flyover" else "Keep right and [climb] the flyover"
        Kind.STAY_BELOW -> if (left) "Keep left and [stay below] the flyover" else "Keep right and [stay below] the flyover"
        Kind.COME_DOWN -> if (left) "Keep left and [come down] the ramp" else "Keep right and [come down] the ramp"
        Kind.STAY_UP -> if (left) "Keep left and [stay up] on the flyover" else "Keep right and [stay up] on the flyover"
        Kind.UNDERPASS -> if (left) "Keep left and [take] the underpass" else "Keep right and [take] the underpass"
        Kind.STAY_ABOVE -> if (left) "Keep left and [stay above] the underpass" else "Keep right and [stay above] the underpass"
        Kind.CONTINUE_UP -> "[Continue] onto the flyover"
        Kind.CROSS_UNDER -> when {
            many -> if (left) "[Pass under] the flyovers, then turn left" else "[Pass under] the flyovers, then turn right"
            else -> if (left) "[Pass under] the flyover, then turn left" else "[Pass under] the flyover, then turn right"
        }
        Kind.TURN_UNDER -> when {
            many -> if (left) "Turn left and [pass under] the flyovers" else "Turn right and [pass under] the flyovers"
            else -> if (left) "Turn left and [pass under] the flyover" else "Turn right and [pass under] the flyover"
        }
    }

    /** [phrase] translated, still with its [brackets] (for the card, which highlights that part). */
    fun marked(kind: Kind, left: Boolean, many: Boolean = false): String = L.t(phrase(kind, left, many))

    /** [phrase] translated, for speaking (no brackets). */
    fun spoken(kind: Kind, left: Boolean, many: Boolean = false): String = marked(kind, left, many).replace("[", "").replace("]", "")

    /**
     * A road's level from what a map says about it: TomTom (bridge, tunnel, z_level), Mapbox (structure, layer) or OpenStreetMap
     * (bridge, tunnel, layer). A level number alone doesn't count (roads on an embankment or in a cutting carry one without being
     * a bridge or tunnel); it only says how high a bridge is, or how deep a tunnel.
     */
    fun levelOf(bridge: Boolean, tunnel: Boolean, layer: Int?): Int = when {
        bridge -> maxOf(1, layer ?: 1).coerceAtMost(5)
        tunnel -> minOf(-1, layer ?: -1).coerceAtLeast(-5)
        else -> 0
    }

    /** Road kinds a car can be on (both maps' names and OpenStreetMap's). */
    private val DRIVE = setOf("motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link",
        "tertiary", "tertiary_link", "street", "street_limited", "residential", "unclassified", "service", "living_street")
    fun drivable(cls: String): Boolean = cls.isEmpty() || cls in DRIVE

    // ---- the geometry ----

    /** [same]: the road runs the same way as the route (not against it, like the other carriageway of a divided road). */
    private class Sample(val off: Double, val lat: Double, val level: Int, val road: Int, val same: Boolean = true)

    /** Turns which side the other road is on into which side you keep: TomTom's and Mapbox's left/right where they say it. */
    private fun sideOf(maneuver: String): Boolean? {
        val m = maneuver.uppercase()
        return when { m.contains("LEFT") -> true; m.contains("RIGHT") -> false; else -> null }
    }

    /** A real turn (left, right, sharp or U-turn), not a fork: you leave the road at a corner rather than take one of two branches. */
    fun isTurn(maneuver: String): Boolean {
        val m = maneuver.uppercase()
        if (m.contains("SLIGHT") || m.startsWith("KEEP") || m.startsWith("BEAR") || m.contains("FORK") || m.contains("RAMP") || m.contains("EXIT")) return false
        return m.contains("TURN") || m.contains("SHARP") || m.contains("UTURN") || m.contains("U_TURN")
    }

    /** Manoeuvres where the road splits (keep, fork, slip roads, exits): a choice of branch. */
    fun isSplit(maneuver: String): Boolean {
        val m = maneuver.uppercase()
        return m.startsWith("KEEP") || m.startsWith("BEAR") || m.contains("FORK") || m.contains("EXIT") || m.contains("RAMP") ||
            m.contains("SLIGHT") || m.startsWith("ENTER") || m.startsWith("SWITCH") || m == "STRAIGHT"
    }

    /**
     * Every road point in [roads] projected onto the route between [from] and [to] m: how far along, how far to the side (m, left
     * positive) and its level. Only roads running along the route (either way), not ones crossing it.
     */
    private fun project(r: Route, roads: List<Road>, from: Double, to: Double): List<Sample> {
        val pts = r.pts; val cum = r.cum
        if (pts.size < 2) return emptyList()
        var i0 = 0
        while (i0 < pts.size - 2 && cum[i0 + 1] < from - 60.0) i0++
        var i1 = i0
        while (i1 < pts.size - 1 && cum[i1] < to + 60.0) i1++
        if (i1 <= i0) return emptyList()
        val ref = pts[i0]
        val kx = cos(Math.toRadians(ref.lat)).coerceAtLeast(0.2) * 111320.0; val ky = 110574.0
        fun x(p: LL) = (p.lon - ref.lon) * kx
        fun y(p: LL) = (p.lat - ref.lat) * ky
        val out = ArrayList<Sample>()
        for ((ri, road) in roads.withIndex()) {
            val g = road.g
            // (cut into pieces of about 8 m, so a long straight piece of road isn't just its two ends)
            val qs = ArrayList<Triple<Double, Double, Double>>()   // x, y, the road's own bearing (radians; NaN for a single point)
            if (g.size == 1) qs += Triple(x(g[0]), y(g[0]), Double.NaN)
            for (k in 0 until g.size - 1) {
                val ax = x(g[k]); val ay = y(g[k]); val bx = x(g[k + 1]); val by = y(g[k + 1])
                val len = hypot(bx - ax, by - ay)
                val n = (len / 8.0).toInt().coerceIn(1, 60)
                val brg = Math.atan2(by - ay, bx - ax)
                for (s in 0..n) { val t = s.toDouble() / n; qs += Triple(ax + (bx - ax) * t, ay + (by - ay) * t, brg) }
            }
            for ((qx, qy, qb) in qs) {
                var best = Double.MAX_VALUE; var bOff = 0.0; var bLat = 0.0; var bBrg = 0.0
                for (i in i0 until i1) {
                    val ax = x(pts[i]); val ay = y(pts[i]); val bx = x(pts[i + 1]); val by = y(pts[i + 1])
                    val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
                    if (l2 < 0.01) continue
                    val t = (((qx - ax) * dx + (qy - ay) * dy) / l2).coerceIn(0.0, 1.0)
                    val px = ax + dx * t; val py = ay + dy * t
                    val d = hypot(qx - px, qy - py)
                    if (d < best) { best = d; bOff = cum[i] + t * (cum[i + 1] - cum[i]); bLat = (dx * (qy - ay) - dy * (qx - ax)) / Math.sqrt(l2); bBrg = Math.atan2(dy, dx) }
                }
                if (best > 80.0 || bOff < from || bOff > to) continue
                var same = true
                if (!qb.isNaN()) {
                    var dd = abs(qb - bBrg) % (2 * Math.PI); if (dd > Math.PI) dd = 2 * Math.PI - dd
                    // (along the route, either way: not a road crossing it)
                    if (dd > Math.toRadians(45.0) && dd < Math.toRadians(135.0)) continue
                    same = dd <= Math.toRadians(45.0)
                }
                out += Sample(bOff, bLat, road.level, ri, same)
            }
        }
        return out
    }

    private const val BUCKET = 15.0
    private const val ON_ROUTE = 7.0
    private const val BESIDE_MIN = 9.0
    private const val BESIDE_MAX = 70.0
    /** How far before the raised part a ramp starts leaving the road (m): where the split is taken to be. */
    private const val RAMP = 70.0

    /**
     * The first level choice between [from] and [to] m along [r], from the road pieces [roads] (the map's, or OpenStreetMap's) and
     * the route's own bridges and tunnels: null when there's none (one road only, or nothing known). Pure, for the unit tests.
     */
    fun find(r: Route, roads: List<Road>, from: Double, to: Double): Split? {
        val a = maxOf(0.0, from - 120.0); val b = minOf(r.len, to + 350.0)
        if (b - a < 100.0) return null
        val ss = project(r, roads, a, b)
        val n = ((b - a) / BUCKET).toInt() + 1
        // your road's level, bucket by bucket: the nearest road piece on the route line; else the route's own bridges and tunnels
        val prof = arrayOfNulls<Int>(n)
        val near = DoubleArray(n) { Double.MAX_VALUE }
        for (s in ss) {
            val k = ((s.off - a) / BUCKET).toInt().coerceIn(0, n - 1)
            // (a piece running against the route, like the other carriageway of an elevated road, only counts when nothing else is there)
            val score = abs(s.lat) + if (s.same) 0.0 else ON_ROUTE
            if (abs(s.lat) <= ON_ROUTE && score < near[k]) { near[k] = score; prof[k] = s.level }
        }
        // (OpenStreetMap's bridges along the route are matched loosely: a flyover running right beside a service road gets put on
        // the route too. Where the map shows the raised road a few metres to the side and nothing on the route itself, you're
        // beside it, not on it)
        val besideRaised = BooleanArray(n)
        for (s in ss) if (s.level != 0 && abs(s.lat) > ON_ROUTE && abs(s.lat) <= 25.0) besideRaised[((s.off - a) / BUCKET).toInt().coerceIn(0, n - 1)] = true
        for (k in 0 until n) if (prof[k] == null && !besideRaised[k]) {
            val o = a + (k + 0.5) * BUCKET
            prof[k] = r.grades.firstOrNull { o >= it.off && o <= it.end }?.let { if (it.kind == RoadData.OVERPASS) 1 else -1 }
        }
        // (gaps: the level carries on from before)
        var last = 0
        val lv = IntArray(n) { k -> (prof[k] ?: last).also { last = it } }
        // the other levels beside you, bucket by bucket (left and right kept apart): level -> samples
        fun besideAt(k: Int): List<Sample> = ss.filter { val kk = ((it.off - a) / BUCKET).toInt(); kk == k && abs(it.lat) in BESIDE_MIN..BESIDE_MAX }
        val bucketsBeside = Array(n) { besideAt(it) }
        fun offOf(k: Int) = a + (k + 0.5) * BUCKET
        fun stepNear(o: Double): Step? = r.steps.filter { isSplit(it.maneuver) && it.off in (o - 260.0)..(o + 40.0) }.minByOrNull { abs(it.off - (o - RAMP)) }
        // (any left or right the route service gives just before the change, turns included: the side never goes against it)
        fun turnNear(o: Double): Step? = r.steps.filter { sideOf(it.maneuver) != null && it.off in (o - RAMP - 60.0)..(o + 20.0) }.minByOrNull { abs(it.off - (o - RAMP)) }
        // The roads that carry on at [level] from where yours changes: running your way, leaving from right beside your road (within
        // 25 m of it near the change) and staying on one side. Roads merely nearby (service roads both sides of a flyover, side
        // streets, the other carriageway) don't count. The side they're on (true for left), or null when none, or both sides.
        fun branchSide(k: Int, level: Int): Boolean? {
            val oChange = offOf(k)
            val byRoad = (maxOf(0, k - 4) until minOf(n, k + 12)).flatMap { bucketsBeside[it] }.filter { it.level == level && it.same }.groupBy { it.road }
            val sides = HashSet<Boolean>()
            for ((_, sm) in byRoad) {
                if (sm.size < 3) continue
                val left = sm[0].lat > 0
                if (sm.any { (it.lat > 0) != left }) continue
                if (sm.none { abs(it.lat) <= 25.0 && abs(it.off - oChange) <= 90.0 }) continue
                sides += left
            }
            return sides.singleOrNull()
        }

        val kFrom = ((from - a) / BUCKET).toInt().coerceIn(0, n - 1)
        val kTo = ((to - a) / BUCKET).toInt().coerceIn(0, n - 1)
        for (k in maxOf(kFrom, 4)..minOf(kTo + (RAMP / BUCKET).toInt() + 6, n - 1)) {
            val before = lv[k - 1]
            // (a change has to hold for 3 buckets, 45 m: a short bit of bridge over a canal isn't a flyover)
            val now = lv[k]
            val holds = now != before && (k + 2 < n) && lv[k + 1] == now && lv[k + 2] == now
            if (holds) {
                // your road climbs or dips: there's a choice only if another road carries on at the old level beside you, or the route
                // service has a split there
                val o = offOf(k)
                val step = stepNear(o)
                val stayLeft = branchSide(k, before)
                if (step == null && stayLeft == null) continue
                val kind = when {
                    now > before && now > 0 && before >= 0 -> Kind.CLIMB
                    now < before && before > 0 -> Kind.COME_DOWN
                    now < before && now < 0 -> Kind.UNDERPASS
                    else -> continue
                }
                // (you keep to the side away from the road that stays)
                val turn = step ?: turnNear(o)
                val left = turn?.let { sideOf(it.maneuver) } ?: stayLeft?.let { !it } ?: continue
                val at = turn?.off ?: (o - RAMP)
                if (at < from - 1.0 || at > to) continue
                // (your road itself climbs and the route gives no fork or turn there: "keep right" with nothing on the right, only a
                // road staying down on the left, was confusing; you just carry on up)
                val k2 = if (kind == Kind.CLIMB && turn == null) Kind.CONTINUE_UP else kind
                return Split(at, left, k2, deckOf(r, null, at, now, before), deckMine = now != 0)
            }
            // another level starts beside you while yours stays (a flyover rising beside your road): it must start here (not there
            // already in the 90 m before), on the same side all along
            val others = bucketsBeside[k].filter { it.level != now && it.level != 0 && it.same }
            if (others.size >= 2 && (k + 3 < n)) {
                val lvl = others.groupingBy { it.level }.eachCount().maxByOrNull { it.value }!!.key
                val ahead = (k until minOf(n, k + 6)).flatMap { bucketsBeside[it] }.filter { it.level == lvl && it.same }
                val earlier = (maxOf(0, k - 6) until k).flatMap { bucketsBeside[it] }.filter { it.level == lvl }
                if (ahead.size < 5 || earlier.isNotEmpty()) continue
                // (the other road has to leave from yours, its start right beside you: a bridge on a street running alongside 25 m
                // away isn't a branch you could take)
                if (ahead.filter { it.off < offOf(k) + 2 * BUCKET }.none { abs(it.lat) <= 15.0 }) continue
                // (just round a corner: a flyover beside the road you've turned onto was there before the corner too, out of sight
                // along the road you came from; it isn't starting here. A turn under a flyover isn't a fork either)
                if (r.steps.any { isTurn(it.maneuver) && it.off in (offOf(k) - 150.0)..(offOf(k) + 30.0) }) continue
                // (your own road has to stay at its level past where the other one has risen: when yours climbs too, it's the same
                // flyover, its lanes drawn apart, not a choice)
                if ((k until minOf(n, k + 12)).any { lv[it] != now }) continue
                val otherLeft = ahead.sumOf { it.lat } > 0
                if (ahead.any { (it.lat > 0) != otherLeft }) continue
                val kind = when {
                    now == 0 && lvl > 0 -> Kind.STAY_BELOW
                    now == 0 && lvl < 0 -> Kind.STAY_ABOVE
                    now > 0 && lvl < now -> Kind.STAY_UP
                    else -> continue
                }
                val o = offOf(k)
                val step = stepNear(o)
                // (staying up while a ramp goes down: only where the route service has the split, as there are roads on the ground
                // under an elevated road all along)
                if (kind == Kind.STAY_UP && step == null) continue
                val turn = step ?: turnNear(o)
                val left = turn?.let { sideOf(it.maneuver) } ?: !otherLeft
                val at = turn?.off ?: (o - RAMP)
                if (at < from - 1.0 || at > to) continue
                val road = ahead.groupingBy { it.road }.eachCount().maxByOrNull { it.value }!!.key
                return Split(at, left, kind, deckOf(r, roads[road], at, lvl, now), deckMine = false)
            }
        }
        return null
    }

    /**
     * A flyover at a turn between [from] and [to] m: a raised road crossing your way in the 100 m before a left or right turn (you
     * pass under it, then turn, usually onto the road along its far side), or in the 80 m after it (you turn and pass under it).
     * Your own road has to be on the ground there. Null when there's none. Pure, for the unit tests.
     */
    fun turnUnder(r: Route, roads: List<Road>, from: Double, to: Double): Split? {
        val pts = r.pts; val cum = r.cum
        if (pts.size < 2) return null
        val raised = roads.filter { it.level > 0 && it.g.size >= 2 }
        if (raised.isEmpty()) return null
        for (st in r.steps) {
            if (st.off < from - 1.0 || st.off > to) continue
            if (!isTurn(st.maneuver)) continue
            val m = st.maneuver.uppercase()
            if (m.contains("UTURN") || m.contains("U_TURN")) continue
            val left = sideOf(m) ?: continue
            // (you're on the ground at the corner: not turning off on top of a flyover)
            if (r.grades.any { it.kind == RoadData.OVERPASS && st.off >= it.off - 20.0 && st.off <= it.end + 20.0 }) continue
            var i0 = 0
            while (i0 < pts.size - 2 && cum[i0 + 1] < st.off - 100.0) i0++
            var i1 = i0
            while (i1 < pts.size - 1 && cum[i1] < st.off + 80.0) i1++
            if (i1 <= i0) continue
            val ref = pts[i0]
            val kx = cos(Math.toRadians(ref.lat)).coerceAtLeast(0.2) * 111320.0; val ky = 110574.0
            fun x(p: LL) = (p.lon - ref.lon) * kx
            fun y(p: LL) = (p.lat - ref.lat) * ky
            // the way you're heading well before the turn and well after it (metres east, north)
            fun at(o: Double): Pair<Double, Double> {
                var j = 0
                while (j < pts.size - 2 && cum[j + 1] < o) j++
                val seg = (cum[j + 1] - cum[j]).coerceAtLeast(1e-6)
                val t = ((o - cum[j]) / seg).coerceIn(0.0, 1.0)
                val p = pts[j]; val q = pts[j + 1]
                return (x(p) + (x(q) - x(p)) * t) to (y(p) + (y(q) - y(p)) * t)
            }
            fun dir(o1: Double, o2: Double): Double { val a1 = at(o1); val a2 = at(o2); return Math.toDegrees(Math.atan2(a2.second - a1.second, a2.first - a1.first)) }
            fun diff(a: Double, b: Double): Double { var d = abs(a - b) % 360.0; if (d > 180.0) d = 360.0 - d; return d }
            val inDir = dir(st.off - 110.0, st.off - 50.0)
            val outDir = dir(st.off + 50.0, st.off + 110.0)
            // where raised roads cross your way: how far along, and which way the raised road runs (0..180 degrees)
            val before = ArrayList<Double>(); val after = ArrayList<Double>()
            var onTop = false
            for (rd in raised) for (k in 0 until rd.g.size - 1) {
                val ax = x(rd.g[k]); val ay = y(rd.g[k]); val bx = x(rd.g[k + 1]); val by = y(rd.g[k + 1])
                val ex = bx - ax; val ey = by - ay
                if (ex * ex + ey * ey < 0.25) continue
                for (i in i0 until i1) {
                    val cx = x(pts[i]); val cy = y(pts[i]); val dx = x(pts[i + 1]) - cx; val dy = y(pts[i + 1]) - cy
                    val den = ex * dy - ey * dx
                    val l1 = hypot(ex, ey); val l2 = hypot(dx, dy)
                    if (l2 < 0.5) continue
                    // (a raised road right on top of yours at the corner, running along it: you're on it, or it's the same road)
                    val sin = abs(den) / (l1 * l2)
                    if (sin < 0.5) {
                        val t = (((cx - ax) * ex + (cy - ay) * ey) / (l1 * l1))
                        if (t in 0.0..1.0 && abs((cx - ax) * ey - (cy - ay) * ex) / l1 < 5.0 && abs(cum[i] - st.off) < 25.0) onTop = true
                        continue
                    }
                    // (crossing at 30 degrees or more)
                    val u = ((cx - ax) * dy - (cy - ay) * dx) / den
                    val v = ((cx - ax) * ey - (cy - ay) * ex) / den
                    if (u < 0.0 || u > 1.0 || v < 0.0 || v > 1.0) continue
                    val off = cum[i] + v * (cum[i + 1] - cum[i])
                    var brg = Math.toDegrees(Math.atan2(ey, ex)); brg = ((brg % 180.0) + 180.0) % 180.0
                    if (off < st.off - 100.0 || off > st.off + 80.0) continue
                    // before or after the turn: by which way you're heading where you pass under, not by where the turn's point is put
                    // (Mapbox puts it in the middle of a big junction, so a flyover you pass right under before turning counted as after:
                    // "turn right and pass under" where you pass under all of it and then turn)
                    val here = Math.toDegrees(Math.atan2(dy, dx))
                    val stillStraight = diff(here, inDir) + 10.0 < diff(here, outDir)
                    when {
                        off < st.off - 8.0 || stillStraight -> before += brg
                        else -> after += brg
                    }
                }
            }
            if (onTop) continue
            val kind = when { before.isNotEmpty() -> Kind.CROSS_UNDER; after.isNotEmpty() -> Kind.TURN_UNDER; else -> continue }
            // (two flyovers or more: running different ways, not the two carriageways of one)
            val all = before + after
            val many = all.any { a -> all.any { b -> var d = abs(a - b) % 180.0; if (d > 90.0) d = 180.0 - d; d > 30.0 } }
            return Split(st.off, left, kind, many = many)
        }
        return null
    }

    /**
     * The raised (or sunk) road after a split for the 3D map, as points with their height (m): your own route line when it's yours
     * ([other] null), else the other road. Rises from the ground over the ramp to about 6 m (or sinks to -6 m), up to 300 m on.
     */
    private fun deckOf(r: Route, other: Road?, at: Double, lvl: Int, base: Int): List<Pair<LL, Double>> {
        val top = if (lvl > base) 6.0 else -6.0
        val startH = if (base != 0 && lvl == 0) (if (base > 0) 6.0 else -6.0) else 0.0
        val endH = if (base != 0 && lvl == 0) 0.0 else top
        val out = ArrayList<Pair<LL, Double>>()
        if (other == null) {
            var o = at
            while (o <= minOf(r.len, at + 300.0)) {
                val t = ((o - at) / (RAMP + 60.0)).coerceIn(0.0, 1.0)
                out += RoadData.pointAt(r, o).first to (startH + (endH - startH) * t)
                o += 10.0
            }
        } else {
            val g = other.g
            var run = 0.0
            for ((i, p) in g.withIndex()) {
                if (i > 0) run += Geo.dist(g[i - 1], p)
                if (run > 300.0) break
                out += p to when {
                    lvl > 0 -> 6.0 * (run / 60.0).coerceIn(0.3, 1.0)
                    lvl < 0 -> -6.0 * (run / 60.0).coerceIn(0.3, 1.0)
                    // (a ramp coming down off the elevated road)
                    else -> 6.0 * (1.0 - run / 150.0).coerceIn(0.0, 1.0)
                }
            }
        }
        return out
    }
}
