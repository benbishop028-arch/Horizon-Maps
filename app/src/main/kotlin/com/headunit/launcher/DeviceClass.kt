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

    /** True for a strong device (before it has been worked out, true: the settings read it only once the app has started). */
    fun strong(): Boolean = value ?: true

    fun init(ctx: Context) {
        if (value != null) return
        value = try {
            val am = ctx.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            // (a "4 GB" unit reports a little under: 3.5 GiB counts)
            mi.totalMem >= 3_758_096_384L && !am.isLowRamDevice && Runtime.getRuntime().availableProcessors() >= 6 &&
                !ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(HOT, false)
        } catch (e: Throwable) { false }
    }

    private const val FILE = "device_class"
    private const val HOT = "hot"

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
            if (p.getBoolean(HOT, false)) return
            if (level >= 3) { p.edit().putBoolean(HOT, true).apply(); return }
            val day = (System.currentTimeMillis() / 86_400_000L).toInt()
            if (p.getInt("day", -1) == day) return
            val n = p.getInt("days", 0) + 1
            p.edit().putInt("day", day).putInt("days", n).apply { if (n >= 3) putBoolean(HOT, true) }.apply()
        } catch (e: Throwable) { }
    }
}
