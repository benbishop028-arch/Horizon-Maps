package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Clean Air Zones, ULEZ, low emission zones and charging zones all over the world, from OpenStreetMap (boundary=low_emission_zone and
 * similar), put in one small file by .github/scripts/zones. Downloaded once and refreshed monthly; only as good as the map data.
 */
object Zones {
    class Zone(val name: String, val rings: List<List<LL>>) {
        val minLat = rings.minOf { r -> r.minOf { it.lat } }
        val maxLat = rings.maxOf { r -> r.maxOf { it.lat } }
        val minLon = rings.minOf { r -> r.minOf { it.lon } }
        val maxLon = rings.maxOf { r -> r.maxOf { it.lon } }
    }

    @Volatile private var cache: List<Zone>? = null
    private val lock = Any()
    /** Counts finished downloads, so a tap on Update during the automatic one waits for it rather than starting a second. */
    @Volatile private var done = 0
    @Volatile var status = ""

    private fun file(ctx: Context) = File(ctx.filesDir, "zones-world.json")
    /** Great Britain's, from an older version of the app: used until the new list has come. */
    private fun older(ctx: Context) = File(ctx.filesDir, "zones.json")

    /** The zones known on this device (empty until the first download has worked). */
    fun all(ctx: Context): List<Zone> {
        cache?.let { return it }
        val f = file(ctx).takeIf { it.exists() } ?: older(ctx)
        if (!f.exists()) return emptyList()
        val out = try { read(f.readText()) } catch (e: Exception) { emptyList() }
        cache = out
        status = summary(out)
        return out
    }

