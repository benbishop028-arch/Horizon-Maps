package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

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

    fun colour(kind: Int): Int = when (kind) {
        1 -> 0xFFF97316; 2 -> 0xFFD7263D; 3 -> 0xFF2F6BFF; 4 -> 0xFFE5383B; 5 -> 0xFFFFB020
        6 -> 0xFFFF7A1A; 7 -> 0xFF7B4DFF; 8 -> 0xFFC2185B; else -> 0xFFE5383B
    }.toInt()

    private fun p(col: Int, st: Paint.Style = Paint.Style.FILL, w: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = col; style = st; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private fun rect(l: Float, t: Float, w: Float, h: Float) = RectF(l, t, l + w, t + h)

    /** A map pin on an [n] px see-through square, the tail's tip at the bottom middle. */
    fun pin(kind: Int, n: Int = 96): Bitmap {
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = colour(kind)
        val sc = (n - 4f) / 50f
        c.translate((n - 48f * sc) / 2f, n - 50.5f * sc)
        c.scale(sc, sc)
        val pin = Path().apply {
            moveTo(24f, 3f); cubicTo(12.4f, 3f, 4f, 11.4f, 4f, 22.5f); cubicTo(4f, 32f, 10f, 39f, 18f, 41.3f)
            lineTo(24f, 49f); lineTo(30f, 41.3f); cubicTo(38f, 39f, 44f, 32f, 44f, 22.5f); cubicTo(44f, 11.4f, 35.6f, 3f, 24f, 3f); close()
        }
        c.save(); c.translate(0f, 1.5f); c.drawPath(pin, p(0x48000000)); c.restore()
        c.drawPath(pin, p(fill))
        c.drawPath(pin, p(0xFFFFFFFF.toInt(), Paint.Style.STROKE, 3f))
        glyph(c, kind, fill)
        return bmp
    }

    /** A round button face for the report menu: the pin's colour and picture on an [n] px disc. */
    fun disc(kind: Int, n: Int): Bitmap {
        val bmp = Bitmap.createBitmap(n.coerceAtLeast(8), n.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = colour(kind)
        val sc = n / 40f
        c.scale(sc, sc); c.translate(-4f, -3f)
        c.drawCircle(24f, 23f, 20f, p(fill))
        glyph(c, kind, fill)
        return bmp
    }

    /** The white picture inside a pin or disc (dark on the yellow hazard, where white wouldn't show). */
    private fun glyph(c: Canvas, kind: Int, fill: Int) {
        val white = 0xFFFFFFFF.toInt()
        when (kind) {
            3 -> {  // police: a shield with a star
                c.drawPath(Path().apply {
                    moveTo(16f, 15f); lineTo(24f, 11f); lineTo(32f, 15f); lineTo(32f, 24f)
                    quadTo(32f, 33f, 24f, 37f); quadTo(16f, 33f, 16f, 24f); close()
                }, p(white))
                c.drawPath(Path().apply {
                    moveTo(24f, 19f); lineTo(25.8f, 23f); lineTo(30f, 23.3f); lineTo(26.8f, 26f); lineTo(27.8f, 30f)
                    lineTo(24f, 27.8f); lineTo(20.2f, 30f); lineTo(21.2f, 26f); lineTo(18f, 23.3f); lineTo(22.2f, 23f); close()
                }, p(fill))
            }
            4 -> {  // crash: a car and a bang
                c.drawPath(Path().apply { moveTo(10f, 30f); lineTo(14f, 22f); lineTo(24f, 22f); lineTo(27f, 30f); close() }, p(white))
                c.drawCircle(14f, 31f, 3f, p(white)); c.drawCircle(24f, 31f, 3f, p(white))
                c.drawPath(Path().apply { moveTo(31f, 12f); lineTo(33f, 18f); lineTo(39f, 16f); lineTo(35f, 21f); lineTo(40f, 25f); lineTo(33f, 25f) },
                    p(white, Paint.Style.STROKE, 2.6f))
            }
            5 -> {  // hazard: a dark warning triangle
                c.drawPath(Path().apply { moveTo(24f, 10f); lineTo(38f, 35f); lineTo(10f, 35f); close() },
                    p(0xFF1B1B1B.toInt()).apply { pathEffect = android.graphics.CornerPathEffect(2.5f) })
                c.drawLine(24f, 18f, 24f, 27f, p(fill, Paint.Style.STROKE, 3.4f))
                c.drawCircle(24f, 31f, 2f, p(fill))
            }
            6 -> {  // broken down: a car with its bonnet up
                c.drawPath(Path().apply { moveTo(9f, 30f); lineTo(12f, 22f); lineTo(28f, 22f); lineTo(32f, 30f); close() }, p(white))
                c.drawCircle(14f, 31f, 3f, p(white)); c.drawCircle(27f, 31f, 3f, p(white))
                c.drawLine(28f, 22f, 36f, 13f, p(white, Paint.Style.STROKE, 3f))
                c.drawPath(Path().apply { moveTo(34f, 11f); lineTo(39f, 11f); lineTo(39f, 16f) }, p(white, Paint.Style.STROKE, 2.6f))
            }
            7 -> {  // mobile speed camera
                c.drawRoundRect(rect(11f, 17f, 26f, 17f), 4f, 4f, p(white))
                c.drawRoundRect(rect(19f, 12f, 10f, 6f), 2f, 2f, p(white))
                c.drawCircle(24f, 25.5f, 5.5f, p(fill)); c.drawCircle(24f, 25.5f, 2.5f, p(white))
            }
            8 -> {  // traffic jam: three cars side by side
                c.drawRoundRect(rect(8f, 21f, 9f, 12f), 2.5f, 2.5f, p(white))
                c.drawRoundRect(rect(19.5f, 18f, 9f, 15f), 2.5f, 2.5f, p(white))
                c.drawRoundRect(rect(31f, 21f, 9f, 12f), 2.5f, 2.5f, p(white))
            }
            1 -> {  // roadworks: a cone
                c.drawPath(Path().apply { moveTo(24f, 9f); lineTo(32f, 34f); lineTo(16f, 34f); close() }, p(white))
                c.drawLine(19f, 25f, 29f, 25f, p(fill, Paint.Style.STROKE, 3f).apply { strokeCap = Paint.Cap.BUTT })
                c.drawLine(21f, 18f, 27f, 18f, p(fill, Paint.Style.STROKE, 3f).apply { strokeCap = Paint.Cap.BUTT })
                c.drawRoundRect(rect(12f, 34f, 24f, 4f), 2f, 2f, p(white))
            }
            2 -> {  // road closed: a no-entry sign
                c.drawCircle(24f, 24f, 13f, p(white))
                c.drawRoundRect(rect(15f, 21f, 18f, 6f), 2f, 2f, p(fill))
            }
            else -> c.drawCircle(24f, 22.5f, 6f, p(white))
        }
    }
}
