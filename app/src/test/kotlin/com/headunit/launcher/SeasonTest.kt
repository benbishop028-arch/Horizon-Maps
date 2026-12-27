package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SeasonTest {
    private fun l(d: String, lat: Double = 51.0) = Season.look(LocalDate.parse(d), lat)

    @Test fun `easter sundays`() {
        assertEquals(listOf("2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2038-04-25"), listOf(2024, 2025, 2026, 2027, 2038).map { Season.easter(it).toString() })
    }

    @Test fun `the year round`() {
        assertEquals(Season.Look(Season.CHRISTMAS, snow = true, sleigh = true), l("2026-12-24")); assertEquals(Season.CHRISTMAS, l("2026-12-01").dress); assertEquals(Season.NONE, l("2026-11-30").dress); assertEquals(Season.Look(Season.CHRISTMAS, snow = true), l("2026-12-31")); assertEquals(Season.Look(), l("2027-01-01"))
        assertEquals(Season.Look(Season.VALENTINE), l("2027-02-14")); assertEquals(Season.Look(Season.EASTER, Season.BLOSSOM), l("2027-03-29")); assertEquals(Season.Look(leaves = Season.BLOSSOM), l("2027-03-30"))
        assertEquals(Season.Look(), l("2027-07-01")); assertEquals(Season.Look(Season.HALLOWEEN, Season.AUTUMN), l("2026-10-31")); assertEquals(Season.HALLOWEEN, l("2026-11-01").dress); assertEquals(Season.Look(leaves = Season.AUTUMN), l("2026-11-02"))
        assertEquals(Season.NONE, l("2026-10-15").dress); assertEquals(Season.HALLOWEEN, l("2026-10-16").dress)
        // Easter Sunday 28 March 2027: from the Monday before Good Friday
        assertEquals(Season.NONE, l("2027-03-21").dress); assertEquals(Season.EASTER, l("2027-03-22").dress)
    }

    @Test fun `the other half of the world, and the equator`() {
        assertEquals(Season.Look(Season.CHRISTMAS, sleigh = true), l("2026-12-24", -33.9)); assertEquals(Season.Look(leaves = Season.AUTUMN), l("2027-05-10", -33.9)); assertEquals(Season.Look(Season.HALLOWEEN, Season.BLOSSOM), l("2026-10-20", -33.9))
        assertEquals(Season.Look(Season.HALLOWEEN), l("2026-10-20", 1.3))
    }

    @Test fun `the shapes hold together`() {
        for (s in listOf(Season.CHRISTMAS, Season.HALLOWEEN, Season.EASTER, Season.VALENTINE)) {
            val (v, ix, rg) = TreeDress.shapes(s); val n = v.size / 9; assertTrue(n < 65_536); assertTrue(ix.all { (it.toInt() and 0xFFFF) < n }); assertTrue(v.none { it.isNaN() })
            for (k in 0 until TreeShapes.KINDS) assertTrue("season $s tree $k", rg[2 * k + 1] in 3 until 4500)
        }
        assertEquals(0, TreeDress.shapes(Season.CHRISTMAS).third[2 * TreeDress.ITEM + 1]); assertTrue(TreeDress.shapes(Season.HALLOWEEN).third[2 * TreeDress.ITEM + 1] > 0)
    }

    @Test fun `trees further off wear something light`() {
        for (s in listOf(Season.CHRISTMAS, Season.HALLOWEEN, Season.EASTER, Season.VALENTINE)) {
            val (v, ix, rg) = TreeDress.far(s); val n = v.size / 9; assertTrue(ix.all { (it.toInt() and 0xFFFF) < n }); assertTrue(v.none { it.isNaN() })
            for (k in 0 until TreeShapes.KINDS) {
                assertTrue("season $s tree $k: ${rg[3 * k + 1] / 3}", rg[3 * k + 1] / 3 in 10..75)
                // (those every tree wears, as far as trees go: only a few)
                assertTrue("season $s tree $k: ${rg[3 * k + 2] / 3}", rg[3 * k + 2] / 3 in 8..20)
            }
            System.getenv("SHOTS")?.let { d -> java.io.File(d, "far$s.json").writeText("{\"v\":${v.toList()},\"i\":${ix.toList()},\"r\":${rg.toList()}}") }
        }
    }

    @Test fun `outside a few houses, on the road's side`() {
        // 300 houses, 10 by 8 metres, in rows
        val houses = (0 until 300).map { i -> val x = i % 20 * 25.0 - 250; val y = i / 20 * 30.0 - 200; doubleArrayOf(x, y, x + 10, y, x + 10, y + 8, x, y + 8) }
        val h = Homes.pick(houses, 1000.0); assertTrue("${h.size / Homes.SIZE}", h.size / Homes.SIZE in 15..60); assertEquals(h.toList(), Homes.pick(houses.map { it }, 1000.0).toList())
        // a road 6 m below the first one's wall (y goes south)
        val one = doubleArrayOf(0.0, 0.0, 10.0, 0.0, 10.0, 8.0, 0.0, 8.0); val w = generateSequence(0.0) { it + 0.1 }.map { d -> Homes.pick(listOf(DoubleArray(8) { one[it] + d }), 1000.0) to d }.first { it.first.isNotEmpty() }
        val p = Homes.front(w.first, 0) { _, y -> 14.0 + w.second - y }!!; assertEquals(9.1 + w.second, p[1], 0.02); assertEquals(Math.PI / 2, p[2], 0.01)
        assertNull(Homes.front(w.first, 0) { _, _ -> 1e9 }); assertNotNull(Homes.front(w.first, 0) { _, _ -> 3.0 }); assertNull(Homes.front(w.first, 0) { _, _ -> -3.0 })
    }
}
