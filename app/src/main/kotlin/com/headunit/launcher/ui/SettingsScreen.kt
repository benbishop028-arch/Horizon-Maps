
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import com.headunit.launcher.PlusModels
import com.headunit.launcher.modelShape
import com.headunit.launcher.Place
import com.headunit.launcher.Trip
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.arrowPercent
import com.headunit.launcher.carCardsRight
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
    // (only once anyone can install it from there)
    val playOpen by androidx.compose.runtime.produceState(playSeenOpen) {
        if (BuildConfig.STORE != "play" && !value) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { playTestOpen() }.also { playSeenOpen = it }
    }
    // Horizon Plus (Play edition, once its key server is set up)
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
            // (only once the server really swaps reports with that app)
            if (r.title == "Share with Pusula Maps too" && !com.headunit.launcher.SharedReportSync.partnerSends(prefs)) return@filter false
            // (English and the chosen language both match, so "Sprache" and "language" find the same setting)
            val hay = (r.title + " " + L.t(r.title) + " " + settingWords(r.title) + " " + r.sub + " " + r.group + " " + L.t(r.group) + " " + sections[r.section].title).lowercase()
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
                if (query.isNotEmpty()) Icon(Icons.Rounded.Close, L.t("Clear"), tint = c.sub, modifier = Modifier.size(20.dp).clickable { query = ""; focus.clearFocus() })
            }
            if (words.isNotEmpty()) {
                if (matches.isEmpty()) Text(L.t("Nothing matches \"{0}\"", query.trim()), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(10.dp))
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
            if (playOpen) PlayBanner(c) { playInvite = true }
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
               else if (cardsPreview) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH, side = side, closeUp = closeUp && !side, folds = true, open = previewOpen) { previewOpen = it }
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
                FitText(sections[cat].title, c.text, Look.T_BIG.value, weight = FontWeight.Bold, center = false,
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
                    val page = @Composable {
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
                            9 -> { LayoutSection(prefs, engine); OnMore(L.t("Remote buttons")) { RemoteButtonsGroup(prefs) } }
                            10 -> { PlacesSection(engine); OnBasics { MyRoutesGroup(engine, onShown = onClose) }; OnMore(L.t("GPX tracks")) { GpxGroup(engine, onShown = onClose) }; OnBasics { PhoneLinkGroup(prefs) }; SharingGroups(prefs) }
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
                    // the page's basics, then a row that opens the rest (Show all settings: all of it in one, as it was)
                    val basics = if (prefs.b(PreferenceKeys.ALL_SETTINGS, false)) null else basicSettings(cat, FuelFinder.configured(prefs))
                    if (basics == null) page() else {
                        val first = remember(cat, L.lang) { MorePage(basics.map { L.t(it) }.toSet(), rest = false) }
                        val rest = remember(first) { first.other() }
                        var open by rememberSaveable(cat) { mutableStateOf(false) }
                        // (found with the search, or from another page, and not among the basics: opened for it)
                        LaunchedEffect(highlight) { highlight?.let { if (it !in basics) open = true } }
                        CompositionLocalProvider(LocalMore provides first) { page() }
                        MoreRow(open, first.more) { open = !open }
                        if (open) CompositionLocalProvider(LocalMore provides rest) { page() }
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
           if (preRight && (withPreview || cardsPreview)) Box(Modifier.width(if (cardsPreview && !previewOpen) 210.dp else (confS.screenWidthDp * (if (cardsPreview) 0.36f else 0.3f)).coerceIn(280f, 520f).dp).fillMaxHeight()) { preview(true) }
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
    SGroup(L.t("Day and night")) {
        // on a phone: Auto is sunrise and sunset, and "Phone's dark mode" follows the phone's own setting (lukaszsakul, #181);
        // Headlights is only for head units
        if (engine.onPhone()) SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "phone" to L.t("Phone's dark mode"), "times" to L.t("My times"), "day" to L.t("Day"), "night" to L.t("Night"), "dusk" to L.t("Dusk"), "dawn" to L.t("Dawn")),
            prefs.s(PreferenceKeys.THEME, "auto").let { if (it == "sun" || it == "lights") "auto" else it },
            L.t("Auto switches at sunrise and sunset, with dawn and dusk light in between. Phone's dark mode follows your phone's own light / dark setting. My times switches at the times you set") + " " + L.t("Dusk keeps the map in the evening light all the time.")) { prefs.put(PreferenceKeys.THEME, it) }
        else SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "lights" to L.t("Headlights"), "sun" to L.t("Sun times"), "times" to L.t("My times"), "day" to L.t("Day"), "night" to L.t("Night"), "dusk" to L.t("Dusk"), "dawn" to L.t("Dawn")), prefs.s(PreferenceKeys.THEME, "auto"),
            L.t("Auto follows the head unit's own night mode once it has switched to it, and sunrise and sunset until then. Headlights follows the head unit's night mode when it switches with your lights (turn on its headlight or illumination night-mode option), with sun times until then. Sun times switches at sunrise and sunset. My times switches at the times you set") + " " + L.t("Dusk keeps the map in the evening light all the time."), def = "auto") { prefs.put(PreferenceKeys.THEME, it) }
        SToggle(prefs, L.t("Night looks like dusk"), PreferenceKeys.NIGHT_AS_DUSK, false, L.t("At night the map keeps the softer evening light instead of going fully dark"))
        // Headlights: whether this head unit has been seen switching with the lights yet (until then sun times stand in), and what the
        // lights signal says right now, so it's easy to check it works (lights on: it should say on within a couple of seconds)
        if (prefs.s(PreferenceKeys.THEME, "auto") == "lights") {
            val lightsOn = rememberSystemNight(useLamps = true)
            val seen = prefs.b(PreferenceKeys.SYSDARKSEEN, false) || lightsOn
            OnBasics { SNote(
                if (seen) L.t("Only your lights decide, in tunnels too. Lights signal now: {0}", if (lightsOn) L.t("on") else L.t("off"))
                else L.t("Your head unit hasn't switched with the lights yet, so sunrise and sunset are used until it does. Turn on its headlight or illumination night-mode option, then switch your lights on to check")
            ) }
            // units that pass the lights on in their own setting (Teyes, FYT-type): a few have it the other way round
            val ctxL = androidx.compose.ui.platform.LocalContext.current
            val hasLamps = androidx.compose.runtime.remember { readLampsNight(ctxL) != null }
            if (hasLamps) SToggle(prefs, L.t("Lights signal is reversed"), PreferenceKeys.LAMPS_INVERT, false, L.t("Turn on if it says on with your lights off"))
        }
        if (prefs.s(PreferenceKeys.THEME, "auto") == "times") {
            SFieldItem(L.t("Night starts at"), prefs.s(PreferenceKeys.NIGHT_FROM, "19:00"), L.t("24-hour clock, for example 19:30"), placeholder = "19:00") { prefs.put(PreferenceKeys.NIGHT_FROM, it.trim()) }
            SFieldItem(L.t("Day starts at"), prefs.s(PreferenceKeys.DAY_FROM, "07:00"), L.t("24-hour clock, for example 06:45"), placeholder = "07:00") { prefs.put(PreferenceKeys.DAY_FROM, it.trim()) }
        }
        SToggle(prefs, L.t("Dim the map in tunnels"), "tunneldim", true)
        if (com.headunit.launcher.AppLook.canSystem) SChoice(L.t("App colours"), listOf("horizon" to "Horizon", "system" to L.t("System")), prefs.s(PreferenceKeys.APP_COLOURS, "horizon"),
            L.t("System matches the cards and buttons to your wallpaper. The map keeps its own colours")) { prefs.put(PreferenceKeys.APP_COLOURS, it) }
    }
    SGroup(L.t("Colours and lettering")) {
        val shown = com.headunit.launcher.MapThemes.theme(prefs)
        if (LocalMore.current?.rest != true) MapColoursPicker(shown, prefs.s(PreferenceKeys.CAR_TINT, "#8A5AD0"), prefs.i(PreferenceKeys.CAR_TINT_STR, 40)) { picked ->
            val now = shown
            // Custom starts as exactly the theme you had (nothing changes until you change something)
            if (picked == "custom" && now != "custom") {
                prefs.put(PreferenceKeys.CUSTOM_BASE, now)
                prefs.put(PreferenceKeys.CUSTOM_DAY, ""); prefs.put(PreferenceKeys.CUSTOM_NIGHT, ""); prefs.put(PreferenceKeys.CUSTOM_ROUTE_W, 100)
            }
            prefs.put(PreferenceKeys.MAP_COLOURS, picked)
        }
        if (shown == "car") OnBasics {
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
            SPercent(L.t("How strong"), L.t("How much of the colour the map takes"), prefs, PreferenceKeys.CAR_TINT_STR, 10, 100, 40)
        }
    }
    if (com.headunit.launcher.MapThemes.theme(prefs) == "custom") OnBasics { CustomThemeGroup(prefs, engine) }
    OnMore(L.t("Your themes")) { SavedThemesGroup(prefs) }
    SGroup(L.t("The map")) {
        SToggle(prefs, L.t("Satellite"), "satellite", false)
        SToggle(prefs, L.t("Footpaths and trails"), "paths", true, L.t("Turn off for a cleaner driving map"))
    }
}

/** Zoom & tilt: everything that sets how close the map is and its angle. */
/** Distance behind the car: what's stored, and what it's called (also in Android Auto's settings). */
internal val ROUTE_ZOOM_CHOICES = listOf("-1" to "Further", "0" to "Usual", "1" to "Closer", "2" to "Closest")

@Composable
private fun ZoomSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Zoom")) {
        DefaultZoomRow(prefs)
        SChoice(L.t("Distance behind the car"), ROUTE_ZOOM_CHOICES.map { it.first to L.t(it.second) }, prefs.s(PreferenceKeys.ROUTE_ZOOM, "0"),
            L.t("How closely the map follows you on a route. It still comes in for turns and lanes"), def = "0") { prefs.put(PreferenceKeys.ROUTE_ZOOM, it) }
    }
    SGroup(L.t("Lanes and junctions")) {
        SToggle(prefs, L.t("Zoom in on lanes before a junction"), "laneview", true)
        SToggle(prefs, L.t("Junction close-up"), "junctionview", true, L.t("At slip roads, motorway exits, forks and lane splits the view moves closer and a little flatter for the last 200 m"))
        SToggle(prefs, L.t("Close road view"), PreferenceKeys.CLOSE_VIEW, false, L.t("Keeps the map close behind you with the lane markings showing, not just near junctions. It eases back out a little at motorway speeds so you can still see ahead"))
        if (prefs.b(PreferenceKeys.LANE_VIEW, true) || prefs.b(PreferenceKeys.JUNCTION_VIEW, true))
            SChoice(L.t("Junction zoom"), listOf("-1" to L.t("Further"), "0" to L.t("Usual"), "1" to L.t("Closer"), "2" to L.t("Closest")), prefs.s(PreferenceKeys.JUNCTION_ZOOM, "0"),
                L.t("How close the map zooms in for turns, lanes and junctions. Further keeps more of the roads round them in view; Closer helps on a small screen"), def = "0") { prefs.put(PreferenceKeys.JUNCTION_ZOOM, it) }
    }
    // everything that sets the map's angle in one place (the switches below were in Turn card & lanes and On the map, where the
    // flat view when stopped wasn't found: bluelions25, #312)
    SGroup(L.t("Tilt"), footer = L.t("Tilt: 30° to 80°. Auto is the app's own choice (54°, or 52° with a lighter map). Tilt with speed and flattening at turns still work on top.")) {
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
            SChoice(L.t("Start circling after"), listOf("15" to "15 s", "30" to "30 s", "60" to L.t("{0} min", 1)), prefs.s(PreferenceKeys.ORBIT_AFTER, "30"), def = "30") { prefs.put(PreferenceKeys.ORBIT_AFTER, it) }
            SChoice(L.t("Circling speed"), listOf("slow" to L.t("Slow"), "medium" to L.t("Medium")), prefs.s(PreferenceKeys.ORBIT_SPEED, "slow"), def = "slow") { prefs.put(PreferenceKeys.ORBIT_SPEED, it) }
            SChoice(L.t("Circling direction"), listOf("cw" to L.t("Clockwise"), "ccw" to L.t("Anticlockwise")), prefs.s(PreferenceKeys.ORBIT_DIR, "cw"), def = "cw") { prefs.put(PreferenceKeys.ORBIT_DIR, it) }
        }
        if (!prefs.b(PreferenceKeys.ORBIT, false)) SToggle(prefs, L.t("Traffic overview when stopped"), PreferenceKeys.STOPPED_OVERVIEW, true, L.t("After 30 seconds stopped (lights, a queue), the map pulls back to a top-down view of the traffic round you, and back again when you move off"))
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
        if (prefs.b("buildings3d", true)) SToggle(prefs, L.t("Lit windows at night"), PreferenceKeys.LIT_WINDOWS, true, L.t("Lights in the windows of 3D buildings"))
        SToggle(prefs, L.t("3D landmarks"), "landmarks3d", com.headunit.launcher.DeviceClass.strong(), L.t("Detailed models of well-known buildings, bridges and stadiums"))
        SToggle(prefs, L.t("Trees in parks"), "trees", com.headunit.launcher.DeviceClass.strong(), L.t("Simple 3D trees from OpenStreetMap, close in. Off is lighter for a slow head unit"))
        if (prefs.b("trees", com.headunit.launcher.DeviceClass.strong())) SToggle(prefs, L.t("Seasonal decorations"), PreferenceKeys.SEASONAL, true, L.t("Snow, lights and presents at Christmas, pumpkins at Halloween, eggs at Easter, autumn leaves and blossom"))
        SToggle(prefs, L.t("Sky that matches the weather"), PreferenceKeys.SKY_CLOUDS, true, L.t("You see the sky once the map is tilted about 70° or more"))
        SToggle(prefs, L.t("Night sky in 3D"), "nightsky", true, L.t("Twinkling stars above the horizon after dark") + ". " + L.t("You see the sky once the map is tilted about 70° or more"))
    }
    SGroup(L.t("3D street furniture")) {
        // (looked at again each second: read once, it still said "off" just after the lamps were switched on)
        val lampNow by androidx.compose.runtime.produceState(engine.map.lampInfo()) { while (true) { kotlinx.coroutines.delay(1000); value = engine.map.lampInfo() } }
        SToggle(prefs, L.t("3D traffic lights and cameras"), "furniture3d", com.headunit.launcher.DeviceClass.strong(), L.t("Real-size 3D models with lit lamps and lights (Full 3D). Off: the simpler badges and blocks"))
        SToggle(prefs, L.t("Street lamps"), "lamps", com.headunit.launcher.DeviceClass.strong(), if (prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())) L.t("Now: ") + lampNow else null)
        if (prefs.b(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())) SSlider(L.t("Street lamp spacing"), prefs.s(PreferenceKeys.LAMPGAP, "40").toFloatOrNull() ?: 40f, 15f..120f, " m", reset = 40f) { prefs.put(PreferenceKeys.LAMPGAP, it.toString()) }
    }
}

// ------------------------------------------------------------------ Weather

