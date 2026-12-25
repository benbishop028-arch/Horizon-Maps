
package com.headunit.launcher.ui

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.BuildConfig
import com.headunit.launcher.EvModel
import com.headunit.launcher.FuelFinder
import com.headunit.launcher.Geo
import com.headunit.launcher.GreenLane
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OfflinePlaces
import com.headunit.launcher.OwnModel
import com.headunit.launcher.Place
import com.headunit.launcher.Trip
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.arrowPercent
import com.headunit.launcher.carSpeedSpot
import com.headunit.launcher.setCarSpeedSpot
import com.headunit.launcher.locatorStyle
import com.headunit.launcher.mapSharpness
import com.headunit.launcher.mapSource
import com.headunit.launcher.mapDetail
import com.headunit.launcher.setApiKey
import com.headunit.launcher.Zones
import com.headunit.launcher.Vehicle
import kotlinx.coroutines.Dispatchers
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A settings section; [heading] puts a small group heading (Map, Driving, You, Device) above it in the list. */
private class Section(val title: String, val sub: String, val icon: ImageVector, val tint: Color, val heading: String? = null)

private val TINT_MAIN = Color(0xFF34A853)
private val TINT_MAP = Color(0xFF3D77F8)
private val TINT_DRIVE = Color(0xFF12A4B4)
private val TINT_YOU = Color(0xFFF08C00)
private val TINT_DEVICE = Color(0xFF7C8599)

// (each page keeps its number: SettingsIndex, the saved page and the "open Settings at..." shortcuts use them; [sectionOrder] is the order
// they are shown in)
// (made each time it's read, so the names follow a change of language straight away)
private val sections: List<Section> get() = listOf(
    Section(L.t("Map look"), L.t("Day and night, colours, satellite"), Icons.Rounded.Map, TINT_MAP, "MAP"),
    Section(L.t("3D & light"), L.t("Buildings, trees, shadows, moon"), Icons.Rounded.WbTwilight, TINT_MAP),
    Section(L.t("Weather"), L.t("Live weather, rain, snow, fog, radar, forecasts"), Icons.Rounded.Cloud, TINT_MAP),
    Section(L.t("Shown on the map"), L.t("Traffic, places, signs, cameras"), Icons.Rounded.Traffic, TINT_MAP),
    Section(L.t("Arrow & route line"), L.t("Arrow or car, colours, route look"), Icons.Rounded.Navigation, TINT_MAP),
    Section(L.t("Routes & vehicle"), L.t("Vehicle, avoid, choosing, starting"), Icons.Rounded.Route, TINT_DRIVE),
    Section(L.t("Turn & trip cards"), L.t("Signs, lanes, trip card, arriving"), Icons.Rounded.TurnRight, TINT_DRIVE, "DRIVING"),
    Section(L.t("Alerts"), L.t("Cameras, hazards, zones, reports"), Icons.Rounded.NotificationsActive, TINT_DRIVE),
    Section(L.t("Sound & voice"), L.t("Spoken directions and volume"), Icons.Rounded.VolumeUp, TINT_DRIVE),
    Section(L.t("Layout & buttons"), L.t("Positions, sizes, road name, clock"), Icons.Rounded.Dashboard, TINT_DRIVE),
    Section(L.t("Places & trips"), L.t("Home, work, favourites, sharing, trip log"), Icons.Rounded.Star, TINT_YOU, "YOU"),
    Section(L.t("Fuel & charging"), L.t("Your fuel, prices, electric car"), Icons.Rounded.LocalGasStation, TINT_YOU),
    Section(L.t("Offline maps"), L.t("Maps, routes and town names with no signal"), Icons.Rounded.CloudDownload, TINT_YOU),
    Section(L.t("Screen & theme"), L.t("Theme, text size, brightness"), Icons.Rounded.BrightnessMedium, TINT_MAIN),
    Section(L.t("Android Auto"), L.t("Car-screen sizes and setting it up"), Icons.Rounded.DirectionsCar, TINT_DEVICE, "DEVICE"),
    Section(L.t("Performance"), L.t("Smoothness on slower head units, demo"), Icons.Rounded.Bolt, TINT_DEVICE),
    Section(L.t("Keys & accounts"), L.t("Map keys and search"), Icons.Rounded.VpnKey, TINT_DEVICE),
    Section(L.t("About & backup"), L.t("Feedback, updates, permissions, backup"), Icons.Rounded.Info, TINT_DEVICE),
    Section(L.t("General"), L.t("Language and units"), Icons.Rounded.Tune, TINT_MAIN),
    Section(L.t("Zoom & tilt"), L.t("How close and how tilted the map is"), Icons.Rounded.ZoomIn, TINT_MAP),
    Section(L.t("Speed & limits"), L.t("Speedometer, limits, warnings"), Icons.Rounded.Speed, TINT_DRIVE),
)

private val sectionOrder = listOf(18, 13, 0, 19, 1, 2, 3, 4, 6, 20, 9, 7, 8, 5, 10, 11, 12, 14, 15, 16, 17)
/** The pages with the live map as their preview, and those with the example turn. */
private val mapPages = setOf(0, 1, 2, 3, 4, 19)
private val cardPages = setOf(6, 9, 14, 20)

/** Lets a row in one page open another page (and light up the setting there): the page number, and the setting's title. */
internal val LocalSettingsGo = androidx.compose.runtime.compositionLocalOf<(Int, String?) -> Unit> { { _, _ -> } }

/** Every setting in one screen: sections on the left, the chosen section on the right, in the map screen's soft style. */
@Composable
fun SettingsScreen(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val base = LocalVw.current
    val v = remember(base) { navVw(base) }
    CompositionLocalProvider(LocalVw provides v) { SettingsBody(prefs, engine, onClose) }
}

@Composable
private fun SettingsBody(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    // opens on the page you were last on (kept between visits)
    var cat by rememberSaveable { mutableIntStateOf(prefs.i("settingscat", 18).coerceIn(0, sections.size - 1)) }
    LaunchedEffect(cat) { prefs.put("settingscat", cat) }
    // portrait / narrow: one pane at a time (the section list, or the open section with a back arrow)
    val narrowS = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    var showList by rememberSaveable { mutableStateOf(true) }
    // a wide enough screen has the preview in its own column on the right, so it never takes room from the settings; else it's above them
    val preRight = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 940
    // (portrait: it can be folded away, for more room for the settings)
    var previewOpen by rememberSaveable { mutableStateOf(true) }
    // opening the settings: the list starts at the page that's open, when it's further down than the screen shows
    var listPlaced by remember { mutableStateOf(false) }
    val listScroll = rememberScrollState()
    val openRowY = remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val listTop = with(LocalDensity.current) { 300.dp.roundToPx() }
    LaunchedEffect(openRowY.intValue) {
        if (openRowY.intValue >= 0 && !listPlaced) { listPlaced = true; listScroll.scrollTo((openRowY.intValue - listTop).coerceAtLeast(0)) }
    }
    androidx.activity.compose.BackHandler(enabled = narrowS && !showList) { showList = true }
    // the Google Play testers invitation, opened from the banner at the top of the list
    var playInvite by remember { mutableStateOf(false) }
    // Horizon Maps Plus (Play edition, once its key server is set up)
    var plusOpen by remember { mutableStateOf(false) }
    if (plusOpen) PlusDialog { plusOpen = false }
    if (playInvite) PlayInviteDialog(c.dark) { how ->
        // (from here "Not now" just closes it; "Don't show again" or opening Play also stops the popup on the map)
        if (how != InviteClose.LATER) prefs.put(PreferenceKeys.PLAY_INVITE, "never")
        playInvite = false
    }
    var query by remember { mutableStateOf("") }
    var highlight by remember { mutableStateOf<String?>(null) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    val matches = remember(query) {
        if (words.isEmpty()) emptyList() else settingsIndex.filter { r ->
            // (English and the chosen language both match, so "Sprache" and "language" find the same setting)
            val hay = (r.title + " " + L.t(r.title) + " " + r.sub + " " + r.group + " " + L.t(r.group) + " " + sections[r.section].title).lowercase()
            words.all { hay.contains(it) }
        }.sortedBy { val t = it.title.lowercase() + " " + L.t(it.title).lowercase(); if (t.startsWith(words[0]) || L.t(it.title).lowercase().startsWith(words[0])) 0 else if (t.contains(words[0])) 1 else 2 }.take(40)
    }
    CompositionLocalProvider(LocalSettingsGo provides { to: Int, find: String? -> cat = to; highlight = find; showList = false }) {
    Row(Modifier.fillMaxSize().background(c.bg).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // the list of sections
        if (!narrowS || showList) Column(
            Modifier.then(if (narrowS) Modifier.fillMaxWidth() else Modifier.width(if (preRight) 280.dp else 290.dp)).fillMaxHeight().clip(Look.PanelShape).background(c.panel).verticalScroll(listScroll).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(c.tile).pressClick(onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, L.t("Back to the map"), tint = c.text, modifier = Modifier.size(24.dp))
                }
                Text(L.t("Settings"), color = c.text, fontSize = Look.T_BIG, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
            }
            // search every setting by name
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).height(54.dp).clip(RoundedCornerShape(19.dp)).background(c.tile).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = c.sub, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(start = 10.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(L.t("Search settings"), color = c.sub, fontSize = 16.sp)
                    androidx.compose.foundation.text.BasicTextField(
                        value = query, onValueChange = { query = it; highlight = null }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 16.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) Icon(Icons.Rounded.Close, "Effacer", tint = c.sub, modifier = Modifier.size(20.dp).clickable { query = ""; focus.clearFocus() })
            }
            if (words.isNotEmpty()) {
                if (matches.isEmpty()) Text("Aucun résultat pour « ${query.trim()} »", color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(10.dp))
                matches.forEach { r ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            cat = r.section; highlight = r.title; query = ""; focus.clearFocus(); showList = false
                        }.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(L.t(r.title), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(sections[r.section].title + (if (r.group.isNotBlank()) " · " + L.t(r.group) else ""), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
            // GitHub edition: a small banner about the coming Google Play version; tapping it opens the testers invitation
            if (false && BuildConfig.STORE != "play") PlayBanner(c) { playInvite = true }
            if (com.headunit.launcher.Plus.offered) PlusBanner { plusOpen = true }
            sectionOrder.forEach { i ->
                val s = sections[i]
                // the small group headings in the list: Map, Driving, You, Device
                if (s.heading != null) Text(L.t(s.heading).lowercase().replaceFirstChar { it.uppercase() }, color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp))
                // (portrait shows the list on its own: no page is open, so none is marked)
                val on = i == cat && !narrowS
                val rowBg by androidx.compose.animation.animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), androidx.compose.animation.core.tween(200), label = "secBg")
                val onText = onAccent()
                Row(
                    Modifier.fillMaxWidth().then(if (on && !listPlaced) Modifier.onGloballyPositioned { openRowY.intValue = it.positionInParent().y.toInt() } else Modifier).clip(RoundedCornerShape(22.dp)).background(rowBg).clickable { cat = i; highlight = null; showList = false }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(if (on) onText.copy(alpha = 0.22f) else s.tint), contentAlignment = Alignment.Center) {
                        Icon(s.icon, null, tint = if (on) onText else Color.White, modifier = Modifier.size(23.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                        Text(s.title, color = if (on) onText else c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(s.sub, color = if (on) onText.copy(alpha = 0.8f) else c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (narrowS) Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.size(22.dp))
                }
            }
            }
        }
        // the chosen section (each opens at the top), sliding up gently into place
        if (!narrowS || !showList) androidx.compose.animation.AnimatedContent(
            targetState = cat,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)) +
                    androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(260)) { it / 24 }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
            },
            label = "section",
        ) { cat ->
          CompositionLocalProvider(LocalSettingHighlight provides highlight) {
           // the map pages show the real map, so every change can be seen as it's made; the card pages an example turn
           val withPreview = cat in mapPages
           val cardsPreview = cat in cardPages
           // (above the settings it stays put while they scroll under it. In landscape it's kept to under two fifths of the height on a
           // short screen (a phone on its side) so the settings keep room; upright it's taller, and only a really short upright screen
           // scrolls it away with the settings)
           val confS = androidx.compose.ui.platform.LocalConfiguration.current
           val pinCards = !narrowS || confS.screenHeightDp >= 560
           val cardsMaxH = if (narrowS) minOf(360f, confS.screenHeightDp * 0.40f) else minOf(260f, confS.screenHeightDp * 0.38f)
           // (the turn, trip and speed pages show the cards closer up; the layout and Android Auto pages the whole screen, for the places)
           val closeUp = cat == 6 || cat == 20
           val preview = @Composable { side: Boolean ->
               if (withPreview) SettingsMapPreview(engine, if (narrowS) 210 else 170, side, narrowS, previewOpen) { previewOpen = it }
               else if (cardsPreview) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH, side = side, closeUp = closeUp, folds = narrowS, open = previewOpen) { previewOpen = it }
           }
           // (in portrait too the preview now stays at the top while the settings scroll under it, as in landscape, so a change
           // can be seen as it's made, GitHub #124. Only a really short screen still scrolls it away, to leave room for the settings)
           val pinPreview = !narrowS || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 600
           val scroll = rememberScrollState()
           Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
           Column(Modifier.weight(1f).fillMaxHeight()) {
            // portrait: the back arrow and the page name sit in a bar that stays put above everything, so going back never
            // means scrolling up first (the whole bar is the tap target)
            if (narrowS) Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp)).clickable { showList = true }.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(17.dp)).background(c.tile), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, L.t("All settings"), tint = c.text, modifier = Modifier.size(22.dp))
                }
                Text(sections[cat].title, color = c.text, fontSize = Look.T_BIG, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp))
            }
            if (!preRight && ((withPreview && pinPreview) || (cardsPreview && pinCards))) preview(false)
            // (the on-screen keyboard takes the bottom of the screen: the settings scroll in the space above it, so the box being
            // typed in can be seen, smikkelvriend #200)
            // (Text and button size and Text size make this page bigger or smaller too, and it jumped, losing the place: the
            // page is moved back so the spot last touched, the slider being moved, stays where it was on the screen)
            val sizeKey = LocalDensity.current.let { it.density to it.fontScale }
            val touchY = remember { floatArrayOf(0f) }
            val pageH = remember { intArrayOf(0) }
            val keepAt = remember { floatArrayOf(-1f) }
            val lastSize = remember { arrayOf(sizeKey) }
            if (lastSize[0] != sizeKey) {
                if (pageH[0] > 0) keepAt[0] = (scroll.value + touchY[0]) / pageH[0]
                lastSize[0] = sizeKey
            }
            val keepScope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize().imePadding().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        e.changes.firstOrNull()?.let { if (it.pressed) touchY[0] = it.position.y }
                    }
                }
            }) {
             Column(Modifier.fillMaxSize().verticalScroll(scroll).onSizeChanged { sz ->
                 val f = keepAt[0]
                 if (f >= 0f && pageH[0] > 0 && sz.height != pageH[0]) {
                     keepAt[0] = -1f
                     val to = (f * sz.height - touchY[0]).toInt().coerceAtLeast(0)
                     keepScope.launch { scroll.scrollTo(to) }
                 }
                 pageH[0] = sz.height
             }.padding(horizontal = 4.dp, vertical = 4.dp)) {
                if (!preRight && ((withPreview && !pinPreview) || (cardsPreview && !pinCards))) preview(false)
                // (in portrait the page name is already in the bar above, so only its short description starts the page)
                if (!narrowS) Text(sections[cat].title, color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                Text(sections[cat].sub, color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = if (narrowS) 2.dp else 0.dp, bottom = 16.dp))
                Column(Modifier.widthIn(max = 820.dp)) {
                    when (cat) {
                        0 -> MapStyleSection(prefs, engine)
                        1 -> LightSection(prefs, engine)
                        2 -> WeatherSection(prefs)
                        3 -> OnTheMapSection(prefs, engine)
                        4 -> ArrowSection(prefs, engine)
                        5 -> RoutesSection(prefs, engine)
                        6 -> GuidanceSection(prefs, engine)
                        7 -> AlertsSection(prefs, engine)
                        8 -> SoundSection(prefs, engine)
                        9 -> LayoutSection(prefs, engine)
                        10 -> { PlacesSection(engine); MyRoutesGroup(engine, onShown = onClose); GpxGroup(engine, onShown = onClose); PhoneLinkGroup(prefs); SharingGroups(prefs) }
                        11 -> FuelSection(prefs, engine)
                        12 -> { OfflineMapsContent(prefs, engine); OfflinePlacesGroup(engine) }
                        13 -> ScreenSection(prefs, engine)
                        14 -> AndroidAutoSection(prefs)
                        15 -> PerformanceSection(prefs)
                        16 -> KeysSection(prefs, engine)
                        17 -> AboutSection(prefs, engine)
                        19 -> ZoomSection(prefs, engine)
                        20 -> SpeedSection(prefs, engine)
                        else -> BasicsSection(prefs, engine)
                    }
                }
             }
             // soft edges: the settings fade out under whatever is pinned above them (and into the bottom of the screen) instead
             // of being cut off by a hard line. Each edge only shows while there is more to scroll that way
             val topFade by androidx.compose.animation.core.animateFloatAsState(if (scroll.value > 0) 1f else 0f, label = "topFade")
             val bottomFade by androidx.compose.animation.core.animateFloatAsState(if (scroll.value < scroll.maxValue) 1f else 0f, label = "bottomFade")
             Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(28.dp).graphicsLayer { alpha = topFade }
                 .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.bg, c.bg.copy(alpha = 0.7f), Color.Transparent))))
             Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).graphicsLayer { alpha = bottomFade }
                 .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.7f), c.bg))))
            }
           }
           // (a whole-screen preview is wide and low: a wider column, only as tall as its picture)
           if (preRight && (withPreview || cardsPreview)) Box(Modifier.width((confS.screenWidthDp * (if (cardsPreview && !closeUp) 0.36f else 0.3f)).coerceIn(280f, 520f).dp).fillMaxHeight()) { preview(true) }
           }
          }
        }
    }
    }
}

// ------------------------------------------------------------------ Map look

/** Map look: day and night, the colours, satellite. */
@Composable
private fun MapStyleSection(prefs: Prefs, engine: NavEngine) {
    // fork FR : la carte Mapbox en option, à côté de la carte OpenStreetMap 3D de l'original
    SGroup("Source de la carte", footer = if (engine.hasMapbox) "Mapbox : ses styles classiques avec votre jeton (le trafic en direct de Mapbox est dessiné sur la carte Navigation). Les bâtiments 3D, arbres et lampadaires de l'appli restent ceux d'OpenStreetMap."
        else "Pour la carte Mapbox, collez votre jeton dans Réglages › Clés et comptes.") {
        val src = if (engine.hasMapbox) prefs.s(com.headunit.launcher.ForkKeys.MAP_SOURCE, "osm") else "osm"
        SChoice("Carte", listOf("osm" to "OpenStreetMap 3D", "mapbox" to "Mapbox"), src) {
            if (it == "mapbox" && !engine.hasMapbox) engine.toast("Ajoutez d'abord un jeton Mapbox dans Réglages › Clés et comptes", 4000)
            else { prefs.put(com.headunit.launcher.ForkKeys.MAP_SOURCE, it); engine.restyle() }
        }
        if (src == "mapbox") SChoice("Style Mapbox", listOf("navigation" to "Navigation", "streets" to "Rues"), prefs.s(com.headunit.launcher.ForkKeys.MAPBOX_LOOK, "navigation")) {
            prefs.put(com.headunit.launcher.ForkKeys.MAPBOX_LOOK, it); engine.restyle()
        }
    }
    SGroup("Jour et nuit") {
        // on a phone: Auto is sunrise and sunset, and "Phone's dark mode" follows the phone's own setting (lukaszsakul, #181);
        // Headlights is only for head units
        if (engine.onPhone()) SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "phone" to L.t("Phone's dark mode"), "times" to L.t("My times"), "day" to L.t("Day"), "night" to L.t("Night"), "dusk" to L.t("Dusk"), "dawn" to L.t("Dawn")),
            prefs.s(PreferenceKeys.THEME, "auto").let { if (it == "sun" || it == "lights") "auto" else it },
            L.t("Auto switches at sunrise and sunset, with dawn and dusk light in between. Phone's dark mode follows your phone's own light / dark setting. My times switches at the times you set") + " " + L.t("Dusk keeps the map in the evening light all the time.")) { prefs.put(PreferenceKeys.THEME, it) }
        else SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "lights" to L.t("Headlights"), "sun" to L.t("Sun times"), "times" to L.t("My times"), "day" to L.t("Day"), "night" to L.t("Night"), "dusk" to L.t("Dusk"), "dawn" to L.t("Dawn")), prefs.s(PreferenceKeys.THEME, "auto"),
            L.t("Auto follows the head unit's own night mode once it has switched to it, and sunrise and sunset until then. Headlights follows the head unit's night mode when it switches with your lights (turn on its headlight or illumination night-mode option), with sun times until then. Sun times switches at sunrise and sunset. My times switches at the times you set") + " " + L.t("Dusk keeps the map in the evening light all the time.")) { prefs.put(PreferenceKeys.THEME, it) }
        SToggle(prefs, L.t("Night looks like dusk"), PreferenceKeys.NIGHT_AS_DUSK, false, L.t("At night the map keeps the softer evening light instead of going fully dark"))
        // Headlights: whether this head unit has been seen switching with the lights yet (until then sun times stand in), and what the
        // lights signal says right now, so it's easy to check it works (lights on: it should say on within a couple of seconds)
        if (prefs.s(PreferenceKeys.THEME, "auto") == "lights") {
            val lightsOn = rememberSystemNight(useLamps = true)
            val seen = prefs.b(PreferenceKeys.SYSDARKSEEN, false) || lightsOn
            SNote(
                if (seen) "Seuls vos phares décident, même dans les tunnels. Signal des phares : ${if (lightsOn) L.t("on") else L.t("off")}"
                else "Votre autoradio n'a pas encore basculé avec les phares, donc le lever et le coucher du soleil servent en attendant. Activez son option de mode nuit liée aux phares ou à l'éclairage, puis allumez vos phares pour vérifier"
            )
            // units that pass the lights on in their own setting (Teyes, FYT-type): a few have it the other way round
            val ctxL = androidx.compose.ui.platform.LocalContext.current
            val hasLamps = androidx.compose.runtime.remember { readLampsNight(ctxL) != null }
            if (hasLamps) SToggle(prefs, "Le signal des feux est inversé", PreferenceKeys.LAMPS_INVERT, false, "Activez si « allumés » s'affiche feux éteints")
        }
        if (prefs.s(PreferenceKeys.THEME, "auto") == "times") {
            SFieldItem("La nuit commence à", prefs.s(PreferenceKeys.NIGHT_FROM, "19:00"), "Format 24 h, par exemple 19:30", placeholder = "19:00") { prefs.put(PreferenceKeys.NIGHT_FROM, it.trim()) }
            SFieldItem("Le jour commence à", prefs.s(PreferenceKeys.DAY_FROM, "07:00"), "Format 24 h, par exemple 06:45", placeholder = "07:00") { prefs.put(PreferenceKeys.DAY_FROM, it.trim()) }
        }
        SToggle(prefs, L.t("Dim the map in tunnels"), "tunneldim", true)
    }
    SGroup(L.t("Colours and lettering")) {
        val shown = com.headunit.launcher.MapThemes.theme(prefs)
        MapColoursPicker(shown, prefs.s(PreferenceKeys.CAR_TINT, "#8A5AD0"), prefs.i(PreferenceKeys.CAR_TINT_STR, 40)) { picked ->
            val now = shown
            // Custom starts as exactly the theme you had (nothing changes until you change something)
            if (picked == "custom" && now != "custom") {
                prefs.put(PreferenceKeys.CUSTOM_BASE, now)
                prefs.put(PreferenceKeys.CUSTOM_DAY, ""); prefs.put(PreferenceKeys.CUSTOM_NIGHT, ""); prefs.put(PreferenceKeys.CUSTOM_ROUTE_W, 100)
            }
            prefs.put(PreferenceKeys.MAP_COLOURS, picked)
        }
        if (shown == "car") {
            SItem(L.t("Car's lighting colour"), L.t("The map, mostly at night, takes a hint of it"))
            val cur = prefs.s(PreferenceKeys.CAR_TINT, "#8A5AD0")
            Row(Modifier.padding(start = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (hex in listOf("#E64B4B", "#FF9A3C", "#F2D04A", "#2FC9A0", "#3C8CFF", "#8A5AD0", "#E64BD8", "#FFFFFF")) {
                    val sel = hex.equals(cur, true)
                    Box(Modifier.size(34.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(android.graphics.Color.parseColor(hex)))
                        .border(if (sel) 3.dp else 1.dp, if (sel) LocalVw.current.accent else Color.White.copy(alpha = 0.25f), androidx.compose.foundation.shape.CircleShape)
                        .pressClick { prefs.put(PreferenceKeys.CAR_TINT, hex) })
                }
            }
            SPercent("Intensité", "La part de cette couleur que prend la carte", prefs, PreferenceKeys.CAR_TINT_STR, 10, 100, 40)
        }
    }
    if (com.headunit.launcher.MapThemes.theme(prefs) == "custom") CustomThemeGroup(prefs, engine)
    SavedThemesGroup(prefs)
    SGroup(L.t("The map")) {
        SToggle(prefs, L.t("Satellite"), "satellite", false)
        SToggle(prefs, L.t("Footpaths and trails"), "paths", true, L.t("Turn off for a cleaner driving map"))
    }
}

