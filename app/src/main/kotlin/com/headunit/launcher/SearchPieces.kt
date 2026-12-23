package com.headunit.launcher

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Search with no key and nothing downloaded: the same search files as a downloaded area ([OfflineSearchDb]), cut into small squares by the
 * "Build search files" workflow (.github/scripts/search/pieces.py) and fetched from the app's own storage as they're needed. One list for
 * the whole country (towns, suburbs, stations, postcode districts) says where to look; then the squares round you, or round the town
 * typed ("Oxford Street, London"). The words typed are never sent: only which squares are fetched can be seen.
 *
 * Kept in the cache folder up to [MAX_BYTES], least recently used removed first, so places searched before work with no signal.
 * Everything here runs off the main thread.
 */
object SearchPieces {
    /** One square: its south-west corner and side in steps, and whether each file exists for it. */
    class Piece(val a: Int, val b: Int, val s: Int, val osm: Boolean, val open: Boolean) {
        val name get() = "${a}_${b}_$s"
        fun has(kind: String) = if (kind == "osm") osm else open
    }
    class Index(val built: String, val step: Double, val pieces: List<Piece>)
    /** A town (or postcode district) found at the end of what was typed, and the words before it. */
    class Town(val rest: String, val pos: LL, val kind: Int)

    private const val REGION = "pack-great-britain"
    private const val COUNTRY = "GB"
    private const val DAY = 24 * 3600_000L
    private const val MAX_BYTES = 150_000_000L
    private const val PER_SEARCH = 4

    /** Where the files are (a test puts its own here). */
    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    @Volatile private var index: Index? = null
    @Volatile private var retryAt = 0L
    private val fetching = Any()
    private val reading = Any()
    /** The few squares searched last, kept open. */
    private val open = LinkedHashMap<String, SQLiteDatabase>(12, 0.75f, true)

    /** Whether there are pieces for where you're searching. [country] is the search country, blank when it isn't known. */
    fun offered(country: String, near: LL?): Boolean =
        base.isNotEmpty() && near != null && (country.isBlank() || country.equals(COUNTRY, true)) && near.lat in 49.8..61.0 && near.lon in -8.7..1.8

