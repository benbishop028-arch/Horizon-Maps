package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsFusionTest {
    private val mPerDegLat = 110574.0

    private fun sample(lat: Double, lon: Double, t: Long, acc: Double = 8.0, speed: Double = Double.NaN,
                       bearing: Double = Double.NaN, fixT: Long = t) =
        GpsSample(lat, lon, fixT, t, acc, speed, Double.NaN, bearing, Double.NaN)

    @Test fun moreAccurateSourceDominates() {
        val f = GpsFusion()
        val t = 1_000_000L
        val phoneLat = 51.0
        val carLat = 51.0 + 11.0 / mPerDegLat
        val a = f.onPhone(sample(phoneLat, -1.0, t, acc = 5.0))
        val b = f.onCar(sample(carLat, -1.0, t, acc = 20.0))
        assertNotNull(a); assertNotNull(b)
        // the fused result must stay near the 5 m phone fix, not swing to the 20 m car fix
        val offM = (b!!.lat - phoneLat) * mPerDegLat
        assertTrue("fused $offM m from phone", offM < 2.0)
    }

    @Test fun twoGoodSourcesAreAveraged() {
        val f = GpsFusion()
        val t = 1_000_000L
        val carLat = 51.0 + 6.0 / mPerDegLat
        val phoneLat = 51.0 - 6.0 / mPerDegLat
        f.onPhone(sample(phoneLat, -1.0, t, acc = 8.0, speed = 10.0, bearing = 0.0))
        val out = f.onCar(sample(carLat, -1.0, t, acc = 8.0, speed = 10.0, bearing = 0.0))!!
        val offM = (out.lat - 51.0) * mPerDegLat
        assertTrue("averaged within 1 m, got $offM", kotlin.math.abs(offM) < 1.0)
    }

    @Test fun singleLargeJumpIsRejected() {
        val f = GpsFusion()
        var t = 1_000_000L
        var lat = 51.0
        val first = f.onCar(sample(lat, -1.0, t, acc = 6.0, speed = 10.0, bearing = 0.0))
        assertNotNull(first)
        t += 1000; lat += 10.0 / mPerDegLat
        val second = f.onCar(sample(lat, -1.0, t, acc = 6.0, speed = 10.0, bearing = 0.0))
        assertNotNull(second)
        // one impossible multipath jump
        val jump = f.onCar(sample(lat + 0.01, -1.0, t + 1000, acc = 6.0, speed = 10.0, bearing = 0.0))
        assertNull(jump)
    }

    @Test fun slowCarFeedIsFilledByPhone() {
        val f = GpsFusion()
        var t = 1_000_000L
        var lat = 51.0
        f.onCar(sample(lat, -1.0, t, acc = 8.0))
        var last: FusedFix? = null
        for (i in 1..6) {
            t += 1000; lat += 10.0 / mPerDegLat
            last = f.onPhone(sample(lat, -1.0, t, acc = 7.0, speed = 10.0, bearing = 0.0))
        }
        // six seconds later the phone is 60 m ahead of the stale car fix: fusion should follow it
        assertNotNull(last)
        val offM = (last!!.lat - lat) * mPerDegLat
        assertTrue("follows phone within 8 m, got $offM", kotlin.math.abs(offM) < 8.0)
    }

    @Test fun carSensorSpeedMovesAndStopsPromptly() {
        val f = GpsFusion()
        var t = 1_000_000L
        val lat = 51.0
        f.onCarSensorSpeed(0.0, t)
        val a = f.onCar(sample(lat, -1.0, t, acc = 10.0, speed = 0.0))!!
        assertTrue(a.stopped)
        // sensor says moving: leave stopped immediately
        t += 1000
        f.onCarSensorSpeed(3.0, t)
        val b = f.onCar(sample(lat, -1.0, t, acc = 10.0, speed = 0.0))!!
        assertFalse(b.stopped)
        assertTrue(b.speedMps > 1.0)
        // sensor says stopped: stop after the short confirmation
        t += 1000
        f.onCarSensorSpeed(0.0, t)
        val c = f.onCar(sample(lat, -1.0, t, acc = 10.0, speed = 0.0))!!
        assertFalse(c.stopped)
        t += 300
        val d = f.onCar(sample(lat, -1.0, t, acc = 10.0, speed = 0.0))!!
        assertTrue(d.stopped)
        assertEquals(0.0, d.speedMps, 0.001)
    }

    @Test fun derivesHeadingFromMovementWhenBearingMissing() {
        val f = GpsFusion()
        var t = 1_000_000L
        var lat = 51.0
        f.onPhone(sample(lat, -1.0, t, acc = 8.0))
        t += 1000; lat += 14.0 / mPerDegLat
        val out = f.onPhone(sample(lat, -1.0, t, acc = 8.0))
        assertNotNull(out)
        assertTrue(out!!.speedMps > 8.0)
        assertEquals(0.0, out.bearingDeg, 25.0)
    }

    @Test fun staleSampleIsIgnored() {
        val f = GpsFusion()
        val t = 1_000_000L
        f.onCar(sample(51.0, -1.0, t, acc = 8.0))
        // a much older fix arriving late must not move the position backwards
        val old = f.onCar(sample(50.99, -1.0, t + 1000, acc = 8.0, fixT = t - 5000))
        assertNull(old)
    }
    @Test fun stuckZeroSpeedSensorDoesNotStopTheArrowWhileDriving() {
        val f = GpsFusion()
        var lat = 51.0
        for (i in 0 until 12) {
            val t = 1_000_000L + i * 1000L
            f.onCarSensorSpeed(0.0, t)
            val out = f.onPhone(sample(lat, -1.0, t, acc = 6.0, speed = 20.0, bearing = 0.0))!!
            assertFalse("stopped at fix $i", out.stopped)
            assertTrue("speed ${out.speedMps} at fix $i", out.speedMps > 15.0)
            lat += 20.0 / mPerDegLat
        }
    }

    @Test fun slowWalkIsNotHeldAtTheStopPoint() {
        val f = GpsFusion()
        f.pedestrian = true
        var lat = 51.0
        var out: FusedFix? = null
        for (i in 0 until 15) {
            val t = 1_000_000L + i * 1000L
            if (i >= 3) lat += 1.1 / mPerDegLat
            out = f.onPhone(sample(lat, -1.0, t, acc = 5.0, speed = if (i >= 3) 1.1 else 0.0, bearing = 0.0))
        }
        assertFalse(out!!.stopped)
        val behind = (lat - out.lat) * mPerDegLat
        assertTrue("$behind m behind", behind < 2.5)
    }

    @Test fun feedOnItsOwnClockIsNotPushedAhead() {
        val f = GpsFusion()
        var lat = 51.0
        var out: FusedFix? = null
        for (i in 0 until 6) {
            val t = 1_000_000L + i * 1000L
            // the car's fix times run 8 s behind the phone's clock
            out = f.onCar(sample(lat, -1.0, t, acc = 6.0, speed = 20.0, bearing = 0.0, fixT = t - 8000L))
            lat += 20.0 / mPerDegLat
        }
        val ahead = (out!!.lat - (lat - 20.0 / mPerDegLat)) * mPerDegLat
        assertTrue("$ahead m ahead of the last fix", ahead < 25.0)
    }

    @Test fun twoUnrelatedJumpsDoNotMoveTheTrack() {
        val f = GpsFusion()
        var t = 1_000_000L
        val lat = 51.0
        f.onCar(sample(lat, -1.0, t, acc = 6.0, speed = 0.0)); t += 1000
        f.onCar(sample(lat, -1.0, t, acc = 6.0, speed = 0.0)); t += 1000
        assertNull(f.onCar(sample(lat + 0.01, -1.0, t, acc = 6.0))); t += 1000
        // a second glitch somewhere else entirely is not a confirmation
        assertNull(f.onCar(sample(lat - 0.01, -1.0, t, acc = 6.0))); t += 1000
        // ...but a third one where the second was is
        assertNotNull(f.onCar(sample(lat - 0.01, -1.0, t, acc = 6.0)))
    }
}
