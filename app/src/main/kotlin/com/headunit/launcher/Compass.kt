package com.headunit.launcher

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager

/**
 * The phone's compass, for a walk or a ride: below walking pace the GPS can't tell which way you face, so the arrow and the map
 * turned the wrong way while you stood at a junction. On only while a walk or ride is on with the app in sight (it costs a little
 * battery). Each reading is turned into a direction as it comes (a few times a second, into arrays made once), so the arrow can
 * follow it every frame; it was read only with each GPS position, about once a second, and lagged well behind as you turned.
 */
internal class Compass(private val ctx: Context) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val vec = FloatArray(4)
    private val r = FloatArray(9)
    @Volatile private var at = 0L
    @Volatile private var mag = 0.0
    @Volatile private var dec = 0.0
    private var decAt: LL? = null
    private var rot = Surface.ROTATION_0
    private var rotAt = 0L
    @Volatile private var on = false

    fun start() {
        if (on) return
        val s = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return
        rotAt = 0L
        on = try { sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI) } catch (e: Throwable) { false }
    }

    fun stop() {
        if (!on) return
        on = false; at = 0L
        try { sm?.unregisterListener(this) } catch (e: Throwable) { }
    }

    override fun onSensorChanged(e: SensorEvent) {
        // (x, y, z and, where the phone gives it, w; without w it is worked out from the other three)
        val n = minOf(e.values.size, 4)
        for (i in 0 until n) vec[i] = e.values[i]
        if (n < 4) vec[3] = Math.sqrt(maxOf(0.0, 1.0 - (vec[0] * vec[0] + vec[1] * vec[1] + vec[2] * vec[2]).toDouble())).toFloat()
        try { SensorManager.getRotationMatrixFromVector(r, vec) } catch (ex: Throwable) { return }
        // which way the screen is turned, looked at again every 2 seconds (not on every reading)
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - rotAt > 2_000L) {
            rotAt = now
            rot = try { @Suppress("DEPRECATION") (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation } catch (ex: Throwable) { Surface.ROTATION_0 }
        }
        // the screen's "up" in the phone's own axes (x right, y top), turned with the screen
        val ux = when (rot) { Surface.ROTATION_90 -> 1f; Surface.ROTATION_270 -> -1f; else -> 0f }
        val uy = when (rot) { Surface.ROTATION_0 -> 1f; Surface.ROTATION_180 -> -1f; else -> 0f }
        // up on the screen minus the screen's face (z), in the world's east / north: flat it's the top, upright it's the back
        // (where you're looking), and in between a mix of the two
        val east = r[0] * ux + r[1] * uy - r[2]
        val north = r[3] * ux + r[4] * uy - r[5]
        if (east * east + north * north < 1e-4f) return
        mag = Math.toDegrees(kotlin.math.atan2(east.toDouble(), north.toDouble()))
        at = now
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    /** Where you are, for magnetic north to true north (worked out again only after 20 km: it changes very slowly). */
    fun place(p: LL, alt: Double) {
        val dp = decAt
        if (dp != null && Geo.dist(dp, p) < 20_000.0) return
        dec = try { GeomagneticField(p.lat.toFloat(), p.lon.toFloat(), alt.toFloat(), System.currentTimeMillis()).declination.toDouble() } catch (ex: Throwable) { 0.0 }
        decAt = p
    }

    /** Which way you face (degrees from true north), or null with no recent reading. */
    fun facing(): Double? {
        if (!on || android.os.SystemClock.elapsedRealtime() - at > 3_000L) return null
        return ((mag + dec) % 360.0 + 360.0) % 360.0
    }
}
