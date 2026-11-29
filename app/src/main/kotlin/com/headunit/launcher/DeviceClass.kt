package com.headunit.launcher

import android.app.ActivityManager
import android.content.Context

/**
 * Whether this phone or head unit is a strong one, for the settings that look better but cost more work (Moonlight at night, Sun in its
 * real place): they start on for a strong device and off for a weak one. Strong: at least about 4 GB of memory, 6 or more processor
 * cores, and not flagged by Android as a low-memory device. Worked out once. Anything you set yourself is kept as you set it, and a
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
            mi.totalMem >= 3_758_096_384L && !am.isLowRamDevice && Runtime.getRuntime().availableProcessors() >= 6
        } catch (e: Throwable) { false }
    }
}
