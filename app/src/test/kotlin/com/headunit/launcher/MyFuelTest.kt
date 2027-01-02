package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyFuelTest {
    // (as data.gov.my sends it: each week twice, the second with the changes)
    private val text = """[{"date":"2026-12-31","ron95":0.0,"ron97":0.0,"diesel":0.0,"series_type":"change_weekly","diesel_eastmsia":0.0},
        {"date":"2026-12-24","ron95":3.4,"ron97":3.8,"diesel":4.3,"series_type":"level","diesel_eastmsia":2.15},
        {"date":"2026-12-31","ron95":3.37,"ron97":3.7,"diesel":4.22,"series_type":"level","diesel_eastmsia":2.15}]"""
    @Test fun newestWeek() {
        val v = MyFuel.read(text)!!
        assertEquals(listOf("RM3.37", "RM3.70", "RM4.22"), MyFuel.at(v, LL(3.1, 101.7)).map { it.second })
        assertEquals("RM2.15", MyFuel.at(v, LL(1.55, 110.3)).last().second)
    }
    @Test fun nothingToBelieve() { assertNull(MyFuel.read("[]")); assertNull(MyFuel.read("""[{"date":"2026-12-31","ron95":0.0,"series_type":"level"}]""")) }

    @Test fun pricesShowSoonAfterStoppingAtThePump() {
        val at = LL(51.0, -1.0)
        val w = StopWatcher(); w.reached(at); w.fuel = true
        assertFalse(w.step(at, 0.0, 1_000L)); assertFalse(w.step(at, 0.0, 5_000L)); assertTrue(w.step(at, 0.0, 7_500L)); assertTrue(w.paused)
        // (any other stop: half a minute, as before)
        val o = StopWatcher(); o.reached(at); o.step(at, 0.0, 1_000L); assertFalse(o.step(at, 0.0, 7_500L))
    }
}
