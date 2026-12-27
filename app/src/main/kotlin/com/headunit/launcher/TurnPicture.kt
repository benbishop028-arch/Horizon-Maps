package com.headunit.launcher

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.headunit.launcher.ui.drawManeuver
import com.headunit.launcher.ui.roundaboutArms
import com.headunit.launcher.ui.roundaboutTurn

/**
 * The turn card's arrow as a picture, for the places that can't draw it themselves (Android Auto's own cards, the driver's display and
 * the notification), so a roundabout shows its real way out everywhere. It used to be one plain roundabout for every exit there.
 */
internal object TurnPicture {
    private fun isRoundabout(t: TurnInfo) = t.maneuver.startsWith("ROUNDABOUT", true)

    /** What the picture depends on: the same key, the same picture. */
    fun key(t: TurnInfo, clockwise: Boolean): String {
        val rb = isRoundabout(t)
        val ea = if (rb) roundaboutTurn(t.rbIn, t.rbOut) else Float.NaN
        val sides = if (rb) roundaboutArms(t.rbIn, t.rbOut, t.rbExits) else t.sides
        return "${t.maneuver.uppercase()}|${if (rb) t.exit else 0}|${if (ea.isNaN()) "-" else Math.round(ea / 5f).toString()}|$clockwise|" +
            "${sides?.joinToString(",") { Math.round(it / 10.0).toString() }}"
    }

    /** The arrow in white, [px] pixels square; null if it can't be drawn. */
    fun draw(t: TurnInfo, clockwise: Boolean, px: Int): Bitmap? = try {
        val rb = isRoundabout(t)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp.asImageBitmap()), Size(px.toFloat(), px.toFloat())) {
            drawManeuver(t.maneuver, Geo.maneuverAngle(t.maneuver), Color.White, clockwise, if (rb) roundaboutTurn(t.rbIn, t.rbOut) else Float.NaN,
                if (rb) t.exit else 0, if (rb) roundaboutArms(t.rbIn, t.rbOut, t.rbExits) else t.sides)
        }
        bmp
    } catch (e: Throwable) { null }
}
