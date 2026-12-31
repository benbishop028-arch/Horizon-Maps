package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelPaintTest {
    private val red = 0xFFFF0000.toInt(); private val blue = 0xFF0000FF.toInt()
    /** Left half red, right half blue. */
    private val pic = ModelPaint.Pic(8, 8, IntArray(64) { if (it % 8 < 4) red else blue })

    private fun rgb(a: FloatArray, i: Int) = a.toList().subList(i * 3, i * 3 + 3)

    @Test fun partsSharingAPictureKeepTheirOwnColours() {
        val uv = floatArrayOf(0f, 0f, 0.4f, 0f, 0f, 1f, 0.6f, 0f, 1f, 0f, 1f, 1f)
        val c = ModelPaint.corners(pic, uv, intArrayOf(0, 1, 2, 3, 4, 5), 6)
        for (i in 0..2) assertEquals(listOf(1f, 0f, 0f), rgb(c, i))
        for (i in 3..5) assertEquals(listOf(0f, 0f, 1f), rgb(c, i))
    }

    @Test fun aCornerOnTheEdgeOfItsPatchTakesThePatchsColour() {
        // (its corners are exactly on the line between the two colours)
        val c = ModelPaint.corners(pic, floatArrayOf(0.5f, 0f, 0.5f, 1f, 0f, 0.5f), intArrayOf(0, 1, 2), 3)
        assertEquals(listOf(1f, 0f, 0f), rgb(c, 0))
    }

    @Test fun repeatingPicturesAndBadNumbers() {
        assertEquals(red, pic.at(3.1f, -2.5f)); assertEquals(blue, pic.at(-0.1f, 0f)); assertEquals(blue, pic.at(1f, 1f)); assertEquals(-1, pic.at(Float.NaN, 0f))
    }

    @Test fun cornersOutsideAnyTriangleGetTheAverage() {
        val c = ModelPaint.corners(pic, FloatArray(8), intArrayOf(0, 1, 2, 9, 0, 1), 4)
        assertEquals(0.5f, c[9], 0.01f); assertEquals(0.5f, c[11], 0.01f)
    }

    @Test fun movedPictures() {
        val uv = floatArrayOf(0.5f, 0.5f)
        ModelPaint.move(uv, 0.25, 0.0, 0.5, 1.0, 0.0)
        assertEquals(0.5f, uv[0], 1e-5f); assertEquals(0.5f, uv[1], 1e-5f)
    }
}
