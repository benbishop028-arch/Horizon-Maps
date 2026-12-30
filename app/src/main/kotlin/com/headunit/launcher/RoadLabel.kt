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
        fun overlaps(ax: Double, ay: Double, bx: Double, by: Double) = x1 >= ax && x0 <= bx && y1 >= ay && y0 <= by
    }

    /**
     * [line] cut where its name changes, each piece with its own: the map joins a straight road into one line whatever its
     * stretches are called, so the road under your arrow kept the old name past a crossroads (#777). Looked at every [step] units.
     * A line with one name comes back whole.
     */
    fun pieces(line: IntArray, names: List<Named>, reach: Double, step: Double): List<Pair<IntArray, String>> {
        var x0 = Int.MAX_VALUE; var x1 = Int.MIN_VALUE; var y0 = Int.MAX_VALUE; var y1 = Int.MIN_VALUE; var i = 0
        while (i + 1 < line.size) { x0 = minOf(x0, line[i]); x1 = maxOf(x1, line[i]); y0 = minOf(y0, line[i + 1]); y1 = maxOf(y1, line[i + 1]); i += 2 }
        val near = names.filter { it.overlaps(x0 - reach, y0 - reach, x1 + reach, y1 + reach) }
        if (near.distinctBy { it.label }.size < 2) return listOf(line to along(line, near, reach))
        val out = ArrayList<Pair<IntArray, String>>()
        var piece = ArrayList<Int>(); var name = ""
        piece.add(line[0]); piece.add(line[1])
        i = 0
        while (i + 3 < line.size) {
            val ax = line[i]; val ay = line[i + 1]
            val dx = (line[i + 2] - ax).toDouble(); val dy = (line[i + 3] - ay).toDouble(); val l = Math.hypot(dx, dy)
            if (l > 0.0) {
                val n = Math.ceil(l / step).toInt().coerceIn(1, 400)
                for (k in 0 until n) {
                    val t = (k + 0.5) / n
                    val here = at(ax + dx * t, ay + dy * t, dx / l, dy / l, near, reach)
                    if (here.isEmpty()) continue
                    if (name.isNotEmpty() && here != name) {
                        val cx = Math.round(ax + dx * k / n).toInt(); val cy = Math.round(ay + dy * k / n).toInt()
                        if (piece[piece.size - 2] != cx || piece[piece.size - 1] != cy) { piece.add(cx); piece.add(cy) }
                        if (piece.size >= 4) out += piece.toIntArray() to name
                        piece = arrayListOf(cx, cy)
                    }
                    name = here
                }
            }
            if (piece[piece.size - 2] != line[i + 2] || piece[piece.size - 1] != line[i + 3]) { piece.add(line[i + 2]); piece.add(line[i + 3]) }
            i += 2
        }
        if (piece.size >= 4) out += piece.toIntArray() to name
        return if (out.isEmpty()) listOf(line to name) else out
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
        return at(mx, my, ux, uy, names, reach)
    }

    /** The name of the line running through ([x], [y]) the way ([ux], [uy]) points, within [reach]. */
    private fun at(x: Double, y: Double, ux: Double, uy: Double, names: List<Named>, reach: Double): String {
        var best = ""; var bd = reach
        for (n in names) {
            if (!n.near(x, y, reach)) continue
            val p = n.pts; var j = 0
            while (j + 3 < p.size) {
                val ax = p[j] - x; val ay = p[j + 1] - y; val dx = (p[j + 2] - p[j]).toDouble(); val dy = (p[j + 3] - p[j + 1]).toDouble()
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
