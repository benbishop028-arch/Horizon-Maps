package com.headunit.launcher

import android.app.ActivityManager
import android.content.Context

/**
 * Whether this phone or head unit is a strong one, for the settings that look better but cost more work (Moonlight at night, Sun in its
 * real place): they start on for a strong device and off for a weak one. Strong: at least about 4 GB of memory, 6 or more processor
 * cores, and not flagged by Android as a low-memory device, and one that hasn't run hot (see [noteHeat]). Worked out once. Anything you set yourself is kept as you set it, and a
 * device that has frozen or crashed (the safer drawing steps) has them switched off for good.
 */
object DeviceClass {
    @Volatile private var value: Boolean? = null
    /** For the problem report: what makes it a weaker one ("": nothing does). */
    @Volatile var why = ""
        private set

    /** True for a strong device (before it has been worked out, true: the settings read it only once the app has started). */
    fun strong(): Boolean = value ?: true

    /** A fast phone or tablet (8 GB or more and a 90 Hz screen or better, which head units don't have): its map can move at 60 a second. */
    fun quick(): Boolean = quick && strong()
    @Volatile private var quick = false
    private fun maxHz(ctx: Context): Float = try {
        val d = (ctx.applicationContext.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY)
        d.supportedModes.maxOf { it.refreshRate }
    } catch (e: Throwable) { 60f }

    fun init(ctx: Context) {
        if (value != null) return
        value = try {
            val am = ctx.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            // (a "4 GB" unit reports a little under: 3.5 GiB counts)
            val cores = Runtime.getRuntime().availableProcessors()
            why = when {
                mi.totalMem < 3_758_096_384L -> "memory"
                am.isLowRamDevice -> "low-memory device"
                cores < 6 -> "$cores cores"
                hot(ctx) -> "ran hot ${today() - ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(HOT_DAY, today())} days ago, counts for $COOL_AFTER days"
                else -> ""
            }
            quick = why.isEmpty() && mi.totalMem >= 7_000_000_000L && maxHz(ctx) >= 89f
            why.isEmpty()
        } catch (e: Throwable) { why = "couldn't tell"; false }
    }

    private const val FILE = "device_class"
    private const val HOT = "hot"
    private const val HOT_DAY = "hotDay"
    private const val COOL_AFTER = 14   // days
    private fun today() = (System.currentTimeMillis() / 86_400_000L).toInt()

    /** It has run hot lately (once hot it used to count as a weaker device for ever, a warm afternoon months ago included). */
    private fun hot(ctx: Context): Boolean {
        val p = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (!p.getBoolean(HOT, false)) return false
        if (stillHot(p.getInt(HOT_DAY, -1), today())) return true
        p.edit().clear().apply()
        return false
    }
    internal fun stillHot(day: Int, now: Int) = day >= 0 && now - day in 0..COOL_AFTER

    /**
     * Remembers that this device has run hot ([level] is Android's thermal status: 2 moderate, 3 severe or more): once it has reached
     * severe, or moderate on three different days, it counts as a weaker device from the next start, so the heavier drawing stops
     * starting on (a phone with plenty of memory that overheats on Android Auto at night, Dotancom #489). Settings you have chosen
     * yourself are never touched.
     */
    fun noteHeat(ctx: Context, level: Int) {
        if (level < 2) return
        try {
            val p = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val day = today()
            if (level >= 3) { p.edit().putBoolean(HOT, true).putInt(HOT_DAY, day).apply(); return }
            if (p.getBoolean(HOT, false)) { if (p.getInt(HOT_DAY, -1) != day) p.edit().putInt(HOT_DAY, day).apply(); return }
            val last = p.getInt("day", -1)
            if (last == day) return
            // (three warm days close together, not three in the phone's whole life)
            val n = (if (stillHot(last, day)) p.getInt("days", 0) else 0) + 1
            p.edit().putInt("day", day).putInt("days", n).apply { if (n >= 3) putBoolean(HOT, true).putInt(HOT_DAY, day) }.apply()
        } catch (e: Throwable) { }
    }
}
