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
        assertFalse(MapLight.darkMap(MapLight.DAWN))
        assertFalse(MapLight.darkMap(MapLight.DAY))
    }

    @Test
    fun moonlightTintsOnlyTheNight() {
        assertEquals(MapLight.look(MapLight.DAY, false).toList(), MapLight.look(MapLight.DAY, true).toList())
        assertTrue(MapLight.look(MapLight.NIGHT, true)[MapLight.SUN + 2] > 1f)
    }
}