/** Zoom & tilt: everything that sets how close the map is and its angle. */
@Composable
private fun ZoomSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Zoom")) {
        DefaultZoomRow(prefs)
    }
    SGroup(L.t("Lanes and junctions")) {
        SToggle(prefs, L.t("Zoom in on lanes before a junction"), "laneview", true)
        SToggle(prefs, L.t("Junction close-up"), "junctionview", true, L.t("At slip roads, motorway exits, forks and lane splits the view moves closer and a little flatter for the last 200 m"))
        SToggle(prefs, L.t("Close road view"), PreferenceKeys.CLOSE_VIEW, false, L.t("Keeps the map close behind you with the lane markings showing, not just near junctions. It eases back out a little at motorway speeds so you can still see ahead"))
        if (prefs.b(PreferenceKeys.LANE_VIEW, true) || prefs.b(PreferenceKeys.JUNCTION_VIEW, true))
            SChoice(L.t("Junction zoom"), listOf("-1" to L.t("Further"), "0" to L.t("Usual"), "1" to L.t("Closer"), "2" to L.t("Closest")), prefs.s(PreferenceKeys.JUNCTION_ZOOM, "0"),
                L.t("How close the map zooms in for turns, lanes and junctions. Further keeps more of the roads round them in view; Closer helps on a small screen")) { prefs.put(PreferenceKeys.JUNCTION_ZOOM, it) }
    }
    // everything that sets the map's angle in one place (the switches below were in Turn card & lanes and On the map, where the
    // flat view when stopped wasn't found: bluelions25, #312)
    SGroup(L.t("Tilt"), footer = L.t("Tilt: 30° to 65°. Auto is the app's own choice (54°, or 52° with a lighter map). Tilt with speed and flattening at turns still work on top.")) {
        STilt(L.t("Tilt on a wide screen"), L.t("Landscape head units. Higher shows further ahead (more for a slow unit to draw)"), prefs, PreferenceKeys.TILT_WIDE)
        STilt(L.t("Tilt on a tall screen"), L.t("Portrait screens and phones"), prefs, PreferenceKeys.TILT_TALL)
        STilt(L.t("Tilt on Android Auto"), L.t("The car screen"), prefs, PreferenceKeys.TILT_CAR)
        SToggle(prefs, L.t("Flatten the map to 2D at turns"), "turn2d", true)
        SToggle(prefs, L.t("Tilt with speed"), "speedtilt", true, L.t("Flatter when slow, a longer view at speed"))
    }
    SGroup(L.t("When stopped")) {
        SToggle(prefs, L.t("Circle the car when stopped"), PreferenceKeys.ORBIT, false,
            L.t("After you've been stopped a while, the camera slowly circles your car, and comes back round as soon as you move off. It takes the place of the traffic overview. More work for a slow head unit"))
        if (prefs.b(PreferenceKeys.ORBIT, false)) {
            SChoice("Commencer après", listOf("15" to "15 s", "30" to "30 s", "60" to "1 min"), prefs.s(PreferenceKeys.ORBIT_AFTER, "30")) { prefs.put(PreferenceKeys.ORBIT_AFTER, it) }
            SChoice("Vitesse de rotation", listOf("slow" to "Lente", "medium" to "Moyenne"), prefs.s(PreferenceKeys.ORBIT_SPEED, "slow")) { prefs.put(PreferenceKeys.ORBIT_SPEED, it) }
            SChoice("Sens", listOf("cw" to "Horaire", "ccw" to "Antihoraire"), prefs.s(PreferenceKeys.ORBIT_DIR, "cw")) { prefs.put(PreferenceKeys.ORBIT_DIR, it) }
        }
        if (!prefs.b(PreferenceKeys.ORBIT, false)) SToggle(prefs, "Aperçu du trafic à l'arrêt", PreferenceKeys.STOPPED_OVERVIEW, true, "Après 30 secondes à l'arrêt (feu, bouchon), la carte recule en vue du dessus du trafic autour de vous, puis revient quand vous repartez")
    }
}

/** The map test screen (its own full-screen page with the drawing speed and switches for the 3D parts; never saved, see [MapLibreTest]). */
@Composable
private fun MapLibreRow() {
    SItem(L.t("Map test screen"), L.t("Shows how fast the map draws, with switches to turn the 3D buildings, trees and shadows off one at a time. Helps find what makes the map feel slow"), onClick = { MapLibreTest.open = true }) {
        Switch(MapLibreTest.open, { MapLibreTest.open = it })
    }
}

/** 3D & light: light and shadows, buildings, trees, hills, the 3D things along the streets. */
@Composable
private fun LightSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Light")) {
        SToggle(prefs, L.t("Moonlight at night"), PreferenceKeys.MOONLIT, com.headunit.launcher.DeviceClass.strong(), L.t("Like dusk, but from the moon: a low blue light with long soft shadows. The night sky and your colours stay"))
        if (prefs.b(PreferenceKeys.MOONLIT, com.headunit.launcher.DeviceClass.strong()))
            SPercent(L.t("Moon strength"), L.t("How strongly the moon lights walls and casts shadows"), prefs, PreferenceKeys.MOON_STR, 0, 200, 100)
        SToggle(prefs, L.t("Shadows"), PreferenceKeys.SHADOWS, com.headunit.launcher.DeviceClass.strong(), L.t("Buildings and trees cast shadows. Off is also lighter work for a slow head unit"))
        SToggle(prefs, L.t("Sun in its real place"), PreferenceKeys.SUN_REAL, com.headunit.launcher.DeviceClass.strong(), L.t("Light and shadows come from where the sun really is right now, and at night from the moon"))
        // (Overcast light is in Settings > Weather, with everything else the weather changes)
    }
    SGroup("3D") {
        SToggle(prefs, L.t("Hill shading"), PreferenceKeys.HILLSHADE, false, L.t("Soft shading on hillsides, so valleys and ridges show even on a flat map. Lighter work than 3D hills"))
        SToggle(prefs, L.t("3D buildings"), "buildings3d", true)
        if (prefs.b("buildings3d", true)) SSlider(L.t("3D buildings see-through"), prefs.i(PreferenceKeys.BUILDING_SEE, 0).coerceIn(0, 85).toFloat(), 0f..85f, "%",
            sub = L.t("How solid the 3D buildings are, all the time. Solid is how they look now."), reset = 0f,
            ends = L.t("Solid") to L.t("Very see-through")) { prefs.put(PreferenceKeys.BUILDING_SEE, it) }
        if (prefs.b("buildings3d", true)) SToggle(prefs, L.t("Sloped roofs"), PreferenceKeys.ROOFS, true, L.t("Houses near you have sloped roofs instead of flat ones"))
        SToggle(prefs, L.t("3D landmarks"), "landmarks3d", com.headunit.launcher.DeviceClass.strong(), L.t("Detailed models of well-known buildings, bridges and stadiums"))
        SToggle(prefs, L.t("Trees in parks"), "trees", com.headunit.launcher.DeviceClass.strong(), L.t("Simple 3D trees from OpenStreetMap, close in. Off is lighter for a slow head unit"))
        if (prefs.b("trees", com.headunit.launcher.DeviceClass.strong())) SToggle(prefs, L.t("Seasonal decorations"), PreferenceKeys.SEASONAL, true, L.t("Snow, lights and presents at Christmas, pumpkins at Halloween, eggs at Easter, autumn leaves and blossom"))
        SToggle(prefs, L.t("Night sky in 3D"), "nightsky", true, L.t("Twinkling stars above the horizon after dark") + ". " + L.t("You see the sky once the map is tilted about 70° or more"))
    }
    SGroup(L.t("3D street furniture")) {
        // (looked at again each second: read once, it still said "off" just after the lamps were switched on)
        val lampNow by androidx.compose.runtime.produceState(engine.map.lampInfo()) { while (true) { kotlinx.coroutines.delay(1000); value = engine.map.lampInfo() } }
        SToggle(prefs, L.t("3D traffic lights and cameras"), "furniture3d", com.headunit.launcher.DeviceClass.strong(), L.t("Real-size 3D models with lit lamps and lights (Full 3D). Off: the simpler badges and blocks"))
        SToggle(prefs, L.t("Street lamps"), "lamps", com.headunit.launcher.DeviceClass.strong(), if (prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())) L.t("Now: ") + lampNow else null)
        if (prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())) SToggle(prefs, "Lampadaires sur Android Auto", PreferenceKeys.CAR_LAMPS, true, "Aussi sur l'écran de la voiture (au prochain branchement, ou tout de suite depuis les réglages de la voiture)")
        if (prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())) SSlider(L.t("Street lamp spacing"), prefs.s(PreferenceKeys.LAMPGAP, "40").toFloatOrNull() ?: 40f, 15f..120f, " m", reset = 40f) { prefs.put(PreferenceKeys.LAMPGAP, it.toString()) }
    }
}

// ------------------------------------------------------------------ Weather

/** Everything the weather changes, in one place: live weather and what it shows on the map, the light, advice, forecasts, radar. */
@Composable
private fun WeatherSection(prefs: Prefs) {
    val live = prefs.b(PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong())
    SGroup(L.t("Live weather"), footer = "Source : " + com.headunit.launcher.Weather.source + ".") {
        // (the key is still "rainfx": switching it on is what fetches the weather where you are, every 10 minutes)
        SToggle(prefs, "Météo en direct", PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong(), "Vérifie la météo là où vous êtes toutes les 10 minutes, pour tout ce qui suit")
        if (live) {
            SToggle(prefs, "Pluie sur la carte", PreferenceKeys.WX_RAIN, true, "De la pluie qui tombe sur la carte, plus forte lors d'une averse ou d'un orage")
            SToggle(prefs, "Neige sur la carte", PreferenceKeys.WX_SNOW, true, "De la neige qui tombe sur la carte")
            SToggle(prefs, "Brouillard et brume sur la carte", PreferenceKeys.WX_FOG, true, "Un voile pâle sur la carte et une brume épaisse par brouillard. Désactivé, cela s'affiche comme un simple jour couvert")
            SToggle(prefs, "Brume vers l'horizon", PreferenceKeys.SKYWEATHER, true, "Le ciel selon la météo : gris par temps couvert, plus épais sous la pluie")
            SToggle(prefs, "Conseils météo", PreferenceKeys.WXADVICE, true, "Une note discrète par forte pluie, neige, brouillard ou verglas quand vous êtes proche de la limite")
        }
    }
    SGroup(L.t("Forecasts and radar")) {
        SToggle(prefs, L.t("Weather on the route"), PreferenceKeys.ROUTEWX, true, L.t("The forecast along your route, for when you'll be there"))
        if (com.headunit.launcher.Weather.radar) SToggle(prefs, L.t("Rain radar layer"), PreferenceKeys.RAIN_RADAR, false, L.t("Live radar from RainViewer, under the route"))
    }
}

// ------------------------------------------------------------------ On the map

/** Where the traffic comes from: TomTom, or our own while it is being tested (not in the Google Play edition). */
@Composable
private fun TrafficFrom(prefs: Prefs, engine: NavEngine) {
    val own = prefs.s(PreferenceKeys.TRAFFIC_FROM, "tomtom") == "horizon"
    SChoice(L.t("Traffic from"), listOf("tomtom" to "TomTom", "horizon" to L.t("Horizon (test)")), if (own) "horizon" else "tomtom",
        L.t("Horizon's own traffic is being tested around Southampton, the M27 and the M3. Elsewhere it shows nothing")) { prefs.put(PreferenceKeys.TRAFFIC_FROM, it) }
    if (own && com.headunit.launcher.HorizonTraffic.on(prefs)) {
        HorizonTrafficPoll(engine)
        SNote(com.headunit.launcher.HorizonTraffic.status())
        SNote(L.t("Green roads are moving. Roads with no colour, and a hollow route line, mean the traffic there isn't known"))
    }
}

/** Shown on the map: traffic, what is on your route, places, your own places. */
@Composable
private fun OnTheMapSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Traffic")) {
        SToggle(prefs, L.t("Live traffic"), "traffic", true)
        if (com.headunit.launcher.HorizonTraffic.offered) TrafficFrom(prefs, engine)
        SToggle(prefs, L.t("Only show traffic on your route while navigating"), "routetrafficonly", false, L.t("Off shows traffic on the roads around you too, as Google Maps does"))
        // (with our own traffic moving roads are always green: with no colour, a road is one we know nothing about)
        if (!com.headunit.launcher.HorizonTraffic.on(prefs)) SToggle(prefs, L.t("Light traffic in green"), PreferenceKeys.TRAFFIC_GREEN, false, L.t("Free-flowing main roads shown green, as well as slow traffic in amber and red"))
        SToggle(prefs, L.t("Blend traffic colours"), PreferenceKeys.BLEND_TRAFFIC, true, L.t("On your route line and the trip card's route bar, the traffic colours run into each other instead of changing in steps"))
    }
    SGroup(L.t("On your route")) {
        SToggle(prefs, L.t("Traffic lights"), "signals", true, if (prefs.b(PreferenceKeys.SIGNALS, true)) L.t("Only the ones on your route. Now: ") + engine.map.signalInfo() else null)
        if (prefs.b(PreferenceKeys.SIGNALS, true)) SPercent(L.t("Traffic light size"), L.t("Smaller or bigger traffic light icons on the map"), prefs, PreferenceKeys.LIGHT_SIZE, 40, 150)
        SToggle(prefs, L.t("Speed cameras and roadworks"), "hazardicons", true, L.t("Their icons on the map. The warnings are in Settings > Alerts"))
        if (prefs.b("hazardicons", true)) SPercent(L.t("Speed camera size"), L.t("The red camera badge on the map"), prefs, PreferenceKeys.CAM_SIZE, 50, 350)
        if (prefs.b("hazardicons", true)) SPercent(L.t("Hazard sign size"), L.t("Roadworks, closures and hazard signs on the map"), prefs, PreferenceKeys.HAZ_SIZE, 50, 300)
        if (prefs.b(PreferenceKeys.NEXT_LIMIT, true)) SPercent(L.t("Limit sign size on the route"), L.t("The speed limit signs drawn on your route where the limit changes"), prefs, PreferenceKeys.ROUTE_LIMIT_SIZE, 50, 250)
        SToggle(prefs, L.t("Zebra crossings"), "zebras", true, L.t("Crossings painted on the road, with Belisha beacons at zebras (close in): on your route, and round you in towns when there's no route"))
        if (prefs.b("zebras", true)) SToggle(prefs, L.t("3D Belisha beacons"), PreferenceKeys.BEACONS_3D, true, L.t("Off shows the flat beacon pictures instead"))
        SToggle(prefs, L.t("Stop signs"), PreferenceKeys.STOP_SIGNS, true, L.t("STOP and Give Way signs and yellow box junctions on your route shown on the map; a short chime before STOP signs (where OpenStreetMap has them)"), sign = "stop")
        SToggle(prefs, L.t("Number-plate cameras"), PreferenceKeys.ALPR_CAMS, true, L.t("Flock and other automatic number-plate cameras mapped on OpenStreetMap. Shown on the map only, no alerts"))
    }
    // (the map's own shop labels rest while you drive; these three stay, as their own clear icons, desko1973 #577)
    SGroup(L.t("Places on the map"), footer = L.t("Clear icons that stay on while you drive, on every screen")) {
        SToggle(prefs, L.t("Petrol stations"), PreferenceKeys.POI_FUEL, true)
        SToggle(prefs, L.t("Chargers"), PreferenceKeys.POI_EV, true)
        SToggle(prefs, L.t("Car parks"), PreferenceKeys.POI_PARK, false)
    }
    SGroup(L.t("Saved places")) {
        SToggle(prefs, L.t("Saved places on the map"), PreferenceKeys.FAVS_ON_MAP, true, L.t("Home, Work, favourites and starred places. Tap one to go there"))
        if (prefs.b(PreferenceKeys.FAVS_ON_MAP, true))
            SSlider(L.t("Saved places icons"), prefs.i(PreferenceKeys.SAVED_ICON_SIZE, 100).coerceIn(50, 250).toFloat(), 50f..250f, "%", steps = 39, reset = 100f) { prefs.put(PreferenceKeys.SAVED_ICON_SIZE, it) }
    }
    SGroup(L.t("Holding on the map")) {
        SToggle(prefs, L.t("What's here"), PreferenceKeys.WHATS_HERE, true, L.t("Holding on the map shows the road, its speed limit and the area first, with Go and Add as a stop. Off goes straight there, as before"))
    }
}

// ------------------------------------------------------------------ Your arrow & route line

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ArrowSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Your arrow"), footer = L.t("Real 3D model: drawn in the map itself, lit and shadowed like the buildings. The 3D arrow and car are pictures of 3D shapes. The flat arrow is the lightest to draw on a slow unit.")) {
        val loc = prefs.locatorStyle()
        val ctx = LocalContext.current
        val hasPic = prefs.s(PreferenceKeys.LOCATOR_IMAGE, "").isNotBlank() && java.io.File(ctx.filesDir, "locator.png").exists()
        val pickPic = rememberLocatorImagePicker { ok ->
            if (ok) { prefs.put(PreferenceKeys.LOCATOR_IMAGE, System.currentTimeMillis().toString()); prefs.put(PreferenceKeys.LOCATOR, "custom") }
            else android.widget.Toast.makeText(ctx, "Impossible de lire cette image (essayez un PNG ou un JPG)", android.widget.Toast.LENGTH_SHORT).show()
        }
        fun choosePic() { if (!pickPic()) android.widget.Toast.makeText(ctx, "Aucune appli de cet appareil ne permet de choisir une image (installez un gestionnaire de fichiers ou une galerie)", android.widget.Toast.LENGTH_LONG).show() }
        SPictureChoice("Repère de position", null, listOf("arrow" to "Flèche 3D", "car" to "Voiture", "model" to "Vrai modèle 3D", "flat" to "Flèche plate", "custom" to "Votre image"), loc, { id, c -> locatorPicture(id, c) }) {
            if (it == "custom" && !hasPic) choosePic() else prefs.put(PreferenceKeys.LOCATOR, it)
        }
        // your own 3D model (.glb): picked, checked and measured, then turned to point the way you drive
        val own = OwnModel.info(prefs)
        val pickModel = rememberModelPicker(prefs) { why ->
            if (why == null) prefs.put(PreferenceKeys.MODEL_SHAPE, "own")
            else android.widget.Toast.makeText(ctx, if (why == "too big") "Ce modèle est trop lourd, même avec ses images réduites. Réduisez son nombre de polygones (dans l'appli qui l'a créé, ou avec Decimate dans Blender) et réessayez"
                else "Ce fichier n'est pas un modèle 3D .glb", android.widget.Toast.LENGTH_LONG).show()
        }
        fun chooseModel() { if (!pickModel()) android.widget.Toast.makeText(ctx, "Aucune application de cet appareil ne peut choisir un fichier (installez un gestionnaire de fichiers)", android.widget.Toast.LENGTH_LONG).show() }
        if (loc == "model") {
            SChoice("Forme du modèle", listOf("arrow" to "Flèche", "car" to "Voiture", "own" to "Votre modèle"), prefs.s(PreferenceKeys.MODEL_SHAPE, "arrow")) {
                if (it == "own" && own == null) chooseModel() else prefs.put(PreferenceKeys.MODEL_SHAPE, it)
            }
            if (prefs.s(PreferenceKeys.MODEL_SHAPE, "arrow") == "own" && own != null) {
                SItem("Fichier du modèle 3D", own.first + " · " + String.format(java.util.Locale.UK, "%.1f MB", own.second / (1024.0 * 1024.0))) { SButton("Modifier") { chooseModel() } }
                SNote("Un modèle .glb. Au-delà de 8 Mo, ses images sont réduites pour qu'il passe. Orientez-le dans le sens de la marche avec Tourner ; au-delà de 3 Mo, il peut saccader sur les autoradios lents")
                if (engine.map.ownFailed) SNote("Votre modèle 3D n'a pas pu être affiché, la voiture intégrée est donc utilisée")
                SSlider("Rotation", prefs.s(PreferenceKeys.MODEL_TURN, "0").toFloatOrNull() ?: 0f, 0f..345f, "°", steps = 22, reset = 0f) { prefs.put(PreferenceKeys.MODEL_TURN, it.toString()) }
            }
            SToggle(prefs, L.t("Glow"), PreferenceKeys.MODEL_GLOW, true, L.t("A soft blue glow round the model, and the model lit up brightly"))
        }
        val ownShape = loc == "model" && prefs.s(PreferenceKeys.MODEL_SHAPE, "arrow") == "own" && own != null
        val shapeCar = loc == "car" || (loc == "model" && prefs.s(PreferenceKeys.MODEL_SHAPE, "arrow") == "car")
        val shapeArrow = loc == "arrow" || loc == "flat" || (loc == "model" && !shapeCar && !ownShape)
        if (loc == "custom") {
            SItem("Image", "Un PNG à fond transparent rend le mieux. Orientez son haut dans le sens de la marche") { SButton(if (hasPic) "Changer" else "Choisir") { choosePic() } }
            SToggle(prefs, "Tourne avec vous", PreferenceKeys.LOCATOR_IMAGE_TURNS, true, "À plat sur la route et tourne avec vous, comme la flèche. Désactivé : reste droite")
            SToggle(prefs, "Retirer le fond blanc", PreferenceKeys.LOCATOR_IMAGE_CLEAR, true, "Pour une image enregistrée sur fond blanc plutôt que transparent : le blanc autour devient transparent. Une image déjà transparente n'est pas modifiée")
            SToggle(prefs, "Recadrage rond", PreferenceKeys.LOCATOR_IMAGE_CIRCLE, false, "La découpe en cercle avec un bord blanc (idéal pour les photos)")
        }
        // the car's shape: for the Car picture and the real 3D car alike
        if (shapeCar) CarPicker(prefs, engine)
        if (shapeCar) SColours(L.t("Car colour"), listOf(
            "#F4F5F7" to L.t("White"), "#B9BEC8" to L.t("Silver"), "#7A808C" to L.t("Grey"), "#3E434D" to L.t("Graphite"), "#2A2D34" to L.t("Black"), "#1E2A4A" to L.t("Navy"),
            "#2F6BDF" to L.t("Blue"), "#5FB3E8" to L.t("Sky blue"), "#1FA39A" to L.t("Teal"), "#2E8B57" to L.t("Green"), "#6E8B3D" to L.t("Olive"), "#F2C230" to L.t("Yellow"),
            "#F07C28" to L.t("Orange"), "#D7263D" to L.t("Red"), "#8E1B2E" to L.t("Burgundy"), "#7B4FC9" to L.t("Purple"), "#E86FA8" to L.t("Pink"), "#C9A27A" to L.t("Champagne"), "#6B4A35" to L.t("Brown"),
        ), prefs.s(PreferenceKeys.CAR_COLOUR, "#F4F5F7")) { prefs.put(PreferenceKeys.CAR_COLOUR, it) }
        else if (shapeArrow) SColours("Couleur de la flèche", listOf(
            "#F2F2F6" to "Blanc", "#C2C6D0" to "Argent", "#8A909C" to "Gris", "#3E434D" to "Graphite", "#4C8DFF" to "Bleu", "#6FD0FF" to "Bleu ciel",
            "#1FC7A6" to "Bleu canard", "#3DDC84" to "Vert", "#B5E34A" to "Vert citron", "#FFD54A" to "Jaune", "#FF9A3C" to "Orange", "#FF4D5E" to "Rouge",
            "#FF6FB5" to "Rose", "#A56BFF" to "Violet",
        ), prefs.s(PreferenceKeys.ARROW_COLOUR, "#F2F2F6")) { prefs.put(PreferenceKeys.ARROW_COLOUR, it) }
        SSlider(if (ownShape) L.t("Model size") else if (shapeCar) L.t("Car size") else if (loc == "custom") L.t("Picture size") else L.t("Arrow size"), prefs.arrowPercent().toFloat(), 25f..200f, "%", reset = 100f) { prefs.put(PreferenceKeys.ARROW_PERCENT, ""); prefs.put(PreferenceKeys.ARROW_SIZE, it.toString()) }
        SToggle(prefs, L.t("Headlight beam at night"), PreferenceKeys.BEAM, true, L.t("A soft cone of light on the road ahead of you after dark, while you're moving"))
    }
    SGroup(L.t("Where your arrow sits")) {
        SToggle(prefs, L.t("Keep the arrow on the road with no route"), "snaproad", true)
        SChoice("Avance de la flèche", listOf("auto" to (com.headunit.launcher.GpsLag.lag?.let { "Auto (" + String.format(java.util.Locale.FRANCE, "%.1f", it) + " s)" } ?: "Auto"), "0" to "Aucune", "0.5" to "0,5 s", "1.0" to "1 s", "1.5" to "1,5 s", "2.0" to "2 s"), prefs.s("arrowlead", "1.0"),
            "Compense le retard du GPS : la flèche est placée là où vous serez dans ce délai. Auto le mesure tout seul dans les virages (gyroscope du téléphone), 1 s en attendant. Sinon, augmentez si elle arrive aux croisements après la voiture, baissez si elle les dépasse avant") { prefs.put("arrowlead", it) }
        // (Horizon: it always sits between the cards and the buttons; Android Auto has the switch in its own settings)
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Keep the arrow to the side"), PreferenceKeys.ARROW_SIDE, false, L.t("When the cards fold away, instead of moving to the middle"))
    }
    SGroup(L.t("Route line")) {
        SToggle(prefs, L.t("3D flags"), PreferenceKeys.FLAGS_3D, true, L.t("A tall flag at where you're going, and smaller amber ones at your stops, standing above the buildings so you can see them from a distance"))
        SToggle(prefs, L.t("Turn arrow on the route"), "turnarrows", true, L.t("A white arrow through the next junction or roundabout"))
        SToggle(prefs, L.t("Chevrons along the route"), "routechevrons", true, L.t("Small arrows along the line when zoomed in"))
        SToggle(prefs, L.t("Route glow"), "ribbon", com.headunit.launcher.DeviceClass.strong(), L.t("A soft glow round the route line. Off is lighter work for a slow head unit"))
        SToggle(prefs, L.t("Flowing light along the route"), "routeflow", true)
        // (a theme with a route line of its own: that is what you get until you pick a colour)
        val themeRoute = com.headunit.launcher.MapThemes.theme(prefs).let { com.headunit.launcher.MapThemes.route(if (it == "custom") com.headunit.launcher.MapThemes.customBase(prefs) else it, PreviewLight.mode == "night" || (PreviewLight.mode == "now" && engine.map.nightStyle)) }
        SColours(L.t("Route line colour"), (if (themeRoute != null) listOf(themeRoute to L.t("The theme's own"), "#2A7BE4" to L.t("Blue")) else listOf("#2A7BE4" to L.t("Blue (default)"))) + listOf("#E91E8C" to L.t("Pink"), "#FF8A00" to L.t("Orange"), "#1DB954" to L.t("Green"),
            "#8E44AD" to L.t("Purple"), "#E53935" to L.t("Red"), "#F4C542" to L.t("Yellow"), "#FFFFFF" to L.t("White"),
        ), prefs.s(PreferenceKeys.ROUTE_COLOUR, "").ifBlank { themeRoute ?: "#2A7BE4" }) { prefs.put(PreferenceKeys.ROUTE_COLOUR, if (it == (themeRoute ?: "#2A7BE4")) "" else it) }
        SColours(L.t("Alternative route line colour"), listOf(
            "#C4D9E6" to L.t("Automatic"), "#A9D4F0" to L.t("Light blue"), "#5AB7F5" to L.t("Blue"), "#315CBA" to L.t("Dark blue"),
            "#A9B4C2" to L.t("Silver grey"), "#FFFFFF" to L.t("White"), "#42CFA5" to L.t("Mint"), "#F4C542" to L.t("Yellow"),
            "#FF9A4A" to L.t("Orange"), "#F05D6C" to L.t("Red"), "#C58AF9" to L.t("Purple"), "#F08AC5" to L.t("Pink"),
        ), prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, "#C4D9E6")) { prefs.put(PreferenceKeys.ALT_ROUTE_COLOUR, it) }
    }
}

