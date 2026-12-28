package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class I18nDutchAlertsTest {
    @Test fun warningDistanceAndRepeatAreClear() {
        val nl = L.tableFor("nl")
        assertEquals("Waarschuwingsafstand", nl["How early to warn"])
        assertEquals(
            "Kies op welke afstand je een waarschuwing krijgt voor wegwerkzaamheden, files en ongevallen. " +
                "Vlak ervoor krijg je een tweede melding. Bij een wegafsluiting krijg je altijd een vroege waarschuwing.",
            nl["Roadworks, traffic and accidents. You're warned again just before each one, and closed roads always warn early"],
        )
    }

    @Test fun bendSpeedIsAdviceAndKeepsTheSuppliedUnit() {
        val previous = if (L.us) "enus" else L.lang
        try {
            L.set("nl")
            assertEquals("Bochtadvies: 40 km/h", L.t("Take it at {0}", "40 km/h"))
            assertEquals("Bochtadvies: 25 mph", L.t("Take it at {0}", "25 mph"))
            assertEquals(
                "Bochten waarvoor je moet afremmen, zijn geel gestreept op de route. " +
                    "Voor elke bocht krijg je een waarschuwing met een snelheidsadvies.",
                L.t("Bends that need slowing for are striped yellow on the route, with a warning and a comfortable speed before each"),
            )
            L.set("en")
            assertEquals("Take it at 25 mph", L.t("Take it at {0}", "25 mph"))
        } finally {
            L.set(previous)
        }
    }
}
