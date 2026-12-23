package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.hypot

/** Pure geometry used to splice lane guidance and turn-arrow gaps into the rendered route line. */
internal object MapRouteGeometry {

    /** Move a route-related point onto the nearby lane-shift polyline, using the existing 10 m tolerance. */
    fun shiftPoint(point: LL, shift: List<LL>): LL {
        if (shift.size < 3) return point
        val longitudeScale = cos(Math.toRadians(point.lat)) * 111320.0
        val latitudeScale = 110574.0
        var bestDistance = 10.0
        var bestPoint: LL? = null
        for (i in 0 until shift.size - 1) {
            val a = shift[i]
            val b = shift[i + 1]
            val ax = (a.lon - point.lon) * longitudeScale
            val ay = (a.lat - point.lat) * latitudeScale
            val bx = (b.lon - point.lon) * longitudeScale
            val by = (b.lat - point.lat) * latitudeScale
            if ((ax > bestDistance && bx > bestDistance) || (ax < -bestDistance && bx < -bestDistance) ||
                (ay > bestDistance && by > bestDistance) || (ay < -bestDistance && by < -bestDistance)) continue
            val dx = bx - ax
            val dy = by - ay
            val lengthSquared = dx * dx + dy * dy
            if (lengthSquared < 0.01) continue
            val fraction = -(ax * dx + ay * dy) / lengthSquared
            if (fraction < 0.0 || fraction > 1.0) continue
            val distance = hypot(ax + dx * fraction, ay + dy * fraction)
            if (distance < bestDistance) {
                bestDistance = distance
                bestPoint = LL(a.lat + (b.lat - a.lat) * fraction, a.lon + (b.lon - a.lon) * fraction)
            }
        }
        return bestPoint ?: point
    }

    /** Splice lane-shift points into a route and preserve the original route-point index for traffic colouring. */
    fun spliceShift(points: List<LL>, shift: List<LL>): Pair<List<LL>, IntArray?> {
        if (shift.size < 3 || points.size < 2) return points to null
        var k = 0
        val p0 = points[0]
        val p1 = points[1]
        val longitudeScale = cos(Math.toRadians(p0.lat)) * 111320.0
        val latitudeScale = 110574.0
        while (k < shift.size - 2) {
            val q = shift[k]
            val dot = (q.lon - p0.lon) * longitudeScale * (p1.lon - p0.lon) * longitudeScale +
                (q.lat - p0.lat) * latitudeScale * (p1.lat - p0.lat) * latitudeScale
            if (dot >= 0.0) break
            // (behind the line's start only if the start is also the nearest part of the line. The line begins up to 900 m behind you: where
            // the road went another way there, every lane point looked "behind", and the route line stayed out of the lane)
            val on = projectOn(points, q)
            if (on != null && (on.first > 0 || on.second != p0)) break
            k++
        }
        val part = shift.subList(k, shift.size)
        val a = projectOn(points, part.first()) ?: return points to null
        val b = projectOn(points, part.last()) ?: return points to null
        if (b.first < a.first) return points to null
        val out = ArrayList<LL>(points.size + part.size)
        val originalIndices = ArrayList<Int>(points.size + part.size)
        for (i in 0..a.first) { out += points[i]; originalIndices += i }
        for (q in part) { out += q; originalIndices += a.first }
        for (i in b.first + 1 until points.size) { out += points[i]; originalIndices += i }
        return out to originalIndices.toIntArray()
    }

