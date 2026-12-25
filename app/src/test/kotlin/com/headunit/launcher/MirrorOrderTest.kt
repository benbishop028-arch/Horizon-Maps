package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MirrorOrderTest {
    @Test fun `the turn arrow goes under the signs and over the lines`() {
        val ids = listOf("dl-stop", "dl-giveway", "dl-route", "dl-flow", "dl-turn-line", "dl-turn-head", "dl-hazard")
        val symbols = setOf("dl-stop", "dl-giveway", "dl-turn-head", "dl-hazard")
        val o = mirrorOrder(ids.map { it.startsWith("dl-turn") }, ids.map { it in symbols }).map { ids[it] }
        assertEquals(ids.toSet(), o.toSet()); assertEquals(ids.size, o.size)
        assertTrue(o.indexOf("dl-turn-head") < o.indexOf("dl-giveway"))
        assertTrue(o.indexOf("dl-turn-head") < o.indexOf("dl-stop"))
        assertTrue(o.indexOf("dl-flow") < o.indexOf("dl-turn-line"))
        assertTrue(o.indexOf("dl-turn-line") < o.indexOf("dl-turn-head"))
    }

    @Test fun `the green lane and turn arrow are under road numbers, signs are not`() {
        for (id in listOf("dl-lane-glow", "dl-lane-green", "dl-turn-line", "dl-turn-head", "dl-flow-line")) assertTrue(id, paintedOnRoad(id))
        for (id in listOf("dl-giveway", "dl-stop", "dl-signals", "dl-lim", "dl-lanes-on", "dl-lanesign-l", "dl-hazards")) assertTrue(id, !paintedOnRoad(id))
    }
}
