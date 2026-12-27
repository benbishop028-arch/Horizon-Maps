package com.headunit.launcher.car

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.headunit.launcher.NavService
import com.headunit.launcher.TurnInfo
import com.headunit.launcher.TurnPicture
import com.headunit.launcher.ui.GlowLanes
import com.headunit.launcher.ui.laneGlowOf
import com.headunit.launcher.ui.laneGround

/**
 * The card on the driver's display: the next turn (arrow, distance, road) with its lanes under it, in the main turn card's colour, and
 * the time left, distance and arrival along the bottom. Plain Android views, the lightest thing to draw beside a second map. Nothing in
 * it is drawn again unless it changes.
 */
internal class ClusterCard(ctx: Context, private val dens: Float) {
    private fun dp(v: Float) = (v * dens).toInt()
    private fun label(ctx: Context, bold: Boolean) = TextView(ctx).apply {
        setTextColor(android.graphics.Color.WHITE)
        if (bold) typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
    }

    // the turn's arrow picture, the same notched arrows as the main screen's turn card, on the card's own colour (it was a plain
    // text arrow on a darker square, GitHub #602)
    private val arrow = ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setColorFilter(android.graphics.Color.WHITE); val p = dp(3f); setPadding(p, p, p, p) }
    private val dist = label(ctx, true)
    private val street = label(ctx, false).apply { alpha = 0.9f }
    private val trip = label(ctx, true).apply { gravity = Gravity.CENTER; setPadding(dp(10f), dp(3f), dp(10f), dp(3f)) }
    private val laneBack = GradientDrawable().apply { cornerRadius = 9f * dens }
    private val lanes = ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER; background = laneBack; visibility = View.GONE }
    private val words = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8f), 0, 0, 0); addView(dist); addView(street) }
    private val turnRow = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6f), dp(6f), dp(12f), dp(6f))
        addView(arrow); addView(words)
    }
    private val turnBox = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        addView(turnRow)
        // (inside the turn card, as on the main screen)
        addView(lanes, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(6f), 0, dp(6f), dp(6f)) })
    }
    val view = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply { cornerRadius = 12f * dens; setColor(0xE610151D.toInt()) }
        clipToOutline = true
        visibility = View.GONE
        addView(turnBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(trip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private var size = 0f
    private var colour = 0
    private var maxW = Int.MAX_VALUE
    private var turnDrawn = ""
    private var lanesDrawn = ""

    /** The writing's size, in dp (the car's settings, Driver's display text size). */
    fun setSize(s: Float) {
        if (s == size) return
        size = s
        val dip = TypedValue.COMPLEX_UNIT_DIP
        dist.setTextSize(dip, s * 1.1f); street.setTextSize(dip, s * 0.8f); trip.setTextSize(dip, s * 0.85f)
        val box = dp(s * 2.5f); arrow.layoutParams = LinearLayout.LayoutParams(box, box)
        turnDrawn = ""; lanesDrawn = ""
        fit()
    }

    fun setColour(c: Int) {
        if (c == colour) return
        colour = c; lanesDrawn = ""
        turnBox.setBackgroundColor(c)
        laneBack.setColor(laneGround(Color(c)).toArgb())
    }

    /** Never wider than the part of the display that shows: a long road name ends in "…". */
    fun setMaxWidth(px: Int) { if (px != maxW) { maxW = px; lanesDrawn = ""; fit() } }
    private fun fit() {
        if (maxW == Int.MAX_VALUE) return
        trip.maxWidth = maxW
        street.maxWidth = (maxW - dp(size * 2.5f) - dp(26f)).coerceAtLeast(dp(60f))
    }

    fun hide() { view.visibility = View.GONE }

    /** [turn] null: only the trip's figures. */
    fun show(turn: TurnInfo?, clockwise: Boolean, left: Boolean, laneStrip: Boolean, distText: String, road: String, tripText: String) {
        turnBox.visibility = if (turn == null) View.GONE else View.VISIBLE
        if (turn != null) {
            // (drawn as on the main screen's turn card, a roundabout with its real way out)
            val shape = TurnPicture.key(turn, clockwise)
            if (shape != turnDrawn) {
                turnDrawn = shape
                val pic = TurnPicture.draw(turn, clockwise, dp(size * 2.5f).coerceIn(48, 260))
                try { if (pic != null) arrow.setImageBitmap(pic) else arrow.setImageResource(NavService.arrowRes(turn.maneuver, left, clockwise)) } catch (e: Exception) { }
            }
            dist.text = distText
            street.text = road; street.visibility = if (road.isBlank()) View.GONE else View.VISIBLE
            val ls = if (laneStrip) turn.lanes?.takeIf { it.lanes.isNotEmpty() } else null
            val want = if (ls == null) "" else turn.maneuver + ls.lanes.joinToString("/") { it.dirs.joinToString(",") + ">" + it.follow }
            if (want != lanesDrawn || ls == null) {
                lanesDrawn = want
                val pic = if (ls == null) null else lanePicture(ls, turn.maneuver)
                lanes.setImageBitmap(pic); lanes.visibility = if (pic == null) View.GONE else View.VISIBLE
            }
        }
        trip.text = tripText
        view.visibility = View.VISIBLE
    }

    private fun lanePicture(ls: com.headunit.launcher.LaneSec, maneuver: String): Bitmap? = try {
        val k = size / 18f; val n = ls.lanes.size
        val room = if (maxW == Int.MAX_VALUE) Int.MAX_VALUE else (maxW - dp(12f)).coerceAtLeast(40)
        val w = dp(44f * k * n + 10f).coerceIn(40, room.coerceAtLeast(41)).coerceAtMost(1600); val h = dp(46f * k).coerceIn(24, 300)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(dens * k * 0.75f), LayoutDirection.Ltr, Canvas(b.asImageBitmap()), Size(w.toFloat(), h.toFloat())) {
            with(GlowLanes(ls, maneuver)) { drawGlow(laneGlowOf(Color(colour)), 1f) }
        }
        b
    } catch (e: Throwable) { null }
}
