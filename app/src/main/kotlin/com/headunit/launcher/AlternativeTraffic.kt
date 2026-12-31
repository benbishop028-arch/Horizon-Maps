package com.headunit.launcher

/** No comparison when the input delay or its supporting data is absent. */
internal object AlternativeTraffic {
    const val UNKNOWN = 2
    fun compare(later: Double, comparable: Boolean): Int = when {
        !comparable || !later.isFinite() -> UNKNOWN
        later < -120.0 -> -1
        later > 120.0 -> 1
        else -> 0
    }

    fun reverse(value: Int): Int = if (value == UNKNOWN) UNKNOWN else -value
}
