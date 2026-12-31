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
        assertEquals("Wegwerkzaamheden", nl["Roadworks"])
        assertEquals("Flitsmelding zichtbaar houden", nl["Keep pop-up until past"])
        assertEquals("Houdt de flitserbanner op het scherm tot je er voorbij bent, in plaats van hem na enkele seconden te verbergen", nl["Keeps the camera banner on screen until you pass it, instead of hiding it after a few seconds"])
        assertEquals("Met één tik melden. Andere bestuurders kunnen je melding bevestigen.", nl["One tap sends it. Others can confirm it."])
    }
    @Test fun laneCountsAndTrafficDelayUseNaturalDutch() {
        val previous = if (L.us) "enus" else L.lang
        try {
            L.set("nl")
            assertEquals("Gebruik de 2 linker rijstroken", L.t("Use the left {0} lanes", 2))
            assertEquals("Gebruik de 2 rechter rijstroken", L.t("Use the right {0} lanes", 2))
            assertEquals("Gebruik de 2 middelste rijstroken", L.t("Use the middle {0} lanes", 2))
            assertEquals("ga naar de 2 linker rijstroken", L.t("move into the left {0} lanes", 2))
            assertEquals("ga naar de 2 rechter rijstroken", L.t("move into the right {0} lanes", 2))
            assertEquals("ga naar de 2 middelste rijstroken", L.t("move into the middle {0} lanes", 2))
            assertEquals("+3 min vertraging", L.t("+{0} min traffic", 3))
            assertEquals(" · 3 min vertraging", L.t(" · {0} min in traffic", 3))
            assertEquals("Wegwerkzaamheden", L.t("Roadworks"))
            assertEquals("Minder verkeer", L.t("Less traffic"))
            assertEquals("Meer verkeer", L.t("More traffic"))
            assertEquals("Vergelijkbaar verkeer", L.t("Similar traffic"))
        } finally { L.set(previous) }
    }
}
