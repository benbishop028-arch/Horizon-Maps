package com.headunit.launcher

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/** A bridge/overpass or tunnel/underpass stretch along a route (offsets in metres from the start). */
data class GradeSec(val off: Double, val end: Double, val kind: String)

/**
 * Consolidates road data from TomTom, Mapbox and OpenStreetMap for the same route. The selected provider's own lanes and
 * tunnels stay first; missing stretches are filled in from the other source when it has them.
 */
internal object RoadData {
    const val OVERPASS = "overpass"
    const val UNDERPASS = "underpass"

    private class Proj(val off: Double, val dist: Double, val bearing: Double)

    /**
     * "overpass" for a bridge, "underpass" for a tunnel; null for a surface road. A layer number alone doesn't count (roads in a
     * cutting or on an embankment are often given one without being a bridge or tunnel), nor does covered=yes (a canopy or arcade
     * over an open road): either turned the map to its night look on ordinary roads.
     */
    fun gradeFromTags(tags: JSONObject?): String? {
        if (tags == null) return null
        return gradeFromFields(tags.optString("bridge"), tags.optString("tunnel"), tags.optString("covered"),
            tags.optString("brunnel"), tags.optString("layer"))
    }

    /** The pure part of [gradeFromTags], kept separate for unit tests without Android's JSON classes. */
    fun gradeFromFields(bridge0: String, tunnel0: String, covered0: String, brunnel0: String, layer0: String): String? {
        val bridge = bridge0.trim().lowercase()
        if (bridge.isNotEmpty() && bridge != "no") return OVERPASS
        val tunnel = tunnel0.trim().lowercase()
        if (tunnel.isNotEmpty() && tunnel != "no") return UNDERPASS
        val brunnel = brunnel0.trim().lowercase()
        if (brunnel == "bridge" || brunnel == "overpass") return OVERPASS
        if (brunnel == "tunnel" || brunnel == "underpass") return UNDERPASS
        return null
    }

    /**
     * The route's line simplified to within [eps] metres (Douglas-Peucker), for an OpenStreetMap lookup along it: evenly spaced
     * samples were 1.7 km apart on a long trip, and the straight lines between them left the road on every bend, so bridges and
     * tunnels there were missed. Straight roads need few points; the tolerance grows if more than [maxPts] would be needed.
     */
    fun queryLine(r: Route, eps: Double = 12.0, maxPts: Int = 350): List<LL> {
        val pts = r.pts
        if (pts.size <= 2) return pts.toList()
        val kx = cos(Math.toRadians(pts[0].lat)).coerceAtLeast(0.2) * 111320.0
        val ky = 110574.0
        var e = eps
        while (true) {
            val keep = BooleanArray(pts.size); keep[0] = true; keep[pts.size - 1] = true
            val stack = ArrayList<Long>(); stack += (0L shl 32) or (pts.size - 1).toLong()
            var count = 2
            while (stack.isNotEmpty() && count <= maxPts) {
                val top = stack.removeAt(stack.size - 1)
                val i0 = (top ushr 32).toInt(); val i1 = (top and 0xffffffffL).toInt()
                if (i1 - i0 < 2) continue
                val a = pts[i0]; val b = pts[i1]
                val bx = (b.lon - a.lon) * kx; val by = (b.lat - a.lat) * ky
                val l2 = bx * bx + by * by
                var far = -1.0; var fi = -1
                for (i in i0 + 1 until i1) {
                    val px = (pts[i].lon - a.lon) * kx; val py = (pts[i].lat - a.lat) * ky
                    val t = if (l2 > 0.0) ((px * bx + py * by) / l2).coerceIn(0.0, 1.0) else 0.0
                    val d = hypot(px - bx * t, py - by * t)
                    if (d > far) { far = d; fi = i }
                }
                if (far > e && fi > 0) {
                    keep[fi] = true; count++
                    stack += (i0.toLong() shl 32) or fi.toLong(); stack += (fi.toLong() shl 32) or i1.toLong()
                }
            }
            if (count <= maxPts) return pts.filterIndexed { i, _ -> keep[i] }
            e *= 2.0
        }
    }

