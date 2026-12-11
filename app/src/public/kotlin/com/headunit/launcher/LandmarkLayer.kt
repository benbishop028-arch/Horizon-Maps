package com.headunit.launcher

import android.content.Context
import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.Matrix
import org.json.JSONArray
import org.maplibre.geojson.Feature
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Polygon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Real 3D landmark models drawn inside the MapLibre map, as one of the map's own layers (a MapLibre "custom layer": MapLibre Native has no
 * model layer). MapLibre calls [nativeRender] on its drawing thread, in its own drawing order, through a tiny native bridge
 * (src/main/cpp/landmark_layer.cpp), so the landmarks move exactly with the map, are drawn under the map's labels, and share its frame.
 * The models are flat-shaded triangle meshes converted from Codriver's CC BY 4.0 models (assets/landmarks/CREDITS.txt) and from the
 * downloadable CC0 landmarks library ([LandmarkStore]), blended into the map's building colour. Simplified copies of the map's own buildings
 * around each landmark are drawn into the depth buffer only, so buildings in front hide it. They fade in with the map's buildings.
 */
class LandmarkLayer(ctx: Context, private val onLoaded: (Int) -> Unit) {
    private val context: Context = ctx.applicationContext

    /** Set by the map: asks it to draw a new frame (after a model loaded). Called from any thread. */
    @Volatile var repaint: (() -> Unit)? = null
    private fun requestRender() { repaint?.invoke() }

    /** The map view's height in pixels (to tell whether MapLibre's sizes are in pixels or points). */
    @Volatile var viewHeightPx = 0
    @Volatile var viewWidthPx = 0
    @Volatile private var given = ""   // what MapLibre passes each frame (for the status box, refreshed now and then)
    /** How the landmarks are being placed (for the status line). */
    @Volatile var drawMode = "waiting for the map"
    /** Set by the map: whether the layer was added (for the status line). */
    @Volatile var layerState = "not added"
    @Volatile private var initState = "not started"
    @Volatile private var frames = 0
    @Volatile private var drawnLast = 0
    @Volatile private var glErr = 0
    @Volatile private var initDetail = ""
    @Volatile private var initTries = 0
    private var lastTryFrame = -1000
    private var rFar = 0; private var rBehind = 0; private var rOff = 0; private var rSmall = 0; private var rOk = 0
    @Volatile private var why = ""
    @Volatile private var glState = ""
    @Volatile private var lastEx = ""      // the last problem thrown while drawing (class, message, where)
    @Volatile private var completed = 0    // frames in which the drawing ran to its end
    @Volatile private var nInit = 0; @Volatile private var nLost = 0; @Volatile private var nDeinit = 0
    @Volatile private var earlyExit = ""   // why the last frame stopped early, if it did
    /** True once the landmarks can be drawn (the map's work for them, such as finding the buildings in front, is skipped until then). */
    val drawing: Boolean get() = prog != 0
    /** One line about the landmark layer, for the status box (so a problem on a phone can be seen in a screenshot). */
    fun diag(): String = "layer $layerState, $initState" + (if (initTries > 1) " (try $initTries)" else "") + ", frames $frames, drawn $drawnLast" +
        (if (glErr != 0) ", GL error 0x" + Integer.toHexString(glErr) else "") + ", $drawMode" + (if (initDetail.isNotEmpty()) "\n$initDetail" else "") +
        (if (given.isNotEmpty()) "\nmap gives: $given" else "") + (if (why.isNotEmpty()) "\n$why" else "") +
        "\nprogram ${if (prog != 0) "ok" else "none"} (made $nInit, map's first step ${try { firstCalls() } catch (e: Throwable) { -1L }}, removed $nDeinit), ran to the end $completed of $frames frames" + (if (earlyExit.isNotEmpty()) ", stopped early: $earlyExit" else "") +
        (if (glState.isNotEmpty()) "\n$glState" else "") + (if (lastEx.isNotEmpty()) "\nerror: $lastEx" else "")

    /** One landmark. Its triangles are only read from the app's files while the map is near it (see [ensureNear]). */
    private class Model(val id: String, val lat: Double, val lon: Double, val remote: Boolean) {
        @Volatile var data: ByteBuffer? = null
        @Volatile var count = 0
        @Volatile var q = 1f
        @Volatile var top = 1f
        @Volatile var loading = false
        @Volatile var evict = false
        // simplified copies of the map's own buildings around this landmark, drawn into the depth buffer only, so buildings in front hide it
        @Volatile var occ: ByteBuffer? = null
        @Volatile var occN = 0
        @Volatile var occVer = 0
        var occVbo = 0; var occVboVer = -1
        @Volatile var asked = false   // (a library model whose download has been started)
        var vbo = 0
        val mx = (lon + 180.0) / 360.0
        val my = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    }

    /** The map's camera as of its last frame (written on the main thread, read on the drawing thread). */
    private class Cam(val lat: Double, val lon: Double, val zoom: Double, val bearing: Double, val tilt: Double)
    @Volatile private var cam: Cam? = null