// ------------------------------------------------------------------ Routes

/** Routes & vehicle. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun RoutesSection(prefs: Prefs, engine: NavEngine) {
    // (these choices are for routes from the online service: without a key they'd change nothing, so they say what they need)
    val needsKey = !engine.hasKey && BuildConfig.STORE != "play"
    val keyNote = L.t("Online routes need your API key")
    VehicleGroup(prefs, engine.imperial)
    SGroup("À éviter", footer = "Les changements s'appliquent au prochain itinéraire calculé. « Éviter cette route » sur la carte ne vaut que pour ce trajet.") {
        SToggle(prefs, "Éviter les péages", "avoid_toll", false, if (prefs.b(PreferenceKeys.AVOID_TOLL, false)) "Partout" else null)
        // ...or only in some countries: a route that would use a toll road in one of them is planned without toll roads
        if (!prefs.b(PreferenceKeys.AVOID_TOLL, false)) {
            SToggle(prefs, L.t("Offer a route without tolls"), PreferenceKeys.OFFER_NO_TOLL, true, if (needsKey) keyNote else L.t("When the fastest route uses toll roads, also show one without them, with how much longer it takes"))
            val chosen = prefs.s(PreferenceKeys.AVOID_TOLL_COUNTRIES, "").split(',').filter { it.isNotBlank() }.toSet()
            SItem(L.t("Avoid tolls only in"), if (needsKey) keyNote else if (chosen.isEmpty()) L.t("Pick countries: a route that would pay a toll in one of them is planned without toll roads") else L.t("A route that would pay a toll in one of these is planned without toll roads"))
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((cc, name) in listOf("FR" to L.t("France"), "IT" to L.t("Italy"), "ES" to L.t("Spain"), "PT" to L.t("Portugal"), "AT" to L.t("Austria"), "CH" to L.t("Switzerland"),
                    "SI" to L.t("Slovenia"), "HR" to L.t("Croatia"), "PL" to L.t("Poland"), "CZ" to L.t("Czechia"), "HU" to L.t("Hungary"), "GR" to L.t("Greece"), "IE" to L.t("Ireland"), "NO" to L.t("Norway"), "US" to L.t("USA"))) {
                    Pill(name, cc in chosen, { prefs.put(PreferenceKeys.AVOID_TOLL_COUNTRIES, (if (cc in chosen) chosen - cc else chosen + cc).joinToString(",")) })
                }
            }
        }
        // Never / Always / Short trips (kr-nn #413): "Always" is the old switch, so the car's settings and "avoid motorways" by voice
        // still work as before
        val mwMode = if (prefs.b(PreferenceKeys.AVOID_MOTORWAY, false)) "always" else if (prefs.b(PreferenceKeys.AVOID_MOTORWAY_SHORT, false)) "short" else "never"
        SChoice("Éviter les autoroutes", listOf("never" to "Jamais", "always" to "Toujours", "short" to "Petits trajets"), mwMode,
            if (mwMode == "short") "Les autoroutes sont évitées quand la destination est à moins de cette distance" else null) {
            prefs.put(PreferenceKeys.AVOID_MOTORWAY, it == "always"); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, it == "short")
        }
        if (mwMode == "short") {
            val steps = if (engine.imperial) listOf(10, 20, 30, 50).map { Math.round(it * 1609.344).toInt() to "$it miles" }
                else listOf(15, 30, 50, 80).map { it * 1000 to "$it km" }
            val now = prefs.i(PreferenceKeys.AVOID_MOTORWAY_UNDER, 32187)
            // (the nearest step, so switching between miles and km still shows one picked)
            val shown = steps.minByOrNull { kotlin.math.abs(it.first - now) }!!.first
            SChoice("Petits trajets : moins de", steps.map { it.first.toString() to it.second }, shown.toString()) { prefs.put(PreferenceKeys.AVOID_MOTORWAY_UNDER, it.toInt()) }
        }
        SToggle(prefs, L.t("Avoid ferries"), "avoid_ferry", false)
        SToggle(prefs, L.t("Avoid car trains"), PreferenceKeys.AVOID_TRAIN, false, L.t("Trains that carry your car, like the Channel Tunnel shuttle or the Alpine tunnel trains"))
        SToggle(prefs, L.t("Avoid unpaved roads"), "avoid_unpaved", true)
        SToggle(prefs, L.t("Avoid Clean Air Zones and ULEZ"), "avoidzones", false, L.t("A zone you start or finish in can't be avoided"))
    }
    SGroup(L.t("Choosing a route")) {
        SToggle(prefs, L.t("Eco routes"), "route_eco", false, if (needsKey) keyNote else L.t("Fuel-efficient instead of fastest"))
        SToggle(prefs, L.t("Prefer simpler routes"), "prefer_simple", true, L.t("When a route is only a minute or so slower but has far fewer turns, it's picked first (labelled Simplest). Off always picks the fastest"))
        SToggle(prefs, L.t("Prefer main roads"), PreferenceKeys.PREFER_MAIN_ROADS, false,
            L.t("Keeps to main roads rather than residential streets and lanes, even if it takes a few minutes longer (labelled Main roads). Online, it picks the route with the most main roads from those offered; offline car routes favour bigger roads"))
        SToggle(prefs, L.t("Offer faster routes"), "fasterroute", true, if (needsKey) keyNote else null)
        if (prefs.b(PreferenceKeys.FASTER_ROUTE, true)) SToggle(prefs, L.t("Keep other routes on the map"), "livealts", true, L.t("Grey lines with +/− minutes you can tap any time. Off shows a \"Faster route found\" card instead"))
        SToggle(prefs, L.t("Arrive on your side of the road"), PreferenceKeys.ARRIVE_SIDE, true, L.t("The route brings you to the kerb side of where you're going, so you don't have to cross the traffic. Offline routes"))
    }
    SGroup(L.t("Starting a route")) {
        SToggle(prefs, L.t("Auto-start route countdown"), PreferenceKeys.AUTO_START_ROUTE, true, L.t("Automatically start navigation when the countdown finishes"))
        if (prefs.b(PreferenceKeys.AUTO_START_ROUTE, true)) SSlider(L.t("Auto-start countdown"), prefs.i(PreferenceKeys.AUTO_START_SECONDS, 10).coerceIn(3, 30).toFloat(), 3f..30f, " s", sub = L.t("How long before navigation starts"), steps = 26, reset = 10f) { prefs.put(PreferenceKeys.AUTO_START_SECONDS, it.coerceIn(3, 30)) }
        SToggle(prefs, L.t("Fly along a new route"), "cinematic", com.headunit.launcher.DeviceClass.quick(), L.t("A 3-second 3D fly-through before the overview. Tap the map to skip"))
        SToggle(prefs, L.t("Fly over route button"), "flyover", true, L.t("On the route options: a 3D flight along the whole drive before you set off"))
    }
}

/** Car or lorry; for a lorry its size and weight, which every route is then planned for (see Vehicle). */
@Composable
private fun VehicleGroup(prefs: Prefs, imperial: Boolean) {
    val lorry = prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
    SGroup(L.t("Vehicle"), footer = if (lorry) L.t("Used by TomTom and offline routes. Limits come from the map data, so some may be missing: always follow the road signs.") else null) {
        SChoice(L.t("Vehicle"), listOf("car" to L.t("Car"), "lorry" to L.t("Lorry")), if (lorry) "lorry" else "car",
            if (lorry) L.t("Routes avoid low bridges, weight limits and lorry bans for your size") else null) { prefs.put(PreferenceKeys.VEHICLE, it) }
        // your top speed for arrival times (vans, lorries, towing), in the units you drive in (GitHub #134)
        run {
            val c = LocalVw.current
            val mph = imperial
            val steps = if (mph) Vehicle.TOP_MPH else Vehicle.TOP_KMH
            val savedUnit = prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph")
            val savedV = prefs.i(PreferenceKeys.TOP_SPEED, 0)
            // a value saved in the other unit is shown at the nearest step of this one
            val cur = if (savedV <= 0) 0 else {
                val inUnit = if ((savedUnit == "mph") == mph) savedV.toDouble() else if (mph) savedV / 1.609344 else savedV * 1.609344
                steps.filter { it > 0 }.minByOrNull { kotlin.math.abs(it - inUnit) } ?: 0
            }
            val idx = steps.indexOf(cur).coerceAtLeast(0)
            fun save(v: Int) { prefs.put(PreferenceKeys.TOP_SPEED_UNIT, if (mph) "mph" else "kmh"); prefs.put(PreferenceKeys.TOP_SPEED, v); Vehicle.load(prefs) }
            SItem("Vitesse maximale pour les heures d'arrivée", "Les itinéraires sont chronométrés sans dépasser cette vitesse : pour les utilitaires, poids lourds ou avec remorque. Désactivé utilise les vitesses normales") {
                SButton("−") { save(steps[(idx - 1).coerceAtLeast(0)]) }
                Text(if (cur == 0) "Désactivé" else "$cur ${if (mph) "mph" else "km/h"}", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(min = 92.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                SButton("+") { save(steps[(idx + 1).coerceAtMost(steps.size - 1)]) }
            }
        }
        if (lorry) {
            SStep("Hauteur", "Chargement compris. Sert à vérifier les ponts bas", prefs, PreferenceKeys.LORRY_HEIGHT, 400, 200, 500, 5) { Vehicle.heightText(it, imperial) }
            SStep("Largeur", "Sans les rétroviseurs", prefs, PreferenceKeys.LORRY_WIDTH, 255, 180, 300, 5) { String.format(java.util.Locale.US, "%.2f m", it / 100.0) }
            SStep("Longueur", "Tracteur et remorque", prefs, PreferenceKeys.LORRY_LENGTH, 1650, 500, 2500, 50) { String.format(java.util.Locale.US, "%.1f m", it / 100.0) }
            SStep("Poids", "En charge", prefs, PreferenceKeys.LORRY_WEIGHT, 440, 35, 600, 5) { tonnes(it) }
            SStep("Poids par essieu", "Essieu le plus chargé", prefs, PreferenceKeys.LORRY_AXLE, 115, 50, 200, 5) { tonnes(it) }
            SToggle(prefs, "Matières dangereuses", PreferenceKeys.LORRY_HAZMAT, false, "Évite les tunnels et routes interdits aux matières dangereuses")
        }
    }
}

private fun tonnes(t10: Int): String = if (t10 % 10 == 0) "${t10 / 10} t" else String.format(java.util.Locale.US, "%.1f t", t10 / 10.0)

/** A tilt in degrees with a slider, or Auto (0) for the app's own choice. Saved when you let go. */
@Composable
private fun STilt(title: String, sub: String, prefs: Prefs, key: String) {
    val c = LocalVw.current
    val saved = prefs.i(key, 0)
    var v by remember(key, saved) { mutableStateOf(if (saved in 30..65) saved.toFloat() else 54f) }
    var moving by remember(key, saved) { mutableStateOf(false) }
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(title, sub) {
            Text(if (saved in 30..65 || moving) "${v.roundToInt()}°" else L.t("Auto"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (saved in 30..65) SButton(L.t("Auto")) { prefs.put(key, 0) }
        }
        androidx.compose.material3.Slider(
            value = v, onValueChange = { v = it; moving = true }, onValueChangeFinished = { prefs.put(key, v.roundToInt().coerceIn(30, 65)) },
            valueRange = 30f..65f, steps = 34,
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile),
        )
    }
}

/** A percentage with a slider ([min] to [max], in steps of 10), and Reset back to [def]. Saved when you let go. */
@Composable
internal fun SPercent(title: String, sub: String?, prefs: Prefs, key: String, min: Int, max: Int, def: Int = 100, scale: Int = 100) {
    val c = LocalVw.current
    val saved = prefs.i(key, def).coerceIn(min, max)
    // ([scale]: the stored number that is shown as 100%: Night brightness stores 80 for 100%, so the figures shown and the slider
    // are in those percentages and the stored value is worked back from them)
    val dMin = if (scale == 100) min else kotlin.math.ceil(min * 100.0 / scale / 10.0).toInt() * 10
    val dMax = if (scale == 100) max else kotlin.math.floor(max * 100.0 / scale / 10.0).toInt() * 10
    val shown = if (scale == 100) saved.toFloat() else (saved * 100f / scale).coerceIn(dMin.toFloat(), dMax.toFloat())
    var v by remember(key, saved) { mutableStateOf(shown) }
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(title, sub) {
            Text("${v.roundToInt()}%", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (saved != def) SButton(L.t("Reset")) { prefs.put(key, def) }
        }
        androidx.compose.material3.Slider(
            value = v, onValueChange = { v = (it / 10f).roundToInt() * 10f },
            onValueChangeFinished = { prefs.put(key, (if (scale == 100) v.roundToInt() else (v * scale / 100f).roundToInt()).coerceIn(min, max)) },
            valueRange = dMin.toFloat()..dMax.toFloat(), steps = (dMax - dMin) / 10 - 1,
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile),
        )
    }
}

/** A number set with − and + (a lorry's measurements): [show] turns the stored value into what's shown. */
@Composable
private fun SStep(title: String, sub: String, prefs: Prefs, key: String, def: Int, min: Int, max: Int, by: Int, show: (Int) -> String) {
    val c = LocalVw.current
    val v = prefs.i(key, def).coerceIn(min, max)
    SItem(title, sub) {
        SButton("−") { prefs.put(key, (v - by).coerceAtLeast(min)) }
        Text(show(v), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 92.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        SButton("+") { prefs.put(key, (v + by).coerceAtMost(max)) }
    }
}

// ------------------------------------------------------------------ Turn card & lanes

/** Turn & trip cards: turns, lanes, the trip card, arriving. */
@Composable
private fun GuidanceSection(prefs: Prefs, engine: NavEngine) {
    val mi = engine.imperial
    SGroup(L.t("Turn card")) {
        SChoice(L.t("Turn card colour"), listOf("blue" to L.t("Blue"), "green" to L.t("Green"), "black" to L.t("Black"), "grey" to L.t("Dark grey"), "navy" to L.t("Navy"), "purple" to L.t("Purple"), "signs" to L.t("Match road signs")),
            prefs.turnCardColour(),
            if (prefs.turnCardColour() == "signs") L.t("The card takes the colour of the road signs where you're driving: motorway colour on motorways, the usual colour elsewhere")
            else L.t("The colour behind the next turn. The writing stays white"), wrap = true) { prefs.put(PreferenceKeys.TURN_CARD_COLOUR, it) }
        SToggle(prefs, L.t("Road signs on the turn card"), "uksigns", true)
        SToggle(prefs, L.t("Living turn card"), "livecard", true, L.t("Grows and glows as the turn gets close"))
        SToggle(prefs, L.t("Lane guidance on the turn card"), "lanestrip", true)
        if (prefs.b(PreferenceKeys.LANE_STRIP, true)) SChoice(L.t("Lane guidance style"), listOf("road" to L.t("Road picture"), "classic" to L.t("Classic strip")),
            if (prefs.s(PreferenceKeys.LANE_STYLE, "hero") == "classic") "classic" else "road",
            if (prefs.s(PreferenceKeys.LANE_STYLE, "hero") == "classic") L.t("The small lane strip at every junction")
            else L.t("The road ahead in perspective with the arrows painted on it and the lane you need lit")) { prefs.put(PreferenceKeys.LANE_STYLE, it) }
        SChoice(L.t("Next turn on the turn card"), listOf("close" to L.t("When close"), "always" to L.t("Always"), "off" to L.t("Off")), prefs.s(PreferenceKeys.THEN_MODE, "close"),
            when (prefs.s(PreferenceKeys.THEN_MODE, "close")) { "close" -> L.t("Only when the turn after comes straight after (within about 15 seconds)"); "always" -> L.t("The turn after the next one, all the time"); else -> null }) { prefs.put(PreferenceKeys.THEN_MODE, it) }
        if (prefs.s(PreferenceKeys.THEN_MODE, "close") != "off") SChoice(L.t("Shown as"), listOf("row" to L.t("A line under the card"), "icon" to L.t("A small arrow")), prefs.s(PreferenceKeys.THEN_STYLE, "row")) { prefs.put(PreferenceKeys.THEN_STYLE, it) }
        SToggle(prefs, L.t("Full turn card when the turn is far off"), PreferenceKeys.TURN_FULL_FAR, false, L.t("Off: one slim line while the turn is still far off, so more map shows"))
    }
    SGroup(L.t("Lanes and junctions")) {
        SToggle(prefs, L.t("Lanes on the map"), "lanemap", true)
        if (prefs.b(PreferenceKeys.LANEMAP, true)) SPictureChoice(
            "Voies affichées en",
            when (prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit")) {
                "closeup" -> L.t("A drawn picture of the junction's lanes under the turn card for the last 400 m. Nothing drawn on the map")
                "sign" -> L.t("A sign over the road at the junction, with the lanes to use lit up")
                else -> L.t("The route line moves into the lane you need and turns green there")
            },
            listOf("lit" to "Voie éclairée", "closeup" to "Vue rapprochée", "sign" to "Panneau"), prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit"), { id, c -> lanePicture(id, c) },
        ) { prefs.put(PreferenceKeys.LANE_MAP_STYLE, it) }
    }
    SGroup("Carte de trajet") {
        SToggle(prefs, "Barre d'itinéraire sur la carte de trajet", "routebar", true, "Trafic, radars, aires et étapes, avec votre progression")
        SToggle(prefs, "Carte de la prochaine aire", "servicescard", true)
        SToggle(prefs, "Radar des dangers", "hazardradar", false, (if (mi) "Les 2 prochains miles" else "Les 3 prochains km") + " : virages, passages, écoles, ralentisseurs, radars et contrôles")
    }
    SGroup(L.t("On an upright screen"), footer = L.t("The trip sheet is kept slim to leave the map clear: pull it up for the rest. These keep parts of it showing all the time.")) {
        SToggle(prefs, L.t("Full-size route bar"), PreferenceKeys.SHEET_BAR_FULL, false)
        SToggle(prefs, L.t("Always show the next stop"), PreferenceKeys.SHEET_NEXT_STOP, false)
        SToggle(prefs, L.t("Always show services and weather"), PreferenceKeys.SHEET_CHIPS, false)
        SToggle(prefs, L.t("Always show fuel cost"), PreferenceKeys.SHEET_FUEL, false)
    }
    SGroup("Arrivée") {
        SToggle(prefs, "Moment d'arrivée", "arrivalfx", true, "La caméra plonge vers votre destination et montre le parking le plus proche")
        SToggle(prefs, "Mettre en lumière votre destination", PreferenceKeys.ARRIVAL_PLACE, true, "À l'arrivée, le bâtiment s'illumine, son entrée est indiquée et une ligne pointillée montre le trajet à pied depuis le parking")
        SToggle(prefs, "Parking près de la destination", "parkprompt", true, (if (mi) "Environ un mile" else "Environ 1,5 km") + " avant l'arrivée, les parkings proches avec le temps de marche depuis chacun")
        SToggle(prefs, "Itinéraire retour", "routeback", true, "Sur la carte d'arrivée : un seul appui pour revenir à votre point de départ")
        SToggle(prefs, "Notification « Voiture garée »", "parkednotice", true, "Quand Android Auto se déconnecte à l'arrêt : une notification avec l'heure et un bouton « À pied » pour revenir à la voiture")
    }
    SGroup(L.t("Other screens")) {
        SToggle(prefs, L.t("Next turn in the notification"), PreferenceKeys.TURN_NOTIF, true, L.t("The arrow, distance and road in Horizon Nav's notification while you navigate, for car launchers, watches and other screens that show navigation notifications"))
        if (android.os.Build.VERSION.SDK_INT >= 26) SToggle(prefs, L.t("Picture in picture"), PreferenceKeys.PIP, true, L.t("On a phone, on a route: going to the home screen or another app keeps the map, the next turn and the time left in a small window"))
    }
}

/** Speed & limits: the speedometer, the limits, and the warnings about them. */
@Composable
private fun SpeedSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Speedometer")) {
        SToggle(prefs, L.t("Your speed next to the limit"), "mapspeed", true)
        // (Classic only: Horizon's speedometer has no ring)
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Speedometer ring"), "speedring", true, L.t("Fills towards the limit, turning amber then red"))
        SToggle(prefs, L.t("Big speed limit sign"), PreferenceKeys.SPEED_SWAP, false, L.t("Swaps them round: the limit sign big, your speed small beside it"))
        SSlider(L.t("Speed limit and speedometer size"), prefs.i(PreferenceKeys.SPEED_SIZE, 100).toFloat(), 50f..200f, "%", sub = L.t("On this screen (Android Auto has its own size, under Android Auto)"), steps = 29, reset = 100f) { prefs.put(PreferenceKeys.SPEED_SIZE, it) }
    }
    SGroup(L.t("Speed limits")) {
        SToggle(prefs, L.t("Show speed limits"), PreferenceKeys.SHOW_LIMITS, true, L.t("Off hides the speed limit sign, the warnings for going over it and the limit signs on the map"))
        SToggle(prefs, L.t("Upcoming speed limits"), PreferenceKeys.NEXT_LIMIT, true, L.t("The next limit on your route, as a sign on the map where it changes and a small one by your limit sign with how far it is, from about half a mile away"))
        SToggle(prefs, L.t("Show estimated limits"), "limitest", false, L.t("Where no limit is mapped, show the usual one for that kind of road (greyed out). Off shows no sign instead of a guess"))
        SToggle(prefs, "Ignorer les hausses sur un petit tronçon", "limithold", true, "Une limite plus haute n'est prise qu'après 200 m dessus : un petit tronçon mal renseigné (un 90 entre un 50 et un 70) n'est ni affiché ni annoncé. Les baisses sont prises tout de suite")
        SToggle(prefs, "50 en agglomération", "towncap", true, "Entre les panneaux d'entrée et de sortie d'une agglomération (d'après OpenStreetMap), une limite à 80 ou 90 lue sur la carte est ramenée à 50 : c'est presque toujours une erreur de la carte")
        SChoice("Source des limitations", listOf("mg4" to "Comme MG4Dash", "mix" to "MG4Dash + TomTom", "auto" to "TomTom"), prefs.s("limitsrc", "mg4"),
            when (prefs.s("limitsrc", "mg4")) {
                "mg4" -> "OpenStreetMap seul, avec les paquets France de MG4Dash (jeton GitHub ayant accès à MG4Dash-SWI68), sinon par petites zones gardées 60 jours"
                "mix" -> "Les paquets MG4Dash (OpenStreetMap), corrigés par les relevés de TomTom quand il en a (clé TomTom nécessaire, une lecture toutes les 6 s environ). Utile là où OpenStreetMap n'a pas de limitation ou se trompe"
                else -> "TomTom d'abord, OpenStreetMap en secours (comme l'appli d'origine)"
            }) { prefs.put("limitsrc", it) }

    }
    SGroup(L.t("Over the limit")) {
        SToggle(prefs, L.t("Warn when over the limit"), "speedwarn", true)
        if (prefs.b(PreferenceKeys.SPEEDWARN, true)) SChoice(L.t("Warn when over by"), listOf("0", "5", "10").map { it to it + if (engine.imperial) " mph" else " km/h" }, prefs.s(PreferenceKeys.TRAFFIC_WARNING, "5")) { prefs.put(PreferenceKeys.TRAFFIC_WARNING, it) }
        SToggle(prefs, L.t("Flash the sign when over"), PreferenceKeys.FLASH_OVER, true, L.t("The speed limit sign flashes while you're over by more than this"))
        if (prefs.b(PreferenceKeys.FLASH_OVER, true)) {
            val pct = prefs.b(PreferenceKeys.FLASH_PCT, false)
            val unit = if (pct) "%" else if (engine.imperial) " mph" else " km/h"
            SChoice("Marge en", listOf("speed" to (if (engine.imperial) "mph" else "km/h"), "pct" to "% de la limitation"), if (pct) "pct" else "speed") { prefs.put(PreferenceKeys.FLASH_PCT, it == "pct") }
            SChoice("En agglomération", listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_TOWN, "10"),
                "Limitations jusqu'à 60 km/h") { prefs.put(PreferenceKeys.FLASH_TOWN, it) }
            SChoice("Hors agglomération", listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_OUT, "15")) { prefs.put(PreferenceKeys.FLASH_OUT, it) }
        }
        SToggle(prefs, L.t("Speed limit sounds"), PreferenceKeys.LIMIT_SOUNDS, true, L.t("The beep when you go over the limit and the beep or voice when it changes. Off keeps them quiet while cameras, hazards and other alerts still sound"))
        SToggle(prefs, L.t("Say \"Slow down\""), PreferenceKeys.SAY_SLOW_DOWN, false, L.t("The words \"Slow down\" after the beep when you go over the limit, instead of a beep alone"))
        SChoice(L.t("Speed alert sound"), listOf("double" to L.t("Double beep"), "siren" to L.t("Siren"), "buzz" to L.t("Low buzz")), prefs.s(PreferenceKeys.SPEED_ALERT_SOUND, "double"),
            L.t("The sound for going over the limit or the top speed, so it can't be mistaken for the camera and hazard beeps")) { prefs.put(PreferenceKeys.SPEED_ALERT_SOUND, it); engine.testSpeedAlert(it) }
        SToggle(prefs, L.t("Speed alert in the background"), PreferenceKeys.BG_SPEED_ALERT, false, L.t("Keeps the speed alert going while another app is in front, even with no route. Uses more battery and shows a notification"))
        SChoice(L.t("Top speed alert"), (if (engine.imperial) listOf("0", "60", "70", "80", "90") else listOf("0", "90", "100", "110", "120", "130", "140")).map { it to (if (it == "0") L.t("Off") else it + if (engine.imperial) " mph" else " km/h") },
            prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0"), L.t("A beep when you reach this speed, whatever the limit is")) { prefs.put(PreferenceKeys.ALERT_TOP_SPEED, it) }
        if (prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0") != "0") SToggle(prefs, L.t("Say \"Slow down\" at top speed"), PreferenceKeys.SAY_TOP_SPEED, true,
            L.t("Speak \"Slow down\" only when you reach your chosen top speed, not whenever you go over a road's speed limit"))
    }
    SGroup(L.t("When the limit changes")) {
        SToggle(prefs, L.t("Say when the limit changes"), "limitchange", true, L.t("Not said in Warnings only mode, and not again when the limit goes back to the one you just left within a short stretch"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SToggle(prefs, L.t("Also when it goes up"), PreferenceKeys.LIMIT_UP_TOO, false, L.t("Off, a new limit is only said when it's lower than the one before"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SChoice(L.t("How"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only")),
            prefs.s(PreferenceKeys.LIMITCHANGE_HOW, "voice")) { prefs.put(PreferenceKeys.LIMITCHANGE_HOW, it) }
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SToggle(prefs, L.t("Pop-up when the limit changes"), PreferenceKeys.LIMIT_POPUP, false, L.t("The banner with the new limit. Off leaves just the sign by your speedometer, which pulses, and the sign on the route ahead"))
    }
}


/** What the app knows about clean air zones, with a button to download them again. */
@Composable
private fun ZonesItem() {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    var st by remember { mutableStateOf("") }
    // (the whole world's list: read away from the screen's own work)
    LaunchedEffect(Unit) { st = withContext(Dispatchers.IO) { Zones.all(ctx).let { z -> if (z.isEmpty()) L.t("Not downloaded yet") else Zones.summary(z) } } }
    var busy by remember { mutableStateOf(false) }
    SItem(L.t("Clean air zones on this unit"), st) {
        SButton(if (busy) L.t("Updating…") else L.t("Update")) {
            if (!busy) { busy = true; sc.launch { withContext(Dispatchers.IO) { Zones.fetch(ctx) }; st = Zones.status; busy = false } }
        }
    }
}

// ------------------------------------------------------------------ Alerts

/** Alerts: cameras, hazards, zones, reports. */
@Composable
private fun AlertsSection(prefs: Prefs, engine: NavEngine) {
    // fork FR : pour chaque type d'alerte, l'affichage à l'écran, le bip et l'annonce vocale se choisissent séparément
    SGroup("Comment être prévenu", "Pour chaque alerte : Écran (la bannière), Bip et Voix (l'annonce). Touchez pour activer ou couper") {
        for ((g, label) in listOf(
            "camera" to "Radars (fixes et tronçons)", "speed" to "Excès de vitesse (Écran : le compteur passe au rouge)", "limit" to "Changement de limitation", "bend" to "Virages dangereux",
            "stop" to "Stops", "bump" to "Ralentisseurs", "school" to "Écoles", "rail" to "Passages à niveau et gués",
            "incident" to "Incidents et routes fermées", "zone" to "Zones à faibles émissions", "wrongway" to "Contresens",
            "rain" to "Pluie et neige sur le trajet", "break" to "Pause conseillée", "plan" to "Trajets planifiés",
        )) AlertWaysRow(prefs, engine, g, label)
    }
    SGroup(L.t("Cameras"), footer = "Radars : liste officielle du ministère de l'Intérieur, sens contrôlé et radars de chantier de Lufop (lufop.net, CC BY-SA 4.0) et d'OpenStreetMap.") {
        SToggle(prefs, L.t("Speed cameras"), "cameras", true, L.t("Spoken and on-screen warnings as you come up to one"), sign = "camera")
        // (how they're warned about: jvetsuypens, #436)
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SChoice(L.t("How"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only"), "silent" to L.t("Screen only")),
            prefs.s(PreferenceKeys.CAM_HOW, "both")) { prefs.put(PreferenceKeys.CAM_HOW, it) }
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Camera pop-up"), PreferenceKeys.CAM_POPUP, true, L.t("The banner on screen as you come up to one. The camera badge on the map shows either way"))
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Off where they're banned"), "cambanobey", true, L.t("France, Germany and Switzerland don't allow camera warnings, so they switch off there by themselves"))
        SToggle(prefs, L.t("Average speed checks"), "avgzones", true, L.t("Shows your average against the limit"), sign = "avg")
    }
    SGroup(L.t("Hazards"), footer = L.t("Speed bumps, schools, level crossings and fords come from OpenStreetMap, so some may be missing.")) {
        SToggle(prefs, L.t("Roadworks and incidents"), "incidents", true)
        if (prefs.b("incidents", true)) SToggle(prefs, L.t("Roadworks warnings"), "roadworkswarn", true, L.t("Turn off to stop the warning line and voice for roadworks. Accidents and closures still warn"))
        if (prefs.b("incidents", true)) SToggle(prefs, L.t("Police warnings"), PreferenceKeys.POLICE_WARN, true, L.t("Turn off to stop the warning line and voice for police directing traffic. They stay on the map"))
        SToggle(prefs, L.t("Wrong-way warning"), "wrongway", true, L.t("If you turn the wrong way into a one-way street"), sign = "wrongway")
        SToggle(prefs, L.t("Speed bumps"), "bumps", true, sign = "bump")
        SToggle(prefs, L.t("Sharp bends"), PreferenceKeys.BEND_WARN, true, L.t("Bends that need slowing for are striped yellow on the route, with a warning and a comfortable speed before each"), sign = "bend")
        SToggle(prefs, L.t("Schools at school-run times"), "schools", true, sign = "school")
        SToggle(prefs, L.t("Level crossings and fords"), "railford", true, L.t("A warning sign and a spoken warning for level crossings and fords on your route"), sign = "rail")
    }
    SGroup(L.t("Zones and reminders")) {
        SToggle(prefs, L.t("Clean Air Zones and ULEZ"), "zonewarn", true)
        SToggle(prefs, L.t("Break reminder after 2 hours"), "breakremind", true)
        ZonesItem()
    }
    SharedReportsSettings(prefs, engine)
    SGroup(L.t("Your reports"), footer = L.t(if (com.headunit.launcher.SharedReportSync.available) "Make a report with the orange Report button on the map. Reports fade after a few hours." else "Make a report with the orange Report button on the map. Reports stay on this unit and fade after a few hours.")) {
        SToggle(prefs, L.t("Warn about reports ahead"), "policealerts", true)
        SItem(L.t("Reports still active"), "${engine.reportsActive().size}") { SButton(L.t("Clear"), danger = true) { engine.clearReports() } }
    }
}

// ------------------------------------------------------------------ Sound & voice

@Composable
private fun SoundSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    SGroup("Instructions") {
        SChoice("Guidage vocal", listOf("0" to "Tout", "1" to "Alertes seules", "2" to "Désactivé"), engine.soundMode.toString(),
            "Alertes seules : pas d'instructions de direction, mais radars, limitations et dangers restent annoncés") { prefs.put(PreferenceKeys.SOUND_MODE, it.toInt()) }
        SToggle(prefs, "Annoncer les noms de rues", PreferenceKeys.VOICE_ROADS, true, "Désactivé : seulement la direction, « Dans 200 mètres, tournez à gauche », sans la rue ni les villes des panneaux")
        if (!engine.isCar) SToggle(prefs, "Indications à pied et à vélo", PreferenceKeys.WALK_VOICE, true, "La voix annonce chaque virage quand vous y arrivez, à pied ou à vélo")
        SToggle(prefs, "Repères dans les indications", PreferenceKeys.LANDMARK_DIRS, true, "« Aux feux, tournez à droite » au lieu de la distance quand le virage est à des feux ou à un stop, sur la carte de direction et dans la voix")
        SToggle(prefs, "Instructions plus intelligentes", "smartvoice", true, "Numéros de sortie et directions des panneaux, la manœuvre suivante quand elle suit de près, et moins d'annonces anticipées sur vos routes habituelles")
    }
    SGroup("Voix et volume") {
        SSlider("Volume des bips", prefs.i(PreferenceKeys.CHIME_VOL, 70).coerceIn(5, 100).toFloat(), 5f..100f, "%",
            sub = "Les bips d'excès de vitesse, de changement de limite et de radars, par rapport à la voix. Le volume de l'autoradio, réglé pendant qu'il parle, change les deux",
            reset = 70f) { prefs.put(PreferenceKeys.CHIME_VOL, it.toInt()); engine.testChime() }
        SSlider("Renfort de la voix", prefs.i(PreferenceKeys.VOICE_GAIN, 0).coerceIn(0, 18).toFloat(), 0f..18f, " dB",
            sub = "Rend la voix plus forte que la musique. Trop haut, elle peut saturer : montez petit à petit. La voix est alors jouée comme les bips, ce qui active cet interrupteur",
            steps = 17, reset = 0f) {
            prefs.put(PreferenceKeys.VOICE_GAIN, it)
            if (it > 0) prefs.put(PreferenceKeys.VOICE_VIA_APP, true)
            engine.testVoice()
        }
        SItem("Voix et langue", "Utilise la synthèse vocale du système") { SButton("Ouvrir") { openSystemSettings(ctx, "com.android.settings.TTS_SETTINGS") } }
        SItem("Volume") { SButton("Ouvrir") { openSystemSettings(ctx, Settings.ACTION_SOUND_SETTINGS) } }
    }
    SGroup("La voix ne marche pas ?") {
        SChoice("Canal audio de la voix", listOf("nav" to "Navigation", "media" to "Média", "notif" to "Notification", "alarm" to "Alarme", "ring" to "Sonnerie"), prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav"),
            "Si vous entendez les bips mais pas la voix, choisissez Média : certains autoradios ne jouent pas le canal navigation. Si la voix suit le volume de la musique, essayez Notification, Alarme ou Sonnerie (certains autoradios appellent l'un d'eux Diffusion)", wrap = true) { prefs.put(PreferenceKeys.VOICE_CHANNEL, it) }
        if (android.os.Build.VERSION.SDK_INT >= 28 && !engine.isCar) SChoice("Sortie de la voix", listOf("auto" to "Automatique", "phone" to "Haut-parleur du téléphone"), prefs.s(PreferenceKeys.VOICE_OUT, "auto"),
            "Haut-parleur du téléphone : les indications et les bips restent sur le téléphone pendant que la musique passe en Bluetooth. Pas pour Android Auto, qui utilise les haut-parleurs de la voiture") { prefs.put(PreferenceKeys.VOICE_OUT, it) }
        SToggle(prefs, "Mettre la musique en pause pour la voix", PreferenceKeys.VOICE_PAUSES_MUSIC, false, "Arrête la musique pendant les indications et la reprend après, au lieu de seulement la baisser. Pour quand la baisse ne suffit pas : de combien la musique baisse dépend de votre appli de musique")
        SToggle(prefs, "Jouer la voix comme les bips", PreferenceKeys.VOICE_VIA_APP, false, "À activer si la musique baisse pour les bips mais pas pour la voix : certains autoradios ne la baissent que pour les sons joués par l'appli elle-même")
    }
}


// ------------------------------------------------------------------ Places & trips

@Composable
private fun PlaceItem(label: String, p: Place?, onChange: () -> Unit, onClear: () -> Unit) {
    SItem(label, p?.let { it.name + (if (it.sub.isNotBlank()) ", " + it.sub else "") } ?: "Non défini") {
        SButton(if (p != null) "Changer" else "Définir", primary = true, onClick = onChange)
        if (p != null) SButton("Effacer", danger = true, onClick = onClear)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PlacesSection(engine: NavEngine) {
    val pl = engine.places
    val importContext = LocalContext.current
    var settingSlot by remember { mutableStateOf<String?>(null) }
    // (read again whenever the saved places change, so a change shows straight away)
    val slotsRaw = engine.prefs.s(PreferenceKeys.PLACE_HOME, "") + engine.prefs.s("place_work", "")
    SGroup("Lieux enregistrés", footer = "Domicile et Travail se définissent aussi depuis les pastilles sous la barre de recherche, ou la maison et la mallette dans les options d'itinéraire.") {
        PlaceItem("Maison", remember(slotsRaw) { pl.slot("home") }, { settingSlot = "home" }) { pl.clearSlot("home") }
        PlaceItem("Travail", remember(slotsRaw) { pl.slot("work") }, { settingSlot = "work" }) { pl.clearSlot("work") }
    }
    settingSlot?.let { s -> AddPlaceDialog(engine, null, slot = s) { settingSlot = null } }
    // your own labelled places: rename, reorder or remove
    val raw = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
    val mine = remember(raw) { pl.customs() }
    var renaming by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    // (filed in groups if you like, GitHub #138: a group folds open to its places; each place has a Group button)
    var grouping by remember { mutableStateOf<String?>(null) }
    var openGroups by remember { mutableStateOf(setOf<String>()) }
    var renamingGroup by remember { mutableStateOf<String?>(null) }
    val groups = remember(raw) { pl.groups() }
    var importingGoogle by remember { mutableStateOf(false) }
    // where imported places go: "none" (straight into Your places), "google" (a Google Maps folder) or "named" (a folder of your choice)
    var importInto by rememberSaveable { mutableStateOf("google") }
    var importFolder by rememberSaveable { mutableStateOf("") }
    val googleMapsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            importingGoogle = false
        } else {
            val folder = when (importInto) { "none" -> ""; "named" -> importFolder.trim(); else -> "Google Maps" }
            Thread {
                val outcome = try {
                    val json = importContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val places = com.headunit.launcher.GoogleMapsImport.parse(json)
                    // (not starred, so 50 imported places don't fill the row next to Home and Work: GitHub #261)
                    if (places.isEmpty()) null else pl.importToPlaces(places, folder)
                } catch (_: Throwable) { null }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    importingGoogle = false
                    if (outcome == null) engine.toast("Aucun lieu enregistré trouvé dans ce fichier", 3500)
                    else engine.toast("${outcome.first} importés dans Vos lieux · ${outcome.second} déjà enregistrés", 5000)
                }
            }.start()
        }
    }
    SGroup("Vos lieux", footer = "Ceux avec une étoile s’affichent à côté de Domicile et Travail sous la barre de recherche ; touchez une étoile pour changer. Tous sont dans la recherche et le raccourci Vos lieux.") {
        if (mine.isEmpty()) SNote("Pas encore de lieux à vous.")
        @Composable
        fun placeRow(i: Int, lp: com.headunit.launcher.LabeledPlace, indent: Boolean) {
            val ind = if (indent) Modifier.padding(start = 18.dp) else Modifier
            Column(ind) {
                if (renaming == lp.label) {
                    var t by remember(lp.label) { mutableStateOf(lp.label) }
                    SItem("Renommer ${lp.label}") {
                        SField(t, { t = it.take(24) }, width = 220.dp)
                        SButton("Enregistrer", primary = true) { pl.renameCustom(lp.label, t); renaming = null }
                    }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    // the star: shown next to Home and Work (yellow) or not (grey)
                    Icon(if (lp.pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (lp.pinned) "Affiché à côté de Domicile et Travail" else "Non affiché à côté de Domicile et Travail",
                        tint = if (lp.pinned) Color(0xFFFFC928) else LocalVw.current.sub,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { pl.setPinned(lp.label, !lp.pinned) }.padding(8.dp))
                    Box(Modifier.weight(1f)) { SItem(lp.label, lp.place.name + if (lp.place.sub.isNotBlank()) ", " + lp.place.sub else "") {
                    if (i > 0) SButton("↑") { pl.moveCustom(lp.label, -1) }
                    SButton("Groupe") { grouping = if (grouping == lp.label) null else lp.label }
                    SButton("Renommer") { renaming = lp.label }
                    SButton("Supprimer", danger = true) { pl.removeCustom(lp.label) }
                } }
                }
                if (grouping == lp.label) {
                    var newName by remember(lp.label) { mutableStateOf("") }
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (g in groups) if (g != lp.group) SButton(g) { pl.setGroup(lp.label, g); grouping = null; openGroups = openGroups + g }
                        SField(newName, { newName = it.take(24) }, placeholder = "Nouveau groupe", width = 180.dp)
                        if (newName.isNotBlank()) SButton("Ajouter", primary = true) { pl.setGroup(lp.label, newName); openGroups = openGroups + newName.trim(); grouping = null }
                        if (lp.group.isNotBlank()) SButton("Aucun groupe") { pl.setGroup(lp.label, ""); grouping = null }
                        SButton("Annuler") { grouping = null }
                    }
                }
            }
        }
        // the groups first, each folding open; then the places in no group
        for (g in groups) {
            val inG = mine.withIndex().filter { it.value.group == g }
            val open = g in openGroups
            if (renamingGroup == g) {
                var t by remember(g) { mutableStateOf(g) }
                SItem("Renommer $g") {
                    SField(t, { t = it.take(24) }, width = 220.dp)
                    SButton("Enregistrer", primary = true) { pl.renameGroup(g, t); if (open) openGroups = openGroups - g + t.trim(); renamingGroup = null }
                }
            } else SItem((if (open) "▾ " else "▸ ") + g, if (inG.size == 1) "1 lieu" else "${inG.size} lieux",
                onClick = { openGroups = if (open) openGroups - g else openGroups + g }) {
                SButton("Dégrouper") { pl.ungroup(g); openGroups = openGroups - g }
                SButton("Renommer") { renamingGroup = g }
            }
            if (open) for ((i, lp) in inG) placeRow(i, lp, true)
        }
        mine.forEachIndexed { i, lp -> if (lp.group.isBlank()) placeRow(i, lp, false) }
        SItem("Ajouter un lieu") { SButton("Ajouter", primary = true) { adding = true } }
        SChoice("Importer Google Maps dans", listOf("none" to "Vos lieux", "google" to "Un groupe Google Maps", "named" to "Un groupe que je nomme"), importInto) { importInto = it }
        if (importInto == "named") SItem("Nouveau groupe") { SField(importFolder, { importFolder = it.take(24) }, placeholder = "Nouveau groupe", width = 220.dp) }
        SItem("Importer depuis Google Maps", "Choisissez un fichier Saved Places.json de Google Takeout. Les lieux vont là où vous l'avez choisi au-dessus") {
            SButton(if (importingGoogle) "Importation…" else "Choisir", primary = true) {
                if (!importingGoogle) {
                    importingGoogle = true
                    try { googleMapsPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    catch (_: Exception) { importingGoogle = false; engine.toast("Aucun lieu enregistré trouvé dans ce fichier", 3500) }
                }
            }
        }
    }
    if (adding) AddPlaceDialog(engine, null) { adding = false }
    val favRaw = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val storedFavs = remember(favRaw) { pl.favourites() }
    var favSortNearest by rememberSaveable { mutableStateOf(engine.prefs.b("favsortnearest", false)) }
    val hereForFavs = engine.fix?.pos
    val favs = remember(storedFavs, favSortNearest, hereForFavs, L.lang) {
        if (favSortNearest && hereForFavs != null) storedFavs.sortedBy { Geo.dist(hereForFavs, it.pos) }
        else {
            val collator = java.text.Collator.getInstance(L.locale)
            storedFavs.sortedWith { a, b -> collator.compare(a.name, b.name) }
        }
    }
    var renamingFav by remember { mutableStateOf<Place?>(null) }
    var slotFor by remember { mutableStateOf<Place?>(null) }
    SGroup("Favoris") {

        if (favs.size > 1) SItem("Trier les favoris") {
            SButton("A–Z", primary = !favSortNearest) { favSortNearest = false; engine.prefs.put("favsortnearest", false) }
            SButton("Le plus proche", primary = favSortNearest) { favSortNearest = true; engine.prefs.put("favsortnearest", true) }
        }
        if (favs.isEmpty()) SNote("Aucun favori pour l'instant. Touchez l'étoile d'une destination pour l'ajouter.")
        favs.forEach { f ->
            when {
                renamingFav == f -> {
                    var t by remember(f) { mutableStateOf(f.name) }
                    SItemStacked("Renommer ${f.name}") {
                        SField(t, { t = it.take(40) }, width = 220.dp)
                        SButton("Enregistrer", primary = true) { pl.renameFavourite(f, t); renamingFav = null }
                    }
                }
                slotFor == f -> SItemStacked("Définir ${f.name}…") {
                    SButton("Domicile", primary = true) { pl.setSlot("home", f); slotFor = null; engine.toast("${f.name} est désormais le domicile", 2500) }
                    SButton("Travail", primary = true) { pl.setSlot("work", f); slotFor = null; engine.toast("${f.name} est désormais le travail", 2500) }
                    SButton("Annuler") { slotFor = null }
                }
                else -> SItemStacked(f.name, f.sub) {
                    SButton("Renommer") { renamingFav = f }
                    SButton("Définir Domicile / Travail") { slotFor = f }
                    SButton("Déplacer vers Vos lieux") { pl.moveFavouriteToPlaces(f); engine.toast("${f.name} déplacé vers Vos lieux", 2500) }
                    SButton("Retirer", danger = true) { pl.toggleFavourite(f) }
                }
            }
        }
        // (favourites are best kept short, as they all show next to Home and Work: the rest can go to Your places in one go, GitHub #261)
        if (favs.size > 1) SItem("Déplacer tous les favoris vers Vos lieux", "Dans un groupe Favoris, pour qu'ils quittent la rangée à côté de Domicile et Travail") {
            SButton("Tout déplacer") { val n = pl.moveAllFavouritesToPlaces("Favoris"); engine.toast("$n déplacé vers Vos lieux", 2500) }
        }
        if (favs.size > 1) SItem("Supprimer tous les favoris") { SButton("Tout supprimer", danger = true) { pl.clearFavourites() } }
    }
    // (the Home and Work buttons under the search bar, in the app and on Android Auto: each can be left off)
    // everything about the area under the search bar in one place (it was spread over four groups)
    SGroup(L.t("Under the search bar"), footer = L.t("On this screen and on Android Auto. Your Home and Work places are kept either way.")) {
        SToggle(engine.prefs, L.t("Search as a button"), PreferenceKeys.SEARCH_BUTTON, false,
            L.t("With no route, a round search button in the corner instead of the search bar and its buttons, so the arrow sits in the middle. Tap it to search"))
        SToggle(engine.prefs, L.t("Home button"), PreferenceKeys.HOME_BTN, true)
        SToggle(engine.prefs, L.t("Work button"), PreferenceKeys.WORK_BTN, true)
        SToggle(engine.prefs, L.t("Your places next to Home and Work"), PreferenceKeys.ROW_PLACES, true, L.t("Only the starred ones show there"))
        SToggle(engine.prefs, L.t("Recent places under the search bar"), "quicklist", true, L.t("Your saved places are in the row of tiles under the search bar, which ends with Add a place"))
        SToggle(engine.prefs, L.t("Suggest where you're going"), "predict", true, L.t("With the live journey time, including home and work at your usual times"))
    }
    ShortcutsGroup(engine)
    SGroup("Historique", footer = "Faites glisser un lieu sur le côté dans la liste Enregistrés & récents pour le retirer.") {
        SItem("Destinations récentes", "${pl.recents().size} récents, plus des lieux mémorisés pour chercher sans réseau") {
            SButton("Effacer", danger = true) { pl.clearHistory(); engine.habits.clear(); engine.toast("Historique effacé", 2000) }
        }
    }
    TripsGroup(engine)
}

@Composable
private fun TripsGroup(engine: NavEngine) {
    var shown by remember { mutableStateOf(engine.trips.all()) }
    val fmt = com.headunit.launcher.Clock.format("EEE d MMM, ")
    val k = if (engine.imperial) 2.23694 else 3.6
    val unit = if (engine.imperial) "mph" else "km/h"
    // the road of each of the last 8 trips is kept: 1 = can be saved as one of your routes, 2 = has been (#468)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    var roads by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var naming by remember { mutableStateOf<Pair<Trip, String>?>(null) }
    var refresh by remember { mutableStateOf(0) }
    LaunchedEffect(shown, refresh) {
        roads = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.headunit.launcher.TripRoutes.state(ctx, shown.take(com.headunit.launcher.TripRoutes.KEEP).map { it.start }) }
    }
    naming?.let { (t, suggested) ->
        SaveMyRouteDialog(suggested, onSave = { n -> naming = null; engine.saveTripRoute(t, n) { refresh++ } }, onClose = { naming = null })
    }
    SGroup("Journal des trajets") {
        if (shown.isEmpty()) SNote("Aucun trajet pour l'instant. Chaque trajet est enregistré ici quand vous vous garez.")
        else SItem("${shown.size} trajets", Geo.fmtDist(shown.sumOf { it.dist }, engine.imperial) + " au total") { SButton("Effacer", danger = true) { engine.trips.clear(); shown = emptyList() } }
        shown.take(50).forEach { t ->
            val mins = ((t.end - t.start) / 60000L).toInt()
            SItem(
                fmt.format(java.util.Date(t.start)) + (if (t.to.isNotBlank()) " → ${t.to}" else ""),
                "${Geo.fmtDur(mins * 60.0)} · en mouvement ${Geo.fmtDur(t.moving.toDouble())} · max ${Math.round(t.maxSpeed * k)} $unit",
            ) { Text(Geo.fmtDist(t.dist, engine.imperial), color = LocalVw.current.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            when (roads[t.start]) {
                1 -> Row(Modifier.padding(bottom = 6.dp)) { SButton("Enregistrer comme mon itinéraire", primary = true) { uiScope.launch { naming = t to engine.tripRouteName(t) } } }
                2 -> Text("Enregistré" + " ✓", color = LocalVw.current.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
    }
}


/** Share your ETA and places sent from other apps (part of Places & trips). */
/** Your own normal zoom when not on a route: a slider from further out to closer, and Reset. */
@Composable
private fun DefaultZoomRow(prefs: Prefs) {
    val c = LocalVw.current
    val saved = (prefs.s(PreferenceKeys.DEFAULT_ZOOM, "-1").toFloatOrNull() ?: -1f).coerceIn(-2f, 2f)
    var v by remember(saved) { mutableStateOf(saved) }
    fun save(x: Float) = prefs.put(PreferenceKeys.DEFAULT_ZOOM, String.format(java.util.Locale.US, "%.2f", x))
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(L.t("Default zoom"), L.t("When you're not on a route. Auto zoom still pulls out at speed and moves in at junctions, round your setting. Or zoom with + and − on the map and tap \"Make this my default\"")) {
            if (kotlin.math.abs(v + 1f) > 0.01f) SButton(L.t("Reset")) { v = -1f; save(-1f) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Plus loin", color = c.sub, fontSize = 13.sp)
            androidx.compose.material3.Slider(value = v, onValueChange = { v = (Math.round(it * 4f) / 4f) }, onValueChangeFinished = { save(v) },
                valueRange = -2f..2f, colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile), modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Text(L.t("Closer"), color = c.sub, fontSize = 13.sp)
        }
    }
    SToggle(prefs, L.t("Auto zoom"), PreferenceKeys.AUTO_ZOOM, true, L.t("Zooms out at speed and in at junctions. Off keeps one steady zoom, which + and − still change"))
    SToggle(prefs, L.t("Keep my zoom while driving"), PreferenceKeys.KEEP_ZOOM, false, L.t("Off: the map zooms by itself and goes back after a few seconds. On: the zoom you choose with pinch, + or − stays until you change it. Re-centre only centres the car"))
}

/**
 * Sending places from the phone to the head unit (through a free relay, encrypted with the pairing code). The head unit makes the
 * code; you type it on the phone.
 */
@Composable
private fun PhoneLinkGroup(prefs: Prefs) {
    val code = prefs.s(PreferenceKeys.LINK_CODE, "")
    val role = prefs.s(PreferenceKeys.LINK_ROLE, "")
    var typing by remember { mutableStateOf(false) }
    SGroup("Envoyer des lieux depuis votre téléphone", footer = "Associez une seule fois : sur l'autoradio, touchez Associer un téléphone et saisissez son code dans Horizon Nav sur votre téléphone (au même endroit). Ensuite « Envoyer à la voiture » sur l'écran d'itinéraire du téléphone envoie le lieu à l'autoradio, qui le lance à son prochain allumage (sous 12 heures). Les lieux passent par ntfy.sh, un relais de messages gratuit, chiffrés avec votre code pour que seuls votre téléphone et votre voiture puissent les lire.") {
        when {
            code.isNotBlank() && role == "car" -> {
                SItem("Ceci est la voiture", "Associé. Code ${com.headunit.launcher.CarLink.pretty(code)} : saisissez-le sur un autre téléphone pour l'ajouter aussi") {
                    SButton("Dissocier", danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, ""); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                val qr = remember(code) { donateQr(com.headunit.launcher.CarLink.pretty(code), 300) }
                if (qr != null) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)) {
                        androidx.compose.foundation.Image(qr, "Le code d'association en QR code", Modifier.size(98.dp), filterQuality = androidx.compose.ui.graphics.FilterQuality.None)
                    }
                    Text(com.headunit.launcher.CarLink.pretty(code), color = LocalVw.current.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }
            code.isNotBlank() && role == "phone" -> SItem("Ceci est votre téléphone", "Associé à votre voiture (${com.headunit.launcher.CarLink.pretty(code)}). « Envoyer à la voiture » se trouve sur l'écran d'itinéraire, à côté d'Enregistrer") {
                SButton("Dissocier", danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, "") }
            }
            else -> {
                SItem("Sur l'autoradio", "Crée un code à saisir sur votre téléphone") {
                    SButton("Associer un téléphone", primary = true) { prefs.put(PreferenceKeys.LINK_CODE, com.headunit.launcher.CarLink.newCode()); prefs.put(PreferenceKeys.LINK_ROLE, "car"); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                SItem("Sur votre téléphone", "Saisissez le code affiché par l'autoradio") { SButton("Saisir le code") { typing = true } }
                if (typing) SFieldItem("Code de la voiture", "", "Par exemple K7P-4QX-M2D", placeholder = "K7P-4QX-M2D") { t ->
                    val ok = com.headunit.launcher.CarLink.clean(t)
                    if (ok != null) { prefs.put(PreferenceKeys.LINK_CODE, ok); prefs.put(PreferenceKeys.LINK_ROLE, "phone"); typing = false }
                }
            }
        }
    }
}

@Composable
private fun SharingGroups(prefs: Prefs) {
    val ctx = LocalContext.current
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    SGroup("Partager votre heure d'arrivée", footer = "Le bouton de partage de la carte de trajet envoie par SMS votre heure d'arrivée et un lien de carte. Sur un autoradio sans SIM, il ouvre plutôt votre messagerie.") {
        val pickEta = rememberEtaContactPicker(prefs)
        SItem("Envoyer à", prefs.s(PreferenceKeys.ETA_NAME, "").ifBlank { "Personne de choisi" }) {
            SButton(if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isBlank()) "Choisir" else "Changer") { pickEta() }
            if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isNotBlank()) SButton("Effacer", danger = true) { prefs.put(PreferenceKeys.ETA_NUMBER, ""); prefs.put(PreferenceKeys.ETA_NAME, "") }
        }
    }
    SGroup("Lieux depuis d'autres applis", footer = "Partagez un lieu vers Horizon Nav depuis Google Maps, WhatsApp, Contacts ou une page web et l'itinéraire est calculé. Pour ouvrir directement les liens Google Maps ici, touchez Ouvrir par défaut et ajoutez les liens.") {
        SItem("Liens Google Maps") {
            SButton("Ouvrir par défaut") {
                if (android.os.Build.VERSION.SDK_INT >= 31) openSystemSettings(ctx, Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, pkg)
                else openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
            }
        }
    }
}

/** The permissions for the car's own speed, battery level and position (given through Android Auto). */
private val CAR_PERMS = arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, com.headunit.launcher.CarData.CAR_SPEED, com.headunit.launcher.CarData.CAR_FUEL)
private fun carDataAllowed(ctx: android.content.Context) = CAR_PERMS.all { ctx.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }

// ------------------------------------------------------------------ Fuel & charging

@Composable
private fun FuelSection(prefs: Prefs, engine: NavEngine) {
    // (kept in the same units inside whichever are shown, miles per kWh and UK miles per gallon, so saved figures don't change)
    val mi = engine.imperial
    fun num(t: String) = t.filter { it.isDigit() || it == '.' }
    fun fmt1(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(java.util.Locale.US, "%.1f", v)
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    // fork FR : les réglages britanniques (Fuel Finder) ne s'affichent qu'au Royaume-Uni ou s'ils sont déjà remplis
    val ukFuel = engine.detectedCountry.equals("GB", true) || prefs.s(PreferenceKeys.FFID, "").isNotBlank()
    val deFuel = engine.detectedCountry.equals("DE", true) || prefs.s(PreferenceKeys.TANKERKOENIG_KEY, "").isNotBlank()
    val auFuel = engine.detectedCountry.equals("AU", true) || prefs.s(PreferenceKeys.NSW_FUEL_KEY, "").isNotBlank()
    SGroup(if (ukFuel) "Prix des carburants" else "Carburant", footer = if (ukFuel) "Au Royaume-Uni, les prix en direct viennent du service gouvernemental Fuel Finder. C'est gratuit : sur gov.uk, cherchez « Fuel Finder », inscrivez-vous comme destinataire d'informations avec un GOV.UK One Login, puis collez ici l'identifiant et le secret client. Sans eux la liste des stations fonctionne, mais sans les prix. (En France, les prix sont automatiques : voir plus bas.)" else if (!deFuel) "Les prix en France et en Autriche s'affichent tout seuls. La clé Tankerkönig (prix en Allemagne) apparaît ici quand vous y êtes." else null) {
        SChoice("Votre carburant", listOf("E10" to "SP95-E10", "E5" to "SP98", "B7" to "Gazole", "E85" to "Superéthanol (E85)", "LPG" to "GPL", "EV" to "Électrique"), prefs.s(PreferenceKeys.FUEL_TYPE, "E10")) { prefs.put(PreferenceKeys.FUEL_TYPE, it) }
        SToggle(prefs, "Proposer un plein sur les longs trajets", "smartfuel", true, if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") (if (mi) "Au-delà d'environ 95 miles" else "Au-delà d'environ 150 km") + ", une borne sur le trajet avec le plus petit détour" else (if (mi) "Au-delà d'environ 95 miles" else "Au-delà d'environ 150 km") + ", la station la moins chère sur le trajet")
        if (ukFuel) {
            SFieldItem("Identifiant client", prefs.s(PreferenceKeys.FFID, "")) { prefs.put(PreferenceKeys.FFID, it.trim()) }
            SFieldItem("Secret client", prefs.s(PreferenceKeys.FFSECRET, ""), password = true) { prefs.put(PreferenceKeys.FFSECRET, it.trim()) }
            var st by remember { mutableStateOf(FuelFinder.status) }
            var busy by remember { mutableStateOf(false) }
            SItem("Prix", st.ifBlank { if (FuelFinder.configured(prefs)) "Pas encore téléchargé" else "Renseignez d'abord vos identifiants" }) {
                SButton(if (busy) "Mise à jour…" else "Mettre à jour maintenant", primary = true) {
                    if (!busy && FuelFinder.configured(prefs)) {
                        busy = true; st = "Téléchargement des stations et des prix (une minute la première fois)…"
                        sc.launch {
                            try { withContext(Dispatchers.IO) { FuelFinder.refresh(ctx, prefs, force = true) } } catch (e: Exception) { }
                            st = FuelFinder.status; busy = false
                        }
                    }
                }
            }
            SItem("Un prix erroné ?") { SButton("Le signaler") { openSystemSettings(ctx, android.content.Intent.ACTION_VIEW, android.net.Uri.parse(FuelFinder.REPORT_URL)) } }
        }
    }
    if (deFuel || auFuel) SGroup(if (ukFuel) "Prix des carburants hors Royaume-Uni" else "Prix des carburants", footer = "La France et l'Autriche fonctionnent toutes seules, via les services de prix de leurs gouvernements. L'Allemagne demande une clé gratuite sur creativecommons.tankerkoenig.de (Tankerkönig). L'Australie (Nouvelle-Galles du Sud et Tasmanie) demande une clé et un secret API gratuits sur api.nsw.gov.au (Fuel API). Ailleurs la liste des stations fonctionne, sans les prix.") {
        if (deFuel) SFieldItem("Clé Tankerkönig (Allemagne)", prefs.s(PreferenceKeys.TANKERKOENIG_KEY, ""), placeholder = "Collez la clé", password = true) { prefs.put(PreferenceKeys.TANKERKOENIG_KEY, it.trim()) }
        if (auFuel) SFieldItem("Clé API FuelCheck (Australie)", prefs.s(PreferenceKeys.NSW_FUEL_KEY, ""), sub = "Nouvelle-Galles du Sud et Tasmanie", placeholder = "Collez la clé API", password = true) { prefs.put(PreferenceKeys.NSW_FUEL_KEY, it.trim()) }
        if (auFuel) SFieldItem("Secret API FuelCheck", prefs.s(PreferenceKeys.NSW_FUEL_SECRET, ""), placeholder = "Collez le secret API", password = true) { prefs.put(PreferenceKeys.NSW_FUEL_SECRET, it.trim()) }
    }
    if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") SGroup(L.t("Your electric car"), footer = L.t("With the efficiency and price filled in, each route shows roughly what it will cost to charge for. The efficiency and battery size also give the battery estimate on the trip card and the charging stop suggestions (set your battery level on the route options).")) {
        SToggle(prefs, L.t("Battery estimate on the trip card"), PreferenceKeys.EV_PCT_CARD, true, L.t("Roughly how much battery you'll arrive with, on the phone and Android Auto. It's worked out from your settings, not read from the car"))
        // fork FR : la batterie réelle de la voiture, lue dans Home Assistant au moment de choisir une destination
        SFieldItem("Home Assistant : adresse", prefs.s(com.headunit.launcher.HaBattery.URL_KEY, ""),
            "Pour lire la batterie réelle de la voiture (ex. https://xxxx.ui.nabu.casa)" + com.headunit.launcher.HaBattery.status.takeIf { it.isNotBlank() }.let { if (it != null) " · $it" else "" },
            placeholder = "https://…") { prefs.put(com.headunit.launcher.HaBattery.URL_KEY, it.trim()) }
        SFieldItem("Home Assistant : jeton longue durée", prefs.s(com.headunit.launcher.HaBattery.TOKEN_KEY, ""),
            "Profil Home Assistant › Sécurité › Jetons d'accès longue durée", password = true) { prefs.put(com.headunit.launcher.HaBattery.TOKEN_KEY, it.trim()) }
        SFieldItem("Home Assistant : entité batterie (%)", prefs.s(com.headunit.launcher.HaBattery.ENTITY_KEY, ""),
            "L'entité du niveau de charge, ex. sensor.mg4_soc", placeholder = "sensor.…") { prefs.put(com.headunit.launcher.HaBattery.ENTITY_KEY, it.trim()) }
        SFieldItem("Home Assistant : entité consommation (facultatif)", prefs.s(com.headunit.launcher.HaBattery.CONS_KEY, ""),
            "Vide : calculée d'après l'autonomie et l'énergie restante (MG via saic-gateway). Sinon une entité en kWh/100 km ou km/kWh. Remplit tout seul la Consommation et la Batterie utile", placeholder = "sensor.…") { prefs.put(com.headunit.launcher.HaBattery.CONS_KEY, it.trim()) }
        SToggle(prefs, L.t("Show petrol stations too"), PreferenceKeys.EV_SHOW_FUEL, false, L.t("The Fuel button on the map page (on the phone and Android Auto). Off: Charging takes its place"))
        // the charger list: only fast enough ones, and only the providers you use (Seali7Aut, #343)
        SChoice(L.t("Charger speed"), listOf("0" to L.t("Any"), "22" to "22 kW+", "50" to "50 kW+", "150" to "150 kW+"), prefs.i(PreferenceKeys.EV_MIN_KW, 0).toString(),
            L.t("Hide chargers slower than this. Chargers whose speed isn't known are still shown")) { prefs.put(PreferenceKeys.EV_MIN_KW, it.toIntOrNull() ?: 0) }
        SChoice(L.t("Charger detour"), listOf("0" to L.t("Usual"), "5" to L.t("{0} min", 5), "10" to L.t("{0} min", 10), "15" to L.t("{0} min", 15)), prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0).toString(),
            L.t("On a route, how many minutes off it a charger can be and still be listed. Bigger finds chargers further from the road")) { prefs.put(PreferenceKeys.EV_DETOUR_MIN, it.toIntOrNull() ?: 0) }
        SFieldItem(L.t("Only these providers"), prefs.s(PreferenceKeys.EV_PROVIDERS, ""), L.t("Names separated by commas. Blank shows all"), placeholder = "Ionity, Tesla, Fastned") { prefs.put(PreferenceKeys.EV_PROVIDERS, it.take(120)) }
        if (mi) SFieldItem(L.t("Efficiency (miles per kWh)"), prefs.s(PreferenceKeys.EVMPK, ""), L.t("Your usual mixed driving in mild weather. The app allows for speed, cold and hills, and on Android Auto it learns your car from its battery level, if the car shares it and car data is allowed"), placeholder = L.t("e.g. 3.5"), number = true) { s -> prefs.put(PreferenceKeys.EVMPK, num(s).take(5)) }
        else SFieldItem(L.t("Efficiency (km per kWh)"), prefs.s(PreferenceKeys.EVMPK, "").toDoubleOrNull()?.let { fmt1(it * 1.609344) } ?: "", L.t("Your usual mixed driving in mild weather. The app allows for speed, cold and hills, and on Android Auto it learns your car from its battery level, if the car shares it and car data is allowed"), placeholder = L.t("e.g. 5.6"), number = true) { s ->
            prefs.put(PreferenceKeys.EVMPK, num(s).toDoubleOrNull()?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.3f", it / 1.609344) } ?: "")
        }
        SFieldItem("Batterie utile (kWh)", prefs.s(PreferenceKeys.EV_BATTERY_KWH, ""), "Pour l'estimation de batterie et les arrêts recharge (60 si vide)", placeholder = "ex. 64", number = true) { s -> prefs.put(PreferenceKeys.EV_BATTERY_KWH, s.filter { it.isDigit() || it == '.' }.take(5)) }
        SFieldItem("Puissance de charge maximale (kW)", prefs.s("ev_max_kw", ""), "Pour le temps de recharge aux arrêts proposés (135 si vide). Voir la fiche technique de la voiture", placeholder = "ex. 135", number = true) { s -> prefs.put("ev_max_kw", s.filter { it.isDigit() }.take(3)) }
        // (in currencies where a kWh or a litre costs more than a few of the main unit, rupees or kroner say, the price is asked for
        // as it's normally written, in that currency: bijindas)
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        SFieldItem(if (!small) L.t("Electricity price per kWh ({0})", sym) else if (mi) L.t("Electricity price (pence per kWh)") else L.t("Electricity price (cents per kWh)"), prefs.s(PreferenceKeys.EVPPK, ""), placeholder = if (small) L.t("e.g. 28") else "", number = true) { s -> prefs.put(PreferenceKeys.EVPPK, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) }
        // (only with car data on and allowed, Settings > Android Auto: the battery level it learns from comes from there)
        if (prefs.b(PreferenceKeys.CAR_DATA, true) && carDataAllowed(ctx)) SToggle(prefs, L.t("Learn from your driving"), PreferenceKeys.EV_LEARN, true, L.t("Your car's battery use is learned from real driving, to improve the battery estimate. At the moment this only works with Android Auto, and only if your car supports car data and shares its battery level"))
    } else SGroup(L.t("Fuel cost on the route options"), footer = L.t("With both filled in, each route shows roughly what it will cost in fuel.")) {
        if (mi) SFieldItem(L.t("Fuel economy (miles per gallon)"), prefs.s(PreferenceKeys.FUELMPG, ""), placeholder = L.t("e.g. 45"), number = true) { s -> prefs.put(PreferenceKeys.FUELMPG, num(s).take(5)) }
        // litres per 100 km: 282.48 / UK miles per gallon
        else SFieldItem("Consommation (litres aux 100 km)", prefs.s(PreferenceKeys.FUELMPG, "").toDoubleOrNull()?.takeIf { it > 0 }?.let { fmt1(282.481 / it) } ?: "", placeholder = "ex. 6.3", number = true) { s ->
            prefs.put(PreferenceKeys.FUELMPG, num(s).toDoubleOrNull()?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.2f", 282.481 / it) } ?: "")
        }
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        SFieldItem(if (!small) "Prix du carburant au litre ($sym)" else if (mi) "Prix du carburant (pence par litre)" else "Prix du carburant (centimes par litre)", prefs.s(PreferenceKeys.FUELPPL, ""), placeholder = if (small) "ex. 1,899" else "", number = true) { s -> prefs.put(PreferenceKeys.FUELPPL, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) }
    }
    EvLearnedGroup(prefs, engine)
    // (ZarulOfficial #316)
    SGroup("Coût réel du carburant") {
        SToggle(prefs, "Coût réel du carburant", PreferenceKeys.LIVE_FUEL, false, "Ce que le trajet a coûté jusqu'ici, d'après la distance vraiment parcourue, sous les chiffres de la carte de trajet, et le total à l'arrivée. Utilise la consommation et le prix ci-dessus")
    }
}


/** What the app has learned about the electric car from its drives, next to the start figures. Only there once something has been learned. */
@Composable
private fun EvLearnedGroup(prefs: Prefs, engine: NavEngine) {
    if (!engine.isEv) return
    val text = prefs.s(PreferenceKeys.EV_SAMPLES, "")
    val learned = remember(text) { EvModel.learned(text) } ?: return
    val mi = engine.imperial
    val k = engine.evKwhPerKm()
    val kwh = engine.evBatteryKwh()
    val start = remember(k) { EvModel.start(k) }
    val now = remember(text, k, kwh) { EvModel.params(text, k, kwh) }
    // (the model is in kWh per km; shown as km or miles per kWh, like the efficiency field above)
    fun eff(c: Double) = String.format(java.util.Locale.US, "%.1f", 1.0 / (c * (if (mi) 1.609344 else 1.0)))
    fun pct(s: Double, n: Double): String { val d = Math.round((s / n - 1.0) * 100.0).toInt(); return (if (d > 0) "+" else "") + "$d%" }
    val unit = if (mi) L.t("miles per kWh") else L.t("km per kWh")
    @Composable fun band(title: String, s: Double, n: Double, km: Double) = SItem(title,
        if (km < 1.0) L.t("Start {0} {1}, not driven yet", eff(s), unit)
        else L.t("Start {0}, now {1} {2} ({3})", eff(s), eff(n), unit, pct(s, n)) + "\n" + L.t("learned from {0}", Geo.fmtDist(km * 1000.0, mi)))
    SGroup(L.t("What your car has learned"), footer = L.t("Worked out from your car's battery level on Android Auto. A speed you haven't driven yet stays at the start figure.")) {
        SItem(L.t("Learned from {0} stretches of driving, {1} in all", learned.pieces, Geo.fmtDist(learned.km * 1000.0, mi)))
        band(L.t("Town ({0})", if (mi) "30 mph" else "50 km/h"), start.c50, now.c50, learned.km50)
        band(L.t("Open road ({0})", if (mi) "55 mph" else "90 km/h"), start.c90, now.c90, learned.km90)
        band(L.t("Motorway ({0})", if (mi) "80 mph" else "130 km/h"), start.c130, now.c130, learned.km130)
        SItem(L.t("Cold weather"), L.t("Start {0}, now {1} kW per °C below 18 °C", String.format(java.util.Locale.US, "%.2f", start.coldKw), String.format(java.util.Locale.US, "%.2f", now.coldKw)))
        SItem(L.t("Forget what it learned")) { SButton(L.t("Clear"), danger = true) { prefs.put(PreferenceKeys.EV_SAMPLES, "") } }
    }
}

/** Town and village names for your country, so search works with no signal even without the full pack. */
@Composable
private fun OfflinePlacesGroup(engine: NavEngine) {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    // the country of the chosen pack, else the one you're in
    val cc = engine.chosenPack().country.ifBlank { engine.detectedCountry }.ifBlank { "GB" }
    val where = countryName(cc)
    var state by remember { mutableStateOf(if (OfflinePlaces.installed(ctx)) "Installé (%.1f Mo)".format(OfflinePlaces.sizeMb(ctx)) else "Non téléchargé") }
    var busy by remember { mutableStateOf(false) }
    SGroup("Noms de lieux", footer = "Un petit téléchargement des villes et villages ($where), pour les chercher sans réseau même sans le pack complet.") {
        SItem("Villes et villages", state) {
            SButton(if (busy) "Téléchargement…" else if (OfflinePlaces.installed(ctx)) "Mettre à jour" else "Télécharger", primary = !OfflinePlaces.installed(ctx)) {
                if (!busy) {
                    busy = true; state = "Téléchargement (réseau nécessaire)…"
                    sc.launch {
                        try {
                            val n = withContext(Dispatchers.IO) { OfflinePlaces.download(ctx, cc) }
                            state = "Installé : $n lieux"; engine.toast("Lieux hors ligne prêts", 3000)
                        } catch (e: Exception) { state = "Échec : ${e.message}" } finally { busy = false }
                    }
                }
            }
            if (OfflinePlaces.installed(ctx) && !busy) SButton("Retirer", danger = true) { OfflinePlaces.delete(ctx); state = "Non téléchargé" }
        }
    }
}

// ------------------------------------------------------------------ Screen & theme, Layout & buttons

/** Screen & theme: the look, the size of everything, brightness. */
@Composable
private fun ScreenSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("App theme")) {
        SChoice(L.t("App theme"), listOf("dock" to L.t("Horizon"), "classic" to L.t("Classic")), if (com.headunit.launcher.AppLook.dock) "dock" else "classic",
            L.t("Horizon: rounded cards and one small dock of buttons")) { prefs.put(PreferenceKeys.APP_STYLE, it) }
        SToggle(prefs, L.t("Glass panels"), "glass", false, L.t("See-through cards tinted by the map. Off gives solid cards"))
        val screenConfig = androidx.compose.ui.platform.LocalConfiguration.current
        val autoPercent = recommendedMainUiScale(screenConfig.screenWidthDp, screenConfig.screenHeightDp)
        val autoScale = prefs.b(PreferenceKeys.UI_AUTO_SCALE, prefs.s(PreferenceKeys.UI_SCALE, "").isBlank())
        SItem(
            "Mise à l'échelle automatique",
            if (autoScale) "Selon la taille et la forme de l'écran (actuellement $autoPercent %)" else "Taille manuelle du texte et des boutons activée"
        ) {
            Switch(checked = autoScale, onChange = { enabled ->
                if (!enabled) prefs.put(PreferenceKeys.UI_SCALE, 100)
                prefs.put(PreferenceKeys.UI_AUTO_SCALE, enabled)
            })
        }
        SSlider(
            "Taille du texte et des boutons",
            (if (autoScale) autoPercent else prefs.i(PreferenceKeys.UI_SCALE, 100)).toFloat(),
            60f..140f, "%", sub = if (autoScale) "Déplacez le curseur pour passer en taille manuelle" else "Réglez à la main, ou réactivez la mise à l'échelle automatique", steps = 15, reset = 100f
        ) {
            prefs.put(PreferenceKeys.UI_AUTO_SCALE, false)
            prefs.put(PreferenceKeys.UI_SCALE, it)
        }
    }
    SGroup(L.t("Brightness")) {
        SSlider(L.t("Brightness"), prefs.i(PreferenceKeys.BRIGHT, 100).toFloat(), 10f..100f, "%", sub = L.t("100% leaves it to the system"), live = true) { prefs.put(PreferenceKeys.BRIGHT, it) }
        SToggle(prefs, L.t("Dim the screen at night"), "dimnight", false)
        SToggle(prefs, L.t("Dim the screen in tunnels"), PreferenceKeys.DIMTUNNEL, false, L.t("While your route goes through a tunnel, day or night, so the screen doesn't dazzle"))
    }
    SGroup(L.t("Screen")) {
        SToggle(prefs, L.t("Full screen"), PreferenceKeys.FULLSCREEN, true, L.t("Hides the status and navigation bars. Turn off if your head unit has its own bar (climate, home button) that the map covers"))
        SToggle(prefs, L.t("Keep the screen on"), "keepon", true)
        SToggle(prefs, L.t("Keep the screen on without a route"), PreferenceKeys.KEEPON_NOROUTE, false, L.t("On a phone the screen stays on only while you navigate. Turn this on to keep it on while you just watch the map and traffic. Uses more battery"))
    }
}

/** Layout & buttons: where things sit, how big they are, which buttons show, and what else is on the screen while you drive. */
@Composable
private fun LayoutSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Card positions"), L.t("Where the turn card, trip card and speedometer sit on a wide screen (portrait screens keep the cards across the top and bottom)")) {
        SChoice(L.t("Turn card"), listOf("auto" to L.t("By steering wheel"), "left" to L.t("Top left"), "right" to L.t("Top right")), prefs.s(PreferenceKeys.CARDS_SIDE, "auto")) { prefs.put(PreferenceKeys.CARDS_SIDE, it) }
        SChoice(L.t("Trip card"), listOf("auto" to L.t("Under the turn card"), "left" to L.t("Bottom left"), "centre" to L.t("Bottom centre"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.TRIP_POS, "auto")) { prefs.put(PreferenceKeys.TRIP_POS, it) }
        SChoice(L.t("Speedometer"), listOf("auto" to L.t("Away from the cards"), "left" to L.t("Bottom left"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.SPEED_SIDE, "auto")) { prefs.put(PreferenceKeys.SPEED_SIDE, it) }
        SPictureChoice(L.t("Speed position"), L.t("On the side away from the cards, so it never covers them. Move it up if your hand covers it"),
            listOf("bottom" to L.t("Bottom"), "middle" to L.t("Middle"), "top" to L.t("Top")), prefs.s(PreferenceKeys.SPEED_POS, "bottom"), { id, c -> speedPicture(id, c) },
        ) { prefs.put(PreferenceKeys.SPEED_POS, it) }
    }
    SGroup(L.t("Map buttons"), footer = L.t("Map options is always there. Overview shows the whole route for a few seconds, then goes back to following you")) {
        val hidden = prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",").filter { it.isNotBlank() }
        listOf("compass" to L.t("Compass"), "report" to L.t("Report"), "sound" to L.t("Sound (while navigating)"), "routes" to L.t("Other routes (while navigating)"),
            "clean" to L.t("Clean view (while navigating)"), "overview" to L.t("Overview (while navigating)"))// (Horizon theme: the others are always under its More button)
            .filter { (id, _) -> !com.headunit.launcher.AppLook.dock || id == "compass" || id == "report" || id == "sound" }.forEach { (id, name) ->
            val on = id !in hidden
            val set = { v: Boolean -> prefs.put(PreferenceKeys.RAIL_HIDDEN, (if (v) hidden - id else (hidden + id).distinct()).joinToString(",").ifEmpty { "none" }) }
            SItem(name, onClick = { set(!on) }) { Switch(on, { set(it) }) }
        }
    }
    SGroup(L.t("Sizes")) {
        SSlider(L.t("Card size"), prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Turn, trip and route cards"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_CARD_SIZE, it) }
        SSlider(L.t("Turn arrow size"), prefs.i(PreferenceKeys.TURN_ARROW, 100).toFloat(), 80f..200f, "%", sub = L.t("The arrow on the turn card, on its own"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.TURN_ARROW, it) }
        SSlider(L.t("Turn card width"), prefs.i(PreferenceKeys.TURN_WIDTH, 100).toFloat(), 60f..130f, "%", sub = L.t("How far the turn card reaches across the map"), steps = 13, reset = 100f) { prefs.put(PreferenceKeys.TURN_WIDTH, it) }
        SSlider(L.t("Turn card height"), prefs.i(PreferenceKeys.TURN_HEIGHT, 100).toFloat(), 70f..130f, "%", sub = L.t("The room above and below the writing"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.TURN_HEIGHT, it) }
        SSlider(L.t("Button size"), prefs.i(PreferenceKeys.MAIN_BUTTON_SIZE, buttonSizeDefault(LocalContext.current)).toFloat(), 70f..150f, "%", sub = L.t("On-screen controls"), steps = 15, reset = buttonSizeDefault(LocalContext.current).toFloat()) { prefs.put(PreferenceKeys.MAIN_BUTTON_SIZE, it) }
        SSlider(L.t("Text size"), prefs.i(PreferenceKeys.MAIN_TEXT_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Independent text scaling"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_TEXT_SIZE, it) }
        SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.ROAD_NAME_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("The name of the road you're on, under your arrow"), steps = 12, reset = 100f) { prefs.put(PreferenceKeys.ROAD_NAME_SIZE, it) }
    }
    SGroup(L.t("On an upright screen")) {
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("New portrait layout"), PreferenceKeys.PORTRAIT_SHEET, true, L.t("On an upright screen with no route: just the search bar at the top, and your places, music and notices in a sheet along the bottom"))
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Map buttons within reach"), PreferenceKeys.RAIL_REACH, false, L.t("At the bottom right, above the speed. Off keeps them at the top. Short screens fold the less used ones under a More button"))
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Show every notice"), PreferenceKeys.SHEET_ALL_NOTICES, false, L.t("On the folded home sheet: the planned trip, parked car, when to leave, weather and fuel, offline map and updates, instead of the two most important and a line saying how many more"))
        SToggle(prefs, L.t("Search bar at the bottom"), PreferenceKeys.SEARCH_BOTTOM, com.headunit.launcher.AppLook.dock, L.t("Just above the home sheet, within reach, with the results above it and the keyboard under it. Off keeps it at the top"))
    }
    SGroup(L.t("While driving")) {
        // (under your arrow, a steady pill at the bottom, or none: the switch below only ever covered the bottom one, marcpapi-dotcom #582)
        val nameAt = prefs.s(PreferenceKeys.ROAD_NAME_AT, "arrow")
        SChoice(L.t("Where the road name goes"), listOf("arrow" to L.t("Under the arrow"), "bottom" to L.t("At the bottom"), "off" to L.t("Off")), nameAt,
            if (nameAt == "bottom") L.t("A steady pill at the bottom of the screen") else null) { prefs.put(PreferenceKeys.ROAD_NAME_AT, it) }
        if (nameAt == "arrow") SToggle(prefs, L.t("Road name when driving without a route"), "cruise", true)
        if (nameAt != "off" && (nameAt == "bottom" || prefs.b("cruise", true))) SToggle(prefs, L.t("Heading next to the road name"), PreferenceKeys.CRUISE_HEADING, true, L.t("\"Heading E\" after the road. Off shows just the road"))
        SToggle(prefs, L.t("Clock on the map"), PreferenceKeys.CLOCK_MAP, false, L.t("The time, with the speedometer. Handy when the head unit's status bar is covered"))
        SToggle(prefs, L.t("Lock typing while driving"), "drivelock", false, L.t("Voice search still works"))
        SToggle(prefs, L.t("Media controls"), PreferenceKeys.MEDIA_BAR, false, L.t("Back, play / pause and next at the bottom of the screen while music or radio plays on this device, from any app"))
        if (prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.songInfoPossible) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            // (checked again every couple of seconds while this shows, so it changes when you come back from Android's page)
            var granted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.headunit.launcher.MediaNow.accessGranted(ctx)) }
            LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2000); granted = com.headunit.launcher.MediaNow.accessGranted(ctx) } }
            SItem(L.t("Song and artwork"), L.t("Shows what's playing. Needs notification access, the same as home screen apps use for their media controls"),
                onClick = { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }) {
                if (granted) Text("Autorisée", color = LocalVw.current.sub, fontSize = 14.sp) else SButton("Autoriser") { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }
            }
        }
    }
}

