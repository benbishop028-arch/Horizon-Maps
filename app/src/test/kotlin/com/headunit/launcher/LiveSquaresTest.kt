package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class LiveSquaresTest {
    private val ams = LL(52.3728, 4.8936)

    @Test fun `the squares round a place, and along a road`() {
        assertEquals(listOf(LiveSquares.square(ams.lat, ams.lon)), LiveSquares.squares(listOf(ams), 0.5))
        // (the same sum as the server's: floor((lat + 90) x 4) x 1440 + floor((lon + 180) x 4))
        assertEquals(569 * 1440 + 739, LiveSquares.square(ams.lat, ams.lon))
        assertTrue(LiveSquares.squares(listOf(ams), 10.0).size in 2..4)
        assertEquals(1, LiveSquares.squares(listOf(LL(-33.9, -58.4)), 0.1).size)
        val road = (0..300).map { LL(43.0 + it * 0.02, 1.0) }
        val l = LiveSquares.squares(road, 3.0); assertEquals(l.size, l.toSet().size); assertTrue(l.size in 20..60); assertTrue(LiveSquares.square(43.0, 1.0) in l)
    }

    @Test fun `the start of a file says where each square is`() {
        val b = ByteBuffer.allocate(16384); b.put("HZC1".toByteArray()).putInt(1_798_106_940).putShort(2).putInt(500).putInt(100).putInt(700).putInt(50)
        val h = LiveSquares.head(b.array())
        assertEquals(1_798_106_940L, h.made); assertEquals(listOf(500, 700), h.squares.toList()); assertEquals(listOf(16384, 16484), h.from.toList()); assertEquals(listOf(100, 50), h.size.toList())
        assertThrows(Exception::class.java) { LiveSquares.head(ByteArray(16384)) }; assertThrows(Exception::class.java) { LiveSquares.head(ByteArray(20)) }
    }

    @Test fun `a square's networks, joined up with the next one's`() {
        fun text(q: Int, lat: Int) = """{"format":1,"square":$q,"at":1000,"networks":[["Vattenfall InCharge",["vattenfall"]],["Allego",["allego"]]],"sites":[[0,$lat,489360,1,2,11,"Type 2","Straat 1","Straat 1, Stad"],[1,$lat,489500,0,4,300,"CCS","",""]]}"""
        val a = LiveSquares.read(text(5, 5237280), 5, 1_060_000L); val b = LiveSquares.read(text(6, 5250000), 6, 1_120_000L)
        assertThrows(Exception::class.java) { LiveSquares.read(text(5, 5237280), 6, 0L) }
        val l = LiveSquares.join(a + b); assertEquals(listOf("Vattenfall InCharge", "Allego"), l.map { it.name }); assertEquals(120_000L, l[0].age)
        assertEquals(listOf(52.3728, 52.5), l[0].lat.toList())
        assertEquals(mapOf(0 to (1 to 2), 1 to (0 to 4)), LiveChargers.match(listOf(ams to "Vattenfall", LL(52.3728, 4.895) to "Allego"), l))
        assertEquals("Straat 1" to "11 kW · Type 2 · Vattenfall InCharge", LiveChargers.missing(emptyList(), l) { it.lat < 52.4 }.first().let { it.place.name to it.extra })
    }

    @Test fun `the list of countries`() {
        val l = LiveSquares.lands("""{"format":1,"countries":[{"id":"nl","box":[3.3,50.7,7.3,53.6],"credit":"x"}]}""")
        assertTrue(l.single().has(ams)); assertFalse(l.single().has(LL(48.85, 2.35)))
        assertThrows(Exception::class.java) { LiveSquares.lands("""{"format":1,"countries":[{"id":"../x","box":[0,0,1,1]}]}""") }
    }
}
