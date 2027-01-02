package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EvTextTest {
    private val was = L.lang
    @After fun back() { L.set(was) }
    @Before fun en() { L.set("en") }

    @Test fun cardShowsWhatIsLeft() {
        assertEquals(34, EvText.pct(20.4, 60.0))
        assertEquals("arrive 46%" to 0, EvText.arrive(46, 20))
        assertEquals("arrive 20%" to 0, EvText.arrive(20, 20))
        assertEquals("arrive 19%" to 1, EvText.arrive(19, 20))
        assertEquals("arrive 0%" to 1, EvText.arrive(0, 20))
        assertEquals("needs charging" to 2, EvText.arrive(-1, 20))
    }

    @Test fun theDifferenceWhileDriving() {
        assertEquals("4% less battery", EvText.diff(-4))
        assertEquals("5% more battery", EvText.diff(5))
        assertEquals("Same battery use", EvText.diff(0))
        assertEquals(-4, EvText.pct(17.4 - 19.8, 60.0))
    }

    @Test fun whatIsLeftHasNoStrayDotInAnyLanguage() {
        for ((code, _) in L.supported) { L.set(code); val t = EvText.arrive(46, 20).first; assertTrue("$code: $t", "46%" in t && "·" !in t && t == t.trim()) }
    }
}
