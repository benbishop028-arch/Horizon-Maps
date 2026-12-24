package com.headunit.launcher

/**
 * The lane to be in before a turn: the route line moves into it and turns into a green, softly glowing lane that carries on round the turn
 * (Settings › Turn card & lanes › Lit lane). These are its measurements.
 */
internal object GreenLane {
    /** How wide a lane is between its white lines (metres): the glow stops there where the route line leaves it room. */
    private const val LANE_M = 3.3
    /** The zoom levels the widths are given at. */
    val ZOOMS = listOf(13, 15, 16, 17, 18, 19, 20)
    /** The green by day and by night. */
    fun colour(night: Boolean): Int = if (night) 0xFF27BF89.toInt() else 0xFF12A56F.toInt()

    /** Screen units a metre takes up at zoom [z] and latitude [lat]. */
    fun perMetre(z: Double, lat: Double): Double = 512.0 * Math.pow(2.0, z) / (40_075_016.7 * Math.cos(Math.toRadians(lat.coerceIn(-80.0, 80.0))))

    /** Its width: the route line's own with its edge ([route]), and a hair more so no blue shows either side. */
    fun width(route: Double): Double = route * 1.03

    /** The glow's full width at zoom [z]: a soft edge round the green that stays inside the lane where there's room, and thin where there isn't. */
    fun glow(z: Double, lat: Double, route: Double): Double = (LANE_M * perMetre(z, lat)).coerceIn(route * 1.15, route * 1.5)

    /**
     * The route line's width with its edge at zoom [z] while it runs down a drawn lane: no wider than the lane, close in ([route] is its
     * usual one, which covers a lane and a half there), and never thinner than [THIN].
     */
    fun inLane(z: Double, lat: Double, route: Double): Double = if (z < 16.0) route else minOf(route, maxOf(LANE_M * perMetre(z, lat), THIN))
    private const val THIN = 16.0

    /** The light over the lanes to use, [band] metres wide as drawn: the whole of them between their lines, and a little wider than the line. */
    fun light(z: Double, lat: Double, band: Double, line: Double): Double = maxOf((band - 0.3) * perMetre(z, lat), line * 1.15)

    /** How long the lane arrows are on the road (metres), as painted ones are; and how much of their picture that is (56 of its 80 high). */
    private const val ARROW_M = 4.6
    const val ARROW_PART = 56.0 / 80.0

    /**
     * The size to draw a lane arrow's picture at, at zoom [z], when the picture is [high] screen units tall: the same length on the road on
     * every screen (it went by the screen's own dots, so the arrows were tiny on a sharp phone and far bigger on a head unit).
     */
    fun arrowSize(z: Double, lat: Double, high: Double): Double = ARROW_M * perMetre(z, lat) / (high * ARROW_PART).coerceAtLeast(1.0)

    /**
     * Where the green starts and ends, as metres along the route, for a junction at [off]: [clear] metres before it, but not before the
     * junction before that one ([prev]), to [on] metres after it. Null when there's no room for it.
     */
    fun span(off: Double, prev: Double, clear: Double, on: Double, len: Double): Pair<Double, Double>? {
        val a = maxOf(0.0, off - clear, if (prev >= 0) prev + 20.0 else 0.0); val b = minOf(len, off + on)
        return if (off - a < 20.0) null else a to b
    }

    /** Places from [a] to [b] metres along the route, every 4 m counted from the junction at [off], so every line drawn through them bends alike there. */
    fun steps(a: Double, b: Double, off: Double): List<Double> {
        val out = arrayListOf(a)
        var o = off + (Math.floor((a - off) / 4.0) + 1) * 4.0
        while (o < b - 0.01) { if (o > a + 0.01) out += o; o += 4.0 }
        out += b
        return out
    }
}
