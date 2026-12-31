package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class AlternativeTrafficTest {
    @Test fun unknownIsNotSimilarOrReversible() {
        assertEquals(2, AlternativeTraffic.compare(0.0, false))
        assertEquals(2, AlternativeTraffic.compare(500.0, false))
        assertEquals(2, AlternativeTraffic.compare(Double.NaN, true))
        assertEquals(2, AlternativeTraffic.reverse(2))
    }

    @Test fun realZeroAndThresholdsStillCompare() {
        assertEquals(0, AlternativeTraffic.compare(0.0, true))
        assertEquals(0, AlternativeTraffic.compare(120.0, true))
        assertEquals(0, AlternativeTraffic.compare(-120.0, true))
        assertEquals(-1, AlternativeTraffic.compare(-121.0, true))
        assertEquals(1, AlternativeTraffic.compare(121.0, true))
        assertEquals(-1, AlternativeTraffic.reverse(1))
    }
}