// ------------------------------------------------------------------ Android Auto

@Composable
private fun AndroidAutoSection(prefs: Prefs) {
    val ctx = LocalContext.current
    // Android Auto only lists apps that weren't installed from Play when its own "Sources inconnues" is on, and some phones hide them
    // anyway: the steps that get it showing, with shortcuts
    val gh = "com.google.android.projection.gearhead"
    val ghUri = android.net.Uri.parse("package:$gh")
    val hasAa = remember { try { ctx.packageManager.getPackageInfo(gh, 0); true } catch (e: Exception) { false } }
    val source = remember {
        try {
            val inst = if (android.os.Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
                else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName)
            when (inst) {
                "com.android.vending" -> "Google Play (Android Auto l'affiche sans rien faire de plus)"
                null -> "Inconnu (installé depuis un fichier) : nécessite Sources inconnues dans Android Auto"
                ctx.packageName -> "Mise à jour intégrée d'Horizon Nav : nécessite Sources inconnues dans Android Auto"
                else -> "$inst : nécessite Sources inconnues dans Android Auto"
            }
        } catch (e: Exception) { "Inconnu" }
    }
    SGroup("Installation", footer = "Si Horizon Nav n'apparaît pas dans Android Auto : 1. Ouvrez les paramètres d'Android Auto, touchez une dizaine de fois le numéro de version en bas, puis dans le menu en haut à droite ouvrez les Paramètres pour les développeurs et activez Sources inconnues. 2. De retour dans les paramètres d'Android Auto, ouvrez Personnaliser le lanceur et vérifiez que Horizon Nav est coché. 3. Forcez l'arrêt d'Android Auto (Infos sur l'appli ci-dessous), débranchez et rebranchez. Si elle n'apparaît toujours pas, l'Android Auto de votre téléphone n'affiche que les applis installées par le Play Store : installez l'APK avec un installateur qui déclare le Play Store comme source (par exemple « adb install -i com.android.vending », ou une appli comme AAAD ou Install with Options).") {
        SItem("Installé par", source + if (source.startsWith("Google Play")) (if (prefs.b("aadirect", true)) " · mises à jour : directes, comme AAEnabler" else " · mises à jour : à installer avec AAEnabler") else "")
        SItem("Paramètres d'Android Auto", if (hasAa) null else "Android Auto n'est pas installé sur ce téléphone") {
            if (hasAa) SButton("Ouvrir") {
                val i = ctx.packageManager.getLaunchIntentForPackage(gh) ?: aaSettingsIntent(ctx, gh)
                try {
                    if (i != null) ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) else openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri)
                } catch (e: Exception) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri) }
            }
        }
        if (hasAa) SItem("Infos sur l'appli Android Auto", "Pour forcer son arrêt après avoir modifié ses paramètres") {
            SButton("Infos sur l'appli") { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri) }
        }
        // the most asked question: Android Auto only lists apps from Google Play unless told otherwise
        if (hasAa && BuildConfig.STORE != "play") SItem("Absent d'Android Auto ?", "1. Dans les réglages d'Android Auto, touchez plusieurs fois Version pour débloquer les paramètres pour les développeurs, puis activez Sources inconnues. " +
            "2. Forcez l'arrêt d'Android Auto (Infos sur l'appli ci-dessus) et reconnectez. 3. S'il n'apparaît toujours pas, installez Horizon Nav avec l'appli gratuite AAEnabler, nécessaire pour la plupart. " +
            "Les demandes vocales via le micro d'Android Auto peuvent ne pas atteindre les applis hors Google Play : utilisez plutôt le bouton de recherche de l'appli.") {
            SButton("AAEnabler") {
                try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/malebuffy/AAEnabler")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (e: Exception) { android.widget.Toast.makeText(ctx, "Pas de navigateur sur cet appareil : cherchez AAEnabler sur GitHub", android.widget.Toast.LENGTH_LONG).show() }
            }
        }
    }
    CarTripButtonsGroup(prefs)
    SGroup {
        SChoice("Fonctionnement au frais", listOf("off" to "Désactivé", "auto" to "Automatique", "always" to "Toujours"), prefs.s(PreferenceKeys.CAR_COOL, "off"),
            "Pour les téléphones qui chauffent : 30 images par seconde, vue 3D adoucie, sans pluie ni lumières. Automatique l'active quand le téléphone signale qu'il chauffe") { prefs.put(PreferenceKeys.CAR_COOL, it) }
        if (com.headunit.launcher.BuildConfig.STORE != "play") SToggle(prefs, "Barre de recherche et lieux sur la carte", PreferenceKeys.CAR_MAPUI, true, "Désactivé pour une voiture à molette : toute la carte, avec Rechercher, Domicile et Travail dans Lieux (★)")
        if (com.headunit.launcher.BuildConfig.STORE != "play" && prefs.b(PreferenceKeys.CAR_MAPUI, true)) SChoice("Les masquer après", listOf("30" to "30 s", "60" to "1 min", "120" to "2 min", "300" to "5 min", "0" to "Jamais"),
            prefs.s(PreferenceKeys.CAR_MAPUI_HIDE, "0"), "Reviennent quand vous touchez l'écran") { prefs.put(PreferenceKeys.CAR_MAPUI_HIDE, it) }
        SToggle(prefs, "Bouton du son sur la carte", PreferenceKeys.CAR_SOUND_BTN, true, "Son activé / Alertes seulement / Muet, hors navigation. Désactivé laisse plus de place aux Lieux récents ; le même choix est dans les Réglages de la voiture")
    }
    // Voice search from the car screen's microphone button listens through the app, which needs the microphone allowed. Android
    // only lets an app ask from its own screen (asking from the car screen is refused on newer Android), so it's asked here
    run {
        var micOk by remember { mutableStateOf(ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
        val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> micOk = granted }
        SGroup("Localisation") {
            SToggle(prefs, "Utiliser le GPS de la voiture", PreferenceKeys.CAR_GPS, true, "Désactivé : seul le GPS du téléphone donne votre position et votre direction. Essayez de le désactiver si la flèche se met de travers ou est en retard")
        }
        SGroup("Batterie du téléphone") {
            SToggle(prefs, "Batterie du téléphone sur l'écran de la voiture", PreferenceKeys.CAR_PHONE_BATTERY, false, "Le niveau de batterie du téléphone à côté du compteur")
        }
        SGroup("Recherche vocale sur l'écran de la voiture", footer = "Avec le micro autorisé, le bouton micro de l'écran de la voiture écoute tout de suite. Sinon, il ouvre l'écran de recherche d'Android Auto, qui a son propre micro.") {
            SItem("Microphone", if (micOk) "Autorisée" else "Non autorisé") {
                if (!micOk) SButton("Autoriser", primary = true) { askMic.launch(android.Manifest.permission.RECORD_AUDIO) }
            }
        }
    }
    // The car's own speed, battery level and position, read through Android Auto (Car App API 3): runtime permissions, asked
    // here for the same reason as the microphone
    run {
        val carPerms = CAR_PERMS
        fun carOk() = carDataAllowed(ctx)
        var ok by remember { mutableStateOf(carOk()) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok = carOk() }
        val carDataOn = prefs.b(PreferenceKeys.CAR_DATA, true)
        // (switched off: the battery level the car gave is forgotten at once, not at its next reading)
        if (!carDataOn) LaunchedEffect(Unit) { com.headunit.launcher.CarData.soc = null }
        SGroup(L.t("Car data"), footer = L.t("Lets Android Auto pass on the car's speed, battery level and position. Without it the app uses GPS and the battery % you set.") + " " + L.t("Your car has to support car data for this to work.")) {
            SToggle(prefs, L.t("Use car data"), PreferenceKeys.CAR_DATA, true, L.t("Off ignores the car's speed, battery level and position, even when allowed"))
            SItem(L.t("Speed, battery and position"), if (ok) L.t("Allowed") else L.t("Not allowed")) {
                if (!ok) SButton(L.t("Allow"), primary = true) { ask.launch(carPerms.filter { ctx.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
                    // Android 12+ ignores a request for fine location without coarse location in the same request
                    .let { if (android.Manifest.permission.ACCESS_FINE_LOCATION in it) it + android.Manifest.permission.ACCESS_COARSE_LOCATION else it }.toTypedArray()) }
            }
        }
    }
    SGroup("Position des cartes sur l'écran de la voiture", "La carte de direction reste en haut à gauche dans Android Auto, là où ses propres boutons laissent de la place") {
        SChoice("Carte de trajet", listOf("auto" to "Sous la carte de direction", "centre" to "En bas au centre", "right" to "En bas à droite"), prefs.s(PreferenceKeys.CAR_TRIP_POS, "auto")) { prefs.put(PreferenceKeys.CAR_TRIP_POS, it) }
        // (Android Auto's split screen, the map in a tile beside another app: a bar along the bottom, or a narrow column, GitHub)
        SChoice("Carte du trajet en écran partagé", listOf("bar" to "Barre en bas", "column" to "Colonne à gauche"), prefs.s(PreferenceKeys.CAR_SPLIT_TRIP, "bar")) { prefs.put(PreferenceKeys.CAR_SPLIT_TRIP, it) }
        // (one choice for where the speedometer goes: it used to be two, "Speedometer" here for the bottom corner and "Speed
        // position on the car screen" further down, and the first did nothing unless the second was on Bottom)
        SChoice("Compteur", listOf("bl" to "En bas à gauche", "br" to "En bas à droite", "middle" to "Sous la carte de direction", "top" to "En haut à droite"), prefs.carSpeedSpot(),
            "En haut à droite se place dans le coin même, et s'efface tant que les boutons d'Android Auto y sont affichés", wrap = true) { prefs.setCarSpeedSpot(it) }
        SChoice("Style du compteur sur l'écran de la voiture", listOf("app" to "Comme dans l'appli", "compact" to "Compact"), prefs.s(PreferenceKeys.CAR_SPEED_STYLE, "app"),
            "Compact est une petite pastille sombre avec la limite et votre vitesse côte à côte") { prefs.put(PreferenceKeys.CAR_SPEED_STYLE, it) }
    }
    SGroup("Jour et nuit sur l'écran de la voiture") {
        SChoice("Jour et nuit", listOf("sun" to "Soleil", "car" to "Voiture", "phone" to "Téléphone", "day" to "Jour", "night" to "Nuit"), prefs.s(PreferenceKeys.CARTHEME, "sun"),
            when (prefs.s(PreferenceKeys.CARTHEME, "sun")) { "sun" -> "Passe en mode nuit au coucher du soleil et en mode jour à son lever, là où vous êtes"; "car" -> "Suit le réglage de la voiture (ses phares ou son propre mode)"; "phone" -> "Clair ou sombre comme le téléphone"; else -> null }) { prefs.put(PreferenceKeys.CARTHEME, it) }
    }
    SGroup("Tailles sur l'écran de la voiture") {
        // quick choices for the Overall size below (it shows none of them highlighted when set to something in between)
        // (Large and Extra large follow what fits this car's screen: fixed at 135% and 175% they were often more than fits and did nothing, #681)
        val carPresets = com.headunit.launcher.CarScalePolicy.presets(prefs.i(PreferenceKeys.CARSCALE_MAX, 0))
        val presetNames = listOf(L.t("Compact"), L.t("Standard"), L.t("Large"), L.t("Extra large"))
        SChoice(L.t("Car screen size"), carPresets.mapIndexed { i, v -> v.toString() to presetNames[i] }, prefs.i(PreferenceKeys.CARSCALE, 100).toString(),
            L.t("Quick choices for the overall size; the slider below sets any size")) { prefs.put(PreferenceKeys.CARSCALE, it.toInt()) }
        SSlider(L.t("Overall size on the car screen"), prefs.i(PreferenceKeys.CARSCALE, 100).toFloat(), 40f..300f, "%", sub = L.t("Base scale for the whole overlay") + (prefs.i(PreferenceKeys.CARSCALE_MAX, 0).takeIf { it in 40..299 }?.let { " · " + L.t("Up to {0}% fits this car's screen", it) } ?: ""), steps = 25, reset = 100f) { prefs.put(PreferenceKeys.CARSCALE, it) }
        SSlider(L.t("Speedometer and speed-limit sign size"), prefs.i(PreferenceKeys.CAR_SPEED_SIZE, 100).toFloat(), 40f..180f, "%", sub = L.t("Automatically shrinks further if the available screen area is too small"), reset = 100f) { prefs.put(PreferenceKeys.CAR_SPEED_SIZE, it) }
        SSlider(L.t("Speed-limit sign size"), prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).toFloat(), 80f..170f, "%", sub = L.t("The limit sign next to the speedometer, the upcoming limit and the limit pop-up"), reset = 100f) { prefs.put(PreferenceKeys.CAR_LIMIT_SIZE, it) }
        var carAdvanced by rememberSaveable { mutableStateOf(false) }
        SItem("Tailles avancées pour l'écran de la voiture", "Réglez finement chaque élément") {
            // (in the app's colour with the number it opens: plain grey it looked like a label and was missed, by email)
            SButton(if (carAdvanced) "Masquer" else "9 réglages de plus", primary = !carAdvanced, icon = androidx.compose.material.icons.Icons.Rounded.Tune) { carAdvanced = !carAdvanced }
        }
        if (carAdvanced) {
            SSlider("Taille des cartes", prefs.i(PreferenceKeys.CAR_CARD_SIZE, 100).toFloat(), 70f..150f, "%", sub = "Cartes de direction, de trajet et d'itinéraire", steps = 16, reset = 100f) { prefs.put(PreferenceKeys.CAR_CARD_SIZE, it) }
            SSlider("Taille de la flèche de direction", prefs.i(PreferenceKeys.CAR_TURN_ARROW, 100).toFloat(), 80f..200f, "%", sub = "La flèche de la carte de direction, seule", steps = 11, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_ARROW, it); pinTurnCard(prefs) }
            SSlider("Largeur de la carte de direction", prefs.i(PreferenceKeys.CAR_TURN_WIDTH, 100).toFloat(), 60f..130f, "%", sub = "Jusqu'où la carte de direction s'étend sur la carte", steps = 13, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_WIDTH, it); pinTurnCard(prefs) }
            SSlider("Hauteur de la carte de direction", prefs.i(PreferenceKeys.CAR_TURN_HEIGHT, 100).toFloat(), 70f..130f, "%", sub = "L'espace au-dessus et au-dessous du texte", steps = 11, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_HEIGHT, it); pinTurnCard(prefs) }
            Text("Une fois les tailles de la carte de direction réglées ici, la taille générale ne la change plus. Remettez-les à 100 % pour qu'elle suive de nouveau la taille générale",
                color = LocalVw.current.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp))
            SSlider(L.t("Button size"), prefs.i(PreferenceKeys.CAR_BUTTON_SIZE, 100).toFloat(), 50f..150f, "%", sub = L.t("Round controls and tappable buttons"), steps = 19, reset = 100f) { prefs.put(PreferenceKeys.CAR_BUTTON_SIZE, it) }
            SSlider(L.t("Bar height"), prefs.i(PreferenceKeys.CAR_BAR_HEIGHT, 100).toFloat(), 70f..100f, "%", sub = L.t("The search bar at the top, slimmer to leave more map"), steps = 5, reset = 100f) { prefs.put(PreferenceKeys.CAR_BAR_HEIGHT, it) }
            SSlider(L.t("Text size"), prefs.i(PreferenceKeys.CAR_TEXT_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("Independent of card and button sizing"), steps = 25, reset = 100f) { prefs.put(PreferenceKeys.CAR_TEXT_SIZE, it) }
            SSlider(L.t("Navigation arrow size"), prefs.i(PreferenceKeys.CAR_ARROW_SIZE, 100).toFloat(), 30f..180f, "%", reset = 100f) { prefs.put(PreferenceKeys.CAR_ARROW_SIZE, it) }
            SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.CAR_ROAD_NAME_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("The name of the road you're on, under your arrow"), steps = 12, reset = 100f) { prefs.put(PreferenceKeys.CAR_ROAD_NAME_SIZE, it) }
        }
    }
}

