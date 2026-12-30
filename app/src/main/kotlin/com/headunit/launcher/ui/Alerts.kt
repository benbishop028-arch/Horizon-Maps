package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CarCrash
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AlertInfo
import com.headunit.launcher.NavEngine

/** Deeper than the app's blue, so white on it reads in sunlight. */
private val BorderBlue = Color(0xFF1D5FD1)

internal fun alertColor(kind: String): Color = when (kind) {
    "camera", "limit", "avg", "wrongway" -> Bad
    "mycam" -> Color(com.headunit.launcher.MyCamArt.DARK)
    "plan" -> NavBlue
    "border" -> BorderBlue
    "rain" -> NavBlue
    "zone" -> Good
    "bend", "bend-l" -> Color(0xFFFACC15)
    else -> Warn
}

private fun alertLabel(kind: String): String = when (kind) {
    "camera", "mycam" -> L.t("SPEED CAMERA")
    "limit" -> L.t("SPEED LIMIT")
    "incident" -> L.t("HAZARD AHEAD")
    "jam" -> L.t("Traffic jam").uppercase(L.locale)
    "rain" -> L.t("Weather").uppercase(L.locale)
    "break" -> L.t("TAKE A BREAK")
    "avg" -> L.t("AVERAGE SPEED CHECK")
    "bump" -> L.t("SPEED BUMP")
    "rail" -> L.t("LEVEL CROSSING")
    "ford" -> L.t("Ford").uppercase(L.locale)
    "school" -> L.t("School").uppercase(L.locale)
    "zone" -> L.t("CLEAN AIR ZONE")
    "report" -> L.t("REPORTED AHEAD")
    "wrongway" -> L.t("WRONG WAY")
    "plan" -> L.t("PLANNED TRIP")
    "bend", "bend-l" -> L.t("SHARP BEND")
    else -> L.t("Alert").uppercase(L.locale)
}

private fun alertIcon(a: AlertInfo): ImageVector {
    val t = a.text.lowercase()
    return when (a.kind) {
        "camera" -> Icons.Rounded.CameraAlt
        "jam" -> Icons.Rounded.Traffic
        "incident" -> when {
            t.contains("work") -> Icons.Rounded.Construction
            t.contains("accident") || t.contains("crash") || t.contains("collision") -> Icons.Rounded.CarCrash
            else -> Icons.Rounded.PriorityHigh
        }
        "rain" -> if (t.startsWith("snow")) Icons.Rounded.AcUnit else Icons.Rounded.WaterDrop
        "break" -> Icons.Rounded.Coffee
        "avg" -> Icons.Rounded.Speed
        "bump" -> Icons.Rounded.Warning
        "school" -> Icons.Rounded.School
        "zone" -> Icons.Rounded.Eco
        "plan" -> Icons.Rounded.Schedule
        "report" -> if (t.startsWith("accident")) Icons.Rounded.CarCrash else if (t.startsWith("police")) Icons.Rounded.LocalPolice else Icons.Rounded.PriorityHigh
        else -> Icons.Rounded.Notifications
    }
}

/** The picture beside the note about the weather ([NavEngine.adviceKind]). */
internal fun adviceIcon(kind: String): ImageVector = when (kind) {
    "fog" -> Icons.Rounded.Cloud
    "storm" -> Icons.Rounded.Thunderstorm
    "ice", "snow" -> Icons.Rounded.AcUnit
    else -> Icons.Rounded.WaterDrop
}

