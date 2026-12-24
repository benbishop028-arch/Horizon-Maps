package com.headunit.launcher

import android.os.SystemClock
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max

/**
 * How many chargers are free, from the charging networks' own open data (server/traffic/chargers.js puts Britain's in one
 * small file, fetched whole). Whole countries come from [LiveSquares]. They are matched up here. With nothing recent, nothing is said.
 */
internal object LiveChargers {
    const val CREDIT = "Great Britain: MFG EV Power and Clenergy EV open data, published under the Public Charge Point Regulations 2023.\n" +
        "Netherlands: NDW (DOT-NL), CC0.\nFrance: transport.data.gouv.fr, Licence Ouverte 2.0.\nFinland: Fintraffic / digitraffic.fi, licence CC BY 4.0. The data has been put in a shorter form."
    private const val OLD = 10 * 60_000L
    private const val KEEP = 100_000L

    /** Part of Plus in the Google Play edition. */
    val offered: Boolean get() = base.isNotBlank() && (BuildConfig.STORE != "play" || Plus.active)
    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    /** One network: its sites as latitude, longitude, free, total, one after another. [age] is how old its answer was when it came. */
    class Network(val name: String, val known: List<String>, val age: Long, val lat: DoubleArray, val lon: DoubleArray, val free: IntArray, val total: IntArray,
                  val kw: IntArray, val plugs: Array<String>, val title: Array<String>, val address: Array<String>)

    @Volatile private var last: List<Network> = emptyList()
    @Volatile private var cameAt = 0L
    private var askedAt = 0L

    /** Great Britain, whose networks each have their own feed. */
    private fun british(p: LL) = p.lat in 49.8..61.0 && p.lon in -8.7..1.9

    /** Free and total for each of [spots] (where it is, and its name on the map) that a network says something recent about. Not for the main thread. */
    fun at(spots: List<Pair<LL, String>>): Map<Int, Pair<Int, Int>> {
        if (!offered || spots.isEmpty()) return emptyMap()
        fetch(spots.map { it.first }, 1.0)
        return match(spots, recent())
    }

    /** Fetches what there is within [km] of [points], if it is time to. Not for the main thread. */
    fun fetch(points: List<LL>, km: Double) {
        if (points.any { british(it) }) fetchBritish()
        LiveSquares.fetch(points, km)
    }
    @Synchronized private fun fetchBritish() {
        val now = SystemClock.elapsedRealtime()
        if (askedAt != 0L && now - askedAt <= KEEP) return
        askedAt = now
        try { val (text, wall) = get(); val l = parse(text, if (wall > 0) wall else System.currentTimeMillis()); cameAt = SystemClock.elapsedRealtime(); last = l } catch (e: Exception) { }
    }
    fun wanted(p: LL?) = offered && p != null && (british(p) || LiveSquares.covers(p))
    private fun recent() = SystemClock.elapsedRealtime().let { now -> last.filter { it.age + now - cameAt < OLD } } + LiveSquares.recent()

    /** The networks' sites that aren't on [have] (the map knows only some of them) and that [inside] wants, from what was last fetched. */
    fun missing(have: List<Pair<LL, String>>, inside: (LL) -> Boolean): List<Nearby> = if (offered) missing(have, recent(), inside) else emptyList()

    internal fun missing(have: List<Pair<LL, String>>, networks: List<Network>, inside: (LL) -> Boolean): List<Nearby> {
        val names = have.map { it.second.lowercase() }; val out = ArrayList<Nearby>()
        for (n in networks) {
            val on = assign(n, networks, have, names)
            for (s in n.lat.indices) {
                if (on[s] >= 0) continue
                val p = LL(n.lat[s], n.lon[s]); if (!inside(p)) continue
                out += Nearby(Place(n.title[s].ifBlank { n.name }, n.address[s], p), 0.0,
                    listOf(if (n.kw[s] > 0) "${n.kw[s]} kW" else "", n.plugs[s], n.name).filter { it.isNotBlank() }.joinToString(" · "))
            }
        }
        return out
    }