/**
 * Fork FR : Android Auto n'a souvent pas d'icône (Samsung, Android récents) : on cherche son écran de paramètres parmi ses
 * activités ouvrables, plutôt que d'ouvrir la fiche de l'appli comme le bouton « Infos sur l'appli ».
 */
private fun aaSettingsIntent(ctx: android.content.Context, pkg: String): android.content.Intent? = try {
    val pm = ctx.packageManager
    val info = if (android.os.Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(android.content.pm.PackageManager.GET_ACTIVITIES.toLong()))
               else @Suppress("DEPRECATION") pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_ACTIVITIES)
    val acts = info.activities.orEmpty().filter { it.exported && it.enabled && it.permission == null }
    fun score(n: String): Int {
        val l = n.lowercase()
        return when {
            l.endsWith("companion.settings.settingsactivity") -> 0
            l.contains("settings") && l.contains("companion") -> 1
            l.endsWith(".settingsactivity") -> 2
            l.contains("settings") && !l.contains("developer") && !l.contains("notification") -> 3
            else -> 99
        }
    }
    acts.map { it.name to score(it.name) }.filter { it.second < 99 }.minByOrNull { it.second }?.let { (n, _) ->
        android.content.Intent().setClassName(pkg, n)
    }
} catch (e: Throwable) { null }