    /** Sample points along the route, at most [maxPts], for an OpenStreetMap lookup. */
    fun sampleRoute(r: Route, step: Double = 180.0, maxPts: Int = 120): List<LL> {
        if (r.pts.isEmpty()) return emptyList()
        if (r.len <= 0.0 || r.cum.isEmpty()) return listOf(r.pts.first())
        val n = ((r.len / step).toInt() + 1).coerceIn(2, maxPts)
        val out = ArrayList<LL>(n)
        for (i in 0 until n) {
            val off = r.len * i / (n - 1)
            out += pointAt(r, off).first
        }
        return out
    }

    internal fun pointAt(r: Route, off: Double): Pair<LL, Double> {
        if (r.pts.isEmpty()) return LL(0.0, 0.0) to 0.0
        if (r.pts.size < 2 || r.cum.size != r.pts.size) return r.pts.first() to 0.0
        var lo = 0; var hi = r.cum.lastIndex
        while (lo < hi) { val m = (lo + hi) ushr 1; if (r.cum[m] < off) lo = m + 1 else hi = m }
        val i = (lo - 1).coerceIn(0, r.pts.lastIndex - 1)
        val span = r.cum[i + 1] - r.cum[i]
        val t = if (span > 0.0) ((off - r.cum[i]) / span).coerceIn(0.0, 1.0) else 0.0
        val a = r.pts[i]; val b = r.pts[i + 1]
        val p = LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
        return p to Geo.bearing(a, b)
    }

    /**
     * The route's segments filed by square ([CELL] m), so a point is only compared with the segments near it. Looking up every
     * bridge and tunnel along a long motorway trip against every point of the route took seconds on a head unit.
     */
    internal class SegGrid(r: Route) {
        private val lat0 = r.pts.firstOrNull()?.lat ?: 0.0
        private val kx = cos(Math.toRadians(lat0)).coerceAtLeast(0.2) * 111320.0
        private val ky = 110574.0
        private val cells = HashMap<Long, IntArrayList>()

        init {
            val pts = r.pts
            for (i in 0 until pts.size - 1) {
                val a = pts[i]; val b = pts[i + 1]
                val x0 = cellOf(minOf(a.lon, b.lon) * kx); val x1 = cellOf(maxOf(a.lon, b.lon) * kx)
                val y0 = cellOf(minOf(a.lat, b.lat) * ky); val y1 = cellOf(maxOf(a.lat, b.lat) * ky)
                // (a very long straight segment is filed under every square of its box: rare, and still bounded)
                if ((x1 - x0 + 1L) * (y1 - y0 + 1L) > 400L) { for (x in x0..x1) for (y in y0..y1) if (near(a, b, x, y)) add(x, y, i) }
                else for (x in x0..x1) for (y in y0..y1) add(x, y, i)
            }
        }

        private fun cellOf(m: Double): Long = Math.floor(m / CELL).toLong()
        private fun key(x: Long, y: Long): Long = (x shl 32) xor (y and 0xffffffffL)
        private fun add(x: Long, y: Long, i: Int) { cells.getOrPut(key(x, y)) { IntArrayList() }.add(i) }
        private fun near(a: LL, b: LL, x: Long, y: Long): Boolean {
            // the square's middle within a square's diagonal of the segment
            val cx = (x + 0.5) * CELL; val cy = (y + 0.5) * CELL
            val ax = a.lon * kx - cx; val ay = a.lat * ky - cy; val bx = b.lon * kx - cx; val by = b.lat * ky - cy
            val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
            val t = if (l2 > 0.0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            return hypot(ax + dx * t, ay + dy * t) <= CELL * 1.5
        }

        /** Calls [f] with each segment index filed within [tol] m of [q] (a segment may come more than once). */
        fun forNear(q: LL, tol: Double, f: (Int) -> Unit) {
            // (a margin: the squares are measured at the route's start, and a long trip north or south stretches them a little)
            val m = tol * 1.3 + 5.0
            val x0 = cellOf(q.lon * kx - m); val x1 = cellOf(q.lon * kx + m)
            val y0 = cellOf(q.lat * ky - m); val y1 = cellOf(q.lat * ky + m)
            for (x in x0..x1) for (y in y0..y1) {
                val l = cells[key(x, y)] ?: continue
                for (k in 0 until l.size) f(l[k])
            }
        }

        companion object { const val CELL = 150.0 }
    }

