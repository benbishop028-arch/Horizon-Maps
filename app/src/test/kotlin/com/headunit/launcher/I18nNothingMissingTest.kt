package com.headunit.launcher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reads the app's own source for every phrase given to L.t("...") and checks that each language has words for it. */
class I18nNothingMissingTest {
    // (names, the same in every language)
    private val names = setOf(
        "Horizon", "Twilight", "Mono", "Ember", "Synthwave", "Horizon Plus", "HORIZON NAV  /  UPDATE", "USA",
        "Google Maps", "K7P-4QX-M2D", "AAEnabler", "Horizon Nav", "SUV", "LPG", "Horizon Nav {0}",
    )

    private fun phrases(): Set<String> {
        val dir = listOf("src/main/kotlin/com/headunit/launcher", "app/src/main/kotlin/com/headunit/launcher").map(::File).first { it.isDirectory }
        val call = Regex("\\bL\\.t\\(\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        return dir.walkTopDown().filter { it.extension == "kt" && !it.name.startsWith("I18n") && "Spike" !in it.name }
            .flatMap { f -> call.findAll(f.readText()).map { it.groupValues[1] } }
            .filter { Regex("[A-Za-z]{2}").containsMatchIn(it) && '$' !in it }
            .map { it.replace("\\n", "\n").replace("\\\"", "\"") }.toSet() - names
    }

    @Test fun everyPhraseHasWordsInEveryLanguage() {
        val used = phrases()
        assertTrue("only ${used.size} phrases found", used.size > 1500)
        val gaps = L.auditSnapshot().flatMap { (code, table) -> used.filter { table[it].isNullOrBlank() }.map { "$code: $it" } }
        assertEquals("Phrases with no translation (add them to an I18n file):\n" + gaps.take(40).joinToString("\n"), 0, gaps.size)
    }

    @Test fun theFilledInPhrasesKeepTheirFiguresAndSpaces() {
        val slot = Regex("\\{\\d\\}|%\\.1f|\n")
        val sets = L.supported.map { it.first }.map { it to I18nGaps.rows(it) } + listOf(
            "ca" to I18nRestCa.rows(), "ko" to I18nRestKo.rows(), "sq" to I18nRestSq.rows(), "ta" to I18nRestTa.rows(), "te" to I18nRestTe.rows(),
            "gl" to I18nGl.rows(), "lt" to I18nLt.rows(), "fil" to I18nFil.rows())
        for ((code, rows) in sets) for ((en, tr) in rows) {
            assertEquals("$code: $en", slot.findAll(en).map { it.value }.sorted().toList(), slot.findAll(tr).map { it.value }.sorted().toList())
            assertEquals("$code: $en", en.startsWith(" ") to en.endsWith(" "), tr.startsWith(" ") to tr.endsWith(" "))
            assertTrue("$code: $en", !Regex("\\{[A-Z]\\}").containsMatchIn(tr))
        }
    }
}
