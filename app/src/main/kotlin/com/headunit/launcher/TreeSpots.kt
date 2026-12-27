package com.headunit.launcher

/**
 * Room for the 3D trees (plain Kotlin, no Android): no tree stands in a lamp post or in another tree. One that would is made a small
 * young tree if that fits, otherwise left out.
 */
internal object TreeSpots {
    /** How far each shape's crown reaches from its trunk, in metres, before its size (see LandmarkLayer's trees). */
    private val CROWN = doubleArrayOf(3.9, 3.8, 2.2, 2.5, 1.1)
    const val YOUNG = 4
    /** How far a lamp's arm reaches from its post, drawn a little over real size as it is close up. */
    const val ARM = 5.0
    private const val GAP = 0.6
    private const val CELL = 12.0

    fun crown(kind: Int, size: Double) = CROWN[kind] * size

    /**
     * How far off a tree starts to show, in metres: [thin] (0 to 65535, always the same for the same tree) says how soon it is left out.
     * Every tree within [all] metres, then fewer and fewer, and none past [most]. Those left are drawn wider ([wide]), so a wood stays a
     * wood however far off it is, and the trees in between grow up among them as you come nearer.
     */
    fun reach(thin: Int, all: Double, most: Double): Double = Math.min(most, all / Math.sqrt((thin + 0.5) / 65536.0))

    /** How much wider a tree [dist] metres off is drawn, where every tree shows within [all] (the graphics chip works it out the same way). */
    fun wide(dist: Double, all: Double): Double = (dist / Math.max(1.0, all)).coerceIn(1.0, WIDEST)
    const val WIDEST = 2.3

    /**
     * A tree's place in the queue when there are more than can be drawn, lowest first: it is drawn if every tree within that many metres
     * is. [spare]: how far the map may move before the trees are gathered again, so the ones it is coming up to are there already.
     */
    fun place(thin: Int, dist: Double, spare: Double): Double = Math.max(0.0, dist - spare) * Math.sqrt((thin + 0.5) / 65536.0)

    /** How far out every tree can be drawn with at most [most] trees: [all] metres, or less where there are too many ([places]: from [place]). */
    fun fit(places: DoubleArray, all: Double, most: Int): Double {
        if (places.size <= most) return all
        val p = places.copyOf(); p.sort()
        return Math.min(all, p[most])
    }

    /**
     * Which of two trees gives way (the higher), by [thin] first: the one that shows from further off stays. By chance alone, a tree that
     * only came in closer by took the place of its neighbour, so trees went and others came beside them as the map moved.
     */
    fun rank(thin: Int, own: Long): Long = (thin.toLong() shl 40) or (own ushr 24)

    /** How soon a tree people have mapped is left out (0 to 65535), the same every time: it has no number of its own, so from where it stands. */
    fun thinOf(lat: Double, lon: Double): Int {
        var h = java.lang.Double.doubleToLongBits(lat * 1000.0 + lon) * -4658895280553007687L; h = h xor (h ushr 31)
        return ((h ushr 24) and 0xFFFF).toInt()
    }

    /** Metres between trees people have mapped: some towns have every one, thousands of them a few metres apart, and drawn they hid the map. */
    const val APART = 12.0
    /** Metres round a mapped tree with none of our own planted ones. */
    const val ROOM = 16.0

    /** Of the mapped trees at [at] (lat, lon pairs), those to draw: none within [APART] metres of another, the ones that show from furthest off first. */
    fun apart(at: DoubleArray): DoubleArray {
        val n = at.size / 2; if (n < 2) return at
        val near = Near(at[0]); val keep = BooleanArray(n); val thin = IntArray(n) { thinOf(at[2 * it], at[2 * it + 1]) }
        for (i in (0 until n).sortedBy { thin[it] }) if (!near.any(at[2 * i], at[2 * i + 1], APART)) { near.add(at[2 * i], at[2 * i + 1]); keep[i] = true }
        val out = DoubleArray(2 * keep.count { it }); var o = 0
        for (i in 0 until n) if (keep[i]) { out[o++] = at[2 * i]; out[o++] = at[2 * i + 1] }
        return out
    }

    /** Trees by where they stand (near latitude [lat0]), to ask whether one is close by: up to [ROOM] metres. */
    class Near(lat0: Double) {
        private val kx = 111320.0 * Math.cos(Math.toRadians(lat0)); private val cells = HashMap<Long, DoubleArray>()
        private fun key(a: Long, b: Long) = a * 100_000_007L + b
        private fun c(v: Double) = Math.floor(v / ROOM).toLong()
        fun add(lat: Double, lon: Double) {
            val x = lon * kx; val y = lat * 111320.0; val k = key(c(x), c(y)); val was = cells[k]
            cells[k] = if (was == null) doubleArrayOf(x, y) else was + doubleArrayOf(x, y)
        }
        fun any(lat: Double, lon: Double, within: Double): Boolean {
            val x = lon * kx; val y = lat * 111320.0; val a = c(x); val b = c(y)
            for (i in a - 1..a + 1) for (j in b - 1..b + 1) { val t = cells[key(i, j)] ?: continue
                var q = 0; while (q < t.size) { val dx = t[q] - x; val dy = t[q + 1] - y; if (dx * dx + dy * dy < within * within) return true; q += 2 } }
            return false
        }
    }

    /**
     * Settles the trees at [x] east, [y] south (metres) with [kinds] and [sizes] among the [lamps] (x, y, and the way the arm points in
     * degrees, for each): changes [kinds] to a young tree where only that fits, and to -1 where nothing does. [rank]: which of two
     * trees gives way (the higher), the same every time for the same tree, so none comes and goes as you drive.
     */
    fun settle(x: DoubleArray, y: DoubleArray, kinds: IntArray, sizes: DoubleArray, rank: LongArray, lamps: DoubleArray) {
        val n = x.size
        fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)
        fun c(v: Double) = Math.floor(v / CELL).toInt()
        val posts = HashMap<Long, ArrayList<Int>>()
        for (i in 0 until lamps.size / 3) posts.getOrPut(key(c(lamps[3 * i]), c(lamps[3 * i + 1]))) { ArrayList() } += i
        val put = HashMap<Long, ArrayList<Int>>()
        fun fits(i: Int, kind: Int): Boolean {
            val r = crown(kind, sizes[i]); val cx = c(x[i]); val cy = c(y[i])
            for (a in cx - 1..cx + 1) for (b in cy - 1..cy + 1) {
                posts[key(a, b)]?.let { for (l in it) {
                    val t = Math.toRadians(lamps[3 * l + 2]); val ux = Math.sin(t); val uy = -Math.cos(t)
                    val dx = x[i] - lamps[3 * l]; val dy = y[i] - lamps[3 * l + 1]
                    val on = (dx * ux + dy * uy).coerceIn(0.0, ARM)
                    if (Math.hypot(dx - ux * on, dy - uy * on) < r + GAP) return false
                } }
                put[key(a, b)]?.let { for (o in it) if (Math.hypot(x[i] - x[o], y[i] - y[o]) < r + crown(kinds[o], sizes[o])) return false }
            }
            return true
        }
        for (i in (0 until n).sortedBy { rank[it] }) {
            if (!fits(i, kinds[i])) kinds[i] = if (kinds[i] != YOUNG && fits(i, YOUNG)) YOUNG else -1
            if (kinds[i] >= 0) put.getOrPut(key(c(x[i]), c(y[i]))) { ArrayList() } += i
        }
    }
}