// ------------------------------------------------------------------ Performance

@Composable
private fun PerformanceSection(prefs: Prefs) {
    // the heavy map settings live on the map pages: a quick way to them for a slow head unit
    SGroup(L.t("Slow head unit? Try these")) {
        SJump(L.t("3D buildings"), 1, "3D buildings")
        SJump(L.t("Shadows"), 1, "Shadows")
        SJump(L.t("Route glow"), 4, "Route glow")
    }
    // (the test screen with the map's drawing speed: what to look at when the map feels slow)
    SGroup(L.t("Map test screen")) { MapLibreRow() }
    SGroup(L.t("Smoothness"), footer = L.t("Lower is lighter on the head unit")) {
        SChoice(L.t("Map sharpness"), listOf("100" to L.t("Full"), "80" to L.t("Balanced"), "65" to L.t("Light"), "50" to L.t("Lowest")), prefs.mapSharpness().toString()) { prefs.put(PreferenceKeys.MAP_RESOLUTION, it) }
        SChoice(L.t("Frame rate"), listOf("auto" to L.t("Auto"), "20" to "20", "30" to "30", "45" to "45", "60" to "60"), prefs.s(PreferenceKeys.MAP_FPS, "auto"),
            if (prefs.s(PreferenceKeys.MAP_FPS, "auto") == "auto") if (com.headunit.launcher.DeviceClass.quick()) L.t("As many as this device can draw evenly, up to 60") else L.t("Starts at 30 and steps down when the head unit can't keep up, so the map moves evenly") else L.t("Lower is lighter on the head unit")) { prefs.put(PreferenceKeys.MAP_FPS, it) }
        // (the old "Light map" switch is now Settings > Map > Map detail)
        SToggle(prefs, L.t("Performance meter"), "perfmeter", false, L.t("A line at the top of the map: frames drawn, camera moves and pauses. Handy for finding what slows the map"))
    }
    SGroup("Démo") {
        SToggle(prefs, "Bouton de trajet de démo", "demo", false, "Rejoue un itinéraire pour essayer le guidage à l'arrêt")
    }
    SGroup("Diagnostic") {
        SToggle(prefs, "Afficher le diagnostic des voies", PreferenceKeys.HD_LANE_DIAGNOSTICS, false,
            "Visible seulement en mode démo ; ne change pas le guidage par voie.")
    }
}

