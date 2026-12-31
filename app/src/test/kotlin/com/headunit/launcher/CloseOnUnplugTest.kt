package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

/** "Close the app when Android Auto disconnects" (#705). */
class CloseOnUnplugTest {
    @Test fun `a short dropout closes nothing, and a late wake-up only ends the trip`() {
        assertEquals("wait", CloseOnUnplug.step(null))
        assertEquals("wait", CloseOnUnplug.step(4_000L))
        assertEquals("close", CloseOnUnplug.step(10_000L))
        assertEquals("end", CloseOnUnplug.step(600_000L))
    }
}
