package com.headunit.launcher

import android.opengl.GLES20
import android.opengl.GLES30

/**
 * How long the graphics chip itself spends on each part of our 3D drawing, for the problem report: the time measured on the processor
 * only says how long it took to ask. One part of one frame in [EVERY] is timed, so it costs nothing to leave running. Only touched on
 * the map's drawing thread; does nothing on chips that can't measure it (GL_EXT_disjoint_timer_query).
 */
internal class ChipTimer {
    private var can = -1; private val id = IntArray(1); private val r = IntArray(1)
    private var waiting = -1; private var turn = 0; private var part = -1; private var open = false; private var since = 0

    /** The drawing surface was made again: the old numbers are gone with it. */
    fun forget() { can = -1; id[0] = 0; waiting = -1; part = -1; open = false }

    /** A new frame: reads the last answer once it is there, and picks the part to time in this one. */
    fun frame(frames: Int) {
        // (a frame that broke off half way)
        if (open) { GLES30.glEndQuery(ELAPSED); open = false }
        part = -1; since++
        if (can < 0) { while (GLES20.glGetError() != 0) { }; can = if ((GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: "").contains("GL_EXT_disjoint_timer_query")) 1 else 0 }
        if (can == 0) return
        if (waiting >= 0) {
            GLES30.glGetQueryObjectuiv(id[0], GLES30.GL_QUERY_RESULT_AVAILABLE, r, 0)
            if (r[0] == 0) { if (since > 300) waiting = -1; return }
            GLES30.glGetQueryObjectuiv(id[0], GLES30.GL_QUERY_RESULT, r, 0)
            val ns = r[0].toLong() and 0xFFFFFFFFL
            // (the chip changed speed or was taken away half way: that number means nothing)
            GLES20.glGetIntegerv(DISJOINT, r, 0)
            if (r[0] == 0 && ns < 2_000_000_000L) PerfStats.chip(PARTS[waiting], ns / 1e6)
            waiting = -1
        }
        if (frames % EVERY == 0) { part = turn; turn = (turn + 1) % PARTS.size }
    }
    fun start(p: Int) {
        if (p != part || open) return
        if (id[0] == 0) GLES30.glGenQueries(1, id, 0)
        GLES30.glBeginQuery(ELAPSED, id[0]); open = true
    }
    fun end(p: Int) { if (p == part && open) { GLES30.glEndQuery(ELAPSED); open = false; waiting = p; since = 0; part = -1 } }

    companion object {
        const val EVERY = 10
        const val BUILDINGS = 0; const val GROUND = 1; const val TREES = 2; const val DRESS = 3; const val LANDMARKS = 4
        private val PARTS = arrayOf("buildings", "ground shadows", "trees", "decorations and lamps", "landmarks")
        private const val ELAPSED = 0x88BF; private const val DISJOINT = 0x8FBB
    }
}
