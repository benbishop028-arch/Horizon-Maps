package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Your own speed cameras and speed-check zones (Settings › Alerts › My cameras and zones): kept in the settings on this unit only, so
 * they're in a backup, and shared by the phone's screen and Android Auto. Nothing here is ever sent anywhere.
 */
object MyCams {
    const val MINE = 0; const val OTHER = 1; const val BOTH = 2
    private const val MAX = 500
    private const val MAX_PTS = 400

    /**
     * A camera ([pts] holds one place) or a zone ([pts] runs along the road from its start to its end). [dir]: the way you were going
     * past the camera, -1 when not known (a zone's comes from its line). [side]: which traffic it watches, against that direction.
     * [kmh]: its speed limit, 0 when not given.
     */
    data class Item(val id: Long, val zone: Boolean, val pts: List<LL>, val dir: Double = -1.0, val side: Int = MINE, val kmh: Double = 0.0, val road: String = "") {
        val pos: LL get() = pts.first()
        val length: Double by lazy { var d = 0.0; for (i in 0 until pts.size - 1) d += Geo.dist(pts[i], pts[i + 1]); d }
        /** The box round it, with about 1 km to spare: a quick check before anything is worked out. */
        val box: DoubleArray by lazy {
            val k = 0.01 / maxOf(0.2, cos(Math.toRadians(pos.lat)))
            doubleArrayOf(pts.minOf { it.lat } - 0.01, pts.minOf { it.lon } - k, pts.maxOf { it.lat } + 0.01, pts.maxOf { it.lon } + k)
        }
        fun near(p: LL) = p.lat >= box[0] && p.lon >= box[1] && p.lat <= box[2] && p.lon <= box[3]
    }

    /** What's ahead: [dist] to it, or with [inside] (a zone you're in) how much of it is left. */
    class Ahead(val item: Item, val dist: Double, val inside: Boolean)
    /** Where one is along a route: a zone from [start] to [end], a camera both the same. */
    class Span(val item: Item, val start: Double, val end: Double)

    var list: List<Item> by mutableStateOf(emptyList())
        private set
    /** Goes up with every change, so each map knows to draw them again. */
    @Volatile var version = 0
        private set
    private var from: String? = null

    /** Reads them from the settings (again after a backup is restored); nothing to do when they're the same. */
    fun load(prefs: Prefs) {
        val s = prefs.s(PreferenceKeys.MY_CAM_LIST, "")
        if (s == from) return
        from = s; list = parse(s); version++
    }

    private fun save(prefs: Prefs, l: List<Item>) {
        val s = write(l); from = s; list = l; version++
        prefs.put(PreferenceKeys.MY_CAM_LIST, s)
    }

    /** Adds [i], or changes the one with the same id. */
    fun put(prefs: Prefs, i: Item) { load(prefs); save(prefs, (list.filterNot { it.id == i.id } + i).sortedBy { it.id }.takeLast(MAX)) }
    fun remove(prefs: Prefs, id: Long) { load(prefs); save(prefs, list.filterNot { it.id == id }) }

    /** Adds the ones in a saved copy to those here (one already here isn't added twice). False: nothing in it. */
    fun merge(prefs: Prefs, text: String): Boolean {
        load(prefs)
        val new = parse(text); if (new.isEmpty()) return false
        val ids = new.map { it.id }.toSet()
        save(prefs, (list.filterNot { it.id in ids } + new).sortedBy { it.id }.takeLast(MAX)); return true
    }

    fun write(l: List<Item>): String {
        if (l.isEmpty()) return ""
        val a = JSONArray()
        for (i in l) a.put(JSONObject().put("id", i.id).put("zone", i.zone).put("dir", Math.round(i.dir * 10) / 10.0).put("side", i.side).put("kmh", Math.round(i.kmh * 100) / 100.0).put("road", i.road)
            .put("pts", JSONArray().apply { for (p in i.pts) { put(Math.round(p.lat * 1e5) / 1e5); put(Math.round(p.lon * 1e5) / 1e5) } }))
        return a.toString()
    }

    fun parse(s: String): List<Item> {
        if (s.isBlank()) return emptyList()
        val a = try { JSONArray(s) } catch (e: Exception) { return emptyList() }
        val out = ArrayList<Item>()
        for (n in 0 until a.length()) try {
            val o = a.getJSONObject(n); val q = o.getJSONArray("pts")
            val pts = (0 until minOf(q.length() / 2, MAX_PTS)).map { LL(q.getDouble(it * 2), q.getDouble(it * 2 + 1)) }
            if (pts.isEmpty() || pts.any { !(abs(it.lat) <= 90.0) || !(abs(it.lon) <= 180.0) }) continue
            val zone = o.optBoolean("zone")
            if (zone && pts.size < 2) continue
            out += Item(o.getLong("id"), zone, if (zone) pts else pts.take(1), o.optDouble("dir", -1.0), o.optInt("side").coerceIn(MINE, BOTH), o.optDouble("kmh", 0.0).coerceIn(0.0, 300.0), o.optString("road").take(80))
        } catch (e: Exception) { }
        return out.takeLast(MAX)
    }

    /** At most [MAX_PTS] of [pts], evenly picked, the first and last kept. */
    fun thin(pts: List<LL>): List<LL> = if (pts.size <= MAX_PTS) pts else (0 until MAX_PTS).map { pts[(it.toLong() * (pts.size - 1) / (MAX_PTS - 1)).toInt()] }

