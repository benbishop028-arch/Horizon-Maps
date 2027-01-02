package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** The card that stands on another way to go, on the map. */
internal object AltCard {
    /** How big one unit of the drawing comes out, in the app's own units. */
    const val K = 0.92
    /** About how wide (the longest languages) and tall a card is, in units: for keeping cards apart and for taps. */
    const val W = 168f
    const val H = 57f

    /** Where a card can stand: x and y on the screen. */
    class Px(val x: Float, val y: Float)

    /** The screen's edges for a card's point, all in pixels: [clear] is for a card of a given half width and height at a point, whether nothing of the app is over it. */
    class Area(val w: Float, val h: Float, val dp: Float, /** What nothing may cover: the app's cards and your arrow (left, top, right, bottom). */ val taken: List<FloatArray> = emptyList(), val clear: (x: Float, y: Float, half: Float, tall: Float) -> Boolean)

    /**
     * Where each other route's card goes: the number of a point of its line (all close together), or -1 for no card. A little way along
     * its own line and never at the junction, on a part no other route's line shares, and never over another card: one with no such place
     * on the screen isn't shown until there is one. Of the places there are, the best is clear of the app's buttons and cards and off the
     * [route] being driven. [half]: half of each card's width. [before]: where they were, kept while that's as good.
     */
    fun places(lines: List<List<Px>>, route: List<Px>, half: List<Float>, tall: Float, area: Area, before: List<Int> = emptyList()): List<Int> {
        val dp = area.dp; val gap = 4f * dp; val edge = 8f * dp
        val placed = ArrayList<FloatArray>()
        fun hits(l: List<Px>, x0: Float, y0: Float, x1: Float, y1: Float) = l.any { it.x > x0 && it.x < x1 && it.y > y0 && it.y < y1 }
        return lines.mapIndexed { k, l ->
            val hw = half[k]
            if (l.size < 2 || l[0].x < 0 || l[0].x > area.w || l[0].y < 0 || l[0].y > area.h) return@mapIndexed -1
            // how good a place is: 0 best, 9 not one at all
            fun rank(i: Int): Int {
                val p = l[i]; val away = Math.hypot((p.x - l[0].x).toDouble(), (p.y - l[0].y).toDouble()).toFloat()
                if (away < 36f * dp) return 9
                val x0 = p.x - hw; val x1 = p.x + hw; val y0 = p.y - tall
                if (x0 < edge || x1 > area.w - edge || y0 < edge || p.y > area.h - edge) return 9
                if (area.taken.any { o -> x0 < o[2] && x1 > o[0] && y0 < o[3] && p.y > o[1] }) return 9
                if (placed.any { o -> x0 - gap < o[2] && x1 + gap > o[0] && y0 - gap < o[3] && p.y + gap > o[1] }) return 9
                for (j in 0 until k) if (lines[j].any { q -> Math.abs(q.x - p.x) < 18f * dp && Math.abs(q.y - p.y) < 18f * dp }) return 9
                val far = if (away > 200f * dp) 4 else 0
                return far + (if (area.clear(p.x, p.y, hw, tall)) 0 else 2) + (if (hits(route, x0, y0, x1, p.y)) 1 else 0)
            }
            var best = -1; var r = 9
            for (i in 1 until l.size) {
                val x = rank(i)
                if (x < r) { r = x; best = i; if (r == 0) break }
            }
            val was = before.getOrElse(k) { -1 }
            if (best >= 0 && was in 1 until l.size && rank(was) <= r) best = was
            if (best >= 0) placed += floatArrayOf(l[best].x - hw, l[best].y - tall, l[best].x + hw, l[best].y)
            best
        }
    }

    /** How wide a card is, in units. */
    fun width(diff: Int, traffic: Int, bat: Int? = null, eco: Boolean = false): Float {
        val p = Paint().apply { textSize = 14.5f; typeface = android.graphics.Typeface.DEFAULT_BOLD }
        val a = p.measureText(heading(diff)) + (if (eco) LEAF else 0f); p.textSize = 11.5f; p.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        return 41f + maxOf(a, p.measureText(under(traffic, bat))) + 21f
    }

    /** The room the eco route's leaf takes after the heading, in units: the leaf and the gap before it. */
    private const val LEAF = 19f

