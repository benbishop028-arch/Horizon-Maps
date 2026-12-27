package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** The pictures for your own cameras and speed-check zones: a teal disc with a gold star, so they're never taken for the app's own. */
internal object MyCamArt {
    const val TEAL = 0xFF1FB5A3.toInt()
    const val DARK = 0xFF0F7F74.toInt()

    fun disc(zone: Boolean, n: Int): Bitmap {
        val bmp = Bitmap.createBitmap(n.coerceAtLeast(8), n.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.scale(n / 48f, n / 48f)
        val f = Paint(Paint.ANTI_ALIAS_FLAG); val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = -1 }
        f.color = -1; c.drawCircle(24f, 24f, 23f, f)
        f.color = TEAL; c.drawCircle(24f, 24f, 20.6f, f)
        if (zone) {
            s.strokeWidth = 3.4f; c.drawLine(12f, 17f, 12f, 31f, s); c.drawLine(36f, 17f, 36f, 31f, s)
            s.strokeWidth = 3f; s.strokeCap = Paint.Cap.BUTT; for (x in floatArrayOf(16f, 21.8f, 27.6f)) c.drawLine(x, 24f, x + 4.2f, 24f, s)
        } else {
            f.color = -1
            c.drawRoundRect(RectF(19f, 13.5f, 29f, 19.5f), 2f, 2f, f); c.drawRoundRect(RectF(12f, 17f, 36f, 33f), 3.5f, 3.5f, f)
            f.color = TEAL; c.drawCircle(24f, 25f, 5.2f, f); f.color = -1; c.drawCircle(24f, 25f, 2.6f, f)
        }
        f.color = 0xFF12151D.toInt(); c.drawCircle(38f, 10f, 8.6f, f)
        f.color = 0xFFFFC940.toInt()
        val star = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 6.2 else 2.6; val a = Math.toRadians(-90.0 + i * 36)
            val x = 38f + (r * Math.cos(a)).toFloat(); val y = 10f + (r * Math.sin(a)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close(); c.drawPath(star, f)
        return bmp
    }
}
