package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * A house number from HERE, for Horizon Plus on phones and Android Auto (never on a head unit: see [HereDevice]), when the app's own
 * search files and OpenStreetMap haven't got it. There is no free list of every house in the UK. Asked through the key server, which has
 * the key and the limits (server/here.js), when search is pressed or you stop for a moment while typing, never for each letter.
 *
 * What HERE finds is never kept or sent to another device or service. What is kept instead ([keep]) is the address that was typed, with where the
 * app's own maps have that street or postcode, marked "Approximate"; setting off to it asks HERE again for the house ([again]).
 */
internal object HereSearch {
    /** In [Place.web] of a place from HERE. */
    const val MARK = "here:"
    // (HERE's own name: the same in every language)
    const val CREDIT = "© HERE"

    fun on(): Boolean = HereTraffic.offered && Plus.active && HereDevice.allowed

    /** This place came from HERE. */
    fun from(p: Place?): Boolean = p?.web == MARK

    // the app's own place for each address HERE found, while the app is open
    private val own = java.util.concurrent.ConcurrentHashMap<String, Place>()
    private fun key(p: Place) = p.name + "|" + p.sub
    internal fun pair(here: Place, mine: Place) { if (own.size > 100) own.clear(); own[key(here)] = mine }

    /** What may be saved or sent for [p]: itself, or for an address from HERE the app's own place for it (null when the maps don't have its street). */
    fun keep(p: Place): Place? = if (from(p)) own[key(p)] else p
    /** The same for a list of stops; null when one of them can't be kept. */
    fun keep(l: List<Place>): List<Place>? = l.map { keep(it) ?: return null }

    /**
     * The app's own place for the house typed as [q]: the postcode typed, or its street in [found] (the app's own results) near the house
     * [here] that HERE gave, so a street of the same name elsewhere isn't taken. Nothing in it is from HERE.
     */
    fun standIn(q: String, here: Place, found: List<Place>): Place? {
        val num = (SearchQuery.parse(q) ?: return null).house ?: return null
        val typed = SearchQuery.parse(q)!!.words
        val pc = OfflinePostcodes.houseAndPostcode(q)?.let { OfflinePostcodes.display(it.second) }
        val near = found.filter { !from(it) && it.web.isEmpty() && Geo.dist(it.pos, here.pos) < 2_500.0 }
        fun made(name: String, sub: String, at: LL) = Place(name, listOf(L.t("Approximate"), sub).filter { it.isNotBlank() }.joinToString(", "), at)
        if (pc != null) return near.firstOrNull { it.name.equals(pc, true) }?.let { made(num.uppercase() + " " + pc, "", it.pos) }
        val area = { p: Place -> p.sub.replace(L.t(" · offline"), "").split(", ").filter { it.isNotBlank() && it != L.t("Approximate") }.joinToString(", ") }
        // (worked out from its neighbours: nearer than the middle of the street)
        near.firstOrNull { val w = SearchQuery.words(it.name); w.firstOrNull() == num && L.t("Approximate") in it.sub && w.size > 1 }?.let { return made(it.name, area(it), it.pos) }
        val street = near.firstOrNull { val w = SearchQuery.words(it.name); w.isNotEmpty() && w.none { x -> x.any { c -> c.isDigit() } } && w.all { x -> x in typed } } ?: return null
        val first = SearchQuery.words(q).firstOrNull() == num
        return made(if (first) num.uppercase() + " " + street.name else street.name + " " + num.uppercase(), area(street), street.pos)
    }

    /** The address kept for [p] by [keep], to look up again: in its name, or in the line under it once it has been given a name of its own. Null for any other place. */
    fun kept(p: Place): String? {
        if (from(p) || L.t("Approximate") !in p.sub) return null
        val rest = p.sub.split(", ").filter { it.isNotBlank() && it != L.t("Approximate") }.joinToString(", ")
        return if (hasNumber(p.name)) listOf(p.name, rest).filter { it.isNotBlank() }.joinToString(", ") else rest.takeIf { hasNumber(it.substringBefore(',')) }
    }
    private fun hasNumber(s: String) = SearchQuery.parse(s)?.house != null

