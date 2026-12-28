package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.Clock
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PlannedReminder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

/** Picks a day and time: to leave on a route planned from somewhere else ("Schedule route"), or to [arrive] by on one from here. */
@Composable
internal fun WhenDialog(engine: NavEngine, arrive: Boolean, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.padding(16.dp)) { WhenCard(engine, arrive, onClose) }
    }
}

private val ROW = 46.dp
private const val DAYS = 14

@Composable
internal fun WhenCard(engine: NavEngine, arrive: Boolean, onClose: () -> Unit) {
    val c = LocalVw.current
    val trip = ((engine.route?.time ?: 0.0) * 1000).toLong()
    // the first time offered: the one already chosen under Leave, or half an hour (to arrive: an hour and the drive) from now
    val first = remember {
        Calendar.getInstance().apply {
            timeInMillis = if (!arrive && engine.departAtMs > System.currentTimeMillis()) engine.departAtMs else System.currentTimeMillis() + (if (arrive) 60 * 60_000L + trip else 30 * 60_000L)
            add(Calendar.MINUTE, 4); set(Calendar.MINUTE, get(Calendar.MINUTE) / 5 * 5); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
    }
    val today = remember { Calendar.getInstance() }
    fun midnight(from: Calendar, days: Int) = (from.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_YEAR, days) }
    var day by remember { mutableIntStateOf((0 until DAYS).firstOrNull { PlannedReminder.sameDay(midnight(today, it).timeInMillis, first.timeInMillis) } ?: 0) }
    // where the wheels are this moment (what the button takes), and where they last came to rest (what the card shows: nothing on it
    // changes while one is spinning)
    val live = remember { intArrayOf(first.get(Calendar.HOUR_OF_DAY), first.get(Calendar.MINUTE)) }
    var rest by remember { mutableIntStateOf(live[0] * 60 + live[1]) }
    fun at(d: Int, mins: Int) = midnight(today, d).apply { set(Calendar.HOUR_OF_DAY, mins / 60); set(Calendar.MINUTE, mins % 60) }.timeInMillis
    val ms = remember(day, rest) { at(day, rest) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(10_000); now = System.currentTimeMillis() } }
    val ok = ms > now
    val conf = LocalConfiguration.current
    val wide = conf.screenWidthDp >= 600 && conf.screenWidthDp > conf.screenHeightDp
    val cx = LocalContext.current
    val told = remember { arrive || PlannedReminder.allowed(cx) }

    val head: @Composable () -> Unit = { LookHeader(L.t(if (arrive) "Arrive by" else "Schedule route"), sub = engine.dest?.name, onClose = onClose, lead = { PlaceBadge(Icons.Rounded.Schedule, c.accent, 44.dp, 24.dp, 0.18f) }) }
    val days: @Composable () -> Unit = { DayStrip(day, { midnight(today, it).timeInMillis }) { day = it } }
    val wheels: @Composable () -> Unit = { TimeWheels(live) { rest = live[0] * 60 + live[1] } }
    val foot: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // (a time that's already gone: the line keeps its place, so the card doesn't jump)
            if (!arrive && trip > 0L) Text(if (ok) L.t("Arrive about ") + PlannedReminder.time(ms + trip) else " ", maxLines = 1, overflow = TextOverflow.Ellipsis, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(L.t(if (arrive) "Horizon Nav works out when to leave with the traffic expected then, checks again half an hour before, and reminds you 10 minutes before and when it's time to go (while the app is open)."
                else if (told) "Horizon Nav reminds you when it's time to set off, even when it's closed. The reminder can come a few minutes early or late."
                else "Notifications are switched off for Horizon Nav, so it can only remind you while it's open."), color = if (told) c.sub else Warn, fontSize = 13.sp)
            LookDialogButtons(L.t(if (arrive) "Plan it" else "Schedule"), { val t = at(day, live[0] * 60 + live[1]); if (t > System.currentTimeMillis()) { onClose(); if (arrive) engine.planArriveBy(t) else engine.schedulePlanned(t) } }, enabled = ok,
                others = if (arrive) emptyList() else listOf(L.t("Save without a time") to { onClose(); engine.savePlan() }))
        }
    }
    val card = Modifier.fillMaxWidth().clip(Look.PanelShape).background(c.surface.copy(alpha = 1f)).verticalScroll(rememberScrollState()).padding(20.dp)
    if (wide) Row(Modifier.widthIn(max = 780.dp).then(card), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(14.dp)) { head(); foot() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { days(); wheels() }
    } else Column(Modifier.widthIn(max = 460.dp).then(card), verticalArrangement = Arrangement.spacedBy(16.dp)) { head(); days(); wheels(); foot() }
}

