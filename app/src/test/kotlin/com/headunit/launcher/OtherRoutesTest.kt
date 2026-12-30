package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtherRoutesTest {
    @Test fun aLittleLongerIsOffered() { assertTrue(OfflineRouter.worthOffering(600.0, 960.0)); assertTrue(OfflineRouter.worthOffering(3600.0, 4200.0)) }
    @Test fun longTripsHaveOtherWaysToo() { assertTrue(OfflineRouter.othersUpTo(true) > 1_000_000.0); assertTrue(OfflineRouter.othersUpTo(false) > 300_000.0) }
    @Test fun farLongerOrEmptyIsNot() { assertFalse(OfflineRouter.worthOffering(600.0, 1100.0)); assertFalse(OfflineRouter.worthOffering(600.0, 0.0)) }
}
