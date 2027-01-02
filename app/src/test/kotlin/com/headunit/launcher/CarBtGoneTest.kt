package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarBtGoneTest {
    @Test fun onlyCarKitsCountAsTheCar() {
        assertTrue(CarBtGone.carKind(0x420)); assertTrue(CarBtGone.carKind(0x408))
        // headphones, a headset, a speaker, a phone, a watch, and one that doesn't say
        for (k in listOf(0x418, 0x404, 0x414, 0x20C, 0x704, null)) assertFalse(CarBtGone.carKind(k))
    }

    @Test fun deviceNamesStayOutOfProblemReports() {
        val src = java.io.File("src/main/kotlin/com/headunit/launcher/CarBtGone.kt").readText()
        assertFalse(Regex("""\bd\.(name|alias)\b""").containsMatchIn(src))
        assertFalse(src.contains("\${d.address}"))
    }

    @Test fun aScreenHearsTheSettingUntilItCloses() {
        var n = 0
        val stop = CarBtGone.onSetting { n++ }
        CarBtGone.settingChanged(); stop(); CarBtGone.settingChanged()
        assertTrue(n == 1)
    }
}