    /** The kept address [p] with an exact place of your own ([at], from the GPS): no longer approximate, so nothing is looked up for it again. */
    fun exact(p: Place, at: LL): Place = p.copy(sub = p.sub.split(", ").filter { it.isNotBlank() && it != L.t("Approximate") }.joinToString(", "), pos = at, pinPos = at)

    /** Where HERE says the kept address [p] is, within reach of where the app's maps have its street; null to go by the app's own place. Off the main thread. */
    fun again(p: Place, address: String, country: String): Place? {
        val now = android.os.SystemClock.elapsedRealtime()
        if (!on() || none[address]?.let { now - it < 6 * 3600_000L } == true) return null
        val house = SearchQuery.parse(address.substringBefore(','))?.house
        val h = find(address, p.pos, country, house).filter { Geo.dist(it.pos, p.pos) < 2_500.0 }.minByOrNull { Geo.dist(it.pos, p.pos) }
        // (HERE answered and hasn't got it: not asked again at every new route there)
        if (h == null) { if (last?.ask == question(address, p.pos, country, L.locale.language)) { if (none.size > 100) none.clear(); none[address] = now }; return null }
        pair(h, p); return h
    }

    /** Kept addresses HERE hasn't got, and when it said so (in memory only). */
    private val none = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** A house number was typed with a street or a UK postcode, and [found] hasn't got that house (one worked out from its neighbours doesn't count). */
    fun wanted(q: String, near: LL?, found: List<Place>): Boolean {
        val p = SearchQuery.parse(q) ?: return false
        val num = p.house ?: return false
        if (p.words.none { w -> w.count { it.isLetter() } >= 2 }) return false
        val pc = OfflinePostcodes.houseAndPostcode(q)?.let { OfflinePostcodes.display(it.second) }
        return found.none { x ->
            val w = SearchQuery.words(x.name)
            w.firstOrNull() == num && L.t("Approximate") !in x.sub && (if (pc != null) pc in x.sub.uppercase()
                else SearchQuery.missing(p, w + SearchQuery.words(x.sub)) == 0 && (near == null || SearchQuery.missing(p, w) > 0 || Geo.dist(near, x.pos) < 15_000.0))
        }
    }

    /** The question for the server. The position is only to the nearest 1 km or so. */
    fun question(q: String, near: LL?, country: String, lang: String): String {
        val o = JSONObject().put("q", q.trim().take(120))
        if (near != null) o.put("at", JSONArray().put(Math.round(near.lat * 100).toInt()).put(Math.round(near.lon * 100).toInt()))
        if (country.length == 2) try { java.util.Locale("", country).isO3Country.takeIf { it.length == 3 }?.let { o.put("cc", it.uppercase(java.util.Locale.ROOT)) } } catch (e: Exception) { }
        if (Regex("[a-z]{2}").matches(lang)) o.put("lang", lang)
        return o.toString()
    }

    /** The houses with the number typed in HERE's answer. One HERE worked out itself is marked as approximate. */
    fun read(text: String, q: String, house: String? = null): List<Place> {
        val num = house ?: SearchQuery.parse(q)?.house ?: return emptyList()
        val a = JSONObject(text).optJSONArray("items") ?: return emptyList()
        val out = ArrayList<Place>()
        for (i in 0 until a.length()) {
            val x = a.optJSONObject(i) ?: continue
            val ad = x.optJSONObject("address") ?: continue
            if (x.optString("resultType") != "houseNumber" || !ad.optString("houseNumber").replace(" ", "").equals(num, true)) continue
            // (the way in from the street, where a drive should end; else the house)
            val at = x.optJSONArray("access")?.optJSONObject(0) ?: x.optJSONObject("position") ?: continue
            val la = at.optDouble("lat"); val lo = at.optDouble("lng")
            if (la.isNaN() || lo.isNaN()) continue
            // (HERE writes the number before or after the street as the country does)
            val name = x.optString("title").substringBefore(',').trim().takeIf { num in SearchQuery.words(it) && it.length > num.length + 1 }
                ?: (ad.optString("houseNumber") + " " + ad.optString("street")).trim()
            val sub = listOf(if (x.optString("houseNumberType") == "interpolated") L.t("Approximate") else "", ad.optString("postalCode"),
                ad.optString("district").takeIf { it.isNotBlank() && it != ad.optString("city") }.orEmpty(), ad.optString("city")).filter { it.isNotBlank() }.joinToString(", ")
            x.optJSONObject("position")?.let { h -> val a1 = h.optDouble("lat"); val o1 = h.optDouble("lng"); if (!a1.isNaN() && !o1.isNaN()) ArrivalSide.note(LL(la, lo), LL(a1, o1)) }
            val p = Place(name, listOf(sub, CREDIT).filter { it.isNotBlank() }.joinToString(" · "), LL(la, lo), MARK, onStreet = true)
            if (out.none { it.name == p.name && Geo.dist(it.pos, p.pos) < 60 }) out += p
        }
        return out.take(3)
    }

    /** Where the addresses found since the app was opened are (in memory only), for the parts of the app that are only given a position. */
    private val given = java.util.concurrent.ConcurrentLinkedDeque<LL>()
    fun gave(p: LL): Boolean = given.any { Geo.dist(it, p) < 40.0 }
    internal fun remember(l: List<Place>) { for (p in l) given.addFirst(p.pos); while (given.size > 60) given.pollLast() }

    // the last answer, in memory only, so the same search pressed twice (or again on Android Auto) is asked once
    private class Last(val ask: String, val at: Long, val got: List<Place>)
    @Volatile private var last: Last? = null
    @Volatile private var waitUntil = 0L
    @Volatile private var asked = 0
    @Volatile private var pressed = 0
    @Volatile private var missing = 0
    fun pressed(house: Boolean) { pressed++; if (house) missing++ }
    @Volatile private var problem = ""

    /** Asks HERE. Empty when it has nothing, is off, used up or can't be reached: the search carries on without it. Off the main thread. */
    fun find(q: String, near: LL?, country: String, house: String? = null): List<Place> {
        val now = android.os.SystemClock.elapsedRealtime()
        val ask = question(q, near, country, L.locale.language)
        last?.let { if (it.ask == ask && now - it.at < 10 * 60_000L) return it.got }
        if (now < waitUntil) return emptyList()
        val pass = KeyServer.pass
        if (pass.isEmpty()) { problem = "no session"; return emptyList() }
        return try {
            val r = Http.request(BuildConfig.KEY_SERVER.trimEnd('/') + "/here/find", "POST", ask, "application/json", mapOf("X-Plus-Session" to pass),
                connectMs = 5000, readMs = 8000, maxBytes = 200_000, what = "address search")
            asked++
            if (!r.ok) { problem = "HTTP ${r.code}"; if (r.code == 401) KeyServer.renew(); waitUntil = now + (if (r.code == 403 || r.code == 429) 30 else 1) * 60_000L; return emptyList() }
            problem = ""
            read(r.body, q, house).also { last = Last(ask, now, it); remember(it) }
        } catch (e: Exception) { problem = e.javaClass.simpleName; emptyList() }
    }

    /** The last answer when it already has the house in [q], a few letters further on: nothing new is asked for. */
    fun already(q: String, near: LL?): List<Place>? = last?.takeIf { it.got.isNotEmpty() && android.os.SystemClock.elapsedRealtime() - it.at < 10 * 60_000L && !wanted(q, near, it.got) }?.got

    /** When each house number was asked for while typing, in memory only. */
    private val typedAt = HashMap<String, ArrayDeque<Long>>()
    /** Whether [q], still being typed, is worth asking for: enough of a street's name or a whole postcode, and not the same number over and over. */
    fun mayType(q: String, now: Long = android.os.SystemClock.elapsedRealtime()): Boolean {
        val p = SearchQuery.parse(q) ?: return false; val num = p.house ?: return false
        if (p.words.none { w -> w.count { it.isLetter() } >= 4 } && OfflinePostcodes.houseAndPostcode(q) == null) return false
        synchronized(typedAt) {
            typedAt.values.removeAll { d -> while (d.isNotEmpty() && now - d.first() > 10 * 60_000L) d.removeFirst(); d.isEmpty() }
            val d = typedAt.getOrPut(num) { ArrayDeque() }
            if (d.size >= MOST_TYPED) return false
            d.addLast(now); return true
        }
    }
    private const val MOST_TYPED = 3

    /** For the problem report: never what was searched for. */
    fun report(): String = "HERE addresses: " + (if (on()) "on" else "off") + " · search pressed $pressed times, $missing for a house number not found · $asked asked" + (if (problem.isEmpty()) "" else " · $problem")
}
