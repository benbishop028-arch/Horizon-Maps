package com.headunit.launcher

import com.headunit.launcher.car.CarPanel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarPanelTest {
    @Test fun onlyThePlayEditionOnARecentAndroidAuto() {
        assertTrue(CarPanel.fits(7, true)); assertTrue(CarPanel.fits(8, true))
        assertFalse(CarPanel.fits(6, true)); assertFalse(CarPanel.fits(7, false))
    }
}
