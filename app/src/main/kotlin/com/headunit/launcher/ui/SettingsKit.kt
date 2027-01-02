package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Prefs
import kotlin.math.roundToInt

// Building blocks for the settings screen: rounded groups of rows, in the same soft style as the map screen.

/** Writing on the accent colour: white, or dark on a pale one (Classic's at night). */
@Composable
internal fun onAccent(): Color = if (LocalVw.current.accent.luminance() > 0.35f) Color(0xFF10131C) else Color.White

/** Inside a group: its rows are parted by hairlines (each row draws one along its top; the first one's is cut off by the group). */
internal val LocalRowLines = androidx.compose.runtime.staticCompositionLocalOf { false }

/** The hairline along the top of a setting's row, when it's directly in a group. */
@Composable
internal fun Modifier.rowLine(): Modifier {
    if (!LocalRowLines.current) return this
    val col = LocalVw.current.line
    return drawBehind { drawRect(col, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
}

/** The parts of one setting that stand on several lines (a title, then its slider): one hairline above them all, none between. */
@Composable
internal fun SRow(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.rowLine().fillMaxWidth().then(modifier)) {
        val me = this
        androidx.compose.runtime.CompositionLocalProvider(LocalRowLines provides false, LocalMore provides null) { me.content() }
    }
}

/** A titled card holding a few related settings. With nothing in it to show (see [MorePage]) it isn't there at all. */
@Composable
internal fun SGroup(title: String? = null, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalVw.current
    val page = LocalMore.current
    // (settings of this group that are in the page's other part: its footer goes with those under More settings)
    val away = remember(page) { HashSet<String>() }
    androidx.compose.ui.layout.Layout(content = {
        // the same card look as the map screen: soft surface with a hairline edge
        // (the Horizon theme: a soft shadow, as the cards on the map have)
        Box(Modifier.fillMaxWidth().then(if (c.rich || !c.dark) Modifier.shadow(if (c.rich) 5.dp else 2.dp, Look.CardShape) else Modifier).clip(Look.CardShape).background(c.panel)
            .padding(horizontal = 18.dp, vertical = 4.dp).clipToBounds()) {
            // (moved up by a line's height: the first row's hairline is cut off)
            Column(Modifier.fillMaxWidth().offset(y = (-1).dp).animateContentSize()) {
                val me = this
                androidx.compose.runtime.CompositionLocalProvider(LocalRowLines provides true, LocalAway provides away) { me.content() }
            }
        }
        Box(Modifier.fillMaxWidth()) { if (title != null) Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 8.dp)) }
        Box(Modifier.fillMaxWidth()) { if (footer != null && (page == null || page.rest || away.isEmpty())) Text(footer, color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)) }
    }) { ms, cons ->
        val loose = cons.copy(minHeight = 0)
        val card = ms[0].measure(loose)
        if (page != null && card.height <= 10.dp.roundToPx()) layout(cons.maxWidth, 0) { }
        else {
            val head = ms[1].measure(loose); val foot = ms[2].measure(loose)
            layout(cons.maxWidth, head.height + card.height + foot.height + 14.dp.roundToPx()) { head.place(0, 0); card.place(0, head.height); foot.place(0, head.height + card.height) }
        }
    }
}

// ---- a page's basics, and the rest under More settings

/**
 * One of the two parts a long settings page is drawn in: its basics ([rest] false: the settings titled in [basics], and any you've
 * changed), and under More settings everything else ([rest] true). Both draw the whole page; each setting shows in only one of them.
 */
internal class MorePage(private val basics: Set<String>, val rest: Boolean, private val state: State = State()) {
    /** Kept while the page is open. */
    class State {
        /** Whether each setting was changed when the page opened: changing one doesn't move it from under your finger. */
        val changed = HashMap<String, Boolean>()
        /** Everything under More settings, for its count. */
        val away = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    }
    val more: Int get() = state.away.values.sum()
    fun has(title: String, changed: Boolean): Boolean = (title in basics || state.changed.getOrPut(title) { changed }) != rest
    fun away(title: String, n: Int = 1) { if (!rest && title !in state.away) state.away[title] = n }
    fun other() = MorePage(basics, !rest, state)
}

