package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ArrowSizeTest {
    @Test fun oldSizesStayAsBig() {
        assertEquals(100, arrowPercentOf(null, 100))
        assertEquals(100, arrowPercentOf(250, 100))    // (what was 250% is the new 100%)
        assertEquals(72, arrowPercentOf(180, 100))
        assertEquals(120, arrowPercentOf(300, 100))
        assertEquals(200, arrowPercentOf(500, 100))
        assertEquals(25, arrowPercentOf(60, 100))
    }
}
