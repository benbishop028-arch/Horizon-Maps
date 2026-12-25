package com.headunit.launcher

import android.opengl.GLES20
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Santa's sleigh and reindeer (see [SleighModel]) flying through the night sky now and then in December, leaving a trail of sparks. Drawn
 * over the sky [LandmarkLayer] draws and behind the buildings. Between flights nothing is drawn and the map isn't kept awake. The map's
 * drawing thread only.
 */
internal class Sleigh {
    private var prog = 0; private var tried = false; private var dot = 0; private val buf = IntArray(4); private val count = IntArray(2)
    private val at = IntArray(4); private val un = IntArray(8); private var dP = 0; private val du = IntArray(4)
    private var next = 0L; private var start = 0L; private var asked = false; private var fl: SleighModel.Flight? = null
    private val rnd = java.util.Random(); private var last = -1
    private val m = FloatArray(16); private val v = FloatArray(9); private val sp = FloatArray(4 * SPARKS)
    private val spBuf = ByteBuffer.allocateDirect(16 * (SPARKS + 1)).order(ByteOrder.nativeOrder()).asFloatBuffer()

    fun forget() { prog = 0; dot = 0; tried = false; buf.fill(0) }

    /** [sky]: how many pixels of sky there are above the horizon; [cx], [cy]: the middle of the view from the top left; [again]: asks for the map to be drawn in so many milliseconds. */
    fun draw(w: Int, h: Int, sky: Double, cx: Double, cy: Double, f: Double, tilt: Double, bearing: Double, dens: Float, stars: Float, again: (Long) -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (stars < 0.25f) return
        if (start == 0L) {
            if (sky < 34 * dens) return
            if (next == 0L) { next = now + 4_000L + rnd.nextInt(4_000); asked = false }
            if (now < next) { if (!asked) { asked = true; again(next - now + 20) }; return }
            // (the sky wasn't in view when it was time: soon, not at once)
            if (now - next > 20_000L) { next = now + 3_000L; asked = false; return }
            // (a different way from last time)
            var way = rnd.nextInt(SleighModel.ways); if (way == last) way = (way + 1) % SleighModel.ways; last = way
            fl = SleighModel.flight(way, rnd.nextBoolean(), w.toDouble(), sky, f, bearing); start = now
        }
        val g = fl; val t = (now - start) / 1000.0
        if (g == null || t >= g.seconds) { start = 0L; fl = null; next = now + 90_000L + rnd.nextInt(180_000); asked = false; return }
        again(if (DeviceClass.quick()) 16L else 33L)
        if (sky <= 0.0 || !ready()) return
        SleighModel.view(tilt, bearing, v)
        val sx = (2 * f / w).toFloat(); val sy = (2 * f / h).toFloat(); val ox = (2 * cx / w - 1).toFloat(); val oy = (1 - 2 * cy / h).toFloat(); val far = (g.near * 5.6).toFloat(); val haze = (g.near * 3.0).toFloat()
        val lit = 0.8f + 0.2f * stars
        // (nothing is in the depth yet that is needed: the team hides its own far side, and leaves the depth as clear as it found it)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glDepthFunc(GLES20.GL_LESS); GLES20.glDepthMask(true); GLES20.glDepthRangef(0f, 1f); GLES20.glClearDepthf(1f); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(prog)
        GLES20.glUniformMatrix3fv(un[1], 1, false, v, 0); GLES20.glUniform4f(un[2], sx, sy, ox, oy); GLES20.glUniform1f(un[3], (t * SleighModel.GALLOP).toFloat()); GLES20.glUniform4f(un[5], haze, far, lit, 0f)
        for (a in at) GLES20.glEnableVertexAttribArray(a)
        for (k in 0..1) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buf[2 * k]); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, buf[2 * k + 1])
            GLES20.glVertexAttribPointer(at[0], 3, GLES20.GL_FLOAT, false, 52, 0); GLES20.glVertexAttribPointer(at[1], 3, GLES20.GL_FLOAT, false, 52, 12); GLES20.glVertexAttribPointer(at[2], 3, GLES20.GL_FLOAT, false, 52, 24); GLES20.glVertexAttribPointer(at[3], 4, GLES20.GL_FLOAT, false, 52, 36)
            val n = SleighModel.TEAM.size
            for (i in if (k == 0) 0 until n - 1 else n - 1 until n) {
                g.place(i, t, m)
                GLES20.glUniformMatrix4fv(un[0], 1, false, m, 0); GLES20.glUniform2f(un[4], i * 0.9f, if (i == 0) 1f else 0f)
                GLES20.glDrawElements(GLES20.GL_TRIANGLES, count[k], GLES20.GL_UNSIGNED_SHORT, 0)
            }
        }
        for (a in at) GLES20.glDisableVertexAttribArray(a)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        // the sparks, and the glow of Rudolph's nose (marked with 2)
        val n = g.sparks(t, sp); g.place(0, t, m); val q = SleighModel.NOSE
        spBuf.position(0); spBuf.put(sp, 0, 4 * n); for (r in 0..2) spBuf.put(m[r] * q[0] + m[4 + r] * q[1] + m[8 + r] * q[2] + m[12 + r]); spBuf.put(2f); spBuf.position(0)
        GLES20.glDepthMask(false); GLES20.glUseProgram(dot)
        GLES20.glUniformMatrix3fv(du[0], 1, false, v, 0); GLES20.glUniform4f(du[1], sx, sy, ox, oy); GLES20.glUniform4f(du[2], haze, far, lit, f.toFloat())
        GLES20.glEnableVertexAttribArray(dP); GLES20.glVertexAttribPointer(dP, 4, GLES20.GL_FLOAT, false, 16, spBuf); GLES20.glDrawArrays(GLES20.GL_POINTS, 0, n + 1); GLES20.glDisableVertexAttribArray(dP)
        GLES20.glDepthMask(true); GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT); GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
    }

    private fun ready(): Boolean {
        if (prog != 0) return true
        if (tried) return false
        tried = true
        fun link(vs: String, fs: String): Int {
            fun sh(type: Int, s: String): Int { val i = GLES20.glCreateShader(type); GLES20.glShaderSource(i, s.trim()); GLES20.glCompileShader(i); return i }
            val a = sh(GLES20.GL_VERTEX_SHADER, vs); val b = sh(GLES20.GL_FRAGMENT_SHADER, fs); val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, a); GLES20.glAttachShader(p, b); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0); GLES20.glDeleteShader(a); GLES20.glDeleteShader(b)
            if (ok[0] == 0) { GLES20.glDeleteProgram(p); return 0 }
            return p
        }
        val p = link(VS, FS); val d = link(DOT_VS, DOT_FS)
        if (p == 0 || d == 0) return false
        for ((i, s) in arrayOf("a_pos", "a_nrm", "a_col", "a_move").withIndex()) at[i] = GLES20.glGetAttribLocation(p, s)
        for ((i, s) in arrayOf("u_m", "u_v", "u_p", "u_t", "u_who", "u_far").withIndex()) un[i] = GLES20.glGetUniformLocation(p, s)
        dP = GLES20.glGetAttribLocation(d, "a_p"); for ((i, s) in arrayOf("u_v", "u_p", "u_far").withIndex()) du[i] = GLES20.glGetUniformLocation(d, s)
        GLES20.glGenBuffers(4, buf, 0)
        for ((k, s) in arrayOf(SleighModel.reindeer(), SleighModel.sleigh()).withIndex()) {
            val vb = ByteBuffer.allocateDirect(s.v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); vb.put(s.v); vb.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buf[2 * k]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, s.v.size * 4, vb, GLES20.GL_STATIC_DRAW)
            val ib = ByteBuffer.allocateDirect(s.i.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer(); ib.put(s.i); ib.position(0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, buf[2 * k + 1]); GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, s.i.size * 2, ib, GLES20.GL_STATIC_DRAW); count[k] = s.i.size
        }
        prog = p; dot = d; return true
    }

    companion object {
        const val SPARKS = 90
        private const val VS = """
            uniform mat4 u_m; uniform mat3 u_v; uniform vec4 u_p; uniform float u_t; uniform vec2 u_who;
            attribute vec3 a_pos; attribute vec3 a_nrm; attribute vec3 a_col; attribute vec4 a_move;
            varying vec3 v_c; varying vec3 v_n; varying float v_w; varying float v_g;
            void turn(inout vec3 p, inout vec3 n, vec2 at, float a) {
              float c = cos(a); float s = sin(a); vec2 q = p.xz - at;
              p.xz = at + vec2(q.x * c - q.y * s, q.x * s + q.y * c); n.xz = vec2(n.x * c - n.z * s, n.x * s + n.z * c);
            }
            void main() {
              vec3 p = a_pos; vec3 n = a_nrm; float k = a_move.w; float w = u_t + u_who.x + a_move.z;
              if (k > 0.9 && k < 2.9) {
                // a leg: it swings from the hip, and the knee folds as it comes forward
                float hind = step(0.25, fract(k));
                if (k > 1.9) turn(p, n, vec2(a_move.x, a_move.y - 0.48), mix(-1.0, 0.75, hind) * (0.35 + 0.75 * max(0.0, cos(w - 0.4))));
                turn(p, n, a_move.xy, 0.72 * sin(w) + mix(0.18, -0.12, hind));
              } else if (k > 2.9 && k < 3.9 || k > 4.9) turn(p, n, a_move.xy, 0.09 * sin(w + 0.9));
              else if (k > 3.9) { float a = 0.10 + 0.30 * sin(u_t * 0.62); float c = cos(a); float s = sin(a); vec2 q = p.yz - a_move.xy; p.yz = a_move.xy + vec2(q.x * c - q.y * s, q.x * s + q.y * c); }
              vec3 e = u_v * (u_m * vec4(p, 1.0)).xyz;
              v_n = u_v * (mat3(u_m[0].xyz, u_m[1].xyz, u_m[2].xyz) * n);
              v_g = step(1.9, a_col.r); v_c = a_col - 2.0 * v_g;
              if (k > 4.9 && u_who.y > 0.5) { v_c = vec3(1.0, 0.20, 0.14); v_g = 1.0; }
              v_w = e.z;
              gl_Position = vec4(e.x * u_p.x + u_p.z * e.z, e.y * u_p.y + u_p.w * e.z, (e.z * 4005.0 - 40000.0) / 3995.0, e.z);
            }"""
        // (moonlight from the upper left, a little sky light from below and round the edges so they stand out from the dark; far off they fade into the night)
        private const val FS = """
            precision mediump float;
            uniform vec4 u_far; varying vec3 v_c; varying vec3 v_n; varying highp float v_w; varying float v_g;
            void main() {
              vec3 n = normalize(v_n); if (n.z > 0.0) n = -n;
              float d = max(dot(n, vec3(-0.46, 0.72, -0.52)), 0.0); float r = 1.0 - min(1.0, -n.z); r = r * r;
              vec3 c = v_c * (vec3(0.40, 0.42, 0.52) + vec3(0.74, 0.72, 0.68) * d) + vec3(0.30, 0.38, 0.58) * r * 0.42;
              c = mix(c, v_c, v_g) * u_far.z;
              float a = 1.0 - smoothstep(u_far.x, u_far.y, v_w);
              gl_FragColor = vec4(min(c, 1.0) * a, a);
            }"""
        private const val DOT_VS = """
            uniform mat3 u_v; uniform vec4 u_p; uniform vec4 u_far; attribute vec4 a_p; varying vec4 v_c;
            void main() {
              vec3 e = u_v * a_p.xyz; float nose = step(1.5, a_p.w);
              float a = mix(a_p.w, 0.75, nose) * (1.0 - smoothstep(u_far.x, u_far.y, e.z)) * u_far.z;
              v_c = vec4(mix(vec3(1.0, 0.84, 0.46), vec3(1.0, 0.16, 0.10), nose) * a, 0.0);
              gl_Position = vec4(e.x * u_p.x + u_p.z * e.z, e.y * u_p.y + u_p.w * e.z, (e.z * 4005.0 - 40000.0) / 3995.0, e.z);
              if (e.z < 1.0) gl_Position = vec4(9.0, 9.0, 9.0, 1.0);
              gl_PointSize = clamp(mix(0.30 + 0.45 * a_p.w, 1.0, nose) * u_far.w / max(e.z, 1.0), 2.0, 60.0);
            }"""
        private const val DOT_FS = """
            precision mediump float; varying vec4 v_c;
            void main() { float d = length(gl_PointCoord - 0.5) * 2.0; float k = max(0.0, 1.0 - d); gl_FragColor = v_c * (k * k * 0.8 + smoothstep(0.35, 0.15, d)); }"""
    }
}
