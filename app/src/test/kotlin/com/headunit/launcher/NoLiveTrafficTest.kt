package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The trip card's "No signal": only with no connection, and only for routes from the device's own roads. */
class NoLiveTrafficTest {
    private fun route() = Route(listOf(LL(51.0, 0.0), LL(51.1, 0.0)), doubleArrayOf(0.0, 11000.0), emptyList(), 11000.0, 600.0, 0.0)

    @Test fun `an ordinary route never says it`() { assertFalse(route().noLive); assertFalse(EtaInfo("14:32", 1.0, 1.0, 0).noLive) }

    @Test fun `the usual-times copy still knows`() {
        assertTrue(route().also { it.noLive = true }.withTime(700.0).noLive)
        assertFalse(route().withTime(700.0).noLive)
    }

    @Test fun `it takes ten seconds with no connection, and goes as soon as there is one`() {
        val s = SignalGone(); var asked = 0; fun at(t: Long, on: Boolean) = s.now(t) { asked++; on }
        assertFalse(at(0, true)); assertFalse(at(5000, false)); assertFalse(at(10_000, true)); assertFalse(at(15_000, false)); assertFalse(at(20_000, false)); assertTrue(at(25_000, false))
        assertTrue(at(26_000, true)); assertFalse(at(30_000, true)); assertEquals(7, asked)
    }

    @Test fun `every language has the words, short enough for the card`() {
        for (code in I18nBumpsCodes) assertEquals(code, 1, I18nNoLive.rows(code).count { it.first == "No signal" && it.second.length in 2..20 })
    }

    private val I18nBumpsCodes = "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" ")
}
