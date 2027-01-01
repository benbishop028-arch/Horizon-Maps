package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class GarageTest {
    @Test fun aListComesBackAsItWasSaved() {
        val l = listOf(Garage.Saved("1", "My car", mapOf(PreferenceKeys.VEHICLE to "car")),
            Garage.Saved("2", "Big \"truck\", 44 t", mapOf(PreferenceKeys.VEHICLE to "lorry", PreferenceKeys.LORRY_HEIGHT to "400", "other" to "x")))
        val b = Garage.read(Garage.write(l))
        assertEquals(l.map { it.id to it.name }, b.map { it.id to it.name })
        assertFalse(b[0].lorry); assertTrue(b[1].lorry); assertEquals(400, b[1].num(PreferenceKeys.LORRY_HEIGHT, 1)); assertEquals(1650, b[1].num(PreferenceKeys.LORRY_LENGTH, 1650))
        // only what belongs to a vehicle is ever put back into the settings
        assertNull(b[1].set["other"])
    }
    @Test fun whatItRunsOnIsKeptToo() {
        val v = Garage.read(Garage.write(listOf(Garage.Saved("1", "a", mapOf(PreferenceKeys.FUEL_TYPE to "EV", PreferenceKeys.OWN_MODEL to "123|9|4.4|x.glb", "full" to "1")), Garage.Saved("2", "old", mapOf(PreferenceKeys.VEHICLE to "car")))))
        assertTrue(v[0].full); assertEquals("EV", v[0].set[PreferenceKeys.FUEL_TYPE]); assertEquals("123|9|4.4|x.glb", v[0].set[PreferenceKeys.OWN_MODEL])
        // (saved by an older version: what it doesn't say is left alone)
        assertFalse(v[1].full)
        assertEquals((Garage.KEYS + Garage.MORE).size, (Garage.KEYS + Garage.MORE).toSet().size)
    }
    @Test fun aDamagedListIsNoList() { assertTrue(Garage.read("{not a list").isEmpty()); assertTrue(Garage.read("").isEmpty()); assertTrue(Garage.read("[1,{\"name\":\"x\"}]").isEmpty()) }

    // ---- the car's Bluetooth (#909)
    private val two = listOf(Garage.Saved("1", "Golf", mapOf(PreferenceKeys.VEHICLE to "car")), Garage.Saved("2", "Kona", mapOf(PreferenceKeys.VEHICLE to "car")))
    @Test fun aLinkIsSavedAndOneCarHasOneVehicle() {
        val a = Garage.read(Garage.write(Garage.linked(two, "1", "AA:BB", "VW BT")))
        assertEquals("AA:BB", a[0].bt); assertEquals("VW BT", a[0].btName); assertEquals("", a[1].bt)
        val b = Garage.linked(a, "2", "aa:bb", "VW BT"); assertEquals("", b[0].bt); assertEquals("aa:bb", b[1].bt)
        assertEquals("", Garage.linked(b, "2", "", "")[1].btName)
    }
    @Test fun itSwitchesOnlyWhenItShould() {
        val l = Garage.linked(two, "2", "AA:BB", "Kona")
        assertEquals("2", CarBluetooth.pick(l, "1", "aa:bb", false, "")?.id)
        assertNull(CarBluetooth.pick(l, "2", "AA:BB", false, ""))      // in use already
        assertNull(CarBluetooth.pick(l, "1", "AA:BB", true, ""))       // driving a route
        assertNull(CarBluetooth.pick(l, "1", "AA:BB", false, "AA:BB")) // undone
        assertNull(CarBluetooth.pick(l, "1", "CC:DD", false, "")); assertNull(CarBluetooth.pick(l, "1", "", false, ""))
    }
}
