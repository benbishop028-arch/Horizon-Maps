package com.headunit.launcher

import android.os.SystemClock
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Live chargers for whole countries, from their national open data (server/traffic/europe.js). A country's file is cut into squares of a
 * quarter of a degree (about 28 km): the start of it says where each square is, and only the squares needed are fetched, a few KB each.
 * New countries appear in the list on the storage, with no app update.
 */
internal object LiveSquares {
    private const val HEADER = 16384
    private const val KEEP = 100_000L
    /** An answer older than this isn't shown. (A country is read every five minutes.) */
    private const val OLD = 15 * 60_000L
    private const val MOST = 60

    internal class Land(val id: String, val w: Double, val s: Double, val e: Double, val n: Double) { fun has(p: LL) = p.lat in s..n && p.lon in w..e }
    private class Got(val nets: List<LiveChargers.Network>, val at: Long)
    /** The start of a file: when it was made, and where each square is in it. */
    internal class Head(val made: Long, val squares: IntArray, val from: IntArray, val size: IntArray)

    @Volatile internal var lands: List<Land>? = null
    private var landsAt = 0L
    private val asked = HashMap<String, Long>()
    private val got = java.util.concurrent.ConcurrentHashMap<String, Got>()

    /** Whether [p] may be in one of the countries (until the list has been read, that isn't known). */
    fun covers(p: LL) = lands?.any { it.has(p) } != false

    fun square(lat: Double, lon: Double) = floor((lat + 90) * 4).toInt() * 1440 + floor((lon + 180) * 4).toInt()

