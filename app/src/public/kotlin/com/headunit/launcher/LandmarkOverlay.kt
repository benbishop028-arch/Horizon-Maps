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
 * uses to project itself). The models are flat-shaded triangle meshes converted from Codriver's CC BY 4.0 models (assets/landmarks/CREDITS.txt),
 * in their own colours. They are drawn over the map, so a map building in front of one doesn't hide it. They grow in with the map's buildings.
 */
class LandmarkOverlay(ctx: Context, private val onLoaded: (Int) -> Unit) : GLSurfaceView(ctx) {
    private class Model(val lat: Double, val lon: Double, val count: Int, val q: Float, val top: Float, val data: ByteBuffer) {
        var vbo = 0
        val mx = (lon + 180.0) / 360.0
        val my = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)
    }

    /** The map's camera as of its last frame (written on the main thread, read on the drawing thread). */
    private class Cam(val lat: Double, val lon: Double, val zoom: Double, val bearing: Double, val tilt: Double)
    @Volatile private var cam: Cam? = null

    private val models = CopyOnWriteArrayList<Model>()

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
        // while the map is moving, draw on every screen refresh (with the newest camera) instead of waiting to be asked; stop shortly after it stops
        if (renderMode != RENDERMODE_CONTINUOUSLY) renderMode = RENDERMODE_CONTINUOUSLY
        removeCallbacks(calm); postDelayed(calm, 300L)
        requestRender()
    }

    /** Reads the models from the app's files (in the background). */
    fun load(assets: AssetManager) {
        if (models.isNotEmpty()) return
        Thread {
            try {
                val idx = JSONArray(assets.open("landmarks/index.json").bufferedReader().use { it.readText() })
                for (i in 0 until idx.length()) {
                    val o = idx.getJSONObject(i)
                    val raw = assets.open("landmarks/${o.getString("id")}.lm").use { it.readBytes() }
                    val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
                    val n = bb.getInt(0); val q = bb.getFloat(4); val top = bb.getFloat(8)
                    val data = ByteBuffer.allocateDirect(n * 12).order(ByteOrder.nativeOrder())
                    data.put(raw, 12, n * 12); data.position(0)
                    models += Model(o.getDouble("lat"), o.getDouble("lon"), n, q, top, data)
                }
                onLoaded(models.size)
                requestRender()
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmarks: ${e.javaClass.simpleName} ${e.message?.take(60)}" }
        }.start()
    }

    private inner class Renderer : GLSurfaceView.Renderer {
        private var prog = 0; private var aPos = 0; private var aNrm = 0; private var aCol = 0; private var uMvp = 0; private var uQ = 0; private var uTop = 0; private var uTint = 0; private var uNight = 0
        private var w = 1; private var h = 1
        private val vp = FloatArray(16); private val mv = FloatArray(16); private val tmp = FloatArray(16)

        private val vs = """
            precision highp float;
            uniform mat4 u_mvp; uniform float u_q;
            attribute vec4 a_pos; attribute vec4 a_nrm; attribute vec4 a_col;
            varying float v_l; varying float v_h; varying vec3 v_c;
            void main() {
              vec3 p = a_pos.xyz * u_q;
              gl_Position = u_mvp * vec4(p, 1.0);
              v_c = a_col.rgb;
              vec3 n = normalize(a_nrm.xyz);
              float d = max(dot(n, normalize(vec3(-0.35, -0.5, 0.8))), 0.0);
              v_l = 0.62 + 0.38 * d; v_h = p.z;
            }""".trimIndent()
        private val fs = """
            precision mediump float;
            uniform float u_top; uniform vec3 u_tint; uniform float u_night;
            varying float v_l; varying float v_h; varying vec3 v_c;
            void main() {
              // like Mapbox's landmarks: not the real colours but blended into the map's building colour, keeping some of the model's colour and shade
              float lum = dot(v_c, vec3(0.299, 0.587, 0.114));
              vec3 soft = mix(vec3(lum), v_c, 0.6);
              vec3 col = mix(u_tint, soft, 0.42) + (lum - 0.35) * mix(0.32, 0.22, u_night);
              float k = mix(0.78, 0.62, u_night) + (1.0 - mix(0.78, 0.62, u_night)) * v_l;
              col *= k * (0.92 + 0.08 * clamp(v_h / u_top, 0.0, 1.0));
              gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }""".trimIndent()

        private fun shader(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
            val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) { MapLibreEngine.lastStatus = "landmark shader: " + GLES20.glGetShaderInfoLog(s).take(80); GLES20.glDeleteShader(s); return 0 }
            return s
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            prog = 0
            for (m in models) m.vbo = 0   // (a new drawing context lost the old buffers)
            val v = shader(GLES20.GL_VERTEX_SHADER, vs); val f = shader(GLES20.GL_FRAGMENT_SHADER, fs)
            if (v == 0 || f == 0) return
            prog = GLES20.glCreateProgram(); GLES20.glAttachShader(prog, v); GLES20.glAttachShader(prog, f); GLES20.glLinkProgram(prog)
            aPos = GLES20.glGetAttribLocation(prog, "a_pos"); aNrm = GLES20.glGetAttribLocation(prog, "a_nrm"); aCol = GLES20.glGetAttribLocation(prog, "a_col")
            uMvp = GLES20.glGetUniformLocation(prog, "u_mvp"); uQ = GLES20.glGetUniformLocation(prog, "u_q"); uTop = GLES20.glGetUniformLocation(prog, "u_top")
            uTint = GLES20.glGetUniformLocation(prog, "u_tint"); uNight = GLES20.glGetUniformLocation(prog, "u_night")
            GLES20.glClearColor(0f, 0f, 0f, 0f)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) { w = Math.max(1, width); h = Math.max(1, height); GLES20.glViewport(0, 0, w, h) }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val c = cam ?: return
            // the models rise out of the ground over the same zoom range as the map's own 3D buildings (14.5 to 15.5)
            val rise = Math.min(1.0, c.zoom - 14.5).toFloat()
            if (prog == 0 || models.isEmpty() || rise <= 0.01f) return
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

                GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDisable(GLES20.GL_CULL_FACE); GLES20.glDisable(GLES20.GL_BLEND)
                GLES20.glUseProgram(prog)
                val tn = tint; GLES20.glUniform3f(uTint, tn[0], tn[1], tn[2]); GLES20.glUniform1f(uNight, night)
                GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aCol)
                for (m in models) {
                    val dx = ((m.mx - cx) * worldSize); val dy = ((m.my - cy) * worldSize)
                    if (Math.abs(dx) > 40000 || Math.abs(dy) > 40000) continue
                    if (m.vbo == 0) {
                        val ids = IntArray(1); GLES20.glGenBuffers(1, ids, 0); m.vbo = ids[0]
                        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, m.data.capacity(), m.data, GLES20.GL_STATIC_DRAW)
                    }
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, m.vbo)
                    // metres to map points at the model's latitude, the same for width, depth and height
                    val ppm = (worldSize / (40075016.686 * Math.cos(Math.toRadians(m.lat)))).toFloat()
                    System.arraycopy(vp, 0, tmp, 0, 16)
                    Matrix.translateM(tmp, 0, dx.toFloat(), dy.toFloat(), 0f)
                    Matrix.scaleM(tmp, 0, ppm, ppm, ppm * rise)
                    System.arraycopy(tmp, 0, mv, 0, 16)
                    GLES20.glUniformMatrix4fv(uMvp, 1, false, mv, 0)
                    GLES20.glUniform1f(uQ, m.q); GLES20.glUniform1f(uTop, m.top)
                    GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, false, 12, 0)
                    GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 12, 6)
                    GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_UNSIGNED_BYTE, true, 12, 9)
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.count)
                }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            } catch (e: Throwable) { MapLibreEngine.lastStatus = "landmark draw: ${e.javaClass.simpleName}" }
        }
    }
}
