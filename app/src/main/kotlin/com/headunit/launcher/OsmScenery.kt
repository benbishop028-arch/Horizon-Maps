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
        return try { JSONObject(f.readText()).let { if (it.optInt("v") >= 2) parse(it) else null } } catch (e: Exception) { null }
    }

    private fun download(ctx: Context, i: Int, j: Int, k: String): Area? {
        val s = i * T; val w = j * T; val n = s + T; val e = w + T
        val bb = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", s, w, n, e)
        val q = "[out:json][timeout:25];node[\"natural\"=\"tree\"]($bb)->.t;" +
            "(nwr[\"wikidata\"][\"building\"~\"^(cathedral|church|chapel|castle)$\"]($bb);" +
            "nwr[\"wikidata\"][\"historic\"~\"^(castle|fort)$\"]($bb);" +
            "nwr[\"wikidata\"][\"man_made\"~\"^(tower|lighthouse|clock_tower)$\"]($bb);)->.l;" +
            "(nwr[\"natural\"~\"^(wood|scrub)$\"]($bb);nwr[\"landuse\"=\"forest\"]($bb);nwr[\"leisure\"~\"^(park|garden|nature_reserve|common)$\"]($bb);)->.w;" +
            ".t out skel qt;.l out tags center qt;.w out tags geom qt;"
        val els = Overpass.query(q, connectMs = 10000, readMs = 30000, tries = 2)
        val trees = JSONArray(); val lms = JSONArray()
        var scattered = 0
        for (x in 0 until els.length()) {
            val o = els.optJSONObject(x) ?: continue
            val tags = o.optJSONObject("tags")
            // woods, scrub and parks: trees spread over the inside of the area (single trees are rarely mapped in a park)
            val geom = o.optJSONArray("geometry")
            if (tags != null && geom != null && o.optString("type") == "way") {
                if (scattered < MAX_SCATTER) scattered += scatter(listOf(geom), emptyList(), tags, trees)
                continue
            }
            // (a park or wood drawn as several pieces: its closed outer rings, minus any closed inner rings)
            val members = o.optJSONArray("members")
            if (tags != null && members != null && o.optString("type") == "relation") {
                val outers = ArrayList<JSONArray>(); val inners = ArrayList<JSONArray>()
                for (y in 0 until members.length()) {
                    val mm = members.optJSONObject(y) ?: continue
                    val g = mm.optJSONArray("geometry") ?: continue
                    if (mm.optString("role") == "inner") inners += g else outers += g
                }
                if (scattered < MAX_SCATTER) for (ring in outers) scattered += scatter(listOf(ring), inners, tags, trees)
                continue
            }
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
        val got = JSONObject().put("v", 2).put("t", trees).put("l", lms)
        // (an empty answer isn't kept on the unit: it may be a busy server, and would otherwise hide the trees for a month)
        if (trees.length() > 0 || lms.length() > 0) try { file(ctx, k).writeText(got.toString()) } catch (e: Exception) { }
        return parse(got)
    }

    private const val MAX_SCATTER = 4000

    /** Puts trees on a loose grid inside the closed way [geom] (lat, lon points) into [out]; returns how many. Thicker in woods than in parks. */
    private fun scatter(rings: List<JSONArray>, holes: List<JSONArray>, tags: JSONObject, out: JSONArray): Int {
        val geom = rings[0]
        val n = geom.length()
        if (n < 4) return 0
        val la = DoubleArray(n); val lo = DoubleArray(n)
        for (i in 0 until n) { val p = geom.optJSONObject(i) ?: return 0; la[i] = p.optDouble("lat"); lo[i] = p.optDouble("lon") }
        if (Math.abs(la[0] - la[n - 1]) > 1e-7 || Math.abs(lo[0] - lo[n - 1]) > 1e-7) return 0
        // closed inner rings (clearings, ponds) as arrays, to keep trees out of them
        val holeLa = ArrayList<DoubleArray>(); val holeLo = ArrayList<DoubleArray>()
        for (h in holes) {
            val m = h.length()
            if (m < 4) continue
            val a = DoubleArray(m); val b = DoubleArray(m)
            var ok = true
            for (i in 0 until m) { val p = h.optJSONObject(i); if (p == null) { ok = false; break }; a[i] = p.optDouble("lat"); b[i] = p.optDouble("lon") }
            if (ok && Math.abs(a[0] - a[m - 1]) < 1e-7 && Math.abs(b[0] - b[m - 1]) < 1e-7) { holeLa += a; holeLo += b }
        }
        val wood = tags.optString("natural") == "wood" || tags.optString("landuse") == "forest"
        val spacing = if (wood) 10.0 else if (tags.optString("natural") == "scrub") 16.0 else 22.0
        var minLa = la[0]; var maxLa = la[0]; var minLo = lo[0]; var maxLo = lo[0]
        for (i in 1 until n) { minLa = Math.min(minLa, la[i]); maxLa = Math.max(maxLa, la[i]); minLo = Math.min(minLo, lo[i]); maxLo = Math.max(maxLo, lo[i]) }
        val dLa = spacing / 111320.0; val dLo = spacing / (111320.0 * Math.cos(Math.toRadians((minLa + maxLa) / 2)))
        var count = 0
        var r = 0
        var y = minLa + dLa / 2
        while (y < maxLa && count < 1500) {
            var c = 0
            var x = minLo + dLo / 2
            while (x < maxLo && count < 1500) {
                // a repeatable wobble, so the trees don't stand in rows
                val h = ((r * 73856093L) xor (c * 19349663L)) and 0xFFFF
                val ty = y + ((h and 0xFF) / 255.0 - 0.5) * dLa * 0.8
                val tx = x + (((h shr 8) and 0xFF) / 255.0 - 0.5) * dLo * 0.8
                if (inside(ty, tx, la, lo) && holeLa.indices.none { inside(ty, tx, holeLa[it], holeLo[it]) }) { out.put(round(ty)).put(round(tx)); count++ }
                x += dLo; c++
            }
            y += dLa; r++
        }
        return count
    }

    private fun inside(y: Double, x: Double, la: DoubleArray, lo: DoubleArray): Boolean {
        var ins = false
        var j = la.size - 1
        for (i in la.indices) {
            if ((la[i] > y) != (la[j] > y) && x < (lo[j] - lo[i]) * (y - la[i]) / (la[j] - la[i]) + lo[i]) ins = !ins
            j = i
        }
        return ins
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
