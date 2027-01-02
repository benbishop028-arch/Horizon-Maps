package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class FuelBrandsTest {
    private fun hit(typed: String, name: String, sub: String = "", extra: String = "", cc: String = "GB") =
        FuelBrands.hit(FuelBrands.wanted(FuelBrands.names(typed), cc), name, sub, extra)

    @Test fun matchesWholeWordsInTheNameOrBrand() {
        assertTrue(hit("Shell, Esso", "ESSO Tankstelle Nord")); assertTrue(hit("Shell, Esso", "Rontec Totton", "SHELL · SO40 3XX"))
        assertTrue(hit("BP", "Station", extra = "BP")); assertFalse(hit("BP", "bpost point"))
        assertTrue(hit("intermarche", "Intermarché Super")); assertFalse(hit("Shell", "Texaco", "12 High Street, Shell"))
        assertTrue(FuelBrands.names(" , ;").isEmpty()); assertEquals(listOf("Shell", "Esso"), FuelBrands.names("Shell,Esso, "))
    }
    @Test fun oldAndNewNames() {
        assertTrue(hit("Total", "TotalEnergies Access")); assertTrue(hit("TotalEnergies", "Total")); assertTrue(hit("Circle K", "CircleK Breda"))
        assertTrue(hit("Total", "Circle K", cc = "NL")); assertFalse(hit("Total", "Circle K", cc = "IE"))
        assertTrue(hit("Circle K", "TotalEnergies", cc = "NL")); assertFalse(hit("Circle K", "TotalEnergies", cc = "IE"))
    }
}