    private fun off(a: Double, b: Double) = abs(((a - b + 540.0) % 360.0 + 360.0) % 360.0 - 180.0)
    /** Whether traffic going [heading] is watched, where the item's own direction is [dir]. */
    private fun watched(i: Item, dir: Double, heading: Double): Boolean = i.side == BOTH || dir < 0.0 || heading.isNaN() ||
        off(if (i.side == OTHER) dir + 180.0 else dir, heading) < 60.0

    private class On(val along: Double, val side: Double, val dir: Double)
    /** The nearest place to [p] on [pts]: how far along, how far away, and which way the line goes there. */
    private fun on(pts: List<LL>, p: LL, cum: DoubleArray? = null): On {
        val kx = cos(Math.toRadians(p.lat)) * 111_320.0; val ky = 110_574.0
        var bd = 1e12; var bo = 0.0; var dir = -1.0; var len = 0.0
        for (i in 0 until pts.size - 1) {
            val ax = (pts[i].lon - p.lon) * kx; val ay = (pts[i].lat - p.lat) * ky
            val dx = (pts[i + 1].lon - p.lon) * kx - ax; val dy = (pts[i + 1].lat - p.lat) * ky - ay
            val l2 = dx * dx + dy * dy
            if (l2 < 0.01) continue
            val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
            val d = hypot(ax + dx * t, ay + dy * t); val l = if (cum == null) Math.sqrt(l2) else cum[i + 1] - cum[i]
            if (d < bd) { bd = d; bo = (if (cum == null) len else cum[i]) + l * t; dir = (Math.toDegrees(Math.atan2(dx, dy)) + 360.0) % 360.0 }
            len += l
        }
        return On(bo, bd, dir)
    }

    /** The nearest one ahead of you with no route: in the way you're going, on your road, watching your side, within [reach] metres. */
    fun ahead(items: List<Item>, p: LL, heading: Double, reach: Double): Ahead? {
        var best: Ahead? = null
        fun point(i: Item, at: LL, dir: Double) {
            val d = Geo.dist(p, at)
            if (d > reach || d >= (best?.dist ?: 1e12)) return
            val diff = off(Geo.bearing(p, at), heading)
            val side = d * kotlin.math.sin(Math.toRadians(diff))
            if (diff < 80.0 && side < (if (d < 150.0) 40.0 else 30.0) && watched(i, dir, heading)) best = Ahead(i, d, false)
        }
        for (i in items) {
            if (!i.near(p)) continue
            if (!i.zone) { point(i, i.pos, i.dir); continue }
            val o = on(i.pts, p)
            val with = off(o.dir, heading) < 60.0; val against = off(o.dir + 180.0, heading) < 60.0
            if (o.side < 35.0 && o.along > 5.0 && o.along < i.length - 5.0) {
                if ((with && i.side != OTHER) || (against && i.side != MINE)) return Ahead(i, if (with) i.length - o.along else o.along, true)
                continue
            }
            if (i.side != OTHER) point(i.copy(side = MINE), i.pts.first(), Geo.bearing(i.pts[0], i.pts[1]))
            if (i.side != MINE) point(i.copy(side = MINE), i.pts.last(), Geo.bearing(i.pts[i.pts.size - 1], i.pts[i.pts.size - 2]))
        }
        return best
    }

    /** Those along a route that watch the way it goes (worked out once per route, off the main thread). */
    fun along(items: List<Item>, pts: List<LL>, cum: DoubleArray): List<Span> {
        if (pts.size < 2) return emptyList()
        val a = pts.minOf { it.lat }; val b = pts.maxOf { it.lat }; val c = pts.minOf { it.lon }; val d = pts.maxOf { it.lon }
        val out = ArrayList<Span>()
        for (i in items) {
            if (i.box[2] < a || i.box[0] > b || i.box[3] < c || i.box[1] > d) continue
            val s = on(pts, i.pts.first(), cum)
            if (!i.zone) { if (s.side < 30.0 && watched(i, i.dir, s.dir)) out += Span(i, s.along, s.along); continue }
            // (the route may join or leave part way along: the part of it that's on the route, by its points)
            val hit = i.pts.map { on(pts, it, cum) }.filter { it.side < 35.0 }
            if (hit.size < 2) continue
            val lo = hit.minOf { it.along }; val hi = hit.maxOf { it.along }
            // (a route that only crosses it, or meets it again much later, isn't along it)
            if (hi - lo < 30.0 || hi - lo > i.length * 1.6 + 200.0) continue
            val with = hit.last().along > hit.first().along
            if (i.side == BOTH || (i.side == MINE) == with) out += Span(i, lo, hi)
        }
        return out.sortedBy { it.start }
    }

    /** The next of the route's ones from [prog] along it, within [reach]. */
    fun next(spans: List<Span>, prog: Double, reach: Double): Ahead? {
        for (s in spans) {
            if (s.item.zone && prog >= s.start && prog < s.end) return Ahead(s.item, s.end - prog, true)
            val d = s.start - prog
            if (d >= -15.0 && d <= reach && (d >= 0.0 || !s.item.zone)) return Ahead(s.item, maxOf(0.0, d), false)
        }
        return null
    }
}
