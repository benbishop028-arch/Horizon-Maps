package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * United States fuel prices: GasBuddy's station prices through the Apify scraper s-r/gasbuddy-fuel-prices, run with the
 * user's own Apify token (Settings › Fuel & charging). The scraper charges about $2 per 1,000 priced stations from the
 * user's Apify credit (stations without a price aren't charged; a free Apify account gets $5 a month, but only 10 stations a
 * run), so:
 *  - each spot's answer is kept for 30 minutes (spots about 3 km apart count as the same) when it was paid for: its priced
 *    stations, or nothing when the stations it was charged for have no price for this fuel (GasBuddy charges for a station
 *    with any recent price). A spot that got no rows at all isn't kept: it wasn't paid for, and a free account's 10-station
 *    cap can leave later spots empty that do have stations,
 *  - a route's points all go in one run (at most [MAX_SPOTS] of them), and only the spots not already kept are asked about,
 *  - runs go one at a time on their own thread: a second search waits for the first and uses its answer instead of paying
 *    again,
 *  - the search stops waiting after [DEADLINE_MS] whatever the connection does, so the station search (30 s at most) always
 *    has about 18 s left for its usual search when prices don't come; the run itself carries on in the background for up
 *    to [RUN_MS] (Apify's runs take from 3 s to over 15 s), and a late answer is kept, so it isn't paid for and lost: the
 *    next search there shows its prices straight away.
 * Prices come back in dollars a gallon and are turned into cents a litre, like the other countries. Network work: call it off
 * the main thread. Any failure gives an empty list, so the app falls back to its normal station search without prices.
 */
object UsFuel {
    const val LITRES_PER_GALLON = 3.785411784
    /** The most spots one search asks about (about 10 priced stations each, so at most about 8 cents a search). */
    const val MAX_SPOTS = 4
    // (a var only so a test can point it at a server that never answers)
    @Volatile internal var endpoint = "https://api.apify.com/v2/acts/s-r~gasbuddy-fuel-prices/run-sync-get-dataset-items"
    internal const val PER_SPOT = 10
    private const val KEEP_MS = 30 * 60_000L
    /** How long a search waits for prices before showing the stations without them. */
    internal const val DEADLINE_MS = 12_000L
    // a run in the background: the scraper's own limit (seconds), and the most the request may take with Apify's start-up
    private const val RUN_S = 25
    private const val RUN_MS = 30_000L
    // (a run still queued this long after its search asked is dropped: the search has long since shown its list)
    private const val QUEUED_MAX_MS = 20_000L

    private class Kept(val at: Long, val stations: List<EuFuel.Station>)
    private val kept = object : LinkedHashMap<String, Kept>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Kept>?) = size > 60
    }
    private val lock = Any()
    // the runs, one at a time, off the caller's thread (so the caller's wait can always end on time)
    private val worker by lazy { Executors.newSingleThreadExecutor { r -> Thread(r, "us-fuel").apply { isDaemon = true } } }
    // ends a request that runs past its deadline (the read timeout alone can't, as it restarts with every piece received)
    private val cutoff by lazy { Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "us-fuel-cutoff").apply { isDaemon = true } } }

    /** The scraper's name for the fuel: Unleaded is regular, Super is premium. Null when GasBuddy has no such grade. */
    internal fun grade(fuel: String): String? = when (fuel) {
        "E10" -> "regular"; "E5" -> "premium"; "B7" -> "diesel"; "E85" -> "e85"; else -> null
    }

    // (spots are rounded to about 3 km so a car moving through town keeps using the same answer)
    internal fun spotKey(p: LL, fuel: String) = String.format(java.util.Locale.US, "%s:%.2f,%.2f", fuel, Math.round(p.lat * 35.0) / 35.0, Math.round(p.lon * 35.0) / 35.0)
    internal fun coord(p: LL) = String.format(java.util.Locale.US, "%.5f,%.5f", p.lat, p.lon)

    /** Adds the kept stations for [spots] to [out]; gives back the spots (one per rounded spot) that still need asking. */
    private fun fromKept(spots: List<LL>, fuel: String, now: Long, out: MutableMap<String, EuFuel.Station>): List<LL> {
        val ask = ArrayList<LL>()
        synchronized(lock) {
            for (p in spots) {
                val k = kept[spotKey(p, fuel)]
                if (k != null && now - k.at < KEEP_MS) for (s in k.stations) out[coord(s.pos)] = s
                else if (ask.none { spotKey(it, fuel) == spotKey(p, fuel) }) ask += p
            }
        }
        return ask
    }

    /** Priced stations nearest each of [spots] (about 10 a spot, the first [MAX_SPOTS] spots), duplicates dropped. */
    fun near(token: String, spots: List<LL>, fuel: String): List<EuFuel.Station> {
        val g = grade(fuel) ?: return emptyList()
        if (token.isBlank() || spots.isEmpty()) return emptyList()
        val start = System.currentTimeMillis()
        val use = spots.take(MAX_SPOTS)
        val out = LinkedHashMap<String, EuFuel.Station>()
        if (fromKept(use, fuel, start, out).isEmpty()) return out.values.toList()
        try {
            worker.submit { run(token, use, fuel, g, start) }.get(DEADLINE_MS - (System.currentTimeMillis() - start), TimeUnit.MILLISECONDS)
        } catch (e: Exception) { /* too slow or failed: whatever is kept */ }
        fromKept(use, fuel, System.currentTimeMillis(), out)
        return out.values.toList()
    }

    /** On the worker: one run for the spots not kept yet (a run just before may have asked about them). */
    private fun run(token: String, spots: List<LL>, fuel: String, grade: String, asked: Long) {
        if (System.currentTimeMillis() - asked > QUEUED_MAX_MS) return
        val ask = fromKept(spots, fuel, System.currentTimeMillis(), HashMap())
        if (ask.isEmpty()) return
        val got = fetch(token, ask, grade, RUN_MS) ?: return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            for (p in ask) {
                val list = got.stations[coord(p)].orEmpty()
                if (list.isNotEmpty() || coord(p) in got.charged) kept[spotKey(p, fuel)] = Kept(now, list)
            }
        }
    }

    /**
     * A run's answer: the stations with a price for the fuel asked about, by the spot ("lat,lng") that found them, and the spots
     * that were charged for at least one row (a station with a recent price for any fuel), with or without that fuel's price.
     */
    internal class Answer(val stations: Map<String, List<EuFuel.Station>>, val charged: Set<String>)

    /** One scraper run for all of [spots]. Null when it failed. */
    private fun fetch(token: String, spots: List<LL>, grade: String, deadlineMs: Long): Answer? {
        val body = JSONObject()
            .put("coordinates", JSONArray(spots.map { coord(it) }))
            .put("fuel_type", grade)
            .put("max_stations_per_location", PER_SPOT)
            .put("max_price_age_hours", 48)
            .put("include_unpriced", false)
        val text = try { post("$endpoint?timeout=$RUN_S&format=json", token, body.toString(), deadlineMs) } catch (e: Exception) { return null }
        return parse(text, spots)
    }

    /** The scraper's answer read into stations. Null when it isn't a list of rows. */
    internal fun parse(text: String, spots: List<LL>): Answer? {
        if (spots.isEmpty()) return null
        val arr = try { JSONArray(text) } catch (e: Exception) { return null }
        val asked = spots.map { coord(it) }
        val out = HashMap<String, MutableList<EuFuel.Station>>()
        val charged = HashSet<String>()
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            // (has_price: the row was charged for; it may still have no price for the fuel asked about)
            if (!r.optBoolean("has_price", false)) continue
            val lat = r.optDouble("lat", Double.NaN); val lng = r.optDouble("lng", Double.NaN)
            if (lat.isNaN() || lng.isNaN() || lat !in -90.0..90.0 || lng !in -180.0..180.0) continue
            val pos = LL(lat, lng)
            // (the run echoes the spot it was asked for; if it's written differently, the nearest spot it was asked about gets it)
            val from = text(r, "search_location").replace(" ", "")
            val key = asked.firstOrNull { it == from } ?: coord(spots.minByOrNull { Geo.dist(it, pos) }!!)
            charged += key
            if (text(r, "country_code").ifBlank { "US" } != "US") continue
            // (Canadian rows are in cents a litre: only dollars a gallon are read here)
            val unit = text(r, "unit")
            if (unit.isNotBlank() && !unit.startsWith("USD", ignoreCase = true)) continue
            // the requested grade: the card price first (what most people pay), the cash price when there's no card one
            var dollars = r.optDouble("price_credit", Double.NaN)
            if (dollars.isNaN() || dollars <= 0.0) dollars = r.optDouble("price_cash", Double.NaN)
            if (dollars.isNaN() || dollars !in 0.5..15.0) continue
            val name = text(r, "name").ifBlank { text(r, "brand") }.ifBlank { "Station" }
            val sub = listOf(text(r, "street"), text(r, "city")).filter { it.isNotBlank() }.joinToString(", ")
            out.getOrPut(key) { ArrayList() } += EuFuel.Station(name, sub, pos, dollars * 100.0 / LITRES_PER_GALLON)
        }
        return Answer(out, charged)
    }

    // (a JSON null reads as the word "null" on Android, so it's treated as empty)
    private fun text(r: JSONObject, key: String): String = r.optString(key).trim().takeUnless { it == "null" }.orEmpty()

    private fun post(url: String, token: String, json: String, deadlineMs: Long): String {
        val c = URL(url).also { Net.check() }.openConnection() as HttpURLConnection
        c.connectTimeout = minOf(5_000L, deadlineMs).toInt(); c.readTimeout = deadlineMs.toInt()
        c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("Authorization", "Bearer $token")
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}")
        val stop = cutoff.schedule({ try { c.disconnect() } catch (e: Exception) { } }, deadlineMs, TimeUnit.MILLISECONDS)
        try {
            c.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { r ->
                val sb = StringBuilder(); val buf = CharArray(8192)
                while (true) { val n = r.read(buf); if (n < 0) break; sb.append(buf, 0, n); if (sb.length > 3_000_000) break }
                sb.toString()
            }
        } finally { stop.cancel(false); c.disconnect() }
    }
}
