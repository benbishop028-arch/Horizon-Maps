package com.headunit.launcher

/** When "Next turn on the turn card" set to "When close" shows the turn after the next one. */
object ThenTurn {
    /**
     * [gap]: metres between the two turns; [toFirst]: metres still to go to the first; [speed]: metres a second. Both have to be close: 15
     * seconds or 300 m between them, and the first within 20 seconds or 300 m. [up]: it's already showing for this turn.
     */
    fun close(gap: Double, toFirst: Double, speed: Double, up: Boolean): Boolean =
        up || (gap <= maxOf(300.0, speed * 15.0) && toFirst <= maxOf(300.0, speed * 20.0))

    /** A follow-up instruction uses Dutch word order, not a literal prefix before the imperative.
     * [instruction] is the already-localised manoeuvre, [tail] the original road/sign suffix.
     * The road name is never parsed or rewritten. Other languages retain the existing templates.
     */
    fun followUp(maneuver: String, instruction: String, tail: String = "", spoken: Boolean = false, arrivalStreet: String = ""): String {
        if (L.lang != "nl") return L.t(if (spoken) ", then {0}" else "Then {0}", instruction + tail)
        val type = maneuver.uppercase()
        val sentence = when (type) {
            "ARRIVE" -> "Daarna: aankomst"
            "ARRIVE_LEFT" -> "Daarna: bestemming links"
            "ARRIVE_RIGHT" -> "Daarna: bestemming rechts"
            else -> null
        }
        if (sentence != null) return sentence + if (arrivalStreet.isNotBlank()) " · $arrivalStreet" else ""
        val verb = instruction.substringBefore(' ')
        val dutch = if (verb in setOf("sla", "ga", "houd", "blijf", "keer", "neem", "rijd", "vertrek")) {
            "$verb daarna" + instruction.removePrefix(verb) + tail
        } else {
            // Unknown manoeuvre: do not guess a verb or alter the provider's text.
            "daarna: " + instruction + tail
        }
        return if (spoken) ", $dutch" else dutch.replaceFirstChar { it.uppercase() }
    }

    /** Compact road-only card: do not interpret a street name as an instruction. */
    fun street(name: String): String = if (L.lang == "nl") "Daarna: $name" else L.t("Then {0}", name)
}
