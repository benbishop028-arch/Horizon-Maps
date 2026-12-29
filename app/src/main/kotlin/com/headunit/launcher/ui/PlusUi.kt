package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.L
import com.headunit.launcher.Plus
import com.headunit.launcher.PlusBilling

// Horizon Maps Plus (Play edition only, once the key server is set up): the subscribe screen, the setup choice between Plus and
// the free OpenStreetMap version, and the banner at the top of Settings. Laid out as the mockup agreed on 18 November.

private val PlusBlue = Color(0xFF3C7BFF)

private fun android.content.Context.activity(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
    return null
}

/** Google Play's own page for managing (or cancelling) the subscription. */
internal fun openPlusManage(ctx: android.content.Context) {
    try {
        ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://play.google.com/store/account/subscriptions?sku=${PlusBilling.PRODUCT_ID}&package=${ctx.packageName}"))
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { }
}

/** The subscribe screen: what Plus adds over the free version, the two plans, and the free trial. */
@Composable
internal fun PlusDialog(onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val conf = LocalConfiguration.current
    var plan by remember { mutableStateOf("monthly") }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = if (conf.screenWidthDp >= 720) 820.dp else 460.dp).fillMaxWidth().padding(16.dp).heightIn(max = (conf.screenHeightDp.dp - 32.dp).coerceAtLeast(240.dp))
                .clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(PlusBlue.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = PlusBlue, modifier = Modifier.size(22.dp))
                }
                Text(L.t("Horizon Maps Plus"), color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
            }
            val traffic = L.t("Live traffic")
            val extra = listOf(traffic, L.t("Routes anywhere, with nothing to download"), L.t("See how many chargers are free right now"), L.t("Share your trip live"), L.t("More 3D cars and map themes"))
            val both = listOf(L.t("Full 3D map with landmarks"), L.t("Directions with lanes"), L.t("Offline maps, routes and search"), L.t("Speed cameras and limits"), L.t("Satellite view"), L.t("Android Auto"))
            // what Plus adds, then what everyone has
            val lists: @Composable () -> Unit = {
                Text(L.t("Horizon Maps is free to use. Plus adds a few extras."), color = c.sub, fontSize = 14.sp)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PlusBlue.copy(alpha = 0.12f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(L.t("What Plus adds"), color = PlusBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    for (x in extra) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Check, null, tint = PlusBlue, modifier = Modifier.size(18.dp)); Column(Modifier.padding(start = 10.dp)) {
                        Text(x, color = c.text, fontSize = 15.sp)
                        if (x == traffic) Text(L.t("On phones and Android Auto. Not on car head units"), color = c.sub, fontSize = 12.sp)
                    } }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(L.t("Always free"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    for (x in both) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Check, null, tint = Good, modifier = Modifier.size(16.dp)); Text(x, color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp)) }
                }
            }
            val buy: @Composable () -> Unit = {
                if (Plus.active) {
                    Text(L.t("Plus is on. Thank you for supporting Horizon Maps!"), color = Good, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    SButton(L.t("Manage in Google Play")) { openPlusManage(ctx) }
                } else if (Plus.offers.isEmpty()) {
                    Text(Plus.problem.ifBlank { L.t("Getting prices from Google Play…") }, color = c.sub, fontSize = 14.sp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (o in Plus.offers) {
                            val sel = o.plan == plan
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (sel) PlusBlue.copy(alpha = 0.14f) else c.tile)
                                .border(if (sel) 2.dp else 1.dp, if (sel) PlusBlue else c.line, RoundedCornerShape(14.dp)).clickable { plan = o.plan }.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(o.price, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(if (o.plan == "yearly") L.t("a year · save 20%") else L.t("a month"), color = c.sub, fontSize = 12.sp)
                            }
                        }
                    }
                    val pick = Plus.offers.firstOrNull { it.plan == plan } ?: Plus.offers.first()
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(PlusBlue).clickable {
                        ctx.activity()?.let { PlusBilling.buy(it, pick) }
                    }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text(if (pick.trialDays > 0) L.t("Start {0}-day free trial", pick.trialDays) else L.t("Subscribe"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(L.t("Renews automatically. Cancel any time in Google Play, and you keep everything that's free."), color = c.sub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(L.t("Close"), color = c.sub, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).clickable(onClick = onClose).padding(8.dp))
            }
            // (on a wide screen the prices sit beside the lists, so nobody has to scroll to find them)
            if (conf.screenWidthDp >= 720) Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(12.dp)) { lists() }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { buy() }
            } else { lists(); buy() }
        }
    }
}

/** First-run setup: Plus or the free version. */
@Composable
internal fun PlusChoice(onPlus: () -> Unit, onFree: () -> Unit) {
    val c = LocalVw.current
    val monthly = Plus.offers.firstOrNull { it.plan == "monthly" }?.price
    ChoiceCard(Icons.Rounded.AutoAwesome, L.t("Horizon Maps Plus"), if (monthly != null) L.t("from {0} a month", monthly) else "",
        L.t("Adds routes with nothing to download, live chargers, trip sharing, and more cars and themes."), Plus.active, PlusBlue, onPlus)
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
            Text(if (Plus.active) L.t("Horizon Maps Plus is on") else L.t("Get Horizon Maps Plus"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(if (Plus.active) L.t("Thanks for subscribing · tap to manage") else L.t("Routes with nothing to download, live chargers and more"), color = c.sub, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = PlusBlue, modifier = Modifier.size(20.dp))
    }
}
