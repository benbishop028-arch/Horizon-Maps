package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ThenTurnDutchTest {
    @Test fun dutchFollowUpsKeepNaturalWordOrderAndRoadNames() {
        val previous = if (L.us) "enus" else L.lang
        try {
            L.set("nl")
            val cases = listOf(
                Triple("TURN_LEFT", "turn left", "Sla daarna linksaf"),
                Triple("TURN_RIGHT", "turn right", "Sla daarna rechtsaf"),
                Triple("SHARP_LEFT", "turn sharp left", "Sla daarna scherp linksaf"),
                Triple("STRAIGHT", "continue straight", "Ga daarna rechtdoor"),
                Triple("FOLLOW", "continue", "Ga daarna verder"),
                Triple("KEEP_RIGHT", "keep right", "Blijf daarna rechts"),
                Triple("BEAR_LEFT", "bear left", "Houd daarna links aan"),
                Triple("MAKE_UTURN", "make a U-turn", "Keer daarna om"),
                Triple("MOTORWAY_EXIT_RIGHT", "take the exit on the right", "Neem daarna de afrit rechts"),
                Triple("ROUNDABOUT_BACK", "go all the way round the roundabout", "Rijd daarna de rotonde helemaal rond"),
                Triple("TAKE_FERRY", "take the ferry", "Neem daarna de veerboot"),
                Triple("DEPART", "head out", "Vertrek daarna"),
            )
            for ((m, key, expected) in cases) {
                val road = L.t(" onto {0}", "Slaweg")
                assertEquals(expected, ThenTurn.followUp(m, L.t(key)))
                assertEquals("$expected naar Slaweg", ThenTurn.followUp(m, L.t(key), road))
                assertEquals(", " + expected.replaceFirstChar { it.lowercase() } + " naar Slaweg",
                    ThenTurn.followUp(m, L.t(key), road, spoken = true))
            }
            assertEquals("Neem daarna op de rotonde de tweede afslag",
                ThenTurn.followUp("ROUNDABOUT_LEFT", L.t("at the roundabout, take the {0} exit", "tweede")))
            assertEquals("Daarna: aankomst · Slaweg",
                ThenTurn.followUp("ARRIVE", L.t("arrive"), L.t(" onto {0}", "Slaweg"), arrivalStreet = "Slaweg"))
            assertEquals("Daarna: bestemming links", ThenTurn.followUp("ARRIVE_LEFT", L.t("arrive, destination on the left")))
            assertEquals("Daarna: Slaweg", ThenTurn.road("Slaweg", 0.0, false))
            // with how far on it comes (#887)
            assertEquals("Sla daarna over 150 m linksaf · Slaweg", ThenTurn.words("TURN_LEFT", 0, "Slaweg", 150.0, false))
            assertEquals("Sla daarna linksaf naar Slaweg", ThenTurn.words("TURN_LEFT", 0, "Slaweg", 0.0, false))
            assertEquals("Daarna: bestemming links over 150 m", ThenTurn.words("ARRIVE_LEFT", 0, "", 150.0, false))
            assertEquals("Daarna: Slaweg over 150 m", ThenTurn.road("Slaweg", 150.0, false))
            assertEquals("Daarna: onbekend naar Slaweg", ThenTurn.followUp("UNKNOWN", "onbekend", " naar Slaweg"))
        } finally { L.set(previous) }
    }

    @Test fun everyOtherLanguageKeepsItsExistingTemplates() {
        val previous = if (L.us) "enus" else L.lang
        try {
            for ((lang, _) in L.choices) {
                if (lang == "nl") continue
                L.set(lang)
                val instruction = L.t("turn left")
                val tail = L.t(" onto {0}", "Slaweg")
                assertEquals(lang, L.t("Then {0}", instruction + tail), ThenTurn.followUp("TURN_LEFT", instruction, tail))
                assertEquals(lang, L.t(", then {0}", instruction + tail), ThenTurn.followUp("TURN_LEFT", instruction, tail, spoken = true))
                assertEquals(lang, L.t("Then {0}", "Slaweg"), ThenTurn.road("Slaweg", 0.0, false))
            }
        } finally { L.set(previous) }
    }
}
