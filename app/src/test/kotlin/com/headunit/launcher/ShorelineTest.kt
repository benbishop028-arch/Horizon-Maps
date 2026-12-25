package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShorelineTest {
    private fun ids(style: String): List<String> { val l = JSONObject(style).getJSONArray("layers"); return (0 until l.length()).map { l.getJSONObject(it).getString("id") } }

    @Test fun theEdgeIsUnderTheWaterByDayAndNight() {
        for (dark in listOf(false, true)) {
            val i = ids(MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark))
            assertEquals(i.indexOf("water") - 1, i.indexOf("water-edge")); assertEquals(i.indexOf("water") - 2, i.indexOf("water-edge-soft"))
        }
    }

    @Test fun noneOnSatellite() { assertFalse("water-edge" in ids(MapLibreEngine.withScenery(OsmStyle.json(true, false), true, satellite = true))) }

    @Test fun itFollowsTheWatersOwnColour() {
        val w = JSONArray().put(JSONObject().put("id", "water").put("source", "omt").put("source-layer", "water").put("paint", JSONObject().put("fill-color", "#000000")))
        val day = MapLibreEngine.shoreline(w, false).getJSONObject(1).getJSONObject("paint").getString("line-color")
        val night = MapLibreEngine.shoreline(w, true).getJSONObject(1).getJSONObject("paint").getString("line-color")
        assertTrue(day > night && night > "#000000")
    }
}
