package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class LaneFilesTest {
    @Test fun squaresFindTheirBlock() {
        assertArrayEquals(intArrayOf(509, -10), LaneFiles.blockOf(intArrayOf(2547, -49)))
        assertArrayEquals(intArrayOf(-1, 0), LaneFiles.blockOf(intArrayOf(-1, 4)))
    }

    @Test fun theListsAreRead() {
        val ix = LaneFiles.parseIndex("""{"format":1,"complete":true,"areas":[{"tag":"x","file":"x-1","box":[5,-3,8,2]},{"tag":"y","file":"../y","box":[0,0,1,1]}]}""")
        assertTrue(ix.complete)
        assertEquals(listOf("x-1"), ix.areas.map { it.file })
        assertTrue(ix.areas[0].has(5, -3)); assertFalse(ix.areas[0].has(9, 0))
        assertEquals(2, LaneFiles.parseBlocks("""{"format":1,"blocks":{"5_-3":[0,10],"6_2":[10,7]}}""").size)
    }

    @Test fun aLineFromTheBuildScriptIsReadByTheApp() {
        val w = LaneShapes.load("187929629|motorway|4|1|5.147873,52.113981;5.148018,52.113733|1|A27||///slight_right||0|1\n-7|_giveway|-1|0|5.1,52.1|0|forward||||0|-1")
        assertEquals(2, w.size)
        assertEquals(4, w[0].lanes); assertEquals("|||slight_right", w[0].turn); assertEquals(true, w[0].fast); assertTrue(w[0].bridge)
        assertTrue(w[1].point); assertEquals("forward", w[1].ref); assertNull(w[1].fast)
    }
}