    private val models = CopyOnWriteArrayList<Model>()
    companion object {
        private const val MAX_IN_MEMORY = 40; private const val OCC_Q = 0.02f; private const val OCC_RANGE = 400.0; private const val OCC_MAX = 100; private const val OCC_KEEP = 10

        /** False if the native bridge couldn't be loaded (then no landmarks are drawn; the status line says so). */
        val available: Boolean = try { System.loadLibrary("landmarklayer"); true } catch (e: Throwable) { false }

        /** A native layer host for [target] (handed to MapLibre's CustomLayer, which then owns it). */
        @JvmStatic external fun createHost(target: Any): Long
        @JvmStatic external fun firstCalls(): Long
    }

    /** The map's own building colour (day or night); the models are blended towards it so they sit in the map like Mapbox's do. */
    @Volatile private var tint = floatArrayOf(0.89f, 0.85f, 0.80f)
    @Volatile private var night = 0f
    fun setLook(dark: Boolean, hex: String) {
        val c = android.graphics.Color.parseColor(hex)
        tint = floatArrayOf(android.graphics.Color.red(c) / 255f, android.graphics.Color.green(c) / 255f, android.graphics.Color.blue(c) / 255f)
        night = if (dark) 1f else 0f
        requestRender()
    }

    fun setCamera(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double) {
        cam = Cam(lat, lon, zoom, bearing, tilt)
        ensureNear(lat, lon, zoom)
    }

