package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Whether HERE's traffic may be shown on this device. HERE's terms (Platform Terms 3.c.i) don't allow it on a screen fitted in a car; a phone
 * shown on the car's screen by Android Auto is allowed. Android can't say "this is a head unit", so it goes by several signs, and when
 * in doubt the answer is no. A tablet starts as "no" and becomes "yes" once its battery has been seen running down unplugged, which
 * a head unit, running off the car, never does.
 */
internal object HereDevice {
    var allowed by mutableStateOf(false)
        private set
    /** For the problem report: what decided it. */
    @Volatile var why = "not checked"
        private set

    /** What is known about the device. */
    class Signs(val carSystem: Boolean, val unitApps: Boolean, val unitName: Boolean, val tv: Boolean, val calls: Boolean, val smallest: Int, val battery: Battery?, val ranDown: Boolean)
    class Battery(val present: Boolean, val level: Int, val volts: Int, val tenths: Int, val kind: String, val plugged: Boolean, val draining: Boolean)

    /** The rule, and why ("" as the reason's first letter is never empty). */
    fun decide(s: Signs): Pair<Boolean, String> = when {
        s.carSystem -> false to "Android's car system"
        s.unitApps -> false to "a head unit's own apps"
        s.unitName -> false to "a head unit's name"
        s.tv -> false to "a TV"
        s.battery == null || !s.battery.present -> false to "no battery"
        s.ranDown -> true to "battery seen running down"
        !real(s.battery) -> false to "battery looks made up"
        s.calls && s.smallest in 1..599 -> true to "a phone"
        else -> false to (if (s.calls) "tablet-sized, not seen unplugged yet" else "can't make calls, not seen unplugged yet")
    }

    /** The "no" that a tablet gets until it has been seen running on its battery. */
    fun unsure(why: String) = why.endsWith("not seen unplugged yet")

    /** A head unit often fills in figures for a battery it doesn't have: no voltage, no temperature, no kind. */
    fun real(b: Battery) = b.present && b.volts in 2500..10_000 && b.tenths != 0 && b.tenths in -200..700 && b.kind.isNotBlank() && !b.kind.equals("unknown", true) && b.level in 0..100

    /**
     * Follows the level while unplugged: [start] is the highest seen since it was unplugged (-1: plugged in). Gives the new one, and
     * whether it has now gone down by enough (3 points, so a figure that only flickers doesn't count).
     */
    fun follow(start: Int, b: Battery): Pair<Int, Boolean> = when {
        !b.present || b.plugged || !b.draining || b.level !in 0..100 -> -1 to false
        start < 0 || b.level > start -> b.level to false
        else -> start to (start - b.level >= DROP && real(b))
    }
    private const val DROP = 3

    /** Words in the names head units give themselves (makers, boards and systems made for cars). */
    private val NAMES = Regex("8227l|uis7862|uis8581|ums512_1h10|topway|teyes|joying|atoto|dasaita|hizpo|eonon|xtrons|mekede|junsun|pumpkin|carlinkit|ottocast|microntek|headunit|head unit|car ?play|carpad|automotive|car_box|carbox", RegexOption.IGNORE_CASE)
    fun named(vararg s: String?) = s.any { it != null && NAMES.containsMatchIn(it) }
    /** The system apps of the common makes of head unit (also listed in the manifest, or Android wouldn't say whether they are there). */
    private val APPS = listOf("com.syu.ms", "com.syu.us", "com.ts.MainUI", "com.microntek.controlinfo", "com.microntek.radio", "com.teyes.music.widget", "com.hzbhd.canbus")

    // (kept with the device's own name, so a settings backup restored on a head unit doesn't bring a phone's "yes" with it)
    private const val RAN_DOWN = "hereunplugged"
    private val me get() = "${Build.MANUFACTURER} ${Build.MODEL} ${Build.DEVICE}"
    private const val START = "herelevel"

    @Volatile private var fixed: BooleanArray? = null
    private fun fixedSigns(ctx: Context): BooleanArray = fixed ?: ctx.packageManager.let { pm ->
        fun has(p: String) = try { pm.getPackageInfo(p, 0); true } catch (e: Throwable) { false }
        booleanArrayOf(pm.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE), APPS.any { has(it) },
            named(Build.MANUFACTURER, Build.BRAND, Build.MODEL, Build.DEVICE, Build.PRODUCT, Build.HARDWARE, Build.BOARD, Build.DISPLAY),
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK), calls(ctx))
    }.also { fixed = it }

    @Suppress("DEPRECATION")
    private fun calls(ctx: Context) = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY) &&
        (ctx.getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager)?.let { it.isVoiceCapable && it.phoneType != android.telephony.TelephonyManager.PHONE_TYPE_NONE } == true

    private fun battery(ctx: Context): Battery? {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        return Battery(i.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false), i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1).let { if (it < 0) -1 else it * 100 / scale },
            i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0).let { if (it in 3..10) it * 1000 else it }, i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0),
            i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "", i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0,
            i.getIntExtra(BatteryManager.EXTRA_STATUS, 0) == BatteryManager.BATTERY_STATUS_DISCHARGING)
    }

    /** Looks again (every so often while the map is up; the main thread, as the settings are written there). Anything going wrong means no. */
    fun check(ctx: Context, prefs: Prefs) {
        val r = try {
            val app = ctx.applicationContext; val f = fixedSigns(app); val b = battery(app)
            var ran = prefs.s(RAN_DOWN, "") == me
            if (!ran && b != null) {
                val was = prefs.i(START, -1); val (start, down) = follow(was, b)
                if (start != was) prefs.put(START, start)
                if (down) { ran = true; prefs.put(RAN_DOWN, me) }
            }
            // (the device's own screen, not the car's that Android Auto shows it on)
            decide(Signs(f[0], f[1], f[2], f[3], f[4], android.content.res.Resources.getSystem().configuration.smallestScreenWidthDp, b, ran))
        } catch (e: Throwable) { false to "couldn't tell" }
        why = r.second
        if (allowed != r.first) allowed = r.first
    }
}
