package com.headunit.launcher
import org.junit.Assert.*
import org.junit.Test

class RoadPiecesTest {
    private fun id(level: Int, lat: Double, lon: Double): Int { val s = doubleArrayOf(4.0, 1.0, 0.25)[level]; return Math.floor((lat + 90) / s).toInt() * (360 / s).toInt() + Math.floor((lon + 180) / s).toInt() }
    /** Every square of the south of England, each level. */
    private val ix = RoadPieces.parseIndex("""{"format":1,"region":"x","built":"2026-12-23-1800","config":{},"pieces":[""" + (
        (0..2).flatMap { l -> val s = doubleArrayOf(4.0, 1.0, 0.25)[l]; val out = LinkedHashSet<Int>()
            var a = 50.1; while (a < 53) { var b = -4.9; while (b < 1.5) { out += id(l, a, b); b += s }; a += s }
            out.map { "[$l,$it,1000,3000]" } }).joinToString(",") + "]}")

    // the names in the England & Wales map of 23 December 2026, whose builder was newer than the app's engine: it stopped every route
    @Test fun leavesOutLimitsTheEngineDoesNotKnow() {
        val names = "auto bus taxi pedestrian motor_scooter motorcycle bicycle multimodal status tile transit truck skadi isochrone trace bikeshare auto_pedestrian centroid max_exclude_locations max_reachability max_radius max_street_radius max_timedep_distance max_timedep_distance_matrix max_alternates max_exclude_polygons_length max_exclude_polygons_vertices min_linear_cost_factor max_linear_cost_edges max_distance_disable_hierarchy_culling hierarchy_limits allow_hard_exclusions".split(" ")
        val j = org.json.JSONObject().put("mjolnir", org.json.JSONObject().put("tile", 1)).put("service_limits", org.json.JSONObject().apply { names.forEach { put(it, 1) } })
        OfflineRouter.onlyKnown(j)
        assertEquals(names.toSet() - setOf("tile", "max_street_radius"), j.getJSONObject("service_limits").keys().asSequence().toSet())
        assertEquals(1, j.getJSONObject("mjolnir").getInt("tile"))
        OfflineRouter.onlyKnown(org.json.JSONObject())
    }

    // (a piece the route builder made for this place: "2/000/818/660.gph" for Utrecht)
    @Test fun namesAndPlaces() {
        val p = RoadPieces.Piece(2, 818660, 1, 1)
        assertEquals("2/000/818/660.gph", p.path); assertEquals(52.0, p.south, 1e-9); assertEquals(5.0, p.west, 1e-9)
        assertEquals("1/051/305.gph", RoadPieces.Piece(1, 51305, 1, 1).path); assertEquals("0/003/196.gph", RoadPieces.Piece(0, 3196, 1, 1).path)
    }

    @Test fun onlyWhatATripNeeds() {
        val a = LL(50.9105, -1.4049); val b = LL(51.4545, -2.5879)   // Southampton to Bristol
        val l = RoadPieces.wanted(ix, listOf(a, b))
        assertTrue(l.any { it.level == 2 && it.tile == id(2, a.lat, a.lon) }); assertTrue(l.any { it.level == 2 && it.tile == id(2, b.lat, b.lon) })
        assertTrue(l.count { it.level == 2 } <= 8)
        assertTrue(l.any { it.level == 1 && it.tile == id(1, 51.2, -2.0) }); assertTrue(l.none { it.level == 1 && it.tile == id(1, 52.5, 0.5) })
        assertTrue(l.any { it.level == 0 })
        // a stop adds the roads round it, and a wide look only ever adds
        val stop = LL(51.0693, -1.7957)
        assertTrue(RoadPieces.wanted(ix, listOf(a, stop, b)).any { it.level == 2 && it.tile == id(2, stop.lat, stop.lon) })
        assertTrue(RoadPieces.wanted(ix, listOf(a, b), true).containsAll(l))
    }

    @Test fun coversOnlyWhereThereAreRoads() { assertTrue(RoadPieces.covers(ix, LL(50.91, -1.4))); assertFalse(RoadPieces.covers(ix, LL(48.85, 2.35))) }

    @Test fun oddListsAreRefused() {
        assertThrows(Exception::class.java) { RoadPieces.parseIndex("""{"format":2,"built":"2026-12-23-1800","pieces":[]}""") }
        assertThrows(Exception::class.java) { RoadPieces.parseIndex("""{"format":1,"built":"../../x","pieces":[]}""") }
        assertThrows(Exception::class.java) { RoadPieces.parseIndex("""{"format":1,"built":"2026-12-23-1800","pieces":[[7,1,1,1]]}""") }
    }

    @Test fun offeredWhereOneAreaHasTheWholeTrip() {
        val was = RoadPieces.base; RoadPieces.base = "https://example.invalid"
        try {
            val s = LL(50.9, -1.4); val paris = LL(48.85, 2.35)
            RoadPieces.useAreas(PieceAreas.britain())
            assertTrue(RoadPieces.reaches(listOf(s))); assertFalse(RoadPieces.reaches(listOf(s, paris)))
            RoadPieces.useAreas(PieceAreas(listOf(PieceAreas.Area("europe", "", listOf(s, paris).map { PieceAreas.cell(it.lat, it.lon) }.sorted().toIntArray()))))
            assertTrue(RoadPieces.reaches(listOf(s, paris))); assertFalse(RoadPieces.reaches(listOf(s, LL(40.7, -74.0))))
            RoadPieces.base = ""; assertFalse(RoadPieces.reaches(listOf(s)))
        } finally { RoadPieces.base = was; RoadPieces.useAreas(null) }
    }

    @Test fun everyLanguageHasTheWording() {
        for (c in listOf("nl", "de", "fr", "ja", "ar", "sq", "te")) assertEquals(16, I18nRoads.rows(c).size)
    }
}