    /** A growable list of ints without boxing. */
    internal class IntArrayList {
        private var a = IntArray(4)
        var size = 0
            private set
        fun add(v: Int) { if (size == a.size) a = a.copyOf(size * 2); a[size++] = v }
        operator fun get(i: Int): Int = a[i]
    }

    /** Closest point on [r] to [q], within [tol] metres: offset, distance and the route's bearing there. [grid]: [r]'s, to look near [q] only. */
    private fun project(r: Route, q: LL, tol: Double = 35.0, grid: SegGrid? = null): Proj? {
        val pts = r.pts
        if (pts.size < 2 || r.cum.size != pts.size) return null
        val kx = cos(Math.toRadians(q.lat)) * 111320.0
        val ky = 110574.0
        var best = Double.MAX_VALUE; var bestI = -1; var bestT = 0.0
        fun tryIdx(i: Int) {
            val a = pts[i]; val b = pts[i + 1]
            val ax = (a.lon - q.lon) * kx; val ay = (a.lat - q.lat) * ky
            val bx = (b.lon - q.lon) * kx; val by = (b.lat - q.lat) * ky
            if ((ax > tol && bx > tol) || (ax < -tol && bx < -tol) || (ay > tol && by > tol) || (ay < -tol && by < -tol)) return
            val dx = bx - ax; val dy = by - ay
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0.0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = hypot(ax + dx * t, ay + dy * t)
            if (d < best) { best = d; bestI = i; bestT = t }
        }
        if (grid != null) grid.forNear(q, tol) { tryIdx(it) } else for (i in 0 until pts.size - 1) tryIdx(i)
        if (bestI < 0 || best > tol) return null
        val a = pts[bestI]; val b = pts[bestI + 1]
        val span = r.cum[bestI + 1] - r.cum[bestI]
        return Proj(r.cum[bestI] + span * bestT, best, Geo.bearing(a, b))
    }

    /** Closest point on [r] to [q] within [tol] m: its offset along [r] and [r]'s bearing there; null when none. */
    internal fun projectOff(r: Route, q: LL, tol: Double, grid: SegGrid? = null): Pair<Double, Double>? =
        project(r, q, tol, grid)?.let { it.off to it.bearing }

    private fun bearingDiff(a: Double, b: Double): Double = abs(((a - b + 540.0) % 360.0) - 180.0)
    private fun aligned(a: Double, b: Double): Boolean { val d = bearingDiff(a, b); return d <= 35.0 || d >= 145.0 }

    /** The stretch of a route covered by an OpenStreetMap road way, when the way runs along the route (not a crossing road). */
    fun waySection(r: Route, way: Overpass.Way, kind: String, tol: Double = WAY_TOL, grid: SegGrid? = null): GradeSec? = waySection(r, way.g, kind, tol, grid)

    /**
     * How close (m) an OpenStreetMap road has to run to the route to be taken as the route's own road. 30 m took in a tunnel or
     * flyover running alongside (the surface road next to an underpass got marked as a tunnel); a road's line and the route's
     * line for the same road are within a few metres.
     */
    private const val WAY_TOL = 12.0

