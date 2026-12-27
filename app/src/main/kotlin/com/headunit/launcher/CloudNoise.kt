package com.headunit.launcher

/** The soft pattern the clouds are cut from: made once, a square that repeats without a seam ([N] across, one byte each). */
internal object CloudNoise {
    const val N = 512
    /** How many of the biggest puffs lie across it. */
    const val CELLS = 8

    fun make(seed: Long = 4L): ByteArray {
        val out = FloatArray(N * N)
        val r = java.util.Random(seed)
        var cells = CELLS; var amp = 0.5f; var sum = 0f
        repeat(5) {
            val g = FloatArray(cells * cells) { r.nextFloat() }
            // (the same places and eased steps along every row and column: worked out once for each size of puff)
            val i0 = IntArray(N); val i1 = IntArray(N); val t = FloatArray(N)
            for (x in 0 until N) { val v = x * cells / N.toFloat(); val i = v.toInt(); val f = v - i; i0[x] = i % cells; i1[x] = (i + 1) % cells; t[x] = f * f * (3 - 2 * f) }
            for (y in 0 until N) {
                val a = i0[y] * cells; val b = i1[y] * cells; val ty = t[y]; val row = y * N
                for (x in 0 until N) {
                    val p = g[a + i0[x]]; val q = g[b + i0[x]]
                    val top = p + (g[a + i1[x]] - p) * t[x]; val low = q + (g[b + i1[x]] - q) * t[x]
                    out[row + x] += amp * (top + (low - top) * ty)
                }
            }
            sum += amp; cells *= 2; amp *= 0.5f
        }
        return ByteArray(N * N) { (out[it] / sum * 255f + 0.5f).toInt().coerceIn(0, 255).toByte() }
    }
}
