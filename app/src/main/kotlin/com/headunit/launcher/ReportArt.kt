package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.asAndroidPath

/**
 * The report and incident pictures, drawn once and shared: the pins on the map ([pin]) and the round buttons in the report menu
 * ([disc]) use the very same picture and colour for each type, so what you tap is what other drivers see.
 *
 * Kinds (as MapBinding.setHazards): 1 roadworks, 2 road closed, 3 police, 4 crash, 5 hazard, 6 broken down, 7 mobile camera,
 * 8 traffic jam. Everything is drawn in a 48 x 52 box and scaled. Called only when a picture is made (style load, or once when a
 * menu is first shown), never per frame.
 */
object ReportArt {
    /** The report menu's kinds, in the menu's order, with the report() name each sends. */
    val MENU = listOf(3 to "police", 4 to "accident", 5 to "hazard", 6 to "breakdown", 7 to "mobilecam", 8 to "traffic", 1 to "roadworks", 2 to "closed")

    /** The app's own pins, drawn the same way: the destination, a spot you tapped, and where you parked. */
    const val FINISH = 20; const val SPOT = 21; const val PARKED = 22

    fun colour(kind: Int): Int = when (kind) {
        FINISH, SPOT -> 0xFFE5342B; PARKED -> 0xFF0E8A7B
        1 -> 0xFFF2700D; 2 -> 0xFFDB2B39; 3 -> 0xFF2563EB; 4 -> 0xFFDC2F3C; 5 -> 0xFFF7A81B
        6 -> 0xFFEA6A12; 7 -> 0xFF7146E8; 8 -> 0xFFB8245F; else -> 0xFFDC2F3C
    }.toInt()

    /** [col] mixed with white ([by] above 0) or black (below 0). */
    private fun shade(col: Int, by: Float): Int {
        val to = if (by > 0f) 255 else 0; val k = kotlin.math.abs(by)
        fun ch(sh: Int): Int { val v = (col shr sh) and 0xFF; return (v + (to - v) * k).toInt().coerceIn(0, 255) shl sh }
        return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
    }