    /** Pure geometry part of [waySection], for a road's point list. */
    fun waySection(r: Route, g: List<LL>, kind: String, tol: Double = WAY_TOL, grid: SegGrid? = null): GradeSec? {
        if (g.size < 2) return null
        var minOff = Double.MAX_VALUE; var maxOff = -Double.MAX_VALUE
        for (i in 0 until g.size - 1) {
            val a = g[i]; val b = g[i + 1]
            val wb = Geo.bearing(a, b)
            val pieces = if (Geo.dist(a, b) > 18.0) ((Geo.dist(a, b) / 18.0).toInt() + 1).coerceAtMost(8) else 1
            for (k in 0..pieces) {
                val t = if (pieces == 0) 0.0 else k.toDouble() / pieces
                val q = LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                val p = project(r, q, tol, grid) ?: continue
                if (!aligned(wb, p.bearing)) continue
                if (p.off < minOff) minOff = p.off
                if (p.off > maxOff) maxOff = p.off
            }
        }
        if (minOff == Double.MAX_VALUE || maxOff - minOff < 15.0) return null
        return GradeSec(minOff.coerceAtLeast(0.0), maxOff.coerceAtMost(r.len), kind)
    }

    private fun mapSection(target: Route, other: Route, off0: Double, end0: Double, tol: Double = 40.0, grid: SegGrid? = null): GradeSec? {
        val a = off0.coerceIn(0.0, other.len); val b = end0.coerceIn(0.0, other.len)
        if (b - a < 8.0) return null
        var minOff = Double.MAX_VALUE; var maxOff = -Double.MAX_VALUE
        val samples = 5
        for (i in 0 until samples) {
            val (q, qb) = pointAt(other, a + (b - a) * i / (samples - 1))
            val p = project(target, q, tol, grid) ?: return null
            if (!aligned(qb, p.bearing)) return null
            if (p.off < minOff) minOff = p.off
            if (p.off > maxOff) maxOff = p.off
        }
        // the two routes must run the same way here (not an opposite carriageway)
        if (samples >= 2) {
            val (q0, _) = pointAt(other, a); val (q1, _) = pointAt(other, b)
            val p0 = project(target, q0, tol, grid) ?: return null; val p1 = project(target, q1, tol, grid) ?: return null
            if (p1.off - p0.off <= 0.0) return null
        }
        if (maxOff - minOff < 8.0) return null
        return GradeSec(minOff.coerceAtLeast(0.0), maxOff.coerceAtMost(target.len), "")
    }

    /** Adds bridge/tunnel stretches from OSM ways to [r], keeping the provider's own data first. Returns true when changed. */
    fun applyWays(r: Route, ways: List<Overpass.Way>): Boolean {
        if (ways.isEmpty()) return false
        val incoming = ArrayList<GradeSec>()
        val grid = SegGrid(r)
        // (all of them, beside the route too: a flyover rising beside your road is how a split between levels is told)
        r.levelRoads = ways.mapNotNull { w ->
            val kind = gradeFromTags(w.tags) ?: return@mapNotNull null
            Levels.Road(w.g, Levels.levelOf(kind == OVERPASS, kind == UNDERPASS, w.tags.optString("layer").trim().toIntOrNull()))
        }
        for (w in ways) {
            val kind = gradeFromTags(w.tags) ?: continue
            waySection(r, w, kind, grid = grid)?.let { incoming += it }
        }
        return mergeGrades(r, incoming)
    }

    /** Merges [incoming] into [r], preferring sections already there when they overlap an opposite kind. */
    fun mergeGrades(r: Route, incoming: List<GradeSec>): Boolean {
        if (incoming.isEmpty()) return false
        val cur = r.grades.toMutableList()
        var changed = false
        for (g in incoming.sortedBy { it.off }) {
            if (g.end - g.off < 8.0) continue
            var overlappedOpposite = false
            var mergedStart = g.off; var mergedEnd = g.end
            val keep = ArrayList<GradeSec>()
            for (old in cur) {
                val overlap = minOf(old.end, mergedEnd) - maxOf(old.off, mergedStart)
                if (overlap > 3.0) {
                    if (old.kind != g.kind) { overlappedOpposite = true; break }
                    mergedStart = minOf(mergedStart, old.off); mergedEnd = maxOf(mergedEnd, old.end)
                } else keep += old
            }
            if (overlappedOpposite) continue
            val merged = GradeSec(mergedStart, mergedEnd, g.kind)
            if (keep.size == cur.size && cur.any { it.kind == merged.kind && abs(it.off - merged.off) < 0.5 && abs(it.end - merged.end) < 0.5 }) continue
            keep += merged; keep.sortBy { it.off }
            cur.clear(); cur.addAll(keep)
            changed = true
        }
        if (changed) r.grades = cur
        if (changed) syncTunnels(r)
        return changed
    }

