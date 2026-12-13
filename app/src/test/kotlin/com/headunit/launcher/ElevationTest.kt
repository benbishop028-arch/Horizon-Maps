package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ElevationTest {
    private fun argb(h: Double): Int { val v = ((h + 32768.0) * 256.0).toInt(); return (255 shl 24) or ((v shr 16 and 255) shl 16) or ((v shr 8 and 255) shl 8) or (v and 255) }

    @Test fun terrariumColoursDecodeToMetres() {
        assertEquals(0.0f, Elevation.metres(argb(0.0)), 1e-3f)
        assertEquals(1234.5f, Elevation.metres(argb(1234.5)), 1e-2f)
        assertEquals(-50.25f, Elevation.metres(argb(-50.25)), 1e-2f)
    }

    @Test fun tileGridMatchesTheWebMapGrid() {
        assertEquals(1.0, Elevation.tileX(0.0, 1), 1e-9)
        assertEquals(1.0, Elevation.tileY(0.0, 1), 1e-9)
        assertEquals(0.0, Elevation.tileX(-180.0, 5), 1e-9)
        assertEquals(1.0, Elevation.tileX(-90.0, 2), 1e-9)
    }

    @Test fun zoomIsCoarserForLongerRoutes() {
        assertEquals(12, Elevation.zoomFor(10_000.0))
        assertEquals(11, Elevation.zoomFor(100_000.0))
        assertEquals(10, Elevation.zoomFor(400_000.0))
    }

    @Test fun samplingInterpolatesBetweenPixels() {
        // zoom 0 is one tile; a height that rises 1 m per pixel eastwards: at the middle of the world (lon 0) that is x = 128 => pixel centre 127.5
        val t = FloatArray(256 * 256) { (it % 256).toFloat() }
        val h = Elevation.sample(listOf(LL(0.0, 0.0), LL(0.0, 90.0)), 0) { _, _ -> t }!!
        assertEquals(127.5, h[0], 1e-6)
        assertEquals(191.5, h[1], 1e-6)
    }

    @Test fun aMissingTileGivesNothing() {
        assertNull(Elevation.sample(listOf(LL(0.0, 0.0), LL(1.0, 1.0)), 3) { _, _ -> null })
    }
}
