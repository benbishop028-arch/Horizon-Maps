package com.headunit.launcher

import java.text.Normalizer

/** The fuel brands you prefer (Settings › Fuel & charging › Fuel brands, mronion212 #880): for fuel cards and favourite chains. */
internal object FuelBrands {
    fun names(typed: String): List<String> = typed.split(',', ';').map { it.trim() }.filter { norm(it).isNotBlank() }.distinct()

    private val marks = Regex("\\p{Mn}+")
    private val gaps = Regex("[^\\p{L}\\p{N}]+")
    private fun norm(s: String): String = marks.replace(Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD), "").replace(gaps, " ").trim()

    /** What one of [names] goes by at the pumps. TotalEnergies was Total, and in the Netherlands most of its stations are Circle K now. */
    private fun also(n: String, country: String): List<String> = when (n) {
        "total", "totalenergies", "total energies" -> listOf("total", "totalenergies", "total energies") + (if (country == "NL") listOf("circle k", "circlek") else emptyList())
        "circle k", "circlek" -> listOf("circle k", "circlek") + (if (country == "NL") listOf("total", "totalenergies", "total energies") else emptyList())
        else -> listOf(n)
    }

    /** The words to look for, worked out once for a whole list of stations. */
    fun wanted(names: List<String>, country: String): List<String> = names.flatMap { also(norm(it), country.uppercase()) }.distinct()

    /** A station is one of them by its name, its brand, or the first part of its details (whole words: "BP" isn't in "bpost"). Its address doesn't count. */
    fun hit(wanted: List<String>, name: String, sub: String = "", extra: String = ""): Boolean {
        val text = " " + norm(name) + " | " + norm(sub.split(" · ", ",").first()) + " | " + norm(extra) + " "
        return wanted.any { " $it " in text }
    }
}
