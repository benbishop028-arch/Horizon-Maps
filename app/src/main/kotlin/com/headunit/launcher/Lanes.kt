package com.headunit.launcher

import kotlin.math.abs

/**
 * Which lanes lead where the route goes, worked out the same way for every source (TomTom, Mapbox, OpenStreetMap) and every
 * screen (the turn card, the close-up picture, the lanes on the map, Android Auto).
 *
 * Most lane data says which lanes the route uses ("follow"). Where it doesn't (some of TomTom's, all of OpenStreetMap's), the
 * lanes are picked from the route's own angle through the junction, with the turn's side from its instruction. Guessing from the
 * instruction's name alone lit the straight-on lanes for "take the exit" and "join the motorway", and for a U-turn.
 */
internal object Lanes {
    private val DIRS = setOf("STRAIGHT", "SLIGHT_LEFT", "LEFT", "SHARP_LEFT", "LEFT_U_TURN", "SLIGHT_RIGHT", "RIGHT", "SHARP_RIGHT", "RIGHT_U_TURN")

    /**
     * The last resort, when nothing says which lanes to use and the route's angle isn't known: a lane arrow [dir] fits the turn
     * [maneuver]. A turn whose side isn't in its name ("take the exit") fits none: no lane lit is better than the wrong one.
     */
    fun fits(dir: String, maneuver: String): Boolean {
        val m = maneuver.uppercase()
        val u = dir.contains("U_TURN")
        return when {
            m.contains("U_TURN") || m.contains("UTURN") || m == "ROUNDABOUT_BACK" -> u
            m.contains("LEFT") -> dir.contains("LEFT") && !u
            m.contains("RIGHT") -> dir.contains("RIGHT") && !u
            m == "STRAIGHT" || m == "FOLLOW" || m == "CONTINUE" || m.startsWith("DEPART") || m == "ROUNDABOUT_CROSS" || m == "ROUNDABOUT_STRAIGHT" -> dir == "STRAIGHT"
            else -> false
        }
    }

    /** A lane is one to be in: its own "follow", or (no lane has one) an arrow that [fits] the turn. */
    fun active(sec: LaneSec, i: Int, maneuver: String): Boolean {
        val ln = sec.lanes[i]
        return if (sec.lanes.any { it.follow != null }) ln.follow != null else ln.dirs.any { fits(it, maneuver) }
    }

    /** The arrow [dir] of lane [i] is the way the route goes. */
    fun hit(sec: LaneSec, i: Int, dir: String, maneuver: String): Boolean {
        val ln = sec.lanes[i]
        return if (sec.lanes.any { it.follow != null }) dir == ln.follow else fits(dir, maneuver)
    }

    private fun signed(d: Double): Double = ((d + 540.0) % 360.0) - 180.0

    /** The route's turn through [off] (degrees, + to the right, 0 straight on), from its line 30 m either side; null near the ends. */
    fun turnAt(r: Route, off: Double): Double? {
        if (r.pts.size < 2 || off < 8.0 || off > r.len - 8.0) return null
        val back = minOf(30.0, off); val ahead = minOf(30.0, r.len - off)
        val a = RoadData.pointAt(r, off - back).first; val b = RoadData.pointAt(r, off - 3.0).first
        val c = RoadData.pointAt(r, off + 3.0).first; val d = RoadData.pointAt(r, off + ahead).first
        if (Geo.dist(a, b) < 5.0 || Geo.dist(c, d) < 5.0) return null
        return signed(Geo.bearing(c, d) - Geo.bearing(a, b))
    }

    /**
     * The turn to make at a junction (degrees, + right; ±180 a U-turn): the side from the instruction, how far round from the
     * route's line [geo]. Null when it can't be told (an exit with no side given and a line that hardly turns).
     */
    fun intent(st: Step?, geo: Double?, leftHand: Boolean): Double? {
        if (st == null) return geo
        val m = st.maneuver.uppercase()
        val uTurn = if (leftHand) 180.0 else -180.0
        if (m.startsWith("ROUNDABOUT")) {
            if (m == "ROUNDABOUT_BACK") return uTurn
            if (st.rbIn >= 0.0 && st.rbOut >= 0.0) return signed(st.rbOut - st.rbIn)
            return when { m.contains("LEFT") -> -90.0; m.contains("RIGHT") -> 90.0; else -> 0.0 }
        }
        if (m.contains("U_TURN") || m.contains("UTURN")) return uTurn
        val side = when { m.contains("LEFT") -> -1.0; m.contains("RIGHT") -> 1.0; else -> 0.0 }
        if (side == 0.0) {
            if (m == "STRAIGHT" || m == "FOLLOW" || m == "CONTINUE" || m.startsWith("DEPART")) return 0.0
            return geo?.takeIf { abs(it) >= 20.0 }
        }
        val base = when {
            m.contains("SHARP") -> 150.0
            m.startsWith("TURN") -> 90.0
            else -> 35.0
        }
        return if (geo != null && geo * side > 0.0 && abs(geo) >= 20.0) geo else side * base
    }

