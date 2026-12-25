package com.headunit.launcher

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Zoomed far out at night the land must be clearly lighter than the sea, and close in both keep their usual colours. */
class FarOutColoursTest {
    private fun light(hex: String): Double {
        fun c(i: Int): Double { val v = hex.substring(1 + 2 * i, 3 + 2 * i).toInt(16) / 255.0; return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4) }
        return 0.2126 * c(0) + 0.7152 * c(1) + 0.0722 * c(2)
    }
    private fun contrast(a: String, b: String): Double { val x = light(a); val y = light(b); return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) }

    @Test fun landAndSeaStandApartFarOutAtNight() {
        for (dusk in listOf(false, true)) {
            val ls = org.json.JSONObject(MapLibreEngine.withScenery(OsmStyle.json(true, dusk), true, dusk = dusk)).getJSONArray("layers")
            fun stops(id: String, key: String): JSONArray = (0 until ls.length()).map { ls.getJSONObject(it) }.first { it.getString("id") == id }.getJSONObject("paint").getJSONArray(key)
            val land = stops("background", "background-color"); val sea = stops("water", "fill-color")
            assertTrue("far out", contrast(land.getString(4), sea.getString(4)) > 2.0)
            assertEquals(if (dusk) "#1E3455" else "#182B49", sea.getString(6))
        }
    }

    @Test fun mixing() {
        assertEquals("#000000", MapLibreEngine.mix("#123456", "#000000", 1.0))
        assertEquals("#123456", MapLibreEngine.mix("#123456", "#FFFFFF", 0.0))
    }
}
