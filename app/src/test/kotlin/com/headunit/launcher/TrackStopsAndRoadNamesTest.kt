package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackStopsAndRoadNamesTest {
    private val line = (0..10).map { LL(51.0, -1.0 + it * 0.01) }

    @Test fun aStopHalfwayAlongATrackIsNotVisitedBeforeItsStart() {
        val stop = LL(51.0001, -0.95)
        val track = listOf(line[0], line[3], line[8])
        val out = GpxStore.withStops(line, listOf(stop), track, LL(51.0, -1.1))
        assertEquals(listOf(line[0], line[3], stop, line[8]), out)
    }

    @Test fun aStopOffTheTrackOnTheWayToItsStartComesFirst() {
        val stop = LL(51.05, -1.08)
        val out = GpxStore.withStops(line, listOf(stop), listOf(line[0], line[5]), LL(51.05, -1.1))
        assertEquals(listOf(stop, line[0], line[5]), out)
    }
}
