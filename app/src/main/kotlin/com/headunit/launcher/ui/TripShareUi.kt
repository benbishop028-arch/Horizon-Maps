package com.headunit.launcher.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.TripShare

/** While a trip is shared: a green strip on the trip card, like a warning's. Tap it to send the link again. */
/** [yields]: gives its place to a warning while one shows (a wide screen is too short for both under the turn card). */
@Composable
internal fun TripShareStrip(engine: NavEngine, yields: Boolean = false) {
    AnimatedVisibility(TripShare.on != null && !(yields && (engine.alert != null || engine.faster != null)), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF16452A)).clickable { engine.tripShareOpen = true }.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0x4034C759)), contentAlignment = Alignment.Center) { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF34C759))) }
            Text(L.t("Sharing your trip"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Box(Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).pressClick { TripShare.stop(engine.prefs, false) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(L.t("Stop"), color = Color(0xFF8CF0A8), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/** The panel Share trip opens: what the link shows, then Android's own share menu; in landscape a code to scan (head units have no texting). */
@Composable
internal fun TripSharePanel(engine: NavEngine, portrait: Boolean) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val close = { engine.tripShareOpen = false }
    val url = TripShare.on?.url
    var sendWhenReady by remember { mutableStateOf(false) }
    // (off each time: the link itself only ever shows the town. An address HERE found may not be passed on, so there's no choice then)
    var naming by remember { mutableStateOf(false) }
    val going0 = engine.dest?.takeIf { it.name.isNotBlank() && !com.headunit.launcher.HereSearch.from(it) && !com.headunit.launcher.HereSearch.gave(it.pos) }?.name.orEmpty()
    fun words(link: String) = TripShare.message(link, engine.eta?.arrive.orEmpty(), if (naming) going0 else "")
    fun send(link: String) {
        try {
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words(link)), L.t("Send link")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            close()
        } catch (e: Exception) { engine.toast(L.t("No messaging app available"), 3000) }
    }
    LaunchedEffect(portrait) { TripShare.failed = false; if (!portrait) engine.startTripShare() }
    LaunchedEffect(url, sendWhenReady) { if (url != null && sendWhenReady) { sendWhenReady = false; send(url) } }
    LaunchedEffect(TripShare.failed) { if (TripShare.failed) sendWhenReady = false }
    // (the trip ended with this open)
    val going by remember { derivedStateOf { engine.route != null } }
    LaunchedEffect(going) { if (!going) close() }
    androidx.activity.compose.BackHandler { close() }
    val quiet = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(quiet, null) { close() }) {
        Column((if (portrait) Modifier.align(Alignment.BottomCenter).fillMaxWidth().panel(12.dp, Look.SheetShape, c.surface) else Modifier.align(Alignment.Center).padding(16.dp).width(540.dp).panel(12.dp, Look.PanelShape, c.surface))
            .clickable(quiet, null) { }.verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("Share your trip"), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { close() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, L.t("Close"), tint = c.sub) }
            }
            if (portrait) {
                Text(L.t("Send someone a link. They can watch your trip in any web browser, with no app or account."), color = c.sub, fontSize = 16.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
                Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(c.tile).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(L.t("Your message"), color = c.sub, fontSize = 13.sp)
                    Text(words(url?.removePrefix("https://") ?: "…"), color = c.text, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 2.dp))
                }
                if (going0.isNotEmpty()) Row(Modifier.fillMaxWidth().clickable { naming = !naming }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(L.t("Say where I'm going"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (naming) L.t("Whoever gets the message can read this") else L.t("Off. Only the arrival time is sent"), color = c.sub, fontSize = 14.sp)
                    }
                    Switch(naming) { naming = it }
                }
                Fact(Icons.Rounded.MyLocation, L.t("They can see"), L.t("Where you are, the town you're going to and when you'll arrive"))
                Fact(Icons.Rounded.Schedule, L.t("It stops by itself"), L.t("When you arrive or end the trip, and after 8 hours at most"))
                Fact(Icons.Rounded.VisibilityOff, L.t("Then it's deleted"), L.t("Only your latest position is kept, never where you've been"))
                if (TripShare.failed) Problem()
                Box(Modifier.fillMaxWidth().padding(top = 18.dp).height(56.dp).clip(RoundedCornerShape(19.dp)).background(c.accent).pressClick {
                    if (url != null) send(url) else { sendWhenReady = true; engine.startTripShare() }
                }, contentAlignment = Alignment.Center) {
                    if (TripShare.starting) CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Send, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text(L.t("Send link"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                Spacer(Modifier.footRoom(18.dp))
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    val qr = remember(url) { url?.let { donateQr(it, 400) } }
                    Box(Modifier.size(176.dp).clip(RoundedCornerShape(18.dp)).background(if (qr != null) Color.White else c.tile).padding(8.dp), contentAlignment = Alignment.Center) {
                        if (qr != null) Image(qr, null, Modifier.fillMaxSize(), filterQuality = FilterQuality.None)
                        else if (TripShare.failed) Icon(Icons.Rounded.CloudOff, null, tint = c.sub, modifier = Modifier.size(44.dp))
                        else CircularProgressIndicator(color = c.accent, modifier = Modifier.size(40.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (TripShare.failed) Problem() else {
                            Text(L.t("Scan this with your phone, then send the link to someone."), color = c.text, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                            Text(L.t("Only your latest position is kept, never where you've been"), color = c.sub, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                        Row(Modifier.padding(top = 14.dp).height(48.dp).clip(RoundedCornerShape(17.dp)).background(c.tile).pressClick { if (url != null) send(url) else if (TripShare.failed) engine.startTripShare() }.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (TripShare.failed) Icons.Rounded.Refresh else Icons.Rounded.Send, null, tint = c.text, modifier = Modifier.size(20.dp))
                            Text(L.t(if (TripShare.failed) "Try again" else "Send from this screen"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 18.sp, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Problem() = Text(L.t("Sharing couldn't start. Check your internet connection and try again."), color = Warn, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 12.dp))

@Composable
private fun Fact(icon: ImageVector, title: String, text: String) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(c.tile), contentAlignment = Alignment.Center) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(22.dp)) }
        Column(Modifier.padding(start = 14.dp)) {
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(text, color = c.sub, fontSize = 14.sp, lineHeight = 18.sp)
        }
    }
}
