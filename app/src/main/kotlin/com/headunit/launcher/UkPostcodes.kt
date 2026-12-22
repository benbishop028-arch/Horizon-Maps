package com.headunit.launcher

import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/** UK postcodes looked up at postcodes.io (free, no key). */
object UkPostcodes {
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun get(url: String, connectMs: Int, readMs: Int): String {
        val r = Http.request(url, connectMs = connectMs, readMs = readMs, what = "Postcodes")
        if (!r.ok) throw IOException("HTTP ${r.code}")
        return r.body
    }

    private val UK_FULL = Regex("^([A-Za-z]{1,2}[0-9][A-Za-z0-9]?)\\s*([0-9][A-Za-z]{2})$")
    private val UK_OUT = Regex("^[A-Za-z]{1,2}[0-9][A-Za-z0-9]?$")

    /** A UK postcode, exactly, from postcodes.io (free, no key): full ones ("SO17 1BJ") and districts ("SO17"). */
    private fun ukPostcode(q: String): Place? {
        val t = q.trim()
        val full = UK_FULL.find(t)
        return try {
            if (full != null) {
                val pc = (full.groupValues[1] + " " + full.groupValues[2]).uppercase()
                val r = JSONObject(get("https://api.postcodes.io/postcodes/" + enc(pc), 8000, 10000)).optJSONObject("result") ?: return null
                val sub = listOf(r.optString("admin_ward"), r.optString("admin_district")).filter { it.isNotBlank() && it != "null" }.distinct().joinToString(", ")
                Place(r.optString("postcode", pc), sub, LL(r.getDouble("latitude"), r.getDouble("longitude")))
            } else if (UK_OUT.matches(t)) {
                val oc = t.uppercase()
                val r = JSONObject(get("https://api.postcodes.io/outcodes/" + enc(oc), 8000, 10000)).optJSONObject("result") ?: return null
                val d = r.optJSONArray("admin_district")?.optString(0) ?: ""
                Place(r.optString("outcode", oc), if (d.isNotBlank() && d != "null") d else "Postcode district", LL(r.getDouble("latitude"), r.getDouble("longitude")))
            } else null
        } catch (e: Exception) { null }
    }

    // the start of a full postcode: the district and the first figure of the rest ("SO17 1", "SO171")
    private val UK_PART = Regex("^([A-Za-z]{1,2}[0-9][A-Za-z0-9]?)\\s*([0-9][A-Za-z]?)$")

    /** Whether [q] looks like a UK postcode, whole or half-typed ("SO17 1BJ", "SO17 1", "SO17"). */
    fun looksLikeOne(q: String): Boolean { val t = q.trim(); return UK_FULL.matches(t) || UK_OUT.matches(t) || UK_PART.matches(t) }

    /**
     * The postcode itself as search results, for any search (TomTom's tends to give the addresses in it instead): the exact postcode or district, or for a half-typed one the postcodes it could be (up to 6). From
     * postcodes.io (free, no key, UK only). Empty when it isn't a postcode or nothing is found.
     */
    fun find(q: String): List<Place> {
        val t = q.trim()
        if (t.length > 9) return emptyList()
        if (UK_FULL.matches(t) || UK_OUT.matches(t)) return listOfNotNull(ukPostcode(t))
        if (!UK_PART.matches(t)) return emptyList()
        return try {
            val arr = JSONObject(get("https://api.postcodes.io/postcodes/" + enc(t) + "/autocomplete?limit=6", 8000, 10000)).optJSONArray("result") ?: return emptyList()
            val codes = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.take(6)
            codes.mapNotNull { c -> try { ukPostcode(c) } catch (e: Exception) { null } }
        } catch (e: Exception) { emptyList() }
    }
}
