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
 * turned the wrong way while you stood at a junction. On only while a walk or ride is on (it costs a little battery). The sensor
 * just keeps its latest reading; the direction is worked out when a position comes in (about once a second), not on every reading.
 */
internal class Compass(private val ctx: Context) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val vec = FloatArray(4)
    @Volatile private var at = 0L
    private var on = false
    private var dec = 0.0
    private var decAt: LL? = null

    fun start() {
        if (on) return
        val s = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return
        on = try { sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL) } catch (e: Throwable) { false }
    }

    fun stop() {
        if (!on) return
        on = false; at = 0L
        try { sm?.unregisterListener(this) } catch (e: Throwable) { }
    }

    override fun onSensorChanged(e: SensorEvent) {
        // (x, y, z and, where the phone gives it, w; without w it is worked out from the other three)
        val n = minOf(e.values.size, vec.size)
        synchronized(vec) { for (i in 0 until n) vec[i] = e.values[i]; if (n < 4) vec[3] = Math.sqrt(maxOf(0.0, 1.0 - vec[0] * vec[0] - vec[1] * vec[1] - vec[2] * vec[2].toDouble())).toFloat() }
        at = android.os.SystemClock.elapsedRealtime()
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    /**
     * Which way the screen's top faces (degrees from true north), or null with no recent reading. Held flat that's the top of the
     * phone; held upright it's the way the back of the phone faces (where you're looking), and in between a mix of the two.
     */
    fun heading(p: LL, alt: Double): Double? {
        if (!on || android.os.SystemClock.elapsedRealtime() - at > 3_000L) return null
        val r = FloatArray(9)
        try { synchronized(vec) { SensorManager.getRotationMatrixFromVector(r, vec.copyOf(4)) } } catch (e: Throwable) { return null }
        // the screen's "up" in the phone's own axes (x right, y top), turned with the screen
        val rot = try { @Suppress("DEPRECATION") (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation } catch (ex: Throwable) { Surface.ROTATION_0 }
        val (ux, uy) = when (rot) { Surface.ROTATION_90 -> 1f to 0f; Surface.ROTATION_180 -> 0f to -1f; Surface.ROTATION_270 -> -1f to 0f; else -> 0f to 1f }
        // up on the screen minus the screen's face (z), in the world's east / north: flat it's the top, upright it's the back
        val e = r[0] * ux + r[1] * uy - r[2]
        val n = r[3] * ux + r[4] * uy - r[5]
        if (e * e + n * n < 1e-4f) return null
        val mag = Math.toDegrees(kotlin.math.atan2(e.toDouble(), n.toDouble()))
        // magnetic north to true north where you are (worked out again only after 20 km: it changes very slowly)
        val dp = decAt
        if (dp == null || Geo.dist(dp, p) > 20_000.0) {
            dec = try { GeomagneticField(p.lat.toFloat(), p.lon.toFloat(), alt.toFloat(), System.currentTimeMillis()).declination.toDouble() } catch (ex: Throwable) { 0.0 }
            decAt = p
        }
        return ((mag + dec) % 360.0 + 360.0) % 360.0
    }
}
