package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Offline UK postcode search: spacing, case, half-typed postcodes, districts, and house number + postcode. */
class OfflinePostcodesTest {
    // a new pack's postcodes.tsv (Ordnance Survey's Code-Point Open, with a line per district), sorted by its first column
    private val newLines = listOf(
        "m1\tM1\t53.47800\t-2.23500",
        "m11\tM11\t53.47900\t-2.18100",
        "m111aa\tM11 1AA\t53.47361\t-2.17209",
        "m11aa\tM1 1AA\t53.47700\t-2.23600",
        "m11ab\tM1 1AB\t53.47900\t-2.23400",
        "so14\tSO14\t50.90500\t-1.39500",
        "so140aa\tSO14 0AA\t50.90090\t-1.40340",
        "so17\tSO17\t50.92724\t-1.39251",
        "so171ab\tSO17 1AB\t50.92195\t-1.40408",
        "so171ae\tSO17 1AE\t50.92797\t-1.39022",
        "so171bj\tSO17 1BJ\t50.93410\t-1.39571",
        "so172aa\tSO17 2AA\t50.92000\t-1.38000",
    )
    // an older pack's (OpenStreetMap postcodes only, no district lines)
    private val oldLines = listOf(
        "so171ab\tSO17 1AB\t50.92000\t-1.40000",
        "so171bj\tSO17 1BJ\t50.94000\t-1.39000",
    )

    private fun file(lines: List<String>): File = File.createTempFile("postcodes", ".tsv").apply {
        deleteOnExit(); writeText(lines.joinToString("\n", postfix = "\n"))
    }

    @Test fun readsPostcodesWithAnySpacingAndCase() {
        for (q in listOf("so17 1bj", "SO171BJ", "  So17   1Bj ", "SO17 1BJ")) {
            val p = OfflinePostcodes.parse(q)
            assertNotNull(q, p)
            assertEquals(q, OfflinePostcodes.Kind.FULL, p!!.kind)
            assertEquals("SO17", p.outward); assertEquals("1BJ", p.inward); assertEquals("so171bj", p.key)
        }
        // a short district: "M11AA" is M1 1AA, the inward part always being a figure and two letters
        assertEquals("M1", OfflinePostcodes.parse("M11AA")!!.outward)
        assertEquals("M11", OfflinePostcodes.parse("m111aa")!!.outward)
        assertEquals(OfflinePostcodes.Kind.DISTRICT, OfflinePostcodes.parse("so17")!!.kind)
        assertEquals(OfflinePostcodes.Kind.PARTIAL, OfflinePostcodes.parse("SO17 1")!!.kind)
        assertEquals("SO17", OfflinePostcodes.parse("SO17 1B")!!.outward)
        assertEquals("", OfflinePostcodes.parse("so171")!!.outward)
        for (q in listOf("high street", "12", "SO", "SO17 1BJX", "1SO17")) assertNull(q, OfflinePostcodes.parse(q))
    }

    @Test fun findsAWholePostcode() {
        for (f in listOf(file(newLines), file(oldLines))) for (q in listOf("so17 1bj", "SO171BJ")) {
            val r = OfflinePostcodes.search(f, q, null)
            assertEquals(1, r.size)
            assertEquals("SO17 1BJ", r[0].name)
            assertTrue(r[0].sub.contains("about 15 homes"))
        }
        assertEquals(50.93410, OfflinePostcodes.search(file(newLines), "so171bj", null)[0].pos.lat, 1e-9)
    }

    @Test fun aPostcodeTheListHasntGotGivesItsDistrict() {
        val r = OfflinePostcodes.search(file(newLines), "SO17 9ZZ", null)
        assertEquals(listOf("SO17"), r.map { it.name })
    }

    @Test fun aHalfTypedPostcodeGivesTheNearestFirst() {
        val f = file(newLines)
        val near = LL(50.9341, -1.3957) // at SO17 1BJ
        val r = OfflinePostcodes.search(f, "SO17 1", near)
        assertEquals(listOf("SO17 1BJ", "SO17 1AE", "SO17 1AB"), r.map { it.name })
        // with no space, every postcode starting so: "SO171" is SO17 1..
        assertEquals(3, OfflinePostcodes.search(f, "so171", near).size)
        // "M1 1" is M1's sector 1, not the M11 district's postcodes
        assertEquals(listOf("M1 1AA", "M1 1AB"), OfflinePostcodes.search(f, "M1 1", null).map { it.name })
        // a short list
        assertTrue(OfflinePostcodes.search(f, "SO1", null, limit = 2).size <= 2)
    }

    @Test fun aDistrictIsAtTheMiddleOfItsPostcodes() {
        // the district's own line in a new pack
        val r = OfflinePostcodes.search(file(newLines), "so17", null)
        assertEquals("SO17", r[0].name)
        assertEquals(50.92724, r[0].pos.lat, 1e-9)
        assertTrue(r[0].sub.startsWith("Postcode district"))
        // an older pack: worked out from its postcodes
        val o = OfflinePostcodes.search(file(oldLines), "SO17", null)
        assertEquals("SO17", o[0].name)
        assertEquals(50.93, o[0].pos.lat, 1e-9)
        assertEquals(-1.395, o[0].pos.lon, 1e-9)
    }

