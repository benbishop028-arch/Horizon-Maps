package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.headunit.launcher.SharedReportLogic
import com.headunit.launcher.SharedReportSync
import kotlinx.coroutines.delay

/**
 * "Share your reports with other drivers?": asked once, the first time you make a report (after it's saved, so it never gets in
 * the way of making it). On the phone and head unit it's a dialog; on Android Auto the same card over the map ([car]).
 */
@Composable
internal fun ShareReportsCard(engine: NavEngine, car: Boolean, modifier: Modifier = Modifier, already: Boolean = false) {
    val shape = RoundedCornerShape(24.dp)
    // (another app is only mentioned once the server really swaps reports with it)
    val partner = already || SharedReportSync.partnerSends(engine.prefs)
    Column(modifier.widthIn(max = 600.dp).then(if (car) Modifier.carTap(CarTaps.ASK_CARD) { } else Modifier).clip(shape).background(Color(0xFF121922)).border(1.dp, Color(0xFF2A3440), shape)
        .then(if (car) Modifier else Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())).padding(horizontal = if (car) 20.dp else 28.dp, vertical = if (car) 18.dp else 26.dp), verticalArrangement = Arrangement.spacedBy(if (car) 10.dp else 14.dp)) {
        Text(if (already) L.t("Share your reports with Pusula Maps too?") else L.t("Share your reports with other drivers?"), color = Color.White, fontSize = if (car) 20.sp else 26.sp, fontWeight = FontWeight.Bold, lineHeight = if (car) 25.sp else 31.sp)
        Text(if (already) L.t("Horizon now swaps road reports with Pusula Maps, another navigation app. Its drivers would see your reports, and theirs show on your map.")
            else if (!partner) L.t("Your report would show on other Horizon drivers' maps, and theirs on yours.")
            else L.t("Your report would show on other Horizon drivers' maps. Horizon also swaps reports with Pusula Maps, another navigation app: choose who sees yours."), color = Color(0xFFC9D3DE), fontSize = if (car) 15.sp else 17.sp, lineHeight = if (car) 20.sp else 24.sp)
        Text(L.t("What is sent: the type of report, where it is and which way you were going, with a random number made on this unit. Never your name, your account, your route or your speed.") +
            (if (partner) " " + L.t("Pusula Maps never gets the random number.") else ""),
            color = Color(0xFF9FB0C2), fontSize = if (car) 13.sp else 15.sp, lineHeight = if (car) 18.sp else 22.sp)
        // (each answer says exactly who sees them; the partner is never bundled into a plain "Share")
        Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(if (car) 8.dp else 10.dp)) {
            val answers = if (already) listOf(Triple("both", L.t("Share with Pusula Maps too"), true), Triple("yes", L.t("Horizon drivers only"), false))
                else if (!partner) listOf(Triple("yes", L.t("Share"), true), Triple("no", L.t("Keep on this unit"), false))
                else listOf(Triple("both", L.t("Horizon and Pusula Maps"), true), Triple("yes", L.t("Horizon drivers only"), true), Triple("no", L.t("Keep on this unit"), false))
            // (side by side on a car screen's second line, so the card stays short)
            for (line in if (!partner) listOf(answers) else if (car && answers.size > 2) listOf(answers.take(1), answers.drop(1)) else answers.map { listOf(it) }) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for ((k, label, strong) in line) {
                val bs = RoundedCornerShape(16.dp)
                val tap: () -> Unit = { engine.setShareReports(k != "no", if (partner && k != "no") k == "both" else null) }
                Box(Modifier.weight(1f).height(if (car) 52.dp else 60.dp).clip(bs).background(if (strong) Color(0xFF4DA3FF) else Color(0xFF243140))
                    .then(if (strong) Modifier else Modifier.border(1.5.dp, Color(0xFF5B6B7C), bs))
                    .then(if (car) Modifier.carTap("ask-$k") { tap() } else Modifier.clickable(onClick = tap)),
                    contentAlignment = androidx.compose.ui.Alignment.Center) {
                    FitText(label, if (strong) Color(0xFF06121F) else Color.White, if (car) 18f else 20f, Modifier.padding(horizontal = 10.dp), lines = 2, weight = FontWeight.Bold)
                }
            } }
        }
        if (!car || !partner) Text(L.t("You can change this any time in Settings › Alerts."), color = Color(0xFF8395A8), fontSize = 13.sp)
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

/** For someone already sharing: "Share your reports with Pusula Maps too?", once, while parked with no route. Closing it means no. */
@Composable
internal fun PartnerAsk(engine: NavEngine, busy: Boolean) {
    val prefs = engine.prefs
    if (busy || !SharedReportSync.partnerSends(prefs) || prefs.s(PreferenceKeys.SHARED_SEND, "") != "yes" || prefs.s(PreferenceKeys.SHARED_PARTNER, "").isNotBlank()) return
    var show by remember { mutableStateOf(false) }
    // (looked at now and then, never read while drawing: the speed changes all the time)
    LaunchedEffect(Unit) {
        while (!show) {
            delay(8_000L)
            show = engine.simMode == 0 && engine.fix != null && SharedReportLogic.askPartner(SharedReportSync.partnerSends(prefs), prefs.s(PreferenceKeys.SHARED_SEND, ""),
                prefs.s(PreferenceKeys.SHARED_PARTNER, ""), engine.route != null, engine.fix?.speed ?: 0.0)
        }
    }
    if (show) androidx.compose.ui.window.Dialog(onDismissRequest = { prefs.put(PreferenceKeys.SHARED_PARTNER, "no") },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        ShareReportsCard(engine, car = false, modifier = Modifier.padding(24.dp), already = true)
    }
}

/** What "Show reports from other drivers" says: Pusula Maps' drivers too, once their reports are really shown. */
internal fun showReportsText(prefs: Prefs): String =
    if (SharedReportSync.partnerGets(prefs)) L.t("Police, crashes, hazards and more, reported near you and along your route by drivers using Horizon and Pusula Maps")
    else L.t("Police, crashes, hazards and more, reported by other Horizon drivers near you and along your route")

/** Settings › Alerts › Reports from other drivers (only in a build with the report server). */
@Composable
internal fun SharedReportsSettings(prefs: Prefs, engine: NavEngine) {
    if (!SharedReportSync.available) return
    SGroup(L.t("Reports from other drivers"), footer = L.t("Where warning of police or mobile cameras isn't allowed, those reports are hidden there, whatever is set here.")) {
        val show = engine.sharedShowOn()
        SItem(L.t("Show reports from other drivers"), showReportsText(prefs),
            onClick = { prefs.put(PreferenceKeys.SHARED_SHOW, !show) }) { Switch(show, { prefs.put(PreferenceKeys.SHARED_SHOW, it) }) }
        val send = prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes"
        SItem(L.t("Share my reports"), L.t("Your reports also show on other drivers' maps. Sends the type, place and direction only"),
            onClick = { engine.setShareReports(!send) }) { Switch(send, { engine.setShareReports(it) }) }
        if (send && SharedReportSync.partnerSends(prefs)) {
            val both = prefs.s(PreferenceKeys.SHARED_PARTNER, "") == "yes"
            SItem(L.t("Share with Pusula Maps too"), L.t("Drivers using Pusula Maps, another navigation app, see your reports as well"),
                onClick = { engine.setShareReports(true, !both) }) { Switch(both, { engine.setShareReports(true, it) }) }
        }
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