    /** Makes sure tunnels known from a provider or OSM are also in [Route.tunnels] (used for dead reckoning and tunnel night). */
    fun syncTunnels(r: Route) {
        val extra = r.grades.filter { it.kind == UNDERPASS }.map { it.off to it.end }
        if (extra.isEmpty()) return
        val all = (r.tunnels + extra).sortedBy { it.first }
        val merged = ArrayList<Pair<Double, Double>>()
        for (t in all) {
            val last = merged.lastOrNull()
            if (last != null && t.first <= last.second + 5.0) merged[merged.size - 1] = last.first to maxOf(last.second, t.second)
            else merged += t
        }
        if (merged != r.tunnels) r.tunnels = merged
    }

    private fun mergeLanes(target: Route, other: Route) {
        val add = ArrayList<LaneSec>()
        for (sec in other.lanes) {
            if (sec.lanes.isEmpty() || sec.end - sec.off < 5.0) continue
            val mapped = mapSection(target, other, sec.off, sec.end) ?: continue
            // lane advice says which lanes lead to *that* route's next turn: only borrow it where both routes carry on the same way
            // after the junction (the approach to where two routes split is shared, and the other route's lanes pointed the wrong way)
            if (!continuesTogether(target, other, sec.end)) continue
            // keep the selected route's own lane section when it already covers this approach
            val existing = target.lanes.any { old ->
                val overlap = minOf(old.end, mapped.end) - maxOf(old.off, mapped.off)
                overlap > maxOf(4.0, minOf(old.end - old.off, mapped.end - mapped.off) * 0.45)
            }
            if (existing) continue
            add += LaneSec(mapped.off, mapped.end, sec.lanes, sec.src.ifBlank { other.from })
        }
        // (under the route's lock: lanes from OpenStreetMap can be added to it at the same moment on another thread)
        if (add.isNotEmpty()) synchronized(target) { target.lanes = (target.lanes + add).sortedBy { it.off } }
    }

    /** [other] and [target] still run along the same road a little after [off] on [other] (or one of them ends first). */
    private fun continuesTogether(target: Route, other: Route, off: Double): Boolean {
        for (d in doubleArrayOf(60.0, 120.0)) {
            val o = off + d
            if (o > other.len - 1.0) return true
            val (q, qb) = pointAt(other, o)
            val p = project(target, q, 15.0) ?: return false
            if (bearingDiff(qb, p.bearing) > 35.0) return false
        }
        return true
    }

    /**
     * Fills missing lanes, tunnels and bridge/tunnel stretches of [target] from [other] (the other provider's route for the
     * same trip). The selected route's own data is never overwritten.
     */
    fun consolidate(target: Route, other: Route, traffic: Boolean = true) {
        if (target === other || target.pts.size < 2 || other.pts.size < 2) return
        mergeLanes(target, other)
        val incoming = ArrayList<GradeSec>()
        for ((a, b) in other.tunnels) mapSection(target, other, a, b)?.let { incoming += it.copy(kind = UNDERPASS) }
        for (g in other.grades) mapSection(target, other, g.off, g.end)?.let { incoming += it.copy(kind = g.kind) }
        mergeGrades(target, incoming)
        syncTunnels(target)
        // (not for a route already being driven: its time is the live one, and the other service's would make it jump)
        try { mergeLimits(target, other) } catch (e: Exception) { }
        if (traffic) mergeTraffic(target, other)
    }

