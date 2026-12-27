package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RouteNightTest {
    private fun lum(h: String) = listOf(1 to .2126, 3 to .7152, 5 to .0722).sumOf { (i, k) -> h.substring(i, i + 2).toInt(16) * k }

    @Test fun softerThenDarkerButStillClearOfTheRoads() {
        assertEquals("#2FC4F5" to "#D4F4FF", RouteNight.colours("bright", "#2FC4F5", "#D4F4FF"))
        for (c in listOf("#2FC4F5", "#2A7BE4", "#E91E8C", "#FF8A00", "#1DB954", "#8E44AD", "#E53935", "#F4C542", "#FFFFFF")) {
            val (s, se) = RouteNight.colours("soft", c, "#D4F4FF"); val (d, de) = RouteNight.colours("dark", c, "#D4F4FF")
            assertTrue(c, lum(c) > lum(s) && lum(s) > lum(d)); assertTrue(c, lum("#D4F4FF") > lum(se) + 20 && lum(se) > lum(s) && lum(de) > lum(d))
        }
        assertEquals("#802FC4F5" to "#fff", RouteNight.colours("dark", "#802FC4F5", "#fff"))
    }
}
