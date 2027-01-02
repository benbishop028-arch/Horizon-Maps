package com.headunit.launcher.ui

import androidx.compose.material.icons.rounded.MusicNote
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.headunit.launcher.L

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CarCrash
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Satellite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.TripShare
import kotlinx.coroutines.delay
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.CloudDownload
import com.headunit.launcher.PreferenceKeys

private val Teal = GmGreen
/** The turn card's two colours (top, deeper) from Settings > Map look > Turn card colour; the lines under the card use the deeper one (#616). */
internal fun turnCardPair(engine: NavEngine): Pair<Color, Color> {
    val signs = if (engine.prefs.turnCardColour() == "signs")
        com.headunit.launcher.SignColours.card(engine.detectedCountry, engine.onMotorway == true) else null
    return when (engine.prefs.turnCardColour()) {
        "black" -> Color(0xFF0A0A0A) to Color(0xFF000000)
        "blue" -> Color(0xFF2F6BF6) to Color(0xFF2558D6)
        "grey" -> Color(0xFF373A40) to Color(0xFF26282C)
        "navy" -> Color(0xFF142864) to Color(0xFF0C1A44)
        "purple" -> Color(0xFF462870) to Color(0xFF2E1A4C)
        else -> if (signs != null) Color(signs.first) to Color(signs.second) else GmGreen to GmGreenDeep
    }
}

/** The deeper colour of the turn card, fading across with it, for the lines under it. */
@Composable
internal fun turnCardDeep(engine: NavEngine): Color =
    androidx.compose.animation.animateColorAsState(turnCardPair(engine).second, androidx.compose.animation.core.tween(900), label = "cardDeepExtras").value

private val TealDeep = GmGreenDeep

/**
 * The turn arrow's stem is drawn at the middle of its picture, so a plain right turn sits low and to the right: moved to look centred in
 * the Horizon's tile. Not when the junction's other roads are drawn too (they fill the picture), nor for the other shapes.
 */
private fun Modifier.centredArrow(maneuver: String, sides: List<Double>?): Modifier {
    val u = maneuver.uppercase()
    if (!sides.isNullOrEmpty() || u.startsWith("ARRIVE") || u.contains("ROUNDABOUT") || u.contains("UTURN") || u.contains("U_TURN") || u.startsWith("KEEP_") || u.contains("FORK")) return this
    val a = Math.toRadians(Geo.maneuverAngle(maneuver).toDouble())
    // (a sharp turn is drawn nearly in the middle already)
    val back = kotlin.math.abs(Geo.maneuverAngle(maneuver)) > 110f
    val dx = if (back) (if (a > 0.0) -0.75f else 0.75f) / 48f else (-9.0 * kotlin.math.sin(a) / 48.0).toFloat()
    val dy = if (back) -5.5f / 48f else (-10.0 * (1.0 - kotlin.math.cos(a)).coerceIn(0.0, 1.0) / 48.0).toFloat()
    return graphicsLayer { translationX = dx * size.width; translationY = dy * size.height }
}

/** The map screen. It looks the same whichever map colours are chosen; it takes the shared soft palette. */
@Composable
fun ImmersiveNav(engine: NavEngine, onSettings: () -> Unit) {
    val base = LocalVw.current
    // (solid by default: see-through panels made the writing harder to read over a busy map)
    val glass = engine.prefs.b(PreferenceKeys.GLASS, false)
    val v = remember(base, glass) { navVw(base).let { if (glass) glassVw(it) else it } }
    CompositionLocalProvider(LocalVw provides v) { FixedSides { Box(Modifier.fillMaxSize()) { MapScreen(engine, onSettings); WalkLayer(engine) } } }
}

// ------------------------------------------------------------------ small building blocks

/** True for buttons inside the grouped column on the right: they sit flat in its one panel instead of each floating on its own. */
private val LocalInRail = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
private fun ImmCircle(onClick: () -> Unit, size: Dp = 52.dp, active: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val c = LocalVw.current
    Box(
        // (Horizon: a rounded square, as the buttons in Mapbox's navigation demo)
        if (LocalInRail.current) Modifier.size(size).pressClick(onClick).padding(4.dp).clip(btnShape(c.rich, size - 8.dp)).background(if (active) c.accent else Color.Transparent)
        else Modifier.size(size).panel(6.dp, btnShape(c.rich, size), if (active) c.accent else c.surface).pressClick(onClick),
        contentAlignment = Alignment.Center, content = content,
    )
}

@Composable
private fun ImmIcon(icon: ImageVector, onClick: () -> Unit, active: Boolean = false, size: Dp = 52.dp, desc: String? = null, tint: Color? = null) {
    val c = LocalVw.current
    ImmCircle(onClick, size, active) {
        Icon(icon, desc, tint = if (active) Color.White else (if (c.rich) tint else null) ?: c.text, modifier = Modifier.size(size * (if (c.rich) 0.5f else 0.46f)))
    }
}

