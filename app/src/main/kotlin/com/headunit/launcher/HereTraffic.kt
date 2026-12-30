package com.headunit.launcher

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

/**
 * HERE's live traffic, for Horizon Plus on phones and Android Auto (never on a head unit: see [HereDevice]). It comes as map squares
 * through the key server, which has the key and the limits (server/here.js).
 *
 * The app fetches the squares itself rather than leaving it to the map, because the map would ask at every move and zoom, try again by
 * itself after an error, and keep a copy on the device. HERE's terms, and what each square costs, need it this way: a few squares every
 * 5 or 10 minutes round the car or along a route, held in memory only and dropped when they are old. They are only for showing on
 * the screen: never put them in anything that is learnt, logged, reported or sent.
 */
internal object HereTraffic {
    /** Given to the map in place of a TomTom key. */
    const val MARK = "here"
    // (HERE's own wording and name: the same in every language)
    const val CREDIT = "Traffic © HERE"
    const val TERMS = "https://www.here.com/en-gb/terms/here-end-user-terms"

    val offered: Boolean get() = BuildConfig.STORE == "play" && Plus.offered
    fun on(prefs: Prefs) = offered && Plus.active && HereDevice.allowed && prefs.b(PreferenceKeys.TRAFFIC, true)

    /** Goes up each time the traffic held is different. */
    val stamp = mutableIntStateOf(0)
    /** There is traffic to show (so the credit must be there too). */
    var fresh by mutableStateOf(false)
        private set
    /** How many maps are up that show it (the phone's and the car's can both be). */
    val maps = mutableIntStateOf(0)

    // HERE puts more roads in a smaller square: only motorways and the like in one 100 km across, most A roads in one of 25 km, and the
    // rest of the main roads only in one of 3 km (tried round Southampton, December 2026)
    private const val NEAR = 13        // round the car and along the road just ahead (about 3 km across in Britain)
    private const val MID = 10         // round those (about 25 km)
    private const val FAR = 8          // the rest of a long route (about 100 km)
    private const val AHEAD = 25_000.0 // how much of the route ahead is in the small squares
    private const val SURE = 8_000.0   // how much of it always is; beyond that only where the larger ones don't know the route's own roads
    private const val AROUND = 6_000.0 // with no route: how far round the car the middle squares reach at least, in metres
    private const val MOST_NEAR = 14
    private const val MOST_MID = 4
    private const val MOST_FAR = 3
    private const val MOST_MORE = 14     // for other routes, beside your own
    private const val AT_ONCE = 4      // how many are asked for at the same time
    private const val EVERY = 5 * 60_000L
    private const val EVERY_PARKED = 15 * 60_000L
    private const val EVERY_LEFT = 30 * 60_000L
    private const val M = 60_000L
    private const val BAD = 15 * M     // how long a square that can't be had or read is left alone
    private const val LOOKED = 10 * M // how old the squares where you look on the map may be
    private const val MOST_SEEN = 8    // how many are asked for at one look
    private const val KEPT_SEEN = 16   // and how many are held beside those round the car and along the route
    private const val SEEN_DAY = 100   // and asked for in a day
    private const val OTHERS = 15 * M  // how old the squares along other routes may be
    /** From how old a square is asked for again: what is right round the car or on the route just ahead ([close]) first, the large far ones last. */
    internal fun renewFrom(zoom: Int, close: Boolean): Long = when { zoom <= FAR -> 20 * M; zoom <= MID || !close -> 10 * M; else -> 5 * M } - 45_000L
    /** From how old it is let go: long enough to be there until it is next asked for, a quarter of an hour on when just parked. */
    internal fun old(zoom: Int): Long = if (zoom <= FAR) 35 * M else 25 * M
    private const val MOST_LINES = 6000
    private const val MOST_EVENTS = 500   // in one square
    private const val MOST_BYTES = 3 * 1024 * 1024

    /** One road one way: [pts] is lat, lon, lat, lon... [level] is how it moves (1 freely, 0 not at all). [both]: the other way is there too, so it is drawn at the side. [kmh]: the speed on it, -1 when HERE gives only how it moves. */
    class Line(val pts: DoubleArray, val level: Double, val closed: Boolean, val left: Boolean, val both: Boolean, val minZoom: Double, val kmh: Double = -1.0, /** From one of the large squares, so drawn only roughly. */ val coarse: Boolean = false, /** HERE's own figure for how full the road is, 0 to 1 (-1: not given). */ val full: Double = -1.0)
    /** Roadworks, a closure, an accident...: [pts] is where it is, going the way it applies to. [from], [to]: when it is on, in seconds (0: not said). */
    class Event(val id: String, val cat: String, val pts: List<LL>, val from: Long, val to: Long)
    class Square(val lines: List<Line>, val at: Long, val events: List<Event> = emptyList())

