package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Android Auto's cards "By steering wheel" (#811): on the driver's side. */
class DriverSideTest {
    @Test fun `by the setting, else by the country`() {
        assertFalse(driverOnRight("lhd", "GB")); assertTrue(driverOnRight("rhd", "DE"))
        assertFalse(driverOnRight("", "DE")); assertTrue(driverOnRight("", "gb")); assertFalse(driverOnRight("", ""))
    }
}