/** The part of the page being drawn; null draws everything (short pages, Show all settings, and the inside of a row). */
internal val LocalMore = androidx.compose.runtime.compositionLocalOf<MorePage?> { null }
private val LocalAway = androidx.compose.runtime.staticCompositionLocalOf<MutableSet<String>?> { null }

/** Whether the setting called [title] belongs to the page's other part. [changed]: it isn't as the app came. */
@Composable
internal fun elsewhere(title: String, changed: Boolean = false): Boolean {
    val p = LocalMore.current ?: return false
    if (p.has(title, changed)) return false
    LocalAway.current?.add(title); p.away(title)
    return true
}

/** Something that isn't a plain setting: only with the page's basics. */
@Composable
internal fun OnBasics(content: @Composable () -> Unit) {
    if (LocalMore.current?.rest != true) androidx.compose.runtime.CompositionLocalProvider(LocalMore provides null) { content() }
}

/** Something that isn't a plain setting ([n] of them, called [title]): only under More settings. */
@Composable
internal fun OnMore(title: String, n: Int = 1, content: @Composable () -> Unit) {
    val p = LocalMore.current
    if (p?.rest == false) { LocalAway.current?.add(title); if (n > 0) p.away(title, n); return }
    androidx.compose.runtime.CompositionLocalProvider(LocalMore provides null) { content() }
}

/** The row that opens the rest of a page. */
@Composable
internal fun MoreRow(open: Boolean, n: Int, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 18.dp).clip(Look.CardShape).background(c.accent.copy(alpha = 0.12f)).clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Tune, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(L.t(if (open) "Fewer settings" else "More settings"), color = c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold)
            Text(if (open) L.t("Show just the basics") else L.t("{0} more on this page", n), color = c.sub, fontSize = 13.sp)
        }
        androidx.compose.material3.Icon(if (open) androidx.compose.material.icons.Icons.Rounded.KeyboardArrowUp else androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown, null, tint = c.accent, modifier = Modifier.size(26.dp))
    }
}

/** The setting picked from the settings search: it scrolls into view and glows for a moment. */
internal val LocalSettingHighlight = androidx.compose.runtime.compositionLocalOf<String?> { null }