    @Test fun aDistrictComesFirstThenTheOthersItCouldBe() {
        val f = file(newLines)
        assertEquals(listOf("M1", "M11"), OfflinePostcodes.search(f, "M1", null).map { it.name })
        // "SO1" isn't a district: SO14 and SO17, nearest first
        assertEquals(listOf("SO17", "SO14"), OfflinePostcodes.search(f, "SO1", LL(50.93, -1.39)).map { it.name })
        assertEquals(listOf("SO14", "SO17"), OfflinePostcodes.search(f, "SO1", LL(50.90, -1.40)).map { it.name })
    }

    @Test fun houseNumberAndPostcode() {
        val hp = OfflinePostcodes.houseAndPostcode("12 so17 1bj")!!
        assertEquals("12", hp.first); assertEquals("so171bj", hp.second.key)
        assertEquals("12A", OfflinePostcodes.houseAndPostcode("SO171BJ, 12A")!!.first)
        assertNull(OfflinePostcodes.houseAndPostcode("12 SO17"))
        assertNull(OfflinePostcodes.houseAndPostcode("12 high street"))
        // the address list: street key, street, number, lat, lon, postcode
        val addr = File.createTempFile("addresses", ".tsv").apply {
            deleteOnExit()
            writeText("high street\tHigh Street\t12\t51.00000\t-1.00000\tSO17 2AA\n" +
                "wessex lane\tWessex Lane\t12\t50.93420\t-1.39580\tSO17 1BJ\n" +
                "wessex lane\tWessex Lane\t14\t50.93430\t-1.39590\tSO17 1BJ\n")
        }
        val h = OfflinePostcodes.findHouse(addr, "12", hp.second)!!
        assertEquals("12 Wessex Lane", h.name)
        assertEquals(50.9342, h.pos.lat, 1e-9)
        assertNull(OfflinePostcodes.findHouse(addr, "16", hp.second))
        assertNull(OfflinePostcodes.findHouse(addr, "12", OfflinePostcodes.parse("SO17 1AB")!!))
    }

    @Test fun otherCountriesPostcodes() {
        // as the pack builder writes them from OpenStreetMap: key (lower case, no spaces), postcode as mapped, lat, lon
        val f = file(listOf(
            "00-950\t00-950\t52.23000\t21.01000",
            "1012ab\t1012 AB\t52.37300\t4.89200",
            "1012ac\t1012AC\t52.37400\t4.89300",
            "45000;45100\t45000;45100\t47.89208\t1.88870",
            "75001\t75001\t48.86300\t2.33600",
            "90028-7567\t90028-7567\t34.10000\t-118.34000",
            "90028-7568\t90028-7568\t34.10200\t-118.34200",
            "90210\t90210\t34.09000\t-118.41000",
            "90210-1234\t90210-1234\t34.08000\t-118.40000",
            "k1a0b1\tK1A 0B1\t45.42300\t-75.69800",
        ))
        assertEquals(listOf("75001"), OfflinePostcodes.search(f, "75001", null).map { it.name })
        assertTrue(OfflinePostcodes.search(f, "75001", null)[0].sub.contains("middle of the postcode area"))
        // Dutch, with or without the space, any case; the start of one gives the nearest
        assertEquals("1012 AB", OfflinePostcodes.search(f, "1012ab", null)[0].name)
        assertEquals("1012 AB", OfflinePostcodes.search(f, "1012 AB", null)[0].name)
        assertEquals(listOf("1012AC", "1012 AB"), OfflinePostcodes.search(f, "1012", LL(52.374, 4.893)).map { it.name })
        // US: the ZIP code itself first, ZIP+4 lines grouped under their ZIP code
        assertEquals(listOf("90210"), OfflinePostcodes.search(f, "90210", null).map { it.name })
        assertEquals(34.09, OfflinePostcodes.search(f, "90210", null)[0].pos.lat, 1e-9)
        val z = OfflinePostcodes.search(f, "90028", null)
        assertEquals(listOf("90028"), z.map { it.name })
        assertEquals(34.101, z[0].pos.lat, 1e-9)
        assertEquals("90028-7567", OfflinePostcodes.search(f, "90028-7567", null)[0].name)
        // a ZIP+4 the list hasn't got: its ZIP code
        assertEquals("90210", OfflinePostcodes.search(f, "90210-9999", null)[0].name)
        // two postcodes on one entry: the one typed; Polish with or without its hyphen; Canadian
        assertEquals("45000", OfflinePostcodes.search(f, "45000", null)[0].name)
        assertEquals("00-950", OfflinePostcodes.search(f, "00-950", null)[0].name)
        assertEquals("K1A 0B1", OfflinePostcodes.search(f, "k1a 0b1", null)[0].name)
        // too short to be sure it's a postcode
        assertTrue(OfflinePostcodes.search(f, "75", null).isEmpty())
        assertTrue(!OfflinePostcodes.looksLikeAny("12 high street"))
    }

    @Test fun noFileOrNotAPostcodeFindsNothing() {
        assertTrue(OfflinePostcodes.search(File("/nonexistent/postcodes.tsv"), "SO17 1BJ", null).isEmpty())
        assertTrue(OfflinePostcodes.search(file(newLines), "high street", null).isEmpty())
    }

    @Test fun theCreditHasOrdnanceSurveysWords() {
        val a = OfflinePostcodes.attribution(2026)
        assertTrue(a.contains("Contains Ordnance Survey data © Crown copyright and database right 2026"))
        assertTrue(a.contains("Contains Royal Mail data © Royal Mail copyright and database right 2026"))
    }
}
