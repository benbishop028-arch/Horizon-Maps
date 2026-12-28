package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

/** Your 3D car is the same size wherever it is on a tilted map (#780). */
class EvenSizeTest {
    @Test fun `made up for by how far away it is`() {
        assertEquals(1f, evenSize(500f, 500f), 0f)      // following you: the map is centred on the car
        assertEquals(1.5f, evenSize(750f, 500f), 1e-6f); assertEquals(0.8f, evenSize(400f, 500f), 1e-6f)
    }
    @Test fun `never huge, and as usual when it isn't known`() {
        assertEquals(3f, evenSize(9000f, 500f), 0f); assertEquals(0.5f, evenSize(1f, 500f), 0f)
        assertEquals(1f, evenSize(-20f, 500f), 0f); assertEquals(1f, evenSize(500f, 0f), 0f)
    }
}
