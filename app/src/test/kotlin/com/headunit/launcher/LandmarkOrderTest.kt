package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LandmarkOrderTest {
    @Test fun nearbyLandmarksDownloadBeforeDistantOnesNewestFirst() {
        val q = java.util.concurrent.PriorityBlockingQueue<Runnable>(); val got = ArrayList<String>()
        fun add(rank: Int, seq: Long, n: String) = q.add(LandmarkStore.Job(rank, seq) { got += n })
        add(LandmarkStore.DISTANT, 1, "far1"); add(LandmarkStore.NEAR, 2, "near old"); add(LandmarkStore.DISTANT, 3, "far2")
        add(LandmarkStore.NEAR, 4, "near new"); add(LandmarkStore.LIST, 5, "list")
        while (q.isNotEmpty()) q.poll()!!.run()
        assertEquals(listOf("list", "near new", "near old", "far2", "far1"), got)
    }
}
