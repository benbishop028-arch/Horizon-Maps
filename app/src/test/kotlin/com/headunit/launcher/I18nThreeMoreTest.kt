package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Galician (#801), Lithuanian (#712) and Filipino (#706). */
class I18nThreeMoreTest {
    @After fun back() { L.set("en") }

    @Test fun offeredUnderTheirOwnNames() {
        val names = L.supported.toMap()
        assertEquals(listOf("Galego", "Lietuvių", "Filipino"), listOf("gl", "lt", "fil").map { names[it] })
        assertEquals("fil", L.pick("tl"))
    }

    @Test fun noPhraseTwice() {
        for (rows in listOf(I18nGl.rows(), I18nLt.rows(), I18nFil.rows())) assertEquals(rows.size, rows.map { it.first }.toSet().size)
    }

    @Test fun turnsReadWell() {
        fun said(code: String): String { L.set(code); return L.t("In {0}, {1}", L.t("{0} metres", 200), Geo.maneuverText("ROUNDABOUT_LEFT", 2)) }
        assertEquals("En 200 metros, na rotonda, colle a segunda saída", said("gl"))
        assertEquals("Po 200 metrų žiede sukite į antrą išvažiavimą", said("lt"))
        assertEquals("Pagkalipas ng 200 metro, sa rotonda, lumabas sa ikalawang labasan", said("fil"))
    }

    @Test fun voiceCommands() {
        fun v(code: String, s: String): String { L.set(code); return L.voiceToEnglish(s) }
        assertEquals("go home", v("gl", "lévame á casa")); assertEquals("go home", v("lt", "važiuok namo")); assertEquals("go home", v("fil", "umuwi na"))
        assertEquals("go to vigo", v("gl", "ir a Vigo")); assertEquals("go to kauną", v("lt", "važiuok į Kauną")); assertEquals("go to makati", v("fil", "pumunta sa Makati"))
        assertTrue("fuel" in v("gl", "busca unha gasolineira")); assertTrue("fuel" in v("lt", "rask degalinę")); assertTrue("fuel" in v("fil", "hanapin ang gasolinahan"))
        assertEquals("end route", v("gl", "rematar a ruta")); assertEquals("end route", v("lt", "baigti maršrutą")); assertEquals("end route", v("fil", "tapusin ang ruta"))
        for (c in listOf("gl", "lt", "fil")) assertEquals(23, I18nPlaceWords.words(c)!!.size)
    }
}
