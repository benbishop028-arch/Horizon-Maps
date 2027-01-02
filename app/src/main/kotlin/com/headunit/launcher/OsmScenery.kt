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
    // famous ones with a model of their own, found by name
    const val EIFFEL = 3; const val LONDON_EYE = 4; const val ARC = 5; const val BIG_BEN = 6; const val PETRONAS = 7; const val CN_TOWER = 8

    /**
     * A square's trees as lat, lon pairs, and its landmarks as lat, lon, kind, height in metres (0 if unknown). [details] are the
     * mapped parts of a landmark building (by its place in [landmarks]), each as: lowest height, top of the walls, roof shape code,
     * roof height, wall colour, roof colour, 1 if it's the whole outline rather than a part, the height tag (0 if none), then
     * lat, lon pairs. See [LandmarkShapes].
     */
    class Area(val trees: DoubleArray, val landmarks: List<DoubleArray>, val details: Map<Int, List<DoubleArray>> = emptyMap(), val mapped: Int = 0) {
        /** The mapped ones to draw, none too close to another, and all of those by where they stand. */
        val spaced: DoubleArray by lazy { TreeSpots.apart(trees.copyOf(mapped * 2)) }
        internal val near: TreeSpots.Near by lazy { TreeSpots.Near(spaced.getOrElse(0) { 0.0 }).also { n -> for (i in 0 until spaced.size / 2) n.add(spaced[2 * i], spaced[2 * i + 1]) } }
    }

    private const val T = 0.02
    /** Why the last download failed ("" if it worked), for the status box. */
    @Volatile var lastError = ""
    private const val KEEP_MS = 30L * 86_400_000L

    private val mem = android.util.LruCache<String, Area>(12)
    private val failedAt = HashMap<String, Long>()
    private val queueLock = Any()
    private class Fetch(val i: Int, val j: Int, val key: String, val callbacks: MutableList<() -> Unit>)
    private val queued = java.util.ArrayDeque<Fetch>()
    private val pending = HashMap<String, Fetch>()
    private var busy = false
    private val exec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "osm-scenery").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    private const val MOST_WAITING = 20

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

    /** The squares covering the box that are in memory, and no more: nothing is fetched. */
    fun stored(south: Double, west: Double, north: Double, east: Double): List<Area> {
        val out = ArrayList<Area>()
        for (i in Math.floor(south / T).toInt()..Math.floor(north / T).toInt()) for (j in Math.floor(west / T).toInt()..Math.floor(east / T).toInt()) mem.get(key(i, j))?.let { out += it }
        return out
    }

    private fun fetch(ctx: Context, i: Int, j: Int, ready: () -> Unit) {
        val k = key(i, j)
        var startWorker = false
        synchronized(queueLock) {
            if (mem.get(k) != null) return
            val failed = failedAt[k]
            // (not again for a few minutes: asking again every minute got the phone turned away by every server)
            if (failed != null && System.currentTimeMillis() - failed < 4 * 60_000L) return
            val existing = pending[k]
            if (existing != null) { existing.callbacks += ready; return }
            val task = Fetch(i, j, k, mutableListOf(ready))
            pending[k] = task
            // (the newest first: where the map is now doesn't wait for everywhere it has been. The oldest still waiting are let go)
            queued.addFirst(task)
            while (queued.size > MOST_WAITING) pending.remove(queued.removeLast().key)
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
        return try { JSONObject(f.readText()).let { if (it.optInt("v") >= 4) parse(it) else null } } catch (e: Exception) { null }
    }

    private fun download(ctx: Context, i: Int, j: Int, k: String): Area? {
        val s = i * T; val w = j * T; val n = s + T; val e = w + T
        val bb = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", s, w, n, e)
        val q = "[out:json][timeout:25];node[\"natural\"=\"tree\"]($bb)->.t;way[\"natural\"=\"tree_row\"]($bb)->.r;" +
            "(nwr[\"wikidata\"][\"building\"~\"^(cathedral|church|chapel|castle)$\"]($bb);" +
            "nwr[\"wikidata\"][\"historic\"~\"^(castle|fort)$\"]($bb);" +
            "nwr[\"wikidata\"][\"man_made\"~\"^(tower|lighthouse|clock_tower)$\"]($bb);" +
            "nwr[\"wikidata\"][\"name\"~\"^(Eiffel Tower|Tour Eiffel|London Eye|Arc de Triomphe.*|Elizabeth Tower|Big Ben|Petronas.*|CN Tower)$\"]($bb);)->.l;" +
            "(nwr[\"natural\"~\"^(wood|scrub)$\"]($bb);nwr[\"landuse\"=\"forest\"]($bb);nwr[\"leisure\"~\"^(park|garden|nature_reserve|common)$\"]($bb);)->.w;" +
            "(way(around.l:25)[\"building:part\"];way.l;)->.g;" +
            ".t out skel qt;.r out tags geom qt;.l out tags center qt;.w out tags geom qt;.g out tags geom qt;"
        val els = try { Overpass.heavyQuery(q, connectMs = 10000, readMs = 30000, tries = 4) } catch (e: Throwable) { lastError = (e.message ?: e.javaClass.simpleName).take(200); throw e }
        lastError = ""
        val trees = JSONArray(); val lms = JSONArray()
        // green areas are gathered first and filled afterwards, all at an even spacing chosen so the whole square stays under
        // MAX_SCATTER trees (before, they were filled in the order they arrived, row by row, until a limit: a few places got a
        // dense block of trees and the rest none)
        val greens = ArrayList<Triple<JSONArray, List<JSONArray>, JSONObject>>()
        val shapeWays = ArrayList<JSONObject>()
        for (x in 0 until els.length()) {
            val o = els.optJSONObject(x) ?: continue
            val tags = o.optJSONObject("tags")
            // woods, scrub and parks: trees spread over the inside of the area (single trees are rarely mapped in a park)
            val geom = o.optJSONArray("geometry")
            // the outline of a landmark and its mapped parts: kept to draw its real shape
            if (tags != null && geom != null && o.optString("type") == "way" && (tags.has("building:part") || kindOf(tags) != null)) { shapeWays += o; continue }
            // a row of trees along a street or a field edge: a tree about every 8 m along it
            if (tags != null && geom != null && o.optString("type") == "way" && tags.optString("natural") == "tree_row") {
                for (y in 0 until geom.length() - 1) {
                    val a = geom.optJSONObject(y) ?: continue; val b = geom.optJSONObject(y + 1) ?: continue
                    val la = a.optDouble("lat"); val lo = a.optDouble("lon"); val lb = b.optDouble("lat"); val ob = b.optDouble("lon")
                    val len = Math.hypot((lb - la) * 110574.0, (ob - lo) * 111320.0 * Math.cos(Math.toRadians(la)))
                    val steps = Math.max(1, (len / 8.0).toInt())
                    for (st in 0 until steps) { val f = st.toDouble() / steps; trees.put(round(la + (lb - la) * f)).put(round(lo + (ob - lo) * f)) }
                }
                continue
            }
            if (tags != null && geom != null && o.optString("type") == "way" && isGreen(tags)) {
                greens += Triple(geom, emptyList(), tags)
                continue
            }
            // (a park or wood drawn as several pieces: its closed outer rings, minus any closed inner rings)
            val members = o.optJSONArray("members")
            if (tags != null && members != null && o.optString("type") == "relation" && isGreen(tags)) {
                val outers = ArrayList<JSONArray>(); val inners = ArrayList<JSONArray>()
                for (y in 0 until members.length()) {
                    val mm = members.optJSONObject(y) ?: continue
                    val g = mm.optJSONArray("geometry") ?: continue
                    if (mm.optString("role") == "inner") inners += g else outers += g
                }
                for (ring in outers) greens += Triple(ring, inners, tags)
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
        // (how many are real mapped trees, before the made-up ones in green areas: the MapLibre map makes its own from the map's shapes)
        val mappedPairs = trees.length() / 2
        run {
            var want = 0.0
            for ((ring, _, tags) in greens) { val sp = spacingFor(tags); want += areaOf(ring) / (sp * sp) }
            val stretch = if (want > MAX_SCATTER) Math.sqrt(want / MAX_SCATTER) else 1.0
            for ((ring, holes, tags) in greens) scatter(ring, holes, spacingFor(tags) * stretch, trees)
        }
        // each outline or part goes with the nearest landmark (within 120 m)
        val details = JSONObject()
        for (w in shapeWays) {
            val tags = w.optJSONObject("tags") ?: continue
            val g = w.optJSONArray("geometry") ?: continue
            if (g.length() < 4) continue
            var cla = 0.0; var clo = 0.0
            for (y in 0 until g.length()) { val p = g.optJSONObject(y) ?: continue; cla += p.optDouble("lat"); clo += p.optDouble("lon") }
            cla /= g.length(); clo /= g.length()
            var best = -1; var bd = 120.0
            for (y in 0 until lms.length()) {
                val p = lms.optJSONArray(y) ?: continue
                val d = Math.hypot((p.optDouble(0) - cla) * 111320.0, (p.optDouble(1) - clo) * 111320.0 * Math.cos(Math.toRadians(cla)))
                if (d < bd) { bd = d; best = y }
            }
            if (best < 0) continue
            val part = partOf(tags, g, kindOf(tags) != null && !tags.has("building:part"), lms.optJSONArray(best)?.optDouble(3) ?: 0.0) ?: continue
            val arr = details.optJSONArray(best.toString()) ?: JSONArray().also { details.put(best.toString(), it) }
            if (arr.length() < 60) arr.put(part)
        }
        val got = JSONObject().put("v", 6).put("m", mappedPairs).put("t", trees).put("l", lms).put("d", details)
        // (an empty answer isn't kept on the unit: it may be a busy server, and would otherwise hide the trees for a month)
        if (trees.length() > 0 || lms.length() > 0) try { file(ctx, k).writeText(got.toString()) } catch (e: Exception) { }
        return parse(got)
    }

    private const val MAX_SCATTER = 2500

    /** How far apart the made-up trees stand in a green area, in metres (closer in woods; parks and gardens are mostly open lawn). */
    private fun spacingFor(tags: JSONObject): Double = when {
        tags.optString("natural") == "wood" || tags.optString("landuse") == "forest" -> 16.0
        tags.optString("natural") == "scrub" -> 22.0
        else -> 30.0
    }

    /** The area inside a closed way (lat, lon points), in square metres (0 if it can't be read). */
    private fun areaOf(g: JSONArray): Double {
        val n = g.length(); if (n < 4) return 0.0
        val p0 = g.optJSONObject(0) ?: return 0.0
        val kx = 111320.0 * Math.cos(Math.toRadians(p0.optDouble("lat"))); val ky = 111320.0
        var a = 0.0
        for (i in 0 until n - 1) {
            val p = g.optJSONObject(i) ?: return 0.0; val q = g.optJSONObject(i + 1) ?: return 0.0
            a += (p.optDouble("lon") * kx) * (q.optDouble("lat") * ky) - (q.optDouble("lon") * kx) * (p.optDouble("lat") * ky)
        }
        return Math.abs(a) / 2
    }

    private fun isGreen(t: JSONObject): Boolean {
        val n = t.optString("natural"); val l = t.optString("landuse"); val le = t.optString("leisure")
        return n == "wood" || n == "scrub" || l == "forest" || le == "park" || le == "garden" || le == "nature_reserve" || le == "common"
    }

    private fun num(s: String): Double? = s.trim().removeSuffix("m").trim().replace(',', '.').toDoubleOrNull()

    private val colourNames = mapOf("white" to 0xF2F0EA, "black" to 0x303030, "grey" to 0x9A9A98, "gray" to 0x9A9A98, "red" to 0xB5483C, "blue" to 0x4F6FA5,
        "green" to 0x5E8A5A, "yellow" to 0xE0C25A, "brown" to 0x8B6247, "beige" to 0xD9CBAA, "tan" to 0xC8B08A, "cream" to 0xEDE3C8, "orange" to 0xD98A4A,
        "pink" to 0xD9A5A5, "silver" to 0xB8BCC0, "gold" to 0xC9A84C, "maroon" to 0x7A3A3A, "darkgrey" to 0x6A6A6A, "lightgrey" to 0xBDBDBB)
    private val wallMaterials = mapOf("brick" to 0xA0603C, "stone" to 0xBDB09A, "sandstone" to 0xC9B48E, "glass" to 0x9FC1D3, "concrete" to 0xB8B8B4,
        "wood" to 0xA67B5B, "metal" to 0x9AA0A6, "plaster" to 0xE6DCC8, "limestone" to 0xD2C7AE, "granite" to 0x9A9893, "marble" to 0xE0DDD6, "slate" to 0x5C646C)
    private val roofMaterials = mapOf("roof_tiles" to 0x9A5B45, "tiles" to 0x9A5B45, "slate" to 0x555F69, "copper" to 0x6FA38C, "metal" to 0x7F8A93,
        "thatch" to 0xA38B5A, "glass" to 0x9FC1D3, "concrete" to 0x9A9A96, "lead" to 0x6B717A, "stone" to 0x9A9488, "tar_paper" to 0x4E4A48, "eternit" to 0x7A7A78)

    private fun colourOf(c: String, mat: String, byMat: Map<String, Int>, default: Int): Int {
        val s = c.trim().lowercase()
        if (s.startsWith("#") && (s.length == 7 || s.length == 4)) {
            return try {
                if (s.length == 7) s.substring(1).toInt(16) else s.substring(1).map { "$it$it" }.joinToString("").toInt(16)
            } catch (e: Exception) { default }
        }
        colourNames[s.replace(" ", "")]?.let { return it }
        byMat[mat.trim().lowercase()]?.let { return it }
        return default
    }

    /** One outline or part of a landmark as the array described at [Area]; null if it can't be used. */
    private fun partOf(tags: JSONObject, g: JSONArray, isFoot: Boolean, landmarkH: Double): DoubleArray? {
        val n = g.length()
        val la = DoubleArray(n); val lo = DoubleArray(n)
        for (i in 0 until n) { val p = g.optJSONObject(i) ?: return null; la[i] = p.optDouble("lat"); lo[i] = p.optDouble("lon") }
        if (Math.abs(la[0] - la[n - 1]) > 1e-7 || Math.abs(lo[0] - lo[n - 1]) > 1e-7) return null
        val kx = 111320.0 * Math.cos(Math.toRadians(la[0])); val ky = 111320.0
        var minX = 1e18; var maxX = -1e18; var minY = 1e18; var maxY = -1e18
        for (i in 0 until n) { minX = Math.min(minX, lo[i] * kx); maxX = Math.max(maxX, lo[i] * kx); minY = Math.min(minY, la[i] * ky); maxY = Math.max(maxY, la[i] * ky) }
        val shortSide = Math.min(maxX - minX, maxY - minY)
        val tagH = num(tags.optString("height")) ?: 0.0
        val levels = num(tags.optString("building:levels")) ?: 0.0
        val minH = num(tags.optString("min_height")) ?: ((num(tags.optString("building:min_level")) ?: 0.0) * 3.2)
        val shape = tags.optString("roof:shape")
        val code = when (shape) {
            "gabled", "gambrel", "saltbox", "round", "barrel", "half-hipped", "mansard" -> 1
            "hipped", "pyramidal", "pavilion" -> 2
            "dome" -> 3
            "cone", "onion" -> 4
            else -> 0
        }
        var roofH = num(tags.optString("roof:height")) ?: 0.0
        if (code != 0 && roofH <= 0.0) roofH = (shortSide * if (code == 1) 0.35 else 0.55).coerceIn(1.5, 16.0)
        val top = if (tagH > 0) tagH else if (levels > 0) levels * 3.2 + roofH else if (isFoot && landmarkH > 0) landmarkH else if (isFoot) 14.0 else 10.0
        var wallTop = top - roofH
        if (tagH <= 0 && levels <= 0) wallTop = top - roofH
        if (wallTop < minH + 1.0) { wallTop = Math.max(minH + 1.0, top); roofH = Math.max(0.0, top - wallTop) }
        val wall = colourOf(tags.optString("building:colour").ifEmpty { tags.optString("colour") }, tags.optString("building:material"), wallMaterials, 0xCBBFA9)
        val roof = colourOf(tags.optString("roof:colour"), tags.optString("roof:material"), roofMaterials, 0x7A6A60)
        val out = DoubleArray(8 + n * 2)
        out[0] = minH; out[1] = wallTop; out[2] = code.toDouble(); out[3] = roofH; out[4] = wall.toDouble(); out[5] = roof.toDouble()
        out[6] = if (isFoot) 1.0 else 0.0; out[7] = tagH
        for (i in 0 until n) { out[8 + i * 2] = Math.round(la[i] * 1e6) / 1e6; out[9 + i * 2] = Math.round(lo[i] * 1e6) / 1e6 }
        return out
    }

    /** Puts trees on a loose grid, [spacing] metres apart, over the whole inside of the closed way [geom] (lat, lon points) into [out]; returns how many. */
    private fun scatter(geom: JSONArray, holes: List<JSONArray>, spacing: Double, out: JSONArray): Int {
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
        var minLa = la[0]; var maxLa = la[0]; var minLo = lo[0]; var maxLo = lo[0]
        for (i in 1 until n) { minLa = Math.min(minLa, la[i]); maxLa = Math.max(maxLa, la[i]); minLo = Math.min(minLo, lo[i]); maxLo = Math.max(maxLo, lo[i]) }
        val dLa = spacing / 111320.0; val dLo = spacing / (111320.0 * Math.cos(Math.toRadians((minLa + maxLa) / 2)))
        var count = 0
        var r = 0
        var y = minLa + dLa / 2
        while (y < maxLa && count < MAX_SCATTER) {
            var c = 0
            var x = minLo + dLo / 2
            while (x < maxLo && count < MAX_SCATTER) {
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
        val nm = t.optString("name:en").ifEmpty { t.optString("name") }
        if (t.has("wikidata")) when {
            nm.contains("Eiffel") -> return EIFFEL
            nm == "London Eye" -> return LONDON_EYE
            nm.startsWith("Arc de Triomphe") -> return ARC
            nm == "Elizabeth Tower" || nm == "Big Ben" -> return BIG_BEN
            nm.startsWith("Petronas") && nm.contains("Tower") -> return PETRONAS
            nm == "CN Tower" -> return CN_TOWER
        }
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
        val mapped = j.optInt("m", 0)
        val l = j.optJSONArray("l") ?: JSONArray()
        val lms = (0 until l.length()).mapNotNull { x ->
            val a = l.optJSONArray(x) ?: return@mapNotNull null
            doubleArrayOf(a.optDouble(0), a.optDouble(1), a.optDouble(2), a.optDouble(3))
        }
        val details = HashMap<Int, List<DoubleArray>>()
        val d = j.optJSONObject("d")
        if (d != null) for (key in d.keys()) {
            val arr = d.optJSONArray(key) ?: continue
            val parts = (0 until arr.length()).mapNotNull { x -> arr.optJSONArray(x)?.let { a -> DoubleArray(a.length()) { a.optDouble(it) } } }
            key.toIntOrNull()?.let { details[it] = parts }
        }
        return Area(trees, lms, details, Math.min(mapped, trees.size / 2))
    }
}
