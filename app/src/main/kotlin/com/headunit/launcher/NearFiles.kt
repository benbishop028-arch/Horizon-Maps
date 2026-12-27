package com.headunit.launcher

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.cos

/**
 * Fuel, chargers, car parks, food, toilets and services near you or along the route, from the search files: a downloaded area's own
 * (so it works with no signal), else the small ones [SearchPieces] fetches. The same OpenStreetMap places and details as asking its
 * public server ([Overpass.nearby]), which is slow or refuses when it's busy. Off the main thread only.
 *
 * Every answer is null when the files don't cover the place (or couldn't be fetched): then the server is asked, as before.
 */
object NearFiles {
    /** A box to look in. */
    class Box(val s: Double, val w: Double, val n: Double, val e: Double) {
        fun with(o: Box) = Box(minOf(s, o.s), minOf(w, o.w), maxOf(n, o.n), maxOf(e, o.e))
    }

    private const val MAX_ROWS = 4000

    /** The number each kind has in the files (searchdb.py, NEAR). */
    internal fun code(kind: String): Int = when (kind) {
        "fuel", "fuel_e85", "fuel_lpg" -> 1; "charging" -> 2; "parking" -> 3; "food" -> 4; "coffee" -> 5; "groceries" -> 6; "toilets" -> 7
        "services", "services_mw" -> 8; "lorrypark" -> 9; else -> 0
    }

    /** Whether one is really of [kind], for the kinds that are part of another. */
    internal fun fits(kind: String, tags: JSONObject): Boolean = when (kind) {
        "fuel_e85" -> tags.optString("fuel:e85") == "yes"
        "fuel_lpg" -> tags.optString("fuel:lpg") == "yes"
        "services_mw" -> tags.optString("highway") == "services"
        else -> true
    }

    internal fun box(c: LL, radius: Double): Box {
        val dy = radius / 110_574.0; val dx = radius / (111_320.0 * cos(Math.toRadians(c.lat)).coerceAtLeast(0.1))
        return Box(c.lat - dy, c.lon - dx, c.lat + dy, c.lon + dx)
    }

    /** A long line in shorter stretches, each with its box: one box round a slanting route would take in half the county. */
    internal fun stretches(line: List<LL>, radius: Double): List<Pair<List<LL>, Box>> =
        (0 until line.size - 1 step 5).map { i ->
            val l = line.subList(i, minOf(i + 6, line.size))
            l to l.map { box(it, radius) }.reduce { a, b -> a.with(b) }
        }

    /** How far a place is from a line, in metres. */
    internal fun off(line: List<LL>, p: LL): Double {
        val kx = 111_320.0 * cos(Math.toRadians(p.lat)); val ky = 110_574.0
        var best = Double.MAX_VALUE
        for (i in 0 until line.size - 1) {
            val ax = (line[i].lon - p.lon) * kx; val ay = (line[i].lat - p.lat) * ky
            val dx = (line[i + 1].lon - p.lon) * kx - ax; val dy = (line[i + 1].lat - p.lat) * ky - ay
            val len = dx * dx + dy * dy
            val t = if (len <= 0.0) 0.0 else (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0)
            best = minOf(best, kotlin.math.hypot(ax + dx * t, ay + dy * t))
        }
        return best
    }

    /** Places of [kind] within [radius] metres of [c], nearest first. */
    fun around(ctx: Context, kind: String, c: LL, radius: Int): List<Nearby>? {
        PlaceWords.of(kind)?.let { return shops(ctx, it, c, radius) }
        return look(ctx, kind, listOf(c), listOf(box(c, radius.toDouble()))) { p, _ -> Geo.dist(c, p) <= radius }
            ?.let { Overpass.parseNearby(it, kind, c) }?.sortedBy { it.dist }?.take(40)
    }

    /** Places of [kind] within [radius] metres of a line (the route ahead), in no particular order. */
    fun along(ctx: Context, kind: String, line: List<LL>, radius: Int): List<Nearby>? {
        if (line.size < 2) return emptyList()
        val parts = stretches(line, radius.toDouble())
        PlaceWords.of(kind)?.let { k -> named(ctx, k, line, parts.map { it.second }, line.first()) { p, i -> off(parts[i].first, p) <= radius }?.let { return it } }
        return look(ctx, kind, line, parts.map { it.second }) { p, i -> off(parts[i].first, p) <= radius }?.let { Overpass.parseNearby(it, kind, line.first()) }
    }

