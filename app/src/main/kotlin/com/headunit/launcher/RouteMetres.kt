package com.headunit.launcher

/**
 * One way of measuring a route. Your place along it is measured on its line, by [Geo.dist], which takes the Earth for a ball; TomTom gives the
 * turns and the whole length by its exact shape. Going east or west in Germany that is 0.3% more, so on a drive of 100 km the turns, the voice and
 * the distance left ended up almost 300 m behind the map (joebGer19, #604 and #786). Everything is put on the line's own metres instead.
 */
internal object RouteMetres {
    /**
     * [off], metres along the route as the service counts them, on the line's own metres. [index]: the line's point it is at (-1: not known), used
     * where it agrees; [cum]: metres along the line of every point; [said]: the service's length of the whole route (0: not known).
     */
    fun own(off: Double, index: Int, cum: DoubleArray, said: Double): Double {
        val len = cum.lastOrNull() ?: 0.0
        if (len <= 0.0) return off
        val even = (if (said > 0.0) off * len / said else off).coerceIn(0.0, len)
        // (the difference isn't the same all the way, more on a road going east than on one going north: the point itself is exact)
        return if (index in cum.indices && Math.abs(cum[index] - even) <= 30.0 + 0.004 * len) cum[index] else even
    }
}
