package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** One raw position sample from either receiver (phone GPS or the Android Auto host's GPS). */
data class GpsSample(
    val lat: Double,
    val lon: Double,
    /** Monotonic time of the fix itself (elapsedRealtime ms). Use [arrivalMs] when not available. */
    val fixMs: Long,
    /** Monotonic time the sample reached the app (elapsedRealtime ms). */
    val arrivalMs: Long,
    val accuracyM: Double = Double.NaN,
    val speedMps: Double = Double.NaN,
    val speedAccuracyMps: Double = Double.NaN,
    val bearingDeg: Double = Double.NaN,
    val bearingAccuracyDeg: Double = Double.NaN,
)

/** One fused position/velocity result for the navigation engine. */
data class FusedFix(
    val lat: Double,
    val lon: Double,
    val speedMps: Double,
    val bearingDeg: Double,
    val accuracyM: Double,
    val stopped: Boolean,
    val source: String,
    val atMs: Long,
)

/**
 * Fuses the phone's GPS and the car's GPS (Android Auto vehicle GPS) instead of switching between them.
 *
 * Each receiver is tracked on its own first: stale/out-of-order samples are dropped, position and velocity are predicted
 * to the current time using the fix's own timestamp, and missing speed/bearing are worked out from movement. The two
 * tracks are then combined by inverse uncertainty (reported accuracy, learned residual and age), with outlier gating and
 * a motion state machine that reacts quickly to the car speed sensor and to agreement between both GPS feeds.
 */
internal class GpsFusion {
    private inner class Track(val name: String) {
        var has = false
        var lat = 0.0
        var lon = 0.0
        /** Velocity in metres/second: east, north. */
        var vx = 0.0
        var vy = 0.0
        var lastFixMs = 0L
        var lastArrivalMs = 0L
        var lastRawLat = Double.NaN
        var lastRawLon = Double.NaN
        var lastRawFixMs = 0L
        var sigma = 12.0
        var residual = 0.0
        var lastSpeed = 0.0
        var lastBearing = Double.NaN
        var bad = 0
        var fixes = 0
        /** The velocity came from a real direction (reported bearing or movement), not just assumed. */
        var velKnown = false
        /** The first of two big jumps, kept to check a second one lands in the same place before the track moves there. */
        var pendLat = Double.NaN
        var pendLon = Double.NaN
        var pendFixMs = 0L
        /** Smallest gap seen between a fix's own time and its arrival (ms): a large one means the feed's clock is off, not late. */
        var minLag = Long.MAX_VALUE

        /**
         * The fix's time on the phone's clock. A feed whose fix times are consistently far behind (a car on its own clock) would
         * otherwise read as seconds late, and every position was pushed seconds ahead along the road to make up for it.
         */
        fun fixTimeOf(s: GpsSample): Long {
            val f = s.fixMs
            if (f <= 0L || f > s.arrivalMs + 2_000L) return s.arrivalMs
            val lag = s.arrivalMs - f
            // (creeps back up slowly, so a feed whose clock is corrected is believed again)
            minLag = if (minLag == Long.MAX_VALUE) lag else min(lag, minLag + 20L)
            val eff = if (minLag > CLOCK_OFF_MS) f + (minLag - ASSUMED_LAG_MS) else f
            return if (s.arrivalMs - eff > 30_000L) s.arrivalMs else eff
        }

        fun predictTo(nowMs: Long): DoubleArray {
            val dt = ((nowMs - lastFixMs).coerceIn(0L, 4000L)) / 1000.0
            val lat = this.lat + vy * dt / 110574.0
            val lon = this.lon + vx * dt / (111320.0 * cos(Math.toRadians(this.lat)).coerceAtLeast(0.2))
            return doubleArrayOf(lat, lon)
        }

        /** Adds [s], returning false when it is stale, out of order or a single jump. */
        fun add(s: GpsSample, fixMs: Long, nowMs: Long): Boolean {
            if (fixMs <= 0L) return false
            // out of order by more than half a second: ignore, unless the fix is far newer and we had gone quiet
            if (has && fixMs < lastFixMs - 500L) return false

            val kLat = 110574.0
            val kLon = 111320.0 * cos(Math.toRadians(s.lat)).coerceAtLeast(0.2)
            val dtRaw = if (lastRawLat.isFinite()) (fixMs - lastRawFixMs) / 1000.0 else Double.NaN
            var dispVx = Double.NaN; var dispVy = Double.NaN; var dispSpeed = Double.NaN; var dispBearing = Double.NaN
            var dx = 0.0; var dy = 0.0
            if (lastRawLat.isFinite() && dtRaw in 0.2..6.0) {
                dx = (s.lon - lastRawLon) * kLon
                dy = (s.lat - lastRawLat) * kLat
                val dist = hypot(dx, dy)
                if (dist <= 90.0 * dtRaw + 35.0) {
                    dispVx = dx / dtRaw; dispVy = dy / dtRaw; dispSpeed = dist / dtRaw
                    if (dist >= 0.6) dispBearing = bearingOf(dx, dy)
                }
            }

            val acc = clampAccuracy(s.accuracyM)
            val dtPred = if (has) ((fixMs - lastFixMs).coerceIn(0L, 4000L)) / 1000.0 else 0.0
            val predLat = if (has) lat + vy * dtPred / kLat else s.lat
            val predLon = if (has) lon + vx * dtPred / kLon else s.lon
            val innovX = (s.lon - predLon) * kLon
            val innovY = (s.lat - predLat) * kLat
            val innov = hypot(innovX, innovY)

            // A single large jump is usually multipath or a feed glitch; only a second consistent one resets the track.
            if (has && innov > max(35.0, sigma * 3.2 + 18.0) && fixes >= 2) {
                // the second jump must land near the first one (two unrelated glitches in a row aren't a confirmed move)
                val agrees = pendLat.isFinite() && hypot((s.lon - pendLon) * kLon, (s.lat - pendLat) * kLat) <=
                    25.0 + 50.0 * ((fixMs - pendFixMs).coerceAtLeast(0L) / 1000.0)
                bad++
                if (bad < 2 || !agrees) { pendLat = s.lat; pendLon = s.lon; pendFixMs = fixMs; return false }
                // re-acquire cleanly on a confirmed jump (tunnel exit, another road, a corrected receiver)
                pendLat = Double.NaN
                velKnown = dispVx.isFinite()
                lat = s.lat; lon = s.lon
                vx = if (dispVx.isFinite()) dispVx else 0.0
                vy = if (dispVy.isFinite()) dispVy else 0.0
                lastFixMs = fixMs; lastArrivalMs = nowMs; lastRawLat = s.lat; lastRawLon = s.lon; lastRawFixMs = fixMs
                lastSpeed = if (dispSpeed.isFinite()) dispSpeed else 0.0
                lastBearing = if (dispBearing.isFinite()) dispBearing else lastBearing
                sigma = acc; residual = 0.0; bad = 0; fixes++
                return true
            }
            bad = 0; pendLat = Double.NaN

            val reportedSpeed = if (s.speedMps.isFinite() && s.speedMps >= 0.0) s.speedMps else Double.NaN
            val bearingValid = s.bearingDeg.isFinite() && (s.bearingAccuracyDeg.isNaN() || s.bearingAccuracyDeg <= 55.0)
            var speedMeas = when {
                reportedSpeed.isFinite() -> reportedSpeed
                dispSpeed.isFinite() -> dispSpeed
                else -> Double.NaN
            }
            // A stuck zero from a car GPS while positions clearly move is not a stop
            if (reportedSpeed.isFinite() && dispSpeed.isFinite() && reportedSpeed < 0.4 && dispSpeed > 1.5) speedMeas = dispSpeed

            var brg = lastBearing
            if (speedMeas.isFinite() && speedMeas > 1.0) {
                if (bearingValid && dispBearing.isFinite()) {
                    val diff = abs(angleDiff(s.bearingDeg, dispBearing))
                    brg = if (diff <= 80.0 || speedMeas < 4.0) s.bearingDeg else dispBearing
                } else if (bearingValid) brg = s.bearingDeg
                else if (dispBearing.isFinite()) brg = dispBearing
            } else if (!brg.isFinite()) {
                if (bearingValid) brg = s.bearingDeg
                else if (dispBearing.isFinite()) brg = dispBearing
            }

            var mvx = Double.NaN; var mvy = Double.NaN
            if (speedMeas.isFinite()) {
                if (speedMeas < 0.35) { mvx = 0.0; mvy = 0.0 }
                else if (brg.isFinite()) {
                    val r = Math.toRadians(brg)
                    mvx = speedMeas * kotlin.math.sin(r); mvy = speedMeas * kotlin.math.cos(r)
                }
            }
            if (!mvx.isFinite() && dispVx.isFinite()) { mvx = dispVx; mvy = dispVy }
            if (mvx.isFinite()) velKnown = true

            val kPos = (1.0 - exp(-max(0.05, dtPred.coerceAtLeast(0.05)) / 0.55)).coerceIn(0.25, 0.85)
            lat = predLat + (s.lat - predLat) * kPos
            lon = predLon + (s.lon - predLon) * kPos
            if (mvx.isFinite()) {
                val targetSpeed = hypot(mvx, mvy)
                val curSpeed = hypot(vx, vy)
                // react a little faster when slowing/stopping than on steady acceleration
                val tau = if (targetSpeed < curSpeed) 0.22 else 0.38
                val kv = (1.0 - exp(-max(0.05, dtRaw.takeIf { it.isFinite() } ?: 0.7) / tau)).coerceIn(0.2, 0.92)
                vx += (mvx - vx) * kv
                vy += (mvy - vy) * kv
            }
            residual = if (fixes == 0) innov else residual * 0.8 + innov * 0.2
            sigma = max(acc, min(120.0, residual * 1.25)).coerceIn(3.0, 150.0)
            lastSpeed = if (speedMeas.isFinite()) speedMeas else hypot(vx, vy)
            if (brg.isFinite()) lastBearing = brg
            lastFixMs = fixMs; lastArrivalMs = nowMs
            lastRawLat = s.lat; lastRawLon = s.lon; lastRawFixMs = fixMs
            has = true; fixes++
            return true
        }
    }

    private val car = Track("car")
    private val phone = Track("phone")

    private var carSensorSpeed = Double.NaN
    private var carSensorAtMs = 0L
    private var lastHeading = 0.0
    private var headingSet = false
    private var stopped = false
    private var motionInit = false
    private var stopSinceMs = 0L
    private var moveSinceMs = 0L
    private var stopAnchorLat = 0.0
    private var stopAnchorLon = 0.0
    private var stopAnchorSet = false
    /** Since when (ms) the car's speed sensor has read far below a clearly moving GPS; 0 while they agree. */
    private var sensorOffSinceMs = 0L
    /** The car's speed sensor is not used until then (ms): it read 0 or far too low while driving. */
    private var sensorDistrustUntilMs = 0L

    /**
     * On foot or on a bike (the walking screen): the stop detection is tuned for a car, where under about 4 km/h is standing still.
     * At a slow walk that held the arrow at the stop point while you walked away from it.
     */
    @Volatile var pedestrian = false

    /** Car speed sensor reading (Car App API 3, m/s). It is used for speed and stop/start timing, not position. */
    fun onCarSensorSpeed(mps: Double?, nowMs: Long) {
        if (mps == null || !mps.isFinite() || mps < 0.0 || mps > 90.0) {
            carSensorSpeed = Double.NaN; carSensorAtMs = nowMs
        } else {
            carSensorSpeed = mps; carSensorAtMs = nowMs
        }
    }

    fun onCar(s: GpsSample): FusedFix? = accept(car, s, s.arrivalMs)

    fun onPhone(s: GpsSample): FusedFix? = accept(phone, s, s.arrivalMs)

    private fun accept(track: Track, s: GpsSample, nowMs: Long): FusedFix? {
        val fixMs = track.fixTimeOf(s)
        if (!track.add(s, fixMs, nowMs)) return null
        return fuse(nowMs)
    }

    private fun fuse(nowMs: Long): FusedFix {
        val sources = ArrayList<Track>(2)
        val weights = ArrayList<Double>(2)
        val lats = ArrayList<Double>(2)
        val lons = ArrayList<Double>(2)
        val speeds = ArrayList<Double>(2)
        val vxs = ArrayList<Double>(2)
        val vys = ArrayList<Double>(2)
        val vWeights = ArrayList<Double>(2)

        fun consider(t: Track) {
            if (!t.has) return
            val wallAge = (nowMs - t.lastArrivalMs).coerceAtLeast(0L) / 1000.0
            val dataAge = (nowMs - t.lastFixMs).coerceAtLeast(0L) / 1000.0
            // (a fix is only carried forward 4 s, so an older one would hold the position back rather than help)
            if (wallAge > 6.0 || dataAge > 4.5) return
            val p = t.predictTo(nowMs)
            val spd = hypot(t.vx, t.vy)
            // carrying a fix forward goes wrong faster at speed (a bend, braking); with no known direction it can't be carried at all
            val ageSigma = when {
                !t.velKnown && t.lastSpeed > 1.0 -> dataAge * t.lastSpeed
                dataAge > 0.4 -> (dataAge - 0.4) * (1.5 + 0.25 * spd)
                else -> 0.0
            }
            val stallSigma = if (wallAge > 2.2) (wallAge - 2.2) * 9.0 else 0.0
            val eff = sqrt(t.sigma * t.sigma + ageSigma * ageSigma + stallSigma * stallSigma).coerceAtLeast(3.0)
            sources += t; lats += p[0]; lons += p[1]
            speeds += spd; vxs += t.vx; vys += t.vy
            weights += 1.0 / (eff * eff)
            // a feed without a known direction says nothing about the velocity
            vWeights += if (t.velKnown) 1.0 / (eff * eff) else 0.0
        }
        consider(car); consider(phone)

        // If both feeds disagree strongly, keep the more precise one dominant until the other agrees again
        if (sources.size == 2) {
            val kLat = 110574.0
            val kLon = 111320.0 * cos(Math.toRadians((lats[0] + lats[1]) / 2.0)).coerceAtLeast(0.2)
            val sep = hypot((lons[0] - lons[1]) * kLon, (lats[0] - lats[1]) * kLat)
            val s0 = 1.0 / sqrt(weights[0]); val s1 = 1.0 / sqrt(weights[1])
            if (sep > max(20.0, 2.2 * (s0 + s1))) {
                if (s0 < s1) weights[1] *= 0.12 else weights[0] *= 0.12
            }
        }

        var outLat: Double; var outLon: Double; var outVx = 0.0; var outVy = 0.0; var outSigma = 12.0
        var sourceNote = "none"
        if (sources.isEmpty()) {
            // Should not normally happen after accept(); keep the last track position rather than throwing away a fix
            outLat = car.lat.takeIf { car.has } ?: phone.lat
            outLon = car.lon.takeIf { car.has } ?: phone.lon
            if (car.has) { outVx = car.vx; outVy = car.vy; outSigma = car.sigma }
            else if (phone.has) { outVx = phone.vx; outVy = phone.vy; outSigma = phone.sigma }
        } else {
            var sw = 0.0; var slat = 0.0; var slon = 0.0; var svw = 0.0; var svx = 0.0; var svy = 0.0
            for (i in sources.indices) {
                val w = weights[i]
                sw += w; slat += lats[i] * w; slon += lons[i] * w
                val vw = vWeights[i]
                svw += vw; svx += vxs[i] * vw; svy += vys[i] * vw
            }
            outLat = slat / sw; outLon = slon / sw
            if (svw > 0.0) { outVx = svx / svw; outVy = svy / svw }
            outSigma = (1.0 / sqrt(sw)).coerceIn(3.0, 150.0)
            sourceNote = sources.joinToString("+") { it.name }
        }

        val gpsSpeed = hypot(outVx, outVy)
        var gpsBearing = if (gpsSpeed > 0.7) bearingOf(outVx, outVy) else lastHeading
        val sensorAge = (nowMs - carSensorAtMs).coerceAtLeast(0L) / 1000.0
        val sensorFresh = carSensorSpeed.isFinite() && sensorAge <= 3.0
        // The car's speed sensor is only believed while it roughly agrees with GPS. Some cars send a stuck 0, or an old figure, and
        // it stopped the arrow every few seconds while driving (#648). Far below a clearly moving GPS: ignored for that fix, and for
        // 20 s once that has lasted 2.5 s. (Higher than GPS is fine: GPS is the one that lags when you pull away.)
        val sensorLow = sensorFresh && gpsSpeed > 3.0 && carSensorSpeed < 0.5 * gpsSpeed
        if (sensorLow) {
            if (sensorOffSinceMs == 0L) sensorOffSinceMs = nowMs
            if (nowMs - sensorOffSinceMs >= 2_500L) sensorDistrustUntilMs = nowMs + 20_000L
        } else sensorOffSinceMs = 0L
        val sensorOk = sensorFresh && !sensorLow && nowMs >= sensorDistrustUntilMs
        val sensorW = if (sensorOk) (if (sensorAge <= 1.5) 1.0 else (3.0 - sensorAge) / 1.5) else 0.0

        // Car speed sensor (when fresh) is the best scalar speed: blend it in and use it for stop/start reaction.
        val fusedSpeed = if (sensorW > 0.0) {
            // mostly the sensor, with a little of the GPS speed so a stale sensor cannot dominate indefinitely
            gpsSpeed * (1.0 - 0.82 * sensorW) + carSensorSpeed * 0.82 * sensorW
        } else gpsSpeed

        // heading from movement; keep the last good one when nearly stopped
        if (gpsSpeed > 1.0 && outVx.isFinite() && outVy.isFinite()) {
            gpsBearing = bearingOf(outVx, outVy)
            lastHeading = gpsBearing; headingSet = true
        } else if (!headingSet) {
            val b = when {
                car.lastBearing.isFinite() -> car.lastBearing
                phone.lastBearing.isFinite() -> phone.lastBearing
                else -> 0.0
            }
            lastHeading = b; headingSet = true
        }

        // ---- stop / move state machine: quick to react, with hysteresis so it doesn't flicker ----
        val strongMoveSensor = sensorW > 0.5 && carSensorSpeed.isFinite() && carSensorSpeed > 0.9
        // (never the sensor alone against a GPS that says you're plainly moving)
        val strongStopSensor = sensorW > 0.5 && carSensorSpeed.isFinite() && carSensorSpeed < 0.25 && gpsSpeed < 4.0
        val gpsMove = gpsSpeed > (if (pedestrian) 0.45 else 1.2)
        val gpsStop = gpsSpeed < (if (pedestrian) 0.2 else 0.55)
        if (!motionInit) {
            motionInit = true
            stopped = if (strongStopSensor) true else if (strongMoveSensor) false else gpsSpeed < 0.6
            if (stopped) { stopAnchorLat = outLat; stopAnchorLon = outLon; stopAnchorSet = true }
        } else if (!stopped) {
            if (strongStopSensor || (gpsStop && !strongMoveSensor)) {
                if (stopSinceMs == 0L) stopSinceMs = nowMs
                val need = if (strongStopSensor) 250L else 900L
                if (nowMs - stopSinceMs >= need) {
                    stopped = true; stopAnchorLat = outLat; stopAnchorLon = outLon; stopAnchorSet = true
                    moveSinceMs = 0L; stopSinceMs = 0L
                }
            } else stopSinceMs = 0L
        } else {
            val gpsMoveStrong = gpsSpeed > (if (pedestrian) 1.0 else 2.5)
            // well away from where it stopped: moving, however slowly the speed says (creeping in a queue)
            val drifted = stopAnchorSet && hypot((outLon - stopAnchorLon) * 111320.0 * cos(Math.toRadians(outLat)).coerceAtLeast(0.2),
                (outLat - stopAnchorLat) * 110574.0) > max(8.0, 1.5 * outSigma)
            if (strongMoveSensor || gpsMoveStrong || gpsMove || drifted) {
                if (moveSinceMs == 0L) moveSinceMs = nowMs
                val need = if (strongMoveSensor || gpsMoveStrong || drifted) 0L else 300L
                if (nowMs - moveSinceMs >= need) {
                    stopped = false; moveSinceMs = 0L; stopSinceMs = 0L; stopAnchorSet = false
                }
            } else moveSinceMs = 0L
        }

        if (stopped) {
            if (!stopAnchorSet) { stopAnchorLat = outLat; stopAnchorLon = outLon; stopAnchorSet = true }
            // hold the stop anchor, averaging out drift very slowly
            stopAnchorLat += (outLat - stopAnchorLat) * 0.18
            stopAnchorLon += (outLon - stopAnchorLon) * 0.18
            outLat = stopAnchorLat; outLon = stopAnchorLon
        }

        val speedOut = if (stopped) 0.0 else max(0.0, fusedSpeed)
        return FusedFix(
            lat = outLat, lon = outLon,
            speedMps = speedOut,
            bearingDeg = ((lastHeading % 360.0) + 360.0) % 360.0,
            accuracyM = if (stopped) min(outSigma, 15.0) else min(outSigma, 60.0),
            stopped = stopped,
            source = if (sensorOk) "$sourceNote+sensor" else sourceNote,
            atMs = nowMs,
        )
    }

    private companion object {
        /** Fix times further behind than this, every time, mean the feed's clock is off (ms). */
        const val CLOCK_OFF_MS = 3_000L
        /** How old a fix from such a feed is taken to be when it arrives (ms). */
        const val ASSUMED_LAG_MS = 1_000L

        fun bearingOf(dxEast: Double, dyNorth: Double): Double =
            ((Math.toDegrees(atan2(dxEast, dyNorth)) % 360.0) + 360.0) % 360.0

        fun angleDiff(a: Double, b: Double): Double = ((a - b + 540.0) % 360.0 + 360.0) % 360.0 - 180.0

        fun clampAccuracy(a: Double): Double =
            if (a.isFinite() && a > 0.0) a.coerceIn(3.0, 150.0) else 12.0
    }
}
