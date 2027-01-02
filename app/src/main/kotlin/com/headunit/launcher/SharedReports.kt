package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt

/**
 * A road report from another Horizon driver (or, later, another source such as a road authority), as the report server sends it
 * (see server/reports.js). Plain numbers only, so a few thousand of them cost little memory on a head unit.
 */
class SharedReport(
    val id: String,
    /** The server's type: police, accident, hazard, broken_down, mobile_camera, traffic_jam, construction, road_closure. */
    val type: String,
    val lat: Double, val lon: Double,
    /** The way the reporter was heading (degrees), or -1 when not known. */
    val heading: Int,
    /** Seconds since 1970: made, last said to be still there, and when it stops being shown. */
    val created: Long, val confirmed: Long, val expires: Long,
    val still: Int, val gone: Int,
    /** Seen by a second driver (or from a trusted source); a report from one phone alone is shown as less sure. */
    val sure: Boolean,
    val source: String,
)

/** A marker to draw: the report shown, and how many reports of that type it stands for (nearby ones are grouped). */
class SharedMarker(val report: SharedReport, val count: Int)

/**
 * The parts of shared road reports that are only arithmetic (no network, no Android), so they can be tested on a computer: which
 * boxes to ask the server for, which reports to keep, which to draw and group, and the small file they're kept in between runs.
 */
object SharedReportLogic {
    /** The app's own report kinds and the server's types, both ways. */
    fun typeOf(kind: String): String = when (kind) {
        "accident" -> "accident"; "hazard" -> "hazard"; "breakdown" -> "broken_down"; "mobilecam" -> "mobile_camera"
        "traffic" -> "traffic_jam"; "roadworks" -> "construction"; "closed" -> "road_closure"; else -> "police"
    }
    fun kindOf(type: String): String = when (type) {
        "accident" -> "accident"; "hazard" -> "hazard"; "broken_down" -> "breakdown"; "mobile_camera" -> "mobilecam"
        "traffic_jam" -> "traffic"; "construction" -> "roadworks"; "road_closure" -> "closed"; "police" -> "police"; else -> "hazard"
    }

    private val TYPES = listOf("police", "accident", "hazard", "broken_down", "mobile_camera", "traffic_jam", "construction", "road_closure")
    private fun typeIndex(t: String) = TYPES.indexOf(t).let { if (it < 0) TYPES.size else it }

    /** A camera reported in Pusula Maps, which has one kind for fixed and mobile ones. */
    fun anyCamera(r: SharedReport) = r.type == "mobile_camera" && r.source == "pusula"

    /** ...and it's one the app already knows ([cameras]), which has its own sign and warning. */
    fun knownCamera(r: SharedReport, cameras: List<LL>): Boolean {
        if (!anyCamera(r)) return false
        // (reported while driving past, so some way from the camera itself)
        val at = LL(r.lat, r.lon)
        return cameras.any { abs(it.lat - r.lat) < 0.003 && Geo.dist(it, at) < 200.0 }
    }

    /** Types the driver can switch off by themselves (Settings), and those a country's rules may switch off. */
    val SWITCHABLE = listOf("police", "mobile_camera")

    // ------------------------------------------------------------------ what to ask for

    /** The server shares answers on a 0.1 degree grid (see server/worker.js), so boxes are asked for on the same grid. */
    const val GRID = 0.1
    /** Half the size of a box asked for along the route: the square the route is in and its neighbours. */
    const val HALF = 0.1
    /** A visible map wider than this (zoomed out) asks for nothing: never the whole country. */
    const val MAX_VIEW = 0.6

    private fun snap(v: Double) = round(v / GRID) * GRID

