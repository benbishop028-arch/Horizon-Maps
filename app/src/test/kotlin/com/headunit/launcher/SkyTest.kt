package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTest {
    @Test fun theSkyFollowsTheWeatherAndLeavesTheGroundAlone() {
        for (m in listOf(MapLight.DAY, MapLight.DAWN, MapLight.DUSK, MapLight.NIGHT)) {
            val plain = MapLight.withSettings(MapLight.look(m, false), m, false, 1f, true, null, true)
            val fair = MapLight.withSettings(MapLight.look(m, false), m, false, 1f, true, null, true, true, 2)
            // only the sky's own figures change: the light, the usual haze and the ground's tint stay
            for (i in 0 until MapLight.SIZE) if (i !in MapLight.SKY..MapLight.SKY + 2 && i < MapLight.LOW) assertEquals("$m $i", plain[i], fair[i], 0f)
            assertEquals(0f, plain[MapLight.CLOUD_A], 0f); assertTrue(fair[MapLight.CLOUD_A] > 0.9f)
            val dull = MapLight.withSky(MapLight.look(m, false), m, true, 61)
            assertTrue(dull[MapLight.COVER] > fair[MapLight.COVER])
            assertEquals(0f, MapLight.withSky(MapLight.look(m, false), m, true, 45)[MapLight.CLOUD_A], 0f)
        }
    }

    @Test fun theCloudPatternHasNoSeam() {
        val b = CloudNoise.make(); val n = CloudNoise.N
        fun v(x: Int, y: Int) = b[y * n + x].toInt() and 255
        var most = 0
        for (i in 0 until n) { most = maxOf(most, Math.abs(v(0, i) - v(n - 1, i)), Math.abs(v(i, 0) - v(i, n - 1))) }
        assertTrue("$most", most < 24)
        assertTrue(b.maxOf { it.toInt() and 255 } > 170); assertTrue(b.minOf { it.toInt() and 255 } < 90)
    }
}
