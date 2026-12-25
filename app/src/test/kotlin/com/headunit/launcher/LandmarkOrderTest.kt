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

class LandmarkBatchTest {
    @Test fun askedForTogetherTheyComeNearestFirst() {
        val q = java.util.concurrent.PriorityBlockingQueue<Runnable>(); val got = ArrayList<String>()
        fun add(seq: Long, batch: Long, n: String) = q.add(LandmarkStore.Job(LandmarkStore.NEAR, seq, batch) { got += n })
        add(2, 1, "old near"); add(3, 1, "old further"); add(5, 4, "nearest"); add(6, 4, "next"); add(7, 4, "furthest")
        while (q.isNotEmpty()) q.poll()!!.run()
        assertEquals(listOf("nearest", "next", "furthest", "old near", "old further"), got)
    }

    @Test fun everyMadeAheadPlaceIconIsOneTheMapCanAskFor() {
        val names = MapExtras.poiIconNames(true)
        assertEquals(names.size, names.toSet().size)
        for (n in listOf("hzp|d|food|restaurant", "hzp|d|travel|parking", "hzp|d|travel|fuel", "hzp|d|other|place_of_worship")) assertEquals(true, n in names)
    }
}