    /**
     * The boxes (west, south, east, north) to ask for: the visible map when it's small enough, then squares along the route
     * ahead, nearest first, at most [maxBoxes]. Each box is centred on a grid point, so every phone near there asks the same.
     */
    fun boxesFor(view: DoubleArray?, ahead: List<LL>, maxBoxes: Int = 6): List<DoubleArray> {
        val out = ArrayList<DoubleArray>()
        val centres = ArrayList<LL>()
        fun covered(c: LL) = centres.any { abs(it.lat - c.lat) < HALF - 1e-9 && abs(it.lon - c.lon) < HALF - 1e-9 }
        if (view != null && view.size == 4) {
            val w = view[0]; val s = view[1]; val e = view[2]; val n = view[3]
            if (e - w in 0.0..MAX_VIEW && n - s in 0.0..MAX_VIEW) {
                val c = LL(snap((s + n) / 2), snap((w + e) / 2))
                val hLat = max(HALF, ceilTo((n - s) / 2)); val hLon = max(HALF, ceilTo((e - w) / 2))
                out += doubleArrayOf(c.lon - hLon, c.lat - hLat, c.lon + hLon, c.lat + hLat)
                // (only the middle of a big view counts as covered for the route's boxes; a small one covers its square)
                centres += c
            }
        }
        for (p in ahead) {
            if (out.size >= maxBoxes) break
            val c = LL(snap(p.lat), snap(p.lon))
            if (covered(c)) continue
            centres += c
            out += doubleArrayOf(c.lon - HALF, c.lat - HALF, c.lon + HALF, c.lat + HALF)
        }
        return out
    }
    private fun ceilTo(v: Double) = kotlin.math.ceil(v / 0.05) * 0.05

    /** Points along the route from [progress] metres for [ahead] metres, about every [step] metres (for [boxesFor]). */
    fun routeAhead(pts: List<LL>, cum: DoubleArray, progress: Double, ahead: Double = 60_000.0, step: Double = 3_000.0): List<LL> {
        if (pts.isEmpty() || cum.size != pts.size) return emptyList()
        val out = ArrayList<LL>()
        var next = progress
        for (i in pts.indices) {
            if (cum[i] < next) continue
            if (cum[i] > progress + ahead) break
            out += pts[i]; next = cum[i] + step
        }
        return out
    }

    // ------------------------------------------------------------------ keeping them

    /**
     * Folds a fresh answer for [boxes] into what's known: inside those boxes the server's answer replaces what was there (so a
     * report voted away disappears); elsewhere what's known is kept until it runs out. At most [cap] are kept, nearest [near] first.
     */
    fun merge(known: List<SharedReport>, fresh: List<SharedReport>, boxes: List<DoubleArray>, nowSec: Long, near: LL?, cap: Int = 4000): List<SharedReport> {
        fun inside(r: SharedReport) = boxes.any { b -> r.lon >= b[0] && r.lat >= b[1] && r.lon <= b[2] && r.lat <= b[3] }
        val byId = LinkedHashMap<String, SharedReport>()
        for (r in known) if (r.expires > nowSec && !inside(r)) byId[r.id] = r
        for (r in fresh) if (r.expires > nowSec) byId[r.id] = r
        val all = byId.values.toList()
        if (all.size <= cap || near == null) return all.take(cap)
        return all.sortedBy { flatDist(near, it.lat, it.lon) }.take(cap)
    }

    /** One report changed by a vote (or removed: null), straight away rather than at the next refresh. */
    fun replace(known: List<SharedReport>, id: String, now: SharedReport?): List<SharedReport> =
        if (now == null) known.filter { it.id != id } else known.map { if (it.id == id) now else it }

    // ------------------------------------------------------------------ showing them

    /** Which types may be shown: the driver's own switches, then the rules for the country they're in. */
    fun allowed(type: String, userOff: Set<String>, rules: Map<String, Set<String>>, country: String): Boolean =
        type !in userOff && rules[country.uppercase()]?.contains(type) != true

