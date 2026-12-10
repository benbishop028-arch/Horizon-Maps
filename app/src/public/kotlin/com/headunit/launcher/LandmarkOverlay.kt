package com.headunit.launcher

import android.content.Context
import android.content.res.AssetManager
import android.graphics.PixelFormat
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import org.json.JSONArray
import org.maplibre.geojson.Feature
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Polygon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Real 3D landmark models drawn on top of the MapLibre map (MapLibre Native has no model layer). A see-through OpenGL surface sits over
 * the map and draws each model at its real position, from the map's own camera (copied after every map frame, the same maths the map
 * uses to project itself). The models are flat-shaded triangle meshes converted from Codriver's CC BY 4.0 models (assets/landmarks/CREDITS.txt) and from the downloadable CC0 landmarks library ([LandmarkStore]),
 * in their own colours. They are drawn over the map, so a map building in front of one doesn't hide it. They grow in with the map's buildings.
 */
class LandmarkOverlay(ctx: Context, private val onLoaded: (Int) -> Unit) : GLSurfaceView(ctx) {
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
    private companion object { const val MAX_IN_MEMORY = 60; const val OCC_Q = 0.02f; const val OCC_RANGE = 400.0; const val OCC_MAX = 100; const val OCC_KEEP = 10 }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        // above the map's own surface, but below the app's buttons and text; touches go through to the map
        setZOrderMediaOverlay(true)
        isClickable = false; isFocusable = false
        setRenderer(Renderer())
        renderMode = RENDERMODE_WHEN_DIRTY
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

    private val calm = Runnable { renderMode = RENDERMODE_WHEN_DIRTY; requestRender() }

    fun setCamera(lat: Double, lon: Double, zoom: Double, bearing: Double, tilt: Double) {
        cam = Cam(lat, lon, zoom, bearing, tilt)
        ensureNear(lat, lon, zoom)
        // while the map is moving, draw on every screen refresh (with the newest camera) instead of waiting to be asked; stop shortly after it stops
        if (renderMode != RENDERMODE_CONTINUOUSLY) renderMode = RENDERMODE_CONTINUOUSLY
        removeCallbacks(calm); postDelayed(calm, 300L)
        requestRender()
    }

