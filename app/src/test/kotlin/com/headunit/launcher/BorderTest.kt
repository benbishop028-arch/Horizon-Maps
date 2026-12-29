package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class BorderTest {
    private val and = doubleArrayOf(42.43, 1.41, 42.66, 1.79); private val cat = doubleArrayOf(40.21, 0.16, 42.92, 4.17)
    private val from = LL(42.5075, 1.5218); private val to = LL(41.3874, 2.1686)
    private val main = LL(42.4332, 1.4693); private val inner = LL(42.5100, 1.5300)

    @Test fun looksAllOverWhatTheTwoAreasShare() {
        val a = Border.aims(and, cat, from, to)
        assertEquals(12, a.size); assertTrue(LL(42.43, 1.41) in a && LL(42.66, 1.79) in a)
        // boxes that don't meet: only along the line
        assertTrue(Border.aims(doubleArrayOf(0.0, 0.0, 1.0, 1.0), doubleArrayOf(2.0, 2.0, 3.0, 3.0), LL(0.5, 0.5), LL(2.5, 2.5)).size in 1..3)
    }
    @Test fun onlyRoadsBothAreasHaveAndEachOnce() {
        // the first area's nearest main road is in the middle of it, the second's is the one over the border
        val c = Border.crossings(Border.aims(and, cat, from, to), from, to) { first, p, cls -> if (cls != "primary") null else if (first && Geo.dist(p, main) > 100) inner else main }
        assertEquals(listOf(main), c)
        assertEquals(emptyList<LL>(), Border.crossings(Border.aims(and, cat, from, to), from, to) { _, _, _ -> null })
    }
}
