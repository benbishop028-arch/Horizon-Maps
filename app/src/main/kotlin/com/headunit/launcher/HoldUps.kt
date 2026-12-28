package com.headunit.launcher

/** A roadworks, jam, accident or closure on your route: it begins [start] metres along it and ends at [end] (the same for a single point). */
internal data class OnRoute(val inc: Incident, val start: Double, val label: String, val end: Double = start)

/** One hold-up as it's warned about: pieces of the same kind that follow on from each other count as one. */
internal class HoldUp(val ids: List<String>, val inc: Incident, val label: String, val start: Double, val end: Double, val delaySec: Int) {
    /** Long enough to say how long it is, and to show how much is left while you're in it. A closed road never is: you don't drive along it. */
    val long: Boolean get() = end - start >= HoldUps.LONG_M && !HoldUps.closed(inc)
    fun inside(progress: Double): Boolean = long && progress >= start && progress < end - 20
    fun over(progress: Double): Boolean = if (long) progress >= end - 20 else progress > start + 30
}

/** Where hold-ups begin and end on the route, and when to warn about them (Erik, #771). */
internal object HoldUps {
    const val LONG_M = 400.0
    /** Pieces of one jam or roadworks closer together than this are one (metres). */
    private const val GAP_M = 400.0

    fun closed(i: Incident) = i.cat.equals("roadClosed", true) || i.cat.equals("mayBeShut", true)

    /**
     * Where [line] begins and ends along the route [pts] ([cum]: metres to each point), or null when it isn't on it going your way.
     * Its first point that's on the route is the beginning. The rest is then followed along from there, so a route that passes the
     * same road twice isn't taken for one long hold-up.
     */
    fun extent(line: List<LL>, pts: List<LL>, cum: DoubleArray, from: Double, to: Double): Pair<Double, Double>? {
        if (line.isEmpty() || pts.size < 2) return null
        var start = -1.0; var last = -1.0; var since = 0.0
        for (j in line.indices) {
            val q = line[j]
            val head = if (line.size < 2) null else if (j < line.lastIndex) Geo.bearing(q, line[j + 1]) else Geo.bearing(line[j - 1], q)
            if (j > 0) since += Geo.dist(line[j - 1], q)
            if (start < 0) {
                val at = nearest(q, head, pts, cum, from, to, if (line.size < 2) 20.0 else 30.0)
                if (at >= 0) { start = at; last = at; since = 0.0 }
            } else {
                val at = nearest(q, head, pts, cum, last, last + since * 1.3 + 100, 30.0)
                if (at >= last) { last = at; since = 0.0 }
            }
        }
        return if (start >= 0) start to last else null
    }

    /** How far along the route it passes nearest to [q] within [by] metres and heading within 65 degrees of [head], or -1. */
    private fun nearest(q: LL, head: Double?, pts: List<LL>, cum: DoubleArray, from: Double, to: Double, by: Double): Double {
        val kx = 111_320.0 * Math.cos(Math.toRadians(q.lat)); val ky = 110_540.0
        var best = by; var at = -1.0
        var i = cum.binarySearch(from).let { if (it >= 0) it else -it - 2 }.coerceIn(0, pts.size - 2)
        while (i < pts.size - 1 && cum[i] <= to) {
            val ax = (pts[i].lon - q.lon) * kx; val ay = (pts[i].lat - q.lat) * ky
            val dx = (pts[i + 1].lon - pts[i].lon) * kx; val dy = (pts[i + 1].lat - pts[i].lat) * ky; val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = Math.hypot(ax + dx * t, ay + dy * t)
            val here = cum[i] + (cum[i + 1] - cum[i]) * t
            if (d < best && here >= from && here <= to && (head == null || l2 == 0.0 ||
                    Math.abs(((Geo.bearing(pts[i], pts[i + 1]) - head) % 360.0 + 540.0) % 360.0 - 180.0) <= 65.0)) { best = d; at = here }
            i++
        }
        return at
    }

    /** The hold-ups to warn about, nearest first. The traffic service sends one long jam as several pieces, which would each be announced. */
    fun joined(found: List<OnRoute>): List<HoldUp> {
        val out = ArrayList<HoldUp>()
        for (o in found.sortedBy { it.start }) {
            val i = if (closed(o.inc)) -1 else out.indexOfLast { it.label == o.label && it.inc.cat == o.inc.cat && o.start <= it.end + GAP_M && (it.end > it.start || o.end > o.start) }
            if (i < 0) out += HoldUp(listOf(o.inc.id), o.inc, o.label, o.start, o.end, o.inc.delaySec)
            else out[i].let { out[i] = HoldUp(it.ids + o.inc.id, it.inc, it.label, it.start, maxOf(it.end, o.end), it.delaySec + o.inc.delaySec) }
        }
        return out
    }

    /** How far ahead the first warning comes (metres) for [how] in Settings, before allowing for your speed. */
    fun firstAt(how: String, imperial: Boolean): Double = when (how) {
        "near" -> if (imperial) 804.7 else 1000.0
        "early" -> if (imperial) 8046.7 else 8000.0
        else -> if (imperial) 1609.3 else 2000.0
    }

    /** The second warning, a little before you get there (sooner at speed, as for speed cameras). */
    fun secondAt(speed: Double): Double = maxOf(500.0, speed * 18.0)

    /**
     * Which warning is due [d] metres before a hold-up: 1 the first, 2 the second, 0 none. [done] is what it has had. The first comes
     * at least a minute ahead (half a minute on "near"), and a closed road always early, while there's time to turn off.
     */
    fun due(d: Double, speed: Double, how: String, imperial: Boolean, closed: Boolean, done: Int): Int {
        val second = secondAt(speed)
        val first = maxOf(if (closed) firstAt("early", imperial) else firstAt(how, imperial), speed * (if (how == "near") 30.0 else 60.0))
        return if (d <= second) (if (done < 2) 2 else 0) else if (d <= first && done < 1) 1 else 0
    }

    /** What to count as said after [stage] at [d] metres: a first warning just before the second is due stands for both. */
    fun said(stage: Int, d: Double, speed: Double): Int = if (stage == 1 && d <= secondAt(speed) * 1.4) 2 else stage

    /** The one the card shows: the one you're in, unless another begins within [near] metres. Null when none is within 15 km. */
    fun shown(list: List<HoldUp>, progress: Double, near: Double): HoldUp? {
        val next = list.filter { it.start >= progress - 30 && !it.inside(progress) && !it.over(progress) }.minByOrNull { it.start }?.takeIf { it.start - progress <= 15_000 }
        val here = list.filter { it.inside(progress) }.minByOrNull { it.end } ?: return next
        return if (next != null && next.start - progress <= near) next else here
    }
}
