package com.headunit.launcher

/** Which lane list the turn card and the map show: the turn's own, one from the map's road data, or a junction you go straight on through. */
internal object LaneChoice {
    /**
     * The route's lane list for the turn at [turnOff] ([nextOff]: the turn after it), of those not yet passed: the one with the most lanes
     * (the road often widens on the way in), then the nearest to the junction. One that runs on well past the turn comes last, and one that
     * only starts after it is never used: where the road splits again soon after, the next junction's wider list was taken for this turn (#772).
     */
    fun turn(lanes: List<LaneSec>, progress: Double, turnOff: Double, nextOff: Double?, fast: Boolean): LaneSec? = lanes
        .filter {
            // a section has to run up to this junction: one ending well before it belongs to a junction on the way (an
            // earlier slip road), and lit its exit lane as if that were the turn to take
            progress < it.end + 5 && it.end > turnOff - (if (fast) 150 else 60) && it.end < turnOff + 200 && it.off < turnOff + 20 &&
                // nor one that belongs to the turn after this (two roundabouts close together: the second one's lanes were shown
                // on the way into the first, Reddit)
                (nextOff == null || nextOff - turnOff < 15.0 || it.end < nextOff - 10.0 || Math.abs(it.end - turnOff) < Math.abs(it.end - nextOff))
        }
        .sortedWith(compareBy<LaneSec> { it.end > turnOff + 60 }.thenByDescending { it.lanes.size }.thenBy { Math.abs(it.end - turnOff) }).firstOrNull()

    /**
     * The lanes of the next junction before the turn that you drive straight on through (a motorway where the left lane leaves), within
     * [reach] metres and well before the turn at [turnOff]. Only where some of the lanes carry on along the route and some don't.
     */
    fun through(lanes: List<LaneSec>, progress: Double, turnOff: Double, reach: Double): LaneSec? = lanes
        .filter { s ->
            s.end > progress + 5.0 && s.end - progress < reach && s.end < turnOff - 150.0 && s.lanes.size >= 2 &&
                s.lanes.any { it.follow != null } && s.lanes.any { it.follow == null }
        }
        .minByOrNull { it.end }

    /**
     * [sec] with only the lanes on the turn's own side marked to use, when the marked ones aren't side by side: a lane that ends and
     * merges over to the right counts as going right in some data, so it was lit on the far left for an exit on the right (GitHub #714).
     */
    fun oneSide(sec: LaneSec, maneuver: String): LaneSec {
        val use = sec.lanes.indices.filter { sec.lanes[it].follow != null }
        if (use.isEmpty() || use.last() - use.first() == use.size - 1) return sec
        val m = maneuver.uppercase()
        if (m.contains("UTURN") || m.contains("U_TURN")) return sec
        val keep = when {
            m.contains("LEFT") -> { var i = use.first(); while (i + 1 in use) i++; use.first()..i }
            m.contains("RIGHT") -> { var i = use.last(); while (i - 1 in use) i--; i..use.last() }
            else -> return sec
        }
        return LaneSec(sec.off, sec.end, sec.lanes.mapIndexed { i, l -> if (l.follow == null || i in keep) l else Lane(l.dirs, null) })
    }

    /** The lane list for a turn at [turnOff] from the arrows painted on the road ([turns], left to right), or null when none of them fits it. */
    fun fromPainted(turns: List<List<String>>, maneuver: String, turnOff: Double): LaneSec? {
        val m = maneuver.uppercase()
        if (turns.size < 2 || m.startsWith("ARRIVE") || m.contains("UTURN") || m.contains("U_TURN") || m == "ROUNDABOUT_BACK") return null
        val side = if (m.contains("LEFT")) "LEFT" else if (m.contains("RIGHT")) "RIGHT" else "STRAIGHT"
        // (keep left where only the right-hand lanes peel off: the lanes going straight on are the ones to be in)
        val want = if ((m.startsWith("KEEP") || m.startsWith("BEAR")) && turns.none { l -> l.any { it.contains(side) && !it.endsWith("U_TURN") } }) "STRAIGHT" else side
        val out = turns.map { dirs -> Lane(dirs, dirs.firstOrNull { it.contains(want) && !it.endsWith("U_TURN") }) }
        return if (out.none { it.follow != null }) null else LaneSec(maxOf(0.0, turnOff - 120.0), turnOff, out)
    }

    /**
     * The lane list for a turn at [turnOff] onto another road, where no arrows are mapped: the outside lane of the [x] on the side you turn to
     * (right at 98 of 100 junctions where the arrows are mapped). Where the others lead isn't known: they have no arrow. At a roundabout
     * ([rbTurn]: how far round, right above 0) only for a clear left or right, as the lanes for straight on differ too much.
     */
    fun fromSide(x: LaneShapes.SideLanes, maneuver: String, rbTurn: Double, turnOff: Double): LaneSec? {
        val m = maneuver.uppercase()
        val right = m.endsWith("RIGHT")
        if (!right && !m.endsWith("LEFT")) return null
        val dir = (when {
            m.startsWith("TURN_") -> ""
            m.startsWith("SHARP_") -> "SHARP_"
            m.startsWith("MOTORWAY_EXIT_") -> "SLIGHT_"
            m.startsWith("ROUNDABOUT_") && Math.abs(rbTurn) in 50.0..135.0 && right == rbTurn > 0 -> ""
            else -> return null
        }) + if (right) "RIGHT" else "LEFT"
        if (!(if (right) x.right else x.left)) return null
        val i = if (right) x.n - 1 else 0
        return LaneSec(maxOf(0.0, turnOff - 120.0), turnOff, List(x.n) { if (it == i) Lane(listOf(dir), dir) else Lane(emptyList(), null) })
    }

    /**
     * The lane list for a turn at [turnOff] where a slip road leaves, worked out from the roads' lane counts ([x]): the lanes that lead onto
     * it, or for staying on the ones that surely do. Null when the turn goes to the side with no slip road.
     */
    fun fromCounts(x: LaneShapes.ExitLanes, maneuver: String, turnOff: Double): LaneSec? {
        val m = maneuver.uppercase()
        if (m.startsWith("ARRIVE") || m.startsWith("ROUNDABOUT") || m.contains("UTURN") || m.contains("U_TURN")) return null
        val side = if (x.right) "RIGHT" else "LEFT"
        val leaving = m.contains(side)
        if (!leaving && !m.startsWith("KEEP") && !m.startsWith("BEAR") && m != "STRAIGHT") return null
        val off = "SLIGHT_$side"
        val lanes = List(x.n) { i ->
            val k = if (x.right) x.n - 1 - i else i
            when {
                k < x.only -> Lane(listOf(off), if (leaving) off else null)
                k < x.only + x.both -> Lane(listOf("STRAIGHT", off), if (leaving) off else null)
                !leaving && k < x.only + x.unsure -> Lane(listOf("STRAIGHT", off), null)
                else -> Lane(listOf("STRAIGHT"), if (leaving) null else "STRAIGHT")
            }
        }
        return if (lanes.none { it.follow != null }) null else LaneSec(maxOf(0.0, turnOff - 120.0), turnOff, lanes)
    }
}
