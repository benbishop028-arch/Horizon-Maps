package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One change from the release notes, ready to show as its own card. */
internal class NoteItem(val kind: Int, val title: String, val desc: String, val icon: ImageVector)

/**
 * Turns release notes ("- Something: what it does" lines, maybe under "### 1.0.N" headings when several versions are shown) into
 * cards: sorted into new, improved and fixed by how each line starts, a bold headline (the part before the first colon, or the first
 * short clause) with the rest underneath, and an icon picked from what it's about.
 */
internal fun parseNotes(notes: String): List<NoteItem> {
    val out = ArrayList<NoteItem>()
    // a line that doesn't start with a dash carries on the bullet before it; "### New", "### Improved" and "### Fixed" headings
    // say which kind the bullets under them are (without one, it's worked out from how the line starts)
    val bullets = ArrayList<Pair<String, Int>>()
    var headKind = -1
    for (raw in notes.lines()) {
        val l = raw.trim()
        if (l.isEmpty()) continue
        if (l.startsWith("#")) {
            val h = l.trimStart('#').trim().lowercase()
            headKind = when { h.startsWith("new") || h.startsWith("added") || h.startsWith("nouv") -> 0; h.startsWith("improv") || h.startsWith("changed") || h.startsWith("amélior") -> 1; h.startsWith("fix") || h.startsWith("corrig") -> 2; else -> -1 }
            continue
        }
        if (l.startsWith("- ") || l.startsWith("* ") || l.startsWith("• ")) bullets += l.substring(2).trim() to headKind
        else if (bullets.isNotEmpty()) bullets[bullets.size - 1] = (bullets.last().first + " " + l) to bullets.last().second
        else bullets += l to headKind
    }
    for ((b0, hk) in bullets) {
        val b = b0.replace("**", "").replace("`", "").trim()
        if (b.isEmpty()) continue
        val low = b.lowercase()
        val kind = if (hk >= 0) hk else when {
            low.startsWith("fix") || low.startsWith("corrige") || low.startsWith("stop ") || low.startsWith("no more") || low.contains(" no longer ") && low.indexOf(" no longer ") < 40 -> 2
            low.startsWith("new") || low.startsWith("add") || low.startsWith("added") || low.startsWith("ajout") || low.startsWith("nouve") || low.contains(" new ") && low.indexOf(" new ") < 25 -> 0
            else -> 1
        }
        // the headline: before the first colon if that comes early, else the first short clause, else it all
        var title: String; var desc: String
        val colon = b.indexOf(": ")
        if (colon in 3..70) { title = b.substring(0, colon); desc = b.substring(colon + 2) }
        else if (b.length <= 75) { title = b.trimEnd('.'); desc = "" }
        else {
            val cut = listOf(". ", " (", ", ", " - ", " – ").map { b.indexOf(it) }.filter { it in 20..80 }.minOrNull()
            if (cut != null) { title = b.substring(0, cut); desc = b.substring(cut).trimStart('.', ',', ' ', '-', '–') }
            else { title = ""; desc = b }
        }
        desc = desc.trim()
        // "(it used to vanish…)" on its own reads better without the brackets
        if (desc.startsWith("(") && desc.endsWith(")")) desc = desc.substring(1, desc.length - 1)
        else if (desc.startsWith("(") && desc.endsWith(").")) desc = desc.substring(1, desc.length - 2) + "."
        desc = desc.replaceFirstChar { it.uppercase() }
        // (by its headline first: the rest often mentions other things too)
        out += NoteItem(kind, title.trim(), desc, iconFor(title.lowercase()).takeIf { it != Icons.Rounded.AutoAwesome } ?: iconFor(low))
    }
    return out.sortedBy { it.kind }
}

