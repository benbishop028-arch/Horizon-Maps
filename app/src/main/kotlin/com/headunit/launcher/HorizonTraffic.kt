package com.headunit.launcher

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Horizon's own live traffic, being tested round Southampton (TRAFFIC_PLAN.md): how fast each stretch of main road is moving, worked out by
 * the collector (server/traffic) from buses and motorway signs. One small file a minute for the whole area, the same for everyone, so
 * nothing about the driver is asked or sent. Shared by the phone's screen and Android Auto.
 */
internal object HorizonTraffic {
    /** Given to the map in place of a TomTom key. */
    const val MARK = "horizon"
    const val NONE = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    const val CREDIT = "Bus positions: Bus Open Data Service, Department for Transport. Motorway signs: National Highways. " +
        "Contains public sector information licensed under the Open Government Licence v3.0. Roads © OpenStreetMap contributors (ODbL)."
    private const val OLD = 10 * 60_000L

    /** Only in the owner's test builds until it is proven; then it is part of Plus. */
    val offered: Boolean get() = BuildConfig.STORE != "play" && BuildConfig.TRYOUT && base.isNotBlank()
    fun on(prefs: Prefs) = offered && prefs.b(PreferenceKeys.TRAFFIC, true) && prefs.s(PreferenceKeys.TRAFFIC_FROM, "tomtom") == "horizon"

    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')
    /** Goes up each time the traffic is different (newer, or too old to show). */
    val stamp = mutableIntStateOf(0)

    class Area(val name: String, val box: DoubleArray, val roads: String, val live: String) {
        fun near(p: LL, by: Double = 0.3) = p.lon > box[0] - by && p.lat > box[1] - by && p.lon < box[2] + by && p.lat < box[3] + by
    }

    /** The roads in numbered pieces, each one way. */
    class Roads(val version: String, val lines: Array<DoubleArray>, val two: String, val left: Boolean, /** How far off a road can be drawn, in metres. */ private val reach: Double = 20.0) {
        private val k = cos(Math.toRadians(lines.firstOrNull()?.get(0) ?: 51.0)) * 111320.0
        private val grid = HashMap<Long, MutableList<DoubleArray>>()
        private fun cell(x: Int, y: Int) = x.toLong() * 1_000_003L + y
        init {
            for ((i, l) in lines.withIndex()) for (j in 2 until l.size step 2) {
                val ax = l[j - 1] * k; val ay = l[j - 2] * 111320.0; val bx = l[j + 1] * k; val by = l[j] * 111320.0
                if (hypot(bx - ax, by - ay) < 0.01) continue
                val s = doubleArrayOf(i.toDouble(), ax, ay, bx, by)
                for (x in floor((min(ax, bx) - reach - 5) / 250).toInt()..floor((max(ax, bx) + reach + 5) / 250).toInt())
                    for (y in floor((min(ay, by) - reach - 5) / 250).toInt()..floor((max(ay, by) + reach + 5) / 250).toInt()) grid.getOrPut(cell(x, y)) { ArrayList(4) } += s
            }
        }
        /** The piece the middle of [a]-[b] is on, going the same way, or -1. */
        fun at(a: LL, b: LL, within: Double = reach): Int {
            val ax = a.lon * k; val ay = a.lat * 111320.0; val dx = b.lon * k - ax; val dy = b.lat * 111320.0 - ay; val d = hypot(dx, dy)
            if (d < 0.1) return -1
            val x = ax + dx / 2; val y = ay + dy / 2
            var best = -1; var near = within
            for (s in grid[cell(floor(x / 250).toInt(), floor(y / 250).toInt())] ?: return -1) {
                val ex = s[3] - s[1]; val ey = s[4] - s[2]; val e = hypot(ex, ey)
                if ((ex * dx + ey * dy) / (e * d) < 0.82) continue   // (within about 35 degrees)
                val t = (((x - s[1]) * ex + (y - s[2]) * ey) / (e * e)).coerceIn(0.0, 1.0)
                val off = hypot(x - s[1] - t * ex, y - s[2] - t * ey)
                if (off < near) { near = off; best = s[0].toInt() }
            }
            return best
        }
    }
    /** The traffic at one moment: [code] has a figure for each piece (see server/traffic/README.md). */
    class Live(val version: String, val code: String, val at: Long, val buses: Int, val signs: Int)