    // (in the app's language: these were always English, so on a Polish unit the card said "1 min slower, Similar traffic", desko1973, #297)
    private fun heading(diff: Int) = if (diff < 0) L.t("{0} min faster", -diff) else if (diff > 0) L.t("{0} min slower", diff) else L.t("Same time")
    // (an electric car: the battery in place of the traffic, which the minutes have in them already)
    private fun under(traffic: Int, bat: Int?) = if (bat != null) EvText.diff(bat) else when (traffic) { -1 -> L.t("Less traffic"); 1 -> L.t("More traffic"); 0 -> L.t("Similar traffic"); else -> "" }

    /**
     * The card on another route, in the look of the app's own cards: a round badge (green and pointing down for quicker, amber and up
     * for slower, grey for the same), "4 min slower" beside it and how its traffic (or, [bat], its battery use) compares under that. The one tapped once has a
     * yellow edge, as its line. [leaf]: the eco route's, after the heading. [d]: pixels per unit.
     */
    fun draw(d: Float, day: Boolean, diff: Int, traffic: Int, picked: Boolean, bat: Int? = null, leaf: android.graphics.drawable.Drawable? = null): Bitmap {
        val top = heading(diff); val sub = under(traffic, bat)
        fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        val tp = fill(if (day) 0xFF14171C.toInt() else 0xFFF3F5F9.toInt()).apply { textSize = 14.5f * d; typeface = android.graphics.Typeface.DEFAULT_BOLD }
        val sp = fill(when (bat?.compareTo(0) ?: traffic) {
            -1 -> if (day) 0xFF15803D.toInt() else 0xFF5BE38F.toInt()
            1 -> if (day) 0xFFC7362B.toInt() else 0xFFFF8A7E.toInt()
            else -> if (day) 0xFF59616D.toInt() else 0xFFA9B1BF.toInt()
        }).apply { textSize = 11.5f * d; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL) }
        val m = 4f * d; val bh = 42f * d; val tail = 7f * d; val left = 41f * d
        val w = left + maxOf(tp.measureText(top) + (if (leaf != null) LEAF * d else 0f), sp.measureText(sub)) + 13f * d
        val b = Bitmap.createBitmap((w + m * 2).toInt(), (bh + tail + m * 2).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(b); c.translate(m, m)
        val body = Path().apply { addRoundRect(RectF(0f, 0f, w, bh), 15f * d, 15f * d, Path.Direction.CW) }
        val point = Path().apply { moveTo(w / 2f - tail, bh - d); lineTo(w / 2f, bh + tail); lineTo(w / 2f + tail, bh - d); close() }
        val card = Path().apply { op(body, point, Path.Op.UNION) }
        // a soft shadow just under it, in two steps
        for ((dy, sh) in listOf(2.6f to 0x1C000000, 1.3f to 0x30000000)) { c.save(); c.translate(0f, dy * d); c.drawPath(card, fill(sh)); c.restore() }
        c.drawPath(card, fill(if (day) 0xFFFFFFFF.toInt() else 0xFF14171D.toInt()))
        c.drawPath(card, fill(if (picked) 0xFFF0B429.toInt() else if (day) 0x26141A24 else 0x33FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = (if (picked) 2.6f else 1.2f) * d })
        // the badge: two chevrons down (time saved) or up (time added), or an equals sign
        val cx = 21f * d; val cy = bh / 2f
        c.drawCircle(cx, cy, 13f * d, fill(if (diff < 0) 0xFF22A455.toInt() else if (diff > 0) 0xFFF09A1A.toInt() else 0xFF7C8596.toInt()))
        val ink = fill(if (diff > 0) 0xFF1B1405.toInt() else android.graphics.Color.WHITE).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * d; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        for (o in listOf(-3f, 3f)) {
            if (diff == 0) { c.drawLine(cx - 4.5f * d, cy + o * d, cx + 4.5f * d, cy + o * d, ink); continue }
            val s = if (diff < 0) 1f else -1f
            c.drawPath(Path().apply { moveTo(cx - 5f * d, cy + (o - 2.3f * s) * d); lineTo(cx, cy + (o + 2.3f * s) * d); lineTo(cx + 5f * d, cy + (o - 2.3f * s) * d) }, ink)
        }
        val base = (if (sub.isBlank()) 26f else 19f) * d
        c.drawText(top, left, base, tp)
        if (leaf != null) { val x = left + tp.measureText(top) + 4f * d; leaf.setBounds(x.toInt(), (base - 13f * d).toInt(), (x + 15f * d).toInt(), (base + 2f * d).toInt()); leaf.draw(c) }
        if (sub.isNotBlank()) c.drawText(sub, left, 33.5f * d, sp)
        return b
    }
}
