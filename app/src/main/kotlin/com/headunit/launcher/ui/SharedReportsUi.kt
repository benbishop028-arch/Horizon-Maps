package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.SharedReportSync

/**
 * "Share your reports with other drivers?": asked once, the first time you make a report (after it's saved, so it never gets in
 * the way of making it). On the phone and head unit it's a dialog; on Android Auto the same card over the map ([car]).
 */
@Composable
internal fun ShareReportsCard(engine: NavEngine, car: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.widthIn(max = 600.dp).clip(shape).background(Color(0xFF121922)).border(1.dp, Color(0xFF2A3440), shape)
        .padding(horizontal = if (car) 20.dp else 28.dp, vertical = if (car) 18.dp else 26.dp), verticalArrangement = Arrangement.spacedBy(if (car) 10.dp else 14.dp)) {
        Text(L.t("Share your reports with other drivers?"), color = Color.White, fontSize = if (car) 20.sp else 26.sp, fontWeight = FontWeight.Bold, lineHeight = if (car) 25.sp else 31.sp)
        Text(L.t("Your report would show on other Horizon drivers' maps, and theirs on yours."), color = Color(0xFFC9D3DE), fontSize = if (car) 15.sp else 17.sp, lineHeight = if (car) 20.sp else 24.sp)
        Text(L.t("What is sent: the type of report, where it is and which way you were going, with a random number made on this unit. Never your name, your account, your route or your speed."),
            color = Color(0xFF9FB0C2), fontSize = if (car) 13.sp else 15.sp, lineHeight = if (car) 18.sp else 22.sp)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (yes in listOf(true, false)) {
                val bs = RoundedCornerShape(16.dp)
                val tap: () -> Unit = { engine.setShareReports(yes) }
                Box(Modifier.weight(1f).height(if (car) 56.dp else 64.dp).clip(bs).background(if (yes) Color(0xFF4DA3FF) else Color(0xFF243140))
                    .then(if (yes) Modifier else Modifier.border(1.5.dp, Color(0xFF5B6B7C), bs))
                    .then(if (car) Modifier.carTap(if (yes) "share-yes" else "share-no") { tap() } else Modifier.clickable(onClick = tap)),
                    contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(L.t(if (yes) "Share" else "Keep on this unit"), color = if (yes) Color(0xFF06121F) else Color.White,
                        fontSize = if (car) 18.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text(L.t("You can change this any time in Settings › Alerts."), color = Color(0xFF8395A8), fontSize = 13.sp)
    }
}

/** The phone and head unit version: the card as a dialog. Closing it without an answer asks again next time. */
@Composable
internal fun ShareReportsDialog(engine: NavEngine) {
    androidx.compose.ui.window.Dialog(onDismissRequest = { engine.askShare = false },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        ShareReportsCard(engine, car = false, modifier = Modifier.padding(24.dp))
    }
}

/** Settings › Alerts › Reports from other drivers (only in a build with the report server). */
@Composable
internal fun SharedReportsSettings(prefs: Prefs, engine: NavEngine) {
    if (!SharedReportSync.available) return
    SGroup(L.t("Reports from other drivers"), footer = L.t("Where warning of police or mobile cameras isn't allowed, those reports are hidden there, whatever is set here. On Lite mode, other drivers' reports start switched off.")) {
        val show = engine.sharedShowOn()
        SItem(L.t("Show reports from other drivers"), L.t("Police, crashes, hazards and more, reported by other Horizon drivers near you and along your route"),
            onClick = { prefs.put(PreferenceKeys.SHARED_SHOW, !show) }) { Switch(show, { prefs.put(PreferenceKeys.SHARED_SHOW, it) }) }
        val send = prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes"
        SItem(L.t("Share my reports"), L.t("Your reports also show on other drivers' maps. Sends the type, place and direction only"),
            onClick = { engine.setShareReports(!send) }) { Switch(send, { engine.setShareReports(it) }) }
        if (show) {
            val off = prefs.s(PreferenceKeys.SHARED_OFF, "").split(',').filter { it.isNotBlank() }.toSet()
            fun flip(type: String, on: Boolean) {
                val now = if (on) off - type else off + type
                prefs.put(PreferenceKeys.SHARED_OFF, now.sorted().joinToString(","))
            }
            for ((type, title, sub) in listOf(
                Triple("police", L.t("Police reports"), L.t("Off: other drivers' police reports aren't shown or spoken")),
                Triple("mobile_camera", L.t("Mobile speed camera reports"), L.t("Off: other drivers' mobile camera reports aren't shown or spoken")),
            )) {
                val on = type !in off
                SItem(title, sub, onClick = { flip(type, !on) }) { Switch(on, { flip(type, it) }) }
            }
        }
        SItem(L.t("New random ID"), L.t("The server can't link your next reports to earlier ones")) { SButton(L.t("Make new ID")) { engine.resetSharedId() } }
    }
}
