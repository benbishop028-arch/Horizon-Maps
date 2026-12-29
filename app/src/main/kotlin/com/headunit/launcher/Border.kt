package com.headunit.launcher

import kotlin.math.max
import kotlin.math.min

/** Where a trip from one downloaded area into the next can cross: the areas' boxes overlap round their border, and both have the roads that go over it. */
internal object Border {
    /** Places to look for roads near, along the straight line and all over the part the two boxes (south, west, north, east) share. */
    fun aims(a: DoubleArray, b: DoubleArray, from: LL, to: LL): List<LL> {
        fun on(k: Int) = LL(from.lat + (to.lat - from.lat) * k / 100.0, from.lon + (to.lon - from.lon) * k / 100.0)
        fun has(x: DoubleArray, p: LL) = p.lat in x[0]..x[2] && p.lon in x[1]..x[3]
        val out = ArrayList<LL>()
        val leaves = (100 downTo 0).firstOrNull { has(a, on(it)) }; val enters = (0..100).firstOrNull { has(b, on(it)) }
        leaves?.let { out += on(it) }; enters?.let { out += on(it) }
        if (leaves != null && enters != null) out += on((leaves + enters) / 2)
        val s = max(a[0], b[0]); val w = max(a[1], b[1]); val n = min(a[2], b[2]); val e = min(a[3], b[3])
        if (s < n && w < e) for (i in 0..2) for (j in 0..2) out += LL(s + (n - s) * i / 2, w + (e - w) * j / 2)
        return out
    }

    /**
     * The crossings worth trying, main roads first, those least out of the way before others. [road] gives the place on a road of a class or bigger nearest
     * to a point, in the first area (true) or the second: one both areas have is a road over the border.
     */
    fun crossings(aims: List<LL>, from: LL, to: LL, road: (Boolean, LL, String) -> LL?): List<LL> {
        val out = ArrayList<LL>()
        for ((cls, most) in listOf("primary" to 4, "tertiary" to 2)) {
            val found = ArrayList<LL>()
            for (p in aims) for (first in listOf(true, false)) {
                val q = road(first, p, cls) ?: continue
                if ((out + found).any { Geo.dist(it, q) < 400.0 }) continue
                val other = road(!first, q, cls) ?: continue
                if (Geo.dist(q, other) < 60.0) found += q
            }
            out += found.sortedBy { Geo.dist(from, it) + Geo.dist(it, to) }.take(most)
        }
        return out
    }
}
