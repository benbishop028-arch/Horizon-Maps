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
 * Every country has its own folder of them (a state or province in the USA and Canada, which also share one list of all their towns);
 * [PieceAreas] says which are where. Near a border the squares of both sides are searched.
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
    class Index(val built: String, val step: Double, val pieces: List<Piece>, val near: Set<Pair<Int, Int>> = emptySet(), val main: Set<String> = OfflineSearchDb.KINDS.toSet(), val towns: Boolean = false) {
        /** The folder it came from. */
        internal var area = ""
    }
    /** A town (or postcode district) found at the end of what was typed, and the words before it. */
    class Town(val rest: String, val pos: LL, val kind: Int, val people: Int = 0)

    private const val DAY = 24 * 3600_000L
    private const val MAX_BYTES = 180_000_000L
    private const val PER_SEARCH = 4
    /** Round you: the squares always fetched, and those also fetched when nothing by that name is in them ([fetchFor], wide). */
    private const val NEAR_KM = 3.0
    private const val WIDE_KM = 10.0
    private const val PER_WIDE = 8

    /** Where the files are (a test puts its own here). */
    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    /** The lists read so far, by area. */
    private val indexes = java.util.concurrent.ConcurrentHashMap<String, Index>()
    @Volatile private var areas: PieceAreas? = null
    @Volatile private var areasAt = 0L
    @Volatile private var retryAt = 0L
    private val fetching = Any()
    private val reading = Any()
    /** The few squares searched last, kept open. */
    private val open = LinkedHashMap<String, SQLiteDatabase>(12, 0.75f, true)

    /** Whether there may be pieces for where you're searching (until the list of areas has been read, that isn't known). */
    fun offered(near: LL?): Boolean = base.isNotEmpty() && near != null && areas?.let { a -> a.areas.any { it.nearly(near, 0.05) } } != false

    /** The list of areas; null when it isn't here and [net] is false. Throws when it can't be fetched. */
    private fun areas(ctx: Context, net: Boolean): PieceAreas? {
        areas?.let { if (!net || now() - areasAt < DAY) return it }
        val a = PieceAreas.load(File(root(ctx), "areas.json"), DAY, net, { it is Gone }) { bytes("areas.json.gz") } ?: return null
        areas = a; if (net) areasAt = now()
        return a
    }
    /** (A test's own areas.) */
    internal fun useAreas(a: PieceAreas?) { areas = a; areasAt = now() }

    /** The areas that may have something at [at], the one of [country] first. */
    internal fun around(a: PieceAreas, at: LL, country: String): List<PieceAreas.Area> = a.areas.filter { it.nearly(at, 0.05) }.sortedBy { if (it.cc.isNotEmpty() && it.cc.equals(country, true)) 0 else 1 }.take(6)

    fun parseIndex(text: String): Index {
        val j = JSONObject(text)
        if (j.optInt("format") != 1) throw IOException("a newer list")
        val built = j.getString("built")
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(built)) throw IOException("odd date")
        val l = j.getJSONArray("pieces")
        return Index(built, j.getDouble("step"), (0 until l.length()).map { i ->
            val p = l.getJSONArray(i); Piece(p.getInt(0), p.getInt(1), p.getInt(2), p.getInt(3) > 0, p.getInt(4) > 0)
        }, j.optJSONArray("near")?.let { n -> (0 until n.length()).map { i -> n.getJSONArray(i).let { it.getInt(0) to it.getInt(1) } }.toSet() } ?: emptySet(),
            j.optJSONArray("main")?.let { m -> OfflineSearchDb.KINDS.filterIndexed { i, _ -> m.optInt(i) > 0 }.toSet() } ?: OfflineSearchDb.KINDS.toSet(), j.optInt("towns") > 0)
    }

    /** How far a point is from a square, in km (0 inside it). */
    private fun away(ix: Index, p: Piece, at: LL): Double {
        val lat = at.lat.coerceIn(p.a * ix.step, (p.a + p.s) * ix.step); val lon = at.lon.coerceIn(p.b * ix.step, (p.b + p.s) * ix.step)
        return SearchQuery.km(at.lat, at.lon, lat, lon)
    }

    /** The squares within [km] of a place, the one it's in first, at most [max]. */
    fun near(ix: Index, at: LL, km: Double, max: Int): List<Piece> =
        ix.pieces.map { it to away(ix, it, at) }.filter { it.second <= km }.sortedBy { it.second }.take(max).map { it.first }

    // how far from a town's middle its squares are searched, by its size (1 city, 2 town, 3 village, 4 suburb, 5 a postcode district, 6 the
    // district of a whole postcode: they can be wide in the country)
    private fun reach(kind: Int) = when (kind) { 1 -> 6.0; 2 -> 3.0; 5 -> 2.0; 6 -> 8.0; else -> 1.0 }
    /** You're in the town that was typed: about how far a city that size goes. */
    internal fun inside(t: Town, near: LL) = t.kind <= 2 && t.people > 0 && SearchQuery.km(near.lat, near.lon, t.pos.lat, t.pos.lon) < 2.4 * kotlin.math.sqrt(t.people / 100_000.0)

    /** Squares of one area: [ix] says which, and they're in the folder [d]. */
    private class Some(val d: File, val ix: Index, val pieces: List<Piece>)

    /**
     * What's on the device already. A town at the end of what was typed comes first ("tesco leeds" looks for Tesco in Leeds), then round
     * [near], then the country's towns. [skipNear]: a downloaded area has been searched for those already. [country]: the one you're
     * searching in, for a place where two areas meet. [house]: a house number and the postcode it is in ([q] is that postcode).
     */
    fun search(ctx: Context, q: String, near: LL, country: String, skipNear: Boolean, house: Pair<String, String>? = null, alive: () -> Boolean): List<Place> {
        val p = SearchQuery.parse(q) ?: return emptyList()
        synchronized(reading) {
            if (!alive()) return emptyList()
            val a = areas(ctx, false) ?: return emptyList()
            val home = home(ctx, a, near, country) ?: return emptyList()
            val out = ArrayList<OfflineSearchDb.Hit>()
            fun look(files: List<File>, text: String, q: SearchQuery.Parsed, at: LL, within: Double = 0.0, loose: Boolean = false, same: Boolean = false) {
                val w = SearchQuery.words(text)
                val got = ArrayList<OfflineSearchDb.Hit>()
                for (f in files) {
                    if (!alive()) break
                    val db = db(f) ?: continue
                    val found = try { OfflineSearchDb.searchOne(db, q, at, alive, "", f.name.endsWith("-open.sqlite"), loose) } catch (e: Exception) { emptyList() }
                    got += found.filter { (within == 0.0 || Geo.dist(at, it.place.pos) < within) && (!same || SearchQuery.words(it.place.name) == w) }
                }
                OfflineSearchDb.add(out, got, text)
            }
            val main = mains(ctx, a, home, near)
            val t = townIn(main, q, near)
            // (the ones further out only where an earlier search has fetched them)
            val here = files(squares(ctx, a, near, country, WIDE_KM, PER_WIDE))
            if (house != null) for (f in ((if (t != null) files(squares(ctx, a, t.pos, country, reach(t.kind))) else emptyList()) + here).distinct())
                db(f)?.let { d -> try { OfflineSearchDb.houseIn(d, house.first, house.second) } catch (e: Exception) { null } }?.let { x -> out += OfflineSearchDb.Hit(x, -200.0, exact = true) }
            // a city or town of just that name, before the shops and streets near you that have it in theirs
            town(main, SearchQuery.words(q), near, 2)?.let { b -> out += OfflineSearchDb.Hit(Place(b.name, b.sub, b.pos), -50.0, exact = true) }
            // ("rue de diekirch" is a street near you, before it's any "rue de..." in Diekirch)
            if (t != null && !skipNear) look(here, q, p, near, same = true)
            for (loose in listOf(false, true)) {
                // (a slip in the spelling: only looked for when nothing is spelt that way)
                if (loose && out.isNotEmpty()) break
                if (t != null) SearchQuery.parse(t.rest)?.let { r ->
                    val there = files(squares(ctx, a, t.pos, country, reach(t.kind)))
                    // (in a big city yourself: the street near you before one of the same name in its middle)
                    if (inside(t, near)) look((there + here).distinct(), t.rest, r, near, loose = loose)
                    else look(there, t.rest, r, t.pos, (reach(t.kind) * (if (t.kind == 6) 4 else 1) + 4.0) * 1000, loose)
                }
                if (!skipNear) look(here, q, p, near, loose = loose)
                look(main, q, p, near, loose = loose)
            }
            return OfflineSearchDb.tidy(out)
        }
    }

    /** The area [at] is in: of those whose squares have it, the one of [country] first. Only the lists on the device are looked at. */
    private fun home(ctx: Context, a: PieceAreas, at: LL, country: String): Index? =
        around(a, at, country).mapNotNull { current(ctx, it.id) }.minByOrNull { ix -> ix.pieces.minOfOrNull { away(ix, it, at) } ?: Double.MAX_VALUE }

    /** The other areas within about 100 km of [at]: only their towns are looked up. (Not a state's neighbours, which are in their country's own list.) */
    internal fun neighbours(a: PieceAreas, at: LL, home: String): List<PieceAreas.Area> {
        val cc = a.areas.firstOrNull { it.id == home }?.cc.orEmpty()
        return a.areas.filter { it.id != home && it.nearly(at, 1.0) && !(it.cc == cc && cc in a.groups) }.take(8)
    }

    /** The lists of towns to look in: the area's own, its country's where the country is in several areas, and its neighbours' over the border. */
    private fun mains(ctx: Context, a: PieceAreas, home: Index, near: LL): List<File> {
        val cc = a.areas.firstOrNull { it.id == home.area }?.cc.orEmpty()
        return home.main.map { File(dir(ctx, home), "main-$it.sqlite") } + listOfNotNull(a.groups[cc]?.let { group(ctx, cc, it) }) +
            neighbours(a, near, home.area).mapNotNull { x -> current(ctx, x.id)?.takeIf { it.towns }?.let { File(dir(ctx, it), "towns-osm.sqlite") } }
    }
    private fun group(ctx: Context, cc: String, built: String) = File(root(ctx), "all-${cc.lowercase()}/main-$built-osm.sqlite")

    /** The squares within [km] of [at], in every area that has some, the nearest first and at most [max] in each. */
    private fun squares(ctx: Context, a: PieceAreas, at: LL, country: String, km: Double, max: Int = PER_SEARCH): List<Some> =
        around(a, at, country).mapNotNull { x -> current(ctx, x.id)?.let { ix -> Some(dir(ctx, ix), ix, near(ix, at, km, max)) } }.filter { it.pieces.isNotEmpty() }

    /**
     * Fetches what a search needs and hasn't got: the country's list, the squares round you ([skipNear]: not those), and those of a town
     * that was typed. [wide]: the squares further round you instead, unless a town was typed. True when something new arrived. Never throws; after a failure it leaves the storage alone for a minute.
     */
    fun fetchFor(ctx: Context, q: String, near: LL, country: String, skipNear: Boolean, wide: Boolean = false, alive: () -> Boolean): Boolean {
        if (Net.offline || now() < retryAt) return false
        synchronized(fetching) {
            if (!alive() || now() < retryAt) return false
            var new = false
            return try {
                val a = areas(ctx, true)!!
                fun lists(at: LL) { for (x in around(a, at, country)) if (refresh(ctx, x.id)) new = true }
                lists(near)
                val home = home(ctx, a, near, country) ?: return new
                for (k in home.main) File(dir(ctx, home), "main-$k.sqlite").let { m -> if (!m.exists()) { get("${home.area}/${home.built}/main-$k.gz", m); new = true } }
                val cc = a.areas.firstOrNull { it.id == home.area }?.cc.orEmpty()
                a.groups[cc]?.let { b -> val g = group(ctx, cc, b); if (!g.exists()) {
                    val old = g.parentFile?.listFiles().orEmpty()
                    g.parentFile?.mkdirs(); get("all-${cc.lowercase()}/$b/main-osm.gz", g); new = true
                    synchronized(reading) { for (o in old) { open.remove(o.path)?.close(); o.delete() } }
                } }
                for (x in neighbours(a, near, home.area)) {
                    if (!alive()) return new
                    refresh(ctx, x.id)
                    val ix = current(ctx, x.id) ?: continue
                    if (ix.towns) File(dir(ctx, ix), "towns-osm.sqlite").let { f -> if (!f.exists()) { get("${x.id}/${ix.built}/towns.gz", f); new = true } }
                }
                val want = ArrayList<Some>()
                val main = mains(ctx, a, home, near)
                val t = townIn(main, q, near)
                if (wide) {
                    if (skipNear || t != null || synchronized(reading) { town(main, SearchQuery.words(q), near, 2) } != null) return new
                    want += squares(ctx, a, near, country, WIDE_KM, PER_WIDE)
                } else if (!skipNear) want += squares(ctx, a, near, country, NEAR_KM)
                t?.let { lists(it.pos); want += squares(ctx, a, it.pos, country, reach(it.kind)) }
                for (w in want) for (x in w.pieces) for (k in OfflineSearchDb.KINDS) {
                    val f = File(w.d, "${x.name}-$k.sqlite")
                    if (!x.has(k) || f.exists()) continue
                    if (!alive()) return new
                    get("${w.ix.area}/${w.ix.built}/${x.name}-$k.gz", f); new = true
                }
                // (the fuel, parking and food round you too, so they're there at once when asked for, or with no signal)
                if (!skipNear && q.isBlank()) for (x in around(a, near, country)) current(ctx, x.id)?.let { ix ->
                    for ((la, lo) in nearSquares(ix, listOf(NearFiles.box(near, 3000.0)))) {
                        val f = File(dir(ctx, ix), "near-${la}_$lo.sqlite")
                        if (!f.exists() && alive()) { get("${ix.area}/${ix.built}/near-${la}_$lo.gz", f); new = true }
                    }
                }
                if (new) trim(ctx)
                new
            } catch (e: Exception) {
                // (not there: a newer build has replaced it, so the lists are read again next time)
                if (e is Gone) stale(ctx)
                retryAt = now() + (if (e is Gone) 10 else 1) * 60_000L
                false
            }
        }
    }

    // ---- fuel, parking, food... (see NearFiles)

    /** The side of a "near" square, in steps (pieces.py, NEAR). */
    private const val NEAR = 10
    private const val NEAR_MAX = 14

    /** The "near" squares that [boxes] touch, as the list names them. */
    internal fun nearSquares(ix: Index, boxes: List<NearFiles.Box>): List<Pair<Int, Int>> {
        fun sq(x: Double) = Math.floorDiv(kotlin.math.floor(x / ix.step + 1e-9).toInt(), NEAR) * NEAR
        val out = LinkedHashSet<Pair<Int, Int>>()
        for (b in boxes) for (a in sq(b.s)..sq(b.n) step NEAR) for (o in sq(b.w)..sq(b.e) step NEAR) if (a to o in ix.near) out += a to o
        return out.toList()
    }

    /** The areas that have something in [boxes]. */
    internal fun inBoxes(a: PieceAreas, boxes: List<NearFiles.Box>): List<PieceAreas.Area> {
        val cells = HashSet<Int>()
        for (b in boxes) for (la in kotlin.math.floor(b.s).toInt()..kotlin.math.floor(b.n).toInt()) for (lo in kotlin.math.floor(b.w).toInt()..kotlin.math.floor(b.e).toInt()) cells += PieceAreas.cell(la.toDouble(), lo.toDouble())
        return a.areas.filter { x -> cells.any { x.has(it) } }
    }

    /** Reads the squares [boxes] are in, fetching those not on the device. Null when there are none for there, or one couldn't be fetched. */
    fun <T> near(ctx: Context, boxes: List<NearFiles.Box>, read: (List<SQLiteDatabase>) -> T): T? {
        if (base.isEmpty() || boxes.isEmpty()) return null
        val files = ArrayList<File>()
        synchronized(fetching) {
            val free = !Net.offline && now() >= retryAt
            try {
                val a = areas(ctx, free) ?: return null
                val l = inBoxes(a, boxes)
                if (l.isEmpty() || l.size > 8) return null
                for (x in l) {
                    if (free) refresh(ctx, x.id)
                    val ix = current(ctx, x.id) ?: return null
                    for ((la, lo) in nearSquares(ix, boxes)) {
                        val f = File(dir(ctx, ix), "near-${la}_$lo.sqlite"); files += f
                        if (files.size > NEAR_MAX) return null
                        if (!f.exists()) { if (!free) return null; get("${ix.area}/${ix.built}/near-${la}_$lo.gz", f) }
                    }
                }
            } catch (e: Exception) { if (e is Gone) stale(ctx); retryAt = now() + 60_000L; return null }
            if (files.isEmpty()) return null
            trim(ctx)
        }
        return synchronized(reading) { read(files.map { db(it) ?: return null }) }
    }

    /** Reads the squares of named places round [at] (about [ROUND_KM]), fetching those not on the device: gyms, pharmacies... ([PlaceWords]). Null when there are none. */
    fun <T> places(ctx: Context, at: LL, read: (List<SQLiteDatabase>) -> T): T? {
        if (base.isEmpty()) return null
        fetchFor(ctx, "", at, "", false) { true }
        val a = areas(ctx, false) ?: return null
        val files = squares(ctx, a, at, "", ROUND_KM).flatMap { s -> s.pieces.filter { it.osm }.map { File(s.d, "${it.name}-osm.sqlite") } }.filter { it.exists() }
        if (files.isEmpty()) return null
        return synchronized(reading) { read(files.mapNotNull { db(it) }) }
    }
    const val ROUND_KM = 3.0

    private fun now() = android.os.SystemClock.elapsedRealtime()
    private fun root(ctx: Context) = File(ctx.cacheDir, "searchareas").apply { if (mkdirs()) File(ctx.cacheDir, "searchpieces").deleteRecursively() }
    private fun dir(ctx: Context, ix: Index) = File(root(ctx), "${ix.area}/${ix.built}").apply { mkdirs() }
    /** The folders with the credits (search-<kind>.json) of the areas on this device, by area. */
    fun creditsDirs(ctx: Context): Map<String, File> = (root(ctx).listFiles() ?: emptyArray()).filter { File(it, "index.json").exists() }.associateBy { it.name }

    private fun files(l: List<Some>) = l.flatMap { s -> s.pieces.flatMap { p -> OfflineSearchDb.KINDS.filter { p.has(it) }.map { File(s.d, "${p.name}-$it.sqlite") } } }

    /** The list of [area] on the device, or null. */
    private fun current(ctx: Context, area: String): Index? {
        val f = File(root(ctx), "$area/index.json")
        // (Android may clear the cache folder at any time)
        if (!f.exists()) { indexes.remove(area); return null }
        indexes[area]?.let { return it }
        return try { parseIndex(f.readText()).also { it.area = area; indexes[area] = it } } catch (e: Exception) { f.delete(); null }
    }

    /** Makes sure the list of [area] is here, and not over a day old. True when it's a new one. */
    private fun refresh(ctx: Context, area: String): Boolean {
        val dir = File(root(ctx), area).apply { mkdirs() }; val f = File(dir, "index.json"); val old = current(ctx, area)
        if (old != null && System.currentTimeMillis() - f.lastModified() in 0..DAY) return false
        val ix: Index; val text: String
        try { text = String(bytes("$area/index.json"), Charsets.UTF_8); ix = parseIndex(text); ix.area = area }
        catch (e: Exception) { if (old != null) { f.setLastModified(System.currentTimeMillis() - DAY + 3600_000L); return false }; if (e is Gone) return false; throw e }
        // the sources' own credit lines, for the credits screen
        if (old?.built != ix.built) try { SearchFiles.saveCredits(dir, area) } catch (e: Exception) { }
        synchronized(reading) {
            f.writeText(text); indexes[area] = ix
            if (old != null && old.built != ix.built) { closeAll(); File(dir, old.built).deleteRecursively() }
        }
        return old?.built != ix.built
    }

    /** Every list is read again when next needed. */
    private fun stale(ctx: Context) {
        areasAt = 0L
        File(root(ctx), "areas.json").setLastModified(0L)
        for (d in root(ctx).listFiles() ?: emptyArray()) File(d, "index.json").let { if (it.exists()) it.setLastModified(0L) }
    }

    private fun db(f: File): SQLiteDatabase? {
        if (!f.exists()) { open.remove(f.path)?.close(); return null }
        // (when it was last used, so the ones never looked at are the first to go)
        if (System.currentTimeMillis() - f.lastModified() > 3600_000L) f.setLastModified(System.currentTimeMillis())
        open[f.path]?.let { return it }
        val d = OfflineSearchDb.openFile(f) ?: run { f.delete(); return null }
        open[f.path] = d
        while (open.size > 20) { val k = open.keys.first(); open.remove(k)?.close() }
        return d
    }

    private fun closeAll() { for (d in open.values) try { d.close() } catch (e: Exception) { }; open.clear() }

    /** The longest unused go when there are too many (a country's list of towns too: it's fetched again when you're back). */
    private fun trim(ctx: Context) {
        val l = root(ctx).walk().filter { it.isFile && it.name.endsWith(".sqlite") }.sortedBy { it.lastModified() }.toList()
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

    // whole postcodes whose first part has its own entry in the country's list, and how many letters the rest has (Britain, the
    // Netherlands, Canada, Ireland). Other countries' are in the list whole, so they're found without this
    private val WHOLE_POSTCODES = listOf(Regex("[a-z]{1,2}[0-9][a-z0-9]?[0-9][a-z]{2}") to 3, Regex("[1-9][0-9]{3}[a-z]{2}") to 2,
        Regex("[a-z][0-9][a-z][0-9][a-z][0-9]") to 3, Regex("[a-z][0-9][0-9w][a-z0-9]{4}") to 4)

    /** The first part of a whole postcode typed on its own ("sw1a" of "SW1A 2AA", "1012" of "1012 AB"). */
    internal fun firstPart(words: List<String>): String? =
        if (words.size > 2) null else words.joinToString("").let { w -> WHOLE_POSTCODES.firstOrNull { it.first.matches(w) }?.let { w.dropLast(it.second) } }

    /** A postcode at the end ("10 downing street sw1a 2aa"): its district ("sw1a") and the words before it. */
    fun district(words: List<String>): Pair<List<String>, String>? {
        val out = Regex("[a-z]{1,2}[0-9][a-z0-9]?"); val inn = Regex("[0-9][a-z]{2}")
        val n = words.size
        if (n >= 3 && inn.matches(words[n - 1]) && out.matches(words[n - 2])) return words.dropLast(2) to words[n - 2]
        if (n >= 2 && out.matches(words[n - 1])) return words.dropLast(1) to words[n - 1]
        return null
    }

    private fun townIn(main: List<File>, q: String, near: LL): Town? = synchronized(reading) {
        val w = SearchQuery.words(q)
        fun at(key: String, rest: String, kind: Int): Town? {
            for (f in main) db(f)?.rawQuery("SELECT lat, lon FROM postcode WHERE key = ?", arrayOf(key))?.use { c ->
                if (c.moveToFirst()) return Town(rest, LL(c.getInt(0) / 1e5, c.getInt(1) / 1e5), kind)
            }
            return null
        }
        // a whole postcode, anywhere in the country: it's in its district's squares
        firstPart(w)?.let { return at(it, q, 6) }
        if (w.size < 2) return null
        district(w)?.let { (rest, key) -> at(key, rest.joinToString(" "), 5)?.let { return it } }
        for ((rest, t) in splits(w)) town(main, t, near, 4)?.let { return Town(rest.joinToString(" "), it.pos, it.kind, it.weight) }
        null
    }

    private class Named(val name: String, val sub: String, val pos: LL, val kind: Int, val weight: Int)

    /** The best town called just [t], of the [most] biggest kinds (1 a city, 2 a town, 3 a village, 4 a suburb). */
    private fun town(main: List<File>, t: List<String>, near: LL, most: Int): Named? {
        if (t.isEmpty()) return null
        var best: Named? = null; var bestScore = Double.MAX_VALUE
        val p = SearchQuery.Parsed(t, null, null, null)
        // ("kings lynn" is "King's Lynn" in the names)
        val texts = listOf(t.joinToString(" ") { "name:$it" }) + SearchQuery.matches(p).drop(1)
        for (f in main) for (m in texts) db(f)?.rawQuery("SELECT p.name, p.kind, p.lat, p.lon, p.weight, p.cat, p.area FROM place_fts f JOIN place p ON p.id = f.docid " +
            "WHERE place_fts MATCH ? AND p.kind <= $most LIMIT 400", arrayOf(m))?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                if (SearchQuery.words(name) != t) continue
                val pos = LL(c.getInt(2) / 1e5, c.getInt(3) / 1e5)
                val s = SearchQuery.score(p, name, c.getInt(1), c.getInt(4), SearchQuery.km(near.lat, near.lon, pos.lat, pos.lon))
                if (s < bestScore) { bestScore = s; best = Named(name, listOf(c.getString(5), c.getString(6)).filter { !it.isNullOrBlank() }.joinToString(", "), pos, c.getInt(1), c.getInt(4)) }
            }
        }
        return best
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
