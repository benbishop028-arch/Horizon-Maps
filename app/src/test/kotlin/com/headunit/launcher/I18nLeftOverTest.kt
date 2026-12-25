package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nLeftOverTest {
    private val codes = "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" ")

    @Test fun everyLanguageHasEveryPhrase() {
        for (c in codes) {
            val rows = I18nLeftOver.rows(c)
            assertEquals(c, 90, rows.size)
            for ((en, tr) in rows) assertTrue("$c: $en", tr.isNotBlank())
        }
        assertTrue(I18nLeftOver.rows("en").isEmpty())
    }

    @Test fun theFiguresKeepTheirPlace() {
        val slot = Regex("\\{\\d\\}")
        for (c in codes) for ((en, tr) in I18nLeftOver.rows(c))
            assertEquals("$c: $en", slot.findAll(en).map { it.value }.toList(), slot.findAll(tr).map { it.value }.toList())
    }
}