@Composable
/** [danger]: a red pill with white writing (End). */
internal fun ImmPill(text: String, onClick: () -> Unit, icon: ImageVector? = null, filled: Boolean = false, danger: Boolean = false) {
    val c = LocalVw.current
    val fg = if (filled || danger) Color.White else c.text
    Row(
        Modifier.height(48.dp).panel(6.dp, pillShape(c.rich, 48.dp), if (danger) (if (c.dock) DockRed else Color(0xFFD93025)) else if (filled) c.accent else c.surface)
            .pressClick(onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
        Text(text, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
internal fun ImmStat(value: String, label: String, color: Color, compact: Boolean = false, readable: Boolean = false) {
    val c = LocalVw.current
    Column {
        Text(value, color = color, fontSize = if (compact) 19.sp else 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text(label, color = c.sub, fontSize = if (readable) legible(if (compact) 11f else 12f) else if (compact) 11.sp else 12.sp, maxLines = 1, softWrap = false)
    }
}

private class TileSpec(val icon: ImageVector, val label: String, val tint: Color, val onClick: () -> Unit)

@Composable
private fun SheetHeading(text: String) {
    Text(text.uppercase(), color = LocalVw.current.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
}

// ------------------------------------------------------------------ the screen

/**
 * The alert popup (a camera, a limit, rain...) above the trip card, on the side away from the speed-limit sign. While it shows, its
 * height counts as covered screen, so the locator rises above it, and drops back when it goes.
 */
@Composable
private fun AlertPopup(engine: NavEngine, modifier: Modifier, narrow: Boolean, tripH: androidx.compose.ui.unit.Dp, screenH: androidx.compose.ui.unit.Dp, onGone: () -> Unit = {}) {
    val currentAlert = engine.alert
    val lastAlert = remember { mutableStateOf(currentAlert) }
    if (currentAlert != null) lastAlert.value = currentAlert
    var alertPx by remember { mutableStateOf(0) }
    val dens = LocalDensity.current
    LaunchedEffect(narrow, tripH, alertPx, screenH, currentAlert?.kind, currentAlert?.text) {
        if (currentAlert == null) { alertPx = 0; engine.popupCover = 0.0; delay(300); onGone(); return@LaunchedEffect }
        val popupHeight = with(dens) { (alertPx + 12.dp.roundToPx()).toDp() }
        val tripHeight = if (narrow) 0.dp else tripH
        engine.popupCover = if (screenH > 0.dp) ((popupHeight + tripHeight) / screenH).coerceIn(0f, 0.8f).toDouble() else 0.0
    }
    // (gone from the screen, say for the route choice: nothing is covered any more)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { engine.popupCover = 0.0 } }
    Box(modifier, contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = currentAlert != null,
            enter = fadeIn(tween(160)) + androidx.compose.animation.slideInVertically(tween(180)) { it / 3 },
            exit = fadeOut(tween(160)) + androidx.compose.animation.slideOutVertically(tween(180)) { it / 3 },
        ) {
            lastAlert.value?.let { a -> if (LocalVw.current.dock) DockAlertCard(engine, Modifier.widthIn(max = 460.dp).onSizeChanged { alertPx = it.height }) else AlertBanner(a, modifier = Modifier.onSizeChanged { alertPx = it.height }, onVote = { id, still -> engine.voteShared(id, still) }, dist = if (a.kind == "rail") engine.railDist?.let { Geo.fmtNear(it.toDouble(), engine.imperial) } ?: "" else "") }
        }
    }
}

@Composable
private fun MapScreen(engine: NavEngine, onSettings: () -> Unit) {
    val c = LocalVw.current
    val shareEta = rememberShareEta(engine)
    var q by rememberSaveable { mutableStateOf("") }
    var sheet by remember { mutableStateOf(false) }
    var quickReportOpen by remember { mutableStateOf(false) }
    // voice: "take me to…", "share my ETA", "avoid this road", "mute"… anything else is searched for
    val voice = rememberVoiceInput(L.t("Say a destination or a command")) { said ->
        // ("from home to the supermarket": a trip, before "home" is taken for "go home", #897)
        if (engine.tripSaid(said)) { q = said; engine.search(said, trips = true) }
        else when (val r = engine.handleVoice(said)) {
            null -> { q = said; if (!engine.openTyped(said)) engine.search(said, trips = true) }
            "share" -> shareEta()
            "" -> {}
            else -> if (r.startsWith("search:")) { val w = r.removePrefix("search:"); q = w; if (!engine.openTyped(w)) engine.search(w, trips = true) }
        }
    }
    val typingLocked by remember { derivedStateOf { (engine.fix?.speed ?: 0.0) > 3.0 && engine.prefs.b(PreferenceKeys.DRIVELOCK, false) } }
    val focus = remember { SearchGate() }
    var searchFocused by remember { mutableStateOf(false) }
    // (a touch on the bar that didn't lead into it, a swipe say, isn't asking for it: left standing, Android's own focus brought the
    // keyboard up over Home and Work later on, #800)
    LaunchedEffect(focus.asked, searchFocused) { if (focus.asked && !searchFocused) { kotlinx.coroutines.delay(1500); focus.asked = false } }
    // the search field has the keyboard: if it loses it just as results arrive while you're still typing, it's given back (#442)
    var focusLostAt by remember { mutableStateOf(0L) }
    // (you closed the search yourself: results still on their way don't bring the keyboard back)
    var searchLeft by remember { mutableStateOf(false) }
    // you're really in the search: tapped, or the keyboard is up. Android can give the bar the focus by itself (when the app opens, or
    // with a knob or keys, where it can't be taken away either), and that alone must not hide the main screen or hold on to Back
    var searchIn by remember { mutableStateOf(false) }
    LaunchedEffect(engine.results) {
        if (engine.results.isNotEmpty() && q.isNotEmpty() && !searchFocused && !searchLeft && !typingLocked && android.os.SystemClock.uptimeMillis() - focusLostAt < 1200L)
            focus.enter()
    }
    // (the words a list of places was asked for with stay in the box while it's open: emptied with it, and changing them closes it)
    var listFor by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(engine.nearbyFor) {
        if (engine.nearbyFor.isNotEmpty()) listFor = engine.nearbyFor
        else { if (listFor.isNotEmpty() && q == listFor) q = ""; listFor = "" }
    }
    LaunchedEffect(q) {
        if (engine.nearbyFor.isNotEmpty()) { if (q == engine.nearbyFor) return@LaunchedEffect; listFor = ""; engine.clearNearby(back = q.isEmpty()) }
        if (q.length >= 3 && engine.prefs.b(PreferenceKeys.SEARCH_AS_TYPE, true)) { delay(700); if (engine.nearbyFor != q) engine.search(q, typed = true, trips = true) } else if (q.isEmpty()) engine.results = emptyList()
    }
    // text shared from another app goes into the search box
    LaunchedEffect(engine.externalQuery) { engine.externalQuery?.let { q = it; engine.externalQuery = null } }
    BackHandler(enabled = sheet) { sheet = false }
    BackHandler(enabled = quickReportOpen) { quickReportOpen = false }
    val routing = engine.route != null && !engine.previewing
    val previewing = engine.previewing
    val simple by remember { derivedStateOf { engine.driving } }
    // Clean view has two states: Full (0) and Map only (2). Older saved Minimal (1) is migrated to Full.
    val savedCleanView = engine.prefs.i(PreferenceKeys.CLEAN_VIEW, 0)
    var cleanView by remember { mutableStateOf(if (savedCleanView == 2) 2 else 0) }
    LaunchedEffect(Unit) { if (savedCleanView != 0 && savedCleanView != 2) engine.prefs.put(PreferenceKeys.CLEAN_VIEW, 0) }
    val hudMin = routing && !previewing && cleanView == 2
    androidx.compose.runtime.SideEffect { if (engine.minimalHud != hudMin) engine.minimalHud = hudMin }
    val hudOff = routing && !previewing && cleanView == 2

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // portrait (or any narrow window): cards use the full width, the round buttons stack down the right-hand side,
        // and your speed and the re-centre button sit just above the trip card instead of beside it
        // (the rooms and their thresholds are in ScreenFit, shared with the car screen and checked against real screens)
        val narrow = com.headunit.launcher.ScreenFit.phoneNarrow(maxWidth.value, maxHeight.value)
        // how tall the window is in dp as Android reports it (not the app's own units): short, normal or tall decides how much the
        // upright layout shows (the trip sheet, the turn card, the map buttons)
        val heightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        val hClass = com.headunit.launcher.ScreenFit.heightClass(heightDp)
        // the trip sheet pulled up (also steps the turn card down to one line)
        var tripOpen by remember { mutableStateOf(false) }
        // Landscape (a phone held sideways, a head unit, a tablet): the cards are sized as a share of the width (about 30%, at least 90%
        // and at most 125% of the 380 dp they always were), so a big screen gets bigger cards and a phone's are a little smaller. The
        // width slider and the card size slider still work on top. On a short screen (under 640 dp tall) the trip card is slim, as the
        // upright sheet is, and the buttons are at the bottom right.
        val isPhone = remember { engine.onPhone() }
        // (only a phone's cards get smaller: a 7-inch head unit's stayed as they were, never below the old size)
        val landK = if (narrow) 1f else (0.30f * maxWidth.value / 380f).coerceIn(if (isPhone) 0.9f else 1f, 1.25f)
            // (a wide but low screen, 1280 x 480: no bigger than leaves the turn card, its lanes and a warning on the trip card room one above the other)
            .coerceAtMost((maxHeight.value / 520f).coerceAtLeast(0.9f))
        // (the cards' size with Turn and trip card size on top: held to what the height takes, as at 130% the trip card covered the turn card)
        val cardK = (engine.prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).coerceIn(70, 150) / 100f * landK).let { if (narrow) it else minOf(it, maxOf(maxHeight.value / 470f, 0.9f)) }
        // (short as a phone held sideways is, under 480 dp: under 640 took in most 7-inch head units, 1024 x 600, which have the room
        // for the full trip card and every notice)
        val slimLand = !narrow && com.headunit.launcher.ScreenFit.landscapeShort(heightDp)
        val landReach = !narrow && !previewing && isPhone && !c.dock && engine.prefs.b(PreferenceKeys.RAIL_REACH, false)
        val dens = androidx.compose.ui.platform.LocalDensity.current
        var tripPx by remember { mutableStateOf(0) }
        androidx.compose.runtime.SideEffect { engine.portraitLayout = narrow }
        // the trip card's and speedometer's widths, and the media bar's height (for fitting the media bar between them)
        var tripWPx by remember { mutableStateOf(0) }
        var speedWPx by remember { mutableStateOf(0) }
        var speedHPx by remember { mutableStateOf(0) }
        var mediaHPx by remember { mutableStateOf(0) }
        // where the speedometer starts (in pixels), so zoom only moves beside the panel when it would really touch it
        var speedTopPx by remember { mutableStateOf(-1) }
        // the map buttons' width down the speed's side (for the speed display set to Middle or Top, which sits just inside them)
        var buttonsWPx by remember { mutableStateOf(0) }
        // Settings > Screen & sizes > Speed position: bottom (as it always was), middle or top of the side away from the cards.
        // Top falls back to middle on narrow screens, where the turn card spans the top
        val speedPos = engine.prefs.s(PreferenceKeys.SPEED_POS, "bottom").let { if (it == "top" && narrow) "middle" else it }
            .let { if (!narrow && (engine.prefs.s(PreferenceKeys.SPEED_SIDE, "auto") != "auto") && ((engine.prefs.s(PreferenceKeys.SPEED_SIDE, "auto") == "left") != engine.layoutMirrored)) "bottom" else it }
        val tripH = with(dens) { tripPx.toDp() }
        val screenH = maxHeight
        val screenW = maxWidth
        // Other routes on a phone held upright (smikkelvriend): the routes come up as a panel along the bottom, the turn card goes
        // to one line, and the speed, Re-centre and trip card step aside, so the map between shows the routes clearly
        val altSheet = narrow && !previewing && engine.altListOpen && engine.route != null
        var altSheetPx by remember { mutableStateOf(0) }
        var stopsPx by remember { mutableStateOf(0) }
        // (a list of places under the turn card on an upright screen: how far down it reaches, 0 when there's none)
        var listBottomPx by remember { mutableStateOf(0f) }
        // (the buttons' and the speed's heights as last drawn: they may be hidden under that list, and must not come and go because of it)
        val lastRail = remember { intArrayOf(0, 0) }
        // (a wide but low screen with a list of places open: the list takes the trip card's room until it's closed)
        val listTight = slimLand || (c.dock && !narrow && maxHeight < 620.dp)
        // the same on a phone held sideways (a short, wide screen, fahadfadi): the routes panel stays beside the buttons but the
        // turn card goes to one line on the other side and the rest steps aside, so the panel no longer covers the turn card
        val shortWide = !narrow && maxHeight < 430.dp
        val altSide = shortWide && !previewing && engine.altListOpen && engine.route != null
        // either way: the map kept clear for the routes
        val altFocus = altSheet || altSide
        var altSideL by remember { mutableStateOf(0f) }
        var altSideR by remember { mutableStateOf(0f) }
        BackHandler(enabled = altFocus && !sheet) { engine.closeAlternatives() }
        // (the routes panel counts like the trip card, which steps aside for it: your arrow is kept clear of it)
        LaunchedEffect(narrow, tripPx, screenH, altSheet, altSheetPx, stopsPx, engine.stopsEditor) {
            val coverPx = if (altSheet) altSheetPx else if (c.dock && engine.stopsEditor) stopsPx else tripPx
            engine.bottomCover = if (narrow && coverPx > 0) (with(dens) { coverPx.toDp() } / screenH).coerceIn(0f, 0.6f).toDouble() else 0.0
            if (c.dock) engine.coverChanged()
        }
        // the routes are fitted into the map above the panel (again once the panel has its full height, as the routes fill it)
        LaunchedEffect(altSheet, altSheetPx, engine.liveAlts.size) {
            engine.altSheetCover = if (altSheet && altSheetPx > 0) (with(dens) { altSheetPx.toDp() } / screenH).toDouble().coerceIn(0.0, 0.6) else 0.0
            if (altSheet && altSheetPx > 0 && engine.liveAlts.isNotEmpty()) { delay(150); engine.refitAlternatives() }
        }
        // sideways: the routes are fitted into the map beside the panel (how much of the width it covers on each side)
        LaunchedEffect(altSide, altSideL, altSideR, engine.liveAlts.size) {
            engine.altSideCover = if (altSide && altSideL + altSideR > 0f) altSideL.toDouble() to altSideR.toDouble() else null
            if (altSide && altSideL + altSideR > 0f && engine.liveAlts.isNotEmpty()) { delay(150); engine.refitAlternatives() }
        }
        // left-hand drive: everything swaps sides (cards on the right, round buttons on the left). Settings > Screen and sizes >
        // Card positions can put the turn card (and with it the buttons, on the other side) on either side whatever you drive
        val mir = engine.layoutMirrored
        // where the trip card and speedometer go (Card positions): "left", "right" (or "centre" for the trip card), on a wide screen
        val tripAt = if (narrow) "" else engine.prefs.s(PreferenceKeys.TRIP_POS, "auto").let { if (it == "auto") (if (mir) "right" else "left") else it }
        val speedAt = engine.prefs.s(PreferenceKeys.SPEED_SIDE, "auto").let { if (it == "auto") (if (mir) "left" else "right") else it }
        // the speed on the cards' side can only be at the bottom (the turn card has the top)
        val speedOnCardSide = (speedAt == "left") != mir
        // Settings > sizes > map buttons: scales the button column on the right
        val usualButtons = buttonSizeDefault(androidx.compose.ui.platform.LocalContext.current)
        // (bigger than usual only as far as the older look's column of zoom, Report and the rest fits the screen's height)
        val mainButtonScale = (engine.prefs.i(PreferenceKeys.MAIN_BUTTON_SIZE, usualButtons).coerceIn(ButtonSize.MIN, ButtonSize.MAX) / 100f)
            .let { if (LocalVw.current.dock) it else it.coerceAtMost(maxOf(usualButtons / 100f, maxHeight.value / 262f)) }
        fun side(a: Alignment): Alignment = if (!mir) a else when (a) {
            Alignment.TopStart -> Alignment.TopEnd; Alignment.TopEnd -> Alignment.TopStart
            Alignment.CenterStart -> Alignment.CenterEnd; Alignment.CenterEnd -> Alignment.CenterStart
            Alignment.BottomStart -> Alignment.BottomEnd; Alignment.BottomEnd -> Alignment.BottomStart
            else -> a
        }
        // padding on the "outer" (screen edge) and "inner" sides, swapped when mirrored
        fun Modifier.sides(start: androidx.compose.ui.unit.Dp = 0.dp, end: androidx.compose.ui.unit.Dp = 0.dp, top: androidx.compose.ui.unit.Dp = 0.dp, bottom: androidx.compose.ui.unit.Dp = 0.dp) =
            if (mir) padding(start = end, end = start, top = top, bottom = bottom) else padding(start = start, end = end, top = top, bottom = bottom)
        // ---- top left: search while idle; the turn card and its companions while navigating
        // the panels' outlines (as parts of the screen) go to the camera, so your arrow is moved clear of whatever is beside it
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f); val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        fun report(i: Int, r: androidx.compose.ui.geometry.Rect) { engine.setPanel(i, r.left / boxW, r.top / boxH, r.right / boxW, r.bottom / boxH) }
        // making room (ScreenFit.needsRoom), as on Android Auto: on a landscape screen, when the turn card's column and the trip card
        // under it cover too much of the map, the turn card is drawn a size smaller and the services and car park cards are left
        // off. Kept until the screen or the card size changes, so it can't go back and forth as they shrink
        val mainCard0 = engine.prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).coerceIn(70, 150)
        var phoneTight by remember(boxW.toInt(), boxH.toInt(), mainCard0) { mutableStateOf(false) }
        // the "all locations" panel sits in the same corner and lets the map show through, so the search and its results step aside while it's open
        // Settings › Places & trips › Search as a button (GitHub #154): with no route, just a round search button in the corner, so
        // the map (and your arrow, in the middle of it) has the whole screen; tapping it brings the search bar and its buttons back.
        // They fold away again 20 seconds after you last searched, or when a route starts
        val searchBtn = engine.prefs.b(PreferenceKeys.SEARCH_BUTTON, false)
        var searchOpen by remember { mutableStateOf(false) }
        val searchBusy = q.isNotEmpty() || engine.results.isNotEmpty() || engine.nearbyKind != null || engine.phoneDest != null || engine.shownTrack != null
        // (no search bar or search button while you walk, as on a route: the walk's turn card takes the top of the screen)
        val compact = searchBtn && !routing && !previewing && engine.walk == null && !searchOpen && !searchBusy
        // the portrait layout with no route (Settings › Screen & sizes › New portrait layout): only the search bar at the top, with
        // Settings in it, and your places, music and notices in a sheet along the bottom, instead of a column of cards down from the
        // search bar and the buttons beside it (reports of a cluttered upright screen)
        val sheetMode = narrow && !routing && !previewing && !compact && (c.dock || engine.prefs.b(PreferenceKeys.PORTRAIT_SHEET, true))
        androidx.compose.runtime.SideEffect { if (engine.portraitSheetOn != sheetMode) engine.portraitSheetOn = sheetMode }
        // the portrait layout on a route (the same setting): the trip card is a sheet along the bottom, hazards are lines of the turn
        // card, warnings pop up under it, only sound and other routes stay on the map, and the speed sits bottom left
        val routeSheet = narrow && routing && (c.dock || engine.prefs.b(PreferenceKeys.PORTRAIT_SHEET, true))
        androidx.compose.runtime.SideEffect { if (engine.alertsUnderTurn != routeSheet) engine.alertsUnderTurn = routeSheet }
        // (out of the way while you search, look at a place, or browse places of a kind nearby)
        val walking = engine.walk != null
        // places found by a round button (Fuel, Food...): their list takes the bottom panel's place, with the map above showing where they are
        val nearbySheet = !walking && sheetMode && engine.nearbyKind != null && !engine.stopMode
        val homeSheetUp = !walking && sheetMode && q.isEmpty() && engine.results.isEmpty() && engine.here == null && engine.nearbyKind == null && engine.chain == null && !engine.chainBusy
        // Settings › Trip card › On an upright screen › Search bar at the bottom: the search is a bar just above the home sheet, within
        // reach, with its results above it and the keyboard under it. While a place's card, a list of places nearby or "all locations"
        // is up it goes back to the top, where those leave it.
        val searchAtBottom = sheetMode && !walking && engine.prefs.b(PreferenceKeys.SEARCH_BOTTOM, c.dock) && !hudOff && engine.here == null && engine.nearbyKind == null && engine.chain == null && !engine.chainBusy && engine.arrival == null
        // a wide screen with no route: the search bar on its own at the top with the weather under it, and your saved places along the
        // bottom (see PlaceChips). Tapping the bar, or its arrow, slides a panel out under it with the find buttons, the notices and
        // your recent places; moving the map, driving off or the arrow again puts it away. (In Classic a place sent from your
        // phone, or a trip to carry on with, opens it so it's seen; Horizon shows those whether it's open or not.)
        var landOpen by rememberSaveable { mutableStateOf(false) }
        val cruisingNow by remember { derivedStateOf { engine.cruising } }
        LaunchedEffect(engine.homeTucked, cruisingNow) { if (engine.homeTucked || cruisingNow) landOpen = false }
        // Horizon, on a wide screen (on an upright one they stay folded until you swipe up): the recent places are open to start with, fold away as you set off (or move the map), and open again about
        // five seconds after you've stopped. (Stopped is under 1 m/s and moving over 4, so a crawl doesn't open and shut it.)
        val atRest by remember { var rest = true; derivedStateOf { val v = engine.fix?.speed ?: 0.0; rest = if (v > 4.0) false else if (v < 1.0) true else rest; rest } }
        // (your arrow sits nearer the middle while they're folded away: ScreenFit.arrowShift)
        val folded = !narrow && !(landOpen && !engine.homeTucked && !cruisingNow) && q.isEmpty() && engine.results.isEmpty() && engine.nearbyKind == null && engine.here == null
        androidx.compose.runtime.SideEffect { engine.recentsFolded = folded }
        var dockFirst by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(c.dock, atRest, routing || previewing || engine.walk != null, narrow) {
            if (!c.dock || routing || previewing || engine.walk != null) return@LaunchedEffect
            if (!atRest) { landOpen = false; engine.homeSheetOpen = false; return@LaunchedEffect }
            if (!dockFirst) delay(5_000)
            dockFirst = false
            engine.homeTucked = false
            if (!narrow) landOpen = true
        }
        LaunchedEffect(engine.resume != null, engine.phoneDest) { if ((engine.resume != null || engine.phoneDest != null) && !engine.cruising) { if (!c.dock) landOpen = true } }
        // out of the search bar, back to the main screen: the back arrow in the bar, the Back button, a touch on the map with nothing
        // typed, or the keyboard closed (anything typed and its results stay then, so a long list can be read; Back clears them)
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        // (the keyboard closing only ends the typing: with Search as a button, your recent places stay until Back, a touch on the map or 20 s, #944)
        val leaveSearch = { searchLeft = true; searchIn = false; focus.asked = false; focusManager.clearFocus() }
        val exitSearch: () -> Unit = { q = ""; engine.results = emptyList(); leaveSearch(); searchOpen = false }
        BackHandler(enabled = searchIn || q.isNotEmpty() && engine.results.isNotEmpty() || searchBtn && searchOpen && !routing && !previewing) { exitSearch() }
        val typingUp = typingNow(searchIn) { leaveSearch() }
        val imeNow = WindowInsets.ime; val imeDens = LocalDensity.current
        if (searchFocused) {
            LaunchedEffect(imeNow, imeDens) {
                var seen = false
                androidx.compose.runtime.snapshotFlow { imeNow.getBottom(imeDens) > 0 }.collectLatest { up ->
                    // (a moment's grace: swapping one keyboard for another takes it away and brings it back)
                    if (up) { seen = true; searchIn = true; searchLeft = false } else if (seen) { delay(120); seen = false; leaveSearch() }
                }
            }
        }
        if (searchIn || searchOpen) {
            LaunchedEffect(Unit) {
                val was = engine.mapTouches
                androidx.compose.runtime.snapshotFlow { engine.mapTouches }.collect { if (it != was && q.isEmpty()) { leaveSearch(); searchOpen = false } }
            }
        }
        val searchBar: @Composable () -> Unit = {
            if (c.dock) {
                val open = (if (narrow) engine.homeSheetOpen else landOpen) && !engine.homeTucked && engine.arrival == null && engine.here == null && engine.nearbyKind == null
                ImmSearch(engine, q, { q = it }, typingLocked, focus, voice, dock = if (searchAtBottom) 2 else 1,
                    // (in the card along the bottom its handle, and a swipe, open and fold the recent places)
                    showFold = !searchAtBottom,
                    typing = searchIn, onEnter = { searchIn = true; searchLeft = false }, onExit = exitSearch, onDone = { leaveSearch() }, onFocus = { f -> searchFocused = f; if (!f) searchIn = false; if (!f) focusLostAt = android.os.SystemClock.uptimeMillis(); if (f && !narrow) { landOpen = true; engine.homeTucked = false } },
                    foldOpen = open, onFold = { engine.homeTucked = false; if (narrow) engine.homeSheetOpen = !open else landOpen = !open })
            } else
            ImmSearch(engine, q, { q = it }, typingLocked, focus, voice, showFold = !sheetMode,
                typing = searchIn, onEnter = { searchIn = true; searchLeft = false }, onExit = exitSearch, onDone = { leaveSearch() }, onFocus = { f -> searchFocused = f; if (!f) searchIn = false; if (!f) focusLostAt = android.os.SystemClock.uptimeMillis(); if (f && !narrow) { landOpen = true; engine.homeTucked = false } },
                foldOpen = if (narrow) null else landOpen && !engine.homeTucked,
                onFold = if (narrow) null else ({ if (landOpen && !engine.homeTucked) landOpen = false else { landOpen = true; engine.homeTucked = false } }))
        }
        LaunchedEffect(searchOpen, searchBusy, searchIn) { if (searchOpen && !searchBusy && !searchIn) { delay(20_000); searchOpen = false } }
        LaunchedEffect(routing) { if (routing) { searchOpen = false; engine.homeTucked = false } }
        // (opened with its button, the keyboard waits for a tap on the search bar: it covered the recent places straight away, #944. On a wide
        // screen they're in the panel under the bar)
        LaunchedEffect(searchOpen) { if (searchOpen && !narrow) { engine.homeTucked = false; landOpen = true } }
        // (Report on a remote or keyboard, #828)
        LaunchedEffect(engine.reportWanted) {
            if (engine.reportWanted == 0) return@LaunchedEffect
            engine.reportWanted = 0
            sheet = false; quickReportOpen = !quickReportOpen
        }
        LaunchedEffect(engine.searchWanted) {
            if (engine.searchWanted == 0) return@LaunchedEffect
            if (!routing && !typingLocked) { searchOpen = true; delay(500); focus.enter() }
            engine.searchWanted = 0   // (also when it couldn't open: it mustn't pop up later on)
        }
        // a phone held upright, on a route: the turn card takes the whole width and the map buttons go under it, instead of being
        // squeezed in beside it (the cards that come and go under the turn card still leave room for the buttons)
        var turnBottomPx by remember { mutableStateOf(0f) }
        var turnExtraMax by remember { mutableStateOf(3) }
        var boxTopPx by remember { mutableStateOf(0f) }
        var railHPx by remember { mutableStateOf(0) }
        // (only whether there is a turn card is read here: the turn itself changes every few metres, and reading it here redrew the whole
        // screen up to 4 times a second at motorway speed; the card below reads it in its own, much smaller part)
        val hasTurn by remember { derivedStateOf { engine.turn != null } }
        val railBelow = narrow && routing && !hudOff && hasTurn && !engine.itineraryOpen && engine.results.isEmpty() && turnBottomPx > 0f
        Box(Modifier.matchParentSize().onGloballyPositioned { boxTopPx = it.positionInRoot().y })
        // (HERE's credit: under everything else here, and kept clear of the cards, the speed and the media bar)
        val creditOff = remember { Array(2) { FloatArray(4) } }
        HereCredit(engine, beside = !narrow) { listOf(engine.panelAt(0), engine.panelAt(1), engine.panelAt(2), engine.signBox) + engine.choiceBoxes + creditOff }
        fun creditOff(i: Int, r: androidx.compose.ui.geometry.Rect) { val p = creditOff[i]; p[0] = r.left / boxW; p[1] = r.top / boxH; p[2] = r.right / boxW; p[3] = r.bottom / boxH }
        // Settings › sizes › Turn card width (ZarulOfficial #317): the card size slider scales what's in the cards, this how wide they are
        // (a wide screen with no route: the column with the search bar is a little wider than the turn card, so the bar has more room)
        val turnWK = engine.prefs.i(PreferenceKeys.TURN_WIDTH, 100).coerceIn(60, 130) / 100f
        val landColW = 380.dp * landK * turnWK + 36.dp
        // (the panels down the side are at least as wide as the turn and trip cards they open over: on a big screen those stuck out behind them)
        val sidePanelW = maxOf(420.dp, landColW - 32.dp, 392.dp * cardK)
        // (a phone held sideways that has arrived: the summary fills the screen, and lay over half the search bar)
        if (engine.chain == null && !engine.chainBusy && !(slimLand && engine.arrival != null)) Column(Modifier.align(if (routeSheet) Alignment.TopCenter else side(Alignment.TopStart)).padding(16.dp).then(if (compact) Modifier else if (narrow) Modifier.widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth(if (routeSheet) 1f else turnWK.coerceAtMost(1f)).sides(end = if (railBelow || c.dock) 0.dp else 52.dp * mainButtonScale + 10.dp) else Modifier.width(if (!routing && !previewing && !walking) landColW else 380.dp * landK * turnWK))
            .onGloballyPositioned { report(0, it.boundsInParent()) }
            // the turn list opens over the trip card below it
            // (also while choosing a route with a list of places open: the route panels along the bottom covered the list, Dixet #454)
            .zIndex(if (engine.itineraryOpen || (previewing && engine.nearbyKind != null)) 2f else 0f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // every block slides and fades in and out instead of popping, so the screen changes feel like one piece
            if (compact) CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * mainButtonScale, LocalDensity.current.fontScale)) {
                ImmIcon(Icons.Rounded.Search, { searchOpen = true }, desc = L.t("Search"))
            }
            AnimatedVisibility(!routing && !previewing && !compact && !walking, enter = fadeIn(tween(220)) + androidx.compose.animation.expandVertically(tween(260)), exit = fadeOut(tween(160)) + androidx.compose.animation.shrinkVertically(tween(220))) {
              if (c.dock) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val saved = !engine.isCar && engine.prefs.s(PreferenceKeys.SAVED_TRIP, "").isNotBlank()
                // Horizon: one card with the search bar, the find buttons (a wide screen) and the recent places; on an upright
                // screen that's all in the card along the bottom, unless the search bar is kept at the top
                if (!searchAtBottom) DockSearchCard(engine, q, searchBar, find = !narrow, open = (if (narrow) engine.homeSheetOpen else landOpen) && !engine.homeTucked && engine.arrival == null && engine.here == null && engine.nearbyKind == null,
                    cap = if (narrow) androidx.compose.ui.unit.Dp.Unspecified else (screenH - 110.dp).coerceAtLeast(200.dp),
                    maxH = ((if (narrow) screenH * 0.34f else screenH - 310.dp) - (if (engine.resume != null) 78.dp else 0.dp) - (if (engine.phoneDest != null) 78.dp else 0.dp) - (if (saved) 68.dp else 0.dp) - (if (engine.plannedTrips.isNotEmpty()) 72.dp else 0.dp) - (if (engine.resume == null && engine.prefs.s(PreferenceKeys.LAST_ROUTE, "").isNotBlank()) 68.dp else 0.dp)).coerceAtLeast(if (narrow || engine.resume == null && engine.phoneDest == null && !saved) 120.dp else 56.dp)) { q = "" }
                else if (q.isEmpty() && engine.results.isEmpty()) WeatherChip(engine)
                // (on its own, so it's seen whether the recent places are open or not)
                engine.phoneDest?.let { pd -> PhoneDestCard(engine, pd) }
                if (!engine.homeTucked) engine.shownTrack?.let { t -> TrackCard(engine, t) }
              } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!searchAtBottom) searchBar()
                // (moving the map tucks everything under the search bar away, apart from search results: [NavEngine.homeTucked])
                val tucked = engine.homeTucked
                // the weather where you are, small, just under the search bar (not while you search)
                if ((narrow || !landOpen) && !tucked && q.isEmpty() && engine.results.isEmpty() && engine.nearbyKind == null) WeatherChip(engine)
                if (!tucked && !sheetMode) engine.phoneDest?.let { pd -> PhoneDestCard(engine, pd) }
                // a GPX track you're looking at (Settings › Places & trips › GPX tracks › Show)
                if (!tucked) engine.shownTrack?.let { t -> TrackCard(engine, t) }
                val showResults = engine.results.isNotEmpty()
                // (fading in and out without growing: a list growing under the search field while you type moved things under the keyboard,
                // and the field could lose it, desko1973 #442)
                AnimatedVisibility(showResults && !searchAtBottom, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                    ImmResults(engine, q) { q = "" }
                }
                if (narrow && searchIn && typingUp && !searchAtBottom && !showResults && q.isBlank()) SearchRecents(engine, Modifier.panel(10.dp, Look.CardShape, c.surface).padding(vertical = 6.dp))
                AnimatedVisibility(engine.walk == null && !sheetMode && !showResults && q.isEmpty() && engine.nearbyKind == null && !tucked, enter = fadeIn(tween(220)) + androidx.compose.animation.expandVertically(tween(260)), exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
                    if (!narrow) {
                        // (a wide screen: the panel that slides out from under the search bar, see landOpen)
                        AnimatedVisibility(landOpen && !engine.cruising, enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(240)),
                            exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
                            val lc = LocalVw.current
                            val flat = remember(lc) { lc.copy(surface = lc.surface.copy(alpha = minOf(lc.surface.alpha, 0.985f))) }
                            // (kept above your places along the bottom: the bar and its gap above, the places row and its gaps below)
                            Column(Modifier.fillMaxWidth().panel(12.dp, Look.PanelShape, lc.surface).heightIn(max = (screenH - 196.dp).coerceAtLeast(160.dp))
                                .verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CompositionLocalProvider(LocalVw provides flat) {
                                    FindRow(engine)
                                    NoticeStack(Int.MAX_VALUE, { n -> L.t("{0} more", n) }, onMore = {},
                                        notices = listOf<@Composable () -> Unit>({ PlannedCard(engine) }, { SavedTripCard(engine) }, { ParkedCard(engine) }, { DepartureNudge(engine) }, { SheetGlance(engine) },
                                            { AppUpdateCard(engine) }, { if (engine.dataUpdates.isNotEmpty()) DataUpdateCard(engine) else PackAgeCard(engine) }))
                                    ImmQuick(engine, showSaved = true, listAlways = true, parked = false)
                                }
                            }
                        }
                    } else
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // your places (Home, Work...) always stay under the search bar; while you drive with no route, the suggestion and
                        // resume cards stay too and the rest folds away
                        val cruising = engine.cruising
                        ImmChips(engine, slim = !narrow) { focus.enter() }
                        if (slimLand) {
                            // A short landscape screen (a phone held sideways): Home, Work and your places, then the two most important notices
                            // and a line saying how many more there are; the recent places are behind "Recent places". Tapping either opens
                            // the column (it scrolls, as it does today) and moving the map or driving folds it again. "Show every notice" in
                            // Settings keeps them all showing.
                            var landOpen by rememberSaveable { mutableStateOf(false) }
                            LaunchedEffect(engine.homeTucked, cruising) { if (engine.homeTucked || cruising) landOpen = false }
                            val all = landOpen || engine.prefs.b(PreferenceKeys.SHEET_ALL_NOTICES, false)
                            if (!cruising) NoticeStack(if (all) Int.MAX_VALUE else 2, { n -> L.t("{0} more", n) }, onMore = { landOpen = true },
                                notices = listOf<@Composable () -> Unit>({ PlannedCard(engine) }, { SavedTripCard(engine) }, { ParkedCard(engine) }, { AppUpdateCard(engine) },
                                    { if (engine.dataUpdates.isNotEmpty()) DataUpdateCard(engine) else PackAgeCard(engine) }))
                            ImmQuick(engine, showSaved = !cruising && all, parked = false)
                            if (!cruising && !all) SheetMoreRow(Icons.Rounded.History, L.t("Recent places")) { landOpen = true }
                        } else {
                        AnimatedVisibility(!cruising, enter = fadeIn(tween(220)) + androidx.compose.animation.expandVertically(tween(260)), exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PlannedCard(engine)
                                SavedTripCard(engine)
                                AppUpdateCard(engine)
                                // newer map data first; the "it's getting old" reminder only when there's nothing newer to offer
                                if (engine.dataUpdates.isNotEmpty()) DataUpdateCard(engine) else PackAgeCard(engine)
                            }
                        }
                        // (your saved places are also in the row with Home and Work, so they're still a tap away once this folds, #143)
                        ImmQuick(engine, showSaved = !cruising)
                        }
                    }
                }
              }
            }
            if (routing && !hudOff) {
                if (engine.results.isNotEmpty()) ImmResults(engine, q) { q = "" }
                else {
                    // (the last turn is kept so the card can fade out showing it)
                    val lastTurn = remember { arrayOfNulls<com.headunit.launcher.TurnInfo>(1) }
                    AnimatedVisibility(hasTurn, enter = fadeIn(tween(240)) + androidx.compose.animation.slideInVertically(tween(300)) { -it / 4 }, exit = fadeOut(tween(160))) {
                        (engine.turn?.also { lastTurn[0] = it } ?: lastTurn[0])?.let { t ->
                            if (engine.itineraryOpen) {
                                val itineraryDensity = LocalDensity.current
                                val itineraryScale = engine.prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).coerceIn(70, 150) / 100f
                                CompositionLocalProvider(LocalDensity provides Density(itineraryDensity.density * itineraryScale, itineraryDensity.fontScale)) { ItineraryCard(engine) }
                            } else {
                                val turnDensity = LocalDensity.current
                                val cardSize = cardK * (if (phoneTight) com.headunit.launcher.ScreenFit.TIGHT_SCALE else 1f)
                                // (judged once laid out: the turn card's column, and the trip card under it, as a share of the screen)
                                LaunchedEffect(turnBottomPx, tripPx, narrow) {
                                    if (phoneTight || narrow || turnBottomPx <= 0f) return@LaunchedEffect
                                    delay(400)
                                    val p0 = engine.panelAt(0)
                                    val cover = (p0[2] - p0[0]) * ((p0[3] - p0[1]) + tripPx / boxH)
                                    if (com.headunit.launcher.ScreenFit.needsRoom(cover, narrow)) phoneTight = true
                                }
                                CompositionLocalProvider(LocalDensity provides Density(turnDensity.density * cardSize, turnDensity.fontScale)) {
                                    // the lines along its bottom (average speed check, services, parking...: they were cards of
                                    // their own under it), as many as keep it clear of the trip card at the bottom of the screen
                                    val freePx = boxTopPx + boxH - tripPx - with(dens) { 26.dp.toPx() } - turnBottomPx
                                    // (a line is given back only when there's room for what it took, as on Android Auto, Dotancom #324)
                                    val extraWhat = "${engine.parkingNear.size}|${engine.avgInfo != null}|${engine.lorryWarn != null}|${engine.servicesAhead.size}|${engine.advice != null}"
                                    val grownBottom = remember(extraWhat) { floatArrayOf(0f) }
                                    androidx.compose.runtime.SideEffect {
                                        val step = with(dens) { 48.dp.toPx() }
                                        if (turnBottomPx <= 0f) return@SideEffect
                                        val need = if (grownBottom[0] > turnBottomPx) grownBottom[0] - turnBottomPx + with(dens) { 8.dp.toPx() } else step
                                        if (freePx < 0f && turnExtraMax > 0) { grownBottom[0] = turnBottomPx; turnExtraMax -= 1 }
                                        else if (freePx > need && turnExtraMax < 3) turnExtraMax += 1
                                    }
                                    // (portrait on a route: one slim line while the turn is far off, about 2 km, and the full card as it
                                    // comes up, a little either side so it can't flicker, as on Android Auto)
                                    val slimHold = remember { booleanArrayOf(false) }
                                    // (Settings > Screen & sizes > Full turn card when the turn is far off: never slim, desko1973 #574)
                                    val fullFar = engine.prefs.b(PreferenceKeys.TURN_FULL_FAR, false)
                                    slimHold[0] = if (fullFar) false else if (t.dist > 2100.0) true else if (t.dist < 1900.0) false else slimHold[0]
                                    // (one under the other: inside the animated block they were drawn on top of each other, so a warning
                                    // "under" the turn card covered its top, the turn and the distance)
                                    Column {
                                    Column(Modifier.onGloballyPositioned { turnBottomPx = it.boundsInRoot().bottom }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (routeSheet && !altFocus) {
                                            val baseDensity = LocalDensity.current
                                            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density * 0.92f, baseDensity.fontScale)) {
                                                ImmTurnCard(engine, t, slim = (tripOpen && !c.dock) || hClass == com.headunit.launcher.ScreenFit.HeightClass.SHORT, footer = {
                                                    RouteHazardLines(engine)
                                                    if (!hudMin) TurnCardExtras(engine, turnExtraMax, advice = false, parking = false)
                                                })
                                            }
                                        } else {
                                            ImmTurnCard(engine, t, slim = altFocus || slimHold[0], footer = {
                                                // (a short landscape screen: one line under the card, unless services and weather are kept showing)
                                                if (c.dock && !altFocus) RouteHazardLines(engine)
                                                if (!altFocus && !hudMin) TurnCardExtras(engine, if (slimLand && !engine.prefs.b(PreferenceKeys.SHEET_CHIPS, false)) minOf(turnExtraMax, 1) else turnExtraMax, advice = true, parking = false)
                                            })
                                        }
                                        // In portrait, services and live alerts live in the bottom trip sheet, not over the map.
                                        if (!altFocus && !routeSheet && !hudMin && !phoneTight) ServicesCard(engine)
                                        // car parks remain in the portrait trip sheet; landscape keeps its existing card.
                                        if (!altFocus && !routeSheet && !hudMin && !phoneTight && !c.dock) ParkingCard(engine)
                                    }
                                    }
                                }
                            }
                        }
                    }
                    // (not while choosing a route on a phone: the map is kept clear for the routes)
                    if (!altFocus) Column(if (railBelow && !c.dock) Modifier.sides(end = 52.dp * mainButtonScale + 10.dp) else Modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // (the advice, a lorry's limit ahead, the average speed check, services and parking are lines of the
                        // turn card now)
                        // (the portrait route layout: the lanes are in the turn card's own strip, no separate picture under it)
                        if (!routeSheet && !hudMin) JunctionCloseup(engine)
                    }
                }
            }
            if (engine.nearbyKind != null && (!previewing || engine.stopMode) && !nearbySheet) Box(Modifier.onGloballyPositioned { val b = it.boundsInRoot().bottom - boxTopPx; if (b != listBottomPx) listBottomPx = b }) {
                androidx.compose.runtime.DisposableEffect(Unit) { onDispose { listBottomPx = 0f } }
                NearbyCard(engine, listRoom = if (!c.dock || !routing) null else ({
                    with(dens) { (boxH - (turnBottomPx - boxTopPx) - (if (listTight) 0 else tripPx)).toDp() } - (if (narrow) 170.dp else 190.dp)
                }))
            }
        }

        // (re-centre sits with zoom, as its third button, once you've panned or zoomed away; the pill at the bottom stays only
        // when zoom is folded away under More, so there's always a way back)
        val away = !altFocus && (!engine.following || engine.zoomedAway()) && engine.arrival == null
        var recentreWithZoom = false
        var recentreInRail = false
        // ---- right side: the map buttons grouped in one panel at the top, zoom under it, and Settings beside it
        // (the home sheet pulled up: the buttons make way, as the sheet covers most of the map then)
        val sheetOpenUp = homeSheetUp && engine.homeSheetOpen && !c.dock
        // Horizon: Sound, More and Report in one capsule (Map options, Settings and Report with no route), at the top on a wide
        // screen and just above the card at the bottom on an upright one, across from the speed. Report is always the last of them
        val dockSpeedLeft = when (engine.prefs.s(PreferenceKeys.SPEED_SIDE, "auto")) { "left" -> true; "right" -> false; else -> !mir }
        var dockMore by remember { mutableStateOf(false) }
        LaunchedEffect(dockMore, routing) { if (!routing) dockMore = false else if (dockMore) { delay(15_000L); dockMore = false } }
        BackHandler(enabled = dockMore) { dockMore = false }
        val setClean: (Int) -> Unit = { v ->
            cleanView = v
            engine.prefs.put(PreferenceKeys.CLEAN_VIEW, v)
            engine.toast(if (v == 0) L.t("Full view") else L.t("Map only"), 1500)
        }
        val dockTiles: () -> List<DockTile> = {
            dockRouteTiles(engine, { dockMore = false; tripOpen = false }, onOptions = { quickReportOpen = false; sheet = true }, onMapOnly = { setClean(2) }, onSettings = { sheet = false; onSettings() })
        }
        // (a place's card or a list along the bottom of an upright screen covers where they go)
        val dockCovered = c.dock && narrow && (engine.here != null || engine.chain != null || engine.chainBusy || engine.stopsEditor)
        // (nor where a list of places under the turn card reaches down to them, on a short upright screen or half a split one: they were drawn over its Add buttons)
        fun listOver(h: Int) = c.dock && narrow && listBottomPx > 0f && listBottomPx > boxH - tripPx - with(dens) { 14.dp.toPx() } - h
        val dockUp = c.dock && !previewing && !(narrow && (altSheet || engine.arrival != null)) && !dockCovered && !listOver(lastRail[0])
        if (dockUp) {
            val dflt = buttonSizeDefault(androidx.compose.ui.platform.LocalContext.current) / 100f
            val b = (dockButton(narrow, slimLand) / dflt * mainButtonScale).dp
            val hidden = engine.prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
            val reportOn = "report" !in hidden
            val doReport = { sheet = false; dockMore = false; quickReportOpen = !quickReportOpen }
            val alone = narrow && sheetMode && !walking
            val items = ArrayList<@Composable () -> Unit>()
            if (routing) {
                if ("sound" !in hidden) items.add { DockButton(soundIcon(engine.soundMode), L.t("Sound"), b, tint = if (engine.soundMode == 2) Bad else null) { engine.cycleSound() } }
                // (Map only: the trip card and its tiles are off the screen, so the way back takes More's place)
                if (hudOff) {
                    items.add { DockButton(Icons.Rounded.Layers, L.t("Map options"), b, active = sheet) { quickReportOpen = false; sheet = !sheet } }
                    items.add { DockButton(Icons.Rounded.VisibilityOff, L.t("Full view"), b, active = true) { setClean(0) } }
                } else items.add {
                    val on = if (narrow) tripOpen else dockMore
                    DockButton(Icons.Rounded.MoreHoriz, L.t("More"), b, active = on) { quickReportOpen = false; if (narrow) tripOpen = !tripOpen else dockMore = !dockMore }
                }
            } else {
                items.add { DockButton(Icons.Rounded.Layers, L.t("Map options"), b, active = sheet) { quickReportOpen = false; sheet = !sheet } }
                items.add { DockButton(Icons.Rounded.Settings, L.t("Settings"), b) { sheet = false; onSettings() } }
            }
            if (reportOn) items.add { DockReport(quickReportOpen, b, onClick = doReport) }
            // the demo drive's own buttons, in a second capsule above the dock (beside it only where there isn't the height)
            val demo = ArrayList<@Composable () -> Unit>()
            if (engine.simMode != 0) {
                demo.add { Box(Modifier.size(b).clip(CircleShape).background(c.accent).pressClick { engine.cycleSimSpeed() }, contentAlignment = Alignment.Center) { Text("${engine.simMode}×", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
                demo.add { DockButton(Icons.Rounded.SkipNext, L.t("Skip to the next turn"), b) { engine.skipTurn() } }
                demo.add { DockButton(Icons.Rounded.Stop, L.t("End demo"), b) { engine.stopSim() } }
            } else if (routing && !simple && engine.prefs.b(PreferenceKeys.DEMO, false)) demo.add { DockButton(Icons.Rounded.PlayArrow, L.t("Demo drive"), b, tint = Color(0xFF34C759)) { engine.cycleSim() } }
            val left = if (narrow && !walking) !dockSpeedLeft else mir
            val at = if (narrow && walking) (if (left) Alignment.CenterStart else Alignment.CenterEnd)
                else if (narrow) (if (left) Alignment.BottomStart else Alignment.BottomEnd) else side(Alignment.TopEnd)
            val stackH = (b + 10.dp) * (items.size + demo.size) + 42.dp
            // the compass, above all of them: on a wide screen at the top with the dock under it (beside the dock where there isn't the
            // height), on an upright one over zoom
            val compassOn = "compass" !in hidden
            val compassH = if (compassOn) b + 10.dp else 0.dp
            val downTo = if (hudOff || walking || speedTopPx <= 0) screenH else with(dens) { speedTopPx.toDp() }
            val compassTop = !narrow && compassOn && 16.dp + compassH + (b + 8.dp) * items.size + 16.dp <= downTo
            val dockTop = if (compassTop) 16.dp + compassH else 16.dp
            val stacked = demo.isNotEmpty() && if (narrow) walking || stackH <= with(dens) { (boxH - (turnBottomPx - boxTopPx).coerceAtLeast(0f) - tripPx).toDp() } - 20.dp
                else stackH + (dockTop - 16.dp) + 8.dp <= downTo
            val dockPlace = Modifier.align(at).padding(start = 16.dp, end = 16.dp, top = dockTop, bottom = if (narrow && !walking && tripPx > 0) tripH + 14.dp else 16.dp)
                .onGloballyPositioned { report(2, it.boundsInParent()); buttonsWPx = it.size.width; railHPx = it.size.height; lastRail[0] = it.size.height }
            if (stacked) Column(dockPlace, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                DockBar(items = demo)
                DockBar(items = items)
            } else Row(dockPlace,
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = if (narrow) Alignment.Bottom else Alignment.Top) {
                val main: @Composable () -> Unit = { if (alone) { if (reportOn) DockReport(quickReportOpen, b + 10.dp, alone = true, onClick = doReport) } else DockBar(items = items) }
                if (left) main()
                if (demo.isNotEmpty()) DockBar(items = demo)
                if (!left) main()
            }
            // zoom, on the map at the dock's side: above it on an upright screen; under it otherwise, or beside it where the speed leaves no
            // room. Left out only while something tall (More, a long turn card) needs its place; pinching always works
            val zoomW = if (alone) b + 10.dp else b + 16.dp
            val zoomHalf = b * 0.86f
            val zoomH = zoomHalf * 2 + 1.dp
            val railH = with(dens) { railHPx.toDp() }
            val under = !narrow && dockTop + railH + 10.dp + zoomH + 8.dp <= downTo
            val room = with(dens) { (boxH - (turnBottomPx - boxTopPx).coerceAtLeast(0f) - tripPx).toDp() }
            val fits = if (!narrow) under || !dockMore else walking || railH + compassH + zoomH + 34.dp <= room
            // (nor over a list of places dropped down under the turn card)
            if (narrow) {
                val listUp = engine.nearbyKind != null && !nearbySheet
                // (no route: re-centre sits between the compass and zoom, when there's the height for it)
                recentreInRail = !routing && !walking && railHPx > 0 && !listUp && railH + compassH + zoomH + b + 44.dp <= room
                if (railHPx > 0 && !listUp) DockCompassZoom(engine, routing, compassOn && (walking || railH + compassH + 24.dp <= room), fits, away && recentreInRail, b, zoomW, zoomHalf,
                    // (in the middle of the width the dock has, whichever side it's on)
                    (if (walking) Modifier.align(at).padding(start = 16.dp, end = 16.dp, bottom = railH + compassH + zoomH + 20.dp)
                    else Modifier.align(at).padding(start = 16.dp, end = 16.dp, bottom = (if (tripPx > 0) tripH + 14.dp else 16.dp) + (if (items.isEmpty() || alone && !reportOn) 0.dp else railH + 10.dp))).width(zoomW))
            } else {
                val beside = with(dens) { buttonsWPx.toDp() } + 26.dp
                if (compassOn && railHPx > 0 && (compassTop || !dockMore)) Box(if (compassTop) Modifier.align(at).padding(start = 16.dp, end = 16.dp, top = 16.dp).width(b + 16.dp) else Modifier.align(at).sides(end = beside, top = 16.dp),
                    contentAlignment = Alignment.Center) { DockCompass(engine, b) }
                if (railHPx > 0 && fits) DockZoomAuto(engine, routing, zoomW, zoomHalf,
                    if (under) Modifier.align(at).padding(start = 16.dp, end = 16.dp, top = dockTop + railH + 10.dp)
                    else Modifier.align(at).sides(end = beside, top = if (compassOn && !compassTop) 16.dp + compassH else 16.dp))
            }
        } else if (c.dock) androidx.compose.runtime.SideEffect { engine.setPanel(2, 0f, 0f, 0f, 0f); if (buttonsWPx != 0) buttonsWPx = 0; if (railHPx != 0) railHPx = 0 }
        if (engine.tripShareOpen) Box(Modifier.fillMaxSize().zIndex(30f)) { TripSharePanel(engine, portrait = narrow) }
        // (tapping anywhere else closes More)
        if (dockUp && !narrow && dockMore) Box(Modifier.fillMaxSize().zIndex(6f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { dockMore = false })
        AnimatedVisibility(dockUp && !narrow && dockMore, modifier = Modifier.align(side(Alignment.TopEnd)).zIndex(7f).sides(end = with(dens) { buttonsWPx.toDp() } + 28.dp, top = 16.dp),
            enter = fadeIn(tween(160)) + androidx.compose.animation.scaleIn(tween(200), initialScale = 0.94f), exit = fadeOut(tween(130))) {
            Box(Modifier.width(minOf(410.dp, screenW * 0.6f)).panel(12.dp, Look.PanelShape, c.surface).padding(12.dp)) { DockTiles(dockTiles()) }
        }
        if (c.dock) { } else if (!previewing && !sheetOpenUp) {
            val buttonBaseDensity = LocalDensity.current
            // just two buttons on the map: the compass and map options. 3D / 2D and sound are at the top of map options, voice and sound
            // are on the trip card while navigating, Settings is beside these when you're not (and in map options' header when you are)
            val railItems = ArrayList<@Composable () -> Unit>()
            // the ones that stay on the map when the rest are folded under More (upright screen): sound and map options
            val railPrimary = ArrayList<@Composable () -> Unit>()
            // (the portrait route layout: report is in the trip sheet; the compass and map options stay here. The compass had gone with
            // report but was never put in the sheet, so it, and its tap for North up, vanished on a route, ILDEMONICO #421)
            // Settings > Map buttons: which of these show (Map options always does, it's the way to everything else) (#335)
            val railHidden = engine.prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
            if ("compass" !in railHidden) railItems.add(@Composable { ImmCompass(engine) })
            if (!routeSheet) {
            // (#275: one-tap reports stay on the map itself, now as their own orange button above the speed: see ReportFab below)
            val mapOptionsIdle = @Composable { ImmIcon(Icons.Rounded.Layers, { quickReportOpen = false; sheet = !sheet }, active = sheet, desc = L.t("Map options")) }
            railItems.add(mapOptionsIdle); if (sheetMode || landReach) railPrimary.add(mapOptionsIdle)
            }
            // (the portrait route layout: map options stays, above sound)
            if (routeSheet) {
                val mapOptions = @Composable { ImmIcon(Icons.Rounded.Layers, { quickReportOpen = false; sheet = !sheet }, active = sheet, desc = L.t("Map options")) }
                railItems.add(mapOptions); railPrimary.add(mapOptions)
            }
            // navigating: sound in one big button with the others (voice, alerts only, mute), as in Google Maps. It used to be a small
            // button on the trip card, close to the others and hard to hit while driving (GitHub, magnazan)
            if (routing && "sound" !in railHidden) {
                val soundBtn = @Composable {
                    ImmCircle({ engine.cycleSound() }, 52.dp) {
                        Icon(soundIcon(engine.soundMode), L.t("Sound"), tint = if (engine.soundMode == 2) Bad else c.text, modifier = Modifier.size(24.dp))
                    }
                }
                railItems.add(soundBtn); railPrimary.add(soundBtn)
            }
            // navigating: other ways to go, any time (as in Google Maps): shown in grey on the map with how they compare, tap one to switch
            if (routing && "routes" !in railHidden) railItems.add(@Composable { ImmIcon(Icons.Rounded.AltRoute, { engine.findAlternatives() }, desc = L.t("Other routes")) })
            // Clean view (#358): one press switches directly between Full view and Map only.
            if (routing && !previewing && "clean" !in railHidden) railItems.add(@Composable {
                val label = if (cleanView == 0) L.t("Full view") else L.t("Map only")
                ImmIcon(if (cleanView == 0) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, {
                    cleanView = if (cleanView == 0) 2 else 0
                    engine.prefs.put(PreferenceKeys.CLEAN_VIEW, cleanView)
                    engine.toast(if (cleanView == 0) L.t("Full view") else L.t("Map only"), 1500)
                }, active = cleanView != 0, desc = label)
            })
            // the whole route on screen for a few seconds, then back to following you (off unless chosen in Settings > Map buttons)
            if (routing && !previewing && "overview" !in railHidden) railItems.add(@Composable { ImmIcon(Icons.Rounded.Route, { engine.overview() }, desc = L.t("Overview")) })
            // the demo drive: play to start it; while it plays, its speed (tap for 1x / 2x / 4x), skip to the next turn, and stop
            if (engine.simMode != 0) {
                railItems.add(@Composable {
                    ImmCircle({ engine.cycleSimSpeed() }, 52.dp, true) { Text("${engine.simMode}×", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                })
                railItems.add(@Composable { ImmIcon(Icons.Rounded.SkipNext, { engine.skipTurn() }, desc = L.t("Skip to the next turn")) })
                railItems.add(@Composable { ImmIcon(Icons.Rounded.Stop, { engine.stopSim() }, desc = L.t("End demo")) })
            } else if (!simple && engine.prefs.b(PreferenceKeys.DEMO, false)) railItems.add(@Composable { ImmIcon(Icons.Rounded.PlayArrow, { engine.cycleSim() }, desc = L.t("Demo drive"), tint = Color(0xFF34C759)) })
            // zoom: hidden while the map is following you on the move (it zooms itself); back as soon as you touch or zoom the map, or
            // whenever you're stopped. (A little hysteresis on the speed, so it doesn't flicker at walking pace.)
            // The upright screen, Settings › Screen › On an upright screen › Map buttons within reach: the buttons sit at the bottom right
            // above the speed, and unless the screen is tall the less used ones (and zoom) are folded under a More button: sound and map
            // options stay, and on a short screen only More does. It folds again by itself after a few seconds.
            // (also with no route, on the upright home screen: the same place, so they don't move when you set off; there they're only
            // folded on a short screen, where the compass, report and zoom go under More and map options stays. On a route a normal
            // screen folds all but sound and map options)
            // (a phone held sideways on a route, too: the same bottom-right place, with the speed beside them, and sound and map options
            // stay with the rest under More. Head units and tablets keep them at the top, where they're tapped from the dash)
            val railReach = (routeSheet || sheetMode || landReach) && engine.prefs.b(PreferenceKeys.RAIL_REACH, false)
            val railFolds = railReach && (landReach || hClass == com.headunit.launcher.ScreenFit.HeightClass.SHORT || (routeSheet && hClass != com.headunit.launcher.ScreenFit.HeightClass.TALL))
            var railMore by remember { mutableStateOf(false) }
            LaunchedEffect(railMore) { if (railMore) { delay(8_000L); railMore = false } }
            val railFolded = railFolds && !railMore
            val moreBtn = @Composable { ImmIcon(if (railMore) Icons.Rounded.Close else Icons.Rounded.MoreHoriz, { railMore = !railMore }, active = railMore, desc = L.t("More")) }
            val shownRail: List<@Composable () -> Unit> = when {
                !railFolds -> railItems
                railMore -> railItems + moreBtn
                hClass == com.headunit.launcher.ScreenFit.HeightClass.SHORT && narrow -> listOf(moreBtn)
                else -> railPrimary + moreBtn
            }
            // (worked out apart: the speed read here itself had the whole screen gone through again with every GPS position)
            val stopped by remember { var was = true; derivedStateOf { val v = engine.fix?.speed ?: 0.0; was = if (v > 3.0) false else if (v < 1.0) true else was; was } }
            val showZoom = (stopped || !engine.following || away || kotlin.math.abs(engine.zoomOffset) > 0.01) && !railFolded
            recentreWithZoom = !railFolded
            val showSettings = !routing && !sheetMode
            val unit = 52.dp * mainButtonScale
            // the top of the speedometer (measured; a fair guess until it has been laid out)
            // (only in the way at the bottom: in the middle or at the top it sits beside the buttons instead)
            val speedTop = if (speedPos != "bottom" || landReach) maxHeight else if (speedTopPx >= 0) with(dens) { speedTopPx.toDp() } else maxHeight - 190.dp
            // landscape: Settings sits to the left of the panel (to the right when mirrored) so the panel starts at the very top, with
            // zoom straight under it. Portrait: Settings above the panel, as there's no room beside it next to the search bar.
            val settingsAbove = narrow && showSettings
            val top = 16.dp * mainButtonScale + (if (settingsAbove) unit + 10.dp * mainButtonScale else 0.dp)
            // (with zoom hidden there's nothing to fit under the panel)
            // (the report button sits under zoom, so it's counted with it)
            val reportOn = "report" !in railHidden
            // (room for re-centre counted always, so zoom doesn't jump about as it comes and goes)
            val zoomH = ((3 * 52 + (if (c.rich) 20 else 2)).dp + (if (reportOn) (54 + 10).dp else 0.dp)) * mainButtonScale
            // zoom goes under the panel unless that would touch the speedometer; then it moves beside the panel, and on a really short
            // screen the panel splits into two columns rather than run into the speedometer
            val railH = unit * shownRail.size
            val zoomUnder = narrow || top + railH + 10.dp * mainButtonScale + zoomH + 8.dp <= speedTop
            val perCol = ((speedTop - top - 8.dp) / unit).toInt().coerceAtLeast(3)
            val chunks = if (narrow || shownRail.size <= perCol) listOf(shownRail.toList()) else shownRail.chunked(perCol)
            CompositionLocalProvider(LocalDensity provides Density(buttonBaseDensity.density * mainButtonScale, buttonBaseDensity.fontScale)) {
                val rail: @Composable (List<@Composable () -> Unit>) -> Unit = { part ->
                    // (Horizon: each button its own rounded square, stacked with a gap, as in Mapbox's navigation demo)
                    if (c.rich) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) { for (item in part) item() }
                    else Column(Modifier.panel(6.dp, RoundedCornerShape(26.dp), c.surface), horizontalAlignment = Alignment.CenterHorizontally) {
                        CompositionLocalProvider(LocalInRail provides true) { for (item in part) item() }
                    }
                }
                // zoom, and under it the report button (#275: apart from the others, as in Google Maps; Settings > Map buttons >
                // Report hides it). The report button stays when zoom hides itself on the move.
                val zoom: @Composable () -> Unit = { Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedVisibility(showZoom, enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(220)), exit = fadeOut(tween(250)) + androidx.compose.animation.shrinkVertically(tween(260))) {
                        // (Horizon: each its own rounded square with a gap, as the buttons in Mapbox's navigation demo)
                        if (c.rich) Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            ImmIcon(Icons.Rounded.Add, { engine.zoom(1.0) }, desc = L.t("Zoom in"))
                            ImmIcon(Icons.Rounded.Remove, { engine.zoom(-1.0) }, desc = L.t("Zoom out"))
                            if (away) ImmIcon(Icons.Rounded.MyLocation, { engine.recenter(byUser = true) }, desc = L.t("Re-centre"), tint = c.accent)
                        } else Column(Modifier.panel(6.dp, RoundedCornerShape(26.dp), c.surface), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(52.dp).pressClick { engine.zoom(1.0) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, L.t("Zoom in"), tint = c.text, modifier = Modifier.size(26.dp)) }
                            Box(Modifier.width(26.dp).height(1.dp).background(c.line))
                            Box(Modifier.size(52.dp).pressClick { engine.zoom(-1.0) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Remove, L.t("Zoom out"), tint = c.text, modifier = Modifier.size(26.dp)) }
                            if (away) {
                                Box(Modifier.width(26.dp).height(1.dp).background(c.line))
                                Box(Modifier.size(52.dp).pressClick { engine.recenter(byUser = true) }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MyLocation, L.t("Re-centre"), tint = c.accent, modifier = Modifier.size(25.dp))
                                }
                            }
                        }
                    }
                    if (reportOn) ReportFab(quickReportOpen, 54.dp) { sheet = false; quickReportOpen = !quickReportOpen }
                } }
                val settings: @Composable () -> Unit = { if (showSettings) ImmIcon(Icons.Rounded.Settings, { sheet = false; onSettings() }, desc = L.t("Settings")) }
                // the panel against the screen edge with zoom under it (or beside it), in as many columns as it needs
                val panelAndZoom: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        val parts = if (mir) chunks else chunks.asReversed()
                        if (!zoomUnder && !mir) zoom()
                        for ((i, part) in parts.withIndex()) {
                            // zoom goes under the column that's against the screen edge
                            val edge = if (mir) i == 0 else i == parts.size - 1
                            if (edge && zoomUnder) Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { rail(part); zoom() }
                            else rail(part)
                        }
                        if (!zoomUnder && mir) zoom()
                    }
                }
                // (its outline goes to the camera too, so with no route your arrow sits in the middle of the clear map)
                // (under the turn card on an upright phone on a route; kept clear of the trip card at the bottom if the screen is short)
                // (worked out in the buttons' own size, as the padding below is: Settings › sizes › map buttons scales it)
                // (just past halfway down the space between the turn card and the trip card, and never down into the speed sign)
                // (the portrait sheet: under the search bar, which has the whole width)
                // (the portrait sheet: half-way down the clear map between the search bar and the sheet, or the speed above the sheet)
                val railTop = if (sheetMode && railReach) with(LocalDensity.current) {
                    // (not on a route, within reach: just above the sheet or the speed, at the bottom right; drawn at 90% from its top)
                    val px1 = 1.dp.toPx() / mainButtonScale
                    val gapTop = (if (searchAtBottom) 16f else 16f + 60f + 16f) * px1
                    val sheetTop = boxH - tripPx - 12f * px1
                    val gapBottom = (if (speedTopPx > 0) minOf(sheetTop, speedTopPx.toFloat()) else sheetTop) - 10f * px1
                    (gapBottom - railHPx * 0.9f).coerceAtLeast(gapTop).toDp()
                } else if (sheetMode) with(LocalDensity.current) {
                    // (in real pixels: this density has the buttons' size in it, which the search bar and the sheet don't)
                    val px1 = 1.dp.toPx() / mainButtonScale
                    val gapTop = (16f + 60f + 16f) * px1
                    val sheetTop = boxH - tripPx - 12f * px1
                    val gapBottom = (if (speedTopPx > 0) minOf(sheetTop, speedTopPx.toFloat()) else sheetTop) - 10f * px1
                    val h = railHPx.toFloat()
                    ((gapTop + gapBottom) / 2f - h / 2f).coerceAtMost(gapBottom - h).coerceAtLeast(gapTop).toDp()
                } else if (!railBelow) 16.dp else with(LocalDensity.current) {
                    val gapTop = turnBottomPx - boxTopPx + 10.dp.toPx()
                    val tripTop = boxH - tripPx - 16.dp.toPx()
                    val gapBottom = (if (speedTopPx > 0) minOf(tripTop, speedTopPx.toFloat()) else tripTop) - 10.dp.toPx()
                    if (railReach) {
                        // (its bottom just above the speed, where a thumb reaches; the panel is drawn at 90% of its size, from its top)
                        (gapBottom - railHPx * 0.9f).coerceAtLeast(gapTop).coerceAtLeast(16.dp.toPx()).toDp()
                    } else {
                        val mid = gapTop + (gapBottom - gapTop) * 0.55f
                        (mid - railHPx / 2f).coerceAtMost(gapBottom - railHPx).coerceAtLeast(gapTop).coerceAtLeast(16.dp.toPx()).toDp()
                    }
                }
                if (settingsAbove) Column(Modifier.align(side(Alignment.TopEnd)).padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = railTop).onGloballyPositioned { report(2, it.boundsInParent()); buttonsWPx = it.size.width; railHPx = it.size.height }.graphicsLayer {
                     if (routeSheet || sheetMode) { scaleX = 0.90f; scaleY = 0.90f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f) }
                 }, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = if (mir) Alignment.Start else Alignment.End) {
                    settings(); panelAndZoom()
                }
                // (the same with no Settings button above the panel: the panel itself goes under the turn card, Duddon Close)
                else Row(Modifier.align(side(if (landReach) Alignment.BottomEnd else Alignment.TopEnd)).padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = if (landReach) 0.dp else railTop).onGloballyPositioned { report(2, it.boundsInParent()); buttonsWPx = it.size.width; railHPx = it.size.height }.graphicsLayer {
                     if (routeSheet || sheetMode) { scaleX = 0.90f; scaleY = 0.90f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f) }
                 }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    if (mir) { panelAndZoom(); settings() } else { settings(); panelAndZoom() }
                }
                // the portrait sheet: Settings on its own at the end of the search bar, level with it
                if (sheetMode) Box(Modifier.align(side(Alignment.TopEnd)).sides(end = 16.dp).padding(top = 16.dp + (60.dp / mainButtonScale - 52.dp) / 2)) {
                    ImmIcon(Icons.Rounded.Settings, { sheet = false; onSettings() }, desc = L.t("Settings"))
                }
            }
        } else androidx.compose.runtime.SideEffect { engine.setPanel(2, 0f, 0f, 0f, 0f); if (buttonsWPx != 0) buttonsWPx = 0 }

        // ---- "See all locations": the branches in a panel down the driver's side (over the search), the map beside it
        if (engine.chain != null || engine.chainBusy) {
            // (a phone held upright: along the bottom, under the places it lists, which the map fits into the top part of the screen;
            // at the top it covered them)
            ChainPanel(engine, (if (narrow) Modifier.align(Alignment.BottomCenter) else Modifier.align(side(Alignment.TopStart))).zIndex(6f).padding(16.dp)
                .then(if (narrow) Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.45f) else (if (c.dock) Modifier.navigationBarsPadding().width(sidePanelW).heightIn(max = maxHeight - 32.dp) else Modifier.width(420.dp).fillMaxHeight())))
            if (engine.chainMoved || (engine.chainBusy && engine.chain != null))
                ChainSearchHere(engine, Modifier.align(Alignment.TopCenter).zIndex(6f)
                    .padding(top = 18.dp, bottom = 110.dp).then(if (narrow) Modifier else Modifier.sides(start = 440.dp)))
        }

        // ---- What's here (holding on the map): the road, its limit and the area, with Go / Add as a stop
        engine.here?.let { h ->
            // where Add a stop's list goes: along the bottom on a phone held upright, down the driver's side otherwise, with the
            // map moved so the place shows in the rest of the screen. Above everything else, so nothing covers its buttons
            // (its outline goes to the map, which centres the place in what's left clear)
            val hereRep = Modifier.onGloballyPositioned { val r = it.boundsInParent(); engine.setHereRect(r.left / boxW, r.top / boxH, r.right / boxW, r.bottom / boxH) }
            if (narrow) Box(Modifier.align(Alignment.BottomCenter).zIndex(8f).padding(16.dp).fillMaxWidth().then(hereRep)) {
                HereCardView(engine, h, maxH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.45f, docked = true)
            } else Box(Modifier.align(side(Alignment.TopStart)).zIndex(8f).padding(16.dp).width(sidePanelW).fillMaxHeight().then(hereRep)) {
                HereCardView(engine, h, docked = true, tall = true)
            }
        }

        // ---- the routes box, folded out beside the buttons by Other routes (as in Google Maps): your route and the other ways, with
        // the time, arrival, distance, the road each goes by and the traffic; tap one to switch
        if (!previewing && engine.altListOpen && engine.route != null) {
            val besideRail = with(dens) { buttonsWPx.toDp() } + 26.dp
            // (on a narrow, portrait screen there's no room beside the buttons: it's a panel along the bottom instead)
            if (altSheet) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().zIndex(7f).onSizeChanged { altSheetPx = it.height }) { RoutesBox(engine, sheet = true) }
            else Box(Modifier.align(side(Alignment.TopEnd)).sides(end = besideRail, top = if (altSide) 8.dp else 16.dp)
                .then(if (altSide) Modifier.zIndex(7f).onGloballyPositioned { lc ->
                    val b = lc.boundsInParent()
                    altSideL = if (b.left < boxW / 2f) (b.right / boxW).coerceIn(0f, 0.7f) else 0f
                    altSideR = if (b.left >= boxW / 2f) ((boxW - b.left) / boxW).coerceIn(0f, 0.7f) else 0f
                } else Modifier)) { RoutesBox(engine, maxH = if (altSide) screenH - 16.dp else null) }
        }

        // ---- speed limit and speedometer: bottom right, or bottom left when mirrored for left-hand drive (the cards are on the
        // right then; keeping the speed on the right too put it under the turn card on shorter screens)
        val besideButtons = with(dens) { buttonsWPx.toDp() } + 26.dp
        // The upright route screen, buttons within reach: the buttons and the speed share the right-hand edge, above the sheet. On a small
        // screen there isn't room for both between the turn card and the sheet, so the speed goes to the other side (and the pop-ups
        // with it) rather than the buttons running over it. Judged from the buttons' measured height, so it follows More opening.
        val speedCrowded = routeSheet && !c.dock && engine.prefs.b(PreferenceKeys.RAIL_REACH, false) && railHPx > 0 && speedHPx > 0 && turnBottomPx > 0f &&
            (railHPx * 0.9f + speedHPx + with(dens) { 30.dp.toPx() }) > (boxH - (turnBottomPx - boxTopPx) - tripPx)
        val speedAtEff = if (c.dock && narrow) (if (dockSpeedLeft) "left" else "right") else if (speedCrowded) (if (speedAt == "left") "right" else "left") else speedAt
        // (Card positions: on the other side if chosen, and lifted above the trip card when they share a corner)
        val speedShareTrip = !narrow && tripPx > 0 && tripAt == speedAt
        // (not on a walk or a bike ride, or its arrival card: speed limits are for driving, and it peeked out from under the walk's bar)
        val walkUp = walking || engine.walkDone != null
        if (!previewing && !altFocus && !hudOff && !walkUp && !sheetOpenUp && !dockCovered && !listOver(lastRail[1]) && engine.arrival == null) Box(
            when {
                // Horizon, upright: across from Report, both just above the card
                c.dock && narrow -> Modifier.align(if (dockSpeedLeft) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = if (tripPx > 0) tripH + 14.dp else 16.dp)
                // Right by default for right-hand drive; left by default for left-hand drive.
                routeSheet -> Modifier.align(if (speedAtEff == "left") Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = if (tripPx > 0) tripH + 8.dp else 16.dp)
                speedOnCardSide -> Modifier.align(if (speedAt == "left") Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(start = 16.dp, end = 16.dp, bottom = if (speedShareTrip) tripH + 8.dp else 16.dp)
                speedPos == "top" -> Modifier.align(side(Alignment.TopEnd)).sides(end = besideButtons, top = 16.dp)
                speedPos == "middle" -> Modifier.align(side(Alignment.CenterEnd)).sides(end = besideButtons)
                else -> Modifier.align(side(Alignment.BottomEnd)).sides(end = if (landReach) besideButtons else 16.dp, bottom = if ((narrow || speedShareTrip) && tripPx > 0) tripH + if (narrow) 4.dp else 8.dp else 16.dp)
            }
                .onGloballyPositioned { creditOff(0, it.boundsInParent()); val t = it.boundsInParent().top.toInt(); if (it.size.height > 0 && t != speedTopPx) speedTopPx = t; if (it.size.width != speedWPx) speedWPx = it.size.width; if (it.size.height != speedHPx) speedHPx = it.size.height; lastRail[1] = it.size.height }
        ) {
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { creditOff[0].fill(0f) } }
            val baseSpeedDensity = LocalDensity.current
            // (sized by Settings > Screen & sizes > Speed limit and speedometer size, inside ImmSpeed)
            val speedSize = 1f
            CompositionLocalProvider(LocalDensity provides Density(baseSpeedDensity.density * speedSize, baseSpeedDensity.fontScale), LocalDockSpeed provides (if (!c.dock || !narrow) 0 else if (dockSpeedLeft) 1 else 2)) { ImmSpeed(engine) }
        }
        // (for the road name pill along the bottom: how much room the speedometer takes in its corner, #421)
        val speedCorner = if (!previewing && !altFocus && !hudOff && !walkUp && (routeSheet || speedOnCardSide || (speedPos != "top" && speedPos != "middle")))
            with(dens) { speedWPx.toDp() }.value.toInt() else 0
        androidx.compose.runtime.SideEffect { if (engine.speedCornerDp != speedCorner) engine.speedCornerDp = speedCorner }

        // ---- the report menu: slides up from the bottom on an upright phone, in the middle of the screen otherwise, over a dimmed map
        AnimatedVisibility(
            visible = quickReportOpen, modifier = Modifier.fillMaxSize().zIndex(20f),
            enter = fadeIn(tween(140)) + androidx.compose.animation.slideInVertically(tween(200)) { it / 8 },
            exit = fadeOut(tween(120)) + androidx.compose.animation.slideOutVertically(tween(140)) { it / 8 },
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { quickReportOpen = false }) {
                Box(
                    (if (narrow) Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth()
                    else Modifier.align(Alignment.Center).padding(16.dp).widthIn(max = 760.dp).fillMaxWidth())
                ) { QuickReportPanel(engine, big = !narrow) { quickReportOpen = false } }
            }
        }

        // ---- bottom left: hazards and the trip card (not while the "all locations" / add-a-stop panel is open: it's in the same
        // corner and the panel lets the map show through, so the trip card's figures showed through it)
        // (Horizon, upright: nor under a place's card or the stops panel, which are a little narrower: its edges showed round them)
        if (!previewing && !altFocus && !hudOff && engine.arrival == null && engine.chain == null && !engine.chainBusy && !dockCovered) {
            val tripBaseDensity = LocalDensity.current
            val tripCardScale = cardK
            val tripAlign = when (tripAt) { "centre" -> Alignment.BottomCenter; "right" -> Alignment.BottomEnd; "left" -> Alignment.BottomStart; else -> side(Alignment.BottomStart) }
            // (the cards across the top and bottom stay a comfortable width on a wide upright screen, a tablet or an opened-out foldable)
            val mediaIn = engine.prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.showing()
            val offline = { engine.prefs.put("settingscat", 12); sheet = false; onSettings() }
            val toSearch: () -> Unit = { focus.enter() }
            if (c.dock && routing) Box((if (narrow) Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth() else Modifier.align(tripAlign))
                .onSizeChanged { tripPx = it.height; tripWPx = it.width }.onGloballyPositioned { report(1, it.boundsInParent()) }.padding(if (narrow) 0.dp else 16.dp)) {
                if (narrow) DockTrip(engine, portrait = true, roomy = false, open = tripOpen, setOpen = { tripOpen = it }, media = mediaIn, tiles = dockTiles)
                // (a short screen with a list of places open: the list takes the trip card's room until it's closed)
                else if (!(listTight && engine.nearbyKind != null) && !(engine.stopsEditor && stopsPx > boxH - tripPx)) CompositionLocalProvider(LocalDensity provides Density(tripBaseDensity.density * tripCardScale, tripBaseDensity.fontScale)) {
                    Box(Modifier.width(392.dp)) { DockTrip(engine, portrait = false, roomy = !slimLand, open = false, setOpen = { }, media = false, tiles = dockTiles) }
                }
            } else if (c.dock && !nearbySheet && (searchAtBottom || homeSheetUp)) {
                val imeDp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
                // (its size counts only while there are no results in it: they come and go as you type)
                Box(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().imePadding()
                    .onSizeChanged { if (engine.results.isEmpty()) { tripPx = it.height; tripWPx = it.width } }
                    .onGloballyPositioned { if (engine.results.isEmpty()) report(1, it.boundsInParent()) }) {
                    DockHome(engine, q, bar = if (searchAtBottom) searchBar else null,
                        // (with the search bar at the top: until the keyboard is up, so this card, with Settings in it, is never lost to a mere focus)
                        below = homeSheetUp && !(searchIn && (if (searchAtBottom) typingUp else imeDp > 0.dp)) && !(searchAtBottom && q.isNotEmpty() && engine.results.isNotEmpty()), media = mediaIn, screenH = screenH,
                        resultsMax = (screenH - imeDp - 150.dp).coerceAtLeast(140.dp), onPicked = { q = "" }, onOffline = offline, focusSearch = toSearch, onLeave = exitSearch,
                        onMap = { quickReportOpen = false; sheet = true }, onSettings = { sheet = false; onSettings() })
                }
            } else if (routeSheet) Box(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().onSizeChanged { tripPx = it.height; tripWPx = it.width }
                .onGloballyPositioned { report(1, it.boundsInParent()) }) {
                TripSheet(engine, engine.prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.showing(), screenH, hClass, tripOpen, { tripOpen = it },
                    onOptions = { quickReportOpen = false; sheet = true }, onReport = { sheet = false; quickReportOpen = true })
            } else if (searchAtBottom) {
                // the results sit just above the search bar (not counted as covered map: they come and go as you type)
                // (kept below the top of the screen with the keyboard up: the list is up to 420 dp, more than a phone has left over it)
                val imeDp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
                if (engine.results.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth()
                    .imePadding().padding(start = 16.dp, end = 16.dp, bottom = tripH + 8.dp)
                    .heightIn(max = (screenH - imeDp - tripH - 56.dp).coerceAtLeast(140.dp))) { ImmResults(engine, q) { q = "" } }
                else if (searchIn && typingUp && q.isBlank()) SearchRecents(engine, Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).imePadding().padding(start = 16.dp, end = 16.dp, bottom = tripH + 8.dp)
                    .heightIn(max = (screenH - imeDp - tripH - 56.dp).coerceAtLeast(140.dp)).panel(10.dp, Look.CardShape, c.surface).padding(vertical = 6.dp))
                val imeUp = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val sheetBelow = homeSheetUp && !searchIn
                Column(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().imePadding()
                    .onSizeChanged { tripPx = it.height; tripWPx = it.width }.onGloballyPositioned { report(1, it.boundsInParent()) }) {
                    // (the sheet has the navigation bar's room itself; without it, and with no keyboard, the bar keeps clear of it)
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).then(if (sheetBelow || imeUp) Modifier else Modifier.navigationBarsPadding())) { searchBar() }
                    if (sheetBelow) HomeSheet(engine, engine.prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.showing(), screenH,
                        { engine.prefs.put("settingscat", 12); sheet = false; onSettings() }) { focus.enter() }
                }
            } else if (nearbySheet) Box(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().onSizeChanged { tripPx = it.height; tripWPx = it.width }
                .onGloballyPositioned { report(1, it.boundsInParent()) }) {
                NearbyCard(engine, sheet = true, screenH = screenH)
            } else if (homeSheetUp) Box(Modifier.align(Alignment.BottomCenter).widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().onSizeChanged { tripPx = it.height; tripWPx = it.width }
                .onGloballyPositioned { report(1, it.boundsInParent()) }) {
                // (in the trip card's place: everything that keeps clear of the trip card, the speed, re-centre and your arrow, keeps
                // clear of the sheet the same way)
                HomeSheet(engine, engine.prefs.b(PreferenceKeys.MEDIA_BAR, false) && com.headunit.launcher.MediaNow.showing(), screenH, { engine.prefs.put("settingscat", 12); sheet = false; onSettings() }) { focus.enter() }
            } else
            Box(Modifier.align(tripAlign).then(if (narrow) Modifier.fillMaxWidth().sides(end = 16.dp) else Modifier).onSizeChanged { tripPx = it.height; tripWPx = it.width }
                .onGloballyPositioned { report(1, it.boundsInParent()) }) {
                CompositionLocalProvider(LocalDensity provides Density(tripBaseDensity.density * tripCardScale, tripBaseDensity.fontScale)) {
                    TripArea(engine, shareEta, narrow, voice, alignEnd = if (narrow || tripAt.isEmpty()) mir else tripAt == "right", centred = tripAt == "centre", slim = slimLand)
                }
            }
        }
        else androidx.compose.runtime.SideEffect { if (tripPx != 0) tripPx = 0; if (tripWPx != 0) tripWPx = 0; engine.setPanel(1, 0f, 0f, 0f, 0f) }

        // Alerts sit on the opposite side of the screen from the speed-limit sign.
        // speedAt follows the mirrored layout and any manual speedometer-side choice.
        // (the popup reads the alert itself, so an alert coming or going redraws only the popup, not this whole screen)
        // (and it stops short of the speed limit sign's corner, rather than running over the sign on a narrow screen)
        val keepClear = if (speedCorner > 0) speedCorner.dp + 28.dp else 0.dp
        // (on a short screen, such as a phone in landscape, the pop-up above the trip card reached up over the turn card and its lanes:
        // then it goes to the other side, above the speedometer, by email)
        var popFlip by remember { mutableStateOf(false) }
        val popStart = speedAtEff != "left"
        val popOnStart = if (popFlip) !popStart else popStart
        // (Horizon, on a route: warnings are a strip across the top of the trip card instead)
        val alertInCard = c.dock && routing && engine.arrival == null && engine.chain == null && !engine.chainBusy
        // (Horizon: how far things in the middle at the bottom go up to clear the speed, or the taller dock, beside them)
        val dockUpSpeed = if (c.dock && narrow) with(dens) { speedHPx.toDp() } + 10.dp else 0.dp
        val dockUpBoth = if (c.dock && narrow) with(dens) { maxOf(speedHPx, railHPx).toDp() } + 10.dp else 0.dp
        // (Horizon, no route, upright: across the top of the card with the search bar, in the same way)
        val alertOnHome = c.dock && !routing && !nearbySheet && (searchAtBottom || (homeSheetUp && !searchIn))
        if (c.dock && !previewing && !altFocus && !hudOff && !alertInCard && !alertOnHome) AlertPopup(engine,
            Modifier.align(if (popStart) Alignment.BottomStart else Alignment.BottomEnd).zIndex(9f)
                .padding(start = 16.dp, end = 16.dp, bottom = if (narrow) tripH + 12.dp + dockUpBoth else if (tripPx > 0) tripH + 12.dp else 98.dp), narrow, tripH, screenH)
        else if (!c.dock && !previewing && !altFocus && !hudOff) AlertPopup(engine,
            Modifier.align(if (popOnStart) Alignment.BottomStart else Alignment.BottomEnd).zIndex(9f)
                .padding(start = if (popFlip) 16.dp else if (speedAtEff == "right") 16.dp else keepClear, end = if (popFlip) 16.dp else if (speedAtEff == "left") 16.dp else keepClear,
                    bottom = if (popFlip) (if (speedCorner > 0) speedCorner.dp + 28.dp else 16.dp) else tripH + 12.dp)
                .onGloballyPositioned { lc ->
                    if (popFlip || lc.size.height == 0) return@onGloballyPositioned
                    val r = lc.boundsInParent(); val t = engine.panelAt(0)
                    if (t[2] > t[0] && r.top < t[3] * boxH - 4f && r.left < t[2] * boxW && r.right > t[0] * boxW) popFlip = true
                },
            narrow, tripH, screenH, onGone = { popFlip = false })

        // ---- the media bar (Reddit, mrEnmi): back, play / pause and next for whatever is playing on the head unit, with the song
        // when notification access is given. Only while something plays (or for a few minutes after a pause). It goes in the free
        // space at the bottom between the trip card and the speedometer; where that's too narrow (or on a portrait screen, or with
        // the trip card in the middle) it sits just above the trip card instead
        val mediaOn = engine.prefs.b(PreferenceKeys.MEDIA_BAR, false)
        FollowMedia(mediaOn)
        val mediaShow = mediaOn && com.headunit.launcher.MediaNow.showing() && !previewing && engine.arrival == null && engine.here == null &&
            engine.chain == null && !engine.chainBusy && !engine.itineraryOpen && !altFocus && !homeSheetUp && !routeSheet && !hudMin
        val tripW = with(dens) { tripWPx.toDp() }
        val speedW = with(dens) { speedWPx.toDp() }
        val mediaMax = 360.dp
        val mediaMod: Modifier = run {
            // speed in the other bottom corner (it's above the trip card when they share one, or up the side when set to middle / top)
            val speedInCorner = speedPos == "bottom" && !speedShareTrip
            val spare = maxWidth - 16.dp - tripW - 12.dp - 12.dp - (if (speedInCorner) speedW + 16.dp else 16.dp)
            // (Horizon: beside the speed at the bottom, away from the cards, when there's room between it and them)
            if (c.dock && !narrow && speedInCorner && tripAt != "centre") {
                val room = maxWidth - 16.dp - (if (tripPx > 0) tripW else landColW + 16.dp) - 12.dp - 12.dp - speedW - 16.dp
                if (room >= 230.dp) return@run (if (speedAt == "left") Modifier.align(Alignment.BottomStart) else Modifier.align(Alignment.BottomEnd))
                    .padding(start = if (speedAt == "left") speedW + 28.dp else 0.dp, end = if (speedAt == "left") 0.dp else speedW + 28.dp, bottom = 16.dp).widthIn(max = minOf(mediaMax, room))
            }
            when {
                // no trip card: bottom centre, clear of the speedometer on either side
                tripPx == 0 -> Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).widthIn(max = minOf(mediaMax, maxWidth - (speedW + 28.dp) * 2).coerceAtLeast(200.dp))
                // beside the trip card
                !narrow && tripAt != "centre" && spare >= 240.dp -> {
                    val w = minOf(mediaMax, spare)
                    if (tripAt == "right") Modifier.align(Alignment.BottomEnd).padding(end = 16.dp + tripW + 12.dp, bottom = 16.dp).widthIn(max = w)
                    else Modifier.align(Alignment.BottomStart).padding(start = 16.dp + tripW + 12.dp, bottom = 16.dp).widthIn(max = w)
                }
                // above the trip card, on its side (in portrait the speedometer is above the trip card too, on the other side)
                else -> {
                    val w = minOf(mediaMax, if (narrow) maxWidth - 32.dp - speedW - 12.dp else maxOf(tripW, 260.dp))
                    val a = when { tripAt == "centre" -> Alignment.BottomCenter; tripAt == "right" -> Alignment.BottomEnd; tripAt == "left" -> Alignment.BottomStart; else -> side(Alignment.BottomStart) }
                    Modifier.align(a).padding(start = 16.dp, end = 16.dp, bottom = tripH + 10.dp).widthIn(max = w)
                }
            }
        }
        AnimatedVisibility(mediaShow, modifier = mediaMod.onSizeChanged { mediaHPx = it.height }.onGloballyPositioned { creditOff(1, it.boundsInParent()) },
            enter = fadeIn(tween(220)) + androidx.compose.animation.expandVertically(tween(240)), exit = fadeOut(tween(200)) + androidx.compose.animation.shrinkVertically(tween(220))) {
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { creditOff[1].fill(0f) } }
            MediaBar()
        }
        if (!mediaShow && mediaHPx != 0) androidx.compose.runtime.SideEffect { mediaHPx = 0 }
        val mediaLift = if (mediaShow && mediaHPx > 0) with(dens) { mediaHPx.toDp() } + 10.dp else 0.dp
        // (the road name pill when cruising, drawn in App, goes above the bar however tall it is: it overlapped on a phone
        // held sideways, where the bar with the song's name is taller than the room it was given, GitHub #277)
        val mediaBottomReach = if (mediaShow && mediaHPx > 0) with(dens) { mediaHPx.toDp() } + 16.dp else 0.dp
        androidx.compose.runtime.SideEffect { if (engine.mediaLiftDp != mediaBottomReach.value) engine.mediaLiftDp = mediaBottomReach.value }

        // ---- a wide screen with no route: your saved places along the bottom, in the corner away from the speed sign (Home, Work,
        // your starred places and favourites, saved routes, Add; the row slides sideways). Not while searching, looking at a place or
        // a list, or with a trip card or the music bar down there
        // (not under the arrival card either: they showed faintly through it)
        val placesRow = !narrow && !routing && !previewing && !walking && !altFocus && !hudOff && tripPx == 0 && (!mediaShow || (c.dock && maxWidth - landColW - speedW >= 330.dp)) && q.isEmpty() &&
            engine.results.isEmpty() && engine.here == null && engine.nearbyKind == null && engine.chain == null && engine.arrival == null
        val atEnd = speedOnCardSide && speedAt == "left"
        if (placesRow) {
            val placesAlign = if (speedOnCardSide) (if (atEnd) Alignment.BottomEnd else Alignment.BottomStart) else side(Alignment.BottomStart)
            // (your arrow is kept above them, with room for the road name under it at its size in Settings, so the two never overlap)
            val roadK = engine.prefs.i(PreferenceKeys.ROAD_NAME_SIZE, roadNameDefault(androidx.compose.ui.platform.LocalContext.current)).coerceIn(70, 200) / 100f
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { engine.idleBottomCover = 0.0 } }
            // (as long as the search bar above them, so they end in line with it; any more slide in from under a soft fade)
            Box(Modifier.align(placesAlign).onGloballyPositioned {
                if (boxH > 0f) {
                    val cv = ((boxH - it.boundsInParent().top + with(dens) { (26.dp * roadK).toPx() }) / boxH).toDouble().coerceIn(0.0, 0.5)
                    if (kotlin.math.abs(cv - engine.idleBottomCover) > 0.005) engine.idleBottomCover = cv
                }
            }.padding(16.dp).widthIn(max = screenW * 0.9f)) { PlaceChips(engine, landColW) { focus.enter() } }
        }

        // ---- bottom centre: re-centre once you have panned away, or zoomed in / out with the buttons (it puts the zoom back to automatic)
        // (with the saved places along the bottom: in the middle of what's left beside them, or above them where that's too narrow)
        val besideW = maxWidth - landColW - speedW - 48.dp
        val pillBeside = placesRow && c.dock && besideW >= 400.dp
        val placesRight = if (speedOnCardSide) atEnd else mir
        val pillShift = if (!pillBeside) 0.dp else ((landColW - (if ((speedAt == "left") == placesRight) speedW else 0.dp)) / 2) * (if (placesRight) -1f else 1f)
        val pillLift = if (placesRow && c.dock && !pillBeside) 66.dp else 0.dp
        AnimatedVisibility(
            !previewing && away && !recentreInRail && (!recentreWithZoom || (!routing && engine.walk == null && engine.following && kotlin.math.abs(engine.zoomOffset) > 0.01)), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = (if (narrow && tripPx > 0) tripH + 10.dp else 18.dp) + mediaLift + dockUpSpeed + pillLift).offset(x = pillShift)
                // (on a walk: above the walk's bottom card, which is measured by the card itself; read at layout time, so the screen isn't redrawn)
                .offset { androidx.compose.ui.unit.IntOffset(0, -engine.walkBarPx) },
            enter = fadeIn(tween(200)) + androidx.compose.animation.scaleIn(tween(220), initialScale = 0.85f), exit = fadeOut(tween(150)) + androidx.compose.animation.scaleOut(tween(150), targetScale = 0.9f),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!recentreWithZoom) ImmPill(L.t("Re-centre"), { engine.recenter(byUser = true) }, Icons.Rounded.MyLocation, filled = true)
                // zoomed with + and - while following you, with no route: keep this as your normal zoom
                if (!routing && engine.walk == null && engine.following && kotlin.math.abs(engine.zoomOffset) > 0.01) ImmPill(L.t("Make this my default"), { engine.saveZoomAsDefault() }, Icons.Rounded.ZoomIn)
            }
        }

        // (an upright screen with no route: re-centre is over zoom, and this sits between the speed and Report, level with them. A long
        // translation goes onto two lines there)
        val noGps = (engine.deadReckoning || engine.gpsLost) && !previewing && !altFocus && engine.arrival == null
        val keepZoom = !(noGps && narrow) && recentreInRail && !previewing && away && engine.walk == null && engine.following && kotlin.math.abs(engine.zoomOffset) > 0.01
        AnimatedVisibility(keepZoom, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = tripH + 14.dp + mediaLift)
            .padding(horizontal = 16.dp + maxOf(with(dens) { buttonsWPx.toDp() }, if (speedWPx > 0) with(dens) { speedWPx.toDp() } else 0.dp) + 10.dp)
            .heightIn(min = with(dens) { railHPx.toDp() }), enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
            Box(Modifier.heightIn(min = with(dens) { railHPx.toDp() }), contentAlignment = Alignment.Center) {
                Row(Modifier.heightIn(min = 46.dp).panel(6.dp, RoundedCornerShape(23.dp), c.surface).pressClick { engine.saveZoomAsDefault() }.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Rounded.ZoomIn, null, tint = c.text, modifier = Modifier.size(20.dp))
                    Text(L.t("Make this my default"), color = c.text, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }

        // ---- the road name at the bottom while following a route, where the re-centre button goes (that hides it), when
        // Settings › While driving › Where the road name goes is "At the bottom" (it sat on the 3D car for marcpapi-dotcom, #582)
        if (routing && engine.prefs.s(com.headunit.launcher.PreferenceKeys.ROAD_NAME_AT, "arrow") == "bottom" && !altFocus && engine.following &&
            !engine.zoomedAway() && engine.arrival == null && engine.walk == null && !engine.stoppedOverview && !engine.deadReckoning && !engine.gpsLost)
            RouteRoadPill(engine, Modifier.align(Alignment.BottomCenter).padding(bottom = (if (narrow && tripPx > 0) tripH + 10.dp else 18.dp) + mediaLift + dockUpSpeed)
                .padding(horizontal = if (engine.speedCornerDp == 0) 16.dp else (engine.speedCornerDp + 24).dp))

        // ---- the GPS gone: in a tunnel the arrow is estimated along the route, in a car park it waits. Upright: just above the bottom card,
        // between the speed and the buttons, so it's under the arrow and not on it (the short words: the longer ones took three lines there). Wide: at the bottom, above the re-centre button when that's up
        if (noGps) DeadReckoningChip(
            if (narrow) Modifier.align(Alignment.BottomCenter).padding(bottom = (if (tripPx > 0) tripH + 10.dp else 18.dp) + mediaLift)
                .padding(horizontal = 16.dp + maxOf(with(dens) { buttonsWPx.toDp() }, if (speedWPx > 0) with(dens) { speedWPx.toDp() } else 0.dp) + 8.dp)
            // (a small screen: in the middle of what the trip card leaves, as it lay over the End button)
            else Modifier.align(Alignment.BottomCenter).sides(start = if (routing && maxWidth / 2 - 150.dp < landColW) landColW - 8.dp else 0.dp).padding(bottom = 18.dp + mediaLift + (if (away) 58.dp else 0.dp))
                .padding(horizontal = if (engine.speedCornerDp == 0) 16.dp else (engine.speedCornerDp + 24).dp), engine.deadReckoning && !narrow)

        // ---- the traffic view while you're stopped (it goes back by itself when you move off, or tap it). It sits at the top,
        // in the gap between the turn card and the map buttons, when it fits there; otherwise just above the trip card
        var trafficPillWPx by remember { mutableStateOf(0) }
        val trafficPillW = with(dens) { trafficPillWPx.toDp() }
        val topLeftEdge = 16.dp + 380.dp * landK + 12.dp
        val topRightEdge = with(dens) { buttonsWPx.toDp() } + 16.dp + 12.dp + (if (speedPos == "top") 110.dp else 0.dp)
        val topGap = maxWidth - topLeftEdge - topRightEdge
        val trafficOnTop = !narrow && trafficPillWPx > 0 && trafficPillW <= topGap
        val trafficMod = when {
            trafficOnTop -> Modifier.align(side(Alignment.TopStart)).sides(start = topLeftEdge + (topGap - trafficPillW) / 2, top = 16.dp)
            tripPx > 0 && !narrow -> Modifier.align(side(Alignment.BottomStart)).sides(start = 16.dp, bottom = tripH + 10.dp)
            else -> Modifier.align(Alignment.BottomCenter).padding(bottom = (if (tripPx > 0) tripH + 10.dp else 18.dp) + dockUpBoth)
        }
        AnimatedVisibility(engine.stoppedOverview && !previewing && !altFocus, modifier = trafficMod,
            enter = fadeIn(tween(300)), exit = fadeOut(tween(250))) {
            Row(Modifier.onSizeChanged { if (it.width > 0) trafficPillWPx = it.width }.panel(6.dp, RoundedCornerShape(20.dp), c.surface).pressClick { engine.dismissStoppedOverview() }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Traffic, null, tint = c.accent, modifier = Modifier.size(18.dp))
                Text(L.t("Showing traffic while you’re stopped"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                Icon(Icons.Rounded.Close, L.t("Close"), tint = c.sub, modifier = Modifier.padding(start = 8.dp).size(16.dp))
            }
        }

        // "Start from here" (#88): where routes are being planned from, until ✕ (or you set off with a GPS fix). Same spot as the
        // traffic pill (never shown together)
        val sf = engine.startFrom
        // (not over the route choice: its own From line says it, and on a phone it covered the buttons)
        AnimatedVisibility(sf != null && !altFocus && !engine.stoppedOverview && !(previewing && (c.dock || narrow || maxHeight < 480.dp)), modifier = trafficMod, enter = fadeIn(tween(300)), exit = fadeOut(tween(250))) {
            Row(Modifier.onSizeChanged { if (it.width > 0) trafficPillWPx = it.width }.panel(6.dp, RoundedCornerShape(20.dp), c.surface).pressClick { engine.clearStartFrom() }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MyLocation, null, tint = c.accent, modifier = Modifier.size(18.dp))
                Text(L.t("Starting from {0}", sf?.name ?: ""), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).widthIn(max = 280.dp))
                Icon(Icons.Rounded.Close, L.t("Close"), tint = c.sub, modifier = Modifier.padding(start = 8.dp).size(16.dp))
            }
        }

        // (Your trip has the start, the stops and the destination itself: not twice on the screen)
        if (previewing && !engine.stopsEditor) RoutePreview(engine)
        // the arrival moment: the summary slides up from the bottom while the camera swoops down to the destination
        val curArr = engine.arrival
        val lastArr = remember { mutableStateOf(curArr) }
        if (curArr != null) lastArr.value = curArr
        AnimatedVisibility(
            visible = curArr != null,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(520)) { it } + fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it } + fadeOut(),
        ) { lastArr.value?.let { a -> ArrivalCard(engine, a) } }

        // ("Faster route found" is a strip across the top of the trip card: TripArea)

        AnimatedVisibility(engine.busy, modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp), enter = fadeIn(tween(160)) + androidx.compose.animation.scaleIn(tween(200), initialScale = 0.7f), exit = fadeOut(tween(160))) {
            Box(Modifier.size(44.dp).panel(6.dp, CircleShape, c.surface), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), color = c.accent, strokeWidth = 3.dp)
            }
        }

        // ---- the options sheet slides in from the right; tapping the map closes it
        if (sheet && !previewing) Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sheet = false },
        )
        AnimatedVisibility(
            visible = sheet && !previewing,
            modifier = Modifier.align(side(Alignment.CenterEnd)),
            enter = slideInHorizontally(initialOffsetX = { if (mir) -it else it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { if (mir) -it else it }) + fadeOut(),
        ) { OptionsSheet(engine, shareEta, wide = !narrow && maxWidth >= 860.dp && maxHeight < maxWidth, onSettings = { sheet = false; onSettings() }, voice = voice) { sheet = false } }
        // Add a stop: a panel down the side with the map still showing (where "all locations" goes); while the places of a kind
        // along the route are listed, that list takes its place. The phone's Back button goes back a step
        if (engine.stopsEditor && engine.chain == null && !engine.chainBusy)
            // (a phone held upright: along the bottom like the list it opens, lifted above the keyboard while you type)
            StopsPanel(engine, (if (narrow) Modifier.align(Alignment.BottomCenter).imePadding().onSizeChanged { stopsPx = it.height } else Modifier.align(side(Alignment.TopStart)).onSizeChanged { stopsPx = it.height }).zIndex(6f).padding(16.dp)
                .then(if (narrow) Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.6f) else Modifier.width(sidePanelW).heightIn(max = maxHeight - 32.dp)),
                onClose = { engine.stopsEditor = false })
        BackHandler(enabled = engine.stopsEditor) { if (engine.chain != null || engine.chainBusy) engine.closeChain(back = true) else engine.stopsEditor = false }
    }
}

