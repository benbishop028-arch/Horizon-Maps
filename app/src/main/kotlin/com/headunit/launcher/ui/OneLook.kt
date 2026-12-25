package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L

/**
 * The one look every panel shares (so the app feels made as one, not put together from bits): one set of corner sizes, the same
 * spacing, one header with the same round ✕, and the same grab handle on sheets. Use these rather than picking new numbers.
 */
object Look {
    /** Big panels and sheets (map options, routes, stops, the report menu...): their corners. */
    val PANEL = 28.dp
    /** Cards that sit on the map (turn card, trip card, place card, the camera, parking and planned-trip cards...). 24, as the turn
     *  card has had for a while (20 looked a little square there). */
    val CARD = 24.dp
    /** Rows, tiles and fields inside a panel. */
    val TILE = 14.dp
    /** Inside every panel, and between its parts. */
    val PAD = 18.dp
    val GAP = 14.dp
    /** The round ✕ (and any round header button). */
    val HEAD_BTN = 44.dp
    private val panel0 = RoundedCornerShape(PANEL)
    private val sheet0 = RoundedCornerShape(topStart = PANEL, topEnd = PANEL)
    private val card0 = RoundedCornerShape(CARD)
    private val tile0 = RoundedCornerShape(TILE)
    // (Horizon: rounder)
    private val dockSheet = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    private val dockCard = RoundedCornerShape(30.dp)
    private val dockTile = RoundedCornerShape(18.dp)
    val PanelShape: RoundedCornerShape @Composable @ReadOnlyComposable get() = if (LocalVw.current.dock) dockCard else panel0
    val SheetShape: RoundedCornerShape @Composable @ReadOnlyComposable get() = if (LocalVw.current.dock) dockSheet else sheet0
    val CardShape: RoundedCornerShape @Composable @ReadOnlyComposable get() = if (LocalVw.current.dock) dockCard else card0
    val TileShape: RoundedCornerShape @Composable @ReadOnlyComposable get() = if (LocalVw.current.dock) dockTile else tile0
    /** A card with corners of its own size: [r] as before, or the Horizon theme's. */
    @Composable @ReadOnlyComposable
    fun card(r: androidx.compose.ui.unit.Dp): RoundedCornerShape = if (LocalVw.current.dock) dockCard else RoundedCornerShape(r)

    /** Text sizes: only these (big number, title, panel title, body, small line, the smallest anything may be). */
    val T_HUGE = 40.sp
    val T_BIG = 26.sp
    val T_TITLE = 20.sp
    val T_BODY = 17.sp
    val T_SUB = 15.sp
    val T_MIN = 13.sp
    /** Map buttons and action tiles: at least this big to tap (a head unit gets [BTN_CAR]). */
    val BTN = 56.dp
    val BTN_CAR = 72.dp
    /** An action tile in a sheet (icon over a word): its height. */
    val ACT_H = 64.dp
}

/**
 * An action tile in a sheet: an icon over one word, the same size as its neighbours ([Modifier.weight] them in a Row).
 * [fill] colours the whole tile (End is red); otherwise it's a plain tile with the icon in [tint].
 */
@Composable
internal fun LookAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier,
                        tint: androidx.compose.ui.graphics.Color = LocalVw.current.accent, fill: androidx.compose.ui.graphics.Color? = null,
                        onClick: () -> Unit) {
    val c = LocalVw.current
    val fg = if (fill != null) androidx.compose.ui.graphics.Color.White else c.text
    Column(modifier.height(Look.ACT_H).clip(Look.TileShape).background(fill ?: c.tile).pressClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = if (fill != null) fg else tint, modifier = Modifier.size(24.dp))
        Text(label, color = fg, fontSize = Look.T_MIN, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp))
    }
}