// ------------------------------------------------------------------ Basics

/** The things most people look for first: the language and the units, and a way to the other pages they usually want. */
@Composable
private fun BasicsSection(prefs: Prefs, engine: NavEngine) {
    SGroup("Unités") {
        SChoice("Distance et vitesse", listOf("mi" to "Miles", "km" to "Kilomètres"), if (engine.imperial) "mi" else "km") { prefs.put(PreferenceKeys.DISTANCE_UNIT, it) }
        SChoice("Horloge", listOf("auto" to "Automatique", "24" to "24 h", "12" to "12 h"), prefs.s(PreferenceKeys.CLOCK, "auto"),
            "Automatique suit le réglage 12 / 24 h du téléphone ou de l'autoradio") { prefs.put(PreferenceKeys.CLOCK, it) }
        SChoice("Température", listOf("C" to "°C", "F" to "°F"), if (isImperial(prefs)) "F" else "C") { prefs.put(PreferenceKeys.TEMPERATURE_UNIT, it) }
        SChoice("Côté de conduite", listOf("" to "Automatique", "rhd" to "Conduite à droite", "lhd" to "Conduite à gauche"), prefs.s(PreferenceKeys.DRIVE, ""),
            when (prefs.s(PreferenceKeys.DRIVE, "")) {
                "rhd" -> "Conducteur à droite (R.-U.) : cartes à gauche, boutons à droite"
                "lhd" -> "Conducteur à gauche (É.-U., Europe) : écran en miroir, cartes à droite"
                else -> "Suit le pays où vous êtes" + (if (engine.mirrored) " : conduite à gauche, écran en miroir" else " : conduite à droite")
            }) { prefs.put(PreferenceKeys.DRIVE, it) }
    }
    SGroup("Aller à") {
        SJump("Jour et nuit", 0, "Jour et nuit")
        SJump("Son et voix", 8, sub = "Guidage vocal et volume")
        SJump("Cartes hors ligne", 12, sub = "Cartes, itinéraires et noms de villes sans réseau")
        SJump("Clés et comptes", 16, sub = "Clés de carte et recherche")
        SJump("Android Auto", 14, sub = "Tailles sur l'écran de la voiture et configuration")
    }
}

/** A row that opens another page of Settings, lighting up the setting there when there is one to find. */
@Composable
private fun SJump(title: String, page: Int, find: String? = null, sub: String? = null) {
    val go = LocalSettingsGo.current
    SItem(title, sub, onClick = { go(page, find) }) { Icon(Icons.Rounded.ChevronRight, null, tint = LocalVw.current.sub) }
}

// ------------------------------------------------------------------ Keys & accounts

@Composable
private fun KeysSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Search")) {
        SChoice(L.t("Search results"), searchCountryOptions(engine), searchCountryValue(prefs)) { prefs.put(PreferenceKeys.COUNTRY, it) }
        SToggle(prefs, L.t("Search as I type"), PreferenceKeys.SEARCH_AS_TYPE, true, L.t("Shows results while you type. Off waits until you press the search key on the keyboard, so you can type the whole address first"))
    }
    }
    // (fork FR : pas de clé Met Office, la météo vient d'Open-Meteo)
    // Horizon Maps on Play: the keys are the app's own (Plus) or not needed (the free OpenStreetMap version), so there's nothing to paste
    if (com.headunit.launcher.Plus.offered) {
        SGroup(L.t("Map accounts")) {
            SNote(if (com.headunit.launcher.Plus.active) L.t("Plus is on: there are no keys to add.")
                else L.t("The free version plans routes from your downloaded area. Plus plans them with nothing to download."))
        }
        return
    }
    SGroup(L.t("Map accounts"), footer = L.t("Search also finds places you saved or went to before. With no signal, routes, the map and search come from the offline pack.")) {
        SFieldItem(L.t("API key"), prefs.s(PreferenceKeys.API_KEY, ""), if (BuildConfig.TOMTOM_API_KEY.isNotBlank() && prefs.s(PreferenceKeys.API_KEY, "").isBlank()) L.t("Using the key built into this app unless you paste another")
            else L.t("Needed for online routes, accurate address search, live traffic and sharp satellite"),
            placeholder = L.t("Paste a key")) { prefs.setApiKey(it) }
        // fork FR : Mapbox en option (carte et itinéraires)
        SFieldItem("Jeton d'accès Mapbox", prefs.s(com.headunit.launcher.ForkKeys.MAPBOX_TOKEN, ""),
            "Facultatif : la carte Mapbox (Réglages › Aspect de la carte) et ses itinéraires avec trafic. Jeton public « pk. » de account.mapbox.com",
            placeholder = "pk.…", password = true) {
            prefs.put(com.headunit.launcher.ForkKeys.MAPBOX_TOKEN, com.headunit.launcher.MapboxRest.clean(it)); engine.restyle()
        }
        if (engine.hasMapbox && engine.hasKey) SChoice("Itinéraires avec", listOf("auto" to "Auto", "tomtom" to "TomTom", "mapbox" to "Mapbox"), prefs.s(com.headunit.launcher.ForkKeys.ROUTES_WITH, "auto"),
            "Auto : Mapbox avec la carte Mapbox, TomTom sinon. Si l'un ne répond pas, l'autre prend le relais") { prefs.put(com.headunit.launcher.ForkKeys.ROUTES_WITH, it) }
    }
    // fork FR : signalements Waze (police, accidents) par OpenWeb Ninja
    SGroup("Signalements Waze", footer = "Police et accidents signalés sur Waze, ajoutés à vos signalements sur la carte et annoncés de la même façon. Clé gratuite sur openwebninja.com (Waze API, offre Basic : 100 requêtes par mois). Pour tenir le quota, une requête seulement en roulant, pour toute la zone devant vous, puis toutes les 45 min ou 40 km, au plus 4 par jour. Source non officielle : peut cesser de marcher.") {
        SFieldItem("Clé API OpenWeb Ninja", prefs.s(com.headunit.launcher.WazeFr.KEY, ""), placeholder = "Coller une clé", password = true) { prefs.put(com.headunit.launcher.WazeFr.KEY, it.trim()) }
        if (prefs.s(com.headunit.launcher.WazeFr.KEY, "").isNotBlank()) {
            SNote("${com.headunit.launcher.WazeFr.used(prefs)}/100 requêtes ce mois-ci · encore ${com.headunit.launcher.WazeFr.allowedToday(prefs)} aujourd'hui" +
                com.headunit.launcher.WazeFr.status.let { if (it.isNotBlank()) "\nDernière : $it" else "" })
        }
    }
}

// ------------------------------------------------------------------ About & backup

@Composable
private fun AboutSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    // fork FR : plus de don, et le rapport part directement (sans texte à écrire)
    val ctxR = LocalContext.current
    SGroup("Horizon Nav") {
        SItem("Version", BuildConfig.VERSION_NAME) { SButton("Nouveautés") { WhatsNewCard.reopen = true } }
        if (com.headunit.launcher.Updater.enabled) {
            SItem("Rechercher des mises à jour", engine.updateStatus.ifBlank { null }) {
                val u = engine.appUpdate
                if (u != null && !engine.updateBusy) SButton("Mettre à jour vers ${u.version}", primary = true) { engine.installAppUpdate() }
                else SButton(if (engine.updateBusy) "Mise à jour…" else "Vérifier maintenant") { engine.checkForUpdate(manual = true) }
            }
            SToggle(prefs, "Chercher les mises à jour automatiquement", "updcheck", true, "À l'ouverture de l'appli avec une connexion (au plus toutes les demi-heures)")
        }
        SItem(L.t("Setup"), L.t("Go through the first-run steps again: map key, home and work, offline maps, permissions")) { SButton(L.t("Run setup")) { prefs.put(PreferenceKeys.SETUP_DONE, false); prefs.put(PreferenceKeys.FORCESETUP, true) } }
        // (the sources of the map and of each downloaded area's search, with their credits and licences)
        var credits by remember { mutableStateOf(false) }
        SItem(L.t("Data and credits"), L.t("Where the map and offline search come from, and their licences"), onClick = { credits = true })
        if (credits) DataCreditsDialog(tomTom = engine.hasKey) { credits = false }
        SItem("Rapport", if (com.headunit.launcher.DiagUpload.hasToken(ctxR)) "Envoie un rapport dans le dépôt GitHub : version, appareil, réglages, dernier plantage, erreurs de carte et derniers changements de limitation avec leur position (aucune clé API)"
            else "Copie le rapport (version, appareil, réglages, dernier plantage) pour le coller où vous voulez. Avec un jeton GitHub ci-dessous, il est envoyé directement") {
            SButton(if (com.headunit.launcher.DiagUpload.hasToken(ctxR)) "Envoyer" else "Copier", primary = true) { sendReport(ctxR, engine) }
        }
        // fork FR : jeton pour déposer les rapports et les plantages dans le dépôt GitHub du fork
        SFieldItem("Jeton GitHub (rapports)", prefs.s(com.headunit.launcher.DiagUpload.TOKEN_KEY, ""),
            "Jeton « fine-grained » limité à ${BuildConfig.UPDATE_REPO}, droit « Contents : Read and write ». Les rapports et plantages sont alors envoyés tout seuls dans la branche « diagnostics »" +
                (com.headunit.launcher.DiagUpload.status.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
            placeholder = "github_pat_…", password = true) { prefs.put(com.headunit.launcher.DiagUpload.TOKEN_KEY, it.trim()) }
    }
    SGroup("Autorisations", footer = "Pendant un itinéraire, le guidage continue quand vous changez d'appli et une notification s'affiche. Autorisez les notifications pour qu'elle apparaisse.") {
        val hasLoc = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        SItem("Localisation", if (hasLoc) "Autorisée" else "Refusée : la navigation en a besoin") {
            SButton("Autorisations de l'appli", primary = !hasLoc) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg) }
        }
        SItem("Services de localisation") { SButton("Ouvrir") { openSystemSettings(ctx, Settings.ACTION_LOCATION_SOURCE_SETTINGS) } }
    }
    // (with the GPX tracks in it a backup can be a couple of megabytes: written and read off the main thread, so a slow unit
    // doesn't stall; bijindas)
    val mainH = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) Thread {
            val ok = try {
                val text = com.headunit.launcher.Backup.export(ctx, prefs)
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
            } catch (e: Throwable) { false }
            mainH.post { android.widget.Toast.makeText(ctx, if (ok) "Sauvegarde enregistrée" else "Impossible d'enregistrer la sauvegarde", android.widget.Toast.LENGTH_SHORT).show() }
        }.start()
    }
    val restoreFrom: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) Thread {
            val msg = try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val (n, t) = com.headunit.launcher.Backup.restore(ctx, prefs, text)
                "$n réglages restaurés" + (if (t > 0) " · " + "$t traces GPX" else "")
            } catch (e: Throwable) { "Ce fichier n'est pas une sauvegarde valide" }
            mainH.post { android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show() }
        }.start()
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreFrom(uri) }
    // (the older kind of file picker, for a phone or unit where nothing answers the newer one: franciscoserranoadt's Xiaomi
    // crashed on Restore)
    val importer2 = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res -> restoreFrom(res.data?.data) }
    // automatic backup: a folder picked once (its permission kept), then a backup there once a day when the app opens
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) { }
            prefs.put(PreferenceKeys.AUTO_BACKUP_DIR, uri.toString())
            com.headunit.launcher.Backup.maybeRun(ctx, prefs, force = true)
        }
    }
    SGroup(L.t("Backup"), footer = L.t("Includes settings, saved places and GPX tracks, not the offline pack. Your API keys are only included with the switch on. A backup from Horizon Launcher can be restored here too.")) {
        SToggle(prefs, L.t("Include API keys"), PreferenceKeys.BACKUP_KEYS, false, L.t("Puts your API keys in the backup file, so Restore brings them back. The file is plain text: keep it somewhere safe"))
        SItem(L.t("Settings, places and tracks")) {
            SButton(L.t("Back up")) {
                try { exporter.launch("horizon-nav-backup.json") }
                catch (e: Exception) { android.widget.Toast.makeText(ctx, "Aucune application de cet appareil ne peut choisir un fichier (installez un gestionnaire de fichiers)", android.widget.Toast.LENGTH_LONG).show() }
            }
            SButton("Restaurer") {
                try { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
                catch (e: Exception) {
                    try { importer2.launch(android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(android.content.Intent.CATEGORY_OPENABLE)) }
                    catch (e2: Exception) { android.widget.Toast.makeText(ctx, "Aucune application de cet appareil ne peut choisir un fichier (installez un gestionnaire de fichiers)", android.widget.Toast.LENGTH_LONG).show() }
                }
            }
        }
        val autoDir = prefs.s(PreferenceKeys.AUTO_BACKUP_DIR, "")
        val lastAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT, "0").toLongOrNull() ?: 0L
        val failAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT + "fail", "0").toLongOrNull() ?: 0L
        SItem("Sauvegarde automatique",
            if (autoDir.isBlank()) "Une fois par jour, dans un dossier de votre choix"
            else "Une fois par jour, dans ${com.headunit.launcher.Backup.folderName(autoDir)}" +
                (if (failAt > lastAt) " · " + "la dernière n’a pas pu être enregistrée : choisissez à nouveau le dossier" else if (lastAt > 0) " · " + "dernière ${com.headunit.launcher.Clock.format("EEE d MMM, ").format(java.util.Date(lastAt))}" else "")) {
            if (autoDir.isBlank()) SButton("Choisir un dossier") {
                try { folderPicker.launch(null) } catch (e: Exception) { android.widget.Toast.makeText(ctx, "Cet appareil ne peut pas choisir de dossier", android.widget.Toast.LENGTH_LONG).show() }
            } else {
                SButton("Modifier") { try { folderPicker.launch(null) } catch (e: Exception) { } }
                SButton("Désactiver", danger = true) {
                    try { ctx.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(autoDir), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) { }
                    prefs.put(PreferenceKeys.AUTO_BACKUP_DIR, "")
                }
            }
        }
        if (autoDir.isNotBlank()) SChoice("Fichiers de sauvegarde", listOf("one" to "Remplacer la dernière", "week" to "Garder les 7 dernières"), prefs.s(PreferenceKeys.AUTO_BACKUP_KEEP, "one"),
            "Remplacer la dernière garde un seul fichier, écrasé chaque jour. Garder les 7 dernières en ajoute une par jour et supprime la plus ancienne") { prefs.put(PreferenceKeys.AUTO_BACKUP_KEEP, it) }
    }
    val cf = java.io.File(ctx.filesDir, "lastcrash.txt")
    var rep by remember { mutableStateOf(if (cf.exists()) cf.readText() else "") }
    // a report from before the last update (older reports have no version line, or another version's): it may well be fixed already
    val oldRep = rep.isNotBlank() && !rep.startsWith("Horizon Nav ${BuildConfig.VERSION_NAME} ")
    if (rep.isNotBlank()) SGroup("Rapport de problème", footer = if (oldRep) "Il date d'une version plus ancienne, avant votre dernière mise à jour : c'est peut-être déjà corrigé. Effacez-le, et envoyez-le s'il revient." else "L'appli s'est fermée de façon inattendue la dernière fois. Envoyez ce rapport pour que ce soit corrigé.") {
        Text(rep.take(900), color = LocalVw.current.text, fontSize = 10.sp, modifier = Modifier.padding(vertical = 6.dp))
        // sent the same way as Feedback (the report includes this crash and the unit's details)
        SItem("Ce plantage", "L'envoie avec les infos de votre appareil, comme Rapport") {
            SButton("Envoyer le rapport", primary = true) { sendReport(ctxR, engine) }
            SButton("Effacer") { cf.delete(); rep = "" }
        }
    }
}

