package com.headunit.launcher

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The landmark layer's sums that need no graphics: the tiny copies, and how high the map stands things. */
internal object LandmarkMath {
    /** Tiny copies are this many steps across, so they are only used where a step is about 2.5 pixels or less. */
    const val STEPS = 28
    const val TINY_PX = 70.0

    /**
     * A tiny copy of a model (about a quarter of the light copy) for when it is only a few millimetres tall on the screen: corners in the
     * same step merge, and triangles that vanish or repeat are dropped. [raw] is a model file; returns its corners and how many.
     */
    fun tiny(raw: ByteArray, n: Int): Pair<ByteBuffer, Int> {
        val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        val lo = intArrayOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE); val hi = intArrayOf(Int.MIN_VALUE, Int.MIN_VALUE, Int.MIN_VALUE)
        for (i in 0 until n) for (k in 0 until 3) { val v = bb.getShort(12 + i * 12 + k * 2).toInt(); if (v < lo[k]) lo[k] = v; if (v > hi[k]) hi[k] = v }
        val size = Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2]))
        val cell = Math.max(1, (size + STEPS - 1) / STEPS)
        val side = STEPS + 1
        val rep = IntArray(side * side * side) { -1 }   // per step: the first corner found in it
        // (triangles already kept: a plain open table, so nothing is made for each triangle)
        var cap = 64; while (cap < n) cap = cap shl 1
        val seen = LongArray(cap)
        val out = ByteBuffer.allocate(n * 12).order(ByteOrder.nativeOrder())
        val id = IntArray(3); val at = IntArray(3); var kept = 0
        var t = 0
        while (t + 2 < n) {
            for (v in 0 until 3) {
                val o = 12 + (t + v) * 12
                val c = (bb.getShort(o) - lo[0]) / cell + side * ((bb.getShort(o + 2) - lo[1]) / cell + side * ((bb.getShort(o + 4) - lo[2]) / cell))
                if (rep[c] < 0) rep[c] = o
                id[v] = c; at[v] = rep[c]
            }
            val o0 = 12 + t * 12
            t += 3
            val a = id[0]; val b = id[1]; val c = id[2]
            if (a == b || b == c || a == c) continue
            val mn = Math.min(a, Math.min(b, c)); val mx = Math.max(a, Math.max(b, c)); val md = a + b + c - mn - mx
            val key = (mn.toLong() or (md.toLong() shl 16) or (mx.toLong() shl 32)) + 1
            var h = ((key * -7046029254386353131L) ushr 32).toInt() and (cap - 1)
            while (seen[h] != 0L && seen[h] != key) h = (h + 1) and (cap - 1)
            if (seen[h] == key) continue
            seen[h] = key
            val ax = bb.getShort(at[0]).toDouble(); val ay = bb.getShort(at[0] + 2).toDouble(); val az = bb.getShort(at[0] + 4).toDouble()
            val ux = bb.getShort(at[1]) - ax; val uy = bb.getShort(at[1] + 2) - ay; val uz = bb.getShort(at[1] + 4) - az
            val vx = bb.getShort(at[2]) - ax; val vy = bb.getShort(at[2] + 2) - ay; val vz = bb.getShort(at[2] + 4) - az
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
            val l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9) continue
            // (facing the way the original face did, whichever way round its corners were written)
            val s = (if (nx * raw[o0 + 6] + ny * raw[o0 + 7] + nz * raw[o0 + 8] < 0) -127 else 127) / l
            nx *= s; ny *= s; nz *= s
            for (o in at) {
                out.putShort(bb.getShort(o)).putShort(bb.getShort(o + 2)).putShort(bb.getShort(o + 4))
                out.put(nx.toInt().toByte()).put(ny.toInt().toByte()).put(nz.toInt().toByte())
                out.put(raw[o0 + 9]).put(raw[o0 + 10]).put(raw[o0 + 11])
            }
            kept += 3
        }
        out.flip()
        val buf = ByteBuffer.allocateDirect(kept * 12).order(ByteOrder.nativeOrder()); buf.put(out); buf.position(0)
        return Pair(buf, kept)
    }

    /**
     * How many map pixels the map's own matrix [p] makes of one unit of height, read out of the matrix itself; [guess] if that can't be told.
     * (Zoomed far out the map's middle can be pushed past the North Pole, where working it out from the middle's latitude goes wildly wrong
     * and stretched your arrow into a tall beam.) [fx]: the view's focal length across, in half screen widths.
     */
    fun heightScale(p: DoubleArray, fx: Double, guess: Double): Double {
        // the depth row holds how far away things get along the ground (the sine of the tilt) and with height (its cosine); the across row
        // has no height in it but the padding's shift, which is taken off, and gives the matrix's overall scale
        val g2 = p[3] * p[3] + p[7] * p[7]
        val scaleOf = { ox: Double -> Math.hypot(p[0] - ox * p[3], p[4] - ox * p[7]) / fx }
        val rough = scaleOf(0.0)
        if (!(rough > 0.0)) return guess
        val s = if (g2 > 1e-8 * rough * rough) scaleOf((p[0] * p[3] + p[4] * p[7]) / g2) else rough
        if (!(s > 0.0)) return guess
        val sin2 = g2 / (s * s)
        if (sin2 > 0.9) return guess
        val r = Math.abs(p[11]) / (s * Math.sqrt(1.0 - sin2))
        return if (r > 0.0 && r < 1e12) r else guess
    }

    /** How far north or south the middle of the map may be pushed: zoomed far out, past this the world slid off the screen. */
    fun latCap(zoom: Double): Double = if (zoom >= 6.0) 90.0 else if (zoom <= 3.0) 72.0 else 72.0 + (zoom - 3.0) / 3.0 * 13.0
}
