package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Horizon's own traffic: reading its files, and finding the piece of road a route is on. */
class HorizonTrafficTest {
    // a road going north and the same road going south, then one going east
    private val roads = """{"format":1,"version":"v1","two":"110","left":true,"lines":[[50.900,-1.400,50.902,-1.400],[50.902,-1.400,50.900,-1.400],[50.900,-1.390,50.900,-1.385]]}"""

    @Test fun findsTheRoadGoingTheSameWay() {
        val r = HorizonTraffic.parseRoads(roads)
        val s = LL(50.9002, -1.40005); val n = LL(50.9006, -1.40005)
        assertEquals(0, r.at(s, n)); assertEquals(1, r.at(n, s))
        assertEquals(2, r.at(LL(50.9, -1.389), LL(50.9, -1.387)))
        assertEquals("a side road across it", -1, r.at(LL(50.901, -1.4003), LL(50.901, -1.3997)))
        assertEquals("too far away", -1, r.at(LL(50.9002, -1.401), LL(50.9006, -1.401)))
        assertEquals("no length", -1, r.at(s, s))
    }

    @Test fun readsTheListAndTheTraffic() {
        val a = HorizonTraffic.parseIndex("""{"format":1,"areas":[{"name":"x","box":[-1.65,50.8,-1.0,51.27],"roads":"x-0a1.json","live":"x.json"},{"name":"y","box":[0,0,1,1],"roads":"../y.json","live":"y.json"}]}""")
        assertEquals(1, a.size)
        assertTrue(a[0].near(LL(50.9, -1.4))); assertTrue(!a[0].near(LL(53.0, -1.4)))
        val l = HorizonTraffic.parseLive("""{"format":1,"version":"v1","at":1000,"vehicles":412,"boards":14,"code":"036","mph":"000812"}""")
        assertEquals(412, l.buses); assertEquals(14, l.signs); assertEquals("036", l.code)
        assertThrows(java.io.IOException::class.java) { HorizonTraffic.parseLive("""{"format":2,"version":"v1","at":1,"code":""}""") }
    }

    @Test fun nothingToShowWithoutTraffic() {
        assertEquals(HorizonTraffic.NONE, HorizonTraffic.geoJson(true))
        assertTrue(HorizonTraffic.levels(listOf(LL(50.9, -1.4), LL(50.901, -1.4)), 1).all { it == 0 })
    }

    @Test fun nothingHeardIsUnknown() {
        val u = BooleanArray(1); HorizonTraffic.levels(listOf(LL(50.9, -1.4), LL(50.901, -1.4)), 1, u); assertTrue(u[0])
    }

    @Test fun stretches() {
        assertEquals(listOf(0 to 2, 3 to 4), HorizonTraffic.runs(4) { it != 2 }); assertEquals(emptyList<Pair<Int, Int>>(), HorizonTraffic.runs(3) { false })
        assertEquals("#C3DAF7", MapRouteGeometry.mix("#2A7BE4", "#FFFFFF", 0.72)); assertEquals("#808080", MapRouteGeometry.mix("#80FFFFFF", "#000000", 0.498)); assertEquals("#04101C", MapRouteGeometry.mix("blue", "#04101C", 0.5))
    }

    /** The whole way: from the files on a pretend server to the route's colours and the map's lines. */
    @Test fun fromTheServerToTheRoute() {
        val asked = ArrayList<String>(); var code = "340"; val now = System.currentTimeMillis() / 1000
        val server = java.net.ServerSocket(0, 20, java.net.InetAddress.getByName("127.0.0.1"))
        kotlin.concurrent.thread(isDaemon = true) {
            try {
                while (true) server.accept().use { x ->
                    val r = x.getInputStream().bufferedReader(); val path = r.readLine().split(" ")[1]
                    while (!r.readLine().isNullOrEmpty()) { }
                    asked += path
                    val t = when (path) {
                        "/traffic/index.json" -> """{"format":1,"areas":[{"name":"x","box":[-1.65,50.8,-1.0,51.27],"roads":"x-v1.json","live":"x.json"}]}"""
                        "/traffic/x-v1.json" -> roads
                        else -> """{"format":1,"version":"v1","at":$now,"vehicles":3,"boards":1,"code":"$code"}"""
                    }.toByteArray()
                    x.getOutputStream().run { write("HTTP/1.1 200 OK\r\nContent-Length: ${t.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(t); flush() }
                }
            } catch (e: java.io.IOException) { }
        }
        val was = HorizonTraffic.base; val dir = java.nio.file.Files.createTempDirectory("traffic").toFile()
        try {
            HorizonTraffic.base = "http://127.0.0.1:${server.localPort}"
            val north = listOf(LL(50.9002, -1.4), LL(50.9006, -1.4), LL(50.901, -1.4))
            HorizonTraffic.read(dir, LL(50.9, -1.4), null)
            assertEquals(listOf(2, 2), HorizonTraffic.levels(north, 2).toList())
            assertEquals("one bus isn't enough", listOf(0, 0), HorizonTraffic.levels(north.reversed(), 2).toList())
            // where nothing, or only one bus, says how the road is, it is unknown, never clear
            val u = BooleanArray(2); HorizonTraffic.levels(north, 2, u); assertEquals(listOf(false, false), u.toList())
            HorizonTraffic.levels(north.reversed(), 2, u); assertEquals("one bus isn't enough", listOf(true, true), u.toList())
            HorizonTraffic.levels(listOf(LL(50.95, -1.3), LL(50.951, -1.3)), 1, u); assertTrue("no such road", u[0])
            // (moving roads only with "Light traffic in green" on)
            val f = org.json.JSONObject(HorizonTraffic.geoJson(false)).getJSONArray("features"); assertEquals(1, f.length())
            assertEquals(-1.4, f.getJSONObject(0).getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(0).getDouble(0), 1e-9)
            assertEquals("one_side", f.getJSONObject(0).getJSONObject("properties").getString("traffic_road_coverage"))
            assertEquals(2, org.json.JSONObject(HorizonTraffic.geoJson(true)).getJSONArray("features").length())
            // the next minute only asks for the traffic itself
            asked.clear(); code = "200"; HorizonTraffic.read(dir, null, north)
            assertEquals(listOf("/traffic/x.json"), asked); assertEquals(1, HorizonTraffic.levels(north, 2)[0])
            // far away: nothing asked for, nothing shown
            asked.clear(); HorizonTraffic.read(dir, LL(53.5, -2.2), null)
            assertTrue(asked.isEmpty()); assertEquals(HorizonTraffic.NONE, HorizonTraffic.geoJson(true))
        } finally { HorizonTraffic.base = was; server.close(); dir.deleteRecursively() }
    }
}