private fun iconFor(low: String): ImageVector = when {
    // fork FR : les mots français d'abord (les notes viennent de CHANGELOG.fr.md)
    low.contains("borne") || low.contains("recharge") || low.contains("batterie") -> Icons.Rounded.BatteryChargingFull
    low.contains("radar") || low.contains("limitation") || low.contains("vitesse") -> Icons.Rounded.Speed
    low.contains("bison") || low.contains("trafic") -> Icons.Rounded.Traffic
    low.contains("mise à jour") || low.contains("aaenabler") -> Icons.Rounded.SystemUpdate
    low.contains("itinéraire") || low.contains("étape") || low.contains("démo") -> Icons.Rounded.Route
    low.contains("carte") || low.contains("satellite") || low.contains("photo") || low.contains("flèche") || low.contains("3d") -> Icons.Rounded.Map
    low.contains("réglage") || low.contains("rapport") -> Icons.Rounded.Settings
    low.contains("android auto") || low.contains("car screen") -> Icons.Rounded.DirectionsCar
    low.contains("electric") || low.contains("charg") || low.contains("battery") -> Icons.Rounded.BatteryChargingFull
    low.contains("fuel") || low.contains("petrol") || low.contains("diesel") || low.contains("e85") -> Icons.Rounded.LocalGasStation
    low.contains("traffic") -> Icons.Rounded.Traffic
    low.contains("voice") || low.contains("spoken") || low.contains("say ") || low.contains("sound") -> Icons.Rounded.RecordVoiceOver
    low.contains("lane") || low.contains("turn") || low.contains("junction") || low.contains("roundabout") -> Icons.Rounded.TurnRight
    low.contains("camera") || low.contains("speed") || low.contains("limit") -> Icons.Rounded.Speed
    low.contains("route") || low.contains("toll") || low.contains("stop") -> Icons.Rounded.Route
    low.contains("offline") || low.contains("download") -> Icons.Rounded.CloudDownload
    low.contains("key") || low.contains("mapbox") || low.contains("tomtom") -> Icons.Rounded.VpnKey
    low.contains("update") || low.contains("what's new") -> Icons.Rounded.SystemUpdate
    low.contains("home") || low.contains("place") || low.contains("favourite") -> Icons.Rounded.Place
    low.contains("setting") -> Icons.Rounded.Settings
    low.contains("map") || low.contains("3d") || low.contains("satellite") || low.contains("building") -> Icons.Rounded.Map
    low.startsWith("fix") -> Icons.Rounded.Build
    else -> Icons.Rounded.AutoAwesome
}

/** One line of the card's list. */
private sealed interface NoteRow {
    class Head(val id: String, val kind: Int, val count: Int, val open: Boolean) : NoteRow
    class Ver(val build: Int, val date: String, val summary: String, val open: Boolean) : NoteRow
    class Item(val id: String, val item: NoteItem) : NoteRow
}

/**
 * The What's new card: what the update brought ([notes]), or with [all] every version's changes (from Settings). New comes first and
 * open; Improved and Fixed are folded under their counts when there's a lot, so the card isn't a wall of writing. Each change shows its
 * headline and two lines; a tap shows the rest. On a wide screen the title and button sit beside the list.
 */
@Composable
internal fun WhatsNewDialog(dark: Boolean, version: String, notes: String, all: List<com.headunit.launcher.ReleaseNotes.Version>, onClose: () -> Unit) {
    val v = navVw((if (dark) DarkVw else LightVw).copy(rich = com.headunit.launcher.AppLook.rich, dock = com.headunit.launcher.AppLook.dock))
    val conf = LocalConfiguration.current
    val wide = conf.screenWidthDp > conf.screenHeightDp && conf.screenWidthDp >= 640
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalVw provides v) { WhatsNewBody(version, notes, all, wide, onClose) }
    }
}

@Composable
internal fun WhatsNewBody(version: String, notes: String, all: List<com.headunit.launcher.ReleaseNotes.Version>, wide: Boolean, onClose: () -> Unit) {
    val v = LocalVw.current
    val conf = LocalConfiguration.current
    val items = remember(notes) { parseNotes(notes) }
    val maxH = (conf.screenHeightDp.dp - 32.dp).coerceAtLeast(240.dp)
    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(v.accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(L.t("What's new"), color = v.text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp)
                Text(version, color = v.sub, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
    val go: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(20.dp)).background(v.accent).pressClick(onClose), contentAlignment = Alignment.Center) {
            Text(L.t(if (all.isEmpty()) "Let's go" else "Close"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
    val shape = Look.card(28.dp)
    if (wide) Row(Modifier.width((conf.screenWidthDp.dp * 0.92f).coerceAtMost(980.dp)).height(maxH.coerceAtMost(620.dp)).clip(shape).background(v.surface).padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(0.32f).fillMaxHeight()) {
            header()
            if (items.isNotEmpty()) Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in 0..2) { val n = items.count { it.kind == k }; if (n > 0) KindCount(k, n) }
            }
            Spacer(Modifier.weight(1f))
            go()
        }
        Box(Modifier.weight(0.68f)) { WhatsNewList(items, all) }
    } else Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().widthIn(max = 560.dp).heightIn(max = maxH).clip(shape).background(v.surface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        header()
        Box(Modifier.weight(1f, fill = false)) { WhatsNewList(items, all) }
        go()
    }
}

/** New: green, Improved: blue, Fixed: amber (darker on the light card). */
@Composable
private fun kindTint(kind: Int): Color {
    val dark = LocalVw.current.dark
    return when (kind) { 0 -> if (dark) Color(0xFF6FE0A0) else Color(0xFF15803D); 1 -> if (dark) Color(0xFF7FB0FF) else Color(0xFF1D5FD1); else -> if (dark) Color(0xFFFFC46B) else Color(0xFFB45309) }
}

private fun kindName(kind: Int) = L.t(when (kind) { 0 -> "New"; 1 -> "Improved"; else -> "Fixed" })

