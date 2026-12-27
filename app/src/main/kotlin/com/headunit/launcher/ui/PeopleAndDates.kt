package com.headunit.launcher.ui

import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.AddressSpots
import com.headunit.launcher.CalendarNext
import com.headunit.launcher.ContactPlaces
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Prediction
import com.headunit.launcher.PreferenceKeys

/** A contact in the search results: a blue circle with their initial. */
@Composable
internal fun ContactInitial(name: String, size: Dp) = Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF1A73E8)), contentAlignment = Alignment.Center) {
    Text(name.take(name.offsetByCodePoints(0, minOf(1, name.length))).uppercase(L.locale), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
}

/** "Dentist at 14:30". */
internal fun eventTitle(p: Prediction): String = L.t("{0} at {1}", p.title, com.headunit.launcher.Clock.hm(p.begin))

/** "Leave by 14:07 · 18 min · 3 High Street". */
internal fun eventLine(p: Prediction, now: Long = System.currentTimeMillis()): String = listOfNotNull(
    if (p.leaveBy <= 0L) null else if (p.leaveBy - now < 60_000L) L.t("Leave now") else L.t("Leave by {0}", com.headunit.launcher.Clock.hm(p.leaveBy)),
    if (p.mins >= 0) Geo.fmtDur(p.mins * 60.0) else null, p.place.name).joinToString(" · ")

/** The next appointment, just under the search bar while the recent places are folded away. */
@Composable
internal fun EventCard(engine: NavEngine, p: Prediction) = Row(
    Modifier.fillMaxWidth().clip(Look.CardShape).background(Color(0xFF127D6C)).clickable { engine.startRoute(p.place) }.padding(horizontal = 16.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.Rounded.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(26.dp))
    Column(Modifier.padding(start = 12.dp, end = 8.dp).weight(1f)) {
        Text(eventTitle(p), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(eventLine(p), color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(L.t("Go"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

/** Settings › Places & trips › Contacts and calendar. */
@Composable
internal fun PeopleAndDatesSettings(engine: NavEngine) {
    val ctx = LocalContext.current
    val prefs = engine.prefs
    val note = L.t("Names and appointments stay on this device. Only the address is looked up, to find it on the map.")
    fun changed() {
        ContactPlaces.forget(); engine.refreshPrediction(force = true)
        if (!prefs.b(PreferenceKeys.FIND_CONTACTS, false) && !prefs.b(PreferenceKeys.CALENDAR_NEXT, false)) AddressSpots.clear(ctx)
    }
    SGroup(L.t("Contacts and calendar"), footer = note) {
        if (ContactPlaces.offered) AskedToggle(engine, L.t("Find contacts in search"), L.t("Type a name to go to their saved address"), note,
            PreferenceKeys.FIND_CONTACTS, android.Manifest.permission.READ_CONTACTS, { ContactPlaces.allowed(ctx) }, ::changed)
        AskedToggle(engine, L.t("Show my next appointment"), L.t("If it has an address: when to leave, and the way there. From 3 hours before"), note,
            PreferenceKeys.CALENDAR_NEXT, android.Manifest.permission.READ_CALENDAR, { CalendarNext.allowed(ctx) }, ::changed)
    }
}

/** A switch that needs a permission: what it reads and why is said first, then Android asks. */
@Composable
private fun AskedToggle(engine: NavEngine, title: String, sub: String, note: String, key: String, permission: String, allowed: () -> Boolean, changed: () -> Unit) {
    val prefs = engine.prefs
    val c = LocalVw.current
    var ok by remember { mutableStateOf(allowed()) }
    var explain by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        ok = granted
        if (granted) { prefs.put(key, true); changed() } else engine.toast(L.t("Not allowed. You can change it in Android's settings for this app"), 5000)
    }
    val on = prefs.b(key, false) && ok
    val flip = { if (on) { prefs.put(key, false); changed() } else if (allowed()) { ok = true; prefs.put(key, true); changed() } else explain = true }
    SItem(title, sub, onClick = flip) { Switch(on, { flip() }) }
    if (explain) Dialog(onDismissRequest = { explain = false }) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(title, if (key == PreferenceKeys.CALENDAR_NEXT) Icons.Rounded.CalendarMonth else Icons.Rounded.Person, tint = c.accent)
            Text(sub, color = c.text, fontSize = 15.sp)
            Text(note, color = c.sub, fontSize = 14.sp)
            LookDialogButtons(L.t("Allow"), {
                explain = false
                try { ask.launch(permission) } catch (e: Exception) { engine.toast(L.t("Not allowed. You can change it in Android's settings for this app"), 5000) }
            }, others = listOf(L.t("Not now") to { explain = false }))
        }
    }
}

/** Picks one contact's address with the device's own contact list, which needs no permission: only the one picked is seen. Gives the name and the address. */
@Composable
internal fun rememberContactAddressPicker(onPicked: (String, String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.query(uri, arrayOf(StructuredPostal.DISPLAY_NAME, StructuredPostal.FORMATTED_ADDRESS), null, null, null)?.use {
                if (it.moveToFirst()) onPicked(it.getString(0)?.trim().orEmpty(), ContactPlaces.oneLine(it.getString(1)))
            }
        } catch (e: Exception) { }
    }
    return { try { pick.launch(Intent(Intent.ACTION_PICK, StructuredPostal.CONTENT_URI)) } catch (e: Exception) { } }
}
