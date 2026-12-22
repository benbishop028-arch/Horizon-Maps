package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapLightTest {
    @Test
    fun everyLookHasEveryNumber() {
        for (m in listOf(MapLight.DAY, MapLight.DAWN, MapLight.DUSK, MapLight.NIGHT)) {
            assertEquals(MapLight.SIZE, MapLight.look(m, false).size)
            assertEquals(MapLight.SIZE, MapLight.look(m, true).size)
        }
    }

    @Test
    fun aChosenLightIsKept() {
        for (c in listOf(MapLight.DAY, MapLight.DAWN, MapLight.DUSK, MapLight.NIGHT)) assertEquals(c, MapLight.resolve(c, true, 51.5, -0.1, 0L))
    }

    @Test
    fun automaticFollowsTheAppsNight() {
        assertEquals(MapLight.NIGHT, MapLight.resolve(MapLight.AUTO, true, 51.5, -0.1, System.currentTimeMillis()))
    }

    @Test
    fun automaticByDayIsDayAtNoonInSummer() {
        // 21 June 2026, 12:00 UTC, London: the sun is high
        assertEquals(MapLight.DAY, MapLight.resolve(MapLight.AUTO, false, 51.5, -0.1, 1782043200000L))
    }

    @Test
    fun nightAndDuskUseTheNightMap() {
        assertTrue(MapLight.darkMap(MapLight.NIGHT))
        assertTrue(MapLight.darkMap(MapLight.DUSK))
        assertTrue(MapLight.darkMap(MapLight.DAWN))   // (the dark dawn: the night map, to match a head unit still in dark mode)
        assertFalse(MapLight.darkMap(MapLight.DAY))
    }

    @Test
    fun theNoonSunComesFromTheSouth() {
        // 21 June 2026, 12:00 UTC, London: the sun is due south, about 62 degrees up
        val l = MapLight.withRealLight(MapLight.look(MapLight.DAY, false), MapLight.DAY, true, 51.5, -0.1, 1782043200000L)
        assertTrue(l[MapLight.AZIMUTH] in 165f..195f)
        assertEquals(28f, l[MapLight.POLAR], 1f)
    }

    @Test
    fun onlyDuskHasWarmLandmarks() {
        assertEquals(1f, MapLight.look(MapLight.DUSK, false)[MapLight.WARM], 0f)
        for (m in listOf(MapLight.DAY, MapLight.DAWN, MapLight.NIGHT)) assertEquals(0f, MapLight.look(m, true)[MapLight.WARM], 0f)
    }

    @Test
    fun shadowsEveryNight() {
        // (even with no moon in the sky: 1 January 2026, 12:00 UTC)
        val l = MapLight.withRealLight(MapLight.look(MapLight.NIGHT, false), MapLight.NIGHT, true, 51.5, -0.1, 1767268800000L)
        assertTrue(l[MapLight.SHADOW] > 0f)
        assertTrue(MapLight.look(MapLight.DAY, false)[MapLight.SHADOW] > 0f)
    }

    @Test
    fun moonlightTintsOnlyTheNight() {
        assertEquals(MapLight.look(MapLight.DAY, false).toList(), MapLight.look(MapLight.DAY, true).toList())
        assertTrue(MapLight.look(MapLight.NIGHT, true)[MapLight.SUN + 2] > 1f)
    }

    @Test
    fun moonlightCanBeSeen() {
        val plain = MapLight.look(MapLight.NIGHT, false); val moon = MapLight.look(MapLight.NIGHT, true)
        for (i in 0..2) assertTrue(moon[MapLight.SUN + i] > plain[MapLight.SUN + i] * 1.25f)
        assertTrue(moon[MapLight.SHADOW] > plain[MapLight.SHADOW] * 2f)
        assertTrue(moon[MapLight.TINT + 3] > 0.05f)
    }

    @Test
    fun aHighMoonMovesButDoesNotBlazeOnTheRoofs() {
        // 22 December 2026, Southampton: the moon crosses from the east to the west, 66 degrees up in the south at 23:00 UTC
        val night = java.time.Instant.parse("2026-12-22T19:00:00Z").toEpochMilli()
        val seen = (0..8).map { MapLight.withRealLight(MapLight.look(MapLight.NIGHT, true), MapLight.NIGHT, true, 50.9, -1.4, night + it * 3_600_000L) }
        assertEquals(97f, seen.first()[MapLight.AZIMUTH], 3f); assertEquals(181f, seen[4][MapLight.AZIMUTH], 3f); assertEquals(264f, seen.last()[MapLight.AZIMUTH], 3f)
        for (l in seen) assertTrue(l[MapLight.POLAR] in 56f..65f)
    }
}
