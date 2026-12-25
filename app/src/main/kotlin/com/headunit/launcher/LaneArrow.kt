package com.headunit.launcher

/**
 * A lane's arrow as plain lines (x, y pairs): the [shaft] from the bottom to the tip, and the [head]'s three points. A sharp turn or a
 * U-turn has its stem moved over and turns higher up, so its head comes down beside the stem: turned about the usual point it landed on it.
 */
internal class LaneArrow(val shaft: FloatArray, val head: FloatArray) {
    companion object {
        /** [ang]: degrees from straight on, right positive. The stem runs from [base] up to [mid] at [cx]; then [len] to the tip, [wing] the head's reach. */
        fun of(ang: Float, cx: Float, base: Float, mid: Float, len: Float, wing: Float): LaneArrow {
            val side = if (ang < 0f) -1f else 1f; val a = Math.abs(ang)
            fun head(x: Float, y: Float, deg: Float, w: Float): FloatArray {
                val r = Math.toRadians(deg.toDouble()); val ux = Math.sin(r).toFloat(); val uy = -Math.cos(r).toFloat()
                return floatArrayOf(x - (ux - uy) * w, y - (uy + ux) * w, x, y, x - (ux + uy) * w, y - (uy - ux) * w)
            }
            if (a > 160f) {
                val r = 0.42f * len; val top = mid - 0.3f * len; val tip = mid + 0.35f * len
                val s = ArrayList<Float>(); s += cx - side * r; s += base
                for (i in 0..10) { val t = Math.PI * i / 10; s += cx - side * r * Math.cos(t).toFloat(); s += top - r * Math.sin(t).toFloat() }
                s += cx + side * r; s += tip
                return LaneArrow(s.toFloatArray(), head(cx + side * r, tip, 180f, wing * 0.75f))
            }
            val back = a > 110f
            val x = if (back) cx - side * 0.54f * len else cx; val y = if (back) mid - 0.62f * len else mid; val l = if (back) 1.46f * len else len
            val r = Math.toRadians(ang.toDouble())
            val tx = x + Math.sin(r).toFloat() * l; val ty = y - Math.cos(r).toFloat() * l
            return LaneArrow(floatArrayOf(x, base, x, y, tx, ty), head(tx, ty, ang, if (back) wing * 0.8f else wing))
        }
    }
}
