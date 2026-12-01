package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** US prices: GasBuddy's answer read into stations, kept in cents a litre like the other countries and shown in dollars a gallon. */
class UsFuelPriceTest {
    private val atlanta = LL(33.74900, -84.38800)
    private val macon = LL(32.84070, -83.63240)

    private fun row(lat: Double, lng: Double, extra: String = "") =
        """{"has_price":true,"country_code":"US","unit":"USD/gallon","lat":$lat,"lng":$lng,"name":"Texaco","street":"535 Lee St SW","city":"Atlanta","price_credit":3.79,"price_cash":3.69,"search_location":"33.74900,-84.38800"$extra}"""

    @Test fun dollarsAGallonRoundTrip() {
        val centsALitre = 3.29 * 100.0 / UsFuel.LITRES_PER_GALLON
        assertEquals("$3.29", fmtFuelPrice(centsALitre, "$"))
    }

    @Test fun otherUnitsUnchanged() {
        assertEquals("139.9p", fmtFuelPrice(139.9, "p"))
        assertEquals("€1.789", fmtFuelPrice(178.9, "€"))
        assertEquals("189.9c", fmtFuelPrice(189.9, "c"))
    }

    @Test fun usUnitAndFuels() {
        assertEquals("$", EuFuel.unit("us"))
        assertTrue(EuFuel.hasFuel("US", "E10"))
        assertFalse(EuFuel.hasFuel("US", "LPG"))
    }

    @Test fun gradesMatchTheAppsFuels() {
        assertEquals("regular", UsFuel.grade("E10"))
        assertEquals("premium", UsFuel.grade("E5"))
        assertEquals("diesel", UsFuel.grade("B7"))
        assertEquals("e85", UsFuel.grade("E85"))
        assertNull(UsFuel.grade("LPG"))
        assertNull(UsFuel.grade("EV"))
    }

    @Test fun nearbySpotsShareAnAnswerAndFarOnesDont() {
        // about 100 m apart: the same kept answer
        assertEquals(UsFuel.spotKey(LL(33.7490, -84.3880), "E10"), UsFuel.spotKey(LL(33.7499, -84.3885), "E10"))
        // about 10 km apart, or another fuel: asked again
        assertNotEquals(UsFuel.spotKey(atlanta, "E10"), UsFuel.spotKey(LL(33.8390, -84.3880), "E10"))
        assertNotEquals(UsFuel.spotKey(atlanta, "E10"), UsFuel.spotKey(atlanta, "B7"))
    }

    @Test fun rowBecomesAStationInCentsALitre() {
        val got = UsFuel.parse("[${row(33.7401, -84.4012)}]", listOf(atlanta))!!.stations
        val s = got.getValue(UsFuel.coord(atlanta)).single()
        assertEquals("Texaco", s.name)
        assertEquals("535 Lee St SW, Atlanta", s.sub)
        // the card price is used first
        assertEquals("$3.79", fmtFuelPrice(s.cents, "$"))
    }

