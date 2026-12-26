package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * The lane data from the app's own storage (Cloudflare R2: BuildConfig.SEARCH_FILES, folder "lanes"), made by the "Build lane files"
 * workflow from OpenStreetMap: one file per country, in blocks about 11 km across, each packed on its own. Only the blocks round the map
 * are fetched (a part of the file), usually some tens of KB. Where it has nothing, [LaneLines] asks the free Overpass servers as before.
 * A downloaded area has its own ([LanePack]), used first and without a signal. Called on the lanes thread only.
 */
internal object LaneFiles {
    /** Lane squares along each side of a block. */
    const val N = 5
    class Area(val file: String, val a0: Int, val b0: Int, val a1: Int, val b1: Int) {
        fun has(a: Int, b: Int) = a in a0..a1 && b in b0..b1
    }
    class Index(val areas: List<Area>, val complete: Boolean)

    /** Where the files are (a test puts its own here). */
    internal var base = BuildConfig.SEARCH_FILES.trim().trimEnd('/')

    private const val DAY = 24 * 3600_000L
    private var index: Index? = null
    private var indexAt = 0L
    private var retryAt = 0L
    /** Where each block is in a country's file (start and length), for the last few countries used. */
    private val blocksOf = object : LinkedHashMap<String, Map<Long, LongArray>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<Long, LongArray>>?) = size > 6
    }

    fun blockOf(sq: IntArray) = intArrayOf(Math.floorDiv(sq[0], N), Math.floorDiv(sq[1], N))
    internal fun key(a: Int, b: Int) = a.toLong() * 100_000L + b

    fun parseIndex(text: String): Index {
        val j = JSONObject(text)
        if (j.optInt("format") != 1) throw IOException("a newer list")
        val l = j.getJSONArray("areas")
        return Index((0 until l.length()).mapNotNull { i ->
            val o = l.getJSONObject(i); val b = o.getJSONArray("box"); val f = o.getString("file")
            if (f.contains('/') || f.contains("..")) null else Area(f, b.getInt(0), b.getInt(1), b.getInt(2), b.getInt(3))
        }, j.optBoolean("complete"))
    }

    fun parseBlocks(text: String): Map<Long, LongArray> {
        val b = JSONObject(text).getJSONObject("blocks"); val out = HashMap<Long, LongArray>(b.length() * 2)
        for (k in b.keys()) { val p = k.split('_'); val v = b.getJSONArray(k); out[key(p[0].toInt(), p[1].toInt())] = longArrayOf(v.getLong(0), v.getLong(1)) }
        return out
    }

    /**
     * The roads of every block the squares [need] are in, with those blocks (numbered as in [blockOf]). A block the storage doesn't
     * have is left out, unless every country is there (then it really has no such roads). Throws when it can't be reached.
     */
    fun fetch(ctx: Context, need: List<IntArray>): Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>> {
        val blocks = need.map { blockOf(it).let { b -> b[0] to b[1] } }.toSet()
        val own = LanePack.read(ctx, blocks, Net.offline)
        val left = need.filter { val b = blockOf(it); (b[0] to b[1]) !in own.second }
        if (left.isEmpty() || base.isBlank()) return own
        fun and(more: Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>>) =
            if (own.second.isEmpty()) more else (own.first + more.first).distinctBy { it.id } to (own.second + more.second)
        return try { and(online(ctx, left)) } catch (e: Exception) {
            // (no signal: an area downloaded long ago still does)
            and(LanePack.read(ctx, blocks - own.second, true)).also { if (it.second.isEmpty()) throw e }
        }
    }

    private fun online(ctx: Context, need: List<IntArray>): Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>> {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < retryAt) throw IOException("lane files: waiting")
        return try { read(ctx, need, false) }
        catch (e: Gone) {
            // (the country's file was replaced by a newer one: the list is read again, once)
            index = null
            try { read(ctx, need, true) } catch (e2: Exception) { retryAt = now + 60_000L; throw e2 }
        }
        catch (e: Exception) { retryAt = now + 60_000L; throw e }
    }

    private class Gone : IOException("gone")

    private fun read(ctx: Context, need: List<IntArray>, fresh: Boolean): Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>> {
        val dir = File(ctx.cacheDir, "lanefiles").apply { mkdirs() }
        val ix = list(dir, fresh)
        val blocks = need.map { blockOf(it).let { b -> b[0] to b[1] } }.toSet()
        val ways = LinkedHashMap<Long, LaneShapes.Way>()
        val have = HashSet<Pair<Int, Int>>()
        for ((a, b) in blocks) {
            var found = false
            // (near a border a block is in both countries' files, each with its own side's roads)
            for (area in ix.areas) {
                if (!area.has(a, b)) continue
                val at = where(dir, area.file)[key(a, b)] ?: continue
                found = true
                val z = get("${area.file}.bin", at[0], at[1])
                val text = try { unzip(z) } catch (e: Exception) {
                    // (the piece doesn't fit the block list kept here: both are read afresh)
                    File(dir, "${area.file}.idx").delete(); blocksOf.remove(area.file); throw Gone()
                }
                for (w in LaneShapes.load(text)) ways[w.id] = w
            }
            if (found || ix.complete) have += a to b
        }
        return ways.values.toList() to have
    }

    private fun list(dir: File, fresh: Boolean): Index {
        val wall = System.currentTimeMillis()
        index?.let { if (!fresh && wall - indexAt in 0..DAY) return it }
        val f = File(dir, "index.json")
        if (!fresh && f.exists() && wall - f.lastModified() in 0..DAY) try { return parseIndex(f.readText()).also { index = it; indexAt = f.lastModified() } } catch (e: Exception) { }
        val text = try { String(get("index.json", 0L, -1L), Charsets.UTF_8) } catch (e: Exception) {
            // (no list just now: an older one still does)
            if (!fresh && f.exists()) return parseIndex(f.readText()).also { index = it; indexAt = wall - DAY + 600_000L }
            throw e
        }
        val ix = parseIndex(text)
        f.writeText(text); index = ix; indexAt = wall
        // (the block lists of files no longer in use)
        val keep = ix.areas.map { it.file + ".idx" }.toHashSet()
        dir.listFiles()?.forEach { if (it.name.endsWith(".idx") && it.name !in keep) it.delete() }
        return ix
    }

    private fun where(dir: File, file: String): Map<Long, LongArray> {
        blocksOf[file]?.let { return it }
        val f = File(dir, "$file.idx")
        if (f.exists()) try { return parseBlocks(unzip(f.readBytes())).also { blocksOf[file] = it } } catch (e: Exception) { f.delete() }
        val z = get("$file.idx", 0L, -1L)
        val m = parseBlocks(unzip(z))
        f.writeBytes(z); blocksOf[file] = m
        return m
    }

    private fun unzip(z: ByteArray) = GZIPInputStream(z.inputStream()).bufferedReader().use { it.readText() }

    /** A file from the "lanes" folder, or [len] bytes of it from [from] ([len] below 0: all of it). */
    internal fun get(name: String, from: Long, len: Long): ByteArray {
        Net.check()
        if (len > 12_000_000L) throw IOException("too large")
        val c = URL("$base/lanes/$name").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 6000; c.readTimeout = 12000
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            // (as it is: a packed copy of part of a packed file would come out wrong)
            c.setRequestProperty("Accept-Encoding", "identity")
            if (len >= 0) c.setRequestProperty("Range", "bytes=$from-${from + len - 1}")
            val code = c.responseCode
            if (code == 404 && name != "index.json") throw Gone()
            if (code != (if (len >= 0) 206 else 200)) throw IOException("HTTP $code")
            val out = java.io.ByteArrayOutputStream(if (len > 0) len.toInt() else 65536)
            c.inputStream.use { i -> val b = ByteArray(16384); while (true) { val n = i.read(b); if (n < 0) break; out.write(b, 0, n); if (out.size() > 12_000_000) throw IOException("too large") } }
            if (len >= 0 && out.size().toLong() != len) throw IOException("cut short")
            return out.toByteArray()
        } finally { c.disconnect() }
    }
}
