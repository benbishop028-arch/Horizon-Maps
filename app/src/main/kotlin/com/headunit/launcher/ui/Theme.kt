package com.headunit.launcher.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.headunit.launcher.Sun

data class Vw(
    val dark: Boolean,
    val bg: Color, val surface: Color, val surface2: Color,
    val text: Color, val sub: Color, val accent: Color, val line: Color,
    val panel: Color, val tile: Color,
    /** Text colours for things drawn straight on the background, so they stay readable when the background colour is overridden. */
    val onBg: Color = text, val onBgSub: Color = sub,
    /** Wash laid over the map so it matches non-default looks. */
    val mapTint: Color = Color.Transparent,
    /** Settings › Screen › App theme › Horizon: flat cards and rounded-square buttons, after Mapbox's navigation demo (see [richVw] and [btnShape]). */
    val rich: Boolean = false,
    /** Settings › Screen › App theme › Horizon: the map's own layout with floating capsules (see DockUi.kt). Never on the car screen. */
    val dock: Boolean = false,
    /** Settings › Map style › App colours › System: the wallpaper's colours, which take the place of the theme's own (see [navVw]). Null: not used. */
    val you: You? = null,
)

/** The colours Android makes from the wallpaper, as the app uses them (#676). */
data class You(val bg: Color, val surface: Color, val surface2: Color, val text: Color, val sub: Color, val accent: Color, val line: Color)

/** [c] darkened until white writing on it reads well: at night Android's own button colour is a pale one, meant for dark writing. */
internal fun underWhite(c: Color): Color {
    var k = 0f
    while (k < 0.9f && 1.05f / (androidx.compose.ui.graphics.lerp(c, Color.Black, k).luminance() + 0.05f) < 4f) k += 0.04f
    return androidx.compose.ui.graphics.lerp(c, Color.Black, k)
}

@Composable
private fun systemColours(dark: Boolean): You? {
    if (android.os.Build.VERSION.SDK_INT < 31 || !com.headunit.launcher.AppLook.system) return null
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    // (worked out once, and again when the phone's look changes)
    return androidx.compose.runtime.remember(dark, ctx, conf) {
        try {
            val s = if (dark) androidx.compose.material3.dynamicDarkColorScheme(ctx) else androidx.compose.material3.dynamicLightColorScheme(ctx)
            You(s.background, if (dark) s.surfaceContainer else s.surfaceContainerLowest, if (dark) s.surfaceContainerHighest else s.surfaceContainerHigh,
                s.onSurface, s.onSurfaceVariant, underWhite(s.primary), s.outlineVariant.copy(alpha = 0.5f))
        } catch (e: Throwable) { null }
    }
}

val DarkVw = Vw(true, Color(0xFF08090B), Color(0xFF232326), Color(0xFF303034), Color(0xFFF4F5F7), Color(0xFF9A9AA3), Color(0xFF3FA9F5), Color(0xFF3C3C41), Color(0xFF2A2A2D), Color(0xFF151517))
val LightVw = Vw(false, Color(0xFFB0B8C8), Color(0xFFE6E9F0), Color(0xFFD9DDE7), Color(0xFF14171C), Color(0xFF59616D), Color(0xFF0B79D0), Color(0xFFBCC2CB), Color(0xFFD9DDE3), Color(0xFFE8EBEF))

val LocalVw = staticCompositionLocalOf { DarkVw }

val Blue = Color(0xFF2A3647)
val BlueSoft = Color(0xFF364559)
val Good = Color(0xFF34C759)
val Warn = Color(0xFFFFB020)
val Bad = Color(0xFFFF4D4D)

/** The time-left colour (on time, a few minutes late, very late). On a light card the bright green and amber are hard to read
 *  (magnazan, #112), so deeper shades are used there. [surface]: the card's own colour. */
fun delayTint(delayMin: Int, surface: Color): Color {
    val light = surface.luminance() > 0.5f
    return when {
        delayMin >= 10 -> if (light) Color(0xFFD32F2F) else Bad
        delayMin >= 1 -> if (light) Color(0xFFB26A00) else Warn
        else -> if (light) Color(0xFF1B873A) else Good
    }
}

