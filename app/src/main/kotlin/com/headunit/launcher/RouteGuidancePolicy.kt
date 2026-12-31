package com.headunit.launcher

/** Which of a route's instructions are worth telling the driver. */
object RouteGuidancePolicy {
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