/** "Today" and "Tomorrow" in the app's language, from the system; null when it hasn't got them. */
private fun nearDay(n: Int): String? = try {
    val f = android.icu.text.RelativeDateTimeFormatter.getInstance(android.icu.util.ULocale.forLocale(L.locale), null, android.icu.text.RelativeDateTimeFormatter.Style.LONG,
        android.icu.text.DisplayContext.CAPITALIZATION_FOR_UI_LIST_OR_MENU)
    f.format(if (n == 0) android.icu.text.RelativeDateTimeFormatter.Direction.THIS else android.icu.text.RelativeDateTimeFormatter.Direction.NEXT, android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit.DAY)
        .replaceFirstChar { it.titlecase(L.locale) }.takeIf { it.isNotBlank() && it.length <= 12 }
} catch (e: Throwable) { null }

/** The next two weeks as a row of days, the chosen one in blue. */
@Composable
private fun DayStrip(day: Int, at: (Int) -> Long, onPick: (Int) -> Unit) {
    val c = LocalVw.current
    val names = remember { val f = SimpleDateFormat("EEE", L.locale); (0 until DAYS).map { i -> (if (i < 2) nearDay(i) else null) ?: f.format(Date(at(i))) } }
    val dates = remember { val f = SimpleDateFormat("d", java.util.Locale.ROOT); (0 until DAYS).map { f.format(Date(at(it))) } }
    LazyRow(Modifier.fillMaxWidth(), state = rememberLazyListState((day - 1).coerceAtLeast(0)), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DAYS) { i ->
            val on = i == day
            Column(Modifier.height(64.dp).widthIn(min = 60.dp).clip(RoundedCornerShape(18.dp)).background(if (on) c.accent else c.tile).clickable { onPick(i) }.padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(names[i], color = if (on) Color.White else c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                Text(dates[i], color = if (on) Color.White else c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/** The hours and minutes (and AM/PM) as wheels to flick, the chosen ones in the blue band across the middle. */
@Composable
private fun TimeWheels(live: IntArray, onRest: () -> Unit) {
    val c = LocalVw.current
    val h24 = remember { Clock.is24() }
    val half = remember { val f = SimpleDateFormat("a", java.util.Locale.getDefault()); listOf(9, 15).map { h -> f.format(Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h) }.time) } }
    Box(Modifier.fillMaxWidth().height(ROW * 3).clip(RoundedCornerShape(20.dp)).background(c.tile), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(ROW).clip(RoundedCornerShape(14.dp)).background(c.accent.copy(alpha = 0.24f)))
        // (hours, then minutes, left to right, in every language)
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (h24) Wheel(24, live[0], { it.toString().padStart(2, '0') }, true, { live[0] = it }, onRest)
                else Wheel(12, live[0] % 12, { (if (it == 0) 12 else it).toString() }, true, { live[0] = it + live[0] / 12 * 12 }, onRest)
                Text(":", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Wheel(12, live[1] / 5, { (it * 5).toString().padStart(2, '0') }, true, { live[1] = it * 5 }, onRest)
                if (!h24) Wheel(2, live[0] / 12, { half[it] }, false, { live[0] = live[0] % 12 + it * 12 }, onRest)
            }
        }
    }
}

/** One wheel of [n] choices, three rows high; [loop]: it goes round and round. [onPick]: each one passed; [onRest]: it has stopped. */
@Composable
private fun Wheel(n: Int, start: Int, label: (Int) -> String, loop: Boolean, onPick: (Int) -> Unit, onRest: () -> Unit) {
    val c = LocalVw.current
    val st = rememberLazyListState(if (loop) n * 200 + start else start)
    val rowPx = with(androidx.compose.ui.platform.LocalDensity.current) { ROW.toPx() }
    val mid by remember(rowPx) { derivedStateOf { st.firstVisibleItemIndex + if (st.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0 } }
    val pick by rememberUpdatedState(onPick)
    val rested by rememberUpdatedState(onRest)
    LaunchedEffect(rowPx) { snapshotFlow { mid to st.isScrollInProgress }.collect { (i, moving) -> pick(i % n); if (!moving) rested() } }
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.width(76.dp).height(ROW * 3), state = st, contentPadding = PaddingValues(vertical = ROW), flingBehavior = rememberSnapFlingBehavior(st), horizontalAlignment = Alignment.CenterHorizontally) {
        items(if (loop) n * 400 else n) { i ->
            val on = i == mid
            Box(Modifier.fillMaxWidth().height(ROW).clickable(interactionSource = null, indication = null) { scope.launch { st.animateScrollToItem(i) } }, contentAlignment = Alignment.Center) {
                Text(label(i % n), color = if (on) c.text else c.sub.copy(alpha = 0.55f), fontSize = if (on) 28.sp else 21.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Time to leave on a scheduled trip, with the app open: go now, or later (its card stays). Not over a route you're on. */
@Composable
internal fun PlannedAsk(engine: NavEngine) {
    if (engine.route != null) return
    val p = engine.plannedTrips.firstOrNull { it.id in engine.plannedDue } ?: return
    val later = { engine.plannedDue = engine.plannedDue - p.id }
    Dialog(onDismissRequest = later, properties = DialogProperties(usePlatformDefaultWidth = false)) { Box(Modifier.padding(16.dp)) { PlannedAskCard(p, { engine.startPlanned(p) }, later) } }
}

@Composable
internal fun PlannedAskCard(p: NavEngine.PlannedTrip, onStart: () -> Unit, onLater: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().clip(Look.PanelShape).background(c.surface.copy(alpha = 1f)).border(3.dp, c.accent, Look.PanelShape).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LookDialogTitle(L.t("Time to leave for {0}", p.dest.name), Icons.Rounded.Schedule, sub = PlannedReminder.time(p.leaveBy) + (if (p.from.isNotBlank()) " · " + L.t("From {0}", p.from) else ""))
        LookDialogButtons(L.t("Start navigation"), onStart, others = listOf(L.t("Later") to onLater))
    }
}

/** On the map while idle: the next planned trip with its leave time, to start it or cancel it, and the others under it when opened. */
@Composable
fun PlannedCard(engine: NavEngine, opened: Boolean = false) {
    val trips = engine.plannedTrips
    if (trips.isEmpty()) return
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(30_000) } }
    var open by remember { mutableStateOf(opened) }
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlannedRow(engine, trips[0], now)
        if (trips.size > 1) {
            if (open) Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { for (p in trips.drop(1)) PlannedRow(engine, p, now) }
            Row(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(14.dp)).clickable { open = !open }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (open) L.t("Planned trips") else L.t("{0} more", trips.size - 1), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = c.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun PlannedRow(engine: NavEngine, p: NavEngine.PlannedTrip, now: Long) {
    val c = LocalVw.current
    val mins = ((p.leaveBy - now) / 60_000L).toInt()
    val soon = mins <= 10
    val fg = if (soon) Color.White else c.text
    Row(Modifier.fillMaxWidth().panel(8.dp, Look.CardShape, if (soon) c.accent else c.surface).then(if (p.scheduled && !soon) Modifier.border(2.dp, c.accent, Look.CardShape) else Modifier)
        .clickable { engine.startPlanned(p) }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (mins <= 0) L.t("Time to leave for {0}", p.dest.name) else L.t(if (p.scheduled) "Leave at {0} for {1}" else "Leave by {0} for {1}", PlannedReminder.time(p.leaveBy), p.dest.name),
                color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = (if (!p.scheduled) L.t("Arrive by {0}", PlannedReminder.time(p.arriveBy)) else if (p.from.isNotBlank()) L.t("From {0}", p.from) else "") + (if (mins in 1..120) L.t(" · in {0} min", mins) else "")
            if (sub.isNotBlank()) Text(sub.removePrefix(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (soon) Color.White.copy(alpha = 0.85f) else c.sub, fontSize = 13.sp)
        }
        Text(L.t("Go"), color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).clickable { engine.cancelPlanned(p) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, L.t("Cancel"), tint = fg, modifier = Modifier.size(24.dp)) }
    }
}
