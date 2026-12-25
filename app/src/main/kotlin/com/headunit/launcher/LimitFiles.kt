package com.headunit.launcher

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The roads round you with their speed limits, with nothing downloaded: each downloadable area has a limits file (limits.bin, see
 * [OfflineLimits]) made of squares about 1.5 km across, and only the squares round you and ahead are fetched from it, a few KB each.
 * They're kept on the device, so the same road shows the same limit every time, with no signal too. It took a request to
 * OpenStreetMap's free, busy servers every few hundred metres before, so a new limit could come a minute late, or not at all.
 * assets/limitareas.txt (.github/scripts/limits/areas.py) says which area covers where.
 */
internal object LimitFiles {
    /** Where the files are (a test puts its own here). */
    internal var base: (String) -> String = { "$COUNTRY_RELEASES/pack-$it/limits.bin" }

    /** A test reads its own files with this. */
    internal var reader: ((String, Long, Int) -> Pair<ByteArray, String>)? = null

    /** An area: its zoom-9 squares, as runs (first and last), in order. */
    class Area(val id: String, val from: IntArray, val to: IntArray) {
        fun has(k: Int): Boolean { val i = java.util.Arrays.binarySearch(from, k); return i >= 0 || (-i - 2).let { it >= 0 && k <= to[it] } }
    }
    private class Index(val tag: String, val keys: IntArray, val offs: IntArray, val lens: IntArray, val dataStart: Long)

