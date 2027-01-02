package com.headunit.launcher.ui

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Map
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.HereDevice
import com.headunit.launcher.L
import com.headunit.launcher.Plus
import com.headunit.launcher.PlusBilling
import com.headunit.launcher.PlusModels

// Horizon Plus (Play edition only, once the key server is set up): the subscribe screen, the setup choice between Plus and
// the free OpenStreetMap version, and the banner at the top of Settings. The page is laid out as the mockup agreed on 29 December.

private val PlusBlue = Color(0xFF3C7BFF)

private fun android.content.Context.activity(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
    return null
}

/** Works out whether this is a phone or a car's screen, for what Plus has here, and asks Google Play for the prices until they're in. */
@Composable
private fun KnowDevice() {
    val ctx = LocalContext.current.applicationContext
    androidx.compose.runtime.LaunchedEffect(Unit) { try { HereDevice.check(ctx, com.headunit.launcher.Prefs(ctx)) } catch (e: Exception) { }
        PlusBilling.look(now = true)
        while (Plus.offers.isEmpty()) { kotlinx.coroutines.delay(10_000); PlusBilling.look(now = true) }
    }
}

/** Google Play's own page for managing (or cancelling) the subscription. */
internal fun openPlusManage(ctx: android.content.Context) {
    try {
        ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://play.google.com/store/account/subscriptions?sku=${PlusBilling.PRODUCT_ID}&package=${ctx.packageName}"))
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { }
}

/** The subscribe page, laid out as Settings is: what Plus adds, what is free for everyone, and the two plans, always in sight. */
@Composable
internal fun PlusDialog(onClose: () -> Unit) {
    val c = LocalVw.current
    val wide = LocalConfiguration.current.let { it.screenWidthDp >= 720 && it.screenWidthDp > it.screenHeightDp }
    // (HERE's traffic and addresses aren't allowed on a screen fitted in a car, so they aren't offered as this device's own there)
    // (in the first-time setup nothing has looked at which kind of device this is yet: a phone was shown the head unit's page)
    KnowDevice()
    val here = HereDevice.allowed
    var plan by remember { mutableStateOf("monthly") }
    val traffic: @Composable () -> Unit = {
        SGroup(L.t("Traffic"), L.t("On phones and Android Auto. Not on car head units")) {
            PlusRow(Icons.Rounded.Traffic, PlusOrange, L.t("Live traffic"), L.t("Slow roads are coloured on the map"))
            PlusRow(Icons.Rounded.Schedule, PlusOrange, L.t("Arrival times with traffic"), L.t("Delays ahead are added to your time left"))
            PlusRow(Icons.Rounded.AltRoute, PlusOrange, L.t("Faster routes"), L.t("Suggests another way when it saves time"))
        }
    }
    val routes: @Composable () -> Unit = {
        SGroup(if (here) L.t("Search and routes") else L.t("Routes")) {
            if (here) PlusRow(Icons.Rounded.PinDrop, PlusMap, L.t("Better address search"), L.t("Finds many more house numbers"))
            PlusRow(Icons.Rounded.Route, PlusMap, L.t("Routes without downloads"), L.t("No need to download an area first"))
        }
    }
    val more: @Composable () -> Unit = {
        SGroup(L.t("More")) {
            PlusRow(Icons.Rounded.EvStation, PlusGreen, L.t("Live chargers"), L.t("How many are free now, on supported networks"))
            PlusRow(Icons.Rounded.ShareLocation, PlusTeal, L.t("Live trip sharing"), L.t("A link with your position and arrival time"))
            PlusRow(Icons.Rounded.Palette, PlusGrey, L.t("More cars and map themes"), L.t("{0} extra 3D cars and {1} extra themes", 8, 6))
            PlusRow(Icons.Rounded.AutoAwesome, PlusGrey, L.t("4 exclusive 3D models"), PlusModels.models.joinToString(" · ") { L.t(it.name) })
        }
    }
    val free: @Composable () -> Unit = {
        SGroup(L.t("Always free")) {
            SRow { Text(listOf(L.t("Full 3D map with landmarks"), L.t("Directions with lanes"), L.t("Offline maps, routes and search"), L.t("Speed cameras and limits"), L.t("Satellite view"), L.t("Android Auto")).joinToString(" · "),
                color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(vertical = 12.dp)) }
        }
    }
    val away: @Composable () -> Unit = {
        SGroup(L.t("On your phone and Android Auto"), L.t("On phones and Android Auto. Not on car head units")) {
            SRow { Text(listOf(L.t("Live traffic"), L.t("Arrival times with traffic"), L.t("Faster routes"), L.t("Better address search")).joinToString(" · "), color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(vertical = 12.dp)) }
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(c.bg).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(c.tile).pressClick(onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, L.t("Back"), tint = c.text, modifier = Modifier.size(24.dp))
                }
                Text(L.t("Horizon Plus"), color = c.onBg, fontSize = Look.T_BIG, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
            }
            // (on a wide screen the plans are beside the list; on a phone they stay at the bottom while it scrolls)
            if (wide) Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { if (here) traffic(); routes(); more() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Column(Modifier.fillMaxWidth().clip(Look.CardShape).background(c.panel).padding(16.dp)) { PlusPlans(plan) { plan = it } }
                    Column(Modifier.padding(top = 14.dp)) { if (!here) away(); free() }
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    if (here) traffic(); routes(); more(); if (!here) away(); free()
                }
                Column(Modifier.fillMaxWidth().clip(Look.SheetShape).background(c.panel).padding(16.dp)) { PlusPlans(plan) { plan = it } }
            }
        }
    }
}

