package com.headunit.launcher

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * The route as a flat strip on the ground, for [LandmarkLayer]. The route line is part of the map, under our 3D layer, so the buildings'
 * shadows were painted over it and it went dark in narrow streets. The strip goes into the depth only, before the shadows: they then stop
 * at the line's edges, while buildings in front still hide it. A few hundred triangles at most, worked out again only when the shadows move
 * on or the route changes.
 */
class RouteStrip {
    val buf: FloatBuffer by lazy { ByteBuffer.allocateDirect(MOST * 24 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer() }
    private var of: List<LL>? = null; private var ofX = 0.0; private var ofY = 0.0; private var ofR = 0.0; private var n = 0
    private val v = FloatArray(24)

    /**
     * Fills [buf] with the pieces of [route] within [r] metres of (mx, my) (the world from 0 to 1 each way), in metres from there, east and
     * south: x, y, and which way that corner goes. Returns how many corners.
     */
    fun points(route: List<LL>, mx: Double, my: Double, r: Double): Int {
        if (route === of && mx == ofX && my == ofY && r == ofR) return n
        of = route; ofX = mx; ofY = my; ofR = r; n = 0
        if (route.size < 2) return 0
        val lat0 = Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1.0 - 2.0 * my)))); val lon0 = mx * 360.0 - 180.0
        val k = 40075016.686 * Math.cos(Math.toRadians(lat0))
        // (a quick check in degrees first: a long route has tens of thousands of points, nearly all of them elsewhere)
        val dLat = (r + 60.0) / 110_000.0; val dLon = (r + 60.0) / (k / 360.0)
        var segs = 0
        buf.clear()
        for (i in 1 until route.size) {
            val a = route[i - 1]; val b = route[i]
            if (a.lat > lat0 + dLat && b.lat > lat0 + dLat || a.lat < lat0 - dLat && b.lat < lat0 - dLat) continue
            if (a.lon > lon0 + dLon && b.lon > lon0 + dLon || a.lon < lon0 - dLon && b.lon < lon0 - dLon) continue
            if (segs >= MOST) break
            val ax = ((a.lon + 180.0) / 360.0 - mx) * k; val ay = (mercY(a.lat) - my) * k
            val bx = ((b.lon + 180.0) / 360.0 - mx) * k; val by = (mercY(b.lat) - my) * k
            val len = Math.hypot(bx - ax, by - ay); if (len < 0.05) continue
            val tx = ((bx - ax) / len).toFloat(); val ty = ((by - ay) / len).toFloat()
            // (each piece runs on by half the width at both ends, so there is no gap at a bend)
            corner(0, ax, ay, -tx - ty, -ty + tx); corner(1, ax, ay, -tx + ty, -ty - tx); corner(2, bx, by, tx - ty, ty + tx)
            corner(3, bx, by, tx - ty, ty + tx); corner(4, ax, ay, -tx + ty, -ty - tx); corner(5, bx, by, tx + ty, ty - tx)
            buf.put(v); segs++
        }
        n = segs * 6
        return n
    }
    private fun corner(i: Int, x: Double, y: Double, dx: Float, dy: Float) { v[i * 4] = x.toFloat(); v[i * 4 + 1] = y.toFloat(); v[i * 4 + 2] = dx; v[i * 4 + 3] = dy }
    private fun mercY(lat: Double) = 0.5 - Math.log(Math.tan(Math.PI / 4 + Math.toRadians(lat) / 2)) / (2 * Math.PI)

    companion object {
        const val MOST = 1024
        /** The line's width at [zoom], from its [stops], as the map works it out (growing 1.7 times a zoom level between them). */
        fun width(stops: List<Pair<Double, Double>>, zoom: Double): Double {
            if (zoom <= stops[0].first) return stops[0].second
            for (i in 1 until stops.size) if (zoom <= stops[i].first) {
                val a = stops[i - 1]; val b = stops[i]
                return a.second + (b.second - a.second) * (Math.pow(1.7, zoom - a.first) - 1) / (Math.pow(1.7, b.first - a.first) - 1)
            }
            return stops.last().second
        }
    }
}
