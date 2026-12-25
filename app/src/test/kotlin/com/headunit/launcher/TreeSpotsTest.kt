package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TreeSpotsTest {
    @Test fun noTreeStandsInALampOrAnotherTree() {
        val x = doubleArrayOf(0.0, 1.5, 40.0, 80.0); val y = doubleArrayOf(0.0, 0.0, 0.0, 0.0); val k = intArrayOf(0, 0, 1, 0)
        TreeSpots.settle(x, y, k, DoubleArray(4) { 1.0 }, longArrayOf(0, 1, 2, 3), doubleArrayOf(42.5, 0.0, 90.0, 80.0, 1.0, 0.0))
        assertEquals(listOf(0, -1, TreeSpots.YOUNG, -1), k.toList())
    }

    /** A wood's trees, seen with the map's middle at ([mx], [my]) and gathered round a point [ahead] metres further north: the ones left standing. */
    private fun seen(wood: List<DoubleArray>, mx: Double, my: Double, ahead: Double): Set<Int> {
        val cy = my - ahead
        val near = wood.indices.filter { i -> val t = wood[i]; TreeSpots.shown(t[4].toInt(), TreeSpots.fromLine(t[0] - mx, t[1] - cy, 0.0, ahead)) }
        val k = IntArray(near.size) { wood[near[it]][2].toInt() }
        TreeSpots.settle(DoubleArray(near.size) { wood[near[it]][0] - mx }, DoubleArray(near.size) { wood[near[it]][1] - cy }, k, DoubleArray(near.size) { wood[near[it]][3] },
            LongArray(near.size) { val t = wood[near[it]]; TreeSpots.rank(t[4].toInt(), t[5].toLong()) }, DoubleArray(0))
        return near.indices.filter { k[it] >= 0 }.map { near[it] }.toSet()
    }

    @Test fun treesStayPutAsTheMapMoves() {
        val rnd = java.util.Random(7)
        val wood = ArrayList<DoubleArray>()
        // (close together, so many of them need the room of another)
        for (i in -90..90) for (j in -90..90) wood += doubleArrayOf(i * 9.0 + rnd.nextDouble() * 6, j * 9.0 + rnd.nextDouble() * 6, rnd.nextInt(5).toDouble(), 0.78 + 0.5 * rnd.nextDouble(), rnd.nextInt(65536).toDouble(), Math.abs(rnd.nextLong()).toDouble())
        fun closeBy(i: Int) = Math.hypot(wood[i][0], wood[i][1]) < 90.0
        val was = seen(wood, 0.0, 0.0, 0.0).filter(::closeBy).toSet()
        // moved, tilted, and both: the same trees in the middle of the map
        for ((x, y, a) in listOf(Triple(60.0, 0.0, 0.0), Triple(-40.0, 70.0, 0.0), Triple(0.0, 0.0, 400.0), Triple(50.0, -30.0, 400.0)))
            assertEquals(was, seen(wood, x, y, a).filter(::closeBy).toSet())
        // and driving up to it, no tree that showed from afar goes to make room for another
        val far = seen(wood, 0.0, 600.0, 0.0).filter(::closeBy).toSet()
        assertEquals(emptySet<Int>(), far - was)
    }
}
