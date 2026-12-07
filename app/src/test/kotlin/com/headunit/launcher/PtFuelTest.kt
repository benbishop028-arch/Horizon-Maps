package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PtFuelTest {
    @Test fun dgegPricesAreReadInCents() {
        assertEquals(160.9, PtFuel.cents("1,609 €"), 1e-9)
        assertEquals(93.0, PtFuel.cents("0,930 €"), 1e-9)
        assertEquals(188.9, PtFuel.cents("1,889 €/litro"), 1e-9)
        assertEquals(175.0, PtFuel.cents("1.750"), 1e-9)
    }

    @Test fun unreadableOrUnbelievablePricesAreLeftOut() {
        assertTrue(PtFuel.cents(null).isNaN())
        assertTrue(PtFuel.cents("").isNaN())
        assertTrue(PtFuel.cents("— €").isNaN())
        assertTrue(PtFuel.cents("0,000 €").isNaN())
        assertTrue(PtFuel.cents("16,09 €").isNaN())
    }

    @Test fun eachFuelAsksForDgegsIds() {
        assertEquals(listOf(3201), PtFuel.ids("E10"))
        assertEquals(listOf(3400, 3201), PtFuel.ids("E5"))
        assertEquals(listOf(2101), PtFuel.ids("B7"))
        assertEquals(listOf(1120), PtFuel.ids("LPG"))
        assertTrue(PtFuel.ids("E85").isEmpty())
        assertTrue(PtFuel.ids("EV").isEmpty())
    }

    @Test fun onlyPositionsInMainlandPortugalAreKept() {
        assertTrue(PtFuel.inPortugal(41.972065, -8.640773))   // Valença
        assertTrue(PtFuel.inPortugal(37.00872, -7.9))          // Faro
        assertTrue(PtFuel.inPortugal(38.96593, -9.40785))      // Ericeira
        assertFalse(PtFuel.inPortugal(0.0, 0.0))
        assertFalse(PtFuel.inPortugal(40.4, -3.7))             // Madrid
    }

    @Test fun stationsShowTheirBrandOrTheirOwnName() {
        assertEquals("GALP", PtFuel.name("GALP", "Galp Lisboa"))
        assertEquals("Posto da Vila", PtFuel.name("Genérico", "Posto da Vila"))
        assertEquals("Posto da Vila", PtFuel.name("", "Posto da Vila"))
        assertEquals("Posto de combustível", PtFuel.name(null, null))
        assertEquals("A B", PtFuel.name("A\tB", null))
    }

    @Test fun lineBreaksCantSplitASavedLine() {
        assertEquals("A B C D", PtFuel.clean("A\tB\rC\nD"))
        assertFalse(PtFuel.name(null, "Posto A\r\nB").any { it == '\r' || it == '\n' })
    }
}
