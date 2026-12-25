package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MetWeatherTest {
    @Test fun `our server's weather`() {
        val f = Weather.metForecast("""{"format":1,"now":[13.1,3],"hours":[[1798120800,13.1,3,-1],[1798124400,12,61,45]]}""")
        assertEquals(13.1, f.temp, 0.0); assertEquals(3, f.code); assertEquals(listOf(-1, 45), f.hours.map { it.rain }); assertEquals(61, f.hours[1].code); assertTrue(f.hours[0].label.matches(Regex("\\d\\d:00")))
        assertThrows(Exception::class.java) { Weather.metForecast("""{"now":[1,2],"hours":[]}""") }
    }
}
