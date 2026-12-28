package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarGrowTest {
    /** The 3D car at 100% on a phone 1080 pixels wide, and the road at 45 degrees north there. */
    private val car = 62 / 2.17
    private fun road(zoom: Double) = 26.6 * Math.pow(2.0, zoom - 19)

    @Test fun `as usual at driving zoom`() { for (z in listOf(14.0, 17.0, 19.0)) assertEquals(1.0, CarGrow.of(car, road(z), 1080.0), 0.0) }

    @Test fun `as big as a real car closer in, without a step`() {
        assertEquals(road(20.0), car * CarGrow.of(car, road(20.0), 1080.0), 1e-9)
        var was = 1.0; var z = 18.0
        while (z <= 21.0) { val g = CarGrow.of(car, road(z), 1080.0); assertTrue(g >= was && g - was < 0.03); was = g; z += 0.01 }
    }

    @Test fun `a third of the screen at most, and never smaller than it was set`() {
        assertEquals(360.0, 4.4 * car * CarGrow.of(car, road(21.0), 1080.0), 1e-6)
        assertEquals(1.0, CarGrow.of(200.0, 400.0, 1080.0), 0.0)
    }

    @Test fun `not the arrows`() { assertEquals(1.0, CarGrow.of(0.0, 400.0, 1080.0), 0.0); assertEquals(1.0, CarGrow.of(car, Double.NaN, 1080.0), 0.0) }
}