/** One setting: a title (and an optional line under it) on the left, its control on the right. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SItem(title: String, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    if (elsewhere(title)) return
    val c = LocalVw.current
    // (the settings search names a setting in English: it matches here in whichever language the screen is in)
    val hl = LocalSettingHighlight.current?.let { it == title || L.t(it) == title } == true
    var hlMod: Modifier = Modifier
    if (hl) {
        val req = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
        val glow = remember { androidx.compose.animation.core.Animatable(0f) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(380)   // let the section finish sliding in first
            try { req.bringIntoView() } catch (e: Exception) { }
            glow.animateTo(1f, androidx.compose.animation.core.tween(250))
            kotlinx.coroutines.delay(900)
            glow.animateTo(0f, androidx.compose.animation.core.tween(900))
        }
        hlMod = Modifier.bringIntoViewRequester(req).clip(RoundedCornerShape(14.dp)).drawBehind { drawRect(c.accent.copy(alpha = 0.18f * glow.value)) }
    }
    // (fjanakovic: with long words, or buttons, the title was squeezed to one word or letter per line. The buttons now sit beside the
    // title only while it keeps at least half the width; otherwise they go on their own line under it, wrapping if they need to)
    androidx.compose.ui.layout.Layout(
        content = {
            Column {
                Text(title, color = c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.Medium)
                if (!sub.isNullOrBlank()) Text(sub, color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            }
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) { trailing() }
        },
        modifier = Modifier.rowLine().fillMaxWidth().heightIn(min = 60.dp).then(hlMod).then(if (onClick != null) Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp),
    ) { ms, cons ->
        val w = cons.maxWidth
        val gap = 14.dp.roundToPx()
        val tr = ms[1].measure(androidx.compose.ui.unit.Constraints(maxWidth = w))
        val roomLeft = if (tr.width == 0) w else w - tr.width - gap
        val beside = roomLeft >= minOf(w, maxOf(150.dp.roundToPx(), w / 2))
        if (beside) {
            val tx = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = roomLeft.coerceAtLeast(0)))
            val h = maxOf(tx.height, tr.height, cons.minHeight)
            layout(w, h) {
                tx.placeRelative(0, (h - tx.height) / 2)
                tr.placeRelative(w - tr.width, (h - tr.height) / 2)
            }
        } else {
            val tx = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = w))
            val top = 8.dp.roundToPx()
            val h = maxOf(tx.height + top + tr.height, cons.minHeight)
            layout(w, h) {
                tx.placeRelative(0, 0)
                tr.placeRelative(0, tx.height + top)
            }
        }
    }
}

/** A setting whose controls are too wide to sit beside its title (three buttons on a phone): the title on top, the controls on their own line under it, wrapping. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SItemStacked(title: String, sub: String? = null, controls: @Composable () -> Unit) {
    if (elsewhere(title)) return
    val c = LocalVw.current
    SRow(Modifier.padding(vertical = 8.dp)) {
        Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (!sub.isNullOrBlank()) Text(sub, color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
        androidx.compose.foundation.layout.FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { controls() }
    }
}

/** An on/off setting stored under [key]. The whole row can be tapped. */
@Composable
internal fun SToggle(prefs: Prefs, title: String, key: String, def: Boolean, sub: String? = null, sign: String? = null) {
    if (elsewhere(title, prefs.b(key, def) != def)) return
    val on = prefs.b(key, def)
    if (sign == null) { SItem(title, sub, onClick = { prefs.put(key, !on) }) { Switch(on, { prefs.put(key, it) }) }; return }
    // the road sign the warning shows on screen, beside its switch (#621)
    SRow { androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        AlertSign(com.headunit.launcher.AlertInfo(sign, ""), 34.dp)
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).padding(start = 12.dp)) {
            SItem(title, sub, onClick = { prefs.put(key, !on) }) { Switch(on, { prefs.put(key, it) }) }
        }
    } }
}

