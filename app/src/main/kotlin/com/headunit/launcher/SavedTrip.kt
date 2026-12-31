package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * A trip planned on the phone and saved for the next time Android Auto connects (#607): the place, the stops and the road picked. The phone
 * doesn't navigate meanwhile. Kept for [KEEP_MS], so a trip never driven doesn't come up days later.
 */
internal class SavedTrip(val dest: Place, val stops: List<Place>, val road: String, val at: Long) {
    companion object {
        const val KEEP_MS = 12 * 3_600_000L
        /** How long the last route you drove is offered again (#867). */
        const val LAST_MS = 48 * 3_600_000L

        private fun pack(p: Place) = JSONObject().put("n", p.name).put("s", p.sub).put("la", p.pos.lat).put("lo", p.pos.lon)
        private fun place(o: JSONObject) = Place(o.optString("n"), o.optString("s"), LL(o.getDouble("la"), o.getDouble("lo")))

        fun write(dest: Place, stops: List<Place>, road: String, at: Long): String =
            JSONObject().put("d", pack(dest)).put("v", JSONArray().apply { stops.forEach { put(pack(it)) } }).put("r", road).put("t", at).toString()

        /** The trip in [raw], or null when there's none, it's too old or it can't be read. */
        fun read(raw: String, now: Long, keep: Long = KEEP_MS): SavedTrip? {
            if (raw.isBlank()) return null
            return try {
                val o = JSONObject(raw); val at = o.getLong("t")
                if (now - at !in -60_000L..keep) return null
                val v = o.optJSONArray("v") ?: JSONArray()
                SavedTrip(place(o.getJSONObject("d")), (0 until v.length()).map { place(v.getJSONObject(it)) }, o.optString("r"), at)
            } catch (e: Exception) { null }
        }

        fun save(prefs: Prefs, dest: Place, stops: List<Place>, road: String) = prefs.put(PreferenceKeys.SAVED_TRIP, write(dest, stops, road, System.currentTimeMillis()))
        fun get(prefs: Prefs): SavedTrip? = read(prefs.s(PreferenceKeys.SAVED_TRIP, ""), System.currentTimeMillis())
        fun clear(prefs: Prefs) = prefs.put(PreferenceKeys.SAVED_TRIP, "")
    }
}
