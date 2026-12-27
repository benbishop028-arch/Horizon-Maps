package com.headunit.launcher

import com.headunit.launcher.ui.CarPlaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarPlacesTest {
    @Test fun theUsualFiveAndTheOneAskedFor() {
        assertEquals(listOf("fuel", "charging", "food", "coffee", "parking"), CarPlaces.kinds("fuel", false))
        assertEquals(listOf("fuel", "charging", "food", "coffee", "parking", "toilets"), CarPlaces.kinds("toilets", false))
        assertEquals(listOf("charging", "food", "coffee", "parking"), CarPlaces.kinds("charging", true))
    }

    @Test fun foldersStayOnAndroidAutosList() {
        assertFalse(CarPlaces.takes("places")); assertFalse(CarPlaces.takes("places:Work")); assertFalse(CarPlaces.takes("tracks"))
        assertTrue(CarPlaces.takes("fuel"))
    }

    @Test fun aDragMovesTheMapWhenThereIsNothingToScroll() {
        CarPlaces.open = false; CarPlaces.scroll = { true }
        assertFalse(CarPlaces.scrollBy(5f))
        CarPlaces.open = true
        assertTrue(CarPlaces.scrollBy(5f))
        CarPlaces.scroll = { false }
        assertFalse(CarPlaces.scrollBy(5f))
        CarPlaces.open = false; CarPlaces.scroll = null
    }
}
