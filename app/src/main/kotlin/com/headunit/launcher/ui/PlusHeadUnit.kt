package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.HereDevice
import com.headunit.launcher.L
import com.headunit.launcher.Plus
import com.headunit.launcher.PlusBilling
import com.headunit.launcher.Prefs

/**
 * Subscribing, from either button. Where HERE's traffic isn't allowed (a car head unit, or a tablet not yet seen running on its
 * battery), it says so and why before Google Play's own screen, so nobody pays for something this device won't show.
 */
@Composable
internal fun rememberPlusBuy(activity: () -> android.app.Activity?): (Plus.Offer) -> Unit {
    val ctx = LocalContext.current.applicationContext
    var asked by remember { mutableStateOf<Plus.Offer?>(null) }
    fun buy(o: Plus.Offer) { activity()?.let { PlusBilling.buy(it, o) } }
    asked?.let { o -> HeadUnitWarning(HereDevice.unsure(HereDevice.why), { asked = null }) { asked = null; buy(o) } }
    return { o ->
        try { HereDevice.check(ctx, Prefs(ctx)) } catch (e: Exception) { }
        if (HereDevice.allowed) buy(o) else asked = o
    }
}

@Composable
private fun HeadUnitWarning(maybeTablet: Boolean, onNo: () -> Unit, onYes: () -> Unit) {
    val c = LocalVw.current
    @Composable fun line(text: String) = Text(text, color = c.sub, fontSize = 15.sp, lineHeight = 21.sp)
    @Composable fun button(text: String, fill: Color, words: Color, modifier: Modifier, onClick: () -> Unit) =
        Box(modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(18.dp)).background(fill).pressClick(onClick).padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(text, color = words, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    Dialog(onDismissRequest = onNo) {
        // (scrolls: a head unit's screen is short and wide)
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LookDialogTitle(L.t("Live traffic won't work on this device"))
            line(if (maybeTablet) L.t("The app can't tell yet whether this is a tablet or a car head unit. HERE, who supply the traffic, don't allow it on screens built into a car.")
                else L.t("This looks like a car head unit. HERE, who supply the traffic, don't allow it on screens built into a car."))
            line(L.t("Better address search is off here too. The rest of Plus works."))
            line(L.t("On your phone, including through Android Auto, you get everything."))
            if (maybeTablet) line(L.t("If this is a tablet, live traffic turns on once the app has seen it running on battery."))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                button(L.t("Not now"), c.tile, c.text, Modifier.weight(1f), onNo)
                button(L.t("Subscribe anyway"), c.accent, onAccent(), Modifier.weight(1f), onYes)
            }
        }
    }
}