@Composable
private fun KindCount(kind: Int, n: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("$n", color = kindTint(kind), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.widthIn(min = 28.dp))
        Text(kindName(kind), color = LocalVw.current.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** (Only the rows on the screen are made, so a long list opens at once on a slow head unit too.) */
@Composable
private fun WhatsNewList(items: List<NoteItem>, all: List<com.headunit.launcher.ReleaseNotes.Version>) {
    val v = LocalVw.current
    if (items.isEmpty() && all.isEmpty()) {
        Text(L.t("This version is installed and ready. The details of what changed aren't available right now."), color = v.text, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(4.dp))
        return
    }
    // what's been folded or opened by hand, by its row's name; anything else is as it starts
    val flipped = remember(items, all) { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val parsed = remember(all) { HashMap<Int, List<NoteItem>>() }
    val rows = remember(items, all, flipped.toMap()) {
        val out = ArrayList<NoteRow>()
        fun kinds(pre: String, list: List<NoteItem>) {
            for (k in 0..2) {
                val group = list.filter { it.kind == k }
                if (group.isEmpty()) continue
                val id = "$pre$k"
                val first = (0 until k).none { j -> list.any { it.kind == j } }
                val open = flipped[id] ?: (first || list.size <= 6)
                out += NoteRow.Head(id, k, group.size, open)
                if (open) group.forEachIndexed { i, it -> out += NoteRow.Item("$id-$i", it) }
            }
        }
        if (all.isEmpty()) kinds("n", items)
        else for ((i, ver) in all.withIndex()) {
            val list = parsed.getOrPut(ver.build) { parseNotes(ver.body) }
            val open = flipped["v${ver.build}"] ?: (i == 0)
            out += NoteRow.Ver(ver.build, ver.date, listOf(0, 1, 2).mapNotNull { k -> list.count { it.kind == k }.takeIf { it > 0 }?.let { "$it ${kindName(k).lowercase(L.locale)}" } }.joinToString(" · "), open)
            if (open) kinds("v${ver.build}-", list)
        }
        out
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows.size, key = { when (val r = rows[it]) { is NoteRow.Head -> r.id; is NoteRow.Ver -> "v${r.build}"; is NoteRow.Item -> r.id } },
            contentType = { rows[it].javaClass.simpleName }) { at ->
            when (val r = rows[at]) {
                is NoteRow.Head -> FoldRow(r.open, { flipped[r.id] = !r.open }) {
                    Text(kindName(r.kind), color = kindTint(r.kind), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("${r.count}", color = kindTint(r.kind), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 9.dp).clip(RoundedCornerShape(50)).background(kindTint(r.kind).copy(alpha = 0.16f)).padding(horizontal = 9.dp, vertical = 2.dp))
                }
                is NoteRow.Ver -> Box(Modifier.clip(RoundedCornerShape(18.dp)).background(v.tile)) { FoldRow(r.open, { flipped["v${r.build}"] = !r.open }) {
                    Column {
                        Text("1.0.${r.build}" + (if (r.date.isNotBlank()) " · ${r.date}" else ""), color = v.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(r.summary, color = v.sub, fontSize = 13.sp, maxLines = 1)
                    }
                } }
                is NoteRow.Item -> NoteCard(r.item, flipped[r.id] == true) { flipped[r.id] = flipped[r.id] != true }
            }
        }
    }
}

@Composable
private fun FoldRow(open: Boolean, onTap: () -> Unit, what: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onTap).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = what)
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = LocalVw.current.sub, modifier = Modifier.size(26.dp))
    }
}

/** One change: its picture, headline and the first two lines; [open]: all of it. */
@Composable
private fun NoteCard(it: NoteItem, open: Boolean, onTap: () -> Unit) {
    val v = LocalVw.current; val tint = kindTint(it.kind)
    var more by remember(it) { androidx.compose.runtime.mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(v.tile).clickable(enabled = more || open, onClick = onTap).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(it.icon, null, tint = tint, modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f)) {
            if (it.title.isNotBlank()) Text(it.title, color = v.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
            if (it.desc.isNotBlank()) Text(it.desc, color = v.sub, fontSize = 14.sp, lineHeight = 19.sp, maxLines = if (open) Int.MAX_VALUE else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                onTextLayout = { l -> if (!open && l.hasVisualOverflow != more) more = l.hasVisualOverflow }, modifier = Modifier.padding(top = if (it.title.isNotBlank()) 3.dp else 0.dp))
        }
    }
}

/** "3 new · 2 improved · 4 fixed", for the update card. */
internal fun notesSummary(notes: String): String {
    val items = parseNotes(notes)
    return listOf(0, 1, 2).mapNotNull { k -> items.count { it.kind == k }.takeIf { it > 0 }?.let { "$it ${kindName(k).lowercase(L.locale)}" } }.joinToString(" · ")
}

/** Asks the app to show the What's new card again (from Settings › Horizon Nav › Version, GitHub #149). */
internal object WhatsNewCard {
    var reopen by androidx.compose.runtime.mutableStateOf(false)
}
