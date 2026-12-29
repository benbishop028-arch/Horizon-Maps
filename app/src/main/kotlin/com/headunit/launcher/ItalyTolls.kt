package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.hypot

/**
 * About what the motorway tolls of a route in Italy cost for a car: every kilometre on a toll road times that road's own rate, plus
 * the barriers that take a fixed amount. The rates come from a small file ([ItalyTollRates]). No Android in here, so it's unit tested.
 */
internal object ItalyTolls {
    /** Points this close together (metres) between two toll stretches are one trip: the ticket is taken once. */
    private const val SAME_TRIP_M = 3000.0
    /** How near the route passes a barrier it goes through, and how far that can be from a toll stretch. */
    private const val BARRIER_M = 80.0
    private const val BARRIER_FROM_TOLL_M = 2000.0
    /** Near a barrier again within this far along the route is still the same time through it (a slip road looping round it). */
    private const val SAME_PASS_M = 5000.0
    /** Toll road with no known rate that's too short to matter. */
    private const val UNKNOWN_M = 500.0

    /** What a kilometre costs inside a box (the whole road when it has none); null: not known. */
    class Zone(val perKm: Double?, val south: Double = -90.0, val west: Double = -180.0, val north: Double = 90.0, val east: Double = 180.0) {
        fun has(p: LL) = p.lat in south..north && p.lon in west..east
    }

    /** [back]: through it and back again, where that's less than paying twice (the tunnels' return ticket). */
    class Barrier(val at: LL, val eur: Double, val back: Double = 2 * eur)

    /** [updated]: the day the rates were last changed (2026-12-29), so the newer of two files can be told. */
    class Rates(val updated: String, val endKm: Double, val roads: Map<String, List<Zone>>, val flat: Map<String, Double>, val barriers: List<Barrier>)

    /** The points from [from] to [to] along the route: a toll stretch, a country, or a road number. */
    class Span(val from: Int, val to: Int, val name: String = "")

    /** [eur] is what's known of it; [part]: some of the way has a toll that isn't. */
    class Cost(val eur: Double, val part: Boolean)

    /** In the box round Italy, which holds some of its neighbours too: [isItaly] tells for sure, once there's a route. */
    fun inItaly(p: LL) = p.lat in 35.4..47.2 && p.lon in 6.6..18.6

    /** A country as TomTom writes it (ITA; two letters in case it ever does). */
    fun isItaly(country: String) = country == "ITA" || country == "IT"

    private val number = Regex("(?:^|[^A-Z0-9])(A\\d+(?:/A\\d+)?|SPV)(?!\\d)")

    /** The motorway in a road sign ("A1", "A1 dir", "A26/A7" as "A7/A26"), or null for any other road (E35, SS1). */
    fun roadOf(sign: String): String? {
        val found = number.find(sign.uppercase().replace(" ", ""))?.groupValues?.get(1) ?: return null
        return found.split('/').sortedBy { it.drop(1).toIntOrNull() ?: 0 }.joinToString("/")
    }

    /** Reads the rates file; null when it isn't one this version understands. */
    fun read(text: String): Rates? = try {
        val o = org.json.JSONObject(text)
        val perKm = o.getJSONObject("rates")
        val roads = o.getJSONObject("roads")
        val flat = o.getJSONObject("flat")
        val booths = o.getJSONArray("booths")
        if (o.getInt("format") != 1) null
        else Rates(
            o.getString("updated"), o.getDouble("end_km"),
            roads.keys().asSequence().associateWith { road ->
                val zones = roads.getJSONArray(road)
                (0 until zones.length()).map { n ->
                    val z = zones.getJSONArray(n)
                    val rate = z.getString(0).let { if (it == "?") null else perKm.getDouble(it) }
                    if (z.length() == 1) Zone(rate) else Zone(rate, z.getDouble(1), z.getDouble(2), z.getDouble(3), z.getDouble(4))
                }
            },
            flat.keys().asSequence().associateWith { flat.getDouble(it) },
            (0 until booths.length()).map { n -> booths.getJSONArray(n).let { Barrier(LL(it.getDouble(1), it.getDouble(2)), it.getDouble(3), it.optDouble(4, 2 * it.getDouble(3))) } },
        )
    } catch (e: Exception) { null }

