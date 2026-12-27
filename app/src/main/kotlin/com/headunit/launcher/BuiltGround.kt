package com.headunit.launcher

/**
 * Where a map piece's buildings stand, as a grid of small squares (plain Kotlin, no Android), so no tree is drawn growing out of a roof:
 * a bit for each, about 50 KB for a whole piece. In metres from the piece's middle, east and south; [half]: to its edge.
 */
class BuiltGround(private val half: Double) {
    private val n = Math.ceil(2 * half / CELL).toInt().coerceIn(1, 2000)
    private val bits = java.util.BitSet(n * n)

    /** A building: its outline and courtyards, as x, y, x, y... */
    fun add(rings: List<DoubleArray>) {
        val r0 = rings.firstOrNull() ?: return
        var y0 = Double.MAX_VALUE; var y1 = -Double.MAX_VALUE; var q = 1
        while (q < r0.size) { y0 = Math.min(y0, r0[q]); y1 = Math.max(y1, r0[q]); q += 2 }
        val j0 = Math.max(0, Math.floor((y0 + half) / CELL).toInt()); val j1 = Math.min(n - 1, Math.floor((y1 + half) / CELL).toInt())
        val cuts = ArrayList<Double>()
        for (j in j0..j1) {
            // (along the middle of each row of squares: inside between the first crossing and the second, and so on)
            val y = (j + 0.5) * CELL - half; cuts.clear()
            for (r in rings) { val m = r.size / 2
                for (i in 0 until m) { val k = (i + 1) % m; val a = r[2 * i + 1]; val b = r[2 * k + 1]
                    if ((a > y) != (b > y)) cuts += r[2 * i] + (y - a) / (b - a) * (r[2 * k] - r[2 * i]) } }
            cuts.sort()
            var c = 0
            while (c + 1 < cuts.size) {
                val i0 = Math.max(0, Math.floor((cuts[c] + half) / CELL).toInt()); val i1 = Math.min(n - 1, Math.floor((cuts[c + 1] + half) / CELL).toInt())
                if (i1 >= i0) bits.set(j * n + i0, j * n + i1 + 1)
                c += 2
            }
        }
    }

    fun at(x: Double, y: Double): Boolean {
        val i = Math.floor((x + half) / CELL).toInt(); val j = Math.floor((y + half) / CELL).toInt()
        return i in 0 until n && j in 0 until n && bits.get(j * n + i)
    }

    private companion object { const val CELL = 2.5 }
}
