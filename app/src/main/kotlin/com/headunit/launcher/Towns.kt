package com.headunit.launcher

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Which town or district a place is in, for the line under the road name (Settings > Layout & buttons): from the towns' own boundaries, so
 * a street that runs through two of them changes at the border. One small file for each square of the map about 100 km across, made by
 * .github/scripts/towns and kept on the device: no key, no lookups while you drive about in it, and it works with no signal after that.
 */
object Towns {
    private const val Z = 8
    private const val N = 2048
    private const val KEEP = 180L * 86_400_000L
    /** One square: its [names] (0 is none), and where each row starts in [b]. */
    internal class Square(val names: List<String>, private val b: ByteArray, private val rows: IntArray) {
        fun at(col: Int, row: Int): String {
            var o = rows[row]; var x = 0
            while (true) {
                var n = 0; var s = 0; var c: Int
                do { c = b[o++].toInt(); n = n or ((c and 127) shl s); s += 7 } while (c < 0)
                var i = 0; s = 0
                do { c = b[o++].toInt(); i = i or ((c and 127) shl s); s += 7 } while (c < 0)
                x += n
                if (col < x) return names[i]
            }
        }
    }

    internal fun parse(b: ByteArray): Square {
        if (b.size < 7 || String(b, 0, 4, Charsets.US_ASCII) != "HTWN" || b[4].toInt() != 1) throw IOException("not a town file")
        fun two(o: Int) = ((b[o].toInt() and 255) shl 8) or (b[o + 1].toInt() and 255)
        var o = 7; val names = arrayListOf("")
        repeat(two(5)) { val n = two(o); names += String(b, o + 2, n, Charsets.UTF_8); o += 2 + n }
        val rows = IntArray(N)
        fun num(): Int { var n = 0; var s = 0; var c: Int; do { c = b[o++].toInt(); n = n or ((c and 127) shl s); s += 7 } while (c < 0); return n }
        for (r in 0 until N) {
            rows[r] = o; var x = 0
            while (x < N) { val n = num(); if (n < 1 || num() >= names.size) throw IOException("damaged"); x += n }
        }
        return Square(names, b, rows)
    }
    private fun unzip(z: ByteArray) = GZIPInputStream(ByteArrayInputStream(z)).use { it.readBytes() }

    internal fun place(p: LL): DoubleArray {
        val r = Math.toRadians(p.lat.coerceIn(-85.0, 85.0)); val all = (1 shl Z).toDouble()
        return doubleArrayOf((p.lon + 180.0) / 360.0 * all, (1.0 - Math.log(Math.tan(r) + 1.0 / Math.cos(r)) / Math.PI) / 2.0 * all)
    }

    private val files = MapSquares("towns")

    /** The town [p] is in, "" for none, or null when that can't be told just now. Fetches the square if it must: background threads only. */
    fun at(ctx: Context, p: LL): String? = files.at(ctx, p)

    /** One set of these files ([folder] on the storage and on the device), with the square you're in kept to hand. */
    internal class MapSquares(private val folder: String) {
        private var name = ""
        private var square: Square? = null
        private var retryAt = 0L

        /** The name at [p], "" for none, or null when that can't be told just now. */
        @Synchronized fun at(ctx: Context, p: LL): String? {
            val t = place(p); val x = t[0].toInt().coerceIn(0, 255); val y = t[1].toInt().coerceIn(0, 255)
            val sq = if (name == "$x/$y") square else load(ctx, x, y).also { if (it != null) { name = "$x/$y"; square = it } }
            return sq?.at(((t[0] - x) * N).toInt().coerceIn(0, N - 1), ((t[1] - y) * N).toInt().coerceIn(0, N - 1))
        }

        private fun load(ctx: Context, x: Int, y: Int): Square? {
            val dir = File(ctx.filesDir, folder).apply { mkdirs() }; val f = File(dir, "${x}_$y.bin.gz")
            val now = System.currentTimeMillis(); val up = android.os.SystemClock.elapsedRealtime()
            if ((!f.exists() || now - f.lastModified() > KEEP) && up >= retryAt) try {
                Net.check()
                val c = URL(BuildConfig.SEARCH_FILES.trim().trimEnd('/') + "/$folder/$x/$y.bin.gz").openConnection() as HttpURLConnection
                val z = try {
                    c.connectTimeout = 10_000; c.readTimeout = 20_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
                    if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
                    c.inputStream.use { it.readBytes() }
                } finally { c.disconnect() }
                parse(unzip(z))
                val part = File(dir, "${x}_$y.part"); part.writeBytes(z); part.renameTo(f)
            } catch (e: Exception) { retryAt = up + 120_000L }
            if (!f.exists()) return null
            return try { parse(unzip(f.readBytes())) } catch (e: Exception) { f.delete(); null }
        }
    }
}
