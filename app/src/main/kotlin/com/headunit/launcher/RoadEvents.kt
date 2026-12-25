package com.headunit.launcher

import android.os.SystemClock
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Closures, roadworks, queues and delays from official open data, put together by our own collector (server/traffic/roads.js): England
 * and the places in [CREDIT] so far, more as they appear in the list on the storage, with no app update. Cut into the same squares as
 * [LiveSquares], and only the squares needed are fetched. They become the same [Incident]s as any other, so the warnings, icons and route changes work the same.
 */
internal object RoadEvents {
    const val CREDIT = "England: closures and signs from National Highways, roadworks from Street Manager (Department for Transport). " +
        "Contains public sector information licensed under the Open Government Licence v3.0. Roads © OpenStreetMap contributors (ODbL).\n" +
        "Finland: Fintraffic / digitraffic.fi, licence CC BY 4.0.\nFrance: Bison Futé / DIR, through transport.data.gouv.fr, Licence Ouverte 2.0.\n" +
        "Netherlands: NDW, open data.\nLuxembourg: CITA, CC0.\nNew Zealand: NZ Transport Agency Waka Kotahi.\nWestern Australia: Main Roads Western Australia, CC BY.\n" +
        "British Columbia: DriveBC. Contains information licensed under the Open Government Licence – British Columbia.\nQuebec: Ministère des Transports et de la Mobilité durable, CC BY 4.0.\nToronto: City of Toronto. Contains information licensed under the Open Government Licence – Toronto.\n" +
        "California: Caltrans and the California Highway Patrol.\nIllinois: Illinois Department of Transportation.\n" +
        "United States: the states' open work zone feeds (WZDx), through the US Department of Transportation: Arizona, Florida, Georgia, Idaho, Indiana, Iowa, Kansas, Kentucky, Maine, Maryland, Minnesota, Mississippi, Missouri, New Hampshire, North Dakota, Oklahoma, South Dakota, Vermont and Washington.\n" +
        "The data has been put in a shorter form."
    const val ID = "hz-"
    private const val HEADER = 16384
    private const val KEEP = 150_000L
    /** Anything older than this isn't shown. (It is all read again every three minutes.) */
    private const val OLD = 20 * 60_000L
    private const val MOST = 30
    private val KINDS = setOf("roadClosed", "mayBeShut", "laneClosed", "roadWorks", "jam", "accident", "breakdown", "danger")

    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    /** [both]: it is for both ways along its line. [small]: on a small side street. */
    internal class Event(val inc: Incident, val both: Boolean, val small: Boolean) {
        val s = inc.pts.minOf { it.lat }; val n = inc.pts.maxOf { it.lat }; val w = inc.pts.minOf { it.lon }; val e = inc.pts.maxOf { it.lon }
    }
    private class Got(val events: List<Event>, val age: Long, val at: Long)

    @Volatile private var lands: List<LiveSquares.Land>? = null
    @Volatile private var landsAt = 0L
    private val got = HashMap<String, Got>()
    private val asked = HashMap<String, Long>()

    /**
     * Whether [p] may be in one of the places this has. Until the list has been read it may be anywhere, as asking is what reads it: also a
     * while after a try that failed (no signal in a garage when the app started, say), or it would never be asked for again.
     */
    fun covers(p: LL): Boolean = base.isNotBlank() && (lands?.any { it.has(p) } ?: (landsAt == 0L || SystemClock.elapsedRealtime() - landsAt > KEEP))

    /**
     * What is in the box. For the warnings along a route ([route]) something that is for both ways along a road is in it twice, once each
     * way; for the map it is in it once, and small side streets are left out. Not for the main thread. Never throws.
     */
    @Synchronized fun near(minLon: Double, minLat: Double, maxLon: Double, maxLat: Double, route: Boolean): List<Incident> {
        val now = SystemClock.elapsedRealtime()
        if (lands == null && (landsAt == 0L || now - landsAt > KEEP) || now - landsAt > 6 * 3600_000L) {
            landsAt = now
            try { lands = LiveSquares.lands(String(get("countries.json", null).first, Charsets.UTF_8)) } catch (e: Exception) { }
        }
        got.values.removeIf { it.age + now - it.at > OLD }
        val want = squares(minLon, minLat, maxLon, maxLat); val all = LinkedHashMap<String, Event>()
        for (c in lands.orEmpty()) {
            if (c.e < minLon || c.w > maxLon || c.n < minLat || c.s > maxLat) continue
            val mine = want.filter { now - (asked[c.id + it] ?: -KEEP - 1) > KEEP }
            if (mine.isNotEmpty()) {
                for (q in mine) asked[c.id + q] = now
                if (asked.size > 500) asked.values.removeIf { now - it > KEEP }
                // (a new file may take its place between the start and the squares: they say which they are, so that is noticed, and tried again once)
                for (go in 0..1) try { fetch(c.id, mine.toSet()); break } catch (e: Exception) { if (go == 1 || e is java.net.SocketTimeoutException) break }
            }
            for (q in want) got[c.id + q]?.events?.forEach { all[it.inc.id] = it }
        }
        return pick(all.values, minLon, minLat, maxLon, maxLat, route)
    }

