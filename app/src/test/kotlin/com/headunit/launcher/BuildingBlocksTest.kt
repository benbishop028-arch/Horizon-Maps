package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** Only the buildings on the screen are drawn: grouped by where they stand (see [BuildingMesh.Blocks]). */
class BuildingBlocksTest {
    private val unit = 0.4; private val ext = 4096
    private fun house(x: Int, y: Int, w: Int = 30, h: Double = 9.0) = BuildingMesh.Bld(listOf(intArrayOf(x, y, x + w, y, x + w, y + w, x, y + w)), h, 0.0)
    private val town = (0 until 40).flatMap { i -> (0 until 40).map { j -> house(20 + i * 100, 20 + j * 100) } }.shuffled(java.util.Random(4))
    private fun at(c: BuildingMesh.Chunk, i: Int, k: Int): Double { val o = i * BuildingMesh.STRIDE + 2 * k; return ((c.verts[o].toInt() and 255) or (c.verts[o + 1].toInt() shl 8)) * BuildingMesh.Q }

    private fun check(m: BuildingMesh.Mesh) {
        for (c in m.chunks) {
            var solid = 0; var shade = 0
            for (b in 0 until c.blocks.n) {
                // the blocks follow one another with nothing left out, and nothing in one sticks out of its box
                assertEquals(solid, c.blocks.at[4 * b]); assertEquals(shade, c.blocks.at[4 * b + 2])
                val o = 5 * b; val box = c.blocks.box
                fun inside(i: Int) { val v = i and 0xFFFF
                    assertTrue(at(c, v, 0) >= box[o] - 0.06 && at(c, v, 0) <= box[o + 2] + 0.06 && at(c, v, 1) >= box[o + 1] - 0.06 && at(c, v, 1) <= box[o + 3] + 0.06 && at(c, v, 2) <= box[o + 4] + 0.06) }
                for (k in 0 until c.blocks.at[4 * b + 1]) inside(c.solid[solid + k].toInt())
                for (k in 0 until c.blocks.at[4 * b + 3]) inside(c.shade[shade + k].toInt())
                solid += c.blocks.at[4 * b + 1]; shade += c.blocks.at[4 * b + 3]
            }
            assertEquals(c.nSolid, solid); assertEquals(c.nShade, shade)
        }
    }
    @Test fun everyTriangleIsInOneBlockAndInsideItsBox() {
        for (sloped in listOf(true, false)) { val m = BuildingMesh.build(town, ext, unit, { false }, sloped = sloped); assertEquals(1600, m.buildings); check(m); assertTrue(m.chunks.sumOf { it.blocks.n } >= 64) }
        check(BuildingMesh.build(town, ext, unit, { false }, simple = true))
    }
    @Test fun aDistantBuildingAcrossTwoNearTilesIsCutBetweenThem() {
        val m = BuildingMesh.build(listOf(house(2000, 500, 96)), ext, unit, { false }, simple = true); check(m)
        // (one half each side of the line, and no block reaching over it but for the shade's margin)
        assertEquals(2, m.chunks.sumOf { it.blocks.n }); val b = m.chunks[0].blocks
        val mids = (0 until b.n).map { (b.box[5 * it] + b.box[5 * it + 2]) / 2 }.sorted()
        assertTrue("$mids", mids[0] < 0 && mids[1] > 0)
    }
    @Test fun whatIsBehindOrBesideTheScreenIsLeftOut() {
        // looking north from the middle: w is how far ahead, the screen as wide as that
        val m = FloatArray(16); m[0] = 1f; m[7] = -1f; m[9] = 1f; m[10] = 0f
        fun see(x0: Float, y0: Float, x1: Float, y1: Float) = BuildingMesh.inView(m, floatArrayOf(x0, y0, x1, y1, 10f), 0)
        assertTrue(see(-20f, -200f, 20f, -160f)); assertFalse(see(-20f, 100f, 20f, 140f)); assertFalse(see(400f, -200f, 440f, -160f))
        assertTrue(see(150f, -200f, 440f, -160f))   // half on
        assertTrue(see(-500f, -500f, 500f, 500f))   // all round you
    }

    private fun round(n: Int, r: Double, h: Double = 12.0, squash: Double = 1.0) = BuildingMesh.Bld(listOf(IntArray(n * 2) { i ->
        val a = 2 * Math.PI * (i / 2) / n; Math.round(if (i % 2 == 0) 1000 + r * Math.cos(a) else 1000 + r * squash * Math.sin(a)).toInt() }), h, 0.0)
    private fun shade(b: BuildingMesh.Bld) = BuildingMesh.build(listOf(b), ext, unit, { false }).chunks[0].verts[BuildingMesh.STRIDE - 1].toInt() and 15

    /** Round tanks and silos have no windows (#829); houses, blocks, ovals and round towers keep theirs. */
    @Test fun tanksHaveNoWindows() {
        for (n in listOf(8, 10, 16, 24)) for (r in listOf(12.0, 40.0, 100.0)) { assertTrue("$n $r", BuildingMesh.tank(round(n, r))); assertEquals(BuildingMesh.NO_WINDOWS, shade(round(n, r))) }
        for (b in listOf(house(100, 100), round(6, 30.0), round(20, 40.0, h = 60.0), round(20, 40.0, squash = 0.7))) assertFalse(BuildingMesh.tank(b))
        for (b in town) assertTrue(shade(b) < BuildingMesh.NO_WINDOWS)
    }
}