    /** The arrows that lead the way [turn] goes, best first (the next set only when no lane has one of the first). */
    fun tiers(turn: Double): List<Set<String>> {
        val s = if (turn < 0.0) "LEFT" else "RIGHT"
        val m = abs(turn)
        return when {
            m < 20.0 -> if (m >= 8.0) listOf(setOf("STRAIGHT"), setOf("SLIGHT_$s")) else listOf(setOf("STRAIGHT"))
            m < 60.0 -> listOf(setOf("SLIGHT_$s"), setOf(s))
            m < 135.0 -> listOf(setOf(s), setOf("SLIGHT_$s", "SHARP_$s"))
            m < 170.0 -> listOf(setOf("SHARP_$s"), setOf(s))
            else -> listOf(setOf("${s}_U_TURN"), setOf("LEFT_U_TURN", "RIGHT_U_TURN"), setOf("SHARP_$s"), setOf(s))
        }
    }

    /** [lanes] with "follow" set on the ones that lead the way [turn] goes (and none on [never]); null when none do. */
    fun pick(lanes: List<Lane>, turn: Double, never: Set<Int> = emptySet()): List<Lane>? {
        for (t in tiers(turn)) {
            val idx = lanes.indices.filter { it !in never && lanes[it].dirs.any { d -> d in t } }
            if (idx.isEmpty()) continue
            return lanes.mapIndexed { i, ln -> Lane(ln.dirs, if (i in idx) ln.dirs.first { it in t } else null) }
        }
        return null
    }

    /** Turns that lane guidance is for: not "carry on", the start or the end. */
    fun isTurn(m0: String): Boolean {
        val m = m0.uppercase()
        return !(m.startsWith("DEPART") || m.startsWith("ARRIVE") || m == "STRAIGHT" || m == "FOLLOW" || m == "CONTINUE")
    }

    /** The step whose junction a lane section ending at [end] is for (the same window the guidance uses), or null. */
    fun stepFor(r: Route, end: Double): Step? =
        r.steps.filter { end > it.off - 250.0 && end < it.off + 200.0 && !it.maneuver.uppercase().startsWith("DEPART") }.minByOrNull { abs(it.off - end) }

    /** Sets "follow" on every lane section of [r] that has none, from the route's own turn there. */
    fun fillFollow(r: Route, leftHand: Boolean) {
        val secs = r.lanes
        if (secs.isEmpty() || secs.all { s -> s.lanes.any { it.follow != null } }) return
        r.lanes = secs.map { sec ->
            if (sec.lanes.size < 2 || sec.lanes.any { it.follow != null }) return@map sec
            val st = stepFor(r, sec.end)
            val turn = intent(st, turnAt(r, st?.off ?: sec.end), leftHand) ?: return@map sec
            pick(sec.lanes, turn)?.let { LaneSec(sec.off, sec.end, it, sec.src) } ?: sec
        }
    }

    /** A lane section of [r] already covers the turn [st]. */
    fun covered(r: Route, st: Step): Boolean = r.lanes.any { it.end > st.off - 250.0 && it.end < st.off + 200.0 }

    // ---- OpenStreetMap's lanes ----

    /** A road with lane arrows on OpenStreetMap: its shape, and its turn:lanes tags (both ways, forward, backward). */
    class OsmWay(val id: Long, val g: List<LL>, val highway: String, val oneway: String, val lanes: String, val fwd: String, val bwd: String)

    /**
     * An OpenStreetMap turn:lanes value ("left|through;right|right"), lanes from the left, as the app's lane arrows; and the lanes
     * that end ("merge_to_left"), which are never the ones to be in. Null when it's not lanes the app can use.
     */
    fun parseTurnLanes(v: String, leftHand: Boolean): Pair<List<Lane>, Set<Int>>? {
        if (v.isBlank()) return null
        val parts = v.split('|')
        if (parts.size < 2 || parts.size > 12) return null
        val merges = HashSet<Int>()
        val lanes = parts.mapIndexed { i, p ->
            val dirs = LinkedHashSet<String>()
            for (t0 in p.split(';')) when (t0.trim().lowercase()) {
                "through", "", "none" -> dirs += "STRAIGHT"
                "left" -> dirs += "LEFT"; "right" -> dirs += "RIGHT"
                "slight_left" -> dirs += "SLIGHT_LEFT"; "slight_right" -> dirs += "SLIGHT_RIGHT"
                "sharp_left" -> dirs += "SHARP_LEFT"; "sharp_right" -> dirs += "SHARP_RIGHT"
                "reverse" -> dirs += if (leftHand) "RIGHT_U_TURN" else "LEFT_U_TURN"
                "merge_to_left", "merge_to_right" -> { dirs += "STRAIGHT"; merges += i }
                else -> dirs += "STRAIGHT"
            }
            Lane(dirs.filter { it in DIRS }.ifEmpty { listOf("STRAIGHT") }, null)
        }
        // (lanes that are all straight on say nothing about a turn)
        if (lanes.all { it.dirs == listOf("STRAIGHT") }) return null
        return lanes to merges
    }