/**
 * The report button: a solid orange warning triangle with a "!" cut out of it and a small plus, on a button the colour of the
 * other map buttons with an orange edge (a deeper orange on the day map, so it shows on white). [open]: the menu is showing.
 */
@Composable
private fun ReportFab(open: Boolean, size: Dp, onClick: () -> Unit) {
    val c = LocalVw.current
    val orange = if (c.dark) Color(0xFFFFB15C) else Color(0xFFF28C28)
    // (Horizon: filled orange with the sign in white, as the solid coloured squares in Mapbox's navigation demo; open, a shade darker)
    val solid = Color(if (open) 0xFFD9770F else 0xFFF28C28)
    val bg = if (c.rich) solid else if (!open) c.surface else if (c.dark) Color(0xFF3A2A17) else Color(0xFFFFF1E2)
    val sign = if (c.rich) Color.White else orange
    Box(
        Modifier.size(size).panel(6.dp, btnShape(c.rich, size), bg).then(if (c.rich) Modifier else Modifier.border(2.dp, orange, btnShape(c.rich, size)))
            .then(if (open && !c.rich) Modifier.border(5.dp, orange.copy(alpha = 0.25f), btnShape(c.rich, size)) else Modifier).pressClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(size * 0.58f)) {
            // drawn in a 24 x 24 box, as the mockup
            val k = this.size.width / 24f
            fun o(x: Float, y: Float) = Offset(x * k, y * k)
            val tri = androidx.compose.ui.graphics.Path().apply {
                moveTo(10.4f * k, 3.4f * k); lineTo(1.0f * k, 19.6f * k); lineTo(19.8f * k, 19.6f * k); close()
            }
            drawPath(tri, sign)
            drawPath(tri, sign, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * k, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            drawLine(bg, o(10.4f, 9f), o(10.4f, 13.9f), strokeWidth = 2.3f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(bg, 1.35f * k, o(10.4f, 16.9f))
            drawCircle(bg, 5.3f * k, o(19.2f, 5.6f))
            drawCircle(sign, 4.1f * k, o(19.2f, 5.6f))
            drawLine(bg, o(19.2f, 3.6f), o(19.2f, 7.6f), strokeWidth = 1.7f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(bg, o(17.2f, 5.6f), o(21.2f, 5.6f), strokeWidth = 1.7f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/**
 * The report menu (#275): what you see, as big round buttons with the same colours and pictures as the pins on the map, the road
 * you're on, and whether your reports go to other drivers. [big]: a head unit or a phone held sideways.
 */
@Composable
private fun QuickReportPanel(engine: NavEngine, big: Boolean = false, close: () -> Unit) {
    val c = LocalVw.current
    val shape = Look.PanelShape
    val disc = if (big) 64.dp else 52.dp
    val discPx = with(LocalDensity.current) { disc.roundToPx() }
    // (made once while the menu is open: eight small pictures)
    val faces = remember(discPx) { com.headunit.launcher.ReportArt.MENU.map { (k, _) -> com.headunit.launcher.ReportArt.disc(k, discPx).asImageBitmap() } }
    val names = listOf(L.t("Police"), L.t("Crash"), L.t("Hazard"), L.t("Broken down"), L.t("Mobile camera"), L.t("Traffic jam"), L.t("Roadworks"), L.t("Road closed"))
    Column(
        Modifier.fillMaxWidth().panel(12.dp, shape, c.panel).border(1.dp, c.line, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .verticalScroll(rememberScrollState()).padding(Look.PAD),
        verticalArrangement = Arrangement.spacedBy(Look.GAP),
    ) {
        // (the road is read here: the menu is only open for a moment, so its changes redrawing it cost nothing)
        val road = engine.roadNow
        LookHeader(L.t("What do you see?"), if (road.isNotBlank()) L.t("Here on {0}", road) else L.t("Here, where you are"), close)
        for (row in com.headunit.launcher.ReportArt.MENU.indices.chunked(4)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in row) Column(
                Modifier.weight(1f).fillMaxHeight().clip(Look.TileShape).background(c.tile)
                    .pressClick { engine.report(com.headunit.launcher.ReportArt.MENU[i].second); close() }
                    .padding(top = 14.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(faces[i], null, Modifier.size(disc))
                // (a long word such as "Wegwerkzaamheden" was split in two)
                FitText(names[i], c.text, if (big) 17f else 14f, lines = 2, weight = FontWeight.SemiBold)
            }
        }
        if (engine.myCamsOn()) MyCamButtons(engine, big, close)
        if (com.headunit.launcher.SharedReportSync.available && engine.prefs.b(PreferenceKeys.SHARED_SHOW, true)) {
            val shared = engine.prefs.s(PreferenceKeys.SHARED_SEND, "") == "yes"
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("● " + (if (shared) L.t("Shared with other drivers") else L.t("Only on this unit")),
                    color = if (shared) Color(0xFF7FE0A0) else c.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (shared) Color(0xFF1F3A2A) else c.tile).padding(horizontal = 12.dp, vertical = 6.dp))
                if (shared) Text(L.t("One tap sends it. Others can confirm it."), color = c.sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * Map options: the map's look first (Standard or Satellite, Auto / Day / Night), then what's shown on it as tiles that light up when
 * on, then the trip tools, reports and things to find. In landscape on a wide screen it's twice as wide, in two columns, so nothing
 * needs scrolling; it still scrolls if a small screen needs it.
 */
@Composable
private fun OptionsSheet(engine: NavEngine, shareEta: () -> Unit, wide: Boolean = false, onSettings: () -> Unit = {}, voice: () -> Unit = {}, close: () -> Unit) { TextSides {
    val c = LocalVw.current
    val p = engine.prefs
    val routing = engine.route != null && !engine.previewing
    val shape = Look.PanelShape
    Column(
        Modifier.fillMaxHeight().widthIn(max = if (wide) 760.dp else 410.dp).fillMaxWidth().padding(10.dp).shadow(16.dp, shape).clip(shape).background(c.panel)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .verticalScroll(rememberScrollState()).padding(Look.PAD),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LookHeader(L.t("Map options"), null, close, Modifier.padding(bottom = 6.dp)) {
            LookRoundButton(onSettings, L.t("Settings")) { Icon(Icons.Rounded.Settings, L.t("Settings"), tint = c.text, modifier = Modifier.size(22.dp)) }
        }
        if (c.dock) DockZoomRow(engine)
        val mapPart: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // quick rows: the view and the sound (they were round buttons on the map)
                SheetHeading(L.t("View"))
                Segments(listOf("2D", "3D"), if (engine.tilt3d) 1 else 0) { i -> if ((i == 1) != engine.tilt3d) engine.toggleTilt() }
                SheetHeading(L.t("Sound"))
                Segments(listOf(L.t("Voice"), L.t("Chimes for turns"), L.t("Alerts only"), L.t("Mute")), listOf(0, 2, 3, 1)[engine.soundMode]) { i -> p.put(PreferenceKeys.SOUND_MODE, listOf(0, 3, 1, 2)[i]) }
                SheetHeading(L.t("Map"))
                // the map's look: two picture cards, then day and night
                val sat = p.b(PreferenceKeys.SATELLITE, false)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LookCard(Modifier.weight(1f), L.t("Standard"), false, !sat) { p.put(PreferenceKeys.SATELLITE, false) }
                    LookCard(Modifier.weight(1f), L.t("Satellite"), true, sat) { p.put(PreferenceKeys.SATELLITE, true) }
                }
                // Auto covers every automatic choice in Settings (headlights, sun times, your own times): tapping it while one of those
                // is on leaves it as it is
                val theme = p.s(PreferenceKeys.THEME, "auto")
                // (Dusk too, #559: with it picked, Auto showed as the one chosen)
                val seg = when (theme) { "day" -> 1; "night" -> 2; "dusk" -> 3; "dawn" -> 4; else -> 0 }
                Segments(listOf(L.t("Auto"), L.t("Day"), L.t("Night"), L.t("Dusk"), L.t("Dawn")), seg) { i -> if (i != seg) p.put(PreferenceKeys.THEME, listOf("auto", "day", "night", "dusk", "dawn")[i]) }
                // the map's brightness, for whichever of day and night is showing (the same settings as in Light & 3D: set each once and
                // the map changes with the time of day, mjdshibly #236). Only on Mapbox's own map, whose light the app sets
                if (!sat && engine.map.lightsAdjustable) MapBrightRow(p, c.dark)
            }
        }
        val shownPart: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetHeading(L.t("On the map"))
                fun tog(key: String, def: Boolean): Pair<Boolean, () -> Unit> { val on = p.b(key, def); return on to { p.put(key, !on) } }
                val layers = listOfNotNull(
                    Triple(Icons.Rounded.Traffic, L.t("Traffic"), tog(PreferenceKeys.TRAFFIC, true)),
                    Triple(Icons.Rounded.Apartment, L.t("3D buildings"), tog(PreferenceKeys.BUILDINGS_3D, true)),
                    Triple(Icons.Rounded.Traffic, L.t("Traffic lights"), tog(PreferenceKeys.SIGNALS, true)),
                    Triple(Icons.Rounded.CameraAlt, L.t("Cameras"), tog(PreferenceKeys.HAZARD_ICONS, true)),
                    Triple(Icons.Rounded.Lightbulb, L.t("Street lamps"), tog(PreferenceKeys.LAMPS, com.headunit.launcher.DeviceClass.strong())),
                    Triple(Icons.Rounded.Park, L.t("Trees"), tog(PreferenceKeys.TREES, com.headunit.launcher.DeviceClass.strong())),
                    Triple(Icons.Rounded.DirectionsWalk, L.t("Footpaths"), tog(PreferenceKeys.PATHS, true)),
                    if (com.headunit.launcher.Weather.radar) Triple(Icons.Rounded.WaterDrop, L.t("Rain radar"), tog(PreferenceKeys.RAIN_RADAR, false)) else null,
                    Triple(Icons.Rounded.AcUnit, L.t("Weather"), tog(PreferenceKeys.RAIN_EFFECTS, com.headunit.launcher.DeviceClass.strong())),
                )
                for (row in layers.chunked(3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((icon, label, st) in row) ToggleTile(Modifier.weight(1f), icon, label, st.first, st.second)
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        val tripPart: @Composable () -> Unit = {
            if (routing) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetHeading(L.t("This trip"))
                WideTiles(5, listOf(
                    TileSpec(Icons.Rounded.Mic, L.t("Voice"), c.accent, { close(); voice() }),
                    TileSpec(Icons.Rounded.Add, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), c.accent, { engine.stopsEditor = true; close() }),
                    TileSpec(Icons.Rounded.DoNotDisturbOn, L.t("Avoid road"), Warn, { engine.avoidRoadAhead(); close() }),
                    TileSpec(Icons.Rounded.Route, L.t("Overview"), c.accent, { engine.overview(); close() }),
                    TileSpec(Icons.Rounded.Share, L.t("Share ETA"), Good, { shareEta(); close() }),
                ) + (if (TripShare.offered && engine.simMode == 0) listOf(TileSpec(Icons.Rounded.ShareLocation, L.t("Share trip"), Good, { engine.tripShareOpen = true; close() })) else emptyList()))
            }
        }
        val restPart: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fun find(kind: String): () -> Unit = { engine.loadNearby(kind, false); close() }
                val finds = listOfNotNull(
                    if (!engine.hideFuel) TileSpec(Icons.Rounded.LocalGasStation, L.t("Fuel"), Color(0xFFEA4335), find("fuel")) else null,
                    if (engine.route != null || engine.hideFuel) TileSpec(Icons.Rounded.EvStation, L.t("Charging"), Color(0xFF34A853), find("charging")) else null,
                    TileSpec(Icons.Rounded.Restaurant, L.t("Food"), Color(0xFFF29900), find("food")),
                    if (engine.route != null) TileSpec(Icons.Rounded.LocalCafe, L.t("Coffee"), Color(0xFFA56BFF), find("coffee")) else null,
                    TileSpec(Icons.Rounded.Wc, L.t("Toilets"), Color(0xFF4C8DFF), find("toilets")),
                    TileSpec(Icons.Rounded.LocalParking, L.t("Parking"), Color(0xFF4C8DFF), find("parking")),
                    if (engine.route != null) TileSpec(Icons.Rounded.Apartment, L.t("Services"), Color(0xFF12A4B4), find("services")) else null,
                    if (engine.dest != null) TileSpec(Icons.Rounded.Place, L.t("Park at end"), Color(0xFFEA4335), { engine.loadNearby("parking", true); close() }) else null,
                )
                SheetHeading(if (engine.route != null) L.t("Find along the route") else L.t("Find nearby"))
                WideTiles(4, finds)
                // closes the app properly: ends any route and stops the GPS, so nothing keeps running in the background (pc4096: swiping
                // it away left a route, and the GPS with it, going for hours)
                val act = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, Bad.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                    .clickable {
                        close()
                        try { if (engine.route != null || engine.previewing) engine.endRoute() } catch (e: Exception) { }
                        try { engine.stopLocation() } catch (e: Exception) { }
                        try { if (!com.headunit.launcher.RouteSync.carConnected()) act?.let { com.headunit.launcher.NavService.stop(it.applicationContext) } } catch (e: Exception) { }
                        try { act?.finishAndRemoveTask() } catch (e: Exception) { }
                    }.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, tint = Bad, modifier = Modifier.size(18.dp))
                    Text(L.t("Close Horizon Nav"), color = Bad, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                }
                Text(L.t("Ends the route and stops GPS"), color = c.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.weight(1f)) { mapPart() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { tripPart(); shownPart(); restPart() }
        } else {
            // while navigating the trip tools come first; otherwise the map
            tripPart(); mapPart(); shownPart(); restPart()
        }
    }
} }

/** A row of choices with the chosen one filled in blue (2D / 3D, sound, day and night). */
@Composable
private fun Segments(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(c.tile).padding(3.dp)) {
        for ((i, label) in labels.withIndex()) {
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp)).background(if (i == selected) c.accent else Color.Transparent)
                .clickable { onPick(i) }, contentAlignment = Alignment.Center) {
                // (two smaller lines for a long name such as "Chimes for turns": on one line it was cut off)
                val long = label.length > 11 && ' ' in label
                FitText(label, if (i == selected) Color.White else c.text, if (long) 11f else 14f, Modifier.padding(horizontal = 3.dp), lines = if (long) 2 else 1, weight = FontWeight.SemiBold)
            }
        }
    }
}

internal fun soundIcon(mode: Int): ImageVector = when (mode) { 0 -> Icons.Rounded.VolumeUp; 1 -> Icons.Rounded.NotificationsActive; 3 -> Icons.Rounded.MusicNote; else -> Icons.Rounded.VolumeOff }

/** Standard or Satellite, as a little picture with its name under it; outlined when it's the one in use. */
@Composable
private fun LookCard(modifier: Modifier, label: String, satellite: Boolean, selected: Boolean, onClick: () -> Unit) {
    val c = LocalVw.current
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).background(if (selected) c.accent.copy(alpha = 0.18f) else c.tile)
        .border(if (selected) 2.dp else 0.dp, if (selected) c.accent else Color.Transparent, shape).pressClick(onClick)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(54.dp)) {
            val w = size.width; val h = size.height
            if (satellite) {
                drawRect(Color(0xFF3E5A35))
                drawRect(Color(0xFF6B7F4A), topLeft = Offset(w * 0.08f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.38f))
                drawRect(Color(0xFF7C6A4E), topLeft = Offset(w * 0.55f, h * 0.55f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.3f))
                drawLine(Color(0xFFBDB6A6), Offset(0f, h * 0.72f), Offset(w, h * 0.38f), strokeWidth = h * 0.08f)
            } else {
                drawRect(if (c.dark) Color(0xFF2A3348) else Color(0xFFE9EDF3))
                val road = if (c.dark) Color(0xFF55607A) else Color.White
                drawLine(road, Offset(0f, h * 0.65f), Offset(w, h * 0.35f), strokeWidth = h * 0.1f)
                drawLine(road, Offset(w * 0.35f, 0f), Offset(w * 0.5f, h), strokeWidth = h * 0.07f)
                drawRect(if (c.dark) Color(0xFF2E4A3A) else Color(0xFFCDE8D2), topLeft = Offset(w * 0.62f, h * 0.6f), size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.3f))
            }
        }
        Text(label, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

/** A switch as a tile: lit up in blue when it's on. */
@Composable
private fun ToggleTile(modifier: Modifier, icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalVw.current
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).background(if (on) c.accent.copy(alpha = 0.2f) else c.tile)
        .border(if (on) 1.5.dp else 0.dp, if (on) c.accent else Color.Transparent, shape).pressClick(onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, if (on) "$label on" else "$label off", tint = if (on) c.accent else c.sub, modifier = Modifier.size(24.dp))
        Text(label, color = if (on) c.text else c.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
    }
}

