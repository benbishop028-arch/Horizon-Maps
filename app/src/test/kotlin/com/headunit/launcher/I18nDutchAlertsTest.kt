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
        assertEquals("Als afslagen kort op elkaar volgen", nl["When close"])
        assertEquals("Tijdens routebegeleiding dimt het scherm in tunnels, overdag en 's nachts, zodat het niet verblindt.", nl["While your route goes through a tunnel, day or night, so the screen doesn't dazzle"])
        assertEquals("Uit: geen waarschuwingsbalk, pop-up of gesproken melding voor wegwerkzaamheden. Ze blijven zichtbaar op de kaart. Ongevallen en afsluitingen worden nog gemeld.", nl["Turn off to stop the warning line and voice for roadworks. Accidents and closures still warn"])
        assertEquals("Met Zachter en Donker is de routelijn minder fel op een donkere kaart, ongeacht de kleur.", nl["Softer and Dark take the glare off a dark map, in any colour"])
        assertEquals("Kies het bestand Saved Places.json uit Google Takeout. De opgeslagen plaatsen worden toegevoegd aan Je plaatsen of de gekozen map.", nl["Choose a Saved Places.json file from Google Takeout. The places go where you chose above"])
        assertEquals("Automatische 3D-routevoorvertoning", nl["Fly along a new route"])
        assertEquals("3D-knipperbollen bij zebrapaden", nl["3D Belisha beacons"])
        assertEquals("Super (E5)", nl["Super"])
        assertEquals("Werk aan de weg", nl["Roadworks"])
        assertEquals("Met één tik melden. Andere bestuurders kunnen je melding bevestigen.", nl["One tap sends it. Others can confirm it."])
    }
}
