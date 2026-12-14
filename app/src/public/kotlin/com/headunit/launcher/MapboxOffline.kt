package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The GitHub version has no Mapbox map, so no Mapbox areas for when there's no signal: this keeps the Offline maps page's code the
 * same (its Mapbox part isn't shown here). [deleteAll] clears what an older version left on the device.
 */
object MapboxOffline {
    class Saved(val id: String, val name: String, val mb: Double, val complete: Boolean)

    var busy by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf(0f)
        private set
    var status by mutableStateOf("")
        private set
    var saved by mutableStateOf<List<Saved>>(emptyList())
        private set

    fun homeMb(km: Int): Int = (Math.PI * km * km * 0.12).toInt()
    fun routeMb(lengthM: Double): Int = maxOf(5, (lengthM / 1000.0 * 6.0 * 0.12).toInt())
    fun refresh(ctx: Context) {}
    fun saveHome(ctx: Context, home: LL, km: Int) {}
    fun saveRoute(ctx: Context, name: String, pts: List<LL>) {}
    fun autoSaveRoute(ctx: Context, prefs: Prefs, name: String, pts: List<LL>, onWifi: Boolean) {}
    fun stop() {}
    fun delete(ctx: Context, id: String) {}
    fun covers(ctx: Context, p: LL?): Boolean = false

    /** Deletes the map data an older version's Mapbox map kept on the device (its saved areas and recently seen map), off the main thread. */
    fun deleteAll(ctx: Context) {
        val app = ctx.applicationContext
        Thread({
            try {
                for (d in listOf(java.io.File(app.filesDir, ".mapbox"), java.io.File(app.filesDir, "mapbox"), java.io.File(app.cacheDir, ".mapbox"), java.io.File(app.cacheDir, "mapbox")))
                    if (d.exists()) d.deleteRecursively()
                Prefs(app).put("mbregions", "{}")
            } catch (e: Throwable) { }
        }, "mapbox-cleanup").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }
}