/** Everything the weather changes, in one place: live weather and what it shows on the map, the light, advice, forecasts, radar. */
@Composable
private fun WeatherSection(prefs: Prefs) {
    val live = prefs.b(PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong())
    val metKey = prefs.s(PreferenceKeys.METOFFICE_KEY, "").isNotBlank()
    SGroup(L.t("Live weather"), footer = if (metKey) L.t("Source: Met Office (key in Keys & accounts), Open-Meteo if it fails.").replace("Open-Meteo", com.headunit.launcher.Weather.source)
        else L.t("Source: Open-Meteo. In the UK, a free Met Office key (Keys & accounts) is usually more accurate.").replace("Open-Meteo", com.headunit.launcher.Weather.source)) {
        // (the key is still "rainfx": switching it on is what fetches the weather where you are, every 10 minutes)
        SToggle(prefs, L.t("Live weather"), PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong(), L.t("Checks the weather where you are every 10 minutes, for everything below"))
        if (live) {
            SToggle(prefs, L.t("Rain on the map"), PreferenceKeys.WX_RAIN, true, L.t("Rain falling on the map, heavier in a downpour or storm"))
            SToggle(prefs, L.t("Snow on the map"), PreferenceKeys.WX_SNOW, true, L.t("Snow falling on the map"))
            SToggle(prefs, L.t("Fog and mist on the map"), PreferenceKeys.WX_FOG, true, L.t("A pale wash over the map and a thick haze in fog or mist. Off shows those as a plain overcast day"))
            SToggle(prefs, L.t("Haze towards the horizon"), PreferenceKeys.SKYWEATHER, true, L.t("The sky to match the weather: grey when overcast, thicker in rain"))
            SToggle(prefs, L.t("Weather advice"), PreferenceKeys.WXADVICE, true, L.t("A quiet note in heavy rain, snow, fog or ice when you're near the limit"))
            val st = com.headunit.launcher.MetOffice.status
            if (metKey && st.isNotBlank()) SNote(st)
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
        // (Google Play: HERE's, with Plus, on phones and Android Auto. Elsewhere it says why it isn't there)
        val here = com.headunit.launcher.HereTraffic; var plusOpen by remember { mutableStateOf(false) }
        if (plusOpen) PlusDialog { plusOpen = false }
        if (!here.offered) { if (BuildConfig.STORE != "play") SToggle(prefs, L.t("Live traffic"), "traffic", true) }
        else {
            val ctx = LocalContext.current
            LaunchedEffect(Unit) { com.headunit.launcher.HereDevice.check(ctx, prefs) }
            if (!com.headunit.launcher.HereDevice.allowed) SItem(L.t("Live traffic"), L.t("Not available on this device. Live traffic is only for phones and Android Auto"))
            else if (!com.headunit.launcher.Plus.active) SItem(L.t("Live traffic"), here.status(prefs), onClick = { plusOpen = true }) { SButton("Plus", primary = true) { plusOpen = true } }
            else SToggle(prefs, L.t("Live traffic"), "traffic", true, here.status(prefs).ifBlank { null })
        }
        if (com.headunit.launcher.HorizonTraffic.offered) TrafficFrom(prefs, engine)
        SToggle(prefs, L.t("Only show traffic on your route while navigating"), "routetrafficonly", false, L.t("Off shows traffic on the roads around you too, as Google Maps does"))
        // (with our own traffic moving roads are always green: with no colour, a road is one we know nothing about)
        if (!com.headunit.launcher.HorizonTraffic.on(prefs)) SToggle(prefs, L.t("Light traffic in green"), PreferenceKeys.TRAFFIC_GREEN, false, L.t("Free-flowing main roads shown green, as well as slow traffic in amber and red"))
        if (!com.headunit.launcher.HorizonTraffic.on(prefs)) SToggle(prefs, L.t("Only show heavier traffic"), PreferenceKeys.TRAFFIC_HEAVY, false, L.t("Leaves out light slowing on the map, such as waiting at traffic lights. Your route line stays the same"))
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
        SToggle(prefs, L.t("Shops and places"), PreferenceKeys.POI_SHOPS, true, L.t("Names and icons of shops, cafés and other places. Stations, hospitals and parks stay"))
        SToggle(prefs, L.t("Petrol stations"), PreferenceKeys.POI_FUEL, true)
        SToggle(prefs, L.t("Chargers"), PreferenceKeys.POI_EV, true)
        SToggle(prefs, L.t("Car parks"), PreferenceKeys.POI_PARK, false)
        SChoice(L.t("Place icon size"), listOf("small" to L.t("Small"), "normal" to L.t("Normal"), "large" to L.t("Large")), prefs.s(PreferenceKeys.POI_SIZE, "normal"), def = "normal") { prefs.put(PreferenceKeys.POI_SIZE, it) }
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
            else android.widget.Toast.makeText(ctx, L.t("Couldn't read that picture (try a PNG or JPG)"), android.widget.Toast.LENGTH_SHORT).show()
        }
        fun choosePic() { if (!pickPic()) android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a picture (try installing a file manager or gallery)"), android.widget.Toast.LENGTH_LONG).show() }
        SPictureChoice(L.t("Locator"), null, listOf("arrow" to L.t("3D arrow"), "car" to L.t("Car"), "model" to L.t("Real 3D model"), "flat" to L.t("Flat arrow"), "custom" to L.t("Your picture")), loc, { id, c -> locatorPicture(id, c) }) {
            if (it == "custom" && !hasPic) choosePic() else prefs.put(PreferenceKeys.LOCATOR, it)
        }
        // your own 3D model (.glb): picked, checked and measured, then turned to point the way you drive
        val own = OwnModel.info(prefs)
        val pickModel = rememberModelPicker(prefs) { why ->
            if (why == null) prefs.put(PreferenceKeys.MODEL_SHAPE, "own")
            else android.widget.Toast.makeText(ctx, if (why == "too big") L.t("That model is too big, even with its pictures made smaller. Lower its polygon count (in the app that made it, or Blender's Decimate) and try again")
                else L.t("That file isn't a .glb 3D model"), android.widget.Toast.LENGTH_LONG).show()
        }
        fun chooseModel() { if (!pickModel()) android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show() }
        if (loc == "model") {
            var plusAsk by remember { mutableStateOf(false) }
            if (plusAsk) PlusDialog { plusAsk = false }
            val premium = PlusModels.offered().map { model -> model.id to (L.t(model.name) + if (com.headunit.launcher.Plus.looks) "" else " · Plus") }
            SChoice(L.t("Model shape"), listOf("arrow" to L.t("Arrow"), "car" to L.t("Car"), "own" to L.t("Your model")) + premium, prefs.modelShape(), def = "arrow") {
                if (PlusModels.get(it) != null && !com.headunit.launcher.Plus.looks) plusAsk = true
                else if (it == "own" && own == null) chooseModel() else prefs.put(PreferenceKeys.MODEL_SHAPE, it)
            }
            if (prefs.s(PreferenceKeys.MODEL_SHAPE, "arrow") == "own" && own != null) {
                SItem(L.t("3D model file"), own.first + " · " + String.format(java.util.Locale.UK, "%.1f MB", own.second / (1024.0 * 1024.0))) { SButton(L.t("Change")) { chooseModel() } }
                SNote(L.t("A .glb model. Over 8 MB, its pictures are made smaller so it fits. Point it the way you drive with Turn; over 3 MB it may stutter on slower head units"))
                if (engine.map.ownFailed) SNote(L.t("Your 3D model couldn't be shown, so the built-in car is used"))
                SSlider(L.t("Turn"), prefs.s(PreferenceKeys.MODEL_TURN, "0").toFloatOrNull() ?: 0f, 0f..345f, "°", steps = 22, reset = 0f) { prefs.put(PreferenceKeys.MODEL_TURN, it.toString()) }
            }
            SToggle(prefs, L.t("Glow"), PreferenceKeys.MODEL_GLOW, true, L.t("A soft blue glow round the model, and the model lit up brightly"))
        }
        val ownShape = loc == "model" && prefs.modelShape() == "own" && own != null
        val plusShape = loc == "model" && PlusModels.get(prefs.modelShape()) != null
        val shapeCar = loc == "car" || (loc == "model" && prefs.modelShape() == "car")
        val shapeArrow = loc == "arrow" || loc == "flat" || (loc == "model" && !shapeCar && !ownShape && !plusShape)
        if (loc == "custom") {
            SItem(L.t("Picture"), L.t("A PNG with a see-through background looks best. Point the top of it the way you drive")) { SButton(if (hasPic) L.t("Change") else L.t("Choose")) { choosePic() } }
            SToggle(prefs, L.t("Turns with you"), PreferenceKeys.LOCATOR_IMAGE_TURNS, true, L.t("Lies flat on the road and turns as you drive, like the arrow. Off keeps it upright"))
            SToggle(prefs, L.t("Remove white background"), PreferenceKeys.LOCATOR_IMAGE_CLEAR, true, L.t("For a picture saved with a white background instead of a see-through one: the white around it is made see-through. A picture that already has a see-through background is left alone"))
            SToggle(prefs, L.t("Round crop"), PreferenceKeys.LOCATOR_IMAGE_CIRCLE, false, L.t("Cuts it to a circle with a white edge (good for photos)"))
        }
        // the car's shape: for the Car picture and the real 3D car alike
        if (shapeCar) CarPicker(prefs, engine)
        if (shapeCar) SColours(L.t("Car colour"), listOf(
            "#F4F5F7" to L.t("White"), "#B9BEC8" to L.t("Silver"), "#7A808C" to L.t("Grey"), "#3E434D" to L.t("Graphite"), "#2A2D34" to L.t("Black"), "#1E2A4A" to L.t("Navy"),
            "#2F6BDF" to L.t("Blue"), "#5FB3E8" to L.t("Sky blue"), "#1FA39A" to L.t("Teal"), "#2E8B57" to L.t("Green"), "#6E8B3D" to L.t("Olive"), "#F2C230" to L.t("Yellow"),
            "#F07C28" to L.t("Orange"), "#D7263D" to L.t("Red"), "#8E1B2E" to L.t("Burgundy"), "#7B4FC9" to L.t("Purple"), "#E86FA8" to L.t("Pink"), "#C9A27A" to L.t("Champagne"), "#6B4A35" to L.t("Brown"),
        ), prefs.s(PreferenceKeys.CAR_COLOUR, "#F4F5F7"), def = "#F4F5F7") { prefs.put(PreferenceKeys.CAR_COLOUR, it) }
        else if (shapeArrow) SColours(L.t("Arrow colour"), listOf(
            "#F2F2F6" to L.t("White"), "#C2C6D0" to L.t("Silver"), "#8A909C" to L.t("Grey"), "#3E434D" to L.t("Graphite"), "#4C8DFF" to L.t("Blue"), "#6FD0FF" to L.t("Sky blue"),
            "#1FC7A6" to L.t("Teal"), "#3DDC84" to L.t("Green"), "#B5E34A" to L.t("Lime"), "#FFD54A" to L.t("Yellow"), "#FF9A3C" to L.t("Orange"), "#FF4D5E" to L.t("Red"),
            "#FF6FB5" to L.t("Pink"), "#A56BFF" to L.t("Purple"),
        ), prefs.s(PreferenceKeys.ARROW_COLOUR, "#F2F2F6"), def = "#F2F2F6") { prefs.put(PreferenceKeys.ARROW_COLOUR, it) }
        SSlider(if (ownShape || plusShape) L.t("Model size") else if (shapeCar) L.t("Car size") else if (loc == "custom") L.t("Picture size") else L.t("Arrow size"), prefs.arrowPercent().toFloat(), 25f..200f, "%", reset = 100f) {
            if (ownShape) prefs.put(PreferenceKeys.OWN_MODEL_SIZE, it.toString()) else { prefs.put(PreferenceKeys.ARROW_PERCENT, ""); prefs.put(PreferenceKeys.ARROW_SIZE, it.toString()) } }
        SToggle(prefs, L.t("Headlight beam at night"), PreferenceKeys.BEAM, true, L.t("A soft cone of light on the road ahead of you after dark, while you're moving"))
    }
    SGroup(L.t("Where your arrow sits")) {
        SToggle(prefs, L.t("Keep the arrow on the road with no route"), "snaproad", true)
        // (Horizon: it always sits between the cards and the buttons; Android Auto has the switch in its own settings)
        if (!com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Keep the arrow to the side"), PreferenceKeys.ARROW_SIDE, false, L.t("When the cards fold away, instead of moving to the middle"))
    }
    SGroup(L.t("Route line")) {
        SToggle(prefs, L.t("3D flags"), PreferenceKeys.FLAGS_3D, true, L.t("A tall flag at where you're going, and smaller amber ones at your stops, standing above the buildings so you can see them from a distance"))
        SToggle(prefs, L.t("Line on the street"), PreferenceKeys.ROAD_LINE, true, L.t("Draws the route line on the streets as the map shows them. If the line is ever on a wrong road, turn this off"))
        SToggle(prefs, L.t("Turn arrow on the route"), "turnarrows", true, L.t("A white arrow through the next junction or roundabout"))
        SToggle(prefs, L.t("Chevrons along the route"), "routechevrons", true, L.t("Small arrows along the line when zoomed in"))
        SToggle(prefs, L.t("Route glow"), "ribbon", com.headunit.launcher.DeviceClass.strong(), L.t("A soft glow round the route line. Off is lighter work for a slow head unit"))
        SToggle(prefs, L.t("Flowing light along the route"), "routeflow", true)
        // (a theme with a route line of its own: that is what you get until you pick a colour)
        val themeRoute = com.headunit.launcher.MapThemes.theme(prefs).let { com.headunit.launcher.MapThemes.route(if (it == "custom") com.headunit.launcher.MapThemes.customBase(prefs) else it, PreviewLight.mode == "night" || (PreviewLight.mode == "now" && engine.map.nightStyle)) }
        SColours(L.t("Route line colour"), (if (themeRoute != null) listOf(themeRoute to L.t("The theme's own"), "#2A7BE4" to L.t("Blue")) else listOf("#2A7BE4" to L.t("Blue (default)"))) + listOf("#E91E8C" to L.t("Pink"), "#FF8A00" to L.t("Orange"), "#1DB954" to L.t("Green"),
            "#8E44AD" to L.t("Purple"), "#E53935" to L.t("Red"), "#F4C542" to L.t("Yellow"), "#FFFFFF" to L.t("White"),
        ), prefs.s(PreferenceKeys.ROUTE_COLOUR, "").ifBlank { themeRoute ?: "#2A7BE4" }) { prefs.put(PreferenceKeys.ROUTE_COLOUR, if (it == (themeRoute ?: "#2A7BE4")) "" else it) }
        SChoice(L.t("Route line at night"), listOf("bright" to L.t("Bright"), "soft" to L.t("Softer"), "dark" to L.t("Dark")), prefs.s(PreferenceKeys.ROUTE_NIGHT, "bright"),
            L.t("Softer and Dark take the glare off a dark map, in any colour"), def = "bright") { prefs.put(PreferenceKeys.ROUTE_NIGHT, it) }
        SColours(L.t("Alternative route line colour"), listOf(
            "#C4D9E6" to L.t("Automatic"), "#A9D4F0" to L.t("Light blue"), "#5AB7F5" to L.t("Blue"), "#315CBA" to L.t("Dark blue"),
            "#A9B4C2" to L.t("Silver grey"), "#FFFFFF" to L.t("White"), "#42CFA5" to L.t("Mint"), "#F4C542" to L.t("Yellow"),
            "#FF9A4A" to L.t("Orange"), "#F05D6C" to L.t("Red"), "#C58AF9" to L.t("Purple"), "#F08AC5" to L.t("Pink"),
        ), prefs.s(PreferenceKeys.ALT_ROUTE_COLOUR, "#C4D9E6"), def = "#C4D9E6") { prefs.put(PreferenceKeys.ALT_ROUTE_COLOUR, it) }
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
    OnBasics { VehiclesGroup(prefs) }
    VehicleGroup(prefs, engine.imperial)
    SGroup(L.t("Avoid"), footer = L.t("Changes apply to the next route you plan. \"Avoid this road\" on the map only lasts for that trip.")) {
        SToggle(prefs, L.t("Avoid toll roads"), "avoid_toll", false, if (prefs.b(PreferenceKeys.AVOID_TOLL, false)) L.t("Everywhere") else null)
        // ...or only in some countries: a route that would use a toll road in one of them is planned without toll roads
        if (!prefs.b(PreferenceKeys.AVOID_TOLL, false)) {
            SToggle(prefs, L.t("Offer a route without tolls"), PreferenceKeys.OFFER_NO_TOLL, true, if (needsKey) keyNote else L.t("When the fastest route uses toll roads, also show one without them, with how much longer it takes"))
            val chosen = prefs.s(PreferenceKeys.AVOID_TOLL_COUNTRIES, "").split(',').filter { it.isNotBlank() }.toSet()
            SItem(L.t("Avoid tolls only in"), if (needsKey) keyNote else if (chosen.isEmpty()) L.t("Pick countries: a route that would pay a toll in one of them is planned without toll roads") else L.t("A route that would pay a toll in one of these is planned without toll roads"))
            if (LocalMore.current?.rest != false) androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp),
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
        SChoice(L.t("Avoid motorways"), listOf("never" to L.t("Never"), "always" to L.t("Always"), "short" to L.t("Short trips")), mwMode,
            if (mwMode == "short") L.t("Motorways are avoided when where you're going is less than this far away") else null) {
            prefs.put(PreferenceKeys.AVOID_MOTORWAY, it == "always"); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, it == "short")
        }
        if (mwMode == "short") {
            val steps = if (engine.imperial) listOf(10, 20, 30, 50).map { Math.round(it * 1609.344).toInt() to L.t("{0} miles", it) }
                else listOf(15, 30, 50, 80).map { it * 1000 to "$it km" }
            val now = prefs.i(PreferenceKeys.AVOID_MOTORWAY_UNDER, 32187)
            // (the nearest step, so switching between miles and km still shows one picked)
            val shown = steps.minByOrNull { kotlin.math.abs(it.first - now) }!!.first
            SChoice(L.t("Short trips: under"), steps.map { it.first.toString() to it.second }, shown.toString()) { prefs.put(PreferenceKeys.AVOID_MOTORWAY_UNDER, it.toInt()) }
        }
        SToggle(prefs, L.t("Avoid ferries"), "avoid_ferry", false)
        SToggle(prefs, L.t("Avoid car trains"), PreferenceKeys.AVOID_TRAIN, false, L.t("Trains that carry your car, like the Channel Tunnel shuttle or the Alpine tunnel trains"))
        SToggle(prefs, L.t("Avoid unpaved roads"), "avoid_unpaved", true)
        SToggle(prefs, L.t("Avoid Clean Air Zones and ULEZ"), "avoidzones", false, L.t("A zone you start or finish in can't be avoided"))
    }
    SGroup(L.t("Choosing a route")) {
        SToggle(prefs, L.t("Eco routes"), PreferenceKeys.ROUTE_ECO, false, if (needsKey) keyNote else L.t("Adds the most economical route to the choices"))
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
        if (prefs.b(PreferenceKeys.AUTO_START_ROUTE, true)) SToggle(prefs, L.t("Start by itself after a voice request"), PreferenceKeys.VOICE_AUTO_START, false, L.t("A place you ask for by voice starts after the countdown too. Off waits for a tap, so you can look at the other routes"))
        SToggle(prefs, L.t("Fly along a new route"), "cinematic", com.headunit.launcher.DeviceClass.quick(), L.t("A 3-second 3D fly-through before the overview. Tap the map to skip"))
        SToggle(prefs, L.t("Fly over route button"), "flyover", true, L.t("On the route options: a 3D flight along the whole drive before you set off"))
    }
}

/** Car or lorry; for a lorry its size and weight, which every route is then planned for (see Vehicle). */
@Composable
private fun VehicleGroup(prefs: Prefs, imperial: Boolean) {
    val lorry = prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
    SGroup(L.t("Vehicle"), footer = if (lorry) L.t("Used by TomTom and offline routes. Limits come from the map data, so some may be missing: always follow the road signs.") else null) {
        SChoice(L.t("Vehicle"), vehicleKinds(), Vehicle.kind(prefs),
            if (lorry) L.t("Routes avoid low bridges, weight limits and lorry bans for your size") else if (Vehicle.kind(prefs) == "moto") L.t("The same routes as a car, with a motorcycle as your arrow on the map") else null) { Vehicle.choose(prefs, it) }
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
            SItem(L.t("Top speed for arrival times"), L.t("Routes are timed no faster than this: for vans, lorries or towing. Off uses normal road speeds")) {
                SButton("−") { save(steps[(idx - 1).coerceAtLeast(0)]) }
                Text(if (cur == 0) L.t("Off") else "$cur ${if (mph) "mph" else "km/h"}", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(min = 92.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                SButton("+") { save(steps[(idx + 1).coerceAtMost(steps.size - 1)]) }
            }
        }
        SToggle(prefs, L.t("Learn my usual pace"), PreferenceKeys.LEARN_PACE, true, L.t("Arrival times adjust to how fast you usually drive. Kept on this device; turning it off forgets it"))
        if (lorry) {
            SStep(L.t("Height"), L.t("Including the load. Low bridges are checked against this"), prefs, PreferenceKeys.LORRY_HEIGHT, 400, 200, 500, 5) { Vehicle.heightText(it, imperial) }
            SStep(L.t("Width"), L.t("Without mirrors"), prefs, PreferenceKeys.LORRY_WIDTH, 255, 180, 300, 5) { String.format(java.util.Locale.US, "%.2f m", it / 100.0) }
            SStep(L.t("Length"), L.t("Tractor and trailer"), prefs, PreferenceKeys.LORRY_LENGTH, 1650, 500, 2500, 50) { String.format(java.util.Locale.US, "%.1f m", it / 100.0) }
            SStep(L.t("Weight"), L.t("Fully loaded"), prefs, PreferenceKeys.LORRY_WEIGHT, 440, 35, 600, 5) { tonnes(it) }
            SStep(L.t("Axle weight"), L.t("Heaviest axle"), prefs, PreferenceKeys.LORRY_AXLE, 115, 50, 200, 5) { tonnes(it) }
            SToggle(prefs, L.t("Hazardous goods"), PreferenceKeys.LORRY_HAZMAT, false, L.t("Avoids tunnels and roads closed to hazardous loads"))
            if (prefs.b(PreferenceKeys.LORRY_HAZMAT, false)) SChoice(L.t("Tunnel code (ADR)"), listOf("any" to L.t("Any")) + Vehicle.ADR_CODES.map { it to it }, prefs.s(PreferenceKeys.LORRY_ADR, "any"),
                L.t("The code on your transport papers. Online routes keep out of tunnels closed to it")) { prefs.put(PreferenceKeys.LORRY_ADR, it) }
        }
    }
}

private fun tonnes(t10: Int): String = if (t10 % 10 == 0) "${t10 / 10} t" else String.format(java.util.Locale.US, "%.1f t", t10 / 10.0)

/** A tilt in degrees with a slider, or Auto (0) for the app's own choice. Saved when you let go. */
@Composable
private fun STilt(title: String, sub: String, prefs: Prefs, key: String) {
    if (elsewhere(title, prefs.i(key, 0) in 30..80)) return
    val c = LocalVw.current
    val saved = prefs.i(key, 0)
    var v by remember(key, saved) { mutableStateOf(if (saved in 30..80) saved.toFloat() else 54f) }
    var moving by remember(key, saved) { mutableStateOf(false) }
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(title, sub) {
            Text(if (saved in 30..80 || moving) "${v.roundToInt()}°" else L.t("Auto"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (saved in 30..80) SButton(L.t("Auto")) { prefs.put(key, 0) }
        }
        androidx.compose.material3.Slider(
            value = v, onValueChange = { v = it; moving = true }, onValueChangeFinished = { prefs.put(key, v.roundToInt().coerceIn(30, 80)) },
            valueRange = 30f..80f, steps = 49,
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile),
        )
    }
}

/** A percentage with a slider ([min] to [max], in steps of 10), and Reset back to [def]. Saved when you let go. */
@Composable
internal fun SPercent(title: String, sub: String?, prefs: Prefs, key: String, min: Int, max: Int, def: Int = 100, scale: Int = 100) {
    if (elsewhere(title, prefs.i(key, def) != def)) return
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
            when (prefs.s(PreferenceKeys.THEN_MODE, "close")) { "close" -> L.t("Only when the turn after comes straight after (within about 15 seconds)"); "always" -> L.t("The turn after the next one, all the time"); else -> null }, def = "close") { prefs.put(PreferenceKeys.THEN_MODE, it) }
        if (prefs.s(PreferenceKeys.THEN_MODE, "close") != "off") SChoice(L.t("How the next turn shows"), listOf("row" to L.t("A line under the card"), "icon" to L.t("A small arrow")), prefs.s(PreferenceKeys.THEN_STYLE, "row"), def = "row") { prefs.put(PreferenceKeys.THEN_STYLE, it) }
        SToggle(prefs, L.t("Full turn card when the turn is far off"), PreferenceKeys.TURN_FULL_FAR, false, L.t("Off: one slim line while the turn is still far off, so more map shows"))
    }
    SGroup(L.t("Lanes and junctions")) {
        SToggle(prefs, L.t("Lanes on the map"), "lanemap", true)
        if (prefs.b(PreferenceKeys.LANEMAP, true)) SPictureChoice(
            L.t("Lanes shown as"),
            when (prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit")) {
                "closeup" -> L.t("A drawn picture of the junction's lanes under the turn card for the last 400 m. Nothing drawn on the map")
                "sign" -> L.t("A sign over the road at the junction, with the lanes to use lit up")
                else -> L.t("The route line moves into the lane you need and turns green there")
            },
            listOf("lit" to L.t("Lit lane"), "closeup" to L.t("Close-up picture"), "sign" to L.t("Sign")), prefs.s(PreferenceKeys.LANE_MAP_STYLE, "lit"), { id, c -> lanePicture(id, c) },
        ) { prefs.put(PreferenceKeys.LANE_MAP_STYLE, it) }
    }
    SGroup(L.t("Trip card")) {
        SToggle(prefs, L.t("Route bar on the trip card"), "routebar", true, L.t("Traffic, cameras, services and stops, with your progress"))
        SToggle(prefs, L.t("Next services card"), "servicescard", true)
        SToggle(prefs, L.t("Hazard radar"), "hazardradar", false, (if (mi) L.t("The next 2 miles") else L.t("The next 3 km")) + L.t(": bends, crossings, schools, bumps, cameras and checks") + ". " + L.t("Shorter at town speeds"))
    }
    SGroup(L.t("On an upright screen"), footer = L.t("The trip sheet is kept slim to leave the map clear: pull it up for the rest. These keep parts of it showing all the time.")) {
        SToggle(prefs, L.t("Full-size route bar"), PreferenceKeys.SHEET_BAR_FULL, false)
        SToggle(prefs, L.t("Always show the next stop"), PreferenceKeys.SHEET_NEXT_STOP, false)
        SToggle(prefs, L.t("Always show services and weather"), PreferenceKeys.SHEET_CHIPS, false)
        SToggle(prefs, L.t("Always show fuel cost"), PreferenceKeys.SHEET_FUEL, false)
    }
    SGroup(L.t("Arriving")) {
        SToggle(prefs, L.t("Arrival moment"), "arrivalfx", true, L.t("The camera swoops to your destination and shows the nearest parking"))
        SToggle(prefs, L.t("Light up your destination"), PreferenceKeys.ARRIVAL_PLACE, true, L.t("On arrival the building glows, its entrance is marked and a dotted line shows the walk from the parking"))
        SToggle(prefs, L.t("Parking near your destination"), "parkprompt", true, (if (mi) L.t("About a mile") else L.t("About 1.5 km")) + L.t(" before you arrive, car parks close by with the walk from each"))
        SToggle(prefs, L.t("Route back"), "routeback", true, L.t("On the arrival card: one tap for the way back to where you started"))
        CloseWhenCarGone(prefs)
    }
    SGroup(L.t("Other screens")) {
        SToggle(prefs, L.t("Next turn in the notification"), PreferenceKeys.TURN_NOTIF, true, L.t("The arrow, distance and road in Horizon Nav's notification while you navigate, for car launchers, watches and other screens that show navigation notifications"))
        if (android.os.Build.VERSION.SDK_INT >= 26) SToggle(prefs, L.t("Picture in picture"), PreferenceKeys.PIP, true, L.t("On a phone, on a route: going to the home screen or another app keeps the map, the next turn and the time left in a small window"))
    }
}

/**
 * Close the app when the car disconnects (SonicBjork, #705): by Android Auto, or the car's Bluetooth, which also covers driving with
 * the app on the phone. Watching the Bluetooth needs Nearby devices, asked for here (Android only lets an app ask from its own screen).
 */
@Composable
private fun CloseWhenCarGone(prefs: Prefs) {
    val ctx = LocalContext.current
    val title = L.t("Close the app when the car disconnects")
    SToggle(prefs, title, PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false, L.t("When the car's Bluetooth or Android Auto disconnects, Horizon Nav on the phone closes too and any trip ends"))
    val on = prefs.b(PreferenceKeys.CAR_CLOSE_ON_UNPLUG, false)
    var btOk by remember { mutableStateOf(com.headunit.launcher.CarBluetooth.allowed(ctx)) }
    // (switched, or allowed: it counts straight away. Only opening this page changes nothing)
    val was = remember { arrayOf(on to btOk) }
    LaunchedEffect(on, btOk) { if (was[0] != (on to btOk)) { was[0] = on to btOk; com.headunit.launcher.CarBtGone.settingChanged() } }
    if (on && com.headunit.launcher.CarBluetooth.offered(ctx)) {
        val askBt = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { btOk = it }
        // (always beside its switch, never left behind under More settings)
        if (!btOk && !elsewhere(title, true)) androidx.compose.runtime.CompositionLocalProvider(LocalMore provides null) {
            SItemStacked(L.t("Needs Android's Nearby devices permission, only to see when your phone connects to the car")) {
                SButton(L.t("Allow"), primary = true) { try { askBt.launch(com.headunit.launcher.CarBluetooth.permission) } catch (e: Exception) { } }
            }
        }
    }
}

/** Speed & limits: the speedometer, the limits, and the warnings about them. */
@Composable
private fun SpeedSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Speedometer")) {
        SToggle(prefs, L.t("Your speed next to the limit"), "mapspeed", true)
        // (Classic only: Horizon's speedometer has no ring)
        SToggle(prefs, L.t("Speedometer ring"), "speedring", true, L.t("Fills towards the limit, turning amber then red"))
        if (com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("No background"), PreferenceKeys.SPEED_PLAIN, false, L.t("Your speed and the limit sign straight on the map, with no card behind them. Here and on Android Auto"))
        SToggle(prefs, L.t("Altitude"), PreferenceKeys.ALTITUDE_MAP, false, L.t("Your height above sea level, above your speed"))
        SToggle(prefs, L.t("Big speed limit sign"), PreferenceKeys.SPEED_SWAP, false, L.t("Swaps them round: the limit sign big, your speed small beside it"))
        SSlider(L.t("Speed limit and speedometer size"), prefs.i(PreferenceKeys.SPEED_SIZE, 100).toFloat(), 50f..200f, "%", sub = L.t("On this screen (Android Auto has its own size, under Android Auto)"), steps = 29, reset = 100f) { prefs.put(PreferenceKeys.SPEED_SIZE, it) }
    }
    SGroup(L.t("Speed limits")) {
        SToggle(prefs, L.t("Show speed limits"), PreferenceKeys.SHOW_LIMITS, true, L.t("Off hides the speed limit sign, the warnings for going over it and the limit signs on the map"))
        SToggle(prefs, L.t("Upcoming speed limits"), PreferenceKeys.NEXT_LIMIT, true, L.t("The next limit on your route, as a sign on the map where it changes and a small one by your limit sign with how far it is, from about half a mile away"))
        if (prefs.b(PreferenceKeys.NEXT_LIMIT, true)) SToggle(prefs, L.t("Next limit beside your speed"), PreferenceKeys.NEXT_LIMIT_SPEED, true, L.t("The next limit small beside your speed as well. Off shows it only as a sign on the route"))
        SToggle(prefs, L.t("Show estimated limits"), "limitest", false, L.t("Where no limit is mapped, show the usual one for that kind of road (greyed out). Off shows no sign instead of a guess"))
    }
    SGroup(L.t("Over the limit")) {
        SToggle(prefs, L.t("Warn when over the limit"), "speedwarn", true)
        if (prefs.b(PreferenceKeys.SPEEDWARN, true)) SChoice(L.t("Warn when over by"), listOf("0", "5", "10").map { it to it + if (engine.imperial) " mph" else " km/h" }, prefs.s(PreferenceKeys.TRAFFIC_WARNING, "5"), def = "5") { prefs.put(PreferenceKeys.TRAFFIC_WARNING, it) }
        SToggle(prefs, L.t("Flash the sign when over"), PreferenceKeys.FLASH_OVER, true, L.t("The speed limit sign flashes while you're over by more than this"))
        if (prefs.b(PreferenceKeys.FLASH_OVER, true)) {
            val pct = prefs.b(PreferenceKeys.FLASH_PCT, false)
            val unit = if (pct) "%" else if (engine.imperial) " mph" else " km/h"
            SChoice(L.t("Measure as"), listOf("speed" to (if (engine.imperial) "mph" else "km/h"), "pct" to L.t("% of the limit")), if (pct) "pct" else "speed") { prefs.put(PreferenceKeys.FLASH_PCT, it == "pct") }
            SChoice(L.t("In towns"), listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_TOWN, "10"),
                L.t("Limits up to 60 km/h (40 mph)"), def = "10") { prefs.put(PreferenceKeys.FLASH_TOWN, it) }
            SChoice(L.t("Outside towns"), listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_OUT, "15"), def = "15") { prefs.put(PreferenceKeys.FLASH_OUT, it) }
        }
        SToggle(prefs, L.t("Speed limit sounds"), PreferenceKeys.LIMIT_SOUNDS, true, L.t("The beep when you go over the limit and the beep or voice when it changes. Off keeps them quiet while cameras, hazards and other alerts still sound"))
        run {
            val u = if (engine.imperial) " mph" else " km/h"
            SChoice(L.t("Say \"Slow down\""), listOf("off" to L.t("Off"), "0" to L.t("With the beep"), "5" to "+5$u", "10" to "+10$u"),
                if (prefs.b(PreferenceKeys.SAY_SLOW_DOWN, false)) prefs.s(PreferenceKeys.SLOW_DOWN_MORE, "0") else "off",
                L.t("With the beep, or only when you're further over the limit than that"), def = "off") {
                prefs.put(PreferenceKeys.SAY_SLOW_DOWN, it != "off"); if (it != "off") prefs.put(PreferenceKeys.SLOW_DOWN_MORE, it)
            }
        }
        SChoice(L.t("Speed alert sound"), listOf("double" to L.t("Double beep"), "siren" to L.t("Siren"), "buzz" to L.t("Low buzz")), prefs.s(PreferenceKeys.SPEED_ALERT_SOUND, "double"),
            L.t("The sound for going over the limit or the top speed, so it can't be mistaken for the camera and hazard beeps"), def = "double") { prefs.put(PreferenceKeys.SPEED_ALERT_SOUND, it); engine.testSpeedAlert(it) }
        val chimeVol = prefs.i(PreferenceKeys.CHIME_VOL, 70).coerceIn(5, 100).toFloat()
        SSlider(L.t("Speed alert volume"), prefs.i(PreferenceKeys.SPEED_ALERT_VOL, chimeVol.toInt()).coerceIn(5, 100).toFloat(), 5f..100f, "%", reset = chimeVol) {
            if (it == chimeVol.toInt()) prefs.remove(PreferenceKeys.SPEED_ALERT_VOL) else prefs.put(PreferenceKeys.SPEED_ALERT_VOL, it)
            engine.testSpeedAlert(prefs.s(PreferenceKeys.SPEED_ALERT_SOUND, "double"))
        }
        SToggle(prefs, L.t("Speed alert in the background"), PreferenceKeys.BG_SPEED_ALERT, false, L.t("Keeps the speed alert going while another app is in front, even with no route. Uses more battery and shows a notification"))
        SChoice(L.t("Top speed alert"), (if (engine.imperial) listOf("0", "60", "70", "80", "90") else listOf("0", "90", "100", "110", "120", "130", "140")).map { it to (if (it == "0") L.t("Off") else it + if (engine.imperial) " mph" else " km/h") },
            prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0"), L.t("A beep when you reach this speed, whatever the limit is"), def = "0") { prefs.put(PreferenceKeys.ALERT_TOP_SPEED, it) }
        if (prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0") != "0") SToggle(prefs, L.t("Say \"Slow down\" at top speed"), PreferenceKeys.SAY_TOP_SPEED, true,
            L.t("Speak \"Slow down\" only when you reach your chosen top speed, not whenever you go over a road's speed limit"))
    }
    SGroup(L.t("When the limit changes")) {
        SToggle(prefs, L.t("Say when the limit changes"), "limitchange", true, L.t("Not said in Warnings only mode, and not again when the limit goes back to the one you just left within a short stretch"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SToggle(prefs, L.t("Also say when the limit goes up"), PreferenceKeys.LIMIT_UP_TOO, false, L.t("Off, a new limit is only said when it's lower than the one before"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SChoice(L.t("How limit changes are said"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only")),
            prefs.s(PreferenceKeys.LIMITCHANGE_HOW, "voice"), def = "voice") { prefs.put(PreferenceKeys.LIMITCHANGE_HOW, it) }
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
    SGroup(L.t("Cameras")) {
        SToggle(prefs, L.t("Speed cameras"), "cameras", true, L.t("Spoken and on-screen warnings as you come up to one"), sign = "camera")
        // (how they're warned about: jvetsuypens, #436)
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SChoice(L.t("How cameras warn you"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only"), "silent" to L.t("Screen only")),
            prefs.s(PreferenceKeys.CAM_HOW, "both"), def = "both") { prefs.put(PreferenceKeys.CAM_HOW, it) }
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SChoice(L.t("Camera warning distance"), if (engine.imperial) listOf("normal" to "0.3 mi", "far" to "0.6 mi") else listOf("normal" to "500 m", "far" to "1 km"),
            prefs.s(PreferenceKeys.CAM_WARN, "normal"), L.t("How far before a speed camera you're warned. A bit sooner at high speed"), def = "normal") { prefs.put(PreferenceKeys.CAM_WARN, it) }
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Camera pop-up"), PreferenceKeys.CAM_POPUP, true, L.t("The banner on screen as you come up to one. The camera badge on the map shows either way"))
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true) && prefs.b(PreferenceKeys.CAM_POPUP, true)) SToggle(prefs, L.t("Keep pop-up until past"), PreferenceKeys.CAM_POPUP_STAY, false, L.t("Keeps the camera banner on screen until you pass it, instead of hiding it after a few seconds"))
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Off where they're banned"), "cambanobey", true, L.t("France, Germany and Switzerland don't allow camera warnings, so they switch off there by themselves"))
        SToggle(prefs, L.t("Average speed checks"), "avgzones", true, L.t("Shows your average against the limit"), sign = "avg")
    }
    OnMore(L.t("My cameras and zones")) { MyCamsSettings(prefs, engine) }
    SGroup(L.t("Hazards"), footer = L.t("Speed bumps, schools, level crossings and fords come from OpenStreetMap, so some may be missing.")) {
        SToggle(prefs, L.t("Other warnings as pop-ups"), PreferenceKeys.ALL_POPUPS, false, L.t("Schools, average speed checks, weather and the rest. Off, only speed cameras, speed bumps, stop signs, sharp bends and traffic jams pop up"))
        SToggle(prefs, L.t("Welcome to a new state or country"), PreferenceKeys.WELCOME, true, L.t("A message when you cross into another state, region or country. Said out loud too while navigating"))
        SToggle(prefs, L.t("Roadworks and incidents"), "incidents", true)
        // (the distances themselves, so there's no guessing what "early" means: Erik, #771)
        if (prefs.b("incidents", true)) SChoice(L.t("How early to warn"), if (engine.imperial) listOf("near" to "½ mi", "normal" to "1 mi", "early" to "5 mi") else listOf("near" to "1 km", "normal" to "2 km", "early" to "8 km"),
            prefs.s(PreferenceKeys.HOLDUP_WARN, "normal"), L.t("Roadworks, traffic and accidents. You're warned again just before each one, and closed roads always warn early"), def = "normal") { prefs.put(PreferenceKeys.HOLDUP_WARN, it) }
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
    SGroup(L.t("Directions")) {
        SChoice(L.t("Spoken guidance"), listOf("0" to L.t("All"), "3" to L.t("Chimes for turns"), "1" to L.t("Alerts only"), "2" to L.t("Off")), engine.soundMode.toString(),
            if (engine.soundMode == 3) L.t("A short chime before each turn. Warnings are still spoken") else L.t("Alerts only skips turn-by-turn but still speaks cameras, limits and hazards")) { prefs.put(PreferenceKeys.SOUND_MODE, it.toInt()) }
        if (!engine.isCar) SToggle(prefs, L.t("Walking and cycling directions"), PreferenceKeys.WALK_VOICE, true, L.t("The voice says each turn as you come to it on a walk or a ride"))
        SToggle(prefs, L.t("Say road names"), PreferenceKeys.VOICE_ROADS, true, L.t("Off gives just the direction: \"In 200 metres, turn left\", without the road or the places on the signs"))
        SToggle(prefs, L.t("Landmarks in directions"), PreferenceKeys.LANDMARK_DIRS, true, L.t("\"At the traffic lights, turn right\" in place of the distance when the turn is at the lights or a stop sign, on the turn card and in the voice"))
        SToggle(prefs, L.t("Smarter directions"), "smartvoice", true, L.t("Junction numbers and sign destinations, the next move when it comes straight after, and fewer early prompts on roads you drive a lot"))
    }
    SGroup(L.t("Voice and volume")) {
        SSlider(L.t("Chime volume"), prefs.i(PreferenceKeys.CHIME_VOL, 70).coerceIn(5, 100).toFloat(), 5f..100f, "%",
            sub = L.t("The beeps for speeding, limit changes and cameras, compared with the voice. Your head unit's volume, turned while it speaks, changes both"),
            reset = 70f) { prefs.put(PreferenceKeys.CHIME_VOL, it.toInt()); engine.testChime() }
        SSlider(L.t("Voice boost"), prefs.i(PreferenceKeys.VOICE_GAIN, 0).coerceIn(0, 18).toFloat(), 0f..18f, " dB",
            sub = L.t("Makes the spoken directions louder than the music. Very high settings can sound distorted, so turn it up a little at a time. It plays the voice like the chimes, so moving it up turns that switch on"),
            steps = 17, reset = 0f) {
            prefs.put(PreferenceKeys.VOICE_GAIN, it)
            if (it > 0) prefs.put(PreferenceKeys.VOICE_VIA_APP, true)
            engine.testVoice()
        }
        SItem(L.t("Voice and language"), L.t("Uses the system text-to-speech voice")) { SButton(L.t("Open")) { openSystemSettings(ctx, "com.android.settings.TTS_SETTINGS") } }
        SItem(L.t("Volume")) { SButton(L.t("Open")) { openSystemSettings(ctx, Settings.ACTION_SOUND_SETTINGS) } }
    }
    SGroup(L.t("Voice not working?")) {
        SChoice(L.t("Voice channel"), listOf("nav" to L.t("Navigation"), "media" to L.t("Media"), "notif" to L.t("Notification"), "alarm" to L.t("Alarm"), "ring" to L.t("Ringtone")), prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav"),
            L.t("If you hear the beeps but not the spoken directions, choose Media: some head units don't play the navigation channel. If the voice shares the music's volume, try Notification, Alarm or Ringtone (some units call one of these Broadcast)"), wrap = true, def = "nav") { prefs.put(PreferenceKeys.VOICE_CHANNEL, it) }
        if (android.os.Build.VERSION.SDK_INT >= 28 && !engine.isCar) SChoice(L.t("Voice comes out of"), listOf("auto" to L.t("Automatic"), "phone" to L.t("Phone speaker")), prefs.s(PreferenceKeys.VOICE_OUT, "auto"),
            L.t("Phone speaker keeps the directions and chimes on the phone while music plays over Bluetooth. Not for Android Auto, which uses the car's speakers"), def = "auto") { prefs.put(PreferenceKeys.VOICE_OUT, it) }
        SToggle(prefs, L.t("Pause the music for the voice"), PreferenceKeys.VOICE_PAUSES_MUSIC, false, L.t("Stops the music while the directions are spoken and carries on after, instead of just lowering it. For when lowering isn't enough: how far the music drops is up to your music app"))
        SToggle(prefs, L.t("Lower the music for alerts"), PreferenceKeys.ALERT_DUCK, true, L.t("Off plays the beeps and spoken alerts (such as speed cameras and speed limits) over your music without turning it down. Spoken directions still lower the music"))
        SToggle(prefs, L.t("Play the voice like the chimes"), PreferenceKeys.VOICE_VIA_APP, false, L.t("Turn on if the music is lowered for the beeps but not for the spoken directions: some head units only lower it for sound the app plays itself"))
    }
}


// ------------------------------------------------------------------ Places & trips

@Composable
private fun PlaceItem(label: String, p: Place?, onChange: () -> Unit, onClear: () -> Unit) {
    SItem(label, p?.let { it.name + (if (it.sub.isNotBlank()) ", " + it.sub else "") } ?: L.t("Not set")) {
        SButton(if (p != null) L.t("Change") else L.t("Set"), primary = true, onClick = onChange)
        if (p != null) SButton(L.t("Clear"), danger = true, onClick = onClear)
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
    SGroup(L.t("Saved places"), footer = L.t("Home and Work can also be set from the pills under the search bar, or the house or briefcase on the route options.")) {
        PlaceItem(L.t("Home"), remember(slotsRaw) { pl.slot("home") }, { settingSlot = "home" }) { pl.clearSlot("home") }
        PlaceItem(L.t("Work"), remember(slotsRaw) { pl.slot("work") }, { settingSlot = "work" }) { pl.clearSlot("work") }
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
            val folder = when (importInto) { "none" -> ""; "named" -> importFolder.trim(); else -> L.t("Google Maps") }
            Thread {
                val outcome = try {
                    val json = importContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val places = com.headunit.launcher.GoogleMapsImport.parse(json)
                    // (not starred, so 50 imported places don't fill the row next to Home and Work: GitHub #261)
                    if (places.isEmpty()) null else pl.importToPlaces(places, folder)
                } catch (_: Throwable) { null }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    importingGoogle = false
                    if (outcome == null) engine.toast(L.t("No saved places found in that file"), 3500)
                    else engine.toast(L.t("Imported {0} into Your places · already saved {1}", outcome.first, outcome.second), 5000)
                }
            }.start()
        }
    }
    SGroup(L.t("Your places"), footer = L.t("The starred ones show next to Home and Work under the search bar; tap a star to change it. All of them are in search and the Your places shortcut.")) {
        if (mine.isEmpty()) SNote(L.t("No places of your own yet."))
        @Composable
        fun placeRow(i: Int, lp: com.headunit.launcher.LabeledPlace, indent: Boolean) {
            val ind = if (indent) Modifier.padding(start = 18.dp) else Modifier
            Column(ind) {
                if (renaming == lp.label) {
                    var t by remember(lp.label) { mutableStateOf(lp.label) }
                    SItem(L.t("Rename {0}", lp.label)) {
                        SField(t, { t = it.take(com.headunit.launcher.PLACE_NAME_MAX) }, width = 220.dp)
                        SButton(L.t("Save"), primary = true) { pl.renameCustom(lp.label, t); renaming = null }
                    }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    // the star: shown next to Home and Work (yellow) or not (grey)
                    Icon(if (lp.pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (lp.pinned) L.t("Shown next to Home and Work") else L.t("Not shown next to Home and Work"),
                        tint = if (lp.pinned) Color(0xFFFFC928) else LocalVw.current.sub,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { pl.setPinned(lp.label, !lp.pinned) }.padding(8.dp))
                    Box(Modifier.weight(1f)) { SItem(lp.label, lp.place.name + if (lp.place.sub.isNotBlank()) ", " + lp.place.sub else "") {
                    if (i > 0) SButton("↑") { pl.moveCustom(lp.label, -1) }
                    SButton(L.t("Group")) { grouping = if (grouping == lp.label) null else lp.label }
                    SButton(L.t("Rename")) { renaming = lp.label }
                    SButton(L.t("Remove"), danger = true) { pl.removeCustom(lp.label) }
                } }
                }
                if (grouping == lp.label) {
                    var newName by remember(lp.label) { mutableStateOf("") }
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (g in groups) if (g != lp.group) SButton(g) { pl.setGroup(lp.label, g); grouping = null; openGroups = openGroups + g }
                        SField(newName, { newName = it.take(com.headunit.launcher.PLACE_NAME_MAX) }, placeholder = L.t("New group"), width = 180.dp)
                        if (newName.isNotBlank()) SButton(L.t("Add"), primary = true) { pl.setGroup(lp.label, newName); openGroups = openGroups + newName.trim(); grouping = null }
                        if (lp.group.isNotBlank()) SButton(L.t("No group")) { pl.setGroup(lp.label, ""); grouping = null }
                        SButton(L.t("Cancel")) { grouping = null }
                    }
                }
            }
        }
        // the groups first, each folding open; then the places in no group
        OnBasics { for (g in groups) {
            val inG = mine.withIndex().filter { it.value.group == g }
            val open = g in openGroups
            if (renamingGroup == g) {
                var t by remember(g) { mutableStateOf(g) }
                SItem(L.t("Rename {0}", g)) {
                    SField(t, { t = it.take(com.headunit.launcher.PLACE_NAME_MAX) }, width = 220.dp)
                    SButton(L.t("Save"), primary = true) { pl.renameGroup(g, t); if (open) openGroups = openGroups - g + t.trim(); renamingGroup = null }
                }
            } else SItem((if (open) "▾ " else "▸ ") + g, if (inG.size == 1) L.t("1 place") else L.t("{0} places", inG.size),
                onClick = { openGroups = if (open) openGroups - g else openGroups + g }) {
                SButton(L.t("Ungroup")) { pl.ungroup(g); openGroups = openGroups - g }
                SButton(L.t("Rename")) { renamingGroup = g }
            }
            if (open) for ((i, lp) in inG) placeRow(i, lp, true)
        }
        mine.forEachIndexed { i, lp -> if (lp.group.isBlank()) placeRow(i, lp, false) } }
        SItem(L.t("Add a place")) { SButton(L.t("Add"), primary = true) { adding = true } }
        SChoice(L.t("Import Google Maps into"), listOf("none" to L.t("Your places"), "google" to L.t("Google Maps folder"), "named" to L.t("A folder I name")), importInto) { importInto = it }
        if (importInto == "named") SItem(L.t("New group")) { SField(importFolder, { importFolder = it.take(com.headunit.launcher.PLACE_NAME_MAX) }, placeholder = L.t("New group"), width = 220.dp) }
        SItem(L.t("Import Google Maps"), L.t("Choose a Saved Places.json file from Google Takeout. The places go where you chose above")) {
            SButton(if (importingGoogle) L.t("Importing…") else L.t("Choose"), primary = true) {
                if (!importingGoogle) {
                    importingGoogle = true
                    try { googleMapsPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    catch (_: Exception) { importingGoogle = false; engine.toast(L.t("No saved places found in that file"), 3500) }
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
    var movingFav by remember { mutableStateOf<Place?>(null) }
    movingFav?.let { f -> ChangeAddressDialog(engine, f) { movingFav = null } }
    SGroup(L.t("Favourites")) {

        if (favs.size > 1) SItem(L.t("Sort favourites")) {
            SButton(L.t("A–Z"), primary = !favSortNearest) { favSortNearest = false; engine.prefs.put("favsortnearest", false) }
            SButton(L.t("Nearest"), primary = favSortNearest) { favSortNearest = true; engine.prefs.put("favsortnearest", true) }
        }
        if (favs.isEmpty()) SNote(L.t("No favourites yet. Tap the star on a destination to add one."))
        OnBasics { favs.forEach { f ->
            when {
                renamingFav == f -> {
                    var t by remember(f) { mutableStateOf(f.name) }
                    SItemStacked(L.t("Rename {0}", f.name)) {
                        SField(t, { t = it.take(40) }, width = 220.dp)
                        SButton(L.t("Save"), primary = true) { pl.renameFavourite(f, t); renamingFav = null }
                    }
                }
                slotFor == f -> SItemStacked(L.t("Make {0}…", f.name)) {
                    SButton(L.t("Home"), primary = true) { pl.setSlot("home", f); slotFor = null; engine.toast(L.t("{0} is now Home", f.name), 2500) }
                    SButton(L.t("Work"), primary = true) { pl.setSlot("work", f); slotFor = null; engine.toast(L.t("{0} is now Work", f.name), 2500) }
                    SButton(L.t("Cancel")) { slotFor = null }
                }
                else -> SItemStacked(f.name, f.sub) {
                    SButton(L.t("Rename")) { renamingFav = f }
                    SButton(L.t("Change address")) { movingFav = f }
                    SButton(L.t("Make Home / Work")) { slotFor = f }
                    SButton(L.t("Move to Your places")) { pl.moveFavouriteToPlaces(f); engine.toast(L.t("{0} moved to Your places", f.name), 2500) }
                    SButton(L.t("Remove"), danger = true) { pl.toggleFavourite(f) }
                }
            }
        } }
        // (favourites are best kept short, as they all show next to Home and Work: the rest can go to Your places in one go, GitHub #261)
        if (favs.size > 1) SItem(L.t("Move every favourite to Your places"), L.t("In a Favourites group there, so they leave the row next to Home and Work")) {
            SButton(L.t("Move all")) { val n = pl.moveAllFavouritesToPlaces(L.t("Favourites")); engine.toast(L.t("{0} moved to Your places", n), 2500) }
        }
        if (favs.size > 1) SItem(L.t("Remove every favourite")) { SButton(L.t("Remove all"), danger = true) { pl.clearFavourites() } }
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
    PeopleAndDatesSettings(engine)
    OnMore(L.t("Shortcuts under the search bar")) { ShortcutsGroup(engine) }
    SGroup(L.t("History"), footer = L.t("Swipe a place sideways on the Saved & recent list to take it off.")) {
        SItem(L.t("Recent destinations"), L.t("{0} recent, plus places remembered for searching without signal", pl.recents().size)) {
            SButton(L.t("Clear"), danger = true) { pl.clearHistory(); engine.habits.clear(); engine.toast(L.t("History cleared"), 2000) }
        }
    }
    OnMore(L.t("Trip log")) { TripsGroup(engine) }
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
    SGroup(L.t("Trip log")) {
        if (shown.isEmpty()) SNote(L.t("No trips yet. Every drive is recorded here when you park."))
        else SItem("${shown.size} trips", Geo.fmtDist(shown.sumOf { it.dist }, engine.imperial) + L.t(" in all")) { SButton(L.t("Clear"), danger = true) { engine.trips.clear(); shown = emptyList() } }
        shown.take(50).forEach { t ->
            val mins = ((t.end - t.start) / 60000L).toInt()
            SItem(
                fmt.format(java.util.Date(t.start)) + (if (t.to.isNotBlank()) " → ${t.to}" else ""),
                L.t("{0} · moving {1} · top {2} {3}", Geo.fmtDur(mins * 60.0), Geo.fmtDur(t.moving.toDouble()), Math.round(t.maxSpeed * k), unit),
            ) { Text(Geo.fmtDist(t.dist, engine.imperial), color = LocalVw.current.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            when (roads[t.start]) {
                1 -> Row(Modifier.padding(bottom = 6.dp)) { SButton(L.t("Save as my route"), primary = true) { uiScope.launch { naming = t to engine.tripRouteName(t) } } }
                2 -> Text(L.t("Saved") + " ✓", color = LocalVw.current.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
    }
}


/** Share your ETA and places sent from other apps (part of Places & trips). */
@Composable
private fun DefaultZoomSlider(prefs: Prefs) {
    val c = LocalVw.current
    val saved = (prefs.s(PreferenceKeys.DEFAULT_ZOOM, "-1").toFloatOrNull() ?: -1f).coerceIn(-2f, 2f)
    var v by remember(saved) { mutableStateOf(saved) }
    fun save(x: Float) = prefs.put(PreferenceKeys.DEFAULT_ZOOM, String.format(java.util.Locale.US, "%.2f", x))
    SRow(Modifier.padding(bottom = 6.dp)) {
        SItem(L.t("Default zoom"), L.t("When you're not on a route. Auto zoom still pulls out at speed and moves in at junctions, round your setting. Or zoom with + and − on the map and tap \"Make this my default\"")) {
            if (kotlin.math.abs(v + 1f) > 0.01f) SButton(L.t("Reset")) { v = -1f; save(-1f) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(L.t("Further out"), color = c.sub, fontSize = 13.sp)
            androidx.compose.material3.Slider(value = v, onValueChange = { v = (Math.round(it * 4f) / 4f) }, onValueChangeFinished = { save(v) },
                valueRange = -2f..2f, colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.tile), modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Text(L.t("Closer"), color = c.sub, fontSize = 13.sp)
        }
    }
}

/** Your own normal zoom when not on a route: a slider from further out to closer, and Reset. */
@Composable
private fun DefaultZoomRow(prefs: Prefs) {
    if (!elsewhere(L.t("Default zoom"))) DefaultZoomSlider(prefs)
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
    SGroup(L.t("Send places from your phone"), footer = L.t("Pair once: on the head unit, tap Pair a phone and type its code into Horizon Nav on your phone (in this same place). Then \"Send to car\" on the phone's route screen sends the place to the head unit, which starts it the next time it's on (within 12 hours). Places go through ntfy.sh, a free message relay, scrambled with your code so only your phone and car can read them.")) {
        when {
            code.isNotBlank() && role == "car" -> {
                SItem(L.t("This is the car"), L.t("Paired. Code {0}: type it on another phone to add it too", com.headunit.launcher.CarLink.pretty(code))) {
                    SButton(L.t("Unpair"), danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, ""); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                val qr = remember(code) { donateQr(com.headunit.launcher.CarLink.pretty(code), 300) }
                if (qr != null) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)) {
                        androidx.compose.foundation.Image(qr, L.t("The pairing code as a QR code"), Modifier.size(98.dp), filterQuality = androidx.compose.ui.graphics.FilterQuality.None)
                    }
                    Text(com.headunit.launcher.CarLink.pretty(code), color = LocalVw.current.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }
            code.isNotBlank() && role == "phone" -> SItem(L.t("This is your phone"), L.t("Paired with your car ({0}). \"Send to car\" is on the route screen, next to Save", com.headunit.launcher.CarLink.pretty(code))) {
                SButton(L.t("Unpair"), danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, "") }
            }
            else -> {
                SItem(L.t("On the head unit"), L.t("Makes a code to type on your phone")) {
                    SButton(L.t("Pair a phone"), primary = true) { prefs.put(PreferenceKeys.LINK_CODE, com.headunit.launcher.CarLink.newCode()); prefs.put(PreferenceKeys.LINK_ROLE, "car"); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                SItem(L.t("On your phone"), L.t("Type the code the head unit shows")) { SButton(L.t("Enter code")) { typing = true } }
                if (typing) SFieldItem(L.t("Car's code"), "", L.t("Like K7P-4QX-M2D"), placeholder = L.t("K7P-4QX-M2D")) { t ->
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
    SGroup(L.t("Share your ETA"), footer = L.t("The share button on the trip card texts your arrival time and a map link. On a head unit without a SIM it opens your messaging app instead.")) {
        val pickEta = rememberEtaContactPicker(prefs)
        SItem(L.t("Send it to"), prefs.s(PreferenceKeys.ETA_NAME, "").ifBlank { L.t("No one chosen yet") }) {
            SButton(if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isBlank()) L.t("Choose") else L.t("Change")) { pickEta() }
            if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isNotBlank()) SButton(L.t("Clear"), danger = true) { prefs.put(PreferenceKeys.ETA_NUMBER, ""); prefs.put(PreferenceKeys.ETA_NAME, "") }
        }
    }
    SGroup(L.t("Places from other apps"), footer = L.t("Share a place to Horizon Nav from Google Maps, WhatsApp, Contacts or a web page and it plans the route. To open Google Maps links here straight away, tap Open by default and add the links.")) {
        SItem(L.t("Google Maps links")) {
            SButton(L.t("Open by default")) {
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
    SGroup(L.t("Fuel prices"), footer = L.t("Live prices come from the government's Fuel Finder scheme. It's free: on gov.uk search \"Fuel Finder\", register as an information recipient with a GOV.UK One Login, then paste the client ID and secret here. Without them the fuel list still works, just without prices.")) {
        SChoice(L.t("Your fuel"), fuelKinds(), prefs.s(PreferenceKeys.FUEL_TYPE, "E10"), def = "E10") { prefs.put(PreferenceKeys.FUEL_TYPE, it) }
        // (electric: only ever when the trip needs a charge, so there's nothing to choose but on or off)
        if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") SToggle(prefs, L.t("Suggest a fuel stop on long trips"), PreferenceKeys.SMARTFUEL, true, (if (mi) L.t("Over about 95 miles") else L.t("Over about 150 km")) + L.t(", a charging point along the way with the shortest detour"))
        else {
            val when0 = if (!prefs.b(PreferenceKeys.SMARTFUEL, true)) "off" else if (prefs.b(PreferenceKeys.FUEL_ALWAYS, false)) "always" else "long"
            SChoice(L.t("Suggest a fuel stop"), listOf("off" to L.t("Off"), "long" to L.t("Long trips"), "always" to L.t("Always")), when0,
                if (when0 == "always") L.t("The best-value station along the way, on every route") else (if (mi) L.t("Over about 95 miles") else L.t("Over about 150 km")) + L.t(", the best-value station along the way"), def = "long") {
                prefs.put(PreferenceKeys.SMARTFUEL, it != "off"); prefs.put(PreferenceKeys.FUEL_ALWAYS, it == "always")
            }
        }
        // the brands you prefer, for a fuel card or a favourite chain (mronion212, #880)
        if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") != "EV") {
            FuelBrandsItem(prefs, engine.detectedCountry, engine.fuelSeen)
            if (prefs.s(PreferenceKeys.FUEL_BRANDS, "").isNotBlank()) SChoice(L.t("Your brands"), listOf("first" to L.t("Show these first"), "only" to L.t("Only these")),
                prefs.s(PreferenceKeys.FUEL_BRANDS_MODE, "first"), def = "first") { prefs.put(PreferenceKeys.FUEL_BRANDS_MODE, it) }
        }
        SFieldItem(L.t("Client ID"), prefs.s(PreferenceKeys.FFID, "")) { prefs.put(PreferenceKeys.FFID, it.trim()) }
        SFieldItem(L.t("Client secret"), prefs.s(PreferenceKeys.FFSECRET, ""), password = true) { prefs.put(PreferenceKeys.FFSECRET, it.trim()) }
        var st by remember { mutableStateOf(FuelFinder.status) }
        // (what's kept on the device, read off the main thread, when nothing has happened yet this session)
        LaunchedEffect(Unit) { if (st.isBlank()) st = withContext(Dispatchers.IO) { FuelFinder.savedStatus(ctx) } }
        var busy by remember { mutableStateOf(false) }
        SItem(L.t("Prices"), st.ifBlank { if (FuelFinder.configured(prefs)) L.t("Not downloaded yet") else L.t("Add your details first") }) {
            SButton(if (busy) L.t("Updating…") else L.t("Update now"), primary = true) {
                if (!busy && FuelFinder.configured(prefs)) {
                    busy = true; st = L.t("Downloading stations and prices (the first time takes a minute)…")
                    sc.launch {
                        try { withContext(Dispatchers.IO) { FuelFinder.refresh(ctx, prefs, force = true) } } catch (e: Exception) { }
                        st = FuelFinder.status; busy = false
                    }
                }
            }
        }
        SItem(L.t("Spotted a wrong price?")) { SButton(L.t("Report it")) { openSystemSettings(ctx, android.content.Intent.ACTION_VIEW, android.net.Uri.parse(FuelFinder.REPORT_URL)) } }
    }
    SGroup(L.t("Fuel prices outside the UK"), footer = L.t("France and Austria work by themselves, from their governments' own price services. Germany needs a free key from creativecommons.tankerkoenig.de (Tankerkönig). Australia (NSW and Tasmania) needs a free API key and secret from api.nsw.gov.au (Fuel API). Prices show in cents a litre, e.g. 189.9c. Elsewhere the fuel list still works, without prices.") + " " + L.t("Italy works by itself too, with the government's prices from each morning, updated once a day.")) {
        SFieldItem(L.t("Tankerkönig key (Germany)"), prefs.s(PreferenceKeys.TANKERKOENIG_KEY, ""), placeholder = L.t("Paste the key"), password = true) { prefs.put(PreferenceKeys.TANKERKOENIG_KEY, it.trim()) }
        SFieldItem(L.t("FuelCheck API key (Australia)"), prefs.s(PreferenceKeys.NSW_FUEL_KEY, ""), sub = L.t("New South Wales and Tasmania"), placeholder = L.t("Paste the API key"), password = true) { prefs.put(PreferenceKeys.NSW_FUEL_KEY, it.trim()) }
        SFieldItem(L.t("FuelCheck API secret"), prefs.s(PreferenceKeys.NSW_FUEL_SECRET, ""), placeholder = L.t("Paste the API secret"), password = true) { prefs.put(PreferenceKeys.NSW_FUEL_SECRET, it.trim()) }
    }
    if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") SGroup(L.t("Your electric car"), footer = L.t("With the efficiency and price filled in, each route shows roughly what it will cost to charge for. The efficiency and battery size also give the battery estimate on the trip card and the charging stop suggestions (set your battery level on the route options).")) {
        SToggle(prefs, L.t("Battery estimate on the trip card"), PreferenceKeys.EV_PCT_CARD, true, L.t("Roughly how much battery you'll arrive with, on the phone and Android Auto. It's worked out from your settings, not read from the car"))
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
        SFieldItem(L.t("Usable battery (kWh)"), prefs.s(PreferenceKeys.EV_BATTERY_KWH, ""), L.t("For the battery estimate and charging stops (60 if left blank)"), placeholder = L.t("e.g. 64"), number = true) { s -> prefs.put(PreferenceKeys.EV_BATTERY_KWH, s.filter { it.isDigit() || it == '.' }.take(5)) }
        // (in currencies where a kWh or a litre costs more than a few of the main unit, rupees or kroner say, the price is asked for
        // as it's normally written, in that currency: bijindas)
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        // (pence is how it's written in Britain; elsewhere it's euros or dollars, catman-hugo #954)
        val pence = cur.currencyCode in setOf("GBP", "GIP", "IMP", "JEP")
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        SFieldItem(if (!pence) L.t("Electricity price per kWh ({0})", sym) else L.t("Electricity price (pence per kWh)"), mainUnit(prefs.s(PreferenceKeys.EVPPK, ""), small && !pence, 2.0), placeholder = if (pence) L.t("e.g. 28") else if (small) examplePrice("0.28") else "", number = true) { s -> prefs.put(PreferenceKeys.EVPPK, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) }
        // (only with car data on and allowed, Settings > Android Auto: the battery level it learns from comes from there)
        if (prefs.b(PreferenceKeys.CAR_DATA, true) && carDataAllowed(ctx)) SToggle(prefs, L.t("Learn from your driving"), PreferenceKeys.EV_LEARN, true, L.t("Your car's battery use is learned from real driving, to improve the battery estimate. At the moment this only works with Android Auto, and only if your car supports car data and shares its battery level"))
    } else SGroup(L.t("Fuel cost on the route options"), footer = L.t("With both filled in, each route shows roughly what it will cost in fuel.")) {
        if (mi) SFieldItem(L.t("Fuel economy (miles per gallon)"), prefs.s(PreferenceKeys.FUELMPG, ""), placeholder = L.t("e.g. 45"), number = true) { s -> prefs.put(PreferenceKeys.FUELMPG, num(s).take(5)) }
        // litres per 100 km: 282.48 / UK miles per gallon
        else SFieldItem(L.t("Fuel use (litres per 100 km)"), prefs.s(PreferenceKeys.FUELMPG, "").toDoubleOrNull()?.takeIf { it > 0 }?.let { fmt1(282.481 / it) } ?: "", placeholder = L.t("e.g. 6.3"), number = true) { s ->
            prefs.put(PreferenceKeys.FUELMPG, num(s).toDoubleOrNull()?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.2f", 282.481 / it) } ?: "")
        }
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        // (pence is how it's written in Britain; elsewhere it's euros or dollars, catman-hugo #954)
        val pence = cur.currencyCode in setOf("GBP", "GIP", "IMP", "JEP")
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        // (each is no use without the other)
        OnBasics { SFieldItem(if (!pence) L.t("Fuel price per litre ({0})", sym) else L.t("Fuel price (pence per litre)"), mainUnit(prefs.s(PreferenceKeys.FUELPPL, ""), small && !pence, 10.0), placeholder = if (pence) L.t("e.g. 139.9") else if (small) examplePrice("1.899") else "", number = true) { s -> prefs.put(PreferenceKeys.FUELPPL, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) } }
    }
    OnMore(L.t("What your car has learned"), n = 0) { EvLearnedGroup(prefs, engine) }
    // (ZarulOfficial #316)
    SGroup(L.t("Live fuel cost")) {
        SToggle(prefs, L.t("Live fuel cost"), PreferenceKeys.LIVE_FUEL, false, L.t("What the trip has cost so far, from the distance you've really driven, under the trip card's figures, and the total when you arrive. Uses the economy and price above"))
    }
}


/** A price typed in cents before the box asked for euros, as it's asked for now ("189.9" to "1.899"); one already in euros (under [from]) as it is. */
internal fun mainUnit(raw: String, convert: Boolean, from: Double): String {
    val v = raw.trim().replace(',', '.').toDoubleOrNull() ?: return raw
    return if (!convert || v < from) raw else java.math.BigDecimal(v.toString()).movePointLeft(2).stripTrailingZeros().toPlainString()
}

/** An example price with the language's own decimal comma or point. */
private fun examplePrice(p: String): String = p.replace('.', java.text.DecimalFormatSymbols.getInstance(L.locale).decimalSeparator.let { if (it == ',') ',' else '.' })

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
    var state by remember { mutableStateOf(if (OfflinePlaces.installed(ctx)) L.t("Installed (%.1f MB)").format(OfflinePlaces.sizeMb(ctx)) else L.t("Not downloaded")) }
    var busy by remember { mutableStateOf(false) }
    SGroup(L.t("Place names"), footer = L.t("A small download of towns and villages in {0}, so you can search for them without signal even without the full pack.", where)) {
        SItem(L.t("Towns and villages"), state) {
            SButton(if (busy) L.t("Downloading…") else if (OfflinePlaces.installed(ctx)) L.t("Update") else L.t("Download"), primary = !OfflinePlaces.installed(ctx)) {
                if (!busy) {
                    busy = true; state = L.t("Downloading (needs signal)…")
                    sc.launch {
                        try {
                            val n = withContext(Dispatchers.IO) { OfflinePlaces.download(ctx, cc) }
                            state = L.t("Installed: {0} places", n); engine.toast(L.t("Offline places ready"), 3000)
                        } catch (e: Exception) { state = L.t("Failed: {0}", e.message) } finally { busy = false }
                    }
                }
            }
            if (OfflinePlaces.installed(ctx) && !busy) SButton(L.t("Remove"), danger = true) { OfflinePlaces.delete(ctx); state = L.t("Not downloaded") }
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
            L.t("Automatically scale UI"),
            if (autoScale) L.t("Uses screen size and shape (currently {0}%)", autoPercent) else L.t("Manual text and button size is enabled")
        ) {
            Switch(checked = autoScale, onChange = { enabled ->
                if (!enabled) prefs.put(PreferenceKeys.UI_SCALE, 100)
                prefs.put(PreferenceKeys.UI_AUTO_SCALE, enabled)
            })
        }
        SSlider(
            L.t("Text and button size"),
            (if (autoScale) autoPercent else prefs.i(PreferenceKeys.UI_SCALE, 100)).toFloat(),
            60f..140f, "%", sub = if (autoScale) L.t("Move the slider to switch to a manual size") else L.t("Adjust manually, or turn automatic scaling back on"), steps = 15, reset = 100f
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
        SToggle(prefs, L.t("Keep clear of the camera when sideways"), PreferenceKeys.KEEP_CAMERA, true, L.t("Turn off to let the buttons and cards use the edge where the camera is. It may cover part of one"))
        SToggle(prefs, L.t("Keep the screen on"), "keepon", true)
        SToggle(prefs, L.t("Keep the screen on without a route"), PreferenceKeys.KEEPON_NOROUTE, false, L.t("On a phone the screen stays on only while you navigate. Turn this on to keep it on while you just watch the map and traffic. Uses more battery"))
    }
}

/** Layout & buttons: where things sit, how big they are, which buttons show, and what else is on the screen while you drive. */
@Composable
private fun LayoutSection(prefs: Prefs, engine: NavEngine) {
    // (an upright screen keeps the cards across the top and bottom: only the speedometer's side does anything there, so the others
    // aren't offered)
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    val uiK = LocalDensity.current.density / (conf.densityDpi / 160f).coerceAtLeast(0.1f)
    val upright = com.headunit.launcher.ScreenFit.phoneNarrow(conf.screenWidthDp / uiK, conf.screenHeightDp / uiK)
    SGroup(L.t("Card positions"), if (upright) L.t("Turn card, trip card and speed position can be changed when the screen is sideways")
        else L.t("Where the turn card, trip card and speedometer sit on a wide screen (portrait screens keep the cards across the top and bottom)")) {
        if (!upright) {
        SChoice(L.t("Turn card"), listOf("auto" to L.t("By steering wheel"), "left" to L.t("Top left"), "right" to L.t("Top right")), prefs.s(PreferenceKeys.CARDS_SIDE, "auto"), def = "auto") { prefs.put(PreferenceKeys.CARDS_SIDE, it) }
        SChoice(L.t("Trip card"), listOf("auto" to L.t("Under the turn card"), "left" to L.t("Bottom left"), "centre" to L.t("Bottom centre"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.TRIP_POS, "auto"), def = "auto") { prefs.put(PreferenceKeys.TRIP_POS, it) }
        }
        SChoice(L.t("Speedometer"), listOf("auto" to L.t("Away from the cards"), "left" to L.t("Bottom left"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.SPEED_SIDE, "auto"), def = "auto") { prefs.put(PreferenceKeys.SPEED_SIDE, it) }
        if (!upright) SPictureChoice(L.t("Speed position"), L.t("On the side away from the cards, so it never covers them. Move it up if your hand covers it"),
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
        // (shown against this screen's own usual size, which is bigger on a head unit than on a phone: the usual one reads 100%)
        val usual = buttonSizeDefault(LocalContext.current)
        SSlider(L.t("Button size"), ButtonSize.shown(prefs.i(PreferenceKeys.MAIN_BUTTON_SIZE, usual), usual).toFloat(), ButtonSize.least(usual).toFloat()..150f, "%", sub = L.t("On-screen controls"), steps = (150 - ButtonSize.least(usual)) / 5 - 1, reset = 100f) { prefs.put(PreferenceKeys.MAIN_BUTTON_SIZE, ButtonSize.stored(it, usual)) }
        SSlider(L.t("Text size"), prefs.i(PreferenceKeys.MAIN_TEXT_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Independent text scaling"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_TEXT_SIZE, it) }
        SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.ROAD_NAME_SIZE, roadNameDefault(LocalContext.current)).toFloat(), 70f..200f, "%", sub = L.t("The name of the road you're on, under your arrow"), steps = 12, reset = roadNameDefault(LocalContext.current).toFloat()) { prefs.put(PreferenceKeys.ROAD_NAME_SIZE, it) }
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
        if (nameAt == "arrow") SChoice(L.t("Road name colour"), listOf("blue" to L.t("Blue"), "white" to L.t("White"), "signs" to L.t("Road signs")), prefs.s(PreferenceKeys.ROAD_NAME_LOOK, "blue"), def = "blue") { prefs.put(PreferenceKeys.ROAD_NAME_LOOK, it) }
        if (nameAt == "arrow") SToggle(prefs, L.t("Road name when driving without a route"), "cruise", true)
        if (nameAt != "off" && (nameAt == "bottom" || prefs.b("cruise", true))) SToggle(prefs, L.t("Heading next to the road name"), PreferenceKeys.CRUISE_HEADING, true, L.t("\"Heading E\" after the road. Off shows just the road"))
        if (nameAt != "off") SToggle(prefs, L.t("Town or district after the road name"), PreferenceKeys.ROAD_AREA, false, L.t("Shows where the street is, for streets that run through more than one town"))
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
                if (granted) Text(L.t("Allowed"), color = LocalVw.current.sub, fontSize = 14.sp) else SButton(L.t("Allow")) { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }
            }
        }
    }
}

// ------------------------------------------------------------------ Android Auto

@Composable
private fun AndroidAutoSection(prefs: Prefs) {
    val ctx = LocalContext.current
    // Android Auto only lists apps that weren't installed from Play when its own "Unknown sources" is on, and some phones hide them
    // anyway: the steps that get it showing, with shortcuts
    val gh = "com.google.android.projection.gearhead"
    val ghUri = android.net.Uri.parse("package:$gh")
    val hasAa = remember { try { ctx.packageManager.getPackageInfo(gh, 0); true } catch (e: Exception) { false } }
    val source = remember {
        try {
            val inst = if (android.os.Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
                else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName)
            when (inst) {
                "com.android.vending" -> L.t("Google Play (Android Auto lists it without any extra steps)")
                null -> L.t("Unknown (installed from a file): needs Unknown sources in Android Auto")
                ctx.packageName -> L.t("Horizon Nav's own updater: needs Unknown sources in Android Auto")
                else -> L.t("{0}: needs Unknown sources in Android Auto", inst)
            }
        } catch (e: Exception) { L.t("Unknown") }
    }
    SGroup(L.t("Setting it up"), footer = if (BuildConfig.STORE == "play") null else L.t("If Horizon Nav doesn't appear in Android Auto: 1. Open Android Auto's settings, tap the version number at the bottom about 10 times, then in the top-right menu open Developer settings and turn on Unknown sources. 2. Back in Android Auto's settings, open Customise launcher and make sure Horizon Nav is ticked. 3. Force stop Android Auto (App info below), unplug and plug back in. If it still doesn't show, your phone's Android Auto only lists apps installed by the Play Store: install the APK through an installer that sets Play as the source (for example \"adb install -i com.android.vending\", or an app like AAAD or Install with Options).")) {
        SItem(L.t("Installed by"), source)
        SItem(L.t("Android Auto settings"), if (hasAa) null else L.t("Android Auto isn't installed on this phone")) {
            if (hasAa) SButton(L.t("Open")) {
                val i = ctx.packageManager.getLaunchIntentForPackage(gh)
                try {
                    if (i != null) ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) else openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri)
                } catch (e: Exception) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri) }
            }
        }
        if (hasAa) SItem(L.t("Android Auto app info"), L.t("To force stop it after changing its settings")) {
            SButton(L.t("App info")) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ghUri) }
        }
        // the most asked question: Android Auto only lists apps from Google Play unless told otherwise
        if (hasAa && BuildConfig.STORE != "play") SItem(L.t("Not showing in Android Auto?"), L.t("1. In Android Auto's settings, tap Version repeatedly to unlock Developer settings, then turn on Unknown sources. ") +
            L.t("2. Force stop Android Auto (App info above) and reconnect. 3. If it still isn't listed, install Horizon Nav with the free AAEnabler app, which most people need. ") +
            L.t("Voice requests through Android Auto's own microphone may not reach apps from outside Google Play: use the app's search button instead.")) {
            SButton(L.t("AAEnabler")) {
                try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/malebuffy/AAEnabler")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("No browser on this device: search for AAEnabler on GitHub"), android.widget.Toast.LENGTH_LONG).show() }
            }
        }
    }
    OnMore(L.t("Buttons on the trip card")) { CarTripButtonsGroup(prefs) }
    SGroup {
        SChoice(L.t("Cool running"), listOf("off" to L.t("Off"), "auto" to L.t("Automatic"), "always" to L.t("Always")), prefs.s(PreferenceKeys.CAR_COOL, "off"),
            L.t("For phones that get hot: 30 frames a second, a flatter map, no rain or lamp effects. Automatic turns it on when the phone reports it's getting hot"), def = "off") { prefs.put(PreferenceKeys.CAR_COOL, it) }
        SChoice(L.t("Round screen"), listOf("auto" to L.t("Automatic"), "on" to L.t("On"), "off" to L.t("Off")), prefs.s(PreferenceKeys.CAR_ROUND, "auto"),
            L.t("Keeps the cards away from the edge of a round car screen, such as a Mini's"), def = "auto") { prefs.put(PreferenceKeys.CAR_ROUND, it) }
        SToggle(prefs, L.t("Search bar and places on the map"), PreferenceKeys.CAR_MAPUI, true, L.t("Off for a car with a rotary knob: the full map, with Search, Home and Work under Places (★)"))
        if (prefs.b(PreferenceKeys.CAR_MAPUI, true) && !prefs.b(PreferenceKeys.SEARCH_BUTTON, false)) SToggle(prefs, L.t("Small search button while driving"), PreferenceKeys.CAR_SEARCH_FOLD, true,
            L.t("With no route, the search folds away while you drive and comes back when you park"))
        if (prefs.b(PreferenceKeys.CAR_MAPUI, true)) SChoice(L.t("Hide them after"), listOf("30" to L.t("30 s"), "60" to L.t("1 min"), "120" to L.t("2 min"), "300" to L.t("5 min"), "0" to L.t("Never")),
            prefs.s(PreferenceKeys.CAR_MAPUI_HIDE, "0"), L.t("Comes back when you touch the screen"), def = "0") { prefs.put(PreferenceKeys.CAR_MAPUI_HIDE, it) }
        SToggle(prefs, L.t("Keep the Report button showing"), PreferenceKeys.CAR_REPORT_KEEP, true, L.t("On Android Auto, Report stays up when the other buttons fade. Needs a recent version of Android Auto"))
        SToggle(prefs, L.t("Sound button on the map"), PreferenceKeys.CAR_SOUND_BTN, true, if (com.headunit.launcher.BuildConfig.STORE == "play") null else L.t("Sound on, alerts only or muted, with one tap. During a route it's under Report"))
    }
    // Voice search from the car screen's microphone button listens through the app, which needs the microphone allowed. Android
    // only lets an app ask from its own screen (asking from the car screen is refused on newer Android), so it's asked here
    run {
        var micOk by remember { mutableStateOf(ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
        val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> micOk = granted }
        SGroup(L.t("Location")) {
            SToggle(prefs, L.t("Use the car's GPS"), PreferenceKeys.CAR_GPS, true, L.t("Off uses only the phone's GPS for your position and direction. Try off if the arrow turns sideways or lags behind"))
            SToggle(prefs, L.t("Altitude"), PreferenceKeys.CAR_ALTITUDE, false, L.t("Your height above sea level, above your speed"))
        }
        SGroup(L.t("Phone battery")) {
            SToggle(prefs, L.t("Phone battery on the car screen"), PreferenceKeys.CAR_PHONE_BATTERY, false, L.t("The phone's battery level beside the speedometer"))
            if (prefs.b(PreferenceKeys.CAR_PHONE_BATTERY, false)) {
                SToggle(prefs, L.t("Phone temperature"), PreferenceKeys.CAR_PHONE_TEMP, false, L.t("Beside the battery level. Amber when it's warm, red when it's hot"))
                SChoice(L.t("Phone battery position"), listOf("speed" to L.t("By the speed"), "tr" to L.t("Top right"), "br" to L.t("Bottom right"), "tl" to L.t("Top left")),
                    prefs.s(PreferenceKeys.CAR_BATTERY_AT, "speed"), def = "speed") { prefs.put(PreferenceKeys.CAR_BATTERY_AT, it) }
                SChoice(L.t("Phone battery size"), listOf("80" to L.t("Small"), "100" to L.t("Normal"), "140" to L.t("Large")),
                    prefs.i(PreferenceKeys.CAR_BATTERY_SIZE, 100).toString(), def = "100") { prefs.put(PreferenceKeys.CAR_BATTERY_SIZE, it.toInt()) }
            }
        }
        SGroup(L.t("Voice search on the car screen"), footer = L.t("With the microphone allowed, the microphone button on the car screen listens straight away. Without it, the button opens Android Auto's search screen, which has a microphone of its own.")) {
            SItem(L.t("Microphone"), if (micOk) L.t("Allowed") else L.t("Not allowed")) {
                if (!micOk) SButton(L.t("Allow"), primary = true) { askMic.launch(android.Manifest.permission.RECORD_AUDIO) }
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
    SGroup(L.t("Card positions on the car screen")) {
        // (the Horizon look only: on the Classic one it goes to the middle by itself)
        if (com.headunit.launcher.AppLook.dock) SToggle(prefs, L.t("Keep the arrow in the middle"), PreferenceKeys.CAR_ARROW_MIDDLE, false, L.t("In the middle of the screen, unless a card would cover it"))
        val mir = prefs.carCardsRight()
        SChoice(L.t("Turn card"), listOf("auto" to L.t("By steering wheel"), "left" to L.t("Top left"), "right" to L.t("Top right")), prefs.s(PreferenceKeys.CAR_CARDS_SIDE, "left"), def = "left") { prefs.put(PreferenceKeys.CAR_CARDS_SIDE, it) }
        SChoice(L.t("Trip card"), listOf("auto" to L.t("Under the turn card"), "centre" to L.t("Bottom centre"), "right" to L.t(if (mir) "Bottom left" else "Bottom right")), prefs.s(PreferenceKeys.CAR_TRIP_POS, "auto"), def = "auto") { prefs.put(PreferenceKeys.CAR_TRIP_POS, it) }
        // (Android Auto's split screen, the map in a tile beside another app: a bar along the bottom, or a narrow column, GitHub)
        SChoice(L.t("Trip card in split screen"), listOf("bar" to L.t("Bar along the bottom"), "column" to L.t("Column under the turn card")), prefs.s(PreferenceKeys.CAR_SPLIT_TRIP, "bar"), def = "bar") { prefs.put(PreferenceKeys.CAR_SPLIT_TRIP, it) }
        // (one choice for where the speedometer goes: it used to be two, "Speedometer" here for the bottom corner and "Speed
        // position on the car screen" further down, and the first did nothing unless the second was on Bottom)
        SChoice(L.t("Speedometer"), listOf("bl" to L.t("Bottom left"), "br" to L.t("Bottom right"), "middle" to L.t("Under the turn card"), "top" to L.t(if (mir) "Top left" else "Top right")), prefs.carSpeedSpot(mir),
            // (with Report under it, #886, or without)
            if (mir) null else L.t("Top right is in the corner itself, and makes way while Android Auto's buttons are showing there"), wrap = true) { prefs.setCarSpeedSpot(it) }
        SChoice(L.t("Speedometer style on the car screen"), listOf("app" to L.t("Same as the app"), "compact" to L.t("Compact")), prefs.s(PreferenceKeys.CAR_SPEED_STYLE, "app"),
            L.t("Compact is a small dark pill with the limit and your speed side by side"), def = "app") { prefs.put(PreferenceKeys.CAR_SPEED_STYLE, it) }
    }
    SGroup(L.t("Sizes on the car screen")) {
        // quick choices for the Overall size below (it shows none of them highlighted when set to something in between)
        // (Large and Extra large follow what fits this car's screen: fixed at 135% and 175% they were often more than fits and did nothing, #681)
        val carPresets = com.headunit.launcher.CarScalePolicy.presets(prefs.i(PreferenceKeys.CARSCALE_MAX, 0))
        val presetNames = listOf(L.t("Compact"), L.t("Standard"), L.t("Large"), L.t("Extra large"))
        SChoice(L.t("Car screen size"), carPresets.mapIndexed { i, v -> v.toString() to presetNames[i] }, prefs.i(PreferenceKeys.CARSCALE, 100).toString(),
            L.t("Quick choices for the overall size; the slider below sets any size")) { prefs.put(PreferenceKeys.CARSCALE, it.toInt()) }
        SSlider(L.t("Overall size on the car screen"), prefs.i(PreferenceKeys.CARSCALE, 100).toFloat(), 40f..300f, "%", sub = L.t("Base scale for the whole overlay") + (prefs.i(PreferenceKeys.CARSCALE_MAX, 0).takeIf { it in 40..299 }?.let { " · " + L.t("Up to {0}% fits this car's screen", it) } ?: ""), steps = 25, reset = 100f) { prefs.put(PreferenceKeys.CARSCALE, it) }
        SSlider(L.t("Speedometer and speed-limit sign size"), prefs.i(PreferenceKeys.CAR_SPEED_SIZE, 100).toFloat(), 40f..180f, "%", sub = L.t("Automatically shrinks further if the available screen area is too small"), reset = 100f) { prefs.put(PreferenceKeys.CAR_SPEED_SIZE, it) }
        SSlider(L.t("Speed-limit sign size"), prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).toFloat(), 80f..170f, "%", sub = L.t("The limit sign next to the speedometer, the upcoming limit and the limit pop-up"), reset = 100f) { prefs.put(PreferenceKeys.CAR_LIMIT_SIZE, it) }
        SToggle(prefs, L.t("Full turn card when the turn is far off"), PreferenceKeys.CAR_TURN_FULL_FAR, true, L.t("Off: one slim line while the turn is still far off, so more map shows"))
        run {
            SSlider(L.t("Card size"), prefs.i(PreferenceKeys.CAR_CARD_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Turn, trip and route cards"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.CAR_CARD_SIZE, it) }
            SSlider(L.t("Trip card size"), prefs.i(PreferenceKeys.CAR_TRIP_SIZE, prefs.i(PreferenceKeys.CAR_CARD_SIZE, 100)).toFloat(), 70f..150f, "%", sub = L.t("The arrival time's card on its own. Follows Card size until you change it"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.CAR_TRIP_SIZE, it) }
            SSlider(L.t("Turn arrow size"), prefs.i(PreferenceKeys.CAR_TURN_ARROW, 100).toFloat(), 80f..200f, "%", sub = L.t("The arrow on the turn card, on its own"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_ARROW, it); pinTurnCard(prefs) }
            SSlider(L.t("Turn card width"), prefs.i(PreferenceKeys.CAR_TURN_WIDTH, 100).toFloat(), 60f..130f, "%", sub = L.t("How far the turn card reaches across the map"), steps = 13, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_WIDTH, it); pinTurnCard(prefs) }
            SSlider(L.t("Turn card height"), prefs.i(PreferenceKeys.CAR_TURN_HEIGHT, 100).toFloat(), 70f..130f, "%", sub = L.t("The room above and below the writing"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.CAR_TURN_HEIGHT, it); pinTurnCard(prefs) }
            if (LocalMore.current?.rest != false) Text(L.t("Once you've set the turn card's own sizes, Overall size no longer changes it. Put them back to 100% to have it follow Overall size again"),
                color = LocalVw.current.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 6.dp))
            SSlider(L.t("Button size"), prefs.i(PreferenceKeys.CAR_BUTTON_SIZE, 100).toFloat(), 50f..150f, "%", sub = L.t("Round controls and tappable buttons"), steps = 19, reset = 100f) { prefs.put(PreferenceKeys.CAR_BUTTON_SIZE, it) }
            SSlider(L.t("Bar height"), prefs.i(PreferenceKeys.CAR_BAR_HEIGHT, 100).toFloat(), 70f..100f, "%", sub = L.t("The search bar at the top, slimmer to leave more map"), steps = 5, reset = 100f) { prefs.put(PreferenceKeys.CAR_BAR_HEIGHT, it) }
            SSlider(L.t("Text size"), prefs.i(PreferenceKeys.CAR_TEXT_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("Independent of card and button sizing"), steps = 25, reset = 100f) { prefs.put(PreferenceKeys.CAR_TEXT_SIZE, it) }
            SSlider(L.t("Navigation arrow size"), prefs.i(PreferenceKeys.CAR_ARROW_SIZE, 100).toFloat(), 30f..180f, "%", reset = 100f) { prefs.put(PreferenceKeys.CAR_ARROW_SIZE, it) }
            SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.CAR_ROAD_NAME_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("The name of the road you're on, under your arrow"), steps = 12, reset = 100f) { prefs.put(PreferenceKeys.CAR_ROAD_NAME_SIZE, it) }
            // (the places' own icons on the map, bigger than on the phone if you like: a car screen is further away, #889)
            val poiPhone = prefs.s(PreferenceKeys.POI_SIZE, "normal")
            SChoice(L.t("Place icon size"), listOf("small" to L.t("Small"), "normal" to L.t("Normal"), "large" to L.t("Large"), "largest" to L.t("Largest")),
                prefs.s(PreferenceKeys.CAR_POI_SIZE, poiPhone), def = poiPhone) { prefs.put(PreferenceKeys.CAR_POI_SIZE, it) }
            SChoice(L.t("Street names on the map"), listOf("all" to L.t("All"), "main" to L.t("Main roads only"), "off" to L.t("Off")), prefs.s(PreferenceKeys.CAR_STREET_NAMES, "all"), def = "all") { prefs.put(PreferenceKeys.CAR_STREET_NAMES, it) }
            SChoice(L.t("Road name colour"), listOf("blue" to L.t("Blue"), "white" to L.t("White"), "signs" to L.t("Road signs")), prefs.s(PreferenceKeys.ROAD_NAME_LOOK, "blue"), def = "blue") { prefs.put(PreferenceKeys.ROAD_NAME_LOOK, it) }
        }
    }
}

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
            if (prefs.s(PreferenceKeys.MAP_FPS, "auto") == "auto") if (com.headunit.launcher.DeviceClass.quick()) L.t("As many as this device can draw evenly, up to 60") else L.t("Starts at 30 and steps down when the head unit can't keep up, so the map moves evenly") else L.t("Lower is lighter on the head unit"), def = "auto") { prefs.put(PreferenceKeys.MAP_FPS, it) }
        // (the old "Light map" switch is now Settings > Map > Map detail)
        SToggle(prefs, L.t("Performance meter"), "perfmeter", false, L.t("A line at the top of the map: frames drawn, camera moves and pauses. Handy for finding what slows the map"))
    }
    SGroup(L.t("Demo")) {
        SToggle(prefs, L.t("Demo drive button"), "demo", false, L.t("Plays a route back so you can try the guidance while parked"))
    }
    SGroup(L.t("Diagnostics")) {
        SToggle(prefs, L.t("Show lane data diagnostics"), PreferenceKeys.HD_LANE_DIAGNOSTICS, false,
            L.t("Only shown in Demo mode; does not affect lane guidance."))
    }
}

// ------------------------------------------------------------------ Basics

/** The things most people look for first: the language and the units, and a way to the other pages they usually want. */
@Composable
private fun BasicsSection(prefs: Prefs, engine: NavEngine) {
    SGroup {
        SToggle(prefs, L.t("Show all settings"), PreferenceKeys.ALL_SETTINGS, false, L.t("Every page shows all of its settings straight away, instead of the basics with the rest under More settings"))
    }
    SGroup(L.t("Language")) {
        // (nearly fifty of them: folded up under the one in use)
        val langs = listOf("auto" to L.t("Phone's language")) + L.choices
        val lang = prefs.s(PreferenceKeys.APP_LANG, "auto")
        var pick by rememberSaveable { mutableStateOf(false) }
        SItem(L.t("Language"), (langs.firstOrNull { it.first == lang } ?: langs[0]).second, onClick = { pick = !pick }) {
            Icon(if (pick) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = LocalVw.current.sub)
        }
        if (pick) Column(Modifier.padding(bottom = 12.dp)) {
            SNote(L.t("The whole app: directions, screens and Android Auto. Phone's language uses English when the phone's isn't one of these"))
            WrappedChoices(langs, lang) { prefs.put(PreferenceKeys.APP_LANG, it); engine.setLanguage(it); pick = false }
        }
        // the voice in a language of its own (#672)
        val speak = prefs.s(PreferenceKeys.VOICE_LANG, "")
        val voices = listOf("" to L.t("Same as the app")) + L.voiceChoices
        var pickVoice by rememberSaveable { mutableStateOf(false) }
        SItem(L.t("Voice language"), (voices.firstOrNull { it.first == speak } ?: voices[0]).second, onClick = { pickVoice = !pickVoice }) {
            Icon(if (pickVoice) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = LocalVw.current.sub)
        }
        if (pickVoice) Column(Modifier.padding(bottom = 12.dp)) {
            SNote(L.t("Spoken directions and warnings. Your phone needs that voice installed"))
            WrappedChoices(voices, speak) { engine.setVoiceOwn(it); pickVoice = false }
        }
        // a language that isn't there yet: asked for on GitHub (an issue, filled in, sent from the browser)
        var langReq by remember { mutableStateOf(false) }
        SItem(L.t("Missing your language?"), L.t("Ask for it: the request goes to GitHub, where you can see when it's added")) {
            SButton(L.t("Request a language")) { langReq = true }
        }
        if (langReq) LanguageRequestDialog(engine) { langReq = false }
    }
    SGroup(L.t("Units")) {
        SChoice(L.t("Distance and speed"), listOf("mi" to L.t("Miles"), "yd" to L.t("Miles and yards"), "km" to L.t("Kilometres")), if (!engine.imperial) "km" else if (Geo.yards) "yd" else "mi") { prefs.put(PreferenceKeys.DISTANCE_UNIT, it) }
        SChoice(L.t("Clock"), listOf("auto" to L.t("Automatic"), "24" to "24-hour", "12" to "12-hour"), prefs.s(PreferenceKeys.CLOCK, "auto"),
            L.t("Automatic follows the phone's or head unit's own 12 / 24-hour setting"), def = "auto") { prefs.put(PreferenceKeys.CLOCK, it) }
        SChoice(L.t("Temperature"), listOf("C" to "°C", "F" to "°F"), if (isImperial(prefs)) "F" else "C") { prefs.put(PreferenceKeys.TEMPERATURE_UNIT, it) }
        SChoice(L.t("Driving side"), listOf("" to L.t("Automatic"), "rhd" to L.t("Right-hand drive"), "lhd" to L.t("Left-hand drive")), prefs.s(PreferenceKeys.DRIVE, ""),
            when (prefs.s(PreferenceKeys.DRIVE, "")) {
                "rhd" -> L.t("Driver on the right (UK): cards on the left, buttons on the right")
                "lhd" -> L.t("Driver on the left (US, Europe): the screen is mirrored, cards on the right")
                else -> L.t("Follows the country you're in") + (if (engine.mirrored) L.t(": left-hand drive, screen mirrored") else L.t(": right-hand drive"))
            }, def = "") { prefs.put(PreferenceKeys.DRIVE, it) }
    }
    SGroup(L.t("Jump to")) {
        SJump(L.t("Day and night"), 0, "Day and night")
        SJump(L.t("Sound & voice"), 8, sub = L.t("Spoken directions and volume"))
        SJump(L.t("Offline maps"), 12, sub = L.t("Maps, routes and town names with no signal"))
        SJump(L.t("Keys & accounts"), 16, sub = L.t("Map keys and search"))
        SJump(L.t("Android Auto"), 14, sub = L.t("Car-screen sizes and setting it up"))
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
    // Weather (shown in every edition, Plus included: the Met Office key is always your own)
    SGroup(L.t("Weather"), footer = L.t("Live weather (Settings > Weather) comes from Open-Meteo. In the UK, a free Met Office key is usually more accurate: datahub.metoffice.gov.uk, subscribe to Site-Specific Forecast (Global spot), then paste the API key. If the Met Office fails, Open-Meteo is used.").replace("Open-Meteo", com.headunit.launcher.Weather.source)) {
        SFieldItem(L.t("Met Office API key"), prefs.s(PreferenceKeys.METOFFICE_KEY, ""), L.t("Optional, UK. Free plan: 360 requests a day (the app asks every 10 minutes at most)"),
            placeholder = L.t("Paste a key")) { prefs.put(PreferenceKeys.METOFFICE_KEY, it.trim()) }
        if (prefs.s(PreferenceKeys.METOFFICE_KEY, "").isNotBlank()) {
            SItem(L.t("Test Met Office"), if (engine.fix == null) L.t("Waiting for your location") else L.t("Fetches the weather where you are now")) {
                SButton(L.t("Test"), primary = true) { engine.refreshWeather() }
            }
            val st = com.headunit.launcher.MetOffice.status
            if (st.isNotBlank()) SNote(st)
        }
    }
    // Horizon Maps on Play: the keys are the app's own (Plus) or not needed (the free OpenStreetMap version), so there's nothing to paste
    if (BuildConfig.STORE == "play" && !com.headunit.launcher.Plus.offered) return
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
    }
}

// ------------------------------------------------------------------ About & backup

@Composable
private fun AboutSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    var donating by remember { mutableStateOf(false) }
    if (donating) DonateDialog(LocalVw.current.dark) { donating = false }
    // (here so the crash report further down can open it too)
    var feedback by remember { mutableStateOf(false) }
    if (feedback) FeedbackDialog(engine) { feedback = false }
    SGroup(L.t("Feedback"), footer = L.t("Ideas and bug reports are very welcome, here or on GitHub and Reddit.")) {
        SItem(L.t("Feedback or a problem"), L.t("Sends a report with the app version, your unit and the last crash, so it's quick to fix")) { SButton(L.t("Report"), primary = true) { feedback = true } }
    }
    if (BuildConfig.STORE != "play") SGroup(L.t("Support Horizon Nav")) {
        SItem(L.t("Donate"), L.t("Free, no ads. Donations help keep it going (PayPal)")) { SButton(L.t("Donate"), primary = true) { donating = true } }
    }
    SGroup(L.t("Horizon Nav")) {
        SItem(L.t("Version"), BuildConfig.VERSION_NAME) { SButton(L.t("What's new")) { WhatsNewCard.reopen = true } }
        if (com.headunit.launcher.Updater.enabled) {
            SItem(L.t("Check for updates"), engine.updateStatus.ifBlank { null }) {
                val u = engine.appUpdate
                if (u != null && !engine.updateBusy) SButton(L.t("Update to {0}", u.version), primary = true) { engine.installAppUpdate() }
                else SButton(if (engine.updateBusy) L.t("Updating…") else L.t("Check now")) { engine.checkForUpdate(manual = true) }
            }
            SToggle(prefs, L.t("Look for updates by itself"), "updcheck", true, L.t("When the app opens and there's a connection (at most every half hour)"))
        }
        SItem(L.t("Setup"), L.t("Go through the first-run steps again: map key, home and work, offline maps, permissions")) { SButton(L.t("Run setup")) { prefs.put(PreferenceKeys.SETUP_DONE, false); prefs.put(PreferenceKeys.FORCESETUP, true) } }
        // (the sources of the map and of each downloaded area's search, with their credits and licences)
        var credits by remember { mutableStateOf(false) }
        SItem(L.t("Data and credits"), L.t("Where the map and offline search come from, and their licences"), onClick = { credits = true })
        if (credits) DataCreditsDialog(tomTom = engine.hasKey) { credits = false }
    }
    SGroup(L.t("Permissions"), footer = L.t("While a route is running, guidance carries on when you switch apps and a notification shows. Allow notifications so it can appear.")) {
        val hasLoc = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        SItem(L.t("Location"), if (hasLoc) L.t("Allowed") else L.t("Not allowed: navigation needs it")) {
            SButton(L.t("App permissions"), primary = !hasLoc) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg) }
        }
        SItem(L.t("Location services")) { SButton(L.t("Open")) { openSystemSettings(ctx, Settings.ACTION_LOCATION_SOURCE_SETTINGS) } }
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
            mainH.post { android.widget.Toast.makeText(ctx, if (ok) L.t("Backup saved") else L.t("Could not save the backup"), android.widget.Toast.LENGTH_SHORT).show() }
        }.start()
    }
    val restoreFrom: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) Thread {
            val msg = try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val (n, t) = com.headunit.launcher.Backup.restore(ctx, prefs, text)
                L.t("Restored {0} settings", n) + (if (t > 0) " · " + L.t("{0} GPX tracks", t) else "")
            } catch (e: Throwable) { L.t("That file is not a valid backup") }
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
                catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show() }
            }
            SButton(L.t("Restore")) {
                try { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
                catch (e: Exception) {
                    try { importer2.launch(android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(android.content.Intent.CATEGORY_OPENABLE)) }
                    catch (e2: Exception) { android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show() }
                }
            }
        }
        val autoDir = prefs.s(PreferenceKeys.AUTO_BACKUP_DIR, "")
        val lastAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT, "0").toLongOrNull() ?: 0L
        val failAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT + "fail", "0").toLongOrNull() ?: 0L
        SItem(L.t("Automatic backup"),
            if (autoDir.isBlank()) L.t("Once a day, to a folder you choose")
            else L.t("Once a day, to {0}", com.headunit.launcher.Backup.folderName(autoDir)) +
                (if (failAt > lastAt) " · " + L.t("the last one couldn't be saved: choose the folder again") else if (lastAt > 0) " · " + L.t("last {0}", com.headunit.launcher.Clock.format("EEE d MMM, ").format(java.util.Date(lastAt))) else "")) {
            if (autoDir.isBlank()) SButton(L.t("Choose folder")) {
                try { folderPicker.launch(null) } catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("This unit can't pick a folder"), android.widget.Toast.LENGTH_LONG).show() }
            } else {
                SButton(L.t("Change")) { try { folderPicker.launch(null) } catch (e: Exception) { } }
                SButton(L.t("Turn off"), danger = true) {
                    try { ctx.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(autoDir), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) { }
                    prefs.put(PreferenceKeys.AUTO_BACKUP_DIR, "")
                }
            }
        }
        if (autoDir.isNotBlank()) SChoice(L.t("Backup files"), listOf("one" to L.t("Replace the last one"), "week" to L.t("Keep the last 7")), prefs.s(PreferenceKeys.AUTO_BACKUP_KEEP, "one"),
            L.t("Replace the last one keeps a single file, overwritten each day. Keep the last 7 adds one a day and removes the oldest"), def = "one") { prefs.put(PreferenceKeys.AUTO_BACKUP_KEEP, it) }
    }
    val cf = java.io.File(ctx.filesDir, "lastcrash.txt")
    var rep by remember { mutableStateOf(if (cf.exists()) cf.readText() else "") }
    // a report from before the last update (older reports have no version line, or another version's): it may well be fixed already
    val oldRep = rep.isNotBlank() && !rep.startsWith("Horizon Nav ${BuildConfig.VERSION_NAME} ")
    if (rep.isNotBlank()) SGroup(L.t("Problem report"), footer = if (oldRep) L.t("This is from an older version of the app, before your last update, so it may already be fixed. Clear it, and send a photo if it comes back.") else L.t("The app closed unexpectedly last time. Send a photo of this so it can be fixed.")) {
        Text(rep.take(900), color = LocalVw.current.text, fontSize = 10.sp, modifier = Modifier.padding(vertical = 6.dp))
        // sent the same way as Feedback (the report includes this crash and the unit's details)
        SItem(L.t("This crash"), L.t("Sends it with your unit's details, the same as Feedback")) {
            SButton(L.t("Send report"), primary = true) { feedback = true }
            SButton(L.t("Clear")) { cf.delete(); rep = "" }
        }
    }
}

/** Readable name of a country code ("UK", "Norway"...). */
internal fun countryName(cc: String): String = when (cc.uppercase()) {
    "GB" -> "UK"; "US" -> "US"; "" -> ""
    else -> java.util.Locale("", cc).getDisplayCountry(java.util.Locale.UK).ifBlank { cc }
}

/** Search limited to the country you're in (followed as you travel) or anywhere. */
internal fun searchCountryOptions(engine: NavEngine): List<Pair<String, String>> {
    val here = engine.detectedCountry
    return listOf("auto" to (if (here.isNotBlank()) "${countryName(here)} only" else L.t("My country only")), "" to L.t("Anywhere"))
}

internal fun searchCountryValue(prefs: Prefs): String = if (prefs.s(PreferenceKeys.COUNTRY, "auto").isBlank()) "" else "auto"

/**
 * Feedback: say what happened in a line or two, then send it as a GitHub issue (the browser opens with it filled in) or copy it to
 * paste anywhere (Reddit, a message). Either way the app version, unit, main settings and the last crash go with it.
 */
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
                Text(L.t("A newer version ({0}) is available", nv.version), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(L.t("Please update first and see if the problem is still there before sending a report. It may already be fixed."), color = c.text, fontSize = 14.sp)
                if (engine.updateStatus.isNotBlank()) Text(engine.updateStatus, color = c.sub, fontSize = 13.sp)
                else Row { SButton(L.t("Update now"), primary = true) { if (engine.appUpdate == null) engine.appUpdate = nv; engine.installAppUpdate() } }
            } else if (!com.headunit.launcher.Updater.enabled) Text(
                L.t("Before sending, check Google Play for a newer version and see if the problem is still there."), color = c.sub, fontSize = 13.sp)
            Text(L.t("What happened, or what would you like? Where you were and what you tapped helps."), color = c.sub, fontSize = 14.sp)
            SField(note, { note = it.take(600) }, placeholder = L.t("e.g. Rerouted the wrong way near Southampton"), width = 516.dp, fill = true)
            Text(L.t("Sent with it: the app version, your head unit, the main settings, your downloaded areas and the last crash (no places or API keys)."), color = c.sub, fontSize = 13.sp)
            // (the buttons every pop-up has: the main one full width, the others under it)
            LookDialogButtons(if (newer != null) L.t("Send anyway") else L.t("Send on GitHub"), {
                    val title = note.lineSequence().firstOrNull()?.take(80)?.ifBlank { null } ?: L.t("Report from Horizon Nav {0}", com.headunit.launcher.BuildConfig.VERSION_NAME)
                    // a link has a length limit, so a very long report is cut down (Copy always has all of it)
                    val url = com.headunit.launcher.ReportLink.url(title, engine.feedbackReport(note))
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast(L.t("No browser on this unit: use Copy instead"), 3500) }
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
                Text(L.t("I can help check the wording"), color = c.text, fontSize = 15.sp)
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
                        append("App language: ").append(L.lang + if (L.us) "-US" else "").append("\n")
                        append("Horizon Nav ").append(BuildConfig.VERSION_NAME).append("\n")
                        append("_Sent from Settings › Sound & voice › Request a language_")
                    }
                    val title = "Language request: " + want
                    val url = com.headunit.launcher.ReportLink.url(title, body)
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast(L.t("No browser on this unit: use Copy instead"), 3500) }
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
                    FitText(name, c.text, 13f, Modifier.padding(horizontal = 8.dp, vertical = 6.dp), lines = 2, weight = FontWeight.SemiBold, center = false)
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
    if (elsewhere(L.t("Car type"))) return
    val c = LocalVw.current
    val cur = com.headunit.launcher.MapThemes.car(prefs)
    val colour = prefs.s(PreferenceKeys.CAR_COLOUR, "#F4F5F7")
    var plusAsk by remember { mutableStateOf(false) }
    if (plusAsk) PlusDialog { plusAsk = false }
    val names = mapOf("saloon" to L.t("Saloon"), "hatch" to L.t("Hatchback"), "estate" to L.t("Estate"), "suv" to L.t("SUV"), "pickup" to L.t("Pickup"), "van" to L.t("Van"), "sports" to L.t("Sports"),
        "supercar" to L.t("Supercar"), "roadster" to L.t("Convertible"), "city" to L.t("City car"), "offroad" to L.t("Off-roader"), "camper" to L.t("Camper van"), "taxi" to L.t("Taxi"), "lorry" to L.t("Lorry"), "moto" to L.t("Motorcycle"), "racer" to L.t("Racing car"))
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


/** GitHub edition: a small banner at the top of the Settings list about the Google Play version (tap: the invitation). */
/** Found open already since the app started, so the banner is there at once. */
private var playSeenOpen = false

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
            Text(L.t("Horizon Maps is on Google Play"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(L.t("Tap to try it"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