    private val held = LinkedHashMap<Long, Square>()
    private var askedAt = 0L
    private var waitUntil = 0L
    private var askedFor: String? = null
    private var askedFrom: LL? = null
    @Volatile private var asked = 0
    @Volatile private var problem = ""
    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)
    /** Squares that couldn't be had or read, and until when they are left alone: one of them must not hold up the rest, or be paid for again and again. */
    private val bad = HashMap<Long, Long>()
    /** How many times running it was asked from the same spot, and how many times running there was no answer. */
    private var still = 0
    private var fails = 0
    /** Something came that isn't shown yet. */
    private var news = false

    // ------------------------------------------------------------------ which squares

    fun key(z: Int, x: Int, y: Int): Long = (z.toLong() shl 40) or (x.toLong() shl 20) or y.toLong()
    fun zoomOf(k: Long) = (k shr 40).toInt()
    fun xOf(k: Long) = ((k shr 20) and 0xFFFFF).toInt()
    fun yOf(k: Long) = (k and 0xFFFFF).toInt()
    private fun across(p: LL, z: Int) = (p.lon + 180) / 360 * (1 shl z)
    private fun down(p: LL, z: Int) = (1 - asinh(tan(Math.toRadians(p.lat.coerceIn(-85.0, 85.0)))) / PI) / 2 * (1 shl z)
    private fun at(p: LL, z: Int): Long { val n = 1 shl z; return key(z, Math.floorMod(floor(across(p, z)).toInt(), n), floor(down(p, z)).toInt().coerceIn(0, n - 1)) }

    /** The small squares nearest the car (four by four without the corners), then the middle ones round them; [moving]: a little further the way it is going ([bearing]). */
    fun round(p: LL, bearing: Double, moving: Boolean): List<Long> {
        val n = 1 shl NEAR; val b = Math.toRadians(bearing)
        val x = floor(across(p, NEAR) - 0.5 + if (moving) 0.8 * sin(b) else 0.0).toInt(); val y = floor(down(p, NEAR) - 0.5 - if (moving) 0.8 * cos(b) else 0.0).toInt()
        val out = LinkedHashSet<Long>()
        // (the middle four first, so what is nearest shows first)
        for (ring in 0..1) for (i in -1..2) for (j in -1..2) { val edge = (if (i < 0 || i > 1) 1 else 0) + (if (j < 0 || j > 1) 1 else 0); if (edge == ring) out += key(NEAR, Math.floorMod(x + i, n), (y + j).coerceIn(0, n - 1)) }
        val la = AROUND / 111_195.0; val lo = la / cos(Math.toRadians(p.lat.coerceIn(-80.0, 80.0)))
        out += at(p, MID); for (i in intArrayOf(-1, 1)) for (j in intArrayOf(-1, 1)) out += at(LL(p.lat + la * i, p.lon + lo * j), MID)
        return out.toList()
    }

    /** The squares along a route, from where [here] is on it: small ones for the next stretch, middle ones for longer, large ones for the rest. */
    fun along(pts: List<LL>, here: LL?): List<Long> = ahead(pts, here).let { it.near.keys.toList() + it.wide }

    /** [near]: the small squares, each with the stretch of the route it was found for (metres from its point number [from]). [wide]: the larger ones. */
    class Ahead(val near: Map<Long, DoubleArray>, val wide: List<Long>, val from: Int)

    fun ahead(pts: List<LL>, here: LL?): Ahead {
        if (pts.isEmpty()) return Ahead(emptyMap(), emptyList(), 0)
        var from = 0
        if (here != null) { var best = Double.MAX_VALUE; for (i in pts.indices) { val d = Geo.dist(here, pts[i]); if (d < best) { best = d; from = i } } }
        val near = LinkedHashMap<Long, DoubleArray>(); val mid = LinkedHashSet<Long>(); val far = LinkedHashSet<Long>()
        var gone = 0.0
        for (i in from until pts.size) {
            // (a long straight has no points on it, so the squares it crosses are found every kilometre)
            val a = if (i == from) pts[i] else pts[i - 1]; val b = pts[i]; val d = Geo.dist(a, b); val n = floor(d / 1000).toInt() + 1
            for (s in 1..n) {
                val t = s.toDouble() / n; val p = LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                val m = gone + d * t
                if (m <= AHEAD) { val k = at(p, NEAR); val r = near[k]; if (r != null) r[1] = m else if (near.size < MOST_NEAR) near[k] = doubleArrayOf(m, m) }
                // (the middle ones from the start: they have the main roads beside the route too)
                if (mid.size < MOST_MID || at(p, MID) in mid) mid += at(p, MID)
                else { far += at(p, FAR); if (far.size > MOST_FAR) { far.remove(far.last()); return Ahead(near, mid.toList() + far, from) } }
            }
            gone += d
        }
        return Ahead(near, mid.toList() + far, from)
    }

    /**
     * The small squares further on that are worth asking for: where the larger ones held already have the traffic on the route's own roads (motorways and
     * most A roads), a small one would only add the side roads there, and it is asked for once you're nearer.
     */
    internal fun further(a: Ahead, pts: List<LL>): List<Long> {
        val some = a.near.filter { it.value[0] > SURE }; if (some.isEmpty()) return emptyList()
        val wide = Shot(shot.squares.filter { zoomOf(it.first) < NEAR })
        if (wide.squares.isEmpty()) return some.keys.toList()
        val end = some.values.maxOf { it[1] } + 1000.0
        val part = ArrayList<LL>(); val cum = ArrayList<Double>(); var m = 0.0
        for (i in a.from until pts.size) { if (part.isNotEmpty()) m += Geo.dist(pts[i - 1], pts[i]); part += pts[i]; cum += m; if (m > end) break }
        val cover = look(part, cum.toDoubleArray(), part.size - 1, false, wide) { it * 0.05 }.live?.cover ?: return some.keys.toList()
        return some.filter { (_, r) -> val from = r[0] - 200; val to = r[1] + 200
            cover.sumOf { (minOf(to, it.end) - maxOf(from, it.off)).coerceAtLeast(0.0) } < (to - from) * 0.85 }.keys.toList()
    }

    /**
     * The squares on the screen when the map is dragged somewhere else, nearest the middle ([c]) first. [box]: west, south, east, north. The larger
     * ones cost the same, so a whole city is one or two; the small ones only once zoomed in close.
     */
    fun seen(c: LL, zoom: Double, box: DoubleArray): List<Long> {
        val z = if (zoom.isNaN()) return emptyList() else if (zoom >= NEAR) NEAR else if (zoom >= MID) MID else if (zoom >= FAR) FAR else return emptyList()
        val n = 1 shl z; val cx = across(c, z); val cy = down(c, z)
        // (a tilted map sees far away at its top: no further than two squares from the middle)
        fun over(lon: Double): Double { val d = (lon - c.lon).let { if (it > 180) it - 360 else if (it < -180) it + 360 else it }; return cx + (d / 360 * n).coerceIn(-2.0, 2.0) }
        val x0 = over(box[0]); val x1 = over(box[2]); val y0 = down(LL(box[3], c.lon), z).coerceAtLeast(cy - 2); val y1 = down(LL(box[1], c.lon), z).coerceAtMost(cy + 2)
        if (x1 < x0 || y1 < y0) return emptyList()
        val all = ArrayList<Pair<Long, Double>>()
        for (x in floor(x0).toInt()..floor(x1).toInt()) for (y in floor(y0).toInt().coerceAtLeast(0)..floor(y1).toInt().coerceAtMost(n - 1)) {
            val dx = x + 0.5 - cx; val dy = y + 0.5 - cy; all += key(z, Math.floorMod(x, n), y) to dx * dx + dy * dy
        }
        return all.sortedBy { it.second }.take(MOST_SEEN).map { it.first }
    }

    // ------------------------------------------------------------------ keeping it fresh

    /** Where on the map you last looked, away from the car: the roadworks and closures there are shown too. */
    @Volatile var lookedAt: LL? = null
        private set

    /**
     * The map was dragged somewhere else and left still: the squares there that aren't held yet. Once for each look: staying there asks for
     * nothing more. False: it couldn't be asked just now, so try again in a moment.
     */
    suspend fun look(ctx: Context, prefs: Prefs, c: LL, zoom: Double, box: DoubleArray): Boolean {
        if (!on(prefs)) return true
        val now = SystemClock.elapsedRealtime()
        if (now < waitUntil) return true
        // (the squares round the car first)
        if (askedAt == 0L || KeyServer.pass.isEmpty() || !busy.compareAndSet(false, true)) return false
        try {
            lookedAt = c
            val want = seen(c, zoom, box).filter { k -> k !in bad && held[k]?.let { now - it.at < LOOKED } != true }
            if (want.isEmpty()) return true
            val p = ctx.getSharedPreferences("here", Context.MODE_PRIVATE); val today = System.currentTimeMillis() / 86_400_000L
            val used = if (p.getLong("seen_day", 0L) == today) p.getInt("seen", 0) else 0
            val before = asked
            try { get(want.take((SEEN_DAY - used).coerceAtLeast(0)), prefs, KeyServer.pass, 0, LOOKED) }
            finally {
                val n = asked - before
                if (n > 0) { looked += n; p.edit().putLong("seen_day", today).putInt("seen", used + n).apply() }
                trim(want.toSet())
            }
            return true
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { return true } finally { if (news) changed(); busy.set(false) }
    }
    @Volatile private var looked = 0
    private fun trim(want: Collection<Long>) { while (held.size > MOST_NEAR + MOST_MID + MOST_FAR + MOST_MORE + KEPT_SEEN) held.remove(held.keys.firstOrNull { it !in want } ?: break) }

    /** How long until it is looked at again; which squares are then old enough to be asked for is up to [renewFrom]. Left in one place with the map up ([still]: how many times running it was asked from there), half an hour. Parked with no route, the same roads would only be paid for again and again: less often then, but not when the map has just been [opened]. */
    fun every(route: Boolean, opened: Boolean, speed: Double, moved: Double, still: Int = 0): Long =
        if (opened || speed >= 2.0 || moved >= 200.0) EVERY
        // (with a route it may be a queue: only after three quarters of an hour without moving)
        else if (route) { if (still >= 9) EVERY_LEFT else EVERY } else if (still >= 4) EVERY_LEFT else EVERY_PARKED

    /** Called every few seconds while the map is on the screen; asks only when it is time to. [opened]: the first time since it came on the screen. False: it was still busy, so ask again in a moment. */
    suspend fun poll(ctx: Context, prefs: Prefs, here: LL?, bearing: Double, speed: Double, route: Route?, opened: Boolean = false): Boolean {
        HereDevice.check(ctx, prefs)
        if (!busy.compareAndSet(false, true)) return false
        try {
            val now = SystemClock.elapsedRealtime()
            if (!on(prefs)) { if (held.isNotEmpty()) { held.clear(); changed() }; askedAt = 0L; askedFor = null; return true }
            if (held.entries.removeAll { now - it.value.at > old(zoomOf(it.key)) + (if (still >= 4) EVERY_PARKED else 0L) }) changed()
            if (here == null && route == null || now < waitUntil) return true
            // (the same trip planned again on the way isn't a new route)
            val trip = route?.pts?.lastOrNull()?.let { "%.3f %.3f".format(java.util.Locale.US, it.lat, it.lon) }
            val moved = askedFrom?.let { a -> here?.let { Geo.dist(a, it) } } ?: Double.MAX_VALUE
            val every = every(trip != null, opened, speed, moved, still)
            // (a new trip, or one that has ended: the roads round the car aren't the ones along the route)
            if (askedAt != 0L && now - askedAt < every && trip == askedFor) return true
            val pass = KeyServer.pass
            if (pass.isEmpty()) { problem = "no session"; return true }
            val ahead = if (route == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { ahead(route.pts, here) }
            var want = if (ahead != null) ahead.near.filter { it.value[0] <= SURE }.keys.toList() + ahead.wide else round(here!!, bearing, speed > 5)
            still = if (!opened && moved < 200.0 && trip == askedFor) still + 1 else 0
            askedAt = now; askedFor = trip; askedFrom = here; problem = ""
            var done = false
            try {
            // (with no route: the four small squares the car is in the middle of, more often than those round them)
            val all = get(want, prefs, pass, if (route != null) 0 else 4)
            if (ahead != null && all) {
                if (news) changed()
                val more = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { further(ahead, route!!.pts) }
                want = want + more; get(more, prefs, pass, 0)
            }
            done = true
            } finally {
                trim(want)
                if (news) changed()
                // (the app was put away in the middle: the rest is asked for when it is back)
                if (!done) askedAt = 0L
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { problem = e.javaClass.simpleName; waitUntil = SystemClock.elapsedRealtime() + EVERY
        } finally { busy.set(false) }
        return true
    }
    /** Asks for the squares in [want] that aren't here yet or are getting old (the first [close] of them sooner). False when it had to stop: a refusal, no answer, or switched off. */
    private suspend fun get(want: List<Long>, prefs: Prefs, pass: String, close: Int, renew: Long = 0L): Boolean {
        val now = SystemClock.elapsedRealtime(); bad.values.removeAll { it <= now }
        fun young(k: Long, close: Boolean): Boolean { val h = held[k] ?: return false; val most = if (renew > 0) renew else renewFrom(zoomOf(k), close); return now - h.at < most }
        for (some in want.filterIndexed { i, k -> k !in bad && !young(k, i < close) }.chunked(AT_ONCE)) {
            // (put away, or switched off, while it was asking)
            currentCoroutineContext().ensureActive()
            if (!on(prefs)) return false
            // (what has been asked for is paid for: it is kept even when the route changes or the app is put away meanwhile)
            val all = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { some.map { k -> async(kotlinx.coroutines.Dispatchers.IO) {
                k to try { fetch(k, pass) } catch (e: IOException) { Reply(null, "no answer", (2 * M shl fails.coerceAtMost(3)).coerceAtMost(EVERY_PARKED)) } catch (e: Throwable) { Reply(null, e.javaClass.simpleName, EVERY, own = true) } } }.map { it.await() } }
            asked += all.size
            for ((k, r) in all) if (r.lines != null) { held.remove(k); held[k] = Square(r.lines, SystemClock.elapsedRealtime(), r.events); news = true } else if (r.own) bad[k] = SystemClock.elapsedRealtime() + BAD
            val some1 = all.any { it.second.lines != null }; if (some1) fails = 0
            // (only that square's own trouble: on with the others)
            val r = all.firstOrNull { it.second.lines == null && !(it.second.own && some1) }?.second ?: continue
            if (r.problem == "no answer") fails++
            problem = r.problem; waitUntil = SystemClock.elapsedRealtime() + r.wait; askedAt = 0L; if (r.problem == "HTTP 401") KeyServer.renew(); return false
        }
        return true
    }

    /**
     * The squares along other routes too, so that they can be compared with yours fairly: the ones not here yet, up to [MOST_MORE]. Once for each
     * choice of routes, or each time a way round the traffic is looked for.
     */
    suspend fun more(prefs: Prefs, routes: List<Route>): Boolean {
        if (!on(prefs) || SystemClock.elapsedRealtime() < waitUntil || KeyServer.pass.isEmpty() || !busy.compareAndSet(false, true)) return false
        try {
            val now = SystemClock.elapsedRealtime()
            fun need(l: List<Long>) = l.distinct().filter { k -> k !in bad && held[k]?.let { now - it.at < OTHERS } != true }
            val all = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { routes.map { it to ahead(it.pts, null) } }
            // (the large ones first: each has the most of a route in it. Then the small ones where those don't know the way's own roads)
            val wide = need(all.flatMap { it.second.wide }).sortedBy { zoomOf(it) }.take(MOST_MORE)
            if (get(wide, prefs, KeyServer.pass, 0, OTHERS)) {
                if (news) changed()
                val near = need(kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { all.flatMap { (r, a) -> a.near.filter { it.value[0] <= SURE }.keys + further(a, r.pts) } }).take(MOST_MORE - wide.size)
                get(near, prefs, KeyServer.pass, 0, OTHERS)
            }
            return true
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { return true } finally { if (news) changed(); busy.set(false) }
    }
    private fun changed() { news = false; shot = Shot(held.entries.map { it.key to it.value }); fresh = held.isNotEmpty(); stamp.intValue++ }

    /** What is held now, for the work done off the main thread. */
    private class Shot(val squares: List<Pair<Long, Square>>) {
        private val zooms = squares.map { zoomOf(it.first) }.distinct()
        private val keys: Set<Long> = squares.map { it.first }.toSet()
        /** Each square's lines, without the parts of a larger square's that a smaller one held has too. */
        val lines: List<Line> by lazy {
            val all = ArrayList<Line>()
            for ((k, s) in squares) { val finer = zooms.filter { it > zoomOf(k) }; if (finer.isEmpty()) all += s.lines else for (l in s.lines) outside(l, all) { p -> finer.none { at(p, it) in keys } } }
            if (all.size <= MOST_LINES) all else all.sortedBy { it.minZoom }.take(MOST_LINES)
        }
        /** The closed stretches of road among what is happening, cut the same way as [lines]: HERE has most closures there, not in the traffic itself. */
        val shut: List<Pair<Event, Line>> by lazy {
            val out = ArrayList<Pair<Event, Line>>()
            for ((k, s) in squares) { val finer = zooms.filter { it > zoomOf(k) }
                for (e in s.events) if (e.cat == "roadClosed" && e.pts.size > 1) {
                    val l = Line(DoubleArray(e.pts.size * 2) { i -> e.pts[i / 2].let { if (i % 2 == 0) it.lat else it.lon } }, 0.0, true, false, false, 0.0)
                    val cut = ArrayList<Line>(); outside(l, cut) { p -> finer.none { at(p, it) in keys } }
                    for (c in cut) out += e to c
                } }
            out
        }
        /** How many lines have the other direction's on the same spot. None of a motorway's do: its two sides are drawn apart. */
        val paired: Int by lazy { lines.count { it.both } }
    }
    @Volatile private var shot = Shot(emptyList())

    /** Adds the parts of [l] to [out] whose steps' middles are [wanted]: the line itself when that is all of it. */
    internal fun outside(l: Line, out: MutableList<Line>, wanted: (LL) -> Boolean) {
        val n = l.pts.size / 2; var from = -1
        fun end(to: Int) { if (from == 0 && to == n - 1) out += l
            else if (from >= 0) out += Line(l.pts.copyOfRange(from * 2, to * 2 + 2), l.level, l.closed, l.left, l.both, l.minZoom, l.kmh, l.coarse, l.full); from = -1 }
        for (i in 0 until n - 1) {
            val yes = wanted(LL((l.pts[i * 2] + l.pts[i * 2 + 2]) / 2, (l.pts[i * 2 + 1] + l.pts[i * 2 + 3]) / 2))
            if (yes) { if (from < 0) from = i } else end(i)
        }
        end(n - 1)
    }

    private class Reply(val lines: List<Line>?, val problem: String = "", val wait: Long = 0L, val events: List<Event> = emptyList(), /** It may be only this square that can't be had. */ val own: Boolean = false)

    private fun fetch(k: Long, pass: String): Reply {
        Net.check()
        val c = URL(BuildConfig.KEY_SERVER.trimEnd('/') + "/here/tile/${zoomOf(k)}/${xOf(k)}/${yOf(k)}").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 15000; c.useCaches = false
            c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("X-Plus-Session", pass)
            return when (val code = c.responseCode) {
                200 -> { val ev = ArrayList<Event>(); Reply(decode(c.inputStream.use { read(it) }, zoomOf(k), xOf(k), yOf(k), ev), events = ev) }
                204 -> Reply(emptyList())
                else -> Reply(null, "HTTP $code", pause(code, c.getHeaderField("retry-after")), own = code == 400 || code == 424)
            }
        } finally { c.disconnect() }
    }
    /** How long to leave it after a refusal. */
    fun pause(code: Int, after: String?): Long = when (code) {
        401 -> 2 * 60_000L   // (the session ran out: a new one is asked for)
        403 -> 60 * 60_000L   // (switched off)
        // (a limit used up: until it starts again, but looked at now and then as the owner may raise it)
        429 -> ((after?.trim()?.toLongOrNull() ?: 3600L) * 1000).coerceIn(EVERY, 3 * 60 * 60_000L)
        else -> EVERY
    }
    private fun read(s: java.io.InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val b = ByteArray(16384)
        while (true) { val n = s.read(b); if (n < 0) return out.toByteArray(); if (out.size() + n > MOST_BYTES) throw IllegalStateException("too big"); out.write(b, 0, n) }
    }

    // ------------------------------------------------------------------ reading a square (a Mapbox Vector Tile: github.com/mapbox/vector-tile-spec)

    private class Pb(val b: ByteArray, var i: Int, val end: Int) {
        init { if (end > b.size || end < i) throw IllegalStateException("cut short") }
        var tag = 0
        fun next(): Boolean { if (i >= end) return false; tag = varint().toInt(); return true }
        fun varint(): Long { var r = 0L; var s = 0; while (true) { if (i >= end || s > 63) throw IllegalStateException("cut short"); val x = b[i++].toInt(); r = r or ((x and 0x7F).toLong() shl s); if (x >= 0) return r; s += 7 } }
        fun sub(): Pb { val n = varint(); if (n < 0 || n > end - i) throw IllegalStateException("cut short"); return Pb(b, i, i + n.toInt()).also { i += n.toInt() } }
        fun text(): String = sub().let { String(it.b, it.i, it.end - it.i, Charsets.UTF_8) }
        fun fixed(n: Int): Long { if (end - i < n) throw IllegalStateException("cut short"); var r = 0L; for (k in 0 until n) r = r or ((b[i + k].toLong() and 0xFF) shl (8 * k)); i += n; return r }
        fun skip() { when (tag and 7) { 0 -> varint(); 1 -> fixed(8); 2 -> sub(); 5 -> fixed(4); else -> throw IllegalStateException("not a tile") } }
    }

    /** The traffic lines in a square. What is happening on its roads goes in [events]. */
    fun decode(bytes: ByteArray, z: Int, x: Int, y: Int, events: MutableList<Event>? = null): List<Line> {
        val p = Pb(bytes, 0, bytes.size); val out = ArrayList<Line>()
        while (p.next()) if (p.tag == 26) layer(p.sub(), z, x, y, out, events) else p.skip()
        return out
    }

    /**
     * HERE calls a road clear until it is about 40% full. From a quarter full other maps show it in amber, and so does this one, or a town
     * with traffic building up was green all over (148 of 1869 clear roads round Southampton on a weekday lunchtime).
     */
    internal fun shown(level: Double, full: Double): Double = if (level >= 0.75 && full >= 0.25) FILLING else level
    private const val FILLING = 0.74

    private fun layer(p: Pb, z: Int, x: Int, y: Int, out: MutableList<Line>, events: MutableList<Event>?) {
        var name = ""; val keys = ArrayList<String>(); val values = ArrayList<Any>(); val features = ArrayList<Pb>(); var extent = 4096.0
        while (p.next()) when (p.tag) {
            10 -> name = p.text(); 18 -> features += p.sub(); 26 -> keys += p.text(); 34 -> values += value(p.sub()); 40 -> extent = p.varint().toDouble().coerceAtLeast(1.0); else -> p.skip()
        }
        if (name == "traffic_incidents" && events != null) { happenings(features, keys, values, z, x, y, extent, events); return }
        if (name != "traffic_flow") return
        class Raw(val pts: IntArray, val level: Double, val closed: Boolean, val left: Boolean, val minZoom: Double, val kmh: Double, val full: Double)
        val raw = ArrayList<Raw>()
        for (f in features) {
            var tags: Pb? = null; var shape: Pb? = null; var type = 0
            while (f.next()) when (f.tag) { 18 -> tags = f.sub(); 24 -> type = f.varint().toInt(); 34 -> shape = f.sub(); else -> f.skip() }
            if (type != 2 || shape == null || tags == null) continue
            var kind = ""; var left = false; var min = 0.0; var kmh = -1.0; var full = -1.0
            while (tags.i < tags.end) {
                val k = keys.getOrNull(tags.varint().toInt()); val v = values.getOrNull(tags.varint().toInt())
                when (k) { "kind" -> kind = v as? String ?: ""; "drives_on_left" -> left = v == true || v == "true"; "min_zoom" -> min = (v as? Number)?.toDouble() ?: 0.0
                    "speed" -> kmh = ((v as? Number)?.toDouble() ?: (v as? String)?.toDoubleOrNull())?.takeIf { it in 0.0..300.0 } ?: -1.0
                    "congestion" -> full = ((v as? Number)?.toDouble() ?: (v as? String)?.toDoubleOrNull())?.takeIf { it in 0.0..1.0 } ?: -1.0 }
            }
            val level = shown(level(kind) ?: continue, full)
            for (l in shape(shape)) raw += Raw(l, level, kind == "none", left, min, kmh, full)
        }
        // (a road whose other direction has a line on the same spot: both are then drawn a little to their own side)
        val steps = LongArray(raw.sumOf { it.pts.size / 2 - 1 }); var n = 0
        for (r in raw) for (i in 2 until r.pts.size step 2) steps[n++] = step(r.pts, i - 2, i)
        steps.sort()
        val size = (1 shl z).toDouble()
        for (r in raw) {
            var back = 0; for (i in 2 until r.pts.size step 2) if (java.util.Arrays.binarySearch(steps, step(r.pts, i, i - 2)) >= 0) back++
            val pts = DoubleArray(r.pts.size)
            for (i in pts.indices step 2) { pts[i] = Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + r.pts[i + 1] / extent) / size)))); pts[i + 1] = (x + r.pts[i] / extent) / size * 360 - 180 }
            out += Line(pts, r.level, r.closed, r.left, back * 2 >= r.pts.size / 2 - 1, r.minZoom, r.kmh, z < NEAR, r.full)
        }
    }
    private fun happenings(features: List<Pb>, keys: List<String>, values: List<Any>, z: Int, x: Int, y: Int, extent: Double, out: MutableList<Event>) {
        val size = (1 shl z).toDouble()
        for (f in features) {
            if (out.size >= MOST_EVENTS) return
            var tags: Pb? = null; var shape: Pb? = null; var type = 0
            while (f.next()) when (f.tag) { 18 -> tags = f.sub(); 24 -> type = f.varint().toInt(); 34 -> shape = f.sub(); else -> f.skip() }
            if (type != 2 || shape == null || tags == null) continue
            var id = ""; var kind = ""; var shut = false; var from = 0L; var to = 0L
            while (tags.i < tags.end) {
                val k = keys.getOrNull(tags.varint().toInt()); val v = values.getOrNull(tags.varint().toInt())
                fun whole() = (v as? Number)?.toLong() ?: v?.toString()?.toLongOrNull() ?: 0L
                when (k) { "id" -> id = v?.toString() ?: ""; "kind" -> kind = v as? String ?: ""; "road_closed" -> shut = v == true || v == "true"; "start_time" -> from = whole(); "stop_time" -> to = whole() }
            }
            val cat = happening(kind, shut) ?: continue
            for (l in shape(shape)) {
                val pts = ArrayList<LL>(l.size / 2)
                for (i in l.indices step 2) pts += LL(Math.toDegrees(atan(sinh(PI * (1 - 2 * (y + l[i + 1] / extent) / size)))), (x + l[i] / extent) / size * 360 - 180)
                out += Event(id.ifEmpty { "$z.$x.$y.${out.size}" }, cat, pts, from, to)
            }
        }
    }
    /** HERE's word for what is happening as the app's own. Null: nothing to show (a queue is in the traffic lines already). */
    fun happening(kind: String, shut: Boolean): String? = if (shut || kind == "road_closure") "roadClosed" else when (kind) {
        "construction" -> "roadWorks"; "lane_restriction" -> "laneClosed"; "accident" -> "accident"; "disabled_vehicle" -> "breakdown"; "road_hazard", "weather" -> "danger"; else -> null
    }

    const val ID = "here-"
    /** One thing on the map can be in several pieces: what they have in common. */
    fun whole(id: String) = if (id.startsWith(ID)) id.substringBefore('~') else id

    /**
     * What is happening now on the roads in the box, from the squares held (asking for nothing). [now]: seconds. A smaller square's piece comes before
     * a larger one's of the same thing, which is left out.
     */
    fun events(minLon: Double, minLat: Double, maxLon: Double, maxLat: Double, now: Long = System.currentTimeMillis() / 1000): List<Incident> {
        val out = ArrayList<Incident>(); val at = HashMap<String, Int>()
        for ((k, s) in shot.squares.sortedByDescending { zoomOf(it.first) }) for (e in s.events) {
            if (e.from > now || e.to in 1 until now) continue
            if (e.pts.none { it.lon in minLon..maxLon && it.lat in minLat..maxLat }) continue
            val z = at.getOrPut(e.id) { zoomOf(k) }; if (z != zoomOf(k)) continue
            out += Incident("$ID${e.id}~${out.size}", e.cat, "", 0, e.pts, until = e.to)
        }
        return out
    }

    /**
     * Where the traffic lines have a road as closed with nothing about it among what is happening, so that it gets a sign on the map too: one for each
     * place, none within 300 m of another or of a closure that has its own.
     */
    fun closedLines(minLon: Double, minLat: Double, maxLon: Double, maxLat: Double, now: Long = System.currentTimeMillis() / 1000): List<Incident> {
        val s = shot; val had = ArrayList<LL>(); val out = ArrayList<Incident>()
        fun box(p: LL) = p.lon in minLon..maxLon && p.lat in minLat..maxLat
        for ((_, q) in s.squares) for (e in q.events) if (e.cat == "roadClosed" && e.from <= now && e.to !in 1 until now) for (p in e.pts) if (box(p)) had += p
        for (l in s.lines) {
            if (!l.closed) continue
            if (out.size >= 40) break
            val pts = List(l.pts.size / 2) { LL(l.pts[it * 2], l.pts[it * 2 + 1]) }
            if (pts.size < 2 || !box(pts[0]) || had.any { h -> pts.any { Geo.dist(it, h) < 300.0 } }) continue
            had += pts; out += Incident("${ID}line~${out.size}", "roadClosed", "", 0, pts)
        }
        return out
    }

    private fun step(p: IntArray, a: Int, b: Int): Long = ((p[a].toLong() and 0xFFFF) shl 48) or ((p[a + 1].toLong() and 0xFFFF) shl 32) or ((p[b].toLong() and 0xFFFF) shl 16) or (p[b + 1].toLong() and 0xFFFF)

    /** HERE's word for the traffic as a figure on the same scale as TomTom's, so the map's own colours and settings work the same. Null: not known. */
    fun level(kind: String): Double? = when (kind) { "free" -> 1.0; "minor" -> 0.7; "slow" -> 0.45; "queuing" -> 0.2; "stationary" -> 0.05; "none" -> 0.0; else -> null }

    private fun value(p: Pb): Any {
        var v: Any = ""
        while (p.next()) when (p.tag) {
            10 -> v = p.text(); 21 -> v = java.lang.Float.intBitsToFloat(p.fixed(4).toInt()).toDouble(); 25 -> v = java.lang.Double.longBitsToDouble(p.fixed(8))
            32, 40 -> v = p.varint(); 48 -> v = p.varint().let { (it ushr 1) xor -(it and 1) }; 56 -> v = p.varint() != 0L; else -> p.skip()
        }
        return v
    }

    private fun shape(p: Pb): List<IntArray> {
        val out = ArrayList<IntArray>(1); var x = 0; var y = 0; var cur = IntArray(32); var n = 0
        fun end() { if (n >= 4) out += cur.copyOf(n); n = 0 }
        fun zig(): Int = p.varint().toInt().let { (it ushr 1) xor -(it and 1) }
        while (p.i < p.end) {
            val c = p.varint().toInt(); val what = c and 7; val times = c ushr 3
            if (what != 1 && what != 2) continue
            repeat(times) {
                if (what == 1) end()
                val dx = zig(); val dy = zig(); x += dx; y += dy
                if (what == 1 || dx != 0 || dy != 0) { if (n + 2 > cur.size) cur = cur.copyOf(cur.size * 2); cur[n++] = x; cur[n++] = y }
            }
        }
        end(); return out
    }

    // ------------------------------------------------------------------ for the map and the route

    /** The roads closed now that the traffic lines don't have as closed already, each once (the two directions are often on the same spot). */
    private fun closures(s: Shot, now: Long): List<Line> {
        if (s.shut.isEmpty()) return emptyList()
        val had = HashSet<Long>()
        fun spot(l: Line, i: Int) = Math.round(l.pts[i] * 1e5) * 100_000_000L + Math.round(l.pts[i + 1] * 1e5)
        for (l in s.lines) if (l.closed) for (i in l.pts.indices step 2) had += spot(l, i)
        val out = ArrayList<Line>()
        for ((e, l) in s.shut) {
            if (e.from > now || e.to in 1 until now) continue
            if ((l.pts.indices step 2).count { spot(l, it) in had } * 2 > l.pts.size / 2) continue
            for (i in l.pts.indices step 2) had += spot(l, i)
            out += l
        }
        return out
    }

    /** The lines for the map, with the same names inside as TomTom's so the same layers draw them. [green]: free-flowing roads too. */
    fun geoJson(green: Boolean, now: Long = System.currentTimeMillis() / 1000): String {
        val s0 = shot; val lines = s0.lines + closures(s0, now)
        val s = StringBuilder(lines.size * 200 + 64).append("{\"type\":\"FeatureCollection\",\"features\":[")
        var some = false
        for (l in lines) {
            if (l.level == 1.0 && !green) continue
            if (some) s.append(','); some = true
            s.append("{\"type\":\"Feature\",\"geometry\":{\"type\":\"LineString\",\"coordinates\":[")
            for (i in l.pts.indices step 2) { if (i > 0) s.append(','); s.append('[').append(five(l.pts[i + 1])).append(',').append(five(l.pts[i])).append(']') }
            s.append("]},\"properties\":{\"traffic_level\":").append(l.level).append(",\"road_closure\":").append(l.closed).append(",\"left_hand_traffic\":").append(l.left)
                .append(",\"traffic_road_coverage\":\"").append(if (l.both) "one_side" else "full").append("\"}}")
        }
        return s.append("]}").toString()
    }
    private fun five(d: Double) = Math.round(d * 1e5) / 1e5

    /** What HERE says about a route: [levels] is the colour of each of its steps (0 none, 1 slow, 2 very slow), [live] the time it costs (null: it says nothing about it). */
    class Look(val levels: IntArray, val live: RouteLive?)

    /**
     * HERE's traffic on the route [pts] ([cum] metres along), for its first [n] steps. [base]: the seconds the road usually takes with no traffic from
     * its start to so many metres along. Nothing when HERE's lines don't tell the two directions apart: a queue the other way could then be
     * taken for one on your route.
     */
    fun look(pts: List<LL>, cum: DoubleArray, n: Int, note: Boolean = true, base: (Double) -> Double): Look = look(pts, cum, n, note, shot, base)
    private fun look(pts: List<LL>, cum: DoubleArray, n: Int, note: Boolean, s: Shot, base: (Double) -> Double): Look {
        val out = IntArray(n); val m = minOf(n, pts.size - 1)
        if (note) onRoute = ""
        if (s.lines.isEmpty() || m < 1 || cum.size < pts.size) return Look(out, null)
        // (only the roads round the route are sorted for looking up: all of them would be a lot of memory on a small phone)
        val cells = HashSet<Long>()
        fun cell(lat: Double, lon: Double, i: Int = 0, j: Int = 0) = (floor(lat * 100).toLong() + i) * 100_000L + floor(lon * 100).toLong() + j
        for (i in pts.indices) {
            val a = pts[maxOf(0, i - 1)]; val b = pts[i]; val c = floor(Geo.dist(a, b) / 500).toInt() + 1
            for (k in 1..c) { val lat = a.lat + (b.lat - a.lat) * k / c; val lon = a.lon + (b.lon - a.lon) * k / c; for (x in -1..1) for (y in -1..1) cells += cell(lat, lon, x, y) }
        }
        // (a long straight road has no points of its own in between)
        fun by(l: Line): Boolean { for (i in 0 until l.pts.size step 2) { if (cell(l.pts[i], l.pts[i + 1]) in cells) return true
            if (i > 0) { val x = l.pts[i] - l.pts[i - 2]; val y = l.pts[i + 1] - l.pts[i - 1]; val c = floor(maxOf(abs(x), abs(y)) / 0.008).toInt(); for (k in 1..c) if (cell(l.pts[i] - x * k / (c + 1), l.pts[i + 1] - y * k / (c + 1)) in cells) return true } }
            return false }
        val near = s.lines.filter { by(it) }
        // HERE rounds its lines to the square's own grid: under 1 m in the small squares, 6 m in the middle ones and 25 m in the large ones, with the bends cut besides
        val groups = listOf(near.filter { !it.coarse } to 40.0, near.filter { it.coarse } to 75.0).filter { it.first.isNotEmpty() }
            .map { (l, r) -> l to HorizonTraffic.Roads("", Array(l.size) { l[it].pts }, "", false, r) }
        val got = arrayOfNulls<Line>(m); val sure = BooleanArray(m)
        for (i in 0 until m) {
            for ((l, r) in groups) { val p = r.at(pts[i], pts[i + 1], 20.0); if (p >= 0) { got[i] = l[p]; sure[i] = true; break } }
            if (got[i] == null) for ((l, r) in groups) { val p = r.at(pts[i], pts[i + 1]); if (p >= 0) { got[i] = l[p]; break } }
        }
        // (a side road running beside a main one for a moment isn't the main one: a loose match has to go on for a while)
        var a = 0
        while (a < m) {
            if (got[a] == null) { a++; continue }
            var b = a; var tight = 0.0
            while (b < m && got[b] != null) { if (sure[b]) tight += cum[b + 1] - cum[b]; b++ }
            val len = cum[b] - cum[a]
            if (len < 400.0 && tight < len / 2) for (i in a until b) if (!sure[i]) got[i] = null
            a = b
        }
        // (each direction has its own line when the other way's is found beside the route too, on a fair part of what was found)
        var found = 0.0; var other = 0.0
        for (i in 0 until m) { val d = cum[i + 1] - cum[i]; if (got[i] != null) found += d; if (groups.any { (_, r) -> r.at(pts[i + 1], pts[i]) >= 0 }) other += d }
        val all = cum[m] - cum[0]
        fun part(d: Double) = if (all > 0) Math.round(d / all * 100) else 0L
        val sides = ", the other way ${part(other)}%, ${s.paired} of ${s.lines.size} lines in pairs, ${near.size} near the route"
        if (other < found * 0.1 && s.paired < 20 && s.paired * 10 < s.lines.size) { if (note) onRoute = ", on the route: not used, the two directions can't be told apart (${part(found)}% found$sides)"; return Look(out, null) }
        val delays = ArrayList<DelaySeg>(); val cover = ArrayList<DelaySeg>(); var covered = 0.0; var close = 0.0; var fast = 0.0
        for (i in 0 until m) {
            val l = got[i] ?: continue; val from = cum[i]; val to = cum[i + 1]; val d = to - from
            out[i] = if (l.level < 0.4) 2 else if (l.level < 0.75) 1 else 0
            if (d <= 0) continue
            covered += d; if (sure[i]) close += d; if (l.kmh >= 0) fast += d
            join(cover, from, to, 0.0)
            if (l.closed) continue
            val usual = (base(to) - base(from)).coerceAtLeast(0.0); if (usual <= 0) continue
            // (HERE's own speed; without one, a share of the usual speed by how it moves)
            val now = if (l.kmh >= 0) d / (l.kmh / 3.6).coerceAtLeast(0.8) else usual / l.level.coerceAtLeast(0.1)
            // (a little under the usual speed isn't traffic)
            if (now > usual * 1.12) join(delays, from, to, now - usual, if (l.level < 0.75) now - usual else 0.0)
        }
        if (note) onRoute = ", on the route: ${part(covered)}% has traffic (${part(close)}% within 20 m), ${part(fast)}% a speed$sides"
        return Look(out, if (covered <= 0) null else RouteLive(delays.toTypedArray(), cover.toTypedArray(), if (all > 0) covered / all else 0.0, if (all > 0) (base(cum[m]) - base(cum[0])).coerceAtLeast(0.0) / all else 0.0))
    }
    /** Puts the live traffic on [r], a route planned on the device. */
    fun put(r: Route, note: Boolean = false): Look {
        val k = r.clock; val even = (if (r.baseTime > 0) r.baseTime else r.freeFlow) / maxOf(1.0, r.len)
        return look(r.pts, r.cum, r.sev.size, note) { p -> if (k != null) k.at(p) / k.scale else p * even }
    }
    /** Adds a stretch to [l], as part of the one before when it goes on from it. */
    private fun join(l: ArrayList<DelaySeg>, from: Double, to: Double, secs: Double, jam: Double = secs) {
        val p = l.lastOrNull()
        if (p != null && from - p.end < 0.5 && (secs == 0.0 || to - p.off < 300.0)) l[l.size - 1] = DelaySeg(p.off, to, p.secs + secs, p.jam + jam) else l += DelaySeg(from, to, secs, jam)
    }
    /** For the tests: these squares as if they had just been asked for. */
    internal fun hold(l: Map<Long, List<Line>>, events: Map<Long, List<Event>> = emptyMap()) { shot = Shot((l.keys + events.keys).map { it to Square(l[it].orEmpty(), 0L, events[it].orEmpty()) }) }
    @Volatile private var onRoute = ""
    /** What went wrong matching the traffic to a route, for the problem report. */
    fun failed(e: Throwable) { onRoute = ", on the route: ${e.javaClass.simpleName}" }

    /** How many of [lines] come with a speed, the slow ones apart: "812 of 900 roads (slow 40 of 41)". */
    fun speeds(lines: List<Line>): String { val slow = lines.filter { it.level < 0.75 && !it.closed }
        return "${lines.count { it.kmh >= 0 }} of ${lines.size} roads (slow ${slow.count { it.kmh >= 0 }} of ${slow.size})" }

    /** How many roads HERE calls what, and how many of the clear ones it has as rather full all the same: to see whether slow ones are missed. */
    fun kinds(lines: List<Line>): String {
        fun n(from: Double, to: Double) = lines.count { !it.closed && it.level >= from && it.level < to }
        val clear = lines.filter { it.level >= FILLING && !it.closed }
        return "clear ${clear.size} (over a quarter full ${clear.count { it.full > 0.25 }}, over 40% ${clear.count { it.full > 0.4 }}, not given ${clear.count { it.full < 0 }}), a little slow ${n(0.5, FILLING)}, " +
            "slow ${n(0.3, 0.5)}, queuing ${n(0.1, 0.3)}, stopped ${n(0.0, 0.1)}, closed ${lines.count { it.closed }}"
    }

    /** The line under Settings' Live traffic switch. */
    fun status(prefs: Prefs): String {
        stamp.intValue
        return when {
            !Plus.active -> L.t("Part of Horizon Plus")
            !HereDevice.allowed -> L.t("Not available on this device. Live traffic is only for phones and Android Auto")
            !prefs.b(PreferenceKeys.TRAFFIC, true) -> ""
            fresh -> L.t("From HERE. Updated a few minutes ago")
            problem.isNotEmpty() -> L.t("Not updating at the moment")
            else -> L.t("Getting the traffic…")
        }
    }
    /** For the problem report: only counts, nothing of what HERE sent, and no places. */
    fun report() = "HERE traffic: ${if (HereDevice.allowed) "allowed" else "not on this device"} (${HereDevice.why}) · $asked squares asked for since the app started ($looked of them where the map was dragged to), ${held.size} held" +
        shot.squares.let { q -> if (q.isEmpty()) "" else " · with a speed: near " + speeds(q.filter { zoomOf(it.first) == NEAR }.flatMap { it.second.lines }) + ", further " + speeds(q.filter { zoomOf(it.first) != NEAR }.flatMap { it.second.lines }) + onRoute + ", as HERE calls them: " + kinds(shot.lines) + ", happening: " + q.flatMap { it.second.events }.distinctBy { it.id }.groupingBy { it.cat }.eachCount().entries.joinToString { "${it.key} ${it.value}" }.ifEmpty { "nothing" } } + if (problem.isNotEmpty()) " · $problem" else ""
}
