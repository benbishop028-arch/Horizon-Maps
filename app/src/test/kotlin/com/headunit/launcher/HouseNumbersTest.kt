package com.headunit.launcher

import com.headunit.launcher.HouseNumbers.Do
import org.junit.Assert.*
import org.junit.Test

/** When house numbers show, with the map flat and tilted (#747). */
class HouseNumbersTest {
    private val a = LL(52.0, 19.0); private val far = LL(52.002, 19.0)

    @Test fun flatShowsAllCloseInAndNoneFurtherOut() {
        val h = HouseNumbers()
        assertEquals(Do.KEEP, h.step(0.0, 18.5, true, a))
        assertEquals(Do.HIDE, h.step(0.0, 17.0, false, a)); assertEquals(Do.KEEP, h.step(0.0, 16.0, false, a))
        assertEquals(Do.ALL, h.step(30.0, 18.1, false, a))
    }

    @Test fun tiltedShowsTheNearOnesOnceTheMapHasStopped() {
        val h = HouseNumbers()
        assertEquals(Do.HIDE, h.step(65.0, 19.0, false, a)); assertEquals(Do.WAIT, h.step(65.0, 19.0, false, a))
        assertFalse(h.settled(far, a))
        assertTrue(h.settled(a, a)); assertEquals(Do.KEEP, h.step(65.0, 18.3, false, a))
        assertEquals(Do.WAIT, h.step(65.0, 19.0, false, far))
        assertEquals(Do.HIDE, h.step(65.0, 18.0, false, far)); assertEquals(Do.KEEP, h.step(65.0, 18.3, false, far))
    }

    @Test fun neverTiltedOnARoute() {
        val h = HouseNumbers()
        h.step(65.0, 19.0, false, a); h.settled(a, a)
        assertEquals(Do.HIDE, h.step(65.0, 19.0, true, a)); assertEquals(Do.KEEP, h.step(65.0, 19.0, true, a))
        assertFalse(h.settled(a, a)); assertFalse(h.wants(a))
    }

    @Test fun missedOnesAreLookedForAgain() {
        val h = HouseNumbers()
        h.step(65.0, 19.0, false, a); h.settled(a, a); assertTrue(h.wants(a)); assertFalse(h.wants(far))
        h.missed(); assertEquals(Do.WAIT, h.step(65.0, 19.0, false, a))
    }

    @Test fun theNearLayerLooksLikeTheOthersAndSitsWithThem() {
        for (dark in listOf(false, true)) {
            val j = org.json.JSONObject(MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark)); val l = j.getJSONArray("layers")
            val all = (0 until l.length()).map { l.getJSONObject(it) }
            val i = all.indexOfFirst { it.getString("id") == HouseNumbers.NEAR }
            assertEquals("housenumber", all[i - 1].getString("id")); assertEquals(all[i - 1].getJSONObject("paint").toString(), all[i].getJSONObject("paint").toString())
            assertFalse(all[i].has("source-layer")); assertTrue(j.getJSONObject("sources").has(HouseNumbers.NEAR))
        }
        val o = org.json.JSONObject(HouseNumbers.json(listOf(TileRoads.HouseNumber("12A", 52.0, 19.0)))).getJSONArray("features").getJSONObject(0)
        assertEquals("12A", o.getJSONObject("properties").getString("housenumber")); assertEquals("[19,52]", o.getJSONObject("geometry").getJSONArray("coordinates").toString().replace(".0", ""))
    }
}
