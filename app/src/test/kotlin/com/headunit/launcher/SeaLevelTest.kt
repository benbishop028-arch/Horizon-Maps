package com.headunit.launcher

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeaLevelTest {
    @Test fun readsTheHeightAboveSeaLevel() {
        assertEquals(545.4, SeaLevel.ofNmea("\$GPGGA,123519,4807.038,N,01131.000,E,1,08,0.9,545.4,M,46.9,M,,*47")!!, 1e-6)
        assertEquals(-3.2, SeaLevel.ofNmea("\$GNGGA,123519,5230.000,N,00450.000,E,2,08,0.9,-3.2,M,43.0,M,,*47")!!, 1e-6)
    }

    @Test fun otherMessagesAndNoPositionGiveNothing() {
        assertNull(SeaLevel.ofNmea("\$GPGGA,123519,,,,,0,00,,,M,,M,,*47"))
        assertNull(SeaLevel.ofNmea("\$GPRMC,123519,A,4807.038,N,01131.000,E,022.4,084.4,230394,003.1,W*6A"))
        assertNull(SeaLevel.ofNmea("\$GPGGA,1"))
        assertNull(SeaLevel.ofNmea(""))
    }

    @Test fun roundedAndSteady() {
        assertEquals(1240, SeaLevel.shown(1238.4, null, false))
        assertEquals(1240, SeaLevel.shown(1243.5, 1240, false))
        assertEquals(1245, SeaLevel.shown(1244.5, 1240, false))
        assertEquals(330, SeaLevel.shown(100.0, null, true))
        // (switched to feet: the old figure isn't kept)
        assertEquals(-10, SeaLevel.shown(-3.0, null, true))
        assertEquals("1,240 m", SeaLevel.text(1240, false, Locale.UK))
        assertEquals("330 ft", SeaLevel.text(330, true, Locale.UK))
    }
}
