package com.headunit.launcher

import android.content.Context
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Buildings OpenStreetMap doesn't have, mostly in the countryside: traced from satellite photos and gathered by Overture Maps, and in
 * Great Britain and Lithuania also those on the country's own open map. They are in
 * files on our storage (.github/scripts/buildings), each for a square of the map at zoom 9 (about 50 km) and at most 3 MB; in crowded cities
 * that one only says "split", and there is one for each zoom 11 square instead. The one you are in is fetched once and kept, so it needs no
 * signal after that; an offline area's download brings all of its own. Used by [BuildingTiles], on its background threads.
 */
object ExtraBuildings {
    var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')
    private const val DAY = 86_400_000L
    private const val KEEP = 100_000_000L   // bytes in all, for the places driven through
    private const val MOST = 6000        // in one piece of map
    private const val SPLIT = 8L         // a file this long: split into smaller ones
    private const val FOLDER = "extra-buildings"
    /** Files made before this (seconds; 25 December 2026) lack the buildings on countries' own maps: looked for again each time the app starts, and each day, until there are newer ones. */
    private const val SINCE = 1_798_156_800L

    private val net = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "extra-buildings").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    private val waiting = HashMap<String, HashSet<(String) -> Unit>>()
    /** The early files a newer one has been looked for since the app started. */
    private val asked = java.util.Collections.synchronizedSet(HashSet<String>())

    /** The file (of zoom [at]: 9, or 11 where that is split) that has the piece [x], [y] of zoom [z]. */
    internal fun file(z: Int, x: Int, y: Int, at: Int = 9) = "$at/${x shr (z - at)}/${y shr (z - at)}"
    /** Pieces of map (zoom 14) along a file. */
    private fun side(key: String) = if (key.startsWith("9/")) 32 else 8
    private fun head(key: String) = 8 + 4 * side(key) * side(key)
    private fun name(key: String) = key.replace('/', '_') + ".bin"
    private fun dir(ctx: Context) = File(ctx.cacheDir, FOLDER)
    /** Where [key] is: in a downloaded area, or kept from driving there (or where it will be). */
    private fun onDisk(ctx: Context, key: String): File {
        val own = File(dir(ctx), name(key))
        for (id in OfflineRouter.installedIds(ctx)) { val f = File(File(OfflineRouter.packDir(ctx, id), FOLDER), name(key)); if (f.length() > 0) return newer(f, own) }
        return own
    }

    /** The downloaded area's file, unless a newer one has been fetched since. */
    internal fun newer(area: File, own: File) = if (own.length() > 0 && made(own) > made(area)) own else area

    /** Whether the map is worth drawing again: there was no file before ([was] -1), or the one there now is newer. */
    internal fun fresh(was: Long, now: Long) = was < 0L || now > was

    /** When a file was made (seconds); 0 for an empty one. */
    internal fun made(f: File): Long = try {
        if (f.length() < SPLIT) 0L else RandomAccessFile(f, "r").use { it.seek(4); Integer.reverseBytes(it.readInt()).toLong() and 0xFFFFFFFFL }
    } catch (e: IOException) { 0L }

    /**
     * The extra buildings on a piece of map, in its own units; null when its file isn't here yet: it is then fetched, and [came] called
     * with its name once it is. Also called when a newer one has come in place of the one used here.
     */
    fun at(ctx: Context, z: Int, x: Int, y: Int, extent: Int, came: (String) -> Unit): List<BuildingMesh.Bld>? {
        if (base.isBlank()) return emptyList()
        for (zoom in intArrayOf(9, 11)) {
            val key = file(z, x, y, zoom); val f = onDisk(ctx, key); val l = one(ctx, key, f, came) ?: return null
            if (zoom == 9 && f.length() == SPLIT) continue
            if (l && f.length() > 0L) return try { read(f, key, z, x, y, extent) } catch (e: Exception) { f.delete(); emptyList() }
            break
        }
        return emptyList()
    }

    /** Whether [f] can be used; null when it is only now being fetched. */
    private fun one(ctx: Context, key: String, f: File, came: (String) -> Unit): Boolean? {
        if (!f.exists()) { want(ctx, key, came); return null }
        val early = f.length() > 0L && made(f) < SINCE; val mine = f.parentFile == dir(ctx)
        // (a downloaded area's is renewed with the area; an early one also has a newer one looked for beside it)
        val own = if (mine) f else File(dir(ctx), name(key))
        val old = System.currentTimeMillis() - own.lastModified()
        if (early && !Net.offline && (asked.add(key) || old > DAY)) want(ctx, key, came)
        if (!mine) return true
        // (an empty one: there was nothing for here. Asked for again now and then, as more countries get theirs)
        if (old > (if (f.length() == 0L) 7 else 90) * DAY) want(ctx, key, came)
        return true
    }

    internal fun read(f: File, key: String, z: Int, x: Int, y: Int, extent: Int): List<BuildingMesh.Bld> {
        val out = ArrayList<BuildingMesh.Bld>(); val n = 1 shl (14 - z); val side = side(key); val most = if (n == 1) MOST else MOST / (n * n)
        RandomAccessFile(f, "r").use { r ->
            val head = ByteArray(head(key)); r.readFully(head); val h = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
            if (String(head, 0, 4, Charsets.US_ASCII) != "HZB1") throw IOException("another file")
            // (further away the map's pieces are bigger: this one is made up of several of the file's, with only the largest buildings,
            // which come first)
            for (dy in 0 until n) for (dx in 0 until n) {
                val i = ((y * n + dy) % side) * side + (x * n + dx) % side; val size = h.getInt(8 + 4 * i); if (size <= 0) continue
                var at = head.size.toLong(); for (k in 0 until i) at += h.getInt(8 + 4 * k)
                val b = ByteArray(size); r.seek(at); r.readFully(b)
                val g = ByteBuffer.wrap(GZIPInputStream(b.inputStream()).use { it.readBytes() }).order(ByteOrder.LITTLE_ENDIAN); val k = extent / 4096.0 / n
                var left = most
                while (g.hasRemaining() && left-- > 0) {
                    val c = g.get().toInt() and 255; val up = (g.get().toInt() and 255) / 2.0; val ring = IntArray(c * 2); var px = 0; var py = 0
                    for (q in 0 until c) { px += g.short; py += g.short; ring[2 * q] = Math.round((px + dx * 4096) * k).toInt(); ring[2 * q + 1] = Math.round((py + dy * 4096) * k).toInt() }
                    // (no height known, or about a house's: as the map's own houses are drawn)
                    out += BuildingMesh.Bld(listOf(ring), if (up == 0.0 || up in 4.5..6.5) 5.0 else up, 0.0)
                }
            }
        }
        return out
    }

    /** Those of [more] that aren't already among the [mapped] ones (someone may have drawn them since). */
    internal fun missing(mapped: List<BuildingMesh.Bld>, more: List<BuildingMesh.Bld>): List<BuildingMesh.Bld> {
        val cells = HashMap<Int, ArrayList<IntArray>>()
        fun box(r: IntArray): IntArray { val b = intArrayOf(r[0], r[1], r[0], r[1]); for (i in 0 until r.size / 2) { b[0] = minOf(b[0], r[2 * i]); b[1] = minOf(b[1], r[2 * i + 1]); b[2] = maxOf(b[2], r[2 * i]); b[3] = maxOf(b[3], r[2 * i + 1]) }; return b }
        fun cells(b: IntArray, each: (Int) -> Unit) { for (i in (b[0] shr 7)..(b[2] shr 7)) for (j in (b[1] shr 7)..(b[3] shr 7)) each(i * 100_003 + j) }
        for (m in mapped) { val b = box(m.rings[0]); cells(b) { cells.getOrPut(it) { ArrayList() } += b } }
        fun mid(a: IntArray, b: IntArray) = (a[0] + a[2]) / 2 in b[0]..b[2] && (a[1] + a[3]) / 2 in b[1]..b[3]
        return more.filter { m -> val b = box(m.rings[0]); var there = false; cells(b) { c -> if (!there) there = cells[c]?.any { mid(b, it) || mid(it, b) && inside((it[0] + it[2]) / 2, (it[1] + it[3]) / 2, m.rings[0]) } == true }; !there }
    }

    /** How near a main road's middle line nothing can stand, in metres; 0: a road that isn't looked at. */
    private fun clear(cls: Any?, ramp: Boolean): Double = when (cls) {
        "motorway", "trunk" -> if (ramp) 3.0 else 6.0
        "primary", "secondary", "tertiary" -> 2.0
        // (on small streets the two maps can be a few metres apart, and a check there would take real houses away)
        else -> 0.0
    }

    /**
     * [more] without the ones standing on a main road: lorries and overhead signs, taken for buildings on the satellite photos (CroniX-Business,
     * #781). [tile]: the map's own piece, whose roads they're checked against; [extent]: its size in its own units; [unit]: metres in one of them.
     */
    internal fun offRoad(more: List<BuildingMesh.Bld>, tile: ByteArray, extent: Int, unit: Double): List<BuildingMesh.Bld> {
        if (more.isEmpty() || unit <= 0.0) return more
        val roads = HashMap<Int, ArrayList<DoubleArray>>()   // (by square: a piece of road's two ends, and how near is too near)
        BuildingMesh.features(tile, setOf("transportation")) { _, ext, type, tag, geom ->
            if (type != 2 || tag("brunnel") == "tunnel") return@features
            val near = clear(tag("class"), (tag("ramp") as? Number)?.toInt() == 1) / unit
            if (near <= 0.0) return@features
            val k = extent / ext.toDouble()
            for (l in BuildingMesh.lines(geom())) for (i in 0 until l.size / 2 - 1) {
                val s = doubleArrayOf(l[2 * i] * k, l[2 * i + 1] * k, l[2 * i + 2] * k, l[2 * i + 3] * k, near)
                squares(minOf(s[0], s[2]) - near, minOf(s[1], s[3]) - near, maxOf(s[0], s[2]) + near, maxOf(s[1], s[3]) + near) { roads.getOrPut(it) { ArrayList() } += s; false }
            }
        }
        if (roads.isEmpty()) return more
        return more.filter { m ->
            val r = m.rings[0]; var x0 = r[0]; var y0 = r[1]; var x1 = x0; var y1 = y0
            for (i in 0 until r.size / 2) { x0 = minOf(x0, r[2 * i]); x1 = maxOf(x1, r[2 * i]); y0 = minOf(y0, r[2 * i + 1]); y1 = maxOf(y1, r[2 * i + 1]) }
            !squares(x0.toDouble(), y0.toDouble(), x1.toDouble(), y1.toDouble()) { c -> roads[c]?.any { s -> touches(r, s) } == true }
        }
    }

    /** The 128-unit squares a box lies in, until [each] says that's enough (and then true). */
    private inline fun squares(x0: Double, y0: Double, x1: Double, y1: Double, each: (Int) -> Boolean): Boolean {
        for (i in (Math.floor(x0).toInt() shr 7)..(Math.floor(x1).toInt() shr 7)) for (j in (Math.floor(y0).toInt() shr 7)..(Math.floor(y1).toInt() shr 7)) if (each(i * 100_003 + j)) return true
        return false
    }

    /** Whether a piece of road [s] runs through an outline, or closer to it than it may. */
    private fun touches(r: IntArray, s: DoubleArray): Boolean {
        if (inside(Math.round(s[0]).toInt(), Math.round(s[1]).toInt(), r)) return true
        val n = r.size / 2; val near = s[4] * s[4]; var j = n - 1
        for (i in 0 until n) {
            val ax = r[2 * j].toDouble(); val ay = r[2 * j + 1].toDouble(); val bx = r[2 * i].toDouble(); val by = r[2 * i + 1].toDouble(); j = i
            // (crossing, or the nearest of the four ends to the other piece)
            if (side(ax, ay, bx, by, s[0], s[1]) * side(ax, ay, bx, by, s[2], s[3]) < 0 && side(s[0], s[1], s[2], s[3], ax, ay) * side(s[0], s[1], s[2], s[3], bx, by) < 0) return true
            if (gap(ax, ay, s[0], s[1], s[2], s[3]) < near || gap(s[0], s[1], ax, ay, bx, by) < near || gap(s[2], s[3], ax, ay, bx, by) < near) return true
        }
        return false
    }
    private fun side(ax: Double, ay: Double, bx: Double, by: Double, x: Double, y: Double) = (bx - ax) * (y - ay) - (by - ay) * (x - ax)
    /** How far a spot is from a piece of line, squared. */
    private fun gap(x: Double, y: Double, ax: Double, ay: Double, bx: Double, by: Double): Double {
        val dx = bx - ax; val dy = by - ay; val l = dx * dx + dy * dy
        val t = if (l > 0) (((x - ax) * dx + (y - ay) * dy) / l).coerceIn(0.0, 1.0) else 0.0
        val ex = ax + dx * t - x; val ey = ay + dy * t - y; return ex * ex + ey * ey
    }

    /** Whether a spot is inside an outline: a row of houses at an angle has its neighbours in its box, but not in it. */
    private fun inside(x: Int, y: Int, r: IntArray): Boolean {
        var odd = false; val n = r.size / 2; var j = n - 1
        for (i in 0 until n) {
            val ay = r[2 * i + 1]; val by = r[2 * j + 1]
            if ((ay > y) != (by > y) && x < (r[2 * j] - r[2 * i]).toDouble() * (y - ay) / (by - ay) + r[2 * i]) odd = !odd
            j = i
        }
        return odd
    }

    private fun want(ctx: Context, key: String, came: (String) -> Unit) {
        if (Net.offline) return
        synchronized(waiting) { val first = key !in waiting; val l = waiting.getOrPut(key) { HashSet() }; l += came; if (!first) return }
        val app = ctx.applicationContext; net.execute { fetch(app, key, 0) }
    }

    private fun fetch(ctx: Context, key: String, tries: Int) {
        val had = onDisk(ctx, key); val was = if (had.exists()) made(had) else -1L
        val ok = try { download(ctx, key); true } catch (e: Throwable) { false }
        // (a weak signal: again in a minute, then less and less often. After that the next piece of map asks again)
        if (!ok && tries < 5) { net.schedule({ fetch(ctx, key, tries + 1) }, 60L shl tries, TimeUnit.SECONDS); return }
        if (!ok) asked -= key
        val l = synchronized(waiting) { waiting.remove(key) } ?: return
        if (!ok || !fresh(was, made(onDisk(ctx, key)))) return
        // ([came] is given the zoom 9 file's name, also when it was one of the smaller ones)
        val k = key.split('/').map { it.toInt() }; val whole = if (k[0] == 9) key else "9/${k[1] shr 2}/${k[2] shr 2}"
        for (c in l) try { c(whole) } catch (e: Throwable) { }
    }

    private fun download(ctx: Context, key: String) {
        Net.check()
        get(key, File(dir(ctx), name(key)))
        // (the longest unused go first)
        val l = dir(ctx).listFiles()?.sortedByDescending { it.lastModified() } ?: return
        var n = 0L; for (o in l) { n += o.length(); if (n > KEEP) o.delete() }
    }

    private fun get(key: String, f: File) {
        f.parentFile?.mkdirs(); val part = File(f.path + ".part")
        val c = URL("$base/buildings/$key.bin").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 20_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            when (c.responseCode) {
                200 -> { c.inputStream.use { i -> part.outputStream().use { i.copyTo(it, 65536) } }; if (!whole(part, key)) throw IOException("cut short") }
                // (nothing for here. One had before is kept)
                404 -> { if (f.length() > 0) { f.setLastModified(System.currentTimeMillis()); return }; part.writeBytes(ByteArray(0)) }
                else -> throw IOException("HTTP ${c.responseCode}")
            }
            if (!part.renameTo(f)) throw IOException("not saved")
        } finally { c.disconnect(); part.delete() }
    }

    internal fun whole(f: File, key: String): Boolean {
        if (f.length() == SPLIT) return key.startsWith("9/") && f.readBytes().copyOf(4).contentEquals("HZB2".toByteArray())
        val size = head(key); if (f.length() < size) return false
        val b = ByteArray(size); RandomAccessFile(f, "r").use { it.readFully(b) }; val h = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        var n = size.toLong(); for (i in 0 until (size - 8) / 4) n += h.getInt(8 + 4 * i)
        return String(b, 0, 4, Charsets.US_ASCII) == "HZB1" && n == f.length()
    }

    // ---- with an offline area ----

    /** The squares of the map (zoom [z], "x/y") that an area's local roads are in. [tiles]: the router's own numbers for those (0.25 degrees). */
    internal fun squares(tiles: Collection<Int>, z: Int): Set<String> {
        val n = 1 shl z; val out = HashSet<String>()
        fun y(lat: Double): Int { val r = Math.toRadians(lat.coerceIn(-85.0, 85.0)); return ((1 - Math.log(Math.tan(r) + 1 / Math.cos(r)) / Math.PI) / 2 * n).toInt() }
        for (t in tiles) {
            val s = t / 1440 * 0.25 - 90; val w = t % 1440 * 0.25; val e = 1e-7
            for (a in ((w + e) / 360 * n).toInt()..((w + 0.25 - e) / 360 * n).toInt()) for (b in y(s + 0.25 - e)..y(s + e)) out += "$a/$b"
        }
        return out
    }

    /** The local roads' squares in a downloaded area's road file, from the names in it (nothing else of it is read). */
    internal fun tilesIn(tar: File): List<Int> {
        val out = ArrayList<Int>(); val h = ByteArray(512)
        RandomAccessFile(tar, "r").use { r ->
            var at = 0L
            while (at + 512 <= r.length()) {
                r.seek(at); r.readFully(h); if (h[0] == 0.toByte()) break
                fun text(o: Int, n: Int) = String(h, o, n, Charsets.US_ASCII).substringBefore('\u0000').trim()
                val m = LOCAL.find(text(0, 100)); if (m != null) out += m.groupValues[1].replace("/", "").toInt()
                at += 512 + (text(124, 12).toLong(8) + 511) / 512 * 512
            }
        }
        return out
    }
    private val LOCAL = Regex("(?:^|/)2/([0-9]{3}/[0-9]{3}/[0-9]{3})\\.gph$")

    /**
     * Brings the extra buildings for the area in [d] with its download. Only what isn't there yet; the area works without, so what can't
     * be had is left out (it is then fetched while driving there). Stopped by [progress] throwing, like the rest of the download.
     */
    fun download(d: File, progress: (String) -> Unit) {
        if (base.isBlank()) return
        val dir = File(d, FOLDER)
        val (all, size) = try {
            val tiles = tilesIn(File(d, "tiles.tar")); val here = mapOf("9" to squares(tiles, 9), "11" to squares(tiles, 11)); val l = LinkedHashMap<String, Long>()
            val c = URL("$base/buildings/index.gz").openConnection() as HttpURLConnection
            c.connectTimeout = 20_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            try {
                if (c.responseCode != 200) return
                GZIPInputStream(c.inputStream, 65536).bufferedReader().useLines { lines -> for (q in lines) { val k = q.substringBefore(' '); if (k.substringAfter('/') in here.getValue(k.substringBefore('/'))) l[k] = q.substringAfter(' ').toLong() } }
            } finally { c.disconnect() }
            l to l.values.sum()
        } catch (e: Exception) { return }
        if (all.isEmpty()) return
        val names = all.keys.mapTo(HashSet()) { name(it) }; dir.listFiles()?.forEach { if (it.name !in names) it.delete() }
        val todo = all.entries.filter { (k, n) -> File(dir, name(k)).length() != n }
        // (never the last of the storage: these are only for looks)
        if (todo.isEmpty() || d.usableSpace < todo.sumOf { it.value } + 500_000_000L) return
        val done = java.util.concurrent.atomic.AtomicLong(size - todo.sumOf { it.value }); val lost = java.util.concurrent.atomic.AtomicInteger(); val pool = Executors.newFixedThreadPool(4)
        try {
            for ((k, n) in todo) pool.execute {
                // (many in a row that fail: no signal, the rest is left)
                if (lost.get() < 12) { for (t in 0..2) try { get(k, File(dir, name(k))); lost.set(0); break } catch (e: Exception) { if (t == 2) lost.incrementAndGet() else Thread.sleep(2000L * (t + 1)) } }
                done.addAndGet(n)
            }
            pool.shutdown()
            while (true) {
                progress(L.t("Downloading {0}… {1} MB of {2} MB", L.t("3D buildings"), done.get() / 1_048_576, size / 1_048_576 + 1))
                if (pool.awaitTermination(1, TimeUnit.SECONDS)) break
            }
        } finally { pool.shutdownNow() }
    }
}
