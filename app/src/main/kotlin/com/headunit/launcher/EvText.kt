package com.headunit.launcher

/** What the battery figures of a route say, the same on every screen. */
internal object EvText {
    /** Percent of the battery [kwh] is. */
    fun pct(kwh: Double, battKwh: Double): Int = Math.round(kwh / battKwh * 100.0).toInt()

    /**
     * A route card's battery line, "−34% · arrive 46%", and how it's tinted: 0 normal, 1 less than [min] left, 2 not enough. [now]: the level
     * you start with, or null when it isn't known (then only the use is shown).
     */
    fun card(usePct: Int, now: Int?, min: Int): Pair<String, Int> {
        val use = "−$usePct%"
        val left = (now ?: return use to 0) - usePct
        return if (left < 0) use + " · " + L.t("needs charging") to 2 else L.t("{0} · arrive {1}", use, "$left%") to if (left < min) 1 else 0
    }

    /** How another way to go compares: [diff] percent of the battery more (or less, below 0) than yours. */
    fun diff(diff: Int): String = if (diff < 0) L.t("{0}% less battery", -diff) else if (diff > 0) L.t("{0}% more battery", diff) else L.t("Same battery use")
}
