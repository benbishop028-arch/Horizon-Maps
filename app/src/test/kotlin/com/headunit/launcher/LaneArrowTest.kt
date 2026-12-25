package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaneArrowTest {
    @Test fun aSharpTurnsHeadStaysClearOfItsStem() {
        for (ang in listOf(-180f, -135f, 135f, 180f)) {
            val a = LaneArrow.of(ang, 32f, 74f, 44f, 26f, 10f)
            // (both lines are 12 wide with their outline)
            for (i in a.head.indices step 2) assertTrue("$ang", Math.abs(a.head[i] - a.shaft[0]) > 12f)
            for (l in listOf(a.shaft, a.head)) for (i in l.indices step 2) { assertTrue("$ang", l[i] in 6f..58f); assertTrue("$ang", l[i + 1] in 6f..74f) }
        }
    }

    @Test fun otherTurnsAreAsBefore() {
        val a = LaneArrow.of(0f, 32f, 74f, 44f, 26f, 10f)
        assertEquals(listOf(32f, 74f, 32f, 44f, 32f, 18f), a.shaft.toList())
        assertEquals(listOf(22f, 28f, 32f, 18f, 42f, 28f), a.head.toList())
    }
}
