package com.headunit.launcher

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Something along the route from OpenStreetMap: motorway services, a speed bump or a school. */
class RoutePoi(val kind: String, val name: String, val pos: LL)

/** An average speed check from OpenStreetMap: where it starts and ends, and its limit (m/s, or null when not mapped). */
class AvgDef(val id: Long, val name: String, val starts: List<LL>, val ends: List<LL>, val limit: Double?)

/**
 * Average speed checks found before, kept on the device (files/avgzones.json), so a road driven before shows its check straight
 * away, even with no signal or a busy lookup server (GitHub #135). Refreshed whenever a lookup of the same area succeeds.
 */
object AvgCache {
    private var all: List<AvgDef> = emptyList()
    @Volatile private var loaded = false
    private fun file(ctx: android.content.Context) = java.io.File(ctx.filesDir, "avgzones.json")

    @Synchronized fun load(ctx: android.content.Context) {
        if (loaded) return
        loaded = true
        all = try {
            val a = org.json.JSONArray(file(ctx).readText())
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                fun pts(k: String) = o.getJSONArray(k).let { p -> (0 until p.length()).map { j -> p.getJSONArray(j).let { LL(it.getDouble(0), it.getDouble(1)) } } }
                AvgDef(o.getLong("id"), o.optString("name"), pts("s"), pts("e"), if (o.has("lim")) o.getDouble("lim") else null)
            }
        } catch (e: Exception) { emptyList() }
    }

    /** The ones round this stretch of road (with a few km to spare). */
    @Synchronized fun near(line: List<LL>): List<AvgDef> {
        if (line.isEmpty() || all.isEmpty()) return emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in line) { minLat = min(minLat, p.lat); maxLat = max(maxLat, p.lat); minLon = min(minLon, p.lon); maxLon = max(maxLon, p.lon) }
        return all.filter { d -> (d.starts + d.ends).any { it.lat in (minLat - 0.03)..(maxLat + 0.03) && it.lon in (minLon - 0.045)..(maxLon + 0.045) } }
    }

    /** Stores what a lookup of [line]'s area found: new ones added, changed ones replaced, ones gone from the map dropped. */
    @Synchronized fun put(ctx: android.content.Context, line: List<LL>, found: List<AvgDef>) {
        if (line.isEmpty()) return
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in line) { minLat = min(minLat, p.lat); maxLat = max(maxLat, p.lat); minLon = min(minLon, p.lon); maxLon = max(maxLon, p.lon) }
        fun inside(d: AvgDef) = (d.starts + d.ends).all { it.lat in (minLat - 0.01)..(maxLat + 0.01) && it.lon in (minLon - 0.015)..(maxLon + 0.015) }
        val ids = found.map { it.id }.toSet()
        all = (all.filter { it.id !in ids && !inside(it) } + found).takeLast(500)
        try {
            val a = org.json.JSONArray()
            for (d in all) {
                fun arr(p: List<LL>) = org.json.JSONArray().also { j -> p.forEach { j.put(org.json.JSONArray().put(it.lat).put(it.lon)) } }
                a.put(JSONObject().put("id", d.id).put("name", d.name).put("s", arr(d.starts)).put("e", arr(d.ends)).also { o -> d.limit?.let { o.put("lim", it) } })
            }
            val f = file(ctx); val tmp = java.io.File(f.path + ".tmp"); tmp.writeText(a.toString()); tmp.renameTo(f)
        } catch (e: Exception) { }
    }
}

/**
 * Every average speed check in the world, from OpenStreetMap, in one small file made each week by .github/scripts/cameras/averages.py: they show with no signal,
 * and don't wait for the busy free map servers, which often didn't answer in time (still asked until the file has come).
 */
object AvgList {
    /** [starts], [ends]: lat, lon, lat, lon... in 1/100000 degree. [limit] as it's mapped. */
    class Zone(val id: Long, val name: String, val limit: String, val starts: IntArray, val ends: IntArray)
    @Volatile private var zones: List<Zone>? = null
    val ready: Boolean get() = zones != null
    private fun file(ctx: android.content.Context) = java.io.File(ctx.filesDir, "averages-world.json.gz")

