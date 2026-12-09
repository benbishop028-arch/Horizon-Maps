package com.headunit.launcher

import android.content.Context
import org.json.JSONArray

/** The list of bundled landmark models (assets/landmarks/index.json): where each one stands, how tall it is and its ground outline. Read once. */
object LandmarkIndex {
    class Entry(val id: String, val name: String, val lat: Double, val lon: Double, val footprint: JSONArray?)

    @Volatile private var cache: List<Entry>? = null

    fun get(ctx: Context): List<Entry> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val a = JSONArray(ctx.applicationContext.assets.open("landmarks/index.json").bufferedReader().use { it.readText() })
            val l = ArrayList<Entry>(a.length())
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                l += Entry(o.getString("id"), o.optString("name"), o.getDouble("lat"), o.getDouble("lon"), o.optJSONArray("fp"))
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
