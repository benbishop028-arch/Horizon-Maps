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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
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
import com.headunit.launcher.setApiKey
import kotlinx.coroutines.delay

private class SetupStep(val title: String, val sub: String, val icon: ImageVector)

// (asked for afresh: the language can be changed on the first one)
private enum class Step { WELCOME, ALLOW, KEY, PLACES, DRIVING, LOOK, OFFLINE }
/** The steps this edition has: on Google Play there is no key to add, and the choice of Plus only once it is on sale. */
private val steps = Step.entries.filter { it != Step.KEY || com.headunit.launcher.BuildConfig.STORE != "play" || com.headunit.launcher.Plus.offered }

private fun setupStep(s: Step): SetupStep = when (s) {
    Step.WELCOME -> SetupStep(L.t("Welcome to Horizon Nav"), L.t("A few quick steps and you're ready to drive"), Icons.Rounded.Navigation)
    // (the location first: it tells the later steps which country you're in, for the address search, the units and the offline map)
    Step.ALLOW -> SetupStep(L.t("Permissions and sharing"), L.t("What the app may use, and what you share"), Icons.Rounded.Shield)
    Step.KEY -> SetupStep(L.t("Your API key"), L.t("For routes, search, live traffic and satellite"), Icons.Rounded.VpnKey)
    Step.PLACES -> SetupStep(L.t("Home and work"), L.t("One tap to either from the map"), Icons.Rounded.Home)
    Step.DRIVING -> SetupStep(L.t("Your vehicle and routes"), L.t("So routes and prices suit what you drive"), Icons.Rounded.DirectionsCar)
    Step.LOOK -> SetupStep(L.t("Look, voice and warnings"), L.t("How the app looks and what it says"), Icons.Rounded.Tune)
    Step.OFFLINE -> SetupStep(L.t("Offline pack"), L.t("Routes and search with no signal"), Icons.Rounded.CloudDownload)
}

/** First-run setup: language, permissions, map key, home and work, the vehicle, the look and the offline pack, one step at a time. Every step can be skipped. */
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
    val last = steps.size - 1
    // (Google Play: what Plus adds, in this same card, opened from the choice)
    var plusOpen by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(plusOpen) { plusOpen = false }
    fun finish() { engine.results = emptyList(); prefs.put(PreferenceKeys.SETUP_DONE, true); prefs.put(PreferenceKeys.FORCESETUP, false); onDone() }
    // While you type, the card sits above the keyboard, and only the step itself shows: it stayed in the middle of the screen, and a tall
    // keyboard covered the box being typed in (Keryfia, Reddit)
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    SetupCard(typing, step, c.bg) {
        Column(
            Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(if (typing) 8.dp else 24.dp).shadow(16.dp, Look.PanelShape).clip(Look.PanelShape)
                .background(c.panel).padding(if (typing) 14.dp else 28.dp).layout { m, k ->
                    // (the scroll bar runs in the edge beside the writing: BAR wider than the room inside, by the card's own edge)
                    val more = BAR.roundToPx()
                    val p = m.measure(k.copy(minWidth = k.maxWidth + more, maxWidth = k.maxWidth + more))
                    layout(k.maxWidth, p.height) { p.placeRelative(0, 0) }
                },
        ) {
            // progress dots
            if (!typing) Row(Modifier.padding(end = BAR), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                steps.indices.forEach { i ->
                    val w by androidx.compose.animation.core.animateDpAsState(if (i == step) 28.dp else 8.dp, androidx.compose.animation.core.tween(220), label = "dot")
                    Box(Modifier.height(8.dp).width(w).clip(RoundedCornerShape(50)).background(if (i <= step) c.accent else c.tile))
                }
                Box(Modifier.weight(1f))
                if (step < last) Text(L.t("Skip setup"), color = c.sub, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { finish() }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            androidx.compose.animation.AnimatedContent(
                targetState = step to plusOpen,
                transitionSpec = {
                    val dir = if (targetState.first > initialState.first || targetState.second && !initialState.second) 1 else -1
                    (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)) +
                        androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { dir * it / 12 }) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                label = "setup",
                // (the room that's left once the buttons have theirs, so they always fit)
                modifier = Modifier.weight(1f, fill = false),
            ) { (n, plus) ->
                val s = steps[n.coerceIn(0, last)]
                val about = setupStep(s)
                val scroll = rememberScrollState()
                Column(Modifier.fillMaxWidth().padding(top = if (typing) 0.dp else 22.dp).heightIn(min = if (typing) 0.dp else 300.dp, max = 680.dp).scrollBar(scroll, c.sub).verticalScroll(scroll).padding(end = BAR), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (!typing) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Icon(if (plus) Icons.Rounded.AutoAwesome else about.icon, null, tint = c.accent, modifier = Modifier.size(28.dp))
                        }
                        // (Horizon Maps on Play: the keys step is the choice between Plus and the free version)
                        val plusStep = s == Step.KEY && com.headunit.launcher.Plus.offered
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(if (plus) L.t("Horizon Plus") else if (plusStep) L.t("How you'd like to navigate") else about.title, color = c.text, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
                            val sub = if (plus) (if (com.headunit.launcher.Plus.active) L.t("Plus is on. Thank you for supporting Horizon Maps!") else plusPrice()) else if (plusStep) L.t("Horizon Plus or the free version") else about.sub
                            if (sub.isNotBlank()) Text(sub, color = c.sub, fontSize = 14.sp)
                        }
                    }
                    when (s) {
                        Step.WELCOME -> WelcomeStep(prefs, engine)
                        Step.ALLOW -> PermissionStep(prefs, engine)
                        Step.KEY -> if (com.headunit.launcher.Plus.offered) { if (plus) PlusInSetup() else PlusStep { plusOpen = true } } else KeyStep(prefs, engine)
                        Step.PLACES -> HomeWorkStep(engine)
                        Step.DRIVING -> DrivingStep(prefs)
                        Step.LOOK -> LookStep(prefs, engine)
                        Step.OFFLINE -> { PackStep(prefs, engine); AutoTip() }
                    }
                }
            }
            // (the one look: the way on as a big button across the bottom, Back under it in plain words)
            if (!typing) Column(Modifier.fillMaxWidth().padding(top = 18.dp, end = BAR), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (plusOpen && !com.headunit.launcher.Plus.active) { PlusSetupButtons { plusOpen = false }; return@Column }
                if (step < last) LookPrimaryButton(if (step == 0) L.t("Get started") else L.t("Next")) { engine.results = emptyList(); plusOpen = false; step++ }
                else LookPrimaryButton(L.t("Start driving")) { finish() }
                if (step > 0) LookTextButton(L.t("Back")) { engine.results = emptyList(); if (plusOpen) plusOpen = false else step-- }
            }
        }
    }
}

