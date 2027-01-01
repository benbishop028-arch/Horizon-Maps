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
}
