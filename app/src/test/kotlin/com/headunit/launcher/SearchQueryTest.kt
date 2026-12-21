package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQueryTest {
    @Test fun lastWordIsABeginning() {
        val p = SearchQuery.parse("High St")!!
        assertEquals("high st*", SearchQuery.match(p))
        assertEquals("high st* cell:c50578", SearchQuery.match(p, "c50578"))
    }

    @Test fun accentsAndPunctuationAreDropped() {
        assertEquals(listOf("cafe", "creme", "st", "jean"), SearchQuery.words("Café Crème, St-Jean"))
    }

    @Test fun houseNumberBeforeOrAfterTheStreet() {
        val a = SearchQuery.parse("12 Portswood Rd")!!
        assertEquals("12", a.house); assertEquals("portswood road*", SearchQuery.match(a))
        val b = SearchQuery.parse("Kalverstraat 92a")!!
        assertEquals("92a", b.house); assertEquals("kalverstraat*", SearchQuery.match(b))
    }

    @Test fun aRoadNumberOnItsOwnIsNotAHouseNumber() {
        val p = SearchQuery.parse("M25")!!
        assertNull(p.house); assertEquals("m25*", SearchQuery.match(p))
    }

    @Test fun postcodesAreFound() {
        assertEquals("so171bj", SearchQuery.parse("SO17 1BJ")!!.postcodeKey)
        assertEquals("so17", SearchQuery.parse("so17")!!.postcodeKey)
        assertNull(SearchQuery.parse("Tesco Southampton")!!.postcodeKey)
        // digits first, as in most countries
        assertEquals("1017se", SearchQuery.parse("1017 SE")!!.postcodeKey)
        assertEquals("75001", SearchQuery.parse("75001")!!.postcodeKey)
        assertEquals("00950", SearchQuery.parse("00-950")!!.postcodeKey)
        assertNull(SearchQuery.parse("12")!!.postcodeKey)
        assertNull(SearchQuery.parse("12 High Street")!!.postcodeKey)
    }

    @Test fun aSingleLetterIsTooShortButFiltersAfterAWord() {
        assertNull(SearchQuery.parse("s"))
        val p = SearchQuery.parse("High S")!!
        assertEquals("s", p.letter); assertEquals("high*", SearchQuery.match(p))
    }

    @Test fun cellsMatchTheBuildScript() {
        // searchdb.py: "c%d" % ((floor(lat) + 90) * 360 + floor(lon) + 180)
        assertEquals("c50578", SearchQuery.cell(50.91, -1.40))
        val near = SearchQuery.nearCells(50.91, -1.40)
        assertEquals(4, near.size); assertEquals("c50578", near[0])
        // 50.91 is near the top of its square, and -1.40 near its east side: the squares north and east come next
        assertTrue(near.contains(SearchQuery.cell(51.91, -1.40)))
        assertTrue(near.contains(SearchQuery.cell(50.91, -0.40)))
    }

    @Test fun nearerAndBetterNamedComesFirst() {
        val p = SearchQuery.parse("tesco")!!
        val near = SearchQuery.score(p, "Tesco Express", 6, 0, 1.0)
        val far = SearchQuery.score(p, "Tesco Express", 6, 0, 200.0)
        val inName = SearchQuery.score(p, "Car park behind Tesco", 6, 0, 1.0)
        assertTrue(near < far); assertTrue(near < inName)
        val city = SearchQuery.score(SearchQuery.parse("south")!!, "Southampton", 1, 250000, 30.0)
        val lane = SearchQuery.score(SearchQuery.parse("south")!!, "South Lane", 5, 2, 30.0)
        assertTrue(city < lane)
    }
}
