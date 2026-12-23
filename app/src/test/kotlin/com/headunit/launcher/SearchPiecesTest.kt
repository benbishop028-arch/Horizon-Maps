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
            assertTrue(SearchPieces.offered("GB", LL(50.9, -1.4))); assertTrue(SearchPieces.offered("", LL(50.9, -1.4)))
            assertFalse(SearchPieces.offered("IE", LL(53.3, -6.3))); assertFalse(SearchPieces.offered("GB", LL(48.8, 2.3))); assertFalse(SearchPieces.offered("GB", null))
        } finally { SearchPieces.base = was }
    }
}
