package com.headunit.launcher

import android.content.Context
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * The map's downloads. A unit can be connected (to a phone's hotspot, say) with a signal too weak to load anything: the map then stretched
 * the far-out picture it already had, which has no small roads in it, though the whole area was downloaded. Now a piece of map that
 * fails or stalls is taken from the downloaded area instead, and while the signal stays bad the downloaded area is asked first.
 */
object MapNet {
    private val PIECE = Regex("/planet/[^/]+/(\\d+)/(\\d+)/(\\d+)\\.pbf")
    /** How long one piece may take when there may be another place to get it. */
    private const val PATIENCE = 8_000L
    private const val BAD_FOR = 30_000L
    /** Pieces taken from the device because the internet didn't deliver (for the problem report). */
    @Volatile var spared = 0; private set
    @Volatile private var set = false

    /** Call once MapLibre has been started. */
    fun install(ctx: Context) {
        if (set) return
        set = true
        val app = ctx.applicationContext; val prefs = Prefs(app)
        try {
            val c = OkHttpClient.Builder().addInterceptor(Pieces { z, x, y -> onDevice(app, prefs, z, x, y) }).build()
            c.dispatcher.maxRequestsPerHost = 20   // (as MapLibre's own)
            org.maplibre.android.module.http.HttpRequestUtil.setOkHttpClient(c)
        } catch (e: Throwable) { }
    }

    private fun onDevice(ctx: Context, prefs: Prefs, z: Int, x: Int, y: Int): ByteArray? {
        // ("Online" chosen in Which map to draw: the downloaded one is never used)
        if (prefs.s(PreferenceKeys.OFF_MAP, "auto") != "never") OfflineServer.packTile(ctx, z, x, y)?.let { if (it.isNotEmpty()) return it }
        // (the 3D buildings keep the very same pieces, for the closest zoom)
        if (z != 14) return null
        val f = File(File(ctx.cacheDir, "osm-buildings"), "14_${x}_$y.pbf")
        return try { if (f.length() > 0) plain(f.readBytes()) else null } catch (e: Exception) { null }
    }

    private fun plain(b: ByteArray) = if (b.size > 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) GZIPInputStream(b.inputStream()).use { it.readBytes() } else b

    internal class Pieces(private val patience: Long = PATIENCE, private val now: () -> Long = { System.nanoTime() / 1_000_000 }, private val spare: (Int, Int, Int) -> ByteArray?) : Interceptor {
        @Volatile private var badUntil = Long.MIN_VALUE

        override fun intercept(chain: Interceptor.Chain): Response {
            val req = chain.request()
            val m = if (req.url.host == OsmStyle.HOST) PIECE.matchEntire(req.url.encodedPath) else null
            // (a piece the map already has, and only asks whether there is a newer one of, is left alone)
            if (m == null || req.header("If-None-Match") != null || req.header("If-Modified-Since") != null) return chain.proceed(req)
            val (z, x, y) = m.destructured
            fun fromDevice(): Response? {
                val b = try { spare(z.toInt(), x.toInt(), y.toInt()) } catch (e: Exception) { null } ?: return null
                spared++
                // (kept for only ten minutes, so the online one takes its place when there is a signal again)
                return Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK").header("Cache-Control", "max-age=600")
                    .body(b.toResponseBody("application/x-protobuf".toMediaType())).build()
            }
            val bad = now() < badUntil
            if (bad) fromDevice()?.let { return it }
            val began = now()
            try {
                val r = chain.withConnectTimeout(6, TimeUnit.SECONDS).withReadTimeout(6, TimeUnit.SECONDS).proceed(req)
                if (r.code >= 500 || r.code == 429 || r.code == 403) { badUntil = now() + BAD_FOR; val s = fromDevice() ?: return r; r.close(); return s }
                val body = r.body ?: return r
                // (read here, not later by the map: one that stops half way would otherwise go unnoticed)
                val out = ByteArrayOutputStream(32_768); val buf = ByteArray(16_384); var asked = false
                body.byteStream().use { i ->
                    while (true) {
                        val n = i.read(buf); if (n < 0) break
                        out.write(buf, 0, n)
                        if (!asked && now() - began > patience) { asked = true; badUntil = now() + BAD_FOR; fromDevice()?.let { return it } }
                    }
                }
                if (!asked) badUntil = Long.MIN_VALUE
                return r.newBuilder().body(out.toByteArray().toResponseBody(body.contentType())).build()
            } catch (e: IOException) {
                // (the map no longer wants it)
                if (chain.call().isCanceled()) throw e
                badUntil = now() + BAD_FOR
                fromDevice()?.let { return it }
                // nowhere else to get it: once more, as patiently as usual
                if (e is java.net.SocketTimeoutException) return chain.proceed(req)
                throw e
            }
        }
    }
}
