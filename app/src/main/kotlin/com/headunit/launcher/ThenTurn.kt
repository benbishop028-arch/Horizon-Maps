package com.headunit.launcher

/** When "Next turn on the turn card" set to "When close" shows the turn after the next one. */
object ThenTurn {
    /**
     * [gap]: metres between the two turns; [toFirst]: metres still to go to the first; [speed]: metres a second. Both have to be close: 15
     * seconds or 300 m between them, and the first within 20 seconds or 300 m. [up]: it's already showing for this turn.
     */
    fun close(gap: Double, toFirst: Double, speed: Double, up: Boolean): Boolean =
        up || (gap <= maxOf(300.0, speed * 15.0) && toFirst <= maxOf(300.0, speed * 20.0))

    /** "Then left in 120 m · Mill Lane": the turn after, how far on from the first one it comes ([gap] metres, 0: not known) and its road (#887). */
    fun words(maneuver: String, exit: Int, street: String, gap: Double, imperial: Boolean): String {
        val turn = Geo.maneuverText(maneuver, exit)
        if (L.lang == "nl") return dutch(maneuver, turn, street, gap, imperial)
        if (gap <= 0.0) return L.t("Then {0}", turn + (if (street.isNotBlank()) L.t(" onto {0}", street) else ""))
        return L.t("Then {0} in {1}", turn, Geo.fmtDist(gap, imperial)) + (if (street.isNotBlank()) " · $street" else "")
    }

    /** The same with only the road, for a roundabout, whose exit is in its picture. */
    fun road(street: String, gap: Double, imperial: Boolean): String =
        if (L.lang == "nl") "Daarna: $street" + (if (gap > 0.0) " over ${Geo.fmtDist(gap, imperial)}" else "")
        else if (gap <= 0.0) L.t("Then {0}", street) else L.t("Then {0} in {1}", street, Geo.fmtDist(gap, imperial))

    /** The turn card in Dutch: "Sla daarna over 120 m linksaf · Mill Lane", or without a distance "Sla daarna linksaf naar Mill Lane". */
    private fun dutch(maneuver: String, turn: String, street: String, gap: Double, imperial: Boolean): String {
        if (gap <= 0.0) return followUp(maneuver, turn, if (street.isNotBlank()) L.t(" onto {0}", street) else "", arrivalStreet = street)
        val over = " over " + Geo.fmtDist(gap, imperial)
        val said = followUp(maneuver, turn)
        return (if (" daarna" in said) said.replaceFirst(" daarna", " daarna$over") else said + over) + (if (street.isNotBlank()) " · $street" else "")
    }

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
}
