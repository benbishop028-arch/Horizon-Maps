package com.headunit.launcher

/**
 * Your car (the picture or the real 3D one) zoomed in close: it keeps its size on the screen while the road grows, until a real car on that
 * road would be bigger, and then grows with the road (CroniX-Business, #779). The arrows and your own picture never do.
 */
internal object CarGrow {
    /**
     * How many times its usual size the car is drawn. [carPx]: its usual size, in pixels for each metre of car (0: not a car); [roadPx]: pixels
     * for each metre of road where it is; [shortPx]: the map's short side, a third of which is the longest it grows to.
     */
    fun of(carPx: Double, roadPx: Double, shortPx: Double): Double {
        if (!(carPx > 0.0) || !(roadPx > carPx)) return 1.0
        return minOf(roadPx / carPx, maxOf(1.0, shortPx / 3.0 / (4.4 * carPx)))
    }
}
