package com.headunit.launcher.ui

import com.headunit.launcher.L

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Google Play's page for joining the open test, which then leads to the store. */
internal const val PLAY_TEST_URL = "https://play.google.com/apps/testing/com.headunit.nav.play"

/**
 * Whether anyone can install it yet: the repository's play-test.txt says "everyone" once Google has approved the open test, so the
 * invitation appears without an app update. (Versions from the closed test look for "open" there, so that stays the first word.)
 * No signal, or anything unexpected, is no.
 */
internal fun playTestOpen(): Boolean = try {
    if (com.headunit.launcher.Net.offline) false else {
        val c = java.net.URL("https://raw.githubusercontent.com/${com.headunit.launcher.BuildConfig.UPDATE_REPO}/main/play-test.txt")
            .openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 6000; c.readTimeout = 6000
        c.setRequestProperty("User-Agent", "HorizonNav/1.0")
        try { c.responseCode == 200 && openToAll(c.inputStream.bufferedReader().use { it.readText() }) }
        finally { try { c.disconnect() } catch (e: Exception) { } }
    }
} catch (e: Throwable) { false }
internal fun openToAll(text: String): Boolean = "everyone" in text.lowercase()

private fun openInvite(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        android.widget.Toast.makeText(ctx, L.t("There's no web browser on this unit. Scan the code with your phone instead."), android.widget.Toast.LENGTH_LONG).show()
    }
}

/** How the card was closed: "later" (show again in a few days), "never", or "done" (they went to install it). */
internal enum class InviteClose { LATER, NEVER, DONE }

/**
 * The GitHub edition's invitation to Horizon Maps on Google Play, now anyone can join: what's different there, one button, a QR code
 * of its page for head units without a browser, "Not now" and "Don't show again". Wide (two panes) in landscape, one column in portrait.
 */
@Composable
internal fun PlayInviteDialog(dark: Boolean, onClose: (InviteClose) -> Unit) {
    val v = if (dark) DarkVw else LightVw
    val ctx = LocalContext.current
    val conf = LocalConfiguration.current
    val wide = conf.screenWidthDp > conf.screenHeightDp && conf.screenWidthDp >= 640
    val blue = if (dark) Color(0xFF8FB6FF) else Color(0xFF1F5FBF)
    val headBg = if (dark) Color(0xFF1F2E46) else Color(0xFFE2ECFB)
    val headText = if (dark) Color(0xFFD3DDEB) else Color(0xFF2C3E5C)
    val qr = remember { donateQr(PLAY_TEST_URL, 400) }
    Dialog(onDismissRequest = { onClose(InviteClose.LATER) }, properties = DialogProperties(usePlatformDefaultWidth = !wide)) {
        val shape = RoundedCornerShape(28.dp)
        val maxH = (conf.screenHeightDp.dp - 32.dp).coerceAtLeast(240.dp)
        val head: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(headBg).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(blue.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Shop, null, tint = blue, modifier = Modifier.size(24.dp))
                }
                Text(L.t("Horizon Maps is on Google Play"), color = v.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp)
                Text(L.t("It's in open testing, so anyone can try it. It's this app under its Play name, installed separately, so this one stays as it is."),
                    color = headText, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        val what: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for ((icon, s) in listOf(Icons.Rounded.DirectionsCar to L.t("Shows in Android Auto by itself"), Icons.Rounded.Update to L.t("Updated by Google Play"),
                        Icons.Rounded.Key to L.t("No API key. Live traffic comes with Horizon Plus, a paid extra"))) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(icon, null, tint = blue, modifier = Modifier.size(24.dp))
                            FitText(s, v.text, 15f, lines = 5, center = false)
                        }
                    }
                }
                // (a phone can just tap the button: the code is for a head unit)
                if (qr != null && conf.screenWidthDp >= 600) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(116.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)) {
                        Image(qr, L.t("QR code for Google Play"), Modifier.size(104.dp), filterQuality = FilterQuality.None)
                    }
                    Text(L.t("Scan with your phone"), color = v.sub, fontSize = 12.sp, lineHeight = 15.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp).width(124.dp))
                }
            }
        }
        val buttons: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { openInvite(ctx, PLAY_TEST_URL); onClose(InviteClose.DONE) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = blue, contentColor = if (dark) Color(0xFF0E1B30) else Color.White)) {
                    Text(L.t("Open Google Play"), fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(L.t("Not now"), color = v.sub, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClose(InviteClose.LATER) }.padding(8.dp))
                    Text(L.t("Don't show again"), color = v.sub, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClose(InviteClose.NEVER) }.padding(8.dp))
                }
            }
        }
        if (wide) {
            val cardW = (conf.screenWidthDp.dp * 0.88f).coerceAtMost(980.dp)
            Row(Modifier.width(cardW).heightIn(max = maxH).clip(shape).background(v.surface).border(1.dp, v.line, shape).padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(Modifier.weight(0.45f)) { head() }
                Column(Modifier.weight(0.55f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) { what(); buttons() }
            }
        } else {
            Column(Modifier.fillMaxWidth().heightIn(max = maxH).clip(shape).background(v.surface).border(1.dp, v.line, shape).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) { head(); what(); buttons() }
        }
    }
}
