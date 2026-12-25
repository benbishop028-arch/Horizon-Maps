package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Routes with no key and nothing downloaded: the offline router's own files, with only the roads a vehicle can use, in pieces made by the
 * "Build road files" workflow (.github/scripts/routes/pieces.py) and fetched from the app's own storage as they're needed. A trip needs
 * the local roads round each end, and the main and middling roads along the way. [OfflineRouter] then plans it on the device: the
 * storage sees which pieces are fetched, never the trip.
 *
 * The world is in a few big areas (Europe, North America...), each built in one go: roads are numbered within a build, so a trip can cross
 * the borders inside an area but not from one area to the next. [PieceAreas] says which has a place; one with all the trip's stops is used.
 *
 * Kept (not in the cache folder, which Android may empty in the middle of a trip) up to [MAX_BYTES]; the longest unused go first.
 * The pieces on the device always come from one build: their roads are numbered, and two builds number them differently.
 * Everything here runs off the main thread.
 */
object RoadPieces {
    /** One piece: level 0 main roads (4° squares), 1 middling roads (1°), 2 local roads (0.25°); its download and unpacked size. */
    class Piece(val level: Int, val tile: Int, val zip: Long, val raw: Long) {
        val side get() = SIDE[level]
        val south get() = tile / (360 / side).toInt() * side - 90.0
        val west get() = tile % (360 / side).toInt() * side - 180.0
        /** The router's own file name for it. */
        val path: String get() = tile.toString().padStart(if (level == 2) 9 else 6, '0').chunked(3).joinToString("/", "$level/", ".gph")
    }
    class Index(val built: String, val pieces: List<Piece>) {
        /** Its area's folder. */
        internal var area = ""
        /** The squares with local roads. */
        private val local by lazy { pieces.asSequence().filter { it.level == 2 }.mapTo(HashSet()) { it.tile } }
        internal fun hasLocal(p: LL): Boolean = (Math.floor((p.lat + 90) / 0.25).toInt() * 1440 + Math.floor((p.lon + 180) / 0.25).toInt()) in local
    }
    /** What a trip still has to fetch. */
    class Need(internal val area: String, internal val built: String, val pieces: List<Piece>, val missing: List<Piece>) { val bytes: Long get() = missing.sumOf { it.zip } }

    /** The storage no longer has the build on this device: a newer list has been read, so what's needed must be worked out again. */
    class Renewed : IOException("renewed")
    /** Fetching was stopped, by the driver or by something more urgent. */
    class Stopped : IOException("stopped")
    class Full : IOException("no space")

    private val SIDE = doubleArrayOf(4.0, 1.0, 0.25)
    private const val WEEK = 7 * 24 * 3600_000L
    private const val MAX_BYTES = 600_000_000L
    /** Local roads round each end, in km (the same as LOCAL in pieces.py, which checks real trips with it). */
    private const val LOCAL_KM = 2.0
    /** Middling roads are only needed this near an end or a stop, in km: between them a long trip keeps to the main roads (ENDS in roads_test.py). */
    private const val ENDS_KM = 120.0
    /** A download bigger than this asks first on mobile data. */
    const val ASK_OVER = 10_000_000L

    /** Where the files are (a test puts its own here). */
    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    private val indexes = java.util.concurrent.ConcurrentHashMap<String, Index>()
    @Volatile private var areas: PieceAreas? = null
    private val fetching = Any()
    /** A trip is waiting for its roads: the quiet download in the background lets it go first. */
    @Volatile private var urgent = false

    /** Routes with nothing downloaded are part of Plus. */
    val available: Boolean get() = base.isNotEmpty() && Plus.extras

    /** Whether there may be pieces for a trip through [stops] (until the list of areas has been read, that isn't known). */
    fun offered(stops: List<LL>): Boolean = available && reaches(stops)
    internal fun reaches(stops: List<LL>): Boolean = base.isNotEmpty() && areas?.let { a -> stops.isEmpty() || a.areas.any { x -> stops.all { x.has(it) } } } != false

