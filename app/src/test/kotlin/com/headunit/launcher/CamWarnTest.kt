package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CamWarnTest {
    @Test fun `the distance chosen, or further at speed`() {
        assertEquals(500.0, CamWarn.at("normal", 13.4), 0.0); assertEquals(1000.0, CamWarn.at("far", 13.4), 0.0)
        assertEquals(648.0, CamWarn.at("normal", 36.0), 0.1); assertEquals(1000.0, CamWarn.at("far", 36.0), 0.0)
    }

    /** The roads by the camera never come (no signal): the warning still comes in good time, not at 250 m. */
    @Test fun `a lookup that fails does not make the warning late`() {
        for (choice in listOf("normal", "far")) for (kmh in 20..160 step 10) {
            val sp = kmh / 3.6; val at = CamWarn.at(choice, sp); var d = 3000.0
            while (d > 0 && (d > at || CamWarn.wait(d, at, sp))) d -= sp
            assertTrue("$choice $kmh km/h: $d m", d >= at - maxOf(40.0, sp * 2.0) - sp - 0.01)
            assertTrue("$choice $kmh km/h: $d m", d > 420.0)
        }
    }

    @Test fun `every language has the words`() {
        for (c in "nl de fr es esar esmx it pt ptbr pl th ja id bg sl ro eu zh zhhk zhs el cs fi sk da hr bs sr ms hu tr ar he ur sv kn mr nb ru uk vi ml ta te ko ca mk sq".split(" "))
            assertEquals(c, 2, I18nCamDistance.rows(c).size)
    }
}
