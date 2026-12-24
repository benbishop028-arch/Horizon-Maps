package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Santa's sleigh and reindeer crossing the night sky now and then in December, with a trail of sparks: one small picture moved over the sky
 * [LandmarkLayer] draws, behind the buildings. Nothing is drawn, and the map isn't kept awake, between flights. The map's drawing thread only.
 */
internal class Sleigh {
    private var prog = 0; private var tex = 0; private var tried = false; private var aP = 0; private var uAt = 0; private var uK = 0; private var uT = 0
    private var next = 0L; private var start = 0L; private var right = true; private var level = 0.5; private var asked = false
    private val rnd = java.util.Random()
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)); position(0) }

    fun forget() { prog = 0; tex = 0; tried = false }

    /** [sky]: how many pixels of sky there are above the horizon; [again]: asks for the map to be drawn in so many milliseconds. */
    fun draw(w: Int, h: Int, sky: Double, dens: Float, stars: Float, again: (Long) -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (sky < 26 * dens || stars < 0.35f) return
        if (next == 0L) { next = now + 15_000L + rnd.nextInt(30_000); asked = false }
        if (now < next) { if (!asked) { asked = true; again(next - now + 20) }; return }
        // (the sky wasn't in view when it was time: soon, not at once)
        if (start == 0L) { if (now - next > 20_000L) { next = now + 4000L; asked = false; return }; start = now; right = rnd.nextBoolean(); level = 0.42 + 0.22 * rnd.nextDouble() }
        val t = (now - start) / FLIGHT.toDouble()
        if (t >= 1.0) { start = 0L; next = now + 120_000L + rnd.nextInt(240_000); asked = false; return }
        if (!ready()) return
        val high = Math.min(sky * 0.5, 44.0 * dens); val wide = high * W / H; val len = wide * 1.1
        val x = -wide + (w + 2 * wide + len) * t; val y = sky * level - high / 2 + Math.sin(t * 9) * high * 0.16 - Math.sin(t * Math.PI) * sky * 0.10
        GLES20.glUseProgram(prog); GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        GLES20.glUniform1f(uT, ((now - start) / 1000.0).toFloat())
        GLES20.glEnableVertexAttribArray(aP); GLES20.glVertexAttribPointer(aP, 2, GLES20.GL_FLOAT, false, 8, quad)
        // (from pixels to the screen's own measure; flying left, the picture is turned over)
        fun put(x0: Double, x1: Double, kind: Float) {
            val a = if (right) x0 else w - x0; val b = if (right) x1 else w - x1
            GLES20.glUniform4f(uAt, (a / w * 2 - 1).toFloat(), (1 - (y + high) / h * 2).toFloat(), ((b - a) / w * 2).toFloat(), (high / h * 2).toFloat())
            GLES20.glUniform2f(uK, kind, stars); GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        put(x - len, x + wide * 0.06, 1f); put(x, x + wide, 0f)
        GLES20.glDisableVertexAttribArray(aP); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        again(40L)
    }

    private fun ready(): Boolean {
        if (prog != 0) return true
        if (tried) return false
        tried = true
        fun sh(type: Int, s: String): Int { val i = GLES20.glCreateShader(type); GLES20.glShaderSource(i, s); GLES20.glCompileShader(i); return i }
        val v = sh(GLES20.GL_VERTEX_SHADER, VS); val f = sh(GLES20.GL_FRAGMENT_SHADER, FS); val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
        val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0); GLES20.glDeleteShader(v); GLES20.glDeleteShader(f)
        if (ok[0] == 0) { GLES20.glDeleteProgram(p); return false }
        aP = GLES20.glGetAttribLocation(p, "a_p"); uAt = GLES20.glGetUniformLocation(p, "u_at"); uK = GLES20.glGetUniformLocation(p, "u_k"); uT = GLES20.glGetUniformLocation(p, "u_t")
        val id = IntArray(1); GLES20.glGenTextures(1, id, 0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        for ((k, q) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR_MIPMAP_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE)) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, q)
        val b = picture(); GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0); b.recycle(); GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        tex = id[0]; prog = p; return true
    }

    companion object {
        const val W = 1024; const val H = 256
        private const val FLIGHT = 17_000L
        private const val VS = "attribute vec2 a_p; uniform vec4 u_at; varying vec2 v; void main() { v = vec2(a_p.x, 1.0 - a_p.y); gl_Position = vec4(u_at.xy + a_p * u_at.zw, 0.0, 1.0); }"
        // (u_k.x: 0 the sleigh, 1 the sparks behind it, which twinkle, fall a little and go out)
        private const val FS = """
            precision highp float;
            varying vec2 v; uniform sampler2D u_tex; uniform vec2 u_k; uniform float u_t;
            float r(vec2 p) { return fract(sin(dot(p, vec2(12.99, 78.23))) * 43758.54); }
            void main() {
              if (u_k.x < 0.5) { gl_FragColor = texture2D(u_tex, v) * u_k.y; return; }
              vec2 g = vec2(v.x * 34.0, v.y * 8.0); vec2 c = floor(g); float h = r(c);
              vec2 q = fract(g) - 0.5 - (vec2(r(c + 3.1), r(c + 7.7)) - 0.5) * 0.6;
              float band = 1.0 - smoothstep(0.04, 0.10 + 0.20 * (1.0 - v.x), abs(v.y - 0.70 - 0.10 * (1.0 - v.x)));
              float a = step(0.35, h) * smoothstep(0.42, 0.05, length(q)) * band * pow(clamp(v.x, 0.001, 1.0), 1.5) * 1.3 * (0.55 + 0.45 * sin(u_t * 9.0 + h * 40.0)) * u_k.y;
              a = min(a, 1.0); gl_FragColor = vec4(vec3(1.0, 0.86, 0.50) * a, a);
            }"""

        /** The picture, flying to the right: four reindeer, the reins, the sleigh with its sack, and Santa. */
        fun picture(): Bitmap {
            val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val c = Canvas(b); val f = Paint(Paint.ANTI_ALIAS_FLAG); val l = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
            fun p(d: Path.() -> Unit) = Path().apply(d)
            fun fill(col: Long, d: Path.() -> Unit) { f.color = col.toInt(); c.drawPath(p(d), f) }
            fun line(col: Long, w: Float, d: Path.() -> Unit) { l.color = col.toInt(); l.strokeWidth = w; c.drawPath(p(d), l) }
            // reins
            line(0xFFE8C36A, 4f) { moveTo(268f, 128f); quadTo(330f, 152f, 392f, 124f); lineTo(950f, 96f) }
            for (i in 0 until 4) {
                val x = 372f + 150f * i; val y = 132f - 9f * i; val up = i % 2 == 0
                c.save(); c.translate(x, y); c.rotate(-7f)
                // legs, at a gallop
                val leg = 0xFF9A6B42; val far = 0xFF7C5433
                line(far, 8f) { moveTo(78f, 24f); lineTo(if (up) 104f else 92f, 42f); lineTo(if (up) 98f else 112f, 62f) }; line(far, 8f) { moveTo(14f, 24f); lineTo(if (up) -8f else 4f, 44f); lineTo(if (up) -24f else -14f, 58f) }
                line(leg, 9f) { moveTo(70f, 24f); lineTo(if (up) 86f else 98f, 46f); lineTo(if (up) 106f else 92f, 58f) }; line(leg, 9f) { moveTo(20f, 24f); lineTo(if (up) 6f else -8f, 46f); lineTo(if (up) -10f else -26f, 52f) }
                // body, tail, neck and head
                fill(0xFFB07C4E) { addOval(android.graphics.RectF(4f, -12f, 88f, 32f), Path.Direction.CW) }
                fill(0xFFB07C4E) { moveTo(62f, 2f); lineTo(92f, -46f); lineTo(110f, -36f); lineTo(88f, 18f); close() }
                fill(0xFFB98757) { addOval(android.graphics.RectF(86f, -60f, 132f, -34f), Path.Direction.CW) }
                fill(0xFFF3E9DA) { addOval(android.graphics.RectF(-4f, -10f, 14f, 6f), Path.Direction.CW) }
                fill(0xFFB98757) { moveTo(88f, -52f); lineTo(76f, -64f); lineTo(94f, -60f); close() }
                f.color = if (i == 3) 0xFFFF4A3D.toInt() else 0xFF3A2A20.toInt(); c.drawCircle(131f, -45f, if (i == 3) 8f else 5f, f)
                f.color = 0xFF2A1E18.toInt(); c.drawCircle(108f, -50f, 3f, f)
                line(0xFFE9D3AE, 5f) { moveTo(98f, -58f); quadTo(84f, -78f, 92f, -100f); moveTo(89f, -78f); lineTo(74f, -90f); moveTo(104f, -58f); quadTo(106f, -80f, 118f, -96f); moveTo(107f, -80f); lineTo(98f, -98f) }
                line(0xFFD23B3B, 7f) { moveTo(76f, -20f); lineTo(100f, -12f) }; line(0xFFD23B3B, 6f) { moveTo(44f, -12f); quadTo(38f, 10f, 44f, 32f) }
                c.restore()
            }
            // the sleigh: runners, the body, a gold edge
            line(0xFFE8C36A, 8f) { moveTo(46f, 226f); lineTo(262f, 226f); quadTo(306f, 224f, 300f, 188f); moveTo(96f, 200f); lineTo(90f, 226f); moveTo(222f, 200f); lineTo(230f, 226f) }
            fill(0xFF8C6239) { moveTo(52f, 130f); quadTo(40f, 60f, 92f, 56f); quadTo(142f, 52f, 146f, 134f); close() }
            line(0xFFF6E3A1, 5f) { moveTo(72f, 66f); quadTo(92f, 78f, 116f, 62f) }
            fill(0xFF3E6FD0) { addRect(56f, 88f, 88f, 132f, Path.Direction.CW) }; fill(0xFF2F8F5B) { addRect(104f, 98f, 138f, 134f, Path.Direction.CW) }
            // Santa
            fill(0xFFD23B3B) { moveTo(150f, 146f); quadTo(150f, 82f, 188f, 80f); quadTo(226f, 82f, 226f, 146f); close() }
            line(0xFFD23B3B, 20f) { moveTo(202f, 102f); lineTo(248f, 122f) }; f.color = 0xFFF4F1EA.toInt(); c.drawCircle(254f, 124f, 11f, f)
            f.color = 0xFFF2C9A8.toInt(); c.drawCircle(194f, 64f, 20f, f)
            fill(0xFFF8F6F2) { moveTo(176f, 66f); quadTo(180f, 102f, 206f, 100f); quadTo(222f, 90f, 214f, 68f); quadTo(200f, 78f, 176f, 66f); close() }
            fill(0xFFD23B3B) { moveTo(172f, 56f); quadTo(176f, 26f, 158f, 22f); quadTo(200f, 12f, 214f, 52f); close() }
            line(0xFFF8F6F2, 11f) { moveTo(173f, 56f); lineTo(214f, 53f) }; f.color = 0xFFF8F6F2.toInt(); c.drawCircle(157f, 25f, 10f, f)
            fill(0xFFC62F33) { moveTo(40f, 118f); quadTo(58f, 138f, 150f, 138f); lineTo(240f, 138f); quadTo(262f, 136f, 268f, 104f); quadTo(300f, 118f, 284f, 168f); quadTo(272f, 204f, 226f, 204f); lineTo(100f, 204f); quadTo(44f, 200f, 40f, 118f); close() }
            line(0xFFE8C36A, 7f) { moveTo(40f, 118f); quadTo(58f, 138f, 150f, 138f); lineTo(240f, 138f); quadTo(262f, 136f, 268f, 104f) }
            line(0xFFE8C36A, 5f) { moveTo(80f, 168f); quadTo(150f, 192f, 240f, 166f) }
            return b
        }
    }
}
