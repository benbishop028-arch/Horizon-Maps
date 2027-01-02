package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteGuidancePolicyTest {
    private fun step(maneuver: String) = Step(100.0, maneuver, "", "")

    @Test fun ordinaryRoutesKeepProviderWaypointInstructions() {
        val steps = listOf(step("TURN_LEFT"), step("WAYPOINT_REACHED"), step("WAYPOINT_LEFT"))
        assertEquals(steps, RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = false))
    }

    @Test fun savedMyRoutesHideOnlyIntermediateWaypointMarkers() {
        val steps = listOf(
            step("DEPART"),
            step("WAYPOINT_REACHED"),
            step("TURN_LEFT"),
            step("WAYPOINT_LEFT"),
            step("ARRIVE")
        )
        assertEquals(
            listOf("DEPART", "TURN_LEFT", "ARRIVE"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    @Test fun waypointMarkerMatchingIsCaseInsensitive() {
        val steps = listOf(step("waypoint_reached"), step("Waypoint_Left"), step("TURN_RIGHT"))
        assertEquals(
            listOf("TURN_RIGHT"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    @Test fun carryingOnAlongTheRoadIsNotAnInstruction() {
        val steps = listOf(step("DEPART"), step("FOLLOW"), step("STRAIGHT"), step("TURN_LEFT"), step("ARRIVE"))
        assertEquals(
            listOf("DEPART", "STRAIGHT", "TURN_LEFT", "ARRIVE"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = false).map { it.maneuver }
        )
    }

    @Test fun carryingOnWithASignIsKept() {
        val steps = listOf(step("FOLLOW").copy(sign = "A5 Berlin"), step("FOLLOW").copy(exitNo = "12"), step("ARRIVE"))
        assertEquals(steps, RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = false))
    }

    /** A roundabout's instruction stays until you've left it (#932), and never into the next one. */
    @Test fun roundaboutHeldToItsExit() {
        assertEquals(188.0, RouteGuidancePolicy.roundaboutEnd(100.0, 180.0, 60.0, 900.0), 0.01)
        assertEquals(160.0, RouteGuidancePolicy.roundaboutEnd(100.0, 0.0, 60.0, 900.0), 0.01)
        assertEquals(125.0, RouteGuidancePolicy.roundaboutEnd(100.0, 0.0, 0.0, 900.0), 0.01)
        assertEquals(140.0, RouteGuidancePolicy.roundaboutEnd(100.0, 180.0, 60.0, 150.0), 0.01)
        assertEquals(350.0, RouteGuidancePolicy.roundaboutEnd(100.0, 600.0, 0.0, 900.0), 0.01)
    }
}
