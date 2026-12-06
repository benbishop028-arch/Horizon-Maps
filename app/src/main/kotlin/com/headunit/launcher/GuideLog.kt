package com.headunit.launcher

import android.content.Context

/**
 * The last few times the guidance changed how it follows the route (on it, off it, a jump ahead ignored, the wrong way), for the
 * problem report (joebGer19, #604: on Android Auto the turn card and voice fell out of step with the map). Each line says when,
 * on which screen, how far along the route the guidance thought you were, how far the GPS was from the route and how good the
 * GPS was, so a report sent after a drive shows whether the guidance lost its place and why. No positions are kept. Written only
 * when the state changes (not every fix); the last 14 lines.
 */
object GuideLog {
    private const val KEY = "guide_log"

    fun note(ctx: Context, what: String) {
        try {
            val t = java.text.SimpleDateFormat("dd MMM HH:mm:ss", java.util.Locale.UK).format(java.util.Date())
            val sp = ctx.getSharedPreferences("diag", Context.MODE_PRIVATE)
            val old = sp.getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }
            sp.edit().putString(KEY, (old + "$t · $what").takeLast(14).joinToString("\n")).apply()
        } catch (e: Throwable) { }
    }

    fun text(ctx: Context): String =
        ctx.getSharedPreferences("diag", Context.MODE_PRIVATE).getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }.joinToString("\n") + "\n"
}
