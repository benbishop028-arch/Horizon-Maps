package com.headunit.launcher

import com.headunit.launcher.ui.numberTyped
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberTypedTest {
    @Test fun eitherDecimalMark() {
        assertEquals("5.4", numberTyped("5,4")); assertEquals("5.4", numberTyped("5.4")); assertEquals("5.", numberTyped("5,"))
        assertEquals("5.0", numberTyped("5.0")); assertEquals("", numberTyped("")); assertEquals("1.25", numberTyped("1.2.5"))
        assertEquals("6.3", numberTyped("۶٫۳")); assertEquals("64", numberTyped("64 kWh"))
    }
}
