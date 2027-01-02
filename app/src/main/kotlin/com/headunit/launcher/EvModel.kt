package com.headunit.launcher

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * How much battery an electric car uses, in the same terms TomTom's routing uses (use at 50, 90 and 130 km/h, heating power,
 * hills), so one set of numbers drives our own battery estimate and the eco route TomTom plans.
 * The numbers start from Settings > Fuel's efficiency and are refined from your own drives, read from the car's battery level.
 */
object EvModel {
    /** Hills: a typical electric car's weight, and the share of the climb's energy used / of the descent's energy got back. */
    const val MASS_KG = 2000.0
    const val UP_EFF = 0.85
    const val DOWN_EFF = 0.6
    private const val AUX_BASE_KW = 0.3
    private const val COLD_FROM_C = 18.0
    /** The route is cut in this many stretches (1000 height points: 100 m apart on a 100 km route). */
    const val STEPS = 999
    private const val KEEP = 50
    /** The start figures count as this much driving (km) / cold (°C·hours), so a speed or a cold never driven keeps its start figure. */
    private const val PRIOR_KM = 30.0
    private const val PRIOR_COLD = 6.0

    /** kWh per km at 50, 90 and 130 km/h, and the extra kW of heating for each °C below 18. */
    class Params(val c50: Double, val c90: Double, val c130: Double, val coldKw: Double)

    /** The same ratios TomTom's eco route has always been given, from the one efficiency figure in Settings, less the base heating the plan adds per hour (the figure already has it in). */
    fun start(kwhPerKm: Double) = Params(
        max(0.02, 0.7 * kwhPerKm - AUX_BASE_KW / 50.0), max(0.02, kwhPerKm - AUX_BASE_KW / 90.0), max(0.02, 1.45 * kwhPerKm - AUX_BASE_KW / 130.0), 0.12)

    /** How much driving at [kmh] counts towards the 50, 90 and 130 figures (the two nearest share it). shortcut: below 50 and above 130 use the end figures, upgrade if cars that drive faster matter. */
    fun weights(kmh: Double, out: DoubleArray) {
        out[0] = 0.0; out[1] = 0.0; out[2] = 0.0
        when {
            kmh <= 50.0 -> out[0] = 1.0
            kmh < 90.0 -> { out[1] = (kmh - 50.0) / 40.0; out[0] = 1.0 - out[1] }
            kmh < 130.0 -> { out[2] = (kmh - 90.0) / 40.0; out[1] = 1.0 - out[2] }
            else -> out[2] = 1.0
        }
    }

    /** kWh to climb [climbM] metres less what coasting down [descentM] metres gives back. */
    fun hillKwh(climbM: Double, descentM: Double): Double = MASS_KG * 9.81 / 3.6e6 * (climbM / UP_EFF - descentM * DOWN_EFF)

    /** Degrees below 18 (0 when warmer or the temperature isn't known). shortcut: no air con for hot days, upgrade when someone asks. */
    fun coldDeg(tempC: Double?): Double = max(0.0, COLD_FROM_C - (tempC ?: COLD_FROM_C))

    /** Heating and air con power in kW at [tempC]. */
    fun heatKw(tempC: Double?, p: Params): Double = AUX_BASE_KW + p.coldKw * coldDeg(tempC)

    /**
     * The battery use of a route: cumulative kWh at [STEPS] + 1 evenly spaced points along it. [cum] and [segSecs] are the route's
     * distances and per-segment times (an empty [segSecs] spreads [secs] evenly); [heights] are metres at those points, or null for flat.
     * shortcut: the climb is only the net rise between points len/[STEPS] apart (300 m on a 300 km route), so hills smaller than that are missed.
     */
    fun plan(cum: DoubleArray, segSecs: DoubleArray, len: Double, secs: Double, heights: DoubleArray?, tempC: Double?, p: Params): DoubleArray {
        val n = STEPS
        val e = DoubleArray(n + 1)
        if (len <= 0.0 || cum.size < 2) return e
        val step = len / n
        val d = Array(3) { DoubleArray(n) }
        val hrs = DoubleArray(n)
        val w = DoubleArray(3)
        val timed = segSecs.size >= cum.size - 1
        for (i in 0 until cum.size - 1) {
            val dm = cum[i + 1] - cum[i]
            if (dm <= 0.0) continue
            val s = (if (timed) segSecs[i] else 0.0).takeIf { it > 0.0 } ?: (dm / len * secs)
            weights(if (s > 0.0) dm / s * 3.6 else 50.0, w)
            // a long segment (few route points) is shared out over every stretch it crosses, by how much of it lies in each
            val from = cum[i]; val to = cum[i + 1]
            val b0 = (from / step).toInt().coerceIn(0, n - 1); val b1 = (to / step).toInt().coerceIn(0, n - 1)
            for (b in b0..b1) {
                val part = (min(to, (b + 1) * step) - max(from, b * step)).coerceAtLeast(0.0)
                val share = if (b0 == b1) 1.0 else part / (to - from)
                for (k in 0..2) d[k][b] += dm / 1000.0 * w[k] * share
                hrs[b] += s / 3600.0 * share
            }
        }
        val cold = coldDeg(tempC)
        for (b in 0 until n) {
            var hill = 0.0
            if (heights != null && heights.size > b + 1) {
                val dh = heights[b + 1] - heights[b]
                hill = if (dh > 0.0) hillKwh(dh, 0.0) else hillKwh(0.0, -dh)
            }
            val k = d[0][b] * p.c50 + d[1][b] * p.c90 + d[2][b] * p.c130 + hrs[b] * (AUX_BASE_KW + p.coldKw * cold) + hill
            // (a long descent can't take more than it gives: the stretch is never below nothing)
            e[b + 1] = e[b] + max(0.0, k)
        }
        return e
    }

