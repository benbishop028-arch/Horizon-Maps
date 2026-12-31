package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/** Keep the place on the map separate from the point a car can route to. */
internal object PlacePin {
    /** As before, choose the entrance when provided; preserve the search result's point for the pin. */
    fun fromTomTom(name: String, sub: String, pin: LL, entrances: JSONArray?, web: String = ""): Place {
        var at = pin; var onStreet = false
        if (entrances != null) for (e in 0 until entrances.length()) {
            val ep = entrances.optJSONObject(e) ?: continue
            val ppos = ep.optJSONObject("position") ?: continue
            val la = ppos.optDouble("lat"); val lo = ppos.optDouble("lon")
            if (la.isNaN() || lo.isNaN() || Geo.dist(at, LL(la, lo)) > 200.0) continue
            if (!onStreet || ep.optString("type") == "main") { at = LL(la, lo); onStreet = true }
            if (ep.optString("type") == "main") break
        }
        return Place(name, sub, at, web, onStreet, pin)
    }

    /** Keep the existing routing fields for old readers; add the display point only when it differs. */
    fun write(p: Place, o: JSONObject = JSONObject()): JSONObject {
        o.put("n", p.name).put("s", p.sub).put("la", p.pos.lat).put("lo", p.pos.lon)
        if (p.pinPos != p.pos) o.put("pla", p.pinPos.lat).put("plo", p.pinPos.lon)
        else { o.remove("pla"); o.remove("plo") }
        return o
    }

    /** Older saved places contain one point. Invalid or incomplete optional pin data falls back to that point. */
    fun read(o: JSONObject, web: String = ""): Place {
        val pos = LL(o.getDouble("la"), o.getDouble("lo"))
        val lat = o.optDouble("pla"); val lon = o.optDouble("plo")
        val pin = if (lat in -90.0..90.0 && lon in -180.0..180.0) LL(lat, lon) else pos
        return Place(o.optString("n"), o.optString("s"), pos, web, pinPos = pin)
    }
}