    /**
     * What the [tolls] stretches of the route [pts] cost ([cum]: metres along it). [countries] are its stretches by country, as TomTom
     * writes them (ITA; other countries have an A1 too), [signs] its road numbers. Null when there's no toll at all.
     */
    fun cost(rates: Rates, pts: List<LL>, cum: DoubleArray, tolls: List<Span>, countries: List<Span>, signs: List<Span>): Cost? {
        if (pts.size < 2) return null
        val stretches = tolls.map { Span(it.from.coerceIn(0, pts.lastIndex), it.to.coerceIn(0, pts.lastIndex)) }.filter { it.to > it.from }.sortedBy { it.from }
        if (stretches.isEmpty()) return null
        val italy = countries.filter { isItaly(it.name) }
        val motorways = signs.mapNotNull { s -> roadOf(s.name)?.let { Span(s.from.coerceIn(0, pts.lastIndex), s.to, it) } }.sortedBy { it.from }

        var eur = 0.0
        var unknownM = 0.0
        val used = HashSet<String>()   // the roads of this trip, for those that take a fixed amount each time
        var tripStart = 0.0     // the rate where the trip began and where it is now, for the kilometres to and from the booths
        var tripNow = 0.0
        fun endTrip() {
            eur += (tripStart + tripNow) * rates.endKm + used.sumOf { rates.flat[it] ?: 0.0 }
            tripStart = 0.0; tripNow = 0.0; used.clear()
        }
        var done = 0            // up to which point it's counted (stretches can overlap)
        var sign = -1
        var road: String? = null
        for ((k, s) in stretches.withIndex()) {
            val newTrip = k == 0 || cum[s.from] - cum[done] > SAME_TRIP_M
            if (newTrip) {
                endTrip()
                while (sign < motorways.lastIndex && motorways[sign + 1].from <= s.from) sign++
                // (the slip road it starts with has no number: it's the motorway's it leads to)
                road = (motorways.getOrNull(sign)?.takeIf { it.to > s.from }
                    ?: motorways.getOrNull(sign + 1)?.takeIf { it.from < s.to || cum[it.from] - cum[s.from] < SAME_TRIP_M })?.name
            }
            // a point is on the road of its sign, or of the last one before it (a slip road, a gap in the data)
            for (i in maxOf(s.from, done) until s.to) {
                while (sign < motorways.lastIndex && motorways[sign + 1].from <= i) road = motorways[++sign].name
                val m = cum[i + 1] - cum[i]
                val rate = if (italy.any { i >= it.from && i < it.to }) rates.roads[road]?.firstOrNull { it.has(pts[i]) }?.perKm else null
                if (rate == null) { unknownM += m; continue }
                road?.let { used += it }
                eur += rate * m / 1000.0
                if (tripStart == 0.0) tripStart = rate
                tripNow = rate
            }
            done = maxOf(done, s.to)
        }
        endTrip()
        for (b in rates.barriers) {
            val times = passes(b.at, pts, cum, stretches)
            eur += (times / 2) * b.back + (times % 2) * b.eur
        }
        return Cost(Math.round(eur * 10.0) / 10.0, unknownM > UNKNOWN_M)
    }

    /** How many times the route goes through the barrier at [p], on a toll stretch or just before or after one (there and back is two). */
    private fun passes(p: LL, pts: List<LL>, cum: DoubleArray, tolls: List<Span>): Int {
        val mLat = 111195.0
        val mLon = mLat * cos(Math.toRadians(p.lat))
        val dLat = BARRIER_M / mLat
        val dLon = BARRIER_M / mLon
        var times = 0
        var lastAt = Double.NEGATIVE_INFINITY   // how far along the route it was last near it
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]; val b = pts[i + 1]
            if ((a.lat < p.lat - dLat && b.lat < p.lat - dLat) || (a.lat > p.lat + dLat && b.lat > p.lat + dLat) ||
                (a.lon < p.lon - dLon && b.lon < p.lon - dLon) || (a.lon > p.lon + dLon && b.lon > p.lon + dLon)) continue
            val ax = (a.lon - p.lon) * mLon; val ay = (a.lat - p.lat) * mLat
            val dx = (b.lon - a.lon) * mLon; val dy = (b.lat - a.lat) * mLat
            val len2 = dx * dx + dy * dy
            val t = if (len2 > 0.0) (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0) else 0.0
            if (hypot(ax + t * dx, ay + t * dy) > BARRIER_M) continue
            if (tolls.none { cum[i + 1] > cum[it.from] - BARRIER_FROM_TOLL_M && cum[i] < cum[it.to] + BARRIER_FROM_TOLL_M }) continue
            if (cum[i] - lastAt > SAME_PASS_M) times++
            lastAt = cum[i + 1]
        }
        return times
    }
}
