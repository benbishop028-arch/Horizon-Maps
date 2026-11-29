package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * The road driven on each of the last few trips (files/triproutes), so Settings › Places & trips › Trip log can offer "Save as my
 * route" for a trip after the arrival card has gone (d3stiny999, #468). One small file a trip (its start time is the name), the
 * newest [KEEP] kept; a ".saved" file beside it says it has been saved to My routes.
 */
object TripRoutes {
    const val KEEP = 8

    private fun dir(c: Context) = File(c.filesDir, "triproutes").apply { mkdirs() }

    /** Keeps the road of the trip that started at [start] ([pts], in order), and forgets the older ones. (Off the main thread.) */
    fun write(c: Context, start: Long, pts: List<LL>) {
        if (pts.size < 3) return
        val a = JSONArray()
        for (p in pts) { a.put(Math.round(p.lat * 1e6) / 1e6); a.put(Math.round(p.lon * 1e6) / 1e6) }
        File(dir(c), "$start.json").writeText(a.toString())
        val old = (dir(c).listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()).mapNotNull { it.nameWithoutExtension.toLongOrNull() }
            .sortedDescending().drop(KEEP)
        for (s in old) { File(dir(c), "$s.json").delete(); File(dir(c), "$s.saved").delete() }
    }

    /** The road of that trip (empty if it isn't kept). (Off the main thread.) */
    fun read(c: Context, start: Long): List<LL> = try {
        val a = JSONArray(File(dir(c), "$start.json").readText())
        val out = ArrayList<LL>(a.length() / 2)
        var i = 0
        while (i + 1 < a.length()) { out += LL(a.getDouble(i), a.getDouble(i + 1)); i += 2 }
        out
    } catch (e: Exception) { emptyList() }

    /** For each trip start: 1 = its road is kept, 2 = it has been saved to My routes; left out when nothing is kept. (Off the main thread.) */
    fun state(c: Context, starts: List<Long>): Map<Long, Int> {
        val out = HashMap<Long, Int>()
        for (s in starts) {
            if (!File(dir(c), "$s.json").exists()) continue
            out[s] = if (File(dir(c), "$s.saved").exists()) 2 else 1
        }
        return out
    }

    fun markSaved(c: Context, start: Long) { try { File(dir(c), "$start.saved").writeText("1") } catch (e: Exception) { } }
}
