package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Places on the map › Shops and places (#920). */
class PoiShopsTest {
    @Test fun `off adds a rule that keeps stations, hospitals and parks`() {
        val on = MapExtras.poiFilter(null, true, shops = true).toString(); val off = MapExtras.poiFilter(null, true, shops = false)
        assertFalse("nature_reserve" in on)
        val last = off.getJSONArray(off.length() - 1).toString()
        for (w in listOf("railway", "airport", "hospital", "park", "fuel", "parking")) assertTrue(w, "\"$w\"" in last)
        for (w in listOf("cafe", "shop", "restaurant")) assertFalse(w, "\"$w\"" in last)
        assertEquals(MapExtras.poiFilter(null, true, shops = true).length() + 1, off.length())
    }
}
