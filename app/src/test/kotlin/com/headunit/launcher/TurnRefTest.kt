package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TurnRefTest {
    @Test fun theNumberOfTheRoad() {
        assertEquals("1458", TurnRef.of("1458", "Klapputveien", false))
        assertEquals("E18", TurnRef.of("E18;E39", "", false))
        assertEquals("Rv 22", TurnRef.of("", "Rv 22", false))
        assertEquals("A1(M)", TurnRef.of("", "A1(M)", true))
        assertEquals("B3065", TurnRef.of("", "Mill Lane (B3065)", true))
    }

    @Test fun noNumberNoSign() {
        assertEquals("", TurnRef.of("", "Mill Lane", true))
        assertEquals("", TurnRef.of("", "Straße des 17. Juni", false))
        assertEquals("", TurnRef.of("", "", true))
    }

    @Test fun besideOrUnderTheArrow() {
        assertEquals(0, TurnRef.side(90.0)); assertEquals(0, TurnRef.side(-90.0))
        assertEquals(1, TurnRef.side(10.0)); assertEquals(-1, TurnRef.side(-20.0)); assertEquals(1, TurnRef.side(175.0))
    }
}