    /**
     * What to draw near [at]: still in force, allowed, not one of your own (those are already drawn), within [radius] metres,
     * reports of the same type close together grouped into one marker (the surest, then the newest, stands for them), nearest
     * first, at most [maxMarkers]. Works in one pass over a grid, so a few thousand reports take a few milliseconds.
     */
    fun markers(
        list: List<SharedReport>, at: LL, nowSec: Long, ok: (String) -> Boolean, own: List<Pair<String, LL>> = emptyList(),
        radius: Double = 30_000.0, groupMetres: Double = 150.0, maxMarkers: Int = 120,
    ): List<SharedMarker> {
        val mPerLat = 111_320.0; val mPerLon = 111_320.0 * max(0.2, cos(Math.toRadians(at.lat)))
        // groups so far, and which grid squares (one per type, [groupMetres] across) they start in; a report joins a group of its
        // type within [groupMetres] in its own square or the eight round it, so two reports either side of a line still group
        class Group(var best: SharedReport, val x: Double, val y: Double, var count: Int)
        val groups = ArrayList<Group>()
        val cells = HashMap<Long, ArrayList<Group>>()
        fun key(gx: Long, gy: Long, t: Int) = ((gx and 0xFFFFFF) shl 32) or ((gy and 0xFFFFFF) shl 8) or t.toLong()
        for (r in list) {
            if (r.expires <= nowSec || !ok(r.type)) continue
            val dx = (r.lon - at.lon) * mPerLon; val dy = (r.lat - at.lat) * mPerLat
            if (abs(dx) > radius || abs(dy) > radius) continue
            if (own.any { (k, p) -> typeOf(k) == r.type && flatDist(p, r.lat, r.lon) < 120.0 }) continue
            val gx = floor(dx / groupMetres).toLong(); val gy = floor(dy / groupMetres).toLong(); val t = typeIndex(r.type)
            var join: Group? = null
            loop@ for (ix in -1L..1L) for (iy in -1L..1L) {
                for (g in cells[key(gx + ix, gy + iy, t)] ?: continue) {
                    val ex = g.x - dx; val ey = g.y - dy
                    if (ex * ex + ey * ey <= groupMetres * groupMetres) { join = g; break@loop }
                }
            }
            if (join == null) {
                val g = Group(r, dx, dy, 1); groups += g
                cells.getOrPut(key(gx, gy, t)) { ArrayList(2) } += g
            } else {
                val b = join.best
                if ((r.sure && !b.sure) || (r.sure == b.sure && r.confirmed > b.confirmed)) join.best = r
                join.count++
            }
        }
        return groups.sortedBy { it.x * it.x + it.y * it.y }.take(maxMarkers).map { SharedMarker(it.best, it.count) }
    }

    /**
     * The middle of the map on screen ([view]: west, south, east, north) when it's been moved well away from [at] (you) and isn't
     * zoomed out too far to ask for; else null. Reports there are fetched and drawn too, not just the ones near you.
     */
    fun lookingAt(view: DoubleArray?, at: LL): LL? {
        if (view == null || view.size != 4 || view[2] - view[0] !in 0.0..MAX_VIEW || view[3] - view[1] !in 0.0..MAX_VIEW) return null
        val c = LL((view[1] + view[3]) / 2, (view[0] + view[2]) / 2)
        return if (Geo.dist(c, at) > 10_000.0) c else null
    }

    /** [markers] near [at] (you) and near [look] (the map on screen, when that's somewhere else), each report drawn once. */
    fun markersAt(list: List<SharedReport>, at: LL, look: LL?, nowSec: Long, ok: (String) -> Boolean, own: List<Pair<String, LL>> = emptyList()): List<SharedMarker> {
        val near = markers(list, at, nowSec, ok, own)
        if (look == null) return near
        // (the same square [markers] draws round you)
        val lonM = 111_320.0 * max(0.2, cos(Math.toRadians(at.lat)))
        val rest = list.filter { abs(it.lat - at.lat) * 111_320.0 > 30_000.0 || abs(it.lon - at.lon) * lonM > 30_000.0 }
        return near + markers(rest, look, nowSec, ok, own)
    }

    /** The map badge for a marker: the count when it stands for several (2-9, 10 for more), else 1 (a tick) when confirmed, else 0. */
    fun badge(count: Int, sure: Boolean): Int = when { count > 9 -> 10; count > 1 -> count; sure -> 1; else -> 0 }

    /** The reports worth checking for a warning (within [radius] of [at]), worked out now and then rather than every second. */
    fun near(list: List<SharedReport>, at: LL, nowSec: Long, ok: (String) -> Boolean, radius: Double = 5_000.0, max: Int = 300): List<SharedReport> {
        val out = ArrayList<SharedReport>()
        for (r in list) if (r.expires > nowSec && ok(r.type) && flatDist(at, r.lat, r.lon) < radius) out += r
        return if (out.size <= max) out else out.sortedBy { flatDist(at, it.lat, it.lon) }.take(max)
    }

    /**
     * The report to warn about now, if any: 40 m to [reach] metres ahead, within 50 degrees of the way you're going, and (when
     * the reporter's heading is known) reported by someone going your way, so a crash on the other carriageway doesn't warn you.
     */
    fun ahead(list: List<SharedReport>, at: LL, heading: Double, reach: Double = 600.0, skip: (SharedReport) -> Boolean): SharedReport? {
        var best: SharedReport? = null; var bd = Double.MAX_VALUE
        for (r in list) {
            val d = flatDist(at, r.lat, r.lon)
            if (d < 40.0 || d > reach || d >= bd || skip(r)) continue
            val p = LL(r.lat, r.lon)
            if (angle(Geo.bearing(at, p), heading) > 50.0) continue
            if (r.heading >= 0 && angle(r.heading.toDouble(), heading) > 60.0) continue
            best = r; bd = d
        }
        return best
    }

