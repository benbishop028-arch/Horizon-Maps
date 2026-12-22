package com.headunit.launcher

import java.net.HttpURLConnection
import java.net.URL

/** The map never appeared: its server is asked from this device, and what fails says what's in the way (#464). Not on the main thread. */
object MapServerCheck {
    fun run(): Pair<String, String> = try {
        fun code(u: String): Int {
            val c = URL(u).also { Net.check() }.openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 15000
            c.setRequestProperty("User-Agent", "HorizonNav/1.0")
            return try { c.responseCode } finally { try { c.disconnect() } catch (e: Exception) { } }
        }
        val host = OsmStyle.HOST
        val tiles = code("https://$host/planet")
        val sprite = if (tiles in 200..299) code("https://$host/sprites/ofm_f384/ofm.json") else -1
        when {
            tiles !in 200..299 -> "tiles HTTP $tiles" to "OpenFreeMap's map server isn't answering properly from this device. Try again later."
            sprite !in 200..299 -> "sprite HTTP $sprite" to "OpenFreeMap's map server isn't answering properly from this device. Try again later."
            else -> "ok" to "OpenFreeMap answers, but the map isn't drawing on this device. Please send a report from Settings › Feedback so it can be looked into."
        }
    } catch (e: Exception) {
        "no answer (${e.javaClass.simpleName})" to "This device can't reach OpenFreeMap's map server. Check the internet connection: a private DNS, ad blocker or firewall may be blocking tiles.openfreemap.org."
    }
}
