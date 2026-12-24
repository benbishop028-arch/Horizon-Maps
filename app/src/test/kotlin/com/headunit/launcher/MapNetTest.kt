package com.headunit.launcher

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class MapNetTest {
    private var clock = 0L
    private var asked = 0
    private val piece = "https://${OsmStyle.HOST}/planet/20261220_080001_pt/14/8111/5492.pbf"

    /** What the map gets, with [net] in place of the internet and [had] on the device. */
    private fun client(had: String?, net: () -> Response.Builder): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(MapNet.Pieces(8_000L, { clock }) { z, x, y -> assertEquals(listOf(14, 8111, 5492), listOf(z, x, y)); had?.toByteArray() })
        .addInterceptor(Interceptor { c -> asked++; net().request(c.request()).protocol(Protocol.HTTP_2).message("").build() }).build()
    private fun ok(s: String = "online", code: Int = 200) = Response.Builder().code(code).body(s.toResponseBody()).header("etag", "x")
    private fun OkHttpClient.get(url: String = piece, vararg h: Pair<String, String>) = newCall(Request.Builder().url(url).apply { h.forEach { header(it.first, it.second) } }.build()).execute()

    @Test fun `a good signal is used as before`() {
        val r = client("pack") { ok() }.get(); assertEquals("online", r.body!!.string()); assertEquals("x", r.header("etag"))
    }

    @Test fun `no answer - the downloaded piece, and then straight away`() {
        val c = client("pack") { throw SocketTimeoutException() }
        val r = c.get(); assertEquals("pack", r.body!!.string()); assertEquals("max-age=600", r.header("Cache-Control")); assertEquals(1, asked)
        assertEquals("pack", c.get().body!!.string()); assertEquals("not waited for again", 1, asked)
        clock += 31_000; c.get().close(); assertEquals("tried again later", 2, asked)
    }

    @Test fun `back to the online map when it answers again`() {
        var up = false; val c = client("pack") { if (up) ok() else throw IOException("reset") }
        assertEquals("pack", c.get().body!!.string()); up = true; clock += 31_000
        assertEquals("online", c.get().body!!.string()); assertEquals("online", c.get().body!!.string())
    }

    @Test fun `a server in trouble, and a trickle`() {
        assertEquals("pack", client("pack") { ok("sorry", 503) }.get().body!!.string()); assertEquals(503, client(null) { ok("sorry", 503) }.get().code); assertEquals(404, client("pack") { ok("", 404) }.get().code)
        assertEquals("pack", client("pack") { clock += 9_000; ok() }.get().body!!.string()); assertEquals("online", client(null) { clock += 9_000; ok() }.get().body!!.string())
    }

    @Test fun `nothing downloaded - tried once more, then the usual failure`() {
        assertThrows(IOException::class.java) { client(null) { throw SocketTimeoutException() }.get() }; assertEquals(2, asked)
    }

    @Test fun `other things are left alone`() {
        val c = client("pack") { throw IOException("x") }
        for (u in listOf("https://${OsmStyle.HOST}/planet", "https://example.com/planet/a/14/8111/5492.pbf")) assertThrows(IOException::class.java) { c.get(u) }
        assertThrows(IOException::class.java) { c.get(piece, "If-None-Match" to "x") }
    }
}