    @Volatile private var areas: List<Area>? = null
    private var areasAt = 0L
    @Volatile private var roads: Roads? = null
    @Volatile private var live: Live? = null
    /** How old the traffic was when it came (by the server's clock: a head unit's own is often wrong), and when that was. */
    @Volatile private var ageThen = 0L
    @Volatile private var cameAt = 0L
    @Volatile private var askedAt = 0L
    @Volatile private var far = false
    @Volatile private var problem = ""
    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun age() = ageThen + SystemClock.elapsedRealtime() - cameAt
    private fun current(): Pair<Roads, Live>? {
        val r = roads ?: return null; val l = live ?: return null
        return if (l.version == r.version && l.code.length == r.lines.size && age() < OLD) r to l else null
    }

    fun parseIndex(text: String): List<Area> {
        val j = JSONObject(text); if (j.optInt("format") != 1) throw IOException("a newer list")
        val l = j.getJSONArray("areas")
        return (0 until l.length()).mapNotNull { i ->
            val o = l.getJSONObject(i); val b = o.getJSONArray("box"); val f = o.getString("roads"); val v = o.getString("live")
            if (listOf(f, v).any { !Regex("[a-z0-9-]+\\.json").matches(it) }) null else Area(o.getString("name"), DoubleArray(4) { b.getDouble(it) }, f, v)
        }
    }
    fun parseRoads(text: String): Roads {
        val j = JSONObject(text); if (j.optInt("format") != 1) throw IOException("newer roads")
        val l = j.getJSONArray("lines")
        return Roads(j.getString("version"), Array(l.length()) { i -> l.getJSONArray(i).let { p -> DoubleArray(p.length()) { p.getDouble(it) } } }, j.optString("two"), j.optBoolean("left"))
    }
    fun parseLive(text: String): Live {
        val j = JSONObject(text); if (j.optInt("format") != 1) throw IOException("newer traffic")
        return Live(j.getString("version"), j.getString("code"), j.getLong("at"), j.optInt("vehicles"), j.optInt("boards"))
    }

