package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Places on the map › Place icon size (#806, #813). */
class PoiIconSizeTest {
    @Test fun `normal is the pictures' own size, small and large scale them`() {
        fun big(s: String) = MapExtras.poiIconSize(s).getDouble(3)
        fun other(s: String) = MapExtras.poiIconSize(s).getDouble(4)
        assertEquals(1.0, big("normal"), 1e-9); assertEquals(1.0, other("normal"), 1e-9)
        assertEquals(20.0 / 30, big("small"), 1e-9); assertEquals(20.0 / 24, other("small"), 1e-9)
        assertTrue(big("large") > 1.2 && other("large") > 1.2)
        assertTrue(big("largest") > big("large") && other("largest") > other("large"))
    }

    @Test fun `every language has the words`() {
        val codes = "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" ")
        for (code in codes) assertEquals(code, setOf("Place icon size", "Small"), I18nIconSize.rows(code).filter { it.second.isNotBlank() }.map { it.first }.toSet())
    }
}
