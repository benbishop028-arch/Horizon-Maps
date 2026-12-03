package com.headunit.launcher

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** One turn on a walk: how far along it is (m), the service's own words for it, and which way ("left", "slight right", "arrive"...). */
class WalkStep(val off: Double, val text: String, val turn: String)

/** A walking route: the line, its turns, how long it is (m) and how long it takes (s). */
class WalkRoute(val pts: List<LL>, val steps: List<WalkStep>, val len: Double, val secs: Double)

/**
 * Walking and cycling routes for the walk mode (a walk or ride to any place, from a car park to where you were going, and back to your car): Mapbox's
 * walking directions or TomTom's pedestrian ones, with the same keys the driving routes use (Plus goes through the key server as
 * usual), and OpenStreetMap's free public walking service when there is no key or they fail, so a walk needs no key at all. Kept
 * apart from the driving routes so nothing there changes.
 */
object WalkRoutes {
    private fun get(url0: String): String {
        val via = KeyServer.tomtomVia(url0)
        val c = URL(via?.first ?: url0).also { Net.check() }.openConnection() as HttpURLConnection
        if (via != null) c.setRequestProperty("X-Plus-Session", via.second)
        c.connectTimeout = 10000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "HorizonNav/1.0")
        val code = c.responseCode
        val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        if (code !in 200..299) throw IOException("HTTP $code")
        return body
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun mapbox(token: String, from: LL, to: LL, bike: Boolean = false): WalkRoute {
        // (the same languages as the driving directions: anything Mapbox's directions don't have is asked for in English)
        val lang = if (L.lang in setOf("th", "bg", "sl", "ro", "eu", "zh", "el", "cs", "fi", "zhs", "sk", "da", "hr", "ms", "hu", "tr", "sr", "ar", "he", "ur", "sv", "bs", "kn", "mr", "nb", "ru", "uk", "vi", "ml", "zhhk", "mk")) "en"
            else if (L.lang == "esar" || L.lang == "esmx") "es" else if (L.lang == "ptbr") "pt-BR" else L.lang
        val coords = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f", from.lon, from.lat, to.lon, to.lat)
        val body = get("https://api.mapbox.com/directions/v5/mapbox/${if (bike) "cycling" else "walking"}/$coords?geometries=geojson&overview=full&steps=true&language=$lang&access_token=${enc(token)}")
        val r = JSONObject(body).getJSONArray("routes").getJSONObject(0)
        val c = r.getJSONObject("geometry").getJSONArray("coordinates")
        val pts = (0 until c.length()).map { val p = c.getJSONArray(it); LL(p.getDouble(1), p.getDouble(0)) }
        val steps = ArrayList<WalkStep>()
        var acc = 0.0
        val legs = r.optJSONArray("legs")
        for (li in 0 until (legs?.length() ?: 0)) {
            val ss = legs!!.getJSONObject(li).optJSONArray("steps") ?: continue
            for (si in 0 until ss.length()) {
                val s = ss.getJSONObject(si)
                val m = s.optJSONObject("maneuver")
                val type = m?.optString("type").orEmpty()
                val turn = when (type) { "arrive" -> "arrive"; "depart" -> "depart"; else -> m?.optString("modifier").orEmpty().ifBlank { "straight" } }
                steps += WalkStep(acc, m?.optString("instruction").orEmpty(), turn)
                acc += s.optDouble("distance", 0.0)
            }
        }
        return WalkRoute(pts, steps, r.optDouble("distance", acc), r.optDouble("duration", acc / 1.3))
    }

