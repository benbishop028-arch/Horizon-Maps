package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream

/** Extra buildings that stand on a main road are really lorries and overhead signs, and aren't drawn (#781). */
class ExtraBuildingsRoadTest {
    private class W { val o = ByteArrayOutputStream()
        fun v(x: Int): W { var n = x; while (n and 0x7F.inv() != 0) { o.write(n and 0x7F or 0x80); n = n ushr 7 }; o.write(n); return this }
        fun num(f: Int, x: Int) = v(f shl 3).v(x)
        fun sub(f: Int, b: ByteArray): W { v(f shl 3 or 2).v(b.size); o.write(b); return this }
        fun out(): ByteArray = o.toByteArray() }
    private fun ints(vararg a: Int) = W().also { w -> a.forEach { w.v(it) } }.out()
    private fun z(n: Int) = (n shl 1) xor (n shr 31)

    /** A piece of map with one road straight across it, 2000 units down. */
    private fun road(cls: String, ramp: Boolean = false, tunnel: Boolean = false, to: Int = 4096): ByteArray {
        val l = W().sub(1, "transportation".toByteArray())
        val tags = ArrayList<Int>().apply { add(0); add(0); if (ramp) { add(1); add(1) }; if (tunnel) { add(2); add(2) } }.toIntArray()
        l.sub(2, W().sub(2, ints(*tags)).num(3, 2).sub(4, ints(9, z(0), z(2000), 10, z(to), z(0))).out())
        for (k in listOf("class", "ramp", "brunnel")) l.sub(3, k.toByteArray())
        l.sub(4, W().sub(1, cls.toByteArray()).out()).sub(4, W().num(5, 1).out()).sub(4, W().sub(1, "tunnel".toByteArray()).out())
        return W().sub(3, l.num(5, 4096).out()).out()
    }
    private fun box(x: Int, y: Int, w: Int = 40, h: Int = 10) = BuildingMesh.Bld(listOf(intArrayOf(x, y, x + w, y, x + w, y + h, x, y + h)), 5.0, 0.0)
    /** How many of these stay ([unit]: half a metre in one of the map's units). */
    private fun left(tile: ByteArray, vararg b: BuildingMesh.Bld) = ExtraBuildings.offRoad(b.toList(), tile, 4096, 0.5).size

    @Test fun `a lorry on the motorway goes, a house beside it stays`() {
        val m = road("motorway")
        assertEquals(0, left(m, box(1000, 1995)))                    // on the line
        assertEquals(0, left(m, box(1000, 2008)))                    // in the lane beside it, 4 m off
        assertEquals(1, left(m, box(1000, 2014)))                    // 7 m off
        assertEquals(0, left(m, box(1000, 1500, 10, 1000)))          // a sign right across it
        assertEquals(0, left(m, box(0, 0, 4096, 4096)))              // all round it
    }

    @Test fun `less room beside smaller roads`() {
        assertEquals(1, left(road("motorway", ramp = true), box(1000, 2008))); assertEquals(0, left(road("motorway", ramp = true), box(1000, 2004)))
        assertEquals(1, left(road("secondary"), box(1000, 2006))); assertEquals(0, left(road("secondary"), box(1000, 2002)))
    }

    @Test fun `small streets, railways and tunnels take nothing away`() {
        for (c in listOf("minor", "service", "rail", "path")) assertEquals(1, left(road(c), box(1000, 1995)))
        assertEquals(1, left(road("motorway", tunnel = true), box(1000, 1995)))
    }

    @Test fun `past the end of a road`() { assertEquals(1, left(road("motorway", to = 1000), box(1013, 1995))); assertEquals(0, left(road("motorway", to = 1000), box(1010, 1995))) }

    @Test fun `a map drawn to another size`() = assertEquals(0, ExtraBuildings.offRoad(listOf(box(2000, 3995)), road("motorway"), 8192, 0.25).size)
}
