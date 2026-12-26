package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * The lane data of a downloaded area, so lane guidance and the lanes on the map work there without a signal: the area's blocks out of
 * [LaneFiles]' country files, in one file beside its map ([NAME]). The file: "HZL1", the length of the list and the list itself (packed
 * JSON: where each block's pieces are, counted from the end of the list), then the pieces as they are in the country files.
 */
internal object LanePack {
    const val NAME = "lanes.hzl"
    private const val GAP = 65_536L         // (blocks this near in a country's file are fetched in one go)
    private const val RUN = 4_000_000L
    private const val DAY = 86_400_000L

    /** A piece of a country's file: the block it is, its place there and, in the area's own file, [to]. */
    class Bit(val block: Long, val from: Long, val len: Long) { var to = 0L }

    private class Listed(val at: Long, val made: Long, val base: Long, val blocks: Map<Long, LongArray>)
    private val lists = HashMap<String, Listed>()

    /** The blocks (0.1 x 0.15 degrees) an area's local roads are in. [tiles]: the router's own numbers for those (0.25 degrees). */
    fun blocks(tiles: Collection<Int>): Set<Pair<Int, Int>> {
        val out = HashSet<Pair<Int, Int>>(); val e = 1e-7
        fun f(v: Double) = Math.floor(v).toInt()
        for (t in tiles) {
            val s = t / 1440 * 0.25 - 90; val w = t % 1440 * 0.25 - 180
            for (a in f((s + e) / 0.1)..f((s + 0.25 - e) / 0.1)) for (b in f((w + e) / 0.15)..f((w + 0.25 - e) / 0.15)) out += a to b
        }
        return out
    }

    /** [bits] of one file, in order, as runs to fetch in one go each. */
    fun runs(bits: List<Bit>): List<List<Bit>> {
        val out = ArrayList<ArrayList<Bit>>()
        for (b in bits.sortedBy { it.from }) {
            val l = out.lastOrNull()
            if (l != null && b.from - (l.last().from + l.last().len) in 0..GAP && b.from + b.len - l[0].from <= RUN) l += b else out += arrayListOf(b)
        }
        return out
    }

