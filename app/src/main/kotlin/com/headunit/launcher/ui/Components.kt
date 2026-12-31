package com.headunit.launcher.ui

import com.headunit.launcher.L

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.clickable
import androidx.compose.ui.composed
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.headunit.launcher.MapBinding
import kotlin.math.cos
import kotlin.math.sin

/** Click with a small press-in scale, so buttons feel responsive. Put it first in the chain to scale the whole button. */
fun Modifier.pressClick(onClick: () -> Unit): Modifier = this.composed {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.93f else 1f, androidx.compose.animation.core.tween(90), label = "press")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    this.graphicsLayer { scaleX = s; scaleY = s }.clickable(interactionSource = src, indication = null, onClick = {
        try { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
        onClick()
    })
}

@Composable
fun VCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val c = LocalVw.current
    Box(
        modifier
            .clip(RoundedCornerShape(32.dp))
            .background(c.panel)
            .border(1.dp, c.line.copy(alpha = 0.07f), RoundedCornerShape(32.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

/** Flat inset tile for rows that sit on a VCard, same as the menu tiles. */
@Composable
fun Modifier.inset(radius: androidx.compose.ui.unit.Dp = 20.dp, tint: Color? = null): Modifier {
    val c = LocalVw.current
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(if (tint != null) tint.copy(alpha = 0.16f) else c.tile)
}

/** Small quiet section label. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val c = LocalVw.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), color = c.sub, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.3.sp, modifier = Modifier.weight(1f, fill = trailing != null))
        if (trailing != null) Text(trailing, color = c.sub, fontSize = 12.sp)
    }
}

/** Dark rounded tile holding a coloured glyph, like the menu tiles. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val c = LocalVw.current
    val wash = if (tint == c.text) c.tile else androidx.compose.ui.graphics.lerp(c.tile, tint, if (c.dark) 0.18f else 0.16f)
    // (the Horizon theme: the same coloured square as the places on the map screen)
    if (c.rich && tint != c.text) Box(modifier) { PlaceBadge(icon, tint, size, size * 0.55f) }
    else Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(wash),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f)) }
}

/** Page title: big headline with an optional subtitle. */
@Composable
fun PageTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    Column(modifier) {
        Text(title, color = c.onBg, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp)
        if (subtitle != null) Text(subtitle, color = c.onBgSub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun RoundBtn(
    icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier,
    active: Boolean = false, size: Dp = 50.dp, tint: Color? = null,
) {
    val c = LocalVw.current
    Box(
        modifier
            .pressClick(onClick)
            .size(size)
            .clip(CircleShape)
            .background(if (active) c.accent else c.surface.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint ?: if (active) Color.White else c.text, modifier = Modifier.size(size * 0.5f))
    }
}

/** Text that rolls vertically to its new value instead of snapping. */
@Composable
fun RollText(
    text: String, color: Color, fontSize: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
) {
    androidx.compose.animation.AnimatedContent(
        targetState = text,
        modifier = modifier.clipToBounds(),
        transitionSpec = {
            (androidx.compose.animation.slideInVertically { it / 2 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(170))) togetherWith
                (androidx.compose.animation.slideOutVertically { -it / 2 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
        },
        label = "roll",
    ) { t -> Text(t, color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
}

/**
 * Example figures for the speedometer in the Settings preview (limit and speed in metres a second, and whether it stands for the car
 * screen), so the preview draws the app's own speedometer, with every speed setting, without a real drive. [onLeft]: it sits on the
 * preview's left side (its limit sign then goes on its right). Null on the real screens.
 */
class SpeedDemo(val limit: Double?, val speed: Double, val car: Boolean, val onLeft: Boolean)
val LocalSpeedDemo = androidx.compose.runtime.staticCompositionLocalOf<SpeedDemo?> { null }

// what the speedometer shows: the example figures in the Settings preview, else the real ones
// (the preview has no next limit, is never over the limit, and its limit is never a guess)
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownLimit(engine: com.headunit.launcher.NavEngine): Double? = LocalSpeedDemo.current.let { if (it != null) it.limit else engine.speedLimit }
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownSpeed(engine: com.headunit.launcher.NavEngine): Double? = LocalSpeedDemo.current.let { if (it != null) it.speed else engine.shownSpeed }
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownNext(engine: com.headunit.launcher.NavEngine): Pair<Double, Double>? = if (LocalSpeedDemo.current != null || !engine.prefs.b(com.headunit.launcher.PreferenceKeys.NEXT_LIMIT_SPEED, true)) null else engine.nextLimit
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownLater(engine: com.headunit.launcher.NavEngine): List<Pair<Double, Double>> = if (LocalSpeedDemo.current != null) emptyList() else engine.laterLimits
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownOver(engine: com.headunit.launcher.NavEngine): Boolean = LocalSpeedDemo.current == null && engine.overLimit
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownEstimated(engine: com.headunit.launcher.NavEngine): Boolean = LocalSpeedDemo.current == null && engine.limitEstimated
@Composable @androidx.compose.runtime.ReadOnlyComposable
fun shownCar(engine: com.headunit.launcher.NavEngine): Boolean = LocalSpeedDemo.current.let { if (it != null) it.car else engine.isCar }

/** Speed colour that warms from white to amber as you near the limit (red once over it); null when there is no reason to tint. */
@Composable
fun speedTint(engine: com.headunit.launcher.NavEngine): Color? {
    if (shownOver(engine)) return Bad
    val lim = shownLimit(engine) ?: return null
    val sp = shownSpeed(engine) ?: return null
    if (shownEstimated(engine) || lim <= 0) return null
    val r = (sp / lim).toFloat()
    if (r < 0.85f) return null
    return androidx.compose.ui.graphics.lerp(LocalVw.current.text, Warn, ((r - 0.85f) / 0.12f).coerceIn(0f, 1f))
}

@Composable
fun Pill(
    text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, selectedColor: Color? = null,
) {
    val c = LocalVw.current
    val sel = selectedColor ?: c.accent
    val bg by androidx.compose.animation.animateColorAsState(if (selected) sel else c.tile, androidx.compose.animation.core.tween(160), label = "pill")
    val fg = if (selected) (if (sel.luminance() > 0.6f) Color(0xFF14171C) else Color.White) else c.text
    Box(
        modifier
            .pressClick(onClick)
            .clip(RoundedCornerShape(50))
            .background(bg)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, letterSpacing = 0.1.sp)
    }
}

@Composable
fun MapHost(map: MapBinding, modifier: Modifier = Modifier, cornerDp: Int = 0, hidden: Boolean = false) {
    val dens by androidx.compose.runtime.rememberUpdatedState(androidx.compose.ui.platform.LocalDensity.current.density)
    val tint = LocalVw.current.mapTint
    // (kept inside its own edges: the arrow picture laid over the map could hang over the top, which showed in the camera strip
    // once Android 15 and newer let the app reach the top of the screen, GitHub)
    Box(modifier.clipToBounds()) {
    AndroidView(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        factory = { ctx ->
            FrameLayout(ctx).apply {
                if (cornerDp > 0) {
                                        outlineProvider = object : android.view.ViewOutlineProvider() {
                        override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, cornerDp * dens)
                        }
                    }
                    clipToOutline = true
                } else {
                    // (square corners: still trimmed to its own edges, so nothing drawn over the map hangs outside it)
                    outlineProvider = android.view.ViewOutlineProvider.BOUNDS
                    clipToOutline = true
                }
                (map.mapView.parent as? ViewGroup)?.removeView(map.mapView)
                addView(map.mapView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                // (hidden: the beam, the 3D locator and the road name go over the map shown in its place instead, see MapLibreEngine)
                if (!hidden) {                // the headlight beam, then the 3D locator, sit just above the map (moved to the car's spot on screen as the camera moves)
                (map.beamView.parent as? ViewGroup)?.removeView(map.beamView)
                addView(map.beamView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                (map.roadView.parent as? ViewGroup)?.removeView(map.roadView)
                addView(map.roadView, FrameLayout.LayoutParams(1, 1))
                (map.locatorView.parent as? ViewGroup)?.removeView(map.locatorView)
                addView(map.locatorView, FrameLayout.LayoutParams(1, 1))
                post { map.placeLocator() }
                }
                // The map is moved between this screen and the small preview in Settings. Now and then the map engine missed the
                // new size while it was being moved and kept drawing at the old one: only the top of the screen showed the map,
                // the rest stayed black until the app was restarted (GitHub). So once the move has settled, and whenever this
                // frame changes size, the map is given its size again: one pixel shorter for a moment, then back.
                val frame = this
                val nudge = Runnable {
                    val mv = map.mapView
                    if (mv.parent !== frame || frame.width < 2 || frame.height < 2) return@Runnable
                    mv.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, frame.height - 1)
                    frame.post {
                        if (mv.parent === frame) mv.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                }
                addOnLayoutChangeListener { _, l, t, r, b, ol, ot, oR, ob ->
                    if (r - l != oR - ol || b - t != ob - ot) { removeCallbacks(nudge); postDelayed(nudge, 350L) }
                }
                addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: android.view.View) { removeCallbacks(nudge); postDelayed(nudge, 350L) }
                    override fun onViewDetachedFromWindow(v: android.view.View) { removeCallbacks(nudge) }
                })
            }
        },
        // (hidden: another map shows in its place. It keeps its size, so the camera it works out still fits the screen, but draws nothing)
        update = { it.invalidateOutline(); it.visibility = if (hidden) android.view.View.INVISIBLE else android.view.View.VISIBLE },
        onRelease = { it.removeAllViews() },
    )
    androidx.compose.runtime.DisposableEffect(hidden) { map.hideDrawing(hidden); onDispose { if (hidden) map.hideDrawing(false) } }
    // colour wash so the map matches the chosen look; touches pass straight through to the map
    if (tint.alpha > 0f && !hidden) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(cornerDp.dp)).background(tint))
    }
}

/** How far round a roundabout's exit is from the road you came in on (0 ahead, 90 right, -90 left), or NaN when unknown. */
fun roundaboutTurn(inBearing: Double, outBearing: Double): Float {
    if (inBearing < 0.0 || outBearing < 0.0) return Float.NaN
    var d = (outBearing - inBearing) % 360.0
    if (d > 180.0) d -= 360.0
    if (d <= -180.0) d += 360.0
    return d.toFloat()
}

/**
 * The roads that really leave a roundabout besides the exit taken, as angles from straight on (0 ahead, 90 right) set to the nearest
 * 45 degrees, for the faded stubs on the turn card. A road's two directions count as one. Null when the route data doesn't know the
 * roundabout, so the card keeps its plain left, ahead and right stubs (desko1973, #613).
 */
fun roundaboutArms(inBearing: Double, outBearing: Double, others: List<Double>): List<Double>? {
    if (inBearing < 0.0 || outBearing < 0.0) return null
    val exit = roundaboutTurn(inBearing, outBearing).toDouble()
    val rel = others.map { b -> var d = (b - inBearing) % 360.0; if (d > 180.0) d -= 360.0; if (d <= -180.0) d += 360.0; d }
        .filter { Math.abs(it) < 160.0 && Math.abs(it - exit) > 20.0 }.sorted()
    val roads = ArrayList<Double>()
    for (a in rel) if (roads.isEmpty() || a - roads.last() > 25.0) roads += a
    return roads.map { (Math.round(it / 45.0) * 45.0).coerceIn(-135.0, 135.0) }.distinct()
}

/** Turn arrow drawn from the manoeuvre name (no image assets needed). */
@Composable
fun ManeuverArrow(
    maneuver: String,
    angle: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    roundaboutExit: Int = 0,
    roundaboutClockwise: Boolean = true,
    /** The real exit direction at a roundabout (degrees, 0 ahead, 90 right), when the route data has it. */
    exitAngle: Float = Float.NaN,
    /** At a roundabout: the exit's number, written large inside a bigger ring (0 = no number, the plain smaller ring). */
    exitNumber: Int = 0,
    /** The junction's other roads (degrees from straight on), drawn faintly; null = not known, so none are drawn. */
    sides: List<Double>? = null,
) {
    Canvas(modifier) { drawManeuver(maneuver, angle, color, roundaboutClockwise, exitAngle, exitNumber, sides) }
}

/**
 * The turn arrow itself, drawn into any canvas: the turn card's (above) and the picture sent to Android Auto (CarNav), so both
 * look the same.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawManeuver(maneuver: String, angle: Float, color: Color, roundaboutClockwise: Boolean,
                                                                exitAngle: Float, exitNumber: Int, sides: List<Double>? = null) {
    val s = size.minDimension / 48f
    val sw = 7f * s
    val u = maneuver.uppercase()
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    if (u.startsWith("ARRIVE")) {
        val flag = Path().apply { moveTo(14 * s, 42 * s); lineTo(14 * s, 6 * s) }
        drawPath(flag, color, style = stroke)
        val f = Path().apply { moveTo(14 * s, 8 * s); lineTo(38 * s, 8 * s); lineTo(32 * s, 16 * s); lineTo(38 * s, 24 * s); lineTo(14 * s, 24 * s); close() }
        drawPath(f, color)
        return
    }
    if (u == "MAKE_UTURN" || u == "ROUNDABOUT_BACK" || u == "LEFT_U_TURN" || u == "RIGHT_U_TURN") {
        // Direction-specific U-turns: the road stem and return curve mirror for left/right manoeuvres. A plain U-turn goes round
        // the way the traffic does: to the right where they drive on the left (India, Britain…), where it was always drawn going
        // round to the left (Srikanth1022v, #474)
        val rightReturn = u == "RIGHT_U_TURN" || (u != "LEFT_U_TURN" && roundaboutClockwise)
        val x = if (rightReturn) 16f else 32f
        val otherX = if (rightReturn) 32f else 16f
        val startAngle = if (rightReturn) 180f else 0f
        val sweep = if (rightReturn) 180f else -180f
        val path = Path().apply {
            moveTo(x * s, 44 * s); lineTo(x * s, 20 * s)
            arcTo(Rect(Offset(16 * s, 8 * s), Size(16 * s, 24 * s)), startAngle, sweep, false)
            lineTo(otherX * s, 30 * s)
        }
        drawPath(path, color, style = stroke)
        val head = Path().apply {
            if (rightReturn) { moveTo(24 * s, 28 * s); lineTo(40 * s, 28 * s); lineTo(32 * s, 40 * s) }
            else { moveTo(8 * s, 28 * s); lineTo(24 * s, 28 * s); lineTo(16 * s, 40 * s) }
            close()
        }
        drawPath(head, color)
        return
    }
    // (the faded parts, the roads you're not taking, are drawn solid into a layer that is then faded as a whole, so where
    // they cross or meet the ring nothing shows darker or lighter: one even colour)
    fun faded(alpha: Float, block: () -> Unit) {
        val pnt = androidx.compose.ui.graphics.Paint().apply { this.alpha = alpha }
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), pnt)
        block()
        drawContext.canvas.restore()
    }
    // the arrowhead: a point with a notch cut into its back, corners slightly rounded
    fun notched(ex: Float, ey: Float, ux: Float, uy: Float, len: Float = 11f, wing: Float = 9.5f) {
        val px = -uy; val py = ux
        val head = Path().apply {
            moveTo((ex + ux * len) * s, (ey + uy * len) * s)
            lineTo((ex + px * wing) * s, (ey + py * wing) * s)
            lineTo((ex + ux * 2.5f) * s, (ey + uy * 2.5f) * s)
            lineTo((ex - px * wing) * s, (ey - py * wing) * s)
            close()
        }
        drawPath(head, color)
        drawPath(head, color, style = Stroke(width = 1.5f * s, join = StrokeJoin.Round))
    }
    if (u.startsWith("ROUNDABOUT")) {
        // The ring with the road you come in on (bottom) and the exit you take, drawn in the direction the real exit
        // points ([exitAngle] from the route's road bearings when known, otherwise the manoeuvre's left/right/ahead).
        // The highlighted arc follows the traffic: clockwise where people keep left (UK), anticlockwise elsewhere.
        // (The exit's number isn't used for the direction: a "2nd exit" can point anywhere, depending on the roundabout.)
        // The other roads (left, ahead, right) show faded, and the exit's number sits in the middle on a half-faded disc
        // (karthikeyansr's redesign, #188)
        val numbered = exitNumber in 1..20
        val cx = 24f; val cy = 23f; val rr = 10.5f
        val ringRect = Rect(Offset((cx - rr) * s, (cy - rr) * s), Size(rr * 2f * s, rr * 2f * s))
        // the exit's real direction, set to the nearest tidy angle (every 45 degrees) and never further back than 135: drawn at its
        // exact angle, an exit just off ahead ran into the faded road beside it, and one far back put the arrow's head over the road
        // you come in on, so neither could be read (karthikeyansr-lgtm #578)
        val raw = if (exitAngle.isFinite()) exitAngle else angle
        val r180 = ((raw % 360f) + 540f) % 360f - 180f
        val turn = (Math.round(r180 / 45f) * 45f).toFloat().coerceIn(-135f, 135f)
        fun wrap(d: Float) = ((d % 360f) + 360f) % 360f
        // screen angle of the exit on the ring (0 = right, 90 = down, where you come in)
        val exitDeg = turn - 90f
        var sweep = if (roundaboutClockwise) wrap(exitDeg - 90f) else -wrap(90f - exitDeg)
        if (kotlin.math.abs(sweep) < 25f) sweep = if (roundaboutClockwise) 335f else -335f // all the way round
        val endDeg = Math.toRadians((90f + sweep).toDouble())
        val dx = kotlin.math.cos(endDeg).toFloat()
        val dy = kotlin.math.sin(endDeg).toFloat()
        faded(0.3f) {
            drawCircle(color, rr * s, p(cx, cy), style = Stroke(width = 5f * s))
            // (the roundabout's real roads when the route data has them, otherwise left, ahead and right)
            for (g in (if (sides != null) sides.map { it.toFloat() } else listOf(-90f, 0f, 90f))) {
                // (not where the exit taken already is)
                val diff = kotlin.math.abs(((g - turn + 540f) % 360f) - 180f)
                if (diff < 35f) continue
                val gd = Math.toRadians((g - 90f).toDouble())
                val gx = kotlin.math.cos(gd).toFloat(); val gy = kotlin.math.sin(gd).toFloat()
                drawLine(color, p(cx + gx * rr, cy + gy * rr), p(cx + gx * (rr + 10f), cy + gy * (rr + 10f)), 6f * s, StrokeCap.Round)
            }
        }
        val drive = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, p(24f, 46f), p(24f, cy + rr), sw, StrokeCap.Round)
        drawArc(color, 90f, sweep, false, ringRect.topLeft, ringRect.size, style = drive)
        // (the head sits out on a short stem, a little slimmer than a turn's: right against the ring, the back of it ran into the
        // ring's bright and faded parts and it no longer read as an arrow)
        val ex = cx + dx * (rr + 3.6f); val ey = cy + dy * (rr + 3.6f)
        drawLine(color, p(cx + dx * rr, cy + dy * rr), p(ex, ey), sw, StrokeCap.Round)
        notched(ex, ey, dx, dy, len = 9f, wing = 7.5f)
        if (numbered) {
            // the number knocked out of the disc, so it shows in the turn card's own colour whatever the theme; centred on the
            // digits themselves (centring on the font's full height left it sitting high)
            drawContext.canvas.saveLayer(Rect(Offset.Zero, size), androidx.compose.ui.graphics.Paint())
            drawCircle(color.copy(alpha = color.alpha * 0.65f), 6f * s, p(cx, cy))
            drawContext.canvas.nativeCanvas.apply {
                val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = (if (exitNumber >= 10) 7f else 9f) * s
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)
                }
                val t = exitNumber.toString()
                val b = android.graphics.Rect()
                tp.getTextBounds(t, 0, t.length, b)
                drawText(t, cx * s, cy * s - (b.top + b.bottom) / 2f, tp)
            }
            drawContext.canvas.restore()
        }
        return
    }
    // an ordinary turn: the road you leave faded behind it (straight on, or the other branch at a fork), then the arrow,
    // which bends in a curve rather than a sharp corner, with a notched head
    val back = !(u.startsWith("KEEP_") || u.contains("FORK")) && kotlin.math.abs(angle) > 110f
    val r = Math.toRadians((if (back) (if (angle > 0f) 130f else -130f) else angle).toDouble())
    val ux = sin(r).toFloat(); val uy = -cos(r).toFloat()
    val by = 30f
    val keep = u.startsWith("KEEP_") || u.contains("FORK")
    // (a sharp turn points back down beside its own stem: from the usual turn point its head landed on the stem and the two ran into
    // one blot, so it turns higher up, with a longer arm, and the stem moves over to make room)
    val jx = if (back) (if (angle > 0f) 14f else 34f) else 24f
    val jy = if (back) 15f else by
    val arm = if (back) 21f else 11f
    // The faint roads: at a fork, the branch not taken; at any other turn, only the roads that really meet the junction (from the
    // route data), so a T-junction has no road straight on (mjdshibly #237). Not known: none, rather than a guess.
    // The arrow itself is drawn at a set angle for its kind of turn (a right turn straight across, 90 degrees), but the roads come
    // at their real angles, so a road at 70 degrees sat oddly against it. They're set to the nearest tidy angle (every 45 degrees),
    // kept on the side they really are (left or right of straight on), and dropped where they'd sit on the arrow or behind you
    val realSides = if (keep) emptyList() else sides.orEmpty().mapNotNull { d ->
        if (kotlin.math.abs(d) >= 160.0) return@mapNotNull null
        var q = Math.round(d / 45.0) * 45.0
        if (q == 0.0 && kotlin.math.abs(d) > 15.0) q = if (d < 0) -45.0 else 45.0
        q = q.coerceIn(-135.0, 135.0)
        if (kotlin.math.abs(((q - angle + 540.0) % 360.0) - 180.0) < 40.0) null else q
    }.distinct()
    if (keep || realSides.isNotEmpty()) faded(0.25f) {
        for (d in realSides) {
            val a = Math.toRadians(d)
            val sx = sin(a).toFloat(); val sy = -cos(a).toFloat()
            // (from the turn point outwards, about as long as the arrow's own arm)
            val far = if (back) 10f else 21f
            drawLine(color, p(jx, jy), p(jx + sx * far, jy + sy * far), sw, StrokeCap.Round)
        }
        if (keep) {
            val o = Math.toRadians((if (angle < 0f) 30.0 else -30.0))
            val ox = sin(o).toFloat(); val oy = -cos(o).toFloat()
            drawPath(Path().apply {
                moveTo(24 * s, 46 * s); lineTo(24 * s, (by + 4f) * s)
                quadraticTo(24 * s, by * s, (24f + ox * 4f) * s, (by + oy * 4f) * s)
                lineTo((24f + ox * 13f) * s, (by + oy * 13f) * s)
            }, color, style = stroke)
        }
    }
    val ex = jx + ux * arm; val ey = jy + uy * arm
    val shaft = Path().apply {
        moveTo(jx * s, 45 * s)
        if (kotlin.math.abs(angle) < 1f) lineTo(jx * s, ey * s)
        else {
            lineTo(jx * s, (jy + 4f) * s)
            quadraticTo(jx * s, jy * s, (jx + ux * 4f) * s, (jy + uy * 4f) * s)
            lineTo(ex * s, ey * s)
        }
    }
    drawPath(shaft, color, style = stroke)
    if (back) notched(ex, ey, ux, uy, wing = 8.5f) else notched(ex, ey, ux, uy)
}

/** Returns a function that opens the system speech recogniser and passes back the first result. */
@Composable
fun rememberVoiceInput(prompt: String, onResult: (String) -> Unit): () -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val latest = androidx.compose.runtime.rememberUpdatedState(onResult)
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { r ->
        val text = r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (r.resultCode == android.app.Activity.RESULT_OK && !text.isNullOrBlank()) latest.value(text)
    }
    return {
        try {
            launcher.launch(
                android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    // (listens in the app's language, so a Dutch, German, French or Spanish command is heard right)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, L.locale.toLanguageTag())
                    .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, prompt),
            )
        } catch (e: Exception) {
            android.widget.Toast.makeText(ctx, L.t("No voice recognition app found on this device"), android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

/** The shared floating-card look: soft shadow, solid surface and a hairline outline. */
@Composable
fun Modifier.floating(radius: Dp = 24.dp): Modifier {
    val c = LocalVw.current
    val shape = if (c.dock && radius < 40.dp) RoundedCornerShape(30.dp) else RoundedCornerShape(radius)
    // (the Horizon theme: flat, with a soft shadow and no outline, as every card on the map)
    if (c.rich || c.dock) return this.panel(if (c.dock) 10.dp else 6.dp, shape, c.surface)
    return (if (c.surface.alpha >= 0.99f) this.shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f)) else this).clip(shape).background(c.surface).border(1.dp, if (c.surface.alpha < 0.9f) c.line else c.line.copy(alpha = 0.07f), shape)
}

/**
 * A looping 0..1 value that only exists while [active]. Running infinite animations keep the screen redrawing 60 times a second,
 * so they are switched on only when something is actually pulsing.
 */
@Composable
fun rememberPulse(active: Boolean, ms: Int, from: Float = 0f, to: Float = 1f): androidx.compose.runtime.State<Float> {
    if (!active) return androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(from) }
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    return t.animateFloat(
        from, to,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(ms, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "pulseV",
    )
}

/** Themed on/off switch: accent track when on, quiet outline when off. */
@Composable
fun Switch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalVw.current
    androidx.compose.material3.Switch(
        checked = checked, onCheckedChange = onChange,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = c.accent, checkedBorderColor = c.accent,
            uncheckedThumbColor = c.sub, uncheckedTrackColor = c.tile, uncheckedBorderColor = c.line,
        ),
    )
}

/**
 * Small text that is never drawn smaller than 11 sp as the user sees it ([ScreenFit.legibleSp]): the app draws everything at 85% of
 * Android's size or less, so a 12 sp label came out near 10 sp, and about 9 sp on a small phone. For the trip sheet's labels; not for
 * the car screen, whose units are its own.
 */
@androidx.compose.runtime.Composable
internal fun legible(sp: Float): androidx.compose.ui.unit.TextUnit {
    val d = androidx.compose.ui.platform.LocalDensity.current
    val sys = android.content.res.Resources.getSystem().displayMetrics.density
    return com.headunit.launcher.ScreenFit.legibleSp(sp, d.density, sys).sp
}

/** Whether [t] was broken in the middle of a word ("Roadwork|s"). Scripts that break anywhere, such as Chinese or Thai, never count. */
internal fun brokenWord(text: String, lineEnds: List<Int>): Boolean =
    lineEnds.any { e -> e in 1 until text.length && text[e - 1].isLetter() && text[e].isLetter() && text[e - 1].code < 0x0E00 && text[e].code < 0x0E00 }

/** Text for a narrow place, such as a tile: drawn a little smaller, down to about 60%, when a word would be split or the end cut off. */
@androidx.compose.runtime.Composable
internal fun FitText(text: String, color: Color, sp: Float, modifier: Modifier = Modifier, lines: Int = 1, weight: androidx.compose.ui.text.font.FontWeight? = null, center: Boolean = true) {
    val font = androidx.compose.ui.platform.LocalDensity.current.fontScale
    var k by androidx.compose.runtime.remember(text, font) { androidx.compose.runtime.mutableFloatStateOf(1f) }
    androidx.compose.material3.Text(text, color = color, fontSize = (sp * k).sp, lineHeight = (sp * k * 1.18f).sp, fontWeight = weight, maxLines = lines, softWrap = lines > 1,
        textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else null, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = modifier,
        onTextLayout = { r -> if (k > 0.65f && (r.hasVisualOverflow || r.lineCount > 1 && brokenWord(text, (0 until r.lineCount - 1).map { r.getLineEnd(it) }))) k -= 0.07f })
}
