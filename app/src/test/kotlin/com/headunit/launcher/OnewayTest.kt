package com.headunit.launcher

import com.headunit.launcher.ui.osmNoteUrl
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class OnewayTest {
    private fun ids(style: String): List<String> { val a = JSONObject(style).getJSONArray("layers"); return (0 until a.length()).map { a.getJSONObject(it).getString("id") } }

    @Test fun onTheRoadsAndUnderBuildingsAndNames() {
        for (dark in listOf(false, true)) {
            val i = ids(MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark))
            assertEquals(1, i.count { it == MapExtras.ONEWAY })
            val at = i.indexOf(MapExtras.ONEWAY)
            assertTrue(at > i.indexOf("road-primary-bridge")); assertTrue(at < i.indexOf("building-3d")); assertTrue(at < i.indexOf("road-label"))
        }
    }

    @Test fun ownPictureByDayAndNightAndNoSorting() {
        for (dark in listOf(false, true)) {
            val l = MapExtras.onewayLayer("omt", dark)
            assertEquals(MapExtras.onewayIcon(dark), l.getJSONObject("layout").getString("icon-image"))
            assertFalse(l.toString().contains("sort-key"))
        }
    }

    @Test fun narrowAccessRoadsGetThemTooButOnlyCloserIn() {
        val f = MapExtras.onewayLayer("omt", false).getJSONArray("filter").toString()
        assertTrue(f.contains("""["all",[">=",["zoom"],17],["==",["get","class"],"service"]]"""))
        assertFalse(f.contains("motorway"))
    }

    @Test fun theNoteOpensAtTheSpot() =
        assertEquals("https://www.openstreetmap.org/note/new?lat=51.500000&lon=-0.120000#map=18/51.500000/-0.120000", osmNoteUrl(LL(51.5, -0.12)))
}
