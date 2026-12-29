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

    /** A town just over the border is inside both areas' boxes, but only one has its roads (#731, #792). */
    @org.junit.Test fun `the area that reaches the destination is used`() {
        val best = OfflineRouteCoveragePolicy
        val asked = ArrayList<String>()
        org.junit.Assert.assertEquals("b", best.best(listOf("a", "b"), { asked += it; it }, { it == "b" }, null))
        asked.clear()
        // the first one reaches it: the others aren't asked
        org.junit.Assert.assertEquals("a", best.best(listOf("a", "b"), { asked += it; it }, { true }, null))
        org.junit.Assert.assertEquals(listOf("a"), asked)
        // neither does alone: joined over the border
        org.junit.Assert.assertEquals("a+b", best.best(listOf("a", "b"), { it }, { '+' in it }, { x, y -> "$x+$y" }))
        // nothing does: the short one, as before
        org.junit.Assert.assertEquals("a", best.best(listOf("a", "b"), { it }, { false }, { _, _ -> throw IllegalStateException() }))
        // the first area can't plan at all
        org.junit.Assert.assertEquals("b", best.best(listOf("a", "b"), { if (it == "a") throw IllegalStateException("x") else it }, { true }, null))
        org.junit.Assert.assertThrows(IllegalStateException::class.java) { best.best(listOf("a"), { _: String -> throw IllegalStateException("x") }, { _: String -> true }, null) }
    }
}
