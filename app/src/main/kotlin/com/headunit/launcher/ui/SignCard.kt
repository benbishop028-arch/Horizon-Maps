package com.headunit.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.SignInfo

/** A roadworks or closure sign tapped on the map: what it is, when it ends and how far away it is. As the mockup agreed on 30 December. */
@Composable
internal fun SignCard(engine: NavEngine, sign: SignInfo, look: Vw, modifier: Modifier = Modifier) {
    // (HERE's credit moves clear of it, and back)
    DisposableEffect(Unit) { onDispose { engine.signBox = FloatArray(4) } }
    CompositionLocalProvider(LocalVw provides look) {
        val c = look
        val shape = Look.PanelShape
        Row(modifier.widthIn(max = 420.dp).fillMaxWidth().onGloballyPositioned { at ->
            val r = at.boundsInRoot(); val all = at.findRootCoordinates().size
            if (all.width > 0 && all.height > 0) engine.signBox = floatArrayOf(r.left / all.width, r.top / all.height, r.right / all.width, r.bottom / all.height)
        }.panel(12.dp, shape, c.panel).border(1.dp, c.line, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }.padding(Look.PAD),
            horizontalArrangement = Arrangement.spacedBy(Look.GAP), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(48.dp).clip(Look.TileShape).background(if (sign.closed) Color(0xFFDB2B39) else Color(0xFFF2700D)), contentAlignment = Alignment.Center) {
                if (sign.closed) Canvas(Modifier.size(27.dp, 8.dp)) { drawRoundRect(Color.White, Offset.Zero, Size(size.width, size.height), CornerRadius(2.dp.toPx())) }
                else Icon(Icons.Rounded.Construction, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(L.t(if (sign.closed) "Road closed" else "Roadworks"), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
                if (sign.until.isNotBlank()) Text(sign.until, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, modifier = Modifier.padding(top = 3.dp))
                Away(engine, sign)
            }
            LookRoundButton({ engine.signCard = null })
        }
    }
}

/** (On its own, so only this line is redrawn as you move, and only when its words change.) */
@Composable
private fun Away(engine: NavEngine, sign: SignInfo) {
    val words by remember(sign) { derivedStateOf {
        listOfNotNull(engine.fix?.let { L.t("{0} away", Geo.fmtDist(Geo.dist(it.pos, sign.pos), engine.imperial)) },
            if (sign.long >= 100) L.t("{0} long", Geo.fmtDist(sign.long, engine.imperial)) else null).joinToString(" · ")
    } }
    if (words.isNotEmpty()) Text(words, color = LocalVw.current.sub, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
}
