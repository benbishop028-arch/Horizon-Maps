package com.headunit.launcher

/** Which traffic a light on the map is for, when there's no route to go by. */
internal object SignalFacing {
    /**
     * The way the traffic is heading that sees the light. On a one-way road (each side of a dual carriageway is one) that's the way it's driven:
     * the lights there all turned to face you, so the ones across the road faced the wrong traffic and stood on the wrong side (zaheerhakim, #749).
     * On a two-way road, which can be drawn either way round, it's the way you'd come to it, or you saw the light's back.
     * [road]: the road's direction in degrees; [from]: the direction from you to the light, when it's known where you are.
     */
    fun dir(road: Double, oneway: Boolean, from: Double?): Double =
        if (!oneway && from != null && Math.abs(((from - road) % 360.0 + 540.0) % 360.0 - 180.0) > 90.0) (road + 180.0) % 360.0 else road
}