    internal fun read(gz: ByteArray): List<Zone> {
        val a = JSONObject(java.util.zip.GZIPInputStream(gz.inputStream()).use { String(it.readBytes(), Charsets.UTF_8) }).getJSONArray("zones")
        fun ints(j: org.json.JSONArray) = IntArray(j.length() / 2 * 2) { j.getInt(it) }
        return List(a.length()) { i -> a.getJSONArray(i).let { Zone(it.getLong(0), it.getString(1), it.getString(2), ints(it.getJSONArray(3)), ints(it.getJSONArray(4))) } }
    }
    /** Reads the list kept on this device, if there is one (blocking, as is [fetch]). */
    @Synchronized fun load(ctx: android.content.Context) {
        if (zones != null) return
        val f = file(ctx); if (!f.exists()) return
        try { zones = read(f.readBytes()) } catch (e: Exception) { f.delete() }
    }
    fun needsRefresh(ctx: android.content.Context): Boolean = file(ctx).let { !it.exists() || System.currentTimeMillis() - it.lastModified() > 14L * 86_400_000L }
    /** Downloads the list. Throws when it couldn't; the old one stays. */
    @Synchronized fun fetch(ctx: android.content.Context) {
        if (!needsRefresh(ctx)) return
        Net.check()
        val c = java.net.URL(BuildConfig.SEARCH_FILES.trim().trimEnd('/') + "/cameras/averages.json.gz").openConnection() as java.net.HttpURLConnection
        val gz = try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            c.inputStream.use { it.readBytes() }
        } finally { c.disconnect() }
        val l = read(gz); if (l.isEmpty()) throw java.io.IOException("empty")
        val part = java.io.File(ctx.filesDir, "averages-world.part"); part.writeBytes(gz)
        if (!part.renameTo(file(ctx))) throw java.io.IOException("not saved")
        zones = l
    }
    /** The ones by this stretch of road; null until there is a list. */
    fun near(line: List<LL>): List<AvgDef>? = zones?.let { near(it, line) }
    internal fun near(l: List<Zone>, line: List<LL>): List<AvgDef> {
        // (a long trip's own box would hold half a country's: only squares of about 5 km the road goes through, and those round them)
        val by = HashSet<Long>(); fun cell(lat: Double, lon: Double) = Math.floor(lat * 20).toLong() * 10_000L + Math.floor(lon * 20).toLong()
        for (i in line.indices) {
            val a = line[max(0, i - 1)]; val b = line[i]; val n = (Geo.dist(a, b) / 2000.0).toInt() + 1
            for (k in 1..n) { val y = a.lat + (b.lat - a.lat) * k / n; val x = a.lon + (b.lon - a.lon) * k / n; for (p in -1..1) for (q in -1..1) by += cell(y + p * 0.05, x + q * 0.05) }
        }
        fun pts(v: IntArray) = List(v.size / 2) { LL(v[it * 2] / 1e5, v[it * 2 + 1] / 1e5) }
        return l.filter { z -> (0 until z.starts.size step 2).any { cell(z.starts[it] / 1e5, z.starts[it + 1] / 1e5) in by } }.map { z ->
            val s = pts(z.starts); AvgDef(z.id, z.name.ifBlank { "Average speed check" }, s, pts(z.ends), z.limit.takeIf { it.isNotBlank() }?.let { Overpass.parseSpeed(it, Overpass.countryAt(s.first())) })
        }
    }
}

/** The same things placed on a particular route, by distance from the route start (metres). */
class PoiOnRoute(val poi: RoutePoi, val off: Double, val side: Double)
class AvgOnRoute(val def: AvgDef, val start: Double, val end: Double)