@Composable
fun resolveDark(mode: String, lat: Double?, lon: Double?, nowMs: Long, sysSeen: Boolean = false, system: Boolean = isSystemInDarkTheme(),
                nightFrom: String = "19:00", dayFrom: String = "07:00"): Boolean {
    return when (mode) {
        "day" -> false
        "night" -> true
        // (dusk: the map in the evening light all the time, with the cards dark to match, #559)
        "dusk" -> true
        // (dawn: the dark dawn all the time, with the cards dark to match)
        "dawn" -> true
        // your own times (for a unit with no GPS fix to work out sunset from, or if you just prefer them)
        "times" -> isNightByClock(nowMs, nightFrom, dayFrom)
        "sun" -> if (lat != null && lon != null) !Sun.isDay(lat, lon, nowMs) else system
        // headlights: head units that switch their own night mode with the lights (the illumination wire) are followed; until this
        // unit has been seen doing that, sunrise and sunset stand in
        "lights" -> if (system) true else if (sysSeen) false else if (lat != null && lon != null) !Sun.isDay(lat, lon, nowMs, 25.0) else false
        // auto: the head unit's own night mode once it has been seen switching to it; sunrise and sunset until then (many units never
        // switch their system mode, and auto then never went dark)
        // (a head unit's own screens switch about 45 minutes after sunrise and a few minutes after sunset: GitHub #523)
        else -> if (system) true else if (sysSeen) false else if (lat != null && lon != null) !Sun.isDay(lat, lon, nowMs, 45.0, 10.0) else false
    }
}

/** Whether [nowMs] falls between [nightFrom] and [dayFrom] ("HH:MM", local time; the night runs over midnight when it starts later). */
fun isNightByClock(nowMs: Long, nightFrom: String, dayFrom: String): Boolean {
    fun mins(t: String, def: Int): Int {
        val p = t.trim().replace('.', ':').split(':')
        val h = p.getOrNull(0)?.toIntOrNull() ?: return def
        val m = p.getOrNull(1)?.toIntOrNull() ?: 0
        return if (h in 0..23 && m in 0..59) h * 60 + m else def
    }
    val c = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val now = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
    val n = mins(nightFrom, 19 * 60); val d = mins(dayFrom, 7 * 60)
    return if (n > d) now >= n || now < d else now in n until d
}

/**
 * The head unit's own night mode, read from the system every few seconds as well as when the screen's settings change: some units
 * switch it with the headlights without telling the app it changed, so the map stayed in day mode.
 */
@Composable
fun rememberSystemNight(useLamps: Boolean = false): Boolean {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val fromConfig = isSystemInDarkTheme()
    fun read() = readSystemNight(ctx) || (useLamps && readLampsNight(ctx) == true)
    var polled by androidx.compose.runtime.remember(useLamps) { androidx.compose.runtime.mutableStateOf(read()) }
    // checked every 1.5 s (it was every 4 s), and straight away when the system's night mode setting itself changes: some units
    // set that first and only change the screen's mode later
    androidx.compose.runtime.LaunchedEffect(useLamps) { while (true) { kotlinx.coroutines.delay(1500L); polled = read() } }
    androidx.compose.runtime.DisposableEffect(useLamps) {
        val cr = ctx.applicationContext.contentResolver
        val obs = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { polled = read() }
        }
        try { cr.registerContentObserver(android.provider.Settings.Secure.getUriFor("ui_night_mode"), false, obs) } catch (e: Throwable) { }
        if (useLamps) try { cr.registerContentObserver(android.provider.Settings.System.getUriFor("car_mode"), false, obs) } catch (e: Throwable) { }
        onDispose { try { cr.unregisterContentObserver(obs) } catch (e: Throwable) { } }
    }
    NightWatch.note(fromConfig, "screen")
    return fromConfig || polled
}

/**
 * The headlight (illumination, "ILL") wire as some head units pass it on without switching Android's night mode: Teyes and FYT-type
 * units keep it in the system setting "car_mode" (0 = lights off). Null when this unit has no such setting. A few units have it the
 * other way round: Settings > Map > "Lights signal is reversed" swaps it.
 */
