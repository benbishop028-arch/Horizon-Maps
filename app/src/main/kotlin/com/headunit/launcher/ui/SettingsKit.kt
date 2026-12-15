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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** A titled card holding a few related settings. */
@Composable
internal fun SGroup(title: String? = null, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        if (title != null) Text(title.uppercase(), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
        // the same card look as the map screen: soft surface with a hairline edge
        // (the Horizon theme: a soft shadow, as the cards on the map have)
        Column(Modifier.fillMaxWidth().then(if (c.rich) Modifier.shadow(5.dp, Look.CardShape) else Modifier).clip(Look.CardShape).background(c.panel)
            .padding(horizontal = 18.dp, vertical = 6.dp).animateContentSize(), content = content)
        if (footer != null) Text(footer, color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp))
    }
}

/** The setting picked from the settings search: it scrolls into view and glows for a moment. */
internal val LocalSettingHighlight = androidx.compose.runtime.compositionLocalOf<String?> { null }

/** One setting: a title (and an optional line under it) on the left, its control on the right. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SItem(title: String, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).then(hlMod).then(if (onClick != null) Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp),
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
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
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
    val on = prefs.b(key, def)
    if (sign == null) { SItem(title, sub, onClick = { prefs.put(key, !on) }) { Switch(on, { prefs.put(key, it) }) }; return }
    // the road sign the warning shows on screen, beside its switch (#621)
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        AlertSign(com.headunit.launcher.AlertInfo(sign, ""), 34.dp)
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).padding(start = 12.dp)) {
            SItem(title, sub, onClick = { prefs.put(key, !on) }) { Switch(on, { prefs.put(key, it) }) }
        }
    }
}

/** A row of choices in a rounded track, with the chosen one filled. */
@Composable
internal fun Segmented(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.clip(pillShape(c.rich, 40.dp)).background(c.tile).horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(3.dp)) {
        for ((k, label) in options) {
            val sel = k == value
            val bg by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.accent.copy(alpha = 0f), androidx.compose.animation.core.tween(180), label = "seg")
            val fg by androidx.compose.animation.animateColorAsState(if (sel) (if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White) else c.text, androidx.compose.animation.core.tween(180), label = "segT")
            Box(
                Modifier.clip(pillShape(c.rich, 34.dp)).background(bg).clickable { onPick(k) }.padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = fg, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** A choice between a few options. Short lists sit on the right; longer ones go under the title. */
@Composable
internal fun SChoice(title: String, options: List<Pair<String, String>>, value: String, sub: String? = null, wrap: Boolean = false, onPick: (String) -> Unit) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    val long = options.size > 3 || options.sumOf { it.second.length } > (if (narrow) 12 else 26)
    if (!long) SItem(title, sub) { Segmented(options, value, onPick) }
    else Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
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
private fun WrappedChoices(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((k, label) in options) {
            val sel = k == value
            Box(Modifier.clip(RoundedCornerShape(50)).background(if (sel) c.accent else c.tile).clickable { onPick(k) }.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(label, color = if (sel) (if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White) else c.text, fontSize = 14.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** A slider with its value shown beside it; the value is saved when you let go. */
@Composable
internal fun SSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String, sub: String? = null, steps: Int = 0, reset: Float? = null, live: Boolean = false, ends: Pair<String, String>? = null, onDone: (Int) -> Unit) {
    val c = LocalVw.current
    var v by remember(title, value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        SItem(title, sub) {
            Text("${v.roundToInt()}$unit", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (reset != null && v.roundToInt() != reset.roundToInt()) SButton(L.t("Reset")) { v = reset; onDone(reset.roundToInt()) }
        }
        Slider(
            value = v, onValueChange = { v = it; if (live) onDone(it.roundToInt()) }, onValueChangeFinished = { onDone(v.roundToInt()) },
            valueRange = range, steps = steps,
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
    val fg = if (danger) Bad else if (primary) (if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White) else c.text
    Box(Modifier.clip(pillShape(c.rich, 38.dp)).background(bg)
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
internal fun SField(value: String, onChange: (String) -> Unit, placeholder: String = "", password: Boolean = false, number: Boolean = false, width: Dp = 360.dp, fill: Boolean = false) {
    val c = LocalVw.current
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
        modifier = if (fill) Modifier.widthIn(max = width).fillMaxWidth() else Modifier.width(width),
    )
}

/** A setting that is a text box under its title. */
@Composable
internal fun SFieldItem(title: String, value: String, sub: String? = null, placeholder: String = "", password: Boolean = false, number: Boolean = false, onChange: (String) -> Unit) {
    var v by remember(title, value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, sub)
        SField(v, { v = it; onChange(it) }, placeholder, password, number, width = 460.dp, fill = true)
    }
}

/** A line of explanation inside a group. */
@Composable
internal fun SNote(text: String) {
    Text(text, color = LocalVw.current.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
}


/** A row of colour dots to pick from; the chosen one has a ring and a tick. */
@Composable
internal fun SColours(title: String, options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, options.firstOrNull { it.first.equals(value, true) }?.second)
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((hex, name) in options) {
                val col = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Gray }
                val sel = hex.equals(value, true)
                Box(
                    Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .border(if (sel) 3.dp else 1.dp, if (sel) c.accent else c.line, androidx.compose.foundation.shape.CircleShape)
                        .padding(if (sel) 5.dp else 3.dp).clip(androidx.compose.foundation.shape.CircleShape).background(col)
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
@Composable
internal fun SPictureChoice(
    title: String, sub: String?, options: List<Pair<String, String>>, value: String,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(id: String, c: Vw) -> Unit, onPick: (String) -> Unit,
) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, sub)
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