    /** Asks for the traffic if it is time to (about once a minute), when [here] or the route is near a place that has it. */
    suspend fun poll(ctx: Context, here: LL?, route: List<LL>?) {
        val now = SystemClock.elapsedRealtime()
        if (askedAt != 0L && now - askedAt < 55_000L || !busy.compareAndSet(false, true)) return
        try {
            val had = current() != null; val before = live
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try { read(File(ctx.cacheDir, "traffic"), here, route); problem = "" }
                catch (e: Exception) { problem = e.message?.take(60) ?: e.javaClass.simpleName }
            }
            if (live !== before && (live?.at != before?.at || live?.code != before?.code) || had != (current() != null)) stamp.intValue++
        } finally { askedAt = SystemClock.elapsedRealtime(); shownAt.intValue++; busy.set(false) }
    }

    internal fun read(dir: File, here: LL?, route: List<LL>?) {
        val now = SystemClock.elapsedRealtime()
        val list = areas?.takeIf { now - areasAt < 3600_000L } ?: parseIndex(get("index.json").first).also { areas = it; areasAt = now }
        val a = list.firstOrNull { x -> (here != null && x.near(here)) || (route != null && (route.indices step 20).any { x.near(route[it], 0.02) }) }
        far = a == null
        if (a == null) { live = null; return }
        val (text, wall) = get(a.live)
        val l = parseLive(text)
        if (roads?.version != l.version) {
            // (the roads are kept, and only fetched when they are different ones)
            dir.mkdirs(); val f = File(dir, a.roads)
            roads = (if (f.exists()) try { parseRoads(f.readText()) } catch (e: Exception) { null } else null) ?: get(a.roads).first.let { t ->
                parseRoads(t).also { dir.listFiles()?.forEach { o -> if (o.name != a.roads) o.delete() }; f.writeText(t) }
            }
            if (roads?.version != l.version) { areas = null; throw IOException("other roads") }
        }
        ageThen = max(0L, (if (wall > 0) wall else System.currentTimeMillis()) - l.at * 1000L); cameAt = SystemClock.elapsedRealtime(); live = l
    }

    /** A file from the "traffic" folder, and the server's time. */
    private fun get(name: String): Pair<String, Long> {
        Net.check()
        val c = URL("$base/traffic/$name").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 6000; c.readTimeout = 12000; c.useCaches = false
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() } to c.date
        } finally { c.disconnect() }
    }

    /**
     * The route's colours, one for each of its [n] steps: 0 none, 1 slow, 2 very slow. Only where more than one bus, or a sign, says so.
     * [unknown] is set where nothing (or only one bus) says how the road is: that is never the same as clear.
     */
    fun levels(pts: List<LL>, n: Int, unknown: BooleanArray? = null): IntArray {
        val out = IntArray(n); unknown?.fill(true); val (r, l) = current() ?: return out
        val m = min(n, pts.size - 1)
        for (i in 0 until m) { val p = r.at(pts[i], pts[i + 1]); if (p >= 0) { val c = l.code[p]; out[i] = when (c) { '2' -> 1; '3' -> 2; else -> 0 }; if (c in '1'..'3') unknown?.set(i, false) } }
        // (a few metres of junction between two known stretches would only make the line flicker)
        if (unknown != null) for ((a, b) in runs(m) { unknown[it] }) if (a > 0 && b < m && (a until b).sumOf { Geo.dist(pts[it], pts[it + 1]) } < 80.0) unknown.fill(false, a, b)
        return out
    }
    /** The stretches of 0 until [n] where [yes], each as (first, one past the last). */
    fun runs(n: Int, yes: (Int) -> Boolean): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>(); var from = -1
        for (i in 0..n) { val y = i < n && yes(i); if (y && from < 0) from = i else if (!y && from >= 0) { out += from to i; from = -1 } }
        return out
    }
    /** Somewhere to put traffic colours on a route planned on the device: ours, or live ones that arrive once there's signal (#776). */
    fun room(pts: List<LL>) = IntArray(max(0, pts.size - 1))
    /** Puts our colours on a route just planned. */
    fun colour(r: Route) {
        if (r.sev.isEmpty()) return
        val u = BooleanArray(r.sev.size); levels(r.pts, r.sev.size, u).copyInto(r.sev); r.unknown = u
    }

    /** The lines for the map, with the same names inside as TomTom's so the same layer draws them. [green]: moving roads too. */
    fun geoJson(green: Boolean): String {
        val (r, l) = current() ?: return NONE
        val out = JSONArray()
        for ((i, p) in r.lines.withIndex()) {
            val c = l.code[i]; val how = when (c) { '1', '4' -> 1.0; '2', '5' -> 0.5; '3', '6' -> 0.25; else -> continue }
            if (how == 1.0 && !green) continue
            val at = JSONArray(); for (j in p.indices step 2) at.put(JSONArray().put(p[j + 1]).put(p[j]))
            out.put(JSONObject().put("type", "Feature").put("geometry", JSONObject().put("type", "LineString").put("coordinates", at))
                .put("properties", JSONObject().put("traffic_level", how).put("unsure", c > '3').put("left_hand_traffic", r.left)
                    .put("traffic_road_coverage", if (r.two.getOrNull(i) == '1') "one_side" else "full")))
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }

    private val shownAt = mutableIntStateOf(0)
    /** The line under the setting. */
    fun status(): String {
        shownAt.intValue
        val l = live
        return when {
            askedAt == 0L -> L.t("Getting the traffic…")
            far -> L.t("Nothing to show here: you're too far from the test area")
            l == null || current() == null -> L.t("Not updating at the moment")
            else -> L.t("Working: updated {0} min ago, from {1} buses and {2} motorway signs", max(1L, (age() + 30_000L) / 60_000L), l.buses, l.signs)
        }
    }
    /** For the problem report. */
    fun report() = "Horizon traffic: " + (if (askedAt == 0L) "not asked yet" else if (far) "not near" else live?.let { "${age() / 1000} s old, ${it.buses} buses, ${it.signs} signs" } ?: "none") +
        if (problem.isNotBlank()) " · $problem" else ""
}