/** The card's place on the screen: in the middle, or in what the keyboard leaves. */
@Composable
private fun SetupCard(typing: Boolean, step: Int, bg: Color, card: @Composable () -> Unit) {
    val focus = LocalFocusManager.current
    // (the next step starts without the last one's keyboard)
    LaunchedEffect(step) { focus.clearFocus() }
    Box(Modifier.fillMaxSize().background(bg).imePadding(), contentAlignment = if (typing) Alignment.BottomCenter else Alignment.Center) { card() }
}

/** The room beside the writing for the scroll bar. */
private val BAR = 13.dp

/** A thin bar down the side, there for as long as there's more to scroll to: without it, what was further down could be missed. */
private fun Modifier.scrollBar(state: androidx.compose.foundation.ScrollState, col: Color): Modifier = drawWithContent {
    drawContent()
    val more = state.maxValue
    if (more <= 0 || more == Int.MAX_VALUE) return@drawWithContent
    val w = 4.dp.toPx()
    val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) size.width - w else 0f
    val round = androidx.compose.ui.geometry.CornerRadius(w / 2)
    val h = maxOf(size.height * size.height / (size.height + more), 36.dp.toPx())
    val y = (size.height - h) * state.value / more
    drawRoundRect(col.copy(alpha = 0.22f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height), round)
    drawRoundRect(col, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(w, h), round)
}

/** A few settings together, lined up with the writing around them. */
@Composable
private fun SetupGroup(content: @Composable () -> Unit) { Column(Modifier.fillMaxWidth()) { content() } }

/** Two of them: side by side on a wide screen, so both show without scrolling; one under the other on a phone. */
@Composable
private fun SetupPair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 720)
        Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            first(Modifier.weight(1f).fillMaxHeight()); second(Modifier.weight(1f).fillMaxHeight())
        }
    else { first(Modifier); second(Modifier) }
}

/** A switch worth noticing: in its own green outline, filled in a little while it's on. */
@Composable
private fun SetupSwitch(title: String, sub: String?, icon: ImageVector, on: Boolean, modifier: Modifier, set: (Boolean) -> Unit) {
    val c = LocalVw.current
    val shape = RoundedCornerShape(18.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(if (on) Good.copy(alpha = 0.13f) else Color.Transparent).border(2.dp, Good, shape)
        .clickable { set(!on) }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Good, modifier = Modifier.size(26.dp))
        Column(Modifier.padding(horizontal = 13.dp).weight(1f)) {
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (sub != null) Text(sub, color = c.sub, fontSize = 13.sp)
        }
        Switch(on, set)
    }
}

