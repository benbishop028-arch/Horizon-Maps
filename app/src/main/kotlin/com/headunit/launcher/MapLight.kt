package com.headunit.launcher

/**
 * The MapLibre test map's light: day, dawn, dusk or night (moonlight), chosen on the test screen or worked out from the real sun.
 * Each look is a short list of numbers the map's own 3D drawing (buildings, landmarks, trees, sky and haze) reads; see [LandmarkLayer].
 */
object MapLight {
    const val AUTO = "auto"; const val DAY = "day"; const val DAWN = "dawn"; const val DUSK = "dusk"; const val NIGHT = "night"
    val choices = listOf(AUTO, DAY, DAWN, DUSK, NIGHT)

    /** Places in a look: how far towards night (0 to 1), the light's colour on lit sides and on sides turned away (red, green, blue
     * multipliers), its angle from straight up and its direction (degrees, the same numbers as the map's building light), the haze colour,
     * the colour at the top of the sky, how many stars show (0 to 1), and a tint laid over the ground (red, green, blue, strength). */
    const val NIGHTNESS = 0; const val SUN = 1; const val SHADE = 4; const val POLAR = 7; const val AZIMUTH = 8
    const val HAZE = 9; const val SKY = 12; const val STARS = 15; const val TINT = 16; const val SIZE = 20

    private fun c(hex: Int) = floatArrayOf((hex shr 16 and 255) / 255f, (hex shr 8 and 255) / 255f, (hex and 255) / 255f)
    private fun look(night: Float, sun: FloatArray, shade: FloatArray, polar: Float, az: Float, haze: FloatArray, sky: FloatArray, stars: Float, tint: FloatArray, tintA: Float) =
        floatArrayOf(night) + sun + shade + floatArrayOf(polar, az) + haze + sky + floatArrayOf(stars) + tint + floatArrayOf(tintA)

    // (day: exactly the look the test map had before, so nothing changes by day)
    private val dayLook = look(0f, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 48f, 215f, floatArrayOf(0.85f, 0.87f, 0.90f), floatArrayOf(0.74f, 0.77f, 0.83f), 0f, c(0x000000), 0f)
    // dawn (Mapbox has none to copy): the day map with a low golden light on the sunny sides and a soft cool blue in the shade, a clear
    // blue sky turning gold at the horizon, and only a faint warm wash over the ground (more made it all look washed out)
    private val dawnLook = look(0f, floatArrayOf(1.06f, 0.94f, 0.84f), floatArrayOf(0.86f, 0.88f, 0.97f), 66f, 200f, c(0xE6D3C8), c(0x7E95C9), 0f, c(0xF6CBAA), 0.08f)
    // dusk, as Mapbox's: the night map under a dark starry sky with a soft warm glow at the horizon, buildings a light mauve-grey (only a
    // little warmer on the lit side: more red made them brown), landmarks a warm tan with their floodlights coming on, and a very faint
    // mauve wash over the ground
    private val duskLook = look(0.8f, floatArrayOf(1.36f, 1.22f, 1.24f), floatArrayOf(1.16f, 1.10f, 1.20f), 75f, 215f, c(0x5E5664), c(0x121833), 0.8f, c(0x5E5470), 0.06f)
    // night, as Mapbox's: a near-black blue sky with bright stars over a warm grey-brown glow at the horizon (the city's lights), with a
    // pale blue moonlight on the lit sides when Moonlight at night is on
    private val nightLook = look(1f, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 60f, 200f, c(0x4A4549), c(0x0C1122), 1f, c(0x000000), 0f)
    private val moonSun = floatArrayOf(0.94f, 0.98f, 1.08f)

    /** The look for [mode] (one of DAY, DAWN, DUSK, NIGHT); [moon]: Moonlight at night is on. A new list each time. */
    fun look(mode: String, moon: Boolean): FloatArray = when (mode) {
        DAWN -> dawnLook.copyOf()
        DUSK -> duskLook.copyOf()
        NIGHT -> nightLook.copyOf().also { if (moon) System.arraycopy(moonSun, 0, it, SUN, 3) }
        else -> dayLook.copyOf()
    }

    /**
     * Which light to show: [choice] itself, or for Automatic the app's own night (so "Always night" and the night times are kept), and by
     * day dawn or dusk while the real sun is less than 10 degrees up (dawn before midday, dusk after), else day.
     */
    fun resolve(choice: String, appDark: Boolean, lat: Double, lon: Double, nowMs: Long): String {
        if (choice != AUTO) return choice
        if (appDark) return NIGHT
        val (az, elev) = try { Sun.position(lat, lon, nowMs) } catch (e: Throwable) { return DAY }
        return if (elev < 10.0) (if (az < 180.0) DAWN else DUSK) else DAY
    }

    /** Whether the map itself uses its night colours for [mode]: at night and at dusk (as Mapbox's dusk is), not by day or at dawn. */
    fun darkMap(mode: String) = mode == NIGHT || mode == DUSK
}
