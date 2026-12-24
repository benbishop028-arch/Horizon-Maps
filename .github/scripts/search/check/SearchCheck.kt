package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** The app's own search over searches.json (see README.md beside it). Not part of the normal tests: it needs Robolectric and fetches about 220 MB. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SearchCheck {
    @Test fun run() {
        val dir = File(System.getenv("SEARCH_CHECK")!!); val ctx = RuntimeEnvironment.getApplication()
        SearchPieces.base = System.getenv("SEARCH_FILES") ?: "https://files.hrznmaps.com"
        val all = JSONArray(File(dir, "searches.json").readText()); val out = JSONArray()
        for (i in 0 until all.length()) {
            val c = all.getJSONObject(i); val at = c.getJSONArray("at").let { LL(it.getDouble(0), it.getDouble(1)) }; val q = c.getString("q")
            SearchPieces.fetchFor(ctx, q, at, "GB", false) { true }
            val t = System.nanoTime(); val r = SearchPieces.search(ctx, q, at, "GB", false) { true }
            out.put(JSONObject().put("ms", (System.nanoTime() - t) / 1e6).put("r", JSONArray(r.map { JSONArray(listOf(it.name, it.sub, it.pos.lat, it.pos.lon)) })))
        }
        File(dir, "found.json").writeText(out.toString())
    }
}
