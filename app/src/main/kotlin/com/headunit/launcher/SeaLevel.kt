package com.headunit.launcher

import java.util.Locale

/** Your height above sea level for the pill by the speedometer (#867), from the GPS chip's own messages: Android's figure is above a smooth model of the Earth, up to 100 m from sea level. */
internal object SeaLevel {
    private const val FEET = 3.28084

    /** Metres above sea level in a GPS chip's position message ("$GPGGA,..."), or null for any other message, or one with no position yet. */
    fun ofNmea(line: String): Double? {
        if (line.length < 7 || line[0] != '$' || !line.startsWith("GGA", 3)) return null
        val f = line.split(',')
        if (f.size < 11 || (f[6].toIntOrNull() ?: 0) == 0) return null
        return f[9].toDoubleOrNull()?.takeIf { it in -500.0..9000.0 }
    }

    /** The figure to show: to the nearest 5 m or 10 ft, staying at [was] until the height is clearly past it, so it doesn't flicker between two. */
    fun shown(metres: Double, was: Int?, imperial: Boolean): Int {
        val v = if (imperial) metres * FEET else metres
        val step = if (imperial) 10 else 5
        if (was != null && was % step == 0 && Math.abs(v - was) < step * 0.8) return was
        return Math.round(v / step).toInt() * step
    }

    fun text(n: Int, imperial: Boolean, locale: Locale): String = String.format(locale, "%,d", n) + if (imperial) " ft" else " m"
}
