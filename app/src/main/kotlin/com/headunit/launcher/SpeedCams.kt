package com.headunit.launcher

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream

/**
 * Every speed camera and red-light camera in the world, from OpenStreetMap, in one small file made each week by
 * .github/scripts/cameras: they show at once, with no area downloaded and no signal, rather than being asked for from the busy free
 * map servers (still used until the file has come).
 */
object SpeedCams {
    /** The cameras from south to north, places in 1/100000 degree; [dir] which way each checks (-1 not known), [what] 1 for traffic lights. */
    class Cams(val lat: IntArray, val lon: IntArray, val dir: ShortArray, val what: ByteArray)

    @Volatile private var cams: Cams? = null
    /** Goes up each time a list is read, so whatever was worked out from the last one is worked out again. */
    @Volatile var version = 0; private set
    val ready: Boolean get() = cams != null

    private fun file(ctx: Context) = File(ctx.filesDir, "cameras-world.bin.gz")

    internal fun read(gz: ByteArray): Cams = parse(GZIPInputStream(ByteArrayInputStream(gz)).use { it.readBytes() })

    internal fun parse(b: ByteArray): Cams {
        val h = ByteBuffer.wrap(b)
        if (b.size < 9 || h.int != 0x4843414D || h.get().toInt() != 1) throw IOException("not a camera list")
        val n = h.int
        if (n < 0 || b.size.toLong() != 9L + n * 11L) throw IOException("cut short")
        var at = 0
        return Cams(IntArray(n) { at += h.int; at }, IntArray(n) { h.int }, ShortArray(n) { h.short }, ByteArray(n) { h.get() })
    }

    /** Reads the list kept on this device, if there is one (blocking: call it off the main thread). */
    @Synchronized fun load(ctx: Context) {
        if (cams != null) return
        val f = file(ctx)
        if (!f.exists()) return
        try { cams = read(f.readBytes()); version++ } catch (e: Exception) { f.delete() }
    }

    fun needsRefresh(ctx: Context): Boolean = file(ctx).let { !it.exists() || System.currentTimeMillis() - it.lastModified() > 14L * 86_400_000L }

    /** Downloads the list, under 1 MB (blocking: call it off the main thread). Throws when it couldn't; the old one stays. */
    @Synchronized fun fetch(ctx: Context) {
        // (the phone's screen and the car's both ask: the second finds it done)
        if (!needsRefresh(ctx)) return
        Net.check()
        val c = URL(BuildConfig.SEARCH_FILES.trim().trimEnd('/') + "/cameras/world.bin.gz").openConnection() as HttpURLConnection
        val gz = try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            c.inputStream.use { it.readBytes() }
        } finally { c.disconnect() }
        val l = read(gz); if (l.lat.isEmpty()) throw IOException("empty")
        val part = File(ctx.filesDir, "cameras-world.part"); part.writeBytes(gz)
        if (!part.renameTo(file(ctx))) throw IOException("not saved")
        cams = l; version++
    }

    /** The cameras in a box that [keep] says yes to; null until there is a list. */
    fun box(s: Double, w: Double, n: Double, e: Double, keep: (Double, Double) -> Boolean = { _, _ -> true }): List<LL>? = cams?.let { inside(it, s, w, n, e, keep) }

    internal fun inside(l: Cams, s: Double, w: Double, n: Double, e: Double, keep: (Double, Double) -> Boolean): List<LL> {
        val from = Math.floor(s * 1e5).toInt(); val to = Math.ceil(n * 1e5).toInt(); val west = Math.floor(w * 1e5).toInt(); val east = Math.ceil(e * 1e5).toInt()
        // the first one far enough north
        var a = 0; var b = l.lat.size
        while (a < b) { val m = (a + b) ushr 1; if (l.lat[m] < from) a = m + 1 else b = m }
        val out = ArrayList<LL>()
        while (a < l.lat.size && l.lat[a] <= to) {
            val o = l.lon[a]
            if (o in west..east && keep(l.lat[a] / 1e5, o / 1e5)) {
                val p = LL(l.lat[a] / 1e5, o / 1e5); val k = Overpass.camKey(p)
                if (l.dir[a] >= 0) Overpass.camDir[k] = l.dir[a].toDouble()
                if (l.what[a].toInt() == 1) Overpass.redLight.add(k)
                out += p
            }
            a++
        }
        return out
    }

    /** The cameras within [radius] metres of [p]; null until there is a list. */
    fun near(p: LL, radius: Double): List<LL>? {
        val y = radius / 111_320.0; val x = y / Math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2)
        return box(p.lat - y, p.lon - x, p.lat + y, p.lon + x) { a, o -> Geo.dist(p, LL(a, o)) <= radius }
    }
}