    /** The start of an area's file: its [blocks], each with its pieces (place, length), those with none being places without such roads. */
    fun head(blocks: Map<Long, List<Bit>>, made: Long, from: String): ByteArray {
        val j = JSONObject().put("format", 1).put("made", made).put("from", from)
        val o = JSONObject()
        for ((k, l) in blocks) o.put(k.toString(), JSONArray().also { a -> l.forEach { a.put(it.to); a.put(it.len) } })
        val z = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(j.put("blocks", o).toString().toByteArray()) } }.toByteArray()
        return ByteBuffer.allocate(8 + z.size).put("HZL1".toByteArray()).putInt(z.size).put(z).array()
    }

    private fun listOf(f: File): Pair<JSONObject, Long>? = try {
        RandomAccessFile(f, "r").use { r ->
            val h = ByteArray(8); r.readFully(h)
            val n = ByteBuffer.wrap(h).getInt(4)
            if (String(h, 0, 4, Charsets.US_ASCII) != "HZL1" || n !in 1..20_000_000) null
            else { val z = ByteArray(n); r.readFully(z); JSONObject(GZIPInputStream(z.inputStream()).bufferedReader().use { it.readText() }) to 8L + n }
        }
    } catch (e: Exception) { null }

    private fun listed(f: File): Listed? {
        val at = f.lastModified(); if (at == 0L) return null
        lists[f.path]?.let { if (it.at == at) return it }
        val (j, base) = listOf(f) ?: return null
        val o = j.getJSONObject("blocks"); val m = HashMap<Long, LongArray>(o.length() * 2)
        for (k in o.keys()) { val a = o.getJSONArray(k); m[k.toLong()] = LongArray(a.length()) { a.getLong(it) } }
        if (lists.size > 2) lists.clear()
        return Listed(at, j.optLong("made"), base, m).also { lists[f.path] = it }
    }

    /** The roads of those of the blocks [need] that the area's file [f] has, with those blocks. On the lanes thread only. */
    fun read(f: File, need: Collection<Pair<Int, Int>>): Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>> {
        val ix = listed(f) ?: return emptyList<LaneShapes.Way>() to emptySet()
        val ways = LinkedHashMap<Long, LaneShapes.Way>(); val have = HashSet<Pair<Int, Int>>()
        RandomAccessFile(f, "r").use { r ->
            for (b in need) {
                val at = ix.blocks[LaneFiles.key(b.first, b.second)] ?: continue
                for (i in 0 until at.size / 2) {
                    val z = ByteArray(at[2 * i + 1].toInt()); r.seek(ix.base + at[2 * i]); r.readFully(z)
                    for (w in LaneShapes.load(GZIPInputStream(z.inputStream()).bufferedReader().use { it.readText() })) ways[w.id] = w
                }
                have += b
            }
        }
        return ways.values.toList() to have
    }

    /** The same from every downloaded area. [old]: also from one downloaded over three months ago (newer ones are fetched when there's a signal). */
    fun read(ctx: Context, need: Collection<Pair<Int, Int>>, old: Boolean): Pair<List<LaneShapes.Way>, Set<Pair<Int, Int>>> {
        val ways = LinkedHashMap<Long, LaneShapes.Way>(); val have = HashSet<Pair<Int, Int>>(); val now = System.currentTimeMillis()
        for (id in OfflineRouter.installedIds(ctx)) {
            val left = need.filter { it !in have }; if (left.isEmpty()) break
            val f = File(OfflineRouter.packDir(ctx, id), NAME)
            try {
                if (!old && now - (listed(f)?.made ?: continue) > 90 * DAY) continue
                val got = read(f, left); have += got.second; for (w in got.first) ways[w.id] = w
            } catch (e: Exception) { lists.remove(f.path) }
        }
        return ways.values.toList() to have
    }

    /**
     * Brings the lanes for the area in [d] with its download. The area works without, so when they can't be had they are left out (they
     * are then fetched while driving there). Stopped by [progress] throwing, like the rest of the download.
     */
    fun download(d: File, progress: (String) -> Unit) {
        if (LaneFiles.base.isBlank()) return
        val dst = File(d, NAME); val part = File(d, "$NAME.part")
        var saying = false
        fun say(done: Long, all: Long) { saying = true; progress(L.t("Downloading {0}… {1} MB of {2} MB", L.t("Lanes on the map"), done / 1_048_576, all / 1_048_576 + 1)); saying = false }
        try {
            val ix = LaneFiles.parseIndex(String(again { LaneFiles.get("index.json", 0L, -1L) }))
            val want = blocks(ExtraBuildings.tilesIn(File(d, "tiles.tar")))
            if (want.isEmpty()) return
            val all = LinkedHashMap<Long, ArrayList<Bit>>()
            if (ix.complete) for (b in want) all[LaneFiles.key(b.first, b.second)] = ArrayList()
            val files = ArrayList<Pair<String, List<Bit>>>()
            for (area in ix.areas) {
                val here = want.filter { area.has(it.first, it.second) }; if (here.isEmpty()) continue
                val at = LaneFiles.parseBlocks(GZIPInputStream(again { LaneFiles.get("${area.file}.idx", 0L, -1L) }.inputStream()).bufferedReader().use { it.readText() })
                val bits = here.mapNotNull { b -> val k = LaneFiles.key(b.first, b.second); at[k]?.let { Bit(k, it[0], it[1]) } }.sortedBy { it.from }
                if (bits.isEmpty()) continue
                files += area.file to bits
                for (b in bits) all.getOrPut(b.block) { ArrayList() } += b
            }
            if (files.isEmpty()) return
            val from = files.joinToString(",") { it.first } + "/" + want.size
            // (this very one is here already)
            if (dst.exists() && listOf(dst)?.first?.optString("from") == from) return
            var size = 0L; for ((_, l) in files) for (b in l) { b.to = size; size += b.len }
            // (never the last of the storage)
            if (d.usableSpace < size + 500_000_000L) return
            var done = 0L
            part.outputStream().buffered(65536).use { o ->
                o.write(head(all, System.currentTimeMillis(), from))
                for ((file, l) in files) for (run in runs(l)) {
                    say(done, size)
                    val s = run[0].from; val z = again { LaneFiles.get("$file.bin", s, run.last().from + run.last().len - s) }
                    for (b in run) { o.write(z, (b.from - s).toInt(), b.len.toInt()); done += b.len }
                }
            }
            if (!part.renameTo(dst)) throw IOException("not saved")
        } catch (e: Exception) { if (saying || e is InterruptedException) throw e } finally { part.delete() }
    }

    private fun again(get: () -> ByteArray): ByteArray {
        for (t in 0..1) try { return get() } catch (e: InterruptedException) { throw e } catch (e: Exception) { Thread.sleep(2000L * (t + 1)) }
        return get()
    }
}
