package com.headunit.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine

/** OpenStreetMap's own page for leaving a note, opened at [p]. */
internal fun osmNoteUrl(p: LL): String =
    String.format(java.util.Locale.US, "https://www.openstreetmap.org/note/new?lat=%.6f&lon=%.6f#map=18/%.6f/%.6f", p.lat, p.lon, p.lat, p.lon)

private const val TOMTOM_FIX = "https://www.tomtom.com/mapshare/tools"

internal fun hasBrowser(ctx: Context): Boolean = try {
    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/")).addCategory(Intent.CATEGORY_BROWSABLE).resolveActivity(ctx.packageManager) != null
} catch (e: Exception) { false }

/** A mistake on the map: told to the people who make it, on their own page. The app itself sends nothing. */
@Composable
internal fun FixMapDialog(engine: NavEngine, at: LL, onClose: () -> Unit) = Dialog(onDismissRequest = onClose) { FixMapPanel(engine.hasKey, at, onClose) }

@Composable
internal fun FixMapPanel(tomtom: Boolean, at: LL, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    fun open(url: String) {
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
        onClose()
    }
    Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LookDialogTitle(L.t("Something wrong on the map?"), Icons.Rounded.Edit)
        Text(L.t("The map is made by volunteers at OpenStreetMap. Leave them a note at this spot, saying what's wrong."), color = c.text, fontSize = 15.sp)
        if (tomtom) Text(L.t("Routes with your API key use TomTom's own map, so tell TomTom about a wrong route. You need a free TomTom account."), color = c.sub, fontSize = 14.sp)
        LookDialogButtons(L.t("Open OpenStreetMap"), { open(osmNoteUrl(at)) },
            others = listOfNotNull(if (tomtom) L.t("Tell TomTom") to { open(TOMTOM_FIX) } else null, L.t("Close") to onClose))
    }
}
