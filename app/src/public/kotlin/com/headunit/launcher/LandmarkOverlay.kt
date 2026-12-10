package com.headunit.launcher

import android.content.Context
import android.content.res.AssetManager
import android.graphics.PixelFormat
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import org.json.JSONArray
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
        @Volatile var asked = false   // (a library model whose download has been started)
        var vbo = 0
        val mx = (lon + 180.0) / 360.0
        val my = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    }

    /** The map's camera as of its last frame (written on the main thread, read on the drawing thread). */
    private class Cam(val lat: Double, val lon: Double, val zoom: Double, val bearing: Double, val tilt: Double)
    @Volatile private var cam: Cam? = null

    private val models = CopyOnWriteArrayList<Model>()
    private companion object { const val MAX_IN_MEMORY = 150 }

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
                if (d > 8000.0) { if (m.data != null && !m.evict) { m.evict = true; requestRender() } ; continue }
                if (m.data != null) { inMemory++; continue }
                if (d <= 4000.0 && !m.loading) want.add(Pair(d, m))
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

    /** How many landmarks are in memory right now (for the status line). */
    fun loadedCount(): Int = models.count { it.data != null }

    private inner class Renderer : GLSurfaceView.Renderer {
        private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMvp = 0; private var uQ = 0; private var uTop = 0; private var uTint = 0; private var uNight = 0; private var uLight = 0; private var uAlpha = 0
        private var w = 1; private var h = 1
        private val vp = FloatArray(16); private val mv = FloatArray(16); private val tmp = FloatArray(16)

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
            for (m in models) m.vbo = 0   // (a new drawing context lost the old buffers; the data in memory is uploaded again)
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
                fun drawAll() {
                for (m in models) {
                    val dx = ((m.mx - cx) * worldSize); val dy = ((m.my - cy) * worldSize)
                    if (Math.abs(dx) > reach || Math.abs(dy) > reach) continue
                    val data = m.data ?: continue
                    if (m.vbo == 0) {
                        val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.vbo = ids[0]
                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.capacity(), data, GLES20.GL_STATIC_DRAW)
                    }
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                    // metres to map points at the model's latitude, the same for width, depth and height
                    val ppm = (worldSize / (40075016.686 * Math.cos(Math.toRadians(m.lat)))).toFloat()
                    System.arraycopy(vp, 0, tmp, 0, 16)
                    Matrix.translateM(tmp, 0, dx.toFloat(), dy.toFloat(), 0f)
                    Matrix.scaleM(tmp, 0, ppm, ppm, ppm)
                    System.arraycopy(tmp, 0, mv, 0, 16)
                    GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
                    GLES20.glUniform1f(uQ, m.q); GLES20.glUniform1f(uTop, m.top)
                    GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 12, 0)
                    GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 12, 6)
                    GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 12, 9)
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.count)
                }
                }
                if (alpha < 0.98f) {
                    // while fading, first fill in the depth alone, so only each model's nearest surface is blended (not the insides showing through)
                    GLES20.glColorMask(false, false, false, false); GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
                    drawAll()
                    GLES20.glColorMask(true, true, true, true); GLES20.glDepthFunc(GLES20.GL_LEQUAL); GLES20.glDepthMask(false)
                }
                GLES20.glUniform1f(uAlpha, alpha)
                drawAll()
                GLES20.glDepthMask(true); GLES20.glDepthFunc(GLES20.GL_LESS)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmark draw: ${e.javaClass.simpleName}" }
        }
    }
}
