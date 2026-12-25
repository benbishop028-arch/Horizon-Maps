package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The other routes' colour: easy to see by day unless one was picked in Settings. */
class AltRoutesTest {
    @Test fun `left alone it is dark with a white edge by day and pale at night`() {
        for (p in listOf("", "#C4D9E6", "#c4d9e6")) {
            assertEquals(AltRoutes.DAY, AltRoutes.colour(p, true)); assertTrue(AltRoutes.edged(p, true))
            assertEquals(AltRoutes.PALE, AltRoutes.colour(p, false)); assertFalse(AltRoutes.edged(p, false))
        }
    }

    @Test fun `a colour that was picked stays as it was`() {
        for (day in listOf(true, false)) { assertEquals("#42CFA5", AltRoutes.colour("#42CFA5", day)); assertFalse(AltRoutes.edged("#42CFA5", day)) }
    }
}
