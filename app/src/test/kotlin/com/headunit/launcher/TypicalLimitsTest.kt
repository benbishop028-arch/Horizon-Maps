package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypicalLimitsTest {
    private fun at(c: String, base: String, link: Boolean = false, lit: Boolean = false) = TypicalLimits.kmh(c, base, link, lit)

    @Test fun southAfricaHasItsOwnLimits() {
        assertEquals(120, at("ZA", "motorway")); assertEquals(100, at("ZA", "tertiary"))
        assertEquals(60, at("ZA", "primary", lit = true)); assertEquals(60, at("ZA", "residential"))
    }

    @Test fun unknownCountriesKeepTheOldValues() {
        for (c in listOf("", "XX")) {
            assertEquals(130, at(c, "motorway")); assertEquals(100, at(c, "trunk")); assertEquals(80, at(c, "secondary"))
            assertEquals(50, at(c, "secondary", lit = true)); assertEquals(30, at(c, "residential")); assertEquals(20, at(c, "service"))
        }
    }

    @Test fun botswanasSmallerRoadsAreSlowerThanItsMainOnes() { assertEquals(120, at("BW", "primary")); assertEquals(80, at("BW", "tertiary")); assertEquals(60, at("BW", "tertiary", lit = true)) }

    @Test fun slipRoadsAreTheSameEverywhere() {
        assertEquals(60, at("ZA", "motorway", link = true)); assertEquals(50, at("NL", "tertiary", link = true))
    }

    @Test fun townIsNeverFasterThanOpenRoad() {
        for (c in listOf("ZA", "BW", "AU", "NZ", "CA", "JP", "AR", "RU", "IE", "NL", "BE", "DE", "FR", "SE", "")) {
            val s = TypicalLimits.of(c)
            assertTrue(c, s.street <= s.town && s.town <= s.minor && s.minor <= s.main && s.main <= s.motorway)
        }
    }
}