    /**
     * Speed limits for the stretches of [target] that have none, from [other] (the other service's route along the same road).
     * Mapbox's limits are missing on many roads, and TomTom's for the same road were already there unused. [target]'s own are
     * never replaced.
     */
    fun mergeLimits(target: Route, other: Route) {
        if (other.limits.isEmpty()) return
        val have = target.limits.sortedBy { it.off }
        val add = ArrayList<LimitSec>()
        val grid = SegGrid(target)
        for (l in other.limits) {
            if (l.ms < 2.0 || l.end - l.off < 20.0) continue
            // (in pieces of 400 m at most: a long stretch is only mapped where the two routes really share it)
            var a = l.off
            while (a < l.end - 10.0) {
                val b = minOf(l.end, a + 400.0)
                val m = mapSection(target, other, a, b, 25.0, grid)
                a = b
                if (m == null) continue
                // the parts of it that [target] has no limit for
                var x = m.off
                for (h in have) {
                    if (h.end <= x) continue
                    if (h.off >= m.end) break
                    if (h.off - x >= 30.0) add += LimitSec(x, h.off, l.ms)
                    x = maxOf(x, h.end)
                    if (x >= m.end) break
                }
                if (m.end - x >= 30.0) add += LimitSec(x, m.end, l.ms)
            }
        }
        if (add.isEmpty()) return
        // (joined where pieces with the same limit touch)
        val all = (have + add).sortedBy { it.off }
        val out = ArrayList<LimitSec>()
        for (l in all) {
            val p = out.lastOrNull()
            if (p != null && abs(p.ms - l.ms) < 0.1 && l.off - p.end < 1.0) out[out.size - 1] = LimitSec(p.off, maxOf(p.end, l.end), p.ms) else out += l
        }
        target.limits = out
    }


    /**
     * The route has no lane data for a good share of its turns (at least two, and a third of them): worth asking the other
     * service for its lanes. Turns on small roads often have none from anyone, hence not "any turn without".
     */
    fun missingLanes(r: Route): Boolean {
        var turns = 0; var missing = 0
        val secs = r.lanes
        for (s in r.steps) {
            if (!Lanes.isTurn(s.maneuver)) continue
            turns++
            if (secs.none { it.end > s.off - 250.0 && it.end < s.off + 200.0 }) missing++
        }
        return missing >= 2 && missing * 3 >= turns
    }

    /** The share (0..1) of [target] that [other] runs along (within 40 m, the same way), from up to 30 points along it. */
    fun coverage(target: Route, other: Route): Double {
        if (target.pts.size < 2 || other.pts.size < 2 || target.len <= 0.0) return 0.0
        val pts = sampleRoute(target, step = 200.0, maxPts = 30)
        if (pts.size < 2) return 0.0
        var near = 0
        for (i in pts.indices) {
            val off = target.len * i / (pts.size - 1)
            val (q, qb) = pointAt(target, off)
            val p = project(other, q, 40.0) ?: continue
            if (bearingDiff(qb, p.bearing) <= 60.0) near++
        }
        return near.toDouble() / pts.size
    }

    /** Fuses traffic delays/severity from both providers, keeping fresh data and preferring the selected route provider. */
    /** The worst traffic level on [r] between [a] and [b] (1 when the route has no levels). */
    private fun sevOn(r: Route, a: Double, b: Double): Int {
        if (r.sev.isEmpty() || r.cum.size < 2) return 1
        var mx = 0
        for (i in r.sev.indices) {
            if (i + 1 >= r.cum.size) break
            val mid = (r.cum[i] + r.cum[i + 1]) / 2.0
            if (mid >= a && mid <= b && r.sev[i] > mx) mx = r.sev[i]
        }
        return mx.coerceAtLeast(1)
    }

    /** Keeps the route service's own traffic (its delays, time and delay) before anyone else's is added, so it can stay first. */
    fun keepOwn(r: Route) {
        if (r.ownDelays != null) return
        r.ownDelays = r.delays; r.ownTime = r.time; r.ownDelay = r.delay
    }

    /** [r]'s own delay stretches (the route service's, as last refreshed). */
    fun ownDelays(r: Route): List<DelaySeg> = r.ownDelays ?: r.delays

