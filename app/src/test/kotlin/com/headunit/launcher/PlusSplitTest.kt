package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlusSplitTest {
    private val codes = ("nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq").split(" ")

    @Test fun `what Plus adds is said in every language`() {
        for (c in codes) { val r = I18nPlusSplit.rows(c); assertEquals(c, 9, r.size); assertTrue(c, r.all { it.second.isNotBlank() && it.second != it.first }) }
        assertTrue(I18nPlusSplit.rows("en").isEmpty())
    }

    @Test fun `the GitHub edition plans from the small road files with no subscription`() {
        assertFalse(Plus.offered); assertFalse(Plus.free)
        val was = RoadPieces.base; RoadPieces.base = "https://example.invalid"
        try { assertTrue(RoadPieces.available) } finally { RoadPieces.base = was }
    }
}
