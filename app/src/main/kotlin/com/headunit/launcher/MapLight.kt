package com.headunit.launcher

/**
 * The MapLibre test map's light: day, dawn, dusk or night (moonlight), chosen on the test screen or worked out from the real sun.
 * Each look is a short list of numbers the map's own 3D drawing (buildings, landmarks, trees, sky and haze) reads; see [LandmarkLayer].
 */
object MapLight {
    const val AUTO = "auto"; const val DAY = "day"; const val DAWN = "dawn"; const val DUSK = "dusk"; const val NIGHT = "night"
    val choices = listOf(AUTO, DAY, DAWN, DUSK, NIGHT)

    /** Places in a look: how far towards night (0 to 1), the light's colour on lit sides and on sides turned away (red, green, blue
     * multipliers), its angle from straight up and the compass direction it comes from (degrees, 0 north, clockwise), the haze colour,
     * the colour at the top of the sky, how many stars show (0 to 1), a tint laid over the ground (red, green, blue, strength), how far the
     * landmarks take the warm stone and golden floodlights of dusk (0: the cool grey night look), how dark the shadows are (0: none), and a
     * thin band of colour along the horizon (red, green, blue, strength: the first light before sunrise). */
    const val NIGHTNESS = 0; const val SUN = 1; const val SHADE = 4; const val POLAR = 7; const val AZIMUTH = 8
    const val HAZE = 9; const val SKY = 12; const val STARS = 15; const val TINT = 16; const val WARM = 20; const val SHADOW = 21; const val LINE = 22
    /** The sky once the map is tilted far enough to see it ([withSky]): the haze at the horizon then, the clouds' light and shaded colours, how much of the sky they cover and how solid they are. */
    const val LOW = 26; const val CLOUD = 29; const val CLOUD_SHADE = 32; const val COVER = 35; const val CLOUD_A = 36; const val SIZE = 37

    private fun c(hex: Int) = floatArrayOf((hex shr 16 and 255) / 255f, (hex shr 8 and 255) / 255f, (hex and 255) / 255f)
    private fun look(night: Float, sun: FloatArray, shade: FloatArray, polar: Float, az: Float, haze: FloatArray, sky: FloatArray, stars: Float, tint: FloatArray, tintA: Float, warm: Float, shadow: Float, line: FloatArray = floatArrayOf(0f, 0f, 0f, 0f)) =
        floatArrayOf(night) + sun + shade + floatArrayOf(polar, az) + haze + sky + floatArrayOf(stars) + tint + floatArrayOf(tintA, warm, shadow) + line + haze + FloatArray(8)

    // (day: exactly the look the test map had before, so nothing changes by day)
    private val dayLook = look(0f, floatArrayOf(1f, 1f, 1f), floatArrayOf(1f, 1f, 1f), 48f, 215f, floatArrayOf(0.85f, 0.87f, 0.90f), floatArrayOf(0.74f, 0.77f, 0.83f), 0f, c(0x000000), 0f, 0f, 0.22f)
    // dawn (Mapbox has none to copy): the day map with a low golden light on the sunny sides and a soft cool blue in the shade, a clear
    // blue sky turning gold at the horizon, and only a faint warm wash over the ground (more made it all look washed out)
    // (a golden light on the sunny walls and a clearer cool blue in the shade; soft shadows)
    // (now a dark dawn, as the owner asked: the bright one clashed with head units still in dark mode. The night map and dark cards, under
    // a cool deep-blue sky lighter than night's, a few fading stars, a thin pale peach line along the horizon, and the first light a pale
    // peach on the walls facing east; cool, so it is never mistaken for dusk's warm glow and mauve buildings)
    // (made much stronger after the first try looked just like night: a clearly lighter blue sky fading to a pale teal at the horizon with
    // a wide peach band, a cool blue lift over the ground, hardly any stars, and a strong peach first light on the sunny walls)
    // (and stronger again: it still looked like night. The map itself now has dawn colours of its own (OsmStyle), a dim cool morning
    // between night and day; the light turns the walls facing the low sun pink and leaves the rest cool, under a blue sky with a pink
    // horizon and no stars)
    private val dawnLook = look(0.6f, floatArrayOf(1.40f, 1.10f, 1.02f), floatArrayOf(0.68f, 0.77f, 0.98f), 72f, 95f, c(0xEDBDC2), c(0x4A5F92), 0f, c(0xB2A3C2), 0.04f, 0f, 0.24f,
        c(0xF4B9AC) + floatArrayOf(0.95f))
    // dusk, as Mapbox's: the night map under a dark starry sky with a soft warm glow at the horizon, buildings a light mauve-grey (only a
    // little warmer on the lit side: more red made them brown), landmarks a warm tan with their floodlights coming on, and a very faint
    // mauve wash over the ground
    // (a strong low sun, as Mapbox's: sunny walls a warm rose-taupe, the sides turned away a much darker cool grey, and clear shadows;
    // the buildings are lifted lighter and rosier still in their own shader, a lavender wash lifts the ground and roads)
    // (matched again to Mapbox's dusk: a softer, less rosy light, a cool lavender shade, only a hint of wash (the map's own dusk colours do
    // the rest) and fainter shadows)
    private val duskLook = look(0.8f, floatArrayOf(1.16f, 1.03f, 0.98f), floatArrayOf(0.74f, 0.75f, 0.86f), 75f, 215f, c(0x5E5664), c(0x121833), 0.8f, c(0x6A6896), 0.06f, 1f, 0.22f)
    // night, as Mapbox's: a near-black blue sky with bright stars over a warm grey-brown glow at the horizon (the city's lights), with a
    // pale blue moonlight on the lit sides when Moonlight at night is on
    // (landmarks keep the cool grey night look with their floodlights; soft shadows every night, from the moon when it's up, otherwise
    // from a light low in the south-west)
    // (buildings a cool blue-grey as Mapbox's, the sides turned away clearly darker)
    // (shadows fainter: on Mapbox's night map they hardly show)
    private val nightLook = look(1f, floatArrayOf(0.95f, 0.98f, 1.06f), floatArrayOf(0.74f, 0.77f, 0.86f), 60f, 215f, c(0x4A4549), c(0x0C1122), 1f, c(0x000000), 0f, 0f, 0.10f)
    // (stronger, so the moonlit buildings stand out from the dark ground: they were too close to it in colour; less than at first, when
    // zoomed out they ran together)
    // (and bluer: a pale blue moonlight, not a purple one)
    // (then half as strong, as the owner liked it best: this is the old "Moon strength" 50%, now called 100%)
    // (then so faint, to match Mapbox's night, that turning it on or off couldn't be seen: 5% brighter walls and the same shadows. Now the
    // sides facing the moon are clearly lit and the others darker, buildings cast shadows you can see, and the ground and sky take a
    // little of its blue)
    private val moonLook = look(1f, floatArrayOf(1.125f, 1.19f, 1.32f), floatArrayOf(0.68f, 0.72f, 0.825f), 58f, 215f, c(0x4A4B59), c(0x0F162D), 1f, c(0x7C96D8), 0.028f, 0f, 0.26f)

