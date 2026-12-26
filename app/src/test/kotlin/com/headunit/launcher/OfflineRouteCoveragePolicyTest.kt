package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineRouteCoveragePolicyTest {
    @Test fun sameDownloadedAreaUsesOnePack() { assertEquals(OfflineRouteCoveragePolicy.Leg.SAME_AREA, OfflineRouteCoveragePolicy.leg("fr", "fr")) }
    @Test fun differentDownloadedAreasUseBorderJoin() { assertEquals(OfflineRouteCoveragePolicy.Leg.DIFFERENT_AREAS, OfflineRouteCoveragePolicy.leg("fr", "de")) }
    @Test fun uncoveredDestinationStopsAtCoverageEdge() { assertEquals(OfflineRouteCoveragePolicy.Leg.DESTINATION_UNCOVERED, OfflineRouteCoveragePolicy.leg("fr", null)) }
    @Test fun uncoveredStartingLocationIsRejected() { assertEquals(OfflineRouteCoveragePolicy.Leg.START_UNCOVERED, OfflineRouteCoveragePolicy.leg(null, "de")) }
    @Test fun aRouteStoppingAKilometreShortIsNotAnArrival() { assertEquals(true, 1074.0 > OfflineRouteCoveragePolicy.SHORT_M) }
    @Test fun planningTheRestIsTriedLessAndLessOften() { assertEquals(listOf(30_000L, 60_000L, 120_000L, 480_000L, 480_000L), listOf(0, 1, 2, 4, 9).map { OfflineRouteCoveragePolicy.retryMs(it) }) }
}
