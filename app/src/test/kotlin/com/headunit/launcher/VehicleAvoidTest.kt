package com.headunit.launcher

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Routes › Avoid, on routes made on the device: it did nothing there before. */
class VehicleAvoidTest {
    @After fun back() { Vehicle.avoid = emptyList(); Vehicle.lorry = false }
    private fun ask(cost: String) = JSONObject().also { Vehicle.valhalla(it) }.let { it to it.getJSONObject("costing_options").getJSONObject(cost) }

    @Test fun `tolls, ferries, car trains and unpaved roads are kept off, for a car and a lorry`() {
        Vehicle.avoid = listOf("tollRoads", "ferries", "carTrains", "unpavedRoads")
        for (lorry in listOf(false, true)) {
            Vehicle.lorry = lorry
            val (req, o) = ask(if (lorry) "truck" else "auto")
            for (k in listOf("exclude_tolls", "exclude_ferries", "exclude_unpaved")) assertTrue(k, o.getBoolean(k))
            for (k in listOf("use_tolls", "use_ferry", "use_rail_ferry")) assertEquals(k, 0.0, o.getDouble(k), 0.0)
            // only the gravel let back in, then the rest: still "rather not"
            assertTrue(Vehicle.loosen(req, listOf("exclude_unpaved"))); assertFalse(o.has("exclude_unpaved")); assertTrue(o.has("exclude_tolls"))
            assertTrue(Vehicle.loosen(req)); assertFalse(o.has("exclude_tolls")); assertFalse(o.has("exclude_ferries")); assertEquals(0.0, o.getDouble("use_tolls"), 0.0)
            assertFalse(Vehicle.loosen(req))
        }
    }

    @Test fun `only what was chosen`() {
        Vehicle.avoid = listOf("ferries"); val (_, o) = ask("auto")
        assertTrue(o.has("exclude_ferries")); assertFalse(o.has("exclude_tolls")); assertFalse(o.has("exclude_unpaved"))
        assertFalse(Vehicle.loosen(JSONObject()))
    }

    @Test fun `not miles round to miss a little gravel`() {
        assertTrue(Vehicle.worthGravel(3600.0, 900.0)); assertFalse(Vehicle.worthGravel(1000.0, 900.0)); assertFalse(Vehicle.worthGravel(1000.0, 0.0))
    }

    @Test fun `the tunnel code goes with a lorry's hazardous load only`() {
        try {
            Vehicle.lorry = true; Vehicle.hazmat = true; Vehicle.adr = "C"
            assertTrue(Vehicle.tomtom().contains("&vehicleAdrTunnelRestrictionCode=C"))
            Vehicle.adr = ""; assertFalse(Vehicle.tomtom().contains("Tunnel"))
            Vehicle.adr = "C"; Vehicle.hazmat = false; assertFalse(Vehicle.tomtom().contains("Tunnel"))
            Vehicle.hazmat = true; Vehicle.lorry = false; assertFalse(Vehicle.tomtom().contains("Tunnel"))
        } finally { Vehicle.adr = ""; Vehicle.hazmat = false }
    }
}
