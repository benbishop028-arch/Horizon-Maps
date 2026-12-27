package com.headunit.launcher

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Puts right which side of the road a downloaded area's route file says people drive on.
 *
 * The files were built with every road of the USA, France, Germany, Spain, the Netherlands and others marked as driving on the left: the
 * builder didn't find those countries, and left is what it falls back to. Roundabout exits were counted on the wrong side ("second exit"
 * every time) and routes ended across the road from the destination (gigapus, #761 and #762). The mark is one bit per junction, so the
 * file on the device is corrected in place, once, rather than downloaded again. New files are built right (.github/scripts/routes/side.py).
 */
object DriveSide {
    private const val HEAD = 272
    private const val NODE = 32
    private const val DONE = "side.txt"
    private val busy = HashSet<String>()

    /** Whether they drive on the right in the area [id], so a junction with no country found should say so. */
    internal fun right(country: String): Boolean = country.uppercase() !in KEEP_LEFT

    private fun stamp(f: File) = f.length().toString() + "@" + f.lastModified()

    /** Corrects the areas on the device that haven't been looked at yet, in the background. Cheap when there's nothing to do. */
    fun check(ctx: Context) {
        val app = ctx.applicationContext ?: ctx
        background { (try { OfflineRouter.installedIds(app) } catch (e: Exception) { emptyList() }).map { OfflineRouter.packDir(app, it) } }
    }

    /** The same for the area in [d], about to be used (the router sees the corrections as they're made). */
    fun check(d: File) { if (!File(d, DONE).exists()) background { listOf(d) } }

    private fun background(areas: () -> List<File>) {
        val t = Thread({
            try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) } catch (e: Throwable) { }
            for (d in areas()) area(d)
        }, "drive-side")
        t.isDaemon = true
        t.start()
    }

    /** The area in [d], named like its folder. Never throws: at worst it's left as it was, and looked at again next time. */
    fun area(d: File) {
        val cc = if (d.name == "gb") "GB" else PackRegions.all.firstOrNull { it.id == d.name }?.country ?: return
        try { area(d, cc) } catch (e: Throwable) { android.util.Log.w("DriveSide", "not corrected", e) }
    }

    /** One area's folder: looked at once for each download. */
    internal fun area(d: File, country: String) {
        val tar = File(d, "tiles.tar")
        val done = File(d, DONE)
        if (!tar.exists()) return
        synchronized(busy) { if (!busy.add(d.path)) return }
        try {
            if (done.exists() && done.readText() == stamp(tar)) return
            if (right(country)) {
                // (its date is kept: it says which build this is, when looking for an update)
                val at = tar.lastModified()
                RandomAccessFile(tar, "rw").use { fix(it) { lat, lon -> island(country, lat, lon) } }
                tar.setLastModified(at)
            }
            done.writeText(stamp(tar))
        } finally { synchronized(busy) { busy.remove(d.path) } }
    }

    /** (Hong Kong and Macau in China's file, and the US Virgin Islands, drive on the left though the rest of the file doesn't) */
    private fun island(country: String, lat: Double, lon: Double) =
        country == "CN" && lat < 22.54 && LaneShapes.leftHand(lat, lon) || lat in 17.6..18.5 && lon in -65.1..-64.5

    /** Goes through the files packed in [f] and corrects each. Returns how many junctions were changed. */
    internal fun fix(f: RandomAccessFile, left: (Double, Double) -> Boolean = { _, _ -> false }): Int {
        val h = ByteArray(512)
        val buf = ByteArray(NODE * 8192)
        var pos = 0L; var n = 0
        val end = f.length()
        while (pos + 512 <= end) {
            f.seek(pos); f.readFully(h)
            if (h[0].toInt() == 0) break
            val name = String(h, 0, 100, Charsets.ISO_8859_1).substringBefore('\u0000')
            val size = String(h, 124, 12, Charsets.ISO_8859_1).trim('\u0000', ' ').toLongOrNull(8) ?: return n
            if (name.endsWith(".gph") && size > HEAD && pos + 512 + size <= end) n += tile(f, pos + 512, size, buf, left)
            pos += 512 + (size + 511) / 512 * 512
        }
        return n
    }

    private fun tile(f: RandomAccessFile, at: Long, size: Long, buf: ByteArray, left: (Double, Double) -> Boolean): Int {
        val head = ByteArray(HEAD)
        f.seek(at); f.readFully(head)
        val b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN)
        // (another version of the format could keep things elsewhere: left alone)
        if (head[16] != '3'.code.toByte() || head[17] != '.'.code.toByte()) return 0
        if ((b.getLong(0) and 7L) > 2L) return 0
        val count = (b.getLong(40) and 0x1fffffL).toInt()
        if (HEAD + count.toLong() * NODE > size) return 0
        val lon0 = b.getFloat(8).toDouble(); val lat0 = b.getFloat(12).toDouble()
        val w = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        var i = 0; var n = 0
        while (i < count) {
            val k = minOf(buf.size / NODE, count - i)
            val p = at + HEAD + i.toLong() * NODE
            f.seek(p); f.readFully(buf, 0, k * NODE)
            var changed = 0
            for (j in 0 until k) {
                val o = j * NODE
                // no country found, and marked as driving on the left
                if ((w.getLong(o + 8) ushr 28) and 0xfffL != 0L) continue
                val v = w.getLong(o + 16)
                if ((v ushr 43) and 1L != 0L) continue
                val l = w.getLong(o)
                if (left(lat0 + (l and 0x3fffffL) * 1e-6, lon0 + ((l ushr 26) and 0x3fffffL) * 1e-6)) continue
                w.putLong(o + 16, v or (1L shl 43))
                changed++
            }
            if (changed > 0) { f.seek(p); f.write(buf, 0, k * NODE); n += changed }
            i += k
        }
        return n
    }
}
