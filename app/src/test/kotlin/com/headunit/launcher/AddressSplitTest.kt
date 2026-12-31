package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddressSplitTest {
    @Test fun streetThenTown() {
        assertEquals("22 Station Road" to "Romsey, SO51 8DP", TomTomRest.splitAddress("22 Station Road, Romsey, SO51 8DP"))
        assertEquals("Romsey" to "", TomTomRest.splitAddress(" Romsey "))
        assertNull(TomTomRest.splitAddress(""))
    }
}
