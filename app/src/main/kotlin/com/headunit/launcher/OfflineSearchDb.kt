package com.headunit.launcher

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Search with no signal from a downloaded area's search files: search-osm.sqlite (OpenStreetMap only) and search-open.sqlite
 * (other open data: Ordnance Survey, Overture places and addresses). Both are made by the "Build search files" workflow
 * (format: .github/scripts/search/searchdb.py) and downloaded with the area by [SearchFiles]. Nothing is sent anywhere.
 *
 * Kind to a slow head unit: each file is opened once, read-only, with a 1 MB page cache (so a 400 MB file doesn't fill memory),
 * every look-up is capped (a few hundred rows), nearby squares are asked first, and a search replaced by a newer one (another
 * letter typed) stops between steps. It's always called off the main thread.
 */
object OfflineSearchDb {
    val KINDS = listOf("osm", "open")
    private val open = HashMap<String, SQLiteDatabase?>()
    private const val PER_CELL = 200
    private const val EVERYWHERE = 200
    private const val PER_FILE = 15

    fun file(d: File, kind: String) = File(d, "search-$kind.sqlite")
    fun hasFiles(d: File): Boolean = KINDS.any { file(d, it).length() > 4096 }

    /** The downloaded areas that have search files (the others still use their older search lists). */
    fun areasWithFiles(ctx: Context): Set<String> = OfflineRouter.installedIds(ctx).filter { hasFiles(OfflineRouter.packDir(ctx, it)) }.toSet()

    @Synchronized
    private fun db(f: File): SQLiteDatabase? {
        val key = f.path
        if (open.containsKey(key)) return open[key]
        val d = openFile(f)
        open[key] = d
        return d
    }

    /** A search file, read-only, or null when it can't be opened. The caller closes it. */
    internal fun openFile(f: File): SQLiteDatabase? =
        try {
            SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).also {
                // (a small cache: the index is read from storage as needed, not held in memory)
                try { it.rawQuery("PRAGMA cache_size=-1024", null).close() } catch (e: Exception) { }
            }
        } catch (e: Exception) { null }

    /** Closes every search file (before an area is updated or removed). */
    @Synchronized
    fun closeAll() {
        for (d in open.values) try { d?.close() } catch (e: Exception) { }
        open.clear()
    }

    private val withNear = HashMap<String, Boolean>()

    /** Reads the fuel, parking and food list ([NearFiles]) of the downloaded area that covers all of [at]. Null when there's none (or it's from before the files had one). */
    fun <T> near(ctx: Context, at: List<LL>, read: (SQLiteDatabase) -> T): T? {
        val id = OfflineRouter.areaWith(ctx, "search-osm.sqlite", *at.toTypedArray()) ?: return null
        val f = file(OfflineRouter.packDir(ctx, id), "osm")
        val db = db(f) ?: return null
        val has = synchronized(withNear) { withNear.getOrPut(f.path + f.lastModified()) { hasNear(db) } }
        return if (has) read(db) else null
    }
    internal fun hasNear(db: SQLiteDatabase): Boolean = db.rawQuery("SELECT 1 FROM sqlite_master WHERE name = 'near'", null).use { it.moveToFirst() }

    /** One match: [approx] for a house number worked out from the ones either side, [open] when it's from the other open data. Lower scores are better. */
    internal class Hit(val place: Place, val score: Double, val approx: Boolean = false, val open: Boolean = false, val cat: String = "", val exact: Boolean = false)

    // kinds of place there's one of: the other open data puts some of these in the wrong town, so OpenStreetMap's own wins (see [tidy])
    private val ONE_OF_A_KIND = setOf("hospital", "zoo", "attraction", "theme park", "amusement park", "aquarium", "museum", "stadium", "stadium arena", "mall", "shopping mall",
        "university", "college university", "airport", "aerodrome", "castle", "water park", "cathedral")

    /** Matches from every downloaded area's search files, the area in use first. Empty when none has any. */
    fun search(ctx: Context, q: String, near: LL?, alive: () -> Boolean): List<Place> {
        val p = SearchQuery.parse(q) ?: return emptyList()
        val act = OfflineRouter.activeId(ctx)
        val ids = OfflineRouter.installedIds(ctx).sortedBy { if (it == act) 0 else 1 }
        val out = ArrayList<Hit>()
        for (loose in listOf(false, true)) {
            // (a slip in the spelling: only looked for when nothing is spelt that way)
            if (loose && out.isNotEmpty()) break
            for (id in ids) {
                // (the other areas only when the one in use found little: fewer look-ups on a slow head unit)
                if (id != act && out.size >= PER_FILE) break
                val d = OfflineRouter.packDir(ctx, id)
                val got = ArrayList<Hit>()
                for (k in KINDS) {
                    if (!alive()) return emptyList()
                    val f = file(d, k)
                    if (f.length() <= 4096) continue
                    val db = db(f) ?: continue
                    got += try { searchOne(db, p, near, alive, open = k == "open", loose = loose) } catch (e: Exception) { emptyList() }
                }
                add(out, got, q)
            }
        }
        return tidy(out)
    }

    /** Adds what one place's files found, best first, without the ones already there. */
    internal fun add(out: MutableList<Hit>, got: List<Hit>, typed: String) {
        // (a name that's just what was typed comes before one that only has it in it)
        val w = SearchQuery.words(typed)
        for (x in got.sortedWith(compareBy({ if (it.exact || SearchQuery.words(it.place.name) == w) 0 else 1 }, { it.score }))) {
            fun same(o: Hit, m: Double) = o.place.name.equals(x.place.name, true) && Geo.dist(o.place.pos, x.place.pos) < m
            if (out.any { !it.approx && same(it, 150.0) }) continue
            // a house whose place is known takes over from one worked out
            val guess = if (x.approx) -1 else out.indexOfFirst { it.approx && same(it, 1500.0) }
            if (guess >= 0) { out[guess] = x; continue }
            if (x.approx && out.any { same(it, 1500.0) }) continue
            out += x
        }
    }

    /** The places, without the other open data's copy of a hospital or zoo that OpenStreetMap has somewhere else. */
    internal fun tidy(l: List<Hit>): List<Place> {
        val sure = l.filter { !it.open && it.cat.lowercase() in ONE_OF_A_KIND }.map { SearchQuery.words(it.place.name) to it.place.pos }
        return (if (sure.isEmpty()) l else l.filter { h ->
            !h.open || h.exact || SearchQuery.words(h.place.name).let { w -> sure.none { (n, at) -> n == w && Geo.dist(at, h.place.pos) in 150.0..40_000.0 } }
        }).map { it.place }
    }

    private class Row(val id: Long, val kind: Int, val cat: String, val name: String, val area: String, val pos: LL, val weight: Int)

    /**
     * The best matches in one file. [mark] is added to each one's second line: the app's " · offline" for a downloaded area. [loose]: only
     * names a slip or two away from what was typed.
     */
    internal fun searchOne(db: SQLiteDatabase, p: SearchQuery.Parsed, near: LL?, alive: () -> Boolean, mark: String = L.t(" · offline"), open: Boolean = false, loose: Boolean = false): List<Hit> {
        val out = ArrayList<Hit>()
        // a postcode, or the start of one
        if (p.postcodeKey != null && !loose) postcodes(db, p.postcodeKey, mark).forEachIndexed { i, x -> out += Hit(x, -100.0 + i, open = open, exact = true) }
        if (p.words.isEmpty() || !alive()) return out
        fun texts(cell: String?) = if (loose) listOfNotNull(SearchQuery.loose(p, cell)) else SearchQuery.matches(p, cell)
        // the nearby squares first, so a common name ("High Street") finds yours, then anywhere in the file if that found little
        val ids = LinkedHashSet<Long>()
        if (near != null) for (c in SearchQuery.nearCells(near.lat, near.lon)) for (m in texts(c)) {
            if (!alive()) return out
            docids(db, m, PER_CELL, ids)
        }
        if (ids.size < 20) for (m in texts(null)) { if (!alive()) return out; docids(db, m, EVERYWHERE, ids) }
        if (ids.isEmpty() || !alive()) return out
        var rows = rows(db, ids)
        if (loose) rows = rows.filter { r -> SearchQuery.close(p, SearchQuery.words(r.name + " " + r.area)) }
        p.letter?.let { l -> rows = rows.filter { r -> SearchQuery.words(r.name + " " + r.area).any { it.startsWith(l) } } }
        val ranked = rows.map { r -> r to SearchQuery.score(p, r.name, r.kind, r.weight, near?.let { SearchQuery.km(it.lat, it.lon, r.pos.lat, r.pos.lon) }) }.sortedBy { it.second }
        if (p.house != null) out += houses(db, p, ranked, mark, open, alive)
        for ((r, s) in ranked.take(PER_FILE)) out += Hit(Place(r.name, sub(r, mark), r.pos), s, open = open, cat = r.cat)
        return out
    }

    /**
     * A house number: the street's own, where the file has it, else worked out from its neighbours. Only in the streets that match what was
     * typed best; one in another town never comes before the right street's.
     */
    private fun houses(db: SQLiteDatabase, p: SearchQuery.Parsed, ranked: List<Pair<Row, Double>>, mark: String, open: Boolean, alive: () -> Boolean): List<Hit> {
        val all = ranked.filter { it.first.kind == 5 }
        val least = all.minOfOrNull { SearchQuery.missing(p, SearchQuery.words(it.first.name)) } ?: return emptyList()
        val l = all.filter { SearchQuery.missing(p, SearchQuery.words(it.first.name)) == least }.take(8)
        val top = l.first().first
        val out = ArrayList<Hit>()
        for ((r, s) in l) {
            if (!alive()) break
            val there = r.area == top.area || Geo.dist(r.pos, top.pos) < 3000
            val known = house(db, r, p.house!!, mark)
            if (known != null) out += Hit(known, s - (if (there) 60.0 else 20.0), open = open, exact = there)
            else if (there) guess(db, r, p.house, mark)?.let { (at, sure) -> out += Hit(at, s - (if (sure) 60.0 else 40.0), approx = !sure, open = open, exact = true) }
        }
        return out
    }

    /**
     * About where a house is that isn't in the file, from the numbers that are; null when none is near enough to tell. Some files leave out
     * the ones that can be worked out to within 25 m ("thin", see house_numbers.py): with those it's sure, not a guess, when it's between two.
     */
    private fun guess(db: SQLiteDatabase, street: Row, num: String, mark: String): Pair<Place, Boolean>? {
        val n = num.takeWhile { it.isDigit() }.toIntOrNull() ?: return null
        val known = ArrayList<Triple<Int, Double, Double>>()
        db.rawQuery("SELECT num, lat, lon FROM addr WHERE street = ? LIMIT 2000", arrayOf(street.id.toString())).use { c ->
            while (c.moveToNext()) c.getString(0)?.takeWhile { it.isDigit() }?.toIntOrNull()?.let { known += Triple(it, c.getInt(1) / 1e5, c.getInt(2) / 1e5) }
        }
        val at = SearchQuery.estimate(n, known) ?: return null
        val sure = SearchQuery.between(n, known) && try { db.rawQuery("SELECT 1 FROM meta WHERE k = 'thin'", null).use { it.moveToFirst() } } catch (e: Exception) { false }
        return Place(num.uppercase() + " " + street.name, listOf(if (sure) "" else L.t("Approximate"), street.area).filter { it.isNotBlank() }.joinToString(", ") + mark, LL(at.first, at.second)) to sure
    }

    private fun sub(r: Row, mark: String): String {
        val what = if (r.kind == 5) "" else r.cat
        val s = listOf(what, r.area).filter { it.isNotBlank() }.joinToString(", ")
        return s.ifBlank { L.t("Address") } + mark
    }

    private fun docids(db: SQLiteDatabase, match: String, limit: Int, into: MutableSet<Long>) {
        db.rawQuery("SELECT docid FROM place_fts WHERE place_fts MATCH ? LIMIT $limit", arrayOf(match)).use { c ->
            while (c.moveToNext()) into += c.getLong(0)
        }
    }

    private fun rows(db: SQLiteDatabase, ids: Collection<Long>): List<Row> {
        val out = ArrayList<Row>(ids.size)
        // (ids are whole numbers from the file itself, so they go straight into the query: no limit on how many)
        db.rawQuery("SELECT id, kind, cat, name, area, lat, lon, weight FROM place WHERE id IN (" + ids.joinToString(",") + ")", null).use { c ->
            while (c.moveToNext()) out += Row(c.getLong(0), c.getInt(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "",
                LL(c.getInt(5) / 1e5, c.getInt(6) / 1e5), c.getInt(7))
        }
        return out
    }

    private fun house(db: SQLiteDatabase, street: Row, num: String, mark: String): Place? =
        db.rawQuery("SELECT pc, lat, lon FROM addr WHERE street = ? AND num = ? LIMIT 1", arrayOf(street.id.toString(), num)).use { c ->
            if (!c.moveToNext()) null else {
                val pc = c.getString(0) ?: ""
                val sub = listOf(pc, street.area).filter { it.isNotBlank() }.joinToString(", ").ifBlank { L.t("Address") }
                Place(num.uppercase() + " " + street.name, sub + mark, LL(c.getInt(1) / 1e5, c.getInt(2) / 1e5))
            }
        }

    /** The house [num] in postcode [pc] ("12", "SO17 1BJ"). It reads the whole list of houses, so only for the small squares ([SearchPieces]), not a whole country's file. */
    internal fun houseIn(db: SQLiteDatabase, num: String, pc: String): Place? =
        db.rawQuery("SELECT p.name, p.area, a.lat, a.lon FROM addr a JOIN place p ON p.id = a.street WHERE a.pc = ? AND a.num = ? LIMIT 1", arrayOf(pc, num)).use { c ->
            if (!c.moveToNext()) null else Place(num.uppercase() + " " + c.getString(0), listOf(pc, c.getString(1) ?: "").filter { it.isNotBlank() }.joinToString(", "), LL(c.getInt(2) / 1e5, c.getInt(3) / 1e5))
        }

    private fun postcodes(db: SQLiteDatabase, key: String, mark: String): List<Place> {
        val out = ArrayList<Place>()
        db.rawQuery("SELECT label, lat, lon FROM postcode WHERE key >= ? AND key < ? ORDER BY key LIMIT 4", arrayOf(key, "$key~")).use { c ->
            while (c.moveToNext()) out += Place(c.getString(0), L.t("Postcode") + mark, LL(c.getInt(1) / 1e5, c.getInt(2) / 1e5))
        }
        return out
    }
}
