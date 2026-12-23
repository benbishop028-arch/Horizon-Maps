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