    private fun p(col: Int, st: Paint.Style = Paint.Style.FILL, w: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = col; style = st; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    /** The type's colour, a little lighter at the top and deeper at the bottom ([y0] to [y1]). */
    private fun face(col: Int, y0: Float, y1: Float) = p(col).apply {
        shader = LinearGradient(0f, y0, 0f, y1, intArrayOf(shade(col, 0.20f), col, shade(col, -0.20f)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
    }
    private fun blur(col: Int, r: Float) = p(col).apply { maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL) }

    /** A map pin on an [n] px see-through square, the tail's tip at the bottom middle. */
    fun pin(kind: Int, n: Int = 96): Bitmap {
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = colour(kind)
        val sc = (n - 4f) / 50f
        c.translate((n - 48f * sc) / 2f, n - 50.5f * sc)
        c.scale(sc, sc)
        fun shape(r: Float, tip: Float) = Path().apply {
            // a circle round (24, 22.5) running smoothly into a short tail
            val a = Math.toRadians(52.0); val dx = (r * Math.cos(a)).toFloat(); val dy = (r * Math.sin(a)).toFloat()
            arcTo(RectF(24f - r, 22.5f - r, 24f + r, 22.5f + r), 128f, 284f, true)
            quadTo(24f + dx * 0.42f, 22.5f + dy + (tip - 22.5f - dy) * 0.42f, 24f, tip)
            quadTo(24f - dx * 0.42f, 22.5f + dy + (tip - 22.5f - dy) * 0.42f, 24f - dx, 22.5f + dy); close()
        }
        val outer = shape(20.5f, 49f)
        c.save(); c.translate(0f, 1f); c.drawPath(outer, blur(0x66000000, 1.4f * sc)); c.restore()
        c.drawPath(outer, p(0xFFFFFFFF.toInt()))
        c.drawCircle(24f, 22.5f, 17.9f, face(fill, 4.6f, 40.4f))
        glyph(c, kind, fill, 24f, 22.5f, 24f, sc)
        return bmp
    }

    /** A round button face for the report menu: the pin's colour and picture on an [n] px disc. */
    fun disc(kind: Int, n: Int): Bitmap {
        val bmp = Bitmap.createBitmap(n.coerceAtLeast(8), n.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = colour(kind)
        val sc = n / 40f
        c.scale(sc, sc)
        c.drawCircle(20f, 20f, 20f, face(fill, 0f, 40f))
        // (a fine light edge that fades out downwards)
        c.drawCircle(20f, 20f, 19.5f, p(0, Paint.Style.STROKE, 1f).apply {
            color = 0xFFFFFFFF.toInt(); shader = LinearGradient(0f, 0f, 0f, 26f, 0x80FFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP) })
        glyph(c, kind, fill, 20f, 20f, 25f, sc)
        return bmp
    }

    /** The same as a square of [n] px, for a card that rounds its corners itself. */
    fun tile(kind: Int, n: Int): Bitmap {
        val bmp = Bitmap.createBitmap(n.coerceAtLeast(8), n.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val sc = n / 40f
        c.scale(sc, sc); c.drawRect(0f, 0f, 40f, 40f, face(colour(kind), 0f, 40f)); glyph(c, kind, colour(kind), 20f, 20f, 25f, sc)
        return bmp
    }

    /** The picture inside a pin or disc, [size] across round ([x], [y]), with a soft shadow under it. */
    private fun glyph(c: Canvas, kind: Int, fill: Int, x: Float, y: Float, size: Float, sc: Float) {
        if (kind == 2) {   // road closed: the no-entry sign's white bar on its red disc
            val bar = RectF(x - size * 0.42f, y - size * 0.115f, x + size * 0.42f, y + size * 0.115f)
            c.save(); c.translate(0f, 0.7f); c.drawRoundRect(bar, 1.2f, 1.2f, blur(0x40000000, 0.8f * sc)); c.restore()
            c.drawRoundRect(bar, 1.2f, 1.2f, p(0xFFFFFFFF.toInt()))
            return
        }
        val white = p(0xFFFFFFFF.toInt())
        if (kind == FINISH) {   // a chequered flag on its pole
            val l = x - 6f; val t = y - 7.5f; val q = 3.4f
            c.save(); c.translate(0f, 0.7f); c.drawRect(l, t, l + q * 4, t + q * 3, blur(0x40000000, 0.8f * sc)); c.restore()
            c.drawRoundRect(RectF(l - 1.6f, t - 1.2f, l + 0.4f, y + 8.8f), 1f, 1f, white)
            c.drawRect(l, t, l + q * 4, t + q * 3, white)
            for (r in 0..2) for (k in 0..3) if ((r + k) % 2 == 1) c.drawRect(l + k * q, t + r * q, l + (k + 1) * q, t + (r + 1) * q, p(0xFF20242C.toInt()))
            return
        }
        if (kind == SPOT) { c.drawCircle(x, y, 6.2f, white); return }
        if (kind == PARKED) {   // a car from the front
            val body = Path().apply {
                addRoundRect(RectF(x - 10f, y - 1.5f, x + 10f, y + 6f), 2.4f, 2.4f, Path.Direction.CW)
                moveTo(x - 8.6f, y); lineTo(x - 6.2f, y - 6.4f); quadTo(x - 5.7f, y - 7.6f, x - 4.4f, y - 7.6f); lineTo(x + 4.4f, y - 7.6f); quadTo(x + 5.7f, y - 7.6f, x + 6.2f, y - 6.4f); lineTo(x + 8.6f, y); close()
                addRoundRect(RectF(x - 9.2f, y + 4f, x - 5.6f, y + 8.6f), 1f, 1f, Path.Direction.CW); addRoundRect(RectF(x + 5.6f, y + 4f, x + 9.2f, y + 8.6f), 1f, 1f, Path.Direction.CW)
            }
            c.save(); c.translate(0f, 0.7f); c.drawPath(body, blur(0x40000000, 0.8f * sc)); c.restore()
            c.drawPath(body, white)
            c.drawPath(Path().apply { moveTo(x - 6.2f, y - 1.2f); lineTo(x - 4.6f, y - 5.6f); lineTo(x + 4.6f, y - 5.6f); lineTo(x + 6.2f, y - 1.2f); close() }, p(fill))
            c.drawCircle(x - 6.2f, y + 2.2f, 1.5f, p(fill)); c.drawCircle(x + 6.2f, y + 2.2f, 1.5f, p(fill))
            return
        }
        val (d, box, lift) = GLYPHS[kind] ?: return c.drawCircle(x, y, size * 0.25f, p(0xFFFFFFFF.toInt()))
        // (Material Symbols are drawn in 0..960 by -960..0, Material Design Icons in 0..24)
        val m = Matrix().apply {
            if (box == 960f) postTranslate(0f, 960f)
            postScale(size / box, size / box); postTranslate(x - size / 2f, y - size / 2f + lift * size)
        }
        fun draw(svg: String, col: Int) {
            val path = try { androidx.compose.ui.graphics.vector.PathParser().parsePathString(svg).toPath().asAndroidPath() } catch (e: Exception) { return }
            path.transform(m)
            c.save(); c.translate(0f, 0.7f); c.drawPath(path, blur(0x40000000, 0.8f * sc)); c.restore()
            c.drawPath(path, p(col))
        }
        draw(d, if (kind == 5) 0xFF2A1A00.toInt() else 0xFFFFFFFF.toInt())
        if (kind == 4) draw(BURST, 0xFFFFD84D.toInt())
    }

    /** The crash's yellow impact burst, our own drawing, in the same box as its car. */
    private const val BURST = "M747,-969L771,-804L906,-817L822,-711L947,-601L781,-614L764,-479L679,-585L544,-487L593,-647L465,-693L588,-752L523,-906L667,-822Z"

    /**
     * The pictures, as SVG paths with the size of their box and how far to move them up or down to look centred: from Google's
     * Material Symbols (fonts.google.com/icons) and Pictogrammers' Material Design Icons (pictogrammers.com), both Apache 2.0.
     */
    private val GLYPHS: Map<Int, Triple<String, Float, Float>> = mapOf(
        // police
        3 to Triple("m480-440 83 63q5 3 9.5 0t2.5-8l-35-103 87-62q5-3 3-8.5t-7-5.5H518l-31-101q-2-5-7-5t-7 5l-31 101H337q-5 0-7 5.5t3 8.5l85 62-36 103q-2 5 2.5 8.5t9.5.5l86-64Zm-9.5 355q-4.5-1-9.5-3-139-47-220-168.5T160-523v-196q0-19 11-34.5t28-22.5l260-97q11-4 21-4t21 4l260 97q17 7 28 22.5t11 34.5v196q0 145-81 266.5T499-88q-5 2-9.5 3t-9.5 1q-5 0-9.5-1Z", 960f, 0.0f),
        // crash: a car, with BURST beside it
        4 to Triple("M636.76-274q23.24 0 38.74-15.75Q691-305.5 691-328q0-23.33-15.75-39.67Q659.5-384 637-384q-23.33 0-39.67 16.26Q581-351.47 581-328.24q0 23.24 16.26 38.74 16.27 15.5 39.5 15.5Zm-391 0q23.24 0 38.74-15.75Q300-305.5 300-328q0-23.33-15.75-39.67Q268.5-384 246-384q-23.33 0-39.67 16.26Q190-351.47 190-328.24q0 23.24 16.26 38.74 16.27 15.5 39.5 15.5ZM119.76-80Q103-80 91.5-91.67 80-103.33 80-120v-304q0-4.67.5-9.33Q81-438 83-443l82-247q5-14 16.78-22 11.78-8 26.22-8h195q12.75 0 21.38 8.68 8.62 8.67 8.62 21.5 0 12.82-8.62 21.32-8.63 8.5-21.38 8.5H218l-55 166h351q4.5 0 9.75 2t10.25 5q35 27 75.5 41.5T695-431q18 0 35.5-2.5T765-441q13-4 24 3.46T800-417v297q0 16.67-11.74 28.33Q776.53-80 759.76-80 743-80 731.5-91.67 720-103.33 720-120v-44H160v44q0 16.67-11.74 28.33Q136.53-80 119.76-80Z", 960f, 0.0f),
        // hazard
        5 to Triple("M92-120q-9 0-15.5-4T66-135q-4-7-4.5-14.5T66-165l388-670q5-8 11.5-11.5T480-850q8 0 14.5 3.5T506-835l388 670q5 8 4.5 15.5T894-135q-4 7-10.5 11t-15.5 4H92Zm413.5-125.5Q514-254 514-267t-8.5-21.5Q497-297 484-297t-21.5 8.5Q454-280 454-267t8.5 21.5Q471-237 484-237t21.5-8.5Zm0-111Q514-365 514-378v-164q0-13-8.5-21.5T484-572q-13 0-21.5 8.5T454-542v164q0 13 8.5 21.5T484-348q13 0 21.5-8.5Z", 960f, -0.05f),
        // broken down: a car with a spanner
        6 to Triple("M20.96 16.45C20.97 16.3 21 16.15 21 16V16.5L20.96 16.45M11 16C11 16.71 11.15 17.39 11.42 18H6V19C6 19.55 5.55 20 5 20H4C3.45 20 3 19.55 3 19V11L5.08 5C5.28 4.42 5.84 4 6.5 4H17.5C18.16 4 18.72 4.42 18.92 5L21 11V16C21 13.24 18.76 11 16 11S11 13.24 11 16M8 13.5C8 12.67 7.33 12 6.5 12S5 12.67 5 13.5 5.67 15 6.5 15 8 14.33 8 13.5M19 10L17.5 5.5H6.5L5 10H19M22.87 21.19L18.76 17.08C19.17 16.04 18.94 14.82 18.08 13.97C17.18 13.06 15.83 12.88 14.74 13.38L16.68 15.32L15.33 16.68L13.34 14.73C12.8 15.82 13.05 17.17 13.93 18.08C14.79 18.94 16 19.16 17.05 18.76L21.16 22.86C21.34 23.05 21.61 23.05 21.79 22.86L22.83 21.83C23.05 21.65 23.05 21.33 22.87 21.19Z", 24f, 0.0f),
        // mobile speed camera
        7 to Triple("m698-378-31-18q-7-4-8-12t6-13l91-67q8-5 16.5-6t16.5 4l31 18q7 4 8 12t-6 13l-91 67q-8 5-16.5 6t-16.5-4ZM190-160q-13 0-21.5-8.5T160-190q0-13 8.5-21.5T190-220h180v-262l-142-80q-22-13-28.5-37t6.5-46l75-125q13-21 36.5-27.5T362-792l355 200q14 8 15.5 24T720-542L553-419q-14 11-31.5 12t-33.5-8l-58-33v228q0 25-17.5 42.5T370-160H190Z", 960f, 0.0f),
        // traffic jam
        8 to Triple("M141-160v30q0 20.83-14.62 35.42Q111.76-80 90.88-80 70-80 55-94.88 40-109.75 40-131v-294q0-9.13 1.56-17.88Q43.11-451.63 47-460l81-192q5.11-12.86 16.05-20.43Q155-680 169-680h383q13.5 0 24.75 7.5T593-652l80 192q3.89 8.37 5.44 17.12Q680-434.13 680-425v295q0 20.83-14.62 35.42Q650.76-80 629.88-80 609-80 594-94.88q-15-14.87-15-36.12v-29H141Zm-11-342h461l-49-118H179l-49 118Zm116.5 206q14.5-15 14.5-35.5T246.38-367q-14.62-15-35.5-15Q190-382 175-367.13q-15 14.88-15 36.13 0 20 14.82 35 14.83 15 36 15 21.18 0 35.68-15Zm299 0q14.5-15 14.5-35.5T545.38-367q-14.62-15-35.5-15Q489-382 474-367.13q-15 14.88-15 36.13 0 20 14.82 35 14.83 15 36 15 21.18 0 35.68-15ZM659-740H282q-15 0-22.5-9.32t-7.5-20.5q0-11.18 7.5-20.68T282-800h387q13.75 0 25.2 7.57T711-772l82 196q3.89 8.37 5.44 17.12Q800-550.13 800-541v308q0 12.75-8.68 21.37-8.67 8.63-21.5 8.63-12.82 0-21.32-8.63-8.5-8.62-8.5-21.37v-314l-81-193Zm121-120H405q-15 0-22.5-9.32t-7.5-20.5q0-11.18 7.5-20.68T405-920h385q13.75 0 25.2 7.57T832-892l81 193q3.89 8.37 5.44 17.12Q920-673.13 920-664v308q0 12.75-8.68 21.37-8.67 8.63-21.5 8.63-12.82 0-21.32-8.63-8.5-8.62-8.5-21.37v-314l-80-190Z", 960f, 0.0f),
        // roadworks: a cone
        1 to Triple("M17 15L18 19H21V22H3V19H6L7 15H17M15 8L16 12H8L9 8H15M13 1L14 5H10L11 1H13Z", 24f, 0.0f),
    )
}
