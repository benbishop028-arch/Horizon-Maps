package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The turn picture for the driver's display and the notification: a new one for each way out of a roundabout, not for each metre. */
class TurnPictureTest {
    private fun rb(dist: Double, out: Double, exit: Int) = TurnInfo(maneuver = "ROUNDABOUT_LEFT", street = "A3057", dist = dist, thenManeuver = null, thenText = "", exit = exit,
        rbIn = 0.0, rbOut = out, rbExits = listOf(90.0))

    @Test fun eachWayOutHasItsOwnPicture() {
        assertNotEquals(TurnPicture.key(rb(300.0, 270.0, 1), true), TurnPicture.key(rb(300.0, 0.0, 2), true))
        assertNotEquals(TurnPicture.key(rb(300.0, 270.0, 1), true), TurnPicture.key(rb(300.0, 270.0, 1), false))
    }

    @Test fun drivingCloserKeepsTheSamePicture() = assertEquals(TurnPicture.key(rb(300.0, 270.0, 1), true), TurnPicture.key(rb(40.0, 270.0, 1), true))
}