    /** The list of areas; null when it isn't here and [net] is false. Throws when it can't be fetched. */
    private fun areas(ctx: Context, net: Boolean): PieceAreas? {
        val f = File(root(ctx), "areas.json")
        areas?.let { if (!net || System.currentTimeMillis() - f.lastModified() in 0..WEEK) return it }
        return PieceAreas.load(f, WEEK, net, { it is Gone }) { bytes("areas.json.gz") }?.also { areas = it }
    }
    /** (A test's own areas.) */
    internal fun useAreas(a: PieceAreas?) { areas = a }

    /** The areas with all of [stops]: one already on the device first, then the smallest. */
    private fun areasFor(ctx: Context, a: PieceAreas, stops: List<LL>): List<String> =
        a.areas.filter { x -> stops.all { x.has(it) } }.sortedWith(compareBy({ !File(dir(ctx, it.id), "index.json").exists() }, { it.size })).map { it.id }

    fun parseIndex(text: String): Index = read(JSONObject(text))

    private fun read(j: JSONObject): Index {
        if (j.optInt("format") != 1) throw IOException("a newer list")
        val built = j.getString("built")
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}-[0-9]{4}").matches(built)) throw IOException("odd date")
        val l = j.getJSONArray("pieces")
        return Index(built, (0 until l.length()).map { i ->
            val p = l.getJSONArray(i)
            if (p.getInt(0) !in 0..2 || p.getInt(1) < 0) throw IOException("odd piece")
            Piece(p.getInt(0), p.getInt(1), p.getLong(2), p.getLong(3))
        })
    }

    /** Whether the files have local roads where [p] is: not in the sea, nor across it. */
    fun covers(ix: Index, p: LL): Boolean = ix.hasLocal(p)

    private fun away(p: Piece, at: LL): Double =
        SearchQuery.km(at.lat, at.lon, at.lat.coerceIn(p.south, p.south + p.side), at.lon.coerceIn(p.west, p.west + p.side))

    /**
     * The pieces for a trip through [stops]: the same rule as "wanted" in roads_test.py. [wide]: further out, for a trip that found no way
     * with the usual ones (round a sea loch, say).
     */
    fun wanted(ix: Index, stops: List<LL>, wide: Boolean = false): List<Piece> {
        val out = LinkedHashSet<Piece>()
        val local = if (wide) 10.0 else LOCAL_KM
        for (p in ix.pieces) if (p.level == 2 && stops.any { away(p, it) <= local }) out += p
        val rest = ix.pieces.filter { it.level != 2 }
        for ((a, b) in stops.zipWithNext()) {
            val d = SearchQuery.km(a.lat, a.lon, b.lat, b.lon)
            val n = maxOf(2, (d / 3).toInt())
            val line = (0..n).map { LL(a.lat + (b.lat - a.lat) * it / n, a.lon + (b.lon - a.lon) * it / n) }
            val far = maxOf(40.0, d * 0.4) / 111.0; val lo = minOf(a.lat, b.lat) - far; val hi = maxOf(a.lat, b.lat) + far
            for (p in rest) {
                if (p.south > hi || p.south + p.side < lo) continue
                if (p in out) continue
                if (p.level == 1 && minOf(away(p, a), away(p, b)) > (if (wide) 2 else 1) * ENDS_KM) continue
                val by = if (wide) maxOf(40.0, d * 0.4) else maxOf(10.0, d * (if (p.level == 0) 0.10 else 0.15))
                if (line.any { away(p, it) <= by }) out += p
            }
        }
        return out.toList()
    }

    /**
     * What a trip needs and what's missing, or null when the files don't reach all of [stops]. [net]: the list may be fetched if it isn't
     * here yet; without it null also means "not known yet". Throws when the list can't be fetched.
     */
    fun need(ctx: Context, stops: List<LL>, wide: Boolean = false, net: Boolean = true): Need? {
        val a = areas(ctx, false) ?: (if (net) urgently { areas(ctx, true) } else null) ?: return null
        for (id in areasFor(ctx, a, stops)) {
            // (no list on the storage: there are no files to use)
            val ix = current(ctx, id) ?: (if (net) try { urgently { renew(ctx, id) } } catch (e: Gone) { continue } else continue)
            if (stops.all { covers(ix, it) }) return needOf(ctx, ix, wanted(ix, stops, wide))
        }
        return null
    }

    private fun needOf(ctx: Context, ix: Index, l: List<Piece>): Need {
        val d = File(dir(ctx, ix.area), ix.built)
        return Need(ix.area, ix.built, l, l.filter { File(d, it.path).length() != it.raw })
    }

    /** The folder the router reads for a trip through [stops], or null when no list for there is here. */
    fun folder(ctx: Context, stops: List<LL>): File? {
        val a = areas(ctx, false) ?: return null
        return areasFor(ctx, a, stops).firstNotNullOfOrNull { id -> current(ctx, id)?.takeIf { ix -> stops.all { covers(ix, it) } } }?.let { File(dir(ctx, it.area), it.built) }
    }

    /** Fetches what's missing. [progress] gets the bytes downloaded so far, a few times a second. */
    fun fetch(ctx: Context, need: Need, alive: () -> Boolean, progress: (Long) -> Unit = {}) {
        if (need.missing.isEmpty()) return
        urgently { get(ctx, need, false, alive, progress) }
        try { trim(ctx, File(dir(ctx, need.area), need.built), need.pieces) } catch (e: Exception) { }
    }

    /**
     * Quietly, on a connection that isn't metered: the main roads round [here] and its local roads, so the first trips need little or
     * nothing, and a newer build when there is one (the old one stays in use until the new one's roads are here). Slowly, and at the
     * back of the queue, so a head unit's map stays smooth.
     */
    fun prepare(ctx: Context, here: LL, alive: () -> Boolean) {
        val t = android.os.Process.myTid(); val was = try { android.os.Process.getThreadPriority(t) } catch (e: Exception) { 0 }
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            val go = { alive() && !urgent }
            synchronized(fetching) {
                if (!go()) return
                val a = areas(ctx, true) ?: return
                val id = areasFor(ctx, a, listOf(here)).firstOrNull() ?: return
                val f = File(dir(ctx, id), "index.json"); val old = current(ctx, id)
                var ix = old; var text: String? = null; var json: JSONObject? = null
                if (old == null || System.currentTimeMillis() - f.lastModified() !in 0..WEEK) {
                    text = String(bytes("$id/index.json"), Charsets.UTF_8); json = JSONObject(text); ix = read(json); ix.area = id
                    if (ix.built == old?.built) { f.setLastModified(System.currentTimeMillis()); text = null; ix = old }
                }
                if (ix == null || !covers(ix, here)) return
                val l = ix.pieces.filter { away(it, here) <= (if (it.level == 2) 15.0 else 60.0) }.sortedBy { it.level }
                // (a first list is written straight away; a newer build only once its roads are here)
                if (text != null && old == null) { adopt(ctx, ix, text, json!!); text = null }
                get(ctx, needOf(ctx, ix, l), true, go) { }
                if (text != null) adopt(ctx, ix, text, json!!)
            }
            trim(ctx, null, emptyList())
        } catch (e: Exception) { } finally { try { android.os.Process.setThreadPriority(was) } catch (e: Exception) { } }
    }

    /** Space used on the device. */
    fun size(ctx: Context): Long = OfflineRouter.sizeOf(root(ctx))

    fun clear(ctx: Context) = urgently { OfflineRouter.idle { indexes.clear(); root(ctx).deleteRecursively() } }

    /** A connection you don't pay for by the megabyte, as far as Android knows (a phone's hotspot usually says it is metered). */
    fun unmetered(ctx: Context): Boolean = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
    } catch (e: Exception) { false }

    private inline fun <T> urgently(run: () -> T): T {
        urgent = true
        try { return synchronized(fetching) { run() } } finally { urgent = false }
    }

    // (the first version kept Great Britain's alone, in another folder)
    private fun root(ctx: Context) = File(ctx.filesDir, "roadareas").apply { if (mkdirs()) File(ctx.filesDir, "roads").deleteRecursively() }
    private fun dir(ctx: Context, area: String) = File(root(ctx), area).apply { mkdirs() }

    private fun current(ctx: Context, area: String): Index? {
        indexes[area]?.let { return it }
        val f = File(root(ctx), "$area/index.json")
        if (!f.exists()) return null
        return try { parseIndex(f.readText()).also { it.area = area; indexes[area] = it } } catch (e: Exception) { f.delete(); null }
    }

    private fun renew(ctx: Context, area: String): Index {
        current(ctx, area)?.let { return it }
        val text = String(bytes("$area/index.json"), Charsets.UTF_8); val j = JSONObject(text); val ix = read(j); ix.area = area
        adopt(ctx, ix, text, j)
        return ix
    }

    /** Makes [ix] its area's build in use, and removes any other. */
    private fun adopt(ctx: Context, ix: Index, text: String, j: JSONObject) = OfflineRouter.idle {
        val dir = dir(ctx, ix.area); val d = File(dir, ix.built).apply { mkdirs() }
        File(d, "valhalla.json").writeText(j.getJSONObject("config").toString())
        val tmp = File(dir, "index.part"); tmp.writeText(text)
        if (!tmp.renameTo(File(dir, "index.json"))) throw IOException("rename")
        indexes[ix.area] = ix
        for (o in dir.listFiles() ?: emptyArray()) if (o.isDirectory && o.name != ix.built) o.deleteRecursively()
    }

    private fun get(ctx: Context, need: Need, slow: Boolean, alive: () -> Boolean, progress: (Long) -> Unit) {
        val dir = dir(ctx, need.area); val d = File(dir, need.built)
        if (need.missing.isEmpty()) return
        if (dir.usableSpace < need.missing.sumOf { it.raw } + 150_000_000L) throw Full()
        var done = 0L; var told = 0L
        for (p in need.missing) {
            val dst = File(d, p.path); dst.parentFile?.mkdirs()
            val tmp = File(dir, if (slow) "quiet.part" else "piece.part")
            try {
                connect("${need.area}/${need.built}/${p.path}.gz") { raw ->
                    val i = object : java.io.FilterInputStream(raw) {
                        override fun read(b: ByteArray, off: Int, len: Int): Int {
                            if (!alive()) throw Stopped()
                            val n = super.read(b, off, len)
                            if (n > 0) { done += n; if (done - told > 400_000L) { told = done; progress(done) } }
                            if (slow) Thread.sleep(8)
                            return n
                        }
                    }
                    GZIPInputStream(i, 65536).use { z -> tmp.outputStream().use { z.copyTo(it, 65536) } }
                }
            } catch (e: Gone) {
                tmp.delete()
                // (this build has been replaced on the storage: start again from the new list)
                if (slow) { File(dir, "index.json").setLastModified(0L); throw Stopped() }
                val text = String(bytes("${need.area}/index.json"), Charsets.UTF_8); val j = JSONObject(text); val ix = read(j); ix.area = need.area
                if (ix.built == need.built) throw IOException("missing piece")
                adopt(ctx, ix, text, j)
                throw Renewed()
            } catch (e: Exception) { tmp.delete(); throw e }
            if (tmp.length() != p.raw || !tmp.renameTo(dst)) { tmp.delete(); throw IOException("cut off") }
            // (the router is started afresh when this file is newer: OfflineRouter.engine)
            File(d, "valhalla.json").setLastModified(System.currentTimeMillis())
        }
        progress(need.bytes)
    }

    /** Marks [keep] as just used, and removes the longest unused when there are too many. */
    private fun trim(ctx: Context, d: File?, keep: List<Piece>) {
        val now = System.currentTimeMillis()
        val used = keep.map { File(d, it.path) }.toSet()
        for (f in used) f.setLastModified(now)
        val l = root(ctx).walk().filter { it.isFile && it.name.endsWith(".gph") }.toList()
        var sum = l.sumOf { it.length() }
        if (sum <= MAX_BYTES) return
        OfflineRouter.idle { for (f in l.sortedBy { it.lastModified() }) { if (sum <= MAX_BYTES * 3 / 4) break; if (f !in used) { sum -= f.length(); f.delete() } } }
    }

    private class Gone : IOException("gone")

    private fun <T> connect(path: String, read: (java.io.InputStream) -> T): T {
        Net.check()
        val c = URL("$base/roads/$path").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 15000
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            c.setRequestProperty("Accept-Encoding", "identity")
            val code = c.responseCode
            if (code == 404) throw Gone()
            if (code != 200) throw IOException("HTTP $code")
            return c.inputStream.use(read)
        } finally { c.disconnect() }
    }

    private fun bytes(path: String): ByteArray = connect(path) { it.readBytes() }
}
