package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/** A place found nearby or along the route. [price] is pence per litre (fuel), [detourMin] the rough extra time to call there (-1 when not known). */
/** [price] is in pence or cents a litre; [unit] says which ("p" or "€"), so it can be shown the local way (139.9p, €1.789). */
data class Nearby(val place: Place, val dist: Double, val extra: String, val price: Double? = null, val detourMin: Int = -1, val ahead: Boolean = false, val unit: String = "p",
                  /** A charger's id for TomTom's live availability (empty when not known). */
                  val chargeId: String = "",
                  /** Live availability for a charger ([LiveChargers.shown] puts it in the app's language): "8 of 12 free", "No live info", or empty while not asked. */
                  val free: String = "")

/** A fuel price the local way: "139.9p" in the UK, "€1.789" in the euro countries. [price] is in pence or cents a litre. */
fun fmtFuelPrice(price: Double, unit: String): String = when (unit) {
    "€" -> String.format(java.util.Locale.UK, "€%.3f", price / 100.0)
    "c" -> String.format(java.util.Locale.UK, "%.1fc", price)
    else -> String.format(java.util.Locale.UK, "%.1fp", price)
}

/** Free OpenStreetMap queries: speed limits, speed cameras and nearby fuel / charging / parking. */
object Overpass {
    private val endpoints = listOf(
        // fork FR : mail.ru en second : en novembre 2026, kumi et private.coffee ne répondaient plus du tout
        "https://overpass-api.de/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
    )

    /** Fork FR : jusqu'à quand chaque serveur est mis de côté après un échec. */
    private val downUntil = LongArray(endpoints.size)

    /** The server that answered last time is tried first. */
    @Volatile private var preferred = 0

    /** What the last quick query did, for the settings page. */
    @Volatile var lastNote = ""

    /** Runs a query for other parts of the app (route extras, zones). */
    fun query(q: String, connectMs: Int = 10000, readMs: Int = 30000, tries: Int = endpoints.size): JSONArray = run(q, connectMs, readMs, tries)

    /** Big background area queries (the test map's lanes and trees) go one at a time: the servers turn away a phone asking for two at once. */
    private val heavyLock = java.util.concurrent.Semaphore(1)

    /** Held while an [urgent] big query runs: the others wait for it before starting. */
    private val urgentLock = java.util.concurrent.Semaphore(1)

    /**
     * Like [query], for a big background area query: one at a time. An [urgent] one (what the user is looking at, like the lanes) doesn't
     * wait behind the others, which can take minutes when the servers are slow; the others wait for it.
     */
    fun heavyQuery(q: String, connectMs: Int = 10000, readMs: Int = 30000, tries: Int = endpoints.size, urgent: Boolean = false): JSONArray {
        if (urgent) {
            urgentLock.acquire()
            // (not held back by the pause after the others failed: a busy spell for the trees kept the lanes away for up to ten minutes.
            // The lanes wait longer between tries by themselves)
            try { return run(q, connectMs, readMs, tries) } finally { urgentLock.release() }
        }
        heavyLock.acquire()
        try {
            urgentLock.acquire(); urgentLock.release()
            return heavyRun(q, connectMs, readMs, tries)
        } finally { heavyLock.release() }
    }

    /** No big background query before this (elapsedRealtime ms): after every server turned one away, so they aren't asked again and again. */
    @Volatile private var heavyPauseUntil = 0L
    @Volatile private var heavyFails = 0