/** Live state of the average speed check you are in. */
/** [safeMs]: the most you can do for the rest of the zone and still average under the limit (0 = can't any more; null = not known yet). */
/** [lenM]: the whole check's length (for the progress bar on its card, GitHub #268; 0 = not known). */
class AvgInfo(val avgMs: Double, val limitMs: Double?, val leftM: Double, val over: Boolean, val ahead: Boolean, val toStartM: Double, val safeMs: Double? = null, val lenM: Double = 0.0)

/** Next motorway services ahead. */
/** [pos] and [off] (how far along the route it is) are for adding it as a stop when its card is tapped. */
class ServiceAhead(val name: String, val dist: Double, val fuel: String, val pos: LL = LL(0.0, 0.0), val off: Double = 0.0)

/** A marker on the route bar: what it is and how far along the route. */
class BarEvent(val off: Double, val kind: String)

object RouteExtras {
    /** Points along the route between two distances, about every [step] metres (used as an Overpass "around" line). */
    fun line(r: Route, from: Double, to: Double, step: Double, maxPts: Int): List<LL> {
        val out = ArrayList<LL>()
        if (r.pts.size < 2) return out
        val a = max(0.0, from); val b = min(r.len, to)
        if (b <= a) return out
        val st = max(step, (b - a) / maxPts)
        var last = -1e9
        for (i in r.pts.indices) {
            val c = r.cum[i]
            if (c < a) continue
            if (c > b) { out += r.pts[i]; break }
            if (c - last >= st) { out += r.pts[i]; last = c }
        }
        if (out.size == 1) out += r.pts.last()
        return out
    }

    /**
     * The route from [from] to [to] metres as a line that keeps to the road within about [tol] metres: points only where the road bends
     * (a straight road needs two, a winding one many), at most [maxPts] (the tolerance is loosened until it fits). For searches that
     * look a few metres either side of the route: [line]'s point every 250 m cut the corners of a winding town road by more than the
     * 10 m that zebra crossings, speed bumps and stop signs were looked for within, so on some roads they were missed and on others
     * not (karthikeyansr-lgtm, #481).
     */
    fun lineTight(r: Route, from: Double, to: Double, tol: Double, maxPts: Int): List<LL> {
        val a = max(0.0, from); val b = min(r.len, to)
        if (r.pts.size < 2 || b <= a) return emptyList()
        val pts = ArrayList<LL>()
        for (i in r.pts.indices) {
            val c = r.cum[i]
            if (c < a) { if (i + 1 < r.pts.size && r.cum[i + 1] >= a) pts += r.pts[i]; continue }
            pts += r.pts[i]
            if (c > b) break
        }
        if (pts.size < 2) return line(r, from, to, 250.0, maxPts)
        var t = tol
        repeat(6) {
            val s = simplify(pts, t)
            if (s.size <= maxPts) return s
            t *= 2.0
        }
        return line(r, from, to, 250.0, maxPts)
    }

    /** Douglas–Peucker: the points of [pts] needed to keep within [tol] metres of it (flat metres round the first point). */
    private fun simplify(pts: List<LL>, tol: Double): List<LL> {
        val n = pts.size
        if (n < 3) return pts
        val lat0 = pts[0].lat
        val kx = cos(Math.toRadians(lat0)) * 111320.0; val ky = 110574.0
        val xs = DoubleArray(n) { (pts[it].lon - pts[0].lon) * kx }; val ys = DoubleArray(n) { (pts[it].lat - lat0) * ky }
        val keep = BooleanArray(n); keep[0] = true; keep[n - 1] = true
        val stack = ArrayDeque<Pair<Int, Int>>(); stack.addLast(0 to n - 1)
        while (stack.isNotEmpty()) {
            val (s, e) = stack.removeLast()
            if (e - s < 2) continue
            val dx = xs[e] - xs[s]; val dy = ys[e] - ys[s]; val len2 = dx * dx + dy * dy
            var worst = -1.0; var wi = -1
            for (i in s + 1 until e) {
                val px = xs[i] - xs[s]; val py = ys[i] - ys[s]
                val d = if (len2 < 1e-9) Math.hypot(px, py) else Math.abs(px * dy - py * dx) / Math.sqrt(len2)
                if (d > worst) { worst = d; wi = i }
            }
            if (worst > tol && wi > 0) { keep[wi] = true; stack.addLast(s to wi); stack.addLast(wi to e) }
        }
        return pts.filterIndexed { i, _ -> keep[i] }
    }

