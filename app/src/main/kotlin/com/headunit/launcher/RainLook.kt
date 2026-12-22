package com.headunit.launcher

import android.opengl.GLES20
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Rain falling over the map, to look as it did on the Mapbox map: many soft, glassy drops at different distances (the near ones bigger,
 * longer and faster) and the screen's corners a little darker. Our own drawing, set by the same choices the app gave Mapbox's rain (how
 * dense, how fast, how see-through, how dark the corners) and the drop shape and colours in its documentation. It used to be a few
 * hundred thin hard lines, all alike.
 *
 * Light work: one set of points made once and kept on the graphics chip, moved there by the time; nothing is made per frame.
 */
internal class RainLook {
    private var prog = 0; private var tried = false; private var vbo = 0
    private var aP = 0; private var aC = 0; private var uFall = 0; private var uDir = 0; private var uBox = 0; private var uSize = 0; private var uAsp = 0
    private var uLight = 0; private var uDark = 0; private var uVig = 0
    var note = ""; private set

    /** The drawing context has gone (or is new): everything is made again. */
    fun forget() { prog = 0; tried = false; vbo = 0 }

    /** The layer is being removed (its context is current). */
    fun free() {
        if (prog != 0) GLES20.glDeleteProgram(prog)
        if (vbo != 0) GLES20.glDeleteBuffers(1, intArrayOf(vbo), 0)
        forget()
    }

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) { GLES20.glDeleteShader(s); return 0 }
        return s
    }

    private fun setUp(): Boolean {
        if (prog != 0) return true
        if (tried) return false
        tried = true
        val v = shader(GLES20.GL_VERTEX_SHADER, VS); val f = shader(GLES20.GL_FRAGMENT_SHADER, FS)
        if (v != 0 && f != 0) {
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] != 0) prog = p else GLES20.glDeleteProgram(p)
        }
        if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f)
        if (prog == 0) { note = "rain: shader failed"; return false }
        aP = GLES20.glGetAttribLocation(prog, "a_p"); aC = GLES20.glGetAttribLocation(prog, "a_c")
        uFall = GLES20.glGetUniformLocation(prog, "u_fall"); uDir = GLES20.glGetUniformLocation(prog, "u_dir"); uBox = GLES20.glGetUniformLocation(prog, "u_box")
        uSize = GLES20.glGetUniformLocation(prog, "u_size"); uAsp = GLES20.glGetUniformLocation(prog, "u_asp")
        uLight = GLES20.glGetUniformLocation(prog, "u_light"); uDark = GLES20.glGetUniformLocation(prog, "u_dark"); uVig = GLES20.glGetUniformLocation(prog, "u_vig")
        // (six corners a drop; the first six are the whole screen, for the darker corners)
        val r = java.util.Random(7)
        val b = ByteBuffer.allocateDirect((MAX + 1) * 6 * 24).order(ByteOrder.nativeOrder()).asFloatBuffer()
        val corner = floatArrayOf(-1f, 0f, 1f, 0f, -1f, 1f, 1f, 0f, 1f, 1f, -1f, 1f)
        for (i in 0..MAX) {
            val x = r.nextFloat(); val y = r.nextFloat(); val z = r.nextFloat(); val w = r.nextFloat()
            for (k in 0 until 6) { b.put(x).put(y).put(z).put(if (i == 0) -1f else w); b.put(corner[k * 2]).put(corner[k * 2 + 1]) }
        }
        b.position(0)
        val id = IntArray(1); GLES20.glGenBuffers(1, id, 0); vbo = id[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, (MAX + 1) * 6 * 24, b, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return true
    }

    /** [dens]: pixels in a point; [tilt]: the map's, in degrees; [night]: 0 by day to 1 at night. */
    fun draw(W: Int, H: Int, dens: Float, tilt: Double, heavy: Boolean, night: Float, strong: Boolean) {
        if (!setUp()) return
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(prog)
        val asp = W.toFloat() / H
        val t = Math.toRadians(tilt.coerceIn(62.0, 80.0))
        GLES20.glUniform1f(uAsp, asp)
        GLES20.glUniform3f(uBox, asp * 0.36f + 0.04f, 0.42f, 1f)
        GLES20.glUniform3f(uDir, 0.10f, -Math.sin(t).toFloat(), Math.cos(t).toFloat())
        GLES20.glUniform1f(uFall, ((android.os.SystemClock.uptimeMillis() % 600_000L) / 1000.0 * (if (heavy) 0.8 else 0.55)).toFloat())
        // (a drop's half width and its length at the middle distance, as parts of the view's half height)
        val px = dens * 2f / H
        GLES20.glUniform2f(uSize, 1.25f * px, (if (heavy) 30f else 24f) * px)
        val a = if (heavy) 0.95f else 0.85f; val d = 1f - night
        GLES20.glUniform4f(uLight, 0.70f + 0.26f * d, 0.76f + 0.21f * d, 0.90f + 0.09f * d, a * (0.80f + 0.20f * d))
        GLES20.glUniform4f(uDark, 0.24f + 0.20f * d, 0.29f + 0.19f * d, 0.44f + 0.12f * d, a * (0.80f + 0.20f * d))
        GLES20.glUniform4f(uVig, 0.27f * d, 0.09f + 0.18f * d, 0.21f + 0.06f * d, if (heavy) 0.40f else 0.20f)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aP); GLES20.glEnableVertexAttribArray(aC)
        GLES20.glVertexAttribPointer(aP, 4, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glVertexAttribPointer(aC, 2, GLES20.GL_FLOAT, false, 24, 16)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, (count(heavy, strong) + 1) * 6)
        GLES20.glDisableVertexAttribArray(aP); GLES20.glDisableVertexAttribArray(aC)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDepthMask(true)
    }

    companion object {
        const val MAX = 3600
        /** How many drops (about a third are in view; fewer on a slower device). */
        fun count(heavy: Boolean, strong: Boolean): Int = ((if (heavy) MAX else MAX * 5 / 9) * (if (strong) 1.0 else 0.5)).toInt()

        const val VS = """
        attribute vec4 a_p; attribute vec2 a_c;
        uniform highp float u_fall; uniform vec3 u_dir; uniform vec3 u_box; uniform vec2 u_size; uniform float u_asp;
        varying vec3 v;
        void main() {
          if (a_p.w < 0.0) { vec2 q = vec2(a_c.x, a_c.y * 2.0 - 1.0); v = vec3(q, -1.0); gl_Position = vec4(q, 0.0, 1.0); return; }
          // where the drop is in the box of air in front of the camera (it comes in again at the top)
          vec3 dir = u_dir * (0.85 + 0.3 * a_p.w);
          vec3 q = (fract(a_p.xyz + dir / (2.0 * u_box) * u_fall) * 2.0 - 1.0) * u_box;
          float d = 0.62 + 0.5 * q.z;
          // both its ends as seen on the screen, and its width across
          vec3 e = u_dir * u_size.y * 0.21 * (0.75 + 0.5 * a_p.w);
          vec2 h = q.xy * 3.0 / d; vec2 t = (q.xy - e.xy) * 3.0 / (d - e.z);
          vec2 s = normalize(h - t); vec2 n = vec2(-s.y, s.x);
          vec2 p = mix(h, t, a_c.y) + n * a_c.x * u_size.x * 0.62 / d;
          v = vec3(a_c, smoothstep(0.12, 0.30, d) * (1.0 - 0.65 * smoothstep(0.55, 1.12, d)));
          gl_Position = vec4(p.x / u_asp, p.y, 0.0, 1.0);
        }
        """
        const val FS = """
        precision mediump float;
        varying vec3 v; uniform vec4 u_light; uniform vec4 u_dark; uniform vec4 u_vig;
        void main() {
          if (v.z < 0.0) { float o = u_vig.a * smoothstep(0.55, 1.4, length(v.xy)); gl_FragColor = vec4(u_vig.rgb * o, o); return; }
          // soft at its sides and ends, one side catching the light and the other darker, as water bends what is behind it
          float a = (1.0 - v.x * v.x) * smoothstep(0.0, 0.18, v.y) * (1.0 - smoothstep(0.35, 1.0, v.y)) * v.z;
          vec4 c = mix(u_dark, u_light, smoothstep(-0.6, 0.5, v.x));
          a *= c.a; gl_FragColor = vec4(c.rgb * a, a);
        }
        """
    }
}