    /**
     * [points], a line moved sideways into a lane, tidied where it goes round a turn: on the inside of the corner the moved line steps past
     * it and back again, which showed as a stub sticking out. Those points go, and what's left of the corner is rounded.
     */
    fun tidyTurn(points: List<LL>): List<LL> {
        if (points.size < 4) return points
        val kx = cos(Math.toRadians(points[0].lat)) * 111320.0; val ky = 110574.0
        fun turn(a: LL, b: LL, c: LL): Double {
            val ux = (b.lon - a.lon) * kx; val uy = (b.lat - a.lat) * ky; val vx = (c.lon - b.lon) * kx; val vy = (c.lat - b.lat) * ky
            return Math.toDegrees(Math.abs(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)))
        }
        val p = ArrayList(points)
        var i = 1
        while (i < p.size - 1) if (turn(p[i - 1], p[i], p[i + 1]) > 110.0) { p.removeAt(i); if (i > 1) i-- } else i++
        var out: List<LL> = p
        repeat(3) {
            val r = ArrayList<LL>(out.size + 4); r += out[0]
            for (k in 1 until out.size - 1) {
                val a = out[k - 1]; val b = out[k]; val c = out[k + 1]
                if (turn(a, b, c) < 15.0) r += b
                else { r += LL(b.lat + (a.lat - b.lat) * 0.3, b.lon + (a.lon - b.lon) * 0.3); r += LL(b.lat + (c.lat - b.lat) * 0.3, b.lon + (c.lon - b.lon) * 0.3) }
            }
            r += out.last(); out = r
        }
        return out
    }

    /** Longest line [roundCorners] works on: a whole long trip on the overview is seen from too far out for its corners to show. */
    private const val ROUND_MAX = 8000

    /**
     * [points] with its corners rounded: each bend between two straight pieces becomes a short curve, at most 12 m back from the corner and
     * never past the middle of a piece, so one bend's curve runs into the next one's (a roundabout comes out round). [idx]: the route point each
     * one came from; kept in step, for the traffic colours. The same list comes back when there's nothing to round.
     */
    fun roundCorners(points: List<LL>, idx: IntArray? = null): Pair<List<LL>, IntArray?> {
        if (points.size !in 3..ROUND_MAX) return points to idx
        val kx = cos(Math.toRadians(points[0].lat)) * 111320.0
        val ky = 110574.0
        val out = ArrayList<LL>(points.size * 2)
        val from = ArrayList<Int>(points.size * 2)
        fun org(i: Int) = idx?.getOrNull(i) ?: i
        out += points[0]; from += org(0)
        var any = false
        for (i in 1 until points.size - 1) {
            val a = points[i - 1]; val b = points[i]; val c = points[i + 1]
            val ux = (b.lon - a.lon) * kx; val uy = (b.lat - a.lat) * ky; val vx = (c.lon - b.lon) * kx; val vy = (c.lat - b.lat) * ky
            val la = hypot(ux, uy); val lc = hypot(vx, vy)
            val turn = Math.toDegrees(Math.abs(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy)))
            // (nearly straight: nothing to round; doubling back: a turn round in the road, left as it is)
            if (la < 0.5 || lc < 0.5 || turn < 6.0 || turn > 150.0) { out += b; from += org(i); continue }
            any = true
            val cut = minOf(12.0, la * 0.5, lc * 0.5)
            val sx = b.lon - (b.lon - a.lon) * cut / la; val sy = b.lat - (b.lat - a.lat) * cut / la
            val ex = b.lon + (c.lon - b.lon) * cut / lc; val ey = b.lat + (c.lat - b.lat) * cut / lc
            val n = (turn / 12.0).toInt().coerceIn(2, 8)
            for (k in 0..n) {
                val t = k.toDouble() / n; val p = (1 - t) * (1 - t); val q = 2 * t * (1 - t); val r = t * t
                val at = LL(p * sy + q * b.lat + r * ey, p * sx + q * b.lon + r * ex)
                // (where one curve runs straight into the next they share a point: once is enough)
                if (k == 0 && Math.abs(at.lat - out.last().lat) + Math.abs(at.lon - out.last().lon) < 1e-7) continue
                out += at
                from += if (t < 0.5) org(i - 1) else org(i)
            }
        }
        if (!any) return points to idx
        out += points.last(); from += org(points.size - 1)
        return out to from.toIntArray()
    }

    /** The driven part of the route [done] (ending at the car) with the lane stretch [shift] in it, as far as the car. */
    fun doneOnShift(done: List<LL>, shift: List<LL>): List<LL> {
        if (shift.size < 3 || done.size < 2) return done
        val end = projectOn(shift, done.last()) ?: return done
        if (Geo.dist(end.second, done.last()) > 12.0) return done
        val part = shift.subList(0, end.first + 1) + end.second
        if (part.size < 3) return done
        val (out, idx) = spliceShift(done, part)
        // (the last point is the car's place on the road's own line: left out, or the line would end with a step sideways)
        return if (idx == null || out.size < 3) done else if (idx.last() == done.size - 1) out.subList(0, out.size - 1) else out
    }

    /** Nearest route segment and projected point, provided it is within the existing 40 m tolerance. */
    fun projectOn(points: List<LL>, query: LL): Pair<Int, LL>? {
        if (points.size < 2) return null
        val longitudeScale = cos(Math.toRadians(query.lat)) * 111320.0
        val latitudeScale = 110574.0
        var bestDistance = 40.0
        var bestIndex = -1
        var bestPoint: LL? = null
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val ax = (a.lon - query.lon) * longitudeScale
            val ay = (a.lat - query.lat) * latitudeScale
            val bx = (b.lon - query.lon) * longitudeScale
            val by = (b.lat - query.lat) * latitudeScale
            if ((ax > bestDistance && bx > bestDistance) || (ax < -bestDistance && bx < -bestDistance) ||
                (ay > bestDistance && by > bestDistance) || (ay < -bestDistance && by < -bestDistance)) continue
            val dx = bx - ax
            val dy = by - ay
            val lengthSquared = dx * dx + dy * dy
            val fraction = if (lengthSquared > 0.0) (-(ax * dx + ay * dy) / lengthSquared).coerceIn(0.0, 1.0) else 0.0
            val distance = hypot(ax + dx * fraction, ay + dy * fraction)
            if (distance < bestDistance) {
                bestDistance = distance
                bestIndex = i
                bestPoint = LL(a.lat + (b.lat - a.lat) * fraction, a.lon + (b.lon - a.lon) * fraction)
            }
        }
        return if (bestIndex >= 0 && bestPoint != null) bestIndex to bestPoint else null
    }

    /**
     * Where each line in [lines] (lane middles from the map) crosses the road at [p], going the way [heading] points: metres sideways
     * from [p] (+ to the right), left to right, one per lane. Lines must run in the travel direction (within 25 degrees)
     * and be no more than 25 m off to the side; the same lane cut into two map tiles counts once.
     */
    fun laneOffsets(lines: List<List<LL>>, p: LL, heading: Double): List<Double> {
        val kx = cos(Math.toRadians(p.lat)) * 111320.0
        val ky = 110574.0
        val h = Math.toRadians(heading)
        val fx = Math.sin(h); val fy = Math.cos(h)        // along the road
        val rx = Math.cos(h); val ry = -Math.sin(h)       // to the right
        val found = ArrayList<Double>()
        for (line in lines) {
            for (i in 0 until line.size - 1) {
                val ax = (line[i].lon - p.lon) * kx; val ay = (line[i].lat - p.lat) * ky
                val bx = (line[i + 1].lon - p.lon) * kx; val by = (line[i + 1].lat - p.lat) * ky
                val dx = bx - ax; val dy = by - ay
                val len = Math.hypot(dx, dy)
                if (len < 0.5) continue
                if ((dx * fx + dy * fy) / len < 0.906) continue   // opposite-direction or misaligned line
                val sa = ax * fx + ay * fy; val sb = bx * fx + by * fy
                if ((sa > 0 && sb > 0) || (sa < 0 && sb < 0)) continue     // doesn't reach across the line through p
                val t = if (sa == sb) 0.0 else sa / (sa - sb)
                val cx = ax + dx * t; val cy = ay + dy * t
                val side = cx * rx + cy * ry
                if (Math.abs(side) <= 25.0) { found += side; break }
            }
        }
        found.sort()
        val out = ArrayList<Double>()
        for (v in found) if (out.isEmpty() || v - out.last() > 1.0) out += v
        return out
    }
}