/** The round header button: the ✕ by default. [carTag]: on the car screen, taps come through Android Auto. */
@Composable
internal fun LookRoundButton(onClick: () -> Unit, desc: String = L.t("Close"), carTag: String? = null, car: Boolean = false,
                             content: @Composable () -> Unit = { Icon(Icons.Rounded.Close, desc, tint = LocalVw.current.text, modifier = Modifier.size(22.dp)) }) {
    val c = LocalVw.current
    Box(Modifier.size(Look.HEAD_BTN).clip(btnShape(c.rich, Look.HEAD_BTN)).background(c.tile).pressClick(onClick)
        .then(if (car && carTag != null) Modifier.carTap(carTag, onClick) else Modifier), contentAlignment = Alignment.Center) { content() }
}

/**
 * A panel's header: an optional picture on the left, the title (20, bold) with an optional grey line under it, any extra buttons,
 * then the round ✕ at the end ([onClose] null: none).
 */
@Composable
internal fun LookHeader(title: String, sub: String? = null, onClose: (() -> Unit)? = null, modifier: Modifier = Modifier,
                        closeTag: String? = null, car: Boolean = false, lead: (@Composable () -> Unit)? = null,
                        trailing: @Composable RowScope.() -> Unit = {}) {
    val c = LocalVw.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (lead != null) lead()
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!sub.isNullOrBlank()) Text(sub, color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
        if (onClose != null) LookRoundButton(onClose, carTag = closeTag, car = car)
    }
}

/** The grab handle at the top of a sheet that comes up from the bottom. */
@Composable
internal fun LookHandle(modifier: Modifier = Modifier) {
    Box(modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(LocalVw.current.line))
}

/**
 * The one pop-up look: its picture in a tinted circle, then the title (20, bold). Put at the top of every dialog, so they all start
 * the same way.
 */
@Composable
internal fun LookDialogTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
                             tint: androidx.compose.ui.graphics.Color = LocalVw.current.accent, sub: String? = null) {
    val c = LocalVw.current
    Column {
        if (icon != null) Box(Modifier.padding(bottom = 12.dp)) { PlaceBadge(icon, tint, 48.dp, 24.dp, 0.16f) }
        Text(title, color = c.text, fontSize = Look.T_TITLE, fontWeight = FontWeight.Bold)
        if (!sub.isNullOrBlank()) Text(sub, color = c.sub, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** A pop-up's main action: a big full-width button (red for something that can't be undone), greyed while it can't be used yet. */
@Composable
internal fun LookPrimaryButton(text: String, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    val c = LocalVw.current
    val bg = if (danger) androidx.compose.ui.graphics.Color(0xFFD93025) else c.accent
    Box(Modifier.fillMaxWidth().height(52.dp).clip(pillShape(c.rich, 52.dp)).background(if (enabled) bg else bg.copy(alpha = 0.35f))
        .then(if (enabled) Modifier.pressClick(onClick) else Modifier), contentAlignment = Alignment.Center) {
        Text(text, color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp))
    }
}

/** A pop-up's other actions (Cancel, Later…): plain words in the accent colour, full width under the main button. */
@Composable
internal fun LookTextButton(text: String, onClick: () -> Unit) {
    val c = LocalVw.current
    Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(23.dp)).pressClick(onClick), contentAlignment = Alignment.Center) {
        Text(text, color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The bottom of every pop-up: the main button, then any others under it. */
@Composable
internal fun LookDialogButtons(primary: String, onPrimary: () -> Unit, enabled: Boolean = true, danger: Boolean = false,
                               others: List<Pair<String, () -> Unit>> = emptyList()) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LookPrimaryButton(primary, enabled, danger, onPrimary)
        for ((t, go) in others) LookTextButton(t, go)
    }
}

/**
 * The room under what's in a panel along the bottom edge of the screen: [min], or the phone's own navigation strip where that is
 * taller. (Not both, which made the panel taller than it needs to be.)
 */
@Composable
internal fun Modifier.footRoom(min: androidx.compose.ui.unit.Dp): Modifier =
    windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).union(WindowInsets(bottom = min)))