/** A road-sign style badge for an alert: speed-limit roundel, warning triangle, or a coloured disc. */
@Composable
fun AlertSign(a: AlertInfo, size: Dp, onStrip: Boolean = false) {
    val col = alertColor(a.kind)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        when (a.kind) {
            // (a new state or country: its letters, or a flag where it has none)
            "border" -> Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                if (a.code.isNotEmpty()) Text(a.code, color = BorderBlue, fontSize = (size.value * (if (a.code.length >= 3) 0.32f else 0.42f)).sp, fontWeight = FontWeight.Black, maxLines = 1)
                else Icon(Icons.Rounded.Flag, null, tint = BorderBlue, modifier = Modifier.size(size * 0.62f))
            }
            "limit" -> {
                val n = Regex("\\d+").find(a.text)?.value ?: ""
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.White).border(size * 0.09f, Bad, CircleShape), contentAlignment = Alignment.Center) {
                    Text(n, color = Color.Black, fontSize = (size.value * (if (n.length >= 3) 0.30f else 0.40f)).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            "stop" -> {
                // a red octagon with a white rim and STOP across it
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    // (the canvas's own size: the badge's [size] parameter has the same name)
                    val cx = this.size.width / 2f; val cy = this.size.height / 2f
                    fun oct(r: Float) = androidx.compose.ui.graphics.Path().apply {
                        for (i in 0 until 8) {
                            val a = Math.toRadians(22.5 + 45.0 * i)
                            val x = cx + r * Math.cos(a).toFloat(); val y = cy + r * Math.sin(a).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    val r = this.size.minDimension / 2f
                    drawPath(oct(r), Color.White)
                    drawPath(oct(r * 0.86f), Color(0xFFC8102E))
                }
                Text("STOP", color = Color.White, fontSize = (size.value * 0.26f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            "bend", "bend-l" -> {
                // the chevron sign: yellow, with a black chevron pointing the way the road bends
                val right = a.kind == "bend"
                Canvas(Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    drawRoundRect(Color(0xFFFACC15), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.14f))
                    val p = Path().apply {
                        if (right) { moveTo(w * 0.36f, h * 0.24f); lineTo(w * 0.64f, h * 0.5f); lineTo(w * 0.36f, h * 0.76f) }
                        else { moveTo(w * 0.64f, h * 0.24f); lineTo(w * 0.36f, h * 0.5f); lineTo(w * 0.64f, h * 0.76f) }
                    }
                    drawPath(p, Color.Black, style = Stroke(w * 0.13f, join = StrokeJoin.Miter))
                }
            }
            "wrongway" -> {
                // the no-entry sign
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Bad).border(size * 0.05f, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = size * 0.62f, height = size * 0.16f).background(Color.White))
                }
            }
            // UK warning signs drawn in full: a level crossing (gate) and a ford (water)
            "rail", "ford" -> {
                val rail = a.kind == "rail"
                Canvas(Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val p = Path().apply { moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.95f, h * 0.90f); lineTo(w * 0.05f, h * 0.90f); close() }
                    drawPath(p, Color.White)
                    drawPath(p, Bad, style = Stroke(w * 0.09f, join = StrokeJoin.Round))
                    val sw = w * 0.055f
                    if (rail) {
                        // a gate: two posts and a bar across, with a rail along the bottom
                        drawLine(Color.Black, Offset(w * 0.30f, h * 0.76f), Offset(w * 0.70f, h * 0.76f), sw)
                        drawLine(Color.Black, Offset(w * 0.34f, h * 0.76f), Offset(w * 0.34f, h * 0.52f), sw)
                        drawLine(Color.Black, Offset(w * 0.66f, h * 0.76f), Offset(w * 0.66f, h * 0.52f), sw)
                        drawLine(Color.Black, Offset(w * 0.30f, h * 0.56f), Offset(w * 0.70f, h * 0.56f), sw)
                    } else {
                        // two rows of waves
                        for (row in 0..1) {
                            val y = h * (0.62f + row * 0.13f)
                            val wave = Path().apply {
                                moveTo(w * 0.26f, y)
                                var x = w * 0.26f
                                while (x < w * 0.72f) { quadraticTo(x + w * 0.06f, y - h * 0.07f, x + w * 0.12f, y); x += w * 0.12f }
                            }
                            drawPath(wave, Color.Black, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        }
                    }
                }
            }
            // the school sign (two children) and the speed-bump sign (a hump), drawn in full like the level crossing (#621)
            "school", "bump" -> {
                val school = a.kind == "school"
                Canvas(Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val p = Path().apply { moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.95f, h * 0.90f); lineTo(w * 0.05f, h * 0.90f); close() }
                    drawPath(p, Color.White)
                    drawPath(p, Bad, style = Stroke(w * 0.09f, join = StrokeJoin.Round))
                    val sw = w * 0.06f
                    if (school) {
                        // a grown-up and a child, holding hands
                        drawCircle(Color.Black, w * 0.055f, Offset(w * 0.40f, h * 0.45f))
                        drawLine(Color.Black, Offset(w * 0.40f, h * 0.53f), Offset(w * 0.40f, h * 0.80f), sw)
                        drawCircle(Color.Black, w * 0.045f, Offset(w * 0.60f, h * 0.55f))
                        drawLine(Color.Black, Offset(w * 0.60f, h * 0.62f), Offset(w * 0.60f, h * 0.80f), sw)
                        drawLine(Color.Black, Offset(w * 0.40f, h * 0.64f), Offset(w * 0.60f, h * 0.67f), sw * 0.7f)
                    } else {
                        val hump = Path().apply { moveTo(w * 0.24f, h * 0.80f); quadraticTo(w * 0.5f, h * 0.44f, w * 0.76f, h * 0.80f); close() }
                        drawPath(hump, Color.Black)
                    }
                }
            }
            "mycam" -> androidx.compose.foundation.Image(androidx.compose.runtime.remember(a.text) {
                com.headunit.launcher.MyCamArt.disc(a.text == L.t("Your speed-check zone"), 120).asImageBitmap() }, null, Modifier.fillMaxSize())
            "camera", "incident", "jam", "report", "avg" -> {
                Canvas(Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val p = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        lineTo(w * 0.95f, h * 0.90f)
                        lineTo(w * 0.05f, h * 0.90f)
                        close()
                    }
                    drawPath(p, Color.White)
                    drawPath(p, Bad, style = Stroke(w * 0.09f, join = StrokeJoin.Round))
                }
                Icon(alertIcon(a), null, tint = Color.Black, modifier = Modifier.size(size * 0.40f).offset(y = size * 0.10f))
            }
            else -> {
                // ([onStrip]: on a strip of the warning's own colour, where a picture in that colour couldn't be seen)
                Box(Modifier.fillMaxSize().clip(CircleShape).background(if (onStrip) Color(0xFF14161D) else col.copy(alpha = 0.18f)).border(2.dp, if (onStrip) Color(0xFF14161D) else col, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(alertIcon(a), null, tint = col, modifier = Modifier.size(size * 0.54f))
                }
            }
        }
    }
}

