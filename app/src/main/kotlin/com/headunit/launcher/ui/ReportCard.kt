package com.headunit.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.ReportArt
import com.headunit.launcher.ReportInfo

/** A report tapped on the map: what it is, who it is from and how far away, with what you can do about it. As the mockup agreed on 30 December. */
@Composable
internal fun ReportCard(engine: NavEngine, r: ReportInfo, look: Vw, modifier: Modifier = Modifier) {
    // (HERE's credit moves clear of it, and back)
    DisposableEffect(Unit) { onDispose { engine.signBox = FloatArray(4) } }
    CompositionLocalProvider(LocalVw provides look) {
        val c = look
        val shape = Look.PanelShape
        Column(modifier.widthIn(max = 420.dp).fillMaxWidth().onGloballyPositioned { at ->
            val r = at.boundsInRoot(); val all = at.findRootCoordinates().size
            if (all.width > 0 && all.height > 0) engine.signBox = floatArrayOf(r.left / all.width, r.top / all.height, r.right / all.width, r.bottom / all.height)
        }.panel(12.dp, shape, c.panel).border(1.dp, c.line, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }.padding(Look.PAD)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Look.GAP), verticalAlignment = Alignment.Top) {
                val px = with(LocalDensity.current) { 48.dp.roundToPx() }
                val face = remember(r.icon, px) { ReportArt.tile(r.icon, px).asImageBitmap() }
                Image(face, null, Modifier.size(48.dp).clip(Look.TileShape))
                Column(Modifier.weight(1f)) {
                    Text(L.t(r.name), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
                    Text(r.from, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, modifier = Modifier.padding(top = 3.dp))
                    ReportAway(engine, r)
                }
                LookRoundButton({ engine.reportCard = null })
            }
            if (r.own != null || r.ids.isNotEmpty() || r.hide.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val one = Modifier.weight(1f)
                if (r.own != null) {
                    ReportButton(L.t("Remove"), Color(0xFFE24B4A).copy(alpha = 0.18f), if (c.dark) Color(0xFFFF8A8A) else Color(0xFFC62828), one) { engine.removeReport(r.own) }
                    ReportButton(L.t("Keep"), c.tile, c.text, one) { engine.reportCard = null }
                } else if (r.hide.isNotEmpty()) ReportButton(L.t("Hide from my map"), c.tile, c.text, one) { engine.hideReport(r) }
                else {
                    ReportButton(L.t("Still there"), Good, Color(0xFF0B1A10), one) { engine.voteReport(r, true) }
                    ReportButton(L.t("Gone"), c.tile, c.text, one) { engine.voteReport(r, false) }
                }
            }
        }
    }
}

@Composable
private fun ReportButton(text: String, back: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 56.dp).clip(Look.TileShape).background(back).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** (On its own, so only this line is redrawn as you move, and only when its words change.) */
@Composable
private fun ReportAway(engine: NavEngine, r: ReportInfo) {
    val words by remember(r) { derivedStateOf {
        listOfNotNull(r.road.ifBlank { null }, engine.fix?.let { L.t("{0} away", Geo.fmtDist(Geo.dist(it.pos, r.pos), engine.imperial)) }).joinToString(" · ")
    } }
    if (words.isNotEmpty()) Text(words, color = LocalVw.current.sub, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
}
