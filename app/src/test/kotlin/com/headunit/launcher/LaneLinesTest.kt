package com.headunit.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaneLinesTest {
    private fun lines(l: LaneShapes.Lines?): LaneShapes.Lines { assertNotNull(l); return l!! }
    // (a straight road heading north from [lat0], [n] points [step] metres apart, at lon [lon])
    private fun north(lat0: Double, n: Int, step: Double, lon: Double = -0.5) = DoubleArray(2 * n) { if (it % 2 == 0) lon else lat0 + (it / 2) * step / 110_540.0 }

    @Test
    fun aThreeLaneMotorwayInBritainHasItsHardShoulderOnTheLeft() {
        val l = lines(LaneShapes.linesFor("motorway", 3, oneway = true, leftHand = true))
        assertEquals(3 * 3.6 + 3.3 + 0.5, l.width, 1e-9)
        assertEquals(2, l.dividers.size)
        assertEquals(-l.width / 2 + 3.3, l.edges[0], 1e-9)
        assertEquals(l.width / 2 - 0.5, l.edges[1], 1e-9)
        assertEquals(l.edges[0] + 3.6, l.dividers[0], 1e-9)
    }

    @Test
    fun onTheRightTheShoulderSwapsSides() {
        val l = lines(LaneShapes.linesFor("motorway", 2, oneway = true, leftHand = false))
        assertEquals(l.width / 2 - 3.3, l.edges[1], 1e-9)
    }

    @Test
    fun slipRoadsAreOneLaneWithoutACount() {
        assertEquals(0, lines(LaneShapes.linesFor("motorway_link", null, oneway = true, leftHand = true)).dividers.size)
    }

    @Test
    fun roadsWithoutALaneCountKeepTheirLook() {
        assertNull(LaneShapes.linesFor("trunk", null, oneway = true, leftHand = true))
        assertNull(LaneShapes.linesFor("primary", 1, oneway = false, leftHand = true))
    }

    @Test
    fun aTwoWayRoadIsCentredWithItsMiddleLine() {
        val l = lines(LaneShapes.linesFor("primary", 2, oneway = false, leftHand = true))
        assertEquals(0.0, l.dividers[0], 1e-9)
        assertEquals(-l.edges[0], l.edges[1], 1e-9)
    }

    @Test
    fun manyLanesAreCapped() {
        assertEquals(LaneShapes.MAX_DIVIDERS, lines(LaneShapes.linesFor("motorway", 12, oneway = true, leftHand = true)).dividers.size)
    }

    @Test
    fun drivingSide() {
        assertTrue(LaneShapes.leftHand(51.5, -0.1))
        assertTrue(LaneShapes.leftHand(50.8, -0.1))
        assertFalse(LaneShapes.leftHand(50.95, 1.85))
        assertFalse(LaneShapes.leftHand(48.85, 2.35))
        assertFalse(LaneShapes.leftHand(40.7, -74.0))
        assertFalse(LaneShapes.leftHand(35.1, 129.0))
    }

    @Test
    fun piecesOfOneRoadAreJoinedIntoOneLine() {
        val all = north(51.4, 30, 20.0)
        val a = LaneShapes.Way(1, "motorway", 3, true, all.copyOfRange(0, 20))
        val b = LaneShapes.Way(2, "motorway", 3, true, all.copyOfRange(18, 40))
        val c = LaneShapes.Way(3, "motorway", 3, true, all.copyOfRange(38, 60))
        // (given out of order)
        val all3 = LaneShapes.pieces(listOf(c, a, b), true)
        // (one solid line, its two loose ends faded out over 60 m each in four steps)
        val p = all3.filter { it.alpha == 1.0 }
        assertEquals(1, p.size)
        assertEquals(29 * 20.0 - 120.0, LaneShapes.length(p[0].pts), 0.5)
        assertEquals(8, all3.count { it.alpha < 1.0 })
    }

    @Test
    fun aRoadThatSplitsIsNotJoinedAcrossTheSplit() {
        val all = north(51.4, 20, 20.0)
        val a = LaneShapes.Way(1, "motorway", 3, true, all.copyOfRange(0, 20))
        val b = LaneShapes.Way(2, "motorway", 3, true, all.copyOfRange(18, 40))
        // (another road leaving where a ends)
        val c = LaneShapes.Way(3, "motorway", 3, true, doubleArrayOf(all[18], all[19], all[18] + 0.002, all[19] + 0.002))
        assertEquals(3, LaneShapes.pieces(listOf(a, b, c), true).count { it.alpha == 1.0 })
    }

    @Test
    fun bendsAreRoundedButTheEndsStay() {
        // a right-angle corner
        val p = doubleArrayOf(0.0, 51.0, 0.0, 51.001, 0.0015, 51.001)
        val s = LaneShapes.smooth(p)
        assertTrue(s.size > p.size)
        assertEquals(p[0], s[0], 0.0); assertEquals(p[1], s[1], 0.0)
        assertEquals(p[4], s[s.size - 2], 0.0); assertEquals(p[5], s[s.size - 1], 0.0)
        // the corner itself is cut off
        for (i in 0 until s.size / 2) assertFalse(s[2 * i] == 0.0 && s[2 * i + 1] == 51.001)
        // (a straight road is left alone)
        val st = north(51.0, 5, 30.0)
        assertArrayEquals(st, LaneShapes.smooth(st), 0.0)
    }

    @Test
    fun aLaneCountChangeIsTaperedOverAbout80Metres() {
        val all = north(51.4, 21, 20.0)
        val a = LaneShapes.Way(1, "motorway", 3, true, all.copyOfRange(0, 22))
        val b = LaneShapes.Way(2, "motorway", 4, true, all.copyOfRange(20, 42))
        val p = LaneShapes.pieces(listOf(a, b), true).filter { it.alpha == 1.0 }
        // the 3-lane road, then the 4-lane road growing out of it in one piece (not counting the faded loose ends)
        assertEquals(2, p.size)
        val w3 = lines(LaneShapes.linesFor("motorway", 3, true, true)).width
        val w4 = lines(LaneShapes.linesFor("motorway", 4, true, true)).width
        val sh = LaneShapes.shape(p.single { it.atStart != null })
        val w = sh.at.indices.map { sh.right[it] - sh.left[it] }
        assertEquals(w3, w.first(), 1e-6); assertEquals(w4, w.last(), 1e-6)
        // smoothly wider: never narrower again, and never by more than 35 cm from one point to the next
        assertTrue(w.zipWithNext().all { (x, y) -> y >= x - 1e-9 && y - x < 0.35 })
        assertEquals(w4, w[sh.at.indexOfFirst { it >= 79.9 }], 1e-6)
        // every line starts just where the 3-lane road's stopped, and the 4-lane road's count of lines
        assertEquals(5, sh.lines.size)
        val l3 = lines(LaneShapes.linesFor("motorway", 3, true, true)).all()
        assertTrue(sh.lines.all { l -> l3.any { Math.abs(it - l.first()) < 1e-6 } })
    }

    @Test
    fun aNewLanesLineStartsClearOfTheEdge() {
        val all = north(51.4, 21, 20.0)
        val p = LaneShapes.pieces(listOf(LaneShapes.Way(1, "motorway", 2, true, all.copyOfRange(0, 22)), LaneShapes.Way(2, "motorway", 3, true, all.copyOfRange(20, 42))), true)
        val f = org.json.JSONObject(LaneShapes.geoJson(p.filter { it.atStart != null }, 51.4)).getJSONArray("features")
        fun of(k: String) = (0 until f.length()).map { f.getJSONObject(it) }.single { it.getJSONObject("properties").getString("k") == k }.getJSONObject("geometry").getJSONArray("coordinates")
        val divs = of("d")
        // the old line carries on from the very start; the new one begins part of the way along
        val from = (0 until divs.length()).map { (divs.getJSONArray(it).getJSONArray(0).getDouble(1) - all[21]) * 110_540.0 }.sorted()
        assertEquals(2, from.size); assertEquals(0.0, from[0], 0.1); assertTrue("starts at ${from[1]}", from[1] in 15.0..50.0)
    }

    @Test
    fun aBendIsASmoothCurveThroughItsPoints() {
        // a gentle bend mapped as straight pieces 40 m long, turning 8 degrees at each point
        val p = DoubleArray(16); var x = 0.0; var y = 0.0; var h = 0.0
        for (i in 0 until 8) { p[2 * i] = x / (111_320.0 * Math.cos(Math.toRadians(51.0))); p[2 * i + 1] = 51.0 + y / 110_540.0; x += 40 * Math.sin(h); y += 40 * Math.cos(h); h += Math.toRadians(8.0) }
        val s = LaneShapes.smooth(p)
        for (i in 0 until 8) assertTrue((0 until s.size / 2).any { s[2 * it] == p[2 * i] && s[2 * it + 1] == p[2 * i + 1] })
        fun head(i: Int) = Math.toDegrees(Math.atan2((s[2 * i + 2] - s[2 * i]) * 111_320.0 * Math.cos(Math.toRadians(51.0)), (s[2 * i + 3] - s[2 * i + 1]) * 110_540.0))
        for (i in 1 until s.size / 2 - 1) assertTrue("${head(i) - head(i - 1)}", Math.abs(head(i) - head(i - 1)) < 4.0)
    }

    @Test
    fun aSlipRoadLeavesFromBesideTheMainRoad() {
        val main = north(51.4, 20, 20.0)
        val start = 10
        val link = DoubleArray(2 * 12) { if (it % 2 == 0) main[2 * start] + (it / 2) * 15.0 / 69_600.0 else main[2 * start + 1] + (it / 2) * 15.0 / 110_540.0 }
        val p = LaneShapes.pieces(listOf(LaneShapes.Way(1, "motorway", 3, true, main), LaneShapes.Way(2, "motorway_link", null, true, link)), true)
        val slip = p.filter { it.link }
        val full = lines(LaneShapes.linesFor("motorway_link", null, true, true)).width
        val w = LaneShapes.shape(slip.single { it.alpha == 1.0 }).let { sh -> sh.at.indices.map { sh.right[it] - sh.left[it] } }
        // its full width from the start, beside the main road's lanes (it was a spike out of the middle of the road), and never over them
        assertTrue(w.all { Math.abs(it - full) < 1e-6 })
        val one = slip.single { it.alpha == 1.0 }
        val i = (0 until one.pts.size / 2).first { one.pts[2 * it + 1] > main[2 * start + 1] + 40 / 110_540.0 }
        val east = (one.pts[2 * i] - main[2 * start]) * 111_320.0 * Math.cos(Math.toRadians(51.4))
        val half = lines(LaneShapes.linesFor("motorway", 3, true, true)).all().last()
        assertTrue("$east", east + one.lines.first() > half - 0.5)
    }

    @Test
    fun savedRoadsComeBackTheSame() {
        val w = listOf(LaneShapes.Way(42, "trunk", 2, true, north(51.4, 3, 10.0)), LaneShapes.Way(7, "motorway_link", null, true, north(51.5, 2, 10.0)))
        val back = LaneShapes.load(LaneShapes.save(w) + "broken line\n")
        assertEquals(2, back.size)
        assertEquals(42L, back[0].id); assertEquals(2, back[0].lanes); assertTrue(back[0].oneway)
        assertNull(back[1].lanes)
        assertArrayEquals(w[0].pts, back[0].pts, 1e-6)
    }

    @Test
    fun aRoadCutOffAtTheEdgeOfTheAreaKeepsItsLongestPart() {
        // (the server leaves points outside the area out, as nulls)
        val j = org.json.JSONArray("[{\"type\":\"way\",\"id\":5,\"tags\":{\"highway\":\"motorway\",\"lanes\":\"3\"},\"geometry\":[null," +
            "{\"lat\":51.0,\"lon\":-0.5},{\"lat\":51.001,\"lon\":-0.5},{\"lat\":51.002,\"lon\":-0.5},null,{\"lat\":51.004,\"lon\":-0.5}]}," +
            "{\"type\":\"way\",\"id\":6,\"tags\":{\"highway\":\"trunk\",\"lanes\":\"2\",\"oneway\":\"-1\"},\"geometry\":[{\"lat\":51.0,\"lon\":-0.4},{\"lat\":51.001,\"lon\":-0.4}]}," +
            "{\"type\":\"way\",\"id\":7,\"tags\":{\"highway\":\"motorway\",\"tunnel\":\"yes\"},\"geometry\":[{\"lat\":51.0,\"lon\":-0.3},{\"lat\":51.001,\"lon\":-0.3}]}]")
        val w = LaneShapes.waysFrom(j)
        assertEquals(2, w.size)
        assertEquals(6, w[0].pts.size)
        assertEquals(51.002, w[0].pts[5], 1e-9)
        assertTrue(w[0].oneway)
        // (a one-way road mapped against its traffic is turned round)
        assertEquals(51.001, w[1].pts[1], 1e-9)
        assertTrue(w[1].oneway)
    }

    @Test
    fun cutTakesThePartAlong() {
        val p = north(51.0, 11, 10.0)
        assertEquals(30.0, LaneShapes.length(LaneShapes.cut(p, 25.0, 55.0)), 0.01)
    }

    @Test fun offsetMovesToTheRightOfTheDirection() {
        // a road heading north: 10 m to the right is east (larger longitude), the same latitudes
        val p = LaneShapes.offset(doubleArrayOf(-1.0, 51.0, -1.0, 51.001), 10.0)
        val east = (p[0] + 1.0) * 111320.0 * Math.cos(Math.toRadians(51.0))
        assertEquals(10.0, east, 0.05)
        assertEquals(51.0, p[1], 1e-9)
        assertEquals(51.001, p[3], 1e-9)
    }

    @Test fun lanesAreAreasAndLinesInMetres() {
        val pieces = LaneShapes.pieces(listOf(LaneShapes.Way(1, "motorway", 3, true, doubleArrayOf(-1.0, 51.0, -1.0, 51.01))), true)
        val j = org.json.JSONObject(LaneShapes.geoJson(pieces, 51.0)).getJSONArray("features")
        val kinds = (0 until j.length()).map { j.getJSONObject(it).getJSONObject("properties") }.filter { it.getDouble("a") == 1.0 }.map { it.getString("k") }
        assertEquals(1, kinds.count { it == "s" })
        // (the two edges as one feature, the two lines between the three lanes as another)
        assertEquals(1, kinds.count { it == "e" })
        assertEquals(1, kinds.count { it == "d" })
    }

    @Test fun aMotorwayStretchWithNoLaneCountTakesItsNeighbours() {
        val all = north(51.4, 30, 20.0)
        val a = LaneShapes.Way(1, "motorway", 3, true, all.copyOfRange(0, 20))
        val b = LaneShapes.Way(2, "motorway", null, true, all.copyOfRange(18, 40), bridge = true)
        val c = LaneShapes.Way(3, "motorway", 3, true, all.copyOfRange(38, 60))
        val p = LaneShapes.pieces(listOf(a, b, c), true)
        // the bridge gets 3 lanes too, kept as its own piece (drawn over the roads under it)
        assertTrue(p.any { it.bridge && it.lines.size == 4 })
        assertTrue(p.any { !it.bridge })
    }

    @Test fun savedRoadsKeepTheirBridge() {
        val w = listOf(LaneShapes.Way(5, "motorway", 3, true, north(51.0, 3, 10.0), bridge = true))
        assertTrue(LaneShapes.load(LaneShapes.save(w))[0].bridge)
        // (an older save, without it)
        assertFalse(LaneShapes.load("5|motorway|3|1|0.0,51.0;0.0,51.001")[0].bridge)
    }

    @Test fun lanesCarryOnAlongTheSameRoadByNumberOrName() {
        val all = north(51.4, 30, 20.0)
        // an A-road that is a trunk road, then a primary road with no lane count, then a different road
        val a = LaneShapes.Way(1, "trunk", 2, true, all.copyOfRange(0, 20), ref = "A3")
        val b = LaneShapes.Way(2, "primary", null, true, all.copyOfRange(18, 40), ref = "A3", fast = true)
        val c = LaneShapes.Way(3, "primary", null, true, all.copyOfRange(38, 60), ref = "B3000", fast = true)
        val p = LaneShapes.pieces(listOf(a, b, c), true)
        // a and b are drawn (b took a's two lanes); c, another road, is not
        val drawn = p.sumOf { LaneShapes.length(it.pts) }
        assertEquals(19 * 20.0, drawn, 2.0)
        // the number and name are kept when saved
        val back = LaneShapes.load(LaneShapes.save(listOf(LaneShapes.Way(9, "primary", 2, true, north(51.0, 3, 10.0), ref = "A3", name = "Portsmouth Road"))))[0]
        assertEquals("A3", back.ref); assertEquals("Portsmouth Road", back.name)
    }

    // (a straight road heading east from [lon0] at [lat], [n] points [step] metres apart)
    private fun east(lon0: Double, n: Int, step: Double, lat: Double = 51.0) = DoubleArray(2 * n) { if (it % 2 == 1) lat else lon0 + (it / 2) * step / (111_320.0 * Math.cos(Math.toRadians(lat))) }

    @Test fun aZebraCrossingIsStripesAcrossItsRoad() {
        val road = north(51.0, 11, 10.0)
        val ways = listOf(LaneShapes.Way(1, "residential", null, false, road), LaneShapes.Way(-7, "_crossing", null, false, road.copyOfRange(10, 12)))
        val m = LaneShapes.markings(ways, true).single()
        assertEquals("z", m.k)
        // (a usual 5.5 m street: five stripes, each running along the road, about 2.8 m long)
        assertEquals(5, m.parts.size)
        val r = m.parts[0]
        assertEquals(2.8, Math.abs(r[3] - r[1]) * 110_540.0, 0.05)
    }

    @Test fun aRoadIntoARoundaboutGetsAGiveWayLineOnItsInboundHalf() {
        val ring = east(-0.5, 5, 10.0)
        val round = LaneShapes.Way(1, "primary", null, true, ring + ring.copyOfRange(0, 2), round = true)
        // a two-way road coming up from the south, ending on the roundabout's first point
        val inc = DoubleArray(12) { if (it % 2 == 0) -0.5 else 51.0 - (5 - it / 2) * 10.0 / 110_540.0 }
        val ms = LaneShapes.markings(listOf(round, LaneShapes.Way(2, "residential", null, false, inc)), true)
        val g = ms.single { it.k == "g" }
        // two dashed lines, both on the left half (driving on the left): west of the road's middle, going north
        assertEquals(2, g.parts.size)
        for (part in g.parts) { assertTrue(part[0] < -0.5); assertTrue(part[2] < -0.5) }
    }

    @Test fun turnArrowsAreDrawnOnEachLaneBeforeTheJunction() {
        val w = LaneShapes.Way(1, "primary", 2, true, north(51.0, 11, 10.0), turn = "left|through;right", fast = true)
        val t = LaneShapes.markings(listOf(w), true).single { it.k == "t" }
        // two places (the road is 100 m long); per lane a shaft, then per direction a branch and its two head lines
        assertEquals(2 * ((1 + 3) + (1 + 3 + 3)), t.parts.size)
        // and kept when saved
        val back = LaneShapes.load(LaneShapes.save(listOf(w)))[0]
        assertEquals("left|through;right", back.turn)
    }

    @Test fun laneLinesStopShortOfAJunction() {
        val all = north(51.0, 21, 10.0)
        // a two-lane road, ending where one road carries on and another turns off
        val a = LaneShapes.Way(1, "primary", 2, true, all.copyOfRange(0, 22), fast = true)
        val b = LaneShapes.Way(2, "primary", 2, true, all.copyOfRange(20, 42), fast = true)
        val c = LaneShapes.Way(3, "primary", 2, true, doubleArrayOf(all[20], all[21], all[20] + 0.004, all[21] + 0.0004), fast = true)
        val p = LaneShapes.pieces(listOf(a, b, c), true).first { it.alpha == 1.0 && Math.abs(it.pts[it.pts.size - 1] - all[21]) < 5e-5 && it.pts[1] < all[19] }
        assertEquals(LaneShapes.JUNCTION_GAP, p.trimEnd, 1e-9)
        // (its other end is a loose end, faded out, not a junction)
        assertEquals(0.0, p.trimStart, 1e-9)
    }

    @Test fun roundaboutsGetLanesAndCrossingsAreSaved() {
        val ring = east(-0.5, 12, 10.0)
        // (a roundabout on its own: no lanes; one a slip road comes off: its lanes)
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "primary", 2, true, ring, round = true)), true).isEmpty())
        val slip = LaneShapes.Way(2, "motorway_link", null, true, doubleArrayOf(-0.5, 50.999, ring[0], ring[1]))
        val p = LaneShapes.pieces(listOf(LaneShapes.Way(1, "primary", 2, true, ring, round = true), slip), true)
        assertTrue(p.any { it.link }); assertTrue(p.any { !it.link && it.lines.size == 3 })
        val back = LaneShapes.load(LaneShapes.save(listOf(LaneShapes.Way(-4, "_giveway", null, false, doubleArrayOf(-0.5, 51.0), ref = "forward"))))[0]
        assertTrue(back.point); assertEquals("forward", back.ref)
    }

    @Test fun twoWayRoadsGetNoLanes() {
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "primary", 4, false, north(51.0, 11, 10.0))), true).isEmpty())
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "trunk", 2, true, north(51.0, 11, 10.0))), true).isNotEmpty())
    }

    @Test fun townDualCarriagewaysGetNoLanes() {
        val road = north(51.0, 11, 10.0)
        // a one-way half of a 30 mph town street: none; of a 50 mph road: lanes; and the limit is kept when saved
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "primary", 3, true, road, fast = LaneShapes.fastLimit("30 mph"))), true).isEmpty())
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "primary", 3, true, road, fast = LaneShapes.fastLimit("50 mph"))), true).isNotEmpty())
        assertEquals(true, LaneShapes.fastLimit("GB:nsl_dual")); assertEquals(false, LaneShapes.fastLimit("50")); assertEquals(null, LaneShapes.fastLimit(""))
        assertEquals(false, LaneShapes.load(LaneShapes.save(listOf(LaneShapes.Way(1, "primary", 3, true, road, fast = false))))[0].fast)
        // a short piece on its own (round a traffic island): none
        assertTrue(LaneShapes.pieces(listOf(LaneShapes.Way(1, "trunk", 2, true, north(51.0, 4, 10.0))), true).isEmpty())
    }

    @Test fun standardLanesStandInUntilTheRealOnesCome() {
        val l = LaneShapes.standardLayers(false, 50.9, -1.47)
        assertEquals(10, l.size)
        assertEquals(l.size, l.map { it.getString("id") }.distinct().size)
        assertTrue(l.all { it.getString("id").startsWith(LaneShapes.STANDARD) && it.getDouble("minzoom") == 15.3 })
        assertTrue(LaneShapes.standardLayers(true, 50.9, -1.47, bridge = true).all { it.getString("id").endsWith("-bridge") })
    }
}