/** Large alert banner with a road-sign badge and a countdown bar. */
@Composable
fun AlertBanner(a: AlertInfo, modifier: Modifier = Modifier, compact: Boolean = false, car: Boolean = false, onVote: ((String, Boolean) -> Unit)? = null, dist: String = "") {
    val col = alertColor(a.kind)
    val prog = remember(a) { Animatable(1f) }
    LaunchedEffect(a) { prog.animateTo(0f, tween(a.ms.toInt().coerceAtLeast(500), easing = LinearEasing)) }
    val dock = LocalVw.current.dock
    val shape = RoundedCornerShape(if (compact) 18.dp else if (dock) 30.dp else 24.dp)
    Column(
        modifier.widthIn(max = if (compact) 330.dp else 420.dp).width(IntrinsicSize.Max).shadow(if (compact) 8.dp else 14.dp, shape).clip(shape)
            .background(if (dock) Color(0xFF14161D) else Color(0xF2121922)).then(if (dock) Modifier else Modifier.border(if (compact) 1.dp else 1.5.dp, col.copy(alpha = 0.7f), shape)),
    ) {
        Row(Modifier.padding(start = if (compact) 8.dp else 12.dp, end = if (compact) 12.dp else 18.dp,
            top = if (compact) 6.dp else 10.dp, bottom = if (compact) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
            AlertSign(a, if (compact) 36.dp else 54.dp)
            Column(Modifier.padding(start = if (compact) 8.dp else 12.dp)) {
                if (a.kind != "border") Text(alertLabel(a.kind), color = col, fontSize = if (compact) 9.sp else 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, maxLines = 1)
                Text(a.text, color = Color.White, fontSize = if (compact) 14.sp else 18.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis, lineHeight = if (compact) 17.sp else 22.sp)
                if (dist.isNotEmpty()) Text(dist, color = col, fontSize = if (compact) 13.sp else 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (a.sub.isNotBlank()) Text(a.sub, color = Color(0xFF9FB0C2), fontSize = if (compact) 11.sp else 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // another driver's report: big Still there / Gone buttons, easy to hit on a head unit (64 dp; 56 on Android Auto)
        if (a.voteId.isNotBlank() && onVote != null) VoteButtons(a.voteId, car, onVote)
        Box(Modifier.fillMaxWidth().height(if (compact) 3.dp else 4.dp).background(Color.White.copy(alpha = 0.08f))) {
            Box(Modifier.fillMaxWidth(prog.value).fillMaxHeight().background(col))
        }
    }
}

/**
 * Compact hazard pill for hazards ahead on the map: the road sign and the distance side by side, in the map cards' own day / night
 * colours. Kept small and low so it never runs into the cards above it (the parking card used to slide under the old tall badge).
 */
@Composable
fun HazardBadge(kind: String, label: String, dist: String) {
    val c = navVw(LocalVw.current)
    val shape = RoundedCornerShape(50)
    // (room round the sign, so the triangle's corners never crowd the pill's rounded ends)
    Row(Modifier.panel(6.dp, shape, c.surface).border(1.dp, c.line, shape).padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AlertSign(AlertInfo(kind, label), 24.dp)
        Text(dist, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
    }
}

/** UK-style speed limit roundel for the current road; pulses when the limit changes and tints when you're over it. */
@Composable
fun SpeedLimitSign(engine: NavEngine, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val l = shownLimit(engine) ?: return
    val k = if (engine.imperial) 2.23694 else 3.6
    val n = (Math.round(l * k / 5.0) * 5).toInt()
    // (the Settings preview's example sign never pulses or flashes)
    val demo = LocalSpeedDemo.current != null
    val pulsing = engine.limitPulse && !demo
    val pulse by rememberPulse(pulsing, 450, 1f, 1.18f)
    val sc = if (pulsing) pulse else 1f
    val over = shownOver(engine)
    val est = shownEstimated(engine)
    val board = engine.limitSignStyle
    // flashing while you're over by more than the margin set in Settings › Alerts (desko1973 #323); read while drawing, so the
    // flash repaints the sign without recomposing it
    val flash = rememberPulse(engine.flashOver && !demo, 420, 1f, 0.25f)
    val fm = modifier.graphicsLayer { alpha = flash.value }
    if (board != "round") { LimitBoard(n, board == "ca", over, est, size, sc, fm, onClick); return }
    Roundel(n, size, over, est, fm.graphicsLayer { scaleX = sc; scaleY = sc }, onClick)
}

/**
 * Any speed limit as a sign that looks like the main one: the roundel, or the white board in the US and Canada ([board] is
 * NavEngine.limitSignStyle). Used for the next limit ahead too, so it matches the sign it's next to.
 */
@Composable
fun LimitSignFace(n: Int, board: String, size: Dp, modifier: Modifier = Modifier) {
    if (board != "round") LimitBoard(n, board == "ca", false, false, size, 1f, modifier, null)
    else Roundel(n, size, false, false, modifier, null)
}

@Composable
private fun Roundel(n: Int, size: Dp, over: Boolean, estimated: Boolean, modifier: Modifier, onClick: (() -> Unit)?) {
    Box(
        modifier.graphicsLayer { alpha = if (estimated) 0.62f else 1f }.size(size).shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // a real-looking roundel: a slightly domed white face, a thick red ring that's lighter at the top and deeper at the bottom,
        // a thin dark rim round the outside and a fine shine across the top
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val ctr = center
            drawCircle(Color(0xFF7A0A14), r, ctr)
            drawCircle(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFF5A5F), Color(0xFFE0142B), Color(0xFFB30C1F)), startY = ctr.y - r, endY = ctr.y + r), r * 0.965f, ctr)
            val face = r * 0.74f
            drawCircle(Color(0x33000000), face + r * 0.03f, ctr)
            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(if (over) Color(0xFFFFE3E3) else Color.White, if (over) Color(0xFFFFC2C2) else Color(0xFFF1F1F3), if (over) Color(0xFFF3AFAF) else Color(0xFFE1E2E6)),
                center = Offset(ctr.x - face * 0.25f, ctr.y - face * 0.35f), radius = face * 1.5f,
            ), face, ctr)
            drawArc(Color.White.copy(alpha = 0.35f), 200f, 140f, false, topLeft = Offset(ctr.x - r * 0.88f, ctr.y - r * 0.88f),
                size = androidx.compose.ui.geometry.Size(r * 1.76f, r * 1.76f), style = Stroke(width = r * 0.05f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        // the number, drawn centred on the digits themselves: as text it sat a little high, as the line's space includes room
        // below the digits for letters like g and y (karthikeyansr, #188). Sized from the sign, not the text-size setting.
        val ink = if (estimated) 0xFF4A4A4A.toInt() else 0xFF111111.toInt()
        Canvas(Modifier.fillMaxSize()) {
            drawContext.canvas.nativeCanvas.apply {
                val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = this@Canvas.size.minDimension * (if (n >= 100) 0.31f else 0.39f)
                    typeface = if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, 900, false)
                        else android.graphics.Typeface.DEFAULT_BOLD
                    letterSpacing = -0.03f
                    setShadowLayer(2f, 0f, 1.5f, 0x33000000)
                }
                val t = n.toString()
                val b = android.graphics.Rect()
                tp.getTextBounds(t, 0, t.length, b)
                drawText(t, center.x, center.y - (b.top + b.bottom) / 2f, tp)
            }
        }
    }
}

/**
 * The North American speed limit sign: a white upright board with a black border, "SPEED LIMIT" (US) or "MAXIMUM" (Canada)
 * across the top and the number large below. It turns pink when you're over, like the roundel.
 */
@Composable
private fun LimitBoard(n: Int, canada: Boolean, over: Boolean, estimated: Boolean, size: Dp, sc: Float, modifier: Modifier, onClick: (() -> Unit)?) {
    val w = size * 0.8f
    val shape = RoundedCornerShape(size * 0.1f)
    Box(
        modifier.graphicsLayer { scaleX = sc; scaleY = sc; alpha = if (estimated) 0.62f else 1f }.size(w, size).shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
            .clip(shape).background(Color(0xFF151515)).padding(size * 0.035f).clip(RoundedCornerShape(size * 0.075f))
            .background(if (over) Color(0xFFFFD6D6) else Color.White).padding(size * 0.03f).border(size * 0.022f, Color(0xFF151515), RoundedCornerShape(size * 0.055f))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // (text sized from the sign itself, ignoring the screen's text-size setting: on the car screen a larger text size made the
        // words overflow the board and squashed it; no extra space above and below the letters either)
        val dens = androidx.compose.ui.platform.LocalDensity.current
        fun sz(f: Float) = with(dens) { (size * f).toSp() }
        val tight = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both))
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            val head = sz(0.12f)
            if (canada) Text("MAXIMUM", color = Color(0xFF151515), fontSize = sz(0.105f), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, lineHeight = head, style = tight)
            else {
                Text("SPEED", color = Color(0xFF151515), fontSize = head, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, lineHeight = head, style = tight)
                Text("LIMIT", color = Color(0xFF151515), fontSize = head, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, lineHeight = head, style = tight)
            }
            Text("$n", color = if (estimated) Color(0xFF4A4A4A) else Color(0xFF111111), fontSize = sz(if (n >= 100) 0.3f else 0.38f),
                fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, lineHeight = sz(0.4f), style = tight)
        }
    }
}

/** The two buttons on another driver's report: Still there (green) and Gone. */
@Composable
internal fun VoteButtons(id: String, car: Boolean, onVote: (String, Boolean) -> Unit) {
    val h = if (car) 56.dp else 64.dp
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (still in listOf(true, false)) {
            val shape = RoundedCornerShape(16.dp)
            val tap: () -> Unit = { onVote(id, still) }
            Box(Modifier.weight(1f).height(h).clip(shape).background(if (still) Good else Color(0xFF243140))
                .then(if (still) Modifier else Modifier.border(1.5.dp, Color(0xFF5B6B7C), shape))
                .then(if (car) Modifier.carTap("vote-" + (if (still) "still" else "gone")) { tap() } else Modifier.clickable(onClick = tap)),
                contentAlignment = Alignment.Center) {
                Text(L.t(if (still) "Still there" else "Gone"), color = if (still) Color(0xFF0B1A10) else Color.White,
                    fontSize = if (car) 18.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
