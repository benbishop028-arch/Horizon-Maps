package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val near = wood.indices.filter { i -> val t = wood[i]; TreeSpots.place(t[4].toInt(), Math.hypot(t[0] - mx, t[1] - my), 0.0) < 200.0 }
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

    @Test fun aWoodThinsOutEvenlyAndStaysAWood() {
        val rnd = java.util.Random(3)
        // a wood in every direction, as far as trees are drawn: distance, how soon left out
        val wood = ArrayList<DoubleArray>()
        var x = -4000.0
        while (x <= 4000.0) { var y = -4000.0; while (y <= 4000.0) { val d = Math.hypot(x, y); val t = rnd.nextInt(65536); if (d <= 4000.0) wood += doubleArrayOf(d, t.toDouble()); y += 21.0 }; x += 21.0 }
        for ((all, most) in listOf(320.0 to 3500, 500.0 to 8000)) {
            val places = DoubleArray(wood.size) { TreeSpots.place(wood[it][1].toInt(), wood[it][0], 200.0) }
            val a = TreeSpots.fit(places, all, most)
            assertTrue("$most: every tree within $a m", a in 120.0..all)
            assertTrue(places.count { it < a } <= most)
            val drawn = wood.filter { it[0] < TreeSpots.reach(it[1].toInt(), a, 4000.0) }
            // (every one of those is among the ones gathered, wherever the map moves meanwhile)
            for (t in drawn) assertTrue(TreeSpots.place(t[1].toInt(), t[0], 200.0) < a)
            // how much of the ground the crowns cover, ring by ring: no ring much barer than the one inside it
            val cover = (0 until 7).map { r -> val lo = r * 500.0; val hi = lo + 500.0
                drawn.filter { it[0] >= lo && it[0] < hi }.sumOf { val w = TreeSpots.wide(it[0], a); w * w } / wood.count { it[0] >= lo && it[0] < hi } }
            println("$most: all within ${a.toInt()} m, ${drawn.size} drawn, cover " + cover.map { Math.round(it * 100) })
            for (i in 1 until cover.size) assertTrue("$cover", cover[i] > cover[i - 1] * 0.25)
        }
    }

    @Test fun aTreeOnlyComesNearerNeverGoes() {
        // within reach at some distance: within reach at every shorter one, and never before its time
        for (thin in listOf(0, 10, 900, 30000, 65535)) {
            val r = TreeSpots.reach(thin, 320.0, 4000.0)
            assertTrue(r in 319.0..4000.0)
            assertTrue(r >= TreeSpots.reach(65535, 320.0, 4000.0) && r <= TreeSpots.reach(0, 320.0, 4000.0))
        }
    }

    @Test fun theLightTreesAreLightAndFitInsideTheFullOnes() {
        val full = TreeShapes.shapes
        for (fine in listOf(false, true)) {
            val (v, ix, r) = TreeShapes.light(fine)
            assertEquals(ix.size, (0 until TreeShapes.KINDS).sumOf { r[2 * it + 1] })
            for (k in 0 until TreeShapes.KINDS) {
                assertTrue("$k: ${r[2 * k + 1] / 3}", r[2 * k + 1] / 3 <= if (fine) 70 else 36)
                fun high(s: Triple<FloatArray, ShortArray, IntArray>) = (s.third[2 * k] until s.third[2 * k] + s.third[2 * k + 1]).maxOf { s.first[(s.second[it].toInt() and 0xFFFF) * 9 + 2] }
                assertEquals(high(full).toDouble(), high(Triple(v, ix, r)).toDouble(), 0.9)
                for (i in r[2 * k] until r[2 * k] + r[2 * k + 1]) { val c = (ix[i].toInt() and 0xFFFF) * 9; assertTrue(Math.hypot(v[c].toDouble(), v[c + 1].toDouble()) <= TreeSpots.crown(k, 1.0) + 0.05) }
            }
        }
    }

    @Test fun aTownWithEveryTreeMappedIsThinnedOut() {
        // a hectare with a tree about every 6 m, a street with one every 8 m, and a tree on its own
        val la = 52.2; val kx = 111320.0 * Math.cos(Math.toRadians(la)); val at = ArrayList<Double>()
        fun tree(x: Double, y: Double) { at += la + y / 111320.0; at += 21.0 + x / kx }
        for (i in 0..16) for (j in 0..16) tree(i * 5.9, j * 5.9)
        for (i in 0..24) tree(300.0 + i * 8.0, 0.0)
        tree(0.0, 400.0)
        val got = TreeSpots.apart(at.toDoubleArray()); val p = (0 until got.size / 2).map { (got[2 * it + 1] - 21.0) * kx to (got[2 * it] - la) * 111320.0 }
        for (i in p.indices) for (j in 0 until i) assertTrue(Math.hypot(p[i].first - p[j].first, p[i].second - p[j].second) >= TreeSpots.APART - 0.01)
        assertTrue(p.count { it.first < 200 && it.second < 200 } in 25..60)
        val street = p.filter { it.first > 200 }.map { it.first }.sorted()
        assertTrue("$street", street.zipWithNext().all { (a, b) -> b - a < 25.0 } && street.size in 8..13)
        assertEquals(1, p.count { it.second > 300 })
        assertEquals(got.toList(), TreeSpots.apart(got).toList())
        val near = TreeSpots.Near(la); near.add(la, 21.0)
        assertTrue(near.any(la, 21.0 + 15.0 / kx, TreeSpots.ROOM)); assertTrue(!near.any(la - 17.0 / 111320.0, 21.0, TreeSpots.ROOM))
    }

    @Test fun noTreeInABuildingButOneInItsCourtyard() {
        val g = BuiltGround(700.0)
        g.add(listOf(doubleArrayOf(-30.0, -30.0, 30.0, -30.0, 30.0, 30.0, -30.0, 30.0), doubleArrayOf(-12.0, -12.0, 12.0, -12.0, 12.0, 12.0, -12.0, 12.0)))
        g.add(listOf(doubleArrayOf(690.0, 690.0, 720.0, 690.0, 720.0, 720.0, 690.0, 720.0)))
        assertTrue(g.at(-20.0, 0.0) && g.at(20.0, 25.0) && g.at(695.0, 695.0))
        assertTrue(!g.at(0.0, 0.0) && !g.at(40.0, 0.0) && !g.at(0.0, -35.0) && !g.at(5000.0, 0.0))
    }
}
