package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class HereSearchTest {
    private val here = LL(50.93, -1.37)
    private fun at(name: String, sub: String, km: Double = 1.0) = Place(name, sub, LL(50.93 + km / 111.2, -1.37))

    @Test fun onlyForAHouseThatIsMissing() {
        assertTrue(HereSearch.wanted("12 High Street", here, listOf(at("High Street", "Town"))))
        assertFalse(HereSearch.wanted("12 High Street", here, listOf(at("12 High Street", "SO17 1BJ, Town"))))
        // only a guess, or the same address far away
        assertTrue(HereSearch.wanted("12 High Street", here, listOf(at("12 High Street", "Approximate, Town"))))
        assertTrue(HereSearch.wanted("12 High Street", here, listOf(at("12 High Street", "Leeds", 300.0))))
        // (asked for by its town: far away is right)
        assertFalse(HereSearch.wanted("12 High Street Leeds", here, listOf(at("12 High Street", "LS1 1AA, Leeds", 300.0))))
        for (q in listOf("High Street", "SO17 1BJ", "costa", "12", "")) assertFalse(q, HereSearch.wanted(q, here, emptyList()))
        // with a postcode
        assertTrue(HereSearch.wanted("12 SO17 1BJ", here, listOf(at("SO17 1BJ", "Postcode"))))
        assertFalse(HereSearch.wanted("12 so171bj", here, listOf(at("12 High Street", "SO17 1BJ, Town"))))
    }

    @Test fun thePositionIsRounded() {
        val o = JSONObject(HereSearch.question(" 12 High Street ", LL(50.92806, -1.35172), "gb", "en"))
        assertEquals("12 High Street", o.getString("q")); assertEquals("[5093,-135]", o.getJSONArray("at").toString()); assertEquals("GBR", o.getString("cc")); assertEquals("en", o.getString("lang"))
        assertEquals(1, JSONObject(HereSearch.question("12 High Street", null, "", "")).length())
    }

    private fun item(num: String, title: String, kind: String = "PA", type: String = "houseNumber", access: String = ""","access":[{"lat":50.1,"lng":-1.1}]""") =
        """{"title":"$title","resultType":"$type","houseNumberType":"$kind","address":{"houseNumber":"$num","street":"High Street","postalCode":"SO17 1BJ","district":"Bevois","city":"Town"},"position":{"lat":50.2,"lng":-1.2}$access}"""

    @Test fun onlyTheNumberTypedAndWithItsCredit() {
        val l = HereSearch.read("""{"items":[${item("12", "12 High Street, Town, SO17 1BJ, United Kingdom")},${item("14", "14 High Street, Town")},${item("12", "High Street, Town", type = "street")}]}""", "12 high street")
        assertEquals(1, l.size)
        assertEquals("12 High Street", l[0].name); assertEquals("SO17 1BJ, Bevois, Town · © HERE", l[0].sub); assertEquals(50.1, l[0].pos.lat, 1e-9)
        assertTrue(l[0].onStreet); assertTrue(HereSearch.from(l[0])); assertNull(Logos.domainFor(l[0]))
        // a guess says so; no way in: the house itself; the number after the street, as in Germany
        val g = HereSearch.read("""{"items":[${item("12", "High Street 12, Town", "interpolated", access = "")}]}""", "12 high street")[0]
        assertEquals("High Street 12", g.name); assertTrue(g.sub.startsWith("Approximate, ")); assertEquals(50.2, g.pos.lat, 1e-9)
        assertTrue(HereSearch.read("""{"items":[]}""", "12 high street").isEmpty()); assertTrue(HereSearch.read("{}", "12 high street").isEmpty())
    }

    private fun hereAt(name: String, sub: String = "SO17 1BJ, Town · © HERE", km: Double = 0.2) = Place(name, sub, LL(50.93 + km / 111.2, -1.37), HereSearch.MARK, onStreet = true)

    @Test fun whatIsKeptIsTheAppsOwn() {
        val h = hereAt("12 High Street")
        assertNull(HereSearch.keep(h)); assertNull(HereSearch.keep(listOf(h)))
        // (the same street name far away isn't it, and nor is another road)
        val mine = HereSearch.standIn("12 high street", h, listOf(at("High Street", "Leeds", 300.0), at("High Street Close", "Town", 0.1), at("High Street", "Town · offline", 0.4)))!!
        assertEquals("12 High Street", mine.name); assertEquals("Approximate, Town", mine.sub); assertEquals(at("", "", 0.4).pos, mine.pos); assertEquals("", mine.web)
        HereSearch.pair(h, mine)
        assertEquals(mine, HereSearch.keep(h)); assertEquals(listOf(mine), HereSearch.keep(listOf(h)))
        val o = at("High Street", "Town"); assertSame(o, HereSearch.keep(o))
        assertNull(HereSearch.standIn("12 high street", h, listOf(at("High Street", "Leeds", 300.0))))
        // its place worked out from the neighbours is nearer; a postcode; the number after the street
        assertEquals(at("", "", 0.3).pos, HereSearch.standIn("12 high street", h, listOf(at("High Street", "Town", 0.4), at("12 High Street", "Approximate, Town", 0.3)))!!.pos)
        assertEquals("12 SO17 1BJ", HereSearch.standIn("12 so17 1bj", h, listOf(at("SO17 1BJ", "Postcode · x")))!!.name)
        assertEquals("High Street 12", HereSearch.standIn("high street 12", h, listOf(at("High Street", "Town")))!!.name)
    }

    @Test fun aKeptAddressCanBeLookedUpAgain() {
        assertEquals("12 High Street, Town", HereSearch.kept(at("12 High Street", "Approximate, Town")))
        assertEquals("12 High Street, Town", HereSearch.kept(at("Mum", "12 High Street, Town, Approximate")))
        assertEquals("12 SO17 1BJ", HereSearch.kept(at("12 SO17 1BJ", "Approximate")))
        for (p in listOf(at("12 High Street", "SO17 1BJ, Town"), at("Mum", "Town"), at("High Street", "Approximate, Town"), hereAt("12 High Street", "Approximate, Town · © HERE"))) assertNull(p.name, HereSearch.kept(p))
        assertEquals(1, HereSearch.read("""{"items":[${item("12", "12 High Street, Town")}]}""", "High Street 12, Town", "12").size)
        HereSearch.remember(listOf(hereAt("x"))); assertTrue(HereSearch.gave(LL(50.93 + 0.2 / 111.2, -1.37))); assertFalse(HereSearch.gave(LL(50.95, -1.37)))
    }

    @Test fun anExactSpotIsNoLongerApproximate() {
        for (p in listOf(at("12 High Street", "Approximate, Town"), at("Mum", "12 High Street, Town, Approximate"), at("12 SO17 1BJ", "Approximate"))) {
            val x = HereSearch.exact(p, here)
            assertEquals(p.name, x.name); assertEquals(here, x.pos); assertEquals(here, x.pinPos); assertFalse(x.sub, "Approximate" in x.sub); assertNull(HereSearch.kept(x))
        }
        assertEquals("Town", HereSearch.exact(at("12 High Street", "Approximate, Town"), here).sub)
    }

    @Test fun typingAsksOnlyForEnoughOfAnAddressAndNotAgainAndAgain() {
        for (q in listOf("12 Hi", "12 Hig", "High Street", "12", "", "12 SO17 1")) assertFalse(q, HereSearch.mayType(q, 1000))
        assertTrue(HereSearch.mayType("71 SO17 1BJ", 1000))
        for (i in 1..3) assertTrue(HereSearch.mayType("72 High Street", 1000L * i))
        assertFalse(HereSearch.mayType("72 High Street T", 5000)); assertTrue(HereSearch.mayType("73 High Street", 5000))
        assertTrue(HereSearch.mayType("72 High Street", 11 * 60_000L))
    }

    @Test fun keptHerePositionDoesNotPersistAsPin() {
        val own = Place("24 Synthetic Road", "Approximate, Fictional Town", LL(0.1, 0.1))
        val transient = Place("24 Synthetic Road", "Fictional Town · © HERE", LL(0.11, 0.11), HereSearch.MARK, true, LL(0.12, 0.12))
        HereSearch.pair(transient, own)
        val retained = HereSearch.keep(transient)!!
        val saved = PlacePin.write(retained)
        assertFalse(saved.has("pla")); assertFalse(saved.has("plo"))
        assertEquals(own.pinPos, PlacePin.read(saved).pinPos)
        assertEquals(own.pos, PlacePin.read(saved).pos)
    }

}