    /** Distance along the route of the closest point to [p], and how far [p] is from the route. Null when it is further than [maxOff]. */
    fun project(r: Route, p: LL, maxOff: Double, fromOff: Double = 0.0): Pair<Double, Double>? {
        val pts = r.pts
        if (pts.size < 2) return null
        val kx = cos(Math.toRadians(p.lat)) * 111320.0
        val ky = 110574.0
        var bd = maxOff; var bo = -1.0
        var i = 0
        while (i < pts.size - 1) {
            if (r.cum[i + 1] < fromOff) { i++; continue }
            val ax = (pts[i].lon - p.lon) * kx; val ay = (pts[i].lat - p.lat) * ky
            val bx = (pts[i + 1].lon - p.lon) * kx; val by = (pts[i + 1].lat - p.lat) * ky
            // the whole segment lies well off to one side: it cannot be the closest
            if ((ax > maxOff && bx > maxOff) || (ax < -maxOff && bx < -maxOff) || (ay > maxOff && by > maxOff) || (ay < -maxOff && by < -maxOff)) { i++; continue }
            val dx = bx - ax; val dy = by - ay
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = hypot(ax + dx * t, ay + dy * t)
            if (d < bd) { bd = d; bo = r.cum[i] + (r.cum[i + 1] - r.cum[i]) * t }
            i++
        }
        return if (bo >= 0) bo to bd else null
    }

    private fun poly(line: List<LL>) = line.joinToString(",") { String.format(java.util.Locale.US, "%.5f,%.5f", it.lat, it.lon) }

