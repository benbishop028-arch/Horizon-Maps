package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The map themes and the 3D cars ([MapThemes], [CarPicture]). */
class MapThemesTest {
    private val own = MapThemes.ids.filter { MapThemes.look(it, true) != null }
    private fun layers(id: String, dark: Boolean, dusk: Boolean = false, mine: Map<String, String> = emptyMap()): Map<String, JSONObject> {
        val t = MapLibreEngine.themeFor(id, dark, dusk, mine, "#8A5AD0", 40)
        val a = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(dark, dusk), dark, dusk = dusk, theme = t)).getJSONArray("layers")
        return (0 until a.length()).map { a.getJSONObject(it) }.associateBy { it.getString("id") }
    }
    private fun paint(l: JSONObject?, key: String) = l!!.getJSONObject("paint").get(key).toString()

    @Test fun oldThemesBecomeOnesThatAreStillThere() {
        for (g in listOf("faded", "grey", "arctic", "pastel", "neon", "forest", "sepia", "mapbox", "moonlight", "nonsense", "")) {
            val t = MapThemes.theme(g, false); assertTrue("$g -> $t", t in MapThemes.ids && !MapThemes.needsPlus(t))
        }
        for (t in MapThemes.ids) assertEquals(t, MapThemes.theme(t, false))
        // a Custom theme made from one that has gone keeps its colours
        assertEquals("sepia", MapThemes.customBase("sepia", false)); assertEquals("horizon", MapThemes.customBase("mapbox", false))
        assertFalse(ThemeLut.recolour("arctic", "#222737") == "#222737")
    }

    @Test fun onGooglePlayTheNewOnesNeedPlusAndTheOldOnesDont() {
        assertEquals(6, own.size); assertEquals(9, MapThemes.newCars.size)
        // (this is the GitHub edition: it doesn't show them, and one kept from a test build becomes the usual one)
        assertEquals(MapThemes.ids - own.toSet(), MapThemes.offered(MapThemes.ids)); assertEquals(MapThemes.cars.take(7) + "moto", MapThemes.offered(MapThemes.cars))
        assertEquals("horizon", MapThemes.theme("gold")); assertEquals("saloon", MapThemes.car("supercar")); assertEquals("horizon", MapThemes.customBase("synth"))
        assertEquals(MapThemes.ids, MapThemes.offered(MapThemes.ids, true))
        for (t in own) { assertEquals("horizon", MapThemes.theme(t, true)); assertEquals("horizon", MapThemes.customBase(t, true)) }
        for (t in MapThemes.ids - own.toSet()) assertEquals(t, MapThemes.theme(t, true))
        for (c in MapThemes.cars) assertEquals(if (MapThemes.needsPlus(c)) "saloon" else c, MapThemes.car(c, true))
        assertEquals("saloon", MapThemes.car("gone", false))
    }

    @Test fun everyPartOfTheMapIsInTheThemesColours() {
        for (id in own) for ((dark, dusk) in listOf(true to false, true to true, false to false)) {
            val l = MapThemes.look(id, dark)!!; val m = layers(id, dark, dusk)
            assertTrue(l.land in paint(m["background"], "background-color")); assertTrue(l.water in paint(m["water"], "fill-color")); assertTrue(l.green in paint(m["park"], "fill-color"))
            assertEquals(l.road, paint(m["road-minor"], "line-color")); assertEquals(l.road, paint(m["road-minor-bridge"], "line-color")); assertEquals(l.main, paint(m["road-primary"], "line-color"))
            val motor = paint(m["road-motorway"], "line-color"); assertTrue(motor, l.motor in motor && l.main in motor)
            assertEquals(l.main, paint(m["std-lanes-motorway-road"], "line-color"))
            assertTrue(paint(m["lanes-0-road"], "fill-color").startsWith("[\"rgba\"," + l.main.substring(1, 3).toInt(16)))
            assertEquals(l.text, paint(m["road-label"], "text-color"))
            val b = paint(m["building-3d"], "fill-extrusion-color"); assertTrue(b, l.low in b && l.tall in b)
            // nothing of the map's own ground, water, park or road colours is left
            val left = m.filterKeys { !it.startsWith("poi-") && it != "road-shield" }.filter { (_, o) -> Regex("#(EAEAEA|9CCCF0|B2DDA8|B5BDC2|ACB4BA|222737|232838|182B49|304039|4B5162|585E70|6B7184|B4B9C6)").containsMatchIn(o.optJSONObject("paint").toString()) }
            assertTrue("$id $dark $dusk: ${left.keys}", left.isEmpty())
        }
    }

    @Test fun otherThemesAndSatelliteAreLeftAlone() {
        assertNull(MapThemes.look("horizon", true)); assertNull(MapThemes.route("twilight", false)); assertNull(MapLibreEngine.themeFor("horizon", true, false, emptyMap(), "#8A5AD0", 40))
        val t = MapLibreEngine.themeFor("gold", true, false, emptyMap(), "#8A5AD0", 40)
        assertEquals(MapLibreEngine.withScenery(OsmStyle.json(true, false), true, satellite = true), MapLibreEngine.withScenery(OsmStyle.json(true, false), true, satellite = true, theme = t))
    }

    @Test fun customColoursGoOnTop() {
        val m = layers("gold", true, mine = mapOf("water" to "#123456", "main" to "#654321"))
        assertTrue("#123456" in paint(m["water"], "fill-color")); assertEquals("#654321", paint(m["road-primary"], "line-color"))
        assertEquals(MapThemes.look("gold", true)!!.road, paint(m["road-minor"], "line-color"))
    }

    /** The route stands out from the ground and the roads, and is never a traffic colour. */
    @Test fun routesStandOut() {
        fun rgb(h: String) = listOf(1, 3, 5).map { h.substring(it, it + 2).toInt(16) }
        fun far(a: String, b: String) = Math.sqrt(rgb(a).zip(rgb(b)).sumOf { (x, y) -> ((x - y) * (x - y)).toDouble() })
        for (id in own) for (n in listOf(true, false)) {
            val l = MapThemes.look(id, n)!!
            for (c in listOf(l.land, l.road, l.main, l.motor, l.water)) assertTrue("$id $n $c", far(l.route, c) > 90)
            for (c in listOf("#F9AB00", "#D93025", "#1EA362")) assertTrue("$id $n traffic $c", far(l.route, c) > 90)
            assertTrue("$id $n words", far(l.text, l.land) > 200)
        }
    }

    @Test fun everyCarHasItsFilesAndDraws() {
        for (c in MapThemes.cars) {
            val end = if (c == "saloon") "" else "_$c"
            val m = listOf("body", "parts").map { StreetModels.load(File("src/main/assets/models/car_$it$end.glb").readBytes(), false, it == "body") }
            for (x in m) { assertNotNull(c, x); assertTrue(x!!.idx.all { i -> (i.toInt() and 0xFFFF) < x.v.size / 12 }) }
            assertTrue("$c is too heavy", m.sumOf { it!!.idx.size / 3 } < 5000)
            val z = m.flatMap { k -> (0 until k!!.v.size / 12).map { k.v[it * 12 + 2] } }
            assertTrue("$c length ${z.max() - z.min()}", z.max() - z.min() in 3.4f..5.2f)
            val px = CarPicture.raster(m.map { it!! }, 0xFFD7263D.toInt(), 200, 200 / 5.6, 32.0, 58.0, 18.0)
            val full = px.count { it != 0 }; assertTrue("$c fills $full", full in 5000..26000)
            assertTrue("$c cut off", (0 until 200).all { px[it] == 0 && px[199 * 200 + it] == 0 && px[it * 200] == 0 && px[it * 200 + 199] == 0 })
        }
    }

    @Test fun `names on the satellite photos are white with a thin dark edge`() {
        fun names(sat: Boolean) = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(false, false), false, satellite = sat)).getJSONArray("layers").let { a ->
            (0 until a.length()).map { a.getJSONObject(it) }.first { it.getString("id") == "road-label" }.getJSONObject("paint") }
        assertEquals("#FFFFFF", names(true).getString("text-color")); assertEquals(1.3, names(true).getDouble("text-halo-width"), 0.0)
        assertTrue(names(false).getString("text-color") != "#FFFFFF")
    }
}
