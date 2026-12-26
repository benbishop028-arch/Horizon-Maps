package com.headunit.launcher

import android.content.Context

/**
 * Lane markings for the MapLibre test map: motorways, dual carriageways and other big roads drawn as wide as their lanes, with dashed
 * lines between the lanes and solid lines along the edges, as Mapbox's map has close in (the shapes: [LaneShapes]). The map's own tiles
 * don't say how many lanes a road has, so the lane counts come from OpenStreetMap (through the same free servers as the speed limits).
 *
 * The world is split into squares about 2 km across. The square the map is over and the eight round it are kept ready: from the
 * device's own copy when it has one (saved for 30 days, so places you have been show their lanes at once, even without a signal),
 * otherwise fetched in the background, the middle square first and the rest together. Moving on only fetches the new squares.
 */
object LaneLines {
    const val SOURCE = "lanes"
    private const val SQ_LAT = 0.02
    private const val SQ_LON = 0.03
    private const val KEEP_MS = 30L * 24 * 3600_000L
    private const val DAY_MS = 24 * 3600_000L
    // (how far round the map's middle, and how far ahead when it is tilted, the map is given lanes: metres)
    private const val KEEP_M = 1300.0
    private const val KEEP_AHEAD = 2400.0

    private val work = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "lanes").apply { priority = Thread.NORM_PRIORITY - 1 } }
    /** The squares in memory (the newest 20), by name. */
    private val squares = object : LinkedHashMap<String, List<LaneShapes.Way>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<LaneShapes.Way>>?) = size > 40
    }
    private val retry = android.os.Handler(android.os.Looper.getMainLooper())
    @Volatile private var busy = false
    @Volatile private var pending: DoubleArray? = null
    @Volatile private var shown = ""
    @Volatile private var nextTry = 0L
    @Volatile private var failures = 0
    @Volatile private var lastAsk = 0L
    @Volatile private var lastSquare = ""
    /** The newest lane data (null until the first), kept for when the map changes its colours and is set up again. */
    @Volatile var data: String? = null; private set
    /** The same lanes as shapes: the route line is put on these ([LaneGuide]). */
    @Volatile internal var pieces: List<LaneShapes.Piece> = emptyList(); private set
    @Volatile private var counts = ""
    /** How many lane pieces the map is drawing in view (looked up when it stops), for the status box. */
    @Volatile var drawn = -1
    /** What the lane markings did last, for the test screen's status box. */
    @Volatile var note = ""; private set

    private fun sq(lat: Double, lon: Double) = intArrayOf(Math.floor(lat / SQ_LAT).toInt(), Math.floor(lon / SQ_LON).toInt())
    private fun name(a: Int, b: Int) = "${a}_$b"
    // (a new folder name whenever saved lanes from an older version can't be trusted: the first lane version saved empty squares)
    private const val DIR = "lanes7"
    private fun file(ctx: Context, n: String) = java.io.File(java.io.File(ctx.cacheDir, DIR), "$n.txt")
    @Volatile private var oldGone = false

    /**
     * Called as the map moves and when it stops: gets the lanes ready round [lat], [lon] from zoom 13 (before they show), and hands the
     * map data to [onReady] (on the lanes thread) each time more is ready. Cheap to call often: it only works when the map has moved
     * into another square (or a failed fetch is due another try), and while the map moves at most every 1.5 s. When the map is tilted
     * ([tilt] over 30 degrees) the squares up to about 6 km ahead, the way it faces ([bearing]), are got too, as the road shows that far.
     */
    fun want(ctx: Context, lat: Double, lon: Double, zoom: Double, moving: Boolean, onReady: (String) -> Unit, bearing: Double = 0.0, tilt: Double = 0.0) {
        if (zoom < 13.0) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (moving && now - lastAsk < 1500L) return
        lastAsk = now
        val s = sq(lat, lon)
        // (the way the map faces, to the nearest of eight, or -1 looking down)
        val dir = if (tilt > 30.0) (Math.round(((bearing % 360.0) + 360.0) % 360.0 / 45.0).toInt() % 8) else -1
        // (every half square, about 1 km: the map is handed only the lanes round it, so a new lot as it moves on)
        val here = name(Math.floor(lat / (SQ_LAT / 2)).toInt(), Math.floor(lon / (SQ_LON / 2)).toInt()) + "/" + dir
        if (busy) { pending = doubleArrayOf(lat, lon, bearing, tilt); return }
        if (here == lastSquare && (failures == 0 || now < nextTry)) return
        busy = true; lastSquare = here
        val app = ctx.applicationContext
        work.execute {
            try { round(app, lat, lon, dir, onReady) } catch (e: Throwable) { note = "lanes: ${e.javaClass.simpleName}" }
            finally {
                busy = false
                pending?.let { p -> pending = null; want(app, p[0], p[1], 15.0, false, onReady, p[2], p[3]) }
            }
        }
    }

    /**
     * Whether the real lanes of the big roads round a place are here (the map's standard ones are then hidden, see
     * [LaneShapes.standardLayers]). A square with no motorway or dual carriageway in it doesn't count: if the map does have one there,
     * its standard lanes are better than none.
     */
    fun covers(lat: Double, lon: Double): Boolean {
        if (data == null) return false
        val s = sq(lat, lon); val n = name(s[0], s[1])
        synchronized(squares) { return bigRoads[n] ?: (squares[n] ?: return false).any { it.highway.startsWith("motorway") || it.highway.startsWith("trunk") }.also { if (bigRoads.size > 200) bigRoads.clear(); bigRoads[n] = it } }
    }
    /** What [covers] worked out for each square (asked on every map movement). Cleared for a square when its roads change. */
    private val bigRoads = HashMap<String, Boolean>()

    /** The lanes' painted arrows at a place, from the roads already fetched (see [LaneShapes.turnsAt]); null when not known (yet). Not for the main thread. */
    fun turnsAt(lat: Double, lon: Double, heading: Double): List<List<String>>? {
        val s = sq(lat, lon)
        val ways = synchronized(squares) { squares[name(s[0], s[1])] } ?: return null
        return LaneShapes.turnsAt(ways, lat, lon, heading)
    }

    /** The lanes for a slip road just ahead, worked out from the roads' lane counts (see [LaneShapes.exitLanesAt]). Not for the main thread. */
    internal fun exitLanesAt(lat: Double, lon: Double, heading: Double, shared: Boolean): LaneShapes.ExitLanes? {
        val s = sq(lat, lon)
        val ways = synchronized(squares) { squares[name(s[0], s[1])] } ?: return null
        return LaneShapes.exitLanesAt(ways, lat, lon, heading, shared)
    }

    /** Your side's lanes at a place, for a turn there (see [LaneShapes.sideLanesAt]). Not for the main thread. */
    internal fun sideLanesAt(lat: Double, lon: Double, heading: Double): LaneShapes.SideLanes? {
        val s = sq(lat, lon)
        val ways = synchronized(squares) { squares[name(s[0], s[1])] } ?: return null
        return LaneShapes.sideLanesAt(ways, lat, lon, heading)
    }
    /** Squares saved before the roads had their lanes each way ([LaneShapes.Way.more]): shown, and fetched again after a day. */
    private val early = HashSet<String>()

    private fun round(ctx: Context, lat: Double, lon: Double, dir: Int, onReady: (String) -> Unit) {
        val s = sq(lat, lon)
        // the middle square first, then the eight round it, then (tilted) two rows of three further on the way the map faces
        val need = ArrayList<IntArray>(15)
        need += s
        for (da in -1..1) for (db in -1..1) if (da != 0 || db != 0) need += intArrayOf(s[0] + da, s[1] + db)
        val ahead = ArrayList<IntArray>(6)
        if (dir >= 0) {
            // (north, north-east, east... as square steps: rows go north, columns east)
            val fa = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1)[dir]; val fb = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)[dir]
            for (k in 2..3) for (side in -1..1) ahead += intArrayOf(s[0] + k * fa - side * fb, s[1] + k * fb + side * fa)
            need += ahead
        }
        val names = need.map { name(it[0], it[1]) }
        fun has(n: String) = synchronized(squares) { squares.containsKey(n) }
        // (the older version's saved lanes, once)
        if (!oldGone) { oldGone = true; try { for (old in arrayOf("lanes", "lanes2", "lanes3", "lanes4", "lanes5", "lanes6")) java.io.File(ctx.cacheDir, old).deleteRecursively() } catch (e: Exception) { } }
        // from the device's own copy first
        var fromDisk = 0
        for (n in names) if (!has(n)) {
            val f = file(ctx, n)
            if (f.exists() && System.currentTimeMillis() - f.lastModified() < KEEP_MS) {
                try { val w = LaneShapes.load(f.readText()); synchronized(squares) { squares[n] = w; bigRoads.remove(n) }; fromDisk++
                    if (!Net.offline && System.currentTimeMillis() - f.lastModified() > DAY_MS && w.any { !it.point && !it.round } && w.none { it.more.isNotEmpty() }) early += n
                } catch (e: Exception) { }
            }
        }
        // the area the map is given lanes for: about 1.3 km round the middle, and (tilted) as much again about 2.4 km ahead. (All the
        // squares fetched, up to 10 MB of map data in a city, kept the map busy for seconds each time and the lanes didn't show)
        val kx = 111_320.0 * Math.cos(Math.toRadians(lat)); val ky = 110_540.0
        val boxes = ArrayList<DoubleArray>(2)
        boxes += doubleArrayOf(lat, lon)
        if (dir >= 0) { val b = Math.toRadians(dir * 45.0); boxes += doubleArrayOf(lat + Math.cos(b) * KEEP_AHEAD / ky, lon + Math.sin(b) * KEEP_AHEAD / kx) }
        fun near(w: LaneShapes.Way): Boolean {
            var s0 = 90.0; var n0 = -90.0; var w0 = 180.0; var e0 = -180.0
            for (i in 0 until w.pts.size / 2) { val x = w.pts[2 * i]; val y = w.pts[2 * i + 1]; if (y < s0) s0 = y; if (y > n0) n0 = y; if (x < w0) w0 = x; if (x > e0) e0 = x }
            return boxes.any { c -> n0 >= c[0] - KEEP_M / ky && s0 <= c[0] + KEEP_M / ky && e0 >= c[1] - KEEP_M / kx && w0 <= c[1] + KEEP_M / kx }
        }
        val cell = name(Math.floor(lat / (SQ_LAT / 2)).toInt(), Math.floor(lon / (SQ_LON / 2)).toInt()) + "/" + dir
        fun show() {
            val sig = names.filter { has(it) }.joinToString(",").let { if (it.isEmpty()) it else "$it@$cell" }
            if (sig.isEmpty() || sig == shown) return
            val seen = HashSet<Long>()
            val ways = ArrayList<LaneShapes.Way>()
            for (n in names) synchronized(squares) { squares[n] }?.forEach { if (near(it) && seen.add(it.id)) ways += it }
            val lh = LaneShapes.leftHand(lat, lon)
            var pieces = LaneShapes.pieces(ways, lh)
            // (the road markings: crossings, give-way lines, turn arrows)
            val marks = try { LaneShapes.markings(ways, lh) } catch (e: Exception) { emptyList() }
            var j = LaneShapes.geoJson(pieces, lat, marks)
            // (a lot of roads, as in a big city: without the faded ends, which add several pieces each, so the map isn't slowed down)
            if (j.length > 2_500_000) { pieces = LaneShapes.pieces(ways, lh, fades = false); j = LaneShapes.geoJson(pieces, lat, marks) }
            pieces.forEach { it.near(0.0, 0.0, 1.0) }; data = j; this.pieces = pieces; shown = sig
            counts = "${ways.count { !it.point }} roads near, ${pieces.size} pieces, ${marks.size} markings, ${j.length / 1024} KB, ${sig.count { it == ',' } + 1} of ${names.size} squares"
            onReady(j)
        }
        show()
        // then fetch what's missing (not again soon after a failure)
        val missing = need.filter { val n = name(it[0], it[1]); !has(n) || n in early }
        early.clear()       // (tried once: they do as they are)
        if (missing.isEmpty()) { failures = 0; note = "lanes: ready, $counts" + (if (fromDisk > 0) " ($fromDisk squares from the device's copy)" else ""); return }
        if (android.os.SystemClock.elapsedRealtime() < nextTry) return
        // (the nine round the middle in one go: a stretch of motorway with no lane count mapped takes it from the stretches either side,
        // which are often in the next square; then the ones further ahead)
        val far = missing.filter { m -> ahead.any { it[0] == m[0] && it[1] == m[1] } }
        // (the square you're in on its own first: a small, quick question that a busy server still answers)
        val mid = missing.filter { it[0] == s[0] && it[1] == s[1] }
        val groups = listOf(mid, missing.filter { m -> far.none { it === m } && mid.none { it === m } }, far)
        for (g in groups) {
            if (g.isEmpty()) continue
            note = "lanes: getting ${g.size} squares" + (if (counts.isNotEmpty() && shown.isNotEmpty()) " (showing $counts)" else "")
            try {
                fetch(ctx, g, if (g === mid) 15 else 25)
                failures = 0
                show()
                note = "lanes: ready, $counts, from $from"
            } catch (e: Exception) {
                // (those that did come, from a downloaded area, are shown all the same)
                try { show() } catch (e2: Exception) { }
                failures++
                val wait = 30_000L * Math.min(failures, 3)
                nextTry = android.os.SystemClock.elapsedRealtime() + wait
                note = "lanes: not loaded from $from (${(e.message ?: e.javaClass.simpleName).take(200)}); trying again in ${wait / 1000} s"
                // (tried again by itself, even if the map doesn't move)
                retry.postDelayed({ lastSquare = ""; want(ctx, lat, lon, 15.0, false, onReady, Math.max(dir, 0) * 45.0, if (dir >= 0) 60.0 else 0.0) }, wait + 500L)
                return
            }
        }
    }

    /** Where the last lanes came from, for the status box. */
    @Volatile private var from = ""

    /** Roads from [LaneFiles]: every square of their [blocks] is saved on the device (so driving on needs no more asking), and those of [g] kept ready. */
    private fun keepBlocks(ctx: Context, g: List<IntArray>, ways: List<LaneShapes.Way>, blocks: Set<Pair<Int, Int>>) {
        val by = HashMap<String, ArrayList<LaneShapes.Way>>()
        for ((a, b) in blocks) for (i in 0 until LaneFiles.N) for (j in 0 until LaneFiles.N) by[name(a * LaneFiles.N + i, b * LaneFiles.N + j)] = ArrayList()
        val into = HashSet<String>()
        for (w in ways) {
            into.clear()
            for (i in 0 until w.pts.size / 2) { val k = sq(w.pts[2 * i + 1], w.pts[2 * i]); into += name(k[0], k[1]) }
            for (k in into) by[k]?.add(w)
        }
        val now = g.map { name(it[0], it[1]) }.toHashSet()
        java.io.File(ctx.cacheDir, DIR).mkdirs()
        for ((k, list) in by) {
            if (k in now) synchronized(squares) { squares[k] = list; bigRoads.remove(k) }
            try { file(ctx, k).writeText(LaneShapes.save(list)) } catch (e: Exception) { }
        }
    }

    /** Fetches the roads of the squares [g] in one go, splits them into their squares (by where each road starts) and saves them. */
    private fun fetch(ctx: Context, all: List<IntArray>, secs: Int) {
        var g = all
        // the app's own storage first: quick, and it doesn't depend on the free servers
        try {
            val got = LaneFiles.fetch(ctx, g)
            if (got.second.isNotEmpty()) { keepBlocks(ctx, g, got.first, got.second); from = "Horizon's files or a downloaded area" }
            // (only the squares it has nothing for are asked elsewhere)
            g = g.filter { val b = LaneFiles.blockOf(it); (b[0] to b[1]) !in got.second }
            if (g.isEmpty()) return
            from = "Overpass (not in Horizon's files)"
        } catch (e: Exception) { from = "Overpass (Horizon's files: ${Overpass.brief(e)})" }
        val s = g.minOf { it[0] } * SQ_LAT; val w = g.minOf { it[1] } * SQ_LON
        val n = (g.maxOf { it[0] } + 1) * SQ_LAT; val e = (g.maxOf { it[1] } + 1) * SQ_LON
        val bb = String.format(java.util.Locale.US, "%.5f,%.5f,%.5f,%.5f", s, w, n, e)
        // (slip roads always; main roads only with a lane count, as the others are drawn as before)
        // (the area on each search, not for the whole query: set for the whole query, the server also cuts each road's shape off at
        // its edge, and the roads came back with gaps)
        // (main roads with no lane count too: a stretch without one takes it from the same road either side, see LaneShapes.guessLanes;
        // with none to take, it isn't drawn)
        // (smaller roads and their slip roads only with a lane count; roundabouts always. Then the painted crossings and the give-way and stop
        // lines, with the roads they are on, for the road's direction there)
        val q = "[out:json][timeout:$secs];(way[\"highway\"~\"^(motorway|motorway_link|trunk|trunk_link|primary)$\"]($bb);" +
            "way[\"highway\"~\"^(primary_link|secondary|secondary_link|tertiary|tertiary_link)$\"][\"lanes\"]($bb);" +
            "way[\"junction\"~\"^(roundabout|circular)$\"][\"highway\"~\"^(secondary|tertiary|unclassified|residential)$\"]($bb);)->.r;" +
            "(node[\"highway\"=\"crossing\"][\"crossing\"~\"^(zebra|uncontrolled|marked)$\"]($bb);node[\"highway\"=\"crossing\"][\"crossing_ref\"=\"zebra\"]($bb);" +
            "node[\"highway\"~\"^(give_way|stop)$\"]($bb);)->.n;" +
            "way(bn.n)[\"highway\"~\"^(trunk|primary|secondary|tertiary|unclassified|residential|living_street|service)$\"]->.w;" +
            "(.r;.w;);out geom qt;.n out qt;"
        val ways = LaneShapes.waysFrom(Overpass.heavyQuery(q, connectMs = 6000, readMs = (secs + 5) * 1000, tries = 4, urgent = true))
        val by = HashMap<String, MutableList<LaneShapes.Way>>()
        for (x in g) by[name(x[0], x[1])] = ArrayList()
        // (each road in every square it passes through, so a long one starting outside the area still shows; shown once, by its number)
        for (wy in ways) {
            val into = HashSet<String>()
            for (i in 0 until wy.pts.size / 2) { val k = sq(wy.pts[2 * i + 1], wy.pts[2 * i]); into += name(k[0], k[1]) }
            for (k in into) by[k]?.add(wy)
        }
        java.io.File(ctx.cacheDir, DIR).mkdirs()
        for ((k, list) in by) {
            synchronized(squares) { squares[k] = list; bigRoads.remove(k) }
            // (an empty square isn't saved: some free servers answer "nothing here" for places they simply don't have, and that then hid
            // the lanes there for 30 days)
            if (list.isNotEmpty()) try { file(ctx, k).writeText(LaneShapes.save(list)) } catch (e: Exception) { }
        }
    }
}