    /** Motorway services and rest areas next to the route (blocking). */
    fun services(line: List<LL>): List<RoutePoi> {
        if (line.size < 2) return emptyList()
        val els = Overpass.query("[out:json][timeout:40];(node(around:350,${poly(line)})[\"highway\"~\"^(services|rest_area)$\"];way(around:350,${poly(line)})[\"highway\"~\"^(services|rest_area)$\"];);out center tags 120;", 12000, 50000, 3)
        val out = ArrayList<RoutePoi>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val t = e.optJSONObject("tags") ?: JSONObject()
            val pos = if (e.has("lat")) LL(e.getDouble("lat"), e.getDouble("lon")) else e.optJSONObject("center")?.let { LL(it.getDouble("lat"), it.getDouble("lon")) } ?: continue
            val rest = t.optString("highway") == "rest_area"
            val name = t.optString("name").ifBlank { t.optString("operator") }.ifBlank { if (rest) "Rest area" else "Services" }
            out += RoutePoi(if (rest) "rest" else "services", name, pos)
        }
        return out
    }

    /**
     * Marked crossings within [radiusM] of [p], for driving with no route (karthikeyansr-lgtm #427): where each is, which way the road
     * runs there (so the stripes go across it), and whether it's a zebra (with Belisha beacons). Blocking.
     */
    /**
     * A zebra crossing (the one with Belisha beacons): mapped as one in any of OpenStreetMap's ways (crossing=zebra, the markings,
     * or the older crossing_ref=zebra), and in Britain and Ireland any marked crossing with no signals, which by law is a zebra: a crossing
     * with its stripes drawn but no beacons at it was one of those (karthikeyansr-lgtm, #427).
     */
    /** Whether the hazard radar covers the short stretch: under about 40 mph, and back to the long one from about 50, so it doesn't flick between them. */
    fun nearRadar(was: Boolean, speedMps: Double): Boolean = if (was) speedMps < 22.0 else speedMps < 18.0
    /** How far ahead the hazard radar reaches, in metres. */
    fun radarReach(near: Boolean, imperial: Boolean): Double = if (!near) 3219.0 else if (imperial) 805.0 else 1000.0

    /** Britain and Ireland, where every zebra crossing has Belisha beacons by law. */
    private val BEACON_LANDS = setOf("GB", "IE")
    /** Whether a zebra crossing at [p] has Belisha beacons: only in Britain and Ireland, and only once the country is known
     *  (not guessed from the phone's language, which put beacons on every crossing abroad, #506). */
    fun beaconsAt(p: LL): Boolean = Overpass.countryHere(p) in BEACON_LANDS
    private fun isZebra(t: JSONObject): Boolean {
        val cr = t.optString("crossing").lowercase()
        return cr == "zebra" || t.optString("crossing:markings").lowercase().contains("zebra") || t.optString("crossing_ref").lowercase() == "zebra"
    }

    fun crossingsNear(p: LL, radiusM: Int = 800): List<Triple<LL, Double, Boolean>> {
        val at = String.format(java.util.Locale.US, "%d,%.6f,%.6f", radiusM, p.lat, p.lon)
        val q = "[out:json][timeout:20];" +
            "(node(around:$at)[\"highway\"=\"crossing\"][\"crossing\"~\"^(zebra|marked|uncontrolled)$\"];node(around:$at)[\"highway\"=\"crossing\"][\"crossing:markings\"=\"zebra\"];node(around:$at)[\"highway\"=\"crossing\"][\"crossing_ref\"=\"zebra\"];)->.c;.c out body 300;" +
            // (the roads they cross, for their direction: not the footpath that crosses them)
            "way(bn.c)[\"highway\"~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service)(_link)?$\"]->.w;.w out body geom 600;"
        val els = Overpass.query(q, 10000, 25000, 2)
        val zebra = HashMap<Long, Boolean>()
        val pos = HashMap<Long, LL>()
        val ways = ArrayList<JSONObject>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            if (e.optString("type") == "way") { ways += e; continue }
            if (e.optString("type") != "node" || !e.has("lat")) continue
            val t = e.optJSONObject("tags") ?: continue
            val id = e.optLong("id")
            pos[id] = LL(e.getDouble("lat"), e.getDouble("lon"))
            zebra[id] = isZebra(t) && beaconsAt(pos[id]!!)
        }
        val out = LinkedHashMap<Long, Triple<LL, Double, Boolean>>()
        for (w in ways) {
            val ids = w.optJSONArray("nodes") ?: continue
            val g = w.optJSONArray("geometry") ?: continue
            if (g.length() != ids.length() || g.length() < 2) continue
            fun ptAt(k: Int) = g.getJSONObject(k).let { LL(it.getDouble("lat"), it.getDouble("lon")) }
            for (k in 0 until ids.length()) {
                val id = ids.optLong(k)
                val here = pos[id] ?: continue
                if (id in out) continue
                val a = ptAt(maxOf(0, k - 1)); val b = ptAt(minOf(g.length() - 1, k + 1))
                out[id] = Triple(here, Geo.bearing(a, b), zebra[id] == true)
            }
        }
        return out.values.toList()
    }

    /** Speed bumps and schools right next to the route, and average speed checks around it (blocking). */
    fun hazards(line: List<LL>): Pair<List<RoutePoi>, List<AvgDef>> {
        if (line.size < 2) return emptyList<RoutePoi>() to emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in line) { minLat = min(minLat, p.lat); maxLat = max(maxLat, p.lat); minLon = min(minLon, p.lon); maxLon = max(maxLon, p.lon) }
        val bbox = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", minLat - 0.01, minLon - 0.015, maxLat + 0.01, maxLon + 0.015)
        val pl = poly(line)
        val q = "[out:json][timeout:30];" +
            "(node(around:18,$pl)[\"traffic_calming\"~\"^(bump|hump|table|cushion)$\"];" +
            "node(around:90,$pl)[\"amenity\"=\"school\"];way(around:90,$pl)[\"amenity\"=\"school\"];)->.a;.a out center tags 300;" +
            "(node(around:15,$pl)[\"highway\"=\"crossing\"][\"crossing\"~\"^(zebra|marked|traffic_signals|uncontrolled|pelican|toucan|puffin|pegasus)$\"];node(around:15,$pl)[\"highway\"=\"crossing\"][\"crossing:markings\"=\"zebra\"];node(around:15,$pl)[\"highway\"=\"crossing\"][\"crossing_ref\"=\"zebra\"];)->.c;.c out body 400;" +
            "node(around:15,$pl)[\"highway\"~\"^(stop|give_way)$\"]->.s;.s out body 300;way(bn.s)[\"highway\"]->.sw;.sw out body geom 600;" +
            "(node(around:12,$pl)[\"railway\"=\"level_crossing\"];node(around:12,$pl)[\"ford\"=\"yes\"];way(around:12,$pl)[\"ford\"=\"yes\"];)->.f;.f out center tags 200;" +
            // yellow box junctions (#603): a node, or the box drawn as an area (its middle is used)
            "(node(around:15,$pl)[\"junction\"=\"yellow_box\"];way(around:15,$pl)[\"junction\"=\"yellow_box\"];)->.y;.y out center tags 200;"
        // (average speed checks are no longer part of this big request: they have their own, see avgZones, so a slow or failed
        // search for bumps and schools can't take them down with it, GitHub #135)
        val els = Overpass.query(q, 12000, 40000, 3)
        val pois = ArrayList<RoutePoi>()
        // (crossings come from their own set, so they never crowd out the bumps and schools)
        val nodes = HashMap<Long, LL>()
        val rels = ArrayList<JSONObject>()
        // STOP and Give Way signs share the same road/direction check, so side-road signs are not shown on this route.
        val signWays = ArrayList<JSONObject>()
        val signs = ArrayList<Triple<Long, LL, JSONObject>>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            when (e.optString("type")) {
                "relation" -> rels += e
                "way" -> {
                    if (e.has("geometry") && e.has("nodes")) signWays += e
                    // (a box junction drawn as an area comes with just its middle, #603)
                    else if (e.optJSONObject("tags")?.optString("junction") == "yellow_box") {
                        val c = e.optJSONObject("center")
                        if (c != null) pois += RoutePoi("box", "Box junction", LL(c.getDouble("lat"), c.getDouble("lon")))
                    }
                }
                else -> {
                    val pos = if (e.has("lat")) LL(e.getDouble("lat"), e.getDouble("lon")) else e.optJSONObject("center")?.let { LL(it.getDouble("lat"), it.getDouble("lon")) } ?: continue
                    if (e.optString("type") == "node") nodes[e.optLong("id")] = pos
                    val t = e.optJSONObject("tags") ?: continue
                    if (t.optString("junction") == "yellow_box") pois += RoutePoi("box", "Box junction", pos)
                    else if (t.optString("highway") == "stop" || t.optString("highway") == "give_way") signs += Triple(e.optLong("id"), pos, t)
                    else if (t.optString("railway") == "level_crossing") pois += RoutePoi("rail", "Level crossing", pos)
                    else if (t.optString("ford") == "yes") pois += RoutePoi("ford", "Ford", pos)
                    else if (t.optString("highway") == "crossing") {
                        val markings = t.optString("crossing:markings")
                        val crossing = if (isZebra(t)) "zebra" else t.optString("crossing").ifBlank { markings }
                        pois += RoutePoi("crossing", crossing, pos)
                    }
                    else if (t.has("traffic_calming")) pois += RoutePoi("bump", t.optString("traffic_calming"), pos)
                    else if (t.optString("amenity") == "school") pois += RoutePoi("school", t.optString("name").ifBlank { "School" }, pos)
                }
            }
        }
        // #280: missing or malformed road geometry is not evidence that a sign controls this route.
        for ((id, pos, t) in signs) if (try { stopForRoute(id, pos, t, signWays, line) } catch (x: Exception) { false }) {
            if (t.optString("highway") == "give_way") pois += RoutePoi("give_way", "Give Way", pos)
            else pois += RoutePoi("stop", "Stop", pos)
        }
        return pois to parseAvgs(rels, nodes)
    }

    /**
     * Whether a stop sign is for you, not for a side road you pass (dubrava4ever, #178). A sign on a side street a few metres
     * before it meets your road was within reach of the route, so it warned. It's kept only when the road it's on runs the same
     * way as the route there (and its direction tag, if it has one, faces the way you're going). A sign drawn on the junction
     * itself, with no direction, can't say which road it's for, so it's only kept when it's a stop for everyone (stop=all).
     * With no road data for it, it's kept, as before.
     */
    private fun stopForRoute(id: Long, pos: LL, t: JSONObject, ways: List<JSONObject>, line: List<LL>): Boolean {
        // the route's heading at its closest point to the sign
        // (flat sums, no trigonometry: up to 300 signs against a long route, on a slow unit)
        if (line.size < 2) return false
        val kx = cos(Math.toRadians(pos.lat))
        var best = Double.MAX_VALUE; var bi = 0
        for (i in 0 until line.size - 1) {
            val p = line[i]; val q = line[i + 1]
            val ax = (p.lon - pos.lon) * kx; val ay = p.lat - pos.lat; val bx = (q.lon - pos.lon) * kx; val by = q.lat - pos.lat
            val d = hypot(ax, ay) + hypot(bx, by) - hypot(bx - ax, by - ay)
            if (d < best) { best = d; bi = i }
        }
        if (Geo.dist(line[bi], line[bi + 1]) < 0.5) return false
        val rb = Geo.bearing(line[bi], line[bi + 1])
        val dirTag = t.optString("direction").lowercase()
        val all = t.optString("stop") == "all"
        var onWays = 0
        var forUs = false
        for (w in ways) {
            val ids = w.getJSONArray("nodes"); val g = w.getJSONArray("geometry")
            var k = -1
            for (j in 0 until ids.length()) if (ids.optLong(j) == id) { k = j; break }
            if (k < 0 || g.length() < 2) continue
            onWays++
            val a = g.getJSONObject(max(k - 1, 0)); val b = g.getJSONObject(min(k + 1, g.length() - 1))
            val wb = Geo.bearing(LL(a.getDouble("lat"), a.getDouble("lon")), LL(b.getDouble("lat"), b.getDouble("lon")))
            val diff = abs(((wb - rb + 540.0) % 360.0) - 180.0)   // 0 = same way, 180 = opposite
            when {
                diff < 40.0 -> if (dirTag != "backward") forUs = true
                diff > 140.0 -> if (dirTag != "forward") forUs = true
            }
        }
        // #280: without the parent road geometry we cannot tell which road the stop sign controls, so don't guess.
        if (onWays == 0) return false
        if (!forUs) return false
        // on the junction itself (where roads meet) with no direction: only a stop for everyone is clearly yours
        if (onWays >= 2 && dirTag != "forward" && dirTag != "backward" && !all) return false
        return true
    }

    /**
     * The average speed checks round a stretch of route, in a small request of their own with a generous wait (busy Overpass servers
     * took 26 to 34 seconds for it, longer than the old 25-second limit), GitHub #135.
     */
    fun avgZones(line: List<LL>): List<AvgDef> {
        if (line.size < 2) return emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in line) { minLat = min(minLat, p.lat); maxLat = max(maxLat, p.lat); minLon = min(minLon, p.lon); maxLon = max(maxLon, p.lon) }
        val bbox = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", minLat - 0.01, minLon - 0.015, maxLat + 0.01, maxLon + 0.015)
        val els = Overpass.query("[out:json][timeout:40];rel($bbox)[\"enforcement\"=\"average_speed\"]->.r;.r out body;node(r.r);out skel qt;", 10000, 45000, 3)
        val nodes = HashMap<Long, LL>(); val rels = ArrayList<JSONObject>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            if (e.optString("type") == "relation") rels += e
            else if (e.optString("type") == "node" && e.has("lat")) nodes[e.optLong("id")] = LL(e.getDouble("lat"), e.getDouble("lon"))
        }
        return parseAvgs(rels, nodes)
    }

    private fun parseAvgs(rels: List<JSONObject>, nodes: Map<Long, LL>): List<AvgDef> {
        val avgs = ArrayList<AvgDef>()
        for (rel in rels) {
            val ms = rel.optJSONArray("members") ?: continue
            val from = ArrayList<LL>(); val to = ArrayList<LL>(); val dev = ArrayList<LL>()
            for (k in 0 until ms.length()) {
                val m = ms.getJSONObject(k)
                if (m.optString("type") != "node") continue
                val p = nodes[m.optLong("ref")] ?: continue
                when (m.optString("role")) { "from" -> from += p; "to" -> to += p; else -> dev += p }
            }
            val t = rel.optJSONObject("tags") ?: JSONObject()
            val starts = from.ifEmpty { dev }; val ends = to.ifEmpty { dev }
            if (starts.isEmpty() || ends.isEmpty()) continue
            // read in the country the check is in: it was always read as British, where a limit with no unit is in mph, so a
            // 60 km/h check elsewhere came out as 60 mph and showed as 95 km/h (GitHub #106)
            val lim = t.optString("maxspeed").takeIf { it.isNotBlank() }?.let { Overpass.parseSpeed(it, Overpass.countryAt(starts.first())) }
            avgs += AvgDef(rel.optLong("id"), t.optString("name").ifBlank { "Average speed check" }, starts, ends, lim)
        }
        return avgs
    }

    /** Places an average speed check on the route: it runs from its first start point to its last end point. */
    fun placeAvg(r: Route, d: AvgDef): AvgOnRoute? {
        val s = d.starts.mapNotNull { project(r, it, 80.0)?.first }.minOrNull() ?: return null
        val e = d.ends.mapNotNull { project(r, it, 80.0)?.first }.maxOrNull() ?: return null
        return if (e - s in 400.0..60_000.0) AvgOnRoute(d, s, e) else null
    }

    /** True on weekday school-run times (term dates are not known, so holidays are included). */
    fun schoolTime(now: Long): Boolean {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = now }
        val d = c.get(java.util.Calendar.DAY_OF_WEEK)
        if (d == java.util.Calendar.SATURDAY || d == java.util.Calendar.SUNDAY) return false
        val m = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
        return m in (8 * 60)..(9 * 60 + 30) || m in (14 * 60 + 45)..(16 * 60 + 15)
    }

    /** Compass point for a heading in degrees. */
    fun compass(h: Double): String = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[(((h % 360.0) + 360.0 + 22.5) / 45.0).toInt() % 8]
}


