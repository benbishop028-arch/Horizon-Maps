package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Street names and road numbers on the map (#733). */
class RoadNamesTest {
    private fun layers(dark: Boolean): Map<String, JSONObject> {
        val a = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark)).getJSONArray("layers")
        return (0 until a.length()).associate { a.getJSONObject(it).getString("id") to a.getJSONObject(it) }
    }

    @Test fun namesShowFromTownZoomAndNumbersAreNotCrowdedOut() {
        for (dark in listOf(false, true)) {
            val m = layers(dark)
            assertTrue(m.getValue("road-label").getDouble("minzoom") <= 14.5)
            val s = m.getValue("road-shield").getJSONObject("layout")
            assertFalse(s.getBoolean("symbol-avoid-edges")); assertTrue(s.getInt("symbol-spacing") <= 400)
        }
    }

    @Test fun theRoutesRoadsHaveTheirNamesBesideTheLineInTheSameColours() {
        for (dark in listOf(false, true)) {
            val m = layers(dark); val r = m.getValue(MapExtras.ROUTE_NAMES)
            assertEquals(m.getValue("road-label").getJSONObject("paint").toString(), r.getJSONObject("paint").toString())
            assertTrue(r.getJSONObject("layout").has("text-offset")); assertFalse(m.getValue("road-label").getJSONObject("layout").has("text-offset"))
            assertFalse(r.toString().contains("sort-key"))
            // (over the shops' names, which took all its room)
            val ids = m.keys.toList(); assertTrue(ids.indexOf(MapExtras.ROUTE_NAMES) > ids.indexOfLast { it.startsWith("poi") })
        }
    }
}