    private val loader = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "landmark-loader").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private var assets: AssetManager? = null
    private var lastEnsureLat = 999.0; private var lastEnsureLon = 999.0

    private val known = HashSet<String>()   // (only touched on the loader thread)

    /** Reads the landmark list (not the models themselves) in the background. */
    fun load(assets: AssetManager) {
        this.assets = assets
        sync()
    }

    /** Picks up landmarks newly listed by the downloadable library (called after the library lists a new area). */
    fun sync() {
        loader.execute {
            try {
                var n = 0
                for (e in LandmarkIndex.get(context)) if (known.add(e.id)) { models += Model(e.id, e.lat, e.lon, e.remote); n++ }
                if (n > 0) onLoaded(models.size)
                cam?.let { ensureNear(it.lat, it.lon, it.zoom, true) }
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmarks: ${e.javaClass.simpleName} ${e.message?.take(60)}" }
        }
    }

    /**
     * Keeps only the models near the map in memory (within 4 km are read; ones further than 8 km are let go), so hundreds of landmarks
     * don't fill a slow head unit's memory. Called when the camera has moved a fair way; the reading happens in the background.
     */
    private fun ensureNear(lat: Double, lon: Double, zoom: Double, force: Boolean = false) {
        if (zoom < 12.0 || models.isEmpty()) return
        // (further out, more of the map is in view: look further for landmarks, up to 6.5 km at zoom 12)
        val reachM = 2500.0 + Math.max(0.0, Math.min(3.0, 15.0 - zoom)) * 1350.0
        if (!force && LandmarkIndex.metres(lat, lon, lastEnsureLat, lastEnsureLon) < 400.0) return
        lastEnsureLat = lat; lastEnsureLon = lon
        LandmarkStore.nearTiles(context, lat, lon)   // (asks the library about this area; returns at once)
        loader.execute {
            val am = assets ?: return@execute
            var inMemory = 0
            val want = ArrayList<Pair<Double, Model>>()
            for (m in models) {
                val d = LandmarkIndex.metres(lat, lon, m.lat, m.lon)
                if (d > reachM + 2500.0) { if (m.data != null && !m.evict) { m.evict = true; requestRender() } ; continue }
                if (m.data != null) { inMemory++; continue }
                if (d <= reachM && !m.loading) want.add(Pair(d, m))
            }
            // nearest first, and never more than MAX_IN_MEMORY models at once (a slow head unit's memory)
            want.sortBy { it.first }
            for ((_, m) in want) {
                if (inMemory >= MAX_IN_MEMORY) break
                if (m.remote && !LandmarkStore.isCached(context, m.id)) {
                    if (!m.asked) { m.asked = true; LandmarkStore.fetchModel(context, m.id) { ok -> if (ok) { m.asked = false; loader.execute { readInto(m, am); MapLibreEngine.libraryChanged() } } else m.asked = false } }
                    continue
                }
                if (readInto(m, am)) inMemory++
            }
        }
    }

    /** Reads one model into memory (from the app's files for bundled ones, from the library's downloads for the others). Loader thread. */
    private fun readInto(m: Model, am: AssetManager): Boolean {
        if (m.data != null || m.loading) return m.data != null
        m.loading = true
        try {
            val raw = if (m.remote) LandmarkStore.readModel(context, m.id) ?: return false else am.open("landmarks/${m.id}.lm").use { it.readBytes() }
            val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val n = bb.getInt(0)
            val buf = ByteBuffer.allocateDirect(n * 12).order(ByteOrder.nativeOrder())
            buf.put(raw, 12, n * 12); buf.position(0)
            m.q = bb.getFloat(4); m.top = bb.getFloat(8); m.count = n
            m.evict = false
            m.data = buf
            requestRender()
            return true
        } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmark ${m.id}: ${e.javaClass.simpleName}"; return false }
        finally { m.loading = false }
    }

    // ---- the map's own buildings as hiding shapes ----

    class OccTarget(val id: String, val lat: Double, val lon: Double)

    /** Landmarks that are drawn now and near the map's centre (nearest first), for the map to look up the buildings around ([onlyMissing]: only those without any yet). */
    fun occlusionTargets(lat: Double, lon: Double, max: Int, onlyMissing: Boolean): List<OccTarget> {
        val l = ArrayList<Pair<Double, Model>>()
        for (m in models) {
            if (m.data == null || (onlyMissing && m.occ != null)) continue
            val d = LandmarkIndex.metres(lat, lon, m.lat, m.lon)
            if (d < 2500.0) l.add(Pair(d, m))
        }
        l.sortBy { it.first }
        return l.take(max).map { OccTarget(it.second.id, it.second.lat, it.second.lon) }
    }

    private val occOrder = ArrayList<Model>()   // (loader thread only) oldest first

    /**
     * The map's building blocks around landmark [id] (the rendered features of its building layer, from the map), as simple walls and roofs for the
     * depth buffer. Heights follow the map's own rule at [zoom] (rising out of the ground between zoom 14.1 and 15.1). Built in the background.
     */
    fun setOccluders(id: String, zoom: Double, feats: List<Feature>) {
        loader.execute {
            try {
                val m = models.firstOrNull { it.id == id } ?: return@execute
                val t = Math.min(1.0, Math.max(0.0, zoom - 14.1))
                // the landmark's own outline: a building block that overlaps it is the landmark's own building (hidden in the map, or about to be),
                // so it must not become a hiding shape (it would cut the landmark itself)
                val own = LandmarkIndex.get(context).firstOrNull { it.id == id }?.footprint
                fun insideOwn(lon: Double, lat: Double): Boolean {
                    if (own == null) return false
                    for (k in 0 until own.length()) {
                        val r = own.optJSONArray(k) ?: continue
                        var c = false; var j = r.length() - 1
                        for (i in 0 until r.length()) {
                            val a = r.getJSONArray(i); val b = r.getJSONArray(j)
                            if ((a.getDouble(1) > lat) != (b.getDouble(1) > lat) &&
                                lon < (b.getDouble(0) - a.getDouble(0)) * (lat - a.getDouble(1)) / (b.getDouble(1) - a.getDouble(1)) + a.getDouble(0)) c = !c
                            j = i
                        }
                        if (c) return true
                    }
                    return false
                }
                fun ringInside(ring: List<org.maplibre.geojson.Point>, lon: Double, lat: Double): Boolean {
                    var c = false; var j = ring.size - 1
                    for (i in ring.indices) {
                        val a = ring[i]; val b = ring[j]
                        if ((a.latitude() > lat) != (b.latitude() > lat) &&
                            lon < (b.longitude() - a.longitude()) * (lat - a.latitude()) / (b.latitude() - a.latitude()) + a.longitude()) c = !c
                        j = i
                    }
                    return c
                }
                val kx = 111320.0 * Math.cos(Math.toRadians(m.lat)); val ky = 110574.0
                val out = java.io.ByteArrayOutputStream()
                val rec = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder())
                var verts = 0; var buildings = 0
                fun v(x: Double, y: Double, z: Double) {
                    rec.clear()
                    rec.putShort(Math.round(x / OCC_Q).coerceIn(-32767L, 32767L).toInt().toShort())
                    rec.putShort(Math.round(y / OCC_Q).coerceIn(-32767L, 32767L).toInt().toShort())
                    rec.putShort(Math.round(z / OCC_Q).coerceIn(-32767L, 32767L).toInt().toShort())
                    rec.put(0.toByte()).put(0.toByte()).put(127.toByte()).put(200.toByte()).put(200.toByte()).put(200.toByte())
                    out.write(rec.array(), 0, 12); verts++
                }
                fun building(ring: List<org.maplibre.geojson.Point>, base: Double, top: Double) {
                    val n0 = ring.size - (if (ring.size > 1 && ring.first().longitude() == ring.last().longitude() && ring.first().latitude() == ring.last().latitude()) 1 else 0)
                    if (n0 < 3 || n0 > 150) return
                    val px = DoubleArray(n0) { (ring[it].longitude() - m.lon) * kx }
                    val py = DoubleArray(n0) { -(ring[it].latitude() - m.lat) * ky }
                    if (px.any { Math.abs(it) > OCC_RANGE } || py.any { Math.abs(it) > OCC_RANGE }) return
                    for (i in 0 until n0) {
                        val j = (i + 1) % n0
                        v(px[i], py[i], base); v(px[j], py[j], base); v(px[j], py[j], top)
                        v(px[i], py[i], base); v(px[j], py[j], top); v(px[i], py[i], top)
                    }
                    val tri = triangulate(px, py)
                    var k = 0
                    while (k + 2 < tri.size) { v(px[tri[k]], py[tri[k]], top); v(px[tri[k + 1]], py[tri[k + 1]], top); v(px[tri[k + 2]], py[tri[k + 2]], top); k += 3 }
                    buildings++
                }
                // nearest first, so the cap keeps the ones that matter
                val items = ArrayList<Triple<Double, List<org.maplibre.geojson.Point>, Pair<Double, Double>>>()
                for (f in feats) {
                    val h0 = f.getNumberProperty("render_height")?.toDouble() ?: 5.0
                    val base = f.getNumberProperty("render_min_height")?.toDouble() ?: 0.0
                    val hh = if (h0 >= 4.5 && h0 <= 6.5 && base == 0.0) 9.0 else h0
                    val top = Math.max(base, hh * t)
                    if (top <= 0.5) continue
                    val rings = ArrayList<List<org.maplibre.geojson.Point>>()
                    when (val g = f.geometry()) {
                        is Polygon -> g.coordinates().firstOrNull()?.let { rings.add(it) }
                        is MultiPolygon -> for (poly in g.coordinates()) poly.firstOrNull()?.let { rings.add(it) }
                        else -> {}
                    }
                    for (r in rings) {
                        if (r.isEmpty()) continue
                        if (ringInside(r, m.lon, m.lat) || r.any { insideOwn(it.longitude(), it.latitude()) }) continue
                        val d = LandmarkIndex.metres(m.lat, m.lon, r[0].latitude(), r[0].longitude())
                        items.add(Triple(d, r, Pair(base, top)))
                    }
                }
                items.sortBy { it.first }
                for (e in items) { if (buildings >= OCC_MAX) break; building(e.second, e.third.first, e.third.second) }
                val bytes = out.toByteArray()
                val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()); buf.put(bytes); buf.position(0)
                m.occ = if (verts > 0) buf else null; m.occN = verts; m.occVer++
                occOrder.remove(m); occOrder.add(m)
                while (occOrder.size > OCC_KEEP) { val old = occOrder.removeAt(0); old.occ = null; old.occN = 0; old.occVer++ }
                requestRender()
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "occluders: ${e.javaClass.simpleName}" }
        }
    }

    /** Ear-clipping: the triangles (as index triples) that fill a simple outline. Roofs of big or odd outlines may be rough; they only hide things. */
    private fun triangulate(px: DoubleArray, py: DoubleArray): IntArray {
        val n = px.size
        if (n < 3) return IntArray(0)
        var area = 0.0
        for (i in 0 until n) { val j = (i + 1) % n; area += px[i] * py[j] - px[j] * py[i] }
        val idx = ArrayList<Int>(n)
        if (area > 0) for (i in 0 until n) idx.add(i) else for (i in n - 1 downTo 0) idx.add(i)
        val res = ArrayList<Int>((n - 2) * 3)
        fun inTri(x: Double, y: Double, a: Int, b: Int, c: Int): Boolean {
            val d1 = (x - px[b]) * (py[a] - py[b]) - (px[a] - px[b]) * (y - py[b])
            val d2 = (x - px[c]) * (py[b] - py[c]) - (px[b] - px[c]) * (y - py[c])
            val d3 = (x - px[a]) * (py[c] - py[a]) - (px[c] - px[a]) * (y - py[a])
            return !((d1 < 0 || d2 < 0 || d3 < 0) && (d1 > 0 || d2 > 0 || d3 > 0))
        }
        var guard = 0
        while (idx.size > 3 && guard++ < n * n) {
            var clipped = false
            for (k in 0 until idx.size) {
                val a = idx[(k + idx.size - 1) % idx.size]; val b = idx[k]; val c = idx[(k + 1) % idx.size]
                val cross = (px[b] - px[a]) * (py[c] - py[a]) - (py[b] - py[a]) * (px[c] - px[a])
                // (the list was put in counter-clockwise order above, so a corner that can be cut off turns the same way)
                if (cross <= 1e-9) continue
                var inside = false
                for (q in idx) { if (q == a || q == b || q == c) continue; if (inTri(px[q], py[q], a, b, c)) { inside = true; break } }
                if (inside) continue
                res.add(a); res.add(b); res.add(c); idx.removeAt(k); clipped = true; break
            }
            if (!clipped) break
        }
        if (idx.size >= 3) { for (k in 1 until idx.size - 1) { res.add(idx[0]); res.add(idx[k]); res.add(idx[k + 1]) } }   // (what's left: a fan)
        return res.toIntArray()
    }

    /** How many landmarks are in memory right now (for the status line). */
    fun loadedCount(): Int = models.count { it.data != null }

    // ---- drawing: called by MapLibre on its own drawing thread, inside its frame (through the native bridge) ----

    private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMvp = 0; private var uQ = 0; private var uTop = 0; private var uTint = 0; private var uNight = 0; private var uLight = 0; private var uAlpha = 0
    private val vp = FloatArray(16); private val mv = FloatArray(16); private val tmp = FloatArray(16); private val tv = FloatArray(4); private val tc = FloatArray(4)
    private val P = DoubleArray(16); private val M = DoubleArray(16)
    // (MapLibre's own projection is used once it has been checked against ours; until then, and if it never checks out, ours is used)
    private var useMap = false; private var zMetres = true; private var agreed = 0

    private val vs = """
        precision highp float;
        uniform mat4 u_mvp; uniform float u_q; uniform vec3 u_light;
        attribute vec4 a_pos; attribute vec4 a_nrm; attribute vec4 a_col;
        varying float v_l; varying float v_h; varying vec3 v_c; varying float v_nz;
        void main() {
          vec3 p = a_pos.xyz * u_q;
          gl_Position = u_mvp * vec4(p, 1.0);
          v_c = a_col.rgb;
          vec3 n = normalize(a_nrm.xyz + vec3(0.0, 0.0, 0.0001));
          float d = max(dot(n, u_light), 0.0);
          v_l = 0.62 + 0.38 * d; v_h = p.z; v_nz = n.z;
        }""".trimIndent()
    private val fs = """
        precision mediump float;
        uniform float u_top; uniform vec3 u_tint; uniform float u_night; uniform float u_alpha;
        varying float v_l; varying float v_h; varying vec3 v_c; varying float v_nz;
        void main() {
          // like Mapbox's landmarks: not the real colours but blended into the map's building colour, keeping some of the model's colour and shade
          float lum = dot(v_c, vec3(0.299, 0.587, 0.114));
          vec3 soft = mix(vec3(lum), v_c, 0.6);
          float up = clamp(v_h / u_top, 0.0, 1.0);
          vec3 day = mix(u_tint, soft, 0.34) + (lum - 0.35) * 0.24;
          // at night Mapbox's landmarks are floodlit: pale, a little warm, brighter towards the top, standing out from the dark city
          vec3 lit = mix(vec3(0.66, 0.66, 0.70), soft, 0.25) * (0.78 + 0.34 * up) + (lum - 0.35) * 0.18;
          vec3 col = mix(day, lit, u_night);
          // windows (dark, grey, on upright walls) are blue by day and lit warm at night, as in Mapbox's landmarks
          float sat = max(v_c.r, max(v_c.g, v_c.b)) - min(v_c.r, min(v_c.g, v_c.b));
          float glass = (1.0 - smoothstep(0.42, 0.56, lum)) * (1.0 - smoothstep(0.14, 0.26, sat)) * (1.0 - smoothstep(0.25, 0.5, abs(v_nz)));
          // (the downloadable library marks its window parts with pure blue)
          glass = max(glass, step(0.95, v_c.b) * step(v_c.r, 0.05) * step(v_c.g, 0.05));
          col = mix(col, mix(vec3(0.60, 0.74, 0.90), vec3(0.93, 0.80, 0.52), u_night), glass * mix(1.0, 0.85, u_night));
          float k = mix(0.78, 0.86, u_night) + (1.0 - mix(0.78, 0.86, u_night)) * v_l;
          col *= k * (0.92 + 0.08 * up);
          gl_FragColor = vec4(clamp(col, 0.0, 1.0) * u_alpha, u_alpha);   // (premultiplied)
        }""".trimIndent()

    private fun shader(type: Int, src: String): Int {
        val kind = if (type == GLES20.GL_VERTEX_SHADER) "vertex" else "fragment"
        val s = GLES20.glCreateShader(type)
        if (s == 0) {
            // (no shader at all: usually no drawing context on this thread at this moment; it's tried again from a drawing call)
            val ctxNow = try { if (android.opengl.EGL14.eglGetCurrentContext() == android.opengl.EGL14.EGL_NO_CONTEXT) "none" else "yes" } catch (e: Throwable) { "?" }
            initDetail = "$kind shader not created: GL error 0x" + Integer.toHexString(GLES20.glGetError()) + ", drawing context $ctxNow"
            return 0
        }
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = (GLES20.glGetShaderInfoLog(s) ?: "").trim()
            initDetail = "$kind shader: " + (if (log.isEmpty()) "no message" else log.take(140)) + "; GL " + (GLES20.glGetString(GLES20.GL_VERSION) ?: "?").take(40)
            GLES20.glDeleteShader(s); return 0
        }
        return s
    }

    /** MapLibre: the layer was added (its drawing context is current). */
    fun nativeInit() {
        initTries++; nInit++; lastTryFrame = frames
        try {
            prog = 0
            for (m in models) { m.vbo = 0; m.occVbo = 0; m.occVboVer = -1 }
            val v = shader(GLES20.GL_VERTEX_SHADER, vs); val f = shader(GLES20.GL_FRAGMENT_SHADER, fs)
            if (v == 0 || f == 0) { if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f); initState = "shader failed"; return }
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            GLES20.glDeleteShader(v); GLES20.glDeleteShader(f)
            aPos = GLES20.glGetAttribLocation(p, "a_pos"); aNrm = GLES20.glGetAttribLocation(p, "a_nrm"); aCol = GLES20.glGetAttribLocation(p, "a_col")
            uMvp = GLES20.glGetUniformLocation(p, "u_mvp"); uQ = GLES20.glGetUniformLocation(p, "u_q"); uTop = GLES20.glGetUniformLocation(p, "u_top")
            uTint = GLES20.glGetUniformLocation(p, "u_tint"); uNight = GLES20.glGetUniformLocation(p, "u_night"); uLight = GLES20.glGetUniformLocation(p, "u_light"); uAlpha = GLES20.glGetUniformLocation(p, "u_alpha")
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] == 0) { initDetail = "link: " + (GLES20.glGetProgramInfoLog(p) ?: "").trim().take(140); GLES20.glDeleteProgram(p); initState = "link failed"; return }
            prog = p
            initState = "ready"; initDetail = ""
        } catch (e: Throwable) { initState = "init ${e.javaClass.simpleName}" }
    }

    /** MapLibre: its drawing context was lost (the buffers went with it; the models in memory are uploaded again). */
    fun nativeContextLost() {
        // (MapLibre's OpenGL build says this on nearly every frame without the context really being lost, so it is only counted: acting on
        // it threw away the program and every model's buffers each frame. A real loss makes it call initialize again, which re-makes them.)
        nLost++
    }

    /** MapLibre: the layer is being removed (its drawing context is current). */
    fun nativeDeinit() {
        nDeinit++
        try {
            for (m in models) {
                if (m.vbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.vbo), 0); m.vbo = 0 }
                if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0; m.occVboVer = -1 }
            }
            if (prog != 0) GLES20.glDeleteProgram(prog)
        } catch (e: Throwable) { }
        prog = 0
    }

    /**
     * MapLibre: draw now. [p]: width, height, latitude, longitude, zoom, bearing, pitch, field of view, then the map's 4x4 projection
     * (column by column, for world positions in the map's pixels at this zoom).
     */
    fun nativeRender(p: DoubleArray) {
        frames++
        // set up (again) from inside a drawing call, where the map's drawing context is surely current: MapLibre may announce the layer
        // before that, and a failed set-up is retried a few times, a second apart, rather than every frame (which would slow the map)
        // (straight away if the last set-up worked and the program was dropped since: the map may only be re-making its drawing state)
        if (prog == 0 && frames - lastTryFrame >= (if (initState == "ready") 3 else 60)) nativeInit()
        try { draw(p) } catch (e: Throwable) {
            drawMode = "draw ${e.javaClass.simpleName}"
            val at = e.stackTrace.firstOrNull { it.className.contains("headunit") }
            lastEx = e.javaClass.simpleName + ": " + (e.message ?: "").take(60) + (if (at != null) " at ${at.fileName}:${at.lineNumber}" else "")
        }
    }

    /** Our own camera maths (the map's, as in mapbox-gl-js), camera-centred, in points; used until MapLibre's projection checks out, and to check it. */
    private fun ownMatrix(wp: Double, hp: Double, fov: Double, tilt: Double, bearing: Double) {
        val camDist = 0.5 * hp / Math.tan(fov / 2)
        Matrix.perspectiveM(vp, 0, Math.toDegrees(fov).toFloat(), (wp / hp).toFloat(), (hp / 50).toFloat(), (camDist * 12).toFloat())
        Matrix.scaleM(vp, 0, 1f, -1f, 1f)
        Matrix.translateM(vp, 0, 0f, 0f, -camDist.toFloat())
        Matrix.rotateM(vp, 0, tilt.toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(vp, 0, (-bearing).toFloat(), 0f, 0f, 1f)
    }

    /** Screen position (x, y in -1..1) of a point through MapLibre's projection [P]: world pixels x, y and height z. */
    private fun ndcMap(x: Double, y: Double, z: Double, out: DoubleArray) {
        val cx = P[0] * x + P[4] * y + P[8] * z + P[12]
        val cy = P[1] * x + P[5] * y + P[9] * z + P[13]
        val cw = P[3] * x + P[7] * y + P[11] * z + P[15]
        out[0] = cx / cw; out[1] = cy / cw; out[2] = cw
    }
    private fun ndcOwn(x: Float, y: Float, z: Float, out: DoubleArray) {
        tv[0] = x; tv[1] = y; tv[2] = z; tv[3] = 1f
        Matrix.multiplyMV(tc, 0, vp, 0, tv, 0)
        out[0] = (tc[0] / tc[3]).toDouble(); out[1] = (tc[1] / tc[3]).toDouble(); out[2] = tc[3].toDouble()
    }
    private val a1 = DoubleArray(3); private val a2 = DoubleArray(3)
    private var drawn = 0

    private fun draw(p: DoubleArray) {
        val c = cam
        if (frames % 120 == 1) given = String.format(java.util.Locale.US, "%.0f x %.0f, %.3f %.3f, zoom %.2f, bearing %.0f, tilt %.0f, fov %.2f", p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7]) +
            (if (c != null) String.format(java.util.Locale.US, "; camera zoom %.2f", c.zoom) else "")
        // the zoom, centre and tilt come from the map's camera as last copied (the numbers MapLibre passes here didn't match it on a phone);
        // MapLibre's own numbers are used only if there is no camera yet
        // (MapLibre's numbers, when they match the map view's size and the camera's zoom, are used as they are exactly this frame's)
        val fromMap = viewHeightPx > 0 && p[1] > 1 && Math.abs(p[2]) <= 85 && p[4] > 1 && p[4] < 23 &&
            (Math.abs(p[1] - viewHeightPx) < 2 || Math.abs(p[1] - viewHeightPx / context.resources.displayMetrics.density) < 2) &&
            (c == null || Math.abs(p[4] - c.zoom) < 1.0)
        val zoom = if (fromMap) p[4] else c?.zoom ?: p[4]
        // like Mapbox's landmarks, the models fade in (not grow) as you zoom in, fully solid by zoom 13.5 (before the ordinary 3D buildings)
        val t = Math.min(1.0, Math.max(0.0, (zoom - 12.8) / 0.7))
        val alpha = (t * t * (3 - 2 * t)).toFloat()
        for (m in models) if (m.evict) {   // models the map has moved away from: let go of their buffers
            if (m.vbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.vbo), 0); m.vbo = 0 }
            if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0 }
            m.occ = null; m.occN = 0
            m.data = null; m.count = 0; m.evict = false
        }
        if (prog == 0 || models.isEmpty() || alpha <= 0.01f) {
            drawnLast = 0; earlyExit = if (prog == 0) "no program" else if (models.isEmpty()) "no models" else "zoom ${"%.2f".format(java.util.Locale.US, zoom)} too far out"
            if (prog != 0) drawMode = if (alpha <= 0.01f) "zoom in to see them" else drawMode; return
        }
        earlyExit = ""

        // sizes in points (MapLibre may give pixels)
        val density = context.resources.displayMetrics.density.toDouble()
        var wp = p[0]; var hp = p[1]
        val vh = viewHeightPx.toDouble(); val vw = viewWidthPx.toDouble()
        val plausible = vh > 0 && (Math.abs(hp - vh) < 2 || Math.abs(hp - vh / density) < 2)
        if (vh > 0 && !plausible) { wp = vw; hp = vh }
        if (vh > 0 && density > 1.01 && Math.abs(hp - vh) < Math.abs(hp - vh / density)) { wp /= density; hp /= density }
        if (wp < 1 || hp < 1) { earlyExit = "no screen size"; return }
        val fov = if (plausible && p[7] > 3.2 && p[7] < 120) Math.toRadians(p[7]) else if (plausible && p[7] > 0.05 && p[7] < 2.5) p[7] else 0.6435011087932844
        val clat = if (fromMap) p[2] else c?.lat ?: p[2]; val clon = if (fromMap) p[3] else c?.lon ?: p[3]
        val worldSize = 512.0 * Math.pow(2.0, zoom)
        val cx = (clon + 180.0) / 360.0
        val cy = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(clat) / 2)) / (2 * Math.PI)
        val tilt = c?.tilt ?: p[6]; val bearing = c?.bearing ?: 0.0
        ownMatrix(wp, hp, fov, tilt, bearing)
        for (i in 0 until 16) P[i] = p[8 + i]

        // check MapLibre's projection against ours (both from this frame's centre; ours uses the camera's tilt and bearing as last seen, so only
        // while those agree): a point 100 m east, and 100 m up (in metres or in pixels)
        val ppm0 = worldSize / (40075016.686 * Math.cos(Math.toRadians(clat)))
        if (!useMap) {
            val X = cx * worldSize; val Y = cy * worldSize; val d = 100 * ppm0
            ndcMap(X + d, Y, 0.0, a1); ndcOwn(d.toFloat(), 0f, 0f, a2)
            val okXY = a1[2] > 0 && Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
            ndcMap(X, Y + d, 0.0, a1); ndcOwn(0f, d.toFloat(), 0f, a2)
            val okXY2 = okXY && Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
            if (okXY2) {
                ndcOwn(0f, 0f, d.toFloat(), a2)
                ndcMap(X, Y, 100.0, a1); val mOk = Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
                ndcMap(X, Y, d, a1); val pOk = Math.abs(a1[0] - a2[0]) < 0.03 && Math.abs(a1[1] - a2[1]) < 0.03
                if (mOk || pOk) { zMetres = mOk; if (++agreed >= 3) useMap = true } else agreed = 0
            } else agreed = 0
            drawMode = if (useMap) "in the map" else "in the map (own camera)"
        } else drawMode = "in the map"

        // the state MapLibre leaves can be anything: set everything we rely on
        if (frames % 120 == 2) {
            val vp4 = IntArray(4); GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, vp4, 0)
            val fb = IntArray(1); GLES20.glGetIntegerv(GLES30.GL_FRAMEBUFFER_BINDING, fb, 0)
            val db = IntArray(1); GLES20.glGetIntegerv(GLES20.GL_DEPTH_BITS, db, 0)
            glState = "viewport ${vp4[0]},${vp4[1]} ${vp4[2]}x${vp4[3]} (view ${viewWidthPx}x${viewHeightPx}), framebuffer ${fb[0]}, depth bits ${db[0]}"
        }
        // draw over the whole map view, whatever viewport the map last left (its numbers for this layer arrive as zeros)
        if (viewWidthPx > 0 && viewHeightPx > 0) GLES20.glViewport(0, 0, viewWidthPx, viewHeightPx)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthRangef(0f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        val reach = hp * 10   // (the view at 60 degrees tilt reaches about this far, in map points)
        GLES20.glUseProgram(prog)
        val tn = tint; GLES20.glUniform3f(uTint, tn[0], tn[1], tn[2]); GLES20.glUniform1f(uNight, night)
        // the same light as the map's buildings (a fixed direction on the screen, so it turns with the map)
        val az = Math.toRadians(MapLibreEngine.LIGHT_AZIMUTH + 90.0); val po = Math.toRadians(MapLibreEngine.LIGHT_POLAR)
        val lx0 = Math.cos(az) * Math.sin(po); val ly0 = Math.sin(az) * Math.sin(po); val lz0 = Math.cos(po)
        val bb = Math.toRadians(bearing); val cb = Math.cos(bb); val sb = Math.sin(bb)
        val lx = cb * lx0 - sb * ly0; val ly = sb * lx0 + cb * ly0
        val ll = Math.sqrt(lx * lx + ly * ly + lz0 * lz0)
        GLES20.glUniform3f(uLight, (lx / ll).toFloat(), (ly / ll).toFloat(), (lz0 / ll).toFloat())
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
        val fy = (1.0 / Math.tan(fov / 2)).toFloat(); val fmax = Math.max(fy, fy / (wp / hp).toFloat())

        // where a model stands: its matrix (into [mv]), or false if it is off the screen, behind the camera or too small to see
        fun place(m: Model): Boolean {
            val dx = ((m.mx - cx) * worldSize); val dy = ((m.my - cy) * worldSize)
            if (Math.abs(dx) > reach || Math.abs(dy) > reach) { rFar++; return false }
            // metres to map points at the model's latitude, the same for width, depth and height
            val ppm = worldSize / (40075016.686 * Math.cos(Math.toRadians(m.lat)))
            val cw: Double; val ccx: Double; val ccy: Double
            if (useMap) {
                val X = m.mx * worldSize; val Y = m.my * worldSize; val zs = if (zMetres) 1.0 else ppm
                for (r in 0 until 4) {
                    M[r] = P[r] * ppm; M[4 + r] = P[4 + r] * ppm; M[8 + r] = P[8 + r] * zs
                    M[12 + r] = P[r] * X + P[4 + r] * Y + P[12 + r]
                }
                ccx = M[12]; ccy = M[13]; cw = M[15]
                for (i in 0 until 16) mv[i] = M[i].toFloat()
            } else {
                System.arraycopy(vp, 0, tmp, 0, 16)
                Matrix.translateM(tmp, 0, dx.toFloat(), dy.toFloat(), 0f)
                Matrix.scaleM(tmp, 0, ppm.toFloat(), ppm.toFloat(), ppm.toFloat())
                System.arraycopy(tmp, 0, mv, 0, 16)
                ccx = mv[12].toDouble(); ccy = mv[13].toDouble(); cw = mv[15].toDouble()
            }
            if (cw <= 0.0) { rBehind++; return false }
            val r = Math.max(150f, m.top) * ppm * fmax / cw
            if (Math.abs(ccx / cw) > 1.0 + r || Math.abs(ccy / cw) > 1.0 + r) { rOff++; return false }
            if (m.top < 150f && m.top * ppm * fy / cw < 0.004) { rSmall++; return false }
            rOk++
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
            return true
        }
        fun point() {
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 12, 0)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 12, 6)
            GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 12, 9)
        }
        // the map's own buildings near each landmark, into the depth buffer only (nothing visible), so a building in front hides the landmark
        fun drawOccluders() {
            for (m in models) {
                val oc = m.occ
                if (oc == null || m.occN == 0) { if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0 }; continue }
                if (m.data == null || !place(m)) continue
                if (m.occVbo == 0) { val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.occVbo = ids[0]; m.occVboVer = -1 }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.occVbo)
                if (m.occVboVer != m.occVer) { oc.position(0); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, oc.capacity(), oc, GLES20.GL_STATIC_DRAW); m.occVboVer = m.occVer }
                GLES20.glUniform1f(uQ, OCC_Q); GLES20.glUniform1f(uTop, 1f)
                point()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.occN)
            }
        }
        fun drawAll() {
            for (m in models) {
                val data = m.data ?: continue
                if (!place(m)) continue
                if (m.vbo == 0) {
                    val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.vbo = ids[0]
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.capacity(), data, GLES20.GL_STATIC_DRAW)
                }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                GLES20.glUniform1f(uQ, m.q); GLES20.glUniform1f(uTop, m.top)
                point()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.count)
                drawn++
            }
        }
        // a clean depth buffer for the landmarks (the map's flat layers have filled it with their own values, which the landmarks would fail
        // against); the map's buildings are stood in for by the hiding shapes
        GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true)
        GLES20.glClearDepthf(1f); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        drawn = 0
        drawOccluders()
        if (alpha < 0.98f) {
            // while fading, first fill in the depth alone, so only each model's nearest surface is blended (not the insides showing through)
            drawAll()
            GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
        } else GLES20.glColorMask(true, true, true, true)
        GLES20.glUniform1f(uAlpha, alpha)
        rFar = 0; rBehind = 0; rOff = 0; rSmall = 0; rOk = 0
        drawAll()
        if (frames % 30 == 0) why = "models: ${models.count { it.data != null }} loaded of ${models.size}; this frame: far $rFar, behind $rBehind, off-screen $rOff, tiny $rSmall, drawn $rOk, alpha ${"%.2f".format(java.util.Locale.US, alpha)}"
        drawnLast = if (alpha < 0.98f) drawn / 2 else drawn
        // leave things tidy for the map's next layers (and a clean depth buffer again, so the labels after us aren't hidden by ours)
        GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glColorMask(true, true, true, true)
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        val err = GLES20.glGetError(); if (err != 0) glErr = err
        GLES20.glDisableVertexAttribArray(aPos); GLES20.glDisableVertexAttribArray(aNrm); GLES20.glDisableVertexAttribArray(aCol)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glUseProgram(0)
        completed++
    }
}
