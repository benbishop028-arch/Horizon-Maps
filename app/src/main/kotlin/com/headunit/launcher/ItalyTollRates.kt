package com.headunit.launcher

import android.content.Context
import java.io.File

/**
 * The rates [ItalyTolls] works with: the file in the app, or a newer one from the project's page, looked for once a week at most
 * (whether or not that worked) and only when a route needs it. Tolls change every 1 January, and this way they're right again
 * without a new version of the app.
 */
internal object ItalyTollRates {
    private const val NAME = "tolls-it.json"
    private const val WEEK_MS = 7 * 24 * 3600 * 1000L

    @Volatile var appCtx: Context? = null
    private var rates: ItalyTolls.Rates? = null
    private var lookedMs = 0L   // when this run of the app last looked (the file below tells for the runs before it)

    /** The rates to use, or null if they can't be read. Reads files: never on the main thread. */
    @Synchronized fun get(): ItalyTolls.Rates? {
        val ctx = appCtx ?: return null
        val file = File(ctx.filesDir, NAME)
        val lookedAt = File(ctx.filesDir, "$NAME.looked")   // (an empty file: its date is when a newer one was last looked for)
        val now = rates ?: listOfNotNull(
            try { ctx.assets.open(NAME).bufferedReader().use { it.readText() } } catch (e: Exception) { null },
            try { if (file.exists()) file.readText() else null } catch (e: Exception) { null },
        ).mapNotNull { ItalyTolls.read(it) }.maxByOrNull { it.updated }.also { rates = it }
        // (a head unit can keep the app running for weeks: it looks again then too, not only when the app starts)
        val nowMs = System.currentTimeMillis()
        if (nowMs - (if (lookedMs > 0L) lookedMs else lookedAt.lastModified()) !in 0..WEEK_MS) {
            lookedMs = nowMs
            try { lookedAt.writeText("") } catch (e: Exception) { }
            kotlin.concurrent.thread(isDaemon = true, name = "toll-rates") { refresh(file) }
        }
        return now
    }

    private fun refresh(file: File) {
        try {
            val text = Http.text("https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/app/src/main/assets/$NAME", maxBytes = 256 * 1024, what = "toll rates")
            val fresh = ItalyTolls.read(text) ?: return
            // (only a newer one takes the place of what's kept, in the file as in use)
            if (fresh.updated <= (synchronized(this) { rates }?.updated ?: "")) return
            val tmp = File(file.path + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(file)
            synchronized(this) { rates = fresh }
        } catch (e: Exception) { /* no signal: the rates it has are used, and it looks again in a week */ }
    }
}