    @Test fun cashPriceWhenThereIsNoCardPrice() {
        val got = UsFuel.parse("[${row(33.7401, -84.4012, ",\"price_credit\":null")}]".replace("\"price_credit\":3.79,", ""), listOf(atlanta))!!.stations
        assertEquals("$3.69", fmtFuelPrice(got.values.single().single().cents, "$"))
    }

    @Test fun unpricedCanadianAndBrokenRowsAreLeftOut() {
        val rows = listOf(
            row(33.74, -84.40).replace("\"has_price\":true", "\"has_price\":false"),
            row(43.65, -79.38).replace("\"country_code\":\"US\"", "\"country_code\":\"CA\""),
            row(33.74, -84.40).replace("\"unit\":\"USD/gallon\"", "\"unit\":\"CAD-cent/liter\""),
            row(33.74, -84.40).replace("\"price_credit\":3.79", "\"price_credit\":99").replace("\"price_cash\":3.69", "\"price_cash\":99"),
            """{"has_price":true,"country_code":"US","name":"No position","price_credit":3.5}""",
            "42"
        )
        val got = UsFuel.parse(rows.joinToString(",", "[", "]"), listOf(atlanta))!!
        assertTrue(got.stations.values.flatten().isEmpty())
    }

    @Test fun missingNameUsesTheBrandNotTheWordNull() {
        val got = UsFuel.parse("[${row(33.74, -84.40).replace("\"name\":\"Texaco\"", "\"name\":null,\"brand\":\"Shell\"")}]", listOf(atlanta))!!.stations
        assertEquals("Shell", got.values.single().single().name)
    }

    @Test fun rowsGoToTheSpotThatFoundThem() {
        val spots = listOf(atlanta, macon)
        // one echoes its spot exactly; one echoes it written differently, so it goes to the nearest spot asked about
        val nearMacon = row(32.8301, -83.6400).replace("\"search_location\":\"33.74900,-84.38800\"", "\"search_location\":\"Macon, GA\"")
        val got = UsFuel.parse("[${row(33.7401, -84.4012)},$nearMacon]", spots)!!.stations
        assertEquals(1, got.getValue(UsFuel.coord(atlanta)).size)
        assertEquals(1, got.getValue(UsFuel.coord(macon)).size)
    }

    @Test fun chargedRowsWithoutThisFuelsPriceStillCountAsPaidFor() {
        // a station with a recent regular price but none for E85: GasBuddy charges for it, but there's nothing to show
        val noE85 = row(33.7401, -84.4012).replace("\"price_credit\":3.79", "\"price_credit\":null").replace("\"price_cash\":3.69", "\"price_cash\":null")
        val got = UsFuel.parse("[$noE85]", listOf(atlanta, macon))!!
        assertTrue(got.stations.isEmpty())
        // Atlanta was paid for, so it's kept (no paying again); Macon got no rows at all, so it's asked about again next time
        assertEquals(setOf(UsFuel.coord(atlanta)), got.charged)
    }

    @Test fun notAListIsAFailure() {
        assertNull(UsFuel.parse("{\"error\":{\"type\":\"run-timeout-exceeded\"}}", listOf(atlanta)))
        assertNull(UsFuel.parse("[]", emptyList()))
    }

    /** Runs [serve] for each connection to a local server, points the lookup at it, and gives back how long near() took (ms). */
    private fun timeAgainst(spot: LL, serve: (java.net.Socket) -> Unit): Long {
        val server = java.net.ServerSocket(0)
        val open = java.util.concurrent.CopyOnWriteArrayList<java.net.Socket>()
        val requests = java.util.concurrent.CopyOnWriteArrayList<String>()
        Thread {
            try {
                while (true) {
                    val s = server.accept(); open += s
                    Thread {
                        try {
                            // the request line ("POST /run?timeout=…"), read byte by byte so the rest stays for serve()
                            val line = StringBuilder(); val inp = s.getInputStream()
                            while (true) { val b = inp.read(); if (b < 0 || b == '\n'.code) break; line.append(b.toChar()) }
                            requests += line.toString().trim()
                            serve(s)
                        } catch (e: Exception) { }
                    }.apply { isDaemon = true }.start()
                }
            } catch (e: Exception) { }
        }.apply { isDaemon = true }.start()
        val was = UsFuel.endpoint
        try {
            UsFuel.endpoint = "http://127.0.0.1:${server.localPort}/run"
            val t0 = System.nanoTime()
            assertTrue(UsFuel.near("test-token", listOf(spot), "E10").isEmpty())
            val ms = (System.nanoTime() - t0) / 1_000_000
            // (the request really reached the server: the time was spent waiting on its answer, not skipped)
            assertTrue("no request reached the server: $requests", requests.any { it.startsWith("POST /run?timeout=") })
            return ms
        } finally { UsFuel.endpoint = was; server.close(); open.forEach { try { it.close() } catch (e: Exception) { } } }
    }

    @Test fun givesUpOnTimeWhenApifyNeverAnswers() {
        val ms = timeAgainst(LL(30.0, -90.0)) { s -> s.getInputStream().readBytes() }
        assertTrue("took $ms ms", ms < UsFuel.DEADLINE_MS + 1_500)
    }

    @Test fun givesUpOnTimeWhenTheAnswerTricklesForever() {
        val ms = timeAgainst(LL(31.0, -91.0)) { s ->
            val o = s.getOutputStream()
            o.write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nTransfer-Encoding: chunked\r\n\r\n1\r\n[\r\n".toByteArray()); o.flush()
            while (true) { Thread.sleep(500); o.write("1\r\n \r\n".toByteArray()); o.flush() }
        }
        assertTrue("took $ms ms", ms < UsFuel.DEADLINE_MS + 1_500)
    }

    @Test fun aLateAnswerIsKeptForTheNextSearch() {
        val spot = LL(32.0, -92.0)
        val body = "[" + row(32.001, -92.001).replace("33.74900,-84.38800", UsFuel.coord(spot)) + "]"
        val server = java.net.ServerSocket(0)
        Thread {
            try {
                server.accept().use { s ->
                    Thread.sleep(UsFuel.DEADLINE_MS + 2_000)
                    val bytes = body.toByteArray()
                    s.getOutputStream().apply {
                        write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes); flush()
                    }
                    Thread.sleep(500)
                }
            } catch (e: Exception) { }
        }.apply { isDaemon = true }.start()
        val was = UsFuel.endpoint
        try {
            UsFuel.endpoint = "http://127.0.0.1:${server.localPort}/run"
            var t0 = System.nanoTime()
            assertTrue(UsFuel.near("test-token", listOf(spot), "E10").isEmpty())
            val first = (System.nanoTime() - t0) / 1_000_000
            assertTrue("first search took $first ms", first < UsFuel.DEADLINE_MS + 1_500)
            Thread.sleep(4_000)
            t0 = System.nanoTime()
            val got = UsFuel.near("test-token", listOf(spot), "E10")
            val second = (System.nanoTime() - t0) / 1_000_000
            assertEquals(1, got.size)
            assertTrue("second search took $second ms", second < 1_000)
        } finally { UsFuel.endpoint = was; server.close() }
    }

    @Test fun apifyTokenKeyIsStable() {
        assertEquals("apifytoken", PreferenceKeys.APIFY_TOKEN)
    }

    @Test fun pastedKeysStayOutOfBackupsUnlessAskedFor() {
        for (k in listOf(PreferenceKeys.APIFY_TOKEN, PreferenceKeys.TANKERKOENIG_KEY, PreferenceKeys.NSW_FUEL_KEY, PreferenceKeys.NSW_FUEL_SECRET,
                PreferenceKeys.API_KEY, PreferenceKeys.MAPBOX_TOKEN, PreferenceKeys.GOOGLE_API_KEY, PreferenceKeys.METOFFICE_KEY))
            assertTrue(k, k in PreferenceKeys.SECRETS)
    }
}
