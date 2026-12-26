package com.headunit.launcher

import android.opengl.GLES20
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Rain falling over the map, to look as it did on the Mapbox map: many short, soft grey drops, all much of a size, and the screen's corners
 * a little darker. Our own drawing, set by the same choices the app gave Mapbox's rain (how dense, how see-through, how dark the corners)
 * and the drop size and colour in its documentation. Two ways: plain drops, or glassy ones that bend the map behind them as water does
 * (Settings › Weather › Glassy raindrops; [glass]), which needs a copy of the picture each frame, so it starts on only for fast phones.
 *
 * Light work otherwise: one set of points made once and kept on the graphics chip, moved there by the time; nothing is made per frame.
 */
internal class RainLook {
    private var prog = 0; private var progGlass = false; private var tried = 0; private var vbo = 0
    private var aP = 0; private var aC = 0; private var uFall = 0; private var uDir = 0; private var uBox = 0; private var uSize = 0; private var uAsp = 0
    private var uCol = 0; private var uVig = 0; private var uMap = 0
    // the picture behind the drops
    private var tex = 0; private var texW = 0; private var texH = 0; private var noCopy = false
    var note = ""; private set

    /** The drawing context has gone (or is new): everything is made again. */
    fun forget() { prog = 0; tried = 0; vbo = 0; tex = 0; texW = 0; texH = 0; noCopy = false }

