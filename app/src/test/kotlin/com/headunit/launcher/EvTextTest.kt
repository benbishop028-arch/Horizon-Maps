package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class EvTextTest {
    private val was = L.lang
    @After fun back() { L.set(was) }
    @Before fun en() { L.set("en") }

    @Test fun cardShowsTheUseAndWhatIsLeft() {
        assertEquals(34, EvText.pct(20.4, 60.0))
        assertEquals("−34% · arrive 46%" to 0, EvText.card(34, 80, 20))
        assertEquals("−34% · arrive 20%" to 0, EvText.card(34, 54, 20))
        assertEquals("−34% · arrive 19%" to 1, EvText.card(34, 53, 20))
        assertEquals("−34% · arrive 0%" to 1, EvText.card(34, 34, 20))
        assertEquals("−34% · needs charging" to 2, EvText.card(34, 33, 20))
    }

    @Test fun theDifferenceWhileDriving() {
        assertEquals("4% less battery", EvText.diff(-4))
        assertEquals("5% more battery", EvText.diff(5))
        assertEquals("Same battery use", EvText.diff(0))
        assertEquals(-4, EvText.pct(17.4 - 19.8, 60.0))
    }

    @Test fun onlyTheUseWhenTheLevelIsNotKnown() = assertEquals("−34%" to 0, EvText.card(34, null, 20))
}