    /** The squares within [km] of [points], those of the first points first, and never more than [MOST]. */
    internal fun squares(points: List<LL>, km: Double): List<Int> {
        val out = LinkedHashSet<Int>()
        for (p in points) {
            val a = km / 111.0; val b = a / kotlin.math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2)
            for (i in floor((p.lat - a) * 4).toInt()..floor((p.lat + a) * 4).toInt()) for (j in floor((p.lon - b) * 4).toInt()..floor((p.lon + b) * 4).toInt())
                if (i in -360..359 && j in -720..719) out += (i + 360) * 1440 + j + 720
            if (out.size >= MOST) break
        }
        return out.take(MOST)
    }

    internal fun head(b: ByteArray): Head {
        val d = java.nio.ByteBuffer.wrap(b)
        if (b.size < HEADER || d.getInt() != 0x485A4331) throw IOException("odd file")
        val made = d.getInt().toLong() and 0xffffffffL; val n = d.getShort().toInt() and 0xffff
        if (10 + n * 8 > HEADER) throw IOException("odd file")
        val q = IntArray(n); val f = IntArray(n); val s = IntArray(n); var at = HEADER
        for (i in 0 until n) { q[i] = d.getInt(); s[i] = d.getInt(); if (s[i] !in 1..4_000_000) throw IOException("odd file"); f[i] = at; at += s[i] }
        return Head(made, q, f, s)
    }

    /** One square's networks. [wall] is the time by the storage's clock. */
    internal fun read(text: String, square: Int, wall: Long): List<LiveChargers.Network> {
        val j = JSONObject(text); if (j.optInt("format") != 1 || j.getInt("square") != square) throw IOException("another file")
        val nets = j.getJSONArray("networks"); val s = j.getJSONArray("sites"); val by = Array(nets.length()) { ArrayList<org.json.JSONArray>() }
        for (i in 0 until s.length()) s.getJSONArray(i).let { by[it.getInt(0)] += it }
        val age = maxOf(0L, wall - j.getLong("at") * 1000L)
        return by.indices.map { i ->
            val o = nets.getJSONArray(i); val k = o.getJSONArray(1); val r = by[i]; val n = r.size
            LiveChargers.Network(o.getString(0), List(k.length()) { k.getString(it) }, age, DoubleArray(n) { r[it].getInt(1) / 1e5 }, DoubleArray(n) { r[it].getInt(2) / 1e5 },
                IntArray(n) { r[it].getInt(3) }, IntArray(n) { r[it].getInt(4) }, IntArray(n) { r[it].optInt(5) }, Array(n) { r[it].optString(6) }, Array(n) { r[it].optString(7) }, Array(n) { r[it].optString(8) })
        }
    }

    /** A network that is in several squares, as one. */
    internal fun join(l: List<LiveChargers.Network>): List<LiveChargers.Network> = l.groupBy { it.name }.map { (_, g) ->
        if (g.size == 1) g[0] else LiveChargers.Network(g[0].name, g[0].known, g.maxOf { it.age }, g.map { it.lat }.reduce { a, b -> a + b }, g.map { it.lon }.reduce { a, b -> a + b },
            g.map { it.free }.reduce { a, b -> a + b }, g.map { it.total }.reduce { a, b -> a + b }, g.map { it.kw }.reduce { a, b -> a + b },
            g.flatMap { it.plugs.asList() }.toTypedArray(), g.flatMap { it.title.asList() }.toTypedArray(), g.flatMap { it.address.asList() }.toTypedArray())
    }

    /** What the squares fetched lately say. */
    fun recent(): List<LiveChargers.Network> {
        val now = SystemClock.elapsedRealtime()
        return join(got.values.flatMap { g -> g.nets.filter { it.age + now - g.at < OLD } })
    }

    /** Fetches the squares within [km] of [points] that aren't here already. Not for the main thread. Never throws. */
    @Synchronized fun fetch(points: List<LL>, km: Double) {
        val now = SystemClock.elapsedRealtime()
        if (points.isEmpty()) return
        if (lands == null && (landsAt == 0L || now - landsAt > KEEP) || now - landsAt > 6 * 3600_000L) {
            landsAt = now
            try { lands = lands(String(get("countries.json", null).first, Charsets.UTF_8)) } catch (e: Exception) { }
        }
        got.values.removeIf { now - it.at > OLD }
        val want = squares(points, km)
        for (c in lands.orEmpty()) {
            if (points.none { c.has(it) }) continue
            val mine = want.filter { now - (asked[c.id + it] ?: -KEEP - 1) > KEEP }
            if (mine.isEmpty()) continue
            for (q in mine) asked[c.id + q] = now
            if (asked.size > 2000) asked.values.removeIf { now - it > KEEP }
            // (a new file may take its place between the start and the squares: they say which they are, so that is noticed, and tried again once)
            for (go in 0..1) try { squares(c, mine.toSet()); break } catch (e: Exception) { if (go == 1 || e is java.net.SocketTimeoutException) break }
        }
    }

    internal fun lands(text: String): List<Land> {
        val j = JSONObject(text); if (j.optInt("format") != 1) throw IOException("a newer list")
        val l = j.getJSONArray("countries")
        return (0 until l.length()).map { i -> l.getJSONObject(i).let { o ->
            val id = o.getString("id"); if (!Regex("[a-z]{2,8}").matches(id)) throw IOException("odd name")
            o.getJSONArray("box").let { b -> Land(id, b.getDouble(0), b.getDouble(1), b.getDouble(2), b.getDouble(3)) }
        } }
    }

    private fun squares(c: Land, want: Set<Int>) {
        val h = head(get("${c.id}.bin", 0 to HEADER).first)
        val l = h.squares.indices.filter { h.squares[it] in want }
        var i = 0
        while (i < l.size) {
            // (squares next to each other in the file come in one go)
            var j = i; while (j + 1 < l.size && l[j + 1] == l[j] + 1) j++
            val from = h.from[l[i]]; val (b, wall) = get("${c.id}.bin", from to h.from[l[j]] + h.size[l[j]] - from)
            for (k in i..j) {
                val q = h.squares[l[k]]
                val text = GZIPInputStream(b.inputStream(h.from[l[k]] - from, h.size[l[k]])).use { String(it.readBytes(), Charsets.UTF_8) }
                got[c.id + q] = Got(read(text, q, if (wall > 0) wall else System.currentTimeMillis()), SystemClock.elapsedRealtime())
            }
            i = j + 1
        }
    }

    /** A file, or [part] of it (from, how many), and the time by the storage's clock. */
    private fun get(name: String, part: Pair<Int, Int>?): Pair<ByteArray, Long> {
        Net.check()
        val c = URL("${LiveChargers.base}/chargers/$name").openConnection() as HttpURLConnection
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
