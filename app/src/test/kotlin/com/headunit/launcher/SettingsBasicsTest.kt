package com.headunit.launcher

import com.headunit.launcher.ui.MorePage
import com.headunit.launcher.ui.basicSettings
import com.headunit.launcher.ui.settingsIndex
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SettingsBasicsTest {
    @Test fun everyBasicIsARealSettingOnItsPage() {
        val screens = File("src/main/kotlin/com/headunit/launcher/ui").listFiles()!!.filter { it.name != "SettingsBasics.kt" && it.name != "SettingsIndex.kt" }.joinToString("\n") { it.readText() }
        val index = settingsIndex.groupBy { it.section }.mapValues { e -> e.value.map { it.title }.toSet() }
        for (p in 0..20) for (b in basicSettings(p, fuelKeys = true).orEmpty()) assertTrue("$p $b", screens.contains("L.t(\"$b\")"))
        // most of what a page has waits under More settings
        for (p in 0..20) basicSettings(p)?.let { b -> val shown = b.count { it in index[p].orEmpty() }; assertTrue("$p", shown >= 3 && index[p]!!.size - shown >= 4) }
        for (p in listOf(12, 15, 16, 17, 18)) assertNull(basicSettings(p))
    }

    @Test fun eachSettingIsInOneOfTheTwoParts() {
        val a = MorePage(setOf("Volume"), rest = false); val b = a.other()
        assertTrue(a.has("Volume", false)); assertFalse(b.has("Volume", true))
        assertFalse(a.has("Glow", false)); assertTrue(b.has("Glow", false))
        // changed before the page opened: with the basics. Changed while it's open: it stays where it is
        assertTrue(a.has("Beam", true)); assertFalse(b.has("Beam", true)); assertFalse(a.has("Glow", true)); assertTrue(b.has("Glow", true))
        a.away("Glow"); a.away("Glow"); a.away("Trips", 3); b.away("Beam"); assertEquals(4, a.more)
    }
}