/** Tiles in rows of [cols] that share the width evenly. [compact]: smaller, for a row of five. */
@Composable
private fun WideTiles(cols: Int, tiles: List<TileSpec>, compact: Boolean = false) {
    val c = LocalVw.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in tiles.chunked(cols)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            for (t in row) Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.tile).pressClick(t.onClick).padding(vertical = if (compact) 9.dp else 11.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(if (compact) 32.dp else 38.dp).clip(CircleShape).background(t.tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(t.icon, null, tint = t.tint, modifier = Modifier.size(if (compact) 19.dp else 22.dp))
                }
                Text(t.label, color = c.text, fontSize = if (compact) 11.sp else 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
            }
            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * The next stop on the trip card: its number (as on its pin on the map), name, arrival time and distance. Nothing without stops.
 * Reads the stops' times itself, so their once-a-second update redraws only this line.
 */
@Composable
internal fun NextStopLine(engine: NavEngine, modifier: Modifier) {
    val s = engine.stopEtas.firstOrNull() ?: return
    val c = LocalVw.current
    val n = (engine.via.indexOfFirst { it === s.place } + 1).coerceAtLeast(1)
    Row(modifier.clip(RoundedCornerShape(14.dp)).background(c.tile).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(Color(0xFFFF8A00)), contentAlignment = Alignment.Center) {
            Text("$n", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(s.place.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(L.t("Arrive {0}", s.arrive) + " · " + Geo.fmtDist(s.dist, engine.imperial), color = c.sub, fontSize = legible(13f), maxLines = 1)
        }
    }
}

/** Bottom left: hazard badges, then the trip card with the route bar, arrival, time and distance left, and the trip buttons. */
@Composable
private fun TripArea(engine: NavEngine, shareEta: () -> Unit, narrow: Boolean = false, voice: () -> Unit = {}, alignEnd: Boolean = engine.layoutMirrored, centred: Boolean = false, slim: Boolean = false) {
    val c = LocalVw.current
    val inc = engine.incidentAhead
    val cam = engine.camNext
    val eta = engine.eta
    val radarOn = engine.prefs.b(PreferenceKeys.HAZARDRADAR, false)
    if (inc == null && cam == null && eta == null && (!radarOn || engine.radar.isEmpty())) return
    // (the trip card's width, for the hazard radar above it)
    var tripCardWPx by remember { mutableStateOf(0) }
    val mir = alignEnd
    Column(Modifier.padding(start = if (mir || centred) 0.dp else 16.dp, end = if (mir && !centred) 16.dp else 0.dp, bottom = 16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = if (centred) Alignment.CenterHorizontally else if (mir) Alignment.End else Alignment.Start) {
        // hazard radar: the next two miles at a glance (replaces the separate camera and incident badges). Landscape: as wide as the
        // trip card under it (it reached well past it, bijindas #425)
        val radarDens = androidx.compose.ui.platform.LocalDensity.current
        if (radarOn) HazardRadar(engine, if (!narrow && eta != null && tripCardWPx > 0) Modifier.width(with(radarDens) { tripCardWPx.toDp() }) else Modifier)
        else if ((inc != null && engine.alert?.kind != "incident" && engine.alert?.kind != "jam") || (cam != null && !engine.camPopup)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (inc != null && engine.alert?.kind != "incident" && engine.alert?.kind != "jam") HazardBadge("incident", L.t(inc.label), inc.left?.let { "${Geo.fmtDist(it, engine.imperial)} ${L.t("left")}" } ?: Geo.fmtDist(inc.dist, engine.imperial))
            if (cam != null && !engine.camPopup) HazardBadge("camera", engine.camName(), Geo.fmtNear(cam.toDouble(), engine.imperial))
        }
        eta?.let { e ->
            val dc = if (e.noLive) c.text else delayTint(e.delayMin, c.surface)
            val shape = Look.CardShape
            // landscape: the card is only as wide as its contents (figures, then the buttons close by), and the route bar matches that width.
            // portrait: full width, with the buttons under the figures.
            val dens = androidx.compose.ui.platform.LocalDensity.current
            var rowPx by remember { mutableStateOf(0) }
            val rowW = with(dens) { rowPx.toDp() }
            TextSides { Column(Modifier.then(if (narrow) Modifier.fillMaxWidth() else Modifier).onSizeChanged { if (it.width != tripCardWPx) tripCardWPx = it.width }.panel(10.dp, shape, c.surface).animateContentSize()) {
                val barMod = if (narrow) Modifier.fillMaxWidth() else Modifier.width(rowW)
                // "Faster route found" across the top of the card (it was a box of its own floating above it)
                if (narrow || rowPx > 0) Box(barMod) { TripShareStrip(engine) }
                if (narrow || rowPx > 0) FasterStrip(engine, barMod)
                // the route bar across the top of the card, with room to breathe
                // (slim, on a short landscape screen: the thinner bar, and the next stop and fuel cost only where Settings › On an upright
                // screen says to keep them showing, as on the upright sheet)
                if (engine.showRouteBar && (narrow || rowPx > 0)) {
                    RouteBar(engine, barMod.padding(start = if (narrow) 16.dp else 18.dp, end = if (narrow) 16.dp else 18.dp, top = if (narrow) 7.dp else 9.dp, bottom = if (narrow) 2.dp else 4.dp),
                        thin = slim && !engine.prefs.b(PreferenceKeys.SHEET_BAR_FULL, false))
                    Box(barMod.padding(horizontal = 18.dp).height(1.dp).background(c.line))
                }
                // the next stop, when there is one: its name, when you'll get there and how far (d3stiny999, #437)
                if ((narrow || rowPx > 0) && (!slim || engine.prefs.b(PreferenceKeys.SHEET_NEXT_STOP, false))) NextStopLine(engine, barMod.padding(start = if (narrow) 12.dp else 14.dp, end = if (narrow) 12.dp else 14.dp, top = 6.dp))
                // electric: roughly how much battery you'll arrive with (amber under 20%, red under 10%)
                val evPct = engine.evArrivalPct()
                val evStat = evPct != null && engine.evLevelKnown && engine.prefs.b(PreferenceKeys.EV_PCT_CARD, true)
                val evCol = if (evPct == null) c.text else if (evPct < 10) Bad else if (evPct < 20) Warn else Good
                val stats: @Composable () -> Unit = {
                    ImmStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) L.t("+{0} min traffic", e.delayMin) else if (e.noSignal) noSignalWords() else L.t("time left"), dc, compact = slim, readable = slim)
                    ImmStat(e.arrive, L.t("arrival"), c.text, compact = slim, readable = slim)
                    ImmStat(Geo.fmtDist(e.dist, engine.imperial), L.t("to go"), c.text, compact = slim, readable = slim)
                    if (evStat) ImmStat("$evPct%", L.t("battery at arrival") + (if (engine.evHasLearned) " · " + L.t("learned") else ""), evCol, compact = slim, readable = slim)
                }
                // send your arrival time (WhatsApp, a text...): only while stopped, so nobody picks a contact while driving (#213)
                val shareCtx = androidx.compose.ui.platform.LocalContext.current
                val canShare = (engine.fix?.speed ?: 0.0) < 2.0
                val share = { engine.etaShareText()?.let { t ->
                    val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, t)
                    try { shareCtx.startActivity(android.content.Intent.createChooser(i, L.t("Send arrival time")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (x: Exception) { }
                } }
                val buttons: @Composable () -> Unit = {
                    if (canShare) ImmCircle({ share() }, 44.dp) { Icon(Icons.Rounded.Send, L.t("Send arrival time"), tint = c.accent, modifier = Modifier.size(21.dp)) }
                    // electric: chargers along the route from here
                    // (voice and sound moved off the card: sound is a big button at the top right, voice is in Map options > This trip)
                    // add a stop (or see the stops) on the way
                    ImmCircle({ engine.stopsEditor = true }, 44.dp) { Icon(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), tint = c.accent, modifier = Modifier.size(22.dp)) }
                    if (evPct != null) ImmCircle({ engine.showChargers() }, 44.dp) { Icon(Icons.Rounded.EvStation, L.t("Chargers ahead"), tint = Good, modifier = Modifier.size(22.dp)) }
                    Box(Modifier.size(44.dp).shadow(6.dp, btnShape(c.rich, 44.dp)).clip(btnShape(c.rich, 44.dp)).background(Bad).pressClick { engine.endRoute() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, L.t("End route"), tint = Color.White, modifier = Modifier.size(23.dp))
                    }
                }
                if (!narrow) androidx.compose.foundation.layout.BoxWithConstraints(
                    Modifier.widthIn(max = 620.dp).onSizeChanged { rowPx = it.width }
                        .padding(start = 18.dp, end = 12.dp, top = 9.dp, bottom = 10.dp)
                ) {
                    // A landscape screen can still be narrow when split-screen is in use. Keep the figures intact and move
                    // the action buttons below them rather than letting the End route button push the remaining distance away.
                    val nStats = if (evStat) 4 else 3
                    val nButtons = 2 + (if (evPct != null) 1 else 0) + (if (canShare) 1 else 0)
                    val oneLine = maxWidth >= (nStats * 85 + nButtons * 54 + 35).dp
                    if (oneLine) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        stats()
                        Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons() }
                    } else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) { stats() }
                        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(10.dp)) { buttons() }
                    }
                } else androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    // portrait: one compact line (figures, then the buttons), so the card stays low and clear of your arrow. When it can't
                    // all fit (an electric car adds a fourth figure and a fifth button), the buttons go on a line under the figures:
                    // squeezed onto one line the figures ran into each other ("21 min14:1216 km75")
                    val nStats = if (evStat) 4 else 3
                    val nButtons = (if (evPct != null) 3 else 2) + (if (canShare) 1 else 0)
                    val oneLine = maxWidth >= (nStats * 74 + nButtons * 42 + 30).dp
                    val figures: @Composable (Modifier) -> Unit = { m ->
                        // (grouped together on the left: spread across the card they looked stretched out)
                        Row(m, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            ImmStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) L.t("+{0} min", e.delayMin) else L.t("time left"), dc, compact = true)
                            ImmStat(e.arrive, L.t("arrival"), c.text, compact = true)
                            ImmStat(Geo.fmtDist(e.dist, engine.imperial), L.t("to go"), c.text, compact = true)
                            if (evStat) ImmStat("$evPct%", L.t("on arrival") + (if (engine.evHasLearned) " · " + L.t("learned") else ""), evCol, compact = true)
                        }
                    }
                    val smallButtons: @Composable (Modifier) -> Unit = { m ->
                        Row(m, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canShare) ImmCircle({ share() }, 40.dp) { Icon(Icons.Rounded.Send, L.t("Send arrival time"), tint = c.accent, modifier = Modifier.size(19.dp)) }
                            ImmCircle({ engine.stopsEditor = true }, 40.dp) { Icon(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), tint = c.accent, modifier = Modifier.size(20.dp)) }
                            if (evPct != null) ImmCircle({ engine.showChargers() }, 40.dp) { Icon(Icons.Rounded.EvStation, L.t("Chargers ahead"), tint = Good, modifier = Modifier.size(20.dp)) }
                            Box(Modifier.size(40.dp).shadow(6.dp, btnShape(c.rich, 40.dp)).clip(btnShape(c.rich, 40.dp)).background(Bad).pressClick { engine.endRoute() }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, L.t("End route"), tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                    if (oneLine) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        figures(Modifier.weight(1f))
                        smallButtons(Modifier.padding(start = 12.dp))
                    } else Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        figures(Modifier.fillMaxWidth().padding(end = 4.dp))
                        smallButtons(Modifier.align(Alignment.End))
                    }
                }
                // what the trip has cost so far (#316)
                if (!slim || engine.prefs.b(PreferenceKeys.SHEET_FUEL, false)) LiveFuelLine(engine, Modifier.padding(start = if (narrow) 14.dp else 18.dp, end = 12.dp, bottom = 8.dp))
            } }
        }
    }
}

@Composable
private fun ImmCompass(engine: NavEngine) {
    val c = LocalVw.current
    Box(
        (if (LocalInRail.current) Modifier.size(52.dp) else Modifier.size(52.dp).panel(6.dp, btnShape(c.rich, 52.dp), c.surface)).pressClick { engine.compassTap() },
        contentAlignment = Alignment.Center,
    ) {
        if (c.rich) {
            // (Horizon: a needle as in Mapbox's navigation demo, its light half pointing at real north; blue while north stays up)
            val tip = if (engine.northUp) c.accent else c.text
            val tail = c.sub.copy(alpha = 0.7f)
            // (the paths made once for the size; the bearing read only while drawing, so turning redraws without recomposing)
            Box(Modifier.size(28.dp).drawWithCache {
                val w = size.width; val h = size.height; val cx = w / 2f; val cy = h / 2f
                val n = androidx.compose.ui.graphics.Path().apply { moveTo(cx, 0f); lineTo(cx + w * 0.22f, cy); lineTo(cx - w * 0.22f, cy); close() }
                val so = androidx.compose.ui.graphics.Path().apply { moveTo(cx, h); lineTo(cx + w * 0.22f, cy); lineTo(cx - w * 0.22f, cy); close() }
                onDrawBehind { rotate(-engine.compassDeg.toFloat()) { drawPath(so, tail); drawPath(n, tip) } }
            })
        } else {
            Text("N", color = if (engine.northUp) c.accent else c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            // the red mark rides round the edge and always points at real north
            val a = Math.toRadians(-engine.compassDeg)
            Box(Modifier.offset(x = (20 * kotlin.math.sin(a)).dp, y = (-20 * kotlin.math.cos(a)).dp).size(8.dp).clip(CircleShape).background(Bad))
        }
    }
}

/** Speed limit sign beside a large readout of your current speed. */
@Composable
internal fun ImmSpeed(engine: NavEngine) {
    // a clock with the speedometer (Settings › While driving › Clock on the map): on the side away from the screen edge it sits against, so
    // it never pushes the speedometer off the screen. Not on the car screen, which has its own clock (bijindas)
    // (your altitude the same way, furthest out: Settings › Speed & limits › Altitude, #867)
    val clock = !shownCar(engine) && engine.prefs.b(PreferenceKeys.CLOCK_MAP, false)
    val altitude = !shownCar(engine) && engine.prefs.b(PreferenceKeys.ALTITUDE_MAP, false)
    if (clock || altitude) {
        val atTop = LocalSpeedAtTop.current
        val ringSign = engine.prefs.b(PreferenceKeys.SPEEDRING, true) && shownLimit(engine) != null && engine.prefs.b(PreferenceKeys.MAPSPEED, true) && !LocalVw.current.dock
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(if (ringSign && !atTop) 26.dp else 6.dp)) {
            // (together, so the wider gap the limit sign needs is only above the speedometer)
            if (!atTop) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) { if (altitude) MapAltitude(engine); if (clock) MapClock() }
            ImmSpeedOnly(engine)
            if (atTop) { if (clock) MapClock(); if (altitude) MapAltitude(engine) }
        }
        return
    }
    // the phone's battery level with the speedometer on the car screen (Settings › Android Auto › Phone battery), the same way
    // (joel941703-hash #430)
    // (and your height above that, bug67 #907)
    val battery = shownCar(engine) && engine.prefs.b(PreferenceKeys.CAR_PHONE_BATTERY, false) && engine.prefs.s(PreferenceKeys.CAR_BATTERY_AT, "speed") == "speed"
    val carHeight = shownCar(engine) && engine.prefs.b(PreferenceKeys.CAR_ALTITUDE, false)
    if (battery || carHeight) {
        val atTop = LocalSpeedAtTop.current
        val ringSign = engine.prefs.b(PreferenceKeys.SPEEDRING, true) && shownLimit(engine) != null && engine.prefs.b(PreferenceKeys.MAPSPEED, true) && !LocalVw.current.dock
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(if (ringSign && !atTop) 26.dp else 6.dp)) {
            if (!atTop) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) { if (carHeight) MapAltitude(engine); if (battery) PhoneBattery(engine) }
            ImmSpeedOnly(engine)
            if (atTop) { if (battery) PhoneBattery(engine); if (carHeight) MapAltitude(engine) }
        }
        return
    }
    ImmSpeedOnly(engine)
}

/** The phone's battery level in a small pill, with a bolt while it's charging. Read once a minute (a sticky system broadcast, no receiver kept). */
@Composable
internal fun PhoneBattery(engine: NavEngine) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var level by remember { mutableStateOf(-1) }
    var charging by remember { mutableStateOf(false) }
    // (the battery's temperature in tenths of a degree Celsius, desko1973 #891)
    var temp by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            try {
                val i = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                if (i != null) {
                    val lv = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1); val sc = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                    level = if (lv >= 0 && sc > 0) Math.round(lv * 100f / sc) else -1
                    val st = i.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
                    temp = i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0)
                    charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL
                }
            } catch (e: Exception) { }
            kotlinx.coroutines.delay(60_000L)
        }
    }
    if (level < 0) return
    // a bigger number, and a colour that says something: green charging, amber under 30%, red under 15% (joel941703-hash, #451)
    val col = if (charging) Good else if (level <= 15) Bad else if (level <= 30) Warn else c.text
    // (its own size, Settings > Android Auto, #856)
    val base = LocalDensity.current
    val size = engine.prefs.i(PreferenceKeys.CAR_BATTERY_SIZE, 100).coerceIn(60, 200) / 100f
    CompositionLocalProvider(LocalDensity provides Density(base.density * size, base.fontScale)) {
        Row(Modifier.panel(6.dp, RoundedCornerShape(50), c.surface).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd, null, tint = col, modifier = Modifier.size(22.dp))
            Text("$level%", color = col, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
            // (0 is what a phone that doesn't measure it says)
            if (temp != 0 && engine.prefs.b(PreferenceKeys.CAR_PHONE_TEMP, false)) {
                Box(Modifier.padding(horizontal = 8.dp).size(1.5.dp, 18.dp).background(c.sub.copy(alpha = 0.45f)))
                Text(com.headunit.launcher.PhoneHeat.text(temp, isImperial(engine.prefs)), color = when (com.headunit.launcher.PhoneHeat.level(temp)) { 2 -> Bad; 1 -> Warn; else -> c.text },
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/**
 * Your height above sea level in a small pill, from the GPS chip's own messages, listened to only while it's on the screen. A device that
 * doesn't pass those on gets the height of the ground from the map's terrain instead. Nothing until a height is known.
 */
@Composable
private fun MapAltitude(engine: NavEngine) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val imperial = engine.imperial
    var shown by remember(imperial) { mutableStateOf<Int?>(null) }
    // (the height evened out, and when the last message came; not screen state: they change every second)
    val now = remember(imperial) { doubleArrayOf(Double.NaN, 0.0) }
    fun heard(m: Double, k: Double) {
        now[0] = if (now[0].isNaN() || Math.abs(m - now[0]) > 60.0) m else now[0] + (m - now[0]) * k
        val s = com.headunit.launcher.SeaLevel.shown(now[0], shown, imperial)
        if (s != shown) shown = s
    }
    androidx.compose.runtime.DisposableEffect(imperial) {
        val lm = ctx.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
        val l = android.location.OnNmeaMessageListener { line, _ ->
            com.headunit.launcher.SeaLevel.ofNmea(line)?.let { now[1] = android.os.SystemClock.elapsedRealtime().toDouble(); heard(it, 0.25) }
        }
        try { lm?.addNmeaListener(l, android.os.Handler(android.os.Looper.getMainLooper())) } catch (e: Exception) { }
        onDispose { try { lm?.removeNmeaListener(l) } catch (e: Exception) { } }
    }
    LaunchedEffect(imperial) {
        var at: com.headunit.launcher.LL? = null
        while (true) {
            delay(8_000L)
            val p = engine.fix?.pos ?: continue
            if (android.os.SystemClock.elapsedRealtime() - now[1] < 20_000.0 || at?.let { Geo.dist(it, p) < 40.0 } == true) continue
            // (from the tiles kept for it, or fetched once for each area; asked for as two points, the fewest it takes)
            val h = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.headunit.launcher.Elevation.heights(listOf(p, p), engine.online())?.firstOrNull() } ?: continue
            at = p; heard(h, 0.7)
        }
    }
    val n = shown ?: return
    Row(Modifier.panel(6.dp, RoundedCornerShape(50), c.surface).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Terrain, L.t("Altitude"), tint = c.sub, modifier = Modifier.size(20.dp))
        Text(com.headunit.launcher.SeaLevel.text(n, imperial, L.locale), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 5.dp))
    }
}