    private val loader = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "landmark-loader").apply { priority = Thread.MIN_PRIORITY } }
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
        if (zoom < 13.0 || models.isEmpty()) return
        if (!force && LandmarkIndex.metres(lat, lon, lastEnsureLat, lastEnsureLon) < 400.0) return
        lastEnsureLat = lat; lastEnsureLon = lon
        LandmarkStore.nearTiles(context, lat, lon)   // (asks the library about this area; returns at once)
        loader.execute {
            val am = assets ?: return@execute
            var inMemory = 0
            val want = ArrayList<Pair<Double, Model>>()
            for (m in models) {
                val d = LandmarkIndex.metres(lat, lon, m.lat, m.lon)
                if (d > 5000.0) { if (m.data != null && !m.evict) { m.evict = true; requestRender() } ; continue }
                if (m.data != null) { inMemory++; continue }
                if (d <= 3000.0 && !m.loading) want.add(Pair(d, m))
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

    private inner class Renderer : GLSurfaceView.Renderer {
        private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMvp = 0; private var uQ = 0; private var uTop = 0; private var uTint = 0; private var uNight = 0; private var uLight = 0; private var uAlpha = 0
        private var w = 1; private var h = 1
        private val vp = FloatArray(16); private val mv = FloatArray(16); private val tmp = FloatArray(16); private val tv = FloatArray(4); private val tc = FloatArray(4)

        private val vs = """
            precision highp float;
            uniform mat4 u_mvp; uniform float u_q; uniform vec3 u_light;
            attribute vec4 a_pos; attribute vec4 a_nrm; attribute vec4 a_col;
            varying float v_l; varying float v_h; varying vec3 v_c; varying float v_nz;
            void main() {
              vec3 p = a_pos.xyz * u_q;
              gl_Position = u_mvp * vec4(p, 1.0);
              v_c = a_col.rgb;
              vec3 n = normalize(a_nrm.xyz);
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
              vec3 col = mix(u_tint, soft, 0.34) + (lum - 0.35) * mix(0.24, 0.2, u_night);
              // windows (dark, grey, on upright walls) are blue, as in Mapbox's landmarks
              float sat = max(v_c.r, max(v_c.g, v_c.b)) - min(v_c.r, min(v_c.g, v_c.b));
              float glass = (1.0 - smoothstep(0.42, 0.56, lum)) * (1.0 - smoothstep(0.14, 0.26, sat)) * (1.0 - smoothstep(0.25, 0.5, abs(v_nz)));
              // (the downloadable library marks its window parts with pure blue)
              glass = max(glass, step(0.95, v_c.b) * step(v_c.r, 0.05) * step(v_c.g, 0.05));
              col = mix(col, mix(vec3(0.60, 0.74, 0.90), vec3(0.22, 0.30, 0.46), u_night), glass);
              float k = mix(0.78, 0.62, u_night) + (1.0 - mix(0.78, 0.62, u_night)) * v_l;
              col *= k * (0.92 + 0.08 * clamp(v_h / u_top, 0.0, 1.0));
              gl_FragColor = vec4(clamp(col, 0.0, 1.0) * u_alpha, u_alpha);   // (premultiplied: the surface is see-through)
            }""".trimIndent()

        private fun shader(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
            val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) { MapLibreEngine.lastStatus = "landmark shader: " + GLES20.glGetShaderInfoLog(s).take(80); GLES20.glDeleteShader(s); return 0 }
            return s
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            prog = 0
            for (m in models) { m.vbo = 0; m.occVbo = 0; m.occVboVer = -1 }   // (a new drawing context lost the old buffers; the data in memory is uploaded again)
            val v = shader(GLES20.GL_VERTEX_SHADER, vs); val f = shader(GLES20.GL_FRAGMENT_SHADER, fs)
            if (v == 0 || f == 0) return
            prog = GLES20.glCreateProgram(); GLES20.glAttachShader(prog, v); GLES20.glAttachShader(prog, f); GLES20.glLinkProgram(prog)
            aPos = GLES20.glGetAttribLocation(prog, "a_pos"); aNrm = GLES20.glGetAttribLocation(prog, "a_nrm"); aCol = GLES20.glGetAttribLocation(prog, "a_col")
            uMvp = GLES20.glGetUniformLocation(prog, "u_mvp"); uQ = GLES20.glGetUniformLocation(prog, "u_q"); uTop = GLES20.glGetUniformLocation(prog, "u_top")
            uTint = GLES20.glGetUniformLocation(prog, "u_tint"); uNight = GLES20.glGetUniformLocation(prog, "u_night"); uLight = GLES20.glGetUniformLocation(prog, "u_light"); uAlpha = GLES20.glGetUniformLocation(prog, "u_alpha")
            GLES20.glClearColor(0f, 0f, 0f, 0f)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) { w = Math.max(1, width); h = Math.max(1, height); GLES20.glViewport(0, 0, w, h) }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val c = cam ?: return
            // like Mapbox's landmarks, the models fade in (not grow) as you zoom in, fully solid by zoom 14.9, with the 3D buildings
            val t = Math.min(1.0, Math.max(0.0, (c.zoom - 14.0) / 0.9))
            val alpha = (t * t * (3 - 2 * t)).toFloat()
            if (prog == 0 || models.isEmpty()) return
            for (m in models) if (m.evict) {   // models the map has moved away from: let go of their buffers
                if (m.vbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.vbo), 0); m.vbo = 0 }
                if (m.occVbo != 0) { GLES20.glDeleteBuffers(1, intArrayOf(m.occVbo), 0); m.occVbo = 0 }
                m.occ = null; m.occN = 0
                m.data = null; m.count = 0; m.evict = false
            }
            if (alpha <= 0.01f) return
            try {
                // the map's own camera maths, in "points" (the map is 512 points wide at zoom 0), the same as the map uses
                val density = resources.displayMetrics.density.toDouble()
                val wp = w / density; val hp = h / density
                val worldSize = 512.0 * Math.pow(2.0, c.zoom)
                val fov = 0.6435011087932844   // the map's fixed field of view
                val camDist = 0.5 * hp / Math.tan(fov / 2)
                Matrix.perspectiveM(vp, 0, Math.toDegrees(fov).toFloat(), (wp / hp).toFloat(), (hp / 50).toFloat(), (camDist * 12).toFloat())
                Matrix.scaleM(vp, 0, 1f, -1f, 1f)
                Matrix.translateM(vp, 0, 0f, 0f, -camDist.toFloat())
                Matrix.rotateM(vp, 0, c.tilt.toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(vp, 0, (-c.bearing).toFloat(), 0f, 0f, 1f)

                val cx = (c.lon + 180.0) / 360.0
                val cy = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(c.lat) / 2)) / (2 * Math.PI)

                GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDisable(GLES20.GL_CULL_FACE); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                val reach = hp * 10   // (the view at 60 degrees tilt reaches about this far, in map points)
                GLES20.glUseProgram(prog)
                val tn = tint; GLES20.glUniform3f(uTint, tn[0], tn[1], tn[2]); GLES20.glUniform1f(uNight, night)
                // the same light as the map's buildings (a fixed direction on the screen, so it turns with the map): the style's position
                // (azimuth, polar), as a direction towards the light on the ground (east, south) and up, turned by the map's bearing
                val az = Math.toRadians(MapLibreEngine.LIGHT_AZIMUTH + 90.0); val po = Math.toRadians(MapLibreEngine.LIGHT_POLAR)
                val lx0 = Math.cos(az) * Math.sin(po); val ly0 = Math.sin(az) * Math.sin(po); val lz0 = Math.cos(po)
                val bb = Math.toRadians(c.bearing); val cb = Math.cos(bb); val sb = Math.sin(bb)
                val lx = cb * lx0 - sb * ly0; val ly = sb * lx0 + cb * ly0
                val ll = Math.sqrt(lx * lx + ly * ly + lz0 * lz0)
                GLES20.glUniform3f(uLight, (lx / ll).toFloat(), (ly / ll).toFloat(), (lz0 / ll).toFloat())
                GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
                // (the pieces of drawing that are the same for each model: where it stands, and its buffers)
                val fy = (1.0 / Math.tan(fov / 2)).toFloat(); val fmax = Math.max(fy, fy / (wp / hp).toFloat())
                fun place(m: Model): Boolean {
                    val dx = ((m.mx - cx) * worldSize); val dy = ((m.my - cy) * worldSize)
                    if (Math.abs(dx) > reach || Math.abs(dy) > reach) return false
                    // metres to map points at the model's latitude, the same for width, depth and height
                    val ppm = (worldSize / (40075016.686 * Math.cos(Math.toRadians(m.lat)))).toFloat()
                    // not drawn at all when off the screen, behind the camera, or too small to see (many landmarks in view would otherwise all cost drawing time)
                    tv[0] = dx.toFloat(); tv[1] = dy.toFloat(); tv[2] = 0f; tv[3] = 1f
                    Matrix.multiplyMV(tc, 0, vp, 0, tv, 0)
                    val cw = tc[3]
                    if (cw <= 0f) return false
                    val r = Math.max(150f, m.top) * ppm * fmax / cw
                    if (Math.abs(tc[0] / cw) > 1f + r || Math.abs(tc[1] / cw) > 1f + r) return false
                    if (m.top < 150f && m.top * ppm * fy / cw < 0.004f) return false
                    System.arraycopy(vp, 0, tmp, 0, 16)
                    Matrix.translateM(tmp, 0, dx.toFloat(), dy.toFloat(), 0f)
                    Matrix.scaleM(tmp, 0, ppm, ppm, ppm)
                    System.arraycopy(tmp, 0, mv, 0, 16)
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
                        if (!place(m)) continue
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
                }
                }
                GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
                drawOccluders()
                if (alpha < 0.98f) {
                    // while fading, first fill in the depth alone, so only each model's nearest surface is blended (not the insides showing through)
                    drawAll()
                    GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
                } else GLES20.glColorMask(true, true, true, true)
                GLES20.glUniform1f(uAlpha, alpha)
                drawAll()
                GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmark draw: ${e.javaClass.simpleName}" }
        }
    }
}