    private const val DAY = 24 * 3600_000L
    private const val Z = 1 shl 14
    @Volatile private var areas: List<Area>? = null
    private val indexes = object : LinkedHashMap<String, Index>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Index>?) = size > 4
    }
    private val tiles = object : LinkedHashMap<String, List<Overpass.Way>>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Overpass.Way>>?) = size > 32
    }
    /** Where GitHub sent the last request for each area's file (it hands out an address that works for a while). */
    private val sentTo = java.util.concurrent.ConcurrentHashMap<String, Pair<String, Long>>()
    @Volatile private var retryAt = 0L
    @Volatile private var fails = 0
    private val ahead by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "limits-ahead").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }
    @Volatile private var pruned = false
    private val aheadBusy = java.util.concurrent.atomic.AtomicBoolean(false)

    fun parseAreas(text: String): List<Area> = text.lineSequence().filter { it.isNotBlank() }.map { line ->
        val p = line.trim().split(' ')
        val f = IntArray(p.size - 1); val t = IntArray(p.size - 1); var last = 0
        for (i in 1 until p.size) {
            val q = p[i].split('+')
            f[i - 1] = last + q[0].toInt(36); t[i - 1] = f[i - 1] + (if (q.size > 1) q[1].toInt(36) else 0); last = t[i - 1]
        }
        Area(p[0], f, t)
    }.toList()

    private fun areas(ctx: Context): List<Area> = areas ?: synchronized(this) {
        areas ?: parseAreas(ctx.assets.open("limitareas.txt").bufferedReader().use { it.readText() }).also { areas = it }
    }

    /**
     * Every road within about 250 m of [p], or null when that isn't known (no area covers it, or it can't be reached just now). With a
     * [heading] (0 or more) the next few kilometres that way are fetched in the background, so they're here before you are.
     */
    fun waysNear(ctx: Context, p: LL, heading: Double = -1.0): List<Overpass.Way>? {
        val out = try { near(ctx, p, 250.0) } catch (e: Exception) { null }
        if (out != null && heading >= 0 && aheadBusy.compareAndSet(false, true)) try {
            ahead.execute {
                try {
                    if (!pruned) { pruned = true; prune(File(ctx.cacheDir, "limitfiles")) }
                    for (m in intArrayOf(1200, 2400, 3600)) near(ctx, Furniture.offset(p, heading, m.toDouble()), 500.0)
                } catch (e: Exception) { } finally { aheadBusy.set(false) }
            }
        } catch (e: Exception) { aheadBusy.set(false) }
        return out
    }

    private fun near(ctx: Context, p: LL, metres: Double) = near(File(ctx.cacheDir, "limitfiles"), areas(ctx), p, metres)

    internal fun near(dir: File, list: List<Area>, p: LL, metres: Double): List<Overpass.Way>? {
        val dLat = metres / 111320.0
        val dLon = metres / (111320.0 * Math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2))
        val x0 = OfflineLimits.tileX(p.lon - dLon, Z); val x1 = OfflineLimits.tileX(p.lon + dLon, Z)
        val y0 = OfflineLimits.tileY(p.lat + dLat, Z); val y1 = OfflineLimits.tileY(p.lat - dLat, Z)
        val here = (OfflineLimits.tileY(p.lat, Z) shr 5) * 512 + (OfflineLimits.tileX(p.lon, Z) shr 5)
        val use = list.filter { it.has(here) }.take(4)
        if (use.isEmpty()) return null
        val seen = HashSet<Long>(); val out = ArrayList<Overpass.Way>(); var known = false
        for (a in use) {
            val ix = index(dir, a.id)
            for (y in y0..y1) for (x in x0..x1) {
                val i = java.util.Arrays.binarySearch(ix.keys, y * Z + x)
                if (i < 0) continue
                known = true
                for (w in tile(dir, a.id, ix, i)) {
                    val b = w.box
                    if (b[2] < p.lat - dLat || b[0] > p.lat + dLat || b[3] < p.lon - dLon || b[1] > p.lon + dLon) continue
                    if (w.id == 0L || seen.add(w.id)) out += w
                }
            }
        }
        return if (known) out else null
    }

    private val listLock = Any()
    private fun index(dir: File, id: String): Index = synchronized(indexes) { indexes[id] } ?: synchronized(listLock) { load(dir, id) }

    /** (one at a time, so two threads never fetch and write the same list) */
    private fun load(dir: File, id: String): Index {
        val f = File(dir, "$id.idx")
        synchronized(indexes) { indexes[id] }?.let { return it }
        val wall = System.currentTimeMillis()
        val kept = if (f.exists()) try { read(f) } catch (e: Exception) { f.delete(); null } else null
        // (the files are made again every few weeks: looked at once a week, and used as it is when that can't be done)
        if (kept != null && wall - f.lastModified() !in 0..7 * DAY) {
            val now = try { get(id, 0, 12).second } catch (e: IOException) { kept.tag }
            if (now == kept.tag) f.setLastModified(wall) else { forget(dir, id); return load(dir, id) }
        }
        if (kept != null) { synchronized(indexes) { indexes[id] = kept }; return kept }
        val (head, tag) = get(id, 0, 12)
        val bb = java.nio.ByteBuffer.wrap(head)
        if (bb.int != 0x484E4C31 || bb.int != 14) throw IOException("not a limits file")      // "HNL1"
        val n = bb.int
        if (n !in 1..400_000) throw IOException("too large")
        val (list, tag2) = get(id, 12, n * 12)
        if (tag2 != tag) throw IOException("changed meanwhile")
        dir.mkdirs()
        val part = File(dir, "$id.part")
        java.io.DataOutputStream(part.outputStream().buffered()).use { o -> o.writeUTF(tag); o.writeInt(n); o.write(list) }
        f.delete(); part.renameTo(f)
        return read(f).also { synchronized(indexes) { indexes[id] = it } }
    }

    private fun read(f: File): Index = java.io.DataInputStream(f.inputStream().buffered()).use { s ->
        val tag = s.readUTF(); val n = s.readInt()
        val b = ByteArray(n * 12); s.readFully(b)
        val bb = java.nio.ByteBuffer.wrap(b).asIntBuffer()
        val k = IntArray(n); val o = IntArray(n); val l = IntArray(n)
        for (i in 0 until n) { k[i] = bb.get(); o[i] = bb.get(); l[i] = bb.get() }
        Index(tag, k, o, l, 12L + n * 12L)
    }

    private fun tile(dir: File, id: String, ix: Index, i: Int): List<Overpass.Way> {
        val name = "$id-${ix.keys[i]}"
        synchronized(tiles) { tiles[name] }?.let { return it }
        val f = File(dir, "$name.z")
        var list = if (f.exists()) try { OfflineLimits.unpack(f.readBytes()) } catch (e: Exception) { f.delete(); null } else null
        if (list == null) {
            val (z, tag) = get(id, ix.dataStart + (ix.offs[i].toLong() and 0xffffffffL), ix.lens[i])
            if (tag != ix.tag) { forget(dir, id); throw IOException("a newer file") }
            list = OfflineLimits.unpack(z)
            val part = File(dir, "$name.${Thread.currentThread().id}.part")
            try { part.writeBytes(z); part.renameTo(f) } catch (e: Exception) { part.delete() }
        }
        synchronized(tiles) { tiles[name] = list }
        return list
    }

    /** Drops everything kept of an area whose file has been made again. */
    internal fun forget(dir: File, id: String) {
        synchronized(indexes) { indexes.remove(id) }
        synchronized(tiles) { tiles.keys.removeAll { it.startsWith("$id-") } }
        dir.listFiles()?.forEach { f -> if (f.name == "$id.idx" || (f.name.startsWith("$id-") && f.name.removePrefix("$id-").substringBefore('.').all(Char::isDigit))) f.delete() }
    }

    /** Keeps the squares to about 60 MB: the ones fetched longest ago go first. */
    private fun prune(dir: File) {
        val l = dir.listFiles()?.filter { it.name.endsWith(".z") } ?: return
        var sum = l.sumOf { it.length() }
        if (sum < 60_000_000L) return
        for (f in l.sortedBy { it.lastModified() }) { if (sum < 40_000_000L) return; sum -= f.length(); f.delete() }
    }

    /** [len] bytes of an area's file from [from], and the file's mark (another one after it has been made again). */
    private fun get(id: String, from: Long, len: Int): Pair<ByteArray, String> {
        reader?.let { return it(id, from, len) }
        Net.check()
        if (len !in 1..6_000_000) throw IOException("too large")
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < retryAt) throw IOException("limit files: waiting")
        try {
            val r = sentTo[id]?.takeIf { now - it.second < 240_000L }?.let { try { ask(id, it.first, from, len) } catch (e: IOException) { sentTo.remove(id); null } }
                ?: ask(id, base(id), from, len)
            fails = 0
            return r
        } catch (e: IOException) {
            // (10 s, 20 s, 40 s … up to 5 minutes; OpenStreetMap is asked meanwhile, as before)
            fails++
            retryAt = android.os.SystemClock.elapsedRealtime() + minOf(300_000L, 10_000L shl minOf(fails - 1, 5))
            throw e
        }
    }

    private fun ask(id: String, first: String, from: Long, len: Int): Pair<ByteArray, String> {
        var url = first
        repeat(4) {
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 5000; c.readTimeout = 8000
                c.setRequestProperty("User-Agent", "HorizonNav/1.0")
                c.setRequestProperty("Accept-Encoding", "identity")
                c.setRequestProperty("Range", "bytes=$from-${from + len - 1}")
                val code = c.responseCode
                if (code in 301..308) { url = URL(URL(url), c.getHeaderField("Location") ?: throw IOException("moved")).toString(); return@repeat }
                if (code != 206) throw IOException("HTTP $code")
                val b = ByteArray(len); var n = 0
                c.inputStream.use { s -> while (n < len) { val k = s.read(b, n, len - n); if (k < 0) break; n += k } }
                if (n != len) throw IOException("cut short")
                if (url != first) sentTo[id] = url to android.os.SystemClock.elapsedRealtime()
                return b to (c.getHeaderField("ETag") ?: "")
            } finally { c.disconnect() }
        }
        throw IOException("sent round in circles")
    }
}
