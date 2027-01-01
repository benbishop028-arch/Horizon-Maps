package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SignColoursTest {
    @Test fun ukMotorwaysBlueOtherRoadsGreen() {
        assertEquals(0xFF0065B3, SignColours.card("GB", true)?.first)
        assertEquals(0xFF00703C, SignColours.card("gb", false)?.first)
    }

    @Test fun swedenMotorwaysGreenOtherRoadsBlue() {
        assertEquals(0xFF007A3D, SignColours.card("SE", true)?.first)
        assertEquals(0xFF0B4EA2, SignColours.card("SE", false)?.first)
        assertEquals(0xFF007A3D, SignColours.card("CZ", true)?.first)
    }

    @Test fun norwayAndPolandMotorwaysBlueOtherRoadsGreen() {
        assertEquals(0xFF0065B3, SignColours.card("NO", true)?.first)
        assertEquals(0xFF00703C, SignColours.card("NO", false)?.first)
        assertEquals(0xFF0065B3, SignColours.card("PL", true)?.first)
        assertEquals(0xFF00703C, SignColours.card("PL", false)?.first)
    }

    @Test fun lightSignsAndUnknownCountriesKeepTheUsualColour() {
        assertEquals(0xFF0065B3, SignColours.card("DE", true)?.first)
        assertNull(SignColours.card("DE", false))   // yellow signs: the card stays green
        assertNull(SignColours.card("US", true))
        assertNull(SignColours.card("", false))
    }

    @Test fun theRoadNameHasLightSignsToo() {
        assertEquals(0xFF006B54 to 0xFFFFFFFF, SignColours.name("us", false))
        assertEquals(0xFFFFCC00 to 0xFF111111, SignColours.name("NL", false))
        assertEquals(0xFF0065B3 to 0xFFFFFFFF, SignColours.name("NL", true))
        assertEquals(0xFF00703C to 0xFFFFFFFF, SignColours.name("GB", false))
        assertNull(SignColours.name("", false))
    }
}