    private fun isOneway(w: OsmWay): Int = when (w.oneway.lowercase()) {
        "yes", "true", "1" -> 1
        "-1", "reverse" -> -1
        "no", "false", "0" -> 0
        // (motorways and their slip roads are one-way unless tagged otherwise)
        else -> if (w.highway == "motorway" || w.highway == "motorway_link") 1 else 0
    }

    /** The point [m] metres back from the end of [g] (the end being its last point). */
    private fun back(g: List<LL>, m: Double): LL {
        var left = m
        for (i in g.size - 1 downTo 1) {
            val d = Geo.dist(g[i - 1], g[i])
            if (d >= left) { val t = left / d; return LL(g[i].lat + (g[i - 1].lat - g[i].lat) * t, g[i].lon + (g[i - 1].lon - g[i].lon) * t) }
            left -= d
        }
        return g.first()
    }

    private fun length(g: List<LL>): Double { var s = 0.0; for (i in 1 until g.size) s += Geo.dist(g[i - 1], g[i]); return s }

    /**
     * Lane sections for the turns of [r] that have no lanes from any route service, from the OpenStreetMap roads [ways]: the road
     * the route arrives on, ending at the junction, with lane arrows for the way it's driven. [leftHand]: traffic on the left.
     */
    fun osmSections(r: Route, ways: List<OsmWay>, leftHand: Boolean, from: Double = 0.0): List<LaneSec> {
        if (ways.isEmpty() || r.pts.size < 2) return emptyList()
        val grid = RoadData.SegGrid(r)
        val out = ArrayList<LaneSec>()
        var prevOff = 0.0
        for (st in r.steps) {
            val prev = prevOff; prevOff = st.off
            if (st.off < from || !isTurn(st.maneuver) || covered(r, st)) continue
            val p = RoadData.pointAt(r, st.off).first
            var best: Pair<List<Lane>, Set<Int>>? = null; var bestGap = Double.MAX_VALUE; var bestLen = 0.0
            for (w in ways) {
                if (w.g.size < 2) continue
                val ow = isOneway(w)
                // the way the route drives along it: towards its last point (forward) or its first (backward)
                for (fwd in booleanArrayOf(true, false)) {
                    val tag = when {
                        fwd && ow == 1 -> w.lanes
                        fwd && ow == 0 -> w.fwd
                        !fwd && ow == -1 -> w.lanes
                        !fwd && ow == 0 -> w.bwd
                        else -> ""
                    }
                    if (tag.isBlank()) continue
                    val g = if (fwd) w.g else w.g.asReversed()
                    val end = g.last()
                    if (Geo.dist(end, p) > 60.0) continue
                    // it ends at the junction (or just before it, on a dual carriageway's crossing), and runs along the route there
                    val pe = RoadData.projectOff(r, end, 15.0, grid) ?: continue
                    if (pe.first < st.off - 45.0 || pe.first > st.off + 10.0) continue
                    val wl = length(g)
                    val bk = back(g, minOf(25.0, wl * 0.8))
                    val pb = RoadData.projectOff(r, bk, 12.0, grid) ?: continue
                    if (pb.first >= pe.first) continue
                    val wb = Geo.bearing(bk, end)
                    if (abs(signed(wb - pb.second)) > 40.0) continue
                    val parsed = parseTurnLanes(tag, leftHand) ?: continue
                    val gap = abs(pe.first - st.off)
                    if (gap < bestGap) { bestGap = gap; best = parsed; bestLen = wl }
                }
            }
            val (lanes, merges) = best ?: continue
            val turn = intent(st, turnAt(r, st.off), leftHand) ?: continue
            val picked = pick(lanes, turn, merges) ?: continue
            if (picked.all { it.follow != null }) continue
            val start = maxOf(prev, st.off - minOf(bestLen, 300.0)).coerceAtMost(st.off - 10.0)
            out += LaneSec(start, st.off, picked, "osm")
        }
        return out
    }

    /** The turns of [r] from [from] on with no lanes from anyone yet (at most [max]), where OpenStreetMap could be asked. */
    fun junctionsWanting(r: Route, from: Double, max: Int = 60): List<LL> =
        r.steps.asSequence().filter { it.off >= from && isTurn(it.maneuver) && !covered(r, it) }
            .take(max).map { RoadData.pointAt(r, it.off).first }.toList()

    /**
     * A junction ahead that the route goes straight through where not every lane carries on (the right lane turns off, say):
     * a lane section of [r] ending between [progress] and [before] that belongs to no turn of the route. Null when none.
     */
    fun passThrough(r: Route, progress: Double, before: Double): LaneSec? = r.lanes.firstOrNull { s ->
        s.end > progress + 5.0 && s.end < before && s.lanes.size >= 2 &&
            s.lanes.any { it.follow != null } && s.lanes.any { it.follow == null } &&
            r.steps.none { st -> isTurn(st.maneuver) && s.end > st.off - 250.0 && s.end < st.off + 200.0 }
    }
}
