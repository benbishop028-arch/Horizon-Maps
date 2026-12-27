package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class BordersTest {
    private val tx = Borders.parse("US-TX|Texas|Texas")!!; private val ok = Borders.parse("US-OK|Oklahoma|Oklahoma")!!; private val jp = Borders.parse("JP-40|福岡県|Fukuoka Prefecture")!!

    @Test fun saidOnceYouAreReallyThere() {
        val c = Borders.Crossings(); val h = Borders.AGAIN_MS
        assertNull(c.next(tx, 0)); assertNull(c.next(tx, 1))
        // one stray look over the border isn't a crossing
        assertNull(c.next(ok, 2)); assertNull(c.next(tx, 3)); assertNull(c.next(ok, 4))
        assertSame(ok, c.next(ok, 5)); assertEquals("US-OK", c.now)
        // and back again soon isn't said, but the next day is
        assertNull(c.next(tx, 6)); assertNull(c.next(tx, 7)); assertEquals("US-TX", c.now)
        assertNull(c.next(ok, h * 24)); assertSame(ok, c.next(ok, h * 24 + 1))
    }

    @Test fun namesAndLetters() {
        assertEquals("TX", tx.letters); assertEquals("", jp.letters); assertEquals("US", tx.country)
        assertEquals(listOf("福岡県", "福岡県", "Fukuoka Prefecture", "Fukuoka Prefecture"), listOf("ja", "zh", "en", "ru").map { jp.name(it) })
        assertEquals("Bayern", Borders.parse("DE-BY|Bayern|Bavaria")!!.name("en"))
        val si = Borders.parse("SI||")!!; assertEquals("SI", si.country); assertEquals("", si.letters)
        assertTrue(tx.sameCountry("US-OK")); assertFalse(tx.sameCountry("MX-TAM")); assertNull(Borders.parse(""))
        assertEquals("the United States", Borders.the(Borders.country("US", Locale.UK))); assertEquals("Texas", Borders.the("Texas")); assertEquals("the Northern Territory", Borders.the("Northern Territory"))
        assertEquals("Frankreich", Borders.country("FR", Locale.GERMAN))
    }

    @Test fun limitsOnOneLine() {
        fun l(c: String) = BorderDrivingInfo.forCountry(c)!!.let { it.shortLimits() to it.shortEmergency() }
        assertEquals("50 / 80–90 / 130 km/h" to "112", l("FR")); assertEquals("50 / 100 / – km/h" to "112", l("DE")); assertEquals("30–50 / 60–80 / 100 km/h" to "112", l("NL"))
        assertEquals("30 / 60 / 70 mph" to "999", l("GB")); assertEquals("" to "911", l("US")); assertEquals("" to "", l("EG"))
        // (never words left in it, which wouldn't be translated)
        for (c in Locale.getISOCountries()) assertTrue(c, l(c).first.removeSuffix(" km/h").removeSuffix(" mph").none { it.isLetter() })
    }
}
