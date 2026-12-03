package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Only the chosen language's words are built now (#570): each must come out exactly as when every language is built together. */
class I18nOneLanguageTest {
    @Test fun eachLanguageAloneMatchesAllTogether() {
        val all = L.auditSnapshot()
        for ((code, words) in all) assertEquals("$code differs when built on its own", words, L.tableFor(code))
    }

    @Test fun handWrittenBrazilianPortugueseIsKept() {
        val br = L.tableFor("ptbr")
        val pt = L.tableFor("pt")
        // every Portuguese phrase still has a Brazilian one
        for (en in pt.keys) assertEquals(true, en in br)
        // a phrase written for Brazil by hand wins over the converted Portuguese
        assertEquals("Postos de serviço de rodovia", br["Motorway services"])
    }

    @Test fun switchingLanguagesGivesTheNewWords() {
        try {
            L.set("de"); val de = L.t("Settings")
            L.set("fr"); val fr = L.t("Settings")
            assertNotEquals(de, fr)
            L.set("en"); assertEquals("Settings", L.t("Settings"))
        } finally { L.set("en") }
    }
}
