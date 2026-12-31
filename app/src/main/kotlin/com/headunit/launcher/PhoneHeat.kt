package com.headunit.launcher

/** The phone's battery temperature, as Android gives it: tenths of a degree Celsius (#891). */
internal object PhoneHeat {
    /** 0 fine, 1 warm (from 40 degrees), 2 hot (from 45: about where phones start to slow down or stop charging). */
    fun level(tenths: Int): Int = if (tenths >= 450) 2 else if (tenths >= 400) 1 else 0
    fun text(tenths: Int, fahrenheit: Boolean): String = "${Math.round(if (fahrenheit) tenths * 0.18f + 32f else tenths / 10f)}\u00B0"
}
