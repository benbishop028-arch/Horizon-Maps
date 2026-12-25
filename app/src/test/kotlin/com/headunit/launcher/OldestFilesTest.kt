package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class OldestFilesTest {
    @Test fun oldestGoFirst() {
        val age = mapOf("a" to 30L, "b" to 10L, "c" to 20L)
        assertEquals(listOf("b", "c"), BuildingTiles.oldest(age.keys.toList(), 2) { age.getValue(it) })
        assertEquals(emptyList<String>(), BuildingTiles.oldest(age.keys.toList(), -5) { 0L })
    }

    /** The crash of 1.0.1388: the ages changed while they were being sorted. */
    @Test fun agesChangingMeanwhileDoNotCrash() {
        val rnd = java.util.Random(1); val items = (0 until 4000).toList()
        repeat(50) { assertEquals(100, BuildingTiles.oldest(items, 100) { rnd.nextLong() }.size) }
    }
}