/** Bends on a route that are not junctions: (distance along the route, -1 left / +1 right). */
fun routeBends(r: Route): List<Pair<Double, Int>> {
    val n = r.pts.size
    if (n < 3) return emptyList()
    val out = ArrayList<Pair<Double, Int>>()
    val span = 35.0
    var a = 0; var b = 0
    var lastAt = -1e9
    val stepOffs = r.steps.map { it.off }
    var si = 0
    for (i in 1 until n - 1) {
        val c = r.cum[i]
        while (a < i && r.cum[a] < c - span) a++
        if (b < i) b = i
        while (b < n - 1 && r.cum[b] < c + span) b++
        if (a >= i || b <= i || c - r.cum[a] < span * 0.6 || r.cum[b] - c < span * 0.6) continue
        val h1 = Geo.bearing(r.pts[a], r.pts[i]); val h2 = Geo.bearing(r.pts[i], r.pts[b])
        val d = (h2 - h1 + 540.0) % 360.0 - 180.0
        if (abs(d) < 48.0 || c - lastAt < 150.0) continue
        while (si < stepOffs.size - 1 && stepOffs[si] < c - 60.0) si++
        if (stepOffs.isNotEmpty() && abs(stepOffs[si] - c) < 60.0) continue   // that's a junction, not a bend
        lastAt = c
        out += c to (if (d < 0) -1 else 1)
    }
    return out
}
