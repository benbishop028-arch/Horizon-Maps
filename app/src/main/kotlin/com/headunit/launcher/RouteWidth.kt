package com.headunit.launcher

/**
 * How wide the route line is drawn. Far out it is wider than its road, so it can be followed; from zoom 16 in, never wider than the street
 * it runs along (an ordinary residential one: the bigger roads are drawn wider than that).
 */
internal object RouteWidth {
    /** The zoom levels the widths are given at. */
    val ZOOMS = listOf(10, 13, 15, 16, 17, 18, 19, 20)
    /** The line itself, before the driver's own width setting. */
    private val LINE = listOf(10.0 to 3.0, 13.0 to 6.5, 15.0 to 10.0, 17.0 to 16.0, 19.0 to 28.0, 20.0 to 42.0)
    /** The widest it may be with its edge, close in: about nine tenths of a residential street as the map draws it (11.9 at zoom 16, 16.6 at 17, 23.8 at 18, 56 at 20). */
    private val STREET = listOf(15.0 to 12.0, 16.0 to 12.0, 17.0 to 15.0, 18.0 to 21.0, 19.0 to 32.5, 20.0 to 50.0)

    fun line(z: Double): Double = at(LINE, z)
    fun street(z: Double): Double = if (z < 15.0) Double.MAX_VALUE else at(STREET, z)

    /**
     * The line's width at zoom [z], [k] times its usual one, with an edge that makes it [edge] times as wide. [own] is the driver's width
     * setting (1 = 100%): a thicker line fills the street, but doesn't spill over it. For a map drawn at another scale, [ratio] is how
     * much smaller its sizes end up on the screen and [shift] how far its zoom is from the one the streets are drawn at.
     */
    fun width(z: Double, k: Double, edge: Double, own: Double = 1.0, ratio: Double = 1.0, shift: Double = 0.0): Double =
        minOf(line(z) * k, street(z + shift) * own.coerceAtMost(1.1) / edge / ratio)

    private fun at(st: List<Pair<Double, Double>>, z: Double): Double {
        if (z <= st.first().first) return st.first().second
        for (i in 1 until st.size) {
            val (z0, w0) = st[i - 1]; val (z1, w1) = st[i]
            if (z <= z1) return w0 + (w1 - w0) * (Math.pow(1.7, z - z0) - 1) / (Math.pow(1.7, z1 - z0) - 1)
        }
        return st.last().second
    }
}
