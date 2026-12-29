package com.headunit.launcher

/**
 * What the road you're on is called, under your arrow: its name, or its number when it has none. A motorway goes by its number. Main roads
 * used to go by their number too, so a city street that is also a numbered road (Heron Road in Ottawa) showed only the number.
 */
internal object RoadLabel {
    fun of(kind: String, name: String, ref: String): String {
        val n = name.trim(); val r = ref.substringBefore(';').trim()
        return if (r.isNotEmpty() && (n.isEmpty() || kind.startsWith("motorway"))) r else n
    }

    /** A named line in a map tile, in the tile's own units (x, y pairs). */
    class Named(val label: String, val pts: IntArray) {
        private val x0: Int; private val x1: Int; private val y0: Int; private val y1: Int
        init {
            var a = Int.MAX_VALUE; var b = Int.MIN_VALUE; var c = Int.MAX_VALUE; var d = Int.MIN_VALUE; var i = 0
            while (i + 1 < pts.size) { a = minOf(a, pts[i]); b = maxOf(b, pts[i]); c = minOf(c, pts[i + 1]); d = maxOf(d, pts[i + 1]); i += 2 }
            x0 = a; x1 = b; y0 = c; y1 = d
        }
        fun near(x: Double, y: Double, r: Double) = x >= x0 - r && x <= x1 + r && y >= y0 - r && y <= y1 + r
    }

    /**
     * The label of the road drawn along [line]. The map's tiles keep the names in a layer of their own, along the same lines but joined up
     * differently: it is the one that runs through the middle of this line's longest straight, the same way, within [reach] units.
     */
    fun along(line: IntArray, names: List<Named>, reach: Double): String {
        var len = 0.0; var mx = 0.0; var my = 0.0; var ux = 0.0; var uy = 0.0; var i = 0
        while (i + 3 < line.size) {
            val dx = (line[i + 2] - line[i]).toDouble(); val dy = (line[i + 3] - line[i + 1]).toDouble(); val l = Math.hypot(dx, dy)
            if (l > len) { len = l; mx = line[i] + dx / 2; my = line[i + 1] + dy / 2; ux = dx / l; uy = dy / l }
            i += 2
        }
        if (len <= 0.0) return ""
        var best = ""; var bd = reach
        for (n in names) {
            if (!n.near(mx, my, reach)) continue
            val p = n.pts; var j = 0
            while (j + 3 < p.size) {
                val ax = p[j] - mx; val ay = p[j + 1] - my; val dx = (p[j + 2] - p[j]).toDouble(); val dy = (p[j + 3] - p[j + 1]).toDouble()
                j += 2
                val l2 = dx * dx + dy * dy
                if (l2 <= 0.0 || Math.abs(dx * ux + dy * uy) < 0.9 * Math.sqrt(l2)) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d < bd) { bd = d; best = n.label }
            }
        }
        return best
    }
}