/** Any number of these, picked by tapping them. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SetupPicks(prefs: Prefs, options: List<Pair<String, String>>) {
    val c = LocalVw.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((label, key) in options) {
            // (unpaved roads are avoided unless you say otherwise, so that one starts ticked)
            val on = prefs.b(key, key == PreferenceKeys.AVOID_UNPAVED)
            Row(Modifier.clip(RoundedCornerShape(15.dp)).background(if (on) c.accent else c.tile).clickable { prefs.put(key, !on) }.padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (on) Icon(Icons.Rounded.Check, null, tint = onAccent(), modifier = Modifier.padding(end = 6.dp).size(18.dp))
                Text(label, color = if (on) onAccent() else c.text, fontSize = 14.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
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
private fun WelcomeStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    Text(L.t("Big, clear directions on a free 3D map, with lane guidance, speed limits and cameras, and routes and search that keep working with no signal."), color = c.text, fontSize = 16.sp)
    SetupGroup {
        val langs = listOf("auto" to L.t("Phone's language")) + L.choices
        val lang = prefs.s(PreferenceKeys.APP_LANG, "auto")
        var pick by rememberSaveable { mutableStateOf(false) }
        SItem(L.t("Language"), (langs.firstOrNull { it.first == lang } ?: langs[0]).second, onClick = { pick = !pick }) {
            Icon(if (pick) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = c.sub)
        }
        if (pick) WrappedChoices(langs, lang) { prefs.put(PreferenceKeys.APP_LANG, it); engine.setLanguage(it); pick = false }
        SChoice(L.t("Distance and speed"), listOf("mi" to L.t("Miles"), "km" to L.t("Kilometres")), if (engine.imperial) "mi" else "km") { prefs.put(PreferenceKeys.DISTANCE_UNIT, it) }
    }
    Text(L.t("Everything here can be changed later in Settings."), color = c.sub, fontSize = 13.sp)
}

/** What you drive and the roads you'd rather not: the start of Settings › Routes & vehicle and Fuel. */
@Composable
private fun DrivingStep(prefs: Prefs) {
    SetupGroup {
        SChoice(L.t("Vehicle"), listOf("car" to L.t("Car"), "lorry" to L.t("Lorry")), if (com.headunit.launcher.Vehicle.lorry) "lorry" else "car") { prefs.put(PreferenceKeys.VEHICLE, it) }
        SChoice(L.t("Your fuel"), listOf("E10" to L.t("Unleaded"), "E5" to L.t("Super"), "B7" to L.t("Diesel"), "E85" to L.t("Bioethanol (E85)"), "LPG" to L.t("LPG (Autogas)"), "EV" to L.t("Electric")),
            prefs.s(PreferenceKeys.FUEL_TYPE, "E10")) { prefs.put(PreferenceKeys.FUEL_TYPE, it) }
    }
    SetupGroup {
        SItem(L.t("Roads to avoid"))
        SetupPicks(prefs, listOf(L.t("Toll roads") to PreferenceKeys.AVOID_TOLL, L.t("Motorways") to PreferenceKeys.AVOID_MOTORWAY,
            L.t("Ferries") to PreferenceKeys.AVOID_FERRY, L.t("Unpaved roads") to PreferenceKeys.AVOID_UNPAVED))
    }
}

/** Day or night, the voice and the warnings most people ask about. */
@Composable
private fun LookStep(prefs: Prefs, engine: NavEngine) {
    SetupGroup {
        val th = prefs.s(PreferenceKeys.THEME, "auto")
        SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "day" to L.t("Day"), "night" to L.t("Night")), th) { prefs.put(PreferenceKeys.THEME, it) }
        SChoice(L.t("App theme"), listOf("dock" to L.t("Horizon"), "classic" to L.t("Classic")), if (com.headunit.launcher.AppLook.dock) "dock" else "classic") { prefs.put(PreferenceKeys.APP_STYLE, it) }
        SChoice(L.t("Spoken guidance"), listOf("0" to L.t("All"), "3" to L.t("Chimes for turns"), "1" to L.t("Alerts only"), "2" to L.t("Off")), engine.soundMode.toString()) { prefs.put(PreferenceKeys.SOUND_MODE, it.toInt()) }
    }
    SetupPair({ SetupSwitch(L.t("Speed camera warnings"), null, Icons.Rounded.PhotoCamera, prefs.b("cameras", true), it) { on -> prefs.put("cameras", on) } },
        { SetupSwitch(L.t("Warn when over the limit"), null, Icons.Rounded.Speed, prefs.b("speedwarn", true), it) { on -> prefs.put("speedwarn", on) } })
}

