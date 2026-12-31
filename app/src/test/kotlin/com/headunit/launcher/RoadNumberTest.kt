package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** The number of the road you turn into, from the map's roads (#819). */
class RoadNumberTest {
    private fun way(id: Long, name: String, ref: String, dLat: Double) = Overpass.Way(id, JSONObject().put("name", name).put("ref", ref), listOf(LL(60.0 + dLat, 10.0), LL(60.0 + dLat, 10.01)))
    private val at = LL(60.0, 10.005)

    @Test fun theNamedRoadsNumberIsFound() {
        val ways = listOf(way(1, "Storgata", "22", 0.0), way(2, "Klapputveien", "1458;E6", 0.0001))
        assertEquals("1458", Overpass.refIn(ways, "klapputveien", at))
        assertEquals("", Overpass.refIn(ways, "Kirkeveien", at))
    }
    @Test fun notFromFarOffOrWithoutANumber() {
        assertEquals("", Overpass.refIn(listOf(way(1, "Klapputveien", "1458", 0.001), way(2, "Klapputveien", "", 0.0)), "Klapputveien", at))
        assertEquals("", Overpass.refIn(emptyList(), "Klapputveien", at))
    }
}
