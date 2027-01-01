package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Slovenia's fuel prices (#912), from an answer as goriva.si gives it. */
class SiFuelTest {
    private val page = JSONObject("""{"count":2,"next":null,"results":[
        {"pk":2048,"name":"PETROL LJUBLJANA - TIVOLSKA","address":"TIVOLSKA CESTA 43","lat":46.0580724,"lng":14.50344546,"prices":{"95":1.577,"dizel":1.725,"98":null,"100":1.884,"avtoplin-lpg":0.995},"distance":934.1},
        {"pk":1,"name":"MOL","address":"","lat":46.1,"lng":14.5,"prices":{"95":1.57,"dizel":null,"98":null,"100":null,"avtoplin-lpg":null},"distance":9000.0}]}""")

    @Test fun eachFuelFindsItsPrice() {
        val u = EuFuel.slovenian(page, "E10")
        assertEquals(listOf("Petrol Ljubljana - Tivolska", "Mol"), u.map { it.name }); assertEquals(157.7, u[0].cents, 0.01)
        assertEquals("Tivolska Cesta 43", u[0].sub); assertEquals(14.50344546, u[0].pos.lon, 1e-9)
        assertEquals(listOf(188.4, 157.0), EuFuel.slovenian(page, "E5").map { Math.round(it.cents * 10) / 10.0 })
        assertEquals(1, EuFuel.slovenian(page, "B7").size); assertEquals(99.5, EuFuel.slovenian(page, "LPG").single().cents, 0.01)
    }
    @Test fun anEmptyAnswerIsNoStations() { assertTrue(EuFuel.slovenian(JSONObject("{}"), "E10").isEmpty()) }
}