    /**
     * [other]'s traffic answer (its own service's), moved onto [target] where the two run along the same road: the stretches of
     * [target] it covers, and its delays on them. Null when they share no road.
     */
    fun mappedTraffic(target: Route, other: Route, atMs: Long = other.fetchedAtMs): TrafficAnswer? {
        if (target.pts.size < 2 || other.pts.size < 2) return null
        val src = other.from.ifBlank { "route" }
        val grid = SegGrid(target)
        // the road the two share, in pieces of 300 m (joined up where they touch)
        val covers = ArrayList<Pair<Double, Double>>()
        var a = other.ownFrom.coerceIn(0.0, other.len)
        while (a < other.len - 10.0) {
            val b = minOf(other.len, a + 300.0)
            val m = mapSection(target, other, a, b, 25.0, grid)
            a = b
            if (m == null) continue
            val last = covers.lastOrNull()
            if (last != null && m.off - last.second < 30.0) covers[covers.size - 1] = last.first to maxOf(last.second, m.end) else covers += m.off to m.end
        }
        if (covers.isEmpty()) return null
        val parts = ArrayList<TrafficObs>()
        for (d in ownDelays(other)) {
            if (d.end <= d.off) continue
            val m = mapSection(target, other, d.off, d.end, grid = grid) ?: continue
            parts += TrafficObs(m.off, m.end, sevOn(other, d.off, d.end), d.secs, src, atMs)
        }
        return TrafficAnswer(src, atMs, covers, parts)
    }

    /**
     * Adds another source's answer about [r]'s traffic (replacing what that source said before) and works the traffic out again:
     * on each stretch the newest answer wins, the route's own service when they're about as new ([RoadFusion.newestTraffic]).
     * [live]: the route is being driven, so only its delay stretches change (its arrival time is worked out from them); otherwise its
     * time and delay become its own service's plus whatever the others add beyond it, the same sum the arrival time uses once driving.
     */
    fun addTraffic(r: Route, ans: TrafficAnswer?, nowMs: Long, live: Boolean = false, src: String = ans?.source ?: "") = synchronized(r) {
        if (src.isEmpty()) return@synchronized
        keepOwn(r)
        r.trafficOthers = r.trafficOthers.filter { it.source != src } + listOfNotNull(ans)
        refuse(r, nowMs, live)
    }

    /** Works [r]'s traffic out again from its own answer and every other source's (see [addTraffic]). */
    fun refuse(r: Route, nowMs: Long, live: Boolean): Unit = synchronized(r) {
        keepOwn(r)
        val ownSrc = r.from.ifBlank { "route" }
        val own = ownDelays(r)
        val ownParts = own.filter { it.end > it.off }.map { d -> TrafficObs(d.off, d.end, sevOn(r, d.off, d.end), d.secs, ownSrc, r.fetchedAtMs) }
        val answers = listOf(TrafficAnswer(ownSrc, r.fetchedAtMs, listOf(r.ownFrom.coerceIn(0.0, r.len) to r.len), ownParts)) + r.trafficOthers
        val fused = RoadFusion.newestTraffic(answers, nowMs, ownSrc)
        val delays = ArrayList<DelaySeg>()
        for (p in fused) {
            if (p.delaySec >= 0.5) delays += DelaySeg(p.start, p.end, p.delaySec)
            if (!live && p.severity > 0 && r.sev.isNotEmpty()) {
                for (i in r.sev.indices) {
                    if (i + 1 >= r.cum.size) break
                    val mid = (r.cum[i] + r.cum[i + 1]) / 2.0
                    if (mid >= p.start && mid <= p.end && p.severity > r.sev[i]) r.sev[i] = p.severity
                }
            }
        }
        r.delays = delays.sortedBy { it.off }
        if (live) return@synchronized
        // (+ or -: a newer answer can also say a jam the route's own service has is gone)
        val change = r.delays.sumOf { it.secs } - own.sumOf { it.secs }
        r.delay = maxOf(0.0, r.ownDelay + change)
        r.time = maxOf(1.0, r.ownTime + change)
        r.freeFlow = maxOf(0.0, r.time - r.delay)
    }