    /** The layer is being removed (its context is current). */
    fun free() {
        if (prog != 0) GLES20.glDeleteProgram(prog)
        if (vbo != 0) GLES20.glDeleteBuffers(1, intArrayOf(vbo), 0)
        dropCopy()
        forget()
    }

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) { GLES20.glDeleteShader(s); return 0 }
        return s
    }

    private fun dropCopy() { if (tex != 0) GLES20.glDeleteTextures(1, intArrayOf(tex), 0); tex = 0; texW = 0; texH = 0 }

    /** Copies what is drawn so far into [tex]; false if this graphics chip can't (then the drops are plain ones). */
    private fun copy(W: Int, H: Int): Boolean {
        if (noCopy) return false
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        if (tex == 0) { val id = IntArray(1); GLES20.glGenTextures(1, id, 0); tex = id[0] }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        if (W != texW || H != texH) {
            var n = 0; while (GLES20.glGetError() != GLES20.GL_NO_ERROR && n++ < 8) { }
            GLES20.glCopyTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGB, 0, 0, W, H, 0)
            if (GLES20.glGetError() != GLES20.GL_NO_ERROR) { noCopy = true; note = "rain: plain drops (no copy)"; GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0); dropCopy(); return false }
            for (k in intArrayOf(GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_TEXTURE_MAG_FILTER)) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, GLES20.GL_LINEAR)
            for (k in intArrayOf(GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_TEXTURE_WRAP_T)) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, GLES20.GL_CLAMP_TO_EDGE)
            texW = W; texH = H
        } else GLES20.glCopyTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, 0, 0, W, H)
        return true
    }

    private fun setUp(glass: Boolean): Boolean {
        if (prog != 0 && progGlass == glass) return true
        val bit = if (glass) 2 else 1
        if (tried and bit != 0 && prog == 0) return false
        if (prog != 0) { GLES20.glDeleteProgram(prog); prog = 0 }
        tried = tried or bit
        val v = shader(GLES20.GL_VERTEX_SHADER, VS); val f = shader(GLES20.GL_FRAGMENT_SHADER, if (glass) FS_GLASS else FS)
        if (v != 0 && f != 0) {
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] != 0) prog = p else GLES20.glDeleteProgram(p)
        }
        if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f)
        if (prog == 0) { note = "rain: shader failed"; if (glass) noCopy = true; return false }
        progGlass = glass
        aP = GLES20.glGetAttribLocation(prog, "a_p"); aC = GLES20.glGetAttribLocation(prog, "a_c")
        uFall = GLES20.glGetUniformLocation(prog, "u_fall"); uDir = GLES20.glGetUniformLocation(prog, "u_dir"); uBox = GLES20.glGetUniformLocation(prog, "u_box")
        uSize = GLES20.glGetUniformLocation(prog, "u_size"); uAsp = GLES20.glGetUniformLocation(prog, "u_asp")
        uCol = GLES20.glGetUniformLocation(prog, "u_col"); uVig = GLES20.glGetUniformLocation(prog, "u_vig"); uMap = GLES20.glGetUniformLocation(prog, "u_map")
        if (vbo != 0) return true
        // (six corners a drop; the first six are the whole screen, for the darker corners)
        val r = java.util.Random(7)
        val a = FloatArray((MAX + 1) * 36); var o = 0
        val corner = floatArrayOf(-1f, 0f, 1f, 0f, -1f, 1f, 1f, 0f, 1f, 1f, -1f, 1f)
        for (i in 0..MAX) {
            val x = r.nextFloat(); val y = r.nextFloat(); val z = r.nextFloat(); val w = if (i == 0) -1f else r.nextFloat()
            for (k in 0 until 6) { a[o] = x; a[o + 1] = y; a[o + 2] = z; a[o + 3] = w; a[o + 4] = corner[k * 2]; a[o + 5] = corner[k * 2 + 1]; o += 6 }
        }
        val b = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(a)
        b.position(0)
        val id = IntArray(1); GLES20.glGenBuffers(1, id, 0); vbo = id[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, (MAX + 1) * 6 * 24, b, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return true
    }

    /** [dens]: pixels in a point; [tilt]: the map's, in degrees; [night]: 0 by day to 1 at night; [glass]: the drops bend the map behind them. */
    fun draw(W: Int, H: Int, dens: Float, tilt: Double, heavy: Boolean, night: Float, strong: Boolean, glass: Boolean) {
        val g = glass && copy(W, H)
        if (!glass && tex != 0) dropCopy()
        if (!setUp(g)) return
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(prog)
        val asp = W.toFloat() / H
        val t = Math.toRadians(tilt.coerceIn(62.0, 80.0))
        GLES20.glUniform1f(uAsp, asp)
        GLES20.glUniform3f(uBox, Math.max(asp, 0.4f) * 1.45f, 1.45f, 1f)
        GLES20.glUniform3f(uDir, 0.06f, -Math.sin(t).toFloat(), (Math.cos(t) * 0.7).toFloat())
        GLES20.glUniform1f(uFall, ((android.os.SystemClock.uptimeMillis() % 600_000L) / 1000.0 * (if (heavy) 2.3 else 1.9)).toFloat())
        // (a drop's half width and its length at the middle distance, as parts of the view's half height)
        val px = dens * 2f / H; val d = 1f - night
        GLES20.glUniform2f(uSize, 1.05f * px, 18.2f * px)
        val a = if (g) 0.24f + 0.06f * d else 0.42f + 0.10f * d
        GLES20.glUniform4f(uCol, 0.66f, 0.68f, 0.74f, if (heavy) a * 1.2f else a)
        GLES20.glUniform4f(uVig, 0.27f * d, 0.03f + 0.24f * d, 0.08f + 0.19f * d, if (heavy) 0.40f else 0.20f)
        if (g) GLES20.glUniform1i(uMap, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aP); GLES20.glEnableVertexAttribArray(aC)
        GLES20.glVertexAttribPointer(aP, 4, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glVertexAttribPointer(aC, 2, GLES20.GL_FLOAT, false, 24, 16)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, (count(heavy, strong, asp) + 1) * 6)
        GLES20.glDisableVertexAttribArray(aP); GLES20.glDisableVertexAttribArray(aC)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        if (g) GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glDepthMask(true)
    }

    companion object {
        const val MAX = 10_400
        /** How many drops: as many to the same piece of screen whatever its shape ([asp], width over height); fewer on a slower device. */
        fun count(heavy: Boolean, strong: Boolean, asp: Float): Int =
            ((if (heavy) 5200 else 2600) * (asp / 0.75).coerceIn(0.5, 2.0) * (if (strong) 1.0 else 0.5)).toInt().coerceAtMost(MAX)

        const val VS = """
        attribute vec4 a_p; attribute vec2 a_c;
        uniform highp float u_fall; uniform vec3 u_dir; uniform vec3 u_box; uniform vec2 u_size; uniform float u_asp;
        varying vec3 v; varying highp vec2 v_uv; varying vec2 v_n;
        void main() {
          v_n = vec2(0.0);
          if (a_p.w < 0.0) { vec2 q = vec2(a_c.x, a_c.y * 2.0 - 1.0); v = vec3(q, -1.0); v_uv = q * 0.5 + 0.5; gl_Position = vec4(q, 0.0, 1.0); return; }
          // where the drop is in the box of air in front of the camera (it comes in again at the top)
          vec3 dir = u_dir * (0.9 + 0.2 * a_p.w);
          vec3 q = (fract(a_p.xyz + dir / (2.0 * u_box) * u_fall) * 2.0 - 1.0) * u_box;
          float d = 1.0 + 0.42 * q.z;
          // which way it falls as seen on the screen
          vec2 h = q.xy / d; vec2 t = (q.xy - u_dir.xy * 0.05) / (d - u_dir.z * 0.021);
          vec2 s = normalize(h - t); vec2 n = vec2(-s.y, s.x);
          float z = (0.8 + 0.4 * a_p.w) / d;
          vec2 p = h + n * a_c.x * u_size.x * z + s * (a_c.y * 2.0 - 1.0) * u_size.y * 0.5 * z;
          v = vec3(a_c.x, a_c.y * 2.0 - 1.0, smoothstep(0.58, 0.68, d) * (1.0 - 0.45 * smoothstep(0.9, 1.42, d)));
          vec2 o = vec2(p.x / u_asp, p.y); v_uv = o * 0.5 + 0.5; v_n = vec2(n.x / u_asp, n.y) * 0.035;
          gl_Position = vec4(o, 0.0, 1.0);
        }
        """
        private const val TOP = """
          if (v.z < 0.0) { float o = u_vig.a * smoothstep(0.55, 1.4, length(v.xy)); gl_FragColor = vec4(u_vig.rgb * o, o); return; }
          // (soft all round, fuller at its lower end)
          float a = max(1.0 - v.x * v.x - v.y * v.y, 0.0) * (1.0 - 0.35 * v.y) * 0.8 * v.z;
        """
        /** Plain drops: one side a little lighter than the other. */
        const val FS = """
        precision mediump float;
        varying vec3 v; uniform vec4 u_col; uniform vec4 u_vig;
        void main() {""" + TOP + """
          a *= u_col.a; gl_FragColor = vec4(u_col.rgb * (0.8 + 0.25 * v.x) * a, a);
        }
        """
        /** Glassy drops: what is behind, shifted from side to side as a drop of water bends it, with a little grey and a lit edge. */
        const val FS_GLASS = """
        precision mediump float;
        varying vec3 v; varying highp vec2 v_uv; varying vec2 v_n; uniform sampler2D u_map; uniform vec4 u_col; uniform vec4 u_vig;
        void main() {""" + TOP + """
          vec3 b = texture2D(u_map, v_uv - v_n * v.x).rgb;
          float lit = smoothstep(0.1, 0.8, v.x) * (1.0 - smoothstep(0.8, 1.0, v.x));
          vec3 c = min(mix(b, u_col.rgb, u_col.a) * (1.0 + 0.22 * lit - 0.12 * smoothstep(0.2, 0.9, -v.x)), 1.0);
          gl_FragColor = vec4(c * a, a);
        }
        """
    }
}
