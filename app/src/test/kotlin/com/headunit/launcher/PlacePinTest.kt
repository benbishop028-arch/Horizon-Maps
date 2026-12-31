package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PlacePinTest {
    // Synthetic coordinates only: a building and two nearby possible entrances.
    private val building = LL(0.0, 0.0005)
    private val entrance = LL(0.0, 0.0)
    private val secondary = LL(0.0003, 0.0)
    private fun entry(pos: LL, type: String = "minor") = JSONObject().put("type", type)
        .put("position", JSONObject().put("lat", pos.lat).put("lon", pos.lon))
    private fun place() = PlacePin.fromTomTom("Example depot", "", building, JSONArray().put(entry(entrance, "main")))

    @Test fun entranceDoesNotReplacePin() {
        val p = place()
        assertEquals(entrance, p.pos); assertEquals(building, p.pinPos); assertTrue(p.onStreet)
    }
    @Test fun mainEntranceStillWinsOverSecondary() {
        val p = PlacePin.fromTomTom("Depot", "", building, JSONArray().put(entry(secondary)).put(entry(entrance, "main")))
        assertEquals(entrance, p.pos); assertEquals(building, p.pinPos)
    }
    @Test fun missingOrFarEntranceLeavesOriginal() {
        for (eps in listOf(null, JSONArray(), JSONArray().put(entry(LL(0.0, 0.02), "main")))) {
            val p = PlacePin.fromTomTom("Depot", "", building, eps)
            assertEquals(building, p.pos); assertEquals(building, p.pinPos); assertFalse(p.onStreet)
        }
    }
    @Test fun snappingEndOrStopKeepsOriginalPin() {
        val original = Place("Example stop", "", building)
        val snapped = original.copy(pos = entrance)
        assertEquals(building, snapped.pinPos); assertEquals(entrance, snapped.pos)
        assertEquals(building, snapped.copy(pos = secondary).pinPos)
    }
    @Test fun savedPlaceRoundTripKeepsBothPoints() {
        val p = place(); val o = PlacePin.write(p)
        val restored = PlacePin.read(JSONObject(o.toString()))
        assertEquals(entrance, restored.pos); assertEquals(building, restored.pinPos)
        assertEquals("Example depot", restored.name)
        // Older readers still see the same routing coordinates.
        assertEquals(entrance.lat, o.getDouble("la"), 0.0); assertEquals(entrance.lon, o.getDouble("lo"), 0.0)
    }
    @Test fun oldDataStillLoadsWithoutExtraFields() {
        val o = JSONObject().put("n", "Old").put("s", "").put("la", entrance.lat).put("lo", entrance.lon)
        val p = PlacePin.read(o)
        assertEquals(entrance, p.pinPos); assertEquals(entrance, p.pos)
        assertFalse(PlacePin.write(p).has("pla")); assertFalse(PlacePin.write(p).has("plo"))
    }
    @Test fun incompleteOrInvalidPinFallsBack() {
        val o = PlacePin.write(Place("Example", "", entrance))
        assertEquals(entrance, PlacePin.read(o.put("pla", building.lat)).pinPos)
        assertEquals(entrance, PlacePin.read(o.put("pla", 100).put("plo", building.lon)).pinPos)
        assertEquals(entrance, PlacePin.read(o.put("pla", "bad").put("plo", building.lon)).pinPos)
    }
    @Test fun reusedResumeJsonDoesNotKeepPreviousPin() {
        val o = PlacePin.write(place()).put("t", 123)
        PlacePin.write(Place("New destination", "", secondary), o)
        assertFalse(o.has("pla")); assertFalse(o.has("plo")); assertEquals(123, o.getInt("t"))
        assertEquals(secondary, PlacePin.read(o).pinPos)
    }
    @Test fun phoneToAndroidAutoSavedTripRetainsDestinationAndStopPins() {
        val dest = place(); val stop = Place("Example stop", "", secondary).copy(pos = entrance)
        val trip = SavedTrip.read(SavedTrip.write(dest, listOf(stop), "Example road", 1L), 2L)!!
        assertEquals(building, trip.dest.pinPos); assertEquals(entrance, trip.dest.pos)
        assertEquals(secondary, trip.stops.single().pinPos); assertEquals(entrance, trip.stops.single().pos)
    }
}