    /** The same for a kind known by its word: a downloaded area's, else the few kilometres round you from the small files the search uses. */
    private fun shops(ctx: Context, k: PlaceWords.Kind, c: LL, radius: Int): List<Nearby>? {
        named(ctx, k, listOf(c), listOf(box(c, radius.toDouble())), c) { p, _ -> Geo.dist(c, p) <= radius }?.let { return once(it) }
        val r = minOf(radius.toDouble(), SearchPieces.ROUND_KM * 1000)
        return try {
            SearchPieces.places(ctx, c) { dbs -> dbs.flatMap { readNamed(it, k, listOf(box(c, r)), c) { p, _ -> Geo.dist(c, p) <= r } } }
                ?.let { once(it) }?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) { null }
    }

    /** Nearest first, with a place mapped both as a building and as a point in it listed once. */
    internal fun once(l: List<Nearby>): List<Nearby> {
        val out = ArrayList<Nearby>()
        for (n in l.sortedBy { it.dist }) { if (out.none { it.place.name.equals(n.place.name, true) && Geo.dist(it.place.pos, n.place.pos) < 150 }) out += n; if (out.size == 40) break }
        return out
    }

    /** Gyms, pharmacies, banks...: they have no list of their own in the files, but a downloaded area's named places say what each one is. */
    private fun named(ctx: Context, k: PlaceWords.Kind, at: List<LL>, boxes: List<Box>, from: LL, keep: (LL, Int) -> Boolean): List<Nearby>? =
        try { OfflineSearchDb.near(ctx, at) { db -> readNamed(db, k, boxes, from, keep) }?.takeIf { it.isNotEmpty() } } catch (e: Exception) { null }

    internal fun readNamed(db: SQLiteDatabase, k: PlaceWords.Kind, boxes: List<Box>, from: LL, keep: (LL, Int) -> Boolean): List<Nearby> {
        val out = ArrayList<Nearby>(); val seen = HashSet<Long>()
        fun e5(x: Double) = Math.round(x * 1e5)
        val cats = PlaceWords.categories(k)
        // (one read through the places for all the boxes: there's no index on where they are)
        val all = boxes.reduce { a, b -> a.with(b) }
        db.rawQuery("SELECT lat, lon, name, area FROM place WHERE kind = 6 AND lat BETWEEN ${e5(all.s)} AND ${e5(all.n)} AND lon BETWEEN ${e5(all.w)} AND ${e5(all.e)} " +
            "AND cat IN (${cats.joinToString(",") { "?" }})", cats.toTypedArray()).use { c ->
            while (c.moveToNext() && out.size < MAX_ROWS) {
                val la = c.getInt(0); val lo = c.getInt(1); val p = LL(la / 1e5, lo / 1e5)
                val fits = boxes.indices.any { i -> val b = boxes[i]; p.lat in b.s..b.n && p.lon in b.w..b.e && keep(p, i) }
                if (fits && seen.add(la * 40_000_000L + lo)) out += Nearby(Place(c.getString(2), c.getString(3).orEmpty(), p), Geo.dist(from, p), "")
            }
        }
        return out
    }

    /** The places in [boxes] that [keep] wants (given the box's number), as the map server would list them. */
    private fun look(ctx: Context, kind: String, at: List<LL>, boxes: List<Box>, keep: (LL, Int) -> Boolean): JSONArray? {
        val k = code(kind)
        if (k == 0) return null
        try {
            // (nothing found isn't an answer, as the place may be just outside what the files cover: over a border, or across the Channel)
            OfflineSearchDb.near(ctx, at) { db -> read(listOf(db), k, kind, boxes, keep) }?.takeIf { it.length() > 0 }?.let { return it }
            return SearchPieces.near(ctx, boxes) { dbs -> read(dbs, k, kind, boxes, keep) }?.takeIf { it.length() > 0 }
        } catch (e: Exception) { return null }
    }

    internal fun read(dbs: List<SQLiteDatabase>, k: Int, kind: String, boxes: List<Box>, keep: (LL, Int) -> Boolean): JSONArray {
        val out = JSONArray(); val seen = HashSet<Long>()
        fun e5(x: Double) = Math.round(x * 1e5).toString()
        for ((i, b) in boxes.withIndex()) for (db in dbs)
            db.rawQuery("SELECT lat, lon, tags FROM near WHERE kind = $k AND lat BETWEEN ${e5(b.s)} AND ${e5(b.n)} AND lon BETWEEN ${e5(b.w)} AND ${e5(b.e)}", null).use { c ->
                while (c.moveToNext() && out.length() < MAX_ROWS) {
                    val la = c.getInt(0); val lo = c.getInt(1); val p = LL(la / 1e5, lo / 1e5)
                    if (!keep(p, i) || !seen.add(la * 40_000_000L + lo)) continue
                    val t = try { JSONObject(c.getString(2) ?: "{}") } catch (e: Exception) { continue }
                    if (fits(kind, t)) out.put(JSONObject().put("lat", p.lat).put("lon", p.lon).put("tags", t))
                }
            }
        return out
    }
}
