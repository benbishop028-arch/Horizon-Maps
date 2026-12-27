package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * When the map shows its house numbers. Looking down on the map: all of them, from zoom 18. Tilted over, the numbers of streets far off
 * filled the top of the screen, so there it's only the ones round the middle ([RADIUS] m), closer in, with no route on (desko1973, #747).
 * Those are picked again once the map has stopped somewhere new, never while it moves, and read from its tiles in the background.
 */
internal class HouseNumbers {
    enum class Do { KEEP, HIDE, ALL, WAIT }
    private enum class Shown { NONE, ALL, NEAR }

    private var shown = Shown.ALL
    private var at: LL? = null
    private var near = false

    /** A new style: it starts with all of them. */
    fun reset() { shown = Shown.ALL; at = null; near = false }

    /** What to do now the camera is here. [Do.WAIT]: look again in a moment with [settled], and show the near ones if it has stopped. */
    fun step(tilt: Double, zoom: Double, route: Boolean, c: LL): Do {
        val flat = tilt < 50.0
        // (a little further out before they go than before they come, so a zoom that drifts doesn't switch them back and forth)
        near = !flat && !route && zoom >= (if (near) 18.2 else 18.5)
        return when {
            flat && zoom >= 18.0 -> if (shown == Shown.ALL) Do.KEEP else { shown = Shown.ALL; at = null; Do.ALL }
            near -> if (shown == Shown.ALL) { shown = Shown.NONE; Do.HIDE } else if (shown == Shown.NEAR && at?.let { Geo.dist(it, c) < RADIUS / 2 } == true) Do.KEEP else Do.WAIT
            shown == Shown.NONE -> Do.KEEP
            else -> { shown = Shown.NONE; at = null; Do.HIDE }
        }
    }

    /** The camera was at [from] a moment ago and is at [c] now: true if the ones round [c] should be shown. */
    fun settled(from: LL, c: LL): Boolean {
        if (!near || Geo.dist(from, c) > 5.0) return false
        shown = Shown.NEAR; at = c
        return true
    }

    /** Whether the ones round [c], asked for a moment ago, are still the ones to show. */
    fun wants(c: LL): Boolean = shown == Shown.NEAR && at == c

    /** They couldn't be had: looked for again when the map next moves. */
    fun missed() { shown = Shown.NONE; at = null }

    companion object {
        const val RADIUS = 120.0

        /** The map's layer and source for the near ones: the numbers' own look, from the ones [TileRoads.numbers] found. */
        const val NEAR = "housenumber-near"
        const val NONE = "{\"type\":\"FeatureCollection\",\"features\":[]}"
        fun nearLayer(all: JSONObject): JSONObject = JSONObject(all.toString()).put("id", NEAR).put("source", NEAR).apply { remove("source-layer") }

        fun json(l: List<TileRoads.HouseNumber>): String = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply {
            for (n in l) put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("housenumber", n.text))
                .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(n.lon).put(n.lat))))
        }).toString()
    }
}
