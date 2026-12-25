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

    @Test fun anApostropheCanBeLeftOut() {
        assertEquals(listOf("sainsburys", "local"), SearchQuery.words("Sainsbury\u2019s Local")); assertEquals(SearchQuery.words("St Marys"), SearchQuery.words("St Mary's"))
        assertEquals(listOf("st marys*", "st \"mary s\""), SearchQuery.matches(SearchQuery.parse("st marys")!!))
        assertEquals(listOf("st \"mary s\" stadium* cell:c1"), SearchQuery.matches(SearchQuery.parse("st mary's stadium")!!, "c1").drop(1))
        // (nothing to try twice)
        assertEquals(1, SearchQuery.matches(SearchQuery.parse("high street")!!).size); assertEquals(1, SearchQuery.matches(SearchQuery.parse("the pass")!!).size)
    }

    @Test fun aSlipInTheSpellingIsStillFound() {
        fun close(q: String, name: String) = SearchQuery.close(SearchQuery.parse(q)!!, SearchQuery.words(name))
        assertTrue(close("southampton airprt", "Southampton Airport")); assertTrue(close("bournmouth pier", "Bournemouth Pier"))
        assertTrue(close("southamtpon gener", "Southampton General Hospital"))
        assertTrue(!close("southampton airport", "Southampton Central")); assertTrue(!close("oxford road", "Oxfam Road"))
        assertEquals("sout* airp* cell:c1", SearchQuery.loose(SearchQuery.parse("southampton airprt")!!, "c1")!!)
        assertNull(SearchQuery.loose(SearchQuery.parse("high st")!!))
        assertEquals(1, SearchQuery.slipsBetween("abdc", "abcd", 2)); assertTrue(SearchQuery.slipsBetween("abc", "xyzabc", 2) > 2)
    }

    @Test fun aHouseBetweenTwoMappedOnes() {
        val l = listOf(Triple(2, 50.0, -1.0), Triple(10, 50.0008, -1.0), Triple(1, 50.0, -1.001), Triple(11, 50.001, -1.001))
        // its own side of the road, a quarter of the way along
        SearchQuery.estimate(4, l)!!.let { assertEquals(50.0002, it.first, 1e-7); assertEquals(-1.0, it.second, 1e-7) }
        assertEquals(-1.001, SearchQuery.estimate(5, l)!!.second, 1e-7)
        // just past the last one, but not far past it
        assertEquals(50.0008, SearchQuery.estimate(14, l)!!.first, 1e-7); assertNull(SearchQuery.estimate(60, l)); assertNull(SearchQuery.estimate(5, emptyList()))
        // "2a" is asked for as 2
        assertEquals(50.0, SearchQuery.estimate(2, l)!!.first, 1e-7)
        // two roads of the same name: not somewhere between them
        val two = listOf(Triple(20, 50.0, -1.0), Triple(40, 50.05, -1.0))
        assertNull(SearchQuery.estimate(30, two))
    }

    @Test fun theStreetItselfComesBeforeOneInATownOfThatName() {
        val p = SearchQuery.parse("wymondley road")!!
        assertTrue(SearchQuery.score(p, "Wymondley Road", 5, 0, 3.0) < SearchQuery.score(p, "Grimstone Road", 5, 9, 0.5))
        assertEquals(1, SearchQuery.missing(p, SearchQuery.words("Grimstone Road")))
    }

    @Test fun numbersLeftOutOfAFileAreSureBetweenTwo() {
        val l = listOf(Triple(2, 50.0, 0.0), Triple(30, 50.001, 0.0), Triple(90, 50.004, 0.0), Triple(7, 50.0, 0.0002))
        org.junit.Assert.assertTrue(SearchQuery.between(16, l)); org.junit.Assert.assertEquals(50.0005, SearchQuery.estimate(16, l)!!.first, 1e-6)
        org.junit.Assert.assertTrue(SearchQuery.between(30, l))
        // too far apart, only one side known, past the end
        org.junit.Assert.assertFalse(SearchQuery.between(50, l)); org.junit.Assert.assertFalse(SearchQuery.between(9, l)); org.junit.Assert.assertFalse(SearchQuery.between(92, l))
    }

    @Test fun addressesAsTheyAreTypedInColombiaAndJapan() {
        SearchQuery.parse("Cra 57 # 38C-30")!!.let { org.junit.Assert.assertEquals(listOf("carrera", "57", "38c"), it.words); org.junit.Assert.assertEquals("30", it.house) }
        SearchQuery.parse("上賀茂西上之段町15")!!.let { org.junit.Assert.assertEquals(listOf("上賀茂西上之段町"), it.words); org.junit.Assert.assertEquals("15", it.house) }
    }
}