fun readLampsNight(ctx: android.content.Context): Boolean? = try {
    val v = android.provider.Settings.System.getInt(ctx.applicationContext.contentResolver, "car_mode", Int.MIN_VALUE)
    if (v == Int.MIN_VALUE || v < 0) null else {
        val inv = com.headunit.launcher.Prefs(ctx.applicationContext).b(com.headunit.launcher.PreferenceKeys.LAMPS_INVERT, false)
        val night = (v != 0) != inv
        NightWatch.lamps = v
        NightWatch.note(night, "lights")
        night
    }
} catch (e: Throwable) { null }

fun readSystemNight(ctx: android.content.Context): Boolean = try {
    val cfg = ctx.applicationContext.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
    val um = (ctx.getSystemService(android.content.Context.UI_MODE_SERVICE) as? android.app.UiModeManager)?.nightMode
    NightWatch.note(cfg == android.content.res.Configuration.UI_MODE_NIGHT_YES, "config")
    NightWatch.note(um == android.app.UiModeManager.MODE_NIGHT_YES, "setting")
    NightWatch.setting = when (um) { android.app.UiModeManager.MODE_NIGHT_YES -> "night"; android.app.UiModeManager.MODE_NIGHT_NO -> "day"; android.app.UiModeManager.MODE_NIGHT_AUTO -> "auto"; null -> "?"; else -> "custom" }
    cfg == android.content.res.Configuration.UI_MODE_NIGHT_YES || um == android.app.UiModeManager.MODE_NIGHT_YES
} catch (e: Throwable) { false }

/**
 * For the feedback report: when each of the head unit's night signals last changed, so a slow day / night switch shows which
 * signal was late (the screen's mode, the system setting, or both).
 */
object NightWatch {
    @Volatile var setting = "?"
    /** The unit's headlight setting ("car_mode") as last read, or null when it has none. */
    @Volatile var lamps: Int? = null
    private val last = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Long>>()
    /** Always in the report. The others only when there's something to say: the headlights, and on Android Auto what the car last said, what
     *  the app's copy of the car's settings says now, and what the map on the car screen is. */
    private val ALWAYS = setOf("screen", "config", "setting")

    fun note(night: Boolean, what: String) {
        val p = last[what]
        if (p == null || p.first != night) last[what] = night to System.currentTimeMillis()
    }

    fun line(): String {
        val fmt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.UK)
        return "Night signals: system setting $setting" + (lamps?.let { " · car_mode $it" } ?: "") + " · " + listOf("screen", "config", "setting", "lights", "car", "car now", "car map").filter { it in ALWAYS || last.containsKey(it) }.joinToString(" · ") { k ->
            val p = last[k]
            if (p == null) "$k ?" else "$k ${if (p.first) "night" else "day"} since ${fmt.format(java.util.Date(p.second))}"
        }
    }
}

@Composable
fun VwTheme(dark: Boolean, content: @Composable () -> Unit) {
    // (read here, so every screen under this one is redrawn when the App theme setting changes)
    var v = (if (dark) DarkVw else LightVw).copy(rich = com.headunit.launcher.AppLook.rich, dock = com.headunit.launcher.AppLook.dock, you = systemColours(dark))
    // text that sits directly on the background always takes whichever of white or near-black reads best
    run {
        fun cr(a: Color, b: Color): Float {
            val la = a.luminance() + 0.05f; val lb = b.luminance() + 0.05f
            return kotlin.math.max(la, lb) / kotlin.math.min(la, lb)
        }
        val white = Color(0xFFFFFFFF); val black = Color(0xFF0B0D10)
        val on = if (cr(white, v.bg) >= cr(black, v.bg)) white else black
        var sub = androidx.compose.ui.graphics.lerp(on, v.bg, 0.22f)
        if (cr(sub, v.bg) < 4.5f) sub = on
        v = v.copy(onBg = on, onBgSub = sub)
    }
    val scheme = if (dark) darkColorScheme(primary = v.accent, background = v.bg, surface = v.surface, onSurface = v.text, onBackground = v.text)
    else lightColorScheme(primary = v.accent, background = v.bg, surface = v.surface, onSurface = v.text, onBackground = v.text)
    CompositionLocalProvider(LocalVw provides v) { MaterialTheme(colorScheme = scheme, content = content) }
}

val NavBlue = Color(0xFF4DA3FF)
