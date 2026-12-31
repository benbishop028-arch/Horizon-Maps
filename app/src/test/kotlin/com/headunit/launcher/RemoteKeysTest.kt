package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class RemoteKeysTest {
    @Test fun theListComesBackAndEachButtonHasOneJob() {
        val l = RemoteKeys.with(RemoteKeys.with(emptyList(), 135, "zoomin"), 66, "centre")
        assertEquals(l, RemoteKeys.read(RemoteKeys.write(l)))
        assertEquals(listOf(135 to "report", 66 to "centre"), RemoteKeys.with(l, 135, "report"))
    }
    @Test fun nonsenseAndTheSystemsOwnButtonsAreLeftOut() {
        assertEquals(listOf(135 to "zoomin"), RemoteKeys.read("135:zoomin,4:home,x:mute,66:explode,,135:mute"))
        assertFalse(RemoteKeys.usable(4)); assertFalse(RemoteKeys.usable(24)); assertTrue(RemoteKeys.usable(66))
    }
    @Test fun names() { assertEquals(listOf("F5", "R", "Enter", "Dpad up"), listOf("KEYCODE_F5", "KEYCODE_R", "KEYCODE_ENTER", "KEYCODE_DPAD_UP").map { RemoteKeys.name(it) }) }
}
