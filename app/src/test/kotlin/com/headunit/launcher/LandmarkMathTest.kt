package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LandmarkMathTest {
    private fun mul(a: DoubleArray, b: DoubleArray) = DoubleArray(16) { i -> (0 until 4).sumOf { a[it * 4 + i % 4] * b[i / 4 * 4 + it] } }
    private fun rot(axis: Int, deg: Double): DoubleArray {
        val c = Math.cos(Math.toRadians(deg)); val s = Math.sin(Math.toRadians(deg))
        return if (axis == 0) doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0, c, s, 0.0, 0.0, -s, c, 0.0, 0.0, 0.0, 0.0, 1.0)
        else doubleArrayOf(c, s, 0.0, 0.0, -s, c, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0)
    }
    private fun scale(x: Double, y: Double, z: Double) = doubleArrayOf(x, 0.0, 0.0, 0.0, 0.0, y, 0.0, 0.0, 0.0, 0.0, z, 0.0, 0.0, 0.0, 0.0, 1.0)

    /** The map's matrix as it builds it: padding, tilt, bearing, then heights by [up] and everything by [all]. */
    private fun map(tilt: Double, bearing: Double, padX: Double, padY: Double, up: Double, all: Double): DoubleArray {
        val f = 3.0; val fx = f / 0.46
        val proj = doubleArrayOf(fx, 0.0, 0.0, 0.0, 0.0, f, 0.0, 0.0, -padX, padY, -1.02, -1.0, 0.0, 0.0, -2.0, 0.0)
        val move = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, -1300.0, 1.0)
        return listOf(proj, scale(1.0, -1.0, 1.0), move, rot(0, tilt), rot(2, -bearing), scale(1.0, 1.0, up), scale(all, all, all)).reduce(::mul)
    }

    @Test fun readsTheHeightScaleOutOfTheMapsMatrix() {
        for (tilt in listOf(0.0, 5.0, 20.0, 45.0)) for (b in listOf(0.0, 37.0, 200.0)) for (pad in listOf(0.0, 0.3)) for (up in listOf(4e-5, 3e-3, 1.2)) for (all in listOf(1.0, 0.01))
            assertEquals(1.0, LandmarkMath.heightScale(map(tilt, b, pad / 2, pad, up, all), 3.0 / 0.46, -1.0) / up, 1e-3)
    }

    @Test fun keepsTheGuessWhenItCannotTell() {
        assertEquals(7.0, LandmarkMath.heightScale(DoubleArray(16), 3.0, 7.0), 0.0)
        assertEquals(7.0, LandmarkMath.heightScale(map(85.0, 0.0, 0.0, 0.0, 1.0, 1.0), 3.0 / 0.46, 7.0), 0.0)
    }

    @Test fun theMiddleStaysShortOfThePolesOnlyFarOut() {
        assertEquals(72.0, LandmarkMath.latCap(1.0), 0.0); assertTrue(LandmarkMath.latCap(5.9) < 85.0); assertEquals(90.0, LandmarkMath.latCap(12.0), 0.0)
    }

    @Test fun tinyCopyIsSmallerAndKeepsTheShapesSize() {
        // a dome of many small faces
        val n = 60; val tris = n * n * 2; val raw = ByteBuffer.allocate(12 + tris * 36).order(ByteOrder.LITTLE_ENDIAN)
        raw.putInt(tris * 3).putFloat(0.02f).putFloat(100f)
        fun p(i: Int, j: Int) { val a = Math.PI * 2 * i / n; val e = Math.PI / 2 * j / n
            raw.putShort((5000 * Math.cos(a) * Math.cos(e)).toInt().toShort()).putShort((5000 * Math.sin(a) * Math.cos(e)).toInt().toShort()).putShort((5000 * Math.sin(e)).toInt().toShort())
            raw.put((127 * Math.cos(a) * Math.cos(e)).toInt().toByte()).put((127 * Math.sin(a) * Math.cos(e)).toInt().toByte()).put((127 * Math.sin(e)).toInt().toByte()).put(1).put(2).put(3) }
        for (i in 0 until n) for (j in 0 until n) { p(i, j); p(i + 1, j); p(i + 1, j + 1); p(i, j); p(i + 1, j + 1); p(i, j + 1) }
        val (b, c) = LandmarkMath.tiny(raw.array(), tris * 3)
        assertTrue("$c", c > 300 && c < tris * 3 / 2 && c % 3 == 0); assertEquals(c * 12, b.capacity())
        val top = (0 until c).maxOf { b.getShort(it * 12 + 4).toInt() }; assertTrue("$top", top > 4700)
        // faces still point outwards
        val out = (0 until c step 3).count { val o = it * 12; b.getShort(o) * b.get(o + 6) + b.getShort(o + 2) * b.get(o + 7) + b.getShort(o + 4) * b.get(o + 8) >= 0 }
        assertTrue(out > c / 3 * 0.95)
    }
}
