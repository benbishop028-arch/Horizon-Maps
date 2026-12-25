package com.headunit.launcher

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The settings search only lists settings that are really there, each once on its page. */
class SettingsIndexTest {
    private val ui = File("src/main/kotlin/com/headunit/launcher/ui")
    private val refs = Regex("""SettingRef\("((?:[^"\\]|\\.)*)", "((?:[^"\\]|\\.)*)", "((?:[^"\\]|\\.)*)", (\d+)\)""")
        .findAll(File(ui, "SettingsIndex.kt").readText()).map { it.groupValues.drop(1) }.toList()

    @Test fun everySettingInTheSearchExists() {
        val src = ui.listFiles()!!.filter { it.name.endsWith(".kt") && it.name != "SettingsIndex.kt" }.joinToString("\n") { it.readText() }
        assertTrue(refs.size > 250)
        val gone = refs.map { it[0] }.filter { "\"$it\"" !in src }
        assertTrue("in the search but not in the settings: $gone", gone.isEmpty())
        val groups = refs.map { it[2] }.filter { it.isNotEmpty() && "\"$it\"" !in src }.toSet()
        assertTrue("groups that are gone: $groups", groups.isEmpty())
    }

    @Test fun pagesExistAndNothingIsListedTwice() {
        assertTrue(refs.all { it[3].toInt() in 0..20 })
        val twice = refs.groupBy { it[0] + "|" + it[2] + "|" + it[3] }.filter { it.value.size > 1 }.keys
        assertTrue("listed twice: $twice", twice.isEmpty())
    }
}
