package com.headunit.launcher

import android.content.Context
import org.json.JSONArray

/**
 * The list of landmark models: the bundled ones (assets/landmarks/index.json, read once) and the ones from the downloadable library
 * ([LandmarkStore]) that have been listed so far for the places the map has looked at. Where each one stands and its ground outline.
 */
object LandmarkIndex {
    class Entry(val id: String, val name: String, val lat: Double, val lon: Double, val footprint: JSONArray?, val remote: Boolean = false)

    @Volatile private var cache: List<Entry>? = null
    @Volatile private var extra: List<Entry> = emptyList()
    @Volatile private var all: List<Entry>? = null
    private val extraIds = HashSet<String>()

    /** Bundled and downloaded-library landmarks together. */
    fun get(ctx: Context): List<Entry> {
        all?.let { return it }
        val b = bundled(ctx)
        synchronized(this) { val c = if (extra.isEmpty()) b else b + extra; all = c; return c }
    }

    /**
     * Adds landmarks from the library (those already listed are ignored, and so is any that stands within 120 m of a bundled one:
     * the bundled model is used there). Returns how many were new.
     */
    fun addRemote(list: List<Entry>): Int {
        val b = cache ?: return 0
        val fresh = ArrayList<Entry>()
        synchronized(this) {
            for (e in list) {
                if (e.id in extraIds) continue
                if (b.any { Math.abs(it.lat - e.lat) < 0.002 && metres(it.lat, it.lon, e.lat, e.lon) < 120.0 }) { extraIds += e.id; continue }
                extraIds += e.id; fresh += e
            }
            if (fresh.isNotEmpty()) { extra = extra + fresh; all = null }
        }
        return fresh.size
    }

    fun remoteCount(): Int = extra.size

    private fun bundled(ctx: Context): List<Entry> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val a = JSONArray(ctx.applicationContext.assets.open("landmarks/index.json").bufferedReader().use { it.readText() })
            val l = ArrayList<Entry>(a.length())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                // (their models are downloaded like the library's, once each, and kept: they made the app twice its size)
                l += Entry(o.getString("id"), o.optString("name"), o.getDouble("lat"), o.getDouble("lon"), o.optJSONArray("fp"), remote = true)
            }
            cache = l
            return l
        }
    }

    /** Rough distance in metres (good enough for "is it near"). */
    fun metres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dy = (lat1 - lat2) * 110574.0
        val dx = (lon1 - lon2) * 111320.0 * Math.cos(Math.toRadians((lat1 + lat2) / 2))
        return Math.sqrt(dx * dx + dy * dy)
    }
}