// (the colours of the icons in the list of Settings)
private val PlusOrange = Color(0xFFF08C00)
private val PlusMap = Color(0xFF3D77F8)
private val PlusGreen = Color(0xFF34A853)
private val PlusTeal = Color(0xFF12A4B4)
private val PlusGrey = Color(0xFF7C8599)

@Composable
private fun PlusRow(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, title: String, sub: String) {
    val c = LocalVw.current
    SRow { Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(tint), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(23.dp)) }
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(title, color = c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold)
            Text(sub, color = c.sub, fontSize = 13.sp)
        }
    } }
}

/** The two plans and the button, or that Plus is on. */
@Composable
private fun PlusPlans(plan: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val buy = rememberPlusBuy { ctx.activity() }
    @Composable fun big(text: String, primary: Boolean, onClick: () -> Unit) = Box(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(15.dp)).background(if (primary) c.accent else c.tile).pressClick(onClick)
        .padding(horizontal = 12.dp, vertical = 13.dp), contentAlignment = Alignment.Center) { Text(text, color = if (primary) onAccent() else c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
    if (Plus.active) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Good, modifier = Modifier.size(24.dp))
            Text(L.t("Plus is on. Thank you for supporting Horizon Maps!"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
        }
        big(L.t("Manage in Google Play"), false) { openPlusManage(ctx) }
        return
    }
    if (Plus.offers.isEmpty()) { Text(Plus.problem.ifBlank { L.t("Getting prices from Google Play…") }, color = c.sub, fontSize = 14.sp); return }
    val pick = Plus.offers.firstOrNull { it.plan == plan } ?: Plus.offers.first()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.tile).padding(3.dp)) {
        for (o in Plus.offers) {
            val on = o === pick; val fg = if (on) onAccent() else c.text
            Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if (on) c.accent else Color.Transparent).clickable { onPick(o.plan) }.padding(horizontal = 6.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(o.price, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(if (o.plan == "yearly") Plus.yearWords(L.t("a year · save 20%"), Plus.saving(Plus.offers)) else L.t("a month"), color = fg, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
    big(if (pick.trialDays > 0) L.t("Start {0}-day free trial", pick.trialDays) else L.t("Subscribe"), true) { buy(pick) }
    Text(if (pick.trialDays <= 0) L.t("Renews automatically. Cancel any time in Google Play, and you keep everything that's free.")
        else if (pick.plan == "yearly") L.t("Then {0} a year. Cancel any time in Google Play.", pick.price) else L.t("Then {0} a month. Cancel any time in Google Play.", pick.price),
        color = c.sub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 9.dp))
}

/** What it costs a month ("from" only when there is another plan too); blank until Google Play has said. */
internal fun plusPrice(): String {
    val m = Plus.offers.firstOrNull { it.plan == "monthly" }?.price ?: return ""
    return if (Plus.offers.size > 1) L.t("from {0} a month", m) else L.t("{0} a month", m)
}

/** What Plus adds, inside the setup's own card. As the mockup agreed on 30 December. */
@Composable
internal fun PlusInSetup() {
    KnowDevice()
    val here = HereDevice.allowed
    val c = LocalVw.current
    // (a grey panel on the setup's white card, as the choices are)
    Column(Modifier.fillMaxWidth().clip(Look.CardShape).background(c.tile).padding(horizontal = 14.dp, vertical = 2.dp).clipToBounds()) { androidx.compose.runtime.CompositionLocalProvider(LocalRowLines provides true) {
        // (moved up by a line's height: the first row's hairline is cut off)
        Column(Modifier.fillMaxWidth().offset(y = (-1).dp)) {
        if (here) {
            PlusRow(Icons.Rounded.Traffic, PlusOrange, L.t("Live traffic"), L.t("On the map and in your arrival times"))
            PlusRow(Icons.Rounded.AltRoute, PlusOrange, L.t("Faster routes"), L.t("Suggests another way when it saves time"))
            PlusRow(Icons.Rounded.PinDrop, PlusMap, L.t("Better address search"), L.t("Finds many more house numbers"))
        }
        PlusRow(Icons.Rounded.Route, PlusMap, L.t("Routes without downloads"), L.t("No need to download an area first"))
        PlusRow(Icons.Rounded.EvStation, PlusGreen, L.t("Live chargers"), L.t("How many are free now, on supported networks"))
        PlusRow(Icons.Rounded.ShareLocation, PlusTeal, L.t("Live trip sharing"), L.t("A link with your position and arrival time"))
        PlusRow(Icons.Rounded.Palette, PlusGrey, L.t("More cars and map themes"), L.t("{0} extra 3D cars and {1} extra themes", 8, 6))
        PlusRow(Icons.Rounded.AutoAwesome, PlusGrey, L.t("4 exclusive 3D models"), PlusModels.models.joinToString(" · ") { L.t(it.name) })
    } } }
    if (!here) Text(L.t("Live traffic") + " · " + L.t("Better address search") + ": " + L.t("On phones and Android Auto. Not on car head units"), color = c.sub, fontSize = 13.sp)
}

/** The buttons under it: subscribe, or back to the choice. */
@Composable
internal fun PlusSetupButtons(onClose: () -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current
    var plan by remember { mutableStateOf("monthly") }
    val buy = rememberPlusBuy { ctx.activity() }
    // (with a yearly plan as well: the same two to choose from as on the full page)
    if (Plus.offers.size > 1) PlusPlans(plan) { plan = it }
    else {
        val o = Plus.offers.firstOrNull()
        if (o == null) Text(Plus.problem.ifBlank { L.t("Getting prices from Google Play…") }, color = c.sub, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        else {
            LookPrimaryButton(if (o.trialDays > 0) L.t("Start {0}-day free trial", o.trialDays) else L.t("Subscribe")) { buy(o) }
            Text(if (o.trialDays > 0) L.t("Then {0} a month. Cancel any time in Google Play.", o.price) else L.t("Renews automatically. Cancel any time in Google Play, and you keep everything that's free."),
                color = c.sub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 7.dp))
        }
    }
    LookTextButton(L.t("Not now"), onClick = onClose)
}

/** First-run setup: Plus or the free version. */
@Composable
internal fun PlusChoice(onPlus: () -> Unit, onFree: () -> Unit) {
    val c = LocalVw.current
    KnowDevice()
    ChoiceCard(Icons.Rounded.AutoAwesome, L.t("Horizon Plus"), plusPrice(),
        if (HereDevice.allowed) L.t("Adds live traffic, faster routes, better address search, and routes with nothing to download.") else L.t("Adds routes with nothing to download, live chargers, trip sharing, and more cars and themes."), Plus.active, PlusBlue, onPlus)
    ChoiceCard(Icons.Rounded.Map, L.t("Free"), "", L.t("Full 3D map, directions, search and satellite. Download your area to plan routes. Upgrade any time."), !Plus.active, Good, onFree)
    @Suppress("UNUSED_VARIABLE") val unused = c
}

@Composable
private fun ChoiceCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, tag: String, sub: String, on: Boolean, tint: Color, onClick: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) tint.copy(alpha = 0.12f) else c.tile)
        .border(if (on) 2.dp else 1.dp, if (on) tint else c.line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp).weight(1f))
            if (tag.isNotBlank()) Text(tag, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(tint).padding(horizontal = 8.dp, vertical = 2.dp))
            if (on) Icon(Icons.Rounded.Check, null, tint = tint, modifier = Modifier.padding(start = 6.dp).size(18.dp))
        }
        Text(sub, color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** The top of Settings on Play: Plus, or how to get it. */
@Composable
internal fun PlusBanner(onClick: () -> Unit) {
    val c = LocalVw.current
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(18.dp))
            .background(PlusBlue.copy(alpha = if (c.dark) 0.14f else 0.10f)).border(1.dp, PlusBlue.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(PlusBlue.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = PlusBlue, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(if (Plus.active) L.t("Horizon Plus is on") else L.t("Get Horizon Plus"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(if (Plus.active) L.t("Thanks for subscribing · tap to manage") else L.t("Routes with nothing to download, live chargers and more"), color = c.sub, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = PlusBlue, modifier = Modifier.size(20.dp))
    }
}
