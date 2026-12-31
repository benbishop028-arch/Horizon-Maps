package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.NavEngine

/**
 * On the phone while Android Auto is connected: the car screen has the map and does the talking, so the phone shows the trip in brief
 * (no second live map drawing away, which saves battery and keeps the phone cool in a car mount). The map can still be opened here.
 */
@Composable
internal fun CarConnectedScreen(engine: NavEngine, onShowMap: () -> Unit, onSettings: () -> Unit) {
    val c = LocalVw.current
    val guiding = engine.route != null && !engine.previewing
    val e = engine.eta
    Box(Modifier.fillMaxSize().background(c.bg).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            PlaceBadge(Icons.Rounded.DirectionsCar, c.accent, 84.dp, 44.dp, 0.16f)
            Text(if (guiding) L.t("Navigating on your car screen") else L.t("Horizon Nav is on your car screen"), color = c.text, fontSize = 24.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (guiding && e != null) {
                val dc = if (e.noLive) c.text else delayTint(e.delayMin, c.surface)
                Column(Modifier.panel(10.dp, RoundedCornerShape(24.dp), c.surface).padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(engine.dest?.name ?: L.t("Your destination"), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                        ImmStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) L.t("+{0} min traffic", e.delayMin) else if (e.noSignal) noSignalWords() else L.t("time left"), dc)
                        ImmStat(e.arrive, L.t("arrival"), c.text)
                        ImmStat(Geo.fmtDist(e.dist, engine.imperial), L.t("to go"), c.text)
                    }
                }
                ImmPill(L.t("End route"), { engine.endRoute() }, icon = Icons.Rounded.Close)
            } else {
                Text(L.t("Pick where to go on the car screen, or share a place to Horizon Nav from any app and it appears there."),
                    color = c.sub, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
            // A car whose reported screen size doesn't match its resolution (so its text can come out too small or too big): asked once
            // per car screen, and the size adjusted to the answer
            val key = engine.prefs.s(com.headunit.launcher.PreferenceKeys.CAR_SCREEN_KEY, "")
            if (engine.prefs.s(com.headunit.launcher.PreferenceKeys.CAR_DPI_DOUBT, "").isNotEmpty() && key.isNotEmpty() && engine.prefs.s(com.headunit.launcher.PreferenceKeys.CAR_DPI_ANSWERED, "") != key) {
                fun answer(factor: Double) {
                    if (factor != 1.0) engine.prefs.put(com.headunit.launcher.PreferenceKeys.CARSCALE, Math.round(engine.prefs.i(com.headunit.launcher.PreferenceKeys.CARSCALE, 100) * factor).toInt().coerceIn(40, 300))
                    engine.prefs.put(com.headunit.launcher.PreferenceKeys.CAR_DPI_ANSWERED, key)
                }
                Column(Modifier.panel(10.dp, RoundedCornerShape(24.dp), c.surface).padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(L.t("Is the car screen's text the right size?"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(L.t("Your car reports a screen size that doesn't match its resolution, so the text can come out too small or too big. Tell me which and I'll adjust it."), color = c.sub, fontSize = 14.sp)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImmPill(L.t("Too small"), { answer(1.35) })
                        ImmPill(L.t("Too big"), { answer(0.75) })
                        ImmPill(L.t("It's fine"), { answer(1.0) })
                    }
                }
            }
            // (one under the other where both don't fit: Settings was squeezed to nothing on a small phone)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ImmPill(L.t("Show the map here"), onShowMap, icon = Icons.Rounded.Map)
                ImmPill(L.t("Settings"), onSettings, icon = Icons.Rounded.Settings)
            }
        }
    }
}
