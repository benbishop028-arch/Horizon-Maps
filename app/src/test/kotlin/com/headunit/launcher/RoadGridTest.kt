package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.cos

class RoadGridTest {
    /** The old way: every point against every point. */
    private fun slow(road: List<LL>, pts: List<LL>): Double {
        val s = pts.filterIndexed { i, _ -> i % 10 == 0 }
        return if (s.isEmpty()) 0.0 else s.count { p -> road.any { Geo.dist(p, it) < 40.0 } }.toDouble() / s.size
    }
    private fun road(r: java.util.Random, lat: Double, lon: Double, n: Int): List<LL> {
        var a = lat; var b = lon; var h = r.nextDouble() * 6.28
        return List(n) { h += r.nextGaussian() * 0.2; val d = 5 + r.nextDouble() * 60
            a += d * cos(h) / 111_195.0; b += d * Math.sin(h) / 111_195.0 / cos(Math.toRadians(a)); LL(a, b) }
    }
    @Test fun givesTheSameAnswerAsComparingEveryPoint() {
        val r = java.util.Random(7); var some = 0
        for (lat in listOf(0.0, 51.0, -34.0, 69.5, 78.2)) for (k in 0 until 30) {
            val a = road(r, lat, -0.01 + k * 5.0, 900)
            // (the same road a little to the side, by an amount round the 40 m that counts, then on its own way)
            val off = r.nextDouble() * 70 / 111_195.0
            val b = a.take(300 + r.nextInt(500)).map { LL(it.lat + off, it.lon) }.let { it + road(r, it.last().lat, it.last().lon, 300) }
            val want = slow(a, b)
            if (want > 0.05 && want < 0.95) some++
            assertEquals("$lat $k", want, RoadGrid(a).shareOf(b), 0.0)
        }
        assertTrue("$some", some > 60)
    }
    @Test fun nothingToCompare() {
        assertEquals(0.0, RoadGrid(emptyList()).shareOf(listOf(LL(51.0, -1.0))), 0.0)
        assertEquals(0.0, RoadGrid(listOf(LL(51.0, -1.0))).shareOf(emptyList()), 0.0)
    }
    @Test fun aVeryLongRouteIsQuick() {
        val r = java.util.Random(3); val a = road(r, 50.0, 5.0, 60_000); val b = road(r, 50.0, 5.0, 60_000)
        val t = System.nanoTime(); RoadGrid(a).shareOf(b)
        assertTrue((System.nanoTime() - t) / 1_000_000 < 3_000)
    }
}
