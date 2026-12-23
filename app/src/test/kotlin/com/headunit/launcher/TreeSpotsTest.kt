package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TreeSpotsTest {
    @Test fun noTreeStandsInALampOrAnotherTree() {
        val x = doubleArrayOf(0.0, 1.5, 40.0, 80.0); val y = doubleArrayOf(0.0, 0.0, 0.0, 0.0); val k = intArrayOf(0, 0, 1, 0)
        TreeSpots.settle(x, y, k, DoubleArray(4) { 1.0 }, longArrayOf(0, 1, 2, 3), doubleArrayOf(42.5, 0.0, 90.0, 80.0, 1.0, 0.0))
        assertEquals(listOf(0, -1, TreeSpots.YOUNG, -1), k.toList())
    }
}