    /**
     * OpenStreetMap's free walking service (an OSRM server run by the OpenStreetMap community, no key). It answers like Mapbox's
     * directions, but gives the street's name rather than a sentence, so a step's text is just the street it goes onto: the card
     * already shows the arrow and the distance. A fair-use service, so it is only asked when the keyed services aren't there.
     */
    fun osm(from: LL, to: LL, bike: Boolean = false): WalkRoute {
        val coords = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f", from.lon, from.lat, to.lon, to.lat)
        val body = get("https://routing.openstreetmap.de/${if (bike) "routed-bike" else "routed-foot"}/route/v1/driving/$coords?overview=full&geometries=geojson&steps=true")
        val j = JSONObject(body)
        if (j.optString("code") != "Ok") throw IOException("no route")
        val r = j.getJSONArray("routes").getJSONObject(0)
        val c = r.getJSONObject("geometry").getJSONArray("coordinates")
        val pts = (0 until c.length()).map { val p = c.getJSONArray(it); LL(p.getDouble(1), p.getDouble(0)) }
        val steps = ArrayList<WalkStep>()
        var acc = 0.0
        val legs = r.optJSONArray("legs")
        for (li in 0 until (legs?.length() ?: 0)) {
            val ss = legs!!.getJSONObject(li).optJSONArray("steps") ?: continue
            for (si in 0 until ss.length()) {
                val s = ss.getJSONObject(si)
                val m = s.optJSONObject("maneuver")
                val type = m?.optString("type").orEmpty()
                val turn = when (type) { "arrive" -> "arrive"; "depart" -> "depart"; else -> m?.optString("modifier").orEmpty().ifBlank { "straight" } }
                steps += WalkStep(acc, s.optString("name").trim(), turn)
                acc += s.optDouble("distance", 0.0)
            }
        }
        return WalkRoute(pts, steps, r.optDouble("distance", acc), r.optDouble("duration", acc / 1.3))
    }

    fun tomtom(key: String, from: LL, to: LL, bike: Boolean = false): WalkRoute {
        val lang = when (L.lang) { "ja", "ur", "kn", "mr", "uk", "vi", "ml", "ta", "te", "mk" -> "en-GB"; "bs" -> "hr-HR"; "nb" -> "no-NO"; "esar", "esmx" -> "es-MX"
            "zh" -> "zh-TW"; "zhhk" -> "zh-HK"; "zhs" -> "zh-CN"; else -> L.locale.toLanguageTag() }
        val loc = String.format(Locale.US, "%.6f,%.6f:%.6f,%.6f", from.lat, from.lon, to.lat, to.lon)
        val body = get("https://api.tomtom.com/routing/1/calculateRoute/$loc/json?key=${enc(key)}&travelMode=${if (bike) "bicycle" else "pedestrian"}&routeRepresentation=polyline&instructionsType=text&language=${enc(lang)}")
        val r = JSONObject(body).getJSONArray("routes").getJSONObject(0)
        val pts = ArrayList<LL>()
        val legs = r.optJSONArray("legs")
        for (li in 0 until (legs?.length() ?: 0)) {
            val ps = legs!!.getJSONObject(li).optJSONArray("points") ?: continue
            for (pi in 0 until ps.length()) { val p = ps.getJSONObject(pi); pts += LL(p.getDouble("latitude"), p.getDouble("longitude")) }
        }
        val sum = r.optJSONObject("summary")
        val steps = ArrayList<WalkStep>()
        val ins = r.optJSONObject("guidance")?.optJSONArray("instructions")
        for (i in 0 until (ins?.length() ?: 0)) {
            val s = ins!!.getJSONObject(i)
            val m = s.optString("maneuver").uppercase()
            val side = if (m.contains("LEFT")) "left" else if (m.contains("RIGHT")) "right" else ""
            val turn = when {
                m.startsWith("ARRIVE") -> "arrive"
                m.startsWith("DEPART") -> "depart"
                m.contains("UTURN") -> "uturn"
                side.isEmpty() -> "straight"
                m.startsWith("SHARP") -> "sharp $side"
                m.startsWith("BEAR") || m.startsWith("KEEP") -> "slight $side"
                else -> side
            }
            steps += WalkStep(s.optDouble("routeOffsetInMeters", 0.0), s.optString("message"), turn)
        }
        val len = sum?.optDouble("lengthInMeters", 0.0) ?: 0.0
        return WalkRoute(pts, steps, len, sum?.optDouble("travelTimeInSeconds", len / 1.3) ?: len / 1.3)
    }
}