    internal fun pick(l: Collection<Event>, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double, route: Boolean): List<Incident> {
        val out = ArrayList<Incident>()
        for (v in l) {
            if (v.e < minLon || v.w > maxLon || v.n < minLat || v.s > maxLat || (!route && v.small)) continue
            out += v.inc
            if (route && v.both && v.inc.pts.size > 1) out += v.inc.let { Incident(it.id + "-r", it.cat, it.text, it.delaySec, it.pts.reversed(), it.mag, it.ends) }
        }
        return out
    }

    /** Those of [l] near the part of the route from [from] to [to] metres: a quick sort through, so a city full of roadworks costs little. */
    internal fun beside(l: List<Incident>, pts: List<LL>, cum: DoubleArray, from: Double, to: Double): List<Incident> {
        val cells = HashSet<Long>()
        fun cell(lat: Double, lon: Double) = Math.floor(lat / 0.004).toLong() * 1_000_000L + Math.floor(lon / 0.006).toLong()
        for (i in 0 until pts.size - 1) {
            if (cum[i + 1] < from || cum[i] > to) continue
            val a = pts[i]; val b = pts[i + 1]; val n = maxOf(1, Math.ceil((cum[i + 1] - cum[i]) / 250.0).toInt())
            for (k in 0..n) { val la = a.lat + (b.lat - a.lat) * k / n; val lo = a.lon + (b.lon - a.lon) * k / n; for (y in -1..1) for (x in -1..1) cells += cell(la + y * 0.004, lo + x * 0.006) }
        }
        return l.filter { inc -> inc.pts.any { cell(it.lat, it.lon) in cells } }
    }

    /** How far along the route [inc] begins (metres), and the incident itself, with the route's own line where only its ends are known; null when it isn't on it. */
    internal fun match(inc: Incident, pts: List<LL>, cum: DoubleArray, from: Double, to: Double): Pair<Double, Incident>? {
        if (inc.ends && inc.pts.size == 2) {
            // (one that began behind you still counts while you're in it)
            val a = nearest(inc.pts[0], pts, cum, from - 15_000, to, 45.0); val b = nearest(inc.pts[1], pts, cum, from, to + 15_000, 45.0)
            if (a < 0 || b <= a || b - a > Geo.dist(inc.pts[0], inc.pts[1]) * 2.0 + 600) return null
            val line = listOf(at(a, pts, cum)) + pts.indices.filter { cum[it] > a && cum[it] < b }.map { pts[it] } + at(b, pts, cum)
            return a to Incident(inc.id, inc.cat, inc.text, inc.delaySec, line, inc.mag)
        }
        if (inc.pts.size == 1 && inc.way >= 0) {
            val a = nearest(inc.pts[0], pts, cum, from, to, 35.0); if (a < 0) return null
            // ("northbound" is which way the road goes on the whole, not just there)
            val head = Geo.bearing(at(maxOf(0.0, a - 1500), pts, cum), at(minOf(cum.last(), a + 1500), pts, cum))
            return if (Math.abs(((head - inc.way) % 360.0 + 540.0) % 360.0 - 180.0) <= 100.0) a to inc else null
        }
        val a = along(inc.pts, pts, cum, from, to); return if (a >= 0) a to inc else null
    }

    private fun at(d: Double, pts: List<LL>, cum: DoubleArray): LL {
        var i = cum.binarySearch(d); if (i >= 0) return pts[i]
        i = (-i - 2).coerceIn(0, pts.size - 2); val f = ((d - cum[i]) / (cum[i + 1] - cum[i]).coerceAtLeast(0.01)).coerceIn(0.0, 1.0)
        return LL(pts[i].lat + (pts[i + 1].lat - pts[i].lat) * f, pts[i].lon + (pts[i + 1].lon - pts[i].lon) * f)
    }

    /** How far along the route it passes nearest to [q] (metres), or -1 when never within [by] metres. */
    private fun nearest(q: LL, pts: List<LL>, cum: DoubleArray, from: Double, to: Double, by: Double): Double {
        val k = 111_320.0 * Math.cos(Math.toRadians(q.lat)); var best = by; var at = -1.0
        for (i in 0 until pts.size - 1) {
            if (cum[i + 1] < from || cum[i] > to) continue
            val ax = (pts[i].lon - q.lon) * k; val ay = (pts[i].lat - q.lat) * 110_540.0
            val dx = (pts[i + 1].lon - pts[i].lon) * k; val dy = (pts[i + 1].lat - pts[i].lat) * 110_540.0; val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = Math.hypot(ax + dx * t, ay + dy * t); if (d < best) { best = d; at = cum[i] + (cum[i + 1] - cum[i]) * t }
        }
        return at
    }

