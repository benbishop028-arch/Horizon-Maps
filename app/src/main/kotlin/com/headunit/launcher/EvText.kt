package com.headunit.launcher

/** What the battery figures of a route say, the same on every screen. */
internal object EvText {
    /** Percent of the battery [kwh] is. */
    fun pct(kwh: Double, battKwh: Double): Int = Math.round(kwh / battKwh * 100.0).toInt()

    /** What a route leaves in the battery, "arrive 46%", and how it's tinted: 0 normal, 1 less than [min] left, 2 not enough. */
    fun arrive(left: Int, min: Int): Pair<String, Int> =
        // (the wording of the distance line, without the distance: it's there in every language)
        if (left < 0) L.t("needs charging") to 2 else L.t("{0} · arrive {1}", "", "$left%").removePrefix(" · ") to if (left < min) 1 else 0

    /** How another way to go compares: [diff] percent of the battery more (or less, below 0) than yours. */
    fun diff(diff: Int): String = if (diff < 0) L.t("{0}% less battery", -diff) else if (diff > 0) L.t("{0}% more battery", diff) else L.t("Same battery use")
}
