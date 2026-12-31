package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneHeatTest {
    @Test fun amberFromFortyAndRedFromFortyFive() {
        assertEquals(listOf(0, 0, 1, 1, 2), listOf(312, 399, 400, 449, 450).map { PhoneHeat.level(it) })
        assertEquals("41°", PhoneHeat.text(412, false)); assertEquals("106°", PhoneHeat.text(412, true)); assertEquals("-5°", PhoneHeat.text(-50, false))
    }
}
