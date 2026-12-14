package com.headunit.launcher.ui

import com.headunit.launcher.L

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.togetherWith
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OfflineRouter
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.mapSource
import com.headunit.launcher.setMapboxToken
import com.headunit.launcher.setApiKey
import kotlinx.coroutines.delay

private class SetupStep(val title: String, val sub: String, val icon: ImageVector)

private val setupSteps = listOf(
    SetupStep(L.t("Welcome to Horizon Nav"), L.t("A few quick steps and you're ready to drive"), Icons.Rounded.Navigation),
    if (com.headunit.launcher.MapLibreEngine.COMPILED_IN) SetupStep(L.t("Your TomTom key"), L.t("For routes, search, live traffic and satellite"), Icons.Rounded.VpnKey)
    else SetupStep(L.t("Map keys"), L.t("Mapbox for the map and routes, TomTom for search"), Icons.Rounded.VpnKey),
    SetupStep(L.t("Home and work"), L.t("One tap to either from the map"), Icons.Rounded.Home),
    SetupStep(L.t("Offline pack"), L.t("Routes and search with no signal"), Icons.Rounded.CloudDownload),
    SetupStep(L.t("Permissions"), L.t("Your position and the guidance notification"), Icons.Rounded.Shield),
)

/** First-run setup: map key, home and work, the offline pack and permissions, one step at a time. Every step can be skipped. */
@Composable
fun SetupScreen(prefs: Prefs, engine: NavEngine, onDone: () -> Unit) {
    val base = LocalVw.current
    val v = remember(base) { navVw(base) }
    CompositionLocalProvider(LocalVw provides v) { SetupBody(prefs, engine, onDone) }
}

@Composable
private fun SetupBody(prefs: Prefs, engine: NavEngine, onDone: () -> Unit) {
    val c = LocalVw.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    val last = setupSteps.size - 1
    fun finish() { engine.results = emptyList(); prefs.put(PreferenceKeys.SETUP_DONE, true); prefs.put(PreferenceKeys.FORCESETUP, false); onDone() }
    Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(24.dp).shadow(16.dp, Look.PanelShape).clip(Look.PanelShape)
                .background(c.panel).padding(28.dp),
        ) {
            // progress dots
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                setupSteps.indices.forEach { i ->
                    val w by androidx.compose.animation.core.animateDpAsState(if (i == step) 28.dp else 8.dp, androidx.compose.animation.core.tween(220), label = "dot")
                    Box(Modifier.height(8.dp).width(w).clip(RoundedCornerShape(50)).background(if (i <= step) c.accent else c.tile))
                }
                Box(Modifier.weight(1f))
                if (step < last) Text(L.t("Skip setup"), color = c.sub, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { finish() }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            androidx.compose.animation.AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)) +
                        androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { dir * it / 12 }) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                label = "setup",
            ) { s ->
                Column(Modifier.fillMaxWidth().padding(top = 22.dp).heightIn(min = 300.dp, max = 470.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Icon(setupSteps[s].icon, null, tint = c.accent, modifier = Modifier.size(28.dp))
                        }
                        // (Horizon Maps on Play: the keys step is the choice between Plus and the free version)
                        val plusStep = s == 1 && com.headunit.launcher.Plus.offered
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(if (plusStep) L.t("How you'd like to navigate") else setupSteps[s].title, color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text(if (plusStep) L.t("Horizon Maps Plus or the free version") else setupSteps[s].sub, color = c.sub, fontSize = 14.sp)
                        }
                    }
                    when (s) {
                        0 -> WelcomeStep()
                        1 -> if (com.headunit.launcher.Plus.offered) PlusStep() else KeyStep(prefs, engine)
                        2 -> HomeWorkStep(engine)
                        3 -> PackStep(prefs, engine)
                        else -> PermissionStep()
                    }
                }
            }
            // (the one look: the way on as a big button across the bottom, Back under it in plain words)
            Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (step < last) LookPrimaryButton(if (step == 0) L.t("Get started") else L.t("Next")) { engine.results = emptyList(); step++ }
                else LookPrimaryButton(L.t("Start driving")) { finish() }
                if (step > 0) LookTextButton(L.t("Back")) { engine.results = emptyList(); step-- }
            }
        }
    }
}

