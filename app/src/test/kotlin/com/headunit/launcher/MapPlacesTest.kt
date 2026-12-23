package com.headunit.launcher

import org.junit.Assert.assertTrue
import org.junit.Test

class MapPlacesTest {
    @Test fun onARouteOnlyTheUsefulPlacesShow() {
        val all = MapExtras.poiFilter(null, false, true, true, false).toString(); val few = MapExtras.poiFilter(null, false, true, true, true).toString()
        assertTrue("fast_food" !in all && "fast_food" in few && "charging_station" in few && "\"bus\"" !in few)
        assertTrue("hzp|d|travel|charging_station" in MapExtras.poiIconNames(true))
    }
}
