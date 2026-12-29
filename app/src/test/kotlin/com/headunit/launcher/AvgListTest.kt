package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class AvgListTest {
    // (as averages.py writes it)
    private val l = AvgList.read(ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write("""{"zones":[[8,"A9","",[5210000,2100000,5230000,2120000],[5210000,2100000,5230000,2120000]],[9,"","90",[5210000,2100000],[5220000,2110000]],[10,"","50",[4000000,1000000],[4010000,1000000]]]}""".toByteArray()) } }.toByteArray())

    @Test fun onlyTheOnesByTheRoad() {
        // (a long straight stretch with no points of its own near them)
        val a = AvgList.near(l, listOf(LL(51.5, 21.0), LL(52.7, 21.0)))
        assertEquals(listOf(8L, 9L), a.map { it.id }); assertEquals("A9", a[0].name); assertEquals(LL(52.2, 21.1), a[1].ends[0]); assertNull(a[0].limit)
        assertEquals(25.0, a[1].limit!!, 0.01)
        assertEquals(0, AvgList.near(l, listOf(LL(51.5, 23.0), LL(52.7, 23.0))).size)
    }
    @Test fun aBrokenFileIsRefused() { assertThrows(Exception::class.java) { AvgList.read(ByteArray(20)) } }
}
