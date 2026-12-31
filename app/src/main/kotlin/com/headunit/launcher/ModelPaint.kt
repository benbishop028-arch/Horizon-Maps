package com.headunit.launcher

/**
 * The colours of your own 3D model, from the pictures on its faces. The map draws a model by the colour of its corners, with no pictures, and
 * each part took its picture's average: a model whose parts all share one big picture came out grey all over (#870). Now each corner takes
 * the picture's colour at its own spot, so paint, glass, tyres and lights keep theirs; lettering finer than the corners is still lost.
 */
object ModelPaint {
    private val linear = FloatArray(256) { Math.pow(it / 255.0, 2.2).toFloat() }

    /** A picture [w] by [h] ([px]: as Android's colours, from the top left). */
    class Pic(val w: Int, val h: Int, val px: IntArray) {
        /** Its average colour (linear, red green blue), leaving out the see-through parts. */
        fun average(): FloatArray {
            var r = 0.0; var g = 0.0; var b = 0.0; var n = 0
            for (c in px) { if ((c ushr 24) < 32) continue; r += linear[(c shr 16) and 255]; g += linear[(c shr 8) and 255]; b += linear[c and 255]; n++ }
            return if (n == 0) floatArrayOf(1f, 1f, 1f) else floatArrayOf((r / n).toFloat(), (g / n).toFloat(), (b / n).toFloat())
        }

        /** The colour at [u], [v] (0 to 1 across and down, repeating beyond). */
        fun at(u: Float, v: Float): Int {
            if (u.isNaN() || v.isNaN() || u.isInfinite() || v.isInfinite()) return -1
            // (exactly 1 is the far edge, not the near one again)
            val fu = if (u == 1f) 1f else u - Math.floor(u.toDouble()).toFloat(); val fv = if (v == 1f) 1f else v - Math.floor(v.toDouble()).toFloat()
            return px[(fv * h).toInt().coerceIn(0, h - 1) * w + (fu * w).toInt().coerceIn(0, w - 1)]
        }
    }

    /**
     * Each of the [n] corners' colour (linear, three numbers each): the average, over the triangles it's in ([tri]), of the picture a little
     * inside the triangle from it. Right on the corner is often the very edge of its patch, where the picture's background shows.
     */
    fun corners(pic: Pic, uv: FloatArray, tri: IntArray, n: Int): FloatArray {
        val out = FloatArray(n * 3); val seen = IntArray(n)
        var t = 0
        while (t + 2 < tri.size) {
            val a = tri[t]; val b = tri[t + 1]; val c = tri[t + 2]; t += 3
            if (a !in 0 until n || b !in 0 until n || c !in 0 until n) continue
            val mu = (uv[a * 2] + uv[b * 2] + uv[c * 2]) / 3; val mv = (uv[a * 2 + 1] + uv[b * 2 + 1] + uv[c * 2 + 1]) / 3
            for (k in 0 until 3) {
                val q = if (k == 0) a else if (k == 1) b else c
                val p = pic.at(uv[q * 2] + (mu - uv[q * 2]) * INSIDE, uv[q * 2 + 1] + (mv - uv[q * 2 + 1]) * INSIDE)
                if ((p ushr 24) < 32) continue
                out[q * 3] += linear[(p shr 16) and 255]; out[q * 3 + 1] += linear[(p shr 8) and 255]; out[q * 3 + 2] += linear[p and 255]; seen[q]++
            }
        }
        val av by lazy { pic.average() }
        for (i in 0 until n) for (k in 0 until 3) out[i * 3 + k] = if (seen[i] > 0) out[i * 3 + k] / seen[i] else av[k]
        return out
    }
    private const val INSIDE = 0.15f

    /** Moves the places on the picture as the file says (glTF's KHR_texture_transform): scaled, turned ([turn], radians), then shifted. */
    fun move(uv: FloatArray, du: Double, dv: Double, su: Double, sv: Double, turn: Double) {
        val c = Math.cos(turn); val s = Math.sin(turn)
        for (i in 0 until uv.size / 2) {
            val u = uv[i * 2] * su; val v = uv[i * 2 + 1] * sv
            uv[i * 2] = (c * u + s * v + du).toFloat(); uv[i * 2 + 1] = (-s * u + c * v + dv).toFloat()
        }
    }
}