/** Readable name of a country code ("UK", "Norvège"...). */
internal fun countryName(cc: String): String = when (cc.uppercase()) {
    "GB" -> "Royaume-Uni"; "US" -> "États-Unis"; "" -> ""
    else -> java.util.Locale("", cc).getDisplayCountry(java.util.Locale.FRANCE).ifBlank { cc }
}

/** Search limited to the country you're in (followed as you travel) or anywhere. */
internal fun searchCountryOptions(engine: NavEngine): List<Pair<String, String>> {
    val here = engine.detectedCountry
    return listOf("auto" to (if (here.isNotBlank()) "${countryName(here)} uniquement" else "Mon pays uniquement"), "" to "Partout")
}

internal fun searchCountryValue(prefs: Prefs): String = if (prefs.s(PreferenceKeys.COUNTRY, "auto").isBlank()) "" else "auto"

/**
 * Feedback: say what happened in a line or two, then send it as a GitHub issue (the browser opens with it filled in) or copy it to
 * paste anywhere (Reddit, a message). Either way the app version, unit, main settings and the last crash go with it.
 */
/** Fork FR : envoie le rapport dans le dépôt (avec un jeton GitHub), sinon le copie. */
internal fun sendReport(ctx: android.content.Context, engine: NavEngine) {
    val report = engine.feedbackReport("")
    if (com.headunit.launcher.DiagUpload.hasToken(ctx)) {
        engine.toast("Envoi du rapport…", 2000)
        Thread {
            val msg = try { "Rapport envoyé : " + com.headunit.launcher.DiagUpload.send(ctx, "avis-${com.headunit.launcher.DiagUpload.stamp()}.txt", report) }
                      catch (e: Exception) { "Envoi impossible : ${e.message}" }
            android.os.Handler(android.os.Looper.getMainLooper()).post { engine.toast(msg, 5000) }
        }.start()
    } else {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Horizon Nav report", report))
        engine.toast("Rapport copié", 2500)
    }
}

@Suppress("unused")
@Composable
private fun FeedbackDialog(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var note by remember { mutableStateOf("") }
    // a newer version than this one? Reports from old versions are often about things already fixed, so it's offered first. The GitHub
    // build can look (the Play edition can't tell, so it only reminds)
    var newer by remember { mutableStateOf(engine.appUpdate) }
    var checked by remember { mutableStateOf(engine.appUpdate != null || !com.headunit.launcher.Updater.enabled) }
    LaunchedEffect(Unit) {
        if (!checked) {
            newer = try { withContext(Dispatchers.IO) { com.headunit.launcher.Updater.check() } } catch (e: Exception) { null }
            checked = true
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        // (scrolls: on a short, wide head unit screen the buttons were below the bottom of the screen and couldn't be reached, bluelions25 #329)
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Feedback or a problem"), Icons.Rounded.Info)
            val nv = newer
            if (nv != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Warn.copy(alpha = 0.16f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Une nouvelle version (${nv.version}) est disponible", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Mettez d'abord à jour et vérifiez si le problème est toujours là avant d'envoyer : il est peut-être déjà corrigé.", color = c.text, fontSize = 14.sp)
                if (engine.updateStatus.isNotBlank()) Text(engine.updateStatus, color = c.sub, fontSize = 13.sp)
                else Row { SButton("Mettre à jour", primary = true) { if (engine.appUpdate == null) engine.appUpdate = nv; engine.installAppUpdate() } }
            } else if (!com.headunit.launcher.Updater.enabled) Text(
                L.t("Before sending, check Google Play for a newer version and see if the problem is still there."), color = c.sub, fontSize = 13.sp)
            Text(L.t("What happened, or what would you like? Where you were and what you tapped helps."), color = c.sub, fontSize = 14.sp)
            SField(note, { note = it.take(600) }, placeholder = L.t("e.g. Rerouted the wrong way near Southampton"), width = 516.dp, fill = true)
            Text(L.t("Sent with it: the app version, your head unit, the main settings, your downloaded areas and the last crash (no places or API keys)."), color = c.sub, fontSize = 13.sp)
            // (the buttons every pop-up has: the main one full width, the others under it)
            LookDialogButtons(if (com.headunit.launcher.DiagUpload.hasToken(ctx)) "Envoyer" else if (newer != null) L.t("Send anyway") else L.t("Send on GitHub"), {
                    // fork FR : avec un jeton GitHub, le rapport est déposé directement dans le dépôt (branche « diagnostics »)
                    if (com.headunit.launcher.DiagUpload.hasToken(ctx)) {
                        val report = engine.feedbackReport(note)
                        engine.toast("Envoi du rapport…", 2000)
                        Thread {
                            val msg = try { "Rapport envoyé : " + com.headunit.launcher.DiagUpload.send(ctx, "avis-${com.headunit.launcher.DiagUpload.stamp()}.txt", report) }
                                      catch (e: Exception) { "Envoi impossible : ${e.message}. Utilisez Copier." }
                            android.os.Handler(android.os.Looper.getMainLooper()).post { engine.toast(msg, 5000) }
                        }.start()
                        onClose()
                        return@LookDialogButtons
                    }
                    val title = note.lineSequence().firstOrNull()?.take(80)?.ifBlank { null } ?: L.t("Report from Horizon Nav {0}", com.headunit.launcher.BuildConfig.VERSION_NAME)
                    // a link has a length limit, so a very long report is cut down (Copy always has all of it)
                    val body = engine.feedbackReport(note).take(5000)
                    val url = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + android.net.Uri.encode(title) + "&body=" + android.net.Uri.encode(body)
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast("Pas de navigateur sur cet appareil : utilisez Copier", 3500) }
                    onClose()
                }, others = listOf(
                    L.t("Copy") to {
                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText(L.t("Horizon Nav report"), engine.feedbackReport(note)))
                        engine.toast(L.t("Report copied: paste it into a message or a Reddit comment"), 3500)
                    },
                    L.t("Close") to onClose,
                ))
        }
    }
}

/**
 * "Request a language": the language wanted (and anything else) goes to GitHub as an issue, filled in, from the browser. The
 * title and the details stay in English so they can be read there; only what the person typed is theirs.
 */
@Composable
private fun LanguageRequestDialog(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var lang by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var helper by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        // (scrolls: on a short, wide head unit screen the buttons were below the bottom of the screen and couldn't be reached, bluelions25 #329)
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Request a language"), Icons.Rounded.VolumeUp)
            Text(L.t("Which language would you like Horizon Nav in? If you can speak it, say so: you could help check the wording."), color = c.sub, fontSize = 14.sp)
            SField(lang, { lang = it.take(40) }, placeholder = L.t("e.g. Swedish"), width = 516.dp, fill = true)
            SField(note, { note = it.take(400) }, placeholder = L.t("Anything else (optional)"), width = 516.dp, fill = true)
            Row(Modifier.fillMaxWidth().pressClick { helper = !helper }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(helper, { helper = it })
                Text("Je peux aider à vérifier les textes", color = c.text, fontSize = 15.sp)
            }
            Text(L.t("Opens GitHub with the request filled in: tap Submit there to send it."), color = c.sub, fontSize = 13.sp)
            LookDialogButtons(L.t("Send on GitHub"), send@{
                    val want = lang.trim()
                    if (want.isEmpty()) { engine.toast(L.t("Type the language first"), 2500); return@send }
                    val phone = java.util.Locale.getDefault()
                    val body = buildString {
                        append("**Language requested:** ").append(want).append("\n\n")
                        append("**Can help check the wording:** ").append(if (helper) "yes" else "no").append("\n\n")
                        if (note.isNotBlank()) append("**Notes:** ").append(note.trim()).append("\n\n")
                        append("---\n")
                        append("Phone language: ").append(phone.getDisplayName(java.util.Locale.ENGLISH)).append(" (").append(phone.toLanguageTag()).append(")\n")
                        append("App language: ").append(L.lang).append("\n")
                        append("Horizon Nav ").append(BuildConfig.VERSION_NAME).append("\n")
                        append("_Sent from Settings › Sound & voice › Request a language_")
                    }
                    val title = "Language request: " + want
                    val url = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + android.net.Uri.encode(title) + "&body=" + android.net.Uri.encode(body)
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast("Aucun navigateur sur cet appareil : utilisez Copier", 3500) }
                    onClose()
                }, others = listOf(L.t("Close") to onClose))
        }
    }
}

/**
 * The map's colour themes as little maps (land, water, park, road, building and the route), night on the left and day on the right. On
 * Google Play without Plus, the ones that come with Plus open the Plus screen.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MapColoursPicker(value: String, tint: String, strength: Int, onPick: (String) -> Unit) {
    val c = LocalVw.current
    var plusAsk by remember { mutableStateOf(false) }
    if (plusAsk) PlusDialog { plusAsk = false }
    val names = mapOf("horizon" to L.t("Horizon"), "twilight" to L.t("Twilight"), "ember" to L.t("Ember"), "mono" to L.t("Mono"), "contrast" to L.t("High Contrast"),
        "gold" to L.t("Black & Gold"), "synth" to L.t("Synthwave"), "blueprint" to L.t("Blueprint"), "blossom" to L.t("Cherry Blossom"), "carbon" to L.t("Carbon & Ice"), "aurora" to L.t("Aurora"),
        "car" to L.t("Match my car"), "custom" to L.t("Custom"))
    SRow(Modifier.padding(bottom = 12.dp)) {
        SItem(L.t("Colours"), L.t("Each theme at night (left) and by day (right)"))
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (id in com.headunit.launcher.MapThemes.offered(com.headunit.launcher.MapThemes.ids)) {
                val name = names[id] ?: id
                val sel = id == value
                val locked = !com.headunit.launcher.Plus.looks && com.headunit.launcher.MapThemes.needsPlus(id)
                val sides = remember(id, tint, strength) {
                    listOf(true, false).map { night -> (if (id == "custom") (if (night) listOf("#26304C", "#2F6FB0", "#3F7A5A", "#8A93AE", "#E0A84A", "#2A7BE4") else listOf("#F3EEE6", "#8CC4F0", "#A8DC9C", "#B0A8C8", "#F0C070", "#2A7BE4"))
                        else com.headunit.launcher.MapThemes.swatch(id, night, tint, strength)).map { Color(android.graphics.Color.parseColor(it)) } }
                }
                Column(
                    Modifier.width(124.dp).clip(RoundedCornerShape(14.dp)).background(c.tile)
                        .border(2.dp, if (sel) c.accent else Color.Transparent, RoundedCornerShape(14.dp))
                        .clickable { if (locked) plusAsk = true else onPick(id) },
                ) {
                    Box {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(76.dp)) { for ((k, cols) in sides.withIndex()) themePicture(cols, k * size.width / 2, size.width / 2) }
                        if (locked) PlusTag(Modifier.align(Alignment.TopEnd).padding(5.dp))
                    }
                    Text(name, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
        }
    }
}

/** One half of a theme's picture: a small map, [w] wide from [x0]. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.themePicture(cols: List<Color>, x0: Float, w: Float) {
    val h = size.height
    fun box(i: Int, x: Float, y: Float, bw: Float, bh: Float) = drawRect(cols[i], androidx.compose.ui.geometry.Offset(x0 + w * x, h * y), androidx.compose.ui.geometry.Size(w * bw, h * bh))
    box(0, 0f, 0f, 1f, 1f)
    box(1, 0.66f, 0f, 0.34f, 0.3f)
    box(2, 0.08f, 0.66f, 0.3f, 0.24f)
    box(4, 0.08f, 0.1f, 0.3f, 0.26f)
    box(4, 0.7f, 0.68f, 0.22f, 0.22f)
    box(3, 0f, 0.44f, 1f, 0.12f)
    box(3, 0.46f, 0f, 0.13f, 1f)
    box(5, 0.485f, 0.44f, 0.08f, 0.56f)
    box(5, 0.485f, 0.46f, 0.515f, 0.08f)
}

/** Marks a choice that comes with Plus (Google Play without Plus only). */
@Composable
private fun PlusTag(modifier: Modifier) {
    Text("Plus", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF2F6BF6)).padding(horizontal = 6.dp, vertical = 2.dp))
}

/**
 * The 3D cars in your colour. The pictures are drawn one at a time in the background, so opening the page or trying a colour never holds
 * up the screen.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CarPicker(prefs: Prefs, engine: com.headunit.launcher.NavEngine) {
    val c = LocalVw.current
    val cur = com.headunit.launcher.MapThemes.car(prefs)
    val colour = prefs.s(PreferenceKeys.CAR_COLOUR, "#F4F5F7")
    var plusAsk by remember { mutableStateOf(false) }
    if (plusAsk) PlusDialog { plusAsk = false }
    val names = mapOf("saloon" to L.t("Saloon"), "hatch" to L.t("Hatchback"), "estate" to L.t("Estate"), "suv" to L.t("SUV"), "pickup" to L.t("Pickup"), "van" to L.t("Van"), "sports" to L.t("Sports"),
        "supercar" to L.t("Supercar"), "roadster" to L.t("Convertible"), "city" to L.t("City car"), "offroad" to L.t("Off-roader"), "camper" to L.t("Camper van"), "taxi" to L.t("Taxi"), "lorry" to L.t("Lorry"), "racer" to L.t("Racing car"))
    val pics = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap>() }
    LaunchedEffect(colour) {
        for (id in listOf(cur) + (com.headunit.launcher.MapThemes.offered(com.headunit.launcher.MapThemes.cars) - cur)) {
            val b = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { try { engine.map.carPreview(id, colour)?.asImageBitmap() } catch (e: Throwable) { null } }
            if (b != null) pics[id] = b
        }
    }
    SItem(L.t("Car type"), names[cur])
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (id in com.headunit.launcher.MapThemes.offered(com.headunit.launcher.MapThemes.cars)) {
            val name = names[id] ?: id
            val sel = id == cur
            val locked = !com.headunit.launcher.Plus.looks && com.headunit.launcher.MapThemes.needsPlus(id)
            Box(Modifier.width(96.dp).clip(RoundedCornerShape(16.dp)).background(if (sel) c.accent.copy(alpha = 0.22f) else c.tile)
                .border(if (sel) 2.dp else 0.dp, if (sel) c.accent else Color.Transparent, RoundedCornerShape(16.dp))
                .clickable { if (locked) plusAsk = true else prefs.put(PreferenceKeys.CAR_MODEL, id) }.padding(vertical = 6.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp)) { pics[id]?.let { androidx.compose.foundation.Image(it, name, Modifier.fillMaxSize()) } }
                    Text(name, color = c.text, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                }
                if (locked) PlusTag(Modifier.align(Alignment.TopEnd).padding(horizontal = 6.dp))
            }
        }
    }
}


// ------------------------------------------------------------------ pictures for the choices, and the map preview

private fun androidx.compose.ui.graphics.drawscope.DrawScope.lanePicture(id: String, c: Vw) {
    val w = size.width; val h = size.height
    drawRect(Color(0xFF2A3042))
    when (id) {
        "lit" -> {
            // three lanes seen ahead, the middle one lit green
            val road = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.2f, h); lineTo(w * 0.8f, h); lineTo(w * 0.62f, 0f); lineTo(w * 0.38f, 0f); close() }
            drawPath(road, Color(0xFF596274))
            val lit = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.4f, h); lineTo(w * 0.6f, h); lineTo(w * 0.54f, 0f); lineTo(w * 0.46f, 0f); close() }
            drawPath(lit, Color(GreenLane.colour(true)))
            for (f in listOf(0.4f, 0.6f)) drawLine(Color.White, androidx.compose.ui.geometry.Offset(w * f, h), androidx.compose.ui.geometry.Offset(w * (0.5f + (f - 0.5f) * 0.4f), 0f), 2f)
        }
        "closeup" -> {
            drawRoundRect(Color(0xFF1C2130), androidx.compose.ui.geometry.Offset(w * 0.08f, h * 0.12f), androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.76f), androidx.compose.ui.geometry.CornerRadius(10f))
            for ((i, on) in listOf(false, true, true).withIndex()) {
                val x = w * (0.28f + i * 0.22f)
                drawLine(if (on) Color.White else Color(0xFF6A7184), androidx.compose.ui.geometry.Offset(x, h * 0.72f), androidx.compose.ui.geometry.Offset(x, h * 0.32f), 5f)
                drawLine(if (on) Color.White else Color(0xFF6A7184), androidx.compose.ui.geometry.Offset(x - 7f, h * 0.42f), androidx.compose.ui.geometry.Offset(x, h * 0.3f), 5f)
                drawLine(if (on) Color.White else Color(0xFF6A7184), androidx.compose.ui.geometry.Offset(x + 7f, h * 0.42f), androidx.compose.ui.geometry.Offset(x, h * 0.3f), 5f)
            }
        }
        else -> {
            // a blue gantry sign over the road
            drawRect(Color(0xFF596274), androidx.compose.ui.geometry.Offset(w * 0.3f, h * 0.55f), androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.45f))
            drawRoundRect(Color(0xFF1E5BC6), androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.1f), androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.38f), androidx.compose.ui.geometry.CornerRadius(6f))
            for (i in 0..2) {
                val x = w * (0.3f + i * 0.2f)
                drawLine(if (i == 0) Color(0xFF8FB0E8) else Color.White, androidx.compose.ui.geometry.Offset(x, h * 0.42f), androidx.compose.ui.geometry.Offset(x, h * 0.18f), 4f)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.speedPicture(id: String, c: Vw) {
    val w = size.width; val h = size.height
    drawRect(Color(0xFF2A3042))
    // the cards on the left, the speed sign on the right at the chosen height
    drawRoundRect(Color(0xFF3A4256), androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.1f), androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(6f))
    drawRoundRect(Color(0xFF3A4256), androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.7f), androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.22f), androidx.compose.ui.geometry.CornerRadius(6f))
    val cy = when (id) { "top" -> h * 0.24f; "middle" -> h * 0.5f; else -> h * 0.76f }
    val ctr = androidx.compose.ui.geometry.Offset(w * 0.82f, cy)
    drawCircle(Color.White, h * 0.17f, ctr)
    drawCircle(Color(0xFFE0202A), h * 0.17f, ctr, style = androidx.compose.ui.graphics.drawscope.Stroke(h * 0.05f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.locatorPicture(id: String, c: Vw) {
    val w = size.width; val h = size.height
    drawRect(Color(0xFF2A3042))
    drawRect(Color(0xFF596274), androidx.compose.ui.geometry.Offset(w * 0.38f, 0f), androidx.compose.ui.geometry.Size(w * 0.24f, h))
    val cx = w / 2; val cy = h * 0.55f
    when (id) {
        "car" -> {
            drawRoundRect(Color(0xFF3C8CFF), androidx.compose.ui.geometry.Offset(cx - 10f, cy - 18f), androidx.compose.ui.geometry.Size(20f, 36f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawRoundRect(Color(0xFF1B2A44), androidx.compose.ui.geometry.Offset(cx - 7f, cy - 10f), androidx.compose.ui.geometry.Size(14f, 9f), androidx.compose.ui.geometry.CornerRadius(3f))
        }
        "custom" -> {
            drawCircle(Color(0xFF9CA4BF), 16f, androidx.compose.ui.geometry.Offset(cx, cy))
            drawCircle(Color(0xFF2A3042), 6f, androidx.compose.ui.geometry.Offset(cx, cy - 3f))
        }
        else -> {
            val p = androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy - 20f); lineTo(cx + 15f, cy + 16f); lineTo(cx, cy + 8f); lineTo(cx - 15f, cy + 16f); close() }
            if (id == "flat") drawPath(p, Color.White)
            else {
                drawPath(p, Color(0xFF3C8CFF))
                drawPath(p, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                if (id == "model") drawCircle(Color(0x553C8CFF), 26f, androidx.compose.ui.geometry.Offset(cx, cy))
            }
        }
    }
}

/**
 * The real map at the top of the map settings pages, so every change shows as it's made. Day / Night show it in that light for a
 * moment (to check the night colours in daylight); Now, or leaving, goes back. It can't be dragged, so the map stays where it was.
 */
@Composable
private fun SettingsMapPreview(engine: NavEngine, heightDp: Int, side: Boolean, folds: Boolean, open: Boolean, onOpen: (Boolean) -> Unit) {
    // (shared with the Custom theme's Day / Night tabs, so the preview shows the one being edited)
    var mode by PreviewLight::mode
    androidx.compose.runtime.DisposableEffect(mode) {
        engine.map.forceLight(when (mode) { "day" -> "day"; "night" -> "night"; else -> null })
        onDispose { }
    }
    PreviewFrame(side, folds, open, onOpen, L.t("Live preview"), listOf("day" to L.t("Day"), "night" to L.t("Night"), "now" to L.t("Now")), mode, { mode = it }) {
        // (the main screen's map, resting under the settings, closes first: only one can run at a time)
        androidx.compose.runtime.DisposableEffect(Unit) { MapLibreTest.previews++; onDispose { MapLibreTest.previews-- } }
        val free = MapLibreTest.mainMaps == 0
        if (free) androidx.compose.runtime.DisposableEffect(Unit) { engine.previewInSettings(true); onDispose { engine.map.forceLight(null); PreviewLight.mode = "now"; engine.previewInSettings(false) } }
        Box((if (side) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(heightDp.dp)).clip(RoundedCornerShape(22.dp))) {
            // (the MapLibre map, as on the main screen: the main screen's map is closed while the settings are open. Not while Android
            // Auto shows the map: only one MapLibre map can run at a time)
            if (free) MapHost(engine.map, Modifier.fillMaxSize(), cornerDp = 22, hidden = true)
            if (free && !(MapLibreTest.carWants || MapLibreTest.carShowing)) MapLibreNavMap(engine, Modifier.fillMaxSize())
            // (touches stop here: the preview only shows)
            Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
        }
    }
}

/**
 * The card a preview sits in: the picture, and under it what it is with the Day / Night choice. [side]: the column on the right of the
 * settings, filled from top to bottom ([low]: only as tall as the picture). [folds]: tapping its name folds the picture away.
 */
@Composable
internal fun PreviewFrame(side: Boolean, folds: Boolean, open: Boolean, onOpen: (Boolean) -> Unit, label: String, modes: List<Pair<String, String>>, mode: String, onMode: (String) -> Unit, low: Boolean = false, picture: @Composable () -> Unit) {
    val c = LocalVw.current
    val shown = open || !folds
    Column((if (side && low) Modifier.fillMaxWidth() else if (side) Modifier.fillMaxSize() else Modifier.fillMaxWidth().widthIn(max = 820.dp).padding(bottom = 12.dp)).clip(RoundedCornerShape(30.dp)).background(c.panel).padding(10.dp)) {
        if (shown) Box(if (side) Modifier.weight(1f, fill = !low).fillMaxWidth() else Modifier.fillMaxWidth()) { picture() }
        Row(Modifier.fillMaxWidth().padding(top = if (shown) 10.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).then(if (folds) Modifier.clickable { onOpen(!open) } else Modifier).padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (folds) Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (open) L.t("Hide") else L.t("Show"), tint = c.sub, modifier = Modifier.padding(end = 6.dp).size(22.dp))
                Text(label, color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (shown) Segmented(modes, mode, onMode)
        }
    }
}

/** Fork FR : une ligne « type d'alerte » avec ses trois choix Écran, Bip, Voix. */
@Composable
private fun AlertWaysRow(prefs: Prefs, engine: NavEngine, g: String, label: String) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((ch, name) in listOf("screen" to "Écran", "beep" to "Bip", "voice" to "Voix")) {
                val on = engine.alertOn(g, ch)
                Pill(name, on, { prefs.put("alert_${g}_$ch", !on) })
            }
        }
    }
}

/** GitHub edition: a small banner at the top of the Settings list about the coming Google Play version (tap: the invitation). */
@Composable
private fun PlayBanner(c: Vw, onClick: () -> Unit) {
    val blue = if (c.dark) Color(0xFF8FB6FF) else Color(0xFF1F5FBF)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(18.dp))
            .background(blue.copy(alpha = if (c.dark) 0.14f else 0.10f)).border(1.dp, blue.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(blue.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Shop, null, tint = blue, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(L.t("Horizon Maps is coming to Google Play"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(L.t("Tap to help test it"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = blue, modifier = Modifier.size(20.dp))
    }
}

/**
 * Android Auto: the turn card keeps the size it was given with its own sliders (width, height, arrow): the Overall size at that
 * moment is kept, and the card is drawn at that whatever Overall size becomes later. All three back at 100% and it follows
 * Overall size again (changing Overall size undid the turn card's own sizes each time, by email).
 */
internal fun pinTurnCard(prefs: Prefs) {
    val plain = listOf(PreferenceKeys.CAR_TURN_ARROW, PreferenceKeys.CAR_TURN_WIDTH, PreferenceKeys.CAR_TURN_HEIGHT).all { prefs.i(it, 100) == 100 }
    prefs.put(PreferenceKeys.CAR_TURN_AT_SCALE, if (plain) 0 else prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300))
}