/** A row of choices in a rounded track, with the chosen one filled. */
@Composable
internal fun Segmented(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(c.tile).horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(3.dp)) {
        for ((k, label) in options) {
            val sel = k == value
            val bg by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.accent.copy(alpha = 0f), androidx.compose.animation.core.tween(180), label = "seg")
            val fg by androidx.compose.animation.animateColorAsState(if (sel) onAccent() else c.text, androidx.compose.animation.core.tween(180), label = "segT")
            Box(
                Modifier.clip(RoundedCornerShape(13.dp)).background(bg).clickable { onPick(k) }.padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = fg, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** A choice between a few options. Short lists sit on the right; longer ones go under the title. */
@Composable
internal fun SChoice(title: String, options: List<Pair<String, String>>, value: String, sub: String? = null, wrap: Boolean = true, def: String? = null, onPick: (String) -> Unit) {
    if (elsewhere(title, def != null && value != def)) return
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    val long = options.size > 3 || options.sumOf { it.second.length } > (if (narrow) 12 else 26)
    if (!long) SItem(title, sub) { Segmented(options, value, onPick) }
    else SRow(Modifier.padding(bottom = 12.dp)) {
        SItem(title, sub)
        if (wrap) WrappedChoices(options, value, onPick) else Segmented(options, value, onPick)
    }
}

/**
 * The choices as separate pills that wrap onto more lines ([SChoice] with wrap): several long names in one scrolling strip ran
 * off the side of a phone with nothing to say there were more (Top right, on Speed position on the car screen, went unseen).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun WrappedChoices(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((k, label) in options) {
            val sel = k == value
            Box(Modifier.clip(RoundedCornerShape(15.dp)).background(if (sel) c.accent else c.tile).clickable { onPick(k) }.padding(horizontal = 15.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(label, color = if (sel) onAccent() else c.text, fontSize = 14.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Where a percentage sits on a slider with 100% in the middle (0 to 1), and back again, in the slider's own steps counted from 100%. */
internal object SliderScale {
    fun place(v: Float, lo: Float, hi: Float): Float = (if (v <= 100f) 0.5f * (v - lo) / (100f - lo) else 0.5f + 0.5f * (v - 100f) / (hi - 100f)).coerceIn(0f, 1f)
    fun value(p: Float, lo: Float, hi: Float, steps: Int): Float {
        val raw = if (p <= 0.5f) lo + (100f - lo) * p * 2f else 100f + (hi - 100f) * (p - 0.5f) * 2f
        val step = if (steps > 0) (hi - lo) / (steps + 1) else 1f
        return (100f + Math.round((raw - 100f) / step) * step).coerceIn(lo, hi)
    }
}

/** A slider with its value shown beside it; the value is saved when you let go. */
@Composable
internal fun SSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String, sub: String? = null, steps: Int = 0, reset: Float? = null, live: Boolean = false, ends: Pair<String, String>? = null, onDone: (Int) -> Unit) {
    if (elsewhere(title, reset != null && value.roundToInt() != reset.roundToInt())) return
    val c = LocalVw.current
    var v by remember(title, value) { mutableStateOf(value) }
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(title, sub) {
            Text("${v.roundToInt()}$unit", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (reset != null && v.roundToInt() != reset.roundToInt()) SButton(L.t("Reset")) { v = reset; onDone(reset.roundToInt()) }
        }
        // a percentage with 100% inside its range has 100% in the middle of the bar, on every such slider, each half covering its own side
        val centred = unit == "%" && range.start < 100f && range.endInclusive > 100f
        Slider(
            value = if (centred) SliderScale.place(v, range.start, range.endInclusive) else v,
            onValueChange = { v = if (centred) SliderScale.value(it, range.start, range.endInclusive, steps) else it; if (live) onDone(v.roundToInt()) },
            onValueChangeFinished = { onDone(v.roundToInt()) },
            valueRange = if (centred) 0f..1f else range, steps = if (centred) 0 else steps,
            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile),
        )
        // (what each end means, under the slider)
        if (ends != null) androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
            Text(ends.first, color = c.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(ends.second, color = c.sub, fontSize = 12.sp)
        }
    }
}

/** A rounded button: plain, filled (primary) or red (danger). */
@Composable
internal fun SButton(text: String, primary: Boolean = false, danger: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    val bg = if (danger) Bad.copy(alpha = 0.16f) else if (primary) c.accent else c.tile
    val fg = if (danger) Bad else if (primary) onAccent() else c.text
    Box(Modifier.clip(RoundedCornerShape(15.dp)).background(bg)
        .pressClick(onClick).padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        if (icon == null) Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        else androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** A text box for a key, number or address. */
@Composable
internal fun SField(value: String, onChange: (String) -> Unit, placeholder: String = "", password: Boolean = false, number: Boolean = false, width: Dp = 360.dp, fill: Boolean = false, onlyTapped: Boolean = false) {
    val c = LocalVw.current
    // ([onlyTapped]: the keyboard waits for a tap, on pages with places to pick from under the box: Android gives the first box the focus by itself, #802)
    val gate = remember { SearchGate() }
    TextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(placeholder, color = c.sub) },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.tile, unfocusedContainerColor = c.tile,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = c.accent,
        ),
        // [fill]: as wide as there is room for, up to [width] (so it fits a portrait screen too)
        modifier = (if (fill) Modifier.widthIn(max = width).fillMaxWidth() else Modifier.width(width)).then(if (onlyTapped) Modifier.opensSearch(gate).onlyWhenAsked(gate).onFocusChanged { if (!it.isFocused) gate.asked = false } else Modifier),
    )
}

