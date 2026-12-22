package com.headunit.launcher

import android.content.Context

/** Once after updating from a version with the Mapbox map: what it left on the device goes (its stored maps, your old Mapbox token, its own settings). */
object OldMapCleanup {
    private val OLD = listOf("mbtoken", "mbprompt", "mbprompted", "mbmigrated", "mbautonet", "mbautoroute", "mbhomekm", "mblook", "dataprov", "limitsrc", "junctionpics", "roadarea", "mbregions", "mbfilesgone")

    fun run(ctx: Context, prefs: Prefs) {
        if (prefs.b("oldmapgone", false)) return
        prefs.put("oldmapgone", true)
        for (k in OLD) prefs.remove(k)
        val app = ctx.applicationContext
        Thread({
            try {
                for (d in listOf(java.io.File(app.filesDir, ".mapbox"), java.io.File(app.filesDir, "mapbox"), java.io.File(app.cacheDir, ".mapbox"), java.io.File(app.cacheDir, "mapbox")))
                    if (d.exists()) d.deleteRecursively()
            } catch (e: Throwable) { }
        }, "old-map-cleanup").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }
}
