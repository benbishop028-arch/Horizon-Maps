package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

/** The card for a roadworks or closure sign tapped on the map. */
class SignCardTest {
    private val zone = "Europe/London"
    private fun at(t: String) = LocalDateTime.parse(t).atZone(ZoneId.of(zone)).toEpochSecond()
    private fun until(to: Long, now: String = "2026-12-30T14:00", hm: String = "HH:mm") =
        SignWords.until(to, at(now) * 1000, hm, Locale.UK, "d MMM", "d MMM yyyy", TimeZone.getTimeZone(zone))

    @Test fun `near ends have a time and later ones a date`() {
        assertEquals("Until 18:00 today", until(at("2026-12-30T18:00")))
        assertEquals("Until 06:00 tomorrow", until(at("2026-12-31T06:00")))
        assertEquals("Until Sunday, 18:00", until(at("2027-01-03T18:00")))
        // (a week from now has the same name as today, so it is a date)
        assertEquals("Until 6 Jan", until(at("2027-01-06T18:00")))
        assertEquals("Until 18 Jan", until(at("2027-01-18T18:00")))
        assertEquals("Until 18 Jan 2028", until(at("2028-01-18T18:00")))
    }
    @Test fun `one that ends at midnight has the day before as its last`() = assertEquals("Until 17 Jan", until(at("2027-01-18T00:00")))
    @Test fun `the clocks changing doesn't move the day`() {
        assertEquals("Until 01:30 tomorrow", until(at("2027-03-29T01:30"), "2027-03-28T00:10"))
        assertEquals("Until 23:30 today", until(at("2027-10-31T23:30"), "2027-10-31T00:10"))
    }
    @Test fun `no line when the end isn't known, is over or is a made-up date`() {
        assertEquals("", until(0)); assertEquals("", until(at("2026-12-30T13:00"))); assertEquals("", until(at("2099-12-31T00:00"))); assertEquals("", until(Long.MAX_VALUE / 1000))
    }
    @Test fun `the length is from end to end, in pieces and both ways too`() {
        val a = LL(51.0, -1.0); val b = LL(51.003, -1.0); val c = LL(51.006, -1.0)
        for (l in listOf(listOf(a, b, c), listOf(b, c, a, b), listOf(b, a, c, b, a, b, b, c))) assertEquals(Geo.dist(a, c), SignWords.span(l), 1.0)
        assertEquals(0.0, SignWords.span(emptyList()), 0.0); assertEquals(0.0, SignWords.span(listOf(a)), 0.0)
    }
    @Test fun `HERE's end comes with it`() {
        HereTraffic.hold(emptyMap(), mapOf(HereTraffic.key(13, 1, 1) to listOf(HereTraffic.Event("a", "roadClosed", listOf(LL(51.0, -1.0), LL(51.001, -1.0)), 0, 5000))))
        assertEquals(listOf(5000L), HereTraffic.events(-1.1, 50.9, -0.9, 51.1, now = 1000).map { it.until })
        HereTraffic.hold(emptyMap())
    }
    @Test fun `its words are in every language`() {
        for (c in L.auditSnapshot().keys - "en") { val r = I18nSignCard.rows(c); assertEquals(c, 4, r.size); assertTrue(c, r.all { "{0}" in it.second && it.second != it.first }) }
    }
}
