package com.headunit.launcher

/**
 * A few of a map piece's houses, for a pumpkin or some eggs by the front door in season (plain Kotlin, no Android). About one house in nine,
 * the same ones every time. Kept for each: the middles of its four longest walls and the way each faces.
 */
internal object Homes {
    /** Numbers kept for a house: four walls of x, y (metres from the piece's middle, east and south), and the way it faces, x and y. */
    const val SIZE = 16
    private const val ONE_IN = 9

    fun pick(rings: List<DoubleArray>, edge: Double): FloatArray {
        val out = ArrayList<Float>()
        for (r in rings) {
            val n = r.size / 2; if (n !in 4..12) continue
            // (by its own place, so it doesn't change when a neighbour does)
            var h = (Math.round(r[0] * 10) * 73856093L xor Math.round(r[1] * 10) * 19349663L) * -7046029254386353131L; h = h xor (h ushr 33)
            if (Math.floorMod(h, ONE_IN.toLong()) != 0L) continue
            var a = 0.0; for (i in 0 until n) { val j = (i + 1) % n; a += r[2 * i] * r[2 * j + 1] - r[2 * j] * r[2 * i + 1] }
            if (Math.abs(a) / 2 !in 40.0..260.0 || (0 until 2 * n).any { Math.abs(r[it]) >= edge }) continue
            val s = if (a > 0) 1.0 else -1.0
            val walls = (0 until n).map { i -> val j = (i + 1) % n; val dx = r[2 * j] - r[2 * i]; val dy = r[2 * j + 1] - r[2 * i + 1]; val l = Math.hypot(dx, dy).coerceAtLeast(1e-6)
                doubleArrayOf(l, (r[2 * i] + r[2 * j]) / 2, (r[2 * i + 1] + r[2 * j + 1]) / 2, dy / l * s, -dx / l * s) }.sortedByDescending { it[0] }
            for (w in 0 until 4) for (q in 1..4) out.add(walls[w][q].toFloat())
        }
        return out.toFloatArray()
    }

    /**
     * Where to put something outside house [i] of [homes]: x, y and the way it faces, by the wall nearest the road, or null when none has a
     * road close by or it would stand in the road. [gap]: how far a place is from the nearest road's edge.
     */
    fun front(homes: FloatArray, i: Int, gap: (Double, Double) -> Double): DoubleArray? {
        var best: DoubleArray? = null; var bg = 25.0
        for (w in 0 until 4) {
            val o = i * SIZE + 4 * w; val nx = homes[o + 2].toDouble(); val ny = homes[o + 3].toDouble()
            // (a step out from the wall, and to one side of the door)
            val x = homes[o] + nx * 1.1 - ny * 1.2; val y = homes[o + 1] + ny * 1.1 + nx * 1.2; val g = gap(x, y)
            if (g < bg) { bg = g; best = doubleArrayOf(x, y, Math.atan2(ny, nx)) }
        }
        return if (bg < -1.5) null else best
    }
}
