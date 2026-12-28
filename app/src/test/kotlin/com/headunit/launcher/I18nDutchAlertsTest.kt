package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class I18nDutchAlertsTest {
    @Test fun warningDistanceAndRepeatAreClear() {
        val nl = L.tableFor("nl")
        assertEquals("Waarschuwen vanaf", nl["How early to warn"])
        assertEquals(
            "Kies op welke afstand je een waarschuwing krijgt voor wegwerkzaamheden, files en ongevallen. " +
                "Vlak ervoor krijg je een tweede melding. Bij een wegafsluiting word je altijd ruim van tevoren gewaarschuwd.",
            nl["Roadworks, traffic and accidents. You're warned again just before each one, and closed roads always warn early"],
        )
        assertEquals("Bochten waarvoor je moet afremmen, worden met gele strepen op de route gemarkeerd. Je krijgt vooraf een waarschuwing met een snelheidsadvies.",
            nl["Bends that need slowing for are striped yellow on the route, with a warning and a comfortable speed before each"])
    }

    @Test fun navigationAndTrafficKeepTheSuppliedArguments() {
        val previous = if (L.us) "enus" else L.lang
        try {
            L.set("nl")
            assertEquals("Bochtadvies: 40 km/h", L.t("Take it at {0}", "40 km/h"))
            assertEquals("Bochtadvies: 25 mph", L.t("Take it at {0}", "25 mph"))
            assertEquals(" 5 minuten vertraging.", L.t(" {0} minutes of traffic.", 5))
            assertEquals("Je bestemming bevindt zich aan de linkerkant.", L.t("Your destination is on the left"))
            assertEquals("Je bestemming bevindt zich aan de rechterkant.", L.t("Your destination is on the right"))
            L.set("en")
            assertEquals("Take it at 25 mph", L.t("Take it at {0}", "25 mph"))
        } finally {
            L.set(previous)
        }
    }

    @Test fun reviewedSettingsAndReportsHaveClearLabels() {
        val nl = L.tableFor("nl")
        assertEquals("Weergeven op de kaart", nl["Shown on the map"])
        assertEquals("Als de afslag dichtbij is", nl["When close"])
        assertEquals("Automatische 3D-routevoorvertoning", nl["Fly along a new route"])
        assertEquals("3D-knipperbollen bij zebrapaden", nl["3D Belisha beacons"])
        assertEquals("Super (E5)", nl["Super"])
        assertEquals("Werk aan de weg", nl["Roadworks"])
        assertEquals("Met één tik melden. Andere bestuurders kunnen je melding bevestigen.", nl["One tap sends it. Others can confirm it."])
    }
}
