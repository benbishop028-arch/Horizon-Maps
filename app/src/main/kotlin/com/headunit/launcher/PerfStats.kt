package com.headunit.launcher

/** Counters behind the on-screen performance monitor (Map settings > Performance). Cheap enough to leave running. */
object PerfStats {
    @Volatile var renders = 0          // map frames the renderer started
    @Volatile var moves = 0            // of those, the ones that moved the camera (the rest changed nothing you could see)
    @Volatile var ticks = 0            // arrow/camera updates done by the glide
    @Volatile var tickNsSum = 0L       // time those updates took on the main thread
    @Volatile var tickNsMax = 0L
    @Volatile var gapMsMax = 0L        // longest wait between two screen refreshes (main-thread stalls show up here)
    @Volatile var on = false

    // ---- what was slow, for the problem report ----
    private var frames = 0; private var slow = 0; private var verySlow = 0; private var worst = 0.0
    private var stalls = 0; private var stallWorst = 0L
    private class Job(var n: Int = 0, var sum: Double = 0.0, var max: Double = 0.0)
    private val jobs = HashMap<String, Job>()

    /** The map drew a frame in [ms]. */
    @Synchronized fun frame(ms: Double) { frames++; if (ms > 34.0) slow++; if (ms > 100.0) verySlow++; if (ms > worst) worst = ms }
    /** The app's own screen work held things up for [ms]. */
    @Synchronized fun stall(ms: Long) { if (ms > 5000L) return; stalls++; if (ms > stallWorst) stallWorst = ms }
    @Synchronized fun note(name: String, ms: Double) { val j = jobs.getOrPut(name) { Job() }; j.n++; j.sum += ms; if (ms > j.max) j.max = ms }
    inline fun <T> timed(name: String, work: () -> T): T {
        val t = System.nanoTime()
        try { return work() } finally { note(name, (System.nanoTime() - t) / 1e6) }
    }
    @Synchronized fun report(): String = String.format(java.util.Locale.UK, "Map speed: %d frames, %d over 34 ms, %d over 100 ms, worst %.0f ms · screen stalls over 50 ms: %d, worst %d ms",
        frames, slow, verySlow, worst, stalls, stallWorst) +
        (if (jobs.isEmpty()) "" else "\nSlowest jobs: " + jobs.entries.sortedByDescending { it.value.max }.take(8).joinToString(" · ") {
            String.format(java.util.Locale.UK, "%s %.0f ms at worst, %.0f usually, %d times", it.key, it.value.max, it.value.sum / it.value.n, it.value.n) })
}
