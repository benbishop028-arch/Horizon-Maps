package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class TileRoadsTest {
    private class W { val o = ByteArrayOutputStream()
        fun v(n: Int): W { var x = n; while (x > 127) { o.write(x and 127 or 128); x = x ushr 7 }; o.write(x); return this }
        fun sub(f: Int, b: ByteArray): W { v(f shl 3 or 2); v(b.size); o.write(b); return this }
        fun num(f: Int, n: Int): W { v(f shl 3); return v(n) }
        fun out() = o.toByteArray() }
    private fun z(n: Int) = (n shl 1) xor (n shr 31)
    private fun ints(vararg n: Int) = W().also { w -> n.forEach { w.v(it) } }.out()

    /** A tile holding one layer: features of (kind, tags, geometry). */
    private fun layer(name: String, keys: List<String>, values: List<Any>, feats: List<Triple<Int, IntArray, IntArray>>): ByteArray {
        val l = W().sub(1, name.toByteArray())
        for ((t, tags, g) in feats) l.sub(2, W().sub(2, ints(*tags)).num(3, t).sub(4, ints(*g)).out())
        keys.forEach { l.sub(3, it.toByteArray()) }
        values.forEach { l.sub(4, if (it is String) W().sub(1, it.toByteArray()).out() else W().num(5, it as Int).out()) }
        return W().sub(3, l.num(5, 4096).out()).out()
    }

    @Test fun readsRoadsAndParks() {
        val line = intArrayOf(9, z(0), z(0), 10, z(4096), z(0))
        val ring = intArrayOf(9, z(0), z(0), 26, z(1000), z(0), z(0), z(1000), z(-1000), z(0), 15)
        val tile = layer("transportation", listOf("class", "ramp", "brunnel"), listOf("motorway", 1, "tunnel", "path"),
                listOf(Triple(2, intArrayOf(0, 0, 1, 1), line), Triple(2, intArrayOf(0, 0, 2, 2), line), Triple(2, intArrayOf(0, 3), line))) +
            layer("water", listOf("class"), listOf("lake"), listOf(Triple(3, intArrayOf(0, 0), ring))) +
            layer("landuse", listOf("class"), listOf("park", "retail"), listOf(Triple(3, intArrayOf(0, 0), ring), Triple(3, intArrayOf(0, 1), ring)))
        val p = TileRoads.read(tile, 8192, 8192, 14)
        assertEquals(2, p.lines.size); assertEquals("motorway", p.lines[0].cls); assertTrue(p.lines[0].ramp); assertFalse(p.lines[0].tunnel); assertTrue(p.lines[1].tunnel)
        // (the tile just south-east of 0, 0: its top edge is the equator)
        assertEquals(0.0, p.lines[0].pts[0], 1e-9); assertEquals(0.0, p.lines[0].pts[1], 1e-9); assertEquals(360.0 / 16384, p.lines[0].pts[2], 1e-9)
        assertEquals(1, p.areas.size); val r = p.areas[0].rings[0]
        assertEquals(10, r.size); assertEquals(r[0], r[8], 0.0); assertEquals(r[1], r[9], 0.0)
    }

    @Test fun readsEveryHouseWithTheSameNumber() {
        val two = intArrayOf(17, z(2048), z(0), z(2048), z(4096))
        val n = TileRoads.readNumbers(layer("housenumber", listOf("housenumber"), listOf("5"), listOf(Triple(1, intArrayOf(0, 0), two))), 8192, 8192, 14)
        assertEquals(listOf("5", "5"), n.map { it.text })
        assertEquals(180.0 / 16384, n[0].lon, 1e-9); assertEquals(0.0, n[0].lat, 1e-9); assertEquals(360.0 / 16384, n[1].lon, 1e-9)
    }

    @Test fun readsTheMotorwayJunctions() {
        val at = intArrayOf(9, z(2048), z(4096))
        val n = TileRoads.readJunctions(layer("transportation_name", listOf("subclass", "name", "ref"), listOf("junction", "Rzeszów Wschód", "", "footway"),
            listOf(Triple(1, intArrayOf(0, 0, 1, 1), at), Triple(1, intArrayOf(0, 3, 1, 1), at), Triple(1, intArrayOf(0, 0), at))), 8192, 8192, 14)
        assertEquals(1, n.size); assertEquals("Rzeszów Wschód", n[0].name); assertEquals("", n[0].ref); assertEquals(180.0 / 16384, n[0].lon, 1e-9)
    }

    @Test fun aHotSpellIsForgottenAfterTwoWeeks() {
        assertTrue(DeviceClass.stillHot(100, 110)); assertFalse(DeviceClass.stillHot(100, 115)); assertFalse(DeviceClass.stillHot(-1, 5))
    }

    @Test fun roadsHaveTheirNames() {
        val main = intArrayOf(9, z(0), z(0), 10, z(1000), z(0)); val side = intArrayOf(9, z(500), z(20), 10, z(0), z(900)); val far = intArrayOf(9, z(0), z(3000), 10, z(1000), z(0))
        // (the names' lines are joined up differently: this one carries on past the end of the road's own)
        val long = intArrayOf(9, z(0), z(1), 18, z(700), z(0), z(1500), z(0))
        val tile = layer("transportation", listOf("class"), listOf("primary", "minor"), listOf(Triple(2, intArrayOf(0, 0), main), Triple(2, intArrayOf(0, 1), side), Triple(2, intArrayOf(0, 0), far))) +
            layer("transportation_name", listOf("class", "name", "ref"), listOf("primary", "Heron Road", "16", "minor", "Side Street", "148"),
                listOf(Triple(2, intArrayOf(0, 0, 1, 1, 2, 2), long), Triple(2, intArrayOf(0, 3, 1, 4), side), Triple(2, intArrayOf(0, 0, 2, 5), far)))
        assertEquals(listOf("Heron Road", "Side Street", "148"), TileRoads.read(tile, 8192, 8192, 14).lines.map { it.name })
        assertEquals(listOf("", "", ""), TileRoads.read(tile, 8192, 8192, 14, names = false).lines.map { it.name })
    }

    @Test fun namesBeforeNumbersExceptOnMotorways() {
        assertEquals("Bank Street", RoadLabel.of("primary", "Bank Street", "31")); assertEquals("Airport Parkway", RoadLabel.of("trunk", "Airport Parkway", "79"))
        assertEquals("A33", RoadLabel.of("primary", "", "A33;A35")); assertEquals("417", RoadLabel.of("motorway", "Queensway", "417"))
        assertEquals("Queensway", RoadLabel.of("motorway", "Queensway", "")); assertEquals("", RoadLabel.of("minor", "", ""))
    }
}
