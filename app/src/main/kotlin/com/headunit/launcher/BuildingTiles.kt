package com.headunit.launcher

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import org.json.JSONObject

/**
 * Our own 3D buildings, part 2: which map tiles are needed around the map's centre, fetching them (from the same free OpenFreeMap
 * server the map uses, kept on the unit for next time), and making each one's shape in the background ([BuildingMesh]). The shapes
 * are put on the graphics chip and drawn by [LandmarkLayer]. Inside [covered] the map's own buildings are switched off, so each
 * building is drawn once, by us, in the same depth as the landmarks and trees.
 */
class BuildingTiles(ctx: Context, val Z: Int = 14, private val far: Boolean = false, private val onChanged: () -> Unit) {
    private val context = ctx.applicationContext

    /** One map tile; [lat], [lon]: its middle (the shape is in metres around it); [w], [s], [e], [n]: its edges. */
    class Tile(val x: Int, val y: Int, val key: String, val lat: Double, val lon: Double, val w: Double, val s: Double, val e: Double, val n: Double) {
        @Volatile var mesh: BuildingMesh.Mesh? = null    // made, waiting to go onto the graphics chip
        @Volatile var built = false
        @Volatile var dead = false
        @Volatile var busy = false
        @Volatile var lmSig = 0
        /** A few of its houses, for seasonal decorations (see [Homes]). */
        @Volatile var homes = FloatArray(0)
        /** Where its buildings stand. */
        @Volatile internal var ground: BuiltGround? = null
        // (graphics side: only touched on the map's drawing thread)
        /** Per part on the graphics chip: corner buffer, triangle buffer, solid triangle numbers, ground-shade triangle numbers. */
        val gl = ArrayList<IntArray>()
        /** For each of those, its buildings by where they stand. */
        val blocks = ArrayList<BuildingMesh.Blocks>()
        /** One of the detailed tiles near you (or else a distant one). */
        var near = true
        var bytes = 0L; var shownAt = 0L; var buildings = 0
    }

