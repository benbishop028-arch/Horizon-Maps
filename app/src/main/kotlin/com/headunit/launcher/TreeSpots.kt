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

    /** How far ([x], [y]) is from the line between (0, 0) and ([mx], [my]). */
    fun fromLine(x: Double, y: Double, mx: Double, my: Double): Double {
        val l2 = mx * mx + my * my
        val t = if (l2 > 0.0) ((x * mx + y * my) / l2).coerceIn(0.0, 1.0) else 0.0
        return Math.hypot(x - t * mx, y - t * my)
    }

    /** Every tree within this many metres; further off fewer and fewer. */
    const val ALL = 200.0
    /** Whether a tree shows from [dist] metres: [thin] (0 to 65535, always the same for the same tree) says how soon it is left out. */
    fun shown(thin: Int, dist: Double): Boolean = place(thin, dist) <= ALL

    /**
     * A tree's place in the queue when there are more than can be drawn, lowest first. The nearest alone filled the lot in a wood, which
     * ended in a sharp circle of trees round you: this way they thin out evenly the further off they are, all the way to the edge.
     */
    fun place(thin: Int, dist: Double): Double = dist * Math.pow(thin / 65535.0, 2.0 / 3.0)

    /**
     * Which of two trees gives way (the higher), by [thin] first: the one that shows from further off stays. By chance alone, a tree that
     * only came in closer by took the place of its neighbour, so trees went and others came beside them as the map moved.
     */
    fun rank(thin: Int, own: Long): Long = (thin.toLong() shl 40) or (own ushr 24)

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