    /** kWh used up to [m] metres along a route of [len] metres, from a [plan]. */
    fun at(e: DoubleArray, len: Double, m: Double): Double {
        if (len <= 0.0 || e.size < 2) return 0.0
        val x = (m / len).coerceIn(0.0, 1.0) * (e.size - 1)
        val i = min(x.toInt(), e.size - 2)
        return e[i] + (e[i + 1] - e[i]) * (x - i)
    }

    /** kWh from [from] to [to] metres along the route. */
    fun between(e: DoubleArray, len: Double, from: Double, to: Double): Double = at(e, len, to) - at(e, len, from)

    /** How far along the route (metres) you are when [kwh] has been used since [from]; the route's length when it never gets there. */
    fun reach(e: DoubleArray, len: Double, from: Double, kwh: Double): Double {
        val target = at(e, len, from) + kwh
        if (e.size < 2 || e.last() <= target) return len
        // (start at [from], and run on over stretches that use nothing, such as a long descent, so the answer is never behind [from])
        var i = min((from / len).coerceIn(0.0, 1.0) * (e.size - 1), e.size - 2.0).toInt()
        while (i < e.size - 2 && e[i + 1] <= target) i++
        val span = e[i + 1] - e[i]
        return max(from, (i + (if (span > 0.0) ((target - e[i]) / span).coerceIn(0.0, 1.0) else 0.0)) / (e.size - 1) * len)
    }

    /** [STEPS] + 1 points evenly spaced along the route (for the height lookup). */
    fun samplePoints(pts: List<LL>, cum: DoubleArray, len: Double): List<LL> {
        if (pts.size < 2 || cum.size < pts.size) return pts.take(1)
        val out = ArrayList<LL>(STEPS + 1)
        var j = 0
        for (i in 0..STEPS) {
            val m = len * i / STEPS
            while (j < pts.size - 2 && cum[j + 1] < m) j++
            val sp = cum[j + 1] - cum[j]
            val f = if (sp > 0.0) ((m - cum[j]) / sp).coerceIn(0.0, 1.0) else 0.0
            out += LL(pts[j].lat + (pts[j + 1].lat - pts[j].lat) * f, pts[j].lon + (pts[j + 1].lon - pts[j].lon) * f)
        }
        return out
    }

    /** Heights in metres at [pts] (from [samplePoints]) along a route, or null when they can't be had. [fetch] false: only what is already kept on the device. */
    fun heights(pts: List<LL>, fetch: Boolean): DoubleArray? = Elevation.heights(pts, fetch)?.let { settle(it) }

    /**
     * Heights without the small ups and downs of the elevation data (a bridge, a tree, a rounding step): a height only changes once it has
     * moved [minM] metres from the last one counted, the way [EvLearner] counts the car's own climbs. Real climbs and descents stay whole.
     */
    fun settle(h: DoubleArray, minM: Double = 3.0): DoubleArray {
        val out = DoubleArray(h.size)
        var last = 0.0
        for (i in h.indices) { if (i == 0 || kotlin.math.abs(h[i] - last) >= minM) last = h[i]; out[i] = last }
        return out
    }

    // ---- learning from your own drives ----

    /** One stretch of driving in which the battery level fell: kilometres in each speed band, hours, degree-hours of cold, the hills' kWh, and the share of the battery used (so a later change of battery size in Settings still fits). */
    class Piece(val d50: Double, val d90: Double, val d130: Double, val hours: Double, val coldH: Double, val hill: Double, val frac: Double) {
        fun line(): String = String.format(Locale.US, "%.3f,%.3f,%.3f,%.4f,%.4f,%.3f,%.4f", d50, d90, d130, hours, coldH, hill, frac)
    }