    val tiles = ConcurrentHashMap<String, Tile>()
    /** Tiles let go: their graphics buffers are freed on the drawing thread. */
    val gone = java.util.concurrent.ConcurrentLinkedQueue<Tile>()
    @Volatile private var coveredT: IntArray? = null
    /** West, south, east, north of the area where all our tiles are made (the map's own buildings are switched off there), or null. */
    @Volatile var covered: DoubleArray? = null; private set
    @Volatile private var wanted: IntArray? = null   // x0, y0, x1, y1
    @Volatile var note = ""; private set
    @Volatile private var tileUrl: String? = null
    @Volatile private var tileJsonTried = 0L
    private val failedAt = ConcurrentHashMap<String, Long>()
    /** Tries that failed in a row, per tile: the wait before the next try grows with them (10 s, 20 s, 40 s, then a minute). */
    private val failures = ConcurrentHashMap<String, Int>()
    private fun waitAfter(key: String): Long = Math.min(60_000L, 10_000L shl Math.min(3, ((failures[key] ?: 1) - 1).coerceAtLeast(0)))
    private val retry = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "buildings-retry").apply { isDaemon = true } }
    @Volatile private var retryPending = false
    /** Where the camera is, in tiles: the tiles nearest it are made first (the ones round the car, not the middle of the square). */
    @Volatile private var focusX = 0.0
    @Volatile private var focusY = 0.0

    private val work = Executors.newSingleThreadExecutor { r -> Thread(r, "buildings").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }
    private val net = Executors.newFixedThreadPool(3) { r -> Thread(r, "buildings-net").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }

    companion object {
        /**
         * The [n] oldest of [items]. Each age is read once, before sorting: the near and the distant buildings share one folder, and one
         * marking a file as just used while the other sorted by those times crashed the app.
         */
        internal fun <T> oldest(items: List<T>, n: Int, age: (T) -> Long): List<T> =
            if (n <= 0) emptyList() else items.map { Pair(age(it), it) }.sortedBy { it.first }.take(n).map { it.second }
 private const val MAX_FILES = 400 }
        fun tileLon(x: Double) = x / (1 shl Z) * 360.0 - 180.0
        fun tileLat(y: Double): Double { val n = Math.PI - 2.0 * Math.PI * y / (1 shl Z); return Math.toDegrees(Math.atan(Math.sinh(n))) }
        fun tileX(lon: Double) = (lon + 180.0) / 360.0 * (1 shl Z)
        fun tileY(lat: Double): Double { val r = Math.toRadians(lat); return (1.0 - Math.log(Math.tan(r) + 1.0 / Math.cos(r)) / Math.PI) / 2.0 * (1 shl Z) }

    /**
     * The map moved: works out the tiles wanted around [lat], [lon] (a square of them reaching about 2 km when zoomed out, 1 km close up;
     * at most 4 x 4) and asks for any not made yet. Cheap when nothing changed (called for every camera move).
     */
    fun update(lat: Double, lon: Double, zoom: Double, bearing: Double = 0.0, tilt: Double = 0.0) {
        if (zoom < 13.5) return
        val mPerTile = 40075016.686 * Math.cos(Math.toRadians(lat)) / (1 shl Z)
        val reach: Double; var fx = tileX(lon); var fy = tileY(lat); val side: Int
        if (far) {
            // the distant buildings: only when the map is tilted (looking towards the horizon), two by two of the larger tiles, centred 2 km
            // ahead in the direction the map faces
            // (the map's own buildings are off while ours are drawn, so these fill everything out to where the map fades into the haze;
            // looking straight down they sit round the middle, and move ahead as the map tilts)
            if (zoom < 14.0) { if (wanted != null && wanted!!.isNotEmpty()) { wanted = IntArray(0); work.execute { refresh() } }; return }
            val b = Math.toRadians(bearing)
            val ahead = 2000.0 * Math.min(1.0, Math.max(0.0, (tilt - 20.0) / 30.0))
            fx += Math.sin(b) * ahead / mPerTile; fy -= Math.cos(b) * ahead / mPerTile
            reach = 2500.0; side = 2
        } else {
            reach = if (zoom <= 15.0) 1500.0 else if (zoom >= 16.5) 900.0 else 1500.0 - (zoom - 15.0) * 400.0
            side = 3
        }
        val d = reach / mPerTile
        var x0 = Math.floor(fx - d).toInt(); var x1 = Math.floor(fx + d).toInt(); var y0 = Math.floor(fy - d).toInt(); var y1 = Math.floor(fy + d).toInt()
        // (at most 3 a side, kept around the centre: a tile in the middle of a big city holds 10,000 buildings or more)
        while (x1 - x0 >= side) { if (fx - x0 > x1 + 1 - fx) x0++ else x1-- }
        while (y1 - y0 >= side) { if (fy - y0 > y1 + 1 - fy) y0++ else y1-- }
        val w = intArrayOf(x0, y0, x1, y1)
        if (!far) { focusX = tileX(lon); focusY = tileY(lat) } else { focusX = fx; focusY = fy }
        val old = wanted
        if (old != null && old.contentEquals(w)) return
        wanted = w
        work.execute { refresh() }
    }

    /** Whether a landmark's model stands there (set by the 3D layer): until it does, the ordinary building stays, or its plot stood empty. */
    @Volatile var stands: (LandmarkIndex.Entry) -> Boolean = { true }

    /** No buildings are wanted where the map is now (too far out). */
    val idle: Boolean get() = wanted?.isEmpty() != false

    /** New landmarks were listed or arrived: tiles holding one are made again without its own block. */
    fun landmarksChanged() { work.execute { for (t in tiles.values) if (t.built && !t.dead && sigFor(t) != t.lmSig) make(t) } }

    /** The extra buildings for a part of the map have come, or newer ones: the pieces in it are made again with them, in the background. */
    private val cameExtras: (String) -> Unit = { file -> work.execute { for (t in tiles.values) if (t.built && !t.dead && ExtraBuildings.file(Z, t.x, t.y) == file) make(t) } }

    /** Sloped roofs on houses (Settings › 3D & light). */
    @Volatile private var sloped = true
    /** Sloped roofs on or off: the tiles near are made again, in the background; each keeps its old shape until the new one is ready. */
    fun setSloped(on: Boolean) {
        if (far || sloped == on) return
        sloped = on
        work.execute { for (t in tiles.values) if (t.built && !t.dead) make(t) }
    }

    /** The drawing context was made again (the shapes on the graphics chip went with the old one): make them all again. */
    fun contextReset() {
        for (t in tiles.values) { t.gl.clear(); t.blocks.clear(); t.bytes = 0; t.mesh = null; t.built = false }
        covered = null; coveredT = null; onChanged()
        work.execute { refresh() }
    }

    private fun refresh() {
        val w = wanted ?: return
        if (w.isEmpty()) {
            for (t in tiles.values) { t.dead = true; tiles.remove(t.key); gone.add(t) }
            if (covered != null) { covered = null; coveredT = null; onChanged() }
            return
        }
        // keep what is wanted, and the area where the map's own buildings are off until the new area is ready (so nothing goes missing
        // in between); let the rest go (they stay on the unit's storage, so coming back is quick)
        val c = coveredT
        fun keep(t: Tile) = (t.x in w[0]..w[2] && t.y in w[1]..w[3]) || (c != null && t.x in c[0]..c[2] && t.y in c[1]..c[3])
        for (t in tiles.values) if (!keep(t)) { t.dead = true; tiles.remove(t.key); gone.add(t) }
        val cx = focusX - 0.5; val cy = focusY - 0.5
        val need = ArrayList<Tile>()
        for (x in w[0]..w[2]) for (y in w[1]..w[3]) {
            val t = tiles.getOrPut("$Z/$x/$y") { Tile(x, y, "$Z/$x/$y", tileLat(y + 0.5), tileLon(x + 0.5), tileLon(x.toDouble()), tileLat(y + 1.0), tileLon(x + 1.0), tileLat(y.toDouble())) }
            if (!t.built && !t.busy) need.add(t)
        }
        need.sortBy { (it.x - cx) * (it.x - cx) + (it.y - cy) * (it.y - cy) }
        for (t in need) make(t)
        checkCovered()
    }

    private fun retryLater(ms: Long) {
        if (retryPending) return
        retryPending = true
        try { retry.schedule({ retryPending = false; work.execute { refresh() } }, ms + 200L, java.util.concurrent.TimeUnit.MILLISECONDS) }
        catch (e: Throwable) { retryPending = false }
    }

    private fun checkCovered() {
        val w = wanted ?: return
        if (w.isEmpty()) return
        for (x in w[0]..w[2]) for (y in w[1]..w[3]) if (tiles["$Z/$x/$y"]?.built != true) return
        val c = doubleArrayOf(tileLon(w[0].toDouble()), tileLat(w[3] + 1.0), tileLon(w[2] + 1.0), tileLat(w[1].toDouble()))
        val old = covered
        if (old == null || !old.contentEquals(c)) {
            covered = c; val prev = coveredT; coveredT = w.copyOf(); onChanged()
            // (the old area's tiles outside the new one can go now)
            if (prev != null) for (t in tiles.values) if (!(t.x in w[0]..w[2] && t.y in w[1]..w[3])) { t.dead = true; tiles.remove(t.key); gone.add(t) }
        }
    }

    /** Reads (fetching first if need be) and makes one tile's shape; on the work thread. */
    private fun make(t: Tile) {
        val f = file(t)
        if (f.length() > 0) { buildFrom(t, f); return }
        // (in Offline mode nothing is fetched: the downloaded area's map is read instead)
        val url = if (Net.offline) null else url()
        val due = (failedAt[t.key] ?: 0L) + waitAfter(t.key) - System.currentTimeMillis()
        if (due > 0L) { retryLater(due); return }
        t.busy = true
        net.execute {
            // (the map has gone somewhere else since: not fetched, so what's wanted now doesn't wait for it)
            if (t.dead) { t.busy = false; return@execute }
            var ok = false
            fun keep(b: ByteArray) {
                f.parentFile?.mkdirs()
                val tmp = File(f.path + ".part"); tmp.writeBytes(b); if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
            }
            if (url != null) try {
                keep(fetch(url.replace("{z}", "$Z").replace("{x}", "${t.x}").replace("{y}", "${t.y}")))
                ok = true
            } catch (e: Throwable) { note = "fetch: ${e.javaClass.simpleName} ${e.message?.take(40) ?: ""}" }
            // no signal: the same tile from the downloaded area, where it covers this one (the pack's map has the same buildings)
            if (!ok) try { OfflineServer.packTile(context, Z, t.x, t.y)?.takeIf { it.isNotEmpty() }?.let { keep(it); ok = true } } catch (e: Throwable) { }
            // (a failed tile is tried again on its own a little later: before, it waited until the map moved on to a new square of tiles,
            // which on mobile data while driving could leave the houses missing for minutes, with only the bigger distant ones showing)
            if (!ok) { failures[t.key] = (failures[t.key] ?: 0) + 1; failedAt[t.key] = System.currentTimeMillis(); retryLater(waitAfter(t.key)) }
            else { failures.remove(t.key); failedAt.remove(t.key) }
            work.execute { t.busy = false; if (ok && !t.dead) buildFrom(t, f); prune() }
        }
    }

    private fun buildFrom(t: Tile, f: File) {
        try {
            var b = f.readBytes()
            if (b.size > 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) b = GZIPInputStream(b.inputStream()).use { it.readBytes() }
            val (mapped, extent) = BuildingMesh.read(b)
            val more = ExtraBuildings.at(context, Z, t.x, t.y, extent, cameExtras)
            val unit = 40075016.686 * Math.cos(Math.toRadians(t.lat)) / (1 shl Z) / extent
            val blds = if (more.isNullOrEmpty()) mapped else mapped + ExtraBuildings.offRoad(ExtraBuildings.missing(mapped, more), b, extent, unit)
            val sig = sigFor(t)
            val skip = landmarkSkip(t, unit, extent)
            val m = BuildingMesh.build(blds, extent, unit, skip, simple = far, minArea = if (far) 60.0 else 0.0, sloped = sloped)
            t.lmSig = sig
            t.homes = m.homes; t.ground = m.ground; t.mesh = m; t.built = true
            f.setLastModified(System.currentTimeMillis())
            checkCovered()
            onChanged()
        } catch (e: Throwable) {
            note = "tile: ${e.javaClass.simpleName} ${e.message?.take(40) ?: ""}"
            f.delete()
        }
    }

    /** True where one of the buildings made so far stands. */
    fun builtOn(lat: Double, lon: Double): Boolean {
        for (t in tiles.values) if (lat >= t.s && lat < t.n && lon >= t.w && lon < t.e)
            return t.ground?.at((lon - t.lon) * 111320.0 * Math.cos(Math.toRadians(t.lat)), -(lat - t.lat) * 111320.0) == true
        return false
    }

    // ---- the landmarks' own blocks: left out (the model stands there) ----

    private fun inTile(t: Tile, e: LandmarkIndex.Entry): Boolean {
        val fx = tileX(e.lon) - t.x; val fy = tileY(e.lat) - t.y
        return fx > -0.1 && fx < 1.1 && fy > -0.1 && fy < 1.1
    }

    private fun sigFor(t: Tile): Int {
        var h = 1
        for (e in LandmarkIndex.get(context)) if (inTile(t, e) && stands(e)) h = h * 31 + e.id.hashCode()
        return h
    }

    /** A test for a building's outline (metres around the tile's middle): is it a landmark's own block? */
    private fun landmarkSkip(t: Tile, unit: Double, extent: Int): (DoubleArray) -> Boolean {
        val half = extent / 2.0
        fun mx(lon: Double) = ((tileX(lon) - t.x) * extent - half) * unit
        fun my(lat: Double) = ((tileY(lat) - t.y) * extent - half) * unit
        class Lm(val px: Double, val py: Double, val rings: List<DoubleArray>, val box: DoubleArray)
        val lms = ArrayList<Lm>()
        for (e in LandmarkIndex.get(context)) {
            if (!inTile(t, e) || !stands(e)) continue
            val px = mx(e.lon); val py = my(e.lat)
            val rings = ArrayList<DoubleArray>()
            var bx0 = px - 20; var by0 = py - 20; var bx1 = px + 20; var by1 = py + 20
            val fp = e.footprint
            if (fp != null) for (k in 0 until fp.length()) {
                val r = fp.optJSONArray(k) ?: continue
                val a = DoubleArray(r.length() * 2)
                for (i in 0 until r.length()) { val q = r.optJSONArray(i) ?: continue; a[2 * i] = mx(q.optDouble(0)); a[2 * i + 1] = my(q.optDouble(1)) }
                // (grown a little from its middle, so a block drawn a touch bigger than the model still counts)
                grow(a, 3.0)
                for (i in 0 until a.size / 2) { bx0 = Math.min(bx0, a[2 * i]); bx1 = Math.max(bx1, a[2 * i]); by0 = Math.min(by0, a[2 * i + 1]); by1 = Math.max(by1, a[2 * i + 1]) }
                rings.add(a)
            }
            lms.add(Lm(px, py, rings, doubleArrayOf(bx0, by0, bx1, by1)))
        }
        if (lms.isEmpty()) return { false }
        return { ring ->
            var x0 = Double.MAX_VALUE; var y0 = Double.MAX_VALUE; var x1 = -Double.MAX_VALUE; var y1 = -Double.MAX_VALUE; var sx = 0.0; var sy = 0.0
            val n = ring.size / 2
            for (i in 0 until n) { val x = ring[2 * i]; val y = ring[2 * i + 1]; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); sx += x; sy += y }
            val cx = sx / n; val cy = sy / n
            lms.any { l ->
                if (x1 < l.box[0] || x0 > l.box[2] || y1 < l.box[1] || y0 > l.box[3]) false
                // the landmark stands inside the block, or the block's middle is on the landmark
                else inside(ring, l.px, l.py) || l.rings.any { inside(it, cx, cy) } || run {
                    // (or most of its corners do: the parts of a big building, whose middles can fall just off the model, flickered against it)
                    var k = 0
                    for (i in 0 until n) if (l.rings.any { inside(it, ring[2 * i], ring[2 * i + 1]) }) k++
                    k * 2 > n
                }
            }
        }
    }

    private fun grow(a: DoubleArray, m: Double) {
        val n = a.size / 2; if (n < 3) return
        var cx = 0.0; var cy = 0.0
        for (i in 0 until n) { cx += a[2 * i]; cy += a[2 * i + 1] }
        cx /= n; cy /= n
        for (i in 0 until n) {
            val dx = a[2 * i] - cx; val dy = a[2 * i + 1] - cy; val d = Math.max(Math.sqrt(dx * dx + dy * dy), 0.1)
            a[2 * i] = cx + dx * (d + m) / d; a[2 * i + 1] = cy + dy * (d + m) / d
        }
    }

    private fun inside(r: DoubleArray, x: Double, y: Double): Boolean {
        var c = false; val n = r.size / 2; var j = n - 1
        for (i in 0 until n) {
            val ax = r[2 * i]; val ay = r[2 * i + 1]; val bx = r[2 * j]; val by = r[2 * j + 1]
            if ((ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) c = !c
            j = i
        }
        return c
    }

    // ---- fetching ----

    private fun root() = File(context.cacheDir, "osm-buildings")
    private fun file(t: Tile) = File(root(), "${Z}_${t.x}_${t.y}.pbf")

    /**
     * One tile's data for another use of it ([TileRoads]): from the device if it is there, otherwise fetched (or taken from the downloaded
     * area) and kept. Null if it can't be had now, or the buildings are fetching it already. Background threads only.
     */
    fun bytes(x: Int, y: Int): ByteArray? {
        val f = File(root(), "${Z}_${x}_$y.pbf")
        fun plain(b: ByteArray) = if (b.size > 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) GZIPInputStream(b.inputStream()).use { it.readBytes() } else b
        try {
            if (f.length() > 0) return plain(f.readBytes())
            val key = "$Z/$x/$y"
            if (tiles[key]?.busy == true || (failedAt[key] ?: 0L) + waitAfter(key) > System.currentTimeMillis()) return null
            val url = if (Net.offline) null else url()
            var b = try { url?.let { fetch(it.replace("{z}", "$Z").replace("{x}", "$x").replace("{y}", "$y")) } } catch (e: Throwable) { null }
            if (b == null) b = try { OfflineServer.packTile(context, Z, x, y)?.takeIf { it.isNotEmpty() } } catch (e: Throwable) { null }
            if (b == null) { failures[key] = (failures[key] ?: 0) + 1; failedAt[key] = System.currentTimeMillis(); return null }
            f.parentFile?.mkdirs()
            val tmp = File(f.path + ".roads"); tmp.writeBytes(b); if (!tmp.renameTo(f)) tmp.delete()
            return plain(b)
        } catch (e: Throwable) { return null }
    }

    /** The tiles' web address (from the map server's description; it changes when the server publishes new data). */
    private fun url(): String? {
        tileUrl?.let { return it }
        val saved = File(root(), "tiles-url.txt")
        if (System.currentTimeMillis() - tileJsonTried > 60_000L) {
            tileJsonTried = System.currentTimeMillis()
            try {
                val j = JSONObject(String(fetch("https://${OsmStyle.HOST}/planet"), Charsets.UTF_8))
                val u = j.getJSONArray("tiles").getString(0)
                root().mkdirs(); saved.writeText(u)
                tileUrl = u; return u
            } catch (e: Throwable) { note = "tile list: ${e.javaClass.simpleName}" }
        }
        // (offline: the address used last time, so the tiles kept on the unit are still found... they are read by name, so this only matters for fetching)
        return try { if (saved.exists()) saved.readText().trim().ifEmpty { null } else null } catch (e: Throwable) { null }
    }

    private fun fetch(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 15000; c.instanceFollowRedirects = true
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            val out = ByteArrayOutputStream(maxOf(c.contentLength, 16384))
            val buf = ByteArray(16384); var total = 0
            c.inputStream.use { i -> while (true) { val n = i.read(buf); if (n < 0) break; total += n; if (total > 6 * 1024 * 1024) throw java.io.IOException("too big"); out.write(buf, 0, n) } }
            return out.toByteArray()   // (the connection is left open for the next tile)
        } catch (e: Throwable) { c.disconnect(); throw e }
    }

    /** At most [MAX_FILES] tiles kept on the unit (about 100 MB at most; the oldest-used go first). */
    private var lastPrune = 0L
    private fun prune() {
        val now = System.currentTimeMillis()
        if (now - lastPrune < 60_000L) return
        lastPrune = now
        try {
            val fs = root().listFiles { f -> f.name.endsWith(".pbf") } ?: return
            for (f in oldest(fs.asList(), fs.size - MAX_FILES) { it.lastModified() }) f.delete()
        } catch (e: Throwable) { note = "tidying: ${e.javaClass.simpleName}" }
    }

    fun status(): String {
        val ts = tiles.values
        val made = ts.count { it.built }
        val mb = ts.sumOf { it.bytes } / 1048576.0
        return "own buildings: $made of ${ts.size} tiles, ${ts.sumOf { it.buildings }} buildings, " + String.format(java.util.Locale.US, "%.0f MB", mb) +
            (if (covered != null) ", map's own off in the area" else ", map's own still on") + (if (note.isNotEmpty()) "; $note" else "")
    }
}
