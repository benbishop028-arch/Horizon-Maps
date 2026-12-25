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

    @Test fun `what Plus adds is only on Google Play, and in test builds`() {
        assertFalse(Plus.extras("github", active = false, tryout = false)); assertFalse(Plus.extras("github", active = true, tryout = false)); assertTrue(Plus.extras("github", active = false, tryout = true))
        assertTrue(Plus.extras("play", active = true, tryout = false)); assertFalse(Plus.extras("play", active = false, tryout = false)); assertFalse(Plus.extras("play", active = false, tryout = true))
    }

    @Test fun `none of it is in a published GitHub build`() {
        assertFalse(Plus.offered); assertFalse(Plus.free)
        val on = BuildConfig.TRYOUT
        for (x in listOf(RoadPieces.available, LiveChargers.offered, TripShare.offered, HorizonTraffic.offered)) assertEquals(on, x)
    }
}