    /** The look for [mode] (one of DAY, DAWN, DUSK, NIGHT); [moon]: Moonlight at night is on. A new list each time. */
    fun look(mode: String, moon: Boolean): FloatArray = when (mode) {
        DAWN -> dawnLook.copyOf()
        DUSK -> duskLook.copyOf()
        NIGHT -> (if (moon) moonLook else nightLook).copyOf()
        else -> dayLook.copyOf()
    }

    /**
     * [look] with its light coming from where the sun really is now (the moon at night: where it is when it's up, otherwise low in the
     * south-west, as on the Mapbox map), so the lit sides and the shadows match the real time of day. For Automatic [real] the height is
     * the real one too (kept between 30 (12 at dawn and dusk) and 62 degrees up, the moon between 25 and 34, so walls are never lit flat on or shadows endlessly long); a light chosen by hand
     * keeps its own height (a low dusk light even at noon). Changes [look] and gives it back.
     */
    fun withRealLight(look: FloatArray, mode: String, real: Boolean, lat: Double, lon: Double, nowMs: Long): FloatArray {
        try {
            if (mode == NIGHT) {
                val (az, elev, _) = Sun.moon(lat, lon, nowMs)
                // (its real direction, but never lit from higher than 34 degrees: the night look was made for a moon 32 up, and a high winter
                // moon shining straight down made the roofs more than half as bright again, while the walls went dark)
                if (elev > 5.0) { look[AZIMUTH] = az.toFloat(); look[POLAR] = (90.0 - elev.coerceIn(25.0, 34.0)).toFloat() }
            } else {
                val (az, elev) = Sun.position(lat, lon, nowMs)
                // (dawn picked by hand keeps its morning light from the east, whatever the time)
                if (real || mode != DAWN) look[AZIMUTH] = az.toFloat()
                // (by day never lower than 30 degrees, as Mapbox's: a low winter sun made shadows three or four times as long as the
                // buildings; dawn and dusk may go down to 12)
                if (real) look[POLAR] = (90.0 - elev.coerceIn(if (mode == DAY) 30.0 else 12.0, 62.0)).toFloat()
            }
        } catch (e: Throwable) { }
        return look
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

    /**
     * Settings › Light and Weather applied to [look]: Moon strength ([moonK], 1 the usual) at night with Moonlight on, no stars with
     * Night sky off, and the weather ([code], Open-Meteo's, already filtered by the weather switches): a pale wash and thick grey haze in
     * fog, and with [skyWx] (Haze towards the horizon) a greyer sky and ground and softer shadows when overcast, more so in rain or snow. Changes [look] and gives it back.
     */
    fun withSettings(look: FloatArray, mode: String, moon: Boolean, moonK: Float, stars: Boolean, code: Int?, skyWx: Boolean, clouds: Boolean = false, skyCode: Int? = null): FloatArray {
        if (mode == NIGHT && moon) {
            // (from the plain night at 0, through the usual moonlight at 1, to twice as strong at 2: its direction and the wash's
            // colour stay)
            for (i in 0 until SIZE) if (i != POLAR && i != AZIMUTH && i !in TINT..TINT + 2) look[i] = (nightLook[i] + (look[i] - nightLook[i]) * moonK).coerceAtLeast(0f)
            look[SHADOW] = look[SHADOW].coerceAtMost(0.7f)
        }
        if (!stars) look[STARS] = 0f
        val c = code ?: -1
        val fog = c == 45 || c == 48
        val wet = c in 51..67 || c in 71..77 || c in 80..86 || c in 95..99
        val grey = when { fog -> 0.7f; !skyWx -> 0f; wet -> 0.5f; c == 3 -> 0.35f; else -> 0f }
        if (grey > 0f) {
            val n = look[NIGHTNESS]
            for (i in 0..2) {
                val g = 0.80f + (0.26f - 0.80f) * n + i * 0.02f
                look[HAZE + i] = look[HAZE + i] + (g - look[HAZE + i]) * grey
                look[SKY + i] = look[SKY + i] + (g * 0.95f - look[SKY + i]) * grey
            }
            // (fewer stars through cloud)
            look[STARS] = look[STARS] * (1f - grey)
        }
        if (grey > 0f && !fog) {
            // (the sky and the far haze are out of sight at the usual tilt, so on their own they changed nothing you could see: the ground
            // takes a little of the grey too, and the shadows soften, as on a real dull day)
            val n = look[NIGHTNESS]; val w = if (wet) 0.10f else 0.055f; val g = 0.50f + (0.24f - 0.50f) * n
            val a = look[TINT + 3]
            for (i in 0..2) look[TINT + i] = (look[TINT + i] * a + (g + i * 0.02f) * w) / (a + w)
            look[TINT + 3] = a + w
            look[SHADOW] = look[SHADOW] * (if (wet) 0.25f else 0.5f)
        }
        if (fog) {
            // (a pale wash over the ground, softer at night)
            val n = look[NIGHTNESS]
            for (i in 0..2) look[TINT + i] = 0.82f + (0.35f - 0.82f) * n
            look[TINT + 3] = maxOf(look[TINT + 3], 0.22f - 0.1f * n)
            look[SHADOW] = look[SHADOW] * 0.3f
        }
        return withSky(look, mode, clouds, skyCode)
    }

    private fun put(look: FloatArray, at: Int, hex: Int) { look[at] = (hex shr 16 and 255) / 255f; look[at + 1] = (hex shr 8 and 255) / 255f; look[at + 2] = (hex and 255) / 255f }

    /**
     * The sky for the weather ([code], Open-Meteo's; null: not known, a fair day): blue with a few clouds, more of them when partly cloudy,
     * and grey all over when overcast, raining or snowing. Off ([on]) or in fog, the plain sky as before. Only seen with the map tilted
     * past about 65 degrees, so nothing on the ground changes at the usual tilt ([LOW] takes the haze's place there).
     */
    fun withSky(look: FloatArray, mode: String, on: Boolean, code: Int?): FloatArray {
        for (i in 0..2) look[LOW + i] = look[HAZE + i]
        look[COVER] = 0f; look[CLOUD_A] = 0f
        val c = code ?: 0
        if (!on || c == 45 || c == 48) return look
        val dull = c == 3 || c >= 51
        look[COVER] = if (dull) 0.66f else if (c == 2) 0.50f else 0.34f
        look[CLOUD_A] = if (dull || c == 2) 1f else 0.6f
        // (hardly a star through a grey sky)
        if (dull) look[STARS] = look[STARS] * 0.2f
        val lit: Int; val shade: Int
        when (mode) {
            DAY -> {
                put(look, SKY, if (dull) 0x98A3B1 else 0x4F93DB); put(look, LOW, if (dull) 0xCDD3DA else 0xCFE3F3)
                lit = if (dull) 0xC4CBD4 else 0xFFFFFF; shade = if (dull) 0x8E98A6 else 0xB9C6D6
            }
            DAWN -> { lit = if (dull) 0xB9A9B6 else 0xF6CFC6; shade = if (dull) 0x74748F else 0x8C84AC }
            DUSK -> {
                if (!dull) { put(look, SKY, 0x1B2447); put(look, LOW, 0x8E6A7C) }
                lit = if (dull) 0x6A6072 else 0xA8808F; shade = if (dull) 0x33344A else 0x363755
            }
            else -> { lit = if (dull) 0x303745 else 0x3A4258; shade = if (dull) 0x191D28 else 0x1A2033 }
        }
        put(look, CLOUD, lit); put(look, CLOUD_SHADE, shade)
        return look
    }

    /** Whether the map itself uses its night colours for [mode]: at night, at dusk (as Mapbox's dusk is) and at dawn (the dark dawn), not by day. */
    fun darkMap(mode: String) = mode == NIGHT || mode == DUSK || mode == DAWN
}
