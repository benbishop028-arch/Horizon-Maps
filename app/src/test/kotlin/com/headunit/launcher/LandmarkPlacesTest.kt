package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LandmarkPlacesTest {
    private val asked = ArrayList<String>()
    private fun places(get: (String) -> String) = LandmarkStore.Places(listOf("a/", "b/")) { asked += it; get(it).toByteArray() }

    @Test fun usesTheSecondCopyWhenTheFirstIsDownAndStaysWithIt() {
        val p = places { if (it.startsWith("a/")) throw java.io.IOException("down") else "ok" }
        assertEquals("ok", String(p.fetch("models/x"))); assertEquals("ok", String(p.fetch("models/y")))
        assertEquals(listOf("a/models/x", "b/models/x", "b/models/y"), asked)
    }

    @Test fun aMissingModelIsNotAskedForTwiceButAMissingManifestIs() {
        val p = places { if (it.startsWith("a/")) throw LandmarkStore.NotThere(404) else "ok" }
        assertThrows(LandmarkStore.NotThere::class.java) { p.fetch("models/x") }
        assertEquals(1, asked.size)
        assertEquals("ok", String(p.fetch("manifest.json"))); assertEquals(1, p.at)
    }

    @Test fun withNoSignalNothingChanges() {
        val p = places { throw java.io.IOException("no signal") }
        assertThrows(java.io.IOException::class.java) { p.fetch("models/x") }
        assertEquals(0, p.at)
    }
}
