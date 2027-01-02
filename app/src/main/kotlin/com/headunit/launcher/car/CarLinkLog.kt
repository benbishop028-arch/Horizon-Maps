package com.headunit.launcher.car

import android.content.Context

/**
 * The last 20 Android Auto connection events (the car screen starting and ending, the car's Bluetooth coming and going, and what
 * Android Auto says about the connection), so a car screen that doesn't end when the car is left can be traced from a problem report.
 * Only times and event names are kept, on this device.
 */
object CarLinkLog {
    private const val KEY = "car_link_events"

    fun note(ctx: Context, what: String) {
        try {
            val t = java.text.SimpleDateFormat("dd MMM HH:mm:ss", java.util.Locale.UK).format(java.util.Date())
            val sp = ctx.getSharedPreferences("diag", Context.MODE_PRIVATE)
            val old = sp.getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }
            sp.edit().putString(KEY, (old + "$t · $what").takeLast(20).joinToString("\n")).apply()
        } catch (e: Exception) { }
    }

    fun text(ctx: Context): String =
        ctx.getSharedPreferences("diag", Context.MODE_PRIVATE).getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }.joinToString("\n").let { if (it.isBlank()) "" else it + "\n" }
}
