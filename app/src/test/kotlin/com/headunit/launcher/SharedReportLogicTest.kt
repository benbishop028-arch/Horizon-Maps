package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SharedReportLogicTest {
    private val now = 1_800_000_000L
    private val here = LL(50.9, -1.4)

    private fun rep(id: String, lat: Double, lon: Double, type: String = "hazard", sure: Boolean = false, expires: Long = now + 3600, heading: Int = -1) =
        SharedReport(id, type, lat, lon, heading, now - 60, now - 60, expires, 0, 0, sure, "user")

    @Test fun kindsAndTypesGoBothWays() {
        for (k in listOf("police", "accident", "hazard", "breakdown", "mobilecam", "traffic", "roadworks", "closed"))
            assertEquals(k, SharedReportLogic.kindOf(SharedReportLogic.typeOf(k)))
        assertEquals("broken_down", SharedReportLogic.typeOf("breakdown"))
        assertEquals("mobile_camera", SharedReportLogic.typeOf("mobilecam"))
    }

    @Test fun boxesSitOnTheServersGridAndNeverCoverACountry() {
        // a small view: one box on the grid
        val v = SharedReportLogic.boxesFor(doubleArrayOf(-1.43, 50.88, -1.37, 50.92), emptyList())
        assertEquals(1, v.size)
        assertEquals(-1.5, v[0][0], 1e-9); assertEquals(50.8, v[0][1], 1e-9)
        // zoomed right out: nothing for the view
        assertTrue(SharedReportLogic.boxesFor(doubleArrayOf(-6.0, 49.0, 2.0, 56.0), emptyList()).isEmpty())
        // a route north: a box every 0.1 degrees or so, capped
        val ahead = (0 until 200).map { LL(50.9 + it * 0.01, -1.4) }
        val b = SharedReportLogic.boxesFor(null, ahead, maxBoxes = 6)
        assertEquals(6, b.size)
        for (x in b) assertEquals(0.2, x[2] - x[0], 1e-9)
        // two phones a little apart ask for the very same box
        val a1 = SharedReportLogic.boxesFor(null, listOf(LL(50.91, -1.41)))[0]
        val a2 = SharedReportLogic.boxesFor(null, listOf(LL(50.93, -1.38)))[0]
        assertTrue(a1.contentEquals(a2))
    }

    @Test fun routeAheadSamplesOnlyAhead() {
        val pts = (0..100).map { LL(50.0 + it * 0.01, 0.0) }
        val cum = DoubleArray(pts.size) { it * 1113.2 }
        val a = SharedReportLogic.routeAhead(pts, cum, 20_000.0, ahead = 30_000.0, step = 3_000.0)
        assertTrue(a.isNotEmpty())
        assertTrue(a.first().lat >= 50.17)
        assertTrue(a.last().lat <= 50.46)
    }

    @Test fun mergeReplacesInsideFetchedBoxesAndKeepsTheRest() {
        val box = doubleArrayOf(-1.5, 50.8, -1.3, 51.0)
        val known = listOf(rep("a", 50.9, -1.4), rep("b", 52.0, 0.0), rep("old", 52.1, 0.0, expires = now - 1))
        val got = SharedReportLogic.merge(known, listOf(rep("c", 50.95, -1.35)), listOf(box), now, here)
        assertEquals(setOf("b", "c"), got.map { it.id }.toSet())
    }

    @Test fun votesChangeOrRemoveOneReport() {
        val l = listOf(rep("a", 50.9, -1.4), rep("b", 50.91, -1.4))
        assertEquals(listOf("b"), SharedReportLogic.replace(l, "a", null).map { it.id })
        assertTrue(SharedReportLogic.replace(l, "a", rep("a", 50.9, -1.4, sure = true))[0].sure)
    }

    @Test fun userAndCountryRulesSwitchTypesOff() {
        val rules = mapOf("CH" to setOf("police", "mobile_camera"))
        assertFalse(SharedReportLogic.allowed("police", emptySet(), rules, "ch"))
        assertTrue(SharedReportLogic.allowed("police", emptySet(), rules, "GB"))
        assertFalse(SharedReportLogic.allowed("mobile_camera", setOf("mobile_camera"), rules, "GB"))
        assertEquals(rules, SharedReportLogic.rulesFrom(SharedReportLogic.rulesText(rules)))
    }

    @Test fun nearbyReportsOfOneTypeAreGroupedAndYourOwnLeftOut() {
        val l = listOf(rep("a", 50.9001, -1.4), rep("b", 50.9002, -1.4001, sure = true), rep("c", 50.9002, -1.4001, type = "police"), rep("d", 50.95, -1.4))
        val m = SharedReportLogic.markers(l, here, now, { true })
        assertEquals(3, m.size)
        val hz = m.first { it.report.type == "hazard" && it.count == 2 }
        assertEquals("b", hz.report.id)    // the confirmed one stands for the group
        val own = SharedReportLogic.markers(l, here, now, { true }, own = listOf("police" to LL(50.9002, -1.4001)))
        assertTrue(own.none { it.report.type == "police" })
    }

    @Test fun theMarkBesideAnIconIsATickOrACount() {
        assertEquals(0, SharedReportLogic.badge(1, false))
        assertEquals(1, SharedReportLogic.badge(1, true))
        assertEquals(3, SharedReportLogic.badge(3, false))
        assertEquals(10, SharedReportLogic.badge(42, true))
    }

    @Test fun warnsOnlyAboutReportsAheadAndGoingYourWay() {
        val north = rep("n", 50.903, -1.4)               // ~330 m north
        val behind = rep("s", 50.897, -1.4)
        val otherWay = rep("o", 50.9031, -1.4, heading = 180)
        assertEquals("n", SharedReportLogic.ahead(listOf(north, behind), here, 0.0) { false }?.id)
        assertNull(SharedReportLogic.ahead(listOf(behind), here, 0.0) { false })
        assertNull(SharedReportLogic.ahead(listOf(otherWay), here, 0.0) { false })
        assertNull(SharedReportLogic.ahead(listOf(north), here, 0.0) { it.id == "n" })
    }

    @Test fun theFileOnTheDeviceRoundTripsAndDropsExpired() {
        val l = listOf(rep("a", 50.9, -1.4, heading = 90, sure = true), rep("b", 50.0, 1.0, expires = now - 5))
        val back = SharedReportLogic.decode(SharedReportLogic.encode(l), now)
        assertEquals(1, back.size)
        assertEquals(90, back[0].heading); assertTrue(back[0].sure); assertEquals(50.9, back[0].lat, 1e-9)
        assertTrue(SharedReportLogic.decode("garbage", now).isEmpty())
    }

    /** A few thousand reports round you: grouping, capping and the nearby list stay quick, and the markers are capped. */
    @Test fun fiveThousandReportsAreQuickAndCapped() {
        val rnd = Random(1)
        val types = listOf("police", "accident", "hazard", "broken_down", "mobile_camera", "traffic_jam")
        val l = (0 until 5000).map { rep("r$it", 50.9 + (rnd.nextDouble() - 0.5) * 0.5, -1.4 + (rnd.nextDouble() - 0.5) * 0.8, types[it % types.size], sure = it % 3 == 0) }
        // (warm up, as the app's would be after its first minute)
        repeat(3) { SharedReportLogic.markers(l, here, now, { true }); SharedReportLogic.near(l, here, now, { true }) }
        val t0 = System.nanoTime()
        val m = SharedReportLogic.markers(l, here, now, { true })
        val t1 = System.nanoTime()
        val n = SharedReportLogic.near(l, here, now, { true })
        val t2 = System.nanoTime()
        var a: SharedReport? = null
        repeat(100) { a = SharedReportLogic.ahead(n, here, 0.0) { false } }
        val t3 = System.nanoTime()
        val enc = SharedReportLogic.encode(l)
        val t4 = System.nanoTime()
        val dec = SharedReportLogic.decode(enc, now)
        val t5 = System.nanoTime()
        println("5000 reports: markers ${(t1 - t0) / 1e6} ms, nearby ${(t2 - t1) / 1e6} ms, warning check ${(t3 - t2) / 1e8} ms each, " +
            "file ${enc.length / 1024} KB written in ${(t4 - t3) / 1e6} ms, read in ${(t5 - t4) / 1e6} ms; ${m.size} markers, ${n.size} nearby")
        assertTrue(m.size <= 120)
        assertTrue(n.size <= 300)
        assertEquals(5000, dec.size)
        assertNotNull(m.firstOrNull())
        assertTrue("markers took ${(t1 - t0) / 1e6} ms", (t1 - t0) < 200_000_000L)
        a.hashCode()
    }

    @Test fun looksEveryMinuteOrSo() {
        org.junit.Assert.assertEquals(60_000L, SharedReportLogic.refreshEvery(30.0, false))
        org.junit.Assert.assertEquals(60_000L, SharedReportLogic.refreshEvery(0.0, true))
        org.junit.Assert.assertEquals(90_000L, SharedReportLogic.refreshEvery(0.0, false))
    }

    @Test fun triesAgainOnlyWhenItCouldWork() {
        for (c in listOf(0, 401, 500, 503)) org.junit.Assert.assertTrue("$c", SharedReportLogic.sendAgain(c))
        for (c in listOf(200, 201, 400, 403, 429)) org.junit.Assert.assertFalse("$c", SharedReportLogic.sendAgain(c))
    }

    @Test fun remembersWhichReportsWereSent() {
        var t = ""
        for (i in 1..40) t = SharedReportLogic.noteSent(t, "police,$i", "id$i")
        org.junit.Assert.assertEquals("id40", SharedReportLogic.sentId(t, "police,40"))
        org.junit.Assert.assertEquals("", SharedReportLogic.sentId(t, "police,4"))
        org.junit.Assert.assertEquals("", SharedReportLogic.sentId(t, "hazard,40"))
        org.junit.Assert.assertEquals(30, t.split(';').size)
    }

    @Test fun thePartnerQuestionIsAskedOnceAndNeverWhileDriving() {
        fun ask(sends: Boolean = true, sharing: String = "yes", partner: String = "", route: Boolean = false, speed: Double = 0.0) = SharedReportLogic.askPartner(sends, sharing, partner, route, speed)
        assertTrue(ask())
        assertFalse(ask(sends = false)); assertFalse(ask(sharing = "")); assertFalse(ask(sharing = "no"))
        assertFalse(ask(partner = "yes")); assertFalse(ask(partner = "no")); assertFalse(ask(route = true)); assertFalse(ask(speed = 3.0))
        assertEquals("", SharedReportLogic.partnerText(false, false)); assertEquals("send", SharedReportLogic.partnerText(false, true)); assertEquals("get,send", SharedReportLogic.partnerText(true, true))
    }

    @Test fun camerasFromPusulaMapsCanBeFixedOnes() {
        fun cam(source: String, lat: Double = 51.0) = SharedReport("a", "mobile_camera", lat, -1.0, -1, 0, 0, 100, 0, 0, true, source)
        val known = listOf(LL(51.0012, -1.0))   // about 130 m on
        assertTrue(SharedReportLogic.anyCamera(cam("pusula"))); assertFalse(SharedReportLogic.anyCamera(cam("user")))
        assertTrue(SharedReportLogic.knownCamera(cam("pusula"), known))
        assertFalse(SharedReportLogic.knownCamera(cam("pusula", 50.99), known))
        assertFalse(SharedReportLogic.knownCamera(cam("pusula"), emptyList()))
        // (a mobile camera reported in Horizon always shows, wherever it is)
        assertFalse(SharedReportLogic.knownCamera(cam("user"), known))
    }

    @Test fun reportsWhereTheMapIsLookedAtAreDrawnToo() {
        val t = 1_800_000_000L; val me = LL(50.9, -1.4); val there = LL(41.0, 29.0)
        fun r(id: String, at: LL) = SharedReport(id, "hazard", at.lat, at.lon, -1, t - 60, t - 60, t + 3600, 0, 0, false, "pusula")
        val l = listOf(r("near", me), r("far", there), r("elsewhere", LL(48.0, 2.0)))
        val view = doubleArrayOf(28.9, 40.9, 29.1, 41.1)
        val look = SharedReportLogic.lookingAt(view, me)
        assertEquals(listOf("near", "far"), SharedReportLogic.markersAt(l, me, look, t, { true }).map { it.report.id })
        assertEquals(listOf("near"), SharedReportLogic.markersAt(l, me, null, t, { true }).map { it.report.id })
        // (following yourself, zoomed right out, or no map: nothing more)
        assertEquals(null, SharedReportLogic.lookingAt(doubleArrayOf(-1.5, 50.8, -1.3, 51.0), me))
        assertEquals(null, SharedReportLogic.lookingAt(doubleArrayOf(20.0, 35.0, 35.0, 45.0), me))
        assertEquals(null, SharedReportLogic.lookingAt(null, me))
        // (the two areas overlapping: each report once)
        val close = LL(51.05, -1.4)
        val both = SharedReportLogic.markersAt(listOf(r("a", LL(51.0, -1.4)), r("b", LL(51.25, -1.4))), me, close, t, { true }).map { it.report.id }
        assertEquals(listOf("a", "b"), both)
    }
}