    fun parseIndex(text: String): Index {
        val j = JSONObject(text)
        if (j.optInt("format") != 1) throw IOException("a newer list")
        val built = j.getString("built")
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(built)) throw IOException("odd date")
        val l = j.getJSONArray("pieces")
        return Index(built, j.getDouble("step"), (0 until l.length()).map { i ->
            val p = l.getJSONArray(i); Piece(p.getInt(0), p.getInt(1), p.getInt(2), p.getInt(3) > 0, p.getInt(4) > 0)
        })
    }

    /** How far a point is from a square, in km (0 inside it). */
    private fun away(ix: Index, p: Piece, at: LL): Double {
        val lat = at.lat.coerceIn(p.a * ix.step, (p.a + p.s) * ix.step); val lon = at.lon.coerceIn(p.b * ix.step, (p.b + p.s) * ix.step)
        return SearchQuery.km(at.lat, at.lon, lat, lon)
    }

    /** The squares within [km] of a place, the one it's in first, at most [max]. */
    fun near(ix: Index, at: LL, km: Double, max: Int): List<Piece> =
        ix.pieces.map { it to away(ix, it, at) }.filter { it.second <= km }.sortedBy { it.second }.take(max).map { it.first }

    // how far from a town's middle its squares are searched, by its size (1 city, 2 town, 3 village, 4 suburb, 5 a postcode district)
    private fun reach(kind: Int) = when (kind) { 1 -> 6.0; 2 -> 3.0; 5 -> 2.0; else -> 1.0 }

    /**
     * What's on the device already. A town at the end of what was typed comes first ("tesco leeds" looks for Tesco in Leeds), then round
     * [near], then the country's towns. [skipNear]: a downloaded area has been searched for those already.
     */
    fun search(ctx: Context, q: String, near: LL, skipNear: Boolean, alive: () -> Boolean): List<Place> {
        val p = SearchQuery.parse(q) ?: return emptyList()
        synchronized(reading) {
            if (!alive()) return emptyList()
            val ix = current(ctx) ?: return emptyList()
            val d = File(dir(ctx), ix.built)
            val out = ArrayList<Place>()
            fun look(files: List<File>, text: String, q: SearchQuery.Parsed, at: LL, within: Double = 0.0) {
                val got = ArrayList<Place>()
                for (f in files) {
                    if (!alive()) break
                    val db = db(f) ?: continue
                    val found = try { OfflineSearchDb.searchOne(db, q, at, alive, "") } catch (e: Exception) { emptyList() }
                    for (x in found) if ((within == 0.0 || Geo.dist(at, x.pos) < within) && (out + got).none { it.name.equals(x.name, true) && Geo.dist(it.pos, x.pos) < 150 }) got += x
                }
                // (each file is in its own order: a name that's just what was typed comes before one that only has it in it)
                val w = SearchQuery.words(text)
                out += got.sortedBy { if (SearchQuery.words(it.name) == w) 0 else 1 }
            }
            val t = townIn(d, q, near)
            if (t != null) SearchQuery.parse(t.rest)?.let { r -> look(files(d, near(ix, t.pos, reach(t.kind), PER_SEARCH)), t.rest, r, t.pos, (reach(t.kind) + 4.0) * 1000) }
            if (!skipNear) look(files(d, near(ix, near, 3.0, PER_SEARCH)), q, p, near)
            look(OfflineSearchDb.KINDS.map { File(d, "main-$it.sqlite") }, q, p, near)
            return out
        }
    }

    /**
     * Fetches what a search needs and hasn't got: the country's list, the squares round you ([skipNear]: not those), and those of a town
     * that was typed. True when something new arrived. Never throws; after a failure it leaves the storage alone for a minute.
     */
    fun fetchFor(ctx: Context, q: String, near: LL, skipNear: Boolean, alive: () -> Boolean): Boolean {
        if (Net.offline || now() < retryAt) return false
        synchronized(fetching) {
            if (!alive() || now() < retryAt) return false
            return try {
                val before = current(ctx)?.built
                val ix = refresh(ctx)
                val d = File(dir(ctx), ix.built)
                val want = LinkedHashSet<Piece>()
                if (!skipNear) want += near(ix, near, 3.0, PER_SEARCH)
                townIn(d, q, near)?.let { want += near(ix, it.pos, reach(it.kind), PER_SEARCH) }
                var new = before != ix.built
                for (x in want) for (k in OfflineSearchDb.KINDS) {
                    val f = File(d, "${x.name}-$k.sqlite")
                    if (!x.has(k) || f.exists()) continue
                    if (!alive()) return new
                    get("$REGION/${ix.built}/${x.name}-$k.gz", f); new = true
                }
                if (new) trim(d)
                new
            } catch (e: Exception) {
                // (not there: a newer build has replaced it, so the list is read again next time)
                if (e is Gone) File(dir(ctx), "index.json").setLastModified(0L)
                retryAt = now() + (if (e is Gone) 10 else 1) * 60_000L
                false
            }
        }
    }

    private fun now() = android.os.SystemClock.elapsedRealtime()
    private fun dir(ctx: Context) = File(ctx.cacheDir, "searchpieces").apply { mkdirs() }
    /** The folder with this copy's credits (search-<kind>.json), or null when no pieces are on the device. */
    fun creditsDir(ctx: Context): File? = dir(ctx).takeIf { File(it, "index.json").exists() }

    private fun files(d: File, l: List<Piece>) = l.flatMap { p -> OfflineSearchDb.KINDS.filter { p.has(it) }.map { File(d, "${p.name}-$it.sqlite") } }

    /** The list on the device, or null. Only written once the country's own list is there too. */
    private fun current(ctx: Context): Index? {
        val f = File(dir(ctx), "index.json")
        // (Android may clear the cache folder at any time)
        if (!f.exists()) { index = null; return null }
        index?.let { return it }
        return try { parseIndex(f.readText()).also { index = it } } catch (e: Exception) { f.delete(); null }
    }

    private fun refresh(ctx: Context): Index {
        val dir = dir(ctx); val f = File(dir, "index.json"); val old = current(ctx)
        if (old != null && System.currentTimeMillis() - f.lastModified() in 0..DAY && OfflineSearchDb.KINDS.all { File(dir, "${old.built}/main-$it.sqlite").exists() }) return old
        val ix: Index; val text: String
        try { text = String(bytes("$REGION/index.json"), Charsets.UTF_8); ix = parseIndex(text) }
        catch (e: Exception) { if (old != null && e !is Gone) { f.setLastModified(System.currentTimeMillis() - DAY + 3600_000L); return old }; throw e }
        val d = File(dir, ix.built).apply { mkdirs() }
        for (k in OfflineSearchDb.KINDS) { val m = File(d, "main-$k.sqlite"); if (!m.exists()) get("$REGION/${ix.built}/main-$k.gz", m) }
        // the sources' own credit lines, for the credits screen
        try { SearchFiles.saveCredits(dir, REGION) } catch (e: Exception) { }
        synchronized(reading) {
            f.writeText(text); index = ix
            if (old != null && old.built != ix.built) { closeAll(); File(dir, old.built).deleteRecursively() }
        }
        return ix
    }

    private fun db(f: File): SQLiteDatabase? {
        if (!f.exists()) { open.remove(f.path)?.close(); return null }
        // (when it was last used, so the ones never looked at are the first to go)
        if (System.currentTimeMillis() - f.lastModified() > 3600_000L) f.setLastModified(System.currentTimeMillis())
        open[f.path]?.let { return it }
        val d = OfflineSearchDb.openFile(f) ?: run { f.delete(); return null }
        open[f.path] = d
        while (open.size > 12) { val k = open.keys.first(); open.remove(k)?.close() }
        return d
    }

    private fun closeAll() { for (d in open.values) try { d.close() } catch (e: Exception) { }; open.clear() }

    private fun trim(d: File) {
        val l = (d.listFiles() ?: return).filter { !it.name.startsWith("main-") }.sortedBy { it.lastModified() }
        var sum = l.sumOf { it.length() }
        if (sum > MAX_BYTES) synchronized(reading) { for (f in l) { if (sum <= MAX_BYTES * 3 / 4) break; sum -= f.length(); open.remove(f.path)?.close(); f.delete() } }
    }

    // ---- the town at the end of what was typed

    // words that end a street or place name, and are hamlets' names too somewhere
    private val NOT_TOWNS = setOf("road", "street", "lane", "avenue", "close", "drive", "way", "park", "station", "green", "hill", "farm", "church", "bridge",
        "end", "square", "gardens", "place", "house", "school", "hospital", "cross", "corner", "common", "court", "row", "terrace", "crescent", "grove", "mill", "castle", "centre", "wood", "north", "south", "east", "west")

    /** The ways to split the words: the last three, two or one could be the town. The longest first. */
    fun splits(words: List<String>): List<Pair<List<String>, List<String>>> =
        (minOf(3, words.size - 1) downTo 1).map { words.dropLast(it) to words.takeLast(it) }.filter { (_, t) -> t.joinToString("").length >= 3 && !(t.size == 1 && t[0] in NOT_TOWNS) }

    /** A postcode at the end ("10 downing street sw1a 2aa"): its district ("sw1a") and the words before it. */
    fun district(words: List<String>): Pair<List<String>, String>? {
        val out = Regex("[a-z]{1,2}[0-9][a-z0-9]?"); val inn = Regex("[0-9][a-z]{2}")
        val n = words.size
        if (n >= 3 && inn.matches(words[n - 1]) && out.matches(words[n - 2])) return words.dropLast(2) to words[n - 2]
        if (n >= 2 && out.matches(words[n - 1])) return words.dropLast(1) to words[n - 1]
        return null
    }

    private fun townIn(d: File, q: String, near: LL): Town? = synchronized(reading) {
        val w = SearchQuery.words(q)
        if (w.size < 2) return null
        district(w)?.let { (rest, key) ->
            for (k in OfflineSearchDb.KINDS) db(File(d, "main-$k.sqlite"))?.rawQuery("SELECT lat, lon FROM postcode WHERE key = ?", arrayOf(key))?.use { c ->
                if (c.moveToFirst()) return Town(rest.joinToString(" "), LL(c.getInt(0) / 1e5, c.getInt(1) / 1e5), 5)
            }
        }
        for ((rest, t) in splits(w)) {
            var best: Town? = null; var bestScore = Double.MAX_VALUE
            val p = SearchQuery.Parsed(t, null, null, null)
            for (k in OfflineSearchDb.KINDS) db(File(d, "main-$k.sqlite"))?.rawQuery("SELECT p.name, p.kind, p.lat, p.lon, p.weight FROM place_fts f JOIN place p ON p.id = f.docid " +
                "WHERE place_fts MATCH ? AND p.kind <= 4 LIMIT 400", arrayOf(t.joinToString(" ") { "name:$it" }))?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0) ?: continue
                    if (SearchQuery.words(name) != t) continue
                    val pos = LL(c.getInt(2) / 1e5, c.getInt(3) / 1e5)
                    val s = SearchQuery.score(p, name, c.getInt(1), c.getInt(4), SearchQuery.km(near.lat, near.lon, pos.lat, pos.lon))
                    if (s < bestScore) { bestScore = s; best = Town(rest.joinToString(" "), pos, c.getInt(1)) }
                }
            }
            if (best != null) return best
        }
        null
    }

    // ---- fetching

    private class Gone : IOException("gone")

    private fun <T> connect(path: String, read: (java.io.InputStream) -> T): T {
        Net.check()
        val c = URL("$base/pieces/$path").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 6000; c.readTimeout = 12000
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            c.setRequestProperty("Accept-Encoding", "identity")
            val code = c.responseCode
            if (code == 404) throw Gone()
            if (code != 200) throw IOException("HTTP $code")
            return c.inputStream.use(read)
        } finally { c.disconnect() }
    }

    private fun bytes(path: String): ByteArray = connect(path) { it.readBytes() }

    /** Fetches one file, unpacking it as it arrives. A cut-off one never takes the real name (the packing has its own check). */
    private fun get(path: String, dst: File) = connect(path) { i ->
        val tmp = File(dst.path + ".part")
        try { GZIPInputStream(i, 65536).use { z -> tmp.outputStream().use { z.copyTo(it, 65536) } } } catch (e: Exception) { tmp.delete(); throw e }
        if (!tmp.renameTo(dst)) { tmp.delete(); throw IOException("rename") }
    }
}