/** With Android Auto on the phone and the app not from Google Play: why it may not be listed there, the most asked question of all. */
@Composable
private fun AutoTip() {
    if (com.headunit.launcher.BuildConfig.STORE == "play") return
    val ctx = LocalContext.current
    val has = remember { try { ctx.packageManager.getPackageInfo("com.google.android.projection.gearhead", 0); true } catch (e: Exception) { false } }
    if (!has) return
    var open by rememberSaveable { mutableStateOf(false) }
    SetupGroup {
        SItem(L.t("Not showing in Android Auto?"), if (!open) null else
            L.t("1. In Android Auto's settings, tap Version repeatedly to unlock Developer settings, then turn on Unknown sources. ") +
            L.t("2. Force stop Android Auto and reconnect. 3. If it still isn't listed, install the app again with the free AAEnabler app, which most people need."), onClick = { open = !open }) {
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = LocalVw.current.sub)
        }
    }
}

@Composable
private fun KeyStep(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    // (the GitHub version: the map is free, so only the TomTom key)
    Text(L.t("Horizon Nav's map is free and needs no key. For online routes, the most accurate address search, live traffic and sharp satellite photos, add your own API key."), color = c.text, fontSize = 15.sp)
    Text(L.t("1. Go to developer.tomtom.com and sign up or log in\n2. Open your Dashboard (Keys) and copy your API key\n3. Paste it here"), color = c.sub, fontSize = 14.sp)
    var tk by remember { mutableStateOf(prefs.s(PreferenceKeys.API_KEY, "")) }
    SField(tk, { tk = it; prefs.setApiKey(it) }, placeholder = L.t("API key"), width = 560.dp, fill = true)
    if (tk.isBlank()) Text(L.t("Without it, routes come only from your downloaded offline pack, and search uses OpenStreetMap. You can add it later in Settings › Keys & accounts."), color = c.sub, fontSize = 13.sp)
    else SetupPoint(L.t("API key added"))
}

/** Horizon Maps on Play: Plus (opens the subscribe screen) or the free OpenStreetMap version (a country pack, next steps). */
@Composable
private fun PlusStep(onPlus: () -> Unit) {
    val c = LocalVw.current
    PlusChoice(onPlus = onPlus, onFree = {})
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
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    if (!typing) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(L.t("Search in"), color = c.sub, fontSize = 14.sp)
        Segmented(searchCountryOptions(engine), searchCountryValue(engine.prefs)) { engine.prefs.put(PreferenceKeys.COUNTRY, it); if (q.length >= 3) engine.search(q) }
    }
    for ((slot, label, icon) in listOf(Triple("home", L.t("Home"), Icons.Rounded.Home), Triple("work", L.t("Work"), Icons.Rounded.Work))) {
        if (typing && which != null && which != slot) continue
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
                        if (engine.keepable(p)) { engine.places.setSlot(slot, p); which = null; q = ""; engine.results = emptyList(); rev++ }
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
private fun PermissionStep(prefs: Prefs, engine: NavEngine) {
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
    if (!loc && tick > 0) Text(L.t("If the Allow button does nothing, the permission was turned down before: allow it in Settings › About & backup › App permissions."), color = c.sub, fontSize = 13.sp)
    // (off until it's switched on; left alone, the first report you make asks instead)
    if (com.headunit.launcher.SharedReportSync.available) SetupPair({
        SetupSwitch(L.t("Share my reports"), L.t("Your reports also show on other drivers' maps. Sends the type, place and direction only"), Icons.Rounded.Campaign,
            prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes", it) { engine.setShareReports(it) }
    }, {
        SetupSwitch(L.t("Show reports from other drivers"), showReportsText(prefs), Icons.Rounded.Groups,
            prefs.b(PreferenceKeys.SHARED_SHOW, true), it) { prefs.put(PreferenceKeys.SHARED_SHOW, it) }
    })
    val sync = com.headunit.launcher.SharedReportSync
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { sync.askPartner(prefs) } }
    if (sync.partnerSends(prefs) && prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes") {
        SetupSwitch(L.t("Share with Pusula Maps too"), L.t("Drivers using Pusula Maps, another navigation app, see your reports as well"), Icons.Rounded.Share,
            prefs.s(PreferenceKeys.SHARED_PARTNER, "") == "yes", Modifier) { engine.setShareReports(true, it) }
        // (left off here is an answer too, so it isn't asked again on the map)
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose {
            if (prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes" && prefs.s(PreferenceKeys.SHARED_PARTNER, "").isBlank()) prefs.put(PreferenceKeys.SHARED_PARTNER, "no") } }
    }
}
