package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Trees and well-known landmarks from OpenStreetMap, for the 3D scenery on the app's own OpenStreetMap map: single mapped trees
 * (natural=tree) and buildings or towers that have a Wikidata entry (cathedrals, churches, castles, towers, lighthouses).
 *
 * Fetched the same way as [OsmLamps]: squares of about 2 km, one at a time in the background, kept for a month on the unit and
 * never while offline. A square that couldn't be fetched is tried again after a few minutes.
 */
object OsmScenery {
    const val TOWER = 0; const val SPIRE = 1; const val CASTLE = 2

    /** A square's trees as lat, lon pairs, and its landmarks as lat, lon, kind, height in metres (0 if unknown). */
    class Area(val trees: DoubleArray, val landmarks: List<DoubleArray>)

    private const val T = 0.02
    private const val KEEP_MS = 30L * 86_400_000L

    private val mem = android.util.LruCache<String, Area>(12)
    private val failedAt = HashMap<String, Long>()
    private val queueLock = Any()
    private class Fetch(val i: Int, val j: Int, val key: String, val callbacks: MutableList<() -> Unit>)
    private val queued = java.util.ArrayDeque<Fetch>()
    private val pending = HashMap<String, Fetch>()
    private var busy = false
    private val exec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "osm-scenery").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    private fun key(i: Int, j: Int) = "${i}_$j"

    /** The squares covering the box that are already to hand; a missing one is fetched in the background and [ready] called when it is. */
    fun around(ctx: Context, south: Double, west: Double, north: Double, east: Double, ready: () -> Unit): List<Area> {
        val out = ArrayList<Area>()
        val i0 = Math.floor(south / T).toInt(); val i1 = Math.floor(north / T).toInt()
        val j0 = Math.floor(west / T).toInt(); val j1 = Math.floor(east / T).toInt()
        for (i in i0..i1) for (j in j0..j1) {
            val a = mem.get(key(i, j))
            if (a != null) { out += a; continue }
            fetch(ctx, i, j, ready)
        }
        return out
    }

    private fun fetch(ctx: Context, i: Int, j: Int, ready: () -> Unit) {
        val k = key(i, j)
        var startWorker = false
        synchronized(queueLock) {
            if (mem.get(k) != null) return
            val failed = failedAt[k]
            if (failed != null && System.currentTimeMillis() - failed < 5 * 60_000L) return
            val existing = pending[k]
            if (existing != null) { existing.callbacks += ready; return }
            val task = Fetch(i, j, k, mutableListOf(ready))
            pending[k] = task
            queued.addLast(task)
            if (!busy) { busy = true; startWorker = true }
        }
        if (startWorker) runNext(ctx)
    }

    private fun runNext(ctx: Context) {
        val task = synchronized(queueLock) {
            if (queued.isEmpty()) { busy = false; return }
            queued.removeFirst()
        }
        try {
            exec.execute {
                var area: Area? = null
                try {
                    area = fromDisk(ctx, task.key) ?: (if (Net.offline) null else download(ctx, task.i, task.j, task.key))
                } catch (e: Throwable) { }
                val callbacks = synchronized(queueLock) {
                    if (area != null) mem.put(task.key, area!!) else failedAt[task.key] = System.currentTimeMillis()
                    pending.remove(task.key)
                    task.callbacks.toList()
                }
                if (area != null) callbacks.forEach { cb -> try { cb() } catch (e: Throwable) { } }
                runNext(ctx)
            }
        } catch (e: Throwable) {
            synchronized(queueLock) { failedAt[task.key] = System.currentTimeMillis(); pending.remove(task.key) }
            runNext(ctx)
        }
    }

    private fun file(ctx: Context, k: String) = File(File(ctx.cacheDir, "osmscenery").apply { mkdirs() }, "$k.json")

    private fun fromDisk(ctx: Context, k: String): Area? {
        val f = file(ctx, k)
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > KEEP_MS) return null
        return try { parse(JSONObject(f.readText())) } catch (e: Exception) { null }
    }

    private fun download(ctx: Context, i: Int, j: Int, k: String): Area? {
        val s = i * T; val w = j * T; val n = s + T; val e = w + T
        val bb = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", s, w, n, e)
        val q = "[out:json][timeout:25];node[\"natural\"=\"tree\"]($bb)->.t;" +
            "(nwr[\"wikidata\"][\"building\"~\"^(cathedral|church|chapel|castle)$\"]($bb);" +
            "nwr[\"wikidata\"][\"historic\"~\"^(castle|fort)$\"]($bb);" +
            "nwr[\"wikidata\"][\"man_made\"~\"^(tower|lighthouse|clock_tower)$\"]($bb););->.l;" +
            ".t out skel qt;.l out tags center qt;"
        val els = Overpass.query(q, connectMs = 10000, readMs = 30000, tries = 2)
        val trees = JSONArray(); val lms = JSONArray()
        for (x in 0 until els.length()) {
            val o = els.optJSONObject(x) ?: continue
            val tags = o.optJSONObject("tags")
            if (tags == null) {
                if (o.optString("type") == "node") trees.put(round(o.optDouble("lat"))).put(round(o.optDouble("lon")))
                continue
            }
            val c = o.optJSONObject("center")
            val lat = if (c != null) c.optDouble("lat") else o.optDouble("lat")
            val lon = if (c != null) c.optDouble("lon") else o.optDouble("lon")
            if (lat.isNaN() || lon.isNaN()) continue
            val kind = kindOf(tags) ?: continue
            val h = tags.optString("height").trim().removeSuffix("m").trim().toDoubleOrNull() ?: 0.0
            // (a way and its relation can both be tagged: one model is enough)
            var dup = false
            for (y in 0 until lms.length()) {
                val p = lms.optJSONArray(y) ?: continue
                if (p.optInt(2) == kind && Math.abs(p.optDouble(0) - lat) < 0.0004 && Math.abs(p.optDouble(1) - lon) < 0.0006) { dup = true; break }
            }
            if (!dup) lms.put(JSONArray().put(round(lat)).put(round(lon)).put(kind).put(h))
        }
        val got = JSONObject().put("t", trees).put("l", lms)
        try { file(ctx, k).writeText(got.toString()) } catch (e: Exception) { }
        return parse(got)
    }

    private fun kindOf(t: JSONObject): Int? {
        val b = t.optString("building"); val hi = t.optString("historic"); val mm = t.optString("man_made")
        return when {
            hi == "castle" || hi == "fort" || b == "castle" -> CASTLE
            b == "cathedral" || b == "church" || b == "chapel" -> SPIRE
            mm == "tower" || mm == "lighthouse" || mm == "clock_tower" -> TOWER
            else -> null
        }
    }

    private fun round(v: Double) = Math.round(v * 1e5) / 1e5

    private fun parse(j: JSONObject): Area {
        val t = j.optJSONArray("t") ?: JSONArray()
        val trees = DoubleArray(t.length() / 2 * 2) { t.optDouble(it) }
        val l = j.optJSONArray("l") ?: JSONArray()
        val lms = (0 until l.length()).mapNotNull { x ->
            val a = l.optJSONArray(x) ?: return@mapNotNull null
            doubleArrayOf(a.optDouble(0), a.optDouble(1), a.optDouble(2), a.optDouble(3))
        }
        return Area(trees, lms)
    }
}
