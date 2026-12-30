package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {
    private val text = """
        ## 1.0.1240

        ### New
        - Dawn light: the map keeps the soft morning light
        ### Fixed
        - Car parks: they show close in again
          and while driving

        ## 1.0.1202 — 7 Dec 2026

        ### Improved
        - Electric cars: the battery estimate allows for motorway speed, cold weather and hills
        - Lighter app (GitHub version): Horizon Nav uses less memory

        ## 1.0.1171 — 6 Dec 2026

        ### Fixed
        - Roundabouts: the exit number is right
    """.trimIndent()

    @Test fun versionsAndDates() {
        val all = ReleaseNotes.parse(text)
        assertEquals(listOf(1240, 1202, 1171), all.map { it.build })
        assertEquals(listOf("", "7 Dec 2026", "6 Dec 2026"), all.map { it.date })
        assertEquals(listOf(1240), ReleaseNotes.parse(text, stopAt = 1202).map { it.build })
        assertTrue(ReleaseNotes.parse("no versions here").isEmpty())
    }

    @Test fun jumpingVersionsMissesNothingAndIsNewestFirst() {
        val n = ReleaseNotes.since(ReleaseNotes.parse(text), 1171, 1240)
        assertTrue(n.indexOf("Dawn light") in 0 until n.indexOf("Electric cars"))
        assertFalse("Roundabouts" in n)
        assertEquals("", ReleaseNotes.since(ReleaseNotes.parse(text), 1240, 1240))
        // (a long list isn't cut short any more)
        val long = "## 1.0.1300\n### New\n" + (1..300).joinToString("\n") { "- Change $it: something about number $it that takes up room" }
        assertTrue("Change 300:" in ReleaseNotes.since(ReleaseNotes.parse(long), 1240, 1300))
    }

    @Test fun shownOnceEvenWhenReworded() {
        val body = ReleaseNotes.since(ReleaseNotes.parse(text), 1000, 1240)
        val shown = ReleaseNotes.markShown(body, "")
        assertEquals("", ReleaseNotes.unseen(body, shown))
        assertEquals("", ReleaseNotes.unseen("### New\n- Dawn light: the map now keeps the soft light of the morning", shown))
        // the same headline over a different change is new
        val other = "### New\n- Electric cars: Settings shows what the app has learned about your car from its battery level"
        assertEquals(other, ReleaseNotes.unseen(other, shown))
        // a heading left empty goes, and a wrapped line goes with its change
        val rest = ReleaseNotes.unseen(body, ReleaseNotes.markShown("- Car parks: they show close in again", ""))
        assertFalse("Fixed" in rest.substringBefore("Improved")); assertFalse("and while driving" in rest)
    }

    @Test fun eachEditionReadsItsOwn() {
        val b = ReleaseNotes.parse(text)[1].body
        assertFalse("Lighter app" in ReleaseNotes.forEdition(b, play = true))
        assertTrue("Lighter app" in ReleaseNotes.forEdition(b, play = false))
        assertEquals("### New\n- A: Horizon Maps is quick", ReleaseNotes.forEdition("### New\n- A: Horizon Nav is quick", play = true))
        assertEquals("", ReleaseNotes.forEdition("### Improved\n- More private on Google Play: x", play = false))
    }

    /** The changelog as it is now: what's about Plus or Google Play stays off the GitHub card, and what's about GitHub off the Play one. */
    @Test fun theChangesToComeAreSortedByEdition() {
        val file = listOf("CHANGELOG.md", "../CHANGELOG.md").map { java.io.File(it) }.first { it.exists() }
        val next = file.readText().substringAfter("## Unreleased").substringBefore("\n## ")
        val heads = { play: Boolean -> ReleaseNotes.forEdition(next, play).lines().filter { it.startsWith("- ") }.map { it.substringBefore(": ") } }
        assertTrue(ReleaseNotes.forEdition(next, false).lines().filter { "Horizon Maps Plus" in it }.toString(), "Horizon Maps Plus" !in ReleaseNotes.forEdition(next, false))
        assertTrue(heads(false).none { "Google Play" in it }); assertTrue(heads(true).none { "GitHub" in it })
    }

    @Test fun repeatedChangeIsListedOnce() {
        assertEquals("### New\n- A: one", ReleaseNotes.unseen("### New\n- A: one\n\n### New\n- A: one", ""))
    }
}
