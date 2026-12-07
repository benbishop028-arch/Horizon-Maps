package com.headunit.launcher

import com.headunit.launcher.ui.roundaboutArms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoundaboutArmsTest {
    // desko1973 #613: in 110, out 87, other roads 168 187 8: a road to the right (two directions) and one to the left; the exit (23 degrees left of ahead) is not an arm
    @Test fun twoDirectionsOfOneRoadAreOneArmAndTheExitIsLeftOut() {
        assertEquals(listOf(-90.0, 45.0), roundaboutArms(110.0, 87.0, listOf(168.0, 187.0, 8.0))?.sorted())
    }

    @Test fun unknownRoundaboutKeepsThePlainPicture() {
        assertNull(roundaboutArms(-1.0, -1.0, emptyList()))
    }
}