    private fun heavyRun(q: String, connectMs: Int, readMs: Int, tries: Int): JSONArray {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < heavyPauseUntil) throw IOException("servers busy, waiting ${(heavyPauseUntil - now + 999) / 1000} s (" + lastNote.take(120) + ")")
        try {
            val r = run(q, connectMs, readMs, tries)
            heavyFails = 0
            return r
        } catch (e: IOException) {
            // (1, 2, 4, 8 minutes, then 10)
            heavyFails++
            heavyPauseUntil = android.os.SystemClock.elapsedRealtime() + Math.min(10 * 60_000L, 60_000L shl Math.min(heavyFails - 1, 4))
            throw e
        }
    }

    /** A few words on why a server failed, so every server's reason fits on the status line. */
    internal fun brief(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> "name not found"
        is java.net.SocketTimeoutException -> "no answer in time"
        is java.net.ConnectException -> "refused (too many requests?)"
        is javax.net.ssl.SSLException -> "secure link failed"
        else -> (e.message ?: e.javaClass.simpleName).take(40)
    }

    /** When each server last failed (elapsedRealtime ms, 0 = not lately). */
    private val failedAt = java.util.concurrent.atomic.AtomicLongArray(endpoints.size)
    /** A server that has just failed is tried after the others for this long. */
    private const val COOL_MS = 3 * 60_000L

    /** A short name for the settings page and reports (kumi and private.coffee both start "overpass.", which read as overpass-api.de). */
    private fun label(host: String): String = when {
        host.startsWith("overpass-api.") -> "overpass-api"
        host.endsWith("kumi.systems") -> "kumi"
        host.endsWith("private.coffee") -> "private.coffee"
        else -> host.removePrefix("www.").substringBefore('.')
    }

    /**
     * The servers in the order to try: the one that answered last first, then the rest, with any that failed in the last few minutes
     * at the back (longest ago first, so each search moves on to others). A search with two tries only ever asked the same two
     * servers, so with those two down every search failed and the other two were never asked (GitHub #271).
     */
    internal fun order(preferred: Int, failedAt: LongArray, now: Long): List<Int> {
        val all = failedAt.indices.map { (preferred + it) % failedAt.size }
        val (cool, fresh) = all.partition { failedAt[it] != 0L && now - failedAt[it] < COOL_MS }
        return fresh + cool.sortedBy { failedAt[it] }
    }

    private fun run(query: String, connectMs: Int = 8000, readMs: Int = 18000, tries: Int = endpoints.size): JSONArray {
        val errors = ArrayList<String>()
        val order = order(preferred, LongArray(endpoints.size) { failedAt.get(it) }, android.os.SystemClock.elapsedRealtime())
        for (idx in order.take(minOf(tries, endpoints.size))) {
            val ep = endpoints[idx]
            val host = ep.removePrefix("https://").substringBefore('/')
            try {
                val body = Http.text(ep, "POST", "data=" + URLEncoder.encode(query, "UTF-8"), "application/x-www-form-urlencoded",
                    connectMs = connectMs, readMs = readMs, what = "Overpass " + label(host))
                // (a server that turns a query away answers with a page instead of data: say why in plain words)
                if (body.trimStart().startsWith("<")) {
                    if (body.contains("rate_limited", true) || body.contains("Too Many Requests", true)) {
                        // (asking it again soon only makes it worse: left alone for ten minutes)
                        failedAt.set(idx, android.os.SystemClock.elapsedRealtime() + 7 * 60_000L)
                        throw IOException("too many requests")
                    }
                    throw IOException(if (body.contains("timeout", true) || body.contains("timed out", true)) "too busy" else "error page")
                }
                val j = JSONObject(body)
                // a busy server often answers "OK" with no results and a note saying it gave up: that's a failure, not "nothing here"
                val remark = j.optString("remark")
                if (remark.contains("error", true) || remark.contains("timed out", true) || remark.contains("out of memory", true) || remark.contains("timeout", true))
                    throw IOException("busy (" + remark.take(50) + ")")
                val els = j.optJSONArray("elements") ?: JSONArray()
                preferred = idx
                failedAt.set(idx, 0L)
                lastNote = label(host) + " ok"
                return els
            } catch (e: Exception) {
                if (failedAt.get(idx) <= android.os.SystemClock.elapsedRealtime()) failedAt.set(idx, android.os.SystemClock.elapsedRealtime())
                errors += label(host) + ": " + brief(e)
            }
        }
        lastNote = errors.joinToString("; ")
        throw IOException(errors.joinToString("; "))
    }

    /**
     * The street a house address is on, from its name: "12 Acacia Avenue" (or "12a", "Flat 3, 12 Acacia Avenue") and
     * "Hauptstraße 12" both give the street; null when the name isn't a house number and a street.
     */
    fun streetOf(name: String): String? {
        val t = name.trim()
        val a = Regex("^(?:.*?,\\s*)?\\d+[A-Za-z]?(?:[-/]\\d+[A-Za-z]?)?\\s+([^,\\d][^,]*)$").find(t)?.groupValues?.get(1)
            ?: Regex("^([^,\\d][^,]*?)\\s+\\d+[A-Za-z]?$").find(t)?.groupValues?.get(1)
        return a?.trim()?.takeIf { it.length >= 3 && it.any { ch -> ch.isLetter() } }
    }

    /**
     * The nearest point on a road called [street] within [radius] m of [p], or null. For a house address: the address point is
     * often in the middle of the plot, and the route then ended on whichever road was nearest to that, which could be the one
     * behind the house rather than the one it's on. A few seconds at most (it's asked before the route is planned).
     */
    fun nearestOnStreet(p: LL, street: String, radius: Int = 150): LL? = try {
        val esc = street.replace("\\", "\\\\").replace("\"", "\\\"")
        val els = run("[out:json][timeout:5];way(around:$radius,${p.lat},${p.lon})[\"highway\"][\"name\"=\"$esc\"];out geom;", 2500, 4000, 2)
        val kx = 111320.0 * Math.cos(Math.toRadians(p.lat)); val ky = 110540.0
        var best: LL? = null; var bd = Double.MAX_VALUE
        for (i in 0 until els.length()) {
            val g = els.optJSONObject(i)?.optJSONArray("geometry") ?: continue
            for (k in 0 until g.length() - 1) {
                val a = g.optJSONObject(k) ?: continue; val b = g.optJSONObject(k + 1) ?: continue
                val ax = (a.optDouble("lon") - p.lon) * kx; val ay = (a.optDouble("lat") - p.lat) * ky
                val bx = (b.optDouble("lon") - p.lon) * kx; val by = (b.optDouble("lat") - p.lat) * ky
                val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
                val f = if (l2 <= 0.0) 0.0 else (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val x = ax + dx * f; val y = ay + dy * f; val d = x * x + y * y
                if (d < bd) { bd = d; best = LL(p.lat + y / ky, p.lon + x / kx) }
            }
        }
        best
    } catch (e: Exception) { null }

    private const val MPH = 0.44704

    /** Country of a position, from where it is rather than the head unit's language setting (which is often en-US). */
    fun countryAt(p: LL): String {
        val inGb = p.lat in 49.8..60.9 && p.lon in -8.7..1.8 &&
            !(p.lon < -5.4 && (p.lat < 54.0 || p.lon < -8.2 || (p.lon < -7.25 && p.lat > 54.65)))
        // elsewhere: the country found from your position (it used to fall back to the phone's language region, so an English (UK)
        // phone in France got British speed-limit rules, GitHub)
        return if (inGb) "GB" else knownCountry.ifBlank { java.util.Locale.getDefault().country }
    }

    /** The country you're in, as found from your position (set by the app as soon as it knows). */
    /** Like [countryAt] but with no guess from the phone's language: blank when the country isn't known yet. */
    fun countryHere(p: LL): String {
        val c = countryAt(p)
        return if (c == "GB" || knownCountry.isNotBlank()) c else ""
    }

    @Volatile var knownCountry: String = ""

    /** UK limits are only ever 20, 30, 40, 50, 60 or 70 mph (plus 5, 10, 15 in car parks and yards). */
    private val gbMph = intArrayOf(5, 10, 15, 20, 30, 40, 50, 60, 70)
    private fun snapGb(ms: Double): Double {
        val mph = ms / MPH
        var best = gbMph[0]
        for (v in gbMph) if (Math.abs(v - mph) < Math.abs(best - mph) - 1e-9) best = v
        return best * MPH
    }

    fun parseSpeed(s: String, country: String): Double? {
        val t = s.trim().lowercase()
        if (country == "GB") {
            when (t) {
                "gb:nsl_single", "uk:nsl_single" -> return 60 * MPH
                "gb:nsl_dual", "uk:nsl_dual", "gb:motorway", "uk:motorway" -> return 70 * MPH
                "gb:urban", "uk:urban", "gb:nsl_restricted", "uk:nsl_restricted" -> return 30 * MPH
            }
        }
        val m = Regex("^(\\d+)\\s*(mph|km/h|kmh|kph)?$").find(t) ?: return null
        val v = m.groupValues[1].toDouble()
        val unit = m.groupValues[2]
        // in Britain every limit is in mph, even when the mapper left the unit off
        if (country == "GB") return snapGb(if (unit == "mph" || unit.isEmpty()) v * MPH else v / 3.6)
        return if (unit == "mph") v * MPH else v / 3.6
    }

    /**
     * A limit for the road at a point. [wayId] identifies the stretch of road (a new one usually means the limit may change),
     * [names] holds its name and road numbers (to check another source is talking about the same road), and [sure] says the
     * road was matched closely and runs the way you are heading.
     */
    class Limit(val ms: Double, val estimated: Boolean, val road: String = "", val wayId: Long = 0L, val names: List<String> = emptyList(), val sure: Boolean = false)

    /** The last speed-limit lookup was answered from a downloaded area (not the network), for the problem report. */
    @Volatile var lastLocal = false

    /** Set when the last speed-limit lookup failed (no network, server busy…), null when it worked. */
    @Volatile var lastError: String? = null

    private val driveable = setOf(
        "motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link", "secondary", "secondary_link",
        "tertiary", "tertiary_link", "unclassified", "residential", "living_street", "service", "road",
    )

    /** Typical limit for a road without a posted one, from its type and the country (m/s). */
    private fun estimate(tags: JSONObject, country: String): Double? {
        val hw = tags.optString("highway")
        if (hw !in driveable) return null
        val link = hw.endsWith("_link")
        val base = hw.removeSuffix("_link")
        val lit = tags.optString("lit") == "yes"
        val oneway = tags.optString("oneway") == "yes"
        val mph = 0.44704
        val kmh = 1.0 / 3.6
        return when (country) {
            "GB" -> when (base) {
                "motorway" -> if (link) 50 * mph else 70 * mph
                "trunk", "primary", "secondary", "tertiary", "unclassified" ->
                    if (link) 40 * mph else if (lit) 30 * mph else if (oneway && (base == "trunk" || base == "primary")) 70 * mph else 60 * mph
                "residential" -> 30 * mph
                "living_street" -> 20 * mph
                "service" -> 10 * mph
                else -> 30 * mph
            }
            "US" -> when (base) {
                "motorway" -> if (link) 45 * mph else 65 * mph
                "trunk", "primary" -> if (lit) 35 * mph else 55 * mph
                "secondary", "tertiary" -> if (lit) 30 * mph else 45 * mph
                "unclassified" -> 35 * mph
                "residential" -> 25 * mph
                "living_street" -> 10 * mph
                else -> 15 * mph
            }
            else -> when (base) {
                "motorway" -> if (link) 60 * kmh else 130 * kmh
                "trunk", "primary" -> if (link) 60 * kmh else if (lit) 50 * kmh else 100 * kmh
                "secondary", "tertiary", "unclassified" -> if (link) 50 * kmh else if (lit) 50 * kmh else 80 * kmh
                "residential" -> 30 * kmh
                "living_street" -> 10 * kmh
                else -> 20 * kmh
            }
        }
    }

    /** A road: its OpenStreetMap id, tags and shape. */
    class Way(val id: Long, val tags: JSONObject, val g: List<LL>) {
        /** south, west, north, east of the shape (worked out once) */
        val box: DoubleArray by lazy {
            var s = 90.0; var w = 180.0; var n = -90.0; var e = -180.0
            for (p in g) { s = minOf(s, p.lat); n = maxOf(n, p.lat); w = minOf(w, p.lon); e = maxOf(e, p.lon) }
            doubleArrayOf(s, w, n, e)
        }
    }

    /** Roads from a downloaded area (set by the engine): null when no downloaded area covers the spot, so the online search is used. */
    @Volatile var localWays: ((LL) -> List<Way>?)? = null
    /** The same roads fetched a small square at a time (set by the engine, see [LimitFiles]): null when they aren't known just now. */
    @Volatile var fileWays: ((LL, Double) -> List<Way>?)? = null
    /** The last speed-limit lookup was answered from those squares, for the problem report. */
    @Volatile var lastFile = false
    private var cacheAt: LL? = null
    @Volatile private var cacheWays: List<Way> = emptyList()

    private fun bearingOf(a: LL, b: LL): Double {
        val dy = b.lat - a.lat
        val dx = (b.lon - a.lon) * Math.cos(Math.toRadians(a.lat))
        return (Math.toDegrees(Math.atan2(dx, dy)) + 360.0) % 360.0
    }

    /** Loads the roads around [p] once and keeps them, so the next few hundred metres of lookups need no network at all. (280 m round:
     *  with no route, a slow server left the next stretch unknown and the limit changed late, GitHub #600; up to 260 roads, as many
     *  more as the bigger area holds, so a busy town centre doesn't lose the road you're on) */
    private fun loadWays(centre: LL): List<Way> {
        val els = run("[out:json][timeout:10];way(around:280,${centre.lat},${centre.lon})[\"highway\"];out tags geom 260;")
        val out = ArrayList<Way>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val tags = e.optJSONObject("tags") ?: continue
            if (tags.optString("highway") !in driveable) continue
            val g = e.optJSONArray("geometry") ?: continue
            val pts = (0 until g.length()).mapNotNull { n -> g.optJSONObject(n)?.let { o -> LL(o.getDouble("lat"), o.getDouble("lon")) } }
            if (pts.size >= 2) out += Way(e.optLong("id", 0L), tags, pts)
        }
        return out
    }

    /**
     * Speed limit of the road at [p]: the posted one when OpenStreetMap has it, otherwise the usual limit for that kind of road.
     * [heading] (degrees, or negative when unknown) is used to prefer the road you are driving along over one that crosses it.
     */
    fun speedLimit(p: LL, heading: Double = -1.0, country: String = countryAt(p)): Limit? = try {
        // a downloaded area with speed limits covers this spot: its roads, straight from the file (no network)
        // (an area is a box: just over its border it covers the spot but has no roads there, so the squares are tried then too)
        val down = try { localWays?.invoke(p) } catch (e: Throwable) { null }
        val filed = if (down.isNullOrEmpty()) (try { fileWays?.invoke(p, heading) } catch (e: Throwable) { null }) else null
        val local = filed ?: down
        lastLocal = filed == null && down != null; lastFile = filed != null
        if (local != null) { cacheWays = local; cacheAt = null }
        val c0 = cacheAt
        if (local == null && (c0 == null || Geo.dist(c0, p) > 150.0)) {
            // fetch well ahead of the car so the next stretch is already known (one download covers a few hundred metres)
            val ah = if (heading >= 0) 110.0 else 0.0
            val ahead = LL(p.lat + ah * Math.cos(Math.toRadians(heading)) / 111320.0, p.lon + ah * Math.sin(Math.toRadians(heading)) / (111320.0 * Math.cos(Math.toRadians(p.lat))))
            try { cacheWays = loadWays(ahead); cacheAt = ahead }
            catch (e: Exception) { if (c0 == null || Geo.dist(c0, p) > 210.0) throw e }
        }
        lastError = null
        matchLimit(cacheWays, p, heading, country)
    } catch (e: Exception) { lastError = e.message ?: e.javaClass.simpleName; null }

    /**
     * The limit of the road among [ways] that [p] is on, heading [heading] (degrees, or negative when unknown): the posted one when
     * OpenStreetMap has it, otherwise the usual limit for that kind of road. Null when no road is close enough.
     */
    fun matchLimit(ways: List<Way>, p: LL, heading: Double, country: String): Limit? {
        var best: Way? = null
        var bd = 1e9; var bDist = 1e9; var bDiff = 90.0; var bAligned = false
        val mLat = 111320.0
        val mLon = 111320.0 * Math.cos(Math.toRadians(p.lat))
        for (w in ways) {
            var d = 1e9; var brg = 0.0
            for (n in 0 until w.g.size - 1) {
                val a = w.g[n]; val b = w.g[n + 1]
                val ax = (a.lon - p.lon) * mLon; val ay = (a.lat - p.lat) * mLat
                val bx = (b.lon - p.lon) * mLon; val by = (b.lat - p.lat) * mLat
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                val t = if (l2 > 0) ((-ax * dx - ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                val ex = ax + t * dx; val ey = ay + t * dy
                val dd = Math.hypot(ex, ey)
                if (dd < d) { d = dd; brg = bearingOf(a, b) }
            }
            var pen = if (w.tags.optString("highway") in setOf("service", "living_street")) 15.0 else 0.0
            var diff = 90.0
            var aligned = heading < 0
            if (heading >= 0 && d < 60.0) {
                diff = Math.abs(((brg - heading + 540.0) % 360.0) - 180.0)   // 0 = same way as the road is drawn, 180 = opposite
                val oneway = w.tags.optString("oneway") == "yes"
                aligned = if (oneway) diff <= 30.0 else (diff >= 150.0 || diff <= 30.0)
                val back = oneway && diff >= 150.0
                // Never borrow a crossing road's limit, or the limit of a one-way road running against us.
                // A short period with no limit is safer than showing a nearby road's unrelated limit.
                if (back || diff in 55.0..125.0) continue
                // (a road only a little off our heading, on a bend or with a shaky heading at low speed, is marked down rather than
                // dropped: dropping it left no road at all, so the limit disappeared in slow traffic and at junctions)
                if (!aligned) pen += 12.0
            }
            if (d + pen < bd) { bd = d + pen; best = w; bDist = d; bDiff = diff; bAligned = aligned }
        }
        val w = (if (bd <= 30.0) best else null) ?: return null
        return w.tags.let { t ->
            // a limit that differs by direction: forward is the way the road is drawn
            val dirKey = if (heading >= 0 && bDiff > 90.0) "maxspeed:backward" else "maxspeed:forward"
            // heading not known: if the two directions differ, the lower is the safer one to show
            val bothWays = if (heading < 0) listOfNotNull(parseSpeed(t.optString("maxspeed:forward"), country), parseSpeed(t.optString("maxspeed:backward"), country)).minOrNull() else null
            val posted = bothWays ?: parseSpeed(t.optString(dirKey), country)
                ?: parseSpeed(t.optString("maxspeed"), country)
                ?: parseSpeed(t.optString("maxspeed:type"), country)
                ?: parseSpeed(t.optString("source:maxspeed"), country)
                ?: zoneSpeed(t.optString("maxspeed").ifBlank { t.optString("zone:maxspeed").ifBlank { t.optString("source:maxspeed") } }, country)
            val ref = t.optString("ref").split(";").firstOrNull()?.trim().orEmpty()
            val nm = t.optString("name").trim()
            val major = t.optString("highway") in setOf("motorway", "trunk", "primary", "motorway_link", "trunk_link")
            val road = if (major && ref.isNotBlank()) ref else nm.ifBlank { ref }
            val names = (listOf(nm) + t.optString("ref").split(";").map { it.trim() }).filter { it.isNotBlank() }
            val sure = bDist <= 18.0 && bAligned
            // a stretch nobody has put a limit on (a bridge, a few metres by a junction) between two of the same road with the same
            // limit: that limit. The sign went away for a moment on them. (Checked on roads whose limit is known: right 99 times in 100)
            val between = if (posted == null && t.optString("maxspeed").isBlank() && t.optString(dirKey).isBlank()) bothSides(ways, w, country) else null
            // Germany: "no limit" (maxspeed=none) on a road that isn't a motorway is the 100 km/h of the open road, not "no limit": without
            // this the 70 before the sign stayed up, or nothing showed (TheHairforce, GitHub #351)
            val deOpen = if (posted == null && country == "DE" && t.optString("maxspeed").trim().lowercase() == "none" &&
                t.optString("highway") !in setOf("motorway", "motorway_link", "trunk", "trunk_link")) 100.0 / 3.6 else null
            if (posted != null) Limit(posted, false, road, w.id, names, sure)
            else if (between != null) Limit(between, false, road, w.id, names, sure)
            else if (deOpen != null) Limit(deOpen, false, road, w.id, names, sure)
            else estimate(t, country)?.let { Limit(if (country == "GB") snapGb(it) else it, true, road, w.id, names, sure) }
                ?: Limit(-1.0, true, road, w.id, names, sure)
        }
    }

    /** The one limit of the same road (its name, or its number) at both ends of [w], or null. */
    private fun bothSides(ways: List<Way>, w: Way, country: String): Double? {
        val name = w.tags.optString("name"); val ref = w.tags.optString("ref"); val hw = w.tags.optString("highway")
        if ((name.isBlank() && ref.isBlank()) || w.g.first() == w.g.last()) return null
        fun at(end: LL): Double? {
            var got: Double? = null
            for (o in ways) {
                if (o === w || o.id == w.id || o.tags.optString("highway") != hw) continue
                if (if (name.isNotBlank()) o.tags.optString("name") != name else o.tags.optString("ref") != ref) continue
                if (o.g.first() != end && o.g.last() != end) continue
                if (o.tags.optString("maxspeed:forward").isNotBlank() || o.tags.optString("maxspeed:backward").isNotBlank()) return null
                val v = parseSpeed(o.tags.optString("maxspeed"), country) ?: continue
                if (got != null && Math.abs(got - v) > 0.1) return null
                got = v
            }
            return got
        }
        val a = at(w.g.first()) ?: return null
        val b = at(w.g.last()) ?: return null
        return if (Math.abs(a - b) < 0.1) a else null
    }

    /**
     * The roads along [line] (a stretch of route ahead), in one small request, so the limits on the way can be read before you get
     * there (for the sign on the map where the limit changes, when the route itself came without limits). Only roads cars use are asked
     * for: footpaths and cycleways took up most of the answer in a town.
     */
    fun waysAlong(line: List<LL>): List<Way> {
        if (line.size < 2) return emptyList()
        val coords = line.joinToString(",") { String.format(java.util.Locale.US, "%.6f,%.6f", it.lat, it.lon) }
        val els = run("[out:json][timeout:15];way(around:25,$coords)[\"highway\"~\"^(${driveable.joinToString("|")})$\"];out tags geom 1200;", 10000, 20000, 2)
        val out = ArrayList<Way>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val tags = e.optJSONObject("tags") ?: continue
            if (tags.optString("highway") !in driveable) continue
            val g = e.optJSONArray("geometry") ?: continue
            val pts = (0 until g.length()).mapNotNull { n -> g.optJSONObject(n)?.let { o -> LL(o.getDouble("lat"), o.getDouble("lon")) } }
            if (pts.size >= 2) out += Way(e.optLong("id", 0L), tags, pts)
        }
        return out
    }

    /** Limits given as a zone ("DE:urban", "FR:rural", "DE:zone30"): the usual urban limit is 50 km/h almost everywhere in Europe. */
    private fun zoneSpeed(v: String, country: String): Double? {
        val t = v.trim().lowercase()
        if (!t.contains(':')) return null
        val kind = t.substringAfter(':')
        Regex("zone:?(\\d+)").find(kind)?.let { return it.groupValues[1].toDouble().let { n -> if (country == "GB" || country == "US") n * MPH else n / 3.6 } }
        if (country == "GB" || country == "US") return null
        return when (kind) {
            "urban" -> 50.0 / 3.6
            "living_street" -> 20.0 / 3.6
            "motorway" -> when (country) { "DE" -> null; else -> 130.0 / 3.6 }
            // (Germany: outside towns the limit for cars is 100 km/h, which is what "DE:rural" and the end-of-all-limits sign mean on an ordinary road, GitHub #351)
            "rural" -> if (country == "DE") 100.0 / 3.6 else null
            else -> null      // "rural" differs too much between countries to guess
        }
    }

    /**
     * The nearest point on a road running your way (within 24 m), from the roads already loaded for the speed limit (downloaded or
     * looked up), or null when none are loaded near [p]. Cheap, and never waits on the map.
     */
    fun snapToRoad(p: LL, heading: Double): LL? {
        val ways = cacheWays
        if (ways.isEmpty()) return null
        val mLat = 111320.0
        val mLon = 111320.0 * Math.cos(Math.toRadians(p.lat))
        // a road your way is looked for up to 45 m off: beyond 24 m it's only taken when the nearer road is the other carriageway of
        // a divided road (a GPS drifting towards the middle put the arrow on the opposite side, going against the traffic)
        var best: LL? = null; var bd = 45.0
        var againstNear = false
        for (w in ways) {
            val b = w.box
            if (p.lat < b[0] - 0.0005 || p.lat > b[2] + 0.0005 || p.lon < b[1] - 0.0008 || p.lon > b[3] + 0.0008) continue
            // a one-way road (each side of a dual carriageway is mapped as one) only counts going its own way, so the arrow goes
            // on your side of a divided road instead of whichever side the GPS happened to be nearer
            val ow = w.tags.optString("oneway")
            val hw = w.tags.optString("highway")
            val oneway = ow == "yes" || ow == "true" || ow == "1" || ow == "-1" || hw == "motorway"
            for (n in 0 until w.g.size - 1) {
                val a = w.g[n]; val c = w.g[n + 1]
                val ax = (a.lon - p.lon) * mLon; val ay = (a.lat - p.lat) * mLat
                val bx = (c.lon - p.lon) * mLon; val by = (c.lat - p.lat) * mLat
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d >= bd) continue
                var diff = Math.abs(bearingOf(a, c) - heading) % 360.0
                if (diff > 180.0) diff = 360.0 - diff
                if (diff > 35.0 && diff < 145.0) continue
                if (oneway && (if (ow == "-1") diff <= 35.0 else diff >= 145.0)) { if (d < 24.0) againstNear = true; continue }
                bd = d
                best = LL(p.lat + (ay + dy * t) / mLat, p.lon + (ax + dx * t) / mLon)
            }
        }
        if (bd > 24.0) {
            // only the other carriageway close by and nothing your way: stay where the GPS says rather than letting the map's own
            // road snapping (which doesn't know one-way roads) put the arrow on the wrong side
            if (best == null) return if (againstNear) p else null
            if (!againstNear) return null
        }
        return best
    }

    /** The next [metres] of the road at [p] (already on it), heading [heading], from the same roads; null when that isn't known. */
    internal fun roadAhead(p: LL, heading: Double, metres: Double): RoadAhead.Path? {
        val ways = cacheWays
        if (ways.isEmpty()) return null
        val d = (metres + 60.0) / 111320.0; val dx = d / Math.max(0.05, Math.cos(Math.toRadians(p.lat)))
        val lines = ways.filter { w -> val b = w.box; p.lat > b[0] - d && p.lat < b[2] + d && p.lon > b[1] - dx && p.lon < b[3] + dx }.map { w ->
            val ow = w.tags.optString("oneway"); val g = if (ow == "-1") w.g.asReversed() else w.g
            RoadAhead.Line(DoubleArray(g.size * 2) { i -> g[i / 2].let { if (i % 2 == 0) it.lat else it.lon } }, ow == "yes" || ow == "true" || ow == "1" || ow == "-1" || w.tags.optString("highway") == "motorway")
        }
        return RoadAhead.path(p.lat, p.lon, heading, metres, lines)
    }

    /**
     * True when the nearest road under you is one-way and you are heading against it, with no road going your way just as close.
     * Uses the roads already loaded for the speed limit, so it needs no extra download.
     */
    fun wrongWay(p: LL, heading: Double): Boolean {
        val ways = cacheWays
        if (ways.isEmpty()) return false
        val mLat = 111320.0
        val mLon = 111320.0 * Math.cos(Math.toRadians(p.lat))
        var aligned = 1e9; var against = 1e9
        for (w in ways) {
            var d = 1e9; var brg = 0.0
            for (n in 0 until w.g.size - 1) {
                val a = w.g[n]; val b = w.g[n + 1]
                val ax = (a.lon - p.lon) * mLon; val ay = (a.lat - p.lat) * mLat
                val bx = (b.lon - p.lon) * mLon; val by = (b.lat - p.lat) * mLat
                val dx = bx - ax; val dy = by - ay
                val l2 = dx * dx + dy * dy
                val t = if (l2 > 0) ((-ax * dx - ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                val dd = Math.hypot(ax + t * dx, ay + t * dy)
                if (dd < d) { d = dd; brg = bearingOf(a, b) }
            }
            if (d > 40.0) continue
            val ow = w.tags.optString("oneway")
            val hw = w.tags.optString("highway")
            val jn = w.tags.optString("junction")
            val oneway = ow == "yes" || ow == "true" || ow == "1" || ow == "-1" || jn == "roundabout" || jn == "circular" || hw == "motorway" || hw == "motorway_link"
            var diff = Math.abs(((brg - heading + 540.0) % 360.0) - 180.0)   // 0 = same way as the line is drawn
            if (ow == "-1") diff = 180.0 - diff
            if (!oneway) { if (diff <= 35.0 || diff >= 145.0) aligned = minOf(aligned, d) }
            else if (diff <= 35.0) aligned = minOf(aligned, d)
            else if (diff >= 150.0) against = minOf(against, d)
        }
        // right on a one-way road going against it, with no road your way anywhere near (a divided road's own side is usually within
        // 15-30 m: GPS drifting towards the middle used to put you "on" the other side and warn about going the wrong way)
        return against < 6.0 && aligned > 40.0
    }

    /** Traffic signals inside a box (used to draw traffic lights on the map). */
    fun signals(minLat: Double, minLon: Double, maxLat: Double, maxLon: Double): List<LL> = run("[out:json][timeout:15];node($minLat,$minLon,$maxLat,$maxLon)[\"highway\"=\"traffic_signals\"];out skel 400;", 10000, 20000, 2).let { els ->
        (0 until els.length()).mapNotNull {
            val e = els.getJSONObject(it)
            if (e.has("lat") && e.has("lon")) LL(e.getDouble("lat"), e.getDouble("lon")) else null
        }
    }

    /**
     * Which way each known speed camera checks traffic (degrees, 0 = north), from OpenStreetMap's direction tag, keyed by [camKey].
     * Cameras without one aren't in here (they count for both directions).
     */
    val camDir = java.util.concurrent.ConcurrentHashMap<Long, Double>()

    fun camKey(p: LL): Long = Math.round(p.lat * 1e5) * 1000003L + Math.round(p.lon * 1e5)

    private val cardinal = mapOf("N" to 0.0, "NNE" to 22.5, "NE" to 45.0, "ENE" to 67.5, "E" to 90.0, "ESE" to 112.5, "SE" to 135.0, "SSE" to 157.5,
        "S" to 180.0, "SSW" to 202.5, "SW" to 225.0, "WSW" to 247.5, "W" to 270.0, "WNW" to 292.5, "NW" to 315.0, "NNW" to 337.5)

    /** A direction tag as degrees, or null when it's missing or covers both ways ("90;270", "both", "forward" along an unknown road). */
    fun parseDir(v: String?): Double? {
        val t = v?.trim()?.uppercase() ?: return null
        if (t.isEmpty() || t.contains(';')) return null
        cardinal[t]?.let { return it }
        return t.toDoubleOrNull()?.let { ((it % 360.0) + 360.0) % 360.0 }
    }

    /** Cameras that check traffic lights (enforcement=traffic_signals), by [camKey]: drawn and announced as red-light cameras (GitHub #529). */
    val redLight: MutableSet<Long> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    fun isRedLight(p: LL) = camKey(p) in redLight

    private fun noteDir(p: LL, tags: JSONObject?) {
        if (tags?.optString("enforcement") == "traffic_signals") redLight.add(camKey(p))
        val d = parseDir(tags?.optString("direction")?.ifBlank { null } ?: tags?.optString("camera:direction"))
        if (d != null) camDir[camKey(p)] = d
    }

    /**
     * Most red-light cameras on OpenStreetMap are an enforcement relation (type=enforcement, enforcement=traffic_signals) whose
     * "device" member is the camera, rather than a tag on the camera itself (GitHub #529). This query part finds those relations in
     * [area] (an Overpass filter such as "(around:500,52.1,4.3)") and their cameras; with [redLightIds] the results are told apart.
     */
    private fun redLightRels(area: String) =
        "rel$area[\"type\"=\"enforcement\"][\"enforcement\"=\"traffic_signals\"]->.rl;.rl out;node(r.rl:\"device\");out;"

    /** The node ids that red-light relations in [els] name as their camera. */
    private fun redLightIds(els: org.json.JSONArray): Set<Long> {
        val ids = HashSet<Long>()
        for (i in 0 until els.length()) {
            val e = els.optJSONObject(i) ?: continue
            if (e.optString("type") != "relation") continue
            val m = e.optJSONArray("members") ?: continue
            for (j in 0 until m.length()) {
                val x = m.optJSONObject(j) ?: continue
                if (x.optString("type") == "node" && x.optString("role") == "device") ids += x.optLong("ref")
            }
        }
        return ids
    }

    /** The cameras in [els] (nodes with a position), noting each one's direction and whether it is a red-light camera. */
    private fun cameraNodes(els: org.json.JSONArray): List<LL> {
        val red = redLightIds(els)
        val seen = HashSet<Long>()
        val out = ArrayList<LL>()
        for (i in 0 until els.length()) {
            val e = els.optJSONObject(i) ?: continue
            if (!e.has("lat") || !e.has("lon")) continue
            if (e.has("id") && !seen.add(e.optLong("id"))) continue
            val p = LL(e.getDouble("lat"), e.getDouble("lon"))
            if (e.optLong("id", -1L) in red) redLight.add(camKey(p))
            noteDir(p, e.optJSONObject("tags"))
            out += p
        }
        return out
    }

    /** Big background searches (along the route) go one at a time, so they don't crowd out the quick ones or get the app refused. */
    private val bgGate = java.util.concurrent.Semaphore(1, true)

    /** Traffic lights and speed cameras within [radius] metres of the line through [pts], in one request. Throws on failure. */
    fun routeFeatures(pts: List<LL>, radius: Int): Pair<List<LL>, List<LL>> {
        val line = pts.joinToString(",") { String.format(java.util.Locale.US, "%.6f,%.6f", it.lat, it.lon) }
        val q = "[out:json][timeout:25];(node(around:$radius,$line)[\"highway\"=\"traffic_signals\"];node(around:$radius,$line)[\"highway\"=\"speed_camera\"];node(around:$radius,$line)[\"enforcement\"=\"traffic_signals\"];);out 3000;${redLightRels("(around:$radius,$line)")}"
        bgGate.acquire()
        val els = try { run(q, 12000, 35000) } finally { bgGate.release() }
        val sig = ArrayList<LL>(); val cam = ArrayList<LL>()
        val red = redLightIds(els)
        val seen = HashSet<Long>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            if (!e.has("lat") || !e.has("lon")) continue
            if (e.has("id") && !seen.add(e.optLong("id"))) continue
            val p = LL(e.getDouble("lat"), e.getDouble("lon"))
            val tags = e.optJSONObject("tags")
            val hw = tags?.optString("highway")
            // (red-light cameras are mapped as enforcement=traffic_signals on the camera or traffic light itself, or as the camera of
            // an enforcement relation, GitHub #529)
            val relCam = e.optLong("id", -1L) in red
            if (relCam) redLight.add(camKey(p))
            val redLight = tags?.optString("enforcement") == "traffic_signals"
            if (hw == "speed_camera" || redLight || relCam) { cam += p; noteDir(p, tags) }
            if (hw == "traffic_signals") sig += p
        }
        return sig to cam
    }

    /** Speed cameras within [radius] m of [p]; null when the lookup failed (so the ones already shown are kept, not wiped). */
    /** Fork FR : la dernière recherche de radars (serveur, nombre), pour les rapports. */
    @Volatile var camNote = ""

    fun cameras(p: LL, radius: Int): List<LL>? = try {
        val q = "[out:json][timeout:15];(node(around:$radius,${p.lat},${p.lon})[\"highway\"=\"speed_camera\"];node(around:$radius,${p.lat},${p.lon})[\"enforcement\"=\"traffic_signals\"];);out;${redLightRels("(around:$radius,${p.lat},${p.lon})")}"
        var els = run(q, 10000, 20000)
        camNote = "${lastNote} : ${els.length()}"
        // fork FR : un serveur de secours a répondu « aucun radar » là où il y en a : on redemande aux autres serveurs
        if (els.length() == 0 && preferred != 0) {
            val was = preferred
            preferred = (was + 1) % endpoints.size
            try { val e2 = run(q, 10000, 20000, endpoints.size - 1); camNote += " puis ${lastNote} : ${e2.length()}"; if (e2.length() > 0) els = e2 else preferred = was }
            catch (e: Exception) { preferred = was; camNote += " puis échec" }
        }
        cameraNodes(els)
    } catch (e: Exception) { null }

    /**
     * Number-plate (ALPR) cameras within [radius] m of [p], such as Flock's, as mapped on OpenStreetMap (man_made=surveillance with
     * surveillance:type=ALPR), each with what it is ("Flock Safety"). Null when the lookup failed.
     */
    fun alpr(p: LL, radius: Int): List<Pair<LL, String>>? = try {
        val els = run("[out:json][timeout:15];node(around:$radius,${p.lat},${p.lon})[\"surveillance:type\"=\"ALPR\"];out;", 10000, 20000)
        (0 until els.length()).mapNotNull {
            val e = els.getJSONObject(it)
            if (!e.has("lat") || !e.has("lon")) return@mapNotNull null
            val t = e.optJSONObject("tags")
            val who = listOf("manufacturer", "brand", "operator").firstNotNullOfOrNull { k -> t?.optString(k)?.takeIf { v -> v.isNotBlank() } }.orEmpty()
            LL(e.getDouble("lat"), e.getDouble("lon")) to who
        }
    } catch (e: Exception) { null }

    /** Speed cameras inside a bounding box (used to find the ones along a route). */
    fun camerasIn(minLat: Double, minLon: Double, maxLat: Double, maxLon: Double): List<LL> = try {
        val els = run("[out:json][timeout:15];(node($minLat,$minLon,$maxLat,$maxLon)[\"highway\"=\"speed_camera\"];node($minLat,$minLon,$maxLat,$maxLon)[\"enforcement\"=\"traffic_signals\"];);out;${redLightRels("($minLat,$minLon,$maxLat,$maxLon)")}")
        cameraNodes(els)
    } catch (e: Exception) { emptyList() }

    /** OpenStreetMap filter for each kind of place that can be searched for nearby or along the route. */
    private fun filterOf(kind: String): String = filtersOf(kind).first()

    /** A kind can need more than one filter (lorry parks: car parks for lorries, and services that take them). */
    private fun filtersOf(kind: String): List<String> = when (kind) {
        "lorrypark" -> listOf("[\"amenity\"=\"parking\"][\"hgv\"~\"^(designated|yes)$\"]", "[\"highway\"=\"services\"][\"hgv\"~\"^(designated|yes)$\"]",
            "[\"amenity\"=\"parking\"][\"parking\"=\"truck\"]")
        // fork FR : les toilettes publiques, plus celles des stations-service et des aires (toilets=yes)
        "toilets" -> listOf("[\"amenity\"=\"toilets\"][\"access\"!~\"^(private|no)$\"]",
            "[\"amenity\"=\"fuel\"][\"toilets\"=\"yes\"]", "[\"highway\"~\"^(services|rest_area)$\"][\"toilets\"=\"yes\"]")
        else -> listOf(oneFilter(kind))
    }

    private fun oneFilter(kind: String): String = when (kind) {
        "fuel" -> "[\"amenity\"=\"fuel\"]"
        // stations mapped as selling bioethanol (E85)
        "fuel_e85" -> "[\"amenity\"=\"fuel\"][\"fuel:e85\"=\"yes\"]"
        // stations mapped as selling LPG (autogas)
        "fuel_lpg" -> "[\"amenity\"=\"fuel\"][\"fuel:lpg\"=\"yes\"]"
        "charging" -> "[\"amenity\"=\"charging_station\"]"
        "food" -> "[\"amenity\"~\"^(restaurant|fast_food)$\"]"
        "coffee" -> "[\"amenity\"=\"cafe\"]"
        "groceries" -> "[\"shop\"~\"^(supermarket|convenience|grocery)$\"]"
        "toilets" -> "[\"amenity\"=\"toilets\"]"
        "services" -> "[\"highway\"~\"^(services|rest_area)$\"]"
        // motorway service areas only, without rest areas and lay-bys (the Motorway services filter, #446)
        "services_mw" -> "[\"highway\"=\"services\"]"
        // (only the ones anyone can use: see PublicParking)
        else -> "[\"amenity\"=\"parking\"][\"access\"!~\"${PublicParking.SHUT}\"][\"parking\"!~\"${PublicParking.OWN}\"]"
    }

    fun kindLabel(kind: String): String = when (kind) {
        "fuel" -> "Fuel station"; "fuel_e85" -> "E85 station"; "fuel_lpg" -> "LPG station"; "charging" -> "Charging point"; "food" -> "Food"; "coffee" -> "Coffee"; "groceries" -> "Supermarket"
        "toilets" -> "Toilets"; "services", "services_mw" -> "Services"; "lorrypark" -> "Lorry park"; else -> "Car park"
    }

    /** kind: "fuel", "charging", "parking", "food", "coffee", "toilets" or "services". */
    fun nearby(kind: String, c: LL, radius: Int): List<Nearby> {
        val parts = filtersOf(kind).joinToString("") { f -> "node(around:$radius,${c.lat},${c.lon})$f;way(around:$radius,${c.lat},${c.lon})$f;" }
        val q = "[out:json][timeout:20];($parts);out center tags ${if (kind == "parking") 300 else 80};"
        return parseNearby(run(q, 6000, 12000, 2), kind, c).sortedBy { it.dist }.take(40)
    }

    /** Places within [radius] metres of a line (the route ahead), in no particular order. */
    fun nearbyAlong(kind: String, line: List<LL>, radius: Int): List<Nearby> {
        if (line.size < 2) return emptyList()
        val poly = line.joinToString(",") { String.format(java.util.Locale.US, "%.5f,%.5f", it.lat, it.lon) }
        val parts = filtersOf(kind).joinToString("") { f -> "node(around:$radius,$poly)$f;way(around:$radius,$poly)$f;" }
        val q = "[out:json][timeout:25];($parts);out center tags 150;"
        return parseNearby(run(q, 5000, 10000), kind, line.first())
    }

    /** A car park's price from OpenStreetMap's charge tag ("1.80 GBP/hour", "£1.80/hour"...) as "£1.80/hr"; null when it can't be read. */
    fun priceText(raw: String?): String? {
        val v = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val first = v.split(';').first().trim()
        val m = Regex("""^([£€$]?)\s*(\d+(?:\.\d+)?)\s*([A-Z]{3})?\s*(?:/|per)\s*(hour|hr|h|day|d|night)$""", RegexOption.IGNORE_CASE).find(first) ?: return null
        val sym = m.groupValues[1].ifBlank { when (m.groupValues[3].uppercase()) { "GBP" -> "£"; "EUR" -> "€"; "USD", "AUD", "CAD", "NZD" -> "$"; else -> "" } }
        val per = when (m.groupValues[4].lowercase()) { "day", "d" -> "day"; "night" -> "night"; else -> "hr" }
        val num = m.groupValues[2].toDoubleOrNull() ?: return null
        val amount = if (num % 1.0 == 0.0) num.toInt().toString() else String.format(java.util.Locale.UK, "%.2f", num)
        return if (sym.isNotEmpty()) "$sym$amount/$per" else "$amount ${m.groupValues[3]}/$per".trim()
    }

    /** Opening hours made short: "open 24 h", or the hours as mapped when they're short enough to read at a glance. */
    fun hoursText(raw: String?): String? {
        val v = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (v == "24/7" || v.equals("Mo-Su 00:00-24:00", true)) return "open 24 h"
        return if (v.length <= 22) v else null
    }

    /** The server's list (or [NearFiles]') as places, with the details worth showing for each kind. */
    internal fun parseNearby(els: JSONArray, kind: String, c: LL): List<Nearby> {
        val out = ArrayList<Nearby>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val tags = e.optJSONObject("tags") ?: JSONObject()
            val pos = if (e.has("lat")) LL(e.getDouble("lat"), e.getDouble("lon"))
            else e.optJSONObject("center")?.let { LL(it.getDouble("lat"), it.getDouble("lon")) } ?: continue
            if (kind == "parking" && !PublicParking.isPublic { tags.optString(it) }) continue
            val label = kindLabel(kind)
            val name = if (kind == "toilets" && tags.optString("amenity") != "toilets")
                    "Toilettes" + (tags.optString("name").ifBlank { tags.optString("brand") }.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
                else tags.optString("name").ifBlank { tags.optString("brand") }.ifBlank { tags.optString("operator") }.ifBlank { label }
            val extra = ArrayList<String>()
            when (kind) {
                "fuel", "fuel_e85", "fuel_lpg" -> {
                    tags.optString("brand").takeIf { it.isNotBlank() && it != name }?.let { extra += it }
                    tags.optString("opening_hours").takeIf { it.isNotBlank() }?.let { extra += it }
                }
                "charging" -> {
                    val sockets = ArrayList<String>()
                    var maxKw = 0.0
                    val it2 = tags.keys()
                    while (it2.hasNext()) {
                        val k = it2.next()
                        // the speed where it's mapped ("socket:type2_combo:output" = "150 kW"), for the charger speed filter
                        if (k.startsWith("socket:") && k.endsWith(":output")) Regex("(\\d+(?:\\.\\d+)?)\\s*(kW|W)?", RegexOption.IGNORE_CASE).find(tags.optString(k))?.let { m ->
                            val v = m.groupValues[1].toDoubleOrNull() ?: 0.0
                            maxKw = kotlin.math.max(maxKw, if (m.groupValues[2].equals("W", true)) v / 1000.0 else v)
                        }
                        if (k.startsWith("socket:") && k.count { ch -> ch == ':' } == 1) {
                            val nice = k.removePrefix("socket:").replace("_", " ")
                            val cnt = tags.optString(k)
                            sockets += if (cnt.toIntOrNull() != null) "$nice ×$cnt" else nice
                        }
                    }
                    if (maxKw > 0) extra += "${Math.round(maxKw)} kW"
                    if (sockets.isNotEmpty()) extra += sockets.take(3).joinToString(", ")
                    tags.optString("capacity").takeIf { it.isNotBlank() }?.let { extra += "$it points de charge" }
                    tags.optString("operator").takeIf { it.isNotBlank() && it != name }?.let { extra += it }
                }
                "parking" -> {
                    // the price where it's mapped ("£1.80/hr"), else just paid or free; then opening hours and spaces
                    val charge = priceText(tags.optString("charge"))
                    if (charge != null) extra += charge else when (tags.optString("fee")) { "yes" -> extra += "Payant"; "no" -> extra += "Gratuit" }
                    hoursText(tags.optString("opening_hours"))?.let { extra += it }
                    tags.optString("capacity").takeIf { it.isNotBlank() }?.let { extra += "$it places" }
                    when (tags.optString("parking")) { "multi-storey" -> extra += "Parking à étages"; "underground" -> extra += "Souterrain" }
                }
                "lorrypark" -> {
                    if (tags.optString("highway") == "services") extra += "Services"
                    hoursText(tags.optString("opening_hours"))?.let { extra += it }
                    (tags.optString("capacity:hgv").ifBlank { tags.optString("capacity") }).takeIf { it.isNotBlank() }?.let { extra += "$it spaces" }
                    if (tags.optString("shower") == "yes" || tags.optString("amenity:shower") == "yes") extra += "Showers"
                    priceText(tags.optString("charge"))?.let { extra += it }
                }
                "food", "coffee" -> {
                    tags.optString("cuisine").takeIf { it.isNotBlank() }?.let { extra += it.replace("_", " ").replace(";", ", ") }
                    tags.optString("opening_hours").takeIf { it.isNotBlank() }?.let { extra += it }
                }
                "toilets" -> {
                    when { tags.optString("amenity") == "fuel" -> extra += "Dans une station-service"; tags.has("highway") -> extra += "Sur une aire"
                        tags.optString("access") == "customers" -> extra += "Réservées aux clients" }
                    when (tags.optString("fee")) { "yes" -> extra += "Payantes"; "no" -> extra += "Gratuites" }
                    if (tags.optString("wheelchair") == "yes") extra += "Accessibles PMR"
                }
                else -> {
                    tags.optString("operator").takeIf { it.isNotBlank() && it != name }?.let { extra += it }
                }
            }
            // (fork FR : la ville avec la rue, pour savoir où est chaque borne ou station)
            val addr = listOf(tags.optString("addr:street"), tags.optString("addr:city").ifBlank { tags.optString("addr:place") }).filter { it.isNotBlank() }.joinToString(", ")
            out += Nearby(Place(name, addr, pos), Geo.dist(c, pos), extra.joinToString(" · "))
        }
        return out
    }
}
