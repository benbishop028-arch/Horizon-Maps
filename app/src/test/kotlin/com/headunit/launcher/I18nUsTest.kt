package com.headunit.launcher

import com.headunit.launcher.ui.settingWords
import java.io.File
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class I18nUsTest {
    private val us = I18nUs.rows().toMap()

    @Test fun theWordsAreAmericanAndKeepTheirFigures() {
        val slot = Regex("\\{\\d\\}|%\\.1f")
        for ((en, tr) in us) {
            assertEquals(en, slot.findAll(en).map { it.value }.toList(), slot.findAll(tr).map { it.value }.toList())
            assertEquals(en, en.startsWith(" ") to en.endsWith(" "), tr.startsWith(" ") to tr.endsWith(" "))
        }
        assertEquals("take the {0} exit at the traffic circle", us["take the {0} exit at the roundabout"])
        assertEquals("Railroad crossing ahead", us["Level crossing ahead"])
        assertEquals("Avoid highways", us["Avoid motorways"])
    }

    /** A new phrase with a British word in it needs its American wording in I18nUs. */
    @Test fun noBritishWordIsLeftOut() {
        val dir = listOf("src/main/kotlin/com/headunit/launcher", "app/src/main/kotlin/com/headunit/launcher").map(::File).first { it.isDirectory }
        val british = Regex("roundabout|motorway|level crossing|petrol|\\blorr|car park|carriageway|roadworks|colour|\\bgrey|favourite|\\bcentre|\\bmetres|kilometre|kerb|slip road|toilet|cancelled|towards", RegexOption.IGNORE_CASE)
        val left = Regex("\\bL\\.t\\(\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").let { call ->
            dir.walkTopDown().filter { it.extension == "kt" && !it.name.startsWith("I18n") && "Spike" !in it.name }.flatMap { f -> call.findAll(f.readText()).map { it.groupValues[1].replace("\\\"", "\"") } }
                .filter { british.containsMatchIn(it) && "gov.uk" !in it && it !in us }.toSet()
        }
        assertTrue("No American wording for:\n" + left.joinToString("\n"), left.isEmpty())
        for ((en, tr) in us) assertFalse("$en -> $tr", british.containsMatchIn(tr))
    }

    @Test fun onlyAmericansGetItByThemselves() {
        assertTrue(L.pickUs("auto", Locale.US, "America/Chicago")); assertTrue(L.pickUs("", Locale.US, "Pacific/Honolulu"))
        assertFalse(L.pickUs("auto", Locale.US, "Europe/London")); assertFalse(L.pickUs("auto", Locale.CANADA, "America/Toronto"))
        assertTrue(L.pickUs("enus", Locale.UK, "Europe/London")); assertFalse(L.pickUs("en", Locale.US, "America/Chicago"))
        assertEquals("en", L.pick("enus"))
    }

    @Test fun settingsAreFoundByAmericanWords() {
        for (w in listOf("highway", "freeway")) assertTrue(settingWords("Avoid motorways").lowercase().contains(w))
        assertTrue(settingWords("Eco routes").contains("fuel efficient"))
        assertTrue(settingWords("Route line colour").contains("color"))
    }
}
