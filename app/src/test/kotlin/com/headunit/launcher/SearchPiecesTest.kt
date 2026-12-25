package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchPiecesTest {
    private val ix = SearchPieces.parseIndex("""{"format":1,"region":"x","built":"2026-12-21","step":0.05,"main":[1,2],"pieces":[[1018,-30,2,700,600],[1018,-28,2,5,0],[1030,-3,1,900,900]]}""")

    @Test fun theSquareYoureInComesFirst() {
        // Southampton's middle, then the square next door, and never London
        val l = SearchPieces.near(ix, LL(50.9105, -1.4049), 3.0, 4)
        assertEquals(listOf("1018_-30_2", "1018_-28_2"), l.map { it.name })
        // further from the edge, only its own
        assertEquals(listOf("1018_-30_2"), SearchPieces.near(ix, LL(50.95, -1.46), 3.0, 4).map { it.name })
        assertFalse(ix.pieces[1].has("open")); assertTrue(ix.pieces[1].has("osm"))
    }

    @Test fun anOddListIsRefused() {
        assertThrows(Exception::class.java) { SearchPieces.parseIndex("""{"format":2,"built":"2026-12-21","step":0.05,"pieces":[]}""") }
        assertThrows(Exception::class.java) { SearchPieces.parseIndex("""{"format":1,"built":"../x","step":0.05,"pieces":[]}""") }
    }

    @Test fun aTownAtTheEndIsTriedLongestFirst() {
        val s = SearchPieces.splits(SearchQuery.words("Oxford Street, London"))
        assertEquals(listOf("london"), s.last().second); assertEquals(listOf("oxford", "street"), s.last().first)
        // "Oxford Street" on its own isn't a street called Oxford in a town called Street
        assertTrue(SearchPieces.splits(SearchQuery.words("Oxford Street")).isEmpty())
        assertTrue(SearchPieces.splits(listOf("leeds")).isEmpty())
    }

    @Test fun aPostcodeAtTheEndGivesItsDistrict() {
        assertEquals(listOf("10", "downing", "street") to "sw1a", SearchPieces.district(SearchQuery.words("10 Downing Street SW1A 2AA")))
        assertEquals(listOf("high", "street") to "so17", SearchPieces.district(SearchQuery.words("high street so17")))
        assertNull(SearchPieces.district(SearchQuery.words("so17 1bj")))
        assertNull(SearchPieces.district(SearchQuery.words("high street leeds")))
    }

    @Test fun onlyWhereThereArePieces() {
        val was = SearchPieces.base; SearchPieces.base = "https://example.invalid"
        try {
            // (not known until the list of areas is read)
            SearchPieces.useAreas(null); assertTrue(SearchPieces.offered(LL(48.8, 2.3)))
            SearchPieces.useAreas(PieceAreas.britain())
            assertTrue(SearchPieces.offered(LL(50.9, -1.4))); assertFalse(SearchPieces.offered(LL(48.8, 2.3))); assertFalse(SearchPieces.offered(null))
        } finally { SearchPieces.base = was; SearchPieces.useAreas(null) }
    }

    @Test fun bothSidesOfABorder() {
        // France up to 7 degrees east, Germany from 7: Strasbourg's square is in both, Paris only in one
        val a = PieceAreas.parse("""{"format":1,"areas":[{"id":"pack-france","cc":"FR","cells":[[49862,1],[49866,1]]},{"id":"pack-germany","cc":"DE","cells":[[49867,1]]}],"groups":{"US":"2027-01-01"}}""")
        assertEquals(49867, PieceAreas.cell(48.58, 7.75))
        assertEquals(listOf("pack-germany", "pack-france"), SearchPieces.around(a, LL(48.58, 7.75), "de").map { it.id })
        assertEquals(listOf("pack-france"), SearchPieces.around(a, LL(48.85, 2.35), "DE").map { it.id })
        assertTrue(SearchPieces.around(a, LL(40.0, -3.7), "").isEmpty()); assertEquals("2027-01-01", a.groups["US"])
        assertEquals(2, SearchPieces.inBoxes(a, listOf(NearFiles.box(LL(48.5, 6.99), 3000.0))).size)
        for (bad in listOf("""{"format":2,"areas":[]}""", """{"format":1,"areas":[{"id":"../x","cc":"","cells":[]}]}""", """{"format":1,"areas":[{"id":"ab","cells":[[1,900]]}]}"""))
            assertThrows(Exception::class.java) { PieceAreas.parse(bad) }
    }

    @Test fun theFirstPartOfAWholePostcode() {
        for ((typed, want) in listOf("SW1A 2AA" to "sw1a", "so171bj" to "so17", "1012 AB" to "1012", "M5V 3L9" to "m5v", "D02 X285" to "d02", "75001" to null, "leeds" to null, "10 high street" to null))
            assertEquals(typed, want, SearchPieces.firstPart(SearchQuery.words(typed)))
    }

    @Test fun fuelAndParkingSquares() {
        val n = SearchPieces.parseIndex("""{"format":1,"built":"2026-12-24","step":0.05,"pieces":[],"near":[[1010,-30,885],[1020,-30,618],[1010,-20,5]]}""")
        assertEquals(listOf(1010 to -30), SearchPieces.nearSquares(n, listOf(NearFiles.box(LL(50.91, -1.40), 6000.0))))
        // over the line at 51 degrees: both, and never one the list hasn't got
        assertEquals(listOf(1010 to -30, 1020 to -30), SearchPieces.nearSquares(n, listOf(NearFiles.box(LL(50.99, -1.40), 6000.0))))
        assertTrue(SearchPieces.nearSquares(ix, listOf(NearFiles.box(LL(50.99, -1.40), 6000.0))).isEmpty())
    }

    @Test fun placesNearTheRouteLine() {
        val line = (0..12).map { LL(50.9 + it * 0.01, -1.4 + it * 0.01) }
        assertEquals(0.0, NearFiles.off(line, LL(50.955, -1.345)), 1.0); assertEquals(1000.0, NearFiles.off(listOf(LL(50.9, -1.4), LL(51.0, -1.4)), LL(50.95, -1.4 + 1000 / (111320 * Math.cos(Math.toRadians(50.95))))), 5.0)
        val s = NearFiles.stretches(line, 900.0)
        // every point is in a stretch, and they join up
        assertEquals(line.first(), s.first().first.first()); assertEquals(line.last(), s.last().first.last())
        s.zipWithNext { a, b -> assertEquals(a.first.last(), b.first.first()) }
    }

    @Test fun aHospitalPinnedInTheWrongPlaceIsLeftOut() {
        fun h(name: String, lat: Double, cat: String, open: Boolean) = OfflineSearchDb.Hit(Place(name, cat, LL(lat, -1.4)), lat, open = open, cat = cat)
        val l = OfflineSearchDb.tidy(listOf(h("Southampton General Hospital", 50.92, "Hospital", true), h("Southampton General Hospital", 50.94, "Hospital", false), h("Costa", 50.92, "Coffee shop", true), h("Costa", 50.94, "Cafe", false)))
        assertEquals(listOf(50.94, 50.92, 50.94), l.map { it.pos.lat })
    }

    @Test fun aKnownHouseTakesOverFromAGuess() {
        val out = ArrayList<OfflineSearchDb.Hit>()
        fun h(name: String, lat: Double, approx: Boolean) = OfflineSearchDb.Hit(Place(name, "", LL(lat, -1.4)), 0.0, approx = approx, exact = true)
        OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.92, true)), "4 lodge road"); OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.921, false)), "4 lodge road")
        OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.922, true)), "4 lodge road")
        assertEquals(listOf(50.921), out.map { it.place.pos.lat })
    }

    @Test fun insideABigCityOnly() {
        val london = SearchPieces.Town("morley road", LL(51.507, -0.128), 1, 8_900_000); val soton = SearchPieces.Town("high street", LL(50.909, -1.404), 1, 253_000)
        assertTrue(SearchPieces.inside(london, LL(51.51, -0.30))); assertFalse(SearchPieces.inside(soton, LL(50.967, -1.355)))
    }
}
