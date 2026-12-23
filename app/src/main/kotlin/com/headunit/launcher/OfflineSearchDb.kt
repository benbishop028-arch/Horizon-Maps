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

    /** Matches from every downloaded area's search files, the area in use first. Empty when none has any. */
    fun search(ctx: Context, q: String, near: LL?, alive: () -> Boolean): List<Place> {
        val p = SearchQuery.parse(q) ?: return emptyList()
        val act = OfflineRouter.activeId(ctx)
        val ids = OfflineRouter.installedIds(ctx).sortedBy { if (it == act) 0 else 1 }
        val out = ArrayList<Place>()
        for (id in ids) {
            // (the other areas only when the one in use found little: fewer look-ups on a slow head unit)
            if (id != act && out.size >= PER_FILE) break
            val d = OfflineRouter.packDir(ctx, id)
            for (k in KINDS) {
                if (!alive()) return out
                val f = file(d, k)
                if (f.length() <= 4096) continue
                val db = db(f) ?: continue
                val found = try { searchOne(db, p, near, alive) } catch (e: Exception) { emptyList() }
                for (x in found) if (out.none { it.name.equals(x.name, true) && Geo.dist(it.pos, x.pos) < 150 }) out += x
            }
        }
        return out
    }

    private class Row(val id: Long, val kind: Int, val cat: String, val name: String, val area: String, val pos: LL, val weight: Int)

    /** The best matches in one file. [mark] is added to each one's second line: the app's " · offline" for a downloaded area. */
    internal fun searchOne(db: SQLiteDatabase, p: SearchQuery.Parsed, near: LL?, alive: () -> Boolean, mark: String = L.t(" · offline")): List<Place> {
        val out = ArrayList<Place>()
        // a postcode, or the start of one
        if (p.postcodeKey != null) out += postcodes(db, p.postcodeKey, mark)
        if (p.words.isEmpty() || !alive()) return out
        // the nearby squares first, so a common name ("High Street") finds yours, then anywhere in the file if that found little
        val ids = LinkedHashSet<Long>()
        if (near != null) for (c in SearchQuery.nearCells(near.lat, near.lon)) {
            if (!alive()) return out
            docids(db, SearchQuery.match(p, c), PER_CELL, ids)
        }
        if (ids.size < 20 && alive()) docids(db, SearchQuery.match(p), EVERYWHERE, ids)
        if (ids.isEmpty() || !alive()) return out
        var rows = rows(db, ids)
        p.letter?.let { l -> rows = rows.filter { r -> SearchQuery.words(r.name + " " + r.area).any { it.startsWith(l) } } }
        val ranked = rows.sortedBy { r -> SearchQuery.score(p, r.name, r.kind, r.weight, near?.let { SearchQuery.km(it.lat, it.lon, r.pos.lat, r.pos.lon) }) }
        // a house number: the street's own number, where the file has it
        if (p.house != null) {
            for (r in ranked.filter { it.kind == 5 }.take(8)) {
                if (!alive()) break
                house(db, r, p.house, mark)?.let { out += it }
            }
        }
        for (r in ranked) {
            if (out.size >= PER_FILE) break
            out += Place(r.name, sub(r, mark), r.pos)
        }
        return out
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

    private fun postcodes(db: SQLiteDatabase, key: String, mark: String): List<Place> {
        val out = ArrayList<Place>()
        db.rawQuery("SELECT label, lat, lon FROM postcode WHERE key >= ? AND key < ? ORDER BY key LIMIT 4", arrayOf(key, "$key~")).use { c ->
            while (c.moveToNext()) out += Place(c.getString(0), L.t("Postcode") + mark, LL(c.getInt(1) / 1e5, c.getInt(2) / 1e5))
        }
        return out
    }
}
