package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapPlacesTest {
    @Test fun onARouteOnlyTheUsefulPlacesShow() {
        val all = MapExtras.poiFilter(null, false, true, true, false).toString(); val few = MapExtras.poiFilter(null, false, true, true, true).toString()
        assertTrue("fast_food" in few && "charging_station" in few && "\"bus\"" !in few)
        assertTrue(few.length > all.length)
        assertTrue("hzp|d|travel|charging_station" in MapExtras.poiIconNames(true))
    }

    /** Works out the few kinds of rule the places' filters use. */
    private fun ev(e: Any?, p: Map<String, Any>, z: Int): Any? {
        if (e !is org.json.JSONArray) return e
        fun x(i: Int) = ev(e.get(i), p, z)
        fun num(v: Any?) = (v as Number).toDouble()
        return when (val op = e.get(0)) {
            "literal" -> e.getJSONArray(1).let { a -> (0 until a.length()).map { a.get(it) } }
            "get" -> p[e.getString(1)]; "has" -> p.containsKey(e.getString(1)); "zoom" -> z; "geometry-type" -> "Point"
            "all" -> (1 until e.length()).all { x(it) == true }; "any" -> (1 until e.length()).any { x(it) == true }; "!" -> x(1) != true
            "==" -> x(1).let { a -> val b = x(2); if (a is Number && b is Number) num(a) == num(b) else a == b }; "!=" -> x(1) != x(2)
            ">=" -> num(x(1)) >= num(x(2)); "<" -> num(x(1)) < num(x(2))
            "in" -> x(2).let { h -> if (h is String) x(1).toString() in h else x(1) in (h as List<*>) }
            "coalesce" -> (1 until e.length()).firstNotNullOfOrNull { x(it) }; "downcase" -> x(1).toString().lowercase()
            "case" -> { var i = 1; while (i + 1 < e.length()) { if (x(i) == true) return x(i + 1); i += 2 }; x(i) }
            "match" -> { var i = 2; val v = x(1); while (i + 1 < e.length()) { val k = e.get(i); if (if (k is org.json.JSONArray) (0 until k.length()).any { k.get(it) == v } else k == v) return x(i + 1); i += 2 }; x(i) }
            else -> error("$op")
        }
    }

    @Test fun whatHelpsADriverShowsFirst() {
        val ls = org.json.JSONObject(MapLibreEngine.withScenery(OsmStyle.json(true, false), true)).getJSONArray("layers")
        val layers = (0 until ls.length()).map { ls.getJSONObject(it) }.filter { it.getString("id").startsWith("poi-r") }
        assertEquals(6, layers.size)
        // where two would overlap the more useful one stays: the map gives room to the topmost layer first. Never by a sort key, which
        // makes the map draw each label on its own (see MapExtras.poiLayers)
        assertEquals(listOf("poi-r1", "poi-r1-15", "poi-r1-park", "poi-r1-14", "poi-r1-fuel"), layers.map { it.getString("id") }.filter { it != "poi-r7" })
        for (k in 0 until ls.length()) assertTrue(ls.getJSONObject(k).optJSONObject("layout")?.has("symbol-sort-key") != true)
        fun first(cls: String, sub: String = cls, rank: Int = 30, name: String = "A place"): Int? = (12..20).firstOrNull { z ->
            layers.count { z >= it.getDouble("minzoom") && ev(it.getJSONArray("filter"), mapOf("class" to cls, "subclass" to sub, "rank" to rank, "name" to name), z) == true }.also { n -> assertTrue(n <= 1) } == 1 }
        assertEquals(13, first("fuel")); assertEquals(13, first("fuel", "charging_station")); assertEquals(16, first("parking"))
        assertEquals(14, first("grocery", "supermarket")); assertEquals(14, first("railway", "subway")); assertEquals(14, first("attraction", rank = 2)); assertEquals(14, first("hospital"))
        // shops, cafés and bars at the zoom the map sits at while driving about, not only close in
        for (c in listOf("museum", "attraction", "restaurant", "cafe", "bar", "beer", "fast_food", "lodging")) assertEquals(c, 15, first(c))
        assertEquals(15, first("shop", "convenience")); assertEquals(16, first("clothing_store", "clothes")); assertEquals(16, first("hairdresser")); assertEquals(16, first("shop", "gift"))
        // bus stops, clinics and offices only right up close, however highly the map's data ranks them; street clutter never
        assertEquals(18, first("bus", "bus_stop", 1)); assertEquals(18, first("hospital", "clinic", 1)); assertEquals(18, first("office", "company"))
        assertEquals(null, first("gate")); assertEquals(null, first("post", "post_box"))
    }
}