    private fun piece(s: String): Piece? {
        val v = s.split(',').map { it.toDoubleOrNull() ?: return null }
        return if (v.size == 7 && v.all { it.isFinite() }) Piece(v[0], v[1], v[2], v[3], v[4], v[5], v[6]) else null
    }

    fun parse(text: String): List<Piece> = text.split(';').mapNotNull { piece(it) }

    /** How much the saved pieces cover: how many, and the kilometres driven at about 50, 90 and 130 km/h. */
    class Learned(val pieces: Int, val km50: Double, val km90: Double, val km130: Double) { val km get() = km50 + km90 + km130 }

    /** What has been learned so far, or null when nothing has. */
    fun learned(text: String): Learned? {
        val l = parse(text).takeIf { it.isNotEmpty() } ?: return null
        return Learned(l.size, l.sumOf { it.d50 }, l.sumOf { it.d90 }, l.sumOf { it.d130 })
    }

    /** [text] (the saved pieces) with [p] added, keeping the last [KEEP]. */
    fun add(text: String, p: Piece): String = (parse(text) + p).takeLast(KEEP).joinToString(";") { it.line() }

    /** The car's figures: the start ones, pulled towards what the saved pieces show. */
    fun params(text: String, kwhPerKm: Double, battKwh: Double): Params = fit(parse(text), start(kwhPerKm), battKwh)

    /**
     * Least squares over the pieces for the four numbers, with the start figures as a little made-up driving so anything
     * the pieces say nothing about (a speed never driven, no cold yet) stays as it was.
     */
    fun fit(pieces: List<Piece>, s: Params, battKwh: Double): Params {
        if (pieces.isEmpty()) return s
        val a = Array(4) { DoubleArray(5) }
        fun row(x: DoubleArray, y: Double) {
            for (i in 0..3) { for (j in 0..3) a[i][j] += x[i] * x[j]; a[i][4] += x[i] * y }
        }
        for (q in pieces) row(doubleArrayOf(q.d50, q.d90, q.d130, q.coldH), q.frac * battKwh - q.hill - AUX_BASE_KW * q.hours)
        row(doubleArrayOf(PRIOR_KM, 0.0, 0.0, 0.0), PRIOR_KM * s.c50)
        row(doubleArrayOf(0.0, PRIOR_KM, 0.0, 0.0), PRIOR_KM * s.c90)
        row(doubleArrayOf(0.0, 0.0, PRIOR_KM, 0.0), PRIOR_KM * s.c130)
        row(doubleArrayOf(0.0, 0.0, 0.0, PRIOR_COLD), PRIOR_COLD * s.coldKw)
        val x = solve(a) ?: return s
        return Params(x[0].coerceIn(s.c50 * 0.5, s.c50 * 2.0), x[1].coerceIn(s.c90 * 0.5, s.c90 * 2.0), x[2].coerceIn(s.c130 * 0.5, s.c130 * 2.0), x[3].coerceIn(0.0, 0.4))
    }

    /** Gaussian elimination on a 4×5 augmented matrix; null if it can't be solved. */
    private fun solve(a: Array<DoubleArray>): DoubleArray? {
        val n = a.size
        for (c in 0 until n) {
            var p = c
            for (r in c + 1 until n) if (Math.abs(a[r][c]) > Math.abs(a[p][c])) p = r
            if (Math.abs(a[p][c]) < 1e-9) return null
            val t = a[c]; a[c] = a[p]; a[p] = t
            for (r in c + 1 until n) {
                val f = a[r][c] / a[c][c]
                for (k in c..n) a[r][k] -= f * a[c][k]
            }
        }
        val x = DoubleArray(n)
        for (r in n - 1 downTo 0) {
            var sum = a[r][n]
            for (k in r + 1 until n) sum -= a[r][k] * x[k]
            x[r] = sum / a[r][r]
        }
        return if (x.all { it.isFinite() }) x else null
    }

    /** What TomTom's eco route for an electric car is told (the same figures as our own estimate uses; it refuses less at 130 km/h than at 90). */
    fun tomTom(p: Params, tempC: Double?, nowKwh: Double, battKwh: Double): String = String.format(Locale.US,
        "&vehicleEngineType=electric&constantSpeedConsumptionInkWhPerHundredkm=50,%.1f:90,%.1f:130,%.1f&auxiliaryPowerInkW=%.2f" +
            "&vehicleWeight=%d&uphillEfficiency=%.2f&downhillEfficiency=%.2f" +
            "&currentChargeInkWh=%.1f&maxChargeInkWh=%.1f",
        p.c50 * 100.0, p.c90 * 100.0, maxOf(p.c130, p.c90) * 100.0, heatKw(tempC, p), MASS_KG.toInt(), UP_EFF, DOWN_EFF, nowKwh, battKwh)
}