    /** Adds [other]'s traffic to [target]'s (the other service's route for the same trip), see [addTraffic]. */
    private fun mergeTraffic(target: Route, other: Route) {
        if (target.fetchedAtMs <= 0L || other.fetchedAtMs <= 0L) return
        // (another route from the same service says nothing new about the traffic)
        if (other.from == target.from) return
        val ans = mappedTraffic(target, other) ?: return
        addTraffic(target, ans, maxOf(target.fetchedAtMs, other.fetchedAtMs))
    }

    /** The GradeSec under [off], or null. */
    fun gradeAt(r: Route, off: Double): GradeSec? = r.grades.firstOrNull { off >= it.off && off <= it.end }

    /**
     * Applies TomTom's timing of the same road (from TomTomRest.timeAlong) to a route from another service (Mapbox): its traffic
     * stretches are added beside the route's own ([addTraffic]); a total delay with no stretches counts along the whole road.
     * [nowMs]: the same clock as [Route.fetchedAtMs] (elapsedRealtime). The route-choice cards, the arrival time and navigation
     * all agree from the first tap.
     */
    fun applyTomTomTiming(r: Route, tt: Route, nowMs: Long, from: Double = 0.0, live: Boolean = false) {
        if (r.pts.size < 2 || r.len <= 0.0 || tt.len <= 0.0) return
        val span = r.len - from
        if (span <= 0.0) return
        val scale = span / tt.len
        val obs = ArrayList<TrafficObs>()
        for (d in tt.delays) {
            val a = (from + d.off * scale).coerceIn(0.0, r.len)
            val b = (from + d.end * scale).coerceIn(0.0, r.len)
            if (b - a >= 5.0) obs += TrafficObs(a, b, sevOn(tt, d.off, d.end), d.secs, TOMTOM_LINE, nowMs)
        }
        if (obs.isEmpty() && tt.delay >= 5.0) obs += TrafficObs(from, r.len, 1, tt.delay, TOMTOM_LINE, nowMs)
        // (it timed the whole line from [from] to the end)
        addTraffic(r, TrafficAnswer(TOMTOM_LINE, nowMs, listOf(from to r.len), obs), nowMs, live)
    }

    /** The share of each of [ds]'s delays still ahead of [p] metres. */
    fun delayAhead(ds: List<DelaySeg>, p: Double): Double = ds.sumOf { d ->
        val span = maxOf(1.0, d.end - d.off)
        d.secs * ((d.end - maxOf(p, d.off)) / span).coerceIn(0.0, 1.0)
    }

    /**
     * The time [r] takes from [p] metres along it to its end, and the traffic delay in that: the route service's own time (each
     * stretch's own time where it gave them, Mapbox; otherwise the road with no traffic plus its own delays still ahead), plus or
     * minus what newer answers from other sources change on the road still ahead ([addTraffic]). The same sum as the route-choice card.
     */
    fun timeLeft(r: Route, p: Double): Pair<Double, Double> {
        val rem = maxOf(0.0, r.len - p)
        val frac = if (r.len > 0) rem / r.len else 0.0
        val own = ownDelays(r)
        val ownDelay = if (r.ownDelays != null) r.ownDelay else r.delay
        val rawOwn = if (own.isEmpty()) ownDelay * frac else delayAhead(own, p)
        // (some services' stretches add up to more than their own total delay: scaled to it, so the time doesn't jump at the start)
        val ownSum = own.sumOf { it.secs }
        val ownAhead = if (ownSum > 0.0 && ownDelay > 0.0 && ownSum > ownDelay) rawOwn * (ownDelay / ownSum) else rawOwn
        val change = if (r.delays === own) 0.0 else delayAhead(r.delays, p) - (if (own.isEmpty()) 0.0 else rawOwn)
        val base = NavigationPolicy.remainingSegmentTime(r.cum, r.segmentTimes, p) ?: (r.freeFlow * frac + ownAhead)
        val delay = maxOf(0.0, ownAhead + change)
        return maxOf(0.0, base + change) to delay
    }

    /** The source name for TomTom's timing of another service's route line. */
    const val TOMTOM_LINE = "tomtom-line"
}