/** A typed number with a point for its decimals and plain digits, however it's written where you live: "5,4" is 5.4 (it was read as 54, #939). */
internal fun numberTyped(t: String): String {
    val d = buildString { for (ch in t) when { ch.isDigit() -> append(Character.digit(ch, 10)); ch == '.' || ch == ',' || ch == '٫' -> append('.') } }
    val i = d.indexOf('.')
    return if (i < 0) d else d.substring(0, i + 1) + d.substring(i + 1).replace(".", "")
}

/** A setting that is a text box under its title. */
@Composable
internal fun SFieldItem(title: String, value: String, sub: String? = null, placeholder: String = "", password: Boolean = false, number: Boolean = false, onChange: (String) -> Unit) {
    if (elsewhere(title)) return
    var v by remember(title) { mutableStateOf(value) }
    // (a number is kept as you type it until you leave the box: written back each time in its saved form, "5.0" came out as "5." or blank
    // and the cursor jumped, #939)
    var typing by remember(title) { mutableStateOf(false) }
    LaunchedEffect(value, typing) { if (!typing || !number) v = value }
    SRow(Modifier.padding(bottom = 12.dp).onFocusChanged { typing = it.hasFocus }) {
        SItem(title, sub)
        SField(v, { v = it; onChange(if (number) numberTyped(it) else it) }, placeholder, password, number, width = 460.dp, fill = true)
    }
}

/** A line of explanation inside a group. */
@Composable
internal fun SNote(text: String) {
    if (LocalMore.current?.rest == false) return
    Text(text, color = LocalVw.current.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
}


/** Colours to pick from, on as many lines as they need; the chosen one has a ring and a tick. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SColours(title: String, options: List<Pair<String, String>>, value: String, def: String? = null, onPick: (String) -> Unit) {
    if (elsewhere(title, def != null && !value.equals(def, true))) return
    val c = LocalVw.current
    SRow(Modifier.padding(bottom = 12.dp)) {
        SItem(title, options.firstOrNull { it.first.equals(value, true) }?.second)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((hex, name) in options) {
                val col = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Gray }
                val sel = hex.equals(value, true)
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(16.dp))
                        .border(if (sel) 3.dp else 1.dp, if (sel) c.accent else c.line, RoundedCornerShape(16.dp))
                        .padding(if (sel) 5.dp else 1.dp).clip(RoundedCornerShape(if (sel) 11.dp else 15.dp)).background(col)
                        .clickable { onPick(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (sel) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, name, tint = if (col.luminance() > 0.6f) Color(0xFF14171C) else Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}


/**
 * A choice shown as small pictures, for options that are hard to picture from words (lane styles, where the speed sits, the arrow).
 * [draw] paints option [id]'s picture.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SPictureChoice(
    title: String, sub: String?, options: List<Pair<String, String>>, value: String,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(id: String, c: Vw) -> Unit, onPick: (String) -> Unit,
) {
    if (elsewhere(title)) return
    val c = LocalVw.current
    SRow(Modifier.padding(bottom = 12.dp)) {
        SItem(title, sub)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((id, label) in options) {
                val sel = id == value
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) c.accent.copy(alpha = 0.14f) else c.tile)
                        .border(2.dp, if (sel) c.accent else Color.Transparent, RoundedCornerShape(14.dp))
                        .pressClick { onPick(id) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    androidx.compose.foundation.Canvas(Modifier.size(width = 96.dp, height = 64.dp).clip(RoundedCornerShape(8.dp))) { draw(id, c) }
                    Text(label, color = if (sel) c.accent else c.text, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