@Composable
private fun SetupPoint(text: String) {
    val c = LocalVw.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(20.dp))
        Text(text, color = c.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun WelcomeStep() {
    val c = LocalVw.current
    Text(if (com.headunit.launcher.MapLibreEngine.COMPILED_IN) L.t("Horizon Nav is built for the car: big, clear guidance on a free 3D map, with live traffic, UK speed limits and cameras, and routes and search that keep working with no signal.")
        else L.t("Horizon Nav is built for the car: big, clear guidance on Mapbox's 3D map, with live traffic, UK speed limits and cameras, and routes and search that keep working with no signal."), color = c.text, fontSize = 16.sp)
    SetupPoint(L.t("Live traffic and faster routes as you drive"))
    SetupPoint(L.t("Lane guidance, junction signs and speed warnings"))
    SetupPoint(L.t("Offline routes and search for when signal drops"))
    Text(L.t("Everything here can be changed later in Settings."), color = c.sub, fontSize = 13.sp)
}

@Composable
private fun KeyStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    // (the GitHub version: the map is free, so only the TomTom key)
    if (com.headunit.launcher.MapLibreEngine.COMPILED_IN) {
        Text(L.t("Horizon Nav's map is free and needs no key. For online routes, the most accurate address search, live traffic and sharp satellite photos, add your own free TomTom key."), color = c.text, fontSize = 15.sp)
        Text(L.t("1. Go to developer.tomtom.com and sign up or log in\n2. Open your Dashboard (Keys) and copy your API key\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
        var tk by remember { mutableStateOf(prefs.s(PreferenceKeys.API_KEY, "")) }
        SField(tk, { tk = it; prefs.setApiKey(it) }, placeholder = L.t("TomTom API key"), width = 560.dp, fill = true)
        if (tk.isBlank()) Text(L.t("Without it, routes come only from your downloaded offline pack, and search uses OpenStreetMap. You can add it later in Settings › Keys & accounts."), color = c.sub, fontSize = 13.sp)
        else SetupPoint(L.t("TomTom key added: search uses TomTom"))
        return
    }
    Text(L.t("Horizon Nav uses Mapbox for the map, live traffic, search and routes. It needs your own free Mapbox access token, so the map runs on your Mapbox account (it's free for personal use)."), color = c.text, fontSize = 15.sp)
    Text(L.t("1. Go to account.mapbox.com and sign up or log in\n2. Open Tokens and copy your Default public token (it starts pk.)\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
    var k by remember { mutableStateOf(prefs.s(PreferenceKeys.MAPBOX_TOKEN, "")) }
    SField(k, { k = it; prefs.setMapboxToken(it) }, placeholder = L.t("Mapbox access token (pk.…)"), width = 560.dp, fill = true)
    val t = k.trim()
    when {
        t.isEmpty() -> Text(L.t("Without a token the map stays blank; routes can still come from the offline pack."), color = c.sub, fontSize = 13.sp)
        t.startsWith("sk.") -> Text(L.t("That's a secret token: use the public one (pk.) here."), color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        !com.headunit.launcher.MapboxRest.looksValid(t) -> Text(L.t("That doesn't look like a whole token yet: it's a long code starting pk."), color = Warn, fontSize = 13.sp)
        !com.headunit.launcher.MapboxRest.looksWhole(com.headunit.launcher.MapboxRest.clean(t)) -> Text(L.t("Part of that token looks missing or mistyped. Copy it again with the copy button at account.mapbox.com › Tokens."), color = Warn, fontSize = 13.sp)
        else -> SetupPoint(L.t("Token added: the map shows as soon as you finish setup"))
    }
    Spacer(Modifier.height(10.dp))
    Text(L.t("TomTom key"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Text(L.t("Address search uses TomTom, as Horizon Nav always has: it finds house numbers, postcodes and businesses most accurately. TomTom is also the backup for routes and traffic. The key is free."), color = c.text, fontSize = 15.sp)
    Text(L.t("1. Go to developer.tomtom.com and sign up or log in\n2. Open your Dashboard (Keys) and copy your API key\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
    var tk by remember { mutableStateOf(prefs.s(PreferenceKeys.API_KEY, "")) }
    SField(tk, { tk = it; prefs.setApiKey(it) }, placeholder = L.t("TomTom API key"), width = 560.dp, fill = true)
    if (tk.isBlank()) Text(L.t("Without it, search uses Mapbox and OpenStreetMap instead, which miss more house numbers. You can add it later in Settings › Keys & accounts."), color = c.sub, fontSize = 13.sp)
    else SetupPoint(L.t("TomTom key added: search uses TomTom"))
}

/** Horizon Maps on Play: Plus (opens the subscribe screen) or the free OpenStreetMap version (a country pack, next steps). */
@Composable
private fun PlusStep() {
    val c = LocalVw.current
    var open by remember { mutableStateOf(false) }
    if (open) PlusDialog { open = false }
    PlusChoice(onPlus = { open = true }, onFree = {})
    Text(if (com.headunit.launcher.Plus.active) L.t("Plus is on: everything's ready, with no keys to set up.")
        else L.t("With the free version, download your country in the Offline pack step: it's what plans your routes."), color = c.sub, fontSize = 13.sp)
}

@Composable
private fun HomeWorkStep(engine: NavEngine) {
    val c = LocalVw.current
    var which by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var rev by remember { mutableIntStateOf(0) }
    LaunchedEffect(q) { if (q.length >= 3) { delay(450); engine.search(q, typed = true) } else engine.results = emptyList() }
    @Suppress("UNUSED_VARIABLE") val r = rev
    // where to look: the country you're in (worked out from the GPS) or anywhere
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(L.t("Search in"), color = c.sub, fontSize = 14.sp)
        Segmented(searchCountryOptions(engine), searchCountryValue(engine.prefs)) { engine.prefs.put(PreferenceKeys.COUNTRY, it); if (q.length >= 3) engine.search(q) }
    }
    for ((slot, label, icon) in listOf(Triple("home", L.t("Home"), Icons.Rounded.Home), Triple("work", L.t("Work"), Icons.Rounded.Work))) {
        val cur = engine.places.slot(slot)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (which == slot) c.accent.copy(alpha = 0.14f) else c.tile)
                .clickable { which = slot; q = "" }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = if (cur != null) c.accent else c.sub, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(label, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(cur?.let { it.name + if (it.sub.isNotBlank()) ", " + it.sub else "" } ?: L.t("Not set · tap to search"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (cur != null) Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(22.dp))
        }
        if (which == slot) {
            SField(q, { q = it }, placeholder = L.t(if (slot == "work") "Search for your work address or postcode" else "Search for your home address or postcode"), width = 640.dp, fill = true)
            engine.results.take(5).forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                        engine.places.setSlot(slot, p); which = null; q = ""; engine.results = emptyList(); rev++
                    }.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Column {
                        Text(p.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun PackStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val rev = engine.packRev
    @Suppress("UNUSED_VARIABLE") val pick = prefs.s(PreferenceKeys.PACK_REGION, "")
    val region = engine.chosenPack()
    var picking by remember { mutableStateOf(false) }
    val installed = region.id in engine.installedPacks()
    Text(L.t("Download the pack once on Wi-Fi and routes, search, speed limits and cameras keep working with no signal. It's a large download (a few GB), so it's best done at home."), color = c.text, fontSize = 15.sp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(region.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        SButton(L.t("Change area")) { picking = true }
    }
    if (picking) PackPickerDialog(region, { prefs.put(PreferenceKeys.PACK_REGION, it.id) }, engine.fix?.pos ?: engine.map.center()) { picking = false }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (installed && !engine.packBusy) SetupPoint(L.t("Offline pack installed"))
        else SButton(if (engine.packBusy) L.t("Downloading…") else L.t("Download now"), primary = true) {
            engine.downloadRegion(region)
        }
        if (!engine.onWifi() && !installed) Text(L.t("You're not on Wi-Fi"), color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (engine.packBusy) LinearProgressIndicator(color = c.accent, trackColor = c.tile, modifier = Modifier.fillMaxWidth())
    if (engine.packStatus.isNotBlank()) Text(engine.packStatus + if (engine.packBusy) L.t(" · it carries on if you continue") else "", color = c.sub, fontSize = 13.sp)
    Text(L.t("You can do this later in Settings › Offline maps."), color = c.sub, fontSize = 13.sp)
}

@Composable
private fun PermissionStep() {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    @Suppress("UNUSED_VARIABLE") val t = tick
    fun has(p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    val loc = has(Manifest.permission.ACCESS_FINE_LOCATION)
    val notif = android.os.Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS)
    @Composable
    fun row(title: String, sub: String, ok: Boolean, perms: Array<String>) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.tile).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(sub, color = c.sub, fontSize = 13.sp)
            }
            if (ok) Icon(Icons.Rounded.Check, L.t("Allowed"), tint = Good, modifier = Modifier.size(24.dp))
            else SButton(L.t("Allow"), primary = true) { try { ask.launch(perms) } catch (e: Exception) { } }
        }
    }
    row(L.t("Location"), L.t("Needed to show where you are and guide you"), loc, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    if (android.os.Build.VERSION.SDK_INT >= 33) row(L.t("Notifications"), L.t("So guidance keeps going when you switch apps"), notif, arrayOf(Manifest.permission.POST_NOTIFICATIONS))
    if (!loc) Text(L.t("If the Allow button does nothing, the permission was turned down before: allow it in Settings › About & backup › App permissions."), color = c.sub, fontSize = 13.sp)
}