    internal fun read(text: String): List<Zone> {
        val out = ArrayList<Zone>()
        val a = JSONArray(text)
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val rs = o.getJSONArray("r")
            val rings = (0 until rs.length()).map { k ->
                val pa = rs.getJSONArray(k)
                (0 until pa.length() / 2).map { j -> LL(pa.getDouble(j * 2), pa.getDouble(j * 2 + 1)) }
            }.filter { it.size >= 4 }
            if (rings.isNotEmpty()) out += Zone(o.optString("n").ifBlank { L.t("Low emission zone") }, rings)
        }
        return out
    }

    /**
     * "3 zones: London, Birmingham, Bristol": each zone's name once. One zone is often mapped as several areas with the same name
     * (an inner and an outer ring, or pieces of one city), which used to list the same name again and again (desko1973, #634).
     */
    fun summary(zones: List<Zone>): String {
        val names = zones.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
        if (zones.isEmpty()) return L.t("No zones found in the map data")
        val n = if (names.isEmpty()) zones.size else names.size
        return L.t("{0} zones: {1}", n, names.joinToString(", ").take(200))
    }

    fun needsRefresh(ctx: Context): Boolean {
        val f = file(ctx)
        return !f.exists() || System.currentTimeMillis() - f.lastModified() > 30L * 86_400_000L
    }

    /** Downloads the list (blocking: call it off the main thread). */
    fun fetch(ctx: Context) {
        val seen = done
        synchronized(lock) {
            if (done != seen) return   // one finished while we waited: its result stands
            try {
                // the first try can fail while the map servers are busy and the second works (desko1973, #568), so try once more by itself
                try { download(ctx) } catch (e: Exception) { Thread.sleep(5000); download(ctx) }
            } catch (e: Exception) {
                status = L.t("Zone download failed: {0}", (e.message ?: e.javaClass.simpleName).take(120))
            } finally { done++ }
        }
    }

    private fun download(ctx: Context) {
        Net.check()
        val c = URL(BuildConfig.SEARCH_FILES.trim().trimEnd('/') + "/zones/world.json.gz").openConnection() as HttpURLConnection
        val text = try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            GZIPInputStream(c.inputStream).use { String(it.readBytes(), Charsets.UTF_8) }
        } finally { c.disconnect() }
        val l = read(text); if (l.isEmpty()) throw IOException("empty")
        val part = File(ctx.filesDir, "zones-world.part"); part.writeText(text)
        if (!part.renameTo(file(ctx))) throw IOException("not saved")
        older(ctx).delete()
        cache = l
        status = summary(l)
    }

    /** Those a trip through [stops] could come near: the list is the whole world's, and a router can only be told of a few. */
    fun near(zones: List<Zone>, stops: List<LL>): List<Zone> {
        if (stops.isEmpty()) return emptyList()
        val s = stops.minOf { it.lat }; val n = stops.maxOf { it.lat }; val w = stops.minOf { it.lon }; val e = stops.maxOf { it.lon }
        val a = 0.3 + (n - s) * 0.25; val b = 0.5 + (e - w) * 0.25
        return zones.filter { it.maxLat > s - a && it.minLat < n + a && it.maxLon > w - b && it.minLon < e + b }
    }

    /**
     * The boxes to ask TomTom to keep out of, for the zones [r] still goes into: one round each zone, in the order the route reaches
     * them, as many as fit in TomTom's ten next to the [used] ones already taken (roads you asked to avoid, closures).
     * Only the zones the route really enters, instead of every zone near the trip: on a long trip there are many more than ten
     * (21 between Girona and Valencia), and the ones past the tenth were never avoided.
     */
    fun boxesFor(r: Route, zones: List<Zone>, used: Int): List<Pair<LL, LL>> {
        val room = 10 - used
        if (room <= 0) return emptyList()
        return touched(r, zones).map { it.first }.take(room).map { LL(it.minLat, it.minLon) to LL(it.maxLat, it.maxLon) }
    }

    /**
     * Where [r] first goes into each zone: (zone, metres from the route start), nearest first. Every stretch of the route is checked
     * against the zone's edges, so a route that only clips a corner between two of its points counts too ([entries], for the
     * warning, looks every 150 m).
     */
    fun touched(r: Route, zones: List<Zone>): List<Pair<Zone, Double>> {
        if (zones.isEmpty() || r.pts.size < 2) return emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in r.pts) { if (p.lat < minLat) minLat = p.lat; if (p.lat > maxLat) maxLat = p.lat; if (p.lon < minLon) minLon = p.lon; if (p.lon > maxLon) maxLon = p.lon }
        val out = ArrayList<Pair<Zone, Double>>()
        for (z in zones) {
            if (z.maxLat < minLat || z.minLat > maxLat || z.maxLon < minLon || z.minLon > maxLon) continue
            for (i in 0 until r.pts.size - 1) {
                val a = r.pts[i]; val b = r.pts[i + 1]
                if (maxOf(a.lat, b.lat) < z.minLat || minOf(a.lat, b.lat) > z.maxLat || maxOf(a.lon, b.lon) < z.minLon || minOf(a.lon, b.lon) > z.maxLon) continue
                // (where along the stretch it goes in, so two zones on one long stretch come in the right order)
                val t = if (inside(z, a)) 0.0 else firstEdge(z, a, b) ?: if (inside(z, b)) 1.0 else continue
                out += z to r.cum[i] + t * (r.cum[i + 1] - r.cum[i])
                break
            }
        }
        return out.sortedBy { it.second }
    }

    /** How far along a–b (0 to 1) it first crosses one of the zone's edges, or null if it crosses none. */
    private fun firstEdge(z: Zone, a: LL, b: LL): Double? {
        var best: Double? = null
        for (ring in z.rings) for (k in ring.indices) {
            val t = cross(a, b, ring[k], ring[(k + 1) % ring.size]) ?: continue
            if (best == null || t < best) best = t
        }
        return best
    }

    /** Where the stretch a–b crosses c–d, as a share of the way from a to b, or null if they don't cross (flat, in degrees: fine
     *  over a zone's size). */
    private fun cross(a: LL, b: LL, c: LL, d: LL): Double? {
        val rx = b.lon - a.lon; val ry = b.lat - a.lat
        val sx = d.lon - c.lon; val sy = d.lat - c.lat
        val den = rx * sy - ry * sx
        if (den == 0.0) return null
        val qx = c.lon - a.lon; val qy = c.lat - a.lat
        val t = (qx * sy - qy * sx) / den
        val u = (qx * ry - qy * rx) / den
        return if (t in 0.0..1.0 && u in 0.0..1.0) t else null
    }

    fun inside(z: Zone, p: LL): Boolean {
        if (p.lat < z.minLat || p.lat > z.maxLat || p.lon < z.minLon || p.lon > z.maxLon) return false
        var inside = false
        for (r in z.rings) {
            var j = r.size - 1
            for (i in r.indices) {
                val a = r[i]; val b = r[j]
                if ((a.lat > p.lat) != (b.lat > p.lat) && p.lon < (b.lon - a.lon) * (p.lat - a.lat) / (b.lat - a.lat) + a.lon) inside = !inside
                j = i
            }
        }
        return inside
    }

    /** Where a route goes into each zone: (zone, metres from the route start). A route that starts inside a zone counts as entering it at 0. */
    fun entries(r: Route, zones: List<Zone>): List<Pair<Zone, Double>> {
        if (zones.isEmpty() || r.pts.size < 2) return emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in r.pts) { if (p.lat < minLat) minLat = p.lat; if (p.lat > maxLat) maxLat = p.lat; if (p.lon < minLon) minLon = p.lon; if (p.lon > maxLon) maxLon = p.lon }
        val out = ArrayList<Pair<Zone, Double>>()
        for (z in zones) {
            if (z.maxLat < minLat || z.minLat > maxLat || z.maxLon < minLon || z.minLon > maxLon) continue
            var last = -1e9
            var wasIn = false
            for (i in r.pts.indices) {
                if (r.cum[i] - last < 150.0 && i != r.pts.size - 1) continue
                last = r.cum[i]
                val inZ = inside(z, r.pts[i])
                if (inZ && !wasIn) { out += z to r.cum[i]; break }
                wasIn = inZ
            }
        }
        return out.sortedBy { it.second }
    }
}