    private fun angle(a: Double, b: Double) = abs(((a - b + 540.0) % 360.0) - 180.0)

    /** Metres between two nearby points (flat-earth: plenty for a few tens of km, and much cheaper than the great circle). */
    fun flatDist(a: LL, lat: Double, lon: Double): Double {
        val dy = (lat - a.lat) * 111_320.0
        val dx = (lon - a.lon) * 111_320.0 * cos(Math.toRadians((lat + a.lat) / 2))
        return sqrt(dx * dx + dy * dy)
    }

    // ------------------------------------------------------------------ the file kept on the device

    /** One line per report, tab-separated (small, quick to read, and no JSON parsing on a slow unit at start-up). */
    fun encode(list: List<SharedReport>): String = buildString {
        append("v1\n")
        for (r in list) {
            append(r.id).append('\t').append(r.type).append('\t').append(r.lat).append('\t').append(r.lon).append('\t').append(r.heading).append('\t')
            append(r.created).append('\t').append(r.confirmed).append('\t').append(r.expires).append('\t').append(r.still).append('\t').append(r.gone).append('\t')
            append(if (r.sure) 1 else 0).append('\t').append(r.source).append('\n')
        }
    }

    fun decode(text: String, nowSec: Long): List<SharedReport> {
        val lines = text.split('\n')
        if (lines.firstOrNull() != "v1") return emptyList()
        val out = ArrayList<SharedReport>()
        for (l in lines.drop(1)) {
            val q = l.split('\t')
            if (q.size < 12) continue
            val r = try {
                SharedReport(q[0], q[1], q[2].toDouble(), q[3].toDouble(), q[4].toInt(), q[5].toLong(), q[6].toLong(), q[7].toLong(),
                    q[8].toInt(), q[9].toInt(), q[10] == "1", q[11])
            } catch (e: NumberFormatException) { continue }
            if (r.expires > nowSec) out += r
        }
        return out
    }

    /** Country rules as the server sends them ({"CH": ["police", ...]}), already read into a map. */
    fun rulesText(rules: Map<String, Set<String>>): String = rules.entries.joinToString(";") { (k, v) -> k + ":" + v.joinToString(",") }
    fun rulesFrom(text: String): Map<String, Set<String>> = text.split(';').mapNotNull { e ->
        val i = e.indexOf(':'); if (i != 2) null else e.substring(0, 2).uppercase() to e.substring(3).split(',').filter { it.isNotBlank() }.toSet()
    }.toMap()

    /** How long to wait before the next fetch: a minute on the move or on a route, a little longer standing still. */
    fun refreshEvery(speedMs: Double, onRoute: Boolean): Long = if (speedMs > 3.0 || onRoute) 60_000L else 90_000L

    // ------------------------------------------------------------------ sending yours

    /** Which halves of the swap with another app are on, as kept in the settings. */
    fun partnerText(get: Boolean, send: Boolean): String = listOfNotNull(if (get) "get" else null, if (send) "send" else null).joinToString(",")

    /** Whether to ask "Share your reports with Pusula Maps too?" now: once, of someone who already shares, and never while driving. */
    fun askPartner(sends: Boolean, sharing: String, partner: String, onRoute: Boolean, speed: Double): Boolean =
        sends && sharing == "yes" && partner.isBlank() && !onRoute && speed < 1.0

    /** One of your reports on its way to the server; [t]: when you made it (ms). */
    class Waiting(val kind: String, val pos: LL, val heading: Double, val accuracy: Double, val t: Long) { val key get() = "$kind,$t" }

    /** A report older than this isn't sent any more: it's no longer news. */
    const val SEND_WITHIN = 10 * 60_000L

    /** Whether to try again after the server answered [code] (0: no answer at all): not when it said no to the report itself. */
    fun sendAgain(code: Int): Boolean = code == 0 || code == 401 || code >= 500

    /** Which of your reports the server knows by which ID, as kept in the settings: "kind,time=id;…", the last [cap]. */
    fun noteSent(text: String, key: String, id: String, cap: Int = 30): String =
        (text.split(';').filter { it.isNotBlank() && !it.startsWith("$key=") } + "$key=$id").takeLast(cap).joinToString(";")
    fun sentId(text: String, key: String): String = text.split(';').firstOrNull { it.startsWith("$key=") }?.substringAfter('=').orEmpty()
}
