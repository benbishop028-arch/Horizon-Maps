package com.headunit.launcher

/** Which of a route's instructions are worth telling the driver. */
object RouteGuidancePolicy {
    /**
     * Where the route has left the roundabout that starts at [from] (metres along), for keeping its instruction up until then (#932). [ring]: where
     * the bend round it ends, [length]: how far past its start the route heads the way it leaves; either 0 when not known. Never past the next
     * instruction ([next]), and never more than 250 m on.
     */
    fun roundaboutEnd(from: Double, ring: Double, length: Double, next: Double): Double {
        val end = when { ring > from -> ring + 8.0; length > 0.0 -> from + length; else -> from + 25.0 }
        return minOf(end, from + 250.0, next - 10.0)
    }

    /**
     * Leaves out "FOLLOW" (just carry on along this road: nothing to do, yet it stood on the turn card in front of the real turn, #863),
     * unless it carries an exit number or a sign to read; and, on a recorded My Route, the routing service's markers for its shaping points.
     */
    fun guidanceSteps(steps: List<Step>, isMyRoute: Boolean): List<Step> {
        fun drop(step: Step) = when (step.maneuver.uppercase()) {
            "FOLLOW" -> step.exitNo.isBlank() && step.sign.isBlank()
            "WAYPOINT_REACHED", "WAYPOINT_LEFT" -> isMyRoute
            else -> false
        }
        return if (steps.none(::drop)) steps else steps.filterNot(::drop)
    }
}