    private fun get(): Pair<String, Long> {
        Net.check()
        val c = URL("$base/chargers/live.json").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000; c.readTimeout = 8000; c.useCaches = false
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() } to c.date
        } finally { c.disconnect() }
    }

    internal fun parse(text: String, wall: Long): List<Network> {
        val j = JSONObject(text); if (j.optInt("format") != 1) throw IOException("a newer file")
        val l = j.getJSONArray("networks")
        return (0 until l.length()).map { i ->
            val o = l.getJSONObject(i); val s = o.getJSONArray("sites"); val k = o.getJSONArray("known"); val n = s.length()
            val r = List(n) { s.getJSONArray(it) }
            Network(o.getString("name"), List(k.length()) { k.getString(it) }, max(0L, wall - o.getLong("at") * 1000L), DoubleArray(n) { r[it].getInt(0) / 1e5 }, DoubleArray(n) { r[it].getInt(1) / 1e5 },
                IntArray(n) { r[it].getInt(2) }, IntArray(n) { r[it].getInt(3) }, IntArray(n) { r[it].optInt(4) }, Array(n) { r[it].optString(5) }, Array(n) { r[it].optString(6) }, Array(n) { r[it].optString(7) })
        }
    }

    /** Other networks: a charger with one of these in its name isn't given someone else's figures, however close it is. */
    private val others = Regex("gridserve|electric highway|instavolt|osprey|tesla|supercharger|bp ?pulse|bp ?chargemaster|polar|shell|ubitricity|ionity|pod ?point|" +
        "fastned|genie ?point|\\bmer\\b|char\\.?gy|connected kerb|blink|jolt|be\\.?ev|swarco|chargeplace|evyve|raw charging|believ|\\bzest\\b|\\besb\\b|allego|applegreen|sainsbury|" +
        "smart charge|\\brolec\\b|vend electric|evpoint|roam|sourc?e ?london|\\bsse\\b|weev|drax|\\beon\\b|e\\.on|\\bezo\\b|virta|moto charging")

    /**
     * The charger in [spots] each of a network's sites belongs to, or -1: one named after the network within 150 m, or the nearest with no
     * other network's name within 60 m.
     */
    private fun assign(n: Network, networks: List<Network>, spots: List<Pair<LL, String>>, names: List<String>): IntArray {
        val named = BooleanArray(names.size) { i -> n.known.any { it in names[i] } }
        val open = BooleanArray(names.size) { i -> named[i] || (!others.containsMatchIn(names[i]) && networks.none { o -> o !== n && o.known.any { k -> k in names[i] } }) }
        return IntArray(n.lat.size) { s ->
            var best = -1; var score = Double.MAX_VALUE
            for (i in spots.indices) {
                val p = spots[i].first
                if (!open[i] || abs(p.lat - n.lat[s]) > 0.002 || abs(p.lon - n.lon[s]) > 0.004) continue
                val d = away(p, n.lat[s], n.lon[s])
                if (d > if (named[i]) 150.0 else 60.0) continue
                val v = if (named[i]) d else d + 1000.0
                if (v < score) { score = v; best = i }
            }
            best
        }
    }
    private fun away(p: LL, lat: Double, lon: Double) = hypot((p.lat - lat) * 111320.0, (p.lon - lon) * 111320.0 * cos(Math.toRadians(p.lat)))

    /** Free and total for each of [spots]. With two networks at the same charger, the one it is named after or the nearest is used, never a mix. */
    internal fun match(spots: List<Pair<LL, String>>, networks: List<Network>): Map<Int, Pair<Int, Int>> {
        class Got(var free: Int, var total: Int, var score: Double)
        val out = HashMap<Int, Got>(); val names = spots.map { it.second.lowercase() }
        for (n in networks) {
            val mine = HashMap<Int, Got>(); val on = assign(n, networks, spots, names)
            for (s in on.indices) {
                val i = on[s]; if (i < 0) continue
                val v = away(spots[i].first, n.lat[s], n.lon[s]) + if (n.known.any { it in names[i] }) 0.0 else 1000.0
                val g = mine.getOrPut(i) { Got(0, 0, v) }
                g.free += n.free[s]; g.total += n.total[s]; if (v < g.score) g.score = v
            }
            for ((i, g) in mine) if (g.score < (out[i]?.score ?: Double.MAX_VALUE)) out[i] = g
        }
        return out.mapValues { it.value.free to it.value.total }
    }

    fun text(v: Pair<Int, Int>?) = if (v == null) "No live info" else "${v.first} of ${v.second} free"
    /** [text]'s answer in the app's language. */
    fun shown(s: String): String {
        val m = Regex("(\\d+) of (\\d+) free").matchEntire(s) ?: return L.t(s)
        return L.t("{0} of {1} free", m.groupValues[1], m.groupValues[2])
    }
}
