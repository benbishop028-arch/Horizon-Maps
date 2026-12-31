package com.headunit.launcher

import android.content.Context
import android.graphics.Bitmap
import java.lang.ref.SoftReference

/**
 * Small pictures of the 3D cars, worked out from their model files on the processor: for choosing one in Settings, and for the Car
 * picture locator with the newer cars. Always called on a background thread (about 4,000 triangles a picture).
 */
object CarPicture {
    private const val STRIDE = 12
    private val kept = HashMap<String, SoftReference<List<StreetModels.Companion.Mesh>>>()

    /** Car [model]'s two files, read (kept while there is memory for them). */
    @Synchronized
    private fun meshes(ctx: Context, model: String): List<StreetModels.Companion.Mesh> {
        kept[model]?.get()?.let { return it }
        val end = if (model == "saloon") "" else "_$model"
        val out = listOf("body", "parts").mapNotNull { p -> ctx.assets.open("models/car_$p$end.glb").use { StreetModels.load(it.readBytes(), false, p == "body") } }
        kept[model] = SoftReference(out)
        return out
    }

    /**
     * Car [model] in [colour], [size] pixels square, seen from behind: turned [yaw] degrees clockwise on the screen, the map tilted by
     * [pitch] (0: from straight above), at [unitPx] pixels to a metre, its middle in the picture's middle (moved down by [down] pixels).
     */
    @Synchronized
    fun draw(ctx: Context, model: String, colour: Int, size: Int, unitPx: Double, yaw: Double, pitch: Double, down: Double = 0.0): Bitmap? = try {
        val px = raster(meshes(ctx, model), colour, size, unitPx, yaw, pitch, down)
        Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    } catch (e: Throwable) { null }

    /** The picture itself: drawn at twice the size, nearest surface in front, then brought down to smooth the edges. */
    internal fun raster(meshes: List<StreetModels.Companion.Mesh>, colour: Int, size: Int, unitPx: Double, yaw: Double, pitch: Double, down: Double): IntArray {
        val n = size * 2; val u = (unitPx * 2).toFloat()
        val z = FloatArray(n * n) { -1e9f }; val big = IntArray(n * n)
        val cy = Math.cos(Math.toRadians(yaw)).toFloat(); val sy = Math.sin(Math.toRadians(yaw)).toFloat()
        val cp = Math.cos(Math.toRadians(pitch)).toFloat(); val sp = Math.sin(Math.toRadians(pitch)).toFloat()
        val tr = ((colour shr 16) and 255) / 255f; val tg = ((colour shr 8) and 255) / 255f; val tb = (colour and 255) / 255f
        val mid = n / 2f; val midY = mid + (down * 2).toFloat()
        for (m in meshes) {
            val v = m.v; val c = v.size / STRIDE
            // each corner on the screen (x, y, how near) with its colour as lit
            val s = FloatArray(c * 6)
            for (i in 0 until c) {
                val a = i * STRIDE
                val x = v[a]; val h = v[a + 1]; val f = -v[a + 2]
                val sx = x * cy + f * sy; val sf = -x * sy + f * cy
                s[i * 6] = mid + sx * u; s[i * 6 + 1] = midY - (sf * cp + h * sp) * u; s[i * 6 + 2] = -sf * sp + h * cp
                val nx = v[a + 3] * cy - v[a + 5] * sy; val nf = -v[a + 3] * sy - v[a + 5] * cy; val nh = v[a + 4]
                // (light from the upper left, as the map's own 3D car is lit)
                val lit = 0.62f + 0.48f * Math.max(0f, -0.35f * nx - 0.3f * nf + 0.88f * nh)
                val tinted = v[a + 11] > 0.5f; val k = (v[a + 7] / 0.96f).coerceIn(0f, 1f)
                s[i * 6 + 3] = (if (tinted) tr * k else v[a + 6]) * lit * 255f
                s[i * 6 + 4] = (if (tinted) tg * k else v[a + 7]) * lit * 255f
                s[i * 6 + 5] = (if (tinted) tb * k else v[a + 8]) * lit * 255f
            }
            var t = 0
            while (t + 2 < m.idx.size) {
                val a = (m.idx[t].toInt() and 0xFFFF) * 6; val b = (m.idx[t + 1].toInt() and 0xFFFF) * 6; val d = (m.idx[t + 2].toInt() and 0xFFFF) * 6
                t += 3
                val ax = s[a]; val ay = s[a + 1]; val bx = s[b]; val by = s[b + 1]; val dx = s[d]; val dy = s[d + 1]
                val area = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax)
                if (Math.abs(area) < 1e-4f) continue
                val x0 = Math.max(0, Math.floor(Math.min(ax, Math.min(bx, dx)).toDouble()).toInt()); val x1 = Math.min(n - 1, Math.ceil(Math.max(ax, Math.max(bx, dx)).toDouble()).toInt())
                val y0 = Math.max(0, Math.floor(Math.min(ay, Math.min(by, dy)).toDouble()).toInt()); val y1 = Math.min(n - 1, Math.ceil(Math.max(ay, Math.max(by, dy)).toDouble()).toInt())
                for (y in y0..y1) for (x in x0..x1) {
                    val qx = x + 0.5f; val qy = y + 0.5f
                    val wb = ((qx - ax) * (dy - ay) - (qy - ay) * (dx - ax)) / area
                    val wd = ((bx - ax) * (qy - ay) - (by - ay) * (qx - ax)) / area
                    val wa = 1f - wb - wd
                    if (wa < -1e-4f || wb < -1e-4f || wd < -1e-4f) continue
                    val near = wa * s[a + 2] + wb * s[b + 2] + wd * s[d + 2]; val at = y * n + x
                    if (near <= z[at]) continue
                    z[at] = near
                    fun ch(o: Int) = (wa * s[a + o] + wb * s[b + o] + wd * s[d + o]).toInt().coerceIn(0, 255)
                    big[at] = (255 shl 24) or (ch(3) shl 16) or (ch(4) shl 8) or ch(5)
                }
            }
        }
        val out = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) {
            var al = 0; var r = 0; var g = 0; var b = 0
            for (k in 0..3) { val p = big[(y * 2 + (k shr 1)) * n + x * 2 + (k and 1)]; if (p != 0) { al++; r += (p shr 16) and 255; g += (p shr 8) and 255; b += p and 255 } }
            if (al > 0) out[y * size + x] = ((al * 255 / 4) shl 24) or ((r / al) shl 16) or ((g / al) shl 8) or (b / al)
        }
        return out
    }
}
