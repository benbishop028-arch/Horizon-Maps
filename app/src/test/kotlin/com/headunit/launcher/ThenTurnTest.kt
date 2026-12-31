package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Next turn on the turn card: When close" (#809). */
class ThenTurnTest {
    @Test fun `only near the first turn, and only if the second follows it closely`() {
        assertFalse(ThenTurn.close(100.0, 5000.0, 14.0, false))
        assertTrue(ThenTurn.close(100.0, 290.0, 14.0, false))
        assertFalse(ThenTurn.close(900.0, 100.0, 14.0, false))
        assertTrue(ThenTurn.close(400.0, 600.0, 33.0, false))
    }

    @Test fun `it says how far on the turn after is, #887`() {
        assertEquals("Then turn left in 150 m · Mill Lane", ThenTurn.words("TURN_LEFT", 0, "Mill Lane", 150.0, false))
        assertEquals("Then turn left in 150 m", ThenTurn.words("TURN_LEFT", 0, "", 150.0, false))
        assertEquals("Then turn left onto Mill Lane", ThenTurn.words("TURN_LEFT", 0, "Mill Lane", 0.0, false))
        assertEquals("Then A3057 in 150 m", ThenTurn.road("A3057", 150.0, false))
    }

    @Test fun `once up it stays, even if you slow down`() = assertTrue(ThenTurn.close(400.0, 500.0, 5.0, true))
}
