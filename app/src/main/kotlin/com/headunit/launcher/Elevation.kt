package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.tan

/**
 * Heights along a route from the free open elevation tiles on Amazon's open data programme (Terrain Tiles, "Terrarium" pictures:
 * the height is in the colour). Needs no account and no limit on points, and every tile fetched is kept on the device, so a route
 * seen once online gets its hills offline too. Only the tiles the route crosses are fetched (about 100 kB each).
 * shortcut: one source and no pack file, upgrade to a per-country elevation file in the offline packs (see the plan) when wanted.
 */
object Elevation {
    /** Where fetched tiles are kept (set once by the app; null in tests, then nothing is kept). */
    @Volatile var dir: File? = null
    private const val SIZE = 256
    private const val MAX_TILES = 80
    private const val CACHE_MAX = 150L * 1024 * 1024
    private fun url(z: Int, x: Int, y: Int) = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/$z/$x/$y.png"

    /** Finer tiles for short routes, coarser for long ones, so a route never needs more than a few dozen tiles (about 25, 50 and 100 m a pixel here). */
    fun zoomFor(lenM: Double) = if (lenM <= 80_000.0) 12 else if (lenM <= 250_000.0) 11 else 10

    /** The height in metres in one pixel of a Terrarium tile. */
    fun metres(argb: Int): Float = ((argb shr 16 and 255) * 256 + (argb shr 8 and 255) + (argb and 255) / 256f) - 32768f

    /** Where [lon] / [lat] lie on the zoom [z] tile grid (whole part: the tile, fraction: where in it). */
    fun tileX(lon: Double, z: Int): Double = (lon + 180.0) / 360.0 * (1 shl z)
    fun tileY(lat: Double, z: Int): Double {
        val r = Math.toRadians(lat.coerceIn(-85.05, 85.05))
        return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * (1 shl z)
    }

    /** Heights at [pts] from [tile] (the metres of tile x, y as 256 x 256 values, or null when it isn't to be had); null when any tile is missing. */
    fun sample(pts: List<LL>, z: Int, tile: (Int, Int) -> FloatArray?): DoubleArray? {
        val n = 1 shl z
        val held = object : LinkedHashMap<Long, FloatArray>(16, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<Long, FloatArray>) = size > 8 }
        return DoubleArray(pts.size) { i ->
            val fx = tileX(pts[i].lon, z); val fy = tileY(pts[i].lat, z)
            val tx = floor(fx).toInt().coerceIn(0, n - 1); val ty = floor(fy).toInt().coerceIn(0, n - 1)
            val key = tx.toLong() * n + ty
            val t = held[key] ?: (tile(tx, ty) ?: return null).also { held[key] = it }
            // (between the four nearest pixel centres; shortcut: not across a tile's edge, a pixel's error at most)
            val px = ((fx - tx) * SIZE - 0.5).coerceIn(0.0, SIZE - 1.0); val py = ((fy - ty) * SIZE - 0.5).coerceIn(0.0, SIZE - 1.0)
            val x0 = px.toInt(); val y0 = py.toInt(); val x1 = min(x0 + 1, SIZE - 1); val y1 = min(y0 + 1, SIZE - 1)
            val wx = px - x0; val wy = py - y0
            (t[y0 * SIZE + x0] * (1 - wx) + t[y0 * SIZE + x1] * wx) * (1 - wy) + (t[y1 * SIZE + x0] * (1 - wx) + t[y1 * SIZE + x1] * wx) * wy
        }
    }

    /**
     * Heights in metres at [pts] along a route [lenM] metres long, or null when a tile is missing. With [fetch] false only tiles
     * already kept on the device are used (offline, or when the user keeps live lookups off). Call off the main thread.
     */
    fun heights(pts: List<LL>, lenM: Double, fetch: Boolean): DoubleArray? = try {
        val z = zoomFor(lenM)
        val tiles = HashSet<Long>()
        for (p in pts) tiles += floor(tileX(p.lon, z)).toLong() * (1 shl z) + floor(tileY(p.lat, z)).toLong()
        if (pts.size < 2 || tiles.size > MAX_TILES) null else sample(pts, z) { x, y -> load(z, x, y, fetch) }.also { if (fetch) trim() }
    } catch (e: Exception) { null }

    private fun load(z: Int, x: Int, y: Int, fetch: Boolean): FloatArray? {
        val f = dir?.let { File(it, "$z-$x-$y.png") }
        val kept = f?.takeIf { it.isFile }?.readBytes()
        val fresh = if (kept == null && fetch) Http.bytes(url(z, x, y), 600_000, "elevation tiles") else null
        if (fresh != null) f?.let { try { it.parentFile?.mkdirs(); val t = File(it.path + ".part"); t.writeBytes(fresh); t.renameTo(it) } catch (e: Exception) { } }
        val bytes = kept ?: fresh ?: return null
        val opt = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)
        if (bmp == null || bmp.width != SIZE || bmp.height != SIZE) { bmp?.recycle(); f?.delete(); return null }   // (a bad kept file is dropped, so it is fetched again)
        val px = IntArray(SIZE * SIZE)
        bmp.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE)
        bmp.recycle()
        return FloatArray(px.size) { metres(px[it]) }
    }

    /** Keeps the tiles under [CACHE_MAX], oldest first. */
    private fun trim() {
        val fs = dir?.listFiles()?.filter { it.isFile } ?: return
        var total = fs.sumOf { it.length() }
        if (total <= CACHE_MAX) return
        for (f in fs.sortedBy { it.lastModified() }) { if (total <= CACHE_MAX) break; total -= f.length(); f.delete() }
    }
}
