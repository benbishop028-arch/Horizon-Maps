package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadFusionTest {
    private val t0 = 1_000_000_000L

    @Test fun freshTrafficBeatsStaleEvenFromSelectedProvider() {
        val stale = TrafficObs(0.0, 500.0, 2, 900.0, "tomtom", t0 - 30 * 60_000L)
        val fresh = TrafficObs(0.0, 500.0, 1, 120.0, "mapbox", t0 - 30_000L)
        val out = RoadFusion.fuseTraffic(listOf(stale, fresh), t0, "tomtom")
        assertEquals(1, out.size)
        assertTrue(out[0].delaySec in 100.0..160.0)
        assertEquals("mapbox", out[0].source)
    }

    @Test fun trafficFillsGapsAndKeepsClosureSeverity() {
        val a = TrafficObs(0.0, 200.0, 1, 60.0, "tomtom", t0 - 60_000L)
        val b = TrafficObs(150.0, 400.0, 2, 240.0, "mapbox", t0 - 60_000L)
        val out = RoadFusion.fuseTraffic(listOf(a, b), t0, "tomtom")
        assertTrue(out.any { it.start == 0.0 && it.end == 150.0 })
        assertTrue(out.any { it.severity == 2 && it.start <= 200.0 })
        assertTrue(out.last().end == 400.0)
    }

    @Test fun staleTrafficDisappears() {
        val old = TrafficObs(0.0, 500.0, 2, 400.0, "tomtom", t0 - 20 * 60_000L)
        assertTrue(RoadFusion.fuseTraffic(listOf(old), t0, "tomtom").isEmpty())
    }

    @Test fun hazardsClusterAndPreferFreshObservation() {
        val old = HazardObs("bump", 51.0, -1.0, "osm", t0 - 4 * 365 * 86_400_000L, confidence = 0.8)
        val fresh = HazardObs("bump", 51.00005, -1.00005, "report", t0 - 86_400_000L, confidence = 1.0, confirmed = true)
        val out = RoadFusion.fuseHazards(listOf(old, fresh), t0, "osm")
        assertEquals(1, out.size)
        assertTrue(out[0].score > 0.5)
        assertTrue(out[0].sources.contains("report"))
        assertTrue(Geo.dist(LL(out[0].lat, out[0].lon), LL(fresh.lat, fresh.lon)) < 1.0)
    }

    @Test fun freshGoneReportSuppressesOldHazard() {
        val pos = HazardObs("pothole", 51.0, -1.0, "report", t0 - 10 * 86_400_000L, confirmed = true)
        val gone = HazardObs("pothole", 51.00002, -1.0, "report", t0 - 60_000L, gone = true)
        assertTrue(RoadFusion.fuseHazards(listOf(pos, gone), t0, "report").isEmpty())
    }

    @Test fun potholeDecaysFasterThanBump() {
        val age = 120 * 86_400_000L
        val p = RoadFusion.hazardScore(HazardObs("pothole", 0.0, 0.0, "osm", t0 - age), t0)
        val b = RoadFusion.hazardScore(HazardObs("bump", 0.0, 0.0, "osm", t0 - age), t0)
        assertTrue("pothole $p bump $b", p < b)
    }
    @Test fun oneJamFromTwoServicesIsNotCountedTwice() {
        // the same 300 s jam from both services, their ends a little apart
        val a = TrafficObs(0.0, 1000.0, 2, 300.0, "mapbox", t0)
        val b = TrafficObs(500.0, 1500.0, 2, 300.0, "tomtom", t0)
        val total = RoadFusion.fuseTraffic(listOf(a, b), t0, "mapbox").sumOf { it.delaySec }
        assertTrue("total $total s", total in 300.0..460.0)
        // one report cut into pieces by another keeps its own delay
        val c = TrafficObs(0.0, 1000.0, 2, 300.0, "mapbox", t0)
        val d = TrafficObs(400.0, 600.0, 2, 60.0, "mapbox", t0)
        val total2 = RoadFusion.fuseTraffic(listOf(c, d), t0, "mapbox").sumOf { it.delaySec }
        assertEquals(300.0, total2, 1.0)
    }

    @Test fun oldBumpOnTheMapIsKept() {
        // a bump's last edit date is not its age (RouteExtras passes "now" for bumps); the score must not drop it
        val bump = HazardObs("bump", 51.0, -1.0, "osm", t0)
        assertEquals(1, RoadFusion.fuseHazards(listOf(bump), t0, "osm").size)
    }
}