/** The time now, in a small pill (12 or 24-hour as Settings › Units › Clock). Ticks over on the minute. */
@Composable
private fun MapClock() {
    val c = LocalVw.current
    var now by remember { mutableStateOf(com.headunit.launcher.Clock.hm(System.currentTimeMillis())) }
    LaunchedEffect(Unit) {
        while (true) {
            val ms = System.currentTimeMillis()
            now = com.headunit.launcher.Clock.hm(ms)
            kotlinx.coroutines.delay(60_000L - ms % 60_000L + 50L)
        }
    }
    Box(Modifier.panel(6.dp, RoundedCornerShape(50), c.surface).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(now, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ImmSpeedOnly(engine: NavEngine) {
    // the size from Settings (100% = the standard size): it's laid out at that size, so it keeps clear of the edges and other cards
    // (the phone's Speedometer size only: on the car screen CarOverlay already applies the car's own, and the phone's on top of it
    // made the car's speedometer smaller on every car screen, CroniX-Business #681)
    val pct = if (shownCar(engine)) 100 else engine.prefs.i(PreferenceKeys.SPEED_SIZE, 100).coerceIn(50, 200)
    if (pct == 100) { SpeedWithNext(engine); return }
    val base = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(base.density * pct / 100f, base.fontScale),
    ) { SpeedWithNext(engine) }
}

/**
 * True where the speed sits at the top of the screen (Android Auto's Top right): what goes with it then hangs below it instead
 * of standing on top, the next limit under the speedometer and the limit sign on the ring's bottom corner, so the speedometer
 * itself stays right up in the corner.
 */
internal val LocalSpeedAtTop = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * On the car screen: whether the coming limits go on top of the speedometer for want of room beside it ([onTop]), and where to tell how
 * wide the speedometer itself is ([own]) and the limits beside it ([beside]), in pixels.
 */
internal class SpeedRoom(val onTop: Boolean, val own: (Int) -> Unit, val beside: (Int) -> Unit)
internal val LocalSpeedRoom = androidx.compose.runtime.compositionLocalOf<SpeedRoom?> { null }
@Composable
private fun SpeedOwn(engine: NavEngine) {
    val r = LocalSpeedRoom.current
    if (r == null) SpeedBlock(engine) else Box(Modifier.onSizeChanged { r.own(it.width) }) { SpeedBlock(engine) }
}

/** The speed, with the next speed limit on the route (when it changes within about half a mile) small above it. */
@Composable
private fun SpeedWithNext(engine: NavEngine) {
    val atTop = LocalSpeedAtTop.current
    val nx = shownNext(engine)
    // (the compact pill on the car carries the next limit inside it: a second chip stacked on the pill looked like two odd bits)
    if (nx == null || !engine.prefs.b(PreferenceKeys.NEXT_LIMIT, true) || carCompactSpeed(engine)) { SpeedOwn(engine); return }
    val c = LocalVw.current
    val k = if (engine.imperial) 2.23694 else 3.6
    // with the speedometer ring, the limit sign pokes up above the ring's top corner: the gap leaves room for it, so the two
    // don't overlap (on the car screen they did)
    val ringSign = engine.prefs.b(PreferenceKeys.SPEEDRING, true) && shownLimit(engine) != null && engine.prefs.b(PreferenceKeys.MAPSPEED, true) && !carCompactSpeed(engine) && !c.dock
    // (on the car screen the upcoming limit follows Speed-limit sign size, like the main sign: it was small on an 8-inch screen)
    val ls = if (shownCar(engine)) engine.prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).coerceIn(80, 170) / 100f else 1f
    val dNext = LocalDensity.current
    // (several close together, #719: a list beside the upright speed capsule on a wide screen, a row above the speed otherwise. A big
    // sign on the car screen leaves room for two)
    val later = shownLater(engine).let { if (ls > 1.2f) it.take(1) else it }
    if (later.isNotEmpty() && c.dock && LocalDockSpeed.current == 0 && !atTop && LocalSpeedRoom.current?.onTop != true) { LimitsBeside(engine, nx, later, k, ls); return }
    Column(horizontalAlignment = if (LocalDockSpeed.current == 1) Alignment.Start else Alignment.End, verticalArrangement = Arrangement.spacedBy(if (ringSign) 26.dp else 6.dp)) {
        if (atTop) SpeedOwn(engine)
        CompositionLocalProvider(LocalDensity provides Density(dNext.density * ls, dNext.fontScale)) { if (later.isNotEmpty()) LimitsRow(engine, nx, later, k) else Row(
            Modifier.panel(6.dp, RoundedCornerShape(20.dp), c.surface).padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val num = "${(Math.round(nx.first * k / 5.0) * 5)}"
            // the same kind of sign as the main one: the red ring, or the black-bordered board in the US and Canada
            // (drawn exactly like the main sign, just smaller)
            LimitSignFace(num.toInt(), engine.limitSignStyle, if (engine.limitSignStyle != "round") 40.dp else 36.dp)
            Text(L.t("in {0}", Geo.fmtDist(nx.second, engine.imperial)), color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        } }
        if (!atTop) SpeedOwn(engine)
    }
}

/** The coming limits in a row, nearest first, each with how far it is under it. */
@Composable
private fun LimitsRow(engine: NavEngine, first: Pair<Double, Double>, later: List<Pair<Double, Double>>, k: Double) {
    val c = LocalVw.current; val board = engine.limitSignStyle != "round"
    Row(Modifier.panel(6.dp, RoundedCornerShape(20.dp), c.surface).padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        for (i in 0..later.size) {
            val n = if (i == 0) first else later[i - 1]
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LimitSignFace((Math.round(n.first * k / 5.0) * 5).toInt(), engine.limitSignStyle, (if (i == 0) 38.dp else 31.dp) + if (board) 4.dp else 0.dp)
                Text(Geo.fmtDist(n.second, engine.imperial), color = if (i == 0) c.text else c.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** The coming limits in a list beside the speed, on the side towards the middle of the screen. */
@Composable
private fun LimitsBeside(engine: NavEngine, first: Pair<Double, Double>, later: List<Pair<Double, Double>>, k: Double, ls: Float) {
    val c = LocalVw.current; val board = engine.limitSignStyle != "round"; val d = LocalDensity.current
    val room = LocalSpeedRoom.current
    var onLeft by remember { mutableStateOf(engine.mirrored) }
    Row(Modifier.onGloballyPositioned { lc ->
        val rootW = lc.findRootCoordinates().size.width
        if (rootW > 0) { val left = lc.positionInRoot().x + lc.size.width / 2f < rootW / 2f; if (left != onLeft) onLeft = left }
    }, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onLeft) SpeedOwn(engine)
        CompositionLocalProvider(LocalDensity provides Density(d.density * ls, d.fontScale)) { Column(Modifier.onSizeChanged { q -> room?.beside(q.width + with(d) { 8.dp.roundToPx() }) }.panel(6.dp, RoundedCornerShape(20.dp), c.surface).padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0..later.size) {
                val n = if (i == 0) first else later[i - 1]
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) { LimitSignFace((Math.round(n.first * k / 5.0) * 5).toInt(), engine.limitSignStyle, (if (i == 0) 36.dp else 31.dp) + if (board) 4.dp else 0.dp) }
                    Text(Geo.fmtDist(n.second, engine.imperial), color = if (i == 0) c.text else c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        } }
        if (!onLeft) SpeedOwn(engine)
    }
}

/** The compact speedometer is picked for the Android Auto screen (Settings > Android Auto > Speedometer style). */
@Composable @androidx.compose.runtime.ReadOnlyComposable
private fun carCompactSpeed(engine: NavEngine): Boolean = shownCar(engine) && engine.prefs.s(PreferenceKeys.CAR_SPEED_STYLE, "app") == "compact"

/**
 * The compact speedometer for the car screen: one small dark pill with the limit sign (when the limit is known) and your speed
 * beside it, or just a circle with your speed. Much smaller than the ring, so it tucks into a corner. It follows day and night
 * like the other cards (pc4096: the always-black pill was jarring and the amber and red speeds didn't suit it).
 */
@Composable
private fun SpeedPill(engine: NavEngine, show: Boolean, k: Double) {
    val c = LocalVw.current
    val lim = shownLimit(engine)
    Row(
        Modifier.height(60.dp).widthIn(min = 60.dp).panel(6.dp, RoundedCornerShape(30.dp), c.surface).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        // (Big speed limit sign: the sign fills the pill's height and your speed is smaller beside it)
        val swap = lim != null && show && engine.prefs.b(PreferenceKeys.SPEED_SWAP, false)
        if (lim != null) SpeedLimitSign(engine, if (swap) 54.dp else 48.dp)
        // (the same width with or without the sign, so the pill doesn't change size as the figures do)
        if (show) Column(Modifier.widthIn(min = if (swap) 38.dp else 48.dp).padding(horizontal = if (lim != null) 6.dp else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // (the number alone, as big as the pill has room for: with the unit under it, it was half the size and hard to read at a glance, #758)
            val num = "${Math.round((shownSpeed(engine) ?: 0.0) * k)}"
            Text(num, color = speedTint(engine) ?: c.text, fontSize = if (swap) 24.sp else if (num.length >= 3) 30.sp else 35.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
        // the next limit on the route, in the same pill after a thin line: a smaller sign with how far it is under it
        val nx = shownNext(engine)
        if (nx != null && engine.prefs.b(PreferenceKeys.NEXT_LIMIT, true)) {
            Box(Modifier.padding(start = if (lim != null || show) 4.dp else 0.dp, end = 8.dp).width(1.dp).height(34.dp).background(c.sub.copy(alpha = 0.35f)))
            Column(Modifier.padding(end = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                val num = "${(Math.round(nx.first * k / 5.0) * 5)}"
                LimitSignFace(num.toInt(), engine.limitSignStyle, if (engine.limitSignStyle != "round") 34.dp else 30.dp)
                Text(Geo.fmtDist(nx.second, engine.imperial), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/**
 * The speedometer and limit sign, with their figures sized by the speedometer size alone. The text size settings (Android Auto's
 * Text size, the app's own) made the speed and "km/h" bigger while the ring and sign stayed the same, so they spilled out of them
 * (Dotancom, #517).
 */
@Composable
private fun SpeedBlock(engine: NavEngine) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, 1f)) { SpeedBlockFixedText(engine) }
}

@Composable
private fun SpeedBlockFixedText(engine: NavEngine) {
    val c = LocalVw.current
    val show = engine.prefs.b(PreferenceKeys.MAPSPEED, true)
    val lim = shownLimit(engine)
    if (lim == null && !show) return
    val k = if (engine.imperial) 2.23694 else 3.6
    if (carCompactSpeed(engine)) { SpeedPill(engine, show, k); return }
    if (c.dock) { DockSpeed(engine); return }
    // swapped round (Settings > Speed display > Big speed limit sign): only with a limit known, else the speedometer as usual
    if (show && lim != null && engine.prefs.b(PreferenceKeys.SPEED_SWAP, false)) { SwappedSpeed(engine, k); return }
    // the Horizon theme: the limit sign on top of a dark block with your speed in it, as in Mapbox's navigation demo
    if (c.rich) {
        Column(Modifier.width(78.dp).panel(8.dp, RoundedCornerShape(20.dp), c.surface).padding(top = if (lim != null) 7.dp else 8.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (lim != null) SpeedLimitSign(engine, 64.dp)
            if (show) {
                Text("${Math.round((shownSpeed(engine) ?: 0.0) * k)}", color = speedTint(engine) ?: c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.padding(top = if (lim != null) 4.dp else 0.dp))
                Text(if (engine.imperial) "mph" else "km/h", color = c.sub, fontSize = 12.sp, maxLines = 1)
            }
        }
        return
    }
    if (engine.prefs.b(PreferenceKeys.SPEEDRING, true)) { SpeedRing(engine, show, k); return }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Keep the speed cluster in the same screen position, but mirror the sign's
        // relationship to the speed readout for left-hand-drive layouts.
        if (show && engine.mirrored && !shownCar(engine) && lim != null) SpeedLimitSign(engine, 70.dp)
        if (show) Column(
            Modifier.width(78.dp).panel(8.dp, RoundedCornerShape(24.dp), c.surface).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${Math.round((shownSpeed(engine) ?: 0.0) * k)}", color = speedTint(engine) ?: c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(if (engine.imperial) "mph" else "km/h", color = c.sub, fontSize = 12.sp)
        }
        if (lim != null && !(show && engine.mirrored && !shownCar(engine))) SpeedLimitSign(engine, 70.dp)
    }
}

/**
 * The speed limit sign big, where the speedometer usually is, and your speed small on its inner top corner, where the sign
 * usually is (ole1993: the limit matters more to him than his own speed). The speed still turns amber and red near and over
 * the limit.
 */
@Composable
private fun SwappedSpeed(engine: NavEngine, k: Double) {
    val c = LocalVw.current
    Box(contentAlignment = Alignment.Center) {
        // (the ring's space, so the layout is the same size as usual; the sign itself is drawn last, below, so it's always in front)
        Box(Modifier.size(104.dp))
        // (on the side towards the middle of the screen, worked out as for the usual layout, so it never runs off the edge)
        val carNow = shownCar(engine)
        var onLeftHalf by remember { mutableStateOf(engine.mirrored && !carNow) }
        Box(Modifier.matchParentSize().onGloballyPositioned { lc ->
            val rootW = lc.findRootCoordinates().size.width
            if (rootW > 0) {
                val left = lc.positionInRoot().x + lc.size.width / 2f < rootW / 2f
                if (left != onLeftHalf) onLeftHalf = left
            }
        })
        val signRight = LocalSpeedDemo.current?.onLeft ?: onLeftHalf
        val atTop = LocalSpeedAtTop.current
        Column(
            Modifier.align(if (atTop) (if (signRight) Alignment.BottomEnd else Alignment.BottomStart) else if (signRight) Alignment.TopEnd else Alignment.TopStart)
                .offset(x = if (signRight) 26.dp else (-26).dp, y = if (atTop) 14.dp else (-14).dp)
                .size(56.dp).panel(8.dp, CircleShape, c.surface),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            val num = "${Math.round((shownSpeed(engine) ?: 0.0) * k)}"
            Text(num, color = speedTint(engine) ?: c.text, fontSize = if (num.length >= 3) 17.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, lineHeight = 20.sp)
            Text(if (engine.imperial) "mph" else "km/h", color = c.sub, fontSize = 9.sp, maxLines = 1, lineHeight = 10.sp)
        }
        // the speed limit sign last, so it's always in front of the speed circle where the two meet
        Box(Modifier.size(104.dp).zIndex(1f), contentAlignment = Alignment.Center) { SpeedLimitSign(engine, 100.dp) }
    }
}

/**
 * Speedometer ring: a glowing arc that fills towards the limit and warms to amber, then red, as you near or pass it,
 * with your speed in the middle and the limit sign tucked against it.
 */
@Composable
private fun SpeedRing(engine: NavEngine, show: Boolean, k: Double) {
    val c = LocalVw.current
    val lim = shownLimit(engine)
    val sp = shownSpeed(engine) ?: 0.0
    val full = if (lim != null && lim > 0) lim * 1.2 else 31.3          // the ring is full at 20% over the limit (or 70 mph with no limit)
    val target = (sp / full).toFloat().coerceIn(0f, 1f)
    val frac by androidx.compose.animation.core.animateFloatAsState(target, androidx.compose.animation.core.tween(350), label = "ring")
    val ratio = if (lim != null && lim > 0 && !shownEstimated(engine)) (sp / lim).toFloat() else 0f
    val col = when {
        shownOver(engine) || ratio > 1.04f -> Bad
        ratio >= 0.9f -> androidx.compose.ui.graphics.lerp(Warn, Bad, ((ratio - 0.9f) / 0.14f).coerceIn(0f, 1f))
        else -> c.accent
    }
    val arcCol by androidx.compose.animation.animateColorAsState(col, androidx.compose.animation.core.tween(400), label = "ringCol")
    Box(contentAlignment = Alignment.Center) {
        if (show) Box(Modifier.size(104.dp).panel(10.dp, CircleShape, c.surface), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                val sw = 7.dp.toPx()
                val inset = sw / 2 + 4.dp.toPx()
                val tl = Offset(inset, inset)
                val sz = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
                val cap = androidx.compose.ui.graphics.drawscope.Stroke(width = sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawArc(c.tile, 135f, 270f, false, tl, sz, style = cap)
                if (frac > 0.005f) {
                    // a soft glow under the arc, then the arc itself
                    drawArc(arcCol.copy(alpha = 0.28f), 135f, 270f * frac, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw * 2.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawArc(arcCol, 135f, 270f * frac, false, tl, sz, style = cap)
                }
                // a tick where the limit sits on the ring
                if (lim != null && lim > 0) {
                    val ang = Math.toRadians(135.0 + 270.0 * (lim / full).coerceIn(0.0, 1.0))
                    val r0 = sz.width / 2 - sw; val r1 = sz.width / 2 + sw
                    val cx = size.width / 2; val cy = size.height / 2
                    drawLine(c.text.copy(alpha = 0.7f), Offset(cx + (kotlin.math.cos(ang) * r0).toFloat(), cy + (kotlin.math.sin(ang) * r0).toFloat()),
                        Offset(cx + (kotlin.math.cos(ang) * r1).toFloat(), cy + (kotlin.math.sin(ang) * r1).toFloat()), 2.5.dp.toPx())
                }
            }
            // the number sits exactly in the middle of the ring; the unit goes in the gap at the bottom of the arc
            val num = "${Math.round(sp * k)}"
            Text(num, color = speedTint(engine) ?: c.text, fontSize = if (num.length >= 3) 27.sp else 33.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false), lineHeight = 33.sp,
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both)))
            Text(if (engine.imperial) "mph" else "km/h", color = c.sub, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp))
        }
        // The limit sign goes on the speed's inner side, so it never runs off the screen: the left normally, the right when the
        // app is mirrored for left-hand drive (the speed is then on the left edge), in the app and on Android Auto.
        // (decided by where the speed really is on screen: with the speed set to the right on a left-hand-drive layout, the
        // sign went off the right edge, GitHub)
        val carNow = shownCar(engine)
        var onLeftHalf by remember { mutableStateOf(engine.mirrored && !carNow) }
        Box(Modifier.matchParentSize().onGloballyPositioned { lc ->
            val rootW = lc.findRootCoordinates().size.width
            if (rootW > 0) {
                val cx = lc.positionInRoot().x + lc.size.width / 2f
                val left = cx < rootW / 2f
                if (left != onLeftHalf) onLeftHalf = left
            }
        })
        // (the Settings preview says which side its speedometer is on: it isn't laid out across the whole screen)
        val signRight = LocalSpeedDemo.current?.onLeft ?: onLeftHalf
        // (on the ring's top corner; its bottom corner where the speed is at the top of the screen)
        val atTop = LocalSpeedAtTop.current
        // (the car screen's own sign size, 80 to 170%; the sign grows outwards from the ring's corner, so it moves out a little too)
        val ls = if (shownCar(engine)) engine.prefs.i(PreferenceKeys.CAR_LIMIT_SIZE, 100).coerceIn(80, 170) / 100f else 1f
        val extra = ((ls - 1f) * 25f).dp
        if (lim != null) Box(
            Modifier.align(if (!show) Alignment.Center else if (atTop) (if (signRight) Alignment.BottomEnd else Alignment.BottomStart) else if (signRight) Alignment.TopEnd else Alignment.TopStart)
                .offset(x = if (!show) 0.dp else if (signRight) 30.dp + extra else (-30).dp - extra, y = if (!show) 0.dp else if (atTop) 18.dp + extra else (-18).dp - extra)
        ) {
            // (the upright North American board is narrower than the round sign, so it gets a little more height to stay readable)
            SpeedLimitSign(engine, (if (!show) 70.dp else if (engine.limitSignStyle != "round") 58.dp else 50.dp) * ls)
        }
    }
}

/** What the badge beside the distance says: "Exit 44", or "Exit Rzeszów Wschód" where junctions have names
 *  (unless it goes on a line of its own: [below]), or just "Exit"; blank when it's no exit. */
private fun exitLabel(t: com.headunit.launcher.TurnInfo, ukSign: Boolean, below: Boolean = false): String =
    if (t.exitNo.isNotBlank()) L.t("Exit {0}", t.exitNo) else if (ukSign && Geo.isExit(t.maneuver)) L.t("Exit") + (if (t.exitName.isNotBlank() && !below) " " + t.exitName else "") else ""

@Composable
private fun ExitBadge(t: com.headunit.launcher.TurnInfo, ukSign: Boolean, modifier: Modifier = Modifier, below: Boolean = false, tooLong: () -> Unit = {}) {
    val label = exitLabel(t, ukSign, below).ifBlank { return }
    val shape = RoundedCornerShape(5.dp)
    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
        onTextLayout = { if (it.hasVisualOverflow && !below && t.exitName.isNotBlank()) tooLong() },
        modifier = modifier.clip(shape).background(Color(0xFF202124)).border(1.dp, Color.White.copy(alpha = 0.9f), shape).padding(horizontal = 7.dp, vertical = 3.dp))
}

@Composable
internal fun ImmTurnCard(
    engine: NavEngine, t: com.headunit.launcher.TurnInfo, compact: Boolean = false,
    /** Android Auto: no written lane advice under the lane arrows (the arrows already say it). */
    car: Boolean = false,
    /** Android Auto with the turn still far off: just one line (arrow, distance, road), so more of the map shows. */
    slim: Boolean = false,
    /** Extra row along the bottom of the card (Android Auto puts the hazards ahead there). */
    footer: (@Composable () -> Unit)? = null,
) { TextSides {
    // (off the GPX track being driven: the way back to it, in the card's place, #885)
    // (parked at a stop: where the trip goes next, until you drive off, #877)
    engine.stopPause?.let { StopPauseCard(engine, it, car, car || compact); return@TextSides }
    engine.offTrack?.let { OffTrackCard(engine, it, car || compact); return@TextSides }
    // (24: rounder again; 20 looked a little square)
    val shape = Look.CardShape
    // Settings › Screen › App theme › Horizon: a flat card with no edge, its colour blue unless another is picked (see below), and the
    // distance's unit smaller than its number
    val rich = LocalVw.current.rich
    // Horizon: the arrow in its own darker tile, the lanes in a panel inside the card, and the turn after on a mini card tucked under its corner
    val dock = LocalVw.current.dock && (!compact || car)
    val frac = ((450.0 - t.dist) / 450.0).coerceIn(0.0, 1.0).toFloat()
    // living card: it grows a touch and starts to glow as the turn comes up, and pulses in the last 80 m
    val alive = engine.prefs.b(PreferenceKeys.LIVECARD, true)
    val near = alive && t.dist < 300.0
    val grow by androidx.compose.animation.core.animateFloatAsState(if (near) 1f + 0.035f * frac else 1f, androidx.compose.animation.core.tween(400), label = "grow")
    val glow by androidx.compose.animation.core.animateFloatAsState(if (near) (0.25f + 0.55f * frac) else 0f, androidx.compose.animation.core.tween(500), label = "glow")
    // only runs in the last 80 m, so the screen isn't redrawn constantly the rest of the time
    // read only while drawing, so the pulse repaints the card without recomposing it 60 times a second
    val pulse = rememberPulse(alive && t.dist < 80.0, 650)
    val glowCol = Color(0xFF7FFFE6)
    // Settings › sizes › Turn arrow size and Turn card height (ZarulOfficial #317): the arrow on its own, and how much room there
    // is above and below the writing (70% is a tight card, 130% a roomy one)
    val arrowK = engine.prefs.i(if (car) PreferenceKeys.CAR_TURN_ARROW else PreferenceKeys.TURN_ARROW, 100).coerceIn(80, 200) / 100f
    val padK = (1f + (engine.prefs.i(if (car) PreferenceKeys.CAR_TURN_HEIGHT else PreferenceKeys.TURN_HEIGHT, 100).coerceIn(70, 130) / 100f - 1f) * 2.5f).coerceIn(0.25f, 1.75f)
    // Settings › Map look › Turn card colour: all with white writing. "Match road signs": the colours of the country's signs for
    // the road you're on (motorway or not), fading across when that changes (desko1973 #431)
    val (teal0, deep0) = turnCardPair(engine)
    val Teal by androidx.compose.animation.animateColorAsState(teal0, androidx.compose.animation.core.tween(900), label = "cardTop")
    val TealDeep by androidx.compose.animation.animateColorAsState(deep0, androidx.compose.animation.core.tween(900), label = "cardDeep")
    val ukSign = engine.prefs.b(PreferenceKeys.UKSIGNS, true) && (t.sign.isNotBlank() && t.sign != t.street || Geo.isExit(t.maneuver) || t.exitNo.isNotBlank())
    // (worked out once per sign, not on every distance update)
    val signPlaces = remember(t.sign, t.street, ukSign) { if (ukSign) junctionSignPlaces(t.sign, t.street) else "" }
    var placesBelow by remember(signPlaces) { mutableStateOf(false) }
    // (a junction's name too long for the badge: on its own line, above the places on the sign)
    var exitBelow by remember(t.exitName) { mutableStateOf(t.exitName.length > 18) }
    val exitLine = if (exitBelow && ukSign && t.exitNo.isBlank() && Geo.isExit(t.maneuver)) t.exitName else ""
    // (a roundabout's exit beside a wide distance and the time to it: cut to "3rd", so it goes on a line of its own there)
    var tagBelow by remember(t.tag) { mutableStateOf(false) }
    val rowBg = TealDeep
    val thenIcon = t.thenManeuver != null && engine.prefs.s(PreferenceKeys.THEN_STYLE, "row") == "icon"
    // (Horizon: the mini card under it grows with it, so the two stay together)
    val growing = Modifier.graphicsLayer { scaleX = grow; scaleY = grow; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f) }
    Column(if (dock) growing else Modifier) {
    Column(
        Modifier.fillMaxWidth()
            // (grows from its top middle, evenly both ways: grown from its left edge, a card the full width of an upright phone went off
            // the right of the screen as the turn came up)
            .then(if (dock) Modifier else growing)
            // (the glow's shadow, colour and edge: each read only while drawing, or the whole card was put together again at every step of it,
            // all the way through the last 300 m, #740)
            .graphicsLayer {
                shadowElevation = (if (compact) 5f else 12f + 14f * glow).dp.toPx()
                this.shape = shape; clip = true
                ambientShadowColor = glowCol; spotShadowColor = glowCol
            }
            .clip(shape)
            .drawBehind { drawRect(androidx.compose.ui.graphics.lerp(Teal, Color(0xFF14C9A6), 0.35f * glow)) }
            // (Horizon: a flat card, as Mapbox's navigation demo has it; the edge only shows as the turn comes up)
            .drawWithCache {
                // (twice as wide along the very edge: the half outside the card is cut off by the clip above. Whole pixels, as a border is)
                val edge = shape.createOutline(size, layoutDirection, this)
                val pen = androidx.compose.ui.graphics.drawscope.Stroke(2f * kotlin.math.ceil((if (rich || dock) 1.dp else 1.5.dp).toPx()))
                onDrawWithContent {
                    drawContent()
                    val a = (if (rich || dock) 0f else 0.18f) + 0.25f * glow
                    if (a > 0f) drawOutline(edge, Color.White.copy(alpha = a), style = pen)
                }
            }
            .drawWithContent {
                drawContent()
                val pv = pulse.value
                if (pv > 0.01f) {
                    drawRect(Color.White.copy(alpha = 0.10f * pv))
                    val sw = (1.5f + 1.5f * pv) * density
                    drawRoundRect(Color.White.copy(alpha = 0.45f * glow * pv), topLeft = Offset(sw / 2, sw / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius((if (dock) 30.dp else 24.dp).toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                }
            }
            .animateContentSize()
            // tap for the list of every turn on the route
            .clickable { engine.itineraryOpen = true },
    ) {
        // the progress bar's space is always at the bottom of the card: with nothing else under the writing, the writing sat higher
        // than the middle of the card, so the room above and below it is balanced (desko1973, #448)
        // (Horizon: with nothing else under the writing and the turn still far off, no space is kept for it, as it was an empty strip; the
        // card grows by that much when the bar starts)
        val noBar = dock && frac <= 0f && (slim || t.lanes == null && t.laneAdvice == null)
        val barSpace = if (noBar) 0.dp else 5.dp * padK.coerceAtMost(1f) + 4.dp + 9.dp * padK.coerceIn(0.5f, 1.2f)
        if (slim) Row(Modifier.padding(start = 14.dp, end = 14.dp,
            top = 9.dp * padK + (if (footer == null) barSpace / 2 else 0.dp), bottom = (9.dp * padK - (if (footer == null) barSpace / 2 else 0.dp)).coerceAtLeast(0.dp)), verticalAlignment = Alignment.CenterVertically) {
            ManeuverArrow(t.maneuver, Geo.maneuverAngle(t.maneuver), Modifier.size(34.dp * arrowK), roundaboutExit = t.exit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = roundaboutTurn(t.rbIn, t.rbOut), sides = if (t.maneuver.startsWith("ROUNDABOUT", true)) roundaboutArms(t.rbIn, t.rbOut, t.rbExits) else t.sides)
            // (a motorway exit still far off: its number and the places on its sign too, #730)
            Column(Modifier.padding(start = 10.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RollText(Geo.fmtNear(t.dist, engine.imperial), Color.White, 25.sp, fontWeight = FontWeight.Bold)
                    ExitBadge(t, ukSign, Modifier.padding(start = 10.dp), exitBelow) { exitBelow = true }
                    // (with the places underneath, the road's number says enough: its name was cut short beside the exit)
                    val no = if (signPlaces.isNotEmpty() && engine.ukRoadBadges) roadRefRx.find(t.street)?.value else null
                    RoadLine(no ?: if (t.landmark.isNotBlank()) t.landmark + (if (t.street.isNotBlank()) " · " + t.street else "") else t.street, engine.ukRoadBadges, 16.sp, Modifier.padding(start = 10.dp), ref = if (t.landmark.isBlank()) t.ref else "", lines = if (car) 2 else 1)
                }
                if (t.secs >= 300) Text(Geo.fmtDur(t.secs.toDouble()) + " · " + com.headunit.launcher.Clock.hm(System.currentTimeMillis() + t.secs * 1000L), color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, maxLines = 1)
                if (signPlaces.isNotEmpty() || exitLine.isNotEmpty()) Text(listOf(exitLine, signPlaces).filter { it.isNotEmpty() }.joinToString(" · "), color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = if (car) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
        // anything under the writing (the Then line, lanes, lane advice, hazards): if not, the room above and below is balanced
        val laneOn = engine.prefs.b(PreferenceKeys.LANE_STRIP, true)
        // (the road picture under the card, or the small strip: "hero" and "modern", earlier pictures, show as the road picture now, #575)
        val bigLanes = engine.prefs.s(PreferenceKeys.LANE_STYLE, "hero") != "classic"
        val heroOn = !car && laneOn && bigLanes && (t.lanes?.lanes?.size ?: 0) >= 2 && t.laneDist < 900.0
        val hasBelow = ((!compact || car) && t.thenManeuver != null && !thenIcon && !dock) || ((!compact || car) && laneOn && t.lanes != null) ||
            (!compact && !heroOn && !(car && t.lanes != null && laneOn) && t.laneAdvice != null) || footer != null
        val topB = (if (compact) 9.dp else if (dock) 12.dp else 16.dp) * padK
        val botB = (if (compact) 8.dp else if (dock) (if (noBar) 12.dp else 6.dp) else 12.dp) * padK
        val shift = if (hasBelow) 0.dp else ((botB + barSpace - topB) / 2).coerceIn(0.dp, botB)
        Row(Modifier.padding(start = if (compact || dock) 12.dp else 18.dp, end = if (compact) 12.dp else 16.dp, top = topB + shift, bottom = botB - shift), verticalAlignment = Alignment.CenterVertically) {
            Box(if (dock) Modifier.size((if (compact) 60.dp else if (car) 72.dp else 90.dp) * arrowK).clip(RoundedCornerShape(if (car) 19.dp else 22.dp)).background(TealDeep) else Modifier, contentAlignment = Alignment.Center) {
                ManeuverArrow(t.maneuver, Geo.maneuverAngle(t.maneuver), Modifier.size((if (compact) 42.dp else if (dock && car) 55.dp else if (dock) 68.dp else 60.dp) * arrowK).then(if (dock) Modifier.centredArrow(t.maneuver, t.sides) else Modifier), roundaboutExit = t.exit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = roundaboutTurn(t.rbIn, t.rbOut), exitNumber = t.exit, sides = if (t.maneuver.startsWith("ROUNDABOUT", true)) roundaboutArms(t.rbIn, t.rbOut, t.rbExits) else t.sides)
            }
            Column(Modifier.padding(start = if (compact) 9.dp else 16.dp).weight(1f)) {
                // at traffic lights or a stop sign: that in big ("At the lights"), and the distance moves down beside the road name
                val lmk = t.landmark.isNotBlank()
                val chipsRow: @Composable () -> Unit = {
                    if (!tagBelow && t.tag.isNotBlank() && t.tag != exitLabel(t, ukSign, exitBelow)) Text(t.tag, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                        onTextLayout = { if (it.hasVisualOverflow) tagBelow = true },
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 7.dp, vertical = 2.dp))
                    if (!ukSign && t.sign.isNotBlank() && t.sign != t.street) Text(t.sign, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 130.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1E8E55)).padding(horizontal = 7.dp, vertical = 2.dp))
                    // Keep the exit number visually separate from the green/yellow A-road number badge.
                    ExitBadge(t, ukSign, below = exitBelow) { exitBelow = true }
                }
                if (lmk) Text(t.landmark, color = Color.White, fontSize = if (compact) 24.sp else 31.sp, fontWeight = FontWeight.Bold, maxLines = if (car) 2 else 1, overflow = TextOverflow.Ellipsis)
                // the distance and the exit (roundabout exit, motorway junction, sign) on the top line; the road number and street underneath (#511)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // (Horizon: the number big and the unit smaller beside it, "0.2 mi")
                    val distText = Geo.fmtNear(t.dist, engine.imperial)
                    val unitAt = if ((rich || dock) && distText.first().isDigit()) distText.lastIndexOf(' ') else -1
                    if (unitAt > 0) Row(verticalAlignment = Alignment.Bottom) {
                        RollText(distText.substring(0, unitAt), Color.White, if (compact) 30.sp else if (dock && !car) 46.sp else 42.sp, fontWeight = if (dock) FontWeight.ExtraBold else FontWeight.Bold)
                        // (rolled with the number: changing at once, it stood beside the old number for a moment, "0.1 ft" on the way from
                        // "0.1 mi" to "500 ft")
                        RollText(distText.substring(unitAt + 1), Color.White, if (compact) 18.sp else 25.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 5.dp, bottom = if (compact) 3.dp else 4.dp))
                    }
                    else RollText(distText, Color.White, if (compact) 28.sp else 38.sp, fontWeight = FontWeight.Bold)
                    chipsRow()
                }
                if (tagBelow && t.tag != exitLabel(t, ukSign, exitBelow)) Text(t.tag, color = Color.White, fontSize = if (compact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (exitLine.isNotEmpty()) Text(exitLine, color = Color.White, fontSize = if (compact) 14.sp else 16.sp, fontWeight = FontWeight.Bold, maxLines = if (car) 2 else 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.heightIn(min = if (compact) 20.dp else 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lmk) chipsRow()
                    RoadLine(if (lmk) Geo.fmtNear(t.dist, engine.imperial) + (if (t.street.isNotBlank()) " · " + t.street else "") else t.street, engine.ukRoadBadges, if (compact) 16.sp else 19.sp, ref = if (!lmk) t.ref else "", lines = if (car) 2 else 1)
                    // the places on the junction's sign (Southampton, Portsmouth) beside the small road sign, on the same line while they
                    // fit; on a narrow card they move to one short line underneath instead of being cut off
                    if (signPlaces.isNotEmpty() && !placesBelow) Text(signPlaces, color = Color.White, fontSize = if (compact) 14.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                        onTextLayout = { if (it.hasVisualOverflow) placesBelow = true })
                }
                if (signPlaces.isNotEmpty() && placesBelow) Text(signPlaces, color = Color.White.copy(alpha = 0.9f), fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = if (car) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
            // a long way to the next turn: how long that is, and the time you get there (#820)
            if (t.secs >= 300) Column(Modifier.padding(start = 10.dp).align(Alignment.Top), horizontalAlignment = Alignment.End) {
                Text(Geo.fmtDur(t.secs.toDouble()), color = Color.White, fontSize = if (compact) 15.sp else 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text(remember(t.secs / 60) { com.headunit.launcher.Clock.hm(System.currentTimeMillis() + t.secs * 1000L) }, color = Color.White.copy(alpha = 0.8f),
                    fontSize = if (compact) 13.sp else 15.sp, maxLines = 1, softWrap = false)
            }
            // the turn straight after, as a small arrow (the "Then" line below is used instead when that style is chosen); the arrows of both
            // follow Settings > Turn arrow size with the main one (they stayed tiny whatever it was set to, fahadfadi #589)
            if (thenIcon && t.thenManeuver != null) Column(Modifier.padding(start = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(48.dp * arrowK).clip(RoundedCornerShape(12.dp)).background(rowBg), contentAlignment = Alignment.Center) {
                    ManeuverArrow(t.thenManeuver, Geo.maneuverAngle(t.thenManeuver), Modifier.size(32.dp * arrowK), roundaboutExit = t.thenExit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = roundaboutTurn(t.thenRbIn, t.thenRbOut))
                }
                Text(L.t("then"), color = Color.White.copy(alpha = 0.85f), fontSize = if (engine.isCar) 15.sp else 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                if (t.thenGap > 0.0) Text(Geo.fmtDist(t.thenGap, engine.imperial), color = Color.White, fontSize = if (engine.isCar) 15.sp else 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
        // (the blue "EXIT" strip that used to sit here is gone: the exit's number badge beside the road name already says it, and its
        // arrows always pointed right, even for an exit on the left: mjdshibly #232)
        // A proper UK direction sign: blue for motorways, green for primary roads, white for local roads.
        // The large junction destination sign is intentionally removed from the turn card.
        // (the lanes stay on a small car screen too: they were left off with everything else, so small screens had no lane guidance)
        // (not while the lane close-up under the turn card shows them already: wide screens, GitHub #597)
        val closeupHasLanes = !car && !engine.alertsUnderTurn && !engine.minimalHud && laneCloseupUp(engine)
        if ((!compact || car) && !closeupHasLanes && engine.prefs.b(PreferenceKeys.LANE_STRIP, true)) t.lanes?.let { ls ->
            // lane hero view: before a complex junction the lanes grow into a big picture with yours lit; simple ones keep the strip
            // (not in Android Auto: the big lane picture made the card grow to fill much of a car screen as soon as a junction came up)
            val hero = !car && bigLanes && ls.lanes.size >= 2 && t.laneDist < 900.0
            // (a short, wide screen, like a phone held sideways: a lower lane picture, so the turn card no longer reaches down behind
            // the trip card and hides the "Then" line, fahadfadi)
            val shortScreen = androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenHeightDp < 450 && it.screenWidthDp > it.screenHeightDp }
            // (the Road picture follows Settings > Sizes > Turn card height, and sits lower on a short screen)
            val laneK = engine.prefs.i(PreferenceKeys.TURN_HEIGHT, 100).coerceIn(70, 130) / 100f
            if (hero && dock) FixedSides { LaneGlow(ls, t.maneuver, t.laneAdvice, Teal, TealDeep, k = if (shortScreen) laneK * 0.8f else laneK) }
            // (Android Auto: the same panel, lower, so the card doesn't grow over the map)
            else if (dock && car && bigLanes) FixedSides { LaneGlow(ls, t.maneuver, null, Teal, TealDeep, k = 0.62f) }
            else if (hero) FixedSides { LaneRoad(ls, t.maneuver, if (car) null else t.laneAdvice, k = if (shortScreen) laneK * 0.75f else laneK) }
            else Box(Modifier.fillMaxWidth().background(rowBg).padding(vertical = 4.dp), contentAlignment = Alignment.Center) { FixedSides { LaneRow(ls, t.maneuver, t.dist < 400.0) } }
        }
        val heroShown = !car && !closeupHasLanes && engine.prefs.b(PreferenceKeys.LANE_STRIP, true) && bigLanes && (t.lanes?.lanes?.size ?: 0) >= 2 && t.laneDist < 900.0
        if (!compact && !heroShown && !(car && t.lanes != null && engine.prefs.b(PreferenceKeys.LANE_STRIP, true))) t.laneAdvice?.let { Text(it, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().background(rowBg).padding(horizontal = 18.dp, vertical = 6.dp)) }
        // (the "then" line stays on a small car screen too)
        if ((!compact || car) && t.thenManeuver != null && !thenIcon && !dock) {
            Row(Modifier.fillMaxWidth().background(rowBg).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // a roundabout next: its exit number goes in the icon, so the line only needs the road ("Then A3057 Romsey Road");
                // "Then take the 3rd exit onto …" ran out of room on long names (karthikeyansr)
                val rbShort = t.thenExit > 0 && t.thenStreet.isNotBlank() && t.thenManeuver.uppercase().contains("ROUNDABOUT")
                // (bigger on the car screen, where it was hard to see on a small head unit, fahadfadi #589; both follow Turn arrow size)
                if (rbShort) ManeuverArrow(t.thenManeuver, Geo.maneuverAngle(t.thenManeuver), Modifier.size((if (car) 48.dp else 42.dp) * arrowK), roundaboutExit = t.thenExit, roundaboutClockwise = engine.roundaboutClockwise, exitNumber = t.thenExit, exitAngle = roundaboutTurn(t.thenRbIn, t.thenRbOut))
                else ManeuverArrow(t.thenManeuver, Geo.maneuverAngle(t.thenManeuver), Modifier.size((if (car) 40.dp else 28.dp) * arrowK), roundaboutExit = t.thenExit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = roundaboutTurn(t.thenRbIn, t.thenRbOut))
                BadgedLine(if (rbShort) com.headunit.launcher.ThenTurn.road(t.thenStreet, t.thenGap, engine.imperial) else t.thenText, engine.ukRoadBadges, if (car) 15.sp else 14.sp, Color.White.copy(alpha = 0.92f), Modifier.padding(start = 10.dp),
                    // on the car screen a long street name wraps onto a second line before it's cut short (fjunakovic, #248)
                    maxLines = if (car) 2 else 1)
            }
        }
        } // (end of the full card)
        // (with no space for the bar: a little room under the hazards ahead, clear of the round corners, only while there are any)
        if (footer != null) Box(if (noBar) Modifier.layout { m, cs -> val p = m.measure(cs); layout(p.width, if (p.height > 0) p.height + 10.dp.roundToPx() else 0) { p.place(0, 0) } } else Modifier) { Column { footer() } }
        // the progress bar sits a little way inside the card, clear of its round corners (which hid the last few seconds of it
        // when it ran along the very bottom edge, karthikeyansr)
        // (only once it starts to fill, about 450 m out: an empty bar for kilometres before looked like nothing was happening,
        // mjdshibly. Its space stays, except in Horizon with nothing else down there: see noBar)
        if (!noBar) Box(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 5.dp * padK.coerceAtMost(1f), bottom = 9.dp * padK.coerceIn(0.5f, 1.2f)).height(4.dp).clip(RoundedCornerShape(2.dp))
            .background(if (frac > 0f) Color.Black.copy(alpha = 0.18f) else Color.Transparent)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Color.White.copy(alpha = 0.9f)))
        }
    }
    if (dock && !slim && t.thenManeuver != null && !thenIcon) {
        val rb = t.thenExit > 0 && t.thenStreet.isNotBlank() && t.thenManeuver.uppercase().contains("ROUNDABOUT")
        // (its top is behind the turn card, so it hangs from the card's corner as one piece with it)
        val under = 34.dp
        Row(Modifier.zIndex(-1f).layout { m, cs ->
                val p = m.measure(cs.copy(minWidth = 0)); val up = under.roundToPx()
                layout(p.width, (p.height - up).coerceAtLeast(0)) { p.place(0, -up) }
            }.panel(6.dp, RoundedCornerShape(24.dp), TealDeep).padding(start = 16.dp, end = 20.dp, top = under + 7.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            ManeuverArrow(t.thenManeuver, Geo.maneuverAngle(t.thenManeuver), Modifier.size((if (car) (if (rb) 44.dp else 38.dp) else if (rb) 36.dp else 27.dp) * arrowK).centredArrow(t.thenManeuver, null), roundaboutExit = t.thenExit, roundaboutClockwise = engine.roundaboutClockwise,
                exitNumber = if (rb) t.thenExit else 0, exitAngle = roundaboutTurn(t.thenRbIn, t.thenRbOut))
            BadgedLine(if (rb) com.headunit.launcher.ThenTurn.road(t.thenStreet, t.thenGap, engine.imperial) else t.thenText, engine.ukRoadBadges, 16.sp, Color.White, Modifier.padding(start = 9.dp), maxLines = if (car) 2 else 1)
        }
    }
    }
} }

/**
 * The portrait route layout's trip sheet. Folded: the route bar, time left, arrival (larger, as it's what's looked at most) and
 * distance, with End; "Faster route found" across it; in the last stretch, which side the destination is on and car parks near
 * it. Pulled up (or the handle tapped): add a stop, send your arrival time, overview, report and map options, the next turns,
 * and the music.
 */
@Composable
private fun TripSheet(engine: NavEngine, media: Boolean, screenH: Dp, level: com.headunit.launcher.ScreenFit.HeightClass, open: Boolean, setOpen: (Boolean) -> Unit,
    onOptions: () -> Unit, onReport: () -> Unit) {
    val c = LocalVw.current
    val e = engine.eta ?: return
    // Slim by default: the handle, the thin route bar, the figures with Add stop and End. The rest (the next stop, services and
    // weather, the fuel cost, the route bar at full size) shows when the sheet is pulled up, on a tall screen (a tablet, where there's
    // room), or always where Settings › Screen › On an upright screen says so. A short screen (under 640 dp, or a split-screen half)
    // has the figures only. A faster route and arriving show whatever the size: they matter at that moment.
    val tall = level == com.headunit.launcher.ScreenFit.HeightClass.TALL
    val short = level == com.headunit.launcher.ScreenFit.HeightClass.SHORT
    val prefs = engine.prefs
    val showBarFull = open || tall || prefs.b(PreferenceKeys.SHEET_BAR_FULL, false)
    val showBarThin = !showBarFull && !short
    val showNext = open || tall || prefs.b(PreferenceKeys.SHEET_NEXT_STOP, false)
    val showChips = open || tall || prefs.b(PreferenceKeys.SHEET_CHIPS, false)
    val showFuel = open || tall || prefs.b(PreferenceKeys.SHEET_FUEL, false)
    val shape = Look.SheetShape
    val dc = if (e.noLive) c.text else delayTint(e.delayMin, c.surface)
    val shareCtx = androidx.compose.ui.platform.LocalContext.current
    val canShare = (engine.fix?.speed ?: 0.0) < 2.0
    val arriving = e.dist < 800.0
    // (folds again by itself after a while, so the map isn't left covered while you drive)
    var touched by remember { mutableStateOf(0) }
    LaunchedEffect(open, touched) { if (open) { delay(15_000L); setOpen(false) } }
    Column(Modifier.fillMaxWidth().panel(12.dp, shape, c.surface)
        .pointerInput(Unit) {
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = {
                if (dragged < -40f) { setOpen(true); touched++ } else if (dragged > 40f) setOpen(false)
            }) { ch, dy: Float -> ch.consume(); dragged += dy }
        }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { touched++ }
        .navigationBarsPadding()
        .animateContentSize()) {
        TripShareStrip(engine)
        Box(Modifier.fillMaxWidth().height(if (short) 14.dp else 20.dp).clickable { setOpen(!open); touched++ }, contentAlignment = Alignment.Center) {
            LookHandle()
        }
        // (well in from the screen's edges: 22 dp each side)
        FasterStrip(engine, Modifier.fillMaxWidth(), edge = 22.dp, readable = true)
        // the route bar stays on the slim sheet, as its thinner version (the same markers for traffic, cameras, services and stops)
        if (engine.showRouteBar && (showBarFull || showBarThin)) RouteBar(engine, Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 2.dp), thin = !showBarFull)
        // the next stop (#437): here too, as a phone held upright shows this sheet rather than the trip card
        if (showNext) NextStopLine(engine, Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp))
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = if (short) 2.dp else 8.dp, bottom = if (short) 8.dp else 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // (the figures take what room is left and are clipped if the screen is too narrow or its text too large, so the buttons
            // after them are never pushed off the edge: End went missing that way on a wide, large-text screen, GitHub #341)
            Row(Modifier.weight(1f).clipToBounds(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ImmStat(Geo.fmtDur(e.secs), if (e.delayMin >= 1) L.t("+{0} min", e.delayMin) else L.t("time left"), dc, compact = true, readable = true)
                ImmStat(e.arrive, L.t("arrival"), c.text, readable = true)
                ImmStat(Geo.fmtDist(e.dist, engine.imperial), L.t("to go"), c.text, compact = true, readable = true)
            }
        }
        // the four things you do on the way, as one row of same-size tiles (fuel on the way, a stop, the sound in words, end)
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = if (short) 8.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tileH = Modifier.weight(1f).then(if (short) Modifier.height(52.dp) else Modifier)
            LookAction(Icons.Rounded.LocalGasStation, L.t("Fuel"), tileH, tint = Warn) { touched++; engine.nearbySort = "detour"; engine.loadNearby("fuel", false); setOpen(false) }
            LookAction(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), tileH) { engine.stopsEditor = true; setOpen(false) }
            val sm = engine.soundMode
            LookAction(soundIcon(sm), listOf(L.t("Sound on"), L.t("Alerts only"), L.t("Muted"), L.t("Chimes for turns"))[sm], tileH, tint = if (sm == 2) Bad else c.accent) { touched++; engine.cycleSound() }
            LookAction(Icons.Rounded.Close, L.t("End"), tileH, fill = Bad) { engine.endRoute() }
        }
        // what the trip has cost so far (#316)
        if (showFuel) LiveFuelLine(engine, Modifier.padding(start = 22.dp, end = 18.dp, bottom = 10.dp))
        if (showChips) SheetChips(engine)
        // arriving: the side of the road, and car parks near the destination (tap one to go there instead)
        if (arriving) {
            val side = remember(engine.route) { engine.destSide() }
            val parks = engine.parkingNear
            if (side.isNotEmpty() || parks.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (side.isNotEmpty()) Row(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(c.accent.copy(alpha = 0.16f)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Flag, null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Text(L.t(if (side == "left") "On the left" else "On the right"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                }
                parks.take(3).forEach { n ->
                    Row(Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(c.tile).clickable { engine.parkAt(n) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2E6FD8)), contentAlignment = Alignment.Center) {
                            Text("P", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        }
                        Text(n.place.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp).widthIn(max = 160.dp))
                        Text(" · " + L.t("{0} min walk", maxOf(1, Math.round(n.dist / 80.0).toInt())), color = c.sub, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
        AnimatedVisibility(open, enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(240)),
            exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
            Column(Modifier.fillMaxWidth().heightIn(max = screenH * 0.45f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // the trip's actions, as tiles
                val evPct = engine.evArrivalPct()
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val act: @Composable (ImageVector, String, Color, () -> Unit) -> Unit = { icon, label, tint, go ->
                        Column(Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).background(c.tile).clickable { touched++; go() }.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                            Text(label, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    if (canShare) act(Icons.Rounded.Send, L.t("Share ETA"), c.accent) {
                        engine.etaShareText()?.let { t ->
                            val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, t)
                            try { shareCtx.startActivity(android.content.Intent.createChooser(i, L.t("Send arrival time")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (x: Exception) { }
                        }
                    }
                    act(Icons.Rounded.Route, L.t("Overview"), c.accent) { engine.overview(); setOpen(false) }
                    act(Icons.Rounded.Campaign, L.t("Report"), Warn) { setOpen(false); onReport() }
                    act(Icons.Rounded.Layers, L.t("Map options"), c.text) { setOpen(false); onOptions() }
                    if (evPct != null) act(Icons.Rounded.EvStation, L.t("Chargers ahead"), Good) { engine.showChargers(); setOpen(false) }
                }
                // the next few turns
                val rows = engine.itinerary().take(4)
                if (rows.isNotEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.tile)) {
                    rows.forEachIndexed { i, row ->
                        if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(c.line))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            ManeuverArrow(row.maneuver, Geo.maneuverAngle(row.maneuver), Modifier.size(24.dp), roundaboutExit = row.exit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = row.exitAngle, exitNumber = row.exit, sides = row.sides, color = c.text)
                            Text(row.text, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp).weight(1f))
                            Text(Geo.fmtDist(row.dist, engine.imperial), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                if (media) MediaBar()
            }
        }
    }
}

/** The next services are worth a line on the map only once they are close; further off they are a chip in the trip sheet. */
private const val SERVICES_NEAR_M = 5000.0

private fun servicesShown(engine: NavEngine) = engine.servicesAhead.isNotEmpty() && engine.avgInfo == null && engine.prefs.b(PreferenceKeys.SERVICESCARD, true)

/** Portrait route: one slim line under the turn card when the next services are close (it fades away again after them). */
@Composable
private fun NearServicesPill(engine: NavEngine) {
    val s = engine.servicesAhead.firstOrNull() ?: return
    if (!servicesShown(engine) || s.dist > SERVICES_NEAR_M) return
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().panel(6.dp, RoundedCornerShape(20.dp), c.surface).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF4C8DFF)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LocalCafe, null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
        Text(s.name + (if (s.fuel.isNotBlank()) " · " + s.fuel else ""), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
        Text(Geo.fmtDist(s.dist, engine.imperial), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The trip sheet's resting row of chips: the next services (while still far off) and the advice for the conditions. Nothing when there's neither. */
@Composable
internal fun SheetChips(engine: NavEngine) {
    val c = LocalVw.current
    val svc = engine.servicesAhead.firstOrNull()?.takeIf { servicesShown(engine) }
    val advice = engine.advice

    if (svc == null && advice == null) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        svc?.let { s ->
            Row(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(c.tile).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalCafe, null, tint = Color(0xFF4C8DFF), modifier = Modifier.size(18.dp))
                Text(s.name + " · " + Geo.fmtDist(s.dist, engine.imperial), color = c.text, fontSize = legible(13f), fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).widthIn(max = 230.dp))
            }
        }
        advice?.let { a ->
            Row(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(c.tile).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(adviceIcon(engine.adviceKind), null, tint = Color(0xFF7FB2FF), modifier = Modifier.size(18.dp))
                Text(a, color = c.text, fontSize = legible(13f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).widthIn(max = 230.dp))
            }
        }
    }
}

/** The weather where you are and the cheapest of your fuel nearby, as two small chips in a row (each only when it's known). */
@Composable
internal fun SheetGlance(engine: NavEngine) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val fuel = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10")
    val here = engine.fix?.pos
    // (worked out away from the screen thread, again only after moving about half a kilometre)
    val cell = here?.let { "${Math.round(it.lat * 200)},${Math.round(it.lon * 200)}" }
    val cheapest by androidx.compose.runtime.produceState<Pair<com.headunit.launcher.FuelFinder.Station, Double>?>(null, cell, fuel) {
        value = if (here == null || fuel == "EV" || !com.headunit.launcher.FuelFinder.configured(engine.prefs)) null
        else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                com.headunit.launcher.FuelFinder.stations(ctx).asSequence().filter { !it.motorway && Geo.dist(here, it.pos) < 5000.0 }
                    .mapNotNull { s -> com.headunit.launcher.FuelFinder.priceOf(ctx, s.id, fuel)?.let { s to it.pence } }
                    .minByOrNull { it.second }
            } catch (e: Exception) { null }
        }
    }
    if (cheapest == null) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cheapest?.let { (s, p) ->
            Row(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.tile)
                .clickable { engine.startRoute(com.headunit.launcher.Place(s.brand.ifBlank { s.name }, s.postcode, s.pos)) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalGasStation, null, tint = Color(0xFFEA4335), modifier = Modifier.size(20.dp))
                Text(String.format(java.util.Locale.UK, "%.1fp", p), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                Text(" · " + s.brand.ifBlank { s.name } + " · " + Geo.fmtDist(Geo.dist(here ?: s.pos, s.pos), engine.imperial), color = c.sub, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

/** The weather where you are, as a small chip on the map under the search bar (only once it's known). */
@Composable
private fun WeatherChip(engine: NavEngine) {
    val c = LocalVw.current
    val w = engine.weather ?: return
    val f = isImperial(engine.prefs)
    val t = if (f) Math.round(w.tempC * 9 / 5 + 32) else Math.round(w.tempC)
    Row(Modifier.height(40.dp).panel(6.dp, if (c.rich) RoundedCornerShape(14.dp) else RoundedCornerShape(20.dp), c.surface).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(wxIcon(w.code), null, tint = wxTint(w.code), modifier = Modifier.size(if (c.rich) 22.dp else 20.dp))
        Text("$t°" + (if (f) "F" else "C"), color = c.text, fontSize = Look.T_SUB, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
    }
}

/**
 * "Leave by 08:04 for Work": from 45 minutes before the time you usually set off for Home or Work (learnt from your trips there)
 * until 15 minutes after, while you're not already there; earlier by any traffic on the way just now.
 */
@Composable
internal fun DepartureNudge(engine: NavEngine) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val here = engine.fix?.pos ?: return
    // (looked at again each minute)
    val minute by androidx.compose.runtime.produceState(System.currentTimeMillis() / 60_000L) { while (true) { delay(30_000L); value = System.currentTimeMillis() / 60_000L } }
    val pick = remember(minute, engine.slotMins["home"], engine.slotMins["work"]) {
        val cal = java.util.Calendar.getInstance()
        val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        listOf("work", "home").firstNotNullOfOrNull { k ->
            val p = engine.places.slot(k) ?: return@firstNotNullOfOrNull null
            if (Geo.dist(here, p.pos) < 800.0) return@firstNotNullOfOrNull null
            val usual = com.headunit.launcher.JourneyTimes.usualStart(ctx, p.pos) ?: return@firstNotNullOfOrNull null
            val delayMin = engine.slotDelay[k] ?: 0
            val leave = usual - delayMin
            if (now in (leave - 45)..(leave + 15)) Triple(k, p, leave) else null
        }
    } ?: return
    val (k, p, leave) = pick
    val mins = engine.slotMins[k]
    val d = engine.slotDelay[k] ?: 0
    val (icon, tint) = if (k == "home") Icons.Rounded.Home to Color(0xFF4C8DFF) else Icons.Rounded.Work to Color(0xFFF29900)
    val at = String.format(java.util.Locale.UK, "%02d:%02d", ((leave % 1440) + 1440) % 1440 / 60, ((leave % 60) + 60) % 60)
    Row(Modifier.fillMaxWidth().panel(6.dp, Look.CardShape, c.surface).clickable { engine.startRoute(p) }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(icon, tint, 34.dp, 20.dp, 0.18f)
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(L.t("Leave by {0} for {1}", at, L.t(if (k == "home") "Home" else "Work")), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text((if (mins != null && mins > 0) Geo.fmtDur(mins * 60.0) + " · " else "") + (if (d >= 1) L.t("+{0} min traffic", d) else L.t("No delays")),
                color = delayTint(d, c.surface), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Icon(Icons.Rounded.Navigation, null, tint = c.accent, modifier = Modifier.size(22.dp))
    }
}

/** You're outside every map you've downloaded: a line to get this area (only when you have downloaded some). */
@Composable
internal fun OfflineHealth(engine: NavEngine, onOffline: () -> Unit) {
    val c = LocalVw.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val here = engine.fix?.pos ?: return
    val cell = "${Math.round(here.lat * 20)},${Math.round(here.lon * 20)}"
    val outside by androidx.compose.runtime.produceState(false, cell) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { com.headunit.launcher.OfflineRouter.installedIds(ctx).isNotEmpty() && com.headunit.launcher.OfflineRouter.areaFor(ctx, here) == null } catch (e: Exception) { false }
        }
    }
    if (!outside) return
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Warn.copy(alpha = 0.14f)).clickable { onOffline() }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CloudDownload, null, tint = Warn, modifier = Modifier.size(20.dp))
        Text(L.t("You're outside your downloaded maps"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp).weight(1f))
        Text(L.t("Get this area"), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** The drive to Home and Work just now, with any traffic on the way, a line each (tap to go). */
@Composable
private fun SlotTraffic(engine: NavEngine) {
    val c = LocalVw.current
    val rows = listOf("home" to Pair(Icons.Rounded.Home, Color(0xFF4C8DFF)), "work" to Pair(Icons.Rounded.Work, Color(0xFFF29900)))
        .mapNotNull { (k, look) -> val m = engine.slotMins[k] ?: return@mapNotNull null; val p = engine.places.slot(k) ?: return@mapNotNull null; if (m <= 0) null else Triple(k, look, Pair(m, p)) }
    if (rows.isEmpty()) return
    Column(Modifier.fillMaxWidth().panel(6.dp, Look.CardShape, c.surface).padding(vertical = 4.dp)) {
        Text(L.t("Traffic now"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 2.dp))
        for ((k, look, mp) in rows) {
            val (m, p) = mp
            val d = engine.slotDelay[k] ?: 0
            Row(Modifier.fillMaxWidth().clickable { engine.startRoute(p) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PlaceBadge(look.first, look.second, 30.dp, 18.dp, 0.18f)
                Text(L.t(if (k == "home") "Home" else "Work"), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Text(Geo.fmtDur(m * 60.0), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(if (d >= 1) "  " + L.t("+{0} min traffic", d) else "  " + L.t("No delays"), color = delayTint(d, c.surface), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * The portrait sheet with no route: a handle, the road you're on while driving, the music, Home, Work and your places (the same
 * tiles and buttons as under the search bar, in their own colours), any notices (a planned trip, updates), and pulled up (or the
 * handle tapped) your recent places. While you drive it stays folded.
 */
@Composable
private fun HomeSheet(engine: NavEngine, media: Boolean, screenH: Dp, onOffline: () -> Unit, focusSearch: () -> Unit) {
    val c = LocalVw.current
    var open by engine::homeSheetOpen
    val cruising = engine.cruising
    // moving the map or driving folds it; a route you can carry on with opens it, so that card is seen
    LaunchedEffect(engine.homeTucked, cruising) { if (engine.homeTucked || cruising) open = false }
    LaunchedEffect(engine.resume != null) { if (engine.resume != null && !cruising) open = true }
    // a place sent from your phone opens it too, so it's seen straight away
    LaunchedEffect(engine.phoneDest) { if (engine.phoneDest != null && !cruising) open = true }
    val shape = Look.SheetShape
    // a swipe up or down anywhere on the sheet opens or folds it (only on the handle before, and a swipe elsewhere went through to
    // the map, which moved it and so folded the sheet straight back); the sheet also keeps taps and drags off the map under it
    Column(Modifier.fillMaxWidth().panel(12.dp, shape, c.surface)
        .pointerInput(cruising) {
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = {
                if (dragged < -40f && !cruising) { open = true; engine.homeTucked = false } else if (dragged > 40f) open = false
            }) { ch, dy: Float -> ch.consume(); dragged += dy }
        }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        .navigationBarsPadding()
        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // (inside the sheet nothing casts its own shadow: cards on a card looked cheap with solid panels. Its cards take the light
        // grey fill instead, which is a touch see-through so they're drawn without a shadow; their icon circles take the white)
        val flat = remember(c) { c.copy(surface = c.tile.copy(alpha = minOf(c.tile.alpha, 0.985f)), tile = c.surface) }
        CompositionLocalProvider(LocalVw provides flat) {
        // the handle: tap to open or fold
        Box(Modifier.fillMaxWidth().height(24.dp).clickable { if (!cruising) { open = !open; if (open) engine.homeTucked = false } }, contentAlignment = Alignment.Center) {
            LookHandle()
        }
        if (engine.cruisePillWanted) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CruisePill(engine) }
        if (media) MediaBar()
        // Home, Work and your saved places always; then the notices, most important first: a planned trip, where you left the car,
        // when to leave, the weather and fuel, the offline map, updates. Folded, only the first two show on a normal screen (none on
        // a short one: just how many there are), and a line says how many more there are: pull the sheet up, or tap it, for the rest.
        // Settings › Trip card › On an upright screen › Show every notice keeps them all showing, as before.
        ImmChips(engine, focusSearch = focusSearch)
        val noticeLevel = com.headunit.launcher.ScreenFit.heightClass(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp)
        val noticeBudget = when {
            open || engine.prefs.b(PreferenceKeys.SHEET_ALL_NOTICES, false) || noticeLevel == com.headunit.launcher.ScreenFit.HeightClass.TALL -> Int.MAX_VALUE
            noticeLevel == com.headunit.launcher.ScreenFit.HeightClass.SHORT -> 0
            else -> 2
        }
        NoticeStack(noticeBudget, { n -> if (noticeLevel == com.headunit.launcher.ScreenFit.HeightClass.SHORT) L.t("{0} notices", n) else L.t("{0} more", n) },
            onMore = { if (!cruising) { open = true; engine.homeTucked = false } },
            notices = buildList<@Composable () -> Unit> {
                if (!cruising) { add { PlannedCard(engine) }; add { SavedTripCard(engine) } }
                if (!cruising) add { ParkedCard(engine) }
                add { DepartureNudge(engine) }
                add { SheetGlance(engine) }
                if (!cruising) add { OfflineHealth(engine, onOffline) }
                if (!cruising) add { AppUpdateCard(engine) }
                if (!cruising) add { if (engine.dataUpdates.isNotEmpty()) DataUpdateCard(engine) else PackAgeCard(engine) }
            })
        AnimatedVisibility(open && !cruising, enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(240)),
            exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
            Column(Modifier.fillMaxWidth().heightIn(max = screenH * 0.42f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // a place sent from your phone, then the traffic to Home and Work now, then your recent places
                // (the traffic to Home and Work is on their own tiles now, so the "Traffic now" box is gone from here)
                engine.phoneDest?.let { pd -> PhoneDestCard(engine, pd) }
                ImmQuick(engine, showSaved = true, listAlways = true, parked = false) }
        }
        }
    }
}

@Composable
private fun ImmSearch(engine: NavEngine, q: String, onQ: (String) -> Unit, locked: Boolean, focus: SearchGate, voice: () -> Unit, onSettings: (() -> Unit)? = null, showFold: Boolean = true, onFocus: (Boolean) -> Unit = {},
    typing: Boolean = false, onEnter: () -> Unit = {}, onExit: () -> Unit = {}, onDone: () -> Unit = {},
    foldOpen: Boolean? = null, onFold: (() -> Unit)? = null,
    /** Horizon: a bar of its own colour inside a card: 1 the card at the top (with the weather in it), 2 the bottom one. */
    dock: Int = 0) { TextSides {
    val c = LocalVw.current
    // (Horizon: a rounded rectangle rather than a pill, with a square mic button)
    val shape = if (dock != 0) RoundedCornerShape(22.dp) else if (c.rich) RoundedCornerShape(18.dp) else RoundedCornerShape(30.dp)
    val back = if (dock == 0) c.surface else if (c.surface.alpha < 0.98f) c.text.copy(alpha = 0.08f) else c.tile
    val taps = remember { MutableInteractionSource() }
    val entered by androidx.compose.runtime.rememberUpdatedState(onEnter)
    LaunchedEffect(taps) { taps.interactions.collect { if (it is androidx.compose.foundation.interaction.PressInteraction.Release) entered() } }
    Box(Modifier.fillMaxWidth().height(60.dp).opensSearch(focus).then(if (dock == 0) Modifier.panel(10.dp, shape, c.surface) else Modifier.clip(shape))
        // (see-through cards: a light wash shows the bar, with only a hint of an edge)
        .then(if (dock != 0 && c.surface.alpha < 0.98f) Modifier.border(0.75.dp, c.line.copy(alpha = c.line.alpha * 0.35f), shape) else Modifier)) {
        TextField(
            value = q, onValueChange = onQ, enabled = !locked, interactionSource = taps,
            placeholder = { Text(if (locked) L.t("Tap the mic to search while driving") else L.t("Where to?"), fontSize = if (locked) 15.sp else 18.sp, maxLines = if (locked) 2 else 1, overflow = TextOverflow.Ellipsis) },
            // (while you're in it: the way out, back to the main screen)
            leadingIcon = {
                if (typing) Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onExit), contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, L.t("Back"), tint = c.text) }
                else Icon(Icons.Rounded.Search, null, tint = c.sub)
            },
            trailingIcon = {
                if (q.isNotEmpty()) Icon(Icons.Rounded.Close, L.t("Clear"), tint = c.sub, modifier = Modifier.padding(end = 8.dp).clickable { onQ(""); engine.results = emptyList() })
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    // folds Saved & recent up under the bar, and back down again
                    // (tucked away by moving the map: the arrow points down, and brings it all back)
                    if (dock == 1) DockWeather(engine)
                    val open = foldOpen ?: (engine.prefs.b(PreferenceKeys.QUICKLIST, true) && !engine.homeTucked)
                    // (the portrait sheet: Settings here instead, the places being in the sheet at the bottom)
                    if (onSettings != null) Box(Modifier.padding(end = 4.dp).size(40.dp).clip(CircleShape).clickable { onSettings() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Settings, L.t("Settings"), tint = c.sub, modifier = Modifier.size(24.dp))
                    } else if (showFold) Box(Modifier.padding(end = 4.dp).size(40.dp).clip(CircleShape).clickable {
                        if (onFold != null) onFold()
                        else if (engine.homeTucked) { engine.homeTucked = false; engine.prefs.put(PreferenceKeys.QUICKLIST, true) }
                        else engine.prefs.put(PreferenceKeys.QUICKLIST, !open)
                    }, contentAlignment = Alignment.Center) {
                        Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, if (open) L.t("Hide saved and recent") else L.t("Show saved and recent"), tint = c.sub, modifier = Modifier.size(26.dp))
                    }
                    Box(Modifier.padding(end = 8.dp).size(if (dock != 0) 48.dp else 44.dp).clip(if (dock != 0) RoundedCornerShape(16.dp) else btnShape(c.rich, 44.dp)).background(c.accent).pressClick { voice() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Mic, L.t("Voice search"), tint = Color.White, modifier = Modifier.size(23.dp))
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (engine.openTyped(q)) onDone() else engine.search(q, trips = true) }),
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = back, unfocusedContainerColor = back, disabledContainerColor = back,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
                focusedTextColor = c.text, unfocusedTextColor = c.text, disabledTextColor = c.sub,
                focusedPlaceholderColor = c.sub, unfocusedPlaceholderColor = c.sub, disabledPlaceholderColor = c.sub,
                cursorColor = c.accent,
            ),
            modifier = Modifier.fillMaxSize().onlyWhenAsked(focus).focusRequester(focus.focus).onFocusChanged { if (it.isFocused) engine.homeTucked = false
                // (left: it has to be tapped again. Android hands the focus straight back to the first box it finds, and the keyboard with it, #802)
                else focus.asked = false
                onFocus(it.isFocused) },
        )
    }
} }

@Composable
internal fun ImmResults(engine: NavEngine, q: String, flat: Boolean = false, onPicked: () -> Unit) {
    // (a place picked: the keyboard goes, so the place's card and the map have the screen)
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val c = LocalVw.current
    val shape = Look.CardShape
    // ("home to supermarket": the places to go, measured from Home, and a tap opens the route between the two, #897)
    val from = engine.tripStart()
    val here = from?.pos ?: engine.fix?.pos
    // several branches of what was searched nearby (Lidl, Sainsbury's…): "See all N locations" at the top
    // (a kind of place, "gym" or "pharmacy near me": that whole list on the map instead)
    val kind = remember(q) { engine.typedKind(q) }
    val name = remember(q) { com.headunit.launcher.PlaceWords.withoutNear(q) ?: q.trim() }
    val chainN = remember(engine.results, name) { if (kind == null && name.length >= 2) engine.chainCount(name) else 0 }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp).then(if (flat) Modifier else Modifier.panel(10.dp, shape, c.surface)).padding(vertical = 6.dp)) {
        if (chainN >= 2 && engine.results.isNotEmpty()) item { SeeAllRow(engine, name, chainN) { } }
        if (kind != null && engine.results.isNotEmpty()) item { SeeKindRow(engine, q, kind) { kb?.hide(); focus.clearFocus() } }
        items(engine.results) { p ->
            Row(Modifier.fillMaxWidth().clickable { kb?.hide(); focus.clearFocus(); onPicked(); if (from != null) engine.goTrip(from, p) else engine.openPlace(p) }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                // a GPX track (GitHub #162): its pink route mark; otherwise the shop's own logo where there is one
                if (p.web.startsWith("gpx:")) Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFD4537E).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Route, null, tint = Color(0xFFD4537E), modifier = Modifier.size(22.dp))
                }
                else if (com.headunit.launcher.ContactPlaces.isContact(p)) ContactInitial(p.name, 42.dp)
                else PlaceLogo(p, 42.dp) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Place, null, tint = Color(0xFFEA4335), modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(p.name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (from == null) p.sub else (L.t("Start from") + " · " + from.name + (if (p.sub.isBlank()) "" else "\n" + p.sub)), color = c.sub, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (here != null) Text(Geo.fmtDist(Geo.dist(here, p.pos), engine.imperial), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                // (Go straight from the list: one tap to drive there, rather than open the place, then Directions. Not for a GPX track,
                // whose card has its own ways to follow it)
                if (!p.web.startsWith("gpx:")) Box(Modifier.padding(start = 10.dp).height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.accent)
                    .pressClick { kb?.hide(); focus.clearFocus(); onPicked(); if (from != null) engine.goTrip(from, p) else engine.startRoute(p) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(L.t("Go"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** In the search bar with nothing typed yet: Home, Work and the last places you went to, above the keyboard (em-pi-three, #942). A tap plans the route. */
@Composable
internal fun SearchRecents(engine: NavEngine, modifier: Modifier) {
    val c = LocalVw.current
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val raw = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
    val list = remember(raw) {
        val own = listOf("home" to Icons.Rounded.Home, "work" to Icons.Rounded.Work).mapNotNull { (k, i) -> engine.places.slot(k)?.let { Triple(it, L.t(if (k == "home") "Home" else "Work"), i) } }
        own + engine.places.recents().filter { r -> own.none { Geo.dist(it.first.pos, r.pos) < 60 } }.take(6).map { Triple(it, it.name, Icons.Rounded.History) }
    }
    if (list.isEmpty()) return
    val here = engine.fix?.pos
    LazyColumn(modifier.fillMaxWidth()) {
        items(list) { (p, name, icon) ->
            Row(Modifier.fillMaxWidth().clickable { kb?.hide(); focus.clearFocus(); engine.startRoute(p) }.heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = if (icon == Icons.Rounded.History) c.sub else c.accent, modifier = Modifier.size(24.dp))
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = if (icon == Icons.Rounded.History) p.sub else ""
                    if (sub.isNotBlank()) Text(sub, color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (here != null) Text(Geo.fmtDist(Geo.dist(here, p.pos), engine.imperial), color = c.sub, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
internal fun ImmChip(icon: ImageVector, tint: Color, label: String, onClick: () -> Unit) {
    val c = LocalVw.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.height(46.dp).panel(6.dp, shape, c.surface).pressClick(onClick).padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceBadge(icon, tint, 30.dp, 18.dp, 0.18f)
        Text(label, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Under the search bar: Home and Work as two tiles with the drive time, then five round buttons to find things nearby. */
@Composable
private fun ImmChips(engine: NavEngine, slim: Boolean = false, focusSearch: () -> Unit) {
    val home = engine.places.slot("home")
    val work = engine.places.slot("work")
    // the drive times: the engine throttles this itself (online only, every 10 minutes or after moving 3 km), so a minute's tick is cheap
    LaunchedEffect(Unit) { while (true) { engine.refreshSlotTimes(); delay(60_000) } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Home and Work, then your own places and favourites in the same row, which scrolls sideways: so a saved place is still one
        // tap away while you drive, when the Saved & recent list has folded away (GitHub #143). With more than Home and Work, the
        // next tile peeks in at the edge so it's clear there's more. (Home and Work can each be left off: Settings › Places & trips)
        val showHome = engine.prefs.b(PreferenceKeys.HOME_BTN, true); val showWork = engine.prefs.b(PreferenceKeys.WORK_BTN, true)
        val rawCustom = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
        val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
        // every saved place lives in this row now (your own places, saved routes and favourites), and the list below is only
        // recent places; the row always ends with "Add a place"
        val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
        val routes = remember(rawRoutes) { engine.savedRoutes() }
        val rowPlaces = engine.prefs.b(PreferenceKeys.ROW_PLACES, true)
        val extra: List<Pair<String, com.headunit.launcher.Place>> = remember(rawCustom, rawFav, rowPlaces) {
            val all = engine.places.customs()
            // (only the starred ones, and none with "Your places next to Home and Work" off: GitHub bijindas)
            val mine = if (rowPlaces) all.filter { it.pinned } else emptyList()
            val favs = engine.places.favourites().filter { f -> all.none { Geo.dist(it.place.pos, f.pos) < 60 } &&
                listOfNotNull(home, work).none { Geo.dist(it.pos, f.pos) < 60 } }
            (mine.map { it.label to it.place } + favs.map { it.name to it }).take(40)
        }
        var adding by remember { mutableStateOf(false) }
        if (adding) AddPlaceDialog(engine, null) { adding = false }
        var setting by remember { mutableStateOf<String?>(null) }
        setting?.let { s -> AddPlaceDialog(engine, null, slot = s) { setting = null } }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val half = (maxWidth - 8.dp) / 2
            val fixed = (if (showHome) 1 else 0) + (if (showWork) 1 else 0)
            // (with more than two tiles, the next one peeks in at the edge so it's clear the row scrolls)
            // (a wide screen: slimmer, so the column doesn't cover half the map)
            val tileH = if (slim) 56.dp else 76.dp
            val tileW = if (fixed + extra.size + routes.size + 1 <= 2) half else half - 22.dp
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showHome) PlaceTile(engine, Modifier.width(tileW).height(tileH), Icons.Rounded.Home, Color(0xFF4C8DFF), L.t("Home"), home, engine.slotMins["home"]) {
                    if (home != null) engine.startRoute(home) else setting = "home"
                }
                if (showWork) PlaceTile(engine, Modifier.width(tileW).height(tileH), Icons.Rounded.Work, Color(0xFFF29900), L.t("Work"), work, engine.slotMins["work"]) {
                    if (work != null) engine.startRoute(work) else setting = "work"
                }
                for ((label, pl) in extra) PlaceTile(engine, Modifier.width(tileW).height(tileH), Icons.Rounded.Star, Color(0xFF12A4B4), label, pl, null) { engine.startRoute(pl) }
                for (sr in routes) RouteTile(engine, Modifier.width(tileW).height(tileH), sr)
                AddPlaceTile(Modifier.width(tileW).height(tileH)) { adding = true }
            }
        }
        // things to find nearby: the ones picked in Settings › Places & trips (up to five, all on show, no scrolling sideways);
        // as before when none are picked (Charging and Toilets in place of Fuel for an electric car, lorry parks for a lorry)
        val picks = chosenShortcuts(engine)
        // (each with its name under it, so it's clear what it finds without guessing from the picture)
        // (a wide screen: round buttons spread across the column's width, as before, so five fit in a narrow column)
        if (picks.isNotEmpty() && slim) Row(Modifier.fillMaxWidth(), horizontalArrangement = if (picks.size >= 4) Arrangement.SpaceBetween else Arrangement.spacedBy(14.dp)) {
            for (s in picks) FindTile(s.icon, s.color, L.t(s.name), L.t(s.desc), Modifier, slim = true) { engine.loadNearby(s.kind, false) }
        }
        else if (picks.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in picks) FindTile(s.icon, s.color, L.t(s.name), L.t(s.desc), Modifier.weight(1f)) { engine.loadNearby(s.kind, false) }
            // (fewer than four: they keep a tile's width rather than stretching across)
            repeat((4 - picks.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A wide screen: the find buttons (picked in Settings › Places & trips) as round buttons with their names, across the panel. */
@Composable
internal fun FindRow(engine: NavEngine) {
    val picks = chosenShortcuts(engine)
    if (picks.isEmpty()) return
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = maxWidth / picks.size.coerceAtLeast(4)
        Row(Modifier.fillMaxWidth()) {
            for (sc in picks) RoundButton(sc.icon, sc.color, L.t(sc.name), null, Color.Unspecified, L.t(sc.desc), w) { engine.loadNearby(sc.kind, false) }
        }
    }
}

/** A wide screen: your saved places as slim chips along the bottom (Home, Work, starred places and favourites, saved routes, then
 *  Add). Each place shows its drive time in the traffic's colour; the row slides sideways when there are more than fit. */
/** The places after Home and Work in the row of places: your own ones kept in the row, then favourites that aren't one of those already. */
@Composable
internal fun rowPlaces(engine: NavEngine): List<Pair<String, com.headunit.launcher.Place>> {
    val home = engine.places.slot("home"); val work = engine.places.slot("work")
    val rawCustom = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, ""); val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val on = engine.prefs.b(PreferenceKeys.ROW_PLACES, true)
    return remember(rawCustom, rawFav, on, home?.pos, work?.pos) {
        val all = engine.places.customs()
        val mine = if (on) all.filter { it.pinned } else emptyList()
        val favs = engine.places.favourites().filter { f -> all.none { Geo.dist(it.place.pos, f.pos) < 60 } &&
            listOfNotNull(home, work).none { Geo.dist(it.pos, f.pos) < 60 } }
        (mine.map { it.label to it.place } + favs.map { it.name to it }).take(40)
    }
}

@Composable
private fun PlaceChips(engine: NavEngine, lineW: Dp, focusSearch: () -> Unit) {
    val home = engine.places.slot("home")
    val work = engine.places.slot("work")
    // (every few seconds until your position is known, so the times don't wait a whole minute when the map opens before it)
    LaunchedEffect(Unit) { while (true) { engine.refreshSlotTimes(); delay(if (engine.fix == null) 5_000 else 60_000) } }
    val showHome = engine.prefs.b(PreferenceKeys.HOME_BTN, true); val showWork = engine.prefs.b(PreferenceKeys.WORK_BTN, true)
    val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
    val routes = remember(rawRoutes) { engine.savedRoutes() }
    val extra = rowPlaces(engine)
    LaunchedEffect(extra) { val pts = extra.map { it.second.pos }; while (true) { engine.refreshPlaceTimes(pts); delay(if (engine.fix == null) 5_000 else 60_000) } }
    var adding by remember { mutableStateOf(false) }
    if (adding) AddPlaceDialog(engine, null) { adding = false }
    var setting by remember { mutableStateOf<String?>(null) }
    setting?.let { s -> AddPlaceDialog(engine, null, slot = s) { setting = null } }
    val c = LocalVw.current
    val here = engine.fix?.pos
    // (a soft fade where the row runs on past its edge, rather than a hard cut; on the other edge too once it's been slid along.
    // Drawn as a mask over the row, read while drawing, so sliding it doesn't recompose anything)
    val sc = rememberScrollState()
    // How far it reaches: the places that fit whole before the end of the search bar ([lineW]), then the start of the next one with its
    // icon in full, then the fade. All of them when they fit. (Where each one ends is measured as they're laid out.)
    val count = (if (showHome) 1 else 0) + (if (showWork) 1 else 0) + extra.size + routes.size + 1
    val ends = remember { androidx.compose.runtime.mutableStateMapOf<Int, Float>() }
    val dens = LocalDensity.current
    val fadeW = 30.dp
    val reach: Modifier = run {
        if (c.dock) return@run Modifier
        val known = (0 until count).map { ends[it] }
        if (count == 0 || known.any { it == null }) return@run Modifier.widthIn(max = lineW)
        val limit = with(dens) { lineW.toPx() }
        if (known.last()!! <= limit) return@run Modifier
        val whole = known.filterNotNull().filter { it <= limit }.maxOrNull()
        // (the gap, then the next one's edge and icon: 7 + 30 dp, and a little room before the fade starts)
        Modifier.width((if (whole != null) with(dens) { whole.toDp() } + 8.dp else 0.dp) + 41.dp + fadeW)
    }
    var idx = 0
    fun mark(): Modifier { val i = idx++; return Modifier.onGloballyPositioned { val e = it.boundsInParent().right; if (ends[i]?.let { o -> kotlin.math.abs(o - e) < 1f } != true) ends[i] = e } }
    // (Horizon: all of them in one capsule, with thin lines between)
    Box(if (c.dock) Modifier.widthIn(max = lineW).panel(12.dp, RoundedCornerShape(50), c.surface).padding(horizontal = 10.dp, vertical = 7.dp) else Modifier) {
    Row(reach.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val f = fadeW.toPx().coerceAtMost(size.width / 3f)
            if (sc.canScrollForward) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - f, endX = size.width),
                topLeft = Offset(size.width - f, 0f), size = androidx.compose.ui.geometry.Size(f, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
            if (sc.canScrollBackward) drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = f),
                topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(f, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        }
        .horizontalScroll(sc).padding(bottom = if (c.dock) 0.dp else 4.dp), horizontalArrangement = Arrangement.spacedBy(if (c.dock) 0.dp else 8.dp)) {
        @Composable fun slot(id: String, icon: ImageVector, tint: Color, label: String, place: com.headunit.launcher.Place?, m: Modifier) {
            val mins = engine.slotMins[id]
            val delay = engine.slotDelay[id]
            val (sub, col) = when {
                place == null -> L.t("Tap to set") to c.sub
                mins == 0 -> L.t("You're here") to c.sub
                mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0) to (when { delay == null -> c.accent; delay >= 1 -> Warn; else -> Good })
                // (how far it is until the drive time comes in, or when it can't be worked out, e.g. offline)
                else -> here?.let { if (Geo.dist(it, place.pos) < 800.0) L.t("You're here") else Geo.fmtDist(Geo.dist(it, place.pos), engine.imperial) } to c.sub
            }
            PlaceChip(icon, tint, label, sub, col, m) {
                if (place != null) engine.startRoute(place)
                else setting = id
            }
        }
        if (showHome) slot("home", Icons.Rounded.Home, Color(0xFF4C8DFF), L.t("Home"), home, mark())
        if (showWork) slot("work", Icons.Rounded.Work, Color(0xFFF29900), L.t("Work"), work, mark())
        // your other places show their drive time too (the first few; any further along, or not worked out yet, show the distance)
        for ((label, pl) in extra) {
            val k = engine.placeTimeKey(pl.pos)
            val mins = engine.placeMins[k]; val delay = engine.placeDelay[k]
            val (sub, col) = when {
                mins == 0 -> L.t("You're here") to c.sub
                mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0) to (when { delay == null -> c.accent; delay >= 1 -> Warn; else -> Good })
                else -> here?.let { Geo.fmtDist(Geo.dist(it, pl.pos), engine.imperial) } to c.sub
            }
            PlaceChip(Icons.Rounded.Star, Color(0xFF12A4B4), label, sub, col, mark()) { engine.startRoute(pl) }
        }
        for (sr in routes) PlaceChip(Icons.Rounded.Route, c.accent, sr.name, null, c.sub, mark()) { engine.startSavedRoute(sr) }
        PlaceChip(Icons.Rounded.Add, c.accent, L.t("Add"), null, c.sub, mark(), line = false) { adding = true }
    }
    }
}

@Composable
private fun PlaceChip(icon: ImageVector, tint: Color, label: String, sub: String?, subCol: Color, modifier: Modifier = Modifier, line: Boolean = true, onClick: () -> Unit) {
    val c = LocalVw.current
    if (c.dock) {
        Row(modifier.height(52.dp).clip(RoundedCornerShape(18.dp)).pressClick(onClick).semantics(mergeDescendants = true) { contentDescription = if (sub != null) "$label, $sub" else label }
            .drawWithContent { drawContent(); if (line) drawRect(c.line, Offset(size.width - 1.dp.toPx(), 6.dp.toPx()), androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height - 12.dp.toPx())) }
            .padding(start = 11.dp, end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 9.dp)) {
                Text(label, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, lineHeight = 18.sp)
                if (sub != null) Text(sub, color = subCol, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, lineHeight = 17.sp)
            }
        }
        return
    }
    Row(modifier.height(44.dp).panel(6.dp, pillShape(c.rich, 44.dp), c.surface).pressClick(onClick)
        .semantics(mergeDescendants = true) { contentDescription = if (sub != null) "$label, $sub" else label }
        .padding(start = 7.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(icon, tint, 30.dp, 18.dp, 0.18f)
        Text(label, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 8.dp))
        if (sub != null) Text(sub, color = subCol, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
    }
}

/** A round button with its name under it (and, for Home and Work, a second line), as wide as [w]. */
@Composable
private fun RoundButton(icon: ImageVector, tint: Color, label: String, sub: String?, subCol: Color, desc: String, w: Dp, onClick: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.width(w).clip(RoundedCornerShape(Look.TILE)).pressClick(onClick).semantics(mergeDescendants = true) { contentDescription = desc }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        PlaceBadge(icon, tint, 52.dp, 26.dp, 0.16f)
        Text(label, color = c.text, fontSize = Look.T_MIN, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp))
        if (sub != null) Text(sub, color = subCol, fontSize = Look.T_MIN, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp))
    }
}

/** A saved route in the row under the search bar: its name, and "Saved route" (with its stops). */
@Composable
private fun RouteTile(engine: NavEngine, modifier: Modifier, sr: NavEngine.SavedRoute) {
    val c = LocalVw.current
    Row(modifier.height(76.dp).panel(6.dp, Look.CardShape, c.surface).pressClick { engine.startSavedRoute(sr) }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(Icons.Rounded.Route, c.accent, 44.dp, 24.dp, 0.18f)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(sr.name, color = c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(when (sr.stops.size) { 0 -> L.t("Saved route"); 1 -> L.t("Saved route · 1 stop"); else -> L.t("Saved route · {0} stops", sr.stops.size) },
                color = c.sub, fontSize = Look.T_SUB, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Always last in the row under the search bar: save a new place. */
@Composable
private fun AddPlaceTile(modifier: Modifier, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(modifier.height(76.dp).panel(6.dp, Look.CardShape, c.surface).border(1.5.dp, c.accent.copy(alpha = 0.5f), Look.CardShape).pressClick(onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(Icons.Rounded.Add, c.accent, 44.dp, 25.dp, 0.18f)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(L.t("Add a place"), color = c.accent, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(L.t("Save somewhere"), color = c.sub, fontSize = Look.T_SUB, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlaceTile(engine: NavEngine, modifier: Modifier, icon: ImageVector, tint: Color, label: String, place: com.headunit.launcher.Place?, mins: Int?, onClick: () -> Unit) {
    val c = LocalVw.current
    val here = engine.fix?.pos
    val sub = when {
        place == null -> L.t("Tap to set")
        mins == 0 -> L.t("You're here")
        mins != null && mins > 0 -> Geo.fmtDur(mins * 60.0)
        here != null -> Geo.fmtDist(Geo.dist(here, place.pos), engine.imperial)
        else -> place.sub
    }
    Row(modifier.height(76.dp).panel(6.dp, Look.CardShape, c.surface).pressClick(onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(icon, tint, 44.dp, 24.dp, 0.18f)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(if (place == null) L.t("Set {0}", if (L.en) label.lowercase() else label) else label, color = c.text, fontSize = Look.T_BODY, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val delay = if (place != null && mins != null && mins > 0) slotDelayFor(engine, label) else null
            val subCol = when { mins == null || mins <= 0 -> c.sub; delay == null -> c.accent; delay >= 1 -> Warn; else -> Good }
            Text(if (delay != null && delay >= 1) sub + " · " + L.t("+{0} min", delay) else sub, color = subCol, fontSize = Look.T_SUB, fontWeight = if (mins != null && mins > 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Minutes of traffic delay just now on the way to Home or Work (by the tile's label), or null when not known. */
private fun slotDelayFor(engine: NavEngine, label: String): Int? = when (label) {
    L.t("Home") -> engine.slotDelay["home"]; L.t("Work") -> engine.slotDelay["work"]; else -> null
}

@Composable
private fun FindTile(icon: ImageVector, tint: Color, label: String, desc: String, modifier: Modifier, slim: Boolean = false, onClick: () -> Unit) {
    val c = LocalVw.current
    // (a wide screen: a round button with just the picture, its name read out by TalkBack, to keep the column short)
    if (slim) {
        Box(modifier.size(50.dp).panel(6.dp, btnShape(c.rich, 50.dp), c.surface).pressClick(onClick).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        return
    }
    Column(modifier.clip(Look.TileShape).pressClick(onClick).semantics { contentDescription = desc }.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(52.dp).panel(6.dp, btnShape(LocalVw.current.rich, 52.dp), c.surface), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(label, color = c.text, fontSize = Look.T_MIN, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp))
    }
}

/** A trip you hadn't finished when the app closed: carry on with it, or dismiss it. */
@Composable
internal fun ResumeCard(engine: NavEngine) {
    engine.resume?.let { rp ->
        Row(
            Modifier.fillMaxWidth().panel(8.dp, Look.CardShape, TealDeep).clickable { engine.startRoute(rp) }.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Route, null, tint = Color.White, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(L.t("Resume trip to {0}", rp.name), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(L.t("You hadn't arrived when the app closed"), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
            Icon(Icons.Rounded.Close, L.t("Dismiss"), tint = Color.White, modifier = Modifier.padding(start = 8.dp).size(24.dp).clickable { engine.resume = null; engine.prefs.put(PreferenceKeys.RESUME, "{}") })
        }
    }
}

/**
 * The last route you set off on, stops included, to start again in one tap (#867): until another one starts, the cross is tapped or 2 days
 * have passed. Not while there's a trip to carry on with, nor where that route ends.
 */
@Composable
internal fun LastRouteCard(engine: NavEngine, modifier: Modifier = Modifier) {
    if (engine.isCar || engine.cruising || engine.resume != null || engine.route != null || engine.previewing) return
    val raw = engine.prefs.s(PreferenceKeys.LAST_ROUTE, "")
    if (raw.isBlank()) return
    val t = remember(raw) { com.headunit.launcher.SavedTrip.read(raw, System.currentTimeMillis(), com.headunit.launcher.SavedTrip.LAST_MS) } ?: return
    // (worked out as you move, but only the answer changing draws this again)
    val there by remember(t) { androidx.compose.runtime.derivedStateOf { engine.fix?.pos?.let { Geo.dist(it, t.dest.pos) < 400.0 } == true } }
    if (there) return
    val c = LocalVw.current
    val zone = java.time.ZoneId.systemDefault()
    val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.Instant.ofEpochMilli(t.at).atZone(zone).toLocalDate(), java.time.LocalDate.now(zone)).toInt()
    val whenText = if (days <= 0) L.t("today") else if (days == 1) L.t("yesterday") else L.t("{0} days ago", days)
    val n = t.stops.size
    Row(modifier.fillMaxWidth().panel(8.dp, Look.CardShape, c.surface).clickable { engine.startLastRoute(t) }.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Route, null, tint = c.accent, modifier = Modifier.size(26.dp))
        Column(Modifier.padding(start = 12.dp, end = 8.dp).weight(1f)) {
            Text(L.t("Last route: {0}", t.dest.name), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text((if (n == 1) L.t("1 stop") + " · " else if (n > 1) L.t("{0} stops", n) + " · " else "") + whenText, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.accent).pressClick { engine.startLastRoute(t) }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(L.t("Go"), color = if (c.dark) Color(0xFF102039) else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { engine.forgetLastRoute() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("Dismiss"), tint = c.sub, modifier = Modifier.size(22.dp))
        }
    }
}

/** Phone: the trip saved for Android Auto (#607). Tapped, it opens the route choice again; the cross forgets it. */
@Composable
internal fun SavedTripCard(engine: NavEngine) {
    if (engine.isCar) return
    val c = LocalVw.current
    val raw = engine.prefs.s(PreferenceKeys.SAVED_TRIP, "")
    val t = remember(raw) { com.headunit.launcher.SavedTrip.get(engine.prefs) } ?: return
    Row(Modifier.fillMaxWidth().panel(8.dp, Look.CardShape, c.surface).clickable { engine.openSaved() }.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(Icons.Rounded.DirectionsCar, c.accent, 38.dp, 21.dp, 0.18f)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(t.dest.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(L.t("Saved for Android Auto"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { com.headunit.launcher.SavedTrip.clear(engine.prefs) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("Cancel"), tint = c.sub, modifier = Modifier.size(22.dp))
        }
    }
}

/** A place sent from your phone: starts by itself after 8 seconds unless you tap "Not now". */
@Composable
internal fun PhoneDestCard(engine: NavEngine, p: com.headunit.launcher.Place) {
    val c = LocalVw.current
    var left by remember(p) { mutableStateOf(8) }
    LaunchedEffect(p) { while (left > 0) { delay(1000); left-- }; engine.takePhoneDest(true) }
    Row(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlaceBadge(Icons.Rounded.PhoneAndroid, c.accent, 38.dp, 21.dp, 0.18f)
        Column(Modifier.weight(1f)) {
            Text(L.t("From your phone: {0}", p.name), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // the whole trip came along: say how many stops, so it's clear they're coming too
            val n = engine.phoneStops.size
            Text(L.t("Starting in {0} s", left) + (if (n == 1) " · " + L.t("1 stop") else if (n > 1) " · " + L.t("{0} stops", n) else ""), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ImmPill(L.t("Go"), { engine.takePhoneDest(true) }, filled = true)
        ImmPill(L.t("Not now"), { engine.takePhoneDest(false) })
    }
}

/** Where you parked (saved on the phone when Android Auto disconnects): walk there, or clear it. Shown for 2 days. */
@Composable
internal fun ParkedCard(engine: NavEngine) {
    val c = LocalVw.current
    val raw = engine.prefs.s(PreferenceKeys.PARKED_SPOT, "")
    val parts = raw.split(',')
    val spot = parts.getOrNull(0)?.toDoubleOrNull()?.let { la -> parts.getOrNull(1)?.toDoubleOrNull()?.let { lo -> LL(la, lo) } }
    val at = parts.getOrNull(2)?.toLongOrNull()
    val ageMin = if (at != null) ((System.currentTimeMillis() - at) / 60_000L).coerceAtLeast(0L) else 0L
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val here = engine.fix?.pos
    if (spot == null || at == null || ageMin > 48 * 60) {
        // nothing saved (or too old): a button to save where you are now (joel941703-hash, #359). Only once you've driven and
        // stopped (it showed all the time, even at home), and not on the phone while Android Auto is connected: the car screen is
        // in use then, and the spot is saved by itself when you unplug with the car stopped
        if (here == null || !engine.justParked()) return
        if (!engine.isCar && com.headunit.launcher.RouteSync.carConnected()) return
        Row(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlaceBadge(Icons.Rounded.DirectionsCar, c.accent, 38.dp, 21.dp, 0.18f)
            Column(Modifier.weight(1f)) {
                Text(L.t("Your car"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(L.t("Not saved yet"), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ImmPill(L.t("Park here"), {
                engine.fix?.pos?.let { p ->
                    engine.prefs.put(PreferenceKeys.PARKED_SPOT, String.format(java.util.Locale.US, "%.6f,%.6f,%d", p.lat, p.lon, System.currentTimeMillis()))
                    engine.toast(L.t("Saved where you parked"), 2500)
                }
            }, filled = true)
        }
        return
    }
    // (not while you're still at the car)
    if (here != null && Geo.dist(here, spot) < 80.0) return
    val ago = when { ageMin < 1 -> L.t("just now"); ageMin < 60 -> L.t("{0} min ago", ageMin); ageMin < 24 * 60 -> L.t("{0} h ago", ageMin / 60); else -> "yesterday" }
    Row(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlaceBadge(Icons.Rounded.DirectionsCar, c.accent, 38.dp, 21.dp, 0.18f)
        Column(Modifier.weight(1f)) {
            Text(L.t("Your car"), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(L.t("Parked {0}", ago) + (if (here != null) " · " + Geo.fmtDist(Geo.dist(here, spot), engine.imperial) else ""), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // walking directions in another maps app (Horizon Nav plans driving routes, and its own links would have started a drive)
        ImmPill(L.t("Walk back"), { engine.walkTo(spot, L.t("Your car"), car = true) }, filled = true)
        Box(Modifier.size(40.dp).clip(CircleShape).clickable { engine.prefs.put(PreferenceKeys.PARKED_SPOT, "") }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("Forget where you parked"), tint = c.sub, modifier = Modifier.size(22.dp))
        }
    }
}

/** Resume a trip, a suggested trip, and saved & recent places. */
@Composable
internal fun ImmQuick(engine: NavEngine, showSaved: Boolean = true, listAlways: Boolean = false, parked: Boolean = true, resume: Boolean = true) {
    val c = LocalVw.current
    val rawCustom = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
    val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val rawRecent = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
    val rawRoutes = engine.prefs.s(PreferenceKeys.PLACES_ROUTES, "[]")
    val routes = remember(rawRoutes) { engine.savedRoutes() }
    val rawJourneyHistory = engine.prefs.s("journey_history", "[]")
    val journeyHistory = remember(rawJourneyHistory) { engine.journeyHistory() }
    // (kind 0 = one of your own labelled places, 1 = a favourite, 2 = recent, 3 = a saved route, 4 = a group of your places; the
    // label is the name shown). A group is one row that opens to its places (GitHub #138).
    var openGroup by rememberSaveable { mutableStateOf("") }
    val groupCount = remember(rawCustom) { engine.places.customs().filter { it.group.isNotBlank() }.groupingBy { it.group }.eachCount() }
    val inOpen = remember(rawCustom, openGroup) { engine.places.customs().filter { it.group == openGroup && openGroup.isNotEmpty() }.map { it.label }.toSet() }
    val saved: List<Triple<com.headunit.launcher.Place, Int, String>> = remember(rawCustom, rawFav, rawRecent, routes, rawJourneyHistory, journeyHistory, openGroup) {
        val mine = engine.places.customs()
        val favs = engine.places.favourites().filter { f -> mine.none { Geo.dist(it.place.pos, f.pos) < 60 } }
        val recents = engine.places.recents().filter { r -> favs.none { Geo.dist(it.pos, r.pos) < 60 } && mine.none { Geo.dist(it.place.pos, r.pos) < 60 } }
        val grouped = mine.map { it.group }.filter { it.isNotBlank() }.distinct().flatMap { g ->
            val members = mine.filter { it.group == g }
            listOf(Triple(members.first().place, 4, g)) + (if (g == openGroup) members.map { Triple(it.place, 0, it.label) } else emptyList())
        }
        // (only recent places: everything saved is in the row of tiles above, which ends with "Add a place")
        @Suppress("UNUSED_VARIABLE") val unusedGroups = grouped
        journeyHistory.map { Triple(it.dest, 5, it.id.toString()) } + recents.map { Triple(it, 2, it.name) }
    }
    var adding by remember { mutableStateOf(false) }
    if (adding) AddPlaceDialog(engine, null) { adding = false }
    val here = engine.fix?.pos
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (parked) ParkedCard(engine)
        if (resume) { ResumeCard(engine); LastRouteCard(engine) }
        // predictive destination with the live journey time (checked again every few minutes while the map is idle)
        LaunchedEffect(engine.fix != null) { while (true) { engine.refreshPrediction(); delay(60_000) } }
        val pr = engine.prediction?.takeIf { it.begin > 0L || engine.prefs.b(PreferenceKeys.PREDICT, true) && it.title != "Home" && it.title != "Work" }
        if (pr != null) Row(
            Modifier.fillMaxWidth().panel(8.dp, Look.CardShape, Teal).clickable { engine.startRoute(pr.place) }.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (pr.begin > 0L) Icons.Rounded.CalendarMonth else when (pr.title) { "Home" -> Icons.Rounded.Home; "Work" -> Icons.Rounded.Work; else -> Icons.Rounded.History }, null, tint = Color.White, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(if (pr.begin > 0L) eventTitle(pr) else listOfNotNull(L.t(pr.title), if (pr.mins >= 0) Geo.fmtDur(pr.mins * 60.0) else null, L.t(pr.note).ifBlank { null }).joinToString(" · "),
                    color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val arrive = if (pr.mins >= 0) L.t("Arrive about ") + com.headunit.launcher.Clock.hm(System.currentTimeMillis() + pr.mins * 60_000L) else pr.place.sub
                Text(if (pr.begin > 0L) eventLine(pr) else if (pr.delayMin >= 3) L.t("{0} · +{1} min delays", arrive, pr.delayMin) else arrive, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(L.t("Go"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        // (Settings "Suggest where you're going" switches this one off too: it used to stay on regardless, GitHub #73)
        val suggestion = remember { engine.habits.suggest(System.currentTimeMillis()) }?.takeIf { engine.prefs.b(PreferenceKeys.PREDICT, true) }
        if (pr == null && suggestion != null) Row(
            Modifier.fillMaxWidth().panel(8.dp, Look.CardShape, Teal).clickable { engine.startRoute(suggestion) }.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.History, null, tint = Color.White, modifier = Modifier.size(26.dp))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(L.t("Going to {0}?", suggestion.name), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (suggestion.sub.isNotBlank()) Text(suggestion.sub, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(L.t("Go"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        // three places on show to keep the map clear; "All" opens the rest (it used to be a list up to five tall)
        AnimatedVisibility(showSaved && (listAlways || engine.prefs.b(PreferenceKeys.QUICKLIST, true)),
            enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(tween(240)), exit = fadeOut(tween(140)) + androidx.compose.animation.shrinkVertically(tween(200))) {
        Column(if (c.dock) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(vertical = 6.dp)) {
            if (!c.dock) Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("Recent").uppercase(L.locale), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
            }
            if (saved.isEmpty()) Text(L.t("Places you drive to show up here"), color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 8.dp))
            LazyColumn(Modifier.heightIn(max = 250.dp)) {
                // (all of them, scrolling within the panel: the "All 6" / "Less" switch is gone)
                items(saved) { (p, kind, label) ->
                    if (kind == 4) {
                        val open = label == openGroup
                        Row(Modifier.fillMaxWidth().clickable { openGroup = if (open) "" else label }.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
                                Icon(if (open) Icons.Rounded.FolderOpen else Icons.Rounded.Folder, null, tint = c.accent, modifier = Modifier.size(22.dp))
                            }
                            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                Text(label, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val n = groupCount[label] ?: 0
                                Text(if (n == 1) L.t("1 place") else L.t("{0} places", n), color = c.sub, fontSize = 14.sp, maxLines = 1)
                            }
                            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = c.sub, modifier = Modifier.size(24.dp))
                        }
                        return@items
                    }
                    val fav = kind == 0 || kind == 1
                    val sr = if (kind == 3) routes.firstOrNull { it.dest === p && it.name == label } else null
                    val jr = if (kind == 5) journeyHistory.firstOrNull { it.id.toString() == label } else null
                    // swipe a place sideways to take it off the list (a favourite is unstarred, a recent one forgotten, your own place removed)
                    var dx by remember { mutableStateOf(0f) }
                    var w by remember { mutableStateOf(1) }
                    val shown by androidx.compose.animation.core.animateFloatAsState(dx, label = "swipe")
                    Row(Modifier.fillMaxWidth().onSizeChanged { w = it.width }
                        .pointerInput(p, kind) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dx) > w * 0.35f) when (kind) {
                                        0 -> { engine.places.removeCustom(label); engine.toast(L.t("Removed {0}", label), 2000) }
                                        3 -> { sr?.let { engine.deleteSavedRoute(it) }; engine.toast(L.t("Removed from saved routes"), 2000) }
                                        5 -> { jr?.let { engine.removeJourneyHistory(it) }; engine.toast(L.t("Removed from recent places"), 2000) }
                                        1 -> { engine.places.toggleFavourite(p); engine.toast(L.t("Removed from favourites"), 2000) }
                                        else -> { engine.places.removeRecent(p); engine.toast(L.t("Removed from recent places"), 2000) }
                                    }
                                    dx = 0f
                                },
                                onDragCancel = { dx = 0f },
                            ) { change, amount -> change.consume(); dx += amount }
                        }
                        .graphicsLayer { translationX = shown; alpha = 1f - (kotlin.math.abs(shown) / w.toFloat()).coerceIn(0f, 0.7f) }
                        .clickable { when { sr != null -> engine.startSavedRoute(sr); jr != null -> engine.startJourneyHistory(jr); else -> engine.startRoute(p) } }
                        .padding(start = if (c.dock) 8.dp else if (kind == 0 && label in inOpen) 34.dp else 16.dp, end = if (c.dock) 8.dp else 16.dp, top = if (c.dock) 7.dp else 9.dp, bottom = if (c.dock) 7.dp else 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(if (c.dock) Modifier.size(28.dp) else Modifier.size(44.dp).clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
                            if (kind == 3 || kind == 5) Icon(Icons.Rounded.Route, null, tint = c.accent, modifier = Modifier.size(22.dp))
                            else Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.History, null, tint = if (fav) Warn else c.sub, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.padding(start = 14.dp).weight(1f)) {
                            Text(if (jr != null) p.name else label, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (sr != null) Text(when (sr.stops.size) { 0 -> L.t("Saved route"); 1 -> L.t("Saved route · 1 stop"); else -> L.t("Saved route · {0} stops", sr.stops.size) },
                                color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            else if (jr != null) Text(L.t(if (jr.stops.size == 1) "1 stop" else "{0} stops", jr.stops.size),
                                color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            else if (p.sub.isNotBlank()) Text(p.sub, color = c.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (here != null) Text(Geo.fmtDist(Geo.dist(here, p.pos), engine.imperial), color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                        // (Go, as on the search results: the row does the same, this just says so)
                        if (!c.dock) Box(Modifier.padding(start = 10.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(c.accent)
                            .pressClick { when { sr != null -> engine.startSavedRoute(sr); jr != null -> engine.startJourneyHistory(jr); else -> engine.startRoute(p) } }
                            .padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(L.t("Go"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Every turn still ahead, opened by tapping the turn card: the arrow, what to do and onto which road, how far away it is and
 * roughly when you'll get there. Tapping a turn shows it on the map and offers to avoid that road. It opens over the trip card,
 * closes by itself 5 seconds after the last touch, and the map goes back to following you.
 */
@Composable
private fun ItineraryCard(engine: NavEngine) {
    @Suppress("UNUSED_VARIABLE") val tick = engine.turn   // read so the list moves along as you drive
    val rows = engine.itinerary()
    val shape = Look.card(28.dp)
    var picked by remember { mutableStateOf(-1) }
    var touched by remember { mutableStateOf(0) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // folds away 5 seconds after the last touch (scrolling the list counts)
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) touched++ }
    LaunchedEffect(touched, listState.isScrollInProgress) { if (!listState.isScrollInProgress) { delay(5_000); engine.closeItinerary() } }
    LaunchedEffect(rows.isEmpty()) { if (rows.isEmpty()) engine.closeItinerary() }
    Column(Modifier.fillMaxWidth().shadow(12.dp, shape).clip(shape).background(Teal).border(1.5.dp, Color.White.copy(alpha = 0.18f), shape)) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t("Your route"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                val e = engine.eta
                Text("${rows.size} " + L.t(if (rows.size == 1) "step" else "steps") + (if (e != null) " · " + Geo.fmtDist(e.dist, engine.imperial) + L.t(" · arrive ") + e.arrive else ""),
                    color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
            Box(Modifier.size(44.dp).clip(btnShape(LocalVw.current.rich, 44.dp)).background(TealDeep).clickable { engine.closeItinerary() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, L.t("Close"), tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp).background(TealDeep), state = listState) {
            items(rows, key = { it.index }) { row ->
                val sel = picked == row.index
                Column(Modifier.fillMaxWidth().background(if (sel) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable { touched++; picked = row.index; engine.previewTurn(row) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ManeuverArrow(row.maneuver, Geo.maneuverAngle(row.maneuver), Modifier.size(30.dp), roundaboutExit = row.exit, roundaboutClockwise = engine.roundaboutClockwise, exitAngle = row.exitAngle, exitNumber = row.exit, sides = row.sides)
                        Column(Modifier.padding(start = 14.dp).weight(1f)) {
                            Text(row.text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(row.tag.ifBlank { null }, L.t("Arrive") + " " + row.arrive).joinToString(" · "), color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1)
                        }
                        Text(Geo.fmtDist(row.dist, engine.imperial), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
                    }
                    if (sel && row.road.isNotBlank()) Row(Modifier.padding(start = 44.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(L.t("Avoid {0}", row.road), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f)).clickable { engine.avoidTurnRoad(row) }.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }
        }
    }
}

/** The routes box (Other routes): your route first, then each other way, with how it compares. */
@Composable
internal fun RoutesBox(engine: NavEngine, modifier: Modifier = Modifier, sheet: Boolean = false, maxH: androidx.compose.ui.unit.Dp? = null) {
    val c = LocalVw.current
    val eta = engine.eta
    val alts = engine.liveAlts
    // on the car screen taps come through Android Auto (see CarTaps), not as touches on the box
    val car = engine.isCar
    // sheet: a phone held upright, where it's a solid panel along the bottom (the see-through one let the map's names show through it)
    val boxMod = if (sheet) modifier.fillMaxWidth().panel(12.dp, Look.SheetShape, c.surface.copy(alpha = 1f))
        .pointerInput(Unit) { detectTapGestures { } }.then(if (c.dock) Modifier.footRoom(12.dp) else Modifier.padding(bottom = 12.dp)).padding(top = 10.dp)
        // maxH: a phone held sideways, where it's no taller than the screen (the routes scroll inside it) and a little narrower
        else modifier.width(if (maxH != null) 300.dp else 340.dp).then(if (maxH != null) Modifier.heightIn(max = maxH) else Modifier)
            .panel(10.dp, Look.PanelShape, c.surface).padding(vertical = 14.dp)
    val picked = engine.altPicked
    Column(boxMod) {
        if (sheet) LookHandle(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
        LookHeader(L.t("Routes"), null, { engine.closeAlternatives() }, Modifier.fillMaxWidth().padding(start = Look.PAD, end = 12.dp, bottom = 6.dp),
            closeTag = "alt-close", car = car)
        // the routes scroll when there isn't room for them all (a phone held sideways); the title and close button stay put.
        // (Only then: the car screen measures the box with no height limit, where a scrolling list would crash)
        Column(if (maxH != null) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier) {
        // yours
        if (eta != null) RouteRow(
            title = Geo.fmtDur(eta.secs), titleCol = c.text,
            line2 = L.t("Arrive {0} · {1}", eta.arrive, Geo.fmtDist(eta.dist, engine.imperial)),
            line3 = L.t("Your route") + (if (eta.delayMin >= 2) L.t(" · {0} min in traffic", eta.delayMin) else ""), selected = true,
            tap = if (car) "alt-mine" else null, eco = com.headunit.launcher.EcoPolicy.leaf(engine.route),
        ) { engine.closeAlternatives() }
        for ((i, a) in alts.withIndex()) {
            val secs = (eta?.secs ?: 0.0) + a.diffMin * 60.0
            val arrive = com.headunit.launcher.Clock.hm(System.currentTimeMillis() + (secs * 1000).toLong())
            // distance: what's left of yours up to where it turns off, then the rest of its own
            val split = a.route.cum.getOrNull(a.divIdx) ?: 0.0
            val toSplit = (eta?.dist ?: 0.0) - ((engine.route?.len ?: 0.0) - a.divergeOff)
            val dist = (toSplit.coerceAtLeast(0.0) + (a.route.len - split)).coerceAtLeast(0.0)
            val via = a.route.steps.firstOrNull { it.off > split && it.street.isNotBlank() }?.street
            val diff = when { a.diffMin < 0 -> L.t("{0} min faster", -a.diffMin); a.diffMin > 0 -> L.t("{0} min slower", a.diffMin); else -> L.t("Same time") } +
                (a.batDiff?.let { " · " + com.headunit.launcher.EvText.diff(it) } ?: "")
            val traffic = when (a.traffic) { -1 -> L.t("Less traffic"); 1 -> L.t("More traffic"); 0 -> L.t("Similar traffic"); else -> "" }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(c.line))
            RouteRow(
                title = Geo.fmtDur(secs), titleCol = c.text,
                diff = diff, diffCol = if (a.diffMin < 0) Good else if (a.diffMin > 0) Warn else c.sub,
                line2 = L.t("Arrive {0} · {1}", arrive, Geo.fmtDist(dist, engine.imperial)),
                line3 = if (via != null) { if (traffic.isNotBlank()) L.t("Via {0} · ", via) + traffic else L.t("via {0}", via).replaceFirstChar { it.uppercase() } } else traffic, selected = false,
                tap = if (car) "alt-$i" else null, picked = picked != null && picked === a, eco = com.headunit.launcher.EcoPolicy.leaf(a.route),
                onSwitch = if (car) null else ({ engine.switchToAlt(i) }),
            ) { engine.tapAlt(i) }
        }
        if (alts.isEmpty()) Text(
            if (engine.altSearching) L.t("Looking for other routes…") else L.t("No other routes right now"),
            color = c.sub, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
        else if (car) Text(L.t("Tap a route to see it, then tap it again to switch"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun RouteRow(title: String, titleCol: Color, line2: String, line3: String, selected: Boolean, tap: String? = null, picked: Boolean = false,
                     onSwitch: (() -> Unit)? = null, diff: String? = null, diffCol: Color = Color.Unspecified, eco: Boolean = false, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(
        // (the one look: each route a tile; yours edged in blue, one tapped once tinted yellow as its line on the map, until it's
        // tapped again to switch)
        Modifier.fillMaxWidth().padding(horizontal = Look.PAD - 4.dp, vertical = 4.dp).clip(Look.TileShape)
            .background(if (picked) PickedAlt.copy(alpha = 0.16f) else c.tile)
            .border(1.dp, if (selected) c.accent else if (picked) PickedAlt else c.line, Look.TileShape)
            .pressClick(onClick).then(if (tap != null) Modifier.carTap(tap, onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).height(46.dp).clip(RoundedCornerShape(2.dp)).background(if (selected) c.accent else if (picked) PickedAlt else c.line))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = titleCol, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (eco) EcoLeaf(18.dp)
            }
            // (a line of its own: after the time it was cut to "31 min · 6 min" beside the Switch button)
            if (diff != null) Text(diff, color = diffCol, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(line2, color = c.text, fontSize = 14.sp, maxLines = 1)
            if (line3.isNotBlank()) Text(line3, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (picked && onSwitch == null) Text(L.t("Tap again to switch"), color = PickedAlt, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        // (tapping the route still shows it on the map; this switches to it in one tap)
        if (onSwitch != null) Box(Modifier.padding(start = 10.dp).height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.accent).pressClick(onSwitch)
            .padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(L.t("Switch"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** The other route tapped once: the same yellow as its line on the map. */
private val PickedAlt = Color(0xFFF0B429)


/** Arabic, Hebrew and Urdu: the inside of a card reads right to left (arrow on the right, text right-aligned). */
@Composable
internal fun TextSides(content: @Composable () -> Unit) {
    if (!L.rtl) { content(); return }
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { content() }
}

/** The map screen's own layout: where the cards and buttons sit follows the driving side setting, not the language. */
@Composable
internal fun FixedSides(content: @Composable () -> Unit) {
    if (!L.rtl) { content(); return }
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) { content() }
}

/** The place names on a junction's sign ("M27: Southampton, Portsmouth" gives "Southampton, Portsmouth"), without road numbers,
 *  junction numbers or the road you're turning onto; "" when there are none. */
internal fun junctionSignPlaces(sign: String, street: String): String {
    if (sign.isBlank() || sign.trim() == street) return ""
    val refRx = Regex("\\b[A-Z]{1,3}[0-9]{1,4}\\b(?:\\(M\\))?")
    return refRx.replace(sign, " ").split(',', ';', ':', '/')
        .map { it.trim().trim('-', '–').trim() }
        .filter { it.length > 1 && !it.equals("J", true) && !Regex("^J?[0-9]+[A-Z]?$").matches(it) && !it.equals(street, true) }
        .distinct().take(3).joinToString(", ")
}

/**
 * A road name on the turn card, with UK road numbers drawn as small signs (karthikeyansr): motorways blue with white, A roads green
 * with yellow, B roads white with black, as on the real signs. Only in the UK ([badges]); elsewhere, and for roads with no number,
 * it's the plain white text it always was.
 */
/** [lines]: a long name carries on to a second line on the car screen, where the card is narrow in a split screen, before it's cut short (#843). */
@Composable
internal fun RoadLine(text: String, badges: Boolean, size: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier, ref: String = "", lines: Int = 1) {
    // a road that has only a number (E6, Rv 22, 169): its number in a rectangle, as the numbers on the map are (GitHub #598)
    if (!badges && ref.isBlank() && plainRoadNoRx.matches(text.trim())) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) { PlainRefChip(text.trim(), size) }
        return
    }
    if (ref.isNotBlank() && !badges && text.isNotBlank()) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PlainRefChip(ref, size)
            Text(text, color = Color.White, fontSize = size, fontWeight = FontWeight.Medium, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        return
    }
    val refs = if (badges) roadRefRx.findAll(text).toList().take(2) else emptyList()
    if (refs.isEmpty()) { Text(text, color = Color.White, fontSize = size, fontWeight = FontWeight.Medium, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = modifier); return }
    // what's left once the numbers are taken out (and the brackets and dots that went with them)
    val rest = roadRefRx.replace(text, "").replace("()", "").replace(Regex("\\s*[·/,]\\s*(?=[·/,]|$)"), "").replace(Regex("^\\s*[·/,]\\s*"), "").trim()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (m in refs) RoadRefChip(roadRefOf(m), size)
        if (rest.isNotBlank()) Text(rest, color = Color.White, fontSize = size, fontWeight = FontWeight.Medium, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

// a road number outside the UK on its own: up to three letters and a number (E6, Rv 22, A 7, 169)
private val plainRoadNoRx = Regex("(?:\\p{L}{1,3}\\.? ?)?[0-9]{1,4}\\p{L}?")
// UK road numbers: M25, A303, B3065, A1(M), and "M 25" written with a space (it showed with no badge). Not part of a longer word
// or number (the old \b after "(M)" never matched, so A1(M) came out as a green A1 with "(M)" trailing after it)
private val roadRefRx = Regex("(?<![A-Za-z0-9])((?:M ?|[AB])[0-9]{1,4})(\\s?\\(M\\))?(?![A-Za-z0-9])")
private fun roadRefOf(m: MatchResult): String = m.groupValues[1].replace(" ", "") + (if (m.groupValues[2].isNotBlank()) "(M)" else "")

/** A road number from outside the UK (169, E39): a plain white badge, as the UK ones are for B roads. */
@Composable
private fun PlainRefChip(r: String, size: androidx.compose.ui.unit.TextUnit) {
    Text(r, color = Color(0xFF111111), fontSize = size * 0.85f, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color.White).border(1.5.dp, Color(0xFF111111), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

/** One UK road-number badge: blue for motorways (M or (M)), green with yellow for A roads, white for B roads. */
@Composable
private fun RoadRefChip(r: String, size: androidx.compose.ui.unit.TextUnit) {
    val mway = r.startsWith("M") || r.endsWith("(M)")
    val (bg, fg, edge) = when {
        mway -> Triple(Color(0xFF0065B3), Color.White, Color.White)
        r.startsWith("A") -> Triple(Color(0xFF00703C), Color(0xFFFFD200), Color.White)
        else -> Triple(Color.White, Color(0xFF111111), Color(0xFF111111))
    }
    Text(r, color = fg, fontSize = size * 0.85f, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(bg).border(1.5.dp, edge, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

/**
 * A line of words with the UK road numbers in it shown as badges where they stand ("Then turn left onto [A36]"), for the
 * turn card's "Then" line (karthikeyansr). The words shorten with "…" when space is short; the badges always show in full.
 */
@Composable
internal fun BadgedLine(text: String, badges: Boolean, size: androidx.compose.ui.unit.TextUnit, color: Color, modifier: Modifier = Modifier, maxLines: Int = 1) {
    val refs = if (badges) roadRefRx.findAll(text).toList().take(2) else emptyList()
    if (refs.isEmpty()) { Text(text, color = color, fontSize = size, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier); return }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        var at = 0
        for (m in refs) {
            val before = text.substring(at, m.range.first).trim()
            if (before.isNotEmpty()) Text(before, color = color, fontSize = size, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            RoadRefChip(roadRefOf(m), size)
            at = m.range.last + 1
        }
        val after = text.substring(at).trim()
        if (after.isNotEmpty()) Text(after, color = color, fontSize = size, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}


/**
 * The map options panel's brightness slider: the night map's brightness at night, the day map's by day. It's saved when the slider
 * is let go rather than at every step, as each change relights the map (and going back to exactly 100% reloads it).
 */
@Composable
private fun MapBrightRow(p: com.headunit.launcher.Prefs, night: Boolean) {
    val c = LocalVw.current
    val key = if (night) PreferenceKeys.NIGHT_BRIGHT else PreferenceKeys.DAY_BRIGHT
    // (night: the stored 80 is shown as 100%, so the figures here are in those percentages, 40 to 250)
    val ref = if (night) 80f else 100f
    val lo = if (night) 40f else 50f; val hi = if (night) 250f else 150f
    var v by remember(key) { mutableStateOf((p.i(key, if (night) 80 else 100) * 100f / ref).coerceIn(lo, hi)) }
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.BrightnessLow, null, tint = c.sub, modifier = Modifier.size(22.dp))
        androidx.compose.material3.Slider(
            value = v, onValueChange = { v = it }, valueRange = lo..hi,
            onValueChangeFinished = { p.put(key, Math.round((Math.round(v / 5f) * 5) * ref / 100f).coerceIn(if (night) 30 else 50, if (night) 200 else 150)) },
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = c.accent, inactiveTrackColor = c.tile),
        )
        Icon(Icons.Rounded.BrightnessHigh, null, tint = c.text, modifier = Modifier.size(22.dp))
        Text((if (night) L.t("Night") else L.t("Day")) + " · " + (Math.round(v / 5f) * 5) + "%", color = c.sub, fontSize = 14.sp, maxLines = 1,
            modifier = Modifier.padding(start = 10.dp).widthIn(min = 92.dp))
    }
}

/**
 * The notices on the folded home sheet, at most [budget] of them (in the order given, most important first; ones that show nothing
 * don't count), and a line saying how many more there are. Each is composed and measured as before: it only decides which are placed.
 */
@Composable
internal fun NoticeStack(budget: Int, moreText: (Int) -> String, onMore: () -> Unit, notices: List<@Composable () -> Unit>) {
    val c = LocalVw.current
    androidx.compose.ui.layout.SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val measured = notices.mapIndexed { i, n -> subcompose(i, n).map { it.measure(loose) } }
        val heights = measured.map { ps -> ps.sumOf { it.height } }
        val applicable = heights.indices.filter { heights[it] > 0 }
        val shown = applicable.take(budget)
        val dropped = applicable.size - shown.size
        val gap = 10.dp.roundToPx()
        val more = if (dropped > 0) subcompose("more") {
            SheetMoreRow(Icons.Rounded.Notifications, moreText(dropped)) { onMore() }
        }.map { it.measure(loose) } else emptyList()
        val moreH = more.sumOf { it.height }
        var total = 0
        for (i in shown) total += heights[i] + gap
        total += moreH
        if (shown.isNotEmpty() && moreH == 0) total -= gap
        val width = constraints.maxWidth
        layout(width, total.coerceAtLeast(0)) {
            var y = 0
            for (i in shown) { for (p in measured[i]) { p.placeRelative(0, y); y += p.height }; y += gap }
            for (p in more) { p.placeRelative(0, y); y += p.height }
        }
    }
}

/**
 * A row that opens more: "Recent places" and "3 more notices" on the home screen. A card of its own with an icon and an arrow, so it
 * shows over the map (as plain blue text on the map it blended in, and was hard to find in landscape), and a big target to tap.
 */
@Composable
private fun SheetMoreRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().panel(6.dp, RoundedCornerShape(16.dp), c.surface).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlaceBadge(icon, c.accent, 30.dp, 18.dp, 0.18f)
        Text(text, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp).weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.size(22.dp))
    }
}

/**
 * Settings › Turn card & lanes, Screen & sizes and Android Auto: a small copy of the driving screen with an example turn (ole1993).
 * The screen is laid out at its real size, in its real units, with the turn card at the width and size the driving screen gives it
 * (the same rules), the trip card and the speed sign in their places, and the whole of it then drawn smaller to fit, so the cards
 * keep their true size against the screen. (A first version drew only the cards a little smaller in a short box, and they filled
 * it: nothing like the real screen.) The turn card, the speedometer and the map buttons are the app's own (fed an example turn and
 * example speeds), and the road name is drawn as the map draws it, so every size setting shows; the trip card shows example
 * figures in the same style, and the map is a simple drawing. Touches stop at the preview. [car]: the car screen as it was last
 * seen (or a usual one), with its own sizes; [maxHeightDp]: the most it may take of the screen's height (in the screen's own dp, so it
 * stays the same height whatever Text and button size is).
 */
@Composable
internal fun SettingsCardsPreview(engine: NavEngine, car: Boolean, maxHeightDp: Float, side: Boolean = false, closeUp: Boolean = false, folds: Boolean = false, open: Boolean = true, onOpen: (Boolean) -> Unit = {}) {
    var night by remember { mutableStateOf(true) }
    val dark = LocalVw.current.dark
    LaunchedEffect(dark) { night = dark }
    PreviewFrame(side, folds, open, onOpen, L.t("Example turn"), listOf("day" to L.t("Day"), "night" to L.t("Night")), if (night) "night" else "day", { night = it == "night" }, low = !closeUp) {
        // (the cards in the colours of the choice, not only the map under them)
        VwTheme(night) {
            val plain = LocalVw.current
            val glass = engine.prefs.b(PreferenceKeys.GLASS, false)
            val v = remember(plain, glass) { navVw(plain).let { if (glass) glassVw(it) else it } }
            CompositionLocalProvider(LocalVw provides v) {
                if (car) CarCardsPreview(engine, maxHeightDp, night, side) else CardsPreview(engine, maxHeightDp, night, side, closeUp)
            }
        }
    }
}

/** [closeUp]: only as much of the screen as its cards need, so they are easier to see (the turn, trip and speed pages). [fill]: all the height there is. */
@Composable
private fun CardsPreview(engine: NavEngine, maxHeightDp: Float, night: Boolean, fill: Boolean, closeUp: Boolean) {
    val c = LocalVw.current
    val prefs = engine.prefs
    val t = exampleTurn()
    val arrive = remember { com.headunit.launcher.Clock.hm(System.currentTimeMillis() + 12 * 60_000L) }
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    // the screen it stands for, in the app's own units, which Text and button size makes bigger or smaller than the screen's dp
    val appDens = LocalDensity.current
    val uiK = appDens.density / (conf.densityDpi / 160f).coerceAtLeast(0.1f)
    val realW = (conf.screenWidthDp / uiK).coerceAtLeast(200f); val realH = (conf.screenHeightDp / uiK).coerceAtLeast(200f)
    // (upright or not as the driving screen decides it, from the screen's own size)
    val upright = com.headunit.launcher.ScreenFit.phoneNarrow(realW, realH)
    // the places (the same rules as the screens: Card positions)
    val engineMir = prefs.s(PreferenceKeys.DRIVE, "") == "lhd" ||
        (prefs.s(PreferenceKeys.DRIVE, "") == "" && prefs.s(PreferenceKeys.COUNTRYDETECTED, "").let { it.isNotBlank() && it.uppercase() !in com.headunit.launcher.KEEP_LEFT })
    val mir = when (prefs.s(PreferenceKeys.CARDS_SIDE, "auto")) { "left" -> false; "right" -> true; else -> engineMir }
    val trip = prefs.s(PreferenceKeys.TRIP_POS, "auto")
    // (upright: along the bottom with the new portrait layout (or on a car); without it, in the turn card's corner, as the screen does)
    val sheetLike = upright && (c.dock || prefs.b(PreferenceKeys.PORTRAIT_SHEET, true))
    val tripAt = if (sheetLike) "centre" else if (upright) (if (mir) "right" else "left") else if (trip == "auto") (if (mir) "right" else "left") else trip
    val sp = prefs.s(PreferenceKeys.SPEED_SIDE, "auto")
    val speedAt = if (c.dock && upright && sp == "auto") (if (mir) "right" else "left") else if (sp == "auto") (if (mir) "left" else "right") else sp
    // (Horizon's panel along the bottom, joined to the screen's edges: on an upright phone or head unit)
    val joined = upright
    // the sizes, as the driving screens work them out
    val routeSheet = upright && (c.dock || prefs.b(PreferenceKeys.PORTRAIT_SHEET, true))
    // (the speed sign's height on the screen, top, middle or bottom: not with the upright sheet,
    // where it always sits just above the trip card; a speed sign moved to the turn card's side goes to the bottom, as on the screen)
    val speedPos = if (routeSheet) "bottom" else prefs.s(PreferenceKeys.SPEED_POS, "bottom")
        .let { if (it == "top" && upright) "middle" else it }
        .let { if (!upright && sp != "auto" && ((sp == "left") != mir)) "bottom" else it }
    val speedOnCardSide = (speedAt == "left") != mir
    val railBtnPct = prefs.i(PreferenceKeys.MAIN_BUTTON_SIZE, buttonSizeDefault(androidx.compose.ui.platform.LocalContext.current)).coerceIn(ButtonSize.MIN, ButtonSize.MAX)
    val railW = 52f * railBtnPct / 100f + 26f
    val landK = if (upright) 1f else (0.30f * realW / 380f).coerceIn(if (engine.onPhone()) 0.9f else 1f, 1.25f)
    val cardScale = prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).coerceIn(70, 150) / 100f * landK * (if (routeSheet) 0.92f else 1f)
    val speedScale = prefs.i(PreferenceKeys.SPEED_SIZE, 100).coerceIn(50, 200) / 100f
    val wk = prefs.i(PreferenceKeys.TURN_WIDTH, 100).coerceIn(60, 130) / 100f
    val turnW: Float = if (upright) minOf(com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W, realW - 32f) * (if (routeSheet) 1f else wk.coerceAtMost(1f)) else 380f * landK * wk
    // how much smaller it's drawn: the whole screen fits the width here and stays short enough to leave room for the settings
    val maxH = maxHeightDp / uiK
    androidx.compose.foundation.layout.BoxWithConstraints(if (fill && closeUp) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
        // (close up: as wide as the cards beside the speedometer need, and as tall as the room here; else the real screen's shape)
        val wantW = if (!closeUp) realW else if (upright) realW.coerceAtMost(com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W + 32f)
            else minOf(realW, maxOf(turnW, 392f * cardScale) + 32f + 110f * speedScale.coerceAtLeast(0.8f))
        val room = if (fill) maxHeight.value else maxH
        val k0 = if (closeUp) minOf(maxWidth.value / wantW, room / 520f, 1f) else minOf(maxWidth.value / realW, room / realH)
        val scrW = if (closeUp) maxWidth.value / k0 else realW
        val scrH = if (closeUp) room / k0 else realH
        val k = k0
        Column(Modifier.align(Alignment.TopCenter).width((scrW * k).dp)) {
            val shape = RoundedCornerShape(if (closeUp) 22.dp else 14.dp)
            Box(Modifier.size((scrW * k).dp, (scrH * k).dp).clip(shape).border(1.dp, c.line, shape)) {
                val dens = LocalDensity.current
                // everything inside is laid out in the real screen's units, drawn [k] times smaller
                CompositionLocalProvider(LocalDensity provides Density(dens.density * k, dens.fontScale)) {
                    Box(Modifier.size(scrW.dp, scrH.dp)) {
                        val ground = if (night) Color(0xFF1F2631) else Color(0xFFEEEDE8)
                        val road = if (night) Color(0xFF3A4452) else Color.White
                        val route = if (night) Color(0xFF4C8DF6) else Color(0xFF1E63D6)
                        // (Horizon, on a wide screen: your arrow in the middle of the map between the cards and the buttons, as on the road)
                        val mid = if (!c.dock || upright) 0.5f else {
                            val cards = (16f + maxOf(turnW * cardScale / landK, 392f * cardScale)) / scrW; val rail = 1f - (32f + 60f) / scrW
                            0.5f + com.headunit.launcher.ScreenFit.arrowShift(listOf(if (mir) floatArrayOf(1f - cards, 0f, 1f, 1f) else floatArrayOf(0f, 0f, cards, 1f),
                                if (mir) floatArrayOf(0f, 0f, 1f - rail, 1f) else floatArrayOf(rail, 0f, 1f, 1f)), mir).toFloat() / 2f
                        }
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val w = size.width; val h = size.height
                            val rw = 34.dp.toPx()
                            drawRect(ground)
                            drawLine(road, Offset(0f, h * 0.42f), Offset(w, h * 0.40f), strokeWidth = rw)
                            drawLine(road, Offset(w * mid, h), Offset(w * (mid + 0.03f), 0f), strokeWidth = rw * 1.3f)
                            drawLine(route, Offset(w * mid, h), Offset(w * (mid + 0.019f), h * 0.41f), strokeWidth = rw * 0.55f)
                            drawLine(route, Offset(w * (mid + 0.019f), h * 0.41f), Offset(w, h * 0.40f), strokeWidth = rw * 0.55f)
                            val ax = w * (mid + 0.008f); val ay = h * 0.7f; val a = 26.dp.toPx()
                            drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(ax, ay - a); lineTo(ax + a * 0.75f, ay + a * 0.7f); lineTo(ax, ay + a * 0.35f); lineTo(ax - a * 0.75f, ay + a * 0.7f); close() }, Color.White)
                        }
                        val inner = LocalDensity.current
                        var tripH by remember { mutableStateOf(0) }
                        // the trip card (example figures, in the trip card's own style)
                        CompositionLocalProvider(LocalDensity provides Density(inner.density * (if (c.dock && joined) 1f else cardScale), inner.fontScale)) {
                            if (c.dock) Box(Modifier.align(when (tripAt) { "centre" -> Alignment.BottomCenter; "right" -> Alignment.BottomEnd; else -> Alignment.BottomStart }).padding(if (joined) 0.dp else 16.dp).onSizeChanged { tripH = it.height }
                                .then(if (joined) Modifier.widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth() else Modifier.width(392.dp)).panel(10.dp, if (joined) Look.SheetShape else Look.CardShape, c.surface).padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 16.dp)) {
                                Column {
                                    val mePx = with(LocalDensity.current) { 28.dp.roundToPx() }
                                    val me = remember(mePx, engine.map.theme, c.dark, engine.map.locatorNight) { shrinkSmooth(engine.map.locatorBitmap(), mePx).asImageBitmap() }
                                    Box(Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp).height(28.dp), contentAlignment = Alignment.CenterStart) {
                                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.tile)) { Box(Modifier.fillMaxWidth(0.35f).fillMaxHeight().background(c.accent)) }
                                        Box(Modifier.fillMaxWidth(0.38f), contentAlignment = Alignment.CenterEnd) { androidx.compose.foundation.Image(me, null, Modifier.size(28.dp).graphicsLayer { rotationZ = 90f }) }
                                    }
                                    DockTripFigures(arrive, Geo.fmtDur(720.0), Geo.fmtDist(8400.0, engine.imperial), 0, false, {}) {}
                                }
                            } else Row(
                                Modifier.align(when (tripAt) { "centre" -> Alignment.BottomCenter; "right" -> Alignment.BottomEnd; else -> Alignment.BottomStart })
                                    .then(if (sheetLike) Modifier.widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth() else Modifier.padding(16.dp))
                                    .onSizeChanged { tripH = it.height }
                                    .panel(10.dp, if (sheetLike) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(22.dp), c.surface)
                                    .padding(horizontal = 18.dp, vertical = if (sheetLike) 16.dp else 12.dp),
                                horizontalArrangement = if (sheetLike) Arrangement.SpaceEvenly else Arrangement.spacedBy(24.dp),
                            ) {
                                ImmStat(Geo.fmtDur(720.0), L.t("time left"), delayTint(0, c.surface))
                                ImmStat(arrive, L.t("arrival"), c.text)
                                ImmStat(Geo.fmtDist(8400.0, engine.imperial), L.t("to go"), c.text)
                            }
                        }
                        // the speedometer: the app's own, with example figures (just under the limit), so every speed setting shows
                        // as on the road: its size, the ring, the big sign, the clock (above the trip card when they share a corner)
                        val tripTop = (if (c.dock) (if (joined) 14.dp else 26.dp) else if (sheetLike) 8.dp else 24.dp) + with(inner) { tripH.toDp() }
                        val awayStart = mir   // (the side away from the turn card)
                        val speedLeft = if (routeSheet || speedOnCardSide) speedAt == "left" else awayStart
                        // (no limit sign with Show speed limits off, as on the road)
                        val limitsOn = prefs.b(PreferenceKeys.SHOW_LIMITS, true)
                        val demo = remember(engine.imperial, speedLeft, limitsOn) {
                            val k = if (engine.imperial) 2.23694 else 3.6
                            SpeedDemo(if (!limitsOn) null else if (engine.imperial) 30 / k else 50 / k, (if (engine.imperial) 28 else 46) / k, false, speedLeft)
                        }
                        Box(when {
                                routeSheet || speedOnCardSide -> Modifier.align(if (speedAt == "left") Alignment.BottomStart else Alignment.BottomEnd)
                                    .padding(start = 16.dp, end = 16.dp, bottom = if (routeSheet || speedAt == tripAt) tripTop else 16.dp)
                                speedPos == "top" -> Modifier.align(if (awayStart) Alignment.TopStart else Alignment.TopEnd)
                                    .padding(start = if (awayStart) railW.dp else 0.dp, end = if (awayStart) 0.dp else railW.dp, top = 16.dp)
                                speedPos == "middle" -> Modifier.align(if (awayStart) Alignment.CenterStart else Alignment.CenterEnd)
                                    .padding(start = if (awayStart) railW.dp else 0.dp, end = if (awayStart) 0.dp else railW.dp)
                                else -> Modifier.align(if (awayStart) Alignment.BottomStart else Alignment.BottomEnd)
                                    .padding(start = 16.dp, end = 16.dp, bottom = if (upright || tripAt == (if (awayStart) "left" else "right")) tripTop else 16.dp)
                            }) {
                            CompositionLocalProvider(LocalSpeedDemo provides demo, LocalDockSpeed provides (if (!c.dock || !joined) 0 else if (speedAt == "left") 1 else 2), LocalDensity provides Density(inner.density, inner.fontScale)) { ImmSpeed(engine) }
                        }
                        // the road you're on, under your arrow, at Road name size. The map draws it in the screen's own pixels (40 high
                        // at 100%), so it's turned into this preview's units the same way
                        val roadK = prefs.i(PreferenceKeys.ROAD_NAME_SIZE, roadNameDefault(androidx.compose.ui.platform.LocalContext.current)).coerceIn(70, 200) / 100f
                        val pxPerUnit = (uiK * conf.densityDpi / 160f).coerceAtLeast(0.1f)
                        val roadH = 40f * roadK / pxPerUnit
                        Box(Modifier.fillMaxWidth().padding(top = (scrH * 0.7f + 26f * 0.7f + 6f).dp.let { if (upright) minOf(it, scrH.dp - tripTop - roadH.dp).coerceAtLeast(0.dp) else it }), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.offset(x = (scrW * (mid - 0.492f)).dp).height(roadH.dp).clip(RoundedCornerShape(50))
                                .roadNameLook(prefs)
                                .padding(horizontal = (16f * roadK / pxPerUnit).dp), contentAlignment = Alignment.Center) {
                                Text("Station Road", color = Color(roadNamePreview(prefs)?.second ?: -1), fontSize = with(inner) { (roadH / 2f).dp.toSp() }, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                        // the turn card itself, at the width and size the driving screen gives it
                        var turnH by remember { mutableStateOf(0) }
                        Box(Modifier.align(if (sheetLike) Alignment.TopCenter else if (mir) Alignment.TopEnd else Alignment.TopStart).padding(16.dp).width(turnW.dp).onSizeChanged { turnH = it.height }) {
                            CompositionLocalProvider(LocalDensity provides Density(inner.density * cardScale, inner.fontScale)) { ImmTurnCard(engine, t) }
                        }
                        // the map buttons at Button size: the
                        // panel on the side away from the turn card, under the turn card on an upright screen, with Report under it
                        if (closeUp) { } else if (c.dock) {
                            val b = (dockButton(upright, com.headunit.launcher.ScreenFit.landscapeShort(conf.screenHeightDp)) * railBtnPct / buttonSizeDefault(androidx.compose.ui.platform.LocalContext.current)).dp
                            val hid = prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
                            Box(Modifier.align(if (upright) (if (speedAt == "left") Alignment.BottomEnd else Alignment.BottomStart) else if (mir) Alignment.TopStart else Alignment.TopEnd)
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (upright) tripTop else 0.dp)) {
                                val z = @Composable { DockZoom(b + 16.dp, b * 0.86f) { } }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if ("compass" !in hid) DockCompass(engine, b) { }
                                if (upright) z()
                                DockBar(items = buildList<@Composable () -> Unit> {
                                    if ("sound" !in hid) add { DockButton(soundIcon(engine.soundMode), "", b) { } }
                                    add { DockButton(Icons.Rounded.MoreHoriz, "", b) { } }
                                    if ("report" !in hid) add { DockReport(false, b) { } }
                                })
                                if (!upright) z()
                                }
                            }
                        } else {
                            val railHidden = prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
                            val btnK = railBtnPct / 100f
                            val below = if (upright) with(inner) { (16.dp + turnH.toDp() + 10.dp).value } else 0f
                            Box(Modifier.align(if (mir) Alignment.TopStart else Alignment.TopEnd).padding(top = below.dp)) {
                                CompositionLocalProvider(LocalDensity provides Density(inner.density * btnK, inner.fontScale)) {
                                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = if (upright) 0.dp else 16.dp).graphicsLayer {
                                        if (routeSheet) { scaleX = 0.90f; scaleY = 0.90f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (mir) 0f else 1f, 0f) }
                                    }, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = if (mir) Alignment.Start else Alignment.End) {
                                        Column(if (c.rich) Modifier else Modifier.panel(6.dp, RoundedCornerShape(26.dp), c.surface), horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(if (c.rich) 10.dp else 0.dp)) {
                                            CompositionLocalProvider(LocalInRail provides !c.rich) {
                                                if ("compass" !in railHidden) ImmCompass(engine)
                                                ImmIcon(Icons.Rounded.Layers, {})
                                                if ("sound" !in railHidden) ImmCircle({}, 52.dp) { Icon(soundIcon(engine.soundMode), null, tint = if (engine.soundMode == 2) Bad else c.text, modifier = Modifier.size(24.dp)) }
                                                if ("routes" !in railHidden) ImmIcon(Icons.Rounded.AltRoute, {})
                                            }
                                        }
                                        if (!routeSheet && "report" !in railHidden) ReportFab(false, 54.dp) {}
                                    }
                                }
                            }
                        }
                    }
                }
                // (touches stop here: the preview only shows)
                Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
            }
        }
    }
}

/** The example turn: right in 500 m onto the A38 (lanes, with the right-hand one to use), then left onto the B4123. */
@Composable
private fun exampleTurn(): com.headunit.launcher.TurnInfo {
    return remember(L.locale) {
        com.headunit.launcher.TurnInfo(
            500.0, "A38", "TURN_RIGHT", "TURN_LEFT",
            com.headunit.launcher.ThenTurn.followUp("TURN_LEFT", Geo.maneuverText("TURN_LEFT"), L.t(" onto {0}", "B4123")),
            com.headunit.launcher.LaneSec(0.0, 1.0, listOf(
                com.headunit.launcher.Lane(listOf("LEFT"), null), com.headunit.launcher.Lane(listOf("STRAIGHT"), null),
                com.headunit.launcher.Lane(listOf("RIGHT"), "RIGHT"))),
            thenStreet = "B4123",
        )
    }
}

/**
 * Android Auto's page: the car screen as it was last seen (a usual 1280 x 720 before one has been), with the car screen's own turn
 * card and trip card at the sizes and in the places it gives them, and grey circles where Android Auto's buttons are.
 */
@Composable
private fun CarCardsPreview(engine: NavEngine, maxHeightDp: Float, night: Boolean, fill: Boolean) {
    val c = LocalVw.current
    val prefs = engine.prefs
    val t = exampleTurn()
    val eta = remember(engine.imperial, prefs.s(PreferenceKeys.CLOCK, "auto")) {
        com.headunit.launcher.EtaInfo(com.headunit.launcher.Clock.hm(System.currentTimeMillis() + 12 * 60_000L), 8400.0, 720.0, 0, false)
    }
    // (the phone's engine never sees the car: the car's writes its screen down, and it's read back from there)
    val screen = engine.carScreenSize.takeIf { it.first > 0 } ?: remember(prefs.s(PreferenceKeys.CAR_SCREEN_KEY, "")) {
        Regex("(\\d+)x(\\d+)@(\\d+)").matchEntire(prefs.s(PreferenceKeys.CAR_SCREEN_KEY, ""))?.destructured
            ?.let { (w, h, d) -> Triple(w.toInt(), h.toInt(), d.toInt()) } ?: Triple(1280, 720, 160)
    }
    val (pw, ph, dpi) = screen
    // the units its cards are drawn in, worked out as the car screen works them out
    val userPct = prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300)
    val req = com.headunit.launcher.CarScalePolicy.requestedPercent(userPct, com.headunit.launcher.ScreenFit.carAutoScale(pw, ph, dpi))
    val unit = com.headunit.launcher.ScreenFit.carUnitPx(pw, ph, dpi)
    val eff = com.headunit.launcher.CarScalePolicy.resolve(req, pw / (unit * req / 100f), ph / (unit * req / 100f)).effective
    val w = pw / (unit * eff); val h = ph / (unit * eff)
    val layoutW = w * eff.coerceAtLeast(1f); val layoutH = h * eff.coerceAtLeast(1f)
    val lay = com.headunit.launcher.ScreenFit.carLayout(layoutW, layoutH, w, h)
    val portrait = lay.portrait
    val tall = portrait && !lay.small && layoutW >= 560f
    val tallK = if (tall) (layoutW / 760f).coerceIn(1f, 1.25f) else 1f
    val cardSize = prefs.i(PreferenceKeys.CAR_CARD_SIZE, 100).coerceIn(70, 150)
    val cardScale = cardSize / 100f * tallK
    val tripScale = prefs.i(PreferenceKeys.CAR_TRIP_SIZE, cardSize).coerceIn(70, 150) / 100f * tallK
    val speedScale = prefs.i(PreferenceKeys.CAR_SPEED_SIZE, 100).coerceIn(40, 180) / 100f * tallK * (if (lay.tile) 0.7f else if (lay.short) 0.85f else 1f)
    val textK = prefs.i(PreferenceKeys.CAR_TEXT_SIZE, 100).coerceIn(75, 200) / 100f
    val mir = engine.carMirrored && (!portrait || tall)
    val tripPos = prefs.s(PreferenceKeys.CAR_TRIP_POS, "auto")
    val tripAt = if (portrait) "centre" else if (tripPos == "auto") (if (mir) "right" else "left") else if (tripPos == "right" && mir) "left" else tripPos
    val speedPos = prefs.s(PreferenceKeys.SPEED_POS_CAR, "bottom").let { if (it == "corner") "top" else it }
    val speedSide = prefs.s(PreferenceKeys.CAR_SPEED_SIDE, "auto").let { if (!engine.carMirrored || (portrait && !tall)) it else when (it) { "left" -> "right"; "right" -> "left"; else -> it } }
    val speedLeft = speedPos == "bottom" && (speedSide == "left" || tripPos == "right") != mir
    val aa = com.headunit.launcher.ScreenFit.aaDpPx(pw, ph, dpi) / (unit * eff)
    val aaBtn = com.headunit.launcher.ScreenFit.AA_BUTTONS * aa
    val edge = if (portrait && layoutW >= 600f) 10f else 8f + 16f * ((layoutW - 600f) / 450f).coerceIn(0f, 1f)
    val gap = if (portrait) 64f else if (layoutW < 900f) 68f else if (layoutW < 1250f) 80f else 92f
    val top = if (mir && !portrait) aaBtn + 6f else edge
    val turnPin = prefs.i(PreferenceKeys.CAR_TURN_AT_SCALE, 0)
    val turnK = if (turnPin in 40..300) turnPin / userPct.toFloat() else 1f
    val ovr = ((eff * 100f - 100f) / 150f).coerceIn(0f, 1f)
    val base = if (portrait) w - edge * 2 else if (lay.small) minOf(340f, w * (0.42f + 0.08f * ovr)) else minOf(420f, w * (0.36f + 0.14f * ovr))
    val turnW = (base * prefs.i(PreferenceKeys.CAR_TURN_WIDTH, 100).coerceIn(60, 130) / 100f * turnK).coerceAtMost(w * (if (portrait) 1f else 0.55f))
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    val uiK = LocalDensity.current.density / (conf.densityDpi / 160f).coerceAtLeast(0.1f)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val k = minOf(maxWidth.value / w, (if (fill) maxOf(maxHeightDp / uiK, 260f) else maxHeightDp / uiK) / h)
        val shape = RoundedCornerShape(14.dp)
        Box(Modifier.align(Alignment.TopCenter).size((w * k).dp, (h * k).dp).clip(shape).border(1.dp, c.line, shape)) {
            val dens = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(dens.density * k, textK), LocalAaDpPx provides aa * dens.density * k) {
                Box(Modifier.size(w.dp, h.dp)) {
                    val ground = if (night) Color(0xFF1F2631) else Color(0xFFEEEDE8)
                    val road = if (night) Color(0xFF3A4452) else Color.White
                    val route = if (night) Color(0xFF4C8DF6) else Color(0xFF1E63D6)
                    val mid = if (portrait) 0.5f else if (mir) 0.43f else 0.57f
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val wp = size.width; val hp = size.height
                        val rw = 34.dp.toPx()
                        drawRect(ground)
                        drawLine(road, Offset(0f, hp * 0.42f), Offset(wp, hp * 0.40f), strokeWidth = rw)
                        drawLine(road, Offset(wp * mid, hp), Offset(wp * (mid + 0.03f), 0f), strokeWidth = rw * 1.3f)
                        drawLine(route, Offset(wp * mid, hp), Offset(wp * (mid + 0.019f), hp * 0.41f), strokeWidth = rw * 0.55f)
                        drawLine(route, Offset(wp * (mid + 0.019f), hp * 0.41f), Offset(wp, hp * 0.40f), strokeWidth = rw * 0.55f)
                        val ax = wp * (mid + 0.008f); val ay = hp * 0.7f; val a = 24.dp.toPx()
                        drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(ax, ay - a); lineTo(ax + a * 0.75f, ay + a * 0.7f); lineTo(ax, ay + a * 0.35f); lineTo(ax - a * 0.75f, ay + a * 0.7f); close() }, Color.White)
                        // Android Auto's own buttons: Settings and the rest top right, zoom bottom right
                        val br = 24f * aa * density; val g = Color(0x66888888)
                        for (i in 0..1) drawCircle(g, br, Offset(wp - br - 12f * aa * density, hp - br - 12f * aa * density - i * br * 2.3f))
                        drawCircle(g, br, Offset(wp - br - 12f * aa * density, br + 12f * aa * density))
                    }
                    val inner = LocalDensity.current
                    var tripH by remember { mutableStateOf(0) }
                    var turnH by remember { mutableStateOf(0) }
                    Box(Modifier.align(if (mir) Alignment.TopEnd else Alignment.TopStart).padding(start = if (mir) 0.dp else edge.dp, end = if (mir) (aaBtn + edge).dp else 0.dp, top = top.dp)
                        .width(turnW.dp).onSizeChanged { turnH = it.height }) {
                        CompositionLocalProvider(LocalDensity provides Density(inner.density * cardScale * turnK, inner.fontScale)) {
                            ImmTurnCard(engine, t, compact = lay.compact && !tall, car = true)
                        }
                    }
                    val limitsOn = prefs.b(PreferenceKeys.SHOW_LIMITS, true)
                    val demo = remember(engine.imperial, speedLeft, limitsOn) {
                        val f = if (engine.imperial) 2.23694 else 3.6
                        SpeedDemo(if (!limitsOn) null else if (engine.imperial) 30 / f else 50 / f, (if (engine.imperial) 28 else 46) / f, true, speedLeft)
                    }
                    val right = if (mir) aaBtn + edge else gap
                    // under the turn card and as wide as it, unless more buttons have been picked for it than fit that
                    val cardsSide = speedPos == "bottom" && speedLeft != mir
                    val sameW = !portrait && tripPos == "auto" && !cardsSide && (carTripButtonsOn(prefs) - "stop").size <= 2
                    val trip: @Composable (Boolean, Float) -> Unit = { wide, least ->
                        CompositionLocalProvider(LocalDensity provides Density(inner.density * tripScale, inner.fontScale)) {
                            CarTripExample(engine, eta, fill = wide, oneLine = lay.small, buttonsShown = !lay.tile, bar = !lay.tile, screenW = (w / tripScale).dp, minW = (least / tripScale).dp)
                        }
                    }
                    val speed: @Composable () -> Unit = {
                        CompositionLocalProvider(LocalSpeedDemo provides demo, LocalDockSpeed provides 0, LocalDensity provides Density(inner.density * speedScale, inner.fontScale)) { ImmSpeed(engine) }
                    }
                    // (the speed at the bottom on the trip card's side: in the corner, with the trip card beside it)
                    val beside = !portrait && cardsSide && tripPos == "auto"
                    Row(Modifier.align(when (tripAt) { "centre" -> Alignment.BottomCenter; "right" -> Alignment.BottomEnd; else -> Alignment.BottomStart })
                        .padding(start = edge.dp, end = if (portrait) edge.dp else if (tripAt == "right") right.dp else 0.dp, bottom = edge.dp).onSizeChanged { tripH = it.height },
                        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (beside && !mir) speed()
                        Box(if (sameW) Modifier.width(turnW.dp) else Modifier.weight(1f, fill = false)) { trip((portrait && !lay.small) || sameW, if (!portrait && tripPos == "auto" && !cardsSide && !sameW) turnW else 0f) }
                        if (beside && mir) speed()
                    }
                    val tripTop = edge.dp + 8.dp + with(inner) { tripH.toDp() }
                    val speedAt = when {
                        speedPos == "top" -> Modifier.align(if (mir) Alignment.TopStart else Alignment.TopEnd).padding(start = edge.dp, end = edge.dp, top = (aaBtn + 6f).dp)
                        speedPos == "middle" && !portrait -> Modifier.align(if (mir) Alignment.TopEnd else Alignment.TopStart)
                            .padding(start = edge.dp, end = if (mir) (aaBtn + edge).dp else edge.dp, top = top.dp + 8.dp + with(inner) { turnH.toDp() })
                        else -> Modifier.align(if (speedLeft) Alignment.BottomStart else Alignment.BottomEnd)
                            .padding(start = edge.dp, end = gap.dp, bottom = if (portrait || tripAt == (if (speedLeft) "left" else "right")) tripTop else edge.dp)
                    }
                    if (!beside) Box(speedAt) { speed() }
                    // the road you're on, under your arrow, at Road name size
                    val roadK = prefs.i(PreferenceKeys.CAR_ROAD_NAME_SIZE, 100).coerceIn(70, 200) / 100f
                    val roadH = 40f * roadK / (unit * eff)
                    Box(Modifier.fillMaxWidth().padding(top = (h * 0.7f + 24f).dp), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.offset(x = (w * (mid - 0.492f)).dp).height(roadH.dp).clip(RoundedCornerShape(50))
                            .roadNameLook(prefs)
                            .padding(horizontal = (16f * roadK / (unit * eff)).dp), contentAlignment = Alignment.Center) {
                            Text("Station Road", color = Color(roadNamePreview(prefs)?.second ?: -1), fontSize = with(inner) { (roadH / 2f).dp.toSp() }, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            // (touches stop here: the preview only shows)
            Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
        }
    }
}

private fun roadNamePreview(prefs: com.headunit.launcher.Prefs) = roadNameColours(prefs.s(PreferenceKeys.ROAD_NAME_LOOK, "blue"), prefs.s(PreferenceKeys.COUNTRYDETECTED, ""), false)
/** The road name's colours in the settings examples, as the map draws them. */
private fun Modifier.roadNameLook(prefs: com.headunit.launcher.Prefs): Modifier =
    roadNamePreview(prefs)?.let { background(Color(it.first)).border(1.dp, Color(it.second), RoundedCornerShape(50)) }
        ?: background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF3B8BD0), Color(0xFF2A72B5))))
