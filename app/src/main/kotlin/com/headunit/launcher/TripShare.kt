package com.headunit.launcher

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Live trip sharing: a link that shows someone where you are and when you'll arrive, in any web browser (server/trips.js has the other end).
 * What's sent is only ever where you are now, the way ahead without its last kilometre, and the name of the town you're going to: never
 * the destination itself, nor where you've been. Close to the end no position is sent at all. One for the whole app, whichever screen
 * (the phone's or Android Auto's) is working out the trip.
 */
internal object TripShare {
    /** A share under way. [lat], [lon]: where the trip ends (kept on the phone only), so going somewhere else ends the share. */
    class On(val id: String, val key: String, val url: String, val lat: Double, val lon: Double)
    /** The trip at one moment. [secs]: the time left (the server adds it to its own clock: a head unit's is often wrong). */
    class State(val pos: LL, val heading: Double, val speed: Double, val secs: Double, val left: Double, val progress: Double, val route: Route, val end: LL, val imperial: Boolean)

    private const val PREF = "tripshare"
    /** How much of the end of the way is never sent, and how close to the end no position is. */
    internal const val HIDE = 1000.0

    var on by mutableStateOf<On?>(null)
        private set
    var starting by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)

    /** Part of Plus. */
    val offered: Boolean get() = SharedReportSync.available && Plus.extras

    /**
     * What's sent with the link: when you'll arrive ([arrive]; "" when that isn't known yet) and the link, and with [place] where you're going.
     * One message, so nobody has to send their arrival time as well (mronion212, #854).
     */
    fun message(link: String, arrive: String, place: String): String = when {
        arrive.isBlank() -> L.t("Follow my trip: {0}", link)
        place.isBlank() -> L.t("I'll arrive at {0}. Follow my drive on Horizon: {1}", arrive, link)
        else -> L.t("Going to: {0}. I'll arrive at {1}. Follow my drive on Horizon: {2}", place, arrive, link)
    }

    private var loaded = false
    @Volatile private var sentAt = 0L
    @Volatile private var lineAt = 0L
    @Volatile private var lineFor: Route? = null
    @Volatile private var busy = false
    private var byCar = false
    private var byAt = -60_000L
    private var shape: Pair<Route, IntArray>? = null

    /** A share that was going when the app was last closed (a stop for petrol with the ignition off, say) carries on. Main thread. */
    private fun load(prefs: Prefs) {
        if (loaded) return
        loaded = true
        val p = prefs.s(PREF, "").split("|")
        if (on == null && p.size == 5) { val la = p[3].toDoubleOrNull(); val lo = p[4].toDoubleOrNull(); if (la != null && lo != null) on = On(p[0], p[1], p[2], la, lo) }
    }

    internal fun nearEnd(s: State) = s.left < HIDE || Geo.dist(s.pos, s.end) < HIDE

    /** Starts sharing the trip [now] gives. Main thread. */
    fun start(scope: CoroutineScope, prefs: Prefs, now: () -> State?) {
        load(prefs)
        if (on != null || starting) return
        val s = now() ?: run { failed = true; return }
        starting = true; failed = false
        scope.launch {
            val made = withContext(Dispatchers.IO) { try {
                val b = body(s, true).put("town", townAt(if (HereSearch.gave(s.end)) LL(Math.round(s.end.lat * 100) / 100.0, Math.round(s.end.lon * 100) / 100.0) else s.end)).put("total", s.left.toLong()).put("mi", s.imperial)
                val a = SharedReportSync.trip(prefs, "POST", "/trips", b, true)
                if (a != null && a.first == 201) JSONObject(a.second).let { On(it.getString("id"), it.getString("key"), it.getString("url"), s.end.lat, s.end.lon) } else null
            } catch (e: Exception) { null } }
            starting = false
            if (made == null) { failed = true; return@launch }
            sentAt = SystemClock.elapsedRealtime(); lineAt = sentAt; lineFor = s.route
            on = made
            prefs.put(PREF, listOf(made.id, made.key, made.url, made.lat, made.lon).joinToString("|"))
            // (the trip ended, or changed, while the server was answering)
            val n = now()
            if (n == null || Geo.dist(n.end, s.end) > 300.0) stop(prefs, false)
        }
    }

    /** Ends it, here at once and on the server as soon as it answers (which forgets it by itself an hour after the last update). */
    fun stop(prefs: Prefs, arrived: Boolean) {
        load(prefs)
        val o = on ?: return
        on = null; failed = false
        prefs.put(PREF, "")
        // (not the screen's own scope: ending the trip is often the last thing done before the app closes)
        CoroutineScope(Dispatchers.IO).launch {
            for (i in 0 until 12) {
                val done = try { SharedReportSync.trip(prefs, "POST", "/trips/" + o.id + "/stop", JSONObject().put("key", o.key).put("arrived", arrived), false)?.first in listOf(200, 404) } catch (e: Exception) { false }
                if (done) break
                delay(minOf(5_000L shl i, 300_000L))
            }
        }
    }

    /** With each position: the server is told now and then. [gone]: said when it was ended from the other side (8 hours, say). Main thread. */
    fun tick(scope: CoroutineScope, prefs: Prefs, s: State?, car: Boolean, gone: () -> Unit) {
        load(prefs)
        val o = on ?: return
        s ?: return
        val t = SystemClock.elapsedRealtime()
        // (the phone's screen and Android Auto are both on the trip: one of them sends, the other steps in if it goes quiet)
        if (car != byCar && t - byAt < 20_000L) return
        byCar = car; byAt = t
        if (Geo.dist(s.end, LL(o.lat, o.lon)) > 300.0) { stop(prefs, false); gone(); return }
        if (busy || Net.offline || t - sentAt < (if (s.speed < 1.0) 30_000L else 10_000L)) return
        busy = true; sentAt = t
        val line = lineFor !== s.route || t - lineAt > 60_000L
        scope.launch {
            try {
                val code = withContext(Dispatchers.IO) { try { SharedReportSync.trip(prefs, "PUT", "/trips/" + o.id, body(s, line).put("key", o.key), false)?.first } catch (e: Exception) { null } }
                if (code == 200 && line) { lineAt = t; lineFor = s.route }
                if (code == 404 && on === o) { on = null; prefs.put(PREF, ""); gone() }
            } finally { busy = false }
        }
    }

    private fun body(s: State, line: Boolean): JSONObject {
        val b = JSONObject().put("secs", s.secs.toLong()).put("left", s.left.toLong())
        if (nearEnd(s)) return b.put("near", true)
        b.put("lat", round5(s.pos.lat)).put("lon", round5(s.pos.lon))
        if (s.heading in 0.0..360.0) b.put("h", s.heading.toInt())
        if (line) {
            val keep = shape?.takeIf { it.first === s.route }?.second ?: thin(s.route.pts, 480).also { shape = s.route to it }
            b.put("line", JSONArray(ahead(s.route, keep, s.pos, s.progress)))
        }
        return b
    }
    private fun round5(x: Double) = Math.round(x * 1e5) / 1e5

    /** The way still ahead, from where the car is to [HIDE] before the end: lat, lon, lat, lon... in 100 000ths of a degree. */
    internal fun ahead(r: Route, keep: IntArray, pos: LL, progress: Double): List<Int> {
        val out = ArrayList<Int>(keep.size * 2 + 2)
        fun add(p: LL) { out += Math.round(p.lat * 1e5).toInt(); out += Math.round(p.lon * 1e5).toInt() }
        add(pos)
        for (i in keep) if (r.cum[i] > progress && r.cum[i] < r.len - HIDE && Geo.dist(r.pts[i], r.pts.last()) > HIDE) add(r.pts[i])
        return out
    }

    /** Which points of a line to keep so it has at most [most] and still looks the same (Douglas-Peucker, coarser until it fits). */
    internal fun thin(pts: List<LL>, most: Int): IntArray {
        if (pts.size <= 2) return IntArray(pts.size) { it }
        val k = cos(Math.toRadians(pts[pts.size / 2].lat)) * 111_320.0
        val x = DoubleArray(pts.size) { pts[it].lon * k }; val y = DoubleArray(pts.size) { pts[it].lat * 111_320.0 }
        var by = 8.0
        while (true) {
            val keep = BooleanArray(pts.size); keep[0] = true; keep[pts.size - 1] = true
            val todo = ArrayDeque<IntArray>(); todo.add(intArrayOf(0, pts.size - 1))
            while (todo.isNotEmpty()) {
                val (a, b) = todo.removeLast()
                val dx = x[b] - x[a]; val dy = y[b] - y[a]; val l2 = dx * dx + dy * dy
                var far = by; var at = -1
                for (i in a + 1 until b) {
                    val t = if (l2 == 0.0) 0.0 else (((x[i] - x[a]) * dx + (y[i] - y[a]) * dy) / l2).coerceIn(0.0, 1.0)
                    val d = hypot(x[i] - x[a] - t * dx, y[i] - y[a] - t * dy)
                    if (d > far) { far = d; at = i }
                }
                if (at > 0) { keep[at] = true; todo.add(intArrayOf(a, at)); todo.add(intArrayOf(at, b)) }
            }
            val n = keep.count { it }
            if (n <= most) return pts.indices.filter { keep[it] }.toIntArray()
            by *= 2.0
        }
    }

    /** The town [p] is in, from OpenStreetMap's place lookup (asked to about 100 m); "" when it isn't known. Background thread. */
    private fun townAt(p: LL): String = try {
        Net.check()
        val at = String.format(java.util.Locale.US, "lat=%.3f&lon=%.3f", p.lat, p.lon)
        val c = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=14&addressdetails=1&$at").openConnection() as HttpURLConnection
        c.connectTimeout = 5000; c.readTimeout = 5000
        c.setRequestProperty("User-Agent", "HorizonNav/1.0")
        c.setRequestProperty("Accept-Language", java.util.Locale.getDefault().toLanguageTag())
        try { if (c.responseCode in 200..299) townOf(JSONObject(c.inputStream.bufferedReader().use { it.readText() })) else "" } finally { c.disconnect() }
    } catch (e: Exception) { "" }

    /** Nothing smaller than a village: a hamlet or a street would as good as give the address. */
    internal fun townOf(o: JSONObject): String {
        val a = o.optJSONObject("address") ?: return ""
        return listOf("village", "town", "city", "municipality", "county").firstNotNullOfOrNull { a.optString(it).takeIf { s -> s.isNotBlank() } }.orEmpty()
    }
}
