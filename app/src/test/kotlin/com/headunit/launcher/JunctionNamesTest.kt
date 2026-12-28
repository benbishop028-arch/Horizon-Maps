package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JunctionNamesTest {
    private fun j(name: String, ref: String, north: Double) = TileRoads.Junction(name, ref, 50.0 + north / 111_320.0, 22.0)
    private val p = LL(50.0, 22.0)

    @Test fun theNearestJunctionsName() {
        assertEquals("Rzeszów Wschód", JunctionNames.pick(p, listOf(j("Jasionka", "", 190.0), j("Rzeszów Wschód", "", 40.0)))!!.name)
        assertNull(JunctionNames.pick(p, listOf(j("Rzeszów Wschód", "", 400.0)))); assertNull(JunctionNames.pick(p, emptyList()))
    }

    @Test fun aNumberComesBeforeAName() {
        val n = JunctionNames.pick(p, listOf(j("Stoneham", "5", 30.0)))!!
        assertEquals("5", n.ref); assertEquals("", n.name)
        // a list of numbers isn't what the sign says
        assertEquals("Dreieck", JunctionNames.pick(p, listOf(j("Dreieck", "22;25;31", 30.0)))!!.name)
        assertNull(JunctionNames.pick(p, listOf(j("", "22;25;31", 30.0))))
    }
}
