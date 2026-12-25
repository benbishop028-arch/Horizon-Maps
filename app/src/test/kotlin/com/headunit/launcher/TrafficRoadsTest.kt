package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** With Horizon traffic on, the day map has no yellow roads that look like slow ones; nothing else about the map changes. */
class TrafficRoadsTest {
    private val yellow = listOf("#F4D58F", "#D9B666")
    private fun style(dark: Boolean, key: String?, theme: MapLibreEngine.MapTheme? = null) = MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark, key, theme = theme)

    @Test fun greyByDayWithHorizonTraffic() {
        val s = style(false, HorizonTraffic.MARK)
        for (y in yellow) assertFalse(y, y in s)
        for (g in listOf("#A3ABB4", "#8E979F")) assertTrue(g, g in s)
    }
    @Test fun yellowOtherwise() { for (k in listOf(null, "akey")) for (y in yellow) assertTrue(y, y in style(false, k)) }
    @Test fun nightIsTheSame() { assertFalse("#A3ABB4" in style(true, HorizonTraffic.MARK)) }
    @Test fun ownMainRoadColourIsKept() {
        // (every main road colour becomes the one the driver chose)
        val own = MapLibreEngine.MapTheme("own") { if (it.uppercase() in setOf("#F4D58F", "#A9B5C8")) "#123456" else it }
        assertFalse("#A3ABB4" in style(false, HorizonTraffic.MARK, own))
        assertEquals("#123456", own.fn("#F4D58F"))
    }
}
