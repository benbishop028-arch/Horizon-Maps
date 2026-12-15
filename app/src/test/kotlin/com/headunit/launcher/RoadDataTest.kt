package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadDataTest {
    private fun line(lat0: Double = 51.0, lon: Double = -1.0, n: Int = 11): List<LL> =
        (0 until n).map { i -> LL(lat0 + i * 0.0001, lon) }

    private fun route(pts: List<LL>, lanes: List<LaneSec> = emptyList(), tunnels: List<Pair<Double, Double>> = emptyList()): Route {
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, emptyList(), cum.last(), 0.0, 0.0, lanes).also { it.tunnels = tunnels }
    }

    @Test fun gradeFromOsmTags() {
        assertEquals(RoadData.OVERPASS, RoadData.gradeFromFields("yes", "", "", "", ""))
        assertEquals(RoadData.UNDERPASS, RoadData.gradeFromFields("", "yes", "", "", ""))
        // a layer number or a canopy alone is not a bridge or a tunnel (roads in cuttings, on embankments, under arcades)
        assertNull(RoadData.gradeFromFields("", "", "", "", "1"))
        assertNull(RoadData.gradeFromFields("", "", "", "", "-1"))
        assertNull(RoadData.gradeFromFields("", "", "yes", "", ""))
        assertEquals(RoadData.OVERPASS, RoadData.gradeFromFields("", "", "", "bridge", ""))
        assertNull(RoadData.gradeFromFields("no", "", "", "", "0"))
    }

    @Test fun wayAlongRouteBecomesGradeSectionButCrossingWayDoesNot() {
        val r = route(line())
        val along = listOf(r.pts[3], r.pts[4], r.pts[5], r.pts[6])
        val sec = RoadData.waySection(r, along, RoadData.OVERPASS)
        assertNotNull(sec)
        assertEquals(r.cum[3], sec!!.off, 2.0)
        assertEquals(r.cum[6], sec.end, 2.0)
        // a bridge crossing the route at right angles is not our road
        val cross = listOf(LL(r.pts[5].lat, r.pts[5].lon - 0.0002), LL(r.pts[5].lat, r.pts[5].lon + 0.0002))
        assertNull(RoadData.waySection(r, cross, RoadData.OVERPASS))
    }

    @Test fun mergeGradesFillsTunnels() {
        val r = route(line())
        assertTrue(RoadData.mergeGrades(r, listOf(
            GradeSec(r.cum[1], r.cum[3], RoadData.OVERPASS),
            GradeSec(r.cum[6], r.cum[8], RoadData.UNDERPASS),
        )))
        assertEquals(2, r.grades.size)
        assertEquals(RoadData.OVERPASS, r.grades[0].kind)
        assertEquals(RoadData.UNDERPASS, r.grades[1].kind)
        assertEquals(1, r.tunnels.size)
        assertEquals(r.grades[1].off, r.tunnels[0].first, 2.0)
    }

    @Test fun consolidateKeepsSelectedLanesAndFillsMissingOnes() {
        val a = route(line(lon = -1.0))
        val b = route(line(lon = -1.00006)) // about 4 m to the side, same direction
        val lane = LaneSec(b.cum[5], b.cum[8], listOf(Lane(listOf("STRAIGHT"), "STRAIGHT"), Lane(listOf("LEFT"), null)))
        b.lanes = listOf(lane)
        b.tunnels = listOf(b.cum[2] to b.cum[4])
        RoadData.consolidate(a, b)
        assertEquals(1, a.lanes.size)
        assertEquals(a.cum[5], a.lanes[0].off, 3.0)
        assertEquals(1, a.tunnels.size)
        assertTrue(a.grades.any { it.kind == RoadData.UNDERPASS })
        // the selected route already had its own lanes here: its data stays
        val own = LaneSec(a.cum[5], a.cum[8], listOf(Lane(listOf("STRAIGHT"), null)))
        val c = route(line(lon = -1.0), lanes = listOf(own))
        RoadData.consolidate(c, b)
        assertEquals(1, c.lanes.size)
        assertEquals("STRAIGHT", c.lanes[0].lanes.first().dirs.first())
        assertEquals(null, c.lanes[0].lanes.first().follow)
    }

    @Test fun roadAlongsideIsNotTakenAsTheRoutesOwn() {
        val r = route(line())
        // a tunnel about 20 m to the side, running the same way (the surface road beside an underpass)
        val beside = line(lon = -1.00029).subList(3, 7)
        assertNull(RoadData.waySection(r, beside, RoadData.UNDERPASS))
    }

    @Test fun lanesAreNotBorrowedWhereTheRoutesSplit() {
        // both go north together, then b bears away east after the lane section: b's lane advice is for its own turn
        val shared = line(n = 11)
        val a = route(shared + (1..12).map { i -> LL(51.001 + i * 0.0001, -1.0) })
        val b = route(shared + (1..12).map { i -> LL(51.001 + i * 0.00005, -1.0 + i * 0.00012) })
        b.lanes = listOf(LaneSec(b.cum[5], b.cum[10], listOf(Lane(listOf("STRAIGHT"), null), Lane(listOf("RIGHT"), "RIGHT"))))
        RoadData.consolidate(a, b)
        assertTrue(a.lanes.isEmpty())
    }

    @Test fun borrowedLanesRememberWhereTheyCameFrom() {
        val a = route(line(lon = -1.0)); a.from = "mapbox"
        val b = route(line(lon = -1.00006)); b.from = "tomtom"
        b.lanes = listOf(LaneSec(b.cum[5], b.cum[8], listOf(Lane(listOf("STRAIGHT"), "STRAIGHT"))))
        RoadData.consolidate(a, b, traffic = false)
        assertEquals("tomtom", a.lanes.single().src)
    }

    @Test fun missingLanesNeedsSeveralTurnsWithout() {
        val pts = line(n = 60)
        fun withSteps(lanes: List<LaneSec>): Route {
            val r0 = route(pts, lanes)
            val steps = listOf(Step(0.0, "DEPART", "", ""), Step(r0.cum[15], "LEFT", "", ""), Step(r0.cum[30], "RIGHT", "", ""),
                Step(r0.cum[45], "LEFT", "", ""), Step(r0.len, "ARRIVE", "", ""))
            return Route(r0.pts, r0.cum, steps, r0.len, 0.0, 0.0, lanes)
        }
        assertTrue(RoadData.missingLanes(withSteps(emptyList())))
        val r = route(pts)
        val all = listOf(15, 30, 45).map { i -> LaneSec(r.cum[i - 5], r.cum[i], listOf(Lane(listOf("LEFT"), null))) }
        assertFalse(RoadData.missingLanes(withSteps(all)))
    }

    @Test fun coverageTellsTheSameRoadFromAnother() {
        val a = route(line(n = 40))
        assertTrue(RoadData.coverage(a, route(line(n = 40, lon = -1.00005))) > 0.9)
        assertTrue(RoadData.coverage(a, route(line(n = 40, lon = -1.01))) < 0.1)
    }

    @Test fun gridLookupFindsTheSameSectionAsAFullScan() {
        // a long winding route, and a bridge along part of it
        val pts = (0 until 2000).map { i -> LL(51.0 + i * 0.0001, -1.0 + 0.002 * Math.sin(i / 40.0)) }
        val r = route(pts)
        val way = pts.subList(1200, 1230)
        val full = RoadData.waySection(r, way, RoadData.OVERPASS)
        val fast = RoadData.waySection(r, way, RoadData.OVERPASS, grid = RoadData.SegGrid(r))
        assertNotNull(full)
        assertEquals(full!!.off, fast!!.off, 0.01)
        assertEquals(full.end, fast.end, 0.01)
    }

    @Test fun queryLineStaysOnTheRoad() {
        val pts = (0 until 3000).map { i -> LL(51.0 + i * 0.0001, -1.0 + 0.003 * Math.sin(i / 60.0)) }
        val r = route(pts)
        val q = RoadData.queryLine(r)
        assertTrue(q.size in 3..350)
        // every route point stays within about 12 m of the simplified line
        val kx = Math.cos(Math.toRadians(51.0)) * 111320.0; val ky = 110574.0
        for (p in pts) {
            var best = Double.MAX_VALUE
            for (k in 0 until q.size - 1) {
                val ax = (q[k].lon - p.lon) * kx; val ay = (q[k].lat - p.lat) * ky
                val dx = (q[k + 1].lon - q[k].lon) * kx; val dy = (q[k + 1].lat - q[k].lat) * ky
                val l2 = dx * dx + dy * dy
                val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                best = minOf(best, Math.hypot(ax + dx * t, ay + dy * t))
            }
            assertTrue("$best m off", best < 13.0)
        }
    }

    @Test fun sampleRouteCoversStartAndEnd() {
        val r = route(line())
        val pts = RoadData.sampleRoute(r, step = 20.0, maxPts = 20)
        assertTrue(pts.size >= 2)
        assertTrue(Geo.dist(pts.first(), r.pts.first()) < 1.0)
        assertTrue(Geo.dist(pts.last(), r.pts.last()) < 1.0)
        assertFalse(pts.isEmpty())
    }
    @Test fun tomTomTimingCountsWhereItIsNewerAndTheRoutesOwnWinsATie() {
        // Mapbox's answer from ten minutes ago: a 60 s hold-up on the first half
        val r = route(line())
        r.from = "mapbox"; r.fetchedAtMs = 1_000L; r.time = 900.0; r.delay = 60.0
        r.delays = listOf(DelaySeg(0.0, r.len / 2, 60.0))
        val tt = route(line())
        tt.from = "tomtom"; tt.time = 3000.0; tt.delay = 2000.0
        tt.delays = listOf(DelaySeg(0.0, tt.len, 2000.0))
        // TomTom now says 2000 s along the whole road: newer, so it wins everywhere
        RoadData.applyTomTomTiming(r, tt, 601_000L)
        assertEquals(2000.0, r.delays.sumOf { it.secs }, 1.0)
        assertEquals(900.0 + 2000.0 - 60.0, r.time, 1.0)
        assertEquals(r.delay, r.trafficDelaySec, 0.01)
        assertEquals(r.time, r.freeFlow + r.delay, 0.01)
        // and the time left once driving is the same sum as the card
        assertEquals(r.time, RoadData.timeLeft(r, 0.0).first, 1.0)

        // given at the same moment: the route's own service wins where it covers the road
        val r2 = route(line())
        r2.from = "mapbox"; r2.fetchedAtMs = 1_000L; r2.time = 900.0; r2.delay = 60.0
        r2.delays = listOf(DelaySeg(0.0, r2.len / 2, 60.0))
        RoadData.applyTomTomTiming(r2, tt, 5_000L)
        assertEquals(60.0, r2.delays.sumOf { it.secs }, 1.0)
        assertEquals(900.0, r2.time, 1.0)
    }

    @Test fun aNewerClearRoadBeatsAnOlderJam() {
        val r = route(line())
        r.from = "tomtom"; r.fetchedAtMs = 1_000L; r.time = 1200.0; r.delay = 600.0
        r.delays = listOf(DelaySeg(0.0, r.len, 600.0))
        val mb = route(line(lon = -1.00003))
        mb.from = "mapbox"; mb.fetchedAtMs = 400_000L; mb.time = 600.0; mb.delay = 0.0
        RoadData.consolidate(r, mb)
        assertTrue(r.delays.sumOf { it.secs } < 1.0)
        assertEquals(600.0, r.time, 1.0)
    }

    @Test fun speedLimitsFillTheGapsFromTheOtherService() {
        val a = route(line(n = 41))
        a.limits = listOf(LimitSec(0.0, 100.0, 13.4))
        val b = route(line(n = 41, lon = -1.00003))
        b.limits = listOf(LimitSec(0.0, b.len, 22.3))
        RoadData.mergeLimits(a, b)
        // its own limit kept, the rest from the other
        assertEquals(13.4, a.limits.first().ms, 0.01)
        assertEquals(100.0, a.limits.first().end, 1.0)
        assertTrue(a.limits.any { it.ms > 22.0 && it.off <= 101.0 && it.end > a.len - 40.0 })
    }

}
