package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.DisplayMetrics

/** The numbered pins of a list of places (fuel, food, gyms...): the number inside, as in the list; the one picked is green and bigger. */
object ListPin {
    const val PICKED = 0xFF0F7662.toInt()
    private const val PLAIN = 0xFF2F6FED.toInt()

    /** How far the middle of the pin's head is above the place, in dp. */
    fun head(selected: Boolean): Float = (radius(selected) + EDGE) * 1.25f
    private const val EDGE = 3f
    private fun radius(selected: Boolean) = if (selected) 21f else 16f

    /** The picture's middle is the place itself: the pin's point. */
    fun draw(label: String, selected: Boolean, dm: DisplayMetrics): Bitmap {
        val d = dm.density
        val r = radius(selected) * d; val edge = EDGE * d
        val w = (2 * (r + edge) + 4 * d).toInt(); val h = (2 * (r + edge) * 2.25f + 4 * d).toInt()
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        b.density = dm.densityDpi
        val cv = Canvas(b); val cx = w / 2f; val cy = h / 2f; val top = cy - (r + edge) * 1.25f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(90, 0, 0, 0)
        cv.drawOval(RectF(cx - r * 0.55f, cy - r * 0.16f, cx + r * 0.55f, cy + r * 0.2f), p)
        fun shape(g: Float, color: Int) {
            p.color = color
            // (the sides run straight from the round head to the point, so the white edge is as thick all the way down)
            val k = r + g
            cv.drawCircle(cx, top, k, p)
            cv.drawPath(Path().apply { moveTo(cx - k * 0.6f, top + k * 0.8f); lineTo(cx + k * 0.6f, top + k * 0.8f); lineTo(cx, top + k * 1.25f); close() }, p)
        }
        shape(edge, Color.WHITE)
        shape(0f, if (selected) PICKED else PLAIN)
        p.color = Color.WHITE; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER; p.textSize = (if (selected) 19f else 15f) * d
        cv.drawText(label, cx, top - (p.ascent() + p.descent()) / 2f, p)
        return b
    }
}
