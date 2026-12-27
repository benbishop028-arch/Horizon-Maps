package com.headunit.launcher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.MyCamArt
import com.headunit.launcher.MyCams
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs

private val Teal = Color(MyCamArt.TEAL)

@Composable
private fun MyCamSign(zone: Boolean, size: Dp) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val b = remember(zone, px) { MyCamArt.disc(zone, px).asImageBitmap() }
    Image(b, null, Modifier.size(size))
}

/** The report menu's last row: a camera of your own here, and the start (then the end) of a speed-check zone. */
@Composable
internal fun MyCamButtons(engine: NavEngine, big: Boolean, close: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(L.t("Save my own") + " · " + L.t("Kept on this unit, never shared"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 16.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (zone in listOf(false, true)) Row(Modifier.weight(1f).heightIn(min = 56.dp).clip(Look.TileShape).background(c.tile)
                .pressClick { if (zone) engine.markZone() else engine.addMyCamera(); close() }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MyCamSign(zone, if (big) 42.dp else 36.dp)
                Text(L.t(if (!zone) "Speed camera" else if (engine.zoneStart == null) "Speed-check zone" else "End zone here"), color = c.text,
                    fontSize = if (big) 17.sp else 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = if (big) 19.sp else 16.sp, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A road seen from above with an arrow each way, the watched ones lit; turned by [turn] degrees to lie as the road does on the map. */
@Composable
private fun SideArt(side: Int, turn: Float, left: Boolean) {
    Canvas(Modifier.size(44.dp)) {
        val w = size.width; val h = size.height
        rotate(turn) {
            drawRoundRect(Color(0xFF4A5060), Offset(w * 0.12f, 0f), Size(w * 0.76f, h), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
            drawLine(Color.White, Offset(w / 2, h * 0.04f), Offset(w / 2, h * 0.96f), w * 0.04f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(h * 0.13f, h * 0.10f)))
            for (up in listOf(true, false)) {
                val on = side == MyCams.BOTH || (side == MyCams.MINE) == up
                val x = if (up == left) w * 0.31f else w * 0.69f
                val col = if (on) Color(0xFF2BE0CB) else Color(0xFF8B91A0)
                val tip = if (up) h * 0.2f else h * 0.8f; val tail = if (up) h * 0.8f else h * 0.2f; val b = if (up) h * 0.15f else -h * 0.15f
                val sw = w * 0.075f
                drawLine(col, Offset(x, tail), Offset(x, tip), sw, StrokeCap.Round)
                drawLine(col, Offset(x - w * 0.10f, tip + b), Offset(x, tip), sw, StrokeCap.Round); drawLine(col, Offset(x + w * 0.10f, tip + b), Offset(x, tip), sw, StrokeCap.Round)
            }
        }
    }
}

/** Adding or changing one of your own: which side, its speed limit, Save and Delete. */
@Composable
internal fun MyCamCard(engine: NavEngine, item: MyCams.Item, look: Vw, modifier: Modifier = Modifier, onMap: Boolean = true, onDone: () -> Unit = { engine.myCard = null }) {
    CompositionLocalProvider(LocalVw provides look) {
        val c = look
        var side by remember(item.id) { mutableStateOf(item.side) }
        var kmh by remember(item.id) { mutableStateOf(item.kmh) }
        val old = MyCams.list.any { it.id == item.id }
        val shape = Look.PanelShape
        val dir = if (item.zone) Geo.bearing(item.pts.first(), item.pts.last()) else item.dir
        // (lying as the road does with the map as it's turned now; upright in Settings, with no map to match)
        val turn = remember(item.id) { if (onMap) (dir - engine.map.bearingNow()).toFloat() else 0f }
        Column(modifier.widthIn(max = 460.dp).fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.92f).dp).panel(12.dp, shape, c.panel).border(1.dp, c.line, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .verticalScroll(rememberScrollState()).padding(Look.PAD), verticalArrangement = Arrangement.spacedBy(Look.GAP)) {
            LookHeader(L.t(if (item.zone) "Your speed-check zone" else "Your speed camera"),
                listOf(item.road, if (item.zone) Geo.fmtDist(item.length, engine.imperial) else "").filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }, onDone)
            // (which way isn't known, marked while standing still: it can only watch both)
            if (item.zone || item.dir >= 0.0) {
                Text(L.t("Which side does it watch?"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((k, name) in listOf(MyCams.MINE to "My side", MyCams.OTHER to "Other side", MyCams.BOTH to "Both")) {
                        val on = side == k
                        Column(Modifier.weight(1f).clip(Look.TileShape).background(if (on) Teal.copy(alpha = 0.28f) else c.tile).border(2.dp, if (on) Teal else Color.Transparent, Look.TileShape)
                            .pressClick { side = k }.padding(horizontal = 4.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SideArt(k, turn, com.headunit.launcher.LaneShapes.leftHand(item.pos.lat, item.pos.lon))
                            Text(L.t(name), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 16.sp)
                        }
                    }
                }
            }
            Text(L.t("Speed limit"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            val k = if (engine.imperial) 1.609344 else 1.0
            val steps = if (engine.imperial) listOf(20, 25, 30, 35, 40, 45, 50, 55, 60, 65, 70, 75, 80) else listOf(20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120, 130)
            // (the road's own limit is among them even when it's an unusual one; tapped again, none)
            val now = Math.round(kmh / k).toInt()
            val all = if (now > 0 && now !in steps) (steps + now).sorted() else steps
            val scroll = rememberScrollState()
            val step = with(LocalDensity.current) { 56.dp.roundToPx() }
            LaunchedEffect(item.id) { val i = all.indexOf(now); if (i > 2) scroll.scrollTo((i - 2) * step) }
            Row(Modifier.fillMaxWidth().horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (n in all) {
                    val on = n == now
                    Box(Modifier.size(52.dp).clip(CircleShape).background(if (on) Teal else Color.Transparent).pressClick { kmh = if (on) 0.0 else n * k }.padding(4.dp)
                        .clip(CircleShape).background(Color.White).border(5.dp, Color(0xFFE0202A), CircleShape), contentAlignment = Alignment.Center) {
                        Text("$n", color = Color.Black, fontSize = if (n >= 100) 13.sp else 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (old) Box(Modifier.weight(1f).height(54.dp).clip(Look.TileShape).background(Bad.copy(alpha = 0.18f)).pressClick { engine.removeMine(item); onDone() }, contentAlignment = Alignment.Center) {
                    Text(L.t("Delete"), color = Bad, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                Box(Modifier.weight(if (old) 1.6f else 1f).height(54.dp).clip(Look.TileShape).background(Teal).pressClick { engine.saveMine(item.copy(side = side, kmh = kmh)); onDone() }, contentAlignment = Alignment.Center) {
                    Text(L.t("Save"), color = Color(0xFF04211E), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
        }
    }
}

/** Settings › Alerts › My cameras and zones: the list, to change or delete, the switch, and a copy in a file. */
@Composable
internal fun MyCamsSettings(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { MyCams.load(prefs) }
    val list = MyCams.list
    var edit by remember { mutableStateOf<MyCams.Item?>(null) }
    var all by remember { mutableStateOf(false) }
    fun say(s: String) = android.widget.Toast.makeText(ctx, s, android.widget.Toast.LENGTH_SHORT).show()
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) say(try { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(MyCams.write(MyCams.list).toByteArray()) }; L.t("Backup saved") } catch (e: Throwable) { L.t("Could not save the backup") })
    }
    val into = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = try {
                // (a list of the most there can be is well under 8 MB)
                val b = ctx.contentResolver.openInputStream(uri)!!.use { s -> val buf = java.io.ByteArrayOutputStream(); val part = ByteArray(16_384)
                    while (buf.size() < 8_000_000) { val n = s.read(part); if (n < 0) break; buf.write(part, 0, n) }; buf.toByteArray() }
                MyCams.merge(prefs, String(b))
            } catch (e: Throwable) { false }
            if (ok) engine.syncMine() else say(L.t("That file is not a valid backup"))
        }
    }
    SGroup(L.t("My cameras and zones"), footer = L.t("Kept on this unit, never shared")) {
        val on = prefs.b(PreferenceKeys.MY_CAMS, true)
        fun flip() { prefs.put(PreferenceKeys.MY_CAMS, !on); engine.syncMine() }
        SItem(L.t("Warn me about these"), onClick = { flip() }) { Switch(on, { flip() }) }
        if (list.isEmpty()) SRow(Modifier.padding(horizontal = 4.dp, vertical = 10.dp)) { Text(L.t("None yet. Use Report as you pass one, or tap a spot on the map"), color = c.sub, fontSize = 14.sp) }
        // (the newest first; a long list is folded, so opening the page stays quick on a head unit)
        for (i in list.asReversed().take(if (all) 500 else 8)) SRow(Modifier.padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MyCamSign(i.zone, 38.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(listOf(L.t(if (i.zone) "Speed-check zone" else "Speed camera"), i.road).filter { it.isNotBlank() }.joinToString(", "), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                    Text(listOf(L.t(when (i.side) { MyCams.MINE -> "My side"; MyCams.OTHER -> "Other side"; else -> "Both" }), if (i.zone) Geo.fmtDist(i.length, engine.imperial) else "",
                        if (i.kmh > 0) engine.mySpeed(i.kmh) else "").filter { it.isNotBlank() }.joinToString(" · "), color = c.sub, fontSize = 13.sp, maxLines = 1)
                }
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.tile).pressClick { edit = i }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Edit, null, tint = c.text, modifier = Modifier.size(20.dp)) }
                Box(Modifier.padding(start = 8.dp).size(44.dp).clip(RoundedCornerShape(14.dp)).background(Bad.copy(alpha = 0.16f)).pressClick { engine.removeMine(i) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, L.t("Delete"), tint = Bad, modifier = Modifier.size(20.dp)) }
            }
        }
        if (list.size > 8 && !all) SItem("+${list.size - 8}", onClick = { all = true })
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isNotEmpty()) SButton(L.t("Back up")) { try { out.launch("horizon-cameras.json") } catch (e: Throwable) { say(L.t("Could not save the backup")) } }
            SButton(L.t("Restore")) { try { into.launch(arrayOf("*/*")) } catch (e: Throwable) { say(L.t("That file is not a valid backup")) } }
        }
    }
    edit?.let { e -> androidx.compose.ui.window.Dialog(onDismissRequest = { edit = null }) { MyCamCard(engine, e, c, onMap = false) { edit = null } } }
}