    /** How far along the route [line] begins (metres), or -1 when it isn't on it going your way. A single point has no way of its own. */
    internal fun along(line: List<LL>, pts: List<LL>, cum: DoubleArray, from: Double, to: Double): Double {
        for (j in line.indices) {
            val q = line[j]; val head = if (line.size < 2) null else if (j < line.lastIndex) Geo.bearing(q, line[j + 1]) else Geo.bearing(line[j - 1], q)
            val k = 111_320.0 * Math.cos(Math.toRadians(q.lat)); var best = 20.0; var at = -1.0
            for (i in 0 until pts.size - 1) {
                if (cum[i + 1] < from || cum[i] > to) continue
                val ax = (pts[i].lon - q.lon) * k; val ay = (pts[i].lat - q.lat) * 110_540.0
                val dx = (pts[i + 1].lon - pts[i].lon) * k; val dy = (pts[i + 1].lat - pts[i].lat) * 110_540.0; val l2 = dx * dx + dy * dy
                val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                val d = Math.hypot(ax + dx * t, ay + dy * t); if (d >= best) continue
                if (head != null && Math.abs(((Geo.bearing(pts[i], pts[i + 1]) - head) % 360.0 + 540.0) % 360.0 - 180.0) > 50.0) continue
                best = d; at = cum[i] + (cum[i + 1] - cum[i]) * t
            }
            // (a slip road or a side street only touches the route: most of the line has to be on it)
            if (at >= 0) return if (line.size < 2 || Closures.onRoute(pts, cum, line, at)) at else -1.0
        }
        return -1.0
    }

    internal fun squares(minLon: Double, minLat: Double, maxLon: Double, maxLat: Double): List<Int> {
        val out = ArrayList<Int>()
        val a = LiveSquares.square(minLat, minLon); val b = LiveSquares.square(maxLat, maxLon)
        for (i in a / 1440..b / 1440) for (j in a % 1440..b % 1440) if (out.size < MOST) out += i * 1440 + j
        return out
    }

    internal fun read(text: String, square: Int): Pair<List<Event>, Long> {
        val j = JSONObject(text); if (j.optInt("format") != 1 || j.getInt("square") != square) throw IOException("another file")
        val l = j.getJSONArray("incidents")
        return (0 until l.length()).mapNotNull { i ->
            val o = l.getJSONArray(i); val p = o.getJSONArray(5); val kind = o.getString(1)
            // (a kind a later version adds is left out, rather than shown as something it isn't)
            if (kind !in KINDS || p.length() < 2) null
            else Event(Incident(ID + o.getString(0), kind, o.getString(2), o.getInt(3), List(p.length() / 2) { LL(p.getInt(it * 2) / 1e5, p.getInt(it * 2 + 1) / 1e5) }, 0, o.optInt(7) == 1 && p.length() == 4, o.optInt(8, -1)), o.getInt(4) == 1, o.optInt(6) == 1)
        } to j.getLong("at") * 1000L
    }

    private fun fetch(id: String, want: Set<Int>) {
        val (b, wall) = get("$id.bin", 0 to HEADER); val h = LiveSquares.head(b)
        val now = SystemClock.elapsedRealtime(); val made = maxOf(0L, (if (wall > 0) wall else System.currentTimeMillis()) - h.made * 1000L)
        val l = h.squares.indices.filter { h.squares[it] in want }
        // (nothing going on in a square: it isn't in the file)
        for (q in want) if (q !in h.squares) got[id + q] = Got(emptyList(), made, now)
        var i = 0
        while (i < l.size) {
            // (squares next to each other in the file come in one go)
            var j = i; while (j + 1 < l.size && l[j + 1] == l[j] + 1) j++
            val from = h.from[l[i]]; val (part, at) = get("$id.bin", from to h.from[l[j]] + h.size[l[j]] - from)
            for (k in i..j) {
                val text = GZIPInputStream(part.inputStream(h.from[l[k]] - from, h.size[l[k]])).use { String(it.readBytes(), Charsets.UTF_8) }
                val (events, done) = read(text, h.squares[l[k]])
                got[id + h.squares[l[k]]] = Got(events, maxOf(0L, (if (at > 0) at else System.currentTimeMillis()) - done), now)
            }
            i = j + 1
        }
    }

    /** A file, or [part] of it (from, how many), and the time by the storage's clock. */
    private fun get(name: String, part: Pair<Int, Int>?): Pair<ByteArray, Long> {
        Net.check()
        val c = URL("$base/incidents/$name").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000; c.readTimeout = 8000; c.useCaches = false
            c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            if (part != null) c.setRequestProperty("Range", "bytes=${part.first}-${part.first + part.second - 1}")
            if (c.responseCode != if (part != null) 206 else 200) throw IOException("HTTP ${c.responseCode}")
            val b = c.inputStream.use { it.readBytes() }; if (part != null && b.size != part.second) throw IOException("cut short")
            return b to c.date
        } finally { c.disconnect() }
    }
}
